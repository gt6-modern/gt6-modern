// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * #483 review: the safe must draw its block model and must never pair with an adjacent safe
 * (a combined chest menu would expose the locked half's inventory without its key).
 */
class DungeonSafeBlockTest {
    @Test
    void renderShapeIsTheBlockModel() {
        assertEquals(RenderShape.MODEL,
            Gt6Blocks.DUNGEON_SAFE.get().defaultBlockState().getRenderShape(),
            "ChestBlock's default ENTITYBLOCK_ANIMATED expects a renderer the safe does not have");
    }

    @Test
    void everyStaleChestTypeIsForcedBackToSingle() {
        var block = Gt6Blocks.DUNGEON_SAFE.get();
        for (ChestType type : ChestType.values()) {
            BlockState state = block.defaultBlockState().setValue(ChestBlock.TYPE, type);
            assertEquals(ChestType.SINGLE,
                DungeonSafeBlock.singleType(state).getValue(ChestBlock.TYPE),
                "a safe in state " + type + " must open as its own single safe");
        }
    }

    @Test
    void placementIsOverriddenSoAdjacentSafesCannotPair() throws Exception {
        var placement = DungeonSafeBlock.class.getDeclaredMethod(
            "getStateForPlacement", BlockPlaceContext.class);
        assertEquals(DungeonSafeBlock.class, placement.getDeclaringClass(),
            "ChestBlock.getStateForPlacement would build LEFT/RIGHT halves from a neighbour");
        assertEquals(BlockState.class, placement.getReturnType());
        // The real placement path (two safes side by side) is exercised by the GameTest
        // DungeonGameTests#adjacentSafesNeverPairOnPlacement.
    }

    @Test
    void neighbourChangesAreOverriddenToKeepTheSafeSingle() throws Exception {
        var update = DungeonSafeBlock.class.getDeclaredMethod("updateShape", BlockState.class,
            net.minecraft.core.Direction.class, BlockState.class,
            net.minecraft.world.level.LevelAccessor.class, net.minecraft.core.BlockPos.class,
            net.minecraft.core.BlockPos.class);
        assertEquals(DungeonSafeBlock.class, update.getDeclaringClass(),
            "ChestBlock.updateShape would pair a SINGLE safe next to a stale LEFT/RIGHT half");
        assertEquals(BlockState.class, update.getReturnType());
    }

    @Test
    void openFlowExistsOnTheBlock() throws Exception {
        assertNotNull(DungeonSafeBlock.class.getDeclaredMethod("useWithoutItem", BlockState.class,
            net.minecraft.world.level.Level.class, net.minecraft.core.BlockPos.class,
            net.minecraft.world.entity.player.Player.class, net.minecraft.world.phys.BlockHitResult.class),
            "the safe's open flow must stay on DungeonSafeBlock so it can force the SINGLE type");
    }
}
