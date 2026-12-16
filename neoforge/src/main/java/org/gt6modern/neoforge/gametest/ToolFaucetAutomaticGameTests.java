// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolFaucetAutomaticGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 50)
    public void restoredAutomaticFaucetPullsActualAdjacentCrucibleWithoutAPlayerClick(GameTestHelper helper) {
        helper.setBlock(new BlockPos(3, 1, 3), block(1755));
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.AIR);
        helper.setBlock(new BlockPos(3, 3, 3), block(1722));
        helper.setBlock(new BlockPos(3, 3, 2), block(1022));
        var level = helper.getLevel();
        var basin = (ToolMoldBlockEntity) level.getBlockEntity(helper.absolutePos(new BlockPos(3, 1, 3)));
        var faucet = level.getBlockEntity(helper.absolutePos(new BlockPos(3, 3, 3)));
        var source = level.getBlockEntity(helper.absolutePos(new BlockPos(3, 3, 2)));
        var saved = new CompoundTag();
        var data = new CompoundTag();
        data.putInt("version", 1);
        data.putString("machine_id", "gt6modern:machine/tool_machine/1022");
        var thermal = new CompoundTag();
        thermal.putInt("version", 1);
        thermal.putLong("temperature", 1500);
        thermal.putLong("previous_temperature", 1500);
        thermal.putLong("heat", 0);
        thermal.putInt("cooldown", 100);
        var entry = new CompoundTag();
        entry.putString("material", "gt6modern:bronze");
        entry.putLong("amount", 6_486_480_000L);
        var contents = new ListTag();
        contents.add(entry);
        thermal.put("contents", contents);
        data.put("thermal", thermal);
        saved.put("gt6modern_smeltery", data);
        source.loadWithComponents(saved, level.registryAccess());
        var mode = new CompoundTag();
        mode.putInt("version", 1);
        mode.putBoolean("auto_pull", true);
        var faucetSave = new CompoundTag();
        faucetSave.put("gt6modern_faucet", mode);
        faucet.loadWithComponents(faucetSave, level.registryAccess());
        require(faucet.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_faucet")
            .getBoolean("auto_pull"), "automatic world-tick prerequisite lost valid restored mode");
        helper.startSequence().thenIdle(22).thenExecute(() -> {
            require(basin.thermalSnapshot().content().isPresent()
                && GameTestAssertions.present(basin.thermalSnapshot().content(), "ToolFaucetAutomaticGameTests.java:59: basin.thermalSnapshot().content()").amount().units() == 5_837_832_000L,
                "actual automatic faucet did not move one basin batch during source20tick interval");
            var remaining = source.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_smeltery")
                .getCompound("thermal").getList("contents", 10);
            require(remaining.size() == 1 && remaining.getCompound(0).getLong("amount") == 648_648_000L,
                "automatic source did not preserve exact remaining1U");
        }).thenSucceed();
    }
    private static net.minecraft.world.level.block.Block block(int id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/" + id));
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
