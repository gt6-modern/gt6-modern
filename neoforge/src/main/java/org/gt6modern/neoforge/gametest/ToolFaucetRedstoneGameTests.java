// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;

/** Source Faucet 63-68 pulls once when a block update arrives with redstone power. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolFaucetRedstoneGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace",
        timeoutTicks = 30)
    public void restoredRedstoneModePullsOnceWhenNeighbourPowerUpdates(GameTestHelper helper) {
        var basinRelative = new BlockPos(3, 1, 3);
        var faucetRelative = new BlockPos(3, 3, 3);
        var sourceRelative = new BlockPos(3, 3, 2);
        helper.setBlock(basinRelative, block(1755));
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.AIR);
        helper.setBlock(faucetRelative, block(1722));
        helper.setBlock(sourceRelative, block(1022));
        var level = helper.getLevel();
        var source = level.getBlockEntity(helper.absolutePos(sourceRelative));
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
        helper.setBlock(new BlockPos(4, 3, 3), Blocks.REDSTONE_BLOCK);
        BlockPos powerPos = helper.absolutePos(new BlockPos(4, 3, 3));
        level.updateNeighborsAt(powerPos, Blocks.REDSTONE_BLOCK);
        level.updateNeighborsAt(powerPos, Blocks.REDSTONE_BLOCK);
        var basin = (ToolMoldBlockEntity) level.getBlockEntity(helper.absolutePos(basinRelative));
        require(basin.thermalSnapshot().content().isEmpty(),
            "redstone-mode faucet poured immediately during same-tick neighbour notification");
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            require(basin.thermalSnapshot().content().isPresent()
                    && GameTestAssertions.present(basin.thermalSnapshot().content(), "ToolFaucetRedstoneGameTests.java:61: basin.thermalSnapshot().content()").amount().units() == 5_837_832_000L,
                "redstone-mode faucet did not coalesce powered neighbour updates into one next-tick pull");
        }).thenSucceed();
    }

    private static net.minecraft.world.level.block.Block block(int id) {
        return BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/" + id));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
