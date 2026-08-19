// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class BronzeSteamEngineBlockTest {
    @Test
    void failedSteamInteractionDistinguishesRearFromWrongFaces() {
        BlockState facingNorth = Gt6Blocks.BRONZE_STEAM_ENGINE.get().defaultBlockState();

        assertEquals(
            "message.gt6modern.steam_engine.cannot_accept_steam",
            BronzeSteamEngineBlock.failedSteamInteractionKey(
                facingNorth,
                hit(Direction.SOUTH)
            )
        );
        assertEquals(
            "message.gt6modern.steam_engine.rear_input_only",
            BronzeSteamEngineBlock.failedSteamInteractionKey(
                facingNorth,
                hit(Direction.NORTH)
            )
        );
        assertEquals(
            "message.gt6modern.steam_engine.rear_input_only",
            BronzeSteamEngineBlock.failedSteamInteractionKey(
                facingNorth,
                hit(Direction.UP)
            )
        );
    }

    private static BlockHitResult hit(Direction direction) {
        return new BlockHitResult(Vec3.ZERO, direction, BlockPos.ZERO, false);
    }
}
