// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.BasicProcessingConfig;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

/** Bounded native typed-paper lookup; never registers a dynamic recipe globally. */
final class LvAutocrafterPaperRecipeResolver {
    private static final ResourceLocation USED_PAPER_ID =
        ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_7011");
    private static final String BLUEPRINT_DATA_KEY = "gt6modern_crafting_blueprint";
    private static final int BLUEPRINT_VERSION = 1;
    private static final int SOURCE_INPUT_SLOTS = 9;
    private static final int SOURCE_GRID_SIDE = 3;
    private static final int MAX_TEMPLATE_OCCUPANCY = SOURCE_INPUT_SLOTS;
    // Pinned RecipeMapAutocrafting L130: dynamic crafting uses this raw work and rate.
    private static final long SOURCE_DURATION_TICKS = 1024;
    private static final long SOURCE_ENERGY_PER_TICK = 16;
    private static final int OVERCLOCK_RATE_FACTOR = 4;
    private static final int OVERCLOCK_WORK_FACTOR = 2;

    record Work(long durationTicks, long rate) {}

    // 固定速率执行器使用源机器的最小功率工作量；不模拟旧版每 tick 可变功率。
    static Work minimumRateWork(BasicProcessingConfig config) {
        long duration = SOURCE_DURATION_TICKS;
        long rate = SOURCE_ENERGY_PER_TICK;
        while (rate < config.minimumInputUnits() && rate <= config.maximumInputUnits() / OVERCLOCK_RATE_FACTOR) {
            rate = Math.multiplyExact(rate, OVERCLOCK_RATE_FACTOR);
            duration = Math.multiplyExact(duration, OVERCLOCK_WORK_FACTOR) / OVERCLOCK_RATE_FACTOR;
        }
        return new Work(duration, rate);
    }

    record Candidate(UniversalProcessingRecipe recipe, List<RecipeItemStack> exactInputs) {
        Candidate { exactInputs = List.copyOf(exactInputs); }
    }

    private record IngredientGroup(ItemStack identity, RecipeItemStack semantic, RecipeItemSelector.Item selector,
                                   int count) {
        IngredientGroup increment() {
            return new IngredientGroup(identity, semantic, selector, count + 1);
        }
    }

    static Optional<List<ItemStack>> typedTemplate(ItemStack paper, HolderLookup.Provider registries) {
        if (paper.isEmpty() || paper.getCount() != 1
            || !BuiltInRegistries.ITEM.getKey(paper.getItem()).equals(USED_PAPER_ID)) return Optional.empty();
        var root = paper.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!root.contains(BLUEPRINT_DATA_KEY, Tag.TAG_COMPOUND)) return Optional.empty();
        var data = root.getCompound(BLUEPRINT_DATA_KEY);
        if (!data.contains("version", Tag.TAG_INT) || data.getInt("version") != BLUEPRINT_VERSION)
            return Optional.empty();
        if (data.getAllKeys().stream().anyMatch(key -> key.startsWith("slot_")
            && (key.length() != "slot_".length() + 1 || key.charAt("slot_".length()) < '0'
                || key.charAt("slot_".length()) >= '0' + SOURCE_INPUT_SLOTS))) return Optional.empty();
        var grid = new ArrayList<ItemStack>(SOURCE_INPUT_SLOTS);
        int occupied = 0;
        for (int i = 0; i < SOURCE_INPUT_SLOTS; i++) {
            String key = "slot_" + i;
            if (!data.contains(key)) {
                grid.add(ItemStack.EMPTY);
                continue;
            }
            if (!data.contains(key, Tag.TAG_COMPOUND)) return Optional.empty();
            var stack = ItemStack.parse(registries, data.getCompound(key));
            if (stack.isEmpty() || stack.orElseThrow().isEmpty() || stack.orElseThrow().getCount() != 1
                || ++occupied > MAX_TEMPLATE_OCCUPANCY) return Optional.empty();
            grid.add(stack.orElseThrow());
        }
        return occupied > 0 ? Optional.of(List.copyOf(grid)) : Optional.empty();
    }

    /** One required unit per occupied template cell, grouped by exact native identity (legacy L109–124). */
    static Optional<List<RecipeIngredient>> groupedIngredients(List<ItemStack> grid, HolderLookup.Provider registries,
                                                               ItemStackRecipeAdapter adapter) {
        var groups = new ArrayList<IngredientGroup>(MAX_TEMPLATE_OCCUPANCY);
        for (var stack : grid) {
            if (stack.isEmpty()) continue;
            int matching = matchingGroup(groups, stack);
            if (matching >= 0) {
                groups.set(matching, groups.get(matching).increment());
                continue;
            }
            var source = adapter.toRecipeInput(stack, registries);
            if (source.isEmpty()) return Optional.empty();
            var semantic = source.orElseThrow();
            if (!ItemStack.matches(stack, adapter.toMinecraftOutput(semantic, registries))) return Optional.empty();
            var selector = new RecipeItemSelector.Item(semantic.itemId(), semantic.components());
            // Item selectors match required component subsets. Distinct native groups must not satisfy one another.
            if (groups.stream().anyMatch(group -> selector.matches(group.semantic())
                || group.selector().matches(semantic))) return Optional.empty();
            groups.add(new IngredientGroup(stack, semantic, selector, 1));
        }
        return groups.isEmpty() ? Optional.empty() : Optional.of(groups.stream()
            .map(group -> new RecipeIngredient(group.selector(), group.count())).toList());
    }

    private static int matchingGroup(List<IngredientGroup> groups, ItemStack stack) {
        for (int i = 0; i < groups.size(); i++) {
            if (ItemStack.isSameItemSameComponents(groups.get(i).identity(), stack)) return i;
        }
        return -1;
    }

    /**
     * Preserve the logical grouped total while binding each required count to an actual stack.
     * The shared matcher assigns one physical stack per recipe ingredient; a repeated identity may be
     * supplied as one stack or several separate stacks.
     */
    static Optional<List<RecipeIngredient>> physicalIngredients(List<RecipeIngredient> grouped,
                                                                List<RecipeItemStack> exactInputs) {
        var physical = new ArrayList<RecipeIngredient>(MAX_TEMPLATE_OCCUPANCY);
        for (var ingredient : grouped) {
            long remaining = ingredient.itemCount();
            for (var stack : exactInputs) {
                if (stack.itemCount() == 0 || !ingredient.selector().matches(stack)) continue;
                long count = Math.min(remaining, stack.itemCount());
                physical.add(new RecipeIngredient(ingredient.selector(), count));
                remaining -= count;
                if (remaining == 0) break;
            }
            if (remaining != 0) return Optional.empty();
        }
        return Optional.of(List.copyOf(physical));
    }

    static Optional<Candidate> resolve(Level level, ItemStack paper, List<ItemStack> actualInputs,
                                       ItemStackRecipeAdapter adapter, BasicProcessingConfig config,
                                       boolean singleMaterialOnly) {
        if (level.isClientSide()) return Optional.empty();
        var registries = level.registryAccess();
        var template = typedTemplate(paper, registries);
        if (template.isEmpty()) return Optional.empty();
        var grid = template.orElseThrow();
        if (singleMaterialOnly && grid.stream().filter(stack -> !stack.isEmpty()).count() != 1)
            return Optional.empty();
        var ingredients = groupedIngredients(grid, registries, adapter);
        if (ingredients.isEmpty()) return Optional.empty();
        var exact = exactInputs(grid, actualInputs, registries, adapter);
        var physical = physicalIngredients(ingredients.orElseThrow(), exact);
        if (physical.isEmpty()) return Optional.empty();
        var input = CraftingInput.of(SOURCE_GRID_SIDE, SOURCE_GRID_SIDE, grid);
        var holder = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (holder.isEmpty()) return Optional.empty();
        var nativeRecipe = holder.orElseThrow().value();
        if (nativeRecipe.getClass() != ShapedRecipe.class && nativeRecipe.getClass() != ShapelessRecipe.class)
            return Optional.empty();
        var outputs = nativeOutputs(input.items(), nativeRecipe.getRemainingItems(input),
            nativeRecipe.assemble(input, registries), registries, adapter);
        if (outputs.isEmpty()) return Optional.empty();
        var actualOutputs = outputs.orElseThrow();
        if (singleMaterialOnly && actualOutputs.size() != 1) return Optional.empty();
        var work = minimumRateWork(config);
        var id = holder.orElseThrow().id();
        var recipe = new UniversalProcessingRecipe(
            RecipeId.gt6Modern("dynamic_autocrafter/" + id.getNamespace() + "/" + id.getPath()),
            RecipeMapId.gt6Modern("autocrafter"), physical.orElseThrow(),
            actualOutputs, java.util.Collections.nCopies(actualOutputs.size(),
                org.gt6modern.core.recipe.ProcessingRecipe.MAX_CHANCE_BASIS_POINTS),
            List.of(), List.of(), work.durationTicks(),
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, work.rate()), 0, RecipeFlags.LEGACY_DEFAULTS);
        return Optional.of(new Candidate(recipe, exact));
    }

    /**
     * Native standard crafting may return one distinct ordinary container per paid cell (legacy L109–124).
     * Encode those exact results as deterministic outputs; physical ingredients do not request the generic
     * returnContainer path, so the shared output preflight and pending publication handle them exactly once.
     */
    static Optional<List<RecipeItemStack>> nativeOutputs(List<ItemStack> input, List<ItemStack> remaining,
            ItemStack result, HolderLookup.Provider registries, ItemStackRecipeAdapter adapter) {
        if (input.size() != remaining.size()) return Optional.empty();
        var outputs = new ArrayList<RecipeItemStack>(1 + MAX_TEMPLATE_OCCUPANCY);
        var primary = exactNativeOutput(result, registries, adapter);
        if (primary.isEmpty()) return Optional.empty();
        outputs.add(primary.orElseThrow());
        for (int i = 0; i < remaining.size(); i++) {
            var source = input.get(i);
            var nativeRemainder = remaining.get(i);
            if (nativeRemainder.isEmpty()) continue;
            // 只接受已消耗的单个普通容器，不接管工具耐久、催化剂或专用配方行为。
            if (source.isEmpty() || source.getCount() != 1 || source.getMaxDamage() != 0
                || nativeRemainder.getCount() != 1 || nativeRemainder.getMaxDamage() != 0
                || source.is(nativeRemainder.getItem())
                || !ItemStack.matches(source.getCraftingRemainingItem(), nativeRemainder)) return Optional.empty();
            var encoded = exactNativeOutput(nativeRemainder, registries, adapter);
            if (encoded.isEmpty()) return Optional.empty();
            outputs.add(encoded.orElseThrow());
        }
        return Optional.of(List.copyOf(outputs));
    }

    private static Optional<RecipeItemStack> exactNativeOutput(ItemStack stack, HolderLookup.Provider registries,
            ItemStackRecipeAdapter adapter) {
        var encoded = adapter.toRecipeInput(stack, registries);
        if (encoded.isEmpty() || !ItemStack.matches(stack, adapter.toMinecraftOutput(encoded.orElseThrow(), registries)))
            return Optional.empty();
        return encoded;
    }

    static List<RecipeItemStack> exactInputs(List<ItemStack> planned, List<ItemStack> owned,
                                              HolderLookup.Provider registries, ItemStackRecipeAdapter adapter) {
        var masked = new ArrayList<RecipeItemStack>(owned.size());
        for (int i = 0; i < owned.size(); i++) {
            var stack = owned.get(i);
            boolean match = i < SOURCE_INPUT_SLOTS && !stack.isEmpty() && planned.stream()
                .anyMatch(plan -> !plan.isEmpty() && ItemStack.isSameItemSameComponents(plan, stack));
            masked.add(match ? adapter.toRecipeInput(stack, registries).orElseGet(RecipeItemStack::emptySlot)
                : RecipeItemStack.emptySlot());
        }
        return List.copyOf(masked);
    }

    private LvAutocrafterPaperRecipeResolver() {}
}
