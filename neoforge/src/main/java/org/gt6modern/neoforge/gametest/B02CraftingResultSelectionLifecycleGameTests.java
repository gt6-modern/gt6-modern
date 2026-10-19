// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02CraftingResultSelectionLifecycleGameTests {
    private static final String TEMPLATE = B02ToolManufacturingGameTests.TEMPLATE;

    @GameTest(template = TEMPLATE)
    public void twoViewersKeepIndependentResultsAndCannotSpendSharedInputsTwice(GameTestHelper helper) {
        var first = B02CraftingResultSelectionGameTests.manufacturedHeads(helper, 1);
        var secondPlayer = B02CraftingResultSelectionGameTests.realPlayer(helper);
        var secondMenu = B02CraftingResultSelectionGameTests.open(helper, secondPlayer, first.table());
        var second = new B02CraftingResultSelectionGameTests.Fixture(secondPlayer, first.table(), secondMenu);
        B02CraftingResultSelectionGameTests.select(first, "gt6modern:standalone_tool_hardhammer");
        B02CraftingResultSelectionGameTests.select(second, "gt6modern:prospector");
        first.menu().broadcastChanges();
        second.menu().broadcastChanges();
        check(!ItemStack.isSameItemSameComponents(first.menu().getSlot(33).getItem(), second.menu().getSlot(33).getItem()),
            "one viewer overwrote the other viewer's selected preview");
        check(first.table().inventory().getStackInSlot(31).isEmpty(), "per-viewer result leaked into world inventory");
        ItemStack prospector = B02CraftingResultSelectionGameTests.take(second);
        check(prospector.getMaxDamage() == 256, "second viewer received the other selection");
        first.menu().clickMenuButton(first.player(), first.menu().resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        check(first.menu().getCarried().isEmpty(), "stale first viewer spent shared inputs twice");
        check(first.menu().matchingResultCount() == 0 && first.menu().getSlot(33).getItem().isEmpty(), "stale preview did not clear");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void changedInputsAndRecipeReloadRefreshWithoutCraftingAnUnseenResult(GameTestHelper helper) {
        var fixture = B02CraftingResultSelectionGameTests.manufacturedHeads(helper, 1);
        B02CraftingResultSelectionGameTests.select(fixture, "gt6modern:standalone_tool_hardhammer");
        int oldInputRequest = fixture.menu().resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
        fixture.table().inventory().setStackInSlot(22, new ItemStack(Items.DIRT));
        fixture.menu().broadcastChanges();
        check(!fixture.menu().clickMenuButton(fixture.player(), oldInputRequest), "broadcast revived stale input request");
        check(fixture.menu().getCarried().isEmpty() && fixture.table().inventory().getStackInSlot(21).getCount() == 1,
            "changed input accepted stale selected result");
        fixture.table().inventory().setStackInSlot(22, new ItemStack(Items.STICK));
        fixture.menu().broadcastChanges();
        B02CraftingResultSelectionGameTests.select(fixture, "gt6modern:standalone_tool_hardhammer");
        var manager = helper.getLevel().getRecipeManager();
        var original = new ArrayList<>(manager.getRecipes());
        var ironId = ResourceLocation.parse("gt6modern:b02/iron_hardhammer");
        int oldRecipeRequest = fixture.menu().resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
        int oldStateId = fixture.menu().getStateId();
        try {
            manager.replaceRecipes(original.stream().filter(holder -> !holder.id().equals(ironId)).toList());
            fixture.menu().broadcastChanges();
            fixture.player().connection.handleContainerButtonClick(
                new net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket(
                    fixture.menu().containerId, oldRecipeRequest));
            // Pinned vanilla invokes clicked even with the old stateId: no unversioned bypass.
            fixture.player().connection.handleContainerClick(
                new net.minecraft.network.protocol.game.ServerboundContainerClickPacket(
                    fixture.menu().containerId, oldStateId, 33, 0, ClickType.PICKUP,
                    ItemStack.EMPTY, new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>()));
            check(fixture.menu().getCarried().isEmpty(), "reload silently crafted a replacement result");
            check(fixture.table().inventory().getStackInSlot(21).getCount() == 1
                && fixture.table().inventory().getStackInSlot(22).getCount() == 1, "reload-stale click consumed inputs");
            check(fixture.menu().matchingResultCount() == 1, "reload did not refresh available recipe count");
            check(!fixture.menu().clickMenuButton(fixture.player(), fixture.menu().resultRequest(ToolCraftingTableMenu.NEXT_RESULT)), "single result can cycle");
            ItemStack accepted = B02CraftingResultSelectionGameTests.take(fixture);
            check(accepted.getMaxDamage() == 256, "fresh subsequent click failed to craft remaining Prospector");
        } finally { manager.replaceRecipes(original); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void closeReopenAndStorageViewDoNotPersistOrExposeSelectionAuthority(GameTestHelper helper) {
        var fixture = B02CraftingResultSelectionGameTests.manufacturedHeads(helper, 1);
        B02CraftingResultSelectionGameTests.select(fixture, "gt6modern:standalone_tool_hardhammer");
        var grid = B02ToolManufacturingGameTests.emptyGrid();
        for (int i = 0; i < 9; i++) grid.set(i, fixture.table().inventory().getStackInSlot(21 + i).copy());
        var input = B02ToolManufacturingGameTests.input(grid);
        var nativeDefault = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
            .orElseThrow().value().assemble(input, helper.getLevel().registryAccess());
        fixture.player().closeContainer();
        check(!fixture.menu().clickMenuButton(fixture.player(), fixture.menu().resultRequest(ToolCraftingTableMenu.NEXT_RESULT)), "closed menu accepted selection");
        var reopened = B02CraftingResultSelectionGameTests.open(helper, fixture.player(), fixture.table());
        check(ItemStack.matches(nativeDefault, reopened.getSlot(33).getItem()), "reopen did not restore native default");
        fixture.player().closeContainer();
        fixture.player().openMenu(fixture.table().menuProvider(true));
        var storage = (ToolCraftingTableMenu) fixture.player().containerMenu;
        check(storage.storageView() && storage.matchingResultCount() == 0, "storage view acquired crafting selection");
        check(!storage.clickMenuButton(fixture.player(), storage.resultRequest(ToolCraftingTableMenu.NEXT_RESULT)), "storage view accepted crafting button");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void unchangedBroadcastReusesMatchesButReplacementInvalidatesTheGeneration(GameTestHelper helper) {
        var fixture = B02CraftingResultSelectionGameTests.manufacturedHeads(helper, 1);
        var manager = helper.getLevel().getRecipeManager();
        var original = new ArrayList<>(manager.getRecipes());
        var id = ResourceLocation.parse("gt6modern:b02/iron_hardhammer");
        var iron = (CraftingRecipe) manager.byKey(id).orElseThrow().value();
        int[] calls = {0};
        try {
            var replaced = new ArrayList<RecipeHolder<?>>(original);
            replaced.removeIf(holder -> holder.id().equals(id));
            replaced.add(new RecipeHolder<>(id, new CountingRecipe(iron, calls)));
            manager.replaceRecipes(replaced);
            fixture.menu().broadcastChanges();
            B02CraftingResultSelectionGameTests.select(fixture, "gt6modern:prospector");
            int before = calls[0];
            for (int i = 0; i < 5; i++) fixture.menu().broadcastChanges();
            check(calls[0] == before, "unchanged broadcasts repeatedly scanned unselected recipes");
            manager.replaceRecipes(replaced);
            fixture.menu().broadcastChanges();
            check(calls[0] > before, "same manager replacement failed to invalidate recipe generation");
        } finally { manager.replaceRecipes(original); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void revisionEncodingCrossesShortBoundaryAndExhaustsWithoutWrapping(GameTestHelper helper) {
        var fixture = B02CraftingResultSelectionGameTests.manufacturedHeads(helper, 1);
        var menu = fixture.menu();
        // Simulate synchronized DataSlot values at the 15-bit boundary. These are not
        // remotely writable: the test exercises the exact split used by vanilla packets.
        menu.setData(2, 32767);
        menu.setData(3, 0);
        int old = menu.resultRequest(ToolCraftingTableMenu.NEXT_RESULT);
        check(old == (32767 << 2 | 1), "low revision part changed encoding");
        check(menu.clickMenuButton(fixture.player(), old), "boundary selection rejected");
        check(menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT) == (32768 << 2 | 2),
            "revision failed to carry across short boundary");
        check(!menu.clickMenuButton(fixture.player(), old), "replayed selection accepted");
        check(!menu.clickMenuButton(fixture.player(), -1), "negative request accepted");
        check(!menu.clickMenuButton(fixture.player(), menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT) | 3),
            "reserved action accepted");
        menu.setData(2, 32766);
        menu.setData(3, 16383);
        check(menu.clickMenuButton(fixture.player(), menu.resultRequest(ToolCraftingTableMenu.NEXT_RESULT)),
            "last non-exhausted selection rejected");
        check(menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT) == Integer.MAX_VALUE - 1,
            "maximum revision overflowed packet int");
        check(!menu.clickMenuButton(fixture.player(), menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT)),
            "exhausted revision authorized payment");
        check(menu.getCarried().isEmpty() && fixture.table().inventory().getStackInSlot(21).getCount() == 1,
            "revision boundary checks consumed ingredients");
        helper.succeed();
    }

    private record CountingRecipe(CraftingRecipe delegate, int[] calls) implements CraftingRecipe {
        @Override public boolean matches(CraftingInput input, Level level) { calls[0]++; return delegate.matches(input, level); }
        @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) { return delegate.assemble(input, registries); }
        @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return delegate.getResultItem(registries); }
        @Override public boolean canCraftInDimensions(int width, int height) { return delegate.canCraftInDimensions(width, height); }
        @Override public CraftingBookCategory category() { return delegate.category(); }
        @Override public RecipeSerializer<?> getSerializer() { return delegate.getSerializer(); }
        @Override public NonNullList<ItemStack> getRemainingItems(CraftingInput input) { return delegate.getRemainingItems(input); }
    }
    private static void check(boolean value, String message) { B02CraftingResultSelectionGameTests.check(value, message); }
}
