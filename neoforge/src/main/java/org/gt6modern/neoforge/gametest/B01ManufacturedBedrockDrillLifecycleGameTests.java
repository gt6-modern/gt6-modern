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
import org.gt6modern.core.multiblock.BedrockDrillRunState;
import org.gt6modern.neoforge.machine.BedrockDrillRuntime;
import static org.gt6modern.neoforge.gametest.B02AdvancedManufacturingGameTests.*;
import static org.gt6modern.neoforge.gametest.B01ManufacturedBedrockDrillGameTests.*;

/** Two manual tests, in distinct ordinary server JVMs sharing the same disposable natural world. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B01ManufacturedBedrockDrillLifecycleGameTests {
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final BlockPos MARKER = CONTROLLER.east(3);

    @GameTest(template = TEMPLATE, timeoutTicks = 43000, manualOnly = true)
    public void prepareManufacturedDrillRestartAfterActualChunkEviction(GameTestHelper helper) {
        manufactureAndPlace(helper, oldMachine -> {
            var level = helper.getLevel();
            var chunk = new ChunkPos(CONTROLLER);
            charge(level, 4, true);
            checkHalfRun(level);
            level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
            var marker = new CompoundTag();
            marker.putString("phase", "prepared");
            marker.putString("process", PROCESS);
            marker.putString("run", UUID.randomUUID().toString());
            marker.putString("natural_samples", BedrockDrillRuntime.worldSamples(level, CONTROLLER).toString());
            marker.putInt("manufactured_controllers", 1);
            marker.putInt("manufactured_heads", 9);
            marker.putInt("manufactured_walls", 35);
            write(level, marker);
            level.getChunkSource().save(true);
            force(level, false);
            helper.startSequence().thenWaitUntil(() -> check(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && oldMachine.isRemoved(), "waiting genuine remote chunk eviction"))
                .thenExecute(() -> force(level, true))
                .thenWaitUntil(() -> check(machine(level) != oldMachine && machine(level).observedServerTicks() >= 5 && machine(level).multiblockFormedState().formed(), "waiting distinct reloaded formed controller"))
                .thenExecute(() -> {
                    checkHalfRun(level);
                    check(BedrockDrillRuntime.worldSamples(level, CONTROLLER).toString().equals(marker.getString("natural_samples")), "natural floor changed across physical unload");
                    level.getChunkSource().save(true);
                    force(level, false);
                    com.mojang.logging.LogUtils.getLogger().info("B01_MANUFACTURED_RESTART_PREPARED process={} run={} energy={} lubricant={}", PROCESS, marker.getString("run"), machine(level).bedrockDrill().state().energy(), machine(level).bedrockDrill().state().lubricant());
                }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 500, manualOnly = true)
    public void verifyManufacturedDrillIndependentRestartContinuesExactlyOnce(GameTestHelper helper) {
        var level = helper.getLevel();
        check(level.getSeed() == 602214076000L, "restart must reuse prepared natural world");
        force(level, true);
        helper.startSequence().thenWaitUntil(() -> check(machine(level).observedServerTicks() >= 5 && machine(level).multiblockFormedState().formed(), "waiting cold restored controller"))
            .thenExecute(() -> {
                var marker = read(level);
                check(marker.getString("phase").equals("prepared") && !marker.getString("process").equals(PROCESS), "prepare/verify must execute in independent server processes");
                check(marker.getInt("manufactured_controllers") == 1 && marker.getInt("manufactured_heads") == 9 && marker.getInt("manufactured_walls") == 35, "manufacturing provenance marker missing");
                check(BedrockDrillRuntime.worldSamples(level, CONTROLLER).toString().equals(marker.getString("natural_samples")), "cold restart changed natural deposit");
                checkHalfRun(level);
                charge(level, 4, false);
            }).thenWaitUntil(() -> check(countOutput(level) == 1, "waiting real ticker to continue paid run after cold restart"))
            .thenIdle(20).thenExecute(() -> {
                var state = machine(level).bedrockDrill().state();
                check(state.energy() == 0 && state.lubricant() == 0 && countOutput(level) == 1 && machine(level).bedrockDrill().outputStack().isEmpty(), "cold continuation duplicated output or resources");
                var marker = read(level);
                marker.putString("phase", "verified");
                marker.putString("verify_process", PROCESS);
                write(level, marker);
                level.getChunkSource().save(true);
                force(level, false);
                com.mojang.logging.LogUtils.getLogger().info("B01_MANUFACTURED_RESTART_VERIFIED process={} run={} outputs=1", PROCESS, marker.getString("run"));
            }).thenSucceed();
    }

    private static void checkHalfRun(ServerLevel level) {
        var drill = machine(level).bedrockDrill();
        check(drill != null && drill.state().energy() == BedrockDrillRunState.ENERGY_PER_RUN / 2
            && drill.state().lubricant() == BedrockDrillRunState.LUBRICANT_PER_RUN
            && drill.outputStack().isEmpty() && countOutput(level) == 0, "partial paid run was lost, completed early or replayed");
    }
    private static void write(ServerLevel level, CompoundTag tag) {
        var paper = new ItemStack(Items.PAPER);
        paper.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        ((Container) level.getBlockEntity(MARKER)).setItem(0, paper);
        level.getBlockEntity(MARKER).setChanged();
    }
    private static CompoundTag read(ServerLevel level) {
        check(level.getBlockEntity(MARKER) instanceof Container, "restart marker absent");
        var paper = ((Container) level.getBlockEntity(MARKER)).getItem(0);
        check(paper.has(DataComponents.CUSTOM_DATA), "restart marker payload absent");
        return paper.get(DataComponents.CUSTOM_DATA).copyTag();
    }
}
