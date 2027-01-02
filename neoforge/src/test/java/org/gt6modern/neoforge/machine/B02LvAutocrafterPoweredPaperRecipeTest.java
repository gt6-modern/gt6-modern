// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.UniversalProcessingPlanner;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.UniversalRecipeMatch;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.junit.jupiter.api.Test;

class B02LvAutocrafterPoweredPaperRecipeTest {
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final ItemStackRecipeAdapter ADAPTER = new ItemStackRecipeAdapter();

    @Test void genuineTypedTemplateAcceptsOneToNineOccupiedCellsOnly() {
        var oak = new ItemStack(Items.OAK_LOG);
        var stick = new ItemStack(Items.STICK);
        var used = paper(7011, List.of(oak));
        var grid = LvAutocrafterPaperRecipeResolver.typedTemplate(used, REG).orElseThrow();
        assertEquals(9, grid.size());
        assertTrue(ItemStack.matches(oak, grid.get(0)));
        assertTrue(grid.subList(1, 9).stream().allMatch(ItemStack::isEmpty));
        var repeated = LvAutocrafterPaperRecipeResolver.typedTemplate(paper(7011, List.of(stick, stick)), REG)
            .orElseThrow();
        assertTrue(ItemStack.matches(stick, repeated.get(0)));
        assertTrue(ItemStack.matches(stick, repeated.get(1)));
        assertTrue(repeated.subList(2, 9).stream().allMatch(ItemStack::isEmpty));
        var distinct = LvAutocrafterPaperRecipeResolver.typedTemplate(paper(7011, List.of(oak, stick, stick)), REG)
            .orElseThrow();
        assertTrue(ItemStack.matches(oak, distinct.get(0)));
        assertTrue(ItemStack.matches(stick, distinct.get(2)));
        assertTrue(LvAutocrafterPaperRecipeResolver.typedTemplate(paper(7010, List.of(oak)), REG).isEmpty());
        assertTrue(LvAutocrafterPaperRecipeResolver.typedTemplate(
            paper(7011, List.of(new ItemStack(Items.OAK_LOG, 2))), REG).isEmpty());
        var four = LvAutocrafterPaperRecipeResolver.typedTemplate(paper(7011, List.of(oak, oak, stick, stick)), REG)
            .orElseThrow();
        assertEquals(4, four.stream().filter(stack -> !stack.isEmpty()).count());
        var nine = LvAutocrafterPaperRecipeResolver.typedTemplate(
            paper(7011, Collections.nCopies(9, oak)), REG).orElseThrow();
        assertEquals(9, nine.stream().filter(stack -> !stack.isEmpty()).count());
        assertTrue(LvAutocrafterPaperRecipeResolver.typedTemplate(
            paper(7011, Collections.nCopies(10, oak)), REG).isEmpty());
        assertTrue(LvAutocrafterPaperRecipeResolver.typedTemplate(paper(7011, List.of()), REG).isEmpty());
        var malformed = new CompoundTag();
        malformed.putInt("version", 1);
        malformed.putString("slot_0", "not a compound");
        assertTrue(LvAutocrafterPaperRecipeResolver.typedTemplate(paperWithData(7011, malformed), REG).isEmpty());
        assertTrue(LvAutocrafterPaperRecipeResolver.typedTemplate(ItemStack.EMPTY, REG).isEmpty());
    }

    @Test void higherPoweredScopeAllowsOneToNineCellsAndOrdinaryRemainders() {
        var higher = LvAutocrafterPaperRecipeResolver.TemplateScope.HIGHER_ORDINARY;
        var lv = LvAutocrafterPaperRecipeResolver.TemplateScope.LV_FULL;
        var plank = new ItemStack(Items.OAK_PLANKS);
        var stick = new ItemStack(Items.STICK);
        assertFalse(higher.permitsTemplate(List.of(ItemStack.EMPTY)));
        assertTrue(higher.permitsTemplate(List.of(plank)));
        assertTrue(higher.permitsTemplate(List.of(plank, plank.copy())));
        assertTrue(higher.permitsTemplate(List.of(new ItemStack(Items.COBBLESTONE), stick, stick.copy())));
        for (int occupied = 4; occupied <= 9; occupied++) {
            assertTrue(higher.permitsTemplate(Collections.nCopies(occupied, plank)));
        }
        assertTrue(higher.permitsTemplate(List.of(plank, plank.copy(), stick, stick.copy())));
        assertFalse(higher.permitsTemplate(Collections.nCopies(10, plank)));
        assertFalse(higher.permitsOutputs(List.of()));
        assertTrue(lv.permitsTemplate(Collections.nCopies(9, plank)));
        var primary = ADAPTER.toRecipeInput(new ItemStack(Items.CAKE), REG).orElseThrow();
        var remainder = ADAPTER.toRecipeInput(new ItemStack(Items.BUCKET), REG).orElseThrow();
        assertTrue(higher.permitsOutputs(List.of(primary)));
        assertTrue(higher.permitsOutputs(List.of(primary, remainder)));
        assertTrue(lv.permitsOutputs(List.of(primary, remainder)));
    }

    @Test void exactPhysicalSourceSlotsOnlyPreserveIndicesAndRejectDifferentItemComponents() {
        var plan = new ItemStack(Items.OAK_LOG);
        var owned = emptyInventory();
        owned.set(0, new ItemStack(Items.BIRCH_LOG));
        owned.set(4, new ItemStack(Items.OAK_LOG, 2));
        owned.set(9, plan.copy());
        var altered = altered(plan);
        owned.set(3, altered);
        var exact = LvAutocrafterPaperRecipeResolver.exactInputs(List.of(plan), owned, REG, ADAPTER);
        assertEquals(12, exact.size());
        assertEquals(2, exact.get(4).itemCount());
        for (int i = 0; i < 12; i++) if (i != 4) assertEquals(0, exact.get(i).itemCount());
        assertEquals(2, owned.get(4).getCount());
        assertTrue(ItemStack.matches(altered, owned.get(3)));
    }

    @Test void groupsRepeatedUnitsAndAllocatesAcrossActualSlotsWithoutUsingExtras() {
        var plank = new ItemStack(Items.OAK_PLANKS);
        var grid = List.of(plank, plank.copy());
        var grouped = LvAutocrafterPaperRecipeResolver.groupedIngredients(grid, REG, ADAPTER).orElseThrow();
        assertEquals(1, grouped.size());
        assertEquals(2, grouped.getFirst().itemCount());
        var owned = emptyInventory();
        owned.set(1, plank.copy());
        owned.set(7, plank.copy());
        owned.set(8, altered(plank));
        owned.set(9, plank.copy());
        var match = match(grouped, grid, owned).orElseThrow();
        assertEquals(List.of(1, 7), match.itemAllocations().stream().map(a -> a.slotIndex()).toList());
        assertEquals(2, match.itemAllocations().stream().mapToLong(a -> a.consumedCount()).sum());
        owned.set(7, ItemStack.EMPTY);
        assertTrue(match(grouped, grid, owned).isEmpty());
        owned.set(1, plank.copyWithCount(2));
        match = match(grouped, grid, owned).orElseThrow();
        assertEquals(1, match.itemAllocations().size());
        assertEquals(1, match.itemAllocations().getFirst().slotIndex());
        assertEquals(2, match.itemAllocations().getFirst().consumedCount());
        assertEquals(2, owned.get(1).getCount());
    }

    @Test void groupsDistinctAndRepeatedIdentitiesWithoutCrossAllocation() {
        var cobble = new ItemStack(Items.COBBLESTONE);
        var stick = new ItemStack(Items.STICK);
        var grid = List.of(cobble, stick, stick.copy());
        var grouped = LvAutocrafterPaperRecipeResolver.groupedIngredients(grid, REG, ADAPTER).orElseThrow();
        assertEquals(List.of(1L, 2L), grouped.stream().map(RecipeIngredient::itemCount).toList());
        var owned = emptyInventory();
        owned.set(0, cobble.copy());
        owned.set(2, stick.copyWithCount(2));
        owned.set(3, new ItemStack(Items.OAK_PLANKS, 32));
        owned.set(10, cobble.copy());
        var match = match(grouped, grid, owned).orElseThrow();
        assertEquals(List.of(0, 2), match.itemAllocations().stream().map(a -> a.slotIndex()).toList());
        assertEquals(List.of(1L, 2L), match.itemAllocations().stream().map(a -> a.consumedCount()).toList());
        owned.set(0, ItemStack.EMPTY);
        assertTrue(match(grouped, grid, owned).isEmpty());
        assertTrue(LvAutocrafterPaperRecipeResolver.groupedIngredients(List.of(stick, altered(stick)), REG, ADAPTER)
            .isEmpty(), "subset selectors must not alias distinct typed identities");
    }

    @Test void nineRepeatedUnitsUseRealStacksOnlyAndRejectInsufficientQuantity() {
        var ingot = new ItemStack(Items.IRON_INGOT);
        var grid = Collections.nCopies(9, ingot);
        var grouped = LvAutocrafterPaperRecipeResolver.groupedIngredients(grid, REG, ADAPTER).orElseThrow();
        assertEquals(1, grouped.size());
        assertEquals(9, grouped.getFirst().itemCount());
        var owned = emptyInventory();
        owned.set(0, ingot.copyWithCount(4));
        owned.set(8, ingot.copyWithCount(5));
        owned.set(9, ingot.copyWithCount(64));
        var match = match(grouped, grid, owned).orElseThrow();
        assertEquals(List.of(0, 8), match.itemAllocations().stream().map(a -> a.slotIndex()).toList());
        assertEquals(List.of(4L, 5L), match.itemAllocations().stream().map(a -> a.consumedCount()).toList());
        owned.set(8, ingot.copyWithCount(4));
        assertTrue(match(grouped, grid, owned).isEmpty());
        owned.set(8, ItemStack.EMPTY);
        owned.set(0, ingot.copyWithCount(10));
        match = match(grouped, grid, owned).orElseThrow();
        assertEquals(9, match.itemAllocations().getFirst().consumedCount());
        assertEquals(10, owned.get(0).getCount());
    }

    @Test void mixedSixCellTemplateAllocatesExactDistinctGroups() {
        var iron = new ItemStack(Items.IRON_INGOT);
        var chest = new ItemStack(Items.CHEST);
        var grid = List.of(iron, iron, iron, chest, iron, iron);
        var grouped = LvAutocrafterPaperRecipeResolver.groupedIngredients(grid, REG, ADAPTER).orElseThrow();
        assertEquals(List.of(5L, 1L), grouped.stream().map(RecipeIngredient::itemCount).toList());
        var owned = emptyInventory();
        owned.set(3, iron.copyWithCount(5));
        owned.set(8, chest.copy());
        owned.set(11, chest.copy());
        var match = match(grouped, grid, owned).orElseThrow();
        assertEquals(6, match.itemAllocations().stream().mapToLong(a -> a.consumedCount()).sum());
        owned.set(8, ItemStack.EMPTY);
        assertTrue(match(grouped, grid, owned).isEmpty());
    }

    @Test void exactNativeOrdinaryContainerOutputsArePreservedOncePerPaidCell() {
        var input = List.of(new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.MILK_BUCKET),
            new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.SUGAR), new ItemStack(Items.EGG),
            new ItemStack(Items.SUGAR), new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT),
            new ItemStack(Items.WHEAT));
        var remaining = input.stream().map(ItemStack::getCraftingRemainingItem).toList();
        var outputs = LvAutocrafterPaperRecipeResolver.nativeOutputs(input, remaining, new ItemStack(Items.CAKE),
            REG, ADAPTER).orElseThrow();
        assertEquals(4, outputs.size());
        assertTrue(ADAPTER.toMinecraftOutput(outputs.getFirst(), REG).is(Items.CAKE));
        assertEquals(3, outputs.subList(1, 4).stream().mapToLong(x -> x.itemCount()).sum());
        assertTrue(outputs.subList(1, 4).stream().allMatch(x -> ADAPTER.toMinecraftOutput(x, REG).is(Items.BUCKET)));
        var grouped = LvAutocrafterPaperRecipeResolver.groupedIngredients(input, REG, ADAPTER).orElseThrow();
        assertTrue(grouped.stream().noneMatch(RecipeIngredient::returnContainer));
        var mismatch = new ArrayList<>(remaining);
        mismatch.set(0, new ItemStack(Items.BUCKET, 2));
        assertTrue(LvAutocrafterPaperRecipeResolver.nativeOutputs(input, mismatch, new ItemStack(Items.CAKE),
            REG, ADAPTER).isEmpty());
        mismatch.set(0, new ItemStack(Items.GLASS_BOTTLE));
        assertTrue(LvAutocrafterPaperRecipeResolver.nativeOutputs(input, mismatch, new ItemStack(Items.CAKE),
            REG, ADAPTER).isEmpty());
        var tool = new ItemStack(Items.IRON_PICKAXE);
        assertTrue(LvAutocrafterPaperRecipeResolver.nativeOutputs(List.of(tool), List.of(tool.copy()),
            new ItemStack(Items.CAKE), REG, ADAPTER).isEmpty());
    }

    @Test void allNativeOutputsMustFitTogetherWithoutChangingPhysicalInventory() {
        var input = List.of(new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.MILK_BUCKET),
            new ItemStack(Items.MILK_BUCKET));
        var remaining = input.stream().map(ItemStack::getCraftingRemainingItem).toList();
        var outputs = LvAutocrafterPaperRecipeResolver.nativeOutputs(input, remaining,
            new ItemStack(Items.CAKE), REG, ADAPTER).orElseThrow();
        var inv = new BasicProcessingInventory(stack -> Optional.empty(), stack -> ItemStack.EMPTY, () -> {});
        for (int i = BasicProcessingInventory.OUTPUT_START; i < BasicProcessingInventory.SLOT_COUNT - 1; i++) {
            inv.setStackInSlot(i, new ItemStack(Items.COBBLESTONE, 64));
        }
        assertTrue(UniversalProcessingInventory.outputs(inv, outputs, REG).isEmpty());
        assertTrue(inv.getStackInSlot(BasicProcessingInventory.SLOT_COUNT - 1).isEmpty());
        assertEquals(64, inv.getStackInSlot(BasicProcessingInventory.OUTPUT_START).getCount());
        inv.setStackInSlot(BasicProcessingInventory.SLOT_COUNT - 2, ItemStack.EMPTY);
        var plan = UniversalProcessingInventory.outputs(inv, outputs, REG).orElseThrow();
        assertEquals(1, plan.stream().filter(x -> x.is(Items.CAKE)).mapToInt(ItemStack::getCount).sum());
        assertEquals(3, plan.stream().filter(x -> x.is(Items.BUCKET)).mapToInt(ItemStack::getCount).sum());
        assertTrue(inv.getStackInSlot(BasicProcessingInventory.SLOT_COUNT - 2).isEmpty());
        assertTrue(inv.getStackInSlot(BasicProcessingInventory.SLOT_COUNT - 1).isEmpty());
    }

    private static Optional<UniversalRecipeMatch> match(List<RecipeIngredient> grouped, List<ItemStack> grid,
                                                        List<ItemStack> owned) {
        var exact = LvAutocrafterPaperRecipeResolver.exactInputs(grid, owned, REG, ADAPTER);
        return LvAutocrafterPaperRecipeResolver.physicalIngredients(grouped, exact)
            .flatMap(physical -> UniversalProcessingPlanner.matchBatch(recipe(physical), exact, List.of(), 1));
    }

    private static UniversalProcessingRecipe recipe(List<RecipeIngredient> ingredients) {
        var output = ADAPTER.toRecipeInput(new ItemStack(Items.STICK), REG).orElseThrow();
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("test/lv_multi_paper"),
            RecipeMapId.gt6Modern("autocrafter"), ingredients, List.of(output),
            List.of(org.gt6modern.core.recipe.ProcessingRecipe.MAX_CHANCE_BASIS_POINTS), List.of(), List.of(),
            1024, new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0, RecipeFlags.LEGACY_DEFAULTS);
    }

    private static ArrayList<ItemStack> emptyInventory() {
        return new ArrayList<>(Collections.nCopies(12, ItemStack.EMPTY));
    }

    private static ItemStack altered(ItemStack stack) {
        var altered = stack.copy();
        var data = new CompoundTag();
        data.putBoolean("different", true);
        altered.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return altered;
    }

    private static ItemStack paper(int id, List<ItemStack> stacks) {
        var data = new CompoundTag();
        data.putInt("version", 1);
        for (int i = 0; i < stacks.size(); i++) data.put("slot_" + i, stacks.get(i).save(REG));
        return paperWithData(id, data);
    }

    private static ItemStack paperWithData(int id, CompoundTag data) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_" + id));
        var paper = new ItemStack(item);
        var root = new CompoundTag();
        root.put("gt6modern_crafting_blueprint", data);
        paper.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return paper;
    }
}
