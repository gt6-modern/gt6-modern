// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;
import org.gt6modern.neoforge.machine.HotFluidGeneratorBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Items;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.*;
import static org.gt6modern.neoforge.gametest.B03HotFluidGeneratorGameTests.*;

/** Disk lifecycle tests run away from entity-ticking chunks; marker distinguishes actual JVMs. */
@GameTestHolder("gt6modern") @PrefixGameTestTemplate(false)
public final class B03HotFluidGeneratorLifecycleGameTests {
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final BlockPos RESTART = new BlockPos(45824, 200, 45824), MARKER = RESTART.south(3);

    private static HotFluidGeneratorBlockEntity prepare(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel(); var host = placePaid(helper, pos, 9103);
        var player = helper.makeMockPlayer(GameType.SURVIVAL); player.setPos(pos.getCenter().add(0, 0, 2));
        var cover = new ItemStack(Gt6Items.REDSTONE_EMITTER_COVER.get());
        require(use(level, pos, Direction.NORTH, player, cover).consumesAction() && cover.isEmpty(), "lifecycle cover payment");
        require(input(level, pos, Direction.DOWN).fill(lava(100), FluidAction.EXECUTE) == 100, "lifecycle actual lava input");
        tick(host);
        require(host.state().energy() == 80 && host.state().input().amountMb() == 99 && host.state().output().amountMb() == 1,
            "lifecycle must begin with one real converted lava batch");
        require(!level.isPositionEntityTicking(pos), "fixture cannot advance naturally before disk assertion");
        return host;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 650, batch = "b03_hot_fluid_lifecycle")
    public void physicalChunkUnloadRestoresPaidHotFuelHeatOutputAndCover(GameTestHelper helper) {
        var level = helper.getLevel(); var cache = level.getChunkSource(); var pos = new BlockPos(45792, 200, 45792);
        var chunk = new ChunkPos(pos); cache.getChunk(chunk.x, chunk.z, ChunkStatus.FULL, true);
        require(level.isEmptyBlock(pos), "fresh lifecycle fixture required");
        var old = prepare(helper, pos); var before = old.state(); var covers = old.attachments().savePersistent();
        var stale = input(level, pos, Direction.DOWN); cache.save(true);
        helper.startSequence().thenWaitUntil(() -> require(cache.getChunkNow(chunk.x, chunk.z) == null && old.isRemoved(), "waiting physical chunk unload"))
            .thenExecute(() -> {
                require(stale.fill(lava(1), FluidAction.EXECUTE) == 0 && cache.getChunkNow(chunk.x, chunk.z) == null, "stale capability reloaded or mutated chunk");
                cache.getChunk(chunk.x, chunk.z, ChunkStatus.FULL, true);
                var fresh = (HotFluidGeneratorBlockEntity) level.getBlockEntity(pos);
                require(fresh != null && fresh != old && before.equals(fresh.state()), "disk state changed across actual chunk unload");
                require(covers.equals(fresh.attachments().savePersistent()), "paid cover missing after disk reload");
                tick(fresh);
                require(fresh.state().energy() == 64 && fresh.state().input().equals(before.input()) && fresh.state().output().equals(before.output()), "resume replayed paid fuel or HU");
                require(stale.fill(lava(1), FluidAction.EXECUTE) == 0, "old owner capability revived after reload");
                clear(level, pos);
            }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, manualOnly = true, timeoutTicks = 50)
    public void prepareHotFluidGeneratorProcessRestart(GameTestHelper helper) {
        var level = helper.getLevel(); load(level);
        require(level.isEmptyBlock(RESTART) && level.isEmptyBlock(MARKER), "fresh process fixture required");
        var host = prepare(helper, RESTART); level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        var marker = new CompoundTag(); marker.putString("process", PROCESS);
        marker.put("saved", host.saveWithFullMetadata(level.registryAccess()));
        var paper = new ItemStack(Items.PAPER); paper.set(DataComponents.CUSTOM_DATA, CustomData.of(marker));
        ((Container) level.getBlockEntity(MARKER)).setItem(0, paper); level.getBlockEntity(MARKER).setChanged();
        level.getChunkSource().save(true);
        com.mojang.logging.LogUtils.getLogger().info("B03_HOT_RESTART_PREPARED process={}", PROCESS);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, manualOnly = true, timeoutTicks = 50)
    public void verifyHotFluidGeneratorDistinctProcessRestart(GameTestHelper helper) {
        var level = helper.getLevel(); load(level);
        require(level.getBlockEntity(MARKER) instanceof Container, "process marker absent");
        var paper = ((Container) level.getBlockEntity(MARKER)).getItem(0);
        require(paper.has(DataComponents.CUSTOM_DATA), "process evidence absent");
        var marker = paper.get(DataComponents.CUSTOM_DATA).copyTag();
        require(!PROCESS.equals(marker.getString("process")), "distinct JVM required");
        var host = (HotFluidGeneratorBlockEntity) level.getBlockEntity(RESTART);
        require(host != null && marker.getCompound("saved").equals(host.saveWithFullMetadata(level.registryAccess())), "cold process changed paid state or covers");
        var before = host.state(); tick(host);
        require(host.state().energy() == 64 && host.state().input().equals(before.input()) && host.state().output().equals(before.output()), "process resume repeated burn or lost bounded HU");
        clear(level, RESTART); level.setBlockAndUpdate(MARKER, Blocks.AIR.defaultBlockState()); level.getChunkSource().save(true);
        com.mojang.logging.LogUtils.getLogger().info("B03_HOT_RESTART_VERIFIED prepare={} verify={}", marker.getString("process"), PROCESS);
        helper.succeed();
    }
    private static void load(ServerLevel level) {
        level.getChunkSource().getChunk(RESTART.getX() >> 4, RESTART.getZ() >> 4, ChunkStatus.FULL, true);
    }
    private static void clear(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()); level.setBlockAndUpdate(pos.east(), Blocks.AIR.defaultBlockState());
    }
}
