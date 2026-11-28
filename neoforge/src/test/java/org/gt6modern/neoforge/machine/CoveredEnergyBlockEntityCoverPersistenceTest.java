// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * #442: {@code CoveredEnergyBlockEntity} (324 lines, includes the cover NBT envelope) was
 * covered only by GameTests. Its save/load path carries the schema version, the owning machine
 * id and the whole cover set, and its failure modes are the dangerous kind: a tampered or
 * foreign envelope must leave the host with no covers rather than with someone else's.
 *
 * <p>Every rejection case is measured against a payload that is proven acceptable: the same
 * tag, saved by a host that really has a cover, loads fine when untouched. That control is what
 * keeps the rejections from passing vacuously.</p>
 */
class CoveredEnergyBlockEntityCoverPersistenceTest {
    private static final String ENVELOPE = "gt6modern_energy_covers";
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String MACHINE_ID = "machine_id";
    private static final String COVERS = "covers";

    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static BatteryBoxBlockEntity fresh() {
        var block = Gt6Blocks.machineBlocks().values().stream()
            .map(java.util.function.Supplier::get)
            .filter(BatteryBoxBlock.class::isInstance)
            .map(BatteryBoxBlock.class::cast)
            .findFirst()
            .orElseThrow(() -> new AssertionError("no battery box block registered"));
        return new BatteryBoxBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    /** A host that really carries one cover, and the tag it saves. */
    private static CompoundTag savedWithOneCover() {
        BatteryBoxBlockEntity host = fresh();
        var behavior = (CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(
            AttachmentId.gt6Modern("cover_scale_progress"));
        host.attachments().install(AttachmentSide.NORTH, behavior.defaultAttachment());
        CompoundTag tag = new CompoundTag();
        host.saveAdditional(tag, registries());
        return tag;
    }

    private static void assertNoCovers(BatteryBoxBlockEntity host, String why) {
        for (AttachmentSide side : AttachmentSide.values()) {
            assertTrue(host.attachments().attachment(side).isEmpty(),
                why + " (cover survived on " + side + ")");
        }
    }

    private static void assertHasCover(BatteryBoxBlockEntity host, String why) {
        assertTrue(host.attachments().attachment(AttachmentSide.NORTH).isPresent(), why);
    }

    @Test
    void savedTagCarriesTheSchemaVersionMachineIdAndCoverSet() {
        CompoundTag tag = savedWithOneCover();
        assertTrue(tag.contains(ENVELOPE, Tag.TAG_COMPOUND), "the envelope must be a compound");
        CompoundTag envelope = tag.getCompound(ENVELOPE);
        assertEquals(1, envelope.getInt(SCHEMA_VERSION), "schema version must be recorded");
        assertFalse(envelope.getString(MACHINE_ID).isBlank(), "the owning machine id must be recorded");
        assertTrue(envelope.contains(COVERS, Tag.TAG_COMPOUND), "the cover set must be recorded");
    }

    /**
     * The control: an untouched payload restores its cover. Without this the rejections below
     * would also pass if the loader simply ignored everything.
     */
    @Test
    void anUntamperedEnvelopeRestoresItsCovers() {
        BatteryBoxBlockEntity restored = fresh();
        restored.loadAdditional(savedWithOneCover(), registries());
        assertHasCover(restored, "a valid envelope must restore the cover");
    }

    /** A stale schema version means the payload's shape is not this build's shape. */
    @Test
    void anUnknownSchemaVersionIsIgnored() {
        CompoundTag tag = savedWithOneCover();
        tag.getCompound(ENVELOPE).putInt(SCHEMA_VERSION, 99);
        BatteryBoxBlockEntity host = fresh();
        host.loadAdditional(tag, registries());
        assertNoCovers(host, "a future schema version must not be applied");
    }

    /**
     * The machine id check is what stops one machine's covers being grafted onto another:
     * without it a copied save file would silently carry covers across machine identities.
     */
    @Test
    void anEnvelopeForAnotherMachineIsIgnored() {
        CompoundTag tag = savedWithOneCover();
        tag.getCompound(ENVELOPE).putString(MACHINE_ID, "gt6modern:machine/somewhere_else");
        BatteryBoxBlockEntity host = fresh();
        host.loadAdditional(tag, registries());
        assertNoCovers(host, "another machine's covers must not be adopted");
    }

    @Test
    void anEnvelopeMissingTheSchemaVersionIsIgnored() {
        CompoundTag tag = savedWithOneCover();
        tag.getCompound(ENVELOPE).remove(SCHEMA_VERSION);
        BatteryBoxBlockEntity host = fresh();
        host.loadAdditional(tag, registries());
        assertNoCovers(host, "an envelope without a schema version must not be applied");
    }

    @Test
    void anEnvelopeMissingTheCoverSetIsIgnored() {
        CompoundTag tag = savedWithOneCover();
        tag.getCompound(ENVELOPE).remove(COVERS);
        BatteryBoxBlockEntity host = fresh();
        host.loadAdditional(tag, registries());
        assertNoCovers(host, "an envelope without a cover set must not be applied");
    }

    /** A wrong-typed envelope is corruption, not an empty cover set. */
    @Test
    void aWrongTypedEnvelopeIsIgnored() {
        CompoundTag tag = new CompoundTag();
        tag.putString(ENVELOPE, "not a compound");
        BatteryBoxBlockEntity host = fresh();
        host.loadAdditional(tag, registries());
        assertNoCovers(host, "a wrong-typed envelope must be ignored rather than applied");
    }

    /** A tag from an older save with no envelope at all is simply a machine with no covers. */
    @Test
    void aTagWithoutAnEnvelopeLeavesTheHostWithoutCovers() {
        BatteryBoxBlockEntity host = fresh();
        host.loadAdditional(new CompoundTag(), registries());
        assertNoCovers(host, "no envelope means no covers");
        assertNotNull(host.attachments());
    }
}
