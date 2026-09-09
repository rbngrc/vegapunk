package com.somacyl.vegapunk.domain.model.parcela;

import lombok.Getter;
import java.time.LocalDate;
import java.util.Objects;

@Getter
public class Parcela {

    private final ParcelaId id;
    private String nombre;
    private Geolocalizacion geolocalizacion;
    private String referenciaCatastral;
    private Double areaMetrosCuadrados;
    private String municipio;
    private String provincia;

    private Boolean deforestacionOk;
    private Boolean produccionLegalOk;
    private Boolean certificacionPefc;
    private String codigoCertificacionPefc;
    private LocalDate fechaAuditoriaPefc;
    private LocalDate fechaVencimientoPefc;
    private Boolean certificacionSure;
    private String codigoCertificacionSure;
    private LocalDate fechaAuditoriaSure;
    private LocalDate fechaVencimientoSure;

    private Parcela(ParcelaId id, String nombre, Geolocalizacion geolocalizacion, String referenciaCatastral, Double areaMetrosCuadrados,
                   String municipio, String provincia,
                   Boolean deforestacionOk, Boolean produccionLegalOk,
                   Boolean certificacionPefc, String codigoCertificacionPefc, LocalDate fechaAuditoriaPefc, LocalDate fechaVencimientoPefc,
                   Boolean certificacionSure, String codigoCertificacionSure, LocalDate fechaAuditoriaSure, LocalDate fechaVencimientoSure) {
        this.id = Objects.requireNonNull(id);
        this.nombre = Objects.requireNonNull(nombre);
        this.geolocalizacion = geolocalizacion;
        this.referenciaCatastral = referenciaCatastral;
        this.municipio = municipio;
        this.provincia = provincia;

        if (areaMetrosCuadrados != null && areaMetrosCuadrados < 0) {
            throw new IllegalArgumentException("El área no puede ser negativa.");
        }
        this.areaMetrosCuadrados = areaMetrosCuadrados;
        this.deforestacionOk = deforestacionOk;
        this.produccionLegalOk = produccionLegalOk;
        this.certificacionPefc = certificacionPefc;
        this.codigoCertificacionPefc = codigoCertificacionPefc;
        this.fechaAuditoriaPefc = fechaAuditoriaPefc;
        this.fechaVencimientoPefc = fechaVencimientoPefc;
        this.certificacionSure = certificacionSure;
        this.codigoCertificacionSure = codigoCertificacionSure;
        this.fechaAuditoriaSure = fechaAuditoriaSure;
        this.fechaVencimientoSure = fechaVencimientoSure;
    }

    public static Parcela crearNueva(String nombre, Geolocalizacion geolocalizacion) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la parcela es obligatorio.");
        }
        return new Parcela(ParcelaId.generate(), nombre, geolocalizacion, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null);
    }

    public static Parcela importarDeCatastro(String referenciaCatastral, Double area, Geolocalizacion geolocalizacion) {
        if (referenciaCatastral == null || referenciaCatastral.isBlank()) {
            throw new IllegalArgumentException("La referencia catastral es obligatoria para la importación.");
        }
        return new Parcela(ParcelaId.generate(), referenciaCatastral, geolocalizacion, referenciaCatastral, area,
                null, null, null, null, null, null, null, null, null, null, null, null);
    }

    public static Parcela reconstruir(ParcelaId id, String nombre, Geolocalizacion geolocalizacion, String referenciaCatastral, Double areaMetrosCuadrados,
                                      String municipio, String provincia,
                                      Boolean deforestacionOk, Boolean produccionLegalOk,
                                      Boolean certificacionPefc, String codigoCertificacionPefc, LocalDate fechaAuditoriaPefc, LocalDate fechaVencimientoPefc,
                                      Boolean certificacionSure, String codigoCertificacionSure, LocalDate fechaAuditoriaSure, LocalDate fechaVencimientoSure) {
        return new Parcela(id, nombre, geolocalizacion, referenciaCatastral, areaMetrosCuadrados,
                municipio, provincia,
                deforestacionOk, produccionLegalOk,
                certificacionPefc, codigoCertificacionPefc, fechaAuditoriaPefc, fechaVencimientoPefc,
                certificacionSure, codigoCertificacionSure, fechaAuditoriaSure, fechaVencimientoSure);
    }

    // --- MÉTODOS DE NEGOCIO ---

    public void cambiarNombre(String nuevoNombre) {
        if (nuevoNombre == null || nuevoNombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nuevo nombre de la parcela no puede estar vacío.");
        }
        this.nombre = nuevoNombre;
    }

    public void actualizarDatosBasicos(String referenciaCatastral, String municipio, String provincia) {
        this.referenciaCatastral = referenciaCatastral;
        this.municipio = municipio;
        this.provincia = provincia;
    }

    public void actualizarReferenciaCatastral(String referenciaCatastral) {
        this.referenciaCatastral = referenciaCatastral;
    }

    public void actualizarGeolocalizacion(Geolocalizacion nuevaGeolocalizacion) {
        if (this.geolocalizacion != null) {
            throw new IllegalStateException("La geolocalización de una parcela no se puede modificar una vez establecida.");
        }
        this.geolocalizacion = Objects.requireNonNull(nuevaGeolocalizacion);
    }

    public void actualizarCertificaciones(Boolean deforestacionOk, Boolean produccionLegalOk,
                                         Boolean certificacionPefc, String codigoCertificacionPefc, LocalDate fechaAuditoriaPefc, LocalDate fechaVencimientoPefc,
                                         Boolean certificacionSure, String codigoCertificacionSure, LocalDate fechaAuditoriaSure, LocalDate fechaVencimientoSure) {
        this.deforestacionOk = deforestacionOk;
        this.produccionLegalOk = produccionLegalOk;
        this.certificacionPefc = certificacionPefc;
        this.codigoCertificacionPefc = codigoCertificacionPefc;
        this.fechaAuditoriaPefc = fechaAuditoriaPefc;
        this.fechaVencimientoPefc = fechaVencimientoPefc;
        this.certificacionSure = certificacionSure;
        this.codigoCertificacionSure = codigoCertificacionSure;
        this.fechaAuditoriaSure = fechaAuditoriaSure;
        this.fechaVencimientoSure = fechaVencimientoSure;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Parcela parcela = (Parcela) o;
        return Objects.equals(id, parcela.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
