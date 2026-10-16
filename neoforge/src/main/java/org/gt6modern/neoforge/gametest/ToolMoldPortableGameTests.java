// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.machine.ToolThermalEnvironment;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMoldPortableGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void clonedCarvedMoldActuallyPlacesWithShapeButWithoutHotMaterial(GameTestHelper helper) {
        var mold = place(helper, 1055);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        var chisel = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_chisel")));
        ToolItemStateAdapter.write(chisel, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100000, 0, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, chisel);
        player.gameMode.useItemOn(player, helper.getLevel(), chisel, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atLowerCornerOf(mold.getBlockPos()).add(.2, .1875, .2), Direction.UP, mold.getBlockPos(), false));
        require(mold.fillMold(bronze(1, 9), 1360, Direction.UP, false) == 72072000L, "carved mold prerequisite failed");
        ItemStack portable = mold.getBlockState().getBlock().getCloneItemStack(helper.getLevel(), mold.getBlockPos(), mold.getBlockState());
        var support = new BlockPos(1, 1, 1);
        helper.setBlock(support, Blocks.STONE);
        helper.setBlock(support.above(), Blocks.AIR);
        helper.setBlock(support.above(2), Blocks.AIR);
        var absolute = helper.absolutePos(support);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(absolute.getX() + 2, absolute.getY() + 1, absolute.getZ() + .5);
        player.setItemInHand(InteractionHand.MAIN_HAND, portable);
        player.gameMode.useItemOn(player, helper.getLevel(), portable, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute).add(0, .5, 0), Direction.UP, absolute, false));
        var placed = helper.getLevel().getBlockEntity(absolute.above());
        require(placed instanceof ToolMoldBlockEntity copy && copy.shapeMask() == 1
            && copy.thermalSnapshot().content().isEmpty() && copy.thermalSnapshot().output().isEmpty()
            && copy.temperatureKelvin() == ToolThermalEnvironment.ambientKelvin(helper.getLevel(), absolute.above()),
            "actual BlockItem placement lost carved shape or duplicated hot material instead of initializing local ambient");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void removingSolidifiedBasinDropsOneCastAndOneVesselWithoutDuplication(GameTestHelper helper) {
        var basin = place(helper, 1755);
        require(basin.fillMold(bronze(9, 1), 1360, Direction.UP, false) == 5837832000L, "basin prerequisite failed");
        ToolMoldBlockEntity.serverTick(helper.getLevel(), basin.getBlockPos(), basin.getBlockState(), basin);
        helper.getLevel().destroyBlock(basin.getBlockPos(), true);
        helper.getLevel().destroyBlock(basin.getBlockPos(), true);
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(basin.getBlockPos()).inflate(1));
        long cast = drops.stream().filter(entity -> "gt6modern:bronze".equals(entity.getItem().get(Gt6DataComponents.MATERIAL_ID.get())))
            .mapToLong(entity -> entity.getItem().getCount()).sum();
        long vessel = drops.stream().filter(entity -> BuiltInRegistries.ITEM.getKey(entity.getItem().getItem()).toString()
            .equals("gt6modern:machine/tool_machine/1755")).mapToLong(entity -> entity.getItem().getCount()).sum();
        require(cast == 1 && vessel == 1 && drops.stream().mapToLong(entity -> entity.getItem().getCount()).sum() == 2,
            "real basin break lost or duplicated completed cast/vessel");
        helper.succeed();
    }
    private static ToolMoldBlockEntity place(GameTestHelper helper, int id) {
        var pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/" + id)).get().defaultBlockState());
        return (ToolMoldBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }
    private static MoltenMaterialState bronze(int numerator, int denominator) {
        return new MoltenMaterialState(MaterialId.gt6Modern("bronze"), MaterialAmount.ofWholeFraction(numerator, denominator));
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
