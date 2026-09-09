package com.somacyl.vegapunk.application.parcela;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.somacyl.vegapunk.application.parcela.dto.MunicipioDTO;
import com.somacyl.vegapunk.application.parcela.dto.ProvinciaDTO;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.ResourceUtils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
public class UbicacionService {

    // --- Estructuras de datos corregidas ---
    private List<ProvinciaDTO> provincias;
    private Map<String, List<MunicipioDTO>> municipiosPorProvincia;
    private Map<String, String> provinciaNombrePorCodigo;
    private Map<String, String> municipioNombrePorCodigoCompleto;

    // Clase interna para mapear la estructura completa del JSON
    @Getter
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    private static class ProvinciaConMunicipios {
        private String codigo;
        private String nombre;
        @JsonDeserialize(using = MunicipioListDeserializer.class)
        private List<MunicipioDTO> municipios;
    }

    // Deserializador personalizado para manejar arrays inconsistentes en el JSON
    private static class MunicipioListDeserializer extends JsonDeserializer<List<MunicipioDTO>> {
        @Override
        public List<MunicipioDTO> deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            ObjectMapper mapper = (ObjectMapper) p.getCodec();
            com.fasterxml.jackson.databind.JsonNode node = mapper.readTree(p);
            List<MunicipioDTO> result = new ArrayList<>();
            if (node.isArray()) {
                for (int i = 0; i < node.size(); i++) {
                    com.fasterxml.jackson.databind.JsonNode elem = node.get(i);
                    if (elem.isArray() && elem.size() > 0) {
                        elem = elem.get(0);
                    }
                    result.add(mapper.treeToValue(elem, MunicipioDTO.class));
                }
            }
            return result;
        }
    }

    /**
     * Este método se ejecuta automáticamente después de que el servicio se crea.
     * Carga los datos del archivo JSON y los organiza en las estructuras de datos correctas.
     */
    @PostConstruct
    public void cargarDatosDesdeJson() {
        try {
            File jsonFile = ResourceUtils.getFile("classpath:data/provincias_y_municipios.json");
            ObjectMapper objectMapper = new ObjectMapper();

            List<ProvinciaConMunicipios> datosCompletos = objectMapper.readValue(jsonFile, new TypeReference<>() {});

            // Guardamos la lista de provincias
            this.provincias = datosCompletos.stream()
                    .map(p -> new ProvinciaDTO(p.getCodigo(), p.getNombre()))
                    .collect(Collectors.toList());

            // Mapa reverso: código de provincia → nombre
            this.provinciaNombrePorCodigo = datosCompletos.stream()
                    .collect(Collectors.toMap(
                            ProvinciaConMunicipios::getCodigo,
                            ProvinciaConMunicipios::getNombre
                    ));

            // Creamos el Map para los municipios, donde la clave es el código de provincia
            this.municipiosPorProvincia = datosCompletos.stream()
                    .filter(p -> p.getMunicipios() != null)
                    .collect(Collectors.toMap(
                            ProvinciaConMunicipios::getCodigo,
                            ProvinciaConMunicipios::getMunicipios
                    ));

            // Mapa reverso: código completo (5 dígitos) → nombre de municipio
            this.municipioNombrePorCodigoCompleto = datosCompletos.stream()
                    .filter(p -> p.getMunicipios() != null)
                    .flatMap(p -> p.getMunicipios().stream())
                    .collect(Collectors.toMap(
                            MunicipioDTO::getCodigo,
                            MunicipioDTO::getNombre,
                            (a, b) -> a
                    ));

            log.info("Cargadas {} provincias y {} municipios desde JSON.", this.provincias.size(), this.municipioNombrePorCodigoCompleto.size());

        } catch (IOException e) {
            log.error("No se pudo cargar el archivo JSON de provincias y municipios", e);
            // En caso de error, inicializamos las listas como vacías para evitar NullPointerExceptions
            this.provincias = Collections.emptyList();
            this.municipiosPorProvincia = Collections.emptyMap();
        }
    }

    public List<ProvinciaDTO> obtenerProvincias() {
        return this.provincias;
    }

    /**
     * Devuelve la lista de municipios para un código de provincia específico.
     * Ahora sí, filtra correctamente.
     */
    public List<MunicipioDTO> obtenerMunicipiosPorProvincia(String codigoProvincia) {
        return this.municipiosPorProvincia.getOrDefault(codigoProvincia, Collections.emptyList());
    }

    public String obtenerNombreProvincia(String codigoProvincia) {
        String nombre = this.provinciaNombrePorCodigo.get(codigoProvincia);
        if (nombre != null) {
            log.debug("UbicacionService: provincia code='{}' → '{}'", codigoProvincia, nombre);
        } else {
            log.warn("UbicacionService: código de provincia no encontrado: '{}'", codigoProvincia);
        }
        return nombre;
    }

    public String obtenerNombreMunicipio(String codigoCompleto) {
        String nombre = this.municipioNombrePorCodigoCompleto.get(codigoCompleto);
        if (nombre != null) {
            log.debug("UbicacionService: municipio code='{}' → '{}'", codigoCompleto, nombre);
        } else {
            log.warn("UbicacionService: código de municipio no encontrado: '{}'", codigoCompleto);
        }
        return nombre;
    }
}