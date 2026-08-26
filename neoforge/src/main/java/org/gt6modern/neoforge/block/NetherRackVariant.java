// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.Objects;
import net.minecraft.util.StringRepresentable;
import org.gt6modern.core.worldgen.NetherRackPayload;

/** Persisted block-state variants for the reviewed Nether surface-rack payloads. */
public enum NetherRackVariant implements StringRepresentable {
    NETHER_QUARTZ_GEM(NetherRackPayload.NETHER_QUARTZ_GEM),
    GLOWSTONE_GEM(NetherRackPayload.GLOWSTONE_GEM),
    ANCIENT_DEBRIS_RAW_ORE(NetherRackPayload.ANCIENT_DEBRIS_RAW_ORE),
    ANCIENT_DEBRIS_ROCK(NetherRackPayload.ANCIENT_DEBRIS_ROCK),
    OBSIDIAN_ROCK(NetherRackPayload.OBSIDIAN_ROCK),
    GLOOMSTONE_GEM(NetherRackPayload.GLOOMSTONE_GEM),
    BASALT_ROCK(NetherRackPayload.BASALT_ROCK),
    BLACKSTONE_ROCK(NetherRackPayload.BLACKSTONE_ROCK),
    FLINT(NetherRackPayload.FLINT),
    EMPTY(NetherRackPayload.EMPTY);

    private final NetherRackPayload payload;

    NetherRackVariant(NetherRackPayload payload) {
        this.payload = payload;
    }

    public NetherRackPayload payload() {
        return payload;
    }

    public static NetherRackVariant fromPayload(NetherRackPayload payload) {
        Objects.requireNonNull(payload, "payload");
        return switch (payload) {
            case NETHER_QUARTZ_GEM -> NETHER_QUARTZ_GEM;
            case GLOWSTONE_GEM -> GLOWSTONE_GEM;
            case ANCIENT_DEBRIS_RAW_ORE -> ANCIENT_DEBRIS_RAW_ORE;
            case ANCIENT_DEBRIS_ROCK -> ANCIENT_DEBRIS_ROCK;
            case OBSIDIAN_ROCK -> OBSIDIAN_ROCK;
            case GLOOMSTONE_GEM -> GLOOMSTONE_GEM;
            case BASALT_ROCK -> BASALT_ROCK;
            case BLACKSTONE_ROCK -> BLACKSTONE_ROCK;
            case FLINT -> FLINT;
            case EMPTY -> EMPTY;
        };
    }

    @Override
    public String getSerializedName() {
        return payload.serializedName();
    }
}
