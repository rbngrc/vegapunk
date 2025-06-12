package com.somacyl.vegapunk.application;

import com.somacyl.vegapunk.application.dto.ActualizarParcelaRequest;
import com.somacyl.vegapunk.application.dto.ParcelaResponse;
import com.somacyl.vegapunk.application.dto.RegistrarParcelaRequest;
import com.somacyl.vegapunk.domain.model.parcela.Geolocalizacion;
import com.somacyl.vegapunk.domain.model.parcela.Parcela;
import com.somacyl.vegapunk.domain.model.parcela.ParcelaId;
import com.somacyl.vegapunk.domain.port.out.ParcelaRepository;
import com.somacyl.vegapunk.infrastructure.adapters.out.catastro.CatastroParcelaDTO;
import com.somacyl.vegapunk.infrastructure.adapters.out.catastro.CatastroWfsClient;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.io.ParseException;
import org.locationtech.jts.io.WKTReader;
import org.locationtech.jts.io.WKTWriter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ParcelaApplicationService {

    private final ParcelaRepository parcelaRepository;
    private final WKTReader wktReader;
    private final WKTWriter wktWriter;
    private final CatastroWfsClient catastroClient;

    @Transactional
    public ParcelaResponse registrarParcela(RegistrarParcelaRequest request) {
        Geolocalizacion geolocalizacion = null;
        if (request.getWktGeolocalizacion() != null && !request.getWktGeolocalizacion().isBlank()) {
            try {
                Geometry geometry = wktReader.read(request.getWktGeolocalizacion());
                geolocalizacion = new Geolocalizacion(geometry);
            } catch (ParseException e) {
                throw new IllegalArgumentException("El formato WKT de la geolocalización es inválido.", e);
            }
        }
        Parcela nuevaParcela = Parcela.crearNueva(request.getNombre(), geolocalizacion);
        parcelaRepository.guardar(nuevaParcela);
        return mapToParcelaResponse(nuevaParcela);
    }

    @Transactional(readOnly = true)
    public Optional<ParcelaResponse> obtenerParcelaPorId(UUID id) {
        return parcelaRepository.buscarPorId(new ParcelaId(id))
                .map(this::mapToParcelaResponse);
    }

    private ParcelaResponse mapToParcelaResponse(Parcela parcela) {
        String wktGeolocalizacion = null;
        if (parcela.getGeolocalizacion() != null && parcela.getGeolocalizacion().getGeometry() != null) {
            wktGeolocalizacion = wktWriter.write(parcela.getGeolocalizacion().getGeometry());
        }

        return ParcelaResponse.builder()
                .id(parcela.getId().getValue())
                .nombre(parcela.getNombre())
                .wktGeolocalizacion(wktGeolocalizacion)
                .referenciaCatastral(parcela.getReferenciaCatastral())
                .areaMetrosCuadrados(parcela.getAreaMetrosCuadrados())
                .build();
    }

    @Transactional
    public Optional<ParcelaResponse> actualizarNombreParcela(UUID id, ActualizarParcelaRequest request) {
        Optional<Parcela> parcelaOpt = parcelaRepository.buscarPorId(new ParcelaId(id));

        if (parcelaOpt.isEmpty()) {
            return Optional.empty();
        }

        Parcela parcelaExistente = parcelaOpt.get();
        parcelaExistente.cambiarNombre(request.getNombre());
        parcelaRepository.guardar(parcelaExistente);

        return Optional.of(mapToParcelaResponse(parcelaExistente));
    }

    @Transactional
    public boolean eliminarParcela(UUID id) {
        Optional<Parcela> parcelaOpt = parcelaRepository.buscarPorId(new ParcelaId(id));

        if (parcelaOpt.isPresent()) {
            parcelaRepository.eliminarPorId(new ParcelaId(id));
            return true;
        } else {
            return false;
        }
    }

    @Transactional(readOnly = true)
    public Page<ParcelaResponse> obtenerTodasLasParcelas(Pageable pageable) {
        Page<Parcela> parcelaPage = parcelaRepository.buscarTodas(pageable);
        return parcelaPage.map(this::mapToParcelaResponse);
    }

    @Transactional(readOnly = true)
    public List<ParcelaResponse> buscarParcelasQueIntersectan(String wktAreaDeBusqueda) {
        Geolocalizacion areaDeBusqueda;
        try {
            Geometry geometria = wktReader.read(wktAreaDeBusqueda);
            areaDeBusqueda = new Geolocalizacion(geometria);
        } catch (ParseException e) {
            throw new IllegalArgumentException("El formato WKT del área de búsqueda es inválido.", e);
        }

        return parcelaRepository.buscarIntersectando(areaDeBusqueda)
                .stream()
                .map(this::mapToParcelaResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ParcelaResponse importarDesdeCatastro(String referenciaCatastral) {
        try {
            // 1. Obtenemos el DTO enriquecido del Catastro
            CatastroParcelaDTO parcelaCatastro = catastroClient.obtenerDatosParcela(referenciaCatastral);

            // 2. Le pasamos los datos al repositorio para que cree la parcela
            //    y PostGIS haga la transformación de coordenadas.
            Parcela nuevaParcela = parcelaRepository.crearYTransformarDesdeCatastro(
                    parcelaCatastro.getReferenciaCatastral(),
                    parcelaCatastro.getArea(),
                    parcelaCatastro.getWktOriginalETRS89()
            );

            // 3. Mapeamos la respuesta
            return mapToParcelaResponse(nuevaParcela);

        } catch (Exception e) {
            throw new RuntimeException("Fallo al importar la parcela desde el Catastro: " + e.getMessage(), e);
        }
    }

}