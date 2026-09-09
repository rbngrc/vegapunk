package com.somacyl.vegapunk.domain.model.camion;

import lombok.Getter;

import java.util.Objects;

@Getter
public class Camion {

    private final CamionMatricula matricula;
    private String marca;
    private String modelo;
    private Double capacidadToneladas;
    private Double tara;
    private boolean activo;

    private Camion(CamionMatricula matricula, String marca, String modelo,
                   Double capacidadToneladas, Double tara, boolean activo) {
        this.matricula = Objects.requireNonNull(matricula);
        this.marca = Objects.requireNonNull(marca);
        this.modelo = Objects.requireNonNull(modelo);
        this.capacidadToneladas = capacidadToneladas;
        this.tara = tara;
        this.activo = activo;
    }

    public static Camion crearNuevo(String matricula, String marca, String modelo,
                                    Double capacidadToneladas, Double tara) {
        if (marca == null || marca.isBlank()) {
            throw new IllegalArgumentException("La marca es obligatoria.");
        }
        if (modelo == null || modelo.isBlank()) {
            throw new IllegalArgumentException("El modelo es obligatorio.");
        }
        return new Camion(new CamionMatricula(matricula), marca, modelo,
                capacidadToneladas, tara, true);
    }

    public static Camion reconstruir(CamionMatricula matricula, String marca, String modelo,
                                     Double capacidadToneladas, Double tara, boolean activo) {
        return new Camion(matricula, marca, modelo, capacidadToneladas, tara, activo);
    }

    public void desactivar() {
        this.activo = false;
    }

    public void activar() {
        this.activo = true;
    }

    public void actualizarDatos(String marca, String modelo,
                                Double capacidadToneladas, Double tara) {
        if (marca == null || marca.isBlank()) {
            throw new IllegalArgumentException("La marca es obligatoria.");
        }
        if (modelo == null || modelo.isBlank()) {
            throw new IllegalArgumentException("El modelo es obligatorio.");
        }
        this.marca = marca;
        this.modelo = modelo;
        this.capacidadToneladas = capacidadToneladas;
        this.tara = tara;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Camion camion = (Camion) o;
        return Objects.equals(matricula, camion.matricula);
    }

    @Override
    public int hashCode() {
        return Objects.hash(matricula);
    }
}
