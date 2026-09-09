package com.somacyl.vegapunk.domain.model.lote;

import lombok.NonNull;
import lombok.Value;

import java.io.Serializable;
import java.util.UUID;

@Value
public class LoteId implements Serializable {

    @NonNull
    UUID value;

    public static LoteId generate() {
        return new LoteId(UUID.randomUUID());
    }

    public static LoteId fromString(String uuid) {
        return new LoteId(UUID.fromString(uuid));
    }
}
