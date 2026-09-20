// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineCatalog;

/**
 * Binds a recipe's energy family to its recipe map, mirroring the legacy scheme where the single
 * {@code mEUt} rate is interpreted through the map's {@code mPower} tier and the machine's
 * accepted energy units (legacy {@code NBT_ENERGY_ACCEPTED}).
 *
 * <p>The join table is the generated T127E machine catalog: catalog rows whose
 * {@code recipeMapId} is {@code gt6modern:recipe_map/<map path>} declare which legacy unit codes
 * (RU, KU, EU, HU, …) that map's machines accept. A recipe's {@link EnergyRequirement} family is
 * valid for its map when its legacy unit code appears in that union.</p>
 */
public final class RecipeEnergyBinding {
    /** Prefix of catalog recipe-map identifiers relative to the core {@link RecipeMapId} path. */
    public static final String CATALOG_RECIPE_MAP_PREFIX = "recipe_map/";

    private static final Map<EnergyTypeId, String> LEGACY_UNIT_CODES = buildLegacyUnitCodes();

    private RecipeEnergyBinding() {
    }

    /** The legacy unit code carried by a core energy family, if it has one yet. */
    public static Optional<String> legacyUnitCode(EnergyTypeId energyType) {
        Objects.requireNonNull(energyType, "energyType");
        return Optional.ofNullable(LEGACY_UNIT_CODES.get(energyType));
    }

    /**
     * All legacy unit codes accepted by machines serving {@code recipeMapId}; empty when the
     * catalog has no machine rows for the map (nothing to join against).
     */
    public static Set<String> acceptedLegacyUnitCodes(MachineCatalog catalog, RecipeMapId recipeMapId) {
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(recipeMapId, "recipeMapId");
        String catalogPath = recipeMapId.equals(StarterRecipeMaps.COKE_OVEN)
            ? "cokeoven" : recipeMapId.value().path();
        String catalogMapId = recipeMapId.value().namespace() + ":" + CATALOG_RECIPE_MAP_PREFIX
            + catalogPath;
        Set<String> codes = new TreeSet<>();
        catalog.entries().forEach(entry -> {
            if (catalogMapId.equals(entry.recipeMapId()) && !entry.energyAccepted().isBlank()) {
                codes.add(entry.energyAccepted());
            }
        });
        return codes;
    }

    /**
     * True when the recipe's energy family is accepted by its map's machines. Maps without
     * catalog rows cannot be validated and pass; families without a known legacy unit code are
     * rejected (fail closed) rather than silently bound, because an unmapped family can never
     * be proven acceptable against the catalog's unit-code join. A zero-rate requirement draws
     * no machine energy (the legacy {@code mEUt = 0} rows whose process energy arrives through
     * consumed fluids), so it is accepted regardless of family.
     */
    public static boolean isEnergyTypeAccepted(MachineCatalog catalog, ProcessingRecipe recipe) {
        Objects.requireNonNull(recipe, "recipe");
        return isEnergyTypeAccepted(catalog, recipe.recipeMapId(), recipe.energy());
    }

    /** Applies the same machine-catalog unit-code join to a fluid-only recipe. */
    public static boolean isEnergyTypeAccepted(
        MachineCatalog catalog, FluidProcessingRecipe recipe
    ) {
        Objects.requireNonNull(recipe, "recipe");
        return isEnergyTypeAccepted(catalog, recipe.recipeMapId(), recipe.requiredEnergy());
    }

    private static boolean isEnergyTypeAccepted(
        MachineCatalog catalog, RecipeMapId recipeMapId, EnergyRequirement energy
    ) {
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(recipeMapId, "recipeMapId");
        Objects.requireNonNull(energy, "energy");
        if (energy.unitsPerTick() == 0) {
            return true;
        }
        Set<String> accepted = acceptedLegacyUnitCodes(catalog, recipeMapId);
        if (accepted.isEmpty()) {
            return true;
        }
        return legacyUnitCode(energy.energyType())
            .map(accepted::contains)
            .orElse(false);
    }

    private static Map<EnergyTypeId, String> buildLegacyUnitCodes() {
        Map<EnergyTypeId, String> codes = new HashMap<>();
        codes.put(StarterEnergyTypes.KINETIC_ROTATION, "RU");
        codes.put(StarterEnergyTypes.KINETIC_PUSH, "KU");
        codes.put(StarterEnergyTypes.ELECTRICITY, "EU");
        codes.put(StarterEnergyTypes.HEAT, "HU");
        codes.put(StarterEnergyTypes.CRYO, "CU");
        return Map.copyOf(codes);
    }
}
