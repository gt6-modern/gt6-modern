// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.attachment.AttachmentHostState;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.junit.jupiter.api.Test;

/**
 * PR #331 review acceptance (2026-09-29): the platform-half findings that do not need a live Level.
 *
 * <p>Finding 2 (capability advertisement), finding 6 (survival-steam cover persistence) and finding
 * 7 (the energy gate must precede every family early return) are all observable through the
 * machine's own public surface, so each assertion below is a real falsifier rather than a
 * structural check.</p>
 */
class MachineAttachmentPlatformTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(-4, 64, 9);
    private static final ItemStack PAYLOAD = new ItemStack(Items.GOLD_INGOT);

    private static MachineBlockEntity machine(int legacyId) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).getFirst();
        return new MachineBlockEntity(
            BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), entry);
    }

    private static SideAttachment whitelistOf(ItemStack stack) {
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return Gt6Attachments.ITEM_FILTER.interact(
            AttachmentSide.NORTH,
            Gt6Attachments.ITEM_FILTER.defaultAttachment(),
            AttachmentInteraction.configure(
                new NamespacedId(key.getNamespace(), key.getPath()), 0, 0, false)
        ).attachment();
    }

    private static SideAttachment blacklistOf(ItemStack stack) {
        return Gt6Attachments.ITEM_FILTER.interact(
            AttachmentSide.NORTH,
            whitelistOf(stack),
            AttachmentInteraction.use(0, 0, false)
        ).attachment();
    }

    private static SideAttachment blockingShutter() {
        return Gt6Attachments.SHUTTER.interact(
            AttachmentSide.NORTH,
            Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0, 0, false)
        ).attachment();
    }

    /** Finding 2: a machine must advertise the capabilities its runtimes actually expose. */
    @Test
    void machineAdvertisesItemAndFluidAttachmentSupportForItsRuntimes() {
        MachineBlockEntity processing = machine(20021);
        assertTrue(processing.supportsAttachment(AttachmentHostRequirement.ITEM),
            "an item filter cover must be accepted by a machine exposing an item handler");
        assertTrue(processing.supportsAttachment(AttachmentHostRequirement.FLUID),
            "a fluid filter cover must be accepted by a machine exposing a fluid handler");
        assertTrue(processing.supportsAttachment(AttachmentHostRequirement.ANY_TICKING),
            "the inherited ticking requirement must stay advertised");

        // Negative control: the advertisement follows the runtime, it is not blanket-true.
        MachineBlockEntity generator = MachineCatalog.loadDefault()
            .ofFamily(MachineFamily.BURNING_BOX_GENERATOR).stream()
            .filter(candidate -> !MachineBlockEntity.isElectricSolarPanel(candidate))
            .findFirst().map(entry -> new MachineBlockEntity(
                BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), entry))
            .orElseThrow();
        assertFalse(generator.supportsAttachment(AttachmentHostRequirement.ITEM),
            "an energy-only shell exposes no item handler and must not advertise ITEM");
        assertFalse(generator.supportsAttachment(AttachmentHostRequirement.FLUID),
            "an energy-only shell exposes no fluid handler and must not advertise FLUID");
    }

    /** Finding 3 (sync half): the chunk-sync payload must carry the cover visuals. */
    @Test
    void updateTagCarriesCoverVisualsAndTheClientAppliesThem() {
        MachineBlockEntity server = machine(20021);
        server.installCover(Direction.NORTH, whitelistOf(new ItemStack(Items.IRON_INGOT)));
        CompoundTag tag = server.getUpdateTag(REGISTRIES);
        assertTrue(tag.contains("gt6modern_attachment_visuals", net.minecraft.nbt.Tag.TAG_COMPOUND),
            "the machine update tag must carry the cover visuals");

        MachineBlockEntity client = machine(20021);
        client.handleUpdateTag(tag, REGISTRIES);
        assertFalse(client.attachments().receivedVisuals().attachments().isEmpty(),
            "the client must apply the received cover visuals");
    }

    /** Finding 6: the survival-steam shells return early in save/load and used to drop covers. */
    @Test
    void survivalSteamMachineKeepsItsCoverConfigurationAcrossSaveReload() {
        MachineBlockEntity original = machine(1102);
        SideAttachment installed = blacklistOf(PAYLOAD);
        original.installCover(Direction.DOWN, installed);
        CompoundTag tag = new CompoundTag();
        original.saveAdditional(tag, REGISTRIES);

        MachineBlockEntity restored = machine(1102);
        restored.loadAdditional(tag, REGISTRIES);

        var restoredCover = restored.attachments().attachment(AttachmentSide.DOWN).orElseThrow();
        assertEquals(installed.configuration(), restoredCover.configuration(),
            "the survival-steam payload must carry the cover configuration across a reload");
        assertEquals(installed.state(), restoredCover.state());
    }

    /** Finding 7: the connection gate must run before the survival-steam/drill/basic returns. */
    @Test
    void connectionBlockingCoverGatesEnergyOnEveryEarlyReturnFamily() {
        int gated = 0;
        // 1102/1202 = survival-steam shells, 17999 = bedrock drill, 20021 = basic processing.
        for (int legacyId : new int[]{1102, 1202, 17999, 20021}) {
            MachineBlockEntity entity = machine(legacyId);
            Direction side = legacyId == 20021 ? entity.facing().getOpposite() : Direction.NORTH;
            if (legacyId == 20021) {
                assertNotNull(entity.nativeEnergyHandler(side), "basic processing must expose its source rear");
            }
            if (entity.nativeEnergyHandler(side) == null) {
                continue; // this shell exposes no energy route on this face at all
            }
            gated++;
            entity.installCover(side, blockingShutter());
            assertNull(entity.nativeEnergyHandler(side),
                "the cover policy must gate energy before the early return of legacy id " + legacyId);
        }
        assertTrue(gated >= 2,
            "at least two families with an energy route must have been gated, gated=" + gated);
    }

    private static CompoundTag baseMachineSave(int legacyId) {
        CompoundTag tag = new CompoundTag();
        machine(legacyId).saveAdditional(tag, REGISTRIES);
        return tag;
    }

    private static net.minecraft.nbt.ListTag legacyEntry(AttachmentSide side, String id) {
        net.minecraft.nbt.CompoundTag entry = new net.minecraft.nbt.CompoundTag();
        entry.putString("side", side.serializedName());
        entry.putString("id", id);
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        list.add(entry);
        return list;
    }

    /**
     * A modern cover compound whose attachment snapshot is valid but whose host_state is malformed
     * (missing required byte, or unsupported schema) must leave the entire live cover set, cover
     * state and stop state untouched — no partial live mutation.
     */
    @Test
    void malformedHostStateDoesNotPartiallyApplyCovers() {
        for (int legacyId : new int[]{20021, 1102}) {
            MachineBlockEntity donor = machine(legacyId);
            donor.installCover(Direction.DOWN, blacklistOf(PAYLOAD));
            CompoundTag valid = new CompoundTag();
            donor.saveAdditional(valid, REGISTRIES);

            for (String field : new String[]{"stopped", "schema_version"}) {
                CompoundTag corrupt = valid.copy();
                CompoundTag covers = corrupt.getCompound("gt6modern_machine").getCompound("covers");
                CompoundTag hostState = covers.getCompound("host_state");
                if (field.equals("stopped")) {
                    hostState.remove("stopped");
                } else {
                    hostState.putInt("schema_version", 999);
                }
                covers.put("host_state", hostState);

                // Target is seeded with an independent prior set and a stopped host state.
                MachineBlockEntity target = machine(legacyId);
                target.installCover(Direction.NORTH, whitelistOf(new ItemStack(Items.IRON_INGOT)));
                target.installCover(Direction.SOUTH,
                    Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
                target.attachments().refreshHostState(side -> 0);
                assertTrue(target.attachments().hostState().stopped(),
                    "legacy id " + legacyId + ": controller default must stop the host");
                CompoundTag before = target.attachments().savePersistent();

                target.loadAdditional(corrupt, REGISTRIES);

                assertEquals(before, target.attachments().savePersistent(),
                    "legacy id " + legacyId + " field " + field
                        + ": a malformed host_state must leave the whole live cover set unchanged");
            }
        }
    }

    /**
     * A legacy side+id list whose first entry is valid and a later entry is malformed, carries an
     * unknown id, or repeats a side must leave the whole live cover set untouched. The old
     * entry-by-entry implementation mutated the first side before failing on the later entry.
     */
    @Test
    void malformedLaterLegacyEntryDoesNotPartiallyApplyCovers() {
        for (int legacyId : new int[]{20021, 1102}) {
            String firstId = Gt6Attachments.ITEM_FILTER.id().toString();

            // malformed later entry: first entry valid, second missing id
            net.minecraft.nbt.ListTag malformed = legacyEntry(AttachmentSide.DOWN, firstId);
            malformed.add(new net.minecraft.nbt.CompoundTag());

            // unknown later id: first entry valid, second resolves to no registry behavior
            net.minecraft.nbt.ListTag unknown = legacyEntry(AttachmentSide.DOWN, firstId);
            unknown.add(legacyEntry(AttachmentSide.SOUTH, "gt6modern:no_such_cover").getCompound(0));

            // duplicate side: two entries on the same face
            net.minecraft.nbt.ListTag duplicate = legacyEntry(AttachmentSide.DOWN, firstId);
            duplicate.add(legacyEntry(AttachmentSide.DOWN, firstId).getCompound(0));

            for (net.minecraft.nbt.ListTag candidate :
                new net.minecraft.nbt.ListTag[]{malformed, unknown, duplicate}) {
                MachineBlockEntity target = machine(legacyId);
                target.installCover(Direction.NORTH, whitelistOf(PAYLOAD));
                target.installCover(Direction.SOUTH,
                    Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
                target.attachments().refreshHostState(side -> 0);
                CompoundTag before = target.attachments().savePersistent();

                CompoundTag save = baseMachineSave(legacyId);
                save.getCompound("gt6modern_machine").put("covers", candidate);
                target.loadAdditional(save, REGISTRIES);

                assertEquals(before, target.attachments().savePersistent(),
                    "legacy id " + legacyId
                        + ": a corrupt legacy list must leave the whole live cover set unchanged");
            }
        }
    }

    /**
     * A valid complete payload replaces the whole prior set (config and host state), a valid
     * legacy list installs registry defaults for the listed sides, a wrong-element list and an
     * absent/wrong-typed covers tag leave the live set untouched, and an empty ListTag clears.
     */
    @Test
    void validCoversReplaceWholeSetAndCorruptFormsAreRejected() {
        for (int legacyId : new int[]{20021, 1102}) {
            // Valid modern roundtrip: configured filter plus cover controller, host stopped.
            MachineBlockEntity donor = machine(legacyId);
            SideAttachment installed = blacklistOf(PAYLOAD);
            donor.installCover(Direction.DOWN, installed);
            donor.installCover(Direction.SOUTH,
                Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
            donor.attachments().refreshHostState(side -> 0);
            CompoundTag valid = new CompoundTag();
            donor.saveAdditional(valid, REGISTRIES);
            CompoundTag expected = donor.attachments().savePersistent();

            MachineBlockEntity target = machine(legacyId);
            target.installCover(Direction.UP, whitelistOf(new ItemStack(Items.IRON_INGOT)));
            target.loadAdditional(valid.copy(), REGISTRIES);

            assertTrue(target.attachments().attachment(AttachmentSide.UP).isEmpty(),
                "legacy id " + legacyId + ": the prior cover set must be replaced, not merged");
            assertEquals(expected, target.attachments().savePersistent(),
                "legacy id " + legacyId + ": the committed set must equal the donor set");
            assertTrue(target.attachments().hostState().stopped(),
                "legacy id " + legacyId + ": the persisted stop state must be restored");

            // Valid legacy list: defaults for the listed sides, prior omitted side gone.
            MachineBlockEntity legacyTarget = machine(legacyId);
            legacyTarget.installCover(Direction.UP, whitelistOf(new ItemStack(Items.IRON_INGOT)));
            net.minecraft.nbt.ListTag twoEntries = legacyEntry(AttachmentSide.DOWN, installed.id().toString());
            twoEntries.add(legacyEntry(
                AttachmentSide.SOUTH, Gt6Attachments.COVER_CONTROLLER.id().toString())
                .getCompound(0));
            CompoundTag legacySave = baseMachineSave(legacyId);
            legacySave.getCompound("gt6modern_machine").put("covers", twoEntries);
            legacyTarget.loadAdditional(legacySave, REGISTRIES);

            assertTrue(legacyTarget.attachments().attachment(AttachmentSide.UP).isEmpty(),
                "legacy id " + legacyId + ": the omitted side must be cleared");
            assertEquals(Gt6Attachments.ITEM_FILTER.defaultAttachment(),
                legacyTarget.attachments().attachment(AttachmentSide.DOWN).orElseThrow(),
                "legacy id " + legacyId + ": legacy list installs the default behavior");
            assertEquals(Gt6Attachments.COVER_CONTROLLER.defaultAttachment(),
                legacyTarget.attachments().attachment(AttachmentSide.SOUTH).orElseThrow(),
                "legacy id " + legacyId + ": legacy list installs the default behavior");
            assertEquals(org.gt6modern.core.attachment.AttachmentHostState.RUNNING,
                legacyTarget.attachments().hostState(),
                "legacy id " + legacyId + ": a migrated legacy list starts running");

            // Empty legacy ListTag clears the set.
            CompoundTag emptySave = baseMachineSave(legacyId);
            emptySave.getCompound("gt6modern_machine")
                .put("covers", new net.minecraft.nbt.ListTag());
            legacyTarget.loadAdditional(emptySave, REGISTRIES);
            for (AttachmentSide side : AttachmentSide.values()) {
                assertTrue(legacyTarget.attachments().attachment(side).isEmpty(),
                    "legacy id " + legacyId + ": an empty list must clear all sides");
            }
            assertEquals(org.gt6modern.core.attachment.AttachmentHostState.RUNNING,
                legacyTarget.attachments().hostState(),
                "legacy id " + legacyId + ": an empty list starts running");

            // Wrong-element-type list preserves the live set.
            MachineBlockEntity wrongType = machine(legacyId);
            wrongType.installCover(Direction.DOWN, installed);
            CompoundTag wrongTypeBefore = wrongType.attachments().savePersistent();
            net.minecraft.nbt.ListTag stringList = new net.minecraft.nbt.ListTag();
            stringList.add(net.minecraft.nbt.StringTag.valueOf("bad"));
            CompoundTag wrongTypeSave = baseMachineSave(legacyId);
            wrongTypeSave.getCompound("gt6modern_machine").put("covers", stringList);
            wrongType.loadAdditional(wrongTypeSave, REGISTRIES);
            assertEquals(wrongTypeBefore, wrongType.attachments().savePersistent(),
                "legacy id " + legacyId + ": a wrong-element list must preserve the live set");

            // Absent and wrong-typed covers both preserve the live set.
            MachineBlockEntity absent = machine(legacyId);
            absent.installCover(Direction.DOWN, installed);
            CompoundTag absentBefore = absent.attachments().savePersistent();
            absent.loadAdditional(baseMachineSave(legacyId), REGISTRIES);
            assertEquals(absentBefore, absent.attachments().savePersistent(),
                "legacy id " + legacyId + ": an absent covers tag must preserve the live set");

            CompoundTag wrongTyped = baseMachineSave(legacyId);
            wrongTyped.getCompound("gt6modern_machine")
                .putInt("covers", 7);
            absent.loadAdditional(wrongTyped, REGISTRIES);
            assertEquals(absentBefore, absent.attachments().savePersistent(),
                "legacy id " + legacyId + ": a wrong-typed covers tag must preserve the live set");
        }
    }

    /**
     * B00 PR #370: the generic envelope must validate its machine identity before the first
     * mutation. A missing, non-string or foreign machine_id is rejected atomically: the complete
     * saved state (covers plus energy/basic-processing) and the live host stopped state stay
     * unchanged for both supported outer schemas, including the legacy side+id cover list.
     *
     * <p>The seeded target carries 32 KU of distinguishable energy, a configured filter and a
     * stopped host; the incoming saves carry a different cover layout and zero energy, so an
     * invalid load that overwrote the target would be observable.</p>
     */
    @Test
    void genericEnvelopeRejectsMissingNonStringAndForeignMachineIdAtomically() {
        String foreignId = machine(1102).entry().id().toString();

        // Schema-2 donor: real current compound cover layout (blacklist on NORTH), zero energy.
        MachineBlockEntity donor = machine(20021);
        donor.installCover(Direction.NORTH, blacklistOf(PAYLOAD));
        CompoundTag schemaTwo = new CompoundTag();
        donor.saveAdditional(schemaTwo, REGISTRIES);

        // Schema-1 save: legacy side+id list, no basic_processing payload.
        CompoundTag schemaOne = baseMachineSave(20021);
        CompoundTag schemaOneData = schemaOne.getCompound("gt6modern_machine");
        schemaOneData.putInt("schema_version", 1);
        schemaOneData.remove("basic_processing");
        schemaOneData.put("covers",
            legacyEntry(AttachmentSide.DOWN, Gt6Attachments.ITEM_FILTER.id().toString()));

        for (int outerSchema : new int[]{1, 2}) {
            for (String mutation : new String[]{"missing", "non_string", "foreign"}) {
                CompoundTag save = outerSchema == 2 ? schemaTwo.copy() : schemaOne.copy();
                CompoundTag machineData = save.getCompound("gt6modern_machine");
                switch (mutation) {
                    case "missing" -> machineData.remove("machine_id");
                    case "non_string" -> machineData.putInt("machine_id", 7);
                    default -> machineData.putString("machine_id", foreignId);
                }

                MachineBlockEntity target = machine(20021);
                target.nativeEnergyHandler(null).receive(new EnergyPacket(
                    org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_PUSH, -32, 1), false);
                target.installCover(Direction.DOWN, whitelistOf(PAYLOAD));
                target.installCover(Direction.SOUTH,
                    Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
                target.attachments().refreshHostState(side -> 0);
                assertEquals(AttachmentHostState.STOPPED, target.attachments().hostState(),
                    "the seeded live host must be stopped before the load");
                assertTrue(target.basicProcessing().energyBuffer().snapshot().storedUnits() > 0,
                    "the seeded live machine must carry distinguishable stored energy");

                CompoundTag before = new CompoundTag();
                target.saveAdditional(before, REGISTRIES);
                long beforeEnergy = target.basicProcessing().energyBuffer().snapshot().storedUnits();

                target.loadAdditional(save, REGISTRIES);

                CompoundTag after = new CompoundTag();
                target.saveAdditional(after, REGISTRIES);
                assertEquals(before, after,
                    "schema " + outerSchema + " id " + mutation
                        + ": a rejected identity must leave the complete live machine state unchanged");
                assertEquals(AttachmentHostState.STOPPED, target.attachments().hostState(),
                    "schema " + outerSchema + " id " + mutation
                        + ": a rejected identity must leave the stopped host state unchanged");
                assertEquals(beforeEnergy,
                    target.basicProcessing().energyBuffer().snapshot().storedUnits(),
                    "schema " + outerSchema + " id " + mutation
                        + ": a rejected identity must leave stored energy unchanged");
            }
        }
    }

    /**
     * B00 PR #370: a matching identity keeps the supported old/current layouts usable. The
     * schema-2 compound restores the donor's configured covers and nonzero energy over a target
     * with a different live cover set and energy baseline; the schema-1 legacy side+id list
     * installs registry defaults, drops the schema-2 basic_processing payload and restores its
     * matching generic energy. This is the guard against an unconditional no-op rejection.
     */
    @Test
    void genericEnvelopeWithMatchingIdentityAppliesSupportedLayouts() {
        MachineBlockEntity donor = machine(20021);
        donor.nativeEnergyHandler(null).receive(new EnergyPacket(
            org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_PUSH, -32, 1), false);
        assertTrue(donor.basicProcessing().energyBuffer().snapshot().storedUnits() > 0,
            "the donor must carry nonzero energy to make a no-op restore fail");
        donor.installCover(Direction.DOWN, blacklistOf(PAYLOAD));
        donor.installCover(Direction.SOUTH,
            Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
        donor.attachments().refreshHostState(side -> 0);
        assertEquals(AttachmentHostState.STOPPED, donor.attachments().hostState(),
            "the donor host must be stopped");
        CompoundTag current = new CompoundTag();
        donor.saveAdditional(current, REGISTRIES);
        long donorEnergy = donor.basicProcessing().energyBuffer().snapshot().storedUnits();

        MachineBlockEntity target = machine(20021);
        target.installCover(Direction.UP, whitelistOf(new ItemStack(Items.IRON_INGOT)));
        assertFalse(target.attachments().hostState().stopped(),
            "the target must start with a running host and no matching covers");
        assertEquals(0, target.basicProcessing().energyBuffer().snapshot().storedUnits(),
            "the target must start at a different energy baseline than the donor");

        target.loadAdditional(current.copy(), REGISTRIES);

        CompoundTag restored = new CompoundTag();
        target.saveAdditional(restored, REGISTRIES);
        assertEquals(current, restored,
            "a matching identity must restore the complete schema-2 machine state");
        assertEquals(donorEnergy,
            target.basicProcessing().energyBuffer().snapshot().storedUnits(),
            "schema-2 energy must actually restore into the different baseline");
        assertTrue(target.attachments().attachment(AttachmentSide.UP).isEmpty(),
            "the prior cover set must be replaced, not merged");
        assertEquals(AttachmentHostState.STOPPED, target.attachments().hostState(),
            "the persisted stop state must be restored");

        // Schema-1 legacy side+id list: registry defaults, no basic_processing, generic energy.
        CompoundTag schemaOne = current.copy();
        CompoundTag machineData = schemaOne.getCompound("gt6modern_machine");
        machineData.putInt("schema_version", 1);
        machineData.remove("basic_processing");
        machineData.put("covers",
            legacyEntry(AttachmentSide.DOWN, Gt6Attachments.ITEM_FILTER.id().toString()));

        MachineBlockEntity legacyTarget = machine(20021);
        legacyTarget.installCover(Direction.UP, whitelistOf(new ItemStack(Items.IRON_INGOT)));
        assertEquals(0, legacyTarget.basicProcessing().energyBuffer().snapshot().storedUnits(),
            "the schema-1 target must start at a different energy baseline");

        legacyTarget.loadAdditional(schemaOne.copy(), REGISTRIES);

        assertTrue(legacyTarget.attachments().attachment(AttachmentSide.UP).isEmpty(),
            "the schema-1 list must replace the prior cover set");
        assertEquals(Gt6Attachments.ITEM_FILTER.defaultAttachment(),
            legacyTarget.attachments().attachment(AttachmentSide.DOWN).orElseThrow(),
            "the schema-1 list must install registry defaults");
        assertEquals(AttachmentHostState.RUNNING, legacyTarget.attachments().hostState(),
            "a migrated legacy list starts running");
        assertEquals(donorEnergy,
            legacyTarget.basicProcessing().energyBuffer().snapshot().storedUnits(),
            "schema-1 matching generic energy must restore");
    }

    /**
     * Regression: a machine save with an unsupported/foreign outer schema must not apply any cover
     * payload, so the live attachment state is preserved (fail-closed restore).
     */
    @Test
    void unsupportedMachineSchemaDoesNotApplyCovers() {
        // Baseline: a valid save round-trips its configured cover.
        MachineBlockEntity donor = machine(20021);
        SideAttachment installed = blacklistOf(PAYLOAD);
        donor.installCover(Direction.DOWN, installed);
        CompoundTag valid = new CompoundTag();
        donor.saveAdditional(valid, REGISTRIES);

        // Corrupt only the outer schema to an unsupported version.
        CompoundTag corrupt = valid.copy();
        corrupt.getCompound("gt6modern_machine")
            .putInt("schema_version", MachineBlockEntity.PERSISTENCE_SCHEMA_VERSION + 1);

        MachineBlockEntity target = machine(20021);
        target.installCover(Direction.DOWN, whitelistOf(new ItemStack(Items.IRON_INGOT)));
        SideAttachment before = target.attachments().attachment(AttachmentSide.DOWN).orElseThrow();

        target.loadAdditional(corrupt, REGISTRIES);

        SideAttachment after = target.attachments().attachment(AttachmentSide.DOWN).orElseThrow();
        assertEquals(before.configuration(), after.configuration(),
            "an unsupported schema must leave the live cover configuration untouched");
        assertEquals(before.state(), after.state(),
            "an unsupported schema must leave the live cover state untouched");
    }

    @Test void craftingOldRecordAndOtherCoverSurviveTwoFreshOwnersWithContents() {
        var original = machine(20021);
        var crafting = new org.gt6modern.core.attachment.SideAttachment(org.gt6modern.core.attachment.CraftingCoverState.ID,
            new org.gt6modern.core.attachment.AttachmentFields(java.util.Map.of("inverted", "1", "outward", "0")),
            new org.gt6modern.core.attachment.AttachmentFields(java.util.Map.of("signal", "+0013", "mode", "+0015", "slot", "-032768")));
        assertTrue(original.itemHandler(null).insertItem(0, new ItemStack(Items.IRON_INGOT, 17), false).isEmpty());
        original.attachments().install(AttachmentSide.NORTH, crafting);
        original.attachments().install(AttachmentSide.UP, Gt6Attachments.ITEM_FILTER.defaultAttachment());
        var expected = original.attachments().savePersistent();
        var saved = new CompoundTag(); original.saveAdditional(saved, REGISTRIES);
        for (int generation = 0; generation < 2; generation++) {
            var fresh = machine(20021); fresh.loadAdditional(saved, REGISTRIES);
            assertEquals(expected, fresh.attachments().savePersistent());
            assertTrue(fresh.itemHandler(null).getStackInSlot(0).is(Items.IRON_INGOT));
            assertEquals(17, fresh.itemHandler(null).getStackInSlot(0).getCount());
            var next = new CompoundTag(); fresh.saveAdditional(next, REGISTRIES); saved = next;
        }
    }

}