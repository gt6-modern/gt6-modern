// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.Objects;
import net.minecraft.util.StringRepresentable;
import org.gt6modern.core.worldgen.SurfaceRockPayload;

/** Persisted block-state variants for the reviewed Overworld surface-rock payloads. */
public enum SurfaceRockVariant implements StringRepresentable {
    STONE_ROCK(SurfaceRockPayload.STONE_ROCK),
    FLINT(SurfaceRockPayload.FLINT),
    METEORIC_IRON_ROCK(SurfaceRockPayload.METEORIC_IRON_ROCK),
    METEORIC_IRON_RAW_ORE(SurfaceRockPayload.METEORIC_IRON_RAW_ORE);

    private final SurfaceRockPayload payload;

    SurfaceRockVariant(SurfaceRockPayload payload) {
        this.payload = payload;
    }

    public SurfaceRockPayload payload() {
        return payload;
    }

    public static SurfaceRockVariant fromPayload(SurfaceRockPayload payload) {
        Objects.requireNonNull(payload, "payload");
        return switch (payload) {
            case STONE_ROCK -> STONE_ROCK;
            case FLINT -> FLINT;
            case METEORIC_IRON_ROCK -> METEORIC_IRON_ROCK;
            case METEORIC_IRON_RAW_ORE -> METEORIC_IRON_RAW_ORE;
        };
    }

    @Override
    public String getSerializedName() {
        return payload.serializedName();
    }
}
