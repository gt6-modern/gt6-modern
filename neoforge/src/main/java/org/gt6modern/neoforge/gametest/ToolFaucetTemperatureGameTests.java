// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.ToolFaucetBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolFaucetTemperatureGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualFaucetOvertemperatureIsReadOnlyInSimulationButMeltsOnExecution(GameTestHelper helper) {
        var relative = new BlockPos(3, 2, 3);
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/1700"));
        helper.setBlock(relative, block);
        helper.setBlock(relative.below(), Blocks.STONE);
        var pos = helper.absolutePos(relative);
        var faucet = (ToolFaucetBlockEntity) helper.getLevel().getBlockEntity(pos);
        var bronze = new MoltenMaterialState(MaterialId.gt6Modern("bronze"), new MaterialAmount(648_648_000L));
        require(faucet.fillMold(bronze, 10_000, Direction.NORTH, true) == 0
            && helper.getLevel().getBlockState(pos).is(block), "simulation changed the actual hot faucet");
        require(faucet.fillMold(bronze, 10_000, Direction.NORTH, false) == 0,
            "blocked faucet incorrectly accepted material");
        var state = helper.getLevel().getBlockState(pos);
        require(state.is(Blocks.LAVA) && state.getValue(LiquidBlock.LEVEL) == 1,
            "executed overtemperature faucet did not become source flowing lava even with blocked outlet");
        helper.succeed();
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
