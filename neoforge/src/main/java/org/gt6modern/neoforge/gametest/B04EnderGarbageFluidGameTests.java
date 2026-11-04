// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.fluid.TransactionalFluidTransfer;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import org.gt6modern.neoforge.machine.FluidFunnelBlock;
import org.gt6modern.neoforge.machine.FluidFunnelHost;
import org.gt6modern.neoforge.machine.FluidNozzleBlock;
import org.gt6modern.neoforge.machine.FluidNozzleHost;
import org.gt6modern.neoforge.machine.FluidTapBlock;
import org.gt6modern.neoforge.machine.FluidTapHost;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

/** Real registered hosts and consumers; only fixture-owned identities are removed from shared pools. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04EnderGarbageFluidGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos BIN = new BlockPos(1, 2, 1);
    private static final BlockPos DUMP = new BlockPos(4, 3, 4);
    private static final String BIN_ID = "machine/storage_item/32709", DUMP_ID = "machine/storage_item/32710";
    private static final String DRUM_ID = "machine/fluid_tank/32067";

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_ender_fluid_natural")
    public void naturalDumpMovesBeyondOneBucketWithExactComponentsAndIndependentItemPath(GameTestHelper helper) {
        helper.setBlock(BIN, block(BIN_ID));
        helper.setBlock(DUMP, block(DUMP_ID));
        helper.setBlock(DUMP.below(), block(DRUM_ID));
        FluidStack fluid = uniqueWater(2500);
        IFluidHandler target = handler(helper, DUMP.below(), Direction.UP);
        require(target.fill(fluid.copyWithAmount(1), EXECUTE) == 1, "drum filter prefill failed");
        IFluidHandler bin = handler(helper, BIN, Direction.NORTH);
        EnderGarbageFluidPool pool = EnderGarbageFluidPool.get(helper.getLevel());
        int rows = pool.getTanks();
        for (Direction side : Direction.values()) {
            require(handler(helper, BIN, side).fill(fluid, SIMULATE) == 2500, "Bin side simulation rejected " + side);
        }
        require(pool.getTanks() == rows, "simulation created a fluid row");
        require(bin.drain(2500, EXECUTE).isEmpty(), "Bin exposed extraction");
        require(bin.fill(fluid, EXECUTE) == 2500, "Bin rejected fluid input");
        helper.runAfterDelay(3, () -> {
            require(target.getFluidInTank(0).getAmount() == 2501, "natural Dump did not move >1000 mB independently of items");
            require(FluidStack.isSameFluidSameComponents(fluid, target.getFluidInTank(0)), "Dump changed components");
            require(pool.drain(fluid, SIMULATE).isEmpty(), "Dump did not debit exact acceptance");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_ender_fluid_pipe")
    public void realDrumAndPipeFeedBinThenRecoverThroughOtherDimension(GameTestHelper helper) {
        BlockPos pipe = new BlockPos(2, 2, 3), drum = pipe.above(), binPos = pipe.east();
        helper.setBlock(drum, block(DRUM_ID));
        helper.setBlock(binPos, block(BIN_ID));
        helper.setBlock(pipe, block("transport/fluid_pipe/26162"));
        FluidStack fixture = uniqueWater(125);
        IFluidHandler source = handler(helper, drum, Direction.DOWN);
        require(source.fill(fixture, EXECUTE) == 125, "source drum rejected fixture");
        require(TransactionalFluidTransfer.move(source, handler(helper, pipe, Direction.UP), 125) == 125,
            "actual drum to pipe transfer failed");
        require(source.getFluidInTank(0).isEmpty(), "drum was not debited");
        helper.setBlock(drum, Blocks.AIR);
        EnderGarbageFluidPool pool = EnderGarbageFluidPool.get(helper.getLevel());
        helper.startSequence().thenWaitUntil(() -> {
            require(pool.drain(fixture, SIMULATE).getAmount() == 125, "waiting for natural pipe to Bin transfer");
        }).thenExecute(() -> {
            ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
            require(nether != null && EnderGarbageFluidPool.get(nether) == pool, "different dimensions did not share save pool");
            require(EnderGarbageFluidPool.get(nether).drain(fixture, EXECUTE).getAmount() == 125,
                "other-dimension exact fluid recovery failed");
            require(handler(helper, pipe, Direction.UP).drain(fixture, SIMULATE).isEmpty(), "pipe retained duplicate fluid");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_ender_fluid_loop")
    public void binLoopAndRedstoneRejectWithoutDebitThenNaturalPartialAcceptance(GameTestHelper helper) {
        helper.setBlock(DUMP, block(DUMP_ID));
        helper.setBlock(DUMP.below(), block(BIN_ID));
        FluidStack fixture = uniqueWater(5000);
        EnderGarbageFluidPool pool = EnderGarbageFluidPool.get(helper.getLevel());
        pool.fill(fixture, EXECUTE);
        helper.setBlock(DUMP.below().east(), Blocks.REDSTONE_BLOCK);
        require(handler(helper, DUMP.below(), Direction.WEST).fill(fixture, EXECUTE) == 0, "redstone did not immediately reject Bin fluid");
        helper.runAfterDelay(3, () -> {
            require(pool.drain(fixture, SIMULATE).getAmount() == 5000, "Dump loop debited shared pool");
            helper.setBlock(DUMP.below().east(), Blocks.AIR);
            helper.setBlock(DUMP.below(), block("machine/fluid_tank/32738"));
            IFluidHandler pot = handler(helper, DUMP.below(), Direction.UP);
            int capacity = pot.getTankCapacity(0);
            require(capacity > 1 && capacity < 5000, "measuring-pot fixture needs bounded partial capacity");
            require(pot.fill(fixture.copyWithAmount(capacity - 1), EXECUTE) == capacity - 1, "pot filter prefill failed");
            helper.runAfterDelay(3, () -> {
                require(pot.getFluidInTank(0).getAmount() == capacity, "Dump did not fill exact remaining capacity");
                require(pool.drain(fixture, SIMULATE).getAmount() == 4999, "Dump did not debit actual one-mB acceptance");
                pool.drain(fixture, EXECUTE);
                helper.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "b04_ender_fluid_stale_hosts")
    public void cachedFacadesAndSessionsRejectRemovedAndReplacedHosts(GameTestHelper helper) {
        helper.setBlock(BIN, block(BIN_ID));
        helper.setBlock(DUMP, block(DUMP_ID));
        helper.setBlock(DUMP.below(), Blocks.STONE);
        IFluidHandler bin = handler(helper, BIN, Direction.UP), dump = handler(helper, DUMP, Direction.UP);
        FluidStack fixture = uniqueWater(400);
        require(bin.fill(fixture, EXECUTE) == 400, "initial Bin fill failed");
        FluidTapHost oldDump = (FluidTapHost) helper.getBlockEntity(DUMP);
        try (var source = oldDump.openFluidTapSource(Direction.EAST)) {
            require(source != null, "Dump tap session missing");
            helper.setBlock(DUMP, Blocks.AIR);
            helper.setBlock(DUMP, block(DUMP_ID));
            require(source.drain(fixture, EXECUTE).isEmpty(), "old source session drained replacement host");
            require(dump.drain(fixture, EXECUTE).isEmpty(), "cached removed Dump facade remained live");
        }
        FluidFunnelHost oldBin = (FluidFunnelHost) helper.getBlockEntity(BIN);
        try (var target = oldBin.openFluidFunnelTarget(Direction.UP)) {
            require(target != null, "Bin top funnel session missing");
            require(oldBin.openFluidFunnelTarget(Direction.DOWN) == null, "Bin accepted bottom funnel");
            helper.setBlock(BIN, Blocks.AIR);
            helper.setBlock(BIN, block(BIN_ID));
            require(target.fill(fixture, false) == 0, "old funnel session filled replacement host");
            require(bin.fill(fixture, EXECUTE) == 0, "cached removed Bin facade remained live");
        }
        require(handler(helper, DUMP, Direction.UP).drain(fixture, EXECUTE).getAmount() == 400,
            "new Dump did not recover unchanged pool contents");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_ender_fluid_attachments")
    public void realFunnelTapAndNozzleConsumeAndProduceHeldContainers(GameTestHelper helper) {
        exerciseAttachments(helper, false);
    }

    @GameTest(template = TEMPLATE, batch = "b04_ender_fluid_attachments_polluted")
    public void realFunnelTapAndNozzlePreserveForeignPoolEntries(GameTestHelper helper) {
        exerciseAttachments(helper, true);
    }

    private void exerciseAttachments(GameTestHelper helper, boolean prepopulate) {
        helper.setBlock(BIN, block(BIN_ID));
        helper.setBlock(BIN.above(), block("machine/placeable/32723").defaultBlockState()
            .setValue(FluidFunnelBlock.FACING, Direction.DOWN));
        helper.setBlock(DUMP, block(DUMP_ID));
        helper.setBlock(DUMP.below(), Blocks.STONE);
        BlockPos attachment = DUMP.east();
        helper.setBlock(attachment, block("machine/placeable/32728").defaultBlockState()
            .setValue(FluidTapBlock.FACING, Direction.WEST));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        EnderGarbageFluidPool pool = EnderGarbageFluidPool.get(helper.getLevel());
        FluidStack foreignLiquid = uniqueWater(37);
        FluidStack foreignGas = new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:nitrogen")).get(), 43);
        foreignGas.set(DataComponents.CUSTOM_NAME, Component.literal("B04 foreign gas " + UUID.randomUUID()));
        if (prepopulate) {
            require(pool.fill(foreignLiquid, EXECUTE) == 37, "foreign liquid setup failed");
            require(pool.fill(foreignGas, EXECUTE) == 43, "foreign gas setup failed");
            AtomicBoolean cleaned = new AtomicBoolean();
            Runnable cleanup = () -> {
                if (!cleaned.compareAndSet(false, true)) return;
                pool.drain(foreignLiquid, EXECUTE);
                pool.drain(foreignGas, EXECUTE);
            };
            helper.testInfo.addListener(new GameTestListener() {
                @Override public void testStructureLoaded(GameTestInfo info) { }
                @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
                @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
                @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { cleanup.run(); }
            });
        }
        FluidStack plainWater = new FluidStack(Fluids.WATER, 1000);
        long before = amount(pool, plainWater);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(BIN.above(), player);
        require(player.getMainHandItem().is(Items.BUCKET), "actual funnel did not consume water bucket");
        require(amount(pool, plainWater) == before + 1000, "funnel did not fill shared pool once");
        FluidStack selectedLiquid;
        try (var source = ((FluidTapHost) helper.getBlockEntity(DUMP)).openFluidTapSource(Direction.EAST)) {
            require(source != null, "Dump tap session missing");
            selectedLiquid = source.drain(Integer.MAX_VALUE, SIMULATE);
        }
        require(!selectedLiquid.isEmpty(), "Dump tap did not select a pool entry");
        long liquidBefore = amount(pool, selectedLiquid);
        boolean ownLiquid = FluidStack.isSameFluidSameComponents(selectedLiquid, plainWater);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ownLiquid ? Items.BUCKET : Items.STICK));
        helper.useBlock(attachment, player);
        if (ownLiquid) {
            require(player.getMainHandItem().is(Items.WATER_BUCKET), "actual Dump tap did not fill water bucket");
            require(amount(pool, plainWater) == before, "Dump tap did not debit the inserted bucket");
        } else {
            require(player.getMainHandItem().is(Items.STICK), "foreign liquid changed held item");
            require(amount(pool, selectedLiquid) == liquidBefore, "foreign liquid was debited");
            require(pool.drain(plainWater, EXECUTE).getAmount() == 1000, "fixture water cleanup failed");
            require(amount(pool, plainWater) == before, "fixture water cleanup changed prior balance");
        }

        FluidStack nitrogen = new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:nitrogen")).get(), 1000);
        long gasBefore = amount(pool, nitrogen);
        require(handler(helper, BIN, Direction.NORTH).fill(nitrogen, EXECUTE) == 1000, "Bin gas fill failed");
        helper.setBlock(attachment, block("machine/placeable/32747").defaultBlockState()
            .setValue(FluidNozzleBlock.FACING, Direction.WEST));
        FluidStack selectedGas;
        try (var source = ((FluidNozzleHost) helper.getBlockEntity(DUMP)).openFluidNozzleSource(Direction.EAST)) {
            require(source != null, "Dump nozzle session missing");
            selectedGas = source.drain(Integer.MAX_VALUE, SIMULATE);
        }
        require(!selectedGas.isEmpty(), "Dump nozzle did not select a pool entry");
        long selectedGasBefore = amount(pool, selectedGas);
        boolean ownGas = FluidStack.isSameFluidSameComponents(selectedGas, nitrogen);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ownGas ? Items.BUCKET : Items.STICK));
        helper.useBlock(attachment, player);
        if (ownGas) {
            require(BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).equals(
                ResourceLocation.parse("gt6modern:nitrogen_bucket")), "actual Dump nozzle did not produce nitrogen bucket");
            require(amount(pool, nitrogen) == gasBefore, "Dump nozzle did not debit inserted gas bucket");
        } else {
            require(player.getMainHandItem().is(Items.STICK), "foreign gas changed held item");
            require(amount(pool, selectedGas) == selectedGasBefore, "foreign gas was debited");
            require(pool.drain(nitrogen, EXECUTE).getAmount() == 1000, "fixture nitrogen cleanup failed");
            require(amount(pool, nitrogen) == gasBefore, "fixture nitrogen cleanup changed prior balance");
        }

        // Independent real host keeps positive bucket coverage even if another pool row is selected.
        helper.setBlock(DUMP, block(DRUM_ID));
        IFluidHandler drum = handler(helper, DUMP, Direction.UP);
        require(drum.fill(nitrogen, EXECUTE) == 1000, "independent drum rejected nitrogen");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(attachment, player);
        require(BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).equals(
            ResourceLocation.parse("gt6modern:nitrogen_bucket")), "independent nozzle did not fill nitrogen bucket");
        require(drum.drain(nitrogen, SIMULATE).isEmpty(), "independent nozzle did not debit gas");
        helper.setBlock(attachment, block("machine/placeable/32728").defaultBlockState()
            .setValue(FluidTapBlock.FACING, Direction.WEST));
        require(drum.fill(plainWater, EXECUTE) == 1000, "independent drum rejected water");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(attachment, player);
        require(player.getMainHandItem().is(Items.WATER_BUCKET), "independent tap did not fill water bucket");
        require(drum.drain(plainWater, SIMULATE).isEmpty(), "independent tap did not debit water");
        if (prepopulate) {
            require(amount(pool, foreignLiquid) == 37 && amount(pool, foreignGas) == 43,
                "attachment interaction changed preexisting component-bearing pool rows");
            require(pool.drain(foreignLiquid, EXECUTE).getAmount() == 37, "foreign liquid fixture cleanup failed");
            require(pool.drain(foreignGas, EXECUTE).getAmount() == 43, "foreign gas fixture cleanup failed");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600, batch = "b04_ender_fluid_physical_unload")
    public void physicalChunkUnloadRejectsOldFacadesAndRestoresFreshHosts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var cache = level.getChunkSource();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        int cx = (origin.getX() >> 4) + 768, cz = (origin.getZ() >> 4) + 768;
        BlockPos binPos = new BlockPos(cx * 16 + 3, level.getMaxBuildHeight() - 12, cz * 16 + 3);
        BlockPos dumpPos = binPos.east(5);
        cache.getChunk(cx, cz, ChunkStatus.FULL, true);
        for (BlockPos pos : new BlockPos[] {binPos, dumpPos, dumpPos.below()}) {
            require(level.isEmptyBlock(pos), "physical-unload fixture would overwrite " + pos);
        }
        level.setBlock(binPos, block(BIN_ID).defaultBlockState(), 3);
        level.setBlock(dumpPos.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(dumpPos, block(DUMP_ID).defaultBlockState(), 3);
        MachineBlockEntity oldBin = (MachineBlockEntity) level.getBlockEntity(binPos);
        MachineBlockEntity oldDump = (MachineBlockEntity) level.getBlockEntity(dumpPos);
        var oldChunk = cache.getChunkNow(cx, cz);
        IFluidHandler bin = oldBin.fluidHandler(Direction.UP), dump = oldDump.fluidHandler(Direction.UP);
        FluidStack fixture = uniqueWater(400);
        require(bin.fill(fixture, EXECUTE) == 400, "physical-unload fixture fill failed");
        var source = ((FluidTapHost) oldDump).openFluidTapSource(Direction.EAST);
        var funnel = ((FluidFunnelHost) oldBin).openFluidFunnelTarget(Direction.UP);
        require(source != null && funnel != null, "physical-unload fixture sessions missing");
        AtomicBoolean cleaned = new AtomicBoolean();
        Runnable cleanup = () -> {
            if (!cleaned.compareAndSet(false, true)) return;
            source.close();
            funnel.close();
            EnderGarbageFluidPool.get(level).drain(fixture.copyWithAmount(Integer.MAX_VALUE), EXECUTE);
            for (BlockPos pos : new BlockPos[] {binPos, dumpPos, dumpPos.below()}) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { cleanup.run(); }
        });
        cache.save(true);
        helper.startSequence().thenWaitUntil(() -> {
            require(cache.getChunkNow(cx, cz) == null, "waiting for physical garbage-host chunk eviction");
            require(oldBin.isRemoved() && oldDump.isRemoved(), "old garbage hosts were not removed on unload");
        }).thenExecute(() -> {
            require(bin.fill(fixture, EXECUTE) == 0 && dump.drain(fixture, EXECUTE).isEmpty(),
                "old capability mutated an unloaded host");
            require(source.drain(fixture, EXECUTE).isEmpty() && funnel.fill(fixture, false) == 0,
                "old attachment session mutated an unloaded host");
            require(cache.getChunkNow(cx, cz) == null, "stale garbage access loaded its chunk");
            source.close();
            funnel.close();
            cache.getChunk(cx, cz, ChunkStatus.FULL, true);
            var newBin = (MachineBlockEntity) level.getBlockEntity(binPos);
            var newDump = (MachineBlockEntity) level.getBlockEntity(dumpPos);
            require(cache.getChunkNow(cx, cz) != oldChunk && newBin != oldBin && newDump != oldDump,
                "reload reused old chunk or garbage hosts");
            require(bin.fill(fixture, EXECUTE) == 0 && dump.drain(fixture, EXECUTE).isEmpty(),
                "old facade became live after another host loaded");
            require(newBin.fluidHandler(Direction.UP).fill(fixture.copyWithAmount(100), EXECUTE) == 100,
                "fresh Bin did not regain fluid input");
            require(newDump.fluidHandler(Direction.UP).drain(fixture.copyWithAmount(500), EXECUTE).getAmount() == 500,
                "fresh Dump did not recover exact pre-unload plus new input");
        }).thenSucceed();
    }

    private static long amount(EnderGarbageFluidPool pool, FluidStack identity) {
        for (int tank = 0; tank < pool.getTanks(); tank++) {
            if (FluidStack.isSameFluidSameComponents(pool.getFluidInTank(tank), identity)) return pool.getQuantityInTank(tank);
        }
        return 0;
    }
    private static FluidStack uniqueWater(int amount) {
        FluidStack result = new FluidStack(Fluids.WATER, amount);
        result.set(DataComponents.CUSTOM_NAME, Component.literal("B04 fluid " + UUID.randomUUID()));
        return result;
    }
    private static Block block(String path) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:" + path));
        require(block != Blocks.AIR, "missing registered block: " + path);
        return block;
    }
    private static IFluidHandler handler(GameTestHelper helper, BlockPos pos, Direction side) {
        IFluidHandler handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), side);
        require(handler != null, "missing actual fluid capability at " + pos + " side " + side);
        return handler;
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
