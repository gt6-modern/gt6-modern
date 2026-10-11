// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.junit.jupiter.api.Test;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

class MassStoragePortableTest {

    private static final MachineCatalogEntry ENTRY =
            MachineCatalog.loadDefault().entries().stream()
                    .filter(CatalogMassStorageRuntime::handles)
                    .findFirst()
                    .orElseThrow();

    private static final Item EXPECTED_ITEM =
            BuiltInRegistries.ITEM.get(ResourceLocation.parse(ENTRY.id().toString()));

    private static final Item OTHER_ITEM = BuiltInRegistries.ITEM.get(ResourceLocation.parse("minecraft:stone"));

    private static final HolderLookup.Provider REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static CatalogMassStorageRuntime newRuntime() {
        return new CatalogMassStorageRuntime(
                CatalogMassStorageRuntime.capacityFor(ENTRY), () -> {
        }, () -> true);
    }

    private static ItemStack machineStack(int count, boolean customName) {
        ItemStack stack = new ItemStack(EXPECTED_ITEM, count);
        if (customName) {
            stack.set(DataComponents.CUSTOM_NAME,
                    net.minecraft.network.chat.Component.literal("named"));
        }
        return stack;
    }

    private static ItemStack stoneStack(int count) {
        return new ItemStack(OTHER_ITEM, count);
    }

    private static void fillFive(CatalogMassStorageRuntime runtime) {
        runtime.insert(stoneStack(5), false);
        runtime.setMode(MassStorageState.MODE_SEALED);
    }

    @Test
    void decorateDropsCopiesOnlyFirstEligibleAndPreservesLists() {
        CatalogMassStorageRuntime runtime = newRuntime();
        fillFive(runtime);
        CompoundTag payload = runtime.previewPortableState(REGISTRIES, false);

        CompoundTag marker = new CompoundTag();
        marker.putString("marker", "keep");
        ItemStack eligible = machineStack(1, true);
        CompoundTag eligibleCustom = eligible.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        eligibleCustom.put("unrelated", marker);
        eligible.set(DataComponents.CUSTOM_DATA, CustomData.of(eligibleCustom));

        ItemStack untouched = stoneStack(2);
        ItemStack big = machineStack(64, false);
        ItemStack second = machineStack(1, false);

        ItemStack untouchedSnapshot = untouched.copy();
        ItemStack bigSnapshot = big.copy();
        ItemStack secondSnapshot = second.copy();
        ItemStack eligibleSnapshot = eligible.copy();

        List<ItemStack> input = List.of(untouched, big, eligible, second);
        List<ItemStack> result = MassStoragePortable.decorateDrops(input, EXPECTED_ITEM, ENTRY, payload);

        assertTrue(ItemStack.isSameItemSameComponents(untouched, untouchedSnapshot));
        assertEquals(untouchedSnapshot.getCount(), untouched.getCount());
        assertTrue(ItemStack.isSameItemSameComponents(big, bigSnapshot));
        assertEquals(bigSnapshot.getCount(), big.getCount());
        assertTrue(ItemStack.isSameItemSameComponents(second, secondSnapshot));
        assertEquals(secondSnapshot.getCount(), second.getCount());
        assertTrue(ItemStack.isSameItemSameComponents(eligible, eligibleSnapshot));
        assertEquals(eligibleSnapshot.getCount(), eligible.getCount());

        assertEquals(4, result.size());
        assertSame(untouched, result.get(0));
        assertSame(big, result.get(1));
        assertSame(second, result.get(3));
        assertEquals(2, result.get(0).getCount());
        assertEquals(64, result.get(1).getCount());

        ItemStack decorated = result.get(2);
        assertTrue(decorated != eligible);
        assertEquals(1, decorated.getCount());
        assertFalse(decorated.isEmpty());
        assertEquals(Integer.valueOf(1), decorated.get(DataComponents.MAX_STACK_SIZE));

        CustomData decoratedCustom = decorated.get(DataComponents.CUSTOM_DATA);
        assertTrue(decoratedCustom != null);
        CompoundTag decoratedTag = decoratedCustom.copyTag();
        assertTrue(decoratedTag.contains("unrelated"));
        assertEquals("keep", decoratedTag.getCompound("unrelated").getString("marker"));
        assertTrue(decorated.get(DataComponents.CUSTOM_NAME) != null);

        Optional<CompoundTag> read = MassStoragePortable.read(decorated, EXPECTED_ITEM, ENTRY, REGISTRIES);
        assertTrue(read.isPresent());
        assertEquals(5, read.get().getInt("whole"));

        List<ItemStack> empty = MassStoragePortable.decorateDrops(List.of(), EXPECTED_ITEM, ENTRY, payload);
        assertTrue(empty.isEmpty());
    }

    @Test
    void noContentStateKeepsMaxStackAndRejectsMerging() {
        CatalogMassStorageRuntime emptyRuntime = newRuntime();
        CompoundTag emptyState = emptyRuntime.save(REGISTRIES);
        assertEquals(0, emptyState.getInt("whole"));
        assertEquals(0L, emptyState.getLong("partial"));

        ItemStack decorated = machineStack(1, false);
        CompoundTag custom = new CompoundTag();
        CompoundTag envelope = new CompoundTag();
        envelope.putInt("schema", 1);
        envelope.putString("machine_id", ENTRY.id().toString());
        envelope.put("state", emptyState.copy());
        custom.put(MassStoragePortable.ROOT_KEY, envelope);
        custom.putString("unrelated", "keep");
        decorated.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        decorated.set(DataComponents.MAX_STACK_SIZE, 32);

        ItemStack big = machineStack(64, false);
        Optional<CompoundTag> bigRead = MassStoragePortable.read(big, EXPECTED_ITEM, ENTRY, REGISTRIES);
        assertFalse(bigRead.isPresent());
        assertEquals(64, big.getCount());

        List<ItemStack> input = List.of(stoneStack(2), machineStack(64, false), decorated, machineStack(1, false));
        List<ItemStack> result = MassStoragePortable.decorateDrops(input, EXPECTED_ITEM, ENTRY, emptyState);

        assertEquals(4, result.size());
        assertEquals(64, result.get(1).getCount());
        assertEquals(Integer.valueOf(32), result.get(2).get(DataComponents.MAX_STACK_SIZE));
        assertEquals("keep", result.get(2).get(DataComponents.CUSTOM_DATA).copyTag().getString("unrelated"));

        CatalogMassStorageRuntime filledRuntime = newRuntime();
        fillFive(filledRuntime);
        CompoundTag filledPayload = filledRuntime.previewPortableState(REGISTRIES, false);
        ItemStack filledOne = MassStoragePortable.decorateDrops(
                List.of(machineStack(1, false)), EXPECTED_ITEM, ENTRY, filledPayload).get(0);
        assertFalse(ItemEntity.areMergable(filledOne, filledOne.copy()));
    }

    @Test
    void readRejectsInvalidPayloadsWithoutMutatingInput() {
        CatalogMassStorageRuntime runtime = newRuntime();
        fillFive(runtime);
        CompoundTag payload = runtime.previewPortableState(REGISTRIES, false);

        List<ItemStack> decoratedList =
                MassStoragePortable.decorateDrops(List.of(machineStack(1, false)), EXPECTED_ITEM, ENTRY, payload);
        ItemStack filled = decoratedList.get(0);

        ItemStack wrongCount = filled.copyWithCount(2);
        IllegalArgumentException countFailure = assertThrows(IllegalArgumentException.class,
                () -> MassStoragePortable.read(wrongCount, EXPECTED_ITEM, ENTRY, REGISTRIES));
        assertTrue(countFailure != null);
        assertEquals(2, wrongCount.getCount());

        ItemStack wrongItem = new ItemStack(OTHER_ITEM, 1);
        wrongItem.set(DataComponents.CUSTOM_DATA, filled.get(DataComponents.CUSTOM_DATA));
        assertThrows(IllegalArgumentException.class,
                () -> MassStoragePortable.read(wrongItem, EXPECTED_ITEM, ENTRY, REGISTRIES));
        assertEquals(1, wrongItem.getCount());

        ItemStack wrongRoot = filled.copy();
        CompoundTag wrongRootCustom = wrongRoot.get(DataComponents.CUSTOM_DATA).copyTag();
        wrongRootCustom.putInt(MassStoragePortable.ROOT_KEY, 5);
        wrongRoot.set(DataComponents.CUSTOM_DATA, CustomData.of(wrongRootCustom));
        CompoundTag beforeCount = wrongRoot.get(DataComponents.CUSTOM_DATA).copyTag();
        assertThrows(IllegalArgumentException.class,
                () -> MassStoragePortable.read(wrongRoot, EXPECTED_ITEM, ENTRY, REGISTRIES));
        assertEquals(1, wrongRoot.getCount());
        assertEquals(beforeCount, wrongRoot.get(DataComponents.CUSTOM_DATA).copyTag());

        ItemStack foreignMachine = filled.copy();
        CompoundTag foreignCustom = foreignMachine.get(DataComponents.CUSTOM_DATA).copyTag();
        foreignCustom.getCompound(MassStoragePortable.ROOT_KEY).putString("machine_id", "not_this_entry");
        foreignMachine.set(DataComponents.CUSTOM_DATA, CustomData.of(foreignCustom));
        assertThrows(IllegalArgumentException.class,
                () -> MassStoragePortable.read(foreignMachine, EXPECTED_ITEM, ENTRY, REGISTRIES));

        ItemStack badSchema = filled.copy();
        CompoundTag badSchemaCustom = badSchema.get(DataComponents.CUSTOM_DATA).copyTag();
        badSchemaCustom.getCompound(MassStoragePortable.ROOT_KEY).putInt("schema", 2);
        badSchema.set(DataComponents.CUSTOM_DATA, CustomData.of(badSchemaCustom));
        assertThrows(IllegalArgumentException.class,
                () -> MassStoragePortable.read(badSchema, EXPECTED_ITEM, ENTRY, REGISTRIES));

        ItemStack hugeState = filled.copy();
        CompoundTag hugeCustom = hugeState.get(DataComponents.CUSTOM_DATA).copyTag();
        CompoundTag hugeStateTag = hugeCustom.getCompound(MassStoragePortable.ROOT_KEY).getCompound("state");
        hugeStateTag.putInt("capacity", CatalogMassStorageRuntime.capacityFor(ENTRY) + 1);
        hugeCustom.getCompound(MassStoragePortable.ROOT_KEY).put("state", hugeStateTag);
        hugeState.set(DataComponents.CUSTOM_DATA, CustomData.of(hugeCustom));
        assertThrows(IllegalArgumentException.class,
                () -> MassStoragePortable.read(hugeState, EXPECTED_ITEM, ENTRY, REGISTRIES));

        assertEquals(1, filled.getCount());
        assertEquals(Integer.valueOf(1), filled.get(DataComponents.MAX_STACK_SIZE));
        assertTrue(filled.get(DataComponents.CUSTOM_DATA).copyTag().contains(MassStoragePortable.ROOT_KEY, Tag.TAG_COMPOUND));
    }
}
