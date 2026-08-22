// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class RecipeEnergyBindingTest {
    @Test
    void coreEnergyFamiliesCarryLegacyUnitCodes() {
        assertEquals(Optional.of("RU"),
            RecipeEnergyBinding.legacyUnitCode(StarterEnergyTypes.KINETIC_ROTATION));
        assertEquals(Optional.of("KU"),
            RecipeEnergyBinding.legacyUnitCode(StarterEnergyTypes.KINETIC_PUSH));
        assertEquals(Optional.of("EU"),
            RecipeEnergyBinding.legacyUnitCode(StarterEnergyTypes.ELECTRICITY));
        assertEquals(Optional.of("HU"),
            RecipeEnergyBinding.legacyUnitCode(StarterEnergyTypes.HEAT));
    }

    @Test
    void catalogJoinResolvesAcceptedUnitCodesPerMap() {
        MachineCatalog catalog = MachineCatalog.loadDefault();

        assertEquals(
            new java.util.TreeSet<>(List.of("KU", "RU")),
            RecipeEnergyBinding.acceptedLegacyUnitCodes(catalog, StarterRecipeMaps.CRUSHER)
        );
        // Maps without catalog rows have nothing to join against.
        assertTrue(RecipeEnergyBinding.acceptedLegacyUnitCodes(
            catalog, RecipeMapId.gt6Modern("other")).isEmpty());
    }

    @Test
    void recipeEnergyFamilyMustBeAcceptedByItsMap() {
        MachineCatalog catalog = MachineCatalog.loadDefault();

        // Crusher machines accept RU and KU: the kinetic-push Crusher recipe binds.
        assertTrue(RecipeEnergyBinding.isEnergyTypeAccepted(catalog, crusherRecipe(
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16))));
        // Mixer machines accept RU and EU but not KU.
        assertFalse(RecipeEnergyBinding.isEnergyTypeAccepted(catalog, mixerRecipe(
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16))));
        assertTrue(RecipeEnergyBinding.isEnergyTypeAccepted(catalog, mixerRecipe(
            new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, 16))));
        // A map without catalog rows cannot be validated and passes.
        assertTrue(RecipeEnergyBinding.isEnergyTypeAccepted(catalog, otherMapRecipe(
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16))));
    }

    @Test
    void zeroRateLegacyRecipesDrawNoMachineEnergyAndBypassTheFamilyJoin() {
        MachineCatalog catalog = MachineCatalog.loadDefault();

        // Autoclave machines accept only TU in the T127E catalog, so a positive electricity
        // rate cannot bind...
        assertFalse(RecipeEnergyBinding.isEnergyTypeAccepted(catalog, itemRecipe(
            StarterRecipeMaps.AUTOCLAVE,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16))));
        // ...but the legacy mEUt = 0 Autoclave rows draw their process energy from the
        // consumed steam fluid, not the machine network, and pass regardless of family.
        assertTrue(RecipeEnergyBinding.isEnergyTypeAccepted(catalog, itemRecipe(
            StarterRecipeMaps.AUTOCLAVE,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0))));
    }

    private static ProcessingRecipe crusherRecipe(EnergyRequirement energy) {
        return itemRecipe(StarterRecipeMaps.CRUSHER, energy);
    }

    private static ProcessingRecipe mixerRecipe(EnergyRequirement energy) {
        return itemRecipe(StarterRecipeMaps.MIXER, energy);
    }

    private static ProcessingRecipe otherMapRecipe(EnergyRequirement energy) {
        return itemRecipe(RecipeMapId.gt6Modern("other"), energy);
    }

    private static ProcessingRecipe itemRecipe(RecipeMapId map, EnergyRequirement energy) {
        MaterialFormStack input = new MaterialFormStack(
            new MaterialFormVariant(StarterMaterials.IRON, StarterMaterialForms.ORE), 1
        );
        return ProcessingRecipe.generalized(
            RecipeId.gt6Modern("binding/" + map.value().path()),
            map,
            List.of(RecipeItemInput.of(input)),
            List.of(new MaterialFormStack(
                new MaterialFormVariant(StarterMaterials.IRON, StarterMaterialForms.DUST), 2
            )),
            List.of(ProcessingRecipe.FULL_CHANCE),
            List.of(),
            List.of(),
            128,
            energy,
            0,
            RecipeFlags.LEGACY_DEFAULTS
        );
    }
}
