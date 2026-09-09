package com.somacyl.vegapunk.domain.model.personal;

import java.util.Objects;
import java.util.UUID;

public class PersonalAsignadoId {

    private final UUID value;

    public PersonalAsignadoId(UUID value) {
        this.value = Objects.requireNonNull(value);
    }

    public static PersonalAsignadoId generate() {
        return new PersonalAsignadoId(UUID.randomUUID());
    }

    public static PersonalAsignadoId fromString(String id) {
        return new PersonalAsignadoId(UUID.fromString(id));
    }

    public UUID getValue() { return value; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PersonalAsignadoId that = (PersonalAsignadoId) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() { return Objects.hash(value); }

    @Override
    public String toString() { return value.toString(); }
}
