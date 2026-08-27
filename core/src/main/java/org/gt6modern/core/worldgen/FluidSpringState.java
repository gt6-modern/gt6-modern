// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Objects;
import java.util.function.IntSupplier;
import org.gt6modern.core.fluid.FluidId;

/** Minecraft-free state of one legacy {@code MultiTileEntityFluidSpring}. */
public final class FluidSpringState {
    public static final int SCHEMA_VERSION = 1;
    private final FluidSpringDefinition definition;
    private boolean active;

    public FluidSpringState(FluidSpringDefinition definition) {
        this.definition = Objects.requireNonNull(definition, "definition");
    }

    public FluidSpringDefinition definition() { return definition; }
    public boolean active() { return active; }

    /** Legacy L86-92 decision: activation is checked only at time % 20 == 1. */
    public boolean tick(long gameTime, boolean aboveIsLiquid, IntSupplier roll) {
        Objects.requireNonNull(roll, "roll");
        if (!active) {
            if (gameTime % 20 != 1 || aboveIsLiquid) return false;
            active = true;
            return true; // Activation immediately attempts the first production.
        }
        return roll.getAsInt() == 0;
    }

    public Snapshot snapshot() {
        return new Snapshot(SCHEMA_VERSION, definition.springId(), definition.springFluid(),
            definition.springFluidAmountMb(), active);
    }

    /** Validates every field before mutating this object (fail-closed load). */
    public void load(Snapshot snapshot, List<FluidSpringDefinition> catalog) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(catalog, "catalog");
        if (snapshot.schemaVersion() != SCHEMA_VERSION || snapshot.springId() == null
                || snapshot.fluidId() == null || snapshot.payloadMb() <= 0) {
            throw new IllegalArgumentException("Invalid fluid spring snapshot");
        }
        FluidSpringDefinition resolved = catalog.stream()
            .filter(entry -> entry.springId().equals(snapshot.springId()))
            .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown fluid spring id"));
        if (!resolved.springFluid().equals(snapshot.fluidId())
                || resolved.springFluidAmountMb() != snapshot.payloadMb()) {
            throw new IllegalArgumentException("Mismatched fluid spring snapshot");
        }
        if (!resolved.springId().equals(definition.springId())) {
            throw new IllegalArgumentException("Cross-spring snapshot");
        }
        active = snapshot.active();
    }

    public record Snapshot(int schemaVersion, String springId, FluidId fluidId, long payloadMb,
                           boolean active) { }
}
