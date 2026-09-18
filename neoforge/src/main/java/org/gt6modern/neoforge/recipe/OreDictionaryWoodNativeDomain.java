// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.OreDictionaryRuleRegistry;
import org.gt6modern.core.recipe.rule.OreDictionaryWoodCraftingRules;
import org.gt6modern.core.registry.NamespacedId;

/** Native crafting projection for the current live log-tag source registrations. */
public final class OreDictionaryWoodNativeDomain {
    private static final String DOMAIN_ID = "f08_ore_dictionary_wood";
    private static final String MANAGED_SAW_DOMAIN_ID =
        "f08_ore_dictionary_wood_native_sawing";
    private static final Set<String> GT_LOG_1_ITEMS = Set.of(
        "gt6modern:log_1", "gt6modern:log_frozen", "gt6modern:log_dry",
        "gt6modern:log_rotten");
    private static boolean registered;

    private OreDictionaryWoodNativeDomain() {}

    public static synchronized void register() {
        if (registered) return;
        UniversalProcessingRecipeManager.registerReloadingDomain(
            MANAGED_SAW_DOMAIN_ID, ignored -> List.of());
        NativeRecipeEdits.registerDomain(DOMAIN_ID, 80,
            OreDictionaryWoodNativeDomain::operations);
        registered = true;
    }

    private static List<NativeRecipeEdits.Operation> operations() {
        var logs = BuiltInRegistries.ITEM.getTag(ItemTags.LOGS).stream()
            .flatMap(holders -> holders.stream())
            .map(holder -> holder.value())
            .filter(log -> !OreDictionaryWoodSources.isWoodDictionaryLog(id(log)))
            .filter(log -> !GT_LOG_1_ITEMS.contains(id(log)))
            .sorted(java.util.Comparator.comparing(item ->
                BuiltInRegistries.ITEM.getKey(item).toString()))
            .toList();
        return List.of(editor -> {
            var sawing = new ArrayList<OreDictionaryWoodCraftingRules.Sawing>();
            for (var log : logs) rewrite(editor, log, sawing);
            editor.stageReloadingDomain(MANAGED_SAW_DOMAIN_ID,
                sawing.stream().flatMap(edit -> projectSawing(edit).stream()).toList());
        });
    }

    private static void rewrite(NativeRecipeEdits.Editor editor, Item log,
            List<OreDictionaryWoodCraftingRules.Sawing> sawing) {
        ItemStack input = new ItemStack(log);
        CraftingInput grid = CraftingInput.of(1, 1, List.of(input));
        Optional<ItemStack> result = editor.craftingResult(grid);
        if (result.isEmpty()) return;

        var source = new OreDictionaryRuleRegistry();
        var crafting = new ArrayList<OreDictionaryWoodCraftingRules.Crafting>();
        RecipeItemStack coreInput = core(input, editor.registryAccess());
        RecipeItemStack coreResult = core(result.orElseThrow(), editor.registryAccess());
        OreDictionaryWoodCraftingRules.install(source,
            ignored -> false, ignored -> false, ignored -> false,
            (stack, metadata) -> stack,
            stack -> Optional.of(coreResult), true,
            CatalogRecipeFormResolver::resolve,
            sawing::add, crafting::add);
        source.register("vanilla-wood:native/" + id(log), "logWood", coreInput);

        for (var edit : crafting) {
            switch (edit.kind()) {
                case REMOVE -> editor.removeCrafting(grid);
                case SHAPED -> editor.put(holder(edit, input, result.orElseThrow(), true));
                case SHAPELESS -> editor.put(holder(edit, input, result.orElseThrow(), false));
            }
        }
    }

    private static List<UniversalProcessingRecipe> projectSawing(
            OreDictionaryWoodCraftingRules.Sawing sawing) {
        var routes = List.of(
            new SawingFluid(new FluidVolume(FluidId.parse("minecraft:water"),
                sawing.lubricantAmount() * 4), sawing.durationTicks() * 4),
            new SawingFluid(new FluidVolume(FluidId.parse("gt6modern:spectral_dew"),
                sawing.lubricantAmount() * 4), sawing.durationTicks() * 4),
            new SawingFluid(new FluidVolume(FluidId.parse("gt6modern:potion_mineralwater"),
                sawing.lubricantAmount() * 4), sawing.durationTicks() * 4),
            new SawingFluid(new FluidVolume(FluidId.parse("gt6modern:distilled_water"),
                sawing.lubricantAmount() * 3), sawing.durationTicks() * 3),
            new SawingFluid(new FluidVolume(FluidId.parse("gt6modern:lubricant"),
                sawing.lubricantAmount()), sawing.durationTicks()));
        var eventIdentity = java.util.HexFormat.of().formatHex(
            sawing.eventId().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return routes.stream().map(route -> new UniversalProcessingRecipe(
            RecipeId.gt6Modern("oredict/wood/sawing/" + sawing.sourceLine() + "/"
                + route.fluid().fluidId().toString().replace(':', '/') + "/" + eventIdentity),
            RecipeMapId.gt6Modern("cutter"), List.of(ingredient(sawing.input())),
            sawing.outputs(), java.util.Collections.nCopies(sawing.outputs().size(), 10000),
            List.of(route.fluid()), List.of(), route.durationTicks(),
            new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION,
                sawing.energyPerTick()), 0, RecipeFlags.LEGACY_DEFAULTS)).toList();
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        var identity = new java.util.TreeMap<>(stack.components());
        var legacyNbt = Optional.ofNullable(
            identity.remove(NamespacedId.parse("minecraft:custom_data")));
        return new RecipeIngredient(new RecipeItemSelector.Item(
            stack.itemId(), identity, legacyNbt), stack.itemCount());
    }

    private record SawingFluid(FluidVolume fluid, long durationTicks) {}

    private static RecipeHolder<SourceCraftingRecipe> holder(
            OreDictionaryWoodCraftingRules.Crafting edit, ItemStack input,
            ItemStack originalResult, boolean shaped) {
        ItemStack result = originalResult.copyWithCount(Math.toIntExact(
            edit.output().orElseThrow().itemCount()));
        var key = new LinkedHashMap<String, SourceCraftingIngredient>();
        if (shaped) {
            key.put("s", new SourceCraftingIngredient(Optional.empty(),
                Optional.of("craftingToolSaw")));
        }
        key.put("L", new SourceCraftingIngredient(Optional.of(Ingredient.of(input.getItem())),
            Optional.empty()));
        var provenance = Map.of(
            "sourceEntryKey", "source/" + OreDictionaryWoodCraftingRules.SOURCE_PATH
                + "#L" + edit.sourceLine() + "#CR@3703e40308c8c030763fd6297dea8b210d2a77b1",
            "legacyPath", OreDictionaryWoodCraftingRules.SOURCE_PATH,
            "legacyLines", Integer.toString(edit.sourceLine()),
            "legacySymbol", shaped ? "CR.shaped" : "CR.shapeless");
        var recipe = new SourceCraftingRecipe(shaped ? List.of("s", "L") : List.of("L"),
            key, false, result, provenance);
        String path = "oredict/wood/" + edit.sourceLine() + "/" + id(input.getItem())
            .replace(':', '/');
        return new RecipeHolder<>(ResourceLocation.fromNamespaceAndPath("gt6modern", path), recipe);
    }

    static RecipeItemStack core(ItemStack stack,
            net.minecraft.core.HolderLookup.Provider registries) {
        return new ItemStackRecipeAdapter().toRecipeInput(stack, registries)
            .orElseThrow(() -> new IllegalStateException(
                "Unresolvable native wood recipe stack: " + stack));
    }

    private static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }
}
