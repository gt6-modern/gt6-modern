// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class CellPlacementCollisionGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void overlappingRealPlayerMaySneakPlaceCellButNotReplaceSolidBlock(GameTestHelper helper) {
        var anchor = new BlockPos(2, 1, 2);
        var target = anchor.above();
        helper.setBlock(anchor, Blocks.STONE);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        var absolute = helper.absolutePos(target);
        player.setPos(absolute.getX() + 0.5, absolute.getY(), absolute.getZ() + 0.5);
        var stack = new ItemStack(Gt6Items.catalogMachineBlockItems().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32611")).get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.runAfterDelay(1, () -> {
            try {
                var block = ((net.minecraft.world.item.BlockItem) stack.getItem()).getBlock();
                var shape = block.defaultBlockState().getCollisionShape(helper.getLevel(), absolute).move(absolute.getX(), absolute.getY(), absolute.getZ());
                require(player.getBoundingBox().intersects(shape.bounds()), "Player is not physically inside the source Cell box");
                require(!helper.getLevel().isUnobstructed(block.defaultBlockState(), absolute,
                    net.minecraft.world.phys.shapes.CollisionContext.of(player)), "Real player fixture does not obstruct ordinary placement");
                var hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(anchor)).add(0, 0.5, 0), Direction.UP, helper.absolutePos(anchor), false);
                require(stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(), "Cell ignored source player-collision placement exception");
                require(helper.getBlockState(target).is(block) && stack.getCount() == 1, "Overlapping placement did not consume exactly one Cell");
                helper.setBlock(target, Blocks.STONE);
                require(!stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(), "Cell incorrectly replaced a solid occupied position");
                require(helper.getBlockState(target).is(Blocks.STONE) && stack.getCount() == 1, "Blocked position changed block or inventory");
                helper.succeed();
            } finally { player.discard(); }
        });
    }
    private static void require(boolean valid, String message) { if (!valid) throw new GameTestAssertException(message); }
}
