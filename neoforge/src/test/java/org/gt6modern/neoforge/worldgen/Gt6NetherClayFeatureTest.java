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
    void selectedColumnVisitsY34ThenY33AndWritesOnlyExactNetherrack() {
        FakeAccess access = new FakeAccess("netherrack", true, true);

        assertTrue(Gt6NetherClayFeature.placeSelectedColumn(access, 7, 11));
        assertEquals(List.of(34, 33), access.checkedYs);
        assertEquals(List.of(34, 33), access.writtenYs);

        for (String rejected : List.of(
                "air", "basalt", "blackstone", "deepslate", "stone")) {
            FakeAccess rejectedAccess = new FakeAccess(rejected, true, true);
            assertFalse(
                Gt6NetherClayFeature.placeSelectedColumn(rejectedAccess, 7, 11),
                rejected
            );
            assertTrue(rejectedAccess.writtenYs.isEmpty(), rejected);
        }
    }

    @Test
    void unwritableOrFailedWritesReturnFalse() {
        FakeAccess unwritable = new FakeAccess("netherrack", false, true);
        assertFalse(Gt6NetherClayFeature.placeSelectedColumn(unwritable, 0, 0));
        assertTrue(unwritable.writtenYs.isEmpty());

        FakeAccess failedWrite = new FakeAccess("netherrack", true, false);
        assertFalse(Gt6NetherClayFeature.placeSelectedColumn(failedWrite, 0, 0));
        assertEquals(List.of(34, 33), failedWrite.writtenYs);
    }

    private static final class FakeAccess
            implements Gt6NetherClayFeature.ClayPlacementAccess {
        private final String block;
        private final boolean writable;
        private final boolean writeSucceeds;
        private final List<Integer> checkedYs = new ArrayList<>();
        private final List<Integer> writtenYs = new ArrayList<>();

        private FakeAccess(String block, boolean writable, boolean writeSucceeds) {
            this.block = block;
            this.writable = writable;
            this.writeSucceeds = writeSucceeds;
        }

        @Override
        public boolean isNetherrack(int x, int y, int z) {
            checkedYs.add(y);
            return "netherrack".equals(block);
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
