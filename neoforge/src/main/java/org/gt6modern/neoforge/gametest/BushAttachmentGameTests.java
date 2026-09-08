// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BushAttachmentGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    /** Catches the existing independent full-cube substitution for side bushes. */
    @GameTest(template = EMPTY_TEMPLATE)
    public void attachedBushUsesThinParentFaceAndFallsWhenCoreIsRemoved(GameTestHelper helper) {
        BlockPos core = new BlockPos(3, 3, 3);
        BlockPos side = core.east();
        var bush = Gt6Blocks.bushBlock();
        helper.setBlock(core.below(), Blocks.DIRT);
        helper.setBlock(core, bush);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(bush.asItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos absoluteCore = helper.absolutePos(core);
        var result = stack.useOn(new UseOnContext(
            player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absoluteCore), Direction.EAST, absoluteCore, false)
        ));
        if (!result.consumesAction() || !helper.getBlockState(side).is(bush)) {
            throw new GameTestAssertException("bush item did not attach to the core east face");
        }
        var bounds = helper.getBlockState(side).getShape(
            helper.getLevel(), helper.absolutePos(side)
        ).bounds();
        // MultiTileEntityBush selected bounds for facing WEST: x=0..4/16.
        if (bounds.minX != 0.0 || bounds.maxX != 0.25
                || bounds.minY != 0.125 || bounds.maxY != 0.875) {
            throw new GameTestAssertException("side bush remained a full cube instead of parent-face geometry");
        }
        helper.getLevel().destroyBlock(absoluteCore, true, player);
        if (!helper.getBlockState(side).isAir()) {
            throw new GameTestAssertException("unsupported side bush survived removal of its core");
        }
        helper.succeed();
    }
}
