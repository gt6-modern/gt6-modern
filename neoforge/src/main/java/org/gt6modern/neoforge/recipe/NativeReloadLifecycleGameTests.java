// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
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

/** Same-manager data reload and ServerStarted de-duplication boundary. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class NativeReloadLifecycleGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String DOMAIN = "test_f08_native_reload_generation";
    private static final ResourceLocation SOURCE_ID = ResourceLocation.fromNamespaceAndPath(
        "gt6modern", "test/native_reload_source");
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("native_reload_fixture");
    private static final AtomicInteger SOURCE_COUNT = new AtomicInteger(4);
    private static final AtomicInteger EXECUTIONS = new AtomicInteger();
    private static boolean registered;

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void tagsReloadsTheSameManagerButServerStartedStillDeduplicates(
            GameTestHelper helper) {
        ensureRegistered();
        var level = helper.getLevel();
        var server = level.getServer();
        var manager = level.getRecipeManager();
        var baseline = NativeRecipeEdits.reloadingSourceSnapshot(manager).stream()
            .filter(holder -> !holder.id().equals(SOURCE_ID)).toList();

        installFreshSource(manager, baseline, 4);
        NativeRecipeEditBootstrap.publishTagsUpdated(server);
        expectGeneration(level, 4, 2, 6);
        expectCherryWoodGeneration(level, 2, 6);

        NativeRecipeEditBootstrap.publishTagsUpdated(server);
        expectGeneration(level, 4, 2, 6);
        expectCherryWoodGeneration(level, 2, 6);

        installFreshSource(manager, baseline, 6);
        NativeRecipeEditBootstrap.publishTagsUpdated(server);
        expectGeneration(level, 6, 3, 9);
        expectCherryWoodGeneration(level, 2, 6);

        int beforeServerStarted = EXECUTIONS.get();
        NativeRecipeEditBootstrap.publishServerStarted(server);
        if (EXECUTIONS.get() != beforeServerStarted) {
            throw new GameTestAssertException(
                "ServerStarted re-applied native edits to its already-published manager");
        }
        helper.succeed();
    }

    private static synchronized void ensureRegistered() {
        if (registered) return;
        UniversalProcessingRecipeManager.registerReloadingDomain(DOMAIN, ignored -> List.of());
        NativeRecipeEdits.registerDomain(DOMAIN, 10_000, () -> List.of(editor -> {
            var grid = CraftingInput.of(1, 1, List.of(new ItemStack(Items.BARRIER)));
            var source = editor.craftingResult(grid).orElseThrow(() ->
                new IllegalStateException("fresh source recipe was not visible to native edits"));
            int sourceCount = source.getCount();
            editor.removeCrafting(grid);
            editor.put(sourceHolder(sourceCount / 2));
            editor.stageReloadingDomain(DOMAIN,
                List.of(managedRecipe(sourceCount * 3 / 2)));
            SOURCE_COUNT.set(sourceCount);
            EXECUTIONS.incrementAndGet();
        }));
        registered = true;
    }

    private static void installFreshSource(net.minecraft.world.item.crafting.RecipeManager manager,
            List<RecipeHolder<?>> baseline, int sourceCount) {
        var fresh = new ArrayList<RecipeHolder<?>>(baseline);
        fresh.add(sourceHolder(sourceCount));
        manager.replaceRecipes(fresh);
    }

    private static void expectGeneration(net.minecraft.server.level.ServerLevel level,
            int sourceCount, int nativeCount, int sawCount) {
        if (SOURCE_COUNT.get() != sourceCount) {
            throw new GameTestAssertException("native edit read a stale source generation");
        }
        var holder = level.getRecipeManager().getRecipes().stream()
            .filter(candidate -> candidate.id().equals(SOURCE_ID)).findFirst()
            .orElseThrow(() -> new GameTestAssertException(
                "native edit did not publish its replacement holder"));
        if (!(holder.value() instanceof SourceCraftingRecipe recipe)
                || recipe.result().getCount() != nativeCount) {
            throw new GameTestAssertException("native replacement used the wrong source count");
        }
        var registries = level.registryAccess();
        var barrier = new ItemStackRecipeAdapter().toRecipeInput(
            new ItemStack(Items.BARRIER), registries).orElseThrow();
        var match = UniversalProcessingRecipeManager.instance().index(registries).findManual(
            MAP, List.of(barrier), List.of(), 16).orElseThrow(() ->
                new GameTestAssertException("managed sawing generation was not published"));
        if (match.recipe().itemOutputs().getFirst().itemCount() != sawCount) {
            throw new GameTestAssertException("managed sawing used a post-nerf source count");
        }
    }

    private static void expectCherryWoodGeneration(
            net.minecraft.server.level.ServerLevel level, int nativeCount, int sawCount) {
        var nativeId = ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "oredict/wood/227/minecraft/cherry_log");
        var nativeHolder = level.getRecipeManager().getRecipes().stream()
            .filter(candidate -> candidate.id().equals(nativeId)).findFirst()
            .orElseThrow(() -> new GameTestAssertException(
                "dynamic cherry log replacement was not published"));
        if (!(nativeHolder.value() instanceof SourceCraftingRecipe recipe)
                || recipe.result().getCount() != nativeCount) {
            throw new GameTestAssertException(
                "repeated tag publication reprocessed the cherry log replacement");
        }
        var registries = level.registryAccess();
        var cherryLog = new ItemStackRecipeAdapter().toRecipeInput(
            new ItemStack(Items.CHERRY_LOG), registries).orElseThrow();
        var saw = UniversalProcessingRecipeManager.instance().index(registries).find(
            RecipeMapId.gt6Modern("cutter"), List.of(cherryLog),
            List.of(new org.gt6modern.core.fluid.FluidVolume(
                org.gt6modern.core.fluid.FluidId.parse("minecraft:water"), 20)),
            StarterEnergyTypes.KINETIC_ROTATION, 16)
            .orElseThrow(() -> new GameTestAssertException(
                "dynamic cherry log managed sawing route was not published"));
        if (!saw.recipe().id().value().toString().contains("/224/")
                || saw.recipe().itemOutputs().getFirst().itemCount() != sawCount) {
            throw new GameTestAssertException(
                "repeated tag publication changed the cherry log sawing output");
        }
    }

    private static RecipeHolder<SourceCraftingRecipe> sourceHolder(int outputCount) {
        var key = Map.of("L", new SourceCraftingIngredient(
            Optional.of(Ingredient.of(Items.BARRIER)), Optional.empty()));
        var source = Map.of(
            "sourceEntryKey", "test/native-reload",
            "legacyPath", "test/native-reload",
            "legacyLines", "214-224",
            "legacySymbol", "CR.get");
        return new RecipeHolder<>(SOURCE_ID, new SourceCraftingRecipe(
            List.of("L"), key, false, new ItemStack(Items.STICK, outputCount), source));
    }

    private static UniversalProcessingRecipe managedRecipe(int outputCount) {
        var input = new RecipeIngredient(new RecipeItemSelector.Item(
            NamespacedId.parse("minecraft:barrier"), Map.of()), 1);
        var output = new RecipeItemStack(NamespacedId.parse("minecraft:stick"), outputCount,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        return new UniversalProcessingRecipe(
            RecipeId.gt6Modern("test/native_reload_generation"), MAP,
            List.of(input), List.of(output), List.of(10000), List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0,
            RecipeFlags.LEGACY_DEFAULTS);
    }
}
