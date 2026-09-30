// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fuel;

import java.util.List;
import java.util.Objects;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.registry.NamespacedId;

/**
 * One static fuel-map entry: a unit of input burns for {@code burnDurationTicks}
 * at {@code burnRatePerTick}, producing the listed by-products.
 *
 * <p>Legacy semantics carried over (pinned 3703e403): the rate is the signed
 * {@code mEUt} of the fuel recipe — negative means net generation, which is the
 * normal case ({@code FM.Burn.addRecipe0(T, -16, 48, Glue 1L, CO2 1L)} burns one
 * litre of glue for 48 ticks at 16 EU/t). The absolute per-input yield is
 * {@code |mEUt * mDuration|} (Recipe.getAbsoluteTotalPower, L723-725); the
 * consuming machine re-derives it and scales by its own efficiency
 * (MultiTileEntityGeneratorLiquid L140-143: {@code units(absolutePower, 10000,
 * mEfficiency)} — 10000 is the 100% chance basis of {@code RecipeMapFuel.addFuel}).
 * The {@code aFuelValueInEU} form of {@code addFuel} parks the value in the
 * recipe's special-value slot with zero duration and rate, which no static
 * consumer reads; those rows are represented here by their effective
 * rate/duration equivalents instead.</p>
 *
 * <p>An entry needs at least one input: a fluid volume (every Loader_Fuels
 * fluid row), a material form pair (the fluidized-bed rows take one dust of a
 * material plus calcite water), or a direct item id (kept for non-material
 * fuel rows). Item outputs are material form stacks with counts; the
 * fluidized-bed ash rows are the users.</p>
 */
public record FuelEntry(
    FuelMapId map,
    NamespacedId inputItemId,
    NamespacedId inputMaterial,
    String inputForm,
    FluidVolume inputFluid,
    long burnRatePerTick,
    long burnDurationTicks,
    List<FluidVolume> fluidOutputs,
    List<ItemYield> itemOutputs
) {
    /** One item output row of a fuel entry: a material form stack with a count. */
    public record ItemYield(NamespacedId material, String form, long count) {
        public ItemYield {
            Objects.requireNonNull(material, "material");
            if (form == null || form.isBlank()) {
                throw new IllegalArgumentException("Item yield form must be present");
            }
            if (count <= 0) throw new IllegalArgumentException("Item yield count must be positive: " + count);
        }
    }

    public FuelEntry {
        Objects.requireNonNull(map, "map");
        Objects.requireNonNull(fluidOutputs, "fluidOutputs");
        Objects.requireNonNull(itemOutputs, "itemOutputs");
        boolean hasMaterialInput = inputMaterial != null;
        if (hasMaterialInput != (inputForm != null)) {
            throw new IllegalArgumentException(
                "Fuel entry material and form inputs must come in pairs: " + map.id());
        }
        if (inputItemId == null && inputFluid == null && !hasMaterialInput) {
            throw new IllegalArgumentException("Fuel entry needs an item or fluid input: " + map.id());
        }
        if (burnRatePerTick > 0) {
            throw new IllegalArgumentException("Fuel rate is generation semantics and must not be positive: "
                + burnRatePerTick + " in " + map.id());
        }
        if (burnDurationTicks <= 0) {
            throw new IllegalArgumentException("Burn duration must be positive: " + burnDurationTicks
                + " in " + map.id());
        }
        fluidOutputs = List.copyOf(fluidOutputs);
        itemOutputs = List.copyOf(itemOutputs);
    }

    /** Legacy {@code getAbsoluteTotalPower()}: the total EU yield of one input unit. */
    public long absoluteFuelValue() {
        return Math.abs(burnRatePerTick * burnDurationTicks);
    }

    /** True when this entry consumes the given material form (fluidized-bed rows). */
    public boolean consumesMaterialForm(NamespacedId material, String form) {
        return material != null && material.equals(inputMaterial)
            && form != null && form.equals(inputForm);
    }
}
