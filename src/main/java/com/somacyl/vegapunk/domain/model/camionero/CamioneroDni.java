package com.somacyl.vegapunk.domain.model.camionero;

import lombok.NonNull;
import lombok.Value;

@Value
public class CamioneroDni {

    @NonNull
    String value;

    public CamioneroDni(@NonNull String value) {
        if (value.isBlank()) {
            throw new IllegalArgumentException("El DNI no puede estar vacío.");
        }
        this.value = value;
    }
}
