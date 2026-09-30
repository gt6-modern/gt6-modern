// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fuel;

import java.util.Objects;
import org.gt6modern.core.registry.NamespacedId;

/**
 * One of the nine legacy fuel maps (pinned 3703e403, {@code gregapi/data/FM.java}
 * L38-47). Every map is a {@code RecipeMapFuel}; the furnace map additionally
 * derives entries dynamically from vanilla burn values (RecipeMapFurnaceFuel
 * "1 Smelt = 5000 GU"), so it holds no static rows here.
 */
public record FuelMapId(NamespacedId id) {
    public FuelMapId {
        Objects.requireNonNull(id, "id");
    }

    public static final FuelMapId FURNACE = of("furnace");
    public static final FuelMapId FLUID_BED = of("fluid_bed");
    public static final FuelMapId BURN = of("burn");
    public static final FuelMapId GAS = of("gas");
    public static final FuelMapId HOT = of("hot");
    public static final FuelMapId PLASMA = of("plasma");
    public static final FuelMapId ENGINE = of("engine");
    public static final FuelMapId TURBINE = of("turbine");
    public static final FuelMapId MAGIC = of("magic");

    private static FuelMapId of(String path) {
        return new FuelMapId(new NamespacedId("gt6modern", "fuel/" + path));
    }
}
