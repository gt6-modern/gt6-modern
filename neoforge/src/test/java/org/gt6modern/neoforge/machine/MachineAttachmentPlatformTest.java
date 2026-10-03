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
import org.gt6modern.core.attachment.AttachmentInteraction;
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
            if (entity.nativeEnergyHandler(Direction.NORTH) == null) {
                continue; // this shell exposes no energy route on this face at all
            }
            gated++;
            entity.installCover(Direction.NORTH, blockingShutter());
            assertNull(entity.nativeEnergyHandler(Direction.NORTH),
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
}