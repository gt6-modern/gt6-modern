// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** #849: the dungeon chest draws its block model and never pairs into a double chest. */
class DungeonChestBlockTest {
    @Test
    void renderShapeIsTheBlockModel() {
        assertEquals(RenderShape.MODEL,
            Gt6Blocks.DUNGEON_CHEST.get().defaultBlockState().getRenderShape());
    }

    @Test
    void everyChestTypeCollapsesToSingle() {
        var block = Gt6Blocks.DUNGEON_CHEST.get();
        for (ChestType type : ChestType.values()) {
            BlockState state = block.defaultBlockState().setValue(ChestBlock.TYPE, type);
            assertEquals(ChestType.SINGLE,
                DungeonChestBlock.singleType(state).getValue(ChestBlock.TYPE),
                "a dungeon chest in state " + type + " must stay single");
        }
    }

    @Test
    void placementAndNeighbourChangeAreOverridden() throws Exception {
        assertEquals(DungeonChestBlock.class, DungeonChestBlock.class.getDeclaredMethod(
            "getStateForPlacement", BlockPlaceContext.class).getDeclaringClass());
        assertEquals(DungeonChestBlock.class, DungeonChestBlock.class.getDeclaredMethod(
            "updateShape", BlockState.class, net.minecraft.core.Direction.class,
            BlockState.class, net.minecraft.world.level.LevelAccessor.class,
            net.minecraft.core.BlockPos.class, net.minecraft.core.BlockPos.class)
            .getDeclaringClass());
        assertEquals(DungeonChestBlock.class, DungeonChestBlock.class.getDeclaredMethod(
            "useWithoutItem", BlockState.class, net.minecraft.world.level.Level.class,
            net.minecraft.core.BlockPos.class, net.minecraft.world.entity.player.Player.class,
            net.minecraft.world.phys.BlockHitResult.class).getDeclaringClass());
    }
}
