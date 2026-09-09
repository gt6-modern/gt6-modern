// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class TreeElectricToolGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void electricTreeDrillRefusesEmptyAndInsufficientBudgetsBeforeWorldMutation(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(3, 2, 3));
        var log = Gt6Blocks.decorBlock(OverworldTrees.Species.MAPLE.logBlock());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (long energy : new long[] {0, 9}) {
            helper.getLevel().setBlock(pos, log.defaultBlockState(), 3);
            var drill = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_drill_lv")));
            var original = new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
                100_000, 0, energy, 10_000, 32, "default");
            ToolItemStateAdapter.write(drill, original); player.setItemInHand(InteractionHand.MAIN_HAND, drill);
            helper.getLevel().getBlockState(pos).useItemOn(drill, helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
            if (!helper.getLevel().getBlockState(pos).is(log) || !ToolItemStateAdapter.read(drill).filter(original::equals).isPresent()) {
                throw new GameTestAssertException("electric drill changed tree/tool without10EU budget: " + energy);
            }
        }
        helper.getLevel().setBlock(pos, log.defaultBlockState(), 3);
        var drill = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_drill_lv")));
        var full = new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"), 100_000, 0, 10, 10_000, 32, "default");
        ToolItemStateAdapter.write(drill, full); player.setItemInHand(InteractionHand.MAIN_HAND, drill);
        helper.getLevel().getBlockState(pos).useItemOn(drill, helper.getLevel(), player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        if (!helper.getLevel().getBlockState(pos).is(log) || !ToolItemStateAdapter.read(drill).filter(full::equals).isPresent()) {
            throw new GameTestAssertException("affordable drill charged rejected face");
        }
        var north = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        helper.getLevel().getBlockState(pos).useItemOn(drill, helper.getLevel(), player, InteractionHand.MAIN_HAND, north);
        var after = ToolItemStateAdapter.read(drill).orElseThrow();
        if (!(helper.getLevel().getBlockEntity(pos) instanceof org.gt6modern.neoforge.block.TreeHoleBlockEntity)
                || after.storedEnergy() != 0 || after.damage() != 0 && after.damage() != 10) {
            throw new GameTestAssertException("10EU drill failed to commit exactly source-scaled budget and hole");
        }
        helper.getLevel().getBlockState(pos).useItemOn(drill, helper.getLevel(), player, InteractionHand.MAIN_HAND, north);
        if (!ToolItemStateAdapter.read(drill).filter(after::equals).isPresent()) throw new GameTestAssertException("repeat click charged a second drilling action");
        helper.succeed();
    }
}
