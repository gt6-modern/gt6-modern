// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.junit.jupiter.api.Test;

/** The failure branch of {@link MachineBlockEntities#machine} is the behaviour issue #569 added. */
class MachineBlockEntitiesTest {

    /** Only getBlockEntity is reached by machine(); no level or test runner is needed. */
    private static final class FixedHelper extends GameTestHelper {
        private final BlockEntity found;

        FixedHelper(BlockEntity found) {
            super(null);
            this.found = found;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends BlockEntity> T getBlockEntity(BlockPos pos) {
            return (T) found;
        }
    }

    @Test
    void aDifferentBlockEntityFailsWithThePositionAndTheActualClass() {
        BlockPos pos = new BlockPos(4, 2, 5);
        BlockEntity chest = new ChestBlockEntity(pos, Blocks.CHEST.defaultBlockState());

        GameTestAssertException failure = assertThrows(GameTestAssertException.class,
            () -> MachineBlockEntities.machine(new FixedHelper(chest), pos));

        assertTrue(failure.getMessage().contains(pos.toString()),
            "the failure must name the position: " + failure.getMessage());
        assertTrue(failure.getMessage().contains(chest.getClass().getName()),
            "the failure must name the class that was found: " + failure.getMessage());
    }

    @Test
    void anEmptyPositionFailsWithNothingFound() {
        BlockPos pos = new BlockPos(1, 0, 2);

        GameTestAssertException failure = assertThrows(GameTestAssertException.class,
            () -> MachineBlockEntities.machine(new FixedHelper(null), pos));

        assertTrue(failure.getMessage().contains(pos.toString()),
            "the failure must name the position: " + failure.getMessage());
        assertTrue(failure.getMessage().contains("nothing"),
            "the failure must say the position is empty: " + failure.getMessage());
    }
}
