// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.machine.BasicProcessingConfig;
import org.gt6modern.core.machine.UniversalProcessingPlanner;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.KineticPowerRequirement;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemInput;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.RegistryNames;
import org.junit.jupiter.api.Test;

class UniversalProcessingRecipeManagerTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("juicer");
    private static final MaterialFormVariant ORE = new MaterialFormVariant(
        StarterMaterials.COPPER, StarterMaterialForms.ORE);

    @Test
    void indexResolvesLegacyUnsetChanceToGuaranteedAndKeepsNativeZero() {
        // Real registered starter item fixture (copper ore) fed through the adapter.
        Item copperOre = org.gt6modern.neoforge.registration.Gt6Items.materialFormItems()
            .get(RegistryNames.materialFormItem(ORE)).get();
        var adapter = new ItemStackRecipeAdapter();
        var actualOutput = adapter.toMinecraftOutput(new MaterialFormStack(ORE, 1));
        var adaptedOutput = adapter.toRecipeInput(actualOutput, REGISTRIES).orElseThrow();

        var materialManager = new ProcessingRecipeManager();
        var fluidManager = new FluidProcessingRecipeManager();
        var manager = new UniversalProcessingRecipeManager(materialManager, fluidManager);

        // Legacy recipe with stored 0: legacy-unset -> guaranteed after adaptation.
        var legacy = new ProcessingRecipe(
            RecipeId.gt6Modern("f08/legacy_unset"),
            MAP,
            new MaterialFormStack(ORE, 1),
            List.of(new MaterialFormStack(ORE, 1)),
            16,
            new KineticPowerRequirement(16),
            List.of(RecipeItemInput.of(new MaterialFormStack(ORE, 1))),
            List.of(ProcessingRecipe.UNSET_CHANCE),
            List.of(),
            List.of(),
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16),
            0,
            RecipeFlags.LEGACY_DEFAULTS);

        // Native universal recipe with a distinct input (stick) and stored 0.
        var nativeOutput = stack(adaptedOutput.itemId(), 1);
        var nativeInput = new RecipeIngredient(
            new RecipeItemSelector.Item(NamespacedId.parse("minecraft:stick"), Map.of()), 1);
        var nativeZero = new UniversalProcessingRecipe(
            RecipeId.gt6Modern("f08/native_zero"),
            MAP,
            List.of(nativeInput),
            List.of(nativeOutput),
            List.of(0),
            List.of(),
            List.of(),
            16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16),
            0,
            RecipeFlags.LEGACY_DEFAULTS);

        materialManager.replace(List.of(legacy));
        manager.replace(List.of(nativeZero), REGISTRIES);

        var index = manager.index(REGISTRIES);
        var config = new BasicProcessingConfig(MAP, StarterEnergyTypes.KINETIC_PUSH,
            16, 32, 64, 10000, 4, false, false);
        var fluids = List.<FluidVolume>of();

        // Legacy 0 -> guaranteed: all-miss roll still outputs full count.
        var legacyInput = adapter.toRecipeInput(
            new ItemStack(copperOre, 1), REGISTRIES).orElseThrow();
        var legacyMatch = index.find(MAP, List.of(legacyInput), fluids,
            StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow();
        assertEquals(RecipeId.gt6Modern("f08/legacy_unset"), legacyMatch.recipe().id());
        assertEquals(ProcessingRecipe.FULL_CHANCE,
            legacyMatch.recipe().outputChances().getFirst());
        var legacyPlan = UniversalProcessingPlanner.plan(config,
            legacyMatch.recipe(), List.of(legacyInput), fluids, 1, bound -> 9999).orElseThrow();
        assertEquals(1, legacyPlan.pendingItems().size());
        assertEquals(1, legacyPlan.pendingItems().getFirst().itemCount(),
            "legacy stored 0 must adapt to guaranteed full output");

        // Native 0 -> literal never-produce: even roll 0 produces nothing.
        var nativeInputStack = stack(NamespacedId.parse("minecraft:stick"), 1);
        var nativeMatch = index.find(MAP, List.of(nativeInputStack), fluids,
            StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow();
        assertEquals(RecipeId.gt6Modern("f08/native_zero"), nativeMatch.recipe().id());
        assertEquals(0, nativeMatch.recipe().outputChances().getFirst());
        var nativePlan = UniversalProcessingPlanner.plan(config,
            nativeMatch.recipe(), List.of(nativeInputStack), fluids, 1, bound -> 0).orElseThrow();
        assertTrue(nativePlan.pendingItems().isEmpty(),
            "native zero chance must produce nothing even on roll 0");
    }

    @Test
    void invalidChancesRejectedAndNullDefaultsToGuaranteed() {
        var input = new RecipeIngredient(
            new RecipeItemSelector.Item(NamespacedId.parse("minecraft:stick"), Map.of()), 1);
        var output = stack(NamespacedId.parse("minecraft:apple"), 1);

        assertThrows(IllegalArgumentException.class, () -> new UniversalProcessingRecipe(
            RecipeId.gt6Modern("f08/negative"), MAP, List.of(input), List.of(output),
            List.of(-1), List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            RecipeFlags.LEGACY_DEFAULTS));
        assertThrows(IllegalArgumentException.class, () -> new UniversalProcessingRecipe(
            RecipeId.gt6Modern("f08/over"), MAP, List.of(input), List.of(output),
            List.of(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS + 1), List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            RecipeFlags.LEGACY_DEFAULTS));

        var defaulted = new UniversalProcessingRecipe(
            RecipeId.gt6Modern("f08/null_chances"), MAP, List.of(input), List.of(output),
            null, List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            RecipeFlags.LEGACY_DEFAULTS);
        assertEquals(List.of(ProcessingRecipe.FULL_CHANCE), defaulted.outputChances());
    }

    private static RecipeItemStack stack(NamespacedId id, long count) {
        return new RecipeItemStack(id, count, Set.of(), Map.of(),
            new RecipeComponentPatch(Map.of(), Set.of()), Optional.empty());
    }
}
