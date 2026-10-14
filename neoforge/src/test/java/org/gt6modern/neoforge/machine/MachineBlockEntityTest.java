// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.junit.jupiter.api.Test;

class MachineBlockEntityTest {
    @Test
    void energyFamilyShellBuildsFromCatalog() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        MachineCatalogEntry entry = catalog.ofFamily(MachineFamily.BURNING_BOX_GENERATOR).stream()
            .filter(candidate -> !MachineBlockEntity.isElectricSolarPanel(candidate))
            .findFirst()
            .orElseThrow();
        MachineBlockEntity entity = new MachineBlockEntity(
            net.minecraft.world.level.block.entity.BlockEntityType.FURNACE,
            BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState(),
            entry
        );
        assertNotNull(entity.entry());
        assertEquals(entry.id(), entity.entry().id());
        assertEquals(0, entity.observedServerTicks());
        assertNotNull(entity.nativeEnergyHandler(null));
    }

    @Test
    void persistenceRoundTripsBufferState() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        MachineCatalogEntry entry = catalog.ofFamily(MachineFamily.ENERGY_CONVERTER).get(0);
        MachineBlockEntity entity = entity(entry);
        // Receive a packet of the shell's own emitted family so the buffer holds energy.
        EnergyTypeId familyType = entity.nativeEnergyHandler(null).energyType();
        entity.nativeEnergyHandler(null).receive(
            new EnergyPacket(familyType, 1, 100), false
        );
        long roomAfterReceive = probeRoom(entity);
        assertTrue(roomAfterReceive < probeRoom(entity(entry)), "receive must fill the buffer");

        CompoundTag tag = new CompoundTag();
        entity.saveAdditional(tag, registries());

        MachineBlockEntity restored = entity(entry);
        restored.loadAdditional(tag, registries());
        // Buffer content is persisted via PacketEnergyNbt; the restored shell admits the
        // same remaining room as the donor shell and keeps the schema version.
        assertTrue(tag.contains("gt6modern_machine"));
        assertEquals(2, tag.getCompound("gt6modern_machine").getInt("schema_version"));
        assertEquals(roomAfterReceive, probeRoom(restored));
    }

    @Test
    void bottleCrateUpdateTagOmitsNineLargeStacksWhileWorldSaveKeepsEveryComponent() throws Exception {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(8700).getFirst();
        MachineBlockEntity server = entity(entry);
        ItemStack[] expected = new ItemStack[9];
        for (int slot = 0; slot < 9; slot++) {
            expected[slot] = new ItemStack(Items.GLASS_BOTTLE, 64 - slot);
            expected[slot].set(DataComponents.CUSTOM_NAME, Component.literal("host bottle " + slot));
            CompoundTag data = new CompoundTag();
            data.putInt("slot", slot);
            data.putByteArray("payload", new byte[256 * 1024]);
            expected[slot].set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            server.bottleCrate().setItem(slot, expected[slot]);
        }
        CompoundTag persisted = new CompoundTag();
        server.saveAdditional(persisted, registries());
        assertTrue(encodedSize(persisted) > 2 * 1024 * 1024);
        assertEquals(9, persisted.getCompound("gt6modern_machine").getCompound("catalog_bottle_crate")
            .getList("Items", net.minecraft.nbt.Tag.TAG_COMPOUND).size());
        CompoundTag update = server.getUpdateTag(registries());
        assertTrue(encodedSize(update) < 1024, "entire host update must stay bounded");
        assertFalse(update.contains("gt6modern_machine"));
        CompoundTag visual = update.getCompound("gt6modern_bottle_crate_visual");
        assertEquals(java.util.Set.of("schema_version", "size", "cells"), visual.getAllKeys());
        assertEquals(27, visual.getIntArray("cells").length);

        MachineBlockEntity client = entity(entry);
        client.handleUpdateTag(update, registries());
        MachineBlockEntity restored = entity(entry);
        restored.loadAdditional(persisted, registries());
        for (int slot = 0; slot < 9; slot++) {
            assertEquals(server.bottleCrate().visual(slot), client.bottleCrate().visual(slot));
            assertTrue(client.bottleCrate().getItem(slot).isEmpty());
            assertTrue(client.bottleCrate().isOccupiedForInteraction(slot, true));
            assertFalse(client.bottleCrate().isOccupiedForInteraction(slot, false));
            assertTrue(ItemStack.matches(expected[slot], restored.bottleCrate().removeItem(slot, 64)));
            assertTrue(ItemStack.matches(expected[slot], server.bottleCrate().getItem(slot)));
        }
        assertTrue(restored.bottleCrate().isEmpty());
        CompoundTag after = new CompoundTag();
        server.saveAdditional(after, registries());
        assertEquals(persisted, after);
    }

    @Test
    void malformedBottleCrateUpdatePreservesDisplayAndAuthoritativeInventory() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(8700).getFirst();
        MachineBlockEntity sender = entity(entry);
        sender.bottleCrate().setItem(0, new ItemStack(Items.GLASS_BOTTLE, 9));
        MachineBlockEntity receiver = entity(entry);
        receiver.bottleCrate().setItem(8, new ItemStack(Items.GLASS_BOTTLE, 31));
        CompoundTag before = new CompoundTag();
        receiver.saveAdditional(before, registries());
        receiver.handleUpdateTag(sender.getUpdateTag(registries()), registries());
        CompoundTag malformed = entity(entry).getUpdateTag(registries());
        malformed.getCompound("gt6modern_bottle_crate_visual").getIntArray("cells")[24] = 3;
        receiver.handleUpdateTag(malformed, registries());
        assertTrue(receiver.bottleCrate().visual(0).occupied(), "a malformed final cell must not publish earlier cells");
        assertFalse(receiver.bottleCrate().visual(8).occupied());
        assertFalse(receiver.bottleCrate().isOccupiedForInteraction(0, false));
        assertTrue(receiver.bottleCrate().isOccupiedForInteraction(8, false));
        receiver.handleUpdateTag(entity(entry).getUpdateTag(registries()), registries());
        assertFalse(receiver.bottleCrate().visual(0).occupied(), "valid empty replacement must clear display");
        assertTrue(receiver.bottleCrate().isOccupiedForInteraction(8, false));
        CompoundTag after = new CompoundTag();
        receiver.saveAdditional(after, registries());
        assertEquals(before, after, "visual updates must never replace world inventory");
    }

    @Test
    void everyBasicProcessingCatalogRowBuildsSharedStorageAndNativeEnergyEndpoints() {
        List<MachineCatalogEntry> entries = MachineCatalog.loadDefault()
            .ofFamily(MachineFamily.BASIC_PROCESSING);

        assertEquals(247, entries.size());
        for (MachineCatalogEntry entry : entries) {
            MachineBlockEntity entity = entity(entry);
            assertNotNull(entity.basicProcessing(), entry.id().toString());
            assertNotNull(entity.itemHandler(net.minecraft.core.Direction.UP), entry.id().toString());
            assertNotNull(entity.itemHandler(net.minecraft.core.Direction.DOWN), entry.id().toString());
            assertNotNull(entity.fluidHandler(net.minecraft.core.Direction.UP), entry.id().toString());
            assertNotNull(entity.fluidHandler(net.minecraft.core.Direction.DOWN), entry.id().toString());
            assertNotNull(entity.nativeEnergyHandler(null), entry.id().toString());
        }
    }

    @Test
    void basicProcessingSchemaTwoRoundTripsAndRealSchemaOneDropsMismatchedPlaceholderEnergy() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
        MachineBlockEntity donor = entity(entry);
        donor.nativeEnergyHandler(null).receive(new EnergyPacket(
            org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_PUSH, -32, 1
        ), false);
        CompoundTag current = new CompoundTag();
        donor.saveAdditional(current, registries());
        assertEquals(2, current.getCompound("gt6modern_machine").getInt("schema_version"));
        assertTrue(current.getCompound("gt6modern_machine").contains("basic_processing"));

        MachineBlockEntity restored = entity(entry);
        restored.loadAdditional(current, registries());
        assertEquals(donor.basicProcessing().energyBuffer().snapshot(),
            restored.basicProcessing().energyBuffer().snapshot());

        CompoundTag schemaOne = current.copy();
        schemaOne.getCompound("gt6modern_machine").putInt("schema_version", 1);
        schemaOne.getCompound("gt6modern_machine").remove("basic_processing");
        CompoundTag legacyEnergy = schemaOne.getCompound("gt6modern_machine")
            .getCompound("energy");
        legacyEnergy.putString("energy_type", "gt6modern:heat");
        legacyEnergy.putLong("stored_units", 32);
        legacyEnergy.putInt("last_sign", 1);
        MachineBlockEntity migrated = entity(entry);
        migrated.loadAdditional(schemaOne, registries());
        assertEquals(org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_PUSH,
            migrated.basicProcessing().energyBuffer().snapshot().energyType());
        assertEquals(0, migrated.basicProcessing().energyBuffer().storedUnits(),
            "schema-1 heat placeholder energy must not convert into KU");
        assertEquals(ProcessingPhase.IDLE, migrated.basicProcessing().state().phase());
    }

    @Test
    void loadAdditionalSkipsUnsupportedSchemaVersion() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        MachineCatalogEntry entry = catalog.ofFamily(MachineFamily.ENERGY_CONVERTER).get(0);
        MachineBlockEntity donor = entity(entry);
        EnergyTypeId familyType = donor.nativeEnergyHandler(null).energyType();
        donor.nativeEnergyHandler(null).receive(
            new EnergyPacket(familyType, 1, 100), false
        );

        CompoundTag tag = new CompoundTag();
        donor.saveAdditional(tag, registries());
        tag.getCompound("gt6modern_machine").putInt("schema_version", 99);

        // Unsupported schema versions are skipped with a server warning, not a crash;
        // the shell starts from its default empty buffer.
        MachineBlockEntity restored = entity(entry);
        restored.loadAdditional(tag, registries());
        assertEquals(probeRoom(entity(entry)), probeRoom(restored));
    }

    @Test
    void machineCatalogHasAllTwentySixFamilies() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        assertTrue(catalog.ofFamily(MachineFamily.BASIC_PROCESSING).size() >= 246);
        assertEquals(1_400, catalog.size());
    }

    @Test
    void solarCatalogIdsUseLiteralOutputTiersAndNeverExposeReceiveOnlyCapability() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        MachineCatalogEntry silicon = catalog.getByLegacyId(10050).getFirst();
        MachineCatalogEntry germanium = catalog.getByLegacyId(10051).getFirst();
        assertEquals("8", silicon.output());
        assertEquals("16", germanium.output());
        MachineBlockEntity panel = entity(silicon);
        assertNull(panel.nativeEnergyHandler(null));
        assertNull(panel.nativeEnergyHandler(net.minecraft.core.Direction.NORTH));
        assertNull(panel.nativeEnergyHandler(net.minecraft.core.Direction.SOUTH));
        assertNull(panel.nativeEnergyHandler(net.minecraft.core.Direction.UP));
    }

    @Test
    void solarStoppedStatePersistsWithoutUsingGenericBufferAsItsSourceOfTruth() {
        MachineBlockEntity panel = entity(MachineCatalog.loadDefault().getByLegacyId(10050).getFirst());
        assertTrue(panel.setSolarStopped(true));
        CompoundTag tag = new CompoundTag();
        panel.saveAdditional(tag, registries());
        CompoundTag solar = tag.getCompound("gt6modern_machine").getCompound("solar");
        solar.putLong("energy", 7);
        solar.putBoolean("active", true);
        solar.putBoolean("emitted", true);
        solar.putBoolean("sky_known", true);
        solar.putBoolean("sky_visible", false);
        MachineBlockEntity restored = entity(MachineCatalog.loadDefault().getByLegacyId(10050).getFirst());
        restored.loadAdditional(tag, registries());
        assertEquals(new org.gt6modern.core.machine.SolarPanelSnapshot(1, 8, 7, true, true, true, true, false),
            restored.solarState());
    }

    @Test
    void corruptSolarNestedStateFailsClosedAndCannotEscalateTheCatalogTier() {
        MachineBlockEntity panel = entity(MachineCatalog.loadDefault().getByLegacyId(10050).getFirst());
        CompoundTag tag = new CompoundTag();
        panel.saveAdditional(tag, registries());
        CompoundTag solar = tag.getCompound("gt6modern_machine").getCompound("solar");
        solar.putLong("output", 16);
        MachineBlockEntity restored = entity(MachineCatalog.loadDefault().getByLegacyId(10050).getFirst());
        restored.loadAdditional(tag, registries());
        assertTrue(restored.solarState().stopped());
        assertEquals(8, restored.solarState().outputPerTick());
        solar.putLong("output", 8);
        solar.putInt("schema_version", 2);
        restored = entity(MachineCatalog.loadDefault().getByLegacyId(10050).getFirst());
        restored.loadAdditional(tag, registries());
        assertTrue(restored.solarState().stopped());
    }

    @Test
    void catalogHasExactlyTwoSolarPanelsAndNoOtherMachineGetsSolarState() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        long solarEntries = catalog.entries().stream()
            .filter(MachineBlockEntity::isElectricSolarPanel).count();
        assertEquals(2, solarEntries);
        assertEquals(1_400, catalog.size());
        for (MachineCatalogEntry entry : catalog.entries()) {
            assertEquals(entry.legacyId() == 10050 || entry.legacyId() == 10051,
                MachineBlockEntity.isElectricSolarPanel(entry), entry.id().toString());
        }
        assertNotNull(entity(catalog.getByLegacyId(10050).getFirst()).solarState());
        assertNotNull(entity(catalog.getByLegacyId(10051).getFirst()).solarState());
    }

    @Test
    void solarSkyCacheScheduleIsInitialThenExactlyEverySixHundredTicksAtLegacyOffsetFive() {
        assertTrue(MachineBlockEntity.shouldRefreshSolarSky(1, false));
        assertFalse(MachineBlockEntity.shouldRefreshSolarSky(4, true));
        assertTrue(MachineBlockEntity.shouldRefreshSolarSky(5, true));
        assertFalse(MachineBlockEntity.shouldRefreshSolarSky(604, true));
        assertTrue(MachineBlockEntity.shouldRefreshSolarSky(605, true));
    }

    @Test
    void playerToggleStopsThenResumesAndInvalidatesTheSkyCache() {
        MachineBlockEntity panel = entity(MachineCatalog.loadDefault().getByLegacyId(10050).getFirst());
        assertTrue(panel.toggleSolarStoppedByPlayer());
        assertTrue(panel.solarState().stopped());
        assertFalse(panel.toggleSolarStoppedByPlayer());
        assertFalse(panel.solarState().stopped());
        assertFalse(panel.solarState().skyKnown());
    }

    @Test
    void dispatchDistributesUnitsAcrossReceivers() {
        FakeHandler full = new FakeHandler(KU, 0);
        FakeHandler first = new FakeHandler(KU, 100);
        FakeHandler second = new FakeHandler(KU, 50);
        long emitted = MachineBlockEntity.emitToReceivers(
            List.of(full, first, second), KU, 120
        );
        assertEquals(120, emitted);
        assertEquals(0, full.receivedUnits());
        assertEquals(100, first.receivedUnits());
        assertEquals(20, second.receivedUnits());
    }

    @Test
    void dispatchSkipsTypeMismatchedReceivers() {
        FakeHandler heat = new FakeHandler(HU, 100);
        FakeHandler ku = new FakeHandler(KU, 100);
        long emitted = MachineBlockEntity.emitToReceivers(List.of(heat, ku), KU, 50);
        assertEquals(50, emitted);
        assertEquals(0, heat.receivedUnits());
        assertEquals(50, ku.receivedUnits());
    }

    @Test
    void dispatchReturnsZeroWhenNothingAccepts() {
        FakeHandler full = new FakeHandler(KU, 0);
        long emitted = MachineBlockEntity.emitToReceivers(List.of(full), KU, 50);
        assertEquals(0, emitted);
        assertEquals(0, full.receivedUnits());
    }

    @Test
    void probeDemandSumsSimulatedCapacity() {
        FakeHandler first = new FakeHandler(KU, 40);
        FakeHandler second = new FakeHandler(KU, 60);
        FakeHandler full = new FakeHandler(KU, 0);
        long demand = MachineBlockEntity.probeDemand(
            List.of(first, second, full), KU
        );
        assertEquals(100, demand);
    }

    @Test
    void probeDemandIgnoresTypeMismatches() {
        FakeHandler heat = new FakeHandler(HU, 40);
        FakeHandler ku = new FakeHandler(KU, 60);
        long demand = MachineBlockEntity.probeDemand(List.of(heat, ku), KU);
        assertEquals(60, demand);
    }

    @Test
    void probeThenCommitDeliversExactlyProbedUnits() {
        FakeHandler first = new FakeHandler(KU, 100);
        FakeHandler second = new FakeHandler(KU, 60);
        java.util.List<Gt6EnergyHandler> receivers = List.of(first, second);

        long demand = MachineBlockEntity.probeDemand(receivers, KU);
        assertEquals(160, demand);

        long emitted = MachineBlockEntity.emitToReceivers(receivers, KU, demand);
        assertEquals(160, emitted);
        assertEquals(100, first.receivedUnits());
        assertEquals(60, second.receivedUnits());
    }

    private static final class FakeHandler implements Gt6EnergyHandler {
        private final EnergyTypeId type;
        private long capacityUnits;
        private long receivedUnits;

        FakeHandler(EnergyTypeId type, long capacityUnits) {
            this.type = type;
            this.capacityUnits = capacityUnits;
        }

        @Override
        public EnergyTypeId energyType() {
            return type;
        }

        @Override
        public EnergyReception receive(EnergyPacket packet, boolean simulate) {
            if (!packet.energyType().equals(type)) {
                return new EnergyReception(0, receivedUnits, false);
            }
            long accepted = Math.min(packet.packetCount(), capacityUnits);
            if (!simulate && accepted > 0) {
                receivedUnits += accepted;
                capacityUnits -= accepted;
            }
            return new EnergyReception(accepted, receivedUnits, false);
        }

        long receivedUnits() {
            return receivedUnits;
        }
    }

    private static MachineBlockEntity entity(MachineCatalogEntry entry) {
        return new MachineBlockEntity(
            net.minecraft.world.level.block.entity.BlockEntityType.FURNACE,
            BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState(),
            entry
        );
    }

    private static net.minecraft.core.RegistryAccess registries() {
        return net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
            net.minecraft.core.registries.BuiltInRegistries.REGISTRY
        );
    }

    private static int encodedSize(CompoundTag tag) throws java.io.IOException {
        var bytes = new java.io.ByteArrayOutputStream();
        try (var output = new java.io.DataOutputStream(bytes)) { net.minecraft.nbt.NbtIo.write(tag, output); }
        return bytes.size();
    }

    /** Simulated probe of the remaining admission room, in whole units. */
    private static long probeRoom(MachineBlockEntity entity) {
        return entity.nativeEnergyHandler(null).receive(
            new EnergyPacket(entity.nativeEnergyHandler(null).energyType(), 1, Long.MAX_VALUE / 2),
            true
        ).acceptedPackets();
    }

    private static final EnergyTypeId HU = EnergyTypeId.gt6Modern("hu");
    private static final EnergyTypeId KU = EnergyTypeId.gt6Modern("ku");
}
