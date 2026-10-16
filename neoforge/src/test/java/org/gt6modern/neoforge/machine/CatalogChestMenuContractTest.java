// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.Test;

/**
 * Verifies the runtime plugs into the real vanilla six-row chest menu and that
 * shift-click movement obeys capacity and component identity rules.
 *
 * <p>Menu mapping for the six-row chest:
 * <ul>
 *   <li>menu slots 0..53 map to chest slots 0..53</li>
 *   <li>menu slots 54..80 map to player main inventory indices 9..35</li>
 *   <li>menu slots 81..89 map to player hotbar inventory indices 0..8</li>
 * </ul>
 */
class CatalogChestMenuContractTest {

    private static final int PLAYER_HOTBAR_START = 81;

    private static CatalogChestRuntime runtime() {
        return new CatalogChestRuntime(() -> { }, player -> true);
    }

    @Test
    void menuIsGenericNineBySixWithNinetySlots() {
        CatalogChestRuntime runtime = runtime();
        ChestMenu menu = runtime.createMenu(0, new Inventory(null));
        assertEquals(MenuType.GENERIC_9x6, menu.getType());
        assertEquals(6, menu.getRowCount());
        assertEquals(90, menu.slots.size());
        assertEquals(CatalogChestRuntime.SLOT_COUNT, menu.getContainer().getContainerSize());
        assertSame(runtime, menu.getContainer());
    }

    @Test
    void twoMenusShareTheSameRuntime() {
        CatalogChestRuntime runtime = runtime();
        ChestMenu first = runtime.createMenu(1, new Inventory(null));
        ChestMenu second = runtime.createMenu(2, new Inventory(null));

        first.getSlot(0).set(new ItemStack(Items.IRON_INGOT, 5));
        assertEquals(5, second.getSlot(0).getItem().getCount());

        second.getSlot(53).set(new ItemStack(Items.DIAMOND, 2));
        assertEquals(2, first.getSlot(53).getItem().getCount());
    }

    @Test
    void sequentialQuickMoveFirstRemovalVisibleToSecondAndNoDuplication() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 10));

        Inventory invA = new Inventory(null);
        Inventory invB = new Inventory(null);
        ChestMenu menuA = runtime.createMenu(1, invA);
        ChestMenu menuB = runtime.createMenu(2, invB);

        menuA.quickMoveStack(null, 0);
        assertTrue(runtime.getItem(0).isEmpty(), "removal must be visible through shared backing");
        assertEquals(10, countInInventory(invA, Items.IRON_INGOT));

        // Second viewer must not be able to duplicate the already-moved stack.
        menuB.quickMoveStack(null, 0);
        assertEquals(0, countInInventory(invB, Items.IRON_INGOT));
        assertEquals(10, countInInventory(invA, Items.IRON_INGOT));
    }

    @Test
    void sequentialQuickMovePartialConservesComponentsAndExactResidual() {
        CatalogChestRuntime runtime = runtime();

        CompoundTag data = new CompoundTag();
        data.putString("marker", "seq");
        ItemStack named = new ItemStack(Items.DIAMOND, 3);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Seq"));
        named.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        runtime.setItem(0, named);

        // Viewer A: slot0 holds a matching named/custom-data diamond stack (63),
        // so A can accept exactly 1 diamond; every other slot is filled with dirt64.
        Inventory invA = new Inventory(null);
        ItemStack aSlot0 = new ItemStack(Items.DIAMOND, 63);
        aSlot0.set(DataComponents.CUSTOM_NAME, Component.literal("Seq"));
        aSlot0.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        invA.setItem(0, aSlot0);
        for (int i = 1; i < invA.getContainerSize(); i++) {
            invA.setItem(i, new ItemStack(Items.DIRT, 64));
        }
        ChestMenu menuA = runtime.createMenu(1, invA);

        // Viewer B has empty space to receive the residual.
        Inventory invB = new Inventory(null);
        ChestMenu menuB = runtime.createMenu(2, invB);

        menuA.quickMoveStack(null, 0);
        assertEquals(64, countInInventory(invA, Items.DIAMOND), "viewer A accepts exactly 1");
        assertEquals(2, runtime.getItem(0).getCount(), "chest keeps exactly the residual");
        ItemStack aDiamond = firstDiamond(invA);
        assertEquals(Component.literal("Seq"), aDiamond.get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), aDiamond.get(DataComponents.CUSTOM_DATA));
        ItemStack chestResidual = runtime.getItem(0);
        assertEquals(Component.literal("Seq"), chestResidual.get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), chestResidual.get(DataComponents.CUSTOM_DATA));

        menuB.quickMoveStack(null, 0);
        assertEquals(2, countInInventory(invB, Items.DIAMOND), "viewer B receives exactly the residual");
        assertEquals(64, countInInventory(invA, Items.DIAMOND), "viewer A unchanged by B shift");
        assertTrue(runtime.getItem(0).isEmpty(), "chest empty after both shifts");
        assertEquals(66, countInInventory(invA, Items.DIAMOND) + countInInventory(invB, Items.DIAMOND),
                "total diamonds conserved at 66");

        ItemStack delivered = firstDiamond(invB);
        assertEquals(Component.literal("Seq"), delivered.get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), delivered.get(DataComponents.CUSTOM_DATA));
        assertNotSame(named, delivered);
        assertEquals(3, named.getCount(), "source stack unchanged");
        assertEquals(Component.literal("Seq"), named.get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), named.get(DataComponents.CUSTOM_DATA));

        // A repeated B attempt must be empty/nonduplicating.
        menuB.quickMoveStack(null, 0);
        assertEquals(2, countInInventory(invB, Items.DIAMOND), "repeated B shift must not duplicate");
        assertTrue(runtime.getItem(0).isEmpty(), "chest still empty after repeated shift");
    }

    @Test
    void shiftClickMovesChestItemIntoPlayerInventory() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.IRON_INGOT, 10));
        Inventory playerInventory = new Inventory(null);
        ChestMenu menu = runtime.createMenu(0, playerInventory);

        menu.quickMoveStack(null, 0);

        assertTrue(runtime.getItem(0).isEmpty());
        assertEquals(10, countInInventory(playerInventory, Items.IRON_INGOT));
    }

    @Test
    void shiftClickMovesPlayerItemIntoEmptyChest() {
        CatalogChestRuntime runtime = runtime();
        Inventory playerInventory = new Inventory(null);
        ChestMenu menu = runtime.createMenu(0, playerInventory);

        playerInventory.setItem(0, new ItemStack(Items.GOLD_INGOT, 3));
        menu.quickMoveStack(null, PLAYER_HOTBAR_START);

        assertEquals(3, runtime.itemHandler().getStackInSlot(0).getCount());
        assertTrue(playerInventory.getItem(0).isEmpty());
    }

    @Test
    void shiftClickBlockedWhenChestFullLeavesRemainderInPlayerSlot() {
        CatalogChestRuntime runtime = runtime();
        for (int i = 0; i < CatalogChestRuntime.SLOT_COUNT; i++) {
            runtime.setItem(i, new ItemStack(Items.DIRT, 64));
        }
        Inventory playerInventory = new Inventory(null);
        ChestMenu menu = runtime.createMenu(0, playerInventory);
        playerInventory.setItem(0, new ItemStack(Items.GOLD_INGOT, 5));

        menu.quickMoveStack(null, PLAYER_HOTBAR_START);

        assertEquals(5, playerInventory.getItem(0).getCount());
        assertTrue(playerInventory.getItem(0).is(Items.GOLD_INGOT));
        assertEquals(0, chestCount(runtime, Items.GOLD_INGOT));
    }

    @Test
    void shiftClickBlockedWhenPlayerDestinationFullForChestToPlayer() {
        CatalogChestRuntime runtime = runtime();
        runtime.setItem(0, new ItemStack(Items.GOLD_INGOT, 5));
        Inventory playerInventory = new Inventory(null);
        for (int i = 0; i < playerInventory.getContainerSize(); i++) {
            playerInventory.setItem(i, new ItemStack(Items.DIRT, 64));
        }
        ChestMenu menu = runtime.createMenu(0, playerInventory);

        menu.quickMoveStack(null, 0);

        assertEquals(5, runtime.getItem(0).getCount());
        assertTrue(runtime.getItem(0).is(Items.GOLD_INGOT));
        assertEquals(0, countInInventory(playerInventory, Items.GOLD_INGOT));
    }

    @Test
    void shiftClickPartialRemainderKeepsCountConserved() {
        CatalogChestRuntime runtime = runtime();
        for (int i = 0; i < CatalogChestRuntime.SLOT_COUNT; i++) {
            if (i != 27) {
                runtime.setItem(i, new ItemStack(Items.DIRT, 64));
            }
        }
        runtime.setItem(27, new ItemStack(Items.GOLD_INGOT, 63));

        Inventory playerInventory = new Inventory(null);
        ChestMenu menu = runtime.createMenu(0, playerInventory);
        playerInventory.setItem(0, new ItemStack(Items.GOLD_INGOT, 5));

        menu.quickMoveStack(null, PLAYER_HOTBAR_START);

        int chestGold = chestCount(runtime, Items.GOLD_INGOT);
        int playerGold = countInInventory(playerInventory, Items.GOLD_INGOT);
        assertEquals(64, chestGold, "exactly 1 gold should merge into the matching 63 stack");
        assertEquals(4, playerGold, "exactly 4 gold should remain in the player slot");
        assertEquals(68, chestGold + playerGold);
    }

    @Test
    void shiftClickConservesComponentIdentity() {
        CatalogChestRuntime runtime = runtime();
        CompoundTag data = new CompoundTag();
        data.putString("marker", "shifted");
        ItemStack named = new ItemStack(Items.DIAMOND, 3);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Shifted"));
        named.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        runtime.setItem(0, named);

        Inventory playerInventory = new Inventory(null);
        ChestMenu menu = runtime.createMenu(0, playerInventory);
        menu.quickMoveStack(null, 0);

        assertTrue(runtime.getItem(0).isEmpty());
        ItemStack delivered = firstDiamond(playerInventory);
        assertEquals(3, delivered.getCount());
        assertEquals(Component.literal("Shifted"), delivered.get(DataComponents.CUSTOM_NAME));
        assertEquals(CustomData.of(data), delivered.get(DataComponents.CUSTOM_DATA));
        assertNotSame(named, delivered);
    }

    @Test
    void menuStillValidDelegatesAndIsInvoked() {
        AtomicBoolean valid = new AtomicBoolean(false);
        AtomicInteger calls = new AtomicInteger();
        CatalogChestRuntime runtime = new CatalogChestRuntime(
                () -> { },
                player -> {
                    calls.incrementAndGet();
                    return valid.get();
                });
        ChestMenu menu = runtime.createMenu(0, new Inventory(null));

        assertFalse(menu.stillValid(null));
        assertEquals(1, calls.get());

        valid.set(true);
        assertTrue(menu.stillValid(null));
        assertEquals(2, calls.get());
    }

    @Test void vanillaMenusActuallyCallOpenAndCloseCallbacks() {
        AtomicInteger opens = new AtomicInteger(), closes = new AtomicInteger();
        CatalogChestRuntime runtime = new CatalogChestRuntime(() -> {}, player -> true,
            player -> opens.incrementAndGet(), player -> closes.incrementAndGet());
        ChestMenu first = runtime.createMenu(1, new Inventory(null));
        ChestMenu second = runtime.createMenu(2, new Inventory(null));
        assertEquals(2, opens.get());
        first.removed(null);
        assertEquals(1, closes.get());
        second.removed(null);
        assertEquals(2, closes.get());
        assertSame(runtime, second.getContainer());
    }

    private static int chestCount(CatalogChestRuntime runtime, Item item) {
        int total = 0;
        for (int i = 0; i < CatalogChestRuntime.SLOT_COUNT; i++) {
            ItemStack stack = runtime.getItem(i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static int countInInventory(Inventory inventory, Item item) {
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static ItemStack firstDiamond(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(Items.DIAMOND)) {
                return stack;
            }
        }
        throw new AssertionError("no diamond found in inventory");
    }
}
