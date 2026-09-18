// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.neoforge.machine.ToolFaucetBlockEntity;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolFaucetAcidGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void nonAcidProofFaucetRejectsAcidBeforeAcidProofBasinWhileProofFaucetPasses(GameTestHelper helper) {
        var relative = new BlockPos(3, 2, 3);
        helper.setBlock(relative.below(), block(1774));
        helper.setBlock(relative, block(1700));
        var pos = helper.absolutePos(relative);
        var basin = (ToolMoldBlockEntity) helper.getLevel().getBlockEntity(pos.below());
        var acid = MaterialCatalog.loadDefault().resolveLegacySymbol("MT.AlF3").orElseThrow().id();
        var material = new MoltenMaterialState(acid, MaterialAmount.ofWholeFraction(9, 1));
        require(basin.fillMold(material, 1560, Direction.UP, true) > 0,
            "acid-proof basin source-cast prerequisite failed");
        var stone = (ToolFaucetBlockEntity) helper.getLevel().getBlockEntity(pos);
        require(stone.fillMold(material, 1560, Direction.NORTH, false) == 0
            && basin.thermalSnapshot().content().isEmpty(), "non-acid-proof actual faucet forwarded acid into proof basin");
        helper.setBlock(relative, block(1724));
        var proof = (ToolFaucetBlockEntity) helper.getLevel().getBlockEntity(pos);
        require(proof.fillMold(material, 1560, Direction.SOUTH, false) == 0,
            "acid-proof faucet accepted a side other than its facing");
        require(proof.fillMold(material, 1560, Direction.NORTH, false) == material.amount().units()
            && basin.thermalSnapshot().content().orElseThrow().materialId().equals(acid),
            "source acid-proof faucet did not conserve acid into actual proof basin");
        helper.succeed();
    }
    private static net.minecraft.world.level.block.Block block(int id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/" + id));
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
