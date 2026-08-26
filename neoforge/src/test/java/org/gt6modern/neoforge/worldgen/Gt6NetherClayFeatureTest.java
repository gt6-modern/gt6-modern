// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.worldgen.NetherClay;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class Gt6NetherClayFeatureTest {
    @Test
    void onlyTheNetherDimensionIsAccepted() {
        assertTrue(Gt6NetherClayFeature.supportsDimension(Level.NETHER));
        assertFalse(Gt6NetherClayFeature.supportsDimension(Level.OVERWORLD));
        assertFalse(Gt6NetherClayFeature.supportsDimension(Level.END));
    }

    @Test
    void productionTargetResolvesTheRegisteredRedClayBlockRatherThanTheFeatureId() {
        var target = Gt6NetherClayFeature.resolveTargetBlock();

        assertNotNull(target);
        assertSame(Gt6Blocks.decorBlock(NetherClay.TARGET_BLOCK_ID), target);
        assertEquals(
            "gt6modern:red_clay",
            BuiltInRegistries.BLOCK.getKey(target).toString()
        );
    }

    @Test
    void exactHostIdentityAcceptsOnlyVanillaNetherrack() {
        assertTrue(Gt6NetherClayFeature.isExactNetherrack(
            Blocks.NETHERRACK.defaultBlockState()
        ));
        for (BlockState rejected : List.of(
                Blocks.AIR.defaultBlockState(),
                Blocks.CAVE_AIR.defaultBlockState(),
                Blocks.VOID_AIR.defaultBlockState(),
                Blocks.BASALT.defaultBlockState(),
                Blocks.BLACKSTONE.defaultBlockState(),
                Blocks.STONE.defaultBlockState(),
                Blocks.DEEPSLATE.defaultBlockState())) {
            assertFalse(Gt6NetherClayFeature.isExactNetherrack(rejected));
        }
    }

    @Test
    void selectedColumnVisitsY34ThenY33AndWritesOnlyExactNetherrack() {
        FakeAccess access = new FakeAccess(
            Blocks.NETHERRACK.defaultBlockState(), true, true
        );

        assertTrue(Gt6NetherClayFeature.placeSelectedColumn(access, 7, 11));
        assertEquals(List.of(34, 33), access.checkedYs);
        assertEquals(List.of(34, 33), access.writtenYs);

        for (BlockState rejected : List.of(
                Blocks.AIR.defaultBlockState(),
                Blocks.CAVE_AIR.defaultBlockState(),
                Blocks.VOID_AIR.defaultBlockState(),
                Blocks.BASALT.defaultBlockState(),
                Blocks.BLACKSTONE.defaultBlockState(),
                Blocks.DEEPSLATE.defaultBlockState(),
                Blocks.STONE.defaultBlockState())) {
            FakeAccess rejectedAccess = new FakeAccess(rejected, true, true);
            assertFalse(
                Gt6NetherClayFeature.placeSelectedColumn(rejectedAccess, 7, 11)
            );
            assertTrue(rejectedAccess.writtenYs.isEmpty());
        }
    }

    @Test
    void unwritableOrFailedWritesReturnFalse() {
        FakeAccess unwritable = new FakeAccess(
            Blocks.NETHERRACK.defaultBlockState(), false, true
        );
        assertFalse(Gt6NetherClayFeature.placeSelectedColumn(unwritable, 0, 0));
        assertTrue(unwritable.writtenYs.isEmpty());

        FakeAccess failedWrite = new FakeAccess(
            Blocks.NETHERRACK.defaultBlockState(), true, false
        );
        assertFalse(Gt6NetherClayFeature.placeSelectedColumn(failedWrite, 0, 0));
        assertEquals(List.of(34, 33), failedWrite.writtenYs);
    }

    private static final class FakeAccess
            implements Gt6NetherClayFeature.ClayPlacementAccess {
        private final BlockState blockState;
        private final boolean writable;
        private final boolean writeSucceeds;
        private final List<Integer> checkedYs = new ArrayList<>();
        private final List<Integer> writtenYs = new ArrayList<>();

        private FakeAccess(
            BlockState blockState,
            boolean writable,
            boolean writeSucceeds
        ) {
            this.blockState = blockState;
            this.writable = writable;
            this.writeSucceeds = writeSucceeds;
        }

        @Override
        public BlockState blockState(int x, int y, int z) {
            checkedYs.add(y);
            return blockState;
        }

        @Override
        public boolean canWrite(int x, int y, int z) {
            return writable;
        }

        @Override
        public boolean setRedClay(int x, int y, int z) {
            writtenYs.add(y);
            return writeSucceeds;
        }
    }
}
