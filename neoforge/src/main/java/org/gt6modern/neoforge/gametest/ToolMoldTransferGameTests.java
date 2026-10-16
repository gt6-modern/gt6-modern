// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMoldTransferGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void restoredHotCrucibleTransfersWholeBasinBatchExactlyOnce(GameTestHelper helper) {
        var basin = mold(helper, new BlockPos(3, 1, 3), 1755);
        var source = restoredSource(helper, new BlockPos(3, 2, 3), 6486480000L);
        require(source.fillMoldAtSide(basin, Direction.DOWN, Direction.UP), "actual crucible-to-basin endpoint refused complete9U cast");
        require(sourceUnits(helper, source) == 648648000L
            && basin.thermalSnapshot().content().orElseThrow().amount().units() == 5837832000L,
            "source/receiver units did not conserve exact10U -> 1U+9U");
        require(!source.fillMoldAtSide(basin, Direction.DOWN, Direction.UP) && sourceUnits(helper, source) == 648648000L,
            "occupied receiver consumed another source batch");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void actualTopEdgeClickPullsFromThatHorizontalCrucible(GameTestHelper helper) {
        var mold = mold(helper, new BlockPos(3, 1, 3), 1055);
        use(helper, mold, "chisel", .2, .2);
        var source = restoredSource(helper, new BlockPos(4, 1, 3), 648648000L);
        use(helper, mold, null, .9, .5);
        require(mold.thermalSnapshot().content().isPresent() && sourceUnits(helper, source) == 576576000L,
            "actual east-edge top click did not pull one nugget from east source");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 50)
    public void configuredAutoPullWaitsForActualRedstoneAndConsumesOnlyOneCast(GameTestHelper helper) {
        var mold = mold(helper, new BlockPos(3, 1, 3), 1055);
        use(helper, mold, "chisel", .2, .2);
        use(helper, mold, "monkey_wrench", .1, .5);
        use(helper, mold, "monkey_wrench", .5, .5);
        var source = restoredSource(helper, new BlockPos(2, 1, 3), 648648000L);
        ToolMoldBlockEntity.serverTick(helper.getLevel(), mold.getBlockPos(), mold.getBlockState(), mold);
        require(mold.thermalSnapshot().content().isEmpty() && sourceUnits(helper, source) == 648648000L,
            "redstone-gated mold pulled while unpowered");
        helper.setBlock(new BlockPos(3, 0, 3), Blocks.REDSTONE_BLOCK);
        helper.startSequence().thenIdle(22).thenExecute(() -> {
            require(mold.thermalSnapshot().content().isPresent() && sourceUnits(helper, source) == 576576000L,
                "powered configured mold did not pull one cast through actual adjacent source");
        }).thenSucceed();
    }
    private static ToolMoldBlockEntity mold(GameTestHelper helper, BlockPos relative, int id) {
        helper.setBlock(relative, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/" + id)).get().defaultBlockState());
        return (ToolMoldBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relative));
    }
    /** Public save-reload starting state, not an assertion of a HU/alloy-production chain. */
    private static ToolSmelteryBlockEntity restoredSource(GameTestHelper helper, BlockPos relative, long units) {
        String id = "gt6modern:machine/tool_machine/1022";
        helper.setBlock(relative, Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id)).get().defaultBlockState());
        var source = (ToolSmelteryBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relative));
        var saved = new CompoundTag();
        var data = new CompoundTag();
        data.putInt("version", 1);
        data.putString("machine_id", id);
        var thermal = new CompoundTag();
        thermal.putInt("version", 1);
        thermal.putLong("temperature", 1500);
        thermal.putLong("previous_temperature", 1500);
        thermal.putLong("heat", 0);
        thermal.putInt("cooldown", 0);
        thermal.putBoolean("new_content", false);
        thermal.putBoolean("destroyed", false);
        var material = new CompoundTag();
        material.putString("material", "gt6modern:bronze");
        material.putLong("amount", units);
        var contents = new ListTag();
        contents.add(material);
        thermal.put("contents", contents);
        data.put("thermal", thermal);
        saved.put("gt6modern_smeltery", data);
        source.loadWithComponents(saved, helper.getLevel().registryAccess());
        require(sourceUnits(helper, source) == units, "valid public hot-save replay prerequisite failed");
        return source;
    }
    private static long sourceUnits(GameTestHelper helper, ToolSmelteryBlockEntity source) {
        var thermal = source.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_smeltery").getCompound("thermal");
        return thermal.getList("contents", Tag.TAG_COMPOUND).stream().mapToLong(value -> ((CompoundTag) value).getLong("amount")).sum();
    }
    private static void use(GameTestHelper helper, ToolMoldBlockEntity mold, String tool, double x, double z) {
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        var held = tool == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + tool)));
        if (tool != null) ToolItemStateAdapter.write(held, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100000, 0, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atLowerCornerOf(mold.getBlockPos()).add(x, .1875, z), Direction.UP, mold.getBlockPos(), false));
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
