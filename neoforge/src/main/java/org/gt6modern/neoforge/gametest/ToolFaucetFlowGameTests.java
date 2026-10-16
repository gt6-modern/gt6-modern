// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolFaucetFlowGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualFaucetClickPassesAirGapAndCommitsOneBasinBatchOnly(GameTestHelper helper) {
        var anchor = helper.absolutePos(new BlockPos(3, 1, 3));
        checkFlow(helper, new BlockPos(anchor.getX(), 64, anchor.getZ()));
    }
    static void checkFlow(GameTestHelper helper, BlockPos basinPos) {
        var level = helper.getLevel();
        BlockPos faucet = basinPos.above(2);
        BlockPos sourcePos = faucet.north();
        require(level.hasChunkAt(basinPos), "height fixture must use an already loaded chunk");
        level.setBlock(basinPos, block(1755).defaultBlockState(), 3);
        level.setBlock(basinPos.above(), Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(faucet, block(1700).defaultBlockState(), 3);
        level.setBlock(sourcePos, block(1022).defaultBlockState(), 3);
        var basin = (ToolMoldBlockEntity) level.getBlockEntity(basinPos);
        var source = level.getBlockEntity(sourcePos);
        // Valid public hot-save replay isolates faucet routing, not upstream alloy manufacture.
        var data = new CompoundTag();
        data.putInt("version", 1);
        data.putString("machine_id", "gt6modern:machine/tool_machine/1022");
        var thermal = new CompoundTag();
        thermal.putInt("version", 1);
        thermal.putLong("temperature", 1500);
        thermal.putLong("previous_temperature", 1500);
        thermal.putLong("heat", 0);
        thermal.putInt("cooldown", 100);
        thermal.putBoolean("new_content", false);
        thermal.putBoolean("destroyed", false);
        var material = new CompoundTag();
        material.putString("material", "gt6modern:bronze");
        material.putLong("amount", 6_486_480_000L);
        var contents = new ListTag();
        contents.add(material);
        thermal.put("contents", contents);
        data.put("thermal", thermal);
        var saved = new CompoundTag();
        saved.put("gt6modern_smeltery", data);
        source.loadWithComponents(saved, helper.getLevel().registryAccess());
        require(sourceUnits(source, helper) == 6_486_480_000L, "faucet prerequisite failed to restore actual hot source");
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(faucet.getX() + 2, faucet.getY(), faucet.getZ() + .5);
        var hit = new BlockHitResult(Vec3.atCenterOf(faucet), Direction.EAST, faucet, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        require(basin.thermalSnapshot().content().isPresent()
            && basin.thermalSnapshot().content().orElseThrow().amount().units() == 5_837_832_000L
            && sourceUnits(source, helper) == 648_648_000L,
            "actual faucet click did not route through air to one complete9U basin while conserving source1U");
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        require(sourceUnits(source, helper) == 648_648_000L, "repeated faucet click consumed material into an occupied basin");
        helper.succeed();
    }
    private static net.minecraft.world.level.block.Block block(int id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/" + id));
    }
    private static long sourceUnits(net.minecraft.world.level.block.entity.BlockEntity source, GameTestHelper helper) {
        return source.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_smeltery")
            .getCompound("thermal").getList("contents", Tag.TAG_COMPOUND).stream()
            .mapToLong(value -> ((CompoundTag) value).getLong("amount")).sum();
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
