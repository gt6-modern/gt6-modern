// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Locale;
import java.util.Objects;
import org.gt6modern.core.energy.CompleteEnergyCatalog;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.recipe.RecipeEnergyBinding;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.registry.NamespacedId;

/** Catalog-derived execution limits shared by every basic-processing machine. */
public record BasicProcessingConfig(
    RecipeMapId recipeMapId,
    EnergyTypeId acceptedEnergyType,
    long minimumInputUnits,
    long recommendedInputUnits,
    long maximumInputUnits,
    long efficiencyBasisPoints,
    int parallelLimit,
    boolean parallelDuration,
    boolean timeUnit
) {
    public static final long FULL_EFFICIENCY = 10_000;

    public BasicProcessingConfig {
        Objects.requireNonNull(recipeMapId, "recipeMapId");
        Objects.requireNonNull(acceptedEnergyType, "acceptedEnergyType");
        if (minimumInputUnits <= 0
            || recommendedInputUnits < minimumInputUnits
            || maximumInputUnits < recommendedInputUnits) {
            throw new IllegalArgumentException("Invalid basic-processing input window");
        }
        if (efficiencyBasisPoints <= 0 || efficiencyBasisPoints > FULL_EFFICIENCY) {
            throw new IllegalArgumentException("Efficiency must be within [1, 10000]");
        }
        if (parallelLimit <= 0) {
            throw new IllegalArgumentException("Parallel limit must be positive");
        }
    }

    public static BasicProcessingConfig fromCatalog(MachineCatalogEntry entry) {
        Objects.requireNonNull(entry, "entry");
        // P12-E09 S4: multiblock processors share the legacy MTE processing model.
        if (entry.family() != MachineFamily.BASIC_PROCESSING
                && entry.family() != MachineFamily.MULTIBLOCK_PROCESSOR) {
            throw new IllegalArgumentException("Not a basic-processing catalog row: " + entry.id());
        }
        if (entry.recipeMapId().isBlank()) {
            throw new IllegalArgumentException("Basic-processing row has no recipe map: " + entry.id());
        }
        NamespacedId catalogMap = NamespacedId.parse(entry.recipeMapId());
        String prefix = RecipeEnergyBinding.CATALOG_RECIPE_MAP_PREFIX;
        if (!catalogMap.path().startsWith(prefix) || catalogMap.path().length() == prefix.length()) {
            throw new IllegalArgumentException(
                "Invalid catalog recipe-map identity: " + entry.recipeMapId()
            );
        }
        String recipeMapPath = catalogMap.path().substring(prefix.length());
        if (recipeMapPath.equals("steamcracking")) {
            recipeMapPath = "steam_cracking";
        } else if (recipeMapPath.equals("cryomixer")) {
            recipeMapPath = "cryo_mixer";
        } else if (recipeMapPath.equals("pressurewasher")) {
            recipeMapPath = "pressure_washer";
        } else if (recipeMapPath.equals("rollbender")) {
            recipeMapPath = "roll_bender";
        } else if (recipeMapPath.equals("rollformer")) {
            recipeMapPath = "roll_former";
        } else if (recipeMapPath.equals("clustermill")) {
            recipeMapPath = "cluster_mill";
        } else if (recipeMapPath.equals("cokeoven")) {
            recipeMapPath = "coke_oven";
        } else if (recipeMapPath.equals("laserengraver")) {
            recipeMapPath = "laser_engraver";
        } else if (recipeMapPath.equals("rollingmill")) {
            recipeMapPath = "rolling_mill";
        } else if (recipeMapPath.equals("crystallisationcrucible")) {
            recipeMapPath = "crystallisation_crucible";
        } else if (recipeMapPath.equals("magneticseparator")) {
            recipeMapPath = "magnetic_separator";
        }
        RecipeMapId recipeMapId = new RecipeMapId(catalogMap.namespace(), recipeMapPath);
        String acceptedSymbol = entry.energyAccepted().trim();
        if (acceptedSymbol.isEmpty()) {
            throw new IllegalArgumentException("Basic-processing row has no accepted energy: " + entry.id());
        }
        EnergyTypeId acceptedType = CompleteEnergyCatalog.loadDefault().entries().stream()
            .filter(family -> family.legacySymbol().equalsIgnoreCase(acceptedSymbol))
            .map(family -> family.id())
            .findFirst()
            .orElseGet(() -> EnergyTypeId.gt6Modern(acceptedSymbol.toLowerCase(Locale.ROOT)));

        long recommended = entry.input();
        if (recommended <= 0) {
            throw new IllegalArgumentException("Basic-processing input must be positive: " + entry.id());
        }
        long maximum = Math.multiplyExact(recommended, 2);
        long efficiency = entry.efficiency() > 0 ? entry.efficiency() : FULL_EFFICIENCY;
        int parallel = entry.parallel() > 0 ? Math.toIntExact(entry.parallel()) : 1;
        boolean duration = entry.parallelDuration().equalsIgnoreCase("T")
            || entry.parallelDuration().equalsIgnoreCase("true");
        return new BasicProcessingConfig(
            recipeMapId,
            acceptedType,
            Math.max(1, recommended / 2),
            recommended,
            maximum,
            efficiency,
            parallel,
            duration,
            acceptedSymbol.equalsIgnoreCase("TU")
        );
    }
}
