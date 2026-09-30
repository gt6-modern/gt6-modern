// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fuel;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.gt6modern.core.fuel.generated.GeneratedReviewedFuelEntries;

/**
 * Registry of the nine fuel maps (legacy {@code gregapi/data/FM.java} L38-47).
 * Static rows come from the reviewed fuel batch (P12-F06 S2,
 * migration/reviewed/batch-021-fuels.json); the furnace map stays row-less
 * because its legacy counterpart derives every entry at runtime from vanilla
 * burn values (RecipeMapFurnaceFuel, 1 Smelt = 5000 GU).
 */
public final class StarterFuelMaps {
    public static final FuelMap FURNACE = new FuelMap(FuelMapId.FURNACE, List.of());
    public static final FuelMap FLUID_BED =
        new FuelMap(FuelMapId.FLUID_BED, GeneratedReviewedFuelEntries.fluidBed());
    public static final FuelMap BURN =
        new FuelMap(FuelMapId.BURN, GeneratedReviewedFuelEntries.burn());
    public static final FuelMap GAS =
        new FuelMap(FuelMapId.GAS, GeneratedReviewedFuelEntries.gas());
    public static final FuelMap HOT =
        new FuelMap(FuelMapId.HOT, GeneratedReviewedFuelEntries.hot());
    public static final FuelMap PLASMA =
        new FuelMap(FuelMapId.PLASMA, GeneratedReviewedFuelEntries.plasma());
    public static final FuelMap ENGINE =
        new FuelMap(FuelMapId.ENGINE, GeneratedReviewedFuelEntries.engine());
    public static final FuelMap TURBINE =
        new FuelMap(FuelMapId.TURBINE, GeneratedReviewedFuelEntries.turbine());
    public static final FuelMap MAGIC =
        new FuelMap(FuelMapId.MAGIC, GeneratedReviewedFuelEntries.magic());

    private static final Map<FuelMapId, FuelMap> MAPS = List.of(
        FURNACE, FLUID_BED, BURN, GAS, HOT, PLASMA, ENGINE, TURBINE, MAGIC
    ).stream().collect(Collectors.toUnmodifiableMap(FuelMap::id, Function.identity()));

    /** The map for a catalog {@code fuelmap} id, or null when the machine has none. */
    public static FuelMap byId(FuelMapId id) {
        return id == null ? null : MAPS.get(id);
    }

    private StarterFuelMaps() {
    }
}
