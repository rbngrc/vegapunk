package com.somacyl.vegapunk.domain.model.maquinaria;

import java.util.Objects;
import java.util.UUID;

public class MaquinariaAsignadaId {

    private final UUID value;

    public MaquinariaAsignadaId(UUID value) {
        this.value = Objects.requireNonNull(value);
    }

    public static MaquinariaAsignadaId generate() {
        return new MaquinariaAsignadaId(UUID.randomUUID());
    }

    public static MaquinariaAsignadaId fromString(String id) {
        return new MaquinariaAsignadaId(UUID.fromString(id));
    }

    public UUID getValue() { return value; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MaquinariaAsignadaId that = (MaquinariaAsignadaId) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() { return Objects.hash(value); }

    @Override
    public String toString() { return value.toString(); }
}
