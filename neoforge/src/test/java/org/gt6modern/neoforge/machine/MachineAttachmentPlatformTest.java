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