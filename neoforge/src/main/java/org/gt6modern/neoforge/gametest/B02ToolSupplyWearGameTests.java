// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Actual RecipeManager/menu regressions; worn states are explicit fault fixtures, not acquisition proof. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ToolSupplyWearGameTests {
    private static final String TEMPLATE = B02ToolManufacturingGameTests.TEMPLATE;

    @GameTest(template = TEMPLATE)
    public void storedFilePaysItsOwnAccumulatedWearWithoutRepairingOrSpendingTemplate(GameTestHelper helper) {
        var fixture = fixture(helper, 5_000, 2);
        ItemStack pristine = fixture.table().inventory().getStackInSlot(25).copy();
        take(fixture);
        check(damage(fixture.table().inventory().getStackInSlot(70)) == 5_400,
            "stored file must pay 5000+400 wear, not reset to template wear; actual="
                + damage(fixture.table().inventory().getStackInSlot(70)));
        take(fixture);
        check(damage(fixture.table().inventory().getStackInSlot(70)) == 5_800,
            "second actual supplier use must accumulate another400 wear");
        check(ItemStack.matches(pristine, fixture.table().inventory().getStackInSlot(25)), "pristine template changed");
        check(fixture.table().inventory().getStackInSlot(21).isEmpty(), "two crafts must pay exactly two ingots");
        check(fixture.menu().getCarried().getCount() == 2, "two crafts must yield exactly two sticks");
        check(toolCount(fixture) == 2, "crafting duplicated or lost a file");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void finalStoredFileUseReturnsIronScrapAndKeepsPristineTemplate(GameTestHelper helper) {
        var fixture = fixture(helper, 25_500, 1);
        ItemStack pristine = fixture.table().inventory().getStackInSlot(25).copy();
        take(fixture);
        ItemStack scrap = fixture.table().inventory().getStackInSlot(70);
        check(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(scrap.getItem()).toString()
            .equals("gt6modern:form_scrap_gt"), "actual final-use file did not break into scrap");
        check(scrap.getCount() >= 1 && scrap.getCount() <= 7
            && "gt6modern:iron".equals(scrap.get(Gt6DataComponents.MATERIAL_ID.get())), "file scrap material/count changed");
        check(ItemStack.matches(pristine, fixture.table().inventory().getStackInSlot(25)), "final use spent template");
        check(toolCount(fixture) == 1 && fixture.menu().getCarried().getCount() == 1, "final use duplicated file/output");
        check(fixture.table().inventory().getStackInSlot(21).isEmpty(), "final use did not pay the ingot");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void brokenStorageFileCannotMaskNextLegalSupplierOrBeResurrected(GameTestHelper helper) {
        var fixture = fixture(helper, 25_600, 1);
        ItemStack broken = fixture.table().inventory().getStackInSlot(70).copy();
        ItemStack pristine = fixture.table().inventory().getStackInSlot(25).copy();
        fixture.table().inventory().setStackInSlot(69, file(helper, 6_000));
        take(fixture);
        check(ItemStack.matches(broken, fixture.table().inventory().getStackInSlot(70)), "broken supplier resurrected/consumed");
        check(damage(fixture.table().inventory().getStackInSlot(69)) == 6_400, "legal next supplier was masked");
        check(ItemStack.matches(pristine, fixture.table().inventory().getStackInSlot(25)), "fallback skipped ready supply for grid");
        check(toolCount(fixture) == 3, "fallback lost or cloned tool");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void rejectedCursorAndStaleRequestsCannotMutateActualSuppliers(GameTestHelper helper) {
        var fixture = fixture(helper, 5_000, 2);
        fixture.menu().broadcastChanges();
        List<ItemStack> before = snapshot(fixture);
        fixture.menu().setCarried(new ItemStack(Items.DIRT));
        check(!request(fixture), "incompatible cursor accepted");
        unchanged(fixture, before);
        ItemStack output = fixture.menu().getSlot(33).getItem().copy();
        fixture.menu().setCarried(output.copyWithCount(output.getMaxStackSize()));
        check(!request(fixture), "full cursor accepted");
        unchanged(fixture, before);
        fixture.menu().setCarried(ItemStack.EMPTY);
        int stale = fixture.menu().resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
        fixture.table().inventory().setStackInSlot(21, new ItemStack(Items.IRON_INGOT, 3));
        fixture.menu().broadcastChanges();
        before = snapshot(fixture);
        check(!fixture.menu().clickMenuButton(fixture.player(), stale), "stale revision accepted");
        unchanged(fixture, before);
        check(fixture.menu().getCarried().isEmpty(), "rejected request minted output");
        take(fixture);
        check(damage(fixture.table().inventory().getStackInSlot(70)) == 5_400, "valid request after rejection failed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void oneStoredStackSuppliesMultipleRecipeSlotsWithoutDoubleSpending(GameTestHelper helper) {
        var fixture = B02ToolManufacturingGameTests.table(helper, B02CraftingResultSelectionGameTests.realPlayer(helper));
        fixture.table().inventory().setStackInSlot(21, new ItemStack(Items.OAK_PLANKS));
        fixture.table().inventory().setStackInSlot(24, new ItemStack(Items.OAK_PLANKS));
        fixture.table().inventory().setStackInSlot(70, new ItemStack(Items.OAK_PLANKS, 2));
        fixture.menu().broadcastChanges();
        check(fixture.menu().getSlot(33).getItem().is(Items.STICK), "real plank-to-stick recipe not selected");
        check(request(fixture), "shared storage stack craft rejected");
        check(fixture.table().inventory().getStackInSlot(70).isEmpty(), "shared supplier did not pay exactly two");
        check(fixture.table().inventory().getStackInSlot(21).getCount() == 1
            && fixture.table().inventory().getStackInSlot(24).getCount() == 1, "source priority spent last grid templates");
        check(fixture.menu().getCarried().is(Items.STICK) && fixture.menu().getCarried().getCount() == 4,
            "shared supplier output count changed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void nativeShapelessWoodRecoveryChargesActualStoredSaw(GameTestHelper helper) {
        var fixture = B02ToolManufacturingGameTests.table(helper, B02CraftingResultSelectionGameTests.realPlayer(helper));
        ItemStack template = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
            net.minecraft.resources.ResourceLocation.parse("gt6modern:standalone_tool_saw")));
        var iron = ToolItemStateAdapter.read(file(helper, 0)).orElseThrow();
        ToolItemStateAdapter.write(template, new ToolItemState(1, iron.primaryMaterialId(), iron.secondaryMaterialId(),
            iron.maximumDurability(), 0, 0, 0, 0, "saw"));
        ItemStack stored = template.copy();
        ToolItemStateAdapter.write(stored, ToolItemStateAdapter.read(template).orElseThrow().use(5_000, true).orElseThrow());
        fixture.table().inventory().setStackInSlot(21, template.copy());
        fixture.table().inventory().setStackInSlot(22, new ItemStack(Items.OAK_BUTTON));
        fixture.table().inventory().setStackInSlot(70, stored);
        fixture.menu().broadcastChanges();
        check(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(fixture.menu().getSlot(33).getItem().getItem())
            .toString().equals("gt6modern:planks"), "source623 native shapeless wood recovery absent");
        take(fixture);
        check(damage(fixture.table().inventory().getStackInSlot(70)) == 5_100, "shapeless saw did not pay actual wear");
        check(ItemStack.matches(template, fixture.table().inventory().getStackInSlot(21)), "shapeless craft spent template");
        check(fixture.table().inventory().getStackInSlot(22).isEmpty() && fixture.menu().getCarried().getCount() == 1,
            "shapeless wood recovery did not pay one button for one plank");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void gtFilesCannotPayVanillaRepairAndOrdinaryPickaxesStillCan(GameTestHelper helper) {
        var fixture = B02ToolManufacturingGameTests.table(helper, B02CraftingResultSelectionGameTests.realPlayer(helper));
        var inventory = fixture.table().inventory();
        inventory.setStackInSlot(21, file(helper, 5_000));
        inventory.setStackInSlot(22, file(helper, 6_000));
        fixture.menu().broadcastChanges();
        var before = snapshot(fixture);
        check(fixture.menu().getSlot(33).getItem().isEmpty(), "GT file repair offered a lossy vanilla result");
        check(!request(fixture), "GT file repair accepted a result request");
        unchanged(fixture, before);
        check(fixture.menu().getCarried().isEmpty(), "denied repair created an output");

        ItemStack vanilla = new ItemStack(Items.IRON_PICKAXE);
        vanilla.setDamageValue(180);
        inventory.setStackInSlot(21, vanilla);
        inventory.setStackInSlot(22, vanilla.copy());
        fixture.menu().broadcastChanges();
        check(fixture.menu().getSlot(33).getItem().is(Items.IRON_PICKAXE), "vanilla control repair was hidden");
        take(fixture);
        ItemStack repaired = fixture.menu().getCarried();
        check(repaired.is(Items.IRON_PICKAXE) && repaired.getCount() == 1 && repaired.getDamageValue() < 180,
            "vanilla control repair did not return one repaired pickaxe");
        check(inventory.getStackInSlot(21).isEmpty() && inventory.getStackInSlot(22).isEmpty(),
            "vanilla control repair did not spend both inputs");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void sameCraftReusesStoredToolRemainderAndAccumulatesWear(GameTestHelper helper) {
        var fixture = B02ToolManufacturingGameTests.table(helper, B02CraftingResultSelectionGameTests.realPlayer(helper));
        ItemStack pristine = file(helper, 0);
        fixture.table().inventory().setStackInSlot(21, pristine.copy());
        fixture.table().inventory().setStackInSlot(22, pristine.copy());
        fixture.table().inventory().setStackInSlot(70, file(helper, 5_000));
        withTestRecipe(helper, "two_tool_uses", "ff", toolIngredient(), () -> {
            fixture.menu().broadcastChanges();
            for (int i = 0; i < fixture.menu().matchingResultCount()
                    && !fixture.menu().getSlot(33).getItem().is(Items.CLAY); i++) {
                check(fixture.menu().clickMenuButton(fixture.player(),
                    fixture.menu().resultRequest(ToolCraftingTableMenu.NEXT_RESULT)), "fixture selection rejected");
            }
            check(fixture.menu().getSlot(33).getItem().is(Items.CLAY), "two-tool transaction fixture not selected");
            take(fixture);
            check(damage(fixture.table().inventory().getStackInSlot(70)) == 5_800,
                "same craft must reuse the actual remainder and pay two400 uses");
            check(ItemStack.matches(pristine, fixture.table().inventory().getStackInSlot(21))
                && ItemStack.matches(pristine, fixture.table().inventory().getStackInSlot(22)), "two-slot craft spent templates");
            check(toolCount(fixture) == 3 && fixture.menu().getCarried().is(Items.CLAY)
                && fixture.menu().getCarried().getCount() == 1,
                "two-slot remainder reuse duplicated tool/output");
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void ordinaryIngredientConsumesWornAndBrokenToolsWithoutToolWear(GameTestHelper helper) {
        var fixture = B02ToolManufacturingGameTests.table(helper, B02CraftingResultSelectionGameTests.realPlayer(helper));
        ItemStack pristine = file(helper, 0);
        var ordinary = new org.gt6modern.neoforge.recipe.SourceCraftingIngredient(
            java.util.Optional.of(net.minecraft.world.item.crafting.Ingredient.of(pristine.getItem())), java.util.Optional.empty());
        withTestRecipe(helper, "ordinary_file", "f", ordinary, () -> {
            for (long wear : new long[] {5_000, 25_600}) {
                fixture.table().inventory().setStackInSlot(21, pristine.copy());
                fixture.table().inventory().setStackInSlot(70, file(helper, wear));
                fixture.menu().setCarried(ItemStack.EMPTY);
                take(fixture);
                check(fixture.table().inventory().getStackInSlot(70).isEmpty(), "ordinary ingredient file was not consumed");
                check(ItemStack.matches(pristine, fixture.table().inventory().getStackInSlot(21)), "ordinary ingredient spent template");
                check(toolCount(fixture) == 1 && fixture.menu().getCarried().getCount() == 1,
                    "ordinary ingredient incorrectly returned/charged a crafting tool");
            }
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void sourceSupplyPriorityPreservesGridExcessAndChargesEachLegalToolSupplier(GameTestHelper helper) {
        var fixture = B02ToolManufacturingGameTests.table(helper, B02CraftingResultSelectionGameTests.realPlayer(helper));
        // Tools are unstackable. Use a real stackable recipe for the two excess-grid branches.
        for (int[] counts : new int[][] {{2, 2}, {1, 3}}) {
            fixture.table().inventory().setStackInSlot(21, new ItemStack(Items.OAK_PLANKS, counts[0]));
            fixture.table().inventory().setStackInSlot(24, new ItemStack(Items.OAK_PLANKS, counts[1]));
            fixture.table().inventory().setStackInSlot(70, new ItemStack(Items.OAK_PLANKS, 2));
            fixture.menu().setCarried(ItemStack.EMPTY);
            take(fixture);
            check(fixture.table().inventory().getStackInSlot(21).getCount() == 1
                && fixture.table().inventory().getStackInSlot(24).getCount() == 1,
                "source own-grid then other-grid excess priority changed");
            check(fixture.table().inventory().getStackInSlot(70).getCount() == 2,
                "storage was used before grid excess");
            check(fixture.menu().getCarried().is(Items.STICK) && fixture.menu().getCarried().getCount() == 4,
                "real plank recipe output changed");
        }
        fixture.table().inventory().setStackInSlot(21, new ItemStack(Items.IRON_INGOT, 6));
        fixture.table().inventory().setStackInSlot(24, ItemStack.EMPTY);
        int[] slots = {70, 69, 35, 20, 0, 25};
        for (int i = 0; i < slots.length; i++) fixture.table().inventory().setStackInSlot(slots[i], file(helper, (i + 1) * 1_000));
        fixture.menu().setCarried(ItemStack.EMPTY);
        for (int i = 0; i < slots.length; i++) {
            var before = snapshot(fixture);
            take(fixture);
            check(damage(fixture.table().inventory().getStackInSlot(slots[i])) == (i + 1) * 1_000 + 400,
                "selected legal supplier did not pay its own wear in source priority order");
            for (int later = i + 1; later < slots.length; later++) check(ItemStack.matches(before.get(slots[later]),
                fixture.table().inventory().getStackInSlot(slots[later])), "lower-priority tool changed");
            check(fixture.menu().getCarried().getCount() == i + 1, "supplier priority minted incorrect output count");
            // Deliberately remove the charged supply to expose the next source priority tier.
            fixture.table().inventory().setStackInSlot(slots[i], ItemStack.EMPTY);
        }
        check(fixture.table().inventory().getStackInSlot(21).isEmpty(), "priority sequence must pay six ingots");
        helper.succeed();
    }

    // Test-only recipes isolate the existing transaction contract, not production progression.
    // No provider or generated recipe is changed, and the real RecipeManager is always restored.
    private static void withTestRecipe(GameTestHelper helper, String name, String pattern,
            org.gt6modern.neoforge.recipe.SourceCraftingIngredient ingredient, Runnable action) {
        var manager = helper.getLevel().getRecipeManager();
        var original = List.copyOf(manager.getRecipes());
        var recipe = new org.gt6modern.neoforge.recipe.SourceCraftingRecipe(List.of(pattern),
            java.util.Map.of("f", ingredient), false, new ItemStack(Items.CLAY), java.util.Map.of(
                "sourceEntryKey", "test-only:actual-supplier-transaction",
                "legacyPath", "src/main/java/gregapi/tileentity/tools/MultiTileEntityAdvancedCraftingTable.java",
                "legacyLines", "407-476", "legacySymbol", "consumeSlot"));
        var recipes = new java.util.ArrayList<net.minecraft.world.item.crafting.RecipeHolder<?>>(original);
        recipes.add(new net.minecraft.world.item.crafting.RecipeHolder<>(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gt6modern", "b02_supply_test/" + name), recipe));
        try { manager.replaceRecipes(recipes); action.run(); } finally { manager.replaceRecipes(original); }
    }
    private static org.gt6modern.neoforge.recipe.SourceCraftingIngredient toolIngredient() {
        return new org.gt6modern.neoforge.recipe.SourceCraftingIngredient(java.util.Optional.empty(),
            java.util.Optional.of("craftingToolFile"));
    }

    private static B02ToolManufacturingGameTests.Fixture fixture(GameTestHelper helper, long wear, int ingots) {
        var fixture = B02ToolManufacturingGameTests.table(helper, B02CraftingResultSelectionGameTests.realPlayer(helper));
        fixture.table().inventory().setStackInSlot(21, new ItemStack(Items.IRON_INGOT, ingots));
        fixture.table().inventory().setStackInSlot(25, file(helper, 0));
        fixture.table().inventory().setStackInSlot(70, file(helper, wear));
        fixture.menu().broadcastChanges();
        check(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(fixture.menu().getSlot(33).getItem().getItem())
            .toString().equals("gt6modern:form_stick"), "actual b02/iron_stick result absent");
        return fixture;
    }
    private static ItemStack file(GameTestHelper helper, long wear) {
        ItemStack file = B02ToolManufacturingGameTests.recipe(helper, "iron_file")
            .getResultItem(helper.getLevel().registryAccess()).copy();
        var state = ToolItemStateAdapter.read(file).orElseThrow();
        ToolItemStateAdapter.write(file, new ToolItemState(state.schemaVersion(), state.primaryMaterialId(),
            state.secondaryMaterialId(), state.maximumDurability(), wear, state.storedEnergy(),
            state.energyCapacity(), state.voltage(), state.mode()));
        return file;
    }
    private static void take(B02ToolManufacturingGameTests.Fixture fixture) {
        fixture.menu().broadcastChanges();
        check(request(fixture), "real revision-bearing TAKE failed");
    }
    private static boolean request(B02ToolManufacturingGameTests.Fixture fixture) {
        return fixture.menu().clickMenuButton(fixture.player(), fixture.menu().resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
    }
    private static long damage(ItemStack stack) { return ToolItemStateAdapter.read(stack).orElseThrow().damage(); }
    private static int toolCount(B02ToolManufacturingGameTests.Fixture fixture) {
        int count = 0;
        for (int i = 0; i < 71; i++) {
            var stack = fixture.table().inventory().getStackInSlot(i);
            if (ToolItemStateAdapter.read(stack).isPresent()) count += stack.getCount();
        }
        return count;
    }
    private static List<ItemStack> snapshot(B02ToolManufacturingGameTests.Fixture fixture) {
        return java.util.stream.IntStream.range(0, 71)
            .mapToObj(slot -> fixture.table().inventory().getStackInSlot(slot).copy()).toList();
    }
    private static void unchanged(B02ToolManufacturingGameTests.Fixture fixture, List<ItemStack> before) {
        for (int i = 0; i < before.size(); i++) check(ItemStack.matches(before.get(i),
            fixture.table().inventory().getStackInSlot(i)), "rejected request mutated slot " + i);
    }
    private static void check(boolean condition, String message) { B02ToolManufacturingGameTests.require(condition, message); }
}
