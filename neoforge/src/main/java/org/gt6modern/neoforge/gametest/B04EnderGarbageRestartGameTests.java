// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import org.gt6modern.neoforge.machine.EnderGarbageItemPool;
import org.gt6modern.neoforge.machine.FluidFunnelHost;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

/**
 * Manual real-process gates. In a disposable world run prepare, issue save-all flush,
 * stop and require process exit 0, restart that same world, then run verify. The external
 * driver retains both launch logs/IDs; these methods do not substitute a storage reopen.
 */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04EnderGarbageRestartGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String PROCESS_ID = UUID.randomUUID().toString();
    private static final BlockPos BIN = new BlockPos(12288, 100, 12288);
    private static final BlockPos MARKER = BIN.north(3);
    private static final BlockPos ITEM_DUMP = BIN.east(5).above();
    private static final BlockPos FLUID_DUMP = BIN.east(9).above();

    /** Register only for the isolated real-process restart driver, never by default. */
    @SubscribeEvent
    public static void registerRestartTests(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.enderGarbageRestartTests")) {
            event.register(B04EnderGarbageRestartGameTests.class);
        }
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 300)
    public void freshSaveSimulationCreatesNoGarbageData(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        require(EnderGarbageFluidPool.find(level) == null, "fresh-save gate requires a save without fluid garbage data");
        force(level, true);
        require(level.isEmptyBlock(BIN), "fresh-save fixture position is occupied");
        level.setBlock(BIN, block("machine/storage_item/32709").defaultBlockState(), 3);
        IFluidHandler input = handler(level, BIN);
        require(input.fill(fluid("fresh-save", 1000), SIMULATE) == 1000, "fresh-save simulation rejected");
        try (var funnel = ((FluidFunnelHost) level.getBlockEntity(BIN)).openFluidFunnelTarget(Direction.UP)) {
            require(funnel != null && funnel.fill(fluid("fresh-save", 1000), true) == 1000,
                "fresh-save funnel simulation rejected");
        }
        require(EnderGarbageFluidPool.find(level) == null, "simulation created SavedData in fresh save");
        level.setBlock(BIN, Blocks.AIR.defaultBlockState(), 3);
        force(level, false);
        com.mojang.logging.LogUtils.getLogger().info("B04_ENDER_FRESH_SAVE_PASS process={} noFluidData=true", PROCESS_ID);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 400)
    public void preparePausedBinAndSharedPoolsForNormalServerRestart(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        force(level, true);
        for (BlockPos pos : new BlockPos[] {BIN, BIN.west(), MARKER, ITEM_DUMP, ITEM_DUMP.below(), FLUID_DUMP, FLUID_DUMP.below()}) {
            require(level.isEmptyBlock(pos), "restart fixture position already occupied: " + pos);
        }
        String run = UUID.randomUUID().toString();
        level.setBlock(MARKER, Blocks.CHEST.defaultBlockState(), 3);
        CompoundTag markerData = new CompoundTag();
        markerData.putString("process", PROCESS_ID);
        markerData.putString("run", run);
        ItemStack marker = new ItemStack(Items.PAPER);
        marker.set(DataComponents.CUSTOM_DATA, CustomData.of(markerData));
        ((Container) level.getBlockEntity(MARKER)).setItem(0, marker);
        level.setBlock(BIN, block("machine/storage_item/32709").defaultBlockState(), 3);
        MachineBlockEntity bin = (MachineBlockEntity) level.getBlockEntity(BIN);
        require(bin.itemHandler(Direction.UP).insertItem(0, item(run, "pooled", 7), false).isEmpty(),
            "pre-restart Bin item input failed");
        require(handler(level, BIN).fill(fluid(run, 5000), EXECUTE) == 5000, "pre-restart Bin fluid input failed");
        EnderGarbageItemPool items = EnderGarbageItemPool.get(level);
        EnderGarbageFluidPool fluids = EnderGarbageFluidPool.get(level);
        helper.startSequence().thenWaitUntil(() -> {
            require(itemAmount(items, item(run, "pooled", 1)) == 7, "waiting for Bin's real natural trash tick");
        }).thenExecute(() -> {
            level.setBlock(BIN.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
            for (int slot = 0; slot < 9; slot++) {
                require(bin.itemHandler(Direction.UP).insertItem(slot, item(run, "pending-" + slot, slot + 1), false).isEmpty(),
                    "paused Bin did not receive pending slot " + slot);
            }
        }).thenIdle(110).thenExecute(() -> {
            verifyPaused(bin, run);
            require(itemAmount(items, item(run, "pooled", 1)) == 7, "pending inventory changed existing pool");
            require(fluids.drain(fluid(run, 5001), SIMULATE).getAmount() == 5000, "fluid changed before save");
            force(level, false);
            com.mojang.logging.LogUtils.getLogger().info(
                "B04_ENDER_RESTART_PREPARED process={} run={} pendingSlots=9 pendingItems=45 pooledItems=7 pooledFluid=5000; save-all flush then stop required",
                PROCESS_ID, run);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 500)
    public void verifyRestartThenNaturallyRecoverExactlyOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        force(level, true);
        require(level.getBlockEntity(MARKER) instanceof Container, "persisted restart marker is missing");
        ItemStack marker = ((Container) level.getBlockEntity(MARKER)).getItem(0);
        CustomData data = marker.get(DataComponents.CUSTOM_DATA);
        require(data != null, "persisted restart marker has no run data");
        CompoundTag saved = data.copyTag();
        String previousProcess = saved.getString("process"), run = saved.getString("run");
        require(!run.isEmpty() && !previousProcess.isEmpty(), "invalid restart marker");
        require(!PROCESS_ID.equals(previousProcess), "verification refuses prepare/verify in the same JVM");
        require(level.getBlockEntity(BIN) instanceof MachineBlockEntity, "Bin block entity was not restored");
        MachineBlockEntity bin = (MachineBlockEntity) level.getBlockEntity(BIN);
        verifyPaused(bin, run);
        require(level.getBlockState(BIN.west()).is(Blocks.REDSTONE_BLOCK), "redstone pause did not persist");
        EnderGarbageItemPool items = EnderGarbageItemPool.get(level);
        EnderGarbageFluidPool fluids = EnderGarbageFluidPool.find(level);
        require(fluids != null && fluids.drain(fluid(run, 5001), SIMULATE).getAmount() == 5000, "fluid pool did not restore exact long/components");
        require(itemAmount(items, item(run, "pooled", 1)) == 7, "item pool did not restore exact quantity/components");
        for (int slot = 0; slot < 9; slot++) require(itemAmount(items, item(run, "pending-" + slot, 1)) == 0,
            "paused slot was already deposited before release");
        ServerLevel nether = level.getServer().getLevel(Level.NETHER);
        require(nether != null && EnderGarbageFluidPool.get(nether) == fluids
            && EnderGarbageItemPool.get(nether) == items, "restart pools were not cross-dimension save-owned");
        helper.startSequence().thenIdle(110).thenExecute(() -> {
            verifyPaused(bin, run);
            level.setBlock(BIN.west(), Blocks.AIR.defaultBlockState(), 3);
        }).thenWaitUntil(() -> {
            for (int slot = 0; slot < 9; slot++) require(itemAmount(items, item(run, "pending-" + slot, 1)) == slot + 1,
                "waiting for released pending slot " + slot);
        }).thenExecute(() -> {
            level.setBlock(ITEM_DUMP.below(), Blocks.CHEST.defaultBlockState(), 3);
            level.setBlock(FLUID_DUMP.below(), block("machine/fluid_tank/32067").defaultBlockState(), 3);
            require(handler(level, FLUID_DUMP.below()).fill(fluid(run, 1), EXECUTE) == 1, "recovery drum component filter seed failed");
            level.setBlock(ITEM_DUMP, block("machine/storage_item/32710").defaultBlockState(), 3);
            level.setBlock(FLUID_DUMP, block("machine/storage_item/32710").defaultBlockState(), 3);
        }).thenWaitUntil(() -> verifyRecovered(level, items, fluids, bin, run)).thenIdle(110).thenExecute(() -> {
            verifyRecovered(level, items, fluids, bin, run);
            force(level, false);
            com.mojang.logging.LogUtils.getLogger().info(
                "B04_ENDER_RESTART_VERIFIED process={} previousProcess={} run={} pendingSlotsRestored=9 recoveredItems=52 recoveredFluid=5000 duplicateAfter110Ticks=false",
                PROCESS_ID, previousProcess, run);
        }).thenSucceed();
    }

    private static void verifyPaused(MachineBlockEntity bin, String run) {
        Container inventory = bin.enderGarbageBin();
        require(inventory != null && inventory.getContainerSize() == 9, "Bin inventory did not restore nine slots");
        for (int slot = 0; slot < 9; slot++) {
            ItemStack actual = inventory.getItem(slot), expected = item(run, "pending-" + slot, slot + 1);
            require(actual.getCount() == slot + 1 && ItemStack.isSameItemSameComponents(actual, expected),
                "paused slot count/components changed: " + slot);
        }
    }
    private static void verifyRecovered(ServerLevel level, EnderGarbageItemPool items, EnderGarbageFluidPool fluids,
                                        MachineBlockEntity bin, String run) {
        Container output = (Container) level.getBlockEntity(ITEM_DUMP.below());
        require(containerAmount(output, item(run, "pooled", 1)) == 7, "waiting for pooled seven items");
        require(itemAmount(items, item(run, "pooled", 1)) == 0, "pooled seven items duplicated");
        for (int slot = 0; slot < 9; slot++) {
            ItemStack identity = item(run, "pending-" + slot, 1);
            require(containerAmount(output, identity) == slot + 1, "waiting for recovered pending slot " + slot);
            require(itemAmount(items, identity) == 0, "pending item duplicated in pool");
            require(bin.enderGarbageBin().getItem(slot).isEmpty(), "pending item duplicated in Bin");
        }
        FluidStack recovered = handler(level, FLUID_DUMP.below()).getFluidInTank(0);
        require(recovered.getAmount() == 5001 && FluidStack.isSameFluidSameComponents(recovered, fluid(run, 1)),
            "waiting for exact 5000 mB recovery plus one-mB filter seed");
        require(fluids.drain(fluid(run, 1), SIMULATE).isEmpty(), "fluid duplicated in pool");
    }
    private static int itemAmount(EnderGarbageItemPool pool, ItemStack identity) {
        int amount = 0;
        for (int slot = 0; slot < pool.getSlots(); slot++) if (ItemStack.isSameItemSameComponents(pool.getStackInSlot(slot), identity)) {
            amount += pool.getQuantityInSlot(slot);
        }
        return amount;
    }
    private static int containerAmount(Container container, ItemStack identity) {
        int amount = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) if (ItemStack.isSameItemSameComponents(container.getItem(slot), identity)) {
            amount += container.getItem(slot).getCount();
        }
        return amount;
    }
    private static ItemStack item(String run, String suffix, int count) {
        ItemStack item = new ItemStack(Items.DIAMOND, count);
        item.set(DataComponents.CUSTOM_NAME, Component.literal("B04 restart " + run + " " + suffix));
        return item;
    }
    private static FluidStack fluid(String run, int amount) {
        FluidStack fluid = new FluidStack(Fluids.WATER, amount);
        fluid.set(DataComponents.CUSTOM_NAME, Component.literal("B04 restart " + run));
        return fluid;
    }
    private static IFluidHandler handler(ServerLevel level, BlockPos pos) {
        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
        require(handler != null, "missing restart fluid capability at " + pos);
        return handler;
    }
    private static Block block(String path) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:" + path));
        require(block != Blocks.AIR, "missing restart block " + path);
        return block;
    }
    private static void force(ServerLevel level, boolean force) {
        // Include the west redstone neighbour and north marker as well as the Bin/output hosts.
        for (int x = 767; x <= 768; x++) {
            for (int z = 767; z <= 768; z++) level.setChunkForced(x, z, force);
        }
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
