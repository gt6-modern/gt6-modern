// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/**
 * B00: focused regression for the three restored GT6 energy endpoint families
 * (battery boxes/chargers, converters, passive cells) — real catalog/registered
 * block dispatch, real BE type validity, charge arithmetic and codec round trip,
 * plus a narrow source-level check that the native capability hooks are present.
 */
class B00EnergyEndpointRestorationTest {
    private static final List<Integer> BATTERY_BOX_IDS = List.of(10080, 10090, 10130, 10140);
    private static final List<Integer> CONVERTER_IDS = List.of(
        10001, 10040, 10064, 10101, 10151);
    private static final List<Integer> PASSIVE_IDS = List.of(
        14000, 14004, 14014, 14500, 14505, 14600, 14601, 14700, 14701);

    @Test
    void batteryBoxAndChargerIdsDispatchToDedicatedBlockEntityAndValidType() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        for (int legacyId : BATTERY_BOX_IDS) {
            MachineCatalogEntry entry = catalog.getByLegacyId(legacyId).getFirst();
            ResourceLocation expectedId = ResourceLocation.parse(entry.id().toString());
            Block block = Gt6Blocks.machineBlocks().get(expectedId).get();
            assertNotNull(block, "registered battery box block for " + legacyId);
            assertTrue(block instanceof BatteryBoxBlock,
                "catalog block for " + legacyId + " is not a BatteryBoxBlock");
            assertEquals(entry.id(), ((BatteryBoxBlock) block).entry().id(),
                "BatteryBoxBlock entry mismatch for " + legacyId);
            BlockState state = block.defaultBlockState();
            BlockEntity created = ((BatteryBoxBlock) block).newBlockEntity(BlockPos.ZERO, state);
            assertNotNull(created, "newBlockEntity returned null for " + legacyId);
            assertTrue(created instanceof BatteryBoxBlockEntity,
                "newBlockEntity type mismatch for " + legacyId);
            BlockEntityType<BatteryBoxBlockEntity> type = Gt6BlockEntities.BATTERY_BOX.get();
            assertNotNull(type, "battery box BE type missing for " + legacyId);
            assertTrue(type.isValid(state), "battery box BE type rejects the block state for " + legacyId);
        }
    }

    @Test
    void converterIdsDispatchToConverterBlockEntityAndValidType() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        for (int legacyId : CONVERTER_IDS) {
            MachineCatalogEntry entry = catalog.getByLegacyId(legacyId).getFirst();
            assertTrue(EnergyConverterBlockEntity.isPacketConverter(entry),
                "catalog entry is not a packet converter: " + legacyId);
            ResourceLocation expectedId = ResourceLocation.parse(entry.id().toString());
            Block block = Gt6Blocks.machineBlocks().get(expectedId).get();
            assertNotNull(block, "registered converter block for " + legacyId);
            assertTrue(block instanceof EnergyConverterBlock,
                "catalog block for " + legacyId + " is not an EnergyConverterBlock");
            BlockState state = block.defaultBlockState();
            BlockEntity created = ((EnergyConverterBlock) block).newBlockEntity(BlockPos.ZERO, state);
            assertNotNull(created, "newBlockEntity returned null for " + legacyId);
            assertTrue(created instanceof EnergyConverterBlockEntity,
                "newBlockEntity type mismatch for " + legacyId);
            long capacity = ((EnergyConverterBlockEntity) created).storageCapacity();
            if (legacyId == 10064) assertEquals(0, capacity, "Long Distance relay has no active storage");
            else assertTrue(capacity > 0, "converter storage capacity must be positive for " + legacyId);
            BlockEntityType<EnergyConverterBlockEntity> type = Gt6BlockEntities.ENERGY_CONVERTER.get();
            assertNotNull(type, "converter BE type missing for " + legacyId);
            assertTrue(type.isValid(state), "converter BE type rejects the block state for " + legacyId);
        }
    }

    @Test
    void passiveBatteryIdsDispatchToPassiveBlockEntityAndValidType() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        for (int legacyId : PASSIVE_IDS) {
            MachineCatalogEntry entry = catalog.getByLegacyId(legacyId).getFirst();
            assertTrue(PassiveBatteryBlockEntity.isPassiveBattery(entry),
                "catalog entry is not a passive battery: " + legacyId);
            ResourceLocation expectedId = ResourceLocation.parse(entry.id().toString());
            Block block = Gt6Blocks.machineBlocks().get(expectedId).get();
            assertNotNull(block, "registered passive battery block for " + legacyId);
            assertTrue(block instanceof PassiveBatteryBlock,
                "catalog block for " + legacyId + " is not a PassiveBatteryBlock");
            BlockState state = block.defaultBlockState();
            BlockEntity created = ((PassiveBatteryBlock) block).newBlockEntity(BlockPos.ZERO, state);
            assertNotNull(created, "newBlockEntity returned null for " + legacyId);
            assertTrue(created instanceof PassiveBatteryBlockEntity,
                "newBlockEntity type mismatch for " + legacyId);
            assertNotNull(((PassiveBatteryBlockEntity) created).batteryType(),
                "passive battery type missing for " + legacyId);
            BlockEntityType<PassiveBatteryBlockEntity> type = Gt6BlockEntities.PASSIVE_BATTERY.get();
            assertNotNull(type, "passive battery BE type missing for " + legacyId);
            assertTrue(type.isValid(state), "passive battery BE type rejects the block state for " + legacyId);
        }
    }

    @Test
    void batteryBoxNbtRoundTripsBufferAndSlotState() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        MachineCatalogEntry entry = catalog.getByLegacyId(10080).getFirst();
        ResourceLocation expectedId = ResourceLocation.parse(entry.id().toString());
        BatteryBoxBlockEntity donor = new BatteryBoxBlockEntity(
            BlockPos.ZERO, Gt6Blocks.machineBlocks().get(expectedId).get().defaultBlockState());
        donor.itemHandler(null).insertItem(0, battery(1_000, 32_000), false);
        CompoundTag tag = new CompoundTag();
        donor.saveAdditional(tag, registries());
        BatteryBoxBlockEntity restored = new BatteryBoxBlockEntity(
            BlockPos.ZERO, Gt6Blocks.machineBlocks().get(expectedId).get().defaultBlockState());
        restored.loadAdditional(tag, registries());
        BatteryItemEnergy component = restored.itemHandler(null).getStackInSlot(0)
            .get(Gt6DataComponents.BATTERY_ENERGY.get());
        assertNotNull(component, "battery component lost on NBT round trip");
        assertEquals(1_000, component.stored());
        assertEquals(32_000, component.capacity());
    }

    @Test
    void batteryItemEnergyCodecRoundTripsThroughNbt() {
        BatteryItemEnergy original = new BatteryItemEnergy(1_000, 32_000);
        CompoundTag tag = (CompoundTag) BatteryItemEnergy.CODEC
            .encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, original)
            .getOrThrow();
        BatteryItemEnergy decoded = BatteryItemEnergy.CODEC
            .parse(net.minecraft.nbt.NbtOps.INSTANCE, tag)
            .getOrThrow();
        assertEquals(original, decoded);
    }

    @Test
    void batteryItemEnergyAddRemoveClampAndStayImmutable() {
        BatteryItemEnergy cell = new BatteryItemEnergy(1_000, 32_000);
        BatteryItemEnergy added = cell.withAdded(500);
        assertEquals(1_500, added.stored());
        assertEquals(32_000, added.capacity());
        assertEquals(1_000, cell.stored(), "withAdded must not mutate the original");
        BatteryItemEnergy clampedUp = cell.withAdded(100_000);
        assertEquals(32_000, clampedUp.stored());
        BatteryItemEnergy removed = cell.withRemoved(400);
        assertEquals(600, removed.stored());
        assertEquals(1_000, cell.stored(), "withRemoved must not mutate the original");
        BatteryItemEnergy clampedDown = cell.withRemoved(100_000);
        assertEquals(0, clampedDown.stored());
    }

    @Test
    void passiveBatteryCodecArithmeticAndNbtRoundTripAreConsistent() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        MachineCatalogEntry entry = catalog.getByLegacyId(14000).getFirst();
        ResourceLocation expectedId = ResourceLocation.parse(entry.id().toString());
        PassiveBatteryBlockEntity cell = new PassiveBatteryBlockEntity(
            BlockPos.ZERO, Gt6Blocks.machineBlocks().get(expectedId).get().defaultBlockState());
        assertEquals(0, cell.energyStored());
        if (cell.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), false)
            .acceptedPackets() != 1) {
            throw new AssertionError("tier-0 EU cell refused a legal packet");
        }
        CompoundTag tag = new CompoundTag();
        cell.saveAdditional(tag, registries());
        PassiveBatteryBlockEntity restored = new PassiveBatteryBlockEntity(
            BlockPos.ZERO, Gt6Blocks.machineBlocks().get(expectedId).get().defaultBlockState());
        restored.loadAdditional(tag, registries());
        assertEquals(8, restored.energyStored());
    }

    /**
     * Narrow source-level check that the native capability and DataComponent hooks are
     * still registered for the restored endpoints, so the block entity reachability
     * asserted above is backed by the actual wiring rather than only by direct BE use.
     */
    @Test
    void nativeCapabilityAndDataComponentHooksArePresent() throws Exception {
        String root = System.getProperty("gt6modern.repoRoot");
        assertNotNull(root, "gt6modern.repoRoot property must be set by the build");
        Path src = Path.of(root, "neoforge/src/main/java/org/gt6modern/neoforge");
        assertTrue(Files.isDirectory(src), "neoforge main source root must exist: " + src);
        String registrations = Files.readString(src.resolve("machine/Gt6MachineCapabilities.java"));
        assertTrue(registrations.contains("BatteryBoxBlockEntity::nativeEnergyHandler"),
            "battery box native energy capability provider missing");
        assertTrue(registrations.contains("BatteryBoxBlockEntity::itemHandler"),
            "battery box item capability provider missing");
        assertTrue(registrations.contains("EnergyConverterBlockEntity::nativeEnergyHandler"),
            "converter native energy capability provider missing");
        assertTrue(registrations.contains("PassiveBatteryBlockEntity::nativeEnergyHandler"),
            "passive battery native energy capability provider missing");
        String components = Files.readString(src.resolve("registration/Gt6DataComponents.java"));
        assertTrue(components.contains("BATTERY_ENERGY"),
            "battery energy DataComponent registration missing");
        assertTrue(components.contains(".persistent(org.gt6modern.neoforge.machine.BatteryItemEnergy.CODEC)"),
            "battery energy DataComponent must register BatteryItemEnergy.CODEC as persistent codec");
        assertTrue(components.contains(".networkSynchronized(org.gt6modern.neoforge.machine.BatteryItemEnergy.STREAM_CODEC)"),
            "battery energy DataComponent must register BatteryItemEnergy.STREAM_CODEC as network sync");
    }

    private static net.minecraft.world.item.ItemStack battery(long stored, long capacity) {
        var stack = new net.minecraft.world.item.ItemStack(Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/battery_box/14010"))
            .get());
        stack.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(stored, capacity));
        return stack;
    }

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }
}
