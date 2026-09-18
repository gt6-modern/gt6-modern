// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.NativeRecipeEdits;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/** Actual transaction boundary between staged universal domains and native recipes. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class NativeManagedDomainGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String DOMAIN = "test_f08_native_managed_domain";
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("native_domain_fixture");
    private static boolean registered;

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void secondGenerationReplacesAndEmptyGenerationClearsTheManagedDomain(
            GameTestHelper helper) {
        ensureRegistered();
        var level = helper.getLevel();
        var universal = UniversalProcessingRecipeManager.instance();
        var registries = level.registryAccess();
        var input = input(registries);

        NativeRecipeEdits.apply(level.getRecipeManager(), level,
            List.of(editor -> editor.stageReloadingDomain(DOMAIN,
                List.of(recipe("native_generation_one")))));
        expect(universal, registries, input, "native_generation_one");

        NativeRecipeEdits.apply(level.getRecipeManager(), level,
            List.of(editor -> editor.stageReloadingDomain(DOMAIN,
                List.of(recipe("native_generation_two")))));
        expect(universal, registries, input, "native_generation_two");

        NativeRecipeEdits.apply(level.getRecipeManager(), level,
            List.of(editor -> editor.stageReloadingDomain(DOMAIN, List.of())));
        if (universal.index(registries).findManual(MAP, List.of(input), List.of(), 16)
                .isPresent()) {
            throw new GameTestAssertException("empty managed generation retained a stale recipe");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void laterOperationFailurePublishesNeitherNativeNorManagedChanges(
            GameTestHelper helper) {
        ensureRegistered();
        var level = helper.getLevel();
        var universal = UniversalProcessingRecipeManager.instance();
        var registries = level.registryAccess();
        var input = input(registries);
        universal.replaceReloadingDomains(
            Map.of(DOMAIN, List.of(recipe("native_failure_old"))), registries);

        var grid = CraftingInput.of(1, 1, List.of(new ItemStack(Items.OAK_LOG)));
        var before = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
            .orElseThrow(() -> new GameTestAssertException("oak-log control recipe is missing"));
        try {
            NativeRecipeEdits.apply(level.getRecipeManager(), level, List.of(
                editor -> {
                    editor.removeCrafting(grid);
                    editor.stageReloadingDomain(
                        DOMAIN, List.of(recipe("native_failure_new")));
                },
                editor -> { throw new IllegalStateException("controlled late operation"); }
            ));
            throw new GameTestAssertException("controlled late operation did not fail");
        } catch (IllegalStateException expected) {
            if (!expected.getMessage().equals("controlled late operation")) throw expected;
        }
        var after = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
            .orElseThrow(() -> new GameTestAssertException(
                "failed transaction removed the oak-log control recipe"));
        if (!after.id().equals(before.id())) {
            throw new GameTestAssertException("failed transaction replaced native recipes");
        }
        expect(universal, registries, input, "native_failure_old");
        helper.succeed();
    }

    private static synchronized void ensureRegistered() {
        if (registered) return;
        UniversalProcessingRecipeManager.registerReloadingDomain(DOMAIN, ignored -> List.of());
        registered = true;
    }

    private static RecipeItemStack input(net.minecraft.core.HolderLookup.Provider registries) {
        return new ItemStackRecipeAdapter().toRecipeInput(new ItemStack(Items.APPLE), registries)
            .orElseThrow();
    }

    private static void expect(UniversalProcessingRecipeManager manager,
            net.minecraft.core.HolderLookup.Provider registries, RecipeItemStack input,
            String expectedId) {
        var match = manager.index(registries).findManual(MAP, List.of(input), List.of(), 16)
            .orElseThrow(() -> new GameTestAssertException(
                "managed-domain recipe was not published: " + expectedId));
        if (!match.recipe().id().equals(RecipeId.gt6Modern(expectedId))) {
            throw new GameTestAssertException(
                "managed-domain recipe was " + match.recipe().id() + ", expected " + expectedId);
        }
    }

    private static UniversalProcessingRecipe recipe(String id) {
        var input = new RecipeIngredient(new RecipeItemSelector.Item(
            NamespacedId.parse("minecraft:apple"), Map.of()), 1);
        var output = new RecipeItemStack(NamespacedId.parse("minecraft:paper"), 1,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        return new UniversalProcessingRecipe(
            RecipeId.gt6Modern(id), MAP, List.of(input), List.of(output), List.of(10_000),
            List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0,
            RecipeFlags.LEGACY_DEFAULTS);
    }
}
