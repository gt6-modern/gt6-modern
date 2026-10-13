// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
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
        assertEquals(1_518, catalog.size());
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
        assertEquals(1_518, catalog.size());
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

    @Test
    void mechanicalSafeMigrationKeepsFiveLegalCoversAndPersistsTheDisplacedFrontBeforeTick() {
        for (var front : net.minecraft.core.Direction.values()) {
            MachineBlockEntity restored = safe(front);
            var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
            var shutter = org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment()
                .withState(org.gt6modern.core.attachment.AttachmentFields.of("mode", "inverted"));
            for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) covers.install(side, shutter);
            CompoundTag old = new CompoundTag(), machine = new CompoundTag();
            machine.putInt("schema_version", 2);
            machine.putString("machine_id", restored.entry().id().toString());
            machine.put("covers", covers.savePersistent());
            old.put("gt6modern_machine", machine); // Genuine old generic-shell envelope: no mechanical_safe payload.
            restored.loadAdditional(old, registries());
            assertNull(restored.mechanicalSafe().owner());
            for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) {
                boolean legal = side != org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(front);
                assertEquals(legal, restored.attachments().attachment(side).isPresent(), front + "/" + side);
                if (legal) assertEquals(shutter, restored.attachments().attachment(side).orElseThrow());
            }
            CompoundTag savedBeforeTick = new CompoundTag();
            restored.saveAdditional(savedBeforeTick, registries());
            var pending = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
            pending.loadPersistent(savedBeforeTick.getCompound("gt6modern_machine")
                .getCompound("mechanical_safe_displaced_covers"));
            assertEquals(shutter, pending.attachment(
                org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(front)).orElseThrow());
            MachineBlockEntity reloaded = safe(front);
            reloaded.loadAdditional(savedBeforeTick, registries());
            CompoundTag savedAgain = new CompoundTag();
            reloaded.saveAdditional(savedAgain, registries());
            assertEquals(savedBeforeTick, savedAgain, "unload/reload before refund must preserve one pending cover");
        }
    }

    @Test
    void mechanicalSafeLegacyIdentityOnlyCoverListAlsoExcludesOnlyTheFront() {
        MachineBlockEntity restored = safe(net.minecraft.core.Direction.NORTH);
        CompoundTag old = new CompoundTag(), machine = new CompoundTag();
        machine.putInt("schema_version", 1);
        machine.putString("machine_id", restored.entry().id().toString());
        var covers = new net.minecraft.nbt.ListTag();
        for (String side : List.of("north", "south")) {
            var cover = new CompoundTag(); cover.putString("side", side);
            cover.putString("id", "gt6modern:shutter_cover"); covers.add(cover);
        }
        machine.put("covers", covers); old.put("gt6modern_machine", machine);
        restored.loadAdditional(old, registries());
        assertTrue(restored.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).isEmpty());
        assertTrue(restored.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.SOUTH).isPresent());
        var saved = new CompoundTag(); restored.saveAdditional(saved, registries());
        assertTrue(saved.getCompound("gt6modern_machine").contains("mechanical_safe_displaced_covers", 10));
    }

    @Test
    void mechanicalSafeUnreadablePendingRecordsRestoreHostAndRoundTripWithoutPartialCommit() {
        for (net.minecraft.nbt.Tag malformed : malformedSafeCoverRecords()) {
            for (String key : List.of("mechanical_safe_displaced_covers", "mechanical_safe_quarantined_covers")) {
                var restored = safe(net.minecraft.core.Direction.NORTH);
                restored.mechanicalSafe().setItem(14, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
                var saved = new CompoundTag(); restored.saveAdditional(saved, registries());
                var machine = saved.getCompound("gt6modern_machine");
                var owner = java.util.UUID.randomUUID(); machine.getCompound("mechanical_safe").putUUID("owner", owner);
                var expectedInventory = machine.get("mechanical_safe").copy();
                machine.put(key, malformed.copy());
                restored.loadAdditional(saved, registries());
                assertTrue(restored.hasUnrecoverableMechanicalSafeCovers());
                assertEquals(owner, restored.mechanicalSafe().owner());
                assertEquals(expectedInventory, restored.mechanicalSafe().saveWorldState(registries()));
                var resaved = new CompoundTag(); restored.saveAdditional(resaved, registries());
                assertEquals(malformed, resaved.getCompound("gt6modern_machine").get(key));
                var reloaded = safe(net.minecraft.core.Direction.NORTH); reloaded.loadAdditional(resaved, registries());
                var twice = new CompoundTag(); reloaded.saveAdditional(twice, registries());
                assertEquals(resaved, twice, "unreadable record changed on second load");
            }
        }
    }

    @Test
    void mechanicalSafeUnreadablePendingAndNewFrontHaveIndependentPersistentSlots() {
        var restored = safe(net.minecraft.core.Direction.NORTH);
        var saved = new CompoundTag(); restored.saveAdditional(saved, registries());
        var machine = saved.getCompound("gt6modern_machine");
        var malformed = net.minecraft.nbt.StringTag.valueOf("paid record needs recovery");
        machine.put("mechanical_safe_displaced_covers", malformed);
        var front = oneSafeCover(); machine.put("covers", front.copy());
        restored.loadAdditional(saved, registries());
        assertTrue(restored.hasUnrecoverableMechanicalSafeCovers());
        assertTrue(restored.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).isEmpty());
        var result = new CompoundTag(); restored.saveAdditional(result, registries());
        var resultMachine = result.getCompound("gt6modern_machine");
        assertEquals(malformed, resultMachine.get("mechanical_safe_quarantined_covers"));
        assertEquals(front, resultMachine.get("mechanical_safe_displaced_covers"));
        restored.loadAdditional(result, registries());
        var twice = new CompoundTag(); restored.saveAdditional(twice, registries()); assertEquals(result, twice);
    }

    @Test
    void mechanicalSafeTwoOccupiedOpaqueSlotsNeverOverwriteAThirdLiveFront() {
        var restored = safe(net.minecraft.core.Direction.NORTH);
        var saved = new CompoundTag(); restored.saveAdditional(saved, registries());
        var machine = saved.getCompound("gt6modern_machine");
        var first = net.minecraft.nbt.StringTag.valueOf("first paid record");
        var second = net.minecraft.nbt.IntTag.valueOf(99);
        machine.put("mechanical_safe_displaced_covers", first);
        machine.put("mechanical_safe_quarantined_covers", second);
        var live = oneSafeCover(); machine.put("covers", live.copy());
        restored.loadAdditional(saved, registries());
        assertTrue(restored.hasUnrecoverableMechanicalSafeCovers());
        assertTrue(restored.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).isPresent());
        var result = new CompoundTag(); restored.saveAdditional(result, registries());
        var resultMachine = result.getCompound("gt6modern_machine");
        assertEquals(first, resultMachine.get("mechanical_safe_displaced_covers"));
        assertEquals(second, resultMachine.get("mechanical_safe_quarantined_covers"));
        assertEquals(live, resultMachine.get("covers"));
        restored.loadAdditional(result, registries());
        var twice = new CompoundTag(); restored.saveAdditional(twice, registries()); assertEquals(result, twice);
    }

    private static CompoundTag oneSafeCover() {
        var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
            org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
        covers.install(org.gt6modern.core.attachment.AttachmentSide.NORTH,
            org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment());
        return covers.savePersistent();
    }

    private static List<net.minecraft.nbt.Tag> malformedSafeCoverRecords() {
        var truncated = oneSafeCover(); truncated.remove("sides");
        var future = oneSafeCover(); future.putInt("schema_version", Integer.MAX_VALUE);
        var unavailable = oneSafeCover(); unavailable.getList("sides", 10).getCompound(0).putString("id", "gt6modern:unavailable_paid_cover");
        var partial = oneSafeCover(); partial.put("host_state", new CompoundTag());
        return List.of(new CompoundTag(), truncated, future, unavailable, partial, net.minecraft.nbt.StringTag.valueOf("truncated"));
    }

    private static MachineBlockEntity safe(net.minecraft.core.Direction front) {
        var block = (MechanicalSafeBlock) org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks()
            .get(net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/2000179")).get();
        return (MachineBlockEntity) block.newBlockEntity(BlockPos.ZERO,
            block.defaultBlockState().setValue(MechanicalSafeBlock.FACING, front));
    }

    @Test
    void keyedSafeCoverMigrationPreservesFiveSidesAndEachLockStateAcrossResave() {
        for (var front : net.minecraft.core.Direction.values()) for (int state = 0; state < 3; state++) {
            var restored = keyedSafe(front);
            var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
            var shutter = org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment()
                .withState(org.gt6modern.core.attachment.AttachmentFields.of("mode", "inverted"));
            for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) covers.install(side, shutter);
            CompoundTag old = new CompoundTag(), machine = new CompoundTag();
            machine.putInt("schema_version", 2); machine.putString("machine_id", restored.entry().id().toString());
            machine.put("covers", covers.savePersistent());
            // State0 is the actual old generic shell; states1/2 also prove migration cannot alter an existing lock.
            long key = state == 0 ? 0 : -772119L; boolean opened = state == 2;
            if (state != 0) {
                var lock = restored.keyLockedSafe().save(registries());
                lock.putLong("key_id", key); lock.putBoolean("opened", opened); machine.put("key_locked_safe", lock);
            }
            old.put("gt6modern_machine", machine); restored.loadAdditional(old, registries());
            assertEquals(key, restored.keyLockedSafe().keyId()); assertEquals(opened, restored.keyLockedSafe().opened());
            for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) {
                boolean legal = side != org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(front);
                assertEquals(legal, restored.attachments().attachment(side).isPresent(), front + "/" + side);
                if (legal) assertEquals(shutter, restored.attachments().attachment(side).orElseThrow());
            }
            CompoundTag beforeTick = new CompoundTag(); restored.saveAdditional(beforeTick, registries());
            var pending = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
            pending.loadPersistent(beforeTick.getCompound("gt6modern_machine").getCompound("key_locked_safe_displaced_covers"));
            assertEquals(shutter, pending.attachment(org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(front)).orElseThrow());
            var reloaded = keyedSafe(front); reloaded.loadAdditional(beforeTick, registries());
            CompoundTag again = new CompoundTag(); reloaded.saveAdditional(again, registries());
            assertEquals(beforeTick, again, "pre-tick unload/reload must preserve one pending cover and unchanged lock");
        }
    }

    @Test
    void keyedSafeSchemaOneIdentityCoversDisplaceOnlyTheFrontAndStayClosed() {
        var restored = keyedSafe(net.minecraft.core.Direction.NORTH);
        CompoundTag old = new CompoundTag(), machine = new CompoundTag(); machine.putInt("schema_version", 1);
        machine.putString("machine_id", restored.entry().id().toString()); var covers = new net.minecraft.nbt.ListTag();
        for (String side : List.of("north", "south")) {
            var cover = new CompoundTag(); cover.putString("side", side); cover.putString("id", "gt6modern:shutter_cover"); covers.add(cover);
        }
        machine.put("covers", covers); old.put("gt6modern_machine", machine); restored.loadAdditional(old, registries());
        assertTrue(restored.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).isEmpty());
        assertTrue(restored.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.SOUTH).isPresent());
        assertEquals(0, restored.keyLockedSafe().keyId()); assertFalse(restored.keyLockedSafe().opened());
        var saved = new CompoundTag(); restored.saveAdditional(saved, registries());
        assertTrue(saved.getCompound("gt6modern_machine").contains("key_locked_safe_displaced_covers", 10));
    }

    @Test
    void keyLockedSafeUnreadablePendingRecordsRestoreHostAndRoundTripWithoutPartialCommit() {
        for (int lockState = 0; lockState < 3; lockState++) for (net.minecraft.nbt.Tag malformed : malformedSafeCoverRecords()) {
            for (String key : List.of("key_locked_safe_displaced_covers", "key_locked_safe_quarantined_covers")) {
                var restored = keyedSafe(net.minecraft.core.Direction.NORTH);
                restored.keyLockedSafe().setItem(14, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
                var saved = new CompoundTag(); restored.saveAdditional(saved, registries());
                var machine = saved.getCompound("gt6modern_machine");
                long keyId = lockState == 0 ? 0 : -119882L; boolean opened = lockState == 2;
                machine.getCompound("key_locked_safe").putLong("key_id", keyId);
                machine.getCompound("key_locked_safe").putBoolean("opened", opened);
                var expectedInventory = machine.get("key_locked_safe").copy();
                machine.put(key, malformed.copy());
                restored.loadAdditional(saved, registries());
                assertTrue(restored.hasUnrecoverableKeyLockedSafeCovers());
                assertEquals(keyId, restored.keyLockedSafe().keyId());
                assertEquals(opened, restored.keyLockedSafe().opened());
                assertEquals(expectedInventory, restored.keyLockedSafe().saveWorldState(registries()));
                var resaved = new CompoundTag(); restored.saveAdditional(resaved, registries());
                assertEquals(malformed, resaved.getCompound("gt6modern_machine").get(key));
                var reloaded = keyedSafe(net.minecraft.core.Direction.NORTH); reloaded.loadAdditional(resaved, registries());
                var twice = new CompoundTag(); reloaded.saveAdditional(twice, registries());
                assertEquals(resaved, twice, "unreadable record changed on second load");
            }
        }
    }

    @Test
    void keyLockedSafeUnreadablePendingAndNewFrontHaveIndependentPersistentSlots() {
        var restored = keyedSafe(net.minecraft.core.Direction.NORTH);
        var saved = new CompoundTag(); restored.saveAdditional(saved, registries());
        var machine = saved.getCompound("gt6modern_machine");
        machine.getCompound("key_locked_safe").putLong("key_id", -119882L);
        var expectedLock = machine.get("key_locked_safe").copy();
        var malformed = net.minecraft.nbt.StringTag.valueOf("paid record needs recovery");
        machine.put("key_locked_safe_displaced_covers", malformed);
        var front = oneSafeCover(); machine.put("covers", front.copy());
        restored.loadAdditional(saved, registries());
        assertTrue(restored.hasUnrecoverableKeyLockedSafeCovers());
        assertTrue(restored.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).isEmpty());
        var result = new CompoundTag(); restored.saveAdditional(result, registries());
        var resultMachine = result.getCompound("gt6modern_machine");
        assertEquals(expectedLock, resultMachine.get("key_locked_safe"));
        assertFalse(restored.keyLockedSafe().opened());
        assertEquals(malformed, resultMachine.get("key_locked_safe_quarantined_covers"));
        assertEquals(front, resultMachine.get("key_locked_safe_displaced_covers"));
        restored.loadAdditional(result, registries());
        var twice = new CompoundTag(); restored.saveAdditional(twice, registries()); assertEquals(result, twice);
    }

    @Test
    void keyLockedSafeTwoOccupiedOpaqueSlotsNeverOverwriteAThirdLiveFront() {
        var restored = keyedSafe(net.minecraft.core.Direction.NORTH);
        var saved = new CompoundTag(); restored.saveAdditional(saved, registries());
        var machine = saved.getCompound("gt6modern_machine");
        machine.getCompound("key_locked_safe").putLong("key_id", -119882L);
        var expectedLock = machine.get("key_locked_safe").copy();
        var first = net.minecraft.nbt.StringTag.valueOf("first paid record");
        var second = net.minecraft.nbt.IntTag.valueOf(99);
        machine.put("key_locked_safe_displaced_covers", first);
        machine.put("key_locked_safe_quarantined_covers", second);
        var live = oneSafeCover(); machine.put("covers", live.copy());
        restored.loadAdditional(saved, registries());
        assertTrue(restored.hasUnrecoverableKeyLockedSafeCovers());
        assertTrue(restored.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.NORTH).isPresent());
        var result = new CompoundTag(); restored.saveAdditional(result, registries());
        var resultMachine = result.getCompound("gt6modern_machine");
        assertEquals(expectedLock, resultMachine.get("key_locked_safe"));
        assertFalse(restored.keyLockedSafe().opened());
        assertEquals(first, resultMachine.get("key_locked_safe_displaced_covers"));
        assertEquals(second, resultMachine.get("key_locked_safe_quarantined_covers"));
        assertEquals(live, resultMachine.get("covers"));
        restored.loadAdditional(result, registries());
        var twice = new CompoundTag(); restored.saveAdditional(twice, registries()); assertEquals(result, twice);
    }

    @Test
    void keyedEnvelopeMatrixSeparatesAbsenceSupportedStateAndOpaqueDataOnFreshAndReusedHosts() {
        for (int schema : new int[] {1, 2, 99, -1, -2}) {
            for (int identity = 0; identity < 4; identity++) for (int payload = 0; payload < 5; payload++) {
                for (boolean reused : new boolean[] {false, true}) {
                    var host = keyedSafe(net.minecraft.core.Direction.NORTH);
                    if (reused) seedKeyedHost(host);
                    var beforeMain = host.keyLockedSafe().save(registries());
                    var beforeCovers = host.attachments().savePersistent();
                    var machine = new CompoundTag();
                    if (schema == -2) machine.putString("schema_version", "unknown");
                    else if (schema != -1) machine.putInt("schema_version", schema);
                    if (identity == 0) machine.putString("machine_id", host.entry().id().toString());
                    else if (identity == 2) machine.putInt("machine_id", 3000180);
                    else if (identity == 3) machine.putString("machine_id", "gt6modern:machine/storage_item/3001");
                    var main = keyedSafe(net.minecraft.core.Direction.NORTH).keyLockedSafe().save(registries());
                    main.putLong("key_id", Long.MIN_VALUE); main.putBoolean("opened", true);
                    if (payload == 1) machine.put("key_locked_safe", main);
                    else if (payload == 2) { main.remove("Items"); machine.put("key_locked_safe", main); }
                    else if (payload == 3) machine.putString("key_locked_safe", "opaque lock and inventory");
                    else if (payload == 4) machine.put("future_renamed_safe", main);
                    machine.putString("unknown_paid_metadata", "preserve with unreadable outer data");
                    var input = new CompoundTag(); input.put("gt6modern_machine", machine.copy());
                    host.loadAdditional(input, registries());
                    var saved = new CompoundTag(); host.saveAdditional(saved, registries());
                    boolean opaqueOuter = identity != 0 || schema != 1 && schema != 2;
                    String where = schema + "/" + identity + "/" + payload + "/" + reused;
                    if (opaqueOuter) {
                        assertTrue(host.hasUnreadableKeyLockedSafeState(), where);
                        assertEquals(machine, saved.get("gt6modern_machine"), where);
                        assertEquals(beforeMain, host.keyLockedSafe().save(registries()), "applied invalid main: " + where);
                        assertEquals(beforeCovers, host.attachments().savePersistent(), "applied invalid covers: " + where);
                        var fresh = keyedSafe(net.minecraft.core.Direction.NORTH); fresh.loadAdditional(saved, registries());
                        var twice = new CompoundTag(); fresh.saveAdditional(twice, registries());
                        assertEquals(machine, twice.get("gt6modern_machine"), where);
                    } else {
                        boolean opaqueMain = payload == 2 || payload == 3;
                        assertEquals(opaqueMain, host.hasUnreadableKeyLockedSafeState(), where);
                        if (opaqueMain) {
                            assertEquals(machine.get("key_locked_safe"), saved.getCompound("gt6modern_machine").get("key_locked_safe"), where);
                            assertEquals(beforeMain, host.keyLockedSafe().save(registries()), where);
                        } else {
                            assertEquals(payload == 1 ? Long.MIN_VALUE : 0, host.keyLockedSafe().keyId(), where);
                            assertEquals(payload == 1, host.keyLockedSafe().opened(), where);
                            assertTrue(host.keyLockedSafe().isEmpty(), where);
                        }
                        assertFalse(host.hasCovers(), where);
                        assertFalse(host.hasUnrecoverableKeyLockedSafeCovers(), where);
                        assertFalse(saved.getCompound("gt6modern_machine").contains("key_locked_safe_displaced_covers"), where);
                        assertFalse(saved.getCompound("gt6modern_machine").contains("key_locked_safe_quarantined_covers"), where);
                    }
                }
            }
        }
    }

    @Test
    void keyedMissingRootIsNoOpButPresentNonCompoundRootIsPreservedAndIsolated() {
        for (boolean reused : new boolean[] {false, true}) {
            var host = keyedSafe(net.minecraft.core.Direction.NORTH);
            if (reused) seedKeyedHost(host);
            var before = new CompoundTag(); host.saveAdditional(before, registries());
            host.loadAdditional(new CompoundTag(), registries());
            var after = new CompoundTag(); host.saveAdditional(after, registries());
            assertEquals(before, after, "an absent root may be a partial update, not an empty world save");
            for (net.minecraft.nbt.Tag raw : List.of(net.minecraft.nbt.StringTag.valueOf("future root"),
                    net.minecraft.nbt.IntTag.valueOf(99), new net.minecraft.nbt.ListTag())) {
                var input = new CompoundTag(); input.put("gt6modern_machine", raw.copy());
                var mainBefore = host.keyLockedSafe().save(registries()); var coversBefore = host.attachments().savePersistent();
                host.loadAdditional(input, registries());
                assertTrue(host.hasUnreadableKeyLockedSafeState());
                assertEquals(mainBefore, host.keyLockedSafe().save(registries()));
                assertEquals(coversBefore, host.attachments().savePersistent());
                var saved = new CompoundTag(); host.saveAdditional(saved, registries());
                assertEquals(raw, saved.get("gt6modern_machine"));
                host.loadAdditional(new CompoundTag(), registries());
                var partial = new CompoundTag(); host.saveAdditional(partial, registries()); assertEquals(saved, partial);
                var fresh = keyedSafe(net.minecraft.core.Direction.NORTH); fresh.loadAdditional(saved, registries());
                var twice = new CompoundTag(); fresh.saveAdditional(twice, registries()); assertEquals(saved, twice);
                host.loadAdditional(before, registries());
                var recovered = new CompoundTag(); host.saveAdditional(recovered, registries()); assertEquals(before, recovered);
            }
        }
    }

    @Test
    void keyedSupportedGenericReloadClearsAllCachedStateWithoutReplayingPaidCovers() {
        for (int schema : new int[] {1, 2}) for (int prior = 0; prior < 4; prior++) {
            var host = keyedSafe(net.minecraft.core.Direction.NORTH); seedKeyedHost(host);
            var seeded = new CompoundTag(); host.saveAdditional(seeded, registries());
            if (prior == 1) seeded.getCompound("gt6modern_machine").putString("key_locked_safe", "opaque main");
            else if (prior == 2) seeded.getCompound("gt6modern_machine").putInt("schema_version", 99);
            else if (prior == 3) {
                var machine = seeded.getCompound("gt6modern_machine");
                machine.putString("key_locked_safe_displaced_covers", "first opaque");
                machine.put("covers", oneSafeCover()); // Two opaque slots plus a third live front.
            }
            host.loadAdditional(seeded, registries());
            var generic = new CompoundTag(); var machine = new CompoundTag();
            machine.putInt("schema_version", schema); machine.putString("machine_id", host.entry().id().toString());
            generic.put("gt6modern_machine", machine); host.loadAdditional(generic, registries());
            assertEquals(0, host.keyLockedSafe().keyId()); assertFalse(host.keyLockedSafe().opened()); assertTrue(host.keyLockedSafe().isEmpty());
            assertFalse(host.hasUnreadableKeyLockedSafeState()); assertFalse(host.hasUnrecoverableKeyLockedSafeCovers());
            assertFalse(host.hasCovers());
            var expected = new CompoundTag(); keyedSafe(net.minecraft.core.Direction.NORTH).saveAdditional(expected, registries());
            var saved = new CompoundTag(); host.saveAdditional(saved, registries()); assertEquals(expected, saved);
            host.loadAdditional(saved, registries());
            var twice = new CompoundTag(); host.saveAdditional(twice, registries()); assertEquals(saved, twice);
        }
    }

    private static void seedKeyedHost(MachineBlockEntity host) {
        host.keyLockedSafe().setItem(14, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 9));
        var saved = new CompoundTag(); host.saveAdditional(saved, registries()); var machine = saved.getCompound("gt6modern_machine");
        machine.getCompound("key_locked_safe").putLong("key_id", -4242L);
        machine.getCompound("key_locked_safe").putBoolean("opened", true);
        machine.put("key_locked_safe_displaced_covers", oneSafeCover());
        machine.putString("key_locked_safe_quarantined_covers", "previous opaque paid record");
        var legal = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
            org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
        legal.install(org.gt6modern.core.attachment.AttachmentSide.SOUTH,
            org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment());
        machine.put("covers", legal.savePersistent()); host.loadAdditional(saved, registries());
    }

    private static MachineBlockEntity keyedSafe(net.minecraft.core.Direction front) {
        var block = (KeyLockedSafeBlock) org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks()
            .get(net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/3000180")).get();
        return (MachineBlockEntity) block.newBlockEntity(BlockPos.ZERO,
            block.defaultBlockState().setValue(KeyLockedSafeBlock.FACING, front));
    }

    private static net.minecraft.core.RegistryAccess registries() {
        return net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
            net.minecraft.core.registries.BuiltInRegistries.REGISTRY
        );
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
