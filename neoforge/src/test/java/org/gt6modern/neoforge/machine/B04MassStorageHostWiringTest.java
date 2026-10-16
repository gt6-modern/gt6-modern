// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import net.neoforged.neoforge.items.IItemHandler;

import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * B04 isolated host-wiring tests for the mass-storage candidate.
 *
 * <p>These tests read only the real registered blocks from {@link Gt6Blocks#machineBlocks()}
 * and build real {@link MachineBlockEntity}s through {@code newBlockEntity}; no mocks, no fake
 * levels, no manual bootstrap, no {@code getDrops} with a fabricated null {@code ServerLevel}.
 * The explosion-context test exercises only the per-BE transient flag contract directly; the
 * full callback scope is left for native game tests.</p>
 *
 * <p>NOT YET RUN: this file is delivered unrun; only an actual Gradle
 * {@code neoforge unitTest} execution may claim PASS.</p>
 */
class B04MassStorageHostWiringTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final Set<String> MASS_CLASSES = Set.of(
            "MultiTileEntityMassStorageStandard",
            "MultiTileEntityMassStorageLogistics",
            "MultiTileEntityMassStorageBarrel",
            "MultiTileEntityMassStorageBox");

    private static final String STANDARD = "gt6modern:machine/storage_item/6000186";
    private static final String LOGISTICS = "gt6modern:machine/storage_item/6200187";
    private static final String BARREL = "gt6modern:machine/storage_item/6998";
    private static final String BOX = "gt6modern:machine/storage_item/6996";

    private Block blockFor(String id) {
        Supplier<Block> supplier = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id));
        assertNotNull(supplier, "no registered block for " + id);
        return supplier.get();
    }

    private MachineBlockEntity newHost(String id) {
        Block block = blockFor(id);
        assertTrue(block instanceof net.minecraft.world.level.block.EntityBlock);
        MachineBlockEntity be =
                (MachineBlockEntity) ((net.minecraft.world.level.block.EntityBlock) block)
                        .newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        assertNotNull(be, "no block entity for " + id);
        return be;
    }

    private static List<MachineCatalogEntry> massEntries() {
        return MachineCatalog.loadDefault().entries().stream()
                .filter(CatalogMassStorageRuntime::handles)
                .toList();
    }

    private static ItemStack namedStack(net.minecraft.world.item.Item item, int count, String name) {
        ItemStack stack = new ItemStack(item, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static CompoundTag note() {
        CompoundTag note = new CompoundTag();
        note.putString("gt6modern:test_note", "mass-stone");
        return note;
    }

    // (1) all 78 registered mass templates instantiate a runtime and removal owner, exactly 4 source
    //     classes, capacity matches the catalog contract, and no extra GUI assumptions are made.
    @Test
    void allSeventyEightMassTemplatesInstantiateRuntimeAndRemovalOwner() {
        List<MachineCatalogEntry> entries = massEntries();
        assertEquals(78, entries.size(), "expected 78 registered mass-storage templates");

        List<String> classesSeen = new ArrayList<>();
        for (MachineCatalogEntry entry : entries) {
            if (!classesSeen.contains(entry.legacyClass())) {
                classesSeen.add(entry.legacyClass());
            }
            assertTrue(MASS_CLASSES.contains(entry.legacyClass()),
                    "unexpected mass class " + entry.legacyClass() + " for " + entry.id());

            MachineBlockEntity be = newHost(entry.id().toString());
            CatalogMassStorageRuntime runtime = be.massStorage();
            assertNotNull(runtime, "no mass runtime for " + entry.id());
            assertNotNull(be.massStorageRemoval(), "no removal owner for " + entry.id());
            assertEquals(CatalogMassStorageRuntime.capacityFor(entry), runtime.capacity(),
                    "capacity mismatch for " + entry.id());

            int expectedCapacity;
            String legacy = entry.legacyClass();
            if (legacy.endsWith("Standard") || legacy.endsWith("Logistics")) {
                expectedCapacity = 1000000;
            } else {
                expectedCapacity = (int) entry.capacity();
            }
            assertEquals(expectedCapacity, runtime.capacity(),
                    "catalog-derived capacity mismatch for " + entry.id());

            // No extra GUI assumption: the mass runtime exposes a two-slot item handler and the
            // host does not fabricate a menu provider solely for mass storage.
            IItemHandler handler = be.massStorage().itemHandler(Direction.UP);
            assertEquals(2, handler.getSlots());
        }

        assertEquals(4, Set.copyOf(classesSeen).size(),
                "expected exactly 4 mass source classes, saw " + classesSeen);
        assertEquals(MASS_CLASSES, Set.copyOf(classesSeen));
    }

    // (2) representative non-mass storage hosts keep massStorage null without assuming every
    //     storage handler family is null.
    @Test
    void representativeNonMassHostsKeepMassStorageNull() {
        List<MachineCatalogEntry> representatives = MachineCatalog.loadDefault().entries().stream()
                .filter(e -> !CatalogMassStorageRuntime.handles(e))
                .filter(e -> CatalogDrawerRuntime.handles(e)
                        || CatalogLockerRuntime.handles(e)
                        || CatalogChestRuntime.handles(e)
                        || e.legacyClass().equals("MultiTileEntityHopper"))
                .toList();
        assertFalse(representatives.isEmpty(), "no representative non-mass hosts found");
        assertTrue(representatives.stream().anyMatch(CatalogDrawerRuntime::handles),
                "representatives must include a Drawer host");
        assertTrue(representatives.stream().anyMatch(CatalogLockerRuntime::handles),
                "representatives must include a Locker host");

        for (MachineCatalogEntry entry : representatives) {
            MachineBlockEntity be = newHost(entry.id().toString());
            assertNull(be.massStorage(), "mass runtime must be null for " + entry.id());
            assertNull(be.massStorageRemoval(), "removal owner must be null for " + entry.id());
        }

        // Explicitly do NOT assert that their item handlers are null: chests/drawers/lockers/hoppers
        // legitimately expose handlers; only massStorage is contractually null here.
    }

    // (3) named/custom-data stone whole/mode roundtrip through the host saveAdditional/loadAdditional.
    @Test
    void namedWholeModeRoundtripsThroughHostEnvelope() {
        for (String id : List.of(STANDARD, LOGISTICS, BARREL, BOX)) {
            MachineBlockEntity source = newHost(id);
            CatalogMassStorageRuntime runtime = source.massStorage();
            assertNotNull(runtime, "no mass runtime for " + id);

            ItemStack stone = namedStack(Items.STONE, 1, "mass-stone");
            stone.set(DataComponents.CUSTOM_DATA, CustomData.of(note()));
            ItemStack remainder = runtime.insert(stone, false);
            assertTrue(remainder.isEmpty(), "stone should be fully accepted for " + id);
            runtime.setMode(3);

            int wholeBefore = runtime.wholeCount();
            assertEquals(1, wholeBefore, "expected exactly one whole unit before save for " + id);

            CompoundTag saved = new CompoundTag();
            source.saveAdditional(saved, REGISTRIES);

            MachineBlockEntity restored = newHost(id);
            restored.loadAdditional(saved, REGISTRIES);

            CatalogMassStorageRuntime restoredRuntime = restored.massStorage();
            assertNotNull(restoredRuntime, "no restored runtime for " + id);
            assertEquals(1, restoredRuntime.wholeCount(),
                    "whole count mismatch after roundtrip for " + id);
            assertEquals(3, restoredRuntime.mode(), "mode mismatch after roundtrip for " + id);

            ItemStack filter = restoredRuntime.filterStack();
            assertEquals(Items.STONE, filter.getItem());
            assertEquals(Component.literal("mass-stone"), filter.get(DataComponents.CUSTOM_NAME));
            CustomData restoredNote = filter.get(DataComponents.CUSTOM_DATA);
            assertNotNull(restoredNote, "custom data note must survive roundtrip for " + id);
            assertEquals(note(), restoredNote.copyTag(),
                    "custom data note must survive roundtrip for " + id);
        }
    }

    // (4) copper nugget + chunk partial survives the host NBT roundtrip with exact units, using the
    //     MaterialFormStacks APIs and without inventing a 1/36 item.
    @Test
    void copperNuggetAndChunkPartialSurvivesRoundtripWithExactUnits() {
        MachineBlockEntity source = newHost(BARREL);
        CatalogMassStorageRuntime runtime = source.massStorage();
        assertNotNull(runtime);

        MaterialId copper = MaterialId.gt6Modern("copper");
        ItemStack nugget = MaterialFormStacks.create(copper, "nugget", 1);
        assertFalse(nugget.isEmpty(), "expected copper nugget form");
        ItemStack nuggetRemainder = runtime.insert(nugget, false);
        assertTrue(nuggetRemainder.isEmpty(), "copper nugget should be accepted");

        ItemStack copperChunk = MaterialFormStacks.create(copper, "chunk_gt", 1);
        assertFalse(copperChunk.isEmpty(), "expected copper chunk form");
        ItemStack chunkRemainder = runtime.insert(copperChunk, false);
        assertTrue(chunkRemainder.isEmpty(), "copper chunk should be accepted");

        assertEquals(3L, runtime.wholeCount(), "three nuggets must yield exactly three whole units");
        long partialBefore = runtime.partialUnits();
        assertEquals(MaterialAmount.UNITS_PER_WHOLE / 36L, partialBefore,
                "three nuggets must yield exactly 1/36 chunk partial units");

        CompoundTag saved = new CompoundTag();
        source.saveAdditional(saved, REGISTRIES);

        MachineBlockEntity restored = newHost(BARREL);
        restored.loadAdditional(saved, REGISTRIES);

        CatalogMassStorageRuntime restoredRuntime = restored.massStorage();
        assertNotNull(restoredRuntime);
        assertEquals(3L, restoredRuntime.wholeCount(),
                "three nuggets' whole units must survive the roundtrip");
        assertEquals(partialBefore, restoredRuntime.partialUnits(),
                "partial units must survive the roundtrip exactly");
        assertEquals(MaterialAmount.UNITS_PER_WHOLE / 36L, restoredRuntime.partialUnits(),
                "1/36 chunk partial units must survive the roundtrip exactly");
    }

    // (5) an absent catalog_mass_storage payload loads a freshly created empty mass host and leaves
    //     the old machine ItemStack count64/defaultMax64 untouched.
    @Test
    void absentPayloadLoadsFreshEmptyHostAndLeavesItemDefaultsUntouched() {
        MachineBlockEntity be = newHost(STANDARD);
        CatalogMassStorageRuntime runtime = be.massStorage();
        assertNotNull(runtime);

        MachineBlockEntity donor = newHost(STANDARD);
        CompoundTag root = new CompoundTag();
        donor.saveAdditional(root, REGISTRIES);
        CompoundTag machine = root.getCompound("gt6modern_machine");
        machine.remove("catalog_mass_storage");
        root.put("gt6modern_machine", machine);

        be.loadAdditional(root, REGISTRIES);

        assertEquals(0, runtime.wholeCount(), "fresh host must start empty");
        assertEquals(0L, runtime.partialUnits(), "fresh host must start with zero partial units");
        assertTrue(runtime.filterStack().isEmpty(), "fresh host must start with no filter");

        var machineItem = blockFor(STANDARD).asItem();
        ItemStack defaultMachine = machineItem.getDefaultInstance();
        assertEquals(1, defaultMachine.getCount(), "default instance count must be 1");
        assertEquals(64, defaultMachine.getMaxStackSize(), "default machine max stack must be 64");

        ItemStack oldMachine = new ItemStack(machineItem, 64);
        oldMachine.set(DataComponents.CUSTOM_DATA, CustomData.of(note()));
        ItemStack oldSnapshot = oldMachine.copy();
        assertEquals(java.util.Optional.empty(),
                MassStoragePortable.read(oldMachine, machineItem, be.entry(), REGISTRIES),
                "absent payload must read as empty");
        assertTrue(ItemStack.isSameItemSameComponents(oldSnapshot, oldMachine),
                "old machine stack must be untouched");
        assertEquals(64, oldMachine.getCount(), "old machine stack count must be untouched");
        assertEquals(64, oldMachine.getMaxStackSize(), "old machine max stack must be untouched");
    }

    // (6) null-world cached item handlers reject insert/extract without changing a prefilled runtime;
    //     prefilling is allowed only as fixture setup.
    @Test
    void nullWorldCachedHandlersRejectWithoutChangingPrefilledRuntime() {
        MachineBlockEntity be = newHost(STANDARD);
        CatalogMassStorageRuntime runtime = be.massStorage();
        assertNotNull(runtime);

        // Fixture setup only: the runtime is prefilled before any handler is exercised.
        ItemStack prefill = new ItemStack(Items.STONE, 64);
        assertTrue(runtime.insert(prefill, false).isEmpty(), "fixture prefill must be accepted");
        int wholeBefore = runtime.wholeCount();
        long partialBefore = runtime.partialUnits();
        assertTrue(wholeBefore > 0, "fixture must hold content");

        IItemHandler cached = be.itemHandler(Direction.UP);
        assertNotNull(cached, "active host exposes an item handler");

        for (boolean simulate : List.of(true, false)) {
            ItemStack rejected = cached.insertItem(0, new ItemStack(Items.STONE, 1), simulate);
            assertEquals(1, rejected.getCount(),
                    "null-world handler must reject inserts (" + simulate + ")");
            assertTrue(cached.extractItem(1, 1, simulate).isEmpty(),
                    "null-world handler must reject extracts (" + simulate + ")");
        }

        assertEquals(wholeBefore, runtime.wholeCount(),
                "rejected automation must not change the runtime whole count");
        assertEquals(partialBefore, runtime.partialUnits(),
                "rejected automation must not change the runtime partial units");
    }

    // (7) foreign-machine or incompatible-capacity envelopes are rejected, leaving the existing host
    //     runtime unchanged.
    @Test
    void foreignMachineOrIncompatibleCapacityLeavesHostUnchanged() {
        MachineBlockEntity be = newHost(BARREL);
        CatalogMassStorageRuntime runtime = be.massStorage();
        assertNotNull(runtime);
        assertTrue(runtime.insert(new ItemStack(Items.STONE, 9), false).isEmpty());
        int wholeBefore = runtime.wholeCount();
        assertTrue(wholeBefore > 0);

        // Foreign machine envelope.
        MachineBlockEntity donor = newHost(BOX);
        CompoundTag foreignRoot = new CompoundTag();
        donor.saveAdditional(foreignRoot, REGISTRIES);
        CompoundTag foreignMachine = foreignRoot.getCompound("gt6modern_machine");
        foreignMachine.putString("machine_id", "gt6modern:machine/storage_item/999999");
        foreignRoot.put("gt6modern_machine", foreignMachine);
        be.loadAdditional(foreignRoot, REGISTRIES);
        assertEquals(wholeBefore, runtime.wholeCount(), "foreign machine must not mutate the runtime");

        // Incompatible capacity envelope: force the inner capacity to disagree with the host.
        MachineBlockEntity donor2 = newHost(BARREL);
        donor2.massStorage().insert(new ItemStack(Items.STONE, 3), false);
        CompoundTag capacityRoot = new CompoundTag();
        donor2.saveAdditional(capacityRoot, REGISTRIES);
        CompoundTag capacityMachine = capacityRoot.getCompound("gt6modern_machine");
        CompoundTag payload = capacityMachine.getCompound("catalog_mass_storage");
        payload.putInt("capacity", runtime.capacity() + 1);
        capacityMachine.put("catalog_mass_storage", payload);
        capacityRoot.put("gt6modern_machine", capacityMachine);
        be.loadAdditional(capacityRoot, REGISTRIES);
        assertEquals(wholeBefore, runtime.wholeCount(),
                "incompatible capacity must not mutate the runtime");
    }

    // (8) explosion context is per-BE and independent: setting A true leaves B false, the finally-style
    //     restore returns A to its prior value, and the runtime state is unchanged. Full callback scope
    //     is left for native game tests.
    @Test
    void explosionContextIsPerBlockEntityAndIndependent() {
        MachineBlockEntity a = newHost(STANDARD);
        MachineBlockEntity b = newHost(STANDARD);

        CatalogMassStorageRuntime runtimeA = a.massStorage();
        assertNotNull(runtimeA);
        assertTrue(runtimeA.insert(new ItemStack(Items.STONE, 4), false).isEmpty());
        int wholeA = runtimeA.wholeCount();
        long partialA = runtimeA.partialUnits();

        assertFalse(a.massStorageExplosionContext(), "flag must default false on A");
        assertFalse(b.massStorageExplosionContext(), "flag must default false on B");

        boolean previous = a.massStorageExplosionContext();
        a.setMassStorageExplosionContext(true);
        try {
            assertTrue(a.massStorageExplosionContext(), "A must be true inside scope");
            assertFalse(b.massStorageExplosionContext(), "B must remain independent and false");
        } finally {
            a.setMassStorageExplosionContext(previous);
        }

        assertFalse(a.massStorageExplosionContext(), "A must be restored to prior value");
        assertFalse(b.massStorageExplosionContext(), "B must still be false");
        assertEquals(wholeA, runtimeA.wholeCount(), "runtime must be unchanged by flag toggling");
        assertEquals(partialA, runtimeA.partialUnits(), "runtime partial units must be unchanged");
        assertSame(runtimeA, a.massStorage(), "mass runtime instance must be stable per host");
    }
}
