// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.machine.ProcessingPhase;
import org.junit.jupiter.api.Test;

class CrusherBlockEntityTest {
    @Test
    void serverShellOwnsAnIdleCoreMachineAndTicks() {
        CrusherBlockEntity blockEntity = new CrusherBlockEntity(
            BlockEntityType.FURNACE,
            BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState()
        );

        blockEntity.tickServerShell();
        blockEntity.tickServerShell();

        assertEquals(2, blockEntity.observedServerTicks());
        assertEquals(ProcessingPhase.IDLE, blockEntity.processingState().phase());
    }
}
