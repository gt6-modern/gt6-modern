// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fuel;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Registry of the nine fuel maps (legacy {@code gregapi/data/FM.java} L38-47).
 * Static rows are filled by the reviewed fuel batches (P12-F06 S2); the furnace
 * map stays row-less because its legacy counterpart derives every entry at
 * runtime from vanilla burn values (RecipeMapFurnaceFuel, 1 Smelt = 5000 GU).
 */
public final class StarterFuelMaps {
    public static final FuelMap FURNACE = new FuelMap(FuelMapId.FURNACE, List.of());
    public static final FuelMap FLUID_BED = new FuelMap(FuelMapId.FLUID_BED, List.of());
    public static final FuelMap BURN = new FuelMap(FuelMapId.BURN, List.of());
    public static final FuelMap GAS = new FuelMap(FuelMapId.GAS, List.of());
    public static final FuelMap HOT = new FuelMap(FuelMapId.HOT, List.of());
    public static final FuelMap PLASMA = new FuelMap(FuelMapId.PLASMA, List.of());
    public static final FuelMap ENGINE = new FuelMap(FuelMapId.ENGINE, List.of());
    public static final FuelMap TURBINE = new FuelMap(FuelMapId.TURBINE, List.of());
    public static final FuelMap MAGIC = new FuelMap(FuelMapId.MAGIC, List.of());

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
