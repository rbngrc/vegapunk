package com.somacyl.vegapunk.domain.model.parcela;

import lombok.NonNull;
import lombok.Value;

import java.io.Serializable;
import java.util.UUID;

@Value
public class ParcelaId implements Serializable {

    @NonNull
    UUID value;


    public static ParcelaId generate() {
        return new ParcelaId(UUID.randomUUID());
    }

    public static ParcelaId fromString(String uuid) {
        return new ParcelaId(UUID.fromString(uuid));
    }
}