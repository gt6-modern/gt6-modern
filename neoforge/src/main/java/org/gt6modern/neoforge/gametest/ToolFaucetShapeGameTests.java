// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Source Faucet 134-163 keeps a thin attachment shape aligned to its input face. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolFaucetShapeGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void allFourHorizontalFacingsKeepTheirSourceAttachmentSelectionBounds(GameTestHelper helper) {
        var block = BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/1700"));
        requireBounds(helper, block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
            Direction.NORTH), new AABB(5 / 16.0, 1 / 16.0, 0, 11 / 16.0, 6 / 16.0, 4 / 16.0), "north");
        requireBounds(helper, block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
            Direction.SOUTH), new AABB(5 / 16.0, 1 / 16.0, 12 / 16.0, 11 / 16.0, 6 / 16.0, 1), "south");
        requireBounds(helper, block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
            Direction.WEST), new AABB(0, 1 / 16.0, 5 / 16.0, 4 / 16.0, 6 / 16.0, 11 / 16.0), "west");
        requireBounds(helper, block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
            Direction.EAST), new AABB(12 / 16.0, 1 / 16.0, 5 / 16.0, 1, 6 / 16.0, 11 / 16.0), "east");
        helper.succeed();
    }

    private static void requireBounds(GameTestHelper helper, net.minecraft.world.level.block.state.BlockState state,
            AABB expected, String facing) {
        helper.setBlock(RELATIVE, state);
        var pos = helper.absolutePos(RELATIVE);
        var boxes = state.getShape(helper.getLevel(), pos).toAabbs();
        if (boxes.size() != 1 || !boxes.getFirst().equals(expected)) {
            throw new GameTestAssertException("faucet did not preserve source " + facing
                + " attachment selection bounds: " + boxes);
        }
    }
}
