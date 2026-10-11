// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.filter.FilterProfile;
import org.gt6modern.neoforge.registration.Gt6Menus;
import org.junit.jupiter.api.Test;

/** Client/snapshot contract; real-player authority is exercised by native GameTests. */
class FilterMenuTest {
    @Test
    void twoRegisteredMenuFamiliesUseTheExactSourceCoordinates() {
        FilterMenu grid = FilterMenu.new54(1, new Inventory(null));
        assertSame(Gt6Menus.FILTER.get(), grid.getType());
        assertEquals(90, grid.slots.size());
        assertEquals(54, grid.ghostCount());
        for (int i = 0; i < 54; i++) {
            assertEquals(8 + i % 9 * 18, grid.getSlot(i).x);
            assertEquals(18 + i / 9 * 18, grid.getSlot(i).y);
        }
        assertEquals(139, grid.getSlot(54).y);
        assertEquals(197, grid.getSlot(81).y);

        FilterMenu prefix = FilterMenu.prefix1(2, new Inventory(null));
        assertSame(Gt6Menus.FILTER_PREFIX.get(), prefix.getType());
        assertEquals(37, prefix.slots.size());
        assertEquals(80, prefix.getSlot(0).x);
        assertEquals(35, prefix.getSlot(0).y);
        assertEquals(84, prefix.getSlot(1).y);
        assertEquals(142, prefix.getSlot(28).y);
        assertTrue(prefix.prefixMenu());
        assertFalse(grid.prefixMenu());
    }

    @Test
    void everyGhostRefusesVanillaInsertionExtractionDragAndCollect() {
        for (FilterMenu menu : new FilterMenu[] {
            FilterMenu.new54(1, new Inventory(null)), FilterMenu.prefix1(2, new Inventory(null))}) {
            for (int i = 0; i < menu.ghostCount(); i++) {
                var slot = menu.getSlot(i);
                slot.set(new ItemStack(Items.DIAMOND));
                assertTrue(slot.isFake());
                assertFalse(slot.mayPlace(new ItemStack(Items.DIAMOND)));
                assertFalse(slot.mayPickup(null));
                assertFalse(menu.canDragTo(slot));
                assertFalse(menu.canTakeItemForPickAll(new ItemStack(Items.DIAMOND), slot));
                assertTrue(slot.remove(64).isEmpty());
                assertTrue(slot.safeTake(64, 64, null).isEmpty());
                assertEquals(64, slot.safeInsert(new ItemStack(Items.DIAMOND, 64)).getCount());
                assertEquals(1, slot.getItem().getCount());
                assertEquals(1, slot.getMaxStackSize());
            }
            var playerSlot = menu.getSlot(menu.ghostCount());
            assertFalse(playerSlot.isFake());
            assertTrue(playerSlot.mayPlace(new ItemStack(Items.DIAMOND)));
            assertTrue(playerSlot.mayPickup(null));
            assertTrue(menu.canDragTo(playerSlot));
            assertTrue(menu.canTakeItemForPickAll(new ItemStack(Items.DIAMOND), playerSlot));
        }
    }

    @Test
    void vanillaSlotAndDataSynchronizationPreservesComponents() {
        FilterMenu client = FilterMenu.new54(7, new Inventory(null));
        ItemStack display = new ItemStack(Items.DIAMOND);
        display.set(DataComponents.CUSTOM_NAME, Component.literal("sample"));
        CompoundTag payload = new CompoundTag();
        payload.putString("original", "preserved");
        CompoundTag marker = new CompoundTag();
        marker.putString("mode", "EXACT");
        payload.put(FilterMenu.DISPLAY_TAG, marker);
        display.set(DataComponents.CUSTOM_DATA, CustomData.of(payload));
        client.setItem(12, 3, display.copy());
        assertTrue(ItemStack.matches(display, client.getSlot(12).getItem()));
        assertEquals(3, client.getStateId());
        client.setData(0, 1);
        client.setData(1, Direction.UP.get3DDataValue());
        client.setData(2, Direction.UP.get3DDataValue());
        client.setData(3, FilterProfile.BOTH.ordinal());
        assertTrue(client.inverted());
        assertEquals(Direction.UP, client.front());
        assertEquals(Direction.UP, client.second());
        assertEquals(FilterProfile.BOTH, client.profile());
    }

    @Test
    void unownedClientActionsNeverGrantGhostStacks() {
        FilterMenu client = FilterMenu.new54(1, new Inventory(null));
        client.getSlot(0).set(new ItemStack(Items.DIAMOND));
        for (ClickType type : ClickType.values()) {
            for (int button : new int[] {0, 1, 2, 8, 40}) {
                client.clicked(0, button, type, null);
                assertTrue(client.getCarried().isEmpty());
                assertEquals(1, client.getSlot(0).getItem().getCount());
            }
        }
        assertTrue(client.quickMoveStack(null, 0).isEmpty());
        assertTrue(client.quickMoveStack(null, 54).isEmpty());
        assertTrue(client.quickMoveStack(null, Integer.MAX_VALUE).isEmpty());
        assertFalse(client.isGhostSlot(-1));
        assertFalse(client.isGhostSlot(54));
    }

    @Test
    void prefixDisplayResolvesOncePerTenTickBucketAndOnTimeRewind() {
        AtomicLong clock = new AtomicLong();
        AtomicInteger resolutions = new AtomicInteger();
        var cache = new FilterMenu.PrefixDisplayCache(() -> {
            resolutions.incrementAndGet();
            return FilterPrefixResolver.representative("plate_curved", clock.get());
        });
        ItemStack first = cache.snapshot("plate_curved", 0);
        assertFalse(first.isEmpty());
        for (long tick = 0; tick < 10; tick++) {
            clock.set(tick);
            assertTrue(ItemStack.matches(first, cache.snapshot("plate_curved", tick)));
            assertTrue(ItemStack.matches(first, cache.snapshot("plate_curved", tick)));
        }
        assertEquals(1, resolutions.get(), "tick and full-state broadcasts share one resolution");
        clock.set(10);
        ItemStack second = cache.snapshot("plate_curved", clock.get());
        assertEquals(2, resolutions.get());
        assertFalse(ItemStack.isSameItemSameComponents(first, second), "next source representative");
        clock.set(19);
        assertTrue(ItemStack.matches(second, cache.snapshot("plate_curved", clock.get())));
        assertEquals(2, resolutions.get());
        clock.set(15);
        cache.snapshot("plate_curved", clock.get());
        assertEquals(3, resolutions.get(), "same-bucket rewind invalidates");
        cache.snapshot("plate_curved", clock.get());
        assertEquals(3, resolutions.get(), "same tick is not a rewind");
        clock.set(5);
        assertTrue(ItemStack.matches(first, cache.snapshot("plate_curved", clock.get())));
        assertEquals(4, resolutions.get(), "earlier bucket invalidates");
        clock.set(-1);
        cache.snapshot("plate_curved", clock.get());
        assertEquals(5, resolutions.get(), "negative time uses floor division");
        clock.set(0);
        cache.snapshot("plate_curved", clock.get());
        assertEquals(6, resolutions.get(), "forward bucket after negative time invalidates");
    }

    @Test
    void prefixCacheCopiesPrivatelyAndRefreshesChangedProvidersAtNextBucket() {
        AtomicInteger resolutions = new AtomicInteger();
        ItemStack original = new ItemStack(Items.STICK, 17);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("provider"));
        AtomicReference<ItemStack> provider = new AtomicReference<>(original);
        var cache = new FilterMenu.PrefixDisplayCache(() -> {
            resolutions.incrementAndGet();
            return provider.get();
        });
        ItemStack first = cache.snapshot("ingot", 3);
        assertEquals(1, first.getCount());
        assertEquals(17, original.getCount());
        first.set(DataComponents.CUSTOM_NAME, Component.literal("mutated display"));
        original.set(DataComponents.CUSTOM_NAME, Component.literal("mutated provider"));
        assertEquals(Component.literal("provider"), cache.snapshot("ingot", 3).get(DataComponents.CUSTOM_NAME));
        assertEquals(1, resolutions.get());

        // A tag/provider change within the bucket cannot create a permanent stale list.
        provider.set(new ItemStack(Items.STONE, 23));
        assertTrue(cache.snapshot("ingot", 9).is(Items.STICK));
        assertEquals(1, resolutions.get());
        assertTrue(cache.snapshot("ingot", 10).is(Items.STONE));
        assertEquals(2, resolutions.get());
        cache.snapshot("plate", 10);
        assertEquals(3, resolutions.get(), "new prefix is immediate");
        assertTrue(cache.snapshot("", 10).isEmpty());
        assertEquals(3, resolutions.get(), "clearing does not resolve any provider");
        cache.snapshot("plate", 10);
        assertEquals(4, resolutions.get());
        provider.set(ItemStack.EMPTY);
        assertTrue(cache.snapshot("bottle", 10).isEmpty());
        assertTrue(cache.snapshot("bottle", 11).isEmpty());
        assertEquals(5, resolutions.get(), "empty representative is also cached");
        cache.clear();
        provider.set(new ItemStack(Items.DIRT));
        assertTrue(cache.snapshot("bottle", 11).is(Items.DIRT));
        assertEquals(6, resolutions.get(), "discarding releases the previous cached state");
    }

    @Test
    void serverPrefixMenuReconcilesCopiesAndPrefixChangesWithinOneBucket() {
        var entry = MachineCatalog.loadDefault().getByLegacyId(FilterProfile.PREFIX.legacyId()).getFirst();
        var host = new MachineBlockEntity(BlockEntityType.FURNACE, BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState(), entry);
        var runtime = new FilterRuntime(host, entry, () -> true);
        assertTrue(runtime.selectPrefix(new ItemStack(Items.IRON_INGOT)));
        FilterMenu menu = new FilterMenu(11, new Inventory(null), runtime);
        ItemStack original = menu.getSlot(0).getItem().copy();
        assertFalse(original.isEmpty());
        assertEquals("ingot", displayPrefix(original));
        menu.getSlot(0).getItem().setCount(42);
        menu.getSlot(0).getItem().set(DataComponents.CUSTOM_NAME, Component.literal("mutated ghost"));
        menu.broadcastChanges();
        assertTrue(ItemStack.matches(original, menu.getSlot(0).getItem()));
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND));
        menu.broadcastFullState();
        assertTrue(ItemStack.matches(original, menu.getSlot(0).getItem()));

        assertTrue(runtime.selectPrefix(new ItemStack(Items.DIAMOND)));
        menu.broadcastChanges();
        assertEquals("gem", displayPrefix(menu.getSlot(0).getItem()));
        assertTrue(runtime.clearRule(0));
        menu.broadcastFullState();
        assertTrue(menu.getSlot(0).getItem().isEmpty());
        assertTrue(runtime.selectPrefix(new ItemStack(Items.IRON_INGOT)));
        menu.broadcastChanges();
        assertTrue(ItemStack.matches(original, menu.getSlot(0).getItem()));
    }

    private static String displayPrefix(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
            .copyTag().getCompound(FilterMenu.DISPLAY_TAG).getString("prefix");
    }
}
