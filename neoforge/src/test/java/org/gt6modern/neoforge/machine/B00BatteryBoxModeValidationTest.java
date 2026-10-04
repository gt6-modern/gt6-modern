// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/**
 * B00 defect 1: the dedicated battery box must fail closed on a persisted
 * mode outside 0..15 and on a negative total_emitted counter, in both the
 * schema-1 and the version-absent (v0) payloads, atomically — committing
 * neither any owned scalar field nor the inventory. Valid boundaries
 * mode=0/15 and counter=0/Long.MAX_VALUE round-trip through a real second
 * entity loaded from full factory metadata and leave the box usable.
 *
 * <p>State is observed exclusively through {@code saveWithFullMetadata}, the
 * persisted surface; no test-only accessors are invented.</p>
 */
class B00BatteryBoxModeValidationTest {
    private static final int LARGE_ID = 10090;
    private static final String DATA = "gt6modern_battery_box";

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static Block block() {
        List<MachineCatalogEntry> matches = MachineCatalog.loadDefault().getByLegacyId(LARGE_ID);
        assertTrue(!matches.isEmpty(), "catalog entry for " + LARGE_ID);
        ResourceLocation id = ResourceLocation.parse(matches.get(0).id().toString());
        Block block = Gt6Blocks.machineBlocks().get(id).get();
        assertSame(Gt6BlockEntities.BATTERY_BOX.get(),
            ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState()).getType());
        return block;
    }

    private static BlockState state() {
        return block().defaultBlockState();
    }

    /**
     * Builds a complete outer NBT tag with a real, charged inventory. The
     * nested box payload is produced by the live entity, then adjusted, so
     * every owned field is present with the expected type.
     */
    private static CompoundTag outerPayload(int mode, long totalEmitted, String name) {
        BlockEntity be = ((EntityBlock) block()).newBlockEntity(BlockPos.ZERO, state());
        CompoundTag outer = ((BatteryBoxBlockEntity) be)
            .saveWithFullMetadata(registries());
        CompoundTag root = outer.getCompound(DATA);
        root.putInt("mode", mode);
        root.putLong("total_emitted", totalEmitted);
        root.putLong("energy", 123L);
        root.putBoolean("stopped", false);
        ItemStack cell = new ItemStack(Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/battery_box/14001")).get());
        cell.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(500, 1_000));
        cell.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        ListTag slots = new ListTag();
        slots.add(cell.save(registries()));
        while (slots.size() < 16) {
            slots.add(new CompoundTag());
        }
        root.put("slots", slots);
        outer.put(DATA, root);
        return outer;
    }

    /** Fully seeded valid payload: energy777, mode3, stoppedtrue, total77, named inventory. */
    private static CompoundTag seededPayload(String name) {
        CompoundTag outer = outerPayload(3, 77L, name);
        CompoundTag root = outer.getCompound(DATA);
        root.putLong("energy", 777L);
        root.putBoolean("stopped", true);
        outer.put(DATA, root);
        return outer;
    }

    private static void stripVersionMarker(CompoundTag outer) {
        CompoundTag root = outer.getCompound(DATA);
        root.remove("schema_version");
        root.remove("machine_id");
        outer.put(DATA, root);
    }

    private static BatteryBoxBlockEntity load(CompoundTag outer) {
        BlockEntity be = BlockEntity.loadStatic(BlockPos.ZERO, state(), outer, registries());
        return (BatteryBoxBlockEntity) be;
    }

    private static CompoundTag snapshot(BatteryBoxBlockEntity box) {
        return box.saveWithFullMetadata(registries()).getCompound(DATA).copy();
    }

    private static void assertSnapshotEquals(CompoundTag expected, BatteryBoxBlockEntity box, String message) {
        assertEquals(expected, snapshot(box), message);
    }

    private static void assertFreshAndEmpty(CompoundTag saved, String message) {
        assertEquals(0L, saved.getLong("energy"), message + ": energy");
        assertEquals(0, saved.getInt("mode"), message + ": mode");
        assertEquals(false, saved.getBoolean("stopped"), message + ": stopped");
        assertEquals(0L, saved.getLong("total_emitted"), message + ": total_emitted");
        ListTag slots = saved.getList("slots", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < slots.size(); i++) {
            assertTrue(slots.getCompound(i).isEmpty(), message + ": slot " + i + " must stay empty");
        }
    }

    @Test
    void invalidModesRejectedInV0AndV1WithoutMutation() {
        int[] invalid = {-1, 16, Integer.MIN_VALUE, Integer.MAX_VALUE};
        for (int mode : invalid) {
            CompoundTag v1 = outerPayload(mode, 0L, "v1-" + mode);
            assertFreshAndEmpty(snapshot(load(v1)), "v1 mode " + mode);

            CompoundTag v0 = outerPayload(mode, 0L, "v0-" + mode);
            stripVersionMarker(v0);
            assertFreshAndEmpty(snapshot(load(v0)), "v0 mode " + mode);
        }
    }

    @Test
    void negativeCounterRejectedInV0AndV1WithoutMutation() {
        long[] invalid = {-1L, Long.MIN_VALUE};
        for (long counter : invalid) {
            CompoundTag v1 = outerPayload(0, counter, "v1-" + counter);
            assertFreshAndEmpty(snapshot(load(v1)), "v1 counter " + counter);

            CompoundTag v0 = outerPayload(0, counter, "v0-" + counter);
            stripVersionMarker(v0);
            assertFreshAndEmpty(snapshot(load(v0)), "v0 counter " + counter);
        }
    }

    @Test
    void invalidPayloadLeavesInitialisedStateUnchangedV0AndV1() {
        for (boolean v1 : new boolean[] {true, false}) {
            CompoundTag seedPayload = seededPayload("seed-name");
            if (!v1) {
                stripVersionMarker(seedPayload);
            }
            BatteryBoxBlockEntity box = load(seedPayload);
            CompoundTag seeded = snapshot(box);
            assertEquals(777L, seeded.getLong("energy"));
            assertEquals(3, seeded.getInt("mode"));
            assertEquals(true, seeded.getBoolean("stopped"));
            assertEquals(77L, seeded.getLong("total_emitted"));
            assertEquals("seed-name",
                box.itemHandler(null).getStackInSlot(0).get(DataComponents.CUSTOM_NAME).getString());

            // Invalid mode: other fields changed but the invalid mode must abort atomically.
            CompoundTag badMode = seededPayload("bad-mode");
            badMode.getCompound(DATA).putInt("mode", 16);
            // Invalid counter: other fields changed but the invalid counter must abort atomically.
            CompoundTag badCounter = seededPayload("bad-counter");
            badCounter.getCompound(DATA).putLong("total_emitted", -1L);
            for (long badCounterValue : new long[] {-1L, Long.MIN_VALUE}) {
                badCounter.getCompound(DATA).putLong("total_emitted", badCounterValue);
                if (!v1) {
                    stripVersionMarker(badMode);
                    stripVersionMarker(badCounter);
                }
                box.loadWithComponents(badMode, registries());
                assertSnapshotEquals(seeded, box, "rejected mode must not mutate v1=" + v1);
                box.loadWithComponents(badCounter, registries());
                assertSnapshotEquals(seeded, box, "rejected counter " + badCounterValue
                    + " must not mutate v1=" + v1);
            }
        }
    }

    @Test
    void boundaryModesAndCountersRoundTrip() {
        for (boolean v1 : new boolean[] {true, false}) {
            for (int mode : new int[] {0, 15}) {
                for (long counter : new long[] {0L, Long.MAX_VALUE}) {
                    CompoundTag payload = outerPayload(mode, counter, "ok-" + mode + "-" + counter);
                    if (!v1) {
                        stripVersionMarker(payload);
                    }
                    BatteryBoxBlockEntity first = load(payload);
                    CompoundTag firstSaved = first.saveWithFullMetadata(registries());
                    BatteryBoxBlockEntity second = (BatteryBoxBlockEntity) BlockEntity.loadStatic(
                        BlockPos.ZERO, state(), firstSaved, registries());
                    CompoundTag saved = snapshot(second);
                    assertEquals(123L, saved.getLong("energy"), "energy v1=" + v1);
                    assertEquals(mode, saved.getInt("mode"), "mode v1=" + v1);
                    assertEquals(counter, saved.getLong("total_emitted"), "counter v1=" + v1);
                    assertEquals("ok-" + mode + "-" + counter,
                        second.itemHandler(null).getStackInSlot(0).get(DataComponents.CUSTOM_NAME).getString(),
                        "inventory round-trip v1=" + v1);
                }
            }
        }
    }
}
