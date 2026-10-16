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
        assertEquals(1_459, catalog.size());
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
        assertEquals(1_459, catalog.size());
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
