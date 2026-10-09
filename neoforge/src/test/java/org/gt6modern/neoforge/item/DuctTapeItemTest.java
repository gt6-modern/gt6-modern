// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/**
 * Component/profile/registry-stage tests for the six-ID duct-tape adapter.
 *
 * <p>Scope is limited to item identity, the immutable profile mapping and the
 * per-stack remaining-uses component. No first-use world behavior, player
 * interaction or first-use claim is exercised here; the adapter is a
 * partial-stage shell and these tests must not imply otherwise.
 */
class DuctTapeItemTest {

    private static final ResourceLocation FULL_0 = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12000");
    private static final ResourceLocation USED_0 = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12001");
    private static final ResourceLocation FULL_1 = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12002");
    private static final ResourceLocation USED_1 = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12003");
    private static final ResourceLocation FULL_2 = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12008");
    private static final ResourceLocation USED_2 = ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12009");

    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

@Test
    void sixRegisteredIdsAreDuctapeItemsWithExpectedCapacitiesAndQualities() {
        for (ResourceLocation id : new ResourceLocation[] {FULL_0, USED_0, FULL_1, USED_1, FULL_2, USED_2}) {
            Item item = BuiltInRegistries.ITEM.get(id);
            assertNotSame(Items.AIR, item, id.toString());
            assertTrue(item instanceof DuctTapeItem, id + " must be a DuctTapeItem, was " + item.getClass());
            assertEquals(64, item.getDefaultMaxStackSize(), id + " native max stack size");
            assertEquals(0, new ItemStack(item).getMaxDamage(), id + " max damage");
        }

        assertProfile(DuctTapeStateAdapter.PROFILE_0, FULL_0, USED_0, 10000, 0);
        assertProfile(DuctTapeStateAdapter.PROFILE_1, FULL_1, USED_1, 100000, 1);
        assertProfile(DuctTapeStateAdapter.PROFILE_2, FULL_2, USED_2, 10000000, 2);

        assertTrue(DuctTapeStateAdapter.matchesExactProfile(FULL_0));
        assertTrue(DuctTapeStateAdapter.matchesExactProfile(USED_0));
        assertFalse(DuctTapeStateAdapter.matchesExactProfile(ResourceLocation.fromNamespaceAndPath("gt6modern", "not_a_tape")));
        assertEquals(Optional.empty(), DuctTapeStateAdapter.profileForId(ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_multi_item_random_tools_12xxx")));
    }

@Test
    public void fullCountOneTransmutesPreservingExplicitComponents() {
        ItemStack original = new ItemStack(BuiltInRegistries.ITEM.get(FULL_0));
        original.set(DataComponents.CUSTOM_NAME, Component.literal("named tape"));
        original.set(DataComponents.MAX_STACK_SIZE, 1);
        original.set(DataComponents.MAX_DAMAGE, 300);
        original.set(DataComponents.DAMAGE, 7);
        original.set(Gt6DataComponents.TAPE_REMAINING.get(), 1234);
        ItemStack before = original.copy();
        ItemStack result = DuctTapeStateAdapter.initializeForUse(original);
        assertNotSame(original, result);
        assertEquals(BuiltInRegistries.ITEM.get(USED_0), result.getItem());
        assertEquals(1, result.getCount());
        assertEquals(Component.literal("named tape"), result.get(DataComponents.CUSTOM_NAME));
        assertEquals(1, result.get(DataComponents.MAX_STACK_SIZE));
        assertEquals(300, result.get(DataComponents.MAX_DAMAGE));
        assertEquals(7, result.get(DataComponents.DAMAGE));
        assertEquals(10000, result.get(Gt6DataComponents.TAPE_REMAINING.get()));
        assertTrue(ItemStack.matches(before, original));
    }

@Test
    void usedCountAndUnknownStayUnchanged() {
        ItemStack used = new ItemStack(BuiltInRegistries.ITEM.get(USED_0));
        used.set(DataComponents.DAMAGE, 7);
        assertSame(used, DuctTapeStateAdapter.initializeForUse(used));
        assertEquals(7, used.get(DataComponents.DAMAGE));
        assertFalse(used.has(Gt6DataComponents.TAPE_REMAINING.get()));
        assertEquals(0, DuctTapeStateAdapter.remaining(used));

        ItemStack full64 = new ItemStack(BuiltInRegistries.ITEM.get(FULL_0), 64);
        ItemStack before = full64.copy();
        assertSame(full64, DuctTapeStateAdapter.initializeForUse(full64));
        assertEquals(true, ItemStack.matches(before, full64));
        assertEquals(64, full64.getCount());
        assertFalse(full64.has(Gt6DataComponents.TAPE_REMAINING.get()));

        ItemStack unknown = new ItemStack(Items.STICK);
        assertSame(unknown, DuctTapeStateAdapter.initializeForUse(unknown));
        assertFalse(unknown.has(Gt6DataComponents.TAPE_REMAINING.get()));
        assertEquals(0, DuctTapeStateAdapter.remaining(unknown));
    }

@Test
void usedStackRoundtripPreservesComponents() {
    ItemStack used = new ItemStack(BuiltInRegistries.ITEM.get(USED_0), 3);
    used.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("roundtrip tape"));
    used.set(Gt6DataComponents.TAPE_REMAINING.get(), 1234);
    used.set(DataComponents.DAMAGE, 7);
    CompoundTag saved = (CompoundTag) used.saveOptional(REGISTRIES);
    ItemStack restored = ItemStack.parseOptional(REGISTRIES, saved);
    assertEquals(3, restored.getCount());
    assertTrue(ItemStack.isSameItemSameComponents(used, restored));
    assertEquals(1234, restored.get(Gt6DataComponents.TAPE_REMAINING.get()));
    assertEquals(7, restored.get(DataComponents.DAMAGE));
    DuctTapeStateAdapter.writeRemaining(restored, 10000);
    assertEquals(10000, DuctTapeStateAdapter.remaining(restored));
    DuctTapeStateAdapter.writeRemaining(restored, 0);
    assertFalse(restored.has(Gt6DataComponents.TAPE_REMAINING.get()));
    assertEquals(0, DuctTapeStateAdapter.remaining(restored));
}

    private static void assertProfile(DuctTapeStateAdapter.Profile profile, ResourceLocation fullId, ResourceLocation usedId, int capacity, int quality) {
        assertEquals(fullId, profile.fullId());
        assertEquals(usedId, profile.usedId());
        assertEquals(capacity, profile.capacity());
        assertEquals(quality, profile.quality());
    }
}
