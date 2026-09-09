package com.somacyl.vegapunk.domain.model.camion;

import lombok.NonNull;
import lombok.Value;

@Value
public class CamionMatricula {

    @NonNull
    String value;

    public CamionMatricula(@NonNull String value) {
        if (value.isBlank()) {
            throw new IllegalArgumentException("La matrícula no puede estar vacía.");
        }
        this.value = value;
    }
}
