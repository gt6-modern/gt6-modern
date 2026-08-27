// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.RotationalPumpBlock;
import org.gt6modern.neoforge.machine.RotationalPumpBlockEntity;
import org.gt6modern.neoforge.machine.RotationalPumpSourceAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real registry, capability, ticker and world-mutation coverage for rotational pumps. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class RotationalPumpGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation SMALL_PUMP =
        ResourceLocation.parse("gt6modern:machine/fluid_pump/16001");

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void rearRuRemovesFrontSourceThenStoppedPumpExportsThroughAxisSides(GameTestHelper helper) {
        BlockPos pumpPos = new BlockPos(3, 1, 3);
        BlockPos front = pumpPos.north();
        BlockPos firstOutput = pumpPos.east();
        BlockPos secondOutput = pumpPos.west();
        helper.setBlock(pumpPos, Gt6Blocks.machineBlocks().get(SMALL_PUMP).get().defaultBlockState());
        helper.setBlock(front, Blocks.WATER);

        var level = helper.getLevel();
        BlockPos absolutePump = helper.absolutePos(pumpPos);
        var energy = level.getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, absolutePump, Direction.SOUTH
        );
        if (energy == null) throw new GameTestAssertException("rear RU capability missing");
        if (level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, absolutePump, Direction.NORTH) != null
            || level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, absolutePump, null) != null) {
            throw new GameTestAssertException("pump exposed RU outside its rear face");
        }
        if (energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -32, 256), false)
            .acceptedPackets() != 256) {
            throw new GameTestAssertException("signed rear RU did not fill the work threshold");
        }
        IFluidHandler side = level.getCapability(
            Capabilities.FluidHandler.BLOCK, absolutePump, Direction.EAST
        );
        if (side == null || side.fill(new FluidStack(Fluids.WATER, 1_000), IFluidHandler.FluidAction.EXECUTE) != 0) {
            throw new GameTestAssertException("side capability is missing or is not drain-only");
        }
        if (level.getCapability(Capabilities.FluidHandler.BLOCK, absolutePump, Direction.NORTH) != null
            || level.getCapability(Capabilities.FluidHandler.BLOCK, absolutePump, Direction.SOUTH) != null) {
            throw new GameTestAssertException("pump exposed fluid capability on front/rear axis");
        }

        helper.startSequence().thenIdle(4).thenExecute(() -> {
            if (!helper.getBlockState(front).isAir()) {
                throw new GameTestAssertException("front water source was not removed");
            }
            RotationalPumpBlockEntity pump = (RotationalPumpBlockEntity) helper.getBlockEntity(pumpPos);
            if (pump.state().storedRu() != 6_144) {
                throw new GameTestAssertException("source drain did not cost exactly 2048 RU: " + pump.state());
            }
            FluidStack buffered = side.getFluidInTank(0);
            if (!buffered.is(Fluids.WATER) || buffered.getAmount() != 1_000) {
                throw new GameTestAssertException("pump did not buffer exactly one source block: " + buffered);
            }
            helper.useBlock(pumpPos, helper.makeMockPlayer(GameType.SURVIVAL));
            helper.setBlock(firstOutput, Gt6Blocks.BRONZE_FLUID_PIPE.get());
            helper.setBlock(secondOutput, Gt6Blocks.BRONZE_FLUID_PIPE.get());
        }).thenIdle(2).thenExecute(() -> {
            RotationalPumpBlockEntity pump = (RotationalPumpBlockEntity) helper.getBlockEntity(pumpPos);
            if (!pump.state().stopped() || !side.getFluidInTank(0).isEmpty()) {
                throw new GameTestAssertException("stopped pump did not export its buffered fluid before work gate");
            }
            IFluidHandler firstPipe = level.getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(firstOutput), Direction.WEST
            );
            IFluidHandler secondPipe = level.getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(secondOutput), Direction.EAST
            );
            int received = firstPipe == null || secondPipe == null ? -1
                : firstPipe.getFluidInTank(0).getAmount() + secondPipe.getFluidInTank(0).getAmount();
            if (received != 1_000) {
                throw new GameTestAssertException(
                    "perpendicular outputs did not conserve the buffered source: " + received
                );
            }
            var heldItemPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
            heldItemPlayer.setItemInHand(
                net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.STICK)
            );
            helper.useBlock(pumpPos, heldItemPlayer);
            if (!pump.state().stopped()) {
                throw new GameTestAssertException("held item incorrectly toggled the empty-hand pump control");
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void waterloggedSolidIsNeverClassifiedAsAFluidBlock(GameTestHelper helper) {
        BlockPos pumpPos = new BlockPos(3, 1, 3);
        BlockPos front = pumpPos.north();
        helper.setBlock(pumpPos, Gt6Blocks.machineBlocks().get(SMALL_PUMP).get().defaultBlockState());
        helper.setBlock(front, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.WATERLOGGED, true));
        var energy = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(pumpPos), Direction.SOUTH
        );
        if (energy == null) throw new GameTestAssertException("rear RU capability missing");
        energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 32, 256), false);

        helper.startSequence().thenIdle(3).thenExecute(() -> {
            if (!helper.getBlockState(front).is(Blocks.OAK_STAIRS)
                || !helper.getBlockState(front).getValue(BlockStateProperties.WATERLOGGED)) {
                throw new GameTestAssertException("pump destroyed or drained a waterlogged host block");
            }
            RotationalPumpBlockEntity pump = (RotationalPumpBlockEntity) helper.getBlockEntity(pumpPos);
            if (pump.state().storedRu() != 8_191) {
                throw new GameTestAssertException("non-pumpable front did not cost exactly 1 RU");
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void facingChangeDropsOldFrontierAndRescansTheNewFront(GameTestHelper helper) {
        BlockPos pumpPos = new BlockPos(3, 1, 3);
        BlockPos oldFront = pumpPos.north();
        BlockPos newFront = pumpPos.south();
        helper.setBlock(pumpPos, Gt6Blocks.machineBlocks().get(SMALL_PUMP).get().defaultBlockState());
        helper.setBlock(oldFront, Blocks.WATER);
        helper.setBlock(newFront, Blocks.WATER);
        var energy = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(pumpPos), Direction.SOUTH
        );
        if (energy == null) throw new GameTestAssertException("rear RU capability missing");
        energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 32, 256), false);

        helper.startSequence().thenIdle(1).thenExecute(() -> helper.setBlock(
            pumpPos,
            helper.getBlockState(pumpPos).setValue(RotationalPumpBlock.FACING, Direction.SOUTH)
        )).thenIdle(5).thenExecute(() -> {
            if (!helper.getBlockState(oldFront).is(Blocks.WATER) || !helper.getBlockState(newFront).isAir()) {
                throw new GameTestAssertException("facing change reused the old frontier or missed the new front");
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void sourceFamilyScanIncludesFlowingWaterAndChargesItsZeroYieldRemoval(GameTestHelper helper) {
        BlockPos pumpPos = new BlockPos(3, 1, 3);
        BlockPos source = pumpPos.north();
        BlockPos flowing = source.east();
        helper.setBlock(pumpPos, Gt6Blocks.machineBlocks().get(SMALL_PUMP).get().defaultBlockState());
        helper.setBlock(source, Blocks.WATER);
        helper.setBlock(flowing, Fluids.FLOWING_WATER.getFlowing(1, false).createLegacyBlock());
        var energy = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(pumpPos), Direction.SOUTH
        );
        if (energy == null) throw new GameTestAssertException("rear RU capability missing");
        energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 32, 256), false);

        helper.startSequence().thenIdle(5).thenExecute(() -> {
            RotationalPumpBlockEntity pump = (RotationalPumpBlockEntity) helper.getBlockEntity(pumpPos);
            if (!helper.getBlockState(flowing).isAir()) {
                throw new GameTestAssertException("flowing member of the source family was not removed");
            }
            if (pump.state().storedRu() != 8_176) {
                throw new GameTestAssertException("zero-yield flowing removal did not cost 16 RU: " + pump.state());
            }
            if (!helper.getBlockState(source).is(Blocks.WATER)) {
                throw new GameTestAssertException("LIFO order removed the source before the outer flowing block");
            }
            if (energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 32, 1), false)
                .acceptedPackets() != 1) {
                throw new GameTestAssertException("pump did not accept one refill packet after falling below gate");
            }
        }).thenIdle(2).thenExecute(() -> {
            RotationalPumpBlockEntity pump = (RotationalPumpBlockEntity) helper.getBlockEntity(pumpPos);
            if (!helper.getBlockState(source).isAir() || pump.state().storedRu() != 6_160) {
                throw new GameTestAssertException("source did not drain after flowing member with exact total RU cost");
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void registeredSaveReloadPreservesBufferedFluidRuPauseAndSixWayFacing(GameTestHelper helper) {
        BlockPos pumpPos = new BlockPos(3, 1, 3);
        BlockPos source = pumpPos.above();
        var verticalState = Gt6Blocks.machineBlocks().get(SMALL_PUMP).get().defaultBlockState()
            .setValue(RotationalPumpBlock.FACING, Direction.UP);
        helper.setBlock(pumpPos, verticalState);
        helper.setBlock(source, Blocks.WATER);
        var level = helper.getLevel();
        var energy = level.getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(pumpPos), Direction.DOWN
        );
        if (energy == null) throw new GameTestAssertException("vertical rear RU capability missing");
        energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 32, 256), false);

        helper.startSequence().thenIdle(4).thenExecute(() -> {
            RotationalPumpBlockEntity original = (RotationalPumpBlockEntity) helper.getBlockEntity(pumpPos);
            helper.useBlock(pumpPos, helper.makeMockPlayer(GameType.SURVIVAL));
            CompoundTag saved = original.saveWithoutMetadata(level.registryAccess());
            helper.setBlock(pumpPos, Blocks.AIR);
            helper.setBlock(pumpPos, verticalState);
            RotationalPumpBlockEntity restored = (RotationalPumpBlockEntity) helper.getBlockEntity(pumpPos);
            restored.loadWithComponents(saved, level.registryAccess());

            if (restored.getBlockState().getValue(RotationalPumpBlock.FACING) != Direction.UP
                || restored.state().storedRu() != 6_144 || !restored.state().stopped()
                || restored.state().nextRescanTick() != 0) {
                throw new GameTestAssertException("registered pump reload did not preserve state and force rescan: "
                    + restored.state());
            }
            IFluidHandler side = level.getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(pumpPos), Direction.EAST
            );
            FluidStack buffered = side == null ? FluidStack.EMPTY : side.getFluidInTank(0);
            if (!buffered.is(Fluids.WATER) || buffered.getAmount() != 1_000) {
                throw new GameTestAssertException("registered pump reload lost buffered fluid: " + buffered);
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE)
    public void unloadedWorldGuardsAndChangingDestinationPreserveChunksAndFluid(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos source = helper.absolutePos(new BlockPos(3, 1, 3));
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.WATER);
        BlockPos unloaded = source.offset(8_192, 0, 8_192);
        if (level.hasChunkAt(unloaded)) {
            throw new GameTestAssertException("far guard probe unexpectedly started in a loaded chunk");
        }
        int loadedBefore = level.getChunkSource().getLoadedChunksCount();
        if (RotationalPumpSourceAdapter.inspectLoadedFluid(level, unloaded).isPresent()
            || RotationalPumpSourceAdapter.loadedFluidHandler(level, unloaded, Direction.UP) != null
            || level.hasChunkAt(unloaded)
            || level.getChunkSource().getLoadedChunksCount() != loadedBefore) {
            throw new GameTestAssertException("fluid inspection/capability guard loaded an unavailable chunk");
        }

        ChangingDestination destination = new ChangingDestination();
        int result = RotationalPumpSourceAdapter.drainFluidBlockAtomically(level, source, destination);
        if (result != -1 || !level.getBlockState(source).is(Blocks.WATER) || destination.stored != 0) {
            throw new GameTestAssertException("changing destination did not conserve real world source + tank");
        }
        helper.succeed();
    }

    private static final class ChangingDestination implements IFluidHandler {
        private int stored;
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) {
            return stored == 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, stored);
        }
        @Override public int getTankCapacity(int tank) { return 1_000; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return stack.is(Fluids.WATER); }
        @Override public int fill(FluidStack stack, FluidAction action) {
            int accepted = action == FluidAction.SIMULATE ? stack.getAmount() : Math.min(400, stack.getAmount());
            if (action == FluidAction.EXECUTE) stored += accepted;
            return accepted;
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) {
            int drained = Math.min(stored, stack.getAmount());
            if (action == FluidAction.EXECUTE) stored -= drained;
            return drained == 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, drained);
        }
        @Override public FluidStack drain(int maxDrain, FluidAction action) {
            return drain(new FluidStack(Fluids.WATER, maxDrain), action);
        }
    }
}
