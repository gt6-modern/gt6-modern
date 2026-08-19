// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MachineVisualStateTest {
    @Test
    void crusherStateMatrixSeparatesFacingFromServerProcessingPhase() {
        CrusherBlock block = Gt6Blocks.KINETIC_CRUSHER.get();

        assertEquals(Direction.NORTH, block.defaultBlockState().getValue(
            HorizontalDirectionalBlock.FACING
        ));
        assertEquals(
            CrusherVisualState.IDLE,
            block.defaultBlockState().getValue(CrusherBlock.VISUAL_STATE)
        );
        assertEquals(12, block.getStateDefinition().getPossibleStates().size());
        assertEquals(CrusherVisualState.IDLE, CrusherVisualState.from(ProcessingPhase.IDLE));
        assertEquals(
            CrusherVisualState.PROCESSING,
            CrusherVisualState.from(ProcessingPhase.PROCESSING)
        );
        assertEquals(
            CrusherVisualState.OUTPUT_BLOCKED,
            CrusherVisualState.from(ProcessingPhase.OUTPUT_BLOCKED)
        );
    }

    @Test
    void steamEngineStateMatrixKeepsStoppedDominantOverEmission() {
        BronzeSteamEngineBlock block = Gt6Blocks.BRONZE_STEAM_ENGINE.get();

        assertEquals(Direction.NORTH, block.defaultBlockState().getValue(
            HorizontalDirectionalBlock.FACING
        ));
        assertEquals(
            SteamEngineVisualState.READY,
            block.defaultBlockState().getValue(BronzeSteamEngineBlock.VISUAL_STATE)
        );
        assertEquals(12, block.getStateDefinition().getPossibleStates().size());
        assertEquals(SteamEngineVisualState.READY, SteamEngineVisualState.from(false, false));
        assertEquals(SteamEngineVisualState.RUNNING, SteamEngineVisualState.from(false, true));
        assertEquals(SteamEngineVisualState.STOPPED, SteamEngineVisualState.from(true, false));
        assertEquals(SteamEngineVisualState.STOPPED, SteamEngineVisualState.from(true, true));
    }
}
