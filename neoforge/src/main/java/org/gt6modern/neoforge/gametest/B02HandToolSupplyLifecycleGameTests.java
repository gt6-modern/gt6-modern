// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import static org.gt6modern.neoforge.gametest.B02HandFormingSurvivalGameTests.*;
import static org.gt6modern.neoforge.gametest.B02HandToolSupplyGameTests.*;

/** Manual prepare/verify in distinct JVMs sharing one disposable world; no synthetic time advance. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02HandToolSupplyLifecycleGameTests {
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final BlockPos BASE = new BlockPos(602032, 300, 602032);
    private static final BlockPos MARKER = BASE.offset(8, 0, 0);

    @GameTest(template = B02HandToolSupplyGameTests.TEMPLATE, timeoutTicks = 10000, manualOnly = true)
    public void prepareAcquiredToolsAndRealFurnaceChunkEviction(GameTestHelper helper) {
        manufacture(helper, BASE, chain -> {
            var level = helper.getLevel();
            check(level.getBlockState(MARKER).isAir(), "old checkpoint present; use a fresh disposable world");
            // Checkpoint chest/paper are harness fixtures, not claimed as acquired production outputs.
            level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
            Container chest = chest(level);
            int destination = 1;
            for (int slot = 0; slot < chain.player.getInventory().getContainerSize(); slot++) {
                var stack = chain.player.getInventory().removeItemNoUpdate(slot);
                if (stack.isEmpty()) continue;
                check(destination < 26, "checkpoint cannot fit the actual remaining inventory");
                chest.setItem(destination++, stack);
            }
            chest.setItem(26, chain.table.inventory().extractItem(0, 64, false)); // actual worn Stone hammer
            var marker = new CompoundTag();
            marker.putString("phase", "prepared"); marker.putString("process", PROCESS);
            marker.putString("run", UUID.randomUUID().toString());
            marker.putInt("stone_smelts", 98); marker.putInt("iron_smelts", 25);
            marker.putInt("anvils_spent", 14); marker.putInt("stone_scraps", chain.stoneDebris);
            marker.putInt("iron_scraps", chain.ironDebris); marker.putInt("extra_raw_iron", 32);
            write(level, marker);
            var oldFurnace = furnace(level, BASE, 0);
            check(oldFurnace.getItem(0).isEmpty() && oldFurnace.getItem(1).isEmpty() && oldFurnace.getItem(2).isEmpty(), "first paid furnace is not empty");
            // Separate declared raw persistence batch, not a supplied manufactured tool or output.
            oldFurnace.setItem(0, new ItemStack(Items.RAW_IRON, 32));
            oldFurnace.setItem(1, new ItemStack(Items.COAL, 4)); oldFurnace.setChanged();
            chain.player.setPos(chain.table.getBlockPos().getCenter());
            var chunk = new ChunkPos(BASE);
            long[] released = {0};
            helper.startSequence().thenWaitUntil(() -> {
                check(oldFurnace.getItem(2).is(Items.IRON_INGOT) && oldFurnace.getItem(2).getCount() >= 1
                    && oldFurnace.getItem(0).getCount() > 0, "waiting real world tick partial smelting");
            }).thenExecute(() -> {
                level.getChunkSource().save(true);
                released[0] = level.getGameTime();
                force(level, BASE, false);
            }).thenWaitUntil(() -> {
                check(level.getGameTime() - released[0] < 5500, "chunk failed to evict before entire persistence batch could finish");
                check(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && oldFurnace.isRemoved(), "waiting actual remote furnace chunk eviction");
            }).thenExecute(() -> {
                // Never reacquire the chunk here: the next access belongs to the independent verify JVM.
                level.getChunkSource().save(true);
                com.mojang.logging.LogUtils.getLogger().info("B02_HAND_TOOL_RESTART_PREPARED process={} run={} chunk={},{}", PROCESS, marker.getString("run"), chunk.x, chunk.z);
            }).thenSucceed();
        });
    }

    @GameTest(template = B02HandToolSupplyGameTests.TEMPLATE, timeoutTicks = 7000, manualOnly = true)
    public void independentRestartFinishesRealFurnaceAndUsesAcquiredToolsOnce(GameTestHelper helper) {
        var level = helper.getLevel();
        force(level, BASE, true);
        var marker = read(level);
        check(marker.getString("phase").equals("prepared") && !marker.getString("process").equals(PROCESS), "requires prepared world in a different JVM");
        check(marker.getInt("stone_smelts") == 98 && marker.getInt("iron_smelts") == 25
            && marker.getInt("anvils_spent") == 14 && marker.getInt("extra_raw_iron") == 32, "missing actual acquisition checkpoint");
        var restored = furnace(level, BASE, 0);
        check(restored.getItem(0).is(Items.RAW_IRON) && restored.getItem(0).getCount() > 0
            && restored.getItem(2).is(Items.IRON_INGOT) && restored.getItem(2).getCount() > 0
            && restored.getItem(0).getCount() + restored.getItem(2).getCount() == 32, "saved partial furnace batch lost or advanced while stopped");
        Chain chain = new Chain(helper); // new empty test player; restore actual physical stacks afterwards
        Container checkpoint = chest(level);
        for (int slot = 1; slot < checkpoint.getContainerSize(); slot++) chain.give(checkpoint.removeItemNoUpdate(slot));
        checkpoint.setChanged();
        chain.assertTool("screwdriver", "iron", "wood", 25600, 400);
        chain.assertTool("wirecutter", "iron", "iron", 25600, 0);
        helper.startSequence().thenWaitUntil(() -> {
            check(restored.getItem(0).isEmpty() && restored.getItem(1).isEmpty()
                && restored.getItem(2).is(Items.IRON_INGOT) && restored.getItem(2).getCount() == 32,
                "waiting ordinary restored furnace ticker");
        }).thenExecute(() -> {
            chain.give(restored.removeItemNoUpdate(2)); restored.setChanged();
            check(chain.count(Items.IRON_INGOT) == 32, "extra raw batch did not conserve exactly32");
            emitter(chain);
            check(chain.count(item("gt6modern:standalone_multi_item_technological_11000")) == 1, "restart emitted duplicate laser");
            marker.putString("phase", "verified"); marker.putString("verify_process", PROCESS);
            marker.putInt("extra_iron_outputs", 32); marker.putInt("emitter_outputs", 1);
            write(level, marker);
            // Keep post-continuation outputs and tool wear as physical persisted evidence.
            int slot = 1;
            for (int inventory = 0; inventory < chain.player.getInventory().getContainerSize(); inventory++) {
                var stack = chain.player.getInventory().removeItemNoUpdate(inventory);
                if (!stack.isEmpty()) { check(slot < checkpoint.getContainerSize(), "verified checkpoint overflow"); checkpoint.setItem(slot++, stack); }
            }
            checkpoint.setChanged(); level.getChunkSource().save(true);
            force(level, BASE, false);
            com.mojang.logging.LogUtils.getLogger().info("B02_HAND_TOOL_RESTART_VERIFIED process={} run={} outputs=1", PROCESS, marker.getString("run"));
        }).thenIdle(20).thenSucceed();
    }

    private static Container chest(ServerLevel level) {
        check(level.getBlockEntity(MARKER) instanceof Container, "missing checkpoint chest");
        return (Container) level.getBlockEntity(MARKER);
    }
    private static void write(ServerLevel level, CompoundTag tag) {
        var paper = new ItemStack(Items.PAPER); paper.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        chest(level).setItem(0, paper); chest(level).setChanged();
    }
    private static CompoundTag read(ServerLevel level) {
        var paper = chest(level).getItem(0);
        check(paper.has(DataComponents.CUSTOM_DATA), "checkpoint marker absent");
        return paper.get(DataComponents.CUSTOM_DATA).copyTag();
    }
}
