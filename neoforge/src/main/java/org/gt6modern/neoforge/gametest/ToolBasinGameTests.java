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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.neoforge.machine.ToolBasinBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolBasinGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void basinRequiresNineWholeUnitsFromTopAndSimulationDoesNotFill(GameTestHelper helper) {
        var basin = place(helper);
        if (basin.getType() != Gt6BlockEntities.TOOL_BASIN.get() || basin.requiredMaterialUnits() != 5837832000L)
            throw new GameTestAssertException("basin did not bind its own block entity type and nine-unit blockSolid recipe");
        var offer = bronze(9);
        if (basin.fillMold(offer, 1360, Direction.NORTH, false) != 0
            || basin.fillMold(bronze(8), 1360, Direction.UP, false) != 0
            || basin.fillMold(offer, 1360, Direction.UP, true) != 5837832000L
            || basin.thermalSnapshot().content().isPresent()
            || basin.fillMold(offer, 1360, Direction.UP, false) != 5837832000L)
            throw new GameTestAssertException("basin top-only full-fill simulation or exact nine-unit commit failed");
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void filledBasinSurvivesReloadAndGivesOneRealCastBlockOnlyOnce(GameTestHelper helper) {
        var basin = place(helper);
        if (basin.fillMold(bronze(9), 1360, Direction.UP, false) != 5837832000L)
            throw new GameTestAssertException("basin did not accept the real bronze nine-unit casting batch");
        var position = basin.getBlockPos();
        var saved = basin.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.getLevel().removeBlockEntity(position);
        var restored = new ToolBasinBlockEntity(position, basin.getBlockState());
        restored.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.getLevel().setBlockEntity(restored);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            var hit = new BlockHitResult(Vec3.atCenterOf(position).add(0, .5, 0), Direction.UP, position, false);
            player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            ItemStack result = player.getMainHandItem();
            if (!BuiltInRegistries.ITEM.getKey(result.getItem()).toString().equals("gt6modern:form_block_solid")
                || result.getCount() != 1 || !"gt6modern:bronze".equals(result.get(Gt6DataComponents.MATERIAL_ID.get())))
                throw new GameTestAssertException("reload/cooling/player pickup did not return one component-bearing bronze cast block");
            player.gameMode.useItemOn(player, helper.getLevel(), result, InteractionHand.MAIN_HAND, hit);
            if (result.getCount() != 1) throw new GameTestAssertException("repeated basin pickup duplicated a cast block");
        }).thenSucceed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void basinCollisionHasWallsAndFloorButOpenCenter(GameTestHelper helper) {
        var basin = place(helper);
        var collision = basin.getBlockState().getCollisionShape(helper.getLevel(), basin.getBlockPos());
        if (Shapes.joinIsNotEmpty(collision, Block.box(3, 3, 3, 13, 13, 13), BooleanOp.AND)
            || !Shapes.joinIsNotEmpty(collision, Block.box(1, 1, 1, 15, 2, 15), BooleanOp.AND))
            throw new GameTestAssertException("basin collision replaced source hollow vessel with full cube or missing floor");
        helper.succeed();
    }
    private static ToolBasinBlockEntity place(GameTestHelper helper) {
        var pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/1755")).get().defaultBlockState());
        return (ToolBasinBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }
    private static MoltenMaterialState bronze(int units) {
        return new MoltenMaterialState(MaterialId.gt6Modern("bronze"), MaterialAmount.ofWholeFraction(units, 1));
    }
}
