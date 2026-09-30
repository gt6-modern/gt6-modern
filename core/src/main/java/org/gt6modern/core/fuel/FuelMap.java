// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fuel;

import java.util.List;
import java.util.Objects;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.registry.NamespacedId;

/**
 * The static rows of one fuel map. The consuming machine binds its map through
 * the catalog's {@code fuelmap} column (legacy {@code NBT_FUELMAP},
 * MultiTileEntityGeneratorLiquid L82) and matches its tank/inventory contents
 * against these entries (legacy {@code mRecipes.findRecipe(...)} /
 * {@code isRecipeInputEqual}, GeneratorLiquid L135-143).
 */
public final class FuelMap {
    private final FuelMapId id;
    private final List<FuelEntry> entries;

    public FuelMap(FuelMapId id, List<FuelEntry> entries) {
        this.id = Objects.requireNonNull(id, "id");
        this.entries = List.copyOf(entries);
        for (FuelEntry entry : entries) {
            if (!entry.map().equals(id)) {
                throw new IllegalArgumentException("Entry belongs to " + entry.map().id()
                    + ", not " + id.id());
            }
        }
    }

    public FuelMapId id() {
        return id;
    }

    public List<FuelEntry> entries() {
        return entries;
    }

    /** First entry whose fluid input matches the given fluid and fits the offered amount. */
    public FuelEntry find(FluidVolume offered) {
        if (offered == null) return null;
        for (FuelEntry entry : entries) {
            FluidVolume input = entry.inputFluid();
            if (input != null && input.fluidId().equals(offered.fluidId())
                && offered.amountMb() >= input.amountMb()) {
                return entry;
            }
        }
        return null;
    }

    /** First entry whose item input matches the given content id. */
    public FuelEntry find(NamespacedId itemId) {
        if (itemId == null) return null;
        for (FuelEntry entry : entries) {
            if (itemId.equals(entry.inputItemId())) return entry;
        }
        return null;
    }

    /** First entry consuming the given material form (fluidized-bed rows). */
    public FuelEntry find(NamespacedId material, String form) {
        if (material == null || form == null) return null;
        for (FuelEntry entry : entries) {
            if (entry.consumesMaterialForm(material, form)) return entry;
        }
        return null;
    }
}
