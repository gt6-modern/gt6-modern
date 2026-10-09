// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.junit.jupiter.api.Test;

/**
 * Runtime tests for the detached redstone-wire transport block entity.
 */
class CatalogRedstoneRuntimeTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final int[] IDS = {27000, 27006, 27050, 27056, 27500, 27506};

    private static CatalogTransportBlockEntity node(int id) {
        CatalogTransportBlock block = (CatalogTransportBlock) Gt6Blocks.catalogTransportBlocks()
                .get(ResourceLocation.parse("gt6modern:transport/redstone_wire/" + id))
                .get();
        return new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    @Test
    void sixRegisteredIdsProduceDetachedRuntime() {
        for (int id : IDS) {
            CatalogTransportBlockEntity be = node(id);
            CatalogRedstoneRuntime runtime = be.redstoneRuntime();
            assertNotNull(runtime, "runtime null for id " + id);
            assertEquals(0L, runtime.rawSignal(), "raw for id " + id);
            assertEquals(0, runtime.mode(), "mode for id " + id);
            assertEquals(-1, runtime.receivedSide(), "received for id " + id);
            assertTrue(be.supportsAttachment(AttachmentHostRequirement.SWITCHABLE_MODE),
                    "switchable mode unsupported for id " + id);
        }
    }

    @Test
    void setModeAndOwnerSignalDriveProjectionOnly() {
        CatalogTransportBlockEntity be = node(27000);
        CatalogRedstoneRuntime runtime = be.redstoneRuntime();

        runtime.setMode(3);
        be.setRedstoneSignal(12);

        assertEquals(12L * 2147483647L, runtime.rawSignal());
        assertEquals(3, runtime.mode());
        assertEquals(12, be.redstoneSignal());

        CatalogTransportBlockEntity other = node(27000);
        other.setRedstoneSignal(12);
        assertEquals(0, other.redstoneRuntime().mode(),
                "fresh runtime must not inherit mode");
    }

    @Test
    void saveLoadValidRoundtripPreservesTypes() {
        CatalogTransportBlockEntity be = node(27006);
        CatalogRedstoneRuntime runtime = be.redstoneRuntime();
        runtime.setMode(4);

        CatalogRedstoneRuntime copyHolder = node(27006).redstoneRuntime();
        copyHolder.load(validTag(27006, 4, 6L * 2147483647L, -1));
        CompoundTag saved = copyHolder.save();

        assertEquals(Tag.TAG_INT, saved.getTagType("schema_version"));
        assertEquals(Tag.TAG_INT, saved.getTagType("legacy_id"));
        assertEquals(Tag.TAG_INT, saved.getTagType("mode"));
        assertEquals(Tag.TAG_LONG, saved.getTagType("raw"));
        assertEquals(Tag.TAG_INT, saved.getTagType("received"));

        CatalogRedstoneRuntime target = node(27006).redstoneRuntime();
        target.load(saved);
        assertEquals(4, target.mode());
        assertEquals(6L * 2147483647L, target.rawSignal());
        assertEquals(-1, target.receivedSide());
    }

    @Test
    void malformedRuntimeLoadsAreAtomic() {
        CompoundTag valid = validTag(27006, 4, 6L * 2147483647L, -1);

        CompoundTag badSchema = valid.copy();
        badSchema.putInt("schema_version", 2);

        CompoundTag foreignId = valid.copy();
        foreignId.putInt("legacy_id", 27500);

        CompoundTag missingRaw = valid.copy();
        missingRaw.remove("raw");

        CompoundTag intRaw = valid.copy();
        intRaw.putInt("raw", 3);

        CompoundTag stringMode = valid.copy();
        stringMode.putString("mode", "x");

        CompoundTag outOfRangeMode = valid.copy();
        outOfRangeMode.putInt("mode", 99);

        CompoundTag outOfRangeRaw = valid.copy();
        outOfRangeRaw.putLong("raw", 16L * 2147483647L);

        CompoundTag outOfRangeReceived = valid.copy();
        outOfRangeReceived.putInt("received", 9);

        CompoundTag[] malformed = {
                badSchema, foreignId, missingRaw, intRaw, stringMode,
                outOfRangeMode, outOfRangeRaw, outOfRangeReceived
        };

        for (CompoundTag tag : malformed) {
            CatalogTransportBlockEntity be = node(27006);
            CatalogRedstoneRuntime runtime = be.redstoneRuntime();
            runtime.setMode(7);
            runtime.restoreLegacySignal(5);
            long beforeRaw = runtime.rawSignal();
            int beforeMode = runtime.mode();
            int beforeReceived = runtime.receivedSide();

            assertThrows(IllegalArgumentException.class, () -> runtime.load(tag),
                    "expected rejection for malformed tag");

            assertEquals(7, runtime.mode(), "mode changed after rejected load");
            assertEquals(beforeRaw, runtime.rawSignal(), "raw changed after rejected load");
            assertEquals(beforeMode, runtime.mode(), "mode not preserved");
            assertEquals(beforeReceived, runtime.receivedSide(), "received changed after rejected load");
        }
    }

    @Test
    void legacySchemaOneSnapshotUpgradesCompatibilitySignal() {
        CatalogTransportBlockEntity original = node(27000);
        original.setRedstoneSignal(12);

        CompoundTag tag = new CompoundTag();
        original.saveAdditional(tag, REGISTRIES);
        tag.remove("gt6modern_redstone_wire");

        CatalogTransportBlockEntity loaded = node(27000);
        loaded.loadAdditional(tag, REGISTRIES);

        assertEquals(12L * 2147483647L, loaded.redstoneRuntime().rawSignal());
        assertEquals(0, loaded.redstoneRuntime().mode(),
                "legacy snapshot must not carry mode");
    }

    @Test
    void malformedNestedPayloadDoesNotPartiallyApplyLegacySignal() throws Exception {
        CatalogTransportBlockEntity victim = node(27006);
        victim.redstoneRuntime().setMode(7);
        victim.redstoneRuntime().restoreLegacySignal(6);

        CompoundTag saved = new CompoundTag();
        victim.saveAdditional(saved, REGISTRIES);
        saved.getCompound("gt6modern_transport").putInt("redstone_signal", 12);
        saved.getCompound("gt6modern_redstone_wire").putInt("mode", 99);

        assertThrows(IllegalArgumentException.class, () -> victim.loadAdditional(saved, REGISTRIES));

        assertEquals(6L * 2147483647L, victim.redstoneRuntime().rawSignal(),
                "legacy signal partially applied");
        assertEquals(7, victim.redstoneRuntime().mode(),
                "mode changed on rejected load");
    }

    @Test
    void updateTagRoundtripAndMalformedVisualRaw() {
        CatalogTransportBlockEntity be = node(27050);
        CatalogRedstoneRuntime runtime = be.redstoneRuntime();
        runtime.setMode(5);
        be.setRedstoneSignal(4);

        long committedRaw = runtime.rawSignal();
        int committedMode = runtime.mode();

        CompoundTag update = be.getUpdateTag(REGISTRIES);
        CatalogTransportBlockEntity receiver = node(27050);
        receiver.handleUpdateTag(update, REGISTRIES);

        assertEquals(committedRaw, receiver.redstoneRuntime().rawSignal());
        assertEquals(committedMode, receiver.redstoneRuntime().mode());

        CompoundTag malformed = be.getUpdateTag(REGISTRIES);
        malformed.getCompound("gt6modern_redstone_wire").putString("raw", "x");
        receiver.handleUpdateTag(malformed, REGISTRIES);
        assertEquals(committedRaw, receiver.redstoneRuntime().rawSignal());
        assertEquals(committedMode, receiver.redstoneRuntime().mode());
    }

    @Test
    void readOnlyOperationsDoNotMutateState() {
        CatalogTransportBlockEntity be = node(27506);
        CatalogRedstoneRuntime runtime = be.redstoneRuntime();
        runtime.setMode(3);
        be.setRedstoneSignal(5);

        long beforeRaw = runtime.rawSignal();
        int beforeMode = runtime.mode();

        runtime.tickServer(null);
        assertEquals(0, runtime.outputSignal(null, Direction.NORTH));

        assertEquals(beforeRaw, runtime.rawSignal(), "raw mutated by read-only op");
        assertEquals(beforeMode, runtime.mode(), "mode mutated by read-only op");
    }

    private static CompoundTag validTag(int id, int mode, long raw, int received) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 1);
        tag.putInt("legacy_id", id);
        tag.putInt("mode", mode);
        tag.putLong("raw", raw);
        tag.putInt("received", received);
        return tag;
    }
}
