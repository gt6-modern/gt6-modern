// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import org.gt6modern.neoforge.registration.Gt6Blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04CatalogFluidPipeGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_catalog_fluid";
    private static final int TIMEOUT = 100;

    private B04CatalogFluidPipeGameTests() {
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void bronzeFeedsSecondCatalogChannel(GameTestHelper helper) {
        BlockPos sourceRel = new BlockPos(2, 2, 3);
        BlockPos targetRel = new BlockPos(3, 2, 3);

        helper.setBlock(sourceRel, Gt6Blocks.BRONZE_FLUID_PIPE.get().defaultBlockState());
        helper.setBlock(targetRel, pipe(26125));

        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockPos targetAbs = helper.absolutePos(targetRel);
        BlockState sourceState = helper.getBlockState(sourceRel);

        BronzeFluidPipeBlockEntity bronze = node(helper, sourceRel, BronzeFluidPipeBlockEntity.class);
        CatalogTransportBlockEntity catalog = node(helper, targetRel, CatalogTransportBlockEntity.class);

        IFluidHandler source = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, sourceAbs, Direction.UP);
        IFluidHandler target = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, targetAbs, Direction.UP);
        require(source != null && target != null, "missing fluid handlers");

        require(target.fill(water("alpha", 500), IFluidHandler.FluidAction.EXECUTE) == 500, "alpha fill");
        require(source.fill(water("beta", 900), IFluidHandler.FluidAction.EXECUTE) == 900, "beta fill");

        BronzeFluidPipeBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, bronze);

        assertTransfer(source, 0, water("beta", 450));
        assertTransfer(target, 0, water("alpha", 500));
        assertTransfer(target, 1, water("beta", 450));

        int total = source.getFluidInTank(0).getAmount()
                + target.getFluidInTank(0).getAmount() + target.getFluidInTank(1).getAmount();
        require(total == 1400, "expected total 1400 but was " + total);

        require(connection(helper, sourceRel, Direction.EAST), "source should connect EAST");
        require(connection(helper, targetRel, Direction.WEST), "target should connect WEST");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void catalogSecondChannelFeedsBronze(GameTestHelper helper) {
        BlockPos sourceRel = new BlockPos(2, 2, 3);
        BlockPos targetRel = new BlockPos(3, 2, 3);

        helper.setBlock(sourceRel, pipe(26125));
        helper.setBlock(targetRel, Gt6Blocks.BRONZE_FLUID_PIPE.get().defaultBlockState());

        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockPos targetAbs = helper.absolutePos(targetRel);
        BlockState sourceState = helper.getBlockState(sourceRel);

        CatalogTransportBlockEntity catalog = node(helper, sourceRel, CatalogTransportBlockEntity.class);
        BronzeFluidPipeBlockEntity bronze = node(helper, targetRel, BronzeFluidPipeBlockEntity.class);

        IFluidHandler source = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, sourceAbs, Direction.UP);
        IFluidHandler target = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, targetAbs, Direction.UP);
        require(source != null && target != null, "missing fluid handlers");

        source.fill(water("alpha", 100), IFluidHandler.FluidAction.EXECUTE);
        source.fill(water("beta", 900), IFluidHandler.FluidAction.EXECUTE);
        target.fill(water("beta", 100), IFluidHandler.FluidAction.EXECUTE);

        CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, catalog);

        assertTransfer(source, 0, water("alpha", 100));
        assertTransfer(source, 1, water("beta", 450));
        assertTransfer(target, 0, water("beta", 550));

        int total = source.getFluidInTank(0).getAmount() + source.getFluidInTank(1).getAmount()
                + target.getFluidInTank(0).getAmount();
        require(total == 1100, "expected total 1100 but was " + total);

        CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, catalog);

        assertTransfer(source, 0, water("alpha", 100));
        assertTransfer(source, 1, water("beta", 450));
        assertTransfer(target, 0, water("beta", 550));

        helper.succeed();
    }

    private static BlockState pipe(int id) {
        return BuiltInRegistries.BLOCK
                .get(ResourceLocation.parse("gt6modern:transport/fluid_pipe/" + id))
                .defaultBlockState();
    }

    private static <T> T node(GameTestHelper helper, BlockPos rel, Class<T> type) {
        Object be = helper.getBlockEntity(rel);
        require(type.isInstance(be), "expected " + type.getSimpleName() + " at " + rel + " but was " + be);
        return type.cast(be);
    }

    private static void assertTransfer(IFluidHandler handler, int tank, FluidStack expected) {
        FluidStack actual = handler.getFluidInTank(tank);
        require(actual.getAmount() == expected.getAmount(),
                "tank " + tank + " amount expected " + expected.getAmount() + " but was " + actual.getAmount());
        require(FluidStack.isSameFluidSameComponents(actual, expected),
                "tank " + tank + " fluid mismatch: expected " + expected + " but was " + actual);
    }

    private static boolean connection(GameTestHelper helper, BlockPos rel, Direction side) {
        return helper.getBlockState(rel).getValue(TransportConnectionGeometry.property(side));
    }

    private static FluidStack water(String name, int amount) {
        FluidStack stack = new FluidStack(Fluids.WATER, amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void longPressureAllocationCrossesIntSlice(GameTestHelper helper) {
        BlockPos source = new BlockPos(3, 2, 3);
        BlockPos receiver = new BlockPos(4, 2, 3);
        BlockPos tiny = new BlockPos(3, 2, 4);

        helper.setBlock(source, pipe(26604));
        helper.setBlock(receiver, pipe(26604));
        helper.setBlock(tiny, pipe(26120));

        CatalogTransportBlockEntity a = node(helper, source, CatalogTransportBlockEntity.class);
        CatalogTransportBlockEntity b = node(helper, receiver, CatalogTransportBlockEntity.class);
        CatalogTransportBlockEntity c = node(helper, tiny, CatalogTransportBlockEntity.class);

        IFluidHandler sourceHandler = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(source),
                Direction.UP);
        require(sourceHandler != null, "source handler missing");
        IFluidHandler receiverHandler = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(receiver),
                Direction.UP);
        require(receiverHandler != null, "receiver handler missing");

        fillLong(sourceHandler, water("payload", 1), 24_000_000_000L);
        fillLong(receiverHandler, water("payload", 1), 21_000_000_000L);

        CatalogTransportBlockEntity.serverTick(helper.getLevel(), a.getBlockPos(), a.getBlockState(), a);

        require(a.fluidPipeRuntime().storedAmount(0) == 20_999_999_850L, "source amount");
        require(b.fluidPipeRuntime().storedAmount(0) == 24_000_000_000L, "receiver amount");
        require(c.fluidPipeRuntime().storedAmount(0) == 150L, "tiny amount");

        FluidStack expected = water("payload", 1);
        require(FluidStack.isSameFluidSameComponents(expected, sourceHandler.getFluidInTank(0)), "source identity");
        require(FluidStack.isSameFluidSameComponents(expected, receiverHandler.getFluidInTank(0)), "receiver identity");
        require(FluidStack.isSameFluidSameComponents(expected, c.fluidHandler(Direction.UP).getFluidInTank(0)), "tiny identity");

        helper.succeed();
    }

    private static void fillLong(IFluidHandler handler, FluidStack identity, long amount) {
        long remaining = amount;
        while (remaining > 0) {
            int n = (int) Math.min((long) Integer.MAX_VALUE, remaining);
            int filled = handler.fill(identity.copyWithAmount(n), IFluidHandler.FluidAction.EXECUTE);
            if (filled != n) {
                throw new IllegalStateException("fill expected " + n + " but got " + filled);
            }
            remaining -= n;
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void cauldronUsesLegacyPriorityAndCapacityGate(GameTestHelper helper) {
        int[] xs = {1, 3, 5};
        int[] amounts = {334, 667, 1000};
        for (int i = 0; i < xs.length; i++) {
            int x = xs[i];
            int amount = amounts[i];
            BlockPos sourceRel = new BlockPos(x, 2, 2);
            BlockPos cauldronRel = new BlockPos(x, 2, 3);

            helper.setBlock(sourceRel, pipe(26123));
            helper.setBlock(cauldronRel, net.minecraft.world.level.block.Blocks.CAULDRON.defaultBlockState());

            BlockPos sourceAbs = helper.absolutePos(sourceRel);
            BlockState sourceState = helper.getBlockState(sourceRel);

            CatalogTransportBlockEntity catalog = node(helper, sourceRel, CatalogTransportBlockEntity.class);

            IFluidHandler source = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, sourceAbs, Direction.UP);
            require(source != null, "missing source fluid handler");
            require(source.getTankCapacity(0) == 1800, "expected source capacity 1800 but was " + source.getTankCapacity(0));
            require(connection(helper, sourceRel, Direction.SOUTH), "pipe must connect SOUTH to empty cauldron");

            require(source.fill(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE) == amount,
                    "expected exact fill " + amount);

            CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, catalog);

            BlockState cauldronState = helper.getBlockState(cauldronRel);
            require(cauldronState.getBlock() instanceof net.minecraft.world.level.block.LayeredCauldronBlock,
                    "expected WATER_CAULDRON at " + cauldronRel + " but was " + cauldronState);
            int level = cauldronState.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL);
            require(level == i + 1, "expected cauldron level " + (i + 1) + " but was " + level);
            require(source.getFluidInTank(0).getAmount() == 0,
                    "expected source remaining 0 but was " + source.getFluidInTank(0).getAmount());
        }

        BlockPos tinyRel = new BlockPos(1, 2, 5);
        BlockPos cauldronRel = new BlockPos(2, 2, 5);
        helper.setBlock(tinyRel, pipe(26121));
        helper.setBlock(cauldronRel, net.minecraft.world.level.block.Blocks.CAULDRON.defaultBlockState());

        BlockPos tinyAbs = helper.absolutePos(tinyRel);
        BlockState tinyState = helper.getBlockState(tinyRel);
        CatalogTransportBlockEntity catalog = node(helper, tinyRel, CatalogTransportBlockEntity.class);

        IFluidHandler tiny = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, tinyAbs, Direction.UP);
        require(tiny != null, "missing tiny fluid handler");
        require(tiny.getTankCapacity(0) == 300, "expected tiny capacity 300 but was " + tiny.getTankCapacity(0));
        require(!connection(helper, tinyRel, Direction.EAST), "tiny must not connect EAST with capacity < 334");

        require(tiny.fill(new FluidStack(Fluids.WATER, 300), IFluidHandler.FluidAction.EXECUTE) == 300,
                "expected exact tiny fill 300");

        BlockState cauldronBefore = helper.getBlockState(cauldronRel);
        CatalogTransportBlockEntity.serverTick(helper.getLevel(), tinyAbs, tinyState, catalog);
        BlockState cauldronAfter = helper.getBlockState(cauldronRel);

        require(cauldronBefore.equals(cauldronAfter), "cauldron must not change for capacity < 334");
        require(tiny.getFluidInTank(0).getAmount() == 300,
                "expected tiny remaining 300 but was " + tiny.getFluidInTank(0).getAmount());

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void cauldronRejectsNamedWater(GameTestHelper helper) {
        BlockPos sourceRel = new BlockPos(2, 2, 3);
        BlockPos cauldronRel = new BlockPos(3, 2, 3);

        helper.setBlock(sourceRel, pipe(26123));
        helper.setBlock(cauldronRel, net.minecraft.world.level.block.Blocks.CAULDRON.defaultBlockState());

        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockState sourceState = helper.getBlockState(sourceRel);

        CatalogTransportBlockEntity catalog = node(helper, sourceRel, CatalogTransportBlockEntity.class);

        IFluidHandler source = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, sourceAbs, Direction.UP);
        require(source != null, "missing source fluid handler");

        FluidStack named = water("do not lose", 1000);
        require(source.fill(named.copyWithAmount(1000), IFluidHandler.FluidAction.EXECUTE) == 1000,
                "expected exact named fill 1000");

        CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, catalog);

        BlockState cauldronState = helper.getBlockState(cauldronRel);
        require(cauldronState.is(net.minecraft.world.level.block.Blocks.CAULDRON), "Named water changed the empty cauldron");

        assertTransfer(source, 0, named);

        helper.succeed();
    }
}
