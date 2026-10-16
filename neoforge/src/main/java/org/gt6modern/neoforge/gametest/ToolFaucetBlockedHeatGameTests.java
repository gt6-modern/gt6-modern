// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolFaucetBlockedHeatGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualCruciblePourMeltsBlockedHotFaucetWithoutConsumingMaterial(GameTestHelper helper) throws Exception {
        helper.setBlock(new BlockPos(3, 2, 3), block(1700));
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        helper.setBlock(new BlockPos(3, 2, 2), block(1024));
        var level = helper.getLevel();
        require(org.gt6modern.core.machine.tool.ToolThermalCatalog.all().get(
            org.gt6modern.core.registry.NamespacedId.parse("gt6modern:machine/tool_machine/1700"))
            .maximumTemperatureKelvin() < 2500, "hot pour prerequisite must exceed actual stone faucet threshold");
        var source = level.getBlockEntity(helper.absolutePos(new BlockPos(3, 2, 2)));
        source.loadWithComponents(TagParser.parseTag("""
            {gt6modern_smeltery:{version:1,machine_id:"gt6modern:machine/tool_machine/1024",
              thermal:{version:1,temperature:2500L,previous_temperature:2500L,heat:0L,cooldown:100,
                new_content:false,destroyed:false,contents:[{material:"gt6modern:bronze",amount:648648000L}]}}}
            """), level.registryAccess());
        require(source.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_smeltery")
            .getCompound("thermal").getList("contents", 10).getCompound(0).getLong("amount") == 648648000L,
            "source hot tungsten crucible save prerequisite failed");
        var pos = helper.absolutePos(new BlockPos(3, 2, 3));
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.EAST, pos, false));
        var state = level.getBlockState(pos);
        require(state.is(Blocks.LAVA) && state.getValue(LiquidBlock.LEVEL) == 1,
            "actual source preflight skipped blocked faucet's source overtemperature effect");
        require(source.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_smeltery")
            .getCompound("thermal").getList("contents", 10).getCompound(0).getLong("amount") == 648648000L,
            "blocked hot faucet consumed source material despite accepting zero");
        helper.succeed();
    }
    private static net.minecraft.world.level.block.Block block(int id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/" + id));
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
