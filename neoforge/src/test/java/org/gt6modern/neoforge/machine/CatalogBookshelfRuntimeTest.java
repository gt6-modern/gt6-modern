// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.Test;

class CatalogBookshelfRuntimeTest {
    private static final HolderLookup.Provider REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static CatalogBookshelfRuntime runtime() {
        return new CatalogBookshelfRuntime(() -> {}, () -> {}, () -> true, (side, stack) -> true, (side, stack) -> true);
    }

    @Test void restartTestsAreOptInAndNeverAutoDiscovered() {
        String property = "gt6modern.bookshelfRestartTests";
        String previous = System.getProperty(property);
        try {
            assertNull(B04BookshelfRestartGameTests.class.getAnnotation(
                net.neoforged.neoforge.gametest.GameTestHolder.class), "restart gates must not join normal full suites");
            var subscriber = B04BookshelfRestartGameTests.class.getAnnotation(
                net.neoforged.fml.common.EventBusSubscriber.class);
            assertNotNull(subscriber);
            assertEquals("gt6modern", subscriber.modid());
            assertEquals(net.neoforged.fml.common.EventBusSubscriber.Bus.MOD, subscriber.bus());
            for (String value : new String[] {null, "false", "true"}) {
                if (value == null) System.clearProperty(property); else System.setProperty(property, value);
                var methods = new java.util.HashSet<java.lang.reflect.Method>();
                B04BookshelfRestartGameTests.registerRestartTests(
                    new net.neoforged.neoforge.event.RegisterGameTestsEvent(methods));
                if (!"true".equals(value)) {
                    assertTrue(methods.isEmpty(), "missing/false opt-in must register nothing");
                    continue;
                }
                // NeoForge 21.1.230 register(Class) visits every method; its test registry
                // consumes only annotated GameTest/GameTestGenerator methods afterwards.
                var tests = methods.stream().filter(method -> method.isAnnotationPresent(
                    net.minecraft.gametest.framework.GameTest.class)).toList();
                assertEquals(java.util.Set.of("prepareBookshelvesForRestart", "verifyRestartAndRemoveExactlyOnce",
                    "verifySecondRestartHasNoDuplicateDrops"), tests.stream().map(java.lang.reflect.Method::getName)
                    .collect(java.util.stream.Collectors.toSet()));
                assertEquals(3, tests.size());
                assertFalse(methods.stream().anyMatch(method -> method.isAnnotationPresent(
                    net.minecraft.gametest.framework.GameTestGenerator.class)), "restart class must not generate extra tests");
                for (var method : tests) {
                    var test = method.getAnnotation(net.minecraft.gametest.framework.GameTest.class);
                    assertEquals("gt6modern", test.templateNamespace());
                    assertTrue(test.manualOnly());
                }
            }
        } finally {
            if (previous == null) System.clearProperty(property); else System.setProperty(property, previous);
        }
    }

    @Test void allTwentyEightSlotsHoldExactlyOneWithoutMutatingSimulationInputs() {
        var shelf = runtime();
        var input = new ItemStack(Items.BOOK, 4);
        for (Direction side : Direction.values()) {
            var view = shelf.itemHandler(side);
            assertEquals(28, view.getSlots());
            for (int slot = 0; slot < 28; slot++) {
                assertEquals(1, view.getSlotLimit(slot));
                assertEquals(3, view.insertItem(slot, input, true).getCount());
                assertTrue(shelf.stackInSlot(slot).isEmpty());
                assertEquals(3, view.insertItem(slot, input, false).getCount());
                assertEquals(4, input.getCount());
                assertSame(input, view.insertItem(slot, input, false));
                assertEquals(1, view.extractItem(slot, 99, true).getCount());
                assertEquals(1, shelf.stackInSlot(slot).getCount());
                assertEquals(1, view.extractItem(slot, 99, false).getCount());
                assertTrue(shelf.stackInSlot(slot).isEmpty());
            }
        }
        assertEquals(1, shelf.itemHandler(null).insertItem(0, new ItemStack(Items.DIAMOND), false).getCount());
        assertFalse(shelf.itemHandler(null).isItemValid(0, new ItemStack(Items.SPRUCE_BUTTON)));
        assertThrows(IndexOutOfBoundsException.class, () -> shelf.stackInSlot(28));
    }

    @Test void everySpecialDisplayItemAutomatesInButOnlyRetrievesManually() {
        for (var item : new net.minecraft.world.item.Item[] {Items.OAK_BUTTON, Items.STONE_BUTTON, Items.LEVER, Items.REDSTONE_TORCH, Items.COBBLESTONE}) {
            var shelf = runtime();
            for (Direction side : Direction.values()) {
                assertTrue(shelf.itemHandler(side).insertItem(0, new ItemStack(item), false).isEmpty());
                assertTrue(shelf.itemHandler(side).extractItem(0, 1, false).isEmpty());
                Inventory player = new Inventory(null);
                assertTrue(shelf.retrieve(0, player));
                assertTrue(player.getItem(player.selected).is(item));
            }
        }
    }

    @Test void sourceInventoryOrderingAndFullInventoryAreAtomic() {
        var shelf = runtime();
        Inventory player = new Inventory(null);
        player.selected = 0;
        player.setItem(3, new ItemStack(Items.BOOK, 6));
        shelf.itemHandler(null).insertItem(0, new ItemStack(Items.BOOK), false);
        assertTrue(shelf.retrieve(0, player));
        assertEquals(7, player.getItem(3).getCount());
        assertTrue(player.getItem(0).isEmpty(), "existing nonselected stacks are merged first");
        for (int i = 0; i < 36; i++) player.setItem(i, new ItemStack(Items.DIAMOND, 64));
        shelf.itemHandler(null).insertItem(1, new ItemStack(Items.WRITTEN_BOOK), false);
        assertFalse(shelf.retrieve(1, player));
        assertTrue(shelf.stackInSlot(1).is(Items.WRITTEN_BOOK));
        player.setItem(0, ItemStack.EMPTY);
        assertTrue(shelf.retrieve(1, player));
        assertTrue(player.getItem(0).is(Items.WRITTEN_BOOK));
    }

    @Test void buttonPulseLatchAndRemovalKeepSourceState() {
        AtomicInteger signals = new AtomicInteger();
        var shelf = new CatalogBookshelfRuntime(() -> {}, signals::incrementAndGet, () -> true, (s, i) -> true, (s, i) -> true);
        Inventory player = new Inventory(null);
        assertTrue(shelf.click(0, false, new ItemStack(Items.OAK_BUTTON), player));
        assertEquals(0, shelf.weakSignal());
        assertTrue(shelf.click(0, false, ItemStack.EMPTY, player));
        for (int i = 0; i < 119; i++) shelf.tick();
        assertEquals(1, shelf.redstoneDelay());
        assertEquals(15, shelf.weakSignal());
        shelf.click(0, false, ItemStack.EMPTY, player);
        assertEquals(120, shelf.redstoneDelay());
        shelf.retrieve(0, player);
        for (int i = 0; i < 120; i++) shelf.tick();
        assertEquals(0, shelf.weakSignal());
        assertEquals(3, signals.get());
        shelf.click(0, false, new ItemStack(Items.LEVER), player);
        shelf.click(0, false, ItemStack.EMPTY, player);
        shelf.click(0, true, ItemStack.EMPTY, player);
        for (int i = 0; i < 150; i++) shelf.tick();
        assertEquals(-1, shelf.redstoneDelay());
        shelf.click(1, false, new ItemStack(Items.REDSTONE_TORCH), player);
        shelf.click(1, false, ItemStack.EMPTY, player);
        assertEquals(0, shelf.weakSignal());
    }

    @Test void fullComponentPersistenceAndMalformedLoadDoNotPartiallyCommit() {
        var shelf = runtime();
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.CUSTOM_NAME, Component.literal("Actual authored contents"));
        CompoundTag custom = new CompoundTag(); custom.putString("author", "source-roundtrip");
        book.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        shelf.itemHandler(null).insertItem(27, book, false);
        shelf.click(0, false, new ItemStack(Items.LEVER), new Inventory(null));
        shelf.click(0, false, ItemStack.EMPTY, new Inventory(null));
        var saved = shelf.save(REGISTRIES);
        var loaded = runtime(); loaded.load(saved, REGISTRIES);
        assertTrue(ItemStack.isSameItemSameComponents(book, loaded.stackInSlot(27)));
        assertEquals(-1, loaded.redstoneDelay());
        assertEquals(1.0F / 12, loaded.enchantPowerBonus());
        var malformed = saved.copy();
        malformed.getList("Items", Tag.TAG_COMPOUND).getCompound(0).putInt("count", 2);
        assertThrows(IllegalArgumentException.class, () -> loaded.load(malformed, REGISTRIES));
        assertEquals(saved, loaded.save(REGISTRIES));
        var duplicate = saved.copy(); ListTag list = duplicate.getList("Items", Tag.TAG_COMPOUND); list.add(list.getCompound(0).copy());
        assertThrows(IllegalArgumentException.class, () -> loaded.load(duplicate, REGISTRIES));
        var future = saved.copy(); future.putInt("schema_version", 2);
        assertThrows(IllegalArgumentException.class, () -> loaded.load(future, REGISTRIES));
    }

    @Test void visualProjectionIsBoundedForTwentyEightLargeWrittenBooks() throws Exception {
        var server = runtime();
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        var page = net.minecraft.server.network.Filterable.<net.minecraft.network.chat.Component>passThrough(Component.literal("book text ".repeat(512)));
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new net.minecraft.world.item.component.WrittenBookContent(
            net.minecraft.server.network.Filterable.passThrough("Large valid book"), "Author", 0,
            java.util.Collections.nCopies(16, page), true));
        for (int slot = 0; slot < 28; slot++) assertTrue(server.itemHandler(null).insertItem(slot, book.copy(), false).isEmpty());
        assertTrue(server.displayTier(0) > 0, "large-book fixture must have a rendered tier");
        CompoundTag persisted = server.save(REGISTRIES);
        assertTrue(encodedSize(persisted) > 1_000_000, "fixture must expose full-inventory packet amplification");
        CompoundTag visual = server.saveVisual(REGISTRIES);
        assertEquals(java.util.Set.of("schema_version", "size", "display_tiers"), visual.getAllKeys());
        assertTrue(encodedSize(visual) < 256, "visual payload must remain fixed-size");
        var client = runtime();
        client.loadVisual(visual, REGISTRIES);
        var restored = runtime();
        restored.load(persisted, REGISTRIES);
        for (int slot = 0; slot < 28; slot++) {
            assertEquals(server.displayTier(slot), client.displayTier(slot));
            assertTrue(client.stackInSlot(slot).isEmpty());
            assertTrue(ItemStack.isSameItemSameComponents(book, restored.stackInSlot(slot)));
            assertTrue(ItemStack.isSameItemSameComponents(book, server.stackInSlot(slot)));
        }
        assertEquals(persisted, server.save(REGISTRIES));
    }

    @Test void visualDecodeIsAtomicAndCannotOverwritePersistentInventoryOrRedstone() {
        var server = runtime();
        server.itemHandler(null).insertItem(0, new ItemStack(Items.BOOK), false);
        CompoundTag valid = server.saveVisual(REGISTRIES);
        var client = runtime();
        client.itemHandler(null).insertItem(0, new ItemStack(Items.ENCHANTED_BOOK), false);
        client.click(1, false, new ItemStack(Items.LEVER), new Inventory(null));
        client.click(1, false, ItemStack.EMPTY, new Inventory(null));
        CompoundTag before = client.save(REGISTRIES);
        client.loadVisual(valid, REGISTRIES);
        assertEquals(server.displayTier(0), client.displayTier(0));
        assertEquals(before, client.save(REGISTRIES));
        for (int invalid = 0; invalid < 6; invalid++) {
            CompoundTag bad = valid.copy();
            switch (invalid) {
                case 0 -> bad.putInt("schema_version", 2);
                case 1 -> bad.putInt("size", 27);
                case 2 -> bad.remove("display_tiers");
                case 3 -> bad.putIntArray("display_tiers", new int[27]);
                case 4 -> { int[] tiers = new int[28]; tiers[27] = -1; bad.putIntArray("display_tiers", tiers); }
                case 5 -> { int[] tiers = new int[28]; tiers[27] = 256; bad.putIntArray("display_tiers", tiers); }
                default -> throw new AssertionError();
            }
            assertThrows(IllegalArgumentException.class, () -> client.loadVisual(bad, REGISTRIES));
            assertEquals(server.displayTier(0), client.displayTier(0));
            assertEquals(before, client.save(REGISTRIES));
        }
        valid.getIntArray("display_tiers")[0] = 255;
        assertEquals(server.displayTier(0), client.displayTier(0), "decoded tiers must be detached from the packet");
        client.loadVisual(runtime().saveVisual(REGISTRIES), REGISTRIES);
        assertEquals(0, client.displayTier(0), "empty replacement must clear the previous display");
        assertEquals(before, client.save(REGISTRIES));
        client.load(before, REGISTRIES);
        assertEquals(org.gt6modern.neoforge.recipe.OreDictionaryBookRegistry.tier(client.stackInSlot(0)).orElseThrow(),
            client.displayTier(0), "persistent load must discard the old client projection");
    }

    private static int encodedSize(CompoundTag tag) throws java.io.IOException {
        var bytes = new java.io.ByteArrayOutputStream();
        try (var output = new java.io.DataOutputStream(bytes)) { net.minecraft.nbt.NbtIo.write(tag, output); }
        return bytes.size();
    }

    @Test void cachedHandlersObserveCoversAndOwnershipAndRemovalDropsOnce() {
        AtomicBoolean active = new AtomicBoolean(true), cover = new AtomicBoolean(false);
        var shelf = new CatalogBookshelfRuntime(() -> {}, () -> {}, active::get,
            (s, i) -> !cover.get(), (s, i) -> !cover.get());
        var cached = shelf.itemHandler(Direction.UP);
        cached.insertItem(0, new ItemStack(Items.ENCHANTED_BOOK), false);
        cover.set(true);
        assertTrue(cached.extractItem(0, 1, false).isEmpty());
        assertEquals(1, cached.insertItem(1, new ItemStack(Items.BOOK), false).getCount());
        cover.set(false); active.set(false);
        assertTrue(cached.getStackInSlot(0).isEmpty());
        assertTrue(cached.extractItem(0, 1, false).isEmpty());
        active.set(true);
        assertEquals(1, shelf.takeContentsForRemoval().size());
        assertTrue(shelf.takeContentsForRemoval().isEmpty());
        assertTrue(cached.getStackInSlot(0).isEmpty());
        assertFalse(cached.isItemValid(0, new ItemStack(Items.BOOK)));
    }
    @Test void sixtyMaterialIdentitiesUseMagicalBonusAndUnchangedBookWeights() {
        for (var variant : org.gt6modern.core.machine.MaterialStorageVariant.all()) {
            if (!variant.bookshelf()) continue;
            assertTrue(CatalogBookshelfRuntime.handles(variant.entry()));
            var shelf = new CatalogBookshelfRuntime(variant.magical(), () -> {}, () -> {}, () -> true, (side, stack) -> true, (side, stack) -> true);
            float base = variant.magical() ? 1.0F : 0.0F;
            assertEquals(base, shelf.enchantPowerBonus());
            shelf.itemHandler(null).insertItem(0, new ItemStack(Items.BOOK), false);
            shelf.itemHandler(null).insertItem(1, new ItemStack(Items.ENCHANTED_BOOK), false);
            assertEquals(base + 3F / 12F, shelf.enchantPowerBonus());
            var loaded = new CatalogBookshelfRuntime(variant.magical(), () -> {}, () -> {}, () -> true, (side, stack) -> true, (side, stack) -> true);
            loaded.load(shelf.save(REGISTRIES), REGISTRIES);
            assertEquals(shelf.enchantPowerBonus(), loaded.enchantPowerBonus());
        }
    }

    @Test void materialRestartGatesRemainExplicitAndOutsideDefaultDiscovery() {
        String property = "gt6modern.materialStorageRestartTests"; String previous = System.getProperty(property);
        try {
            assertNull(B04MaterialStorageRestartGameTests.class.getAnnotation(net.neoforged.neoforge.gametest.GameTestHolder.class));
            for (String enabled : new String[]{"false", "true"}) {
                System.setProperty(property, enabled); var methods = new java.util.HashSet<java.lang.reflect.Method>();
                B04MaterialStorageRestartGameTests.register(new net.neoforged.neoforge.event.RegisterGameTestsEvent(methods));
                var tests = methods.stream().filter(method -> method.isAnnotationPresent(net.minecraft.gametest.framework.GameTest.class)).toList();
                assertEquals(enabled.equals("true") ? 3 : 0, tests.size());
                for (var method : tests) assertTrue(method.getAnnotation(net.minecraft.gametest.framework.GameTest.class).manualOnly());
            }
        } finally { if (previous == null) System.clearProperty(property); else System.setProperty(property, previous); }
    }

}
