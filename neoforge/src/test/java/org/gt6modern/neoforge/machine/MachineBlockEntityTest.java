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
            if (entry.legacyId() >= 20311 && entry.legacyId() <= 20314) {
                org.junit.jupiter.api.Assertions.assertSame(entity.basicProcessing().fluids().outputView(),
                    entity.fluidHandler(net.minecraft.core.Direction.UP), entry.id().toString());
                assertNull(entity.fluidHandler(net.minecraft.core.Direction.DOWN), entry.id().toString());
            } else if (entry.legacyId() >= 20241 && entry.legacyId() <= 20244) {
                org.junit.jupiter.api.Assertions.assertSame(entity.basicProcessing().fluids().inputView(),
                    entity.fluidHandler(net.minecraft.core.Direction.UP), entry.id().toString());
                assertNull(entity.fluidHandler(net.minecraft.core.Direction.DOWN), entry.id().toString());
                org.junit.jupiter.api.Assertions.assertSame(entity.basicProcessing().fluids().outputView(),
                    entity.fluidHandler(entity.facing().getCounterClockWise()), entry.id().toString());
            } else {
                assertNotNull(entity.fluidHandler(net.minecraft.core.Direction.UP), entry.id().toString());
                assertNotNull(entity.fluidHandler(net.minecraft.core.Direction.DOWN), entry.id().toString());
            }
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
        assertEquals(2_082, catalog.size());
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
        assertEquals(2_082, catalog.size());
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
    void solarColumnRejectsOccludedHeightAndNeverSamplesInNoSkyDimension() {
        assertFalse(MachineBlockEntity.solarColumnHasSky(true, 63, () -> 64));
        assertTrue(MachineBlockEntity.solarColumnHasSky(true, 64, () -> 64));
        assertTrue(MachineBlockEntity.solarColumnHasSky(true, 65, () -> 64));
        assertTrue(MachineBlockEntity.solarColumnHasSky(true, -60, () -> Integer.MIN_VALUE));
        assertFalse(MachineBlockEntity.solarColumnHasSky(false, 100, () -> {
            throw new AssertionError("no-sky dimension must not read a sky source");
        }));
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
    void mechanicalSafeUnreadableLiveCoversRemainAuthoritativeOnFreshAndCachedHosts() {
        var supportedHost = safe(net.minecraft.core.Direction.NORTH);
        supportedHost.mechanicalSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
        var supported = new CompoundTag(); supportedHost.saveAdditional(supported, registries());
        var owner = java.util.UUID.randomUUID();
        supported.getCompound("gt6modern_machine").getCompound("mechanical_safe").putUUID("owner", owner);
        var covers = oneSafeCover();
        covers.getList("sides", 10).getCompound(0).putString("side", "south");
        supported.getCompound("gt6modern_machine").put("covers", covers);
        for (var malformed : malformedSafeCoverRecords()) {
            for (boolean cached : new boolean[] {false, true}) {
                var host = safe(net.minecraft.core.Direction.NORTH);
                if (cached) host.loadAdditional(supported, registries());
                var broken = supported.copy();
                var machine = broken.getCompound("gt6modern_machine");
                machine.put("covers", malformed.copy());
                machine.put("mechanical_safe_displaced_covers", oneSafeCover());
                host.loadAdditional(broken, registries());
                assertTrue(host.hasUnrecoverableMechanicalSafeCovers());
                assertEquals(owner, host.mechanicalSafe().owner());
                assertEquals(7, host.mechanicalSafe().getItem(14).getCount());
                for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) {
                    assertTrue(host.attachments().attachment(side).isEmpty(), "opaque covers must not expose cached items");
                    assertFalse(host.canInstallAttachment(side), "new paid covers would be hidden by the opaque record");
                }
                host.loadAdditional(new CompoundTag(), registries()); // Absent whole root is only a partial update.
                var saved = new CompoundTag(); host.saveAdditional(saved, registries());
                assertEquals(malformed, saved.getCompound("gt6modern_machine").get("covers"));
                assertEquals(oneSafeCover(), saved.getCompound("gt6modern_machine").get("mechanical_safe_displaced_covers"));
                if (machine.get("covers") instanceof CompoundTag raw) raw.putString("mutated_input", "must not alias");
                var again = new CompoundTag(); host.saveAdditional(again, registries());
                assertEquals(saved, again);
                var restored = safe(net.minecraft.core.Direction.NORTH); restored.loadAdditional(saved, registries());
                var twice = new CompoundTag(); restored.saveAdditional(twice, registries());
                assertEquals(saved, twice);
                if (twice.getCompound("gt6modern_machine").get("covers") instanceof CompoundTag raw)
                    raw.putString("mutated_output", "must not alias");
                var unaliased = new CompoundTag(); restored.saveAdditional(unaliased, registries());
                assertEquals(saved, unaliased);
                restored.loadAdditional(supported, registries());
                assertFalse(restored.hasUnrecoverableMechanicalSafeCovers());
                assertTrue(restored.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.SOUTH).isPresent());
                assertTrue(restored.canInstallAttachment(org.gt6modern.core.attachment.AttachmentSide.SOUTH));
                assertFalse(restored.canInstallAttachment(org.gt6modern.core.attachment.AttachmentSide.NORTH));
                // An authoritative supported snapshot can explicitly contain no live covers.
                restored.loadAdditional(saved, registries());
                var empty = supported.copy(); empty.getCompound("gt6modern_machine").remove("covers");
                restored.loadAdditional(empty, registries());
                assertFalse(restored.hasUnrecoverableMechanicalSafeCovers());
                assertTrue(restored.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.SOUTH).isEmpty());
                var emptySaved = new CompoundTag(); restored.saveAdditional(emptySaved, registries());
                assertFalse(emptySaved.getCompound("gt6modern_machine").contains("covers"));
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

    @Test
    void mechanicalSafeOuterEnvelopeRoundTripsWithoutApplyingRejectedData() {
        var original = safe(net.minecraft.core.Direction.NORTH);
        original.mechanicalSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
        var supported = new CompoundTag(); original.saveAdditional(supported, registries());
        var owner = java.util.UUID.randomUUID();
        supported.getCompound("gt6modern_machine").getCompound("mechanical_safe").putUUID("owner", owner);
        supported.getCompound("gt6modern_machine").put("covers", oneSafeCover());
        for (int corruption = 0; corruption < 12; corruption++) {
            var broken = supported.copy(); var machine = broken.getCompound("gt6modern_machine");
            machine.putString("future_metadata", "retain unknown envelope fields");
            switch (corruption) {
                case 0 -> machine.putInt("schema_version", 99);
                case 1 -> machine.remove("schema_version");
                case 2 -> machine.putString("schema_version", "future");
                case 3 -> machine.putLong("schema_version", 2L);
                case 4 -> machine.remove("machine_id");
                case 5 -> machine.putInt("machine_id", 2000179);
                case 6 -> machine.putString("machine_id", "gt6modern:machine/storage_item/2001");
                case 7 -> broken.put("gt6modern_machine", net.minecraft.nbt.StringTag.valueOf("opaque root"));
                case 8 -> broken.put("gt6modern_machine", new net.minecraft.nbt.ListTag());
                case 9 -> { machine.putInt("schema_version", 99); machine.remove("mechanical_safe"); }
                case 10 -> { machine.putInt("schema_version", 99); machine.put("future_safe", machine.get("mechanical_safe")); machine.remove("mechanical_safe"); }
                case 11 -> machine.putInt("schema_version", -1);
                default -> throw new AssertionError();
            }
            var raw = broken.get("gt6modern_machine").copy();
            for (boolean cached : new boolean[] {false, true}) {
                var host = safe(net.minecraft.core.Direction.NORTH);
                if (cached) host.loadAdditional(supported, registries());
                var beforeMain = host.mechanicalSafe().save(registries());
                var beforeCovers = host.attachments().savePersistent();
                host.loadAdditional(broken, registries());
                assertTrue(host.hasUnreadableMechanicalSafeState());
                assertFalse(host.mechanicalSafe().hasUnreadableWorldState(), "outer quarantine must not decode the nested payload");
                assertEquals(beforeMain, host.mechanicalSafe().save(registries()));
                assertEquals(beforeCovers, host.attachments().savePersistent());
                host.loadAdditional(new CompoundTag(), registries());
                assertTrue(host.hasUnreadableMechanicalSafeState(), "absent root must not release quarantine");
                var saved = new CompoundTag(); host.saveAdditional(saved, registries());
                assertEquals(raw, saved.get("gt6modern_machine"));
                if (raw instanceof CompoundTag) {
                    ((CompoundTag) saved.get("gt6modern_machine")).putString("mutated_copy", "must not alias");
                    saved = new CompoundTag(); host.saveAdditional(saved, registries());
                    assertEquals(raw, saved.get("gt6modern_machine"));
                }
                var reloaded = safe(net.minecraft.core.Direction.NORTH); reloaded.loadAdditional(saved, registries());
                var twice = new CompoundTag(); reloaded.saveAdditional(twice, registries());
                assertTrue(reloaded.hasUnreadableMechanicalSafeState());
                assertEquals(raw, twice.get("gt6modern_machine"));
                for (int schema : new int[] {1, 2}) {
                    var recovery = supported.copy(); recovery.getCompound("gt6modern_machine").putInt("schema_version", schema);
                    reloaded.loadAdditional(recovery, registries());
                    assertFalse(reloaded.hasUnreadableMechanicalSafeState());
                    assertEquals(owner, reloaded.mechanicalSafe().owner());
                    assertEquals(7, reloaded.mechanicalSafe().getItem(14).getCount());
                }
            }
        }
    }

    @Test
    void mechanicalSafeMissingRootIsNoOpAndSupportedOuterDoesNotReleaseMalformedInner() {
        var host = safe(net.minecraft.core.Direction.NORTH);
        host.loadAdditional(new CompoundTag(), registries());
        assertFalse(host.hasUnreadableMechanicalSafeState());
        host.mechanicalSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
        var supported = new CompoundTag(); host.saveAdditional(supported, registries());
        host.loadAdditional(new CompoundTag(), registries());
        var unchanged = new CompoundTag(); host.saveAdditional(unchanged, registries());
        assertEquals(supported, unchanged);
        var future = supported.copy(); future.getCompound("gt6modern_machine").putInt("schema_version", 99);
        host.loadAdditional(future, registries());
        var malformed = supported.copy(); malformed.getCompound("gt6modern_machine").putString("mechanical_safe", "opaque inner");
        host.loadAdditional(malformed, registries());
        assertTrue(host.hasUnreadableMechanicalSafeState());
        assertTrue(host.mechanicalSafe().hasUnreadableWorldState());
        var saved = new CompoundTag(); host.saveAdditional(saved, registries());
        assertEquals(2, saved.getCompound("gt6modern_machine").getInt("schema_version"));
        assertEquals(malformed.getCompound("gt6modern_machine").get("mechanical_safe"),
            saved.getCompound("gt6modern_machine").get("mechanical_safe"));
        host.loadAdditional(supported, registries());
        assertFalse(host.hasUnreadableMechanicalSafeState());
        assertEquals(7, host.mechanicalSafe().getItem(14).getCount());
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
        var wrongSides = oneSafeCover(); var strings = new net.minecraft.nbt.ListTag();
        strings.add(net.minecraft.nbt.StringTag.valueOf("paid but unreadable")); wrongSides.put("sides", strings);
        var wrongHost = oneSafeCover(); wrongHost.putString("host_state", "unsupported host state");
        var wrongSchema = oneSafeCover(); wrongSchema.putLong("schema_version", 1L);
        var wrongLegacyList = new net.minecraft.nbt.ListTag(); wrongLegacyList.add(net.minecraft.nbt.IntTag.valueOf(1));
        return List.of(new CompoundTag(), truncated, future, unavailable, partial, wrongSides, wrongHost,
            wrongSchema, wrongLegacyList, net.minecraft.nbt.StringTag.valueOf("truncated"));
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

    @Test
    void keyedUnreadableLiveCoverMatrixPreservesWholeIncomingSnapshotBeforeAnyMutation() {
        for (int schema : new int[] {1, 2}) for (boolean reused : new boolean[] {false, true}) {
            for (net.minecraft.nbt.Tag malformed : malformedKeyedLiveCovers()) {
                var host = keyedSafe(net.minecraft.core.Direction.NORTH);
                if (reused) seedKeyedHost(host);
                var beforeMain = host.keyLockedSafe().save(registries());
                var beforeCovers = host.attachments().savePersistent();
                var donor = keyedSafe(net.minecraft.core.Direction.NORTH);
                donor.keyLockedSafe().setItem(14, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
                var supported = new CompoundTag(); donor.saveAdditional(supported, registries());
                var machine = supported.getCompound("gt6modern_machine"); machine.putInt("schema_version", schema);
                machine.getCompound("key_locked_safe").putLong("key_id", -991887L);
                machine.putString("future_paid_metadata", "retain complete incoming record");
                machine.put("key_locked_safe_displaced_covers", oneSafeCover());
                var broken = supported.copy(); broken.getCompound("gt6modern_machine").put("covers", malformed.copy());
                var expected = broken.getCompound("gt6modern_machine").copy();
                host.loadAdditional(broken, registries());
                assertTrue(host.hasUnreadableKeyLockedSafeState());
                assertEquals(beforeMain, host.keyLockedSafe().save(registries()), "bad live covers partially committed incoming main state");
                assertEquals(beforeCovers, host.attachments().savePersistent(), "bad live covers changed cached layout");
                var saved = new CompoundTag(); host.saveAdditional(saved, registries());
                assertEquals(expected, saved.get("gt6modern_machine"));
                var fresh = keyedSafe(net.minecraft.core.Direction.NORTH); fresh.loadAdditional(saved, registries());
                var twice = new CompoundTag(); fresh.saveAdditional(twice, registries()); assertEquals(saved, twice);
                host.loadAdditional(supported, registries());
                assertFalse(host.hasUnreadableKeyLockedSafeState()); assertFalse(host.hasUnrecoverableKeyLockedSafeCovers());
                assertEquals(-991887L, host.keyLockedSafe().keyId()); assertFalse(host.keyLockedSafe().opened());
                assertEquals(7, host.keyLockedSafe().getItem(14).getCount()); assertFalse(host.hasCovers());
                var recovered = new CompoundTag(); host.saveAdditional(recovered, registries());
                assertEquals(oneSafeCover(), recovered.getCompound("gt6modern_machine").get("key_locked_safe_displaced_covers"));
                assertFalse(recovered.getCompound("gt6modern_machine").contains("key_locked_safe_quarantined_covers"));
            }
        }
    }

    @Test
    void keyedValidLiveCoverFormatsAndEmptyLayoutsReplaceCachedStateForBothOuterSchemas() {
        for (int schema : new int[] {1, 2}) for (boolean reused : new boolean[] {false, true}) {
            var legacy = new net.minecraft.nbt.ListTag(); var entry = new CompoundTag();
            entry.putString("side", "south"); entry.putString("id", "gt6modern:shutter_cover"); legacy.add(entry);
            var component = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
            component.install(org.gt6modern.core.attachment.AttachmentSide.SOUTH,
                org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment());
            var empty = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {}).savePersistent();
            for (net.minecraft.nbt.Tag covers : List.of(legacy, component.savePersistent(), new net.minecraft.nbt.ListTag(), empty)) {
                var host = keyedSafe(net.minecraft.core.Direction.NORTH); if (reused) seedKeyedHost(host);
                var saved = new CompoundTag(); var machine = new CompoundTag();
                machine.putInt("schema_version", schema); machine.putString("machine_id", host.entry().id().toString());
                machine.put("covers", covers.copy()); saved.put("gt6modern_machine", machine);
                host.loadAdditional(saved, registries());
                boolean present = covers == legacy || covers instanceof CompoundTag compound && !compound.getList("sides", 10).isEmpty();
                assertFalse(host.hasUnreadableKeyLockedSafeState()); assertFalse(host.hasUnrecoverableKeyLockedSafeCovers());
                assertEquals(present, host.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.SOUTH).isPresent());
                assertEquals(present, host.hasCovers());
                assertEquals(0, host.keyLockedSafe().keyId()); assertFalse(host.keyLockedSafe().opened()); assertTrue(host.keyLockedSafe().isEmpty());
                var again = new CompoundTag(); host.saveAdditional(again, registries());
                assertFalse(again.getCompound("gt6modern_machine").contains("key_locked_safe_displaced_covers"));
                assertFalse(again.getCompound("gt6modern_machine").contains("key_locked_safe_quarantined_covers"));
            }
        }
    }

    @Test
    void keyedPendingShapeFailuresPreserveRawCopiesWithoutQuarantiningValidLiveState() {
        for (int schema : new int[] {1, 2}) for (String field : List.of(
                "key_locked_safe_displaced_covers", "key_locked_safe_quarantined_covers")) {
            var wrongSides = oneSafeCover(); var strings = new net.minecraft.nbt.ListTag();
            strings.add(net.minecraft.nbt.StringTag.valueOf("paid cover metadata")); wrongSides.put("sides", strings);
            var wrongHost = oneSafeCover(); wrongHost.putString("host_state", "paid host metadata");
            for (var raw : List.of(wrongSides, wrongHost)) for (boolean reused : new boolean[] {false, true}) {
                var host = keyedSafe(net.minecraft.core.Direction.SOUTH); if (reused) seedKeyedHost(host);
                var donor = keyedSafe(net.minecraft.core.Direction.SOUTH);
                donor.keyLockedSafe().setItem(14, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
                var input = new CompoundTag(); donor.saveAdditional(input, registries());
                var machine = input.getCompound("gt6modern_machine"); machine.putInt("schema_version", schema);
                machine.getCompound("key_locked_safe").putLong("key_id", -991887L);
                machine.getCompound("key_locked_safe").putBoolean("opened", true);
                machine.put("covers", oneSafeCover()); machine.put(field, raw.copy());
                var expected = raw.copy(); host.loadAdditional(input, registries());
                // Mutating either caller input or a saved output must not mutate retained opaque data.
                machine.getCompound(field).putString("caller_mutation", "must not leak");
                assertFalse(host.hasUnreadableKeyLockedSafeState()); assertTrue(host.hasUnrecoverableKeyLockedSafeCovers());
                assertEquals(-991887L, host.keyLockedSafe().keyId()); assertTrue(host.keyLockedSafe().opened());
                assertEquals(7, host.keyLockedSafe().getItem(14).getCount());
                assertEquals(oneSafeCover(), host.attachments().savePersistent());
                var saved = new CompoundTag(); host.saveAdditional(saved, registries());
                assertEquals(expected, saved.getCompound("gt6modern_machine").get(field));
                saved.getCompound("gt6modern_machine").getCompound(field).putInt("output_mutation", 42);
                var again = new CompoundTag(); host.saveAdditional(again, registries());
                assertEquals(expected, again.getCompound("gt6modern_machine").get(field));
                var fresh = keyedSafe(net.minecraft.core.Direction.SOUTH); fresh.loadAdditional(again, registries());
                var twice = new CompoundTag(); fresh.saveAdditional(twice, registries()); assertEquals(again, twice);
                twice.getCompound("gt6modern_machine").put(field, oneSafeCover()); fresh.loadAdditional(twice, registries());
                assertFalse(fresh.hasUnreadableKeyLockedSafeState()); assertFalse(fresh.hasUnrecoverableKeyLockedSafeCovers());
                assertEquals(oneSafeCover(), fresh.attachments().savePersistent());
                var recovered = new CompoundTag(); fresh.saveAdditional(recovered, registries());
                assertEquals(oneSafeCover(), recovered.getCompound("gt6modern_machine").get(field));
                assertEquals(-991887L, fresh.keyLockedSafe().keyId()); assertTrue(fresh.keyLockedSafe().opened());
            }
        }
    }

    private static List<net.minecraft.nbt.Tag> malformedKeyedLiveCovers() {
        var result = new java.util.ArrayList<net.minecraft.nbt.Tag>(malformedSafeCoverRecords());
        result.add(net.minecraft.nbt.IntTag.valueOf(7));
        var badElements = new net.minecraft.nbt.ListTag(); badElements.add(net.minecraft.nbt.StringTag.valueOf("paid cover")); result.add(badElements);
        var compoundElements = oneSafeCover(); compoundElements.put("sides", badElements.copy()); result.add(compoundElements);
        var wrongHost = oneSafeCover(); wrongHost.putString("host_state", "opaque host state"); result.add(wrongHost);
        for (String key : List.of("configuration", "state")) {
            var wrongField = oneSafeCover(); wrongField.getList("sides", 10).getCompound(0).putString(key, "opaque fields"); result.add(wrongField);
        }
        var wrongValue = oneSafeCover(); wrongValue.getList("sides", 10).getCompound(0).getCompound("state").putInt("mode", 7); result.add(wrongValue);
        var badMode = oneSafeCover(); badMode.getList("sides", 10).getCompound(0).getCompound("state").putString("mode", "unavailable_mode"); result.add(badMode);
        var duplicate = oneSafeCover(); duplicate.getList("sides", 10).add(duplicate.getList("sides", 10).getCompound(0).copy()); result.add(duplicate);
        for (int kind = 0; kind < 5; kind++) {
            var legacy = new net.minecraft.nbt.ListTag(); var cover = new CompoundTag();
            cover.putString("side", kind == 2 ? "not_a_side" : "north");
            if (kind != 0) cover.putString("id", kind == 1 ? "gt6modern:unavailable_paid_cover" : "gt6modern:shutter_cover");
            if (kind == 3) cover.putInt("side", 1);
            legacy.add(cover); if (kind == 4) legacy.add(cover.copy()); result.add(legacy);
        }
        return List.copyOf(result);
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
    @Test void materialStorageConstructsExistingRuntimesAndKeepsLegacyCoversPrivateOnCrates() {
        for (var variant : org.gt6modern.core.machine.MaterialStorageVariant.all()) {
            var host = entity(variant.entry());
            if (variant.bookshelf()) { assertNotNull(host.bookshelf()); assertNull(host.bottleCrate()); assertEquals(variant.magical() ? 1F : 0F, host.bookshelf().enchantPowerBonus()); }
            else { assertNotNull(host.bottleCrate()); assertNull(host.bookshelf()); }
        }
        for (int legacyId : new int[]{7100, 8600}) {
            var entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).getFirst();
            var host = entity(entry);
            var saved = new CompoundTag(); host.saveAdditional(saved, registries());
            var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
            covers.install(org.gt6modern.core.attachment.AttachmentSide.UP,
                org.gt6modern.neoforge.attachment.Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
            saved.getCompound("gt6modern_machine").put("covers", covers.savePersistent());
            host.loadAdditional(saved, registries());
            if (legacyId == 8600) assertFalse(host.hasCovers()); else assertTrue(host.hasCovers());
            var restored = new CompoundTag(); host.saveAdditional(restored, registries());
            assertEquals(covers.savePersistent(), restored.getCompound("gt6modern_machine").getCompound("covers"));
            var reload = entity(entry); reload.loadAdditional(restored, registries());
            var again = new CompoundTag(); reload.saveAdditional(again, registries());
            assertEquals(restored.getCompound("gt6modern_machine").get("covers"), again.getCompound("gt6modern_machine").get("covers"));
        }
    }

    @Test void nativeWoodHostsReuseStorageWithoutMaterialMagicAndDeadOldCoversSurviveEmptyMigration() {
        for (var wood : org.gt6modern.core.machine.NativeWoodStorageVariant.values()) for (boolean shelf : new boolean[]{true, false}) {
            var entry = MachineCatalog.loadDefault().get(wood.id(shelf)).orElseThrow(); var host = entity(entry);
            assertEquals(shelf, CatalogBookshelfRuntime.handles(entry)); assertEquals(!shelf, CatalogBottleCrateRuntime.handles(entry));
            if (shelf) { assertNotNull(host.bookshelf()); assertNull(host.bottleCrate()); assertEquals(0F, host.bookshelf().enchantPowerBonus()); }
            else { assertNotNull(host.bottleCrate()); assertNull(host.bookshelf()); assertTrue(host.bottleCrate().isEmpty()); }
        }
        var entry = MachineCatalog.loadDefault().get(org.gt6modern.core.machine.NativeWoodStorageVariant.DEAD.bookshelfId()).orElseThrow();
        var host = entity(entry); var saved = new CompoundTag(); host.saveAdditional(saved, registries());
        saved.getCompound("gt6modern_machine").remove("catalog_bookshelf"); // Published generic Dead shell had no bookshelf payload.
        var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
            org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
        covers.install(org.gt6modern.core.attachment.AttachmentSide.UP,
            org.gt6modern.neoforge.attachment.Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
        saved.getCompound("gt6modern_machine").put("covers", covers.savePersistent());
        host.loadAdditional(saved, registries()); assertTrue(host.hasCovers());
        for (int slot = 0; slot < 28; slot++) assertTrue(host.bookshelf().stackInSlot(slot).isEmpty());
        var again = new CompoundTag(); host.saveAdditional(again, registries());
        assertEquals(covers.savePersistent(), again.getCompound("gt6modern_machine").get("covers"));
        var foreign = entity(MachineCatalog.loadDefault().get(org.gt6modern.core.registry.NamespacedId.parse("gt6modern:machine/storage_item/7800228")).orElseThrow());
        assertNull(foreign.bookshelf()); assertNull(foreign.bottleCrate());
    }

    @Test void nativeWoodRestartTestsRequireExplicitOptInAndExactlyThreeManualProcesses() {
        String property = "gt6modern.nativeWoodStorageRestartTests"; String previous = System.getProperty(property);
        try {
            assertNull(B04NativeWoodStorageRestartGameTests.class.getAnnotation(net.neoforged.neoforge.gametest.GameTestHolder.class));
            for (String enabled : new String[]{"false", "true"}) {
                System.setProperty(property, enabled); var methods = new java.util.HashSet<java.lang.reflect.Method>();
                B04NativeWoodStorageRestartGameTests.register(new net.neoforged.neoforge.event.RegisterGameTestsEvent(methods));
                var tests = methods.stream().filter(method -> method.isAnnotationPresent(net.minecraft.gametest.framework.GameTest.class)).toList();
                assertEquals(enabled.equals("true") ? 3 : 0, tests.size());
                for (var method : tests) assertTrue(method.getAnnotation(net.minecraft.gametest.framework.GameTest.class).manualOnly());
            }
        } finally {
            if (previous == null) System.clearProperty(property); else System.setProperty(property, previous);
        }
    }

    @Test void all120HopperHostsConsumeExactMaterialSlotProfiles() {
        var variants = org.gt6modern.core.machine.MaterialHopperVariant.all();
        assertEquals(120, variants.size());
        for (var variant : variants) {
            var host = entity(variant.entry());
            assertNotNull(host.hopper(), variant.entry().id().toString());
            assertEquals(variant.slots(), host.hopper().getContainerSize());
            assertNull(host.drawer());
        }
    }
    @Test void hopperRestartTestsRequireExplicitOptInAndThreeManualProcesses() {
        String property = "gt6modern.materialHopperQueueRestartTests"; String previous = System.getProperty(property);
        try {
            assertNull(B04MaterialHopperQueueRestartGameTests.class.getAnnotation(net.neoforged.neoforge.gametest.GameTestHolder.class));
            for (String enabled : new String[]{"false", "true"}) {
                System.setProperty(property, enabled);
                var methods = new java.util.HashSet<java.lang.reflect.Method>();
                B04MaterialHopperQueueRestartGameTests.register(new net.neoforged.neoforge.event.RegisterGameTestsEvent(methods));
                var tests = methods.stream().filter(method -> method.isAnnotationPresent(net.minecraft.gametest.framework.GameTest.class)).toList();
                assertEquals(enabled.equals("true") ? 3 : 0, tests.size());
                for (var method : tests) assertTrue(method.getAnnotation(net.minecraft.gametest.framework.GameTest.class).manualOnly());
            }
        } finally {
            if (previous == null) System.clearProperty(property); else System.setProperty(property, previous);
        }
    }
    @Test void historicalCrateMainAndPaidCoversAreOneAtomicSnapshotAcrossFreshAndReusedHosts() {
        for (String identity : List.of("gt6modern:machine/storage_item/8700229", "gt6modern:machine/storage_item/8600189")) {
            var entry = MachineCatalog.loadDefault().entries().stream()
                .filter(candidate -> candidate.id().toString().equals(identity)).findFirst().orElseThrow();
            for (int outer : new int[]{1, 2}) for (boolean reused : new boolean[]{false, true}) {
                for (int mainCase = 0; mainCase < 5; mainCase++) for (int coverCase = 0; coverCase < 11; coverCase++) {
                    var host = entity(entry);
                    if (reused) host.loadAdditional(materialCrateSnapshot(entry, 11), registries());
                    var cached = host.itemHandler(null);
                    CompoundTag incoming = materialCrateSnapshot(entry, 3);
                    var machine = incoming.getCompound("gt6modern_machine");
                    machine.putInt("schema_version", outer);
                    if (mainCase == 1) machine.remove("catalog_bottle_crate");
                    if (mainCase == 2) machine.putString("catalog_bottle_crate", "opaque-main");
                    if (mainCase == 3) machine.getCompound("catalog_bottle_crate").putInt("schema_version", 91);
                    if (mainCase == 4) machine.getCompound("catalog_bottle_crate").putInt("size", -1);
                    if (coverCase == 1) machine.remove("covers");
                    if (coverCase == 2) machine.put("covers", new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                        org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {}).savePersistent());
                    if (coverCase == 3) machine.put("covers", new net.minecraft.nbt.ListTag());
                    if (coverCase == 4) machine.putString("covers", "opaque-covers");
                    if (coverCase == 5) machine.getCompound("covers").putInt("schema_version", 91);
                    if (coverCase == 6) machine.getCompound("covers").putString("sides", "not-a-list");
                    if (coverCase == 7) machine.getCompound("covers").putString("host_state", "not-a-compound");
                    if (coverCase == 8) {
                        var list = new net.minecraft.nbt.ListTag(); list.add(net.minecraft.nbt.StringTag.valueOf("bad-side"));
                        machine.getCompound("covers").put("sides", list);
                    }
                    if (coverCase == 9) {
                        var list = new net.minecraft.nbt.ListTag(); var row = new CompoundTag();
                        row.putString("side", "up"); row.putString("id", "gt6modern:unknown_paid_cover");
                        list.add(row); machine.put("covers", list);
                    }
                    if (coverCase == 10) {
                        var list = new net.minecraft.nbt.ListTag(); var row = new CompoundTag();
                        row.putString("side", "up"); row.putString("id", org.gt6modern.neoforge.attachment.Gt6Attachments.REDSTONE_EMITTER.defaultAttachment().id().toString());
                        list.add(row); machine.put("covers", list);
                    }
                    boolean rejected = mainCase >= 2 || coverCase >= 4 && coverCase <= 9;
                    String context = identity + "/" + outer + "/" + reused + "/" + mainCase + "/" + coverCase;
                    host.loadAdditional(incoming, registries());
                    assertEquals(rejected, host.hasUnreadableBottleCrateSnapshot(), context);
                    var saved = new CompoundTag(); host.saveAdditional(saved, registries());
                    assertFalse(host.hasCovers(), context);
                    if (rejected) {
                        assertEquals(machine, saved.get("gt6modern_machine"), context);
                        assertTrue(cached.getStackInSlot(0).isEmpty(), context);
                        assertTrue(cached.extractItem(0, 64, false).isEmpty(), context);
                        assertEquals(2, cached.insertItem(0, new net.minecraft.world.item.ItemStack(
                            net.minecraft.world.item.Items.GLASS_BOTTLE, 2), false).getCount(), context);
                        // Missing outer data is a partial update, never an instruction to clear isolation.
                        host.loadAdditional(new CompoundTag(), registries());
                        var noOp = new CompoundTag(); host.saveAdditional(noOp, registries());
                        assertEquals(machine, noOp.get("gt6modern_machine"), context);
                        var reload = entity(entry); reload.loadAdditional(saved, registries());
                        var resaved = new CompoundTag(); reload.saveAdditional(resaved, registries());
                        assertEquals(machine, resaved.get("gt6modern_machine"), context);
                        assertTrue(reload.hasUnreadableBottleCrateSnapshot(), context);
                        // A fully supported replacement restores the actual incoming inventory and paid cover.
                        host.loadAdditional(materialCrateSnapshot(entry, 7), registries());
                        assertFalse(host.hasUnreadableBottleCrateSnapshot(), context);
                        assertEquals(7, host.bottleCrate().getItem(0).getCount(), context);
                        var restored = new CompoundTag(); host.saveAdditional(restored, registries());
                        assertEquals(materialCrateSnapshot(entry, 7).getCompound("gt6modern_machine").get("covers"),
                            restored.getCompound("gt6modern_machine").get("covers"), context);
                    } else {
                        assertEquals(mainCase == 1 ? 0 : 3, host.bottleCrate().getItem(0).getCount(), context);
                        var expectedCovers = (coverCase == 0 || coverCase == 10) ? materialCrateSnapshot(entry, 3).getCompound("gt6modern_machine").get("covers")
                            : new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                                org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {}).savePersistent();
                        assertEquals(expectedCovers, saved.getCompound("gt6modern_machine").get("covers"), context);
                    }
                }
            }
        }
    }

    @Test void historicalCrateOpaqueOuterEnvelopesRetainTheirExactTypeAndRecoverThroughEmptyLegacySnapshots() {
        for (int legacyId : new int[]{8700, 8600}) {
            var entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).getFirst();
            for (boolean reused : new boolean[]{false, true}) for (int mode = 0; mode < 6; mode++) {
                var host = entity(entry);
                if (reused) host.loadAdditional(materialCrateSnapshot(entry, 11), registries());
                var incoming = materialCrateSnapshot(entry, 3); var machine = incoming.getCompound("gt6modern_machine");
                switch (mode) {
                    case 0 -> incoming.putString("gt6modern_machine", "original-raw-root");
                    case 1 -> { machine.putInt("schema_version", 9); machine.remove("catalog_bottle_crate"); }
                    case 2 -> machine.remove("schema_version");
                    case 3 -> machine.putString("schema_version", "2");
                    case 4 -> machine.putString("machine_id", "gt6modern:machine/storage_item/foreign");
                    case 5 -> machine.remove("machine_id");
                    default -> throw new AssertionError();
                }
                host.loadAdditional(incoming, registries()); assertTrue(host.hasUnreadableBottleCrateSnapshot());
                var saved = new CompoundTag(); host.saveAdditional(saved, registries());
                assertEquals(incoming.get("gt6modern_machine"), saved.get("gt6modern_machine"));
                var legacy = materialCrateSnapshot(entry, 1); var clear = legacy.getCompound("gt6modern_machine");
                clear.remove("catalog_bottle_crate"); clear.remove("covers");
                host.loadAdditional(legacy, registries()); assertFalse(host.hasUnreadableBottleCrateSnapshot());
                assertTrue(host.bottleCrate().isEmpty());
                var reset = new CompoundTag(); host.saveAdditional(reset, registries());
                assertEquals(new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                    org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {}).savePersistent(),
                    reset.getCompound("gt6modern_machine").get("covers"));
            }
        }
    }

    private static CompoundTag materialCrateSnapshot(MachineCatalogEntry entry, int bottles) {
        var donor = entity(entry);
        donor.bottleCrate().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE, bottles));
        var snapshot = new CompoundTag(); donor.saveAdditional(snapshot, registries());
        var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
            org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
        covers.install(org.gt6modern.core.attachment.AttachmentSide.UP,
            org.gt6modern.neoforge.attachment.Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
        snapshot.getCompound("gt6modern_machine").put("covers", covers.savePersistent());
        return snapshot;
    }

}
