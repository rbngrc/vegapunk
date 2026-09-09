package com.somacyl.vegapunk.domain.model.transporte;

import lombok.Getter;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Getter
public class Transporte {

    private final Long id;
    private final String parcelaId;
    private String camionMatricula;
    private String camioneroDni;
    private LocalDate fechaCarga;
    private Double toneladasCargadas;
    private String tipoMadera;
    private String destino;
    private Long centroId;
    private boolean eudrCumplimiento;
    private final String codigoTrazabilidad;

    private Transporte(Long id, String parcelaId, String camionMatricula, String camioneroDni,
                       LocalDate fechaCarga, Double toneladasCargadas, String tipoMadera,
                       String destino, Long centroId, boolean eudrCumplimiento, String codigoTrazabilidad) {
        this.id = id;
        this.parcelaId = Objects.requireNonNull(parcelaId);
        this.camionMatricula = Objects.requireNonNull(camionMatricula);
        this.camioneroDni = Objects.requireNonNull(camioneroDni);
        this.fechaCarga = Objects.requireNonNull(fechaCarga);
        this.toneladasCargadas = toneladasCargadas;
        this.tipoMadera = tipoMadera;
        this.destino = destino;
        this.centroId = centroId;
        this.eudrCumplimiento = eudrCumplimiento;
        this.codigoTrazabilidad = Objects.requireNonNull(codigoTrazabilidad);
    }

    public static Transporte crearNuevo(String parcelaId, String camionMatricula, String camioneroDni,
                                        LocalDate fechaCarga, Double toneladasCargadas,
                                        String tipoMadera, String destino, Long centroId) {
        if (parcelaId == null || parcelaId.isBlank()) {
            throw new IllegalArgumentException("La parcela es obligatoria.");
        }
        if (camionMatricula == null || camionMatricula.isBlank()) {
            throw new IllegalArgumentException("El camión es obligatorio.");
        }
        if (camioneroDni == null || camioneroDni.isBlank()) {
            throw new IllegalArgumentException("El camionero es obligatorio.");
        }
        return new Transporte(null, parcelaId, camionMatricula, camioneroDni,
                fechaCarga, toneladasCargadas, tipoMadera, destino, centroId,
                false, UUID.randomUUID().toString());
    }

    public static Transporte reconstruir(Long id, String parcelaId, String camionMatricula,
                                         String camioneroDni, LocalDate fechaCarga,
                                         Double toneladasCargadas, String tipoMadera,
                                         String destino, Long centroId, boolean eudrCumplimiento,
                                         String codigoTrazabilidad) {
        return new Transporte(id, parcelaId, camionMatricula, camioneroDni,
                fechaCarga, toneladasCargadas, tipoMadera, destino, centroId,
                eudrCumplimiento, codigoTrazabilidad);
    }

    public void marcarComoCumplido() {
        this.eudrCumplimiento = true;
    }

    public void marcarComoNoCumplido() {
        this.eudrCumplimiento = false;
    }

    public void actualizarDatos(String camionMatricula, String camioneroDni,
                                LocalDate fechaCarga, Double toneladasCargadas,
                                String tipoMadera, String destino, Long centroId) {
        if (camionMatricula == null || camionMatricula.isBlank()) {
            throw new IllegalArgumentException("El camión es obligatorio.");
        }
        if (camioneroDni == null || camioneroDni.isBlank()) {
            throw new IllegalArgumentException("El camionero es obligatorio.");
        }
        this.camionMatricula = camionMatricula;
        this.camioneroDni = camioneroDni;
        this.fechaCarga = fechaCarga;
        this.toneladasCargadas = toneladasCargadas;
        this.tipoMadera = tipoMadera;
        this.destino = destino;
        this.centroId = centroId;
        this.eudrCumplimiento = false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Transporte that = (Transporte) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
