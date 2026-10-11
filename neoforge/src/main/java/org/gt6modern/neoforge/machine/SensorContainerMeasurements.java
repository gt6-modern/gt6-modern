// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.worldgen.OverworldSurfaceWaters;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * NeoForge adapter that feeds container/item handler measurements into the core
 * sensor arithmetic. This class only bridges; all math and validation of
 * quantities lives in the core class.
 */
final class SensorContainerMeasurements {

    private SensorContainerMeasurements() {
    }

    /** Dispatches to the item or fluid branch after validating the kind family. */
    static SensorReading measure(SensorMeasurementKind kind, IItemHandler items, IFluidHandler fluids) {
        if (!kind.isContainerFamily()) {
            throw new IllegalArgumentException("Not a container measurement kind: " + kind);
        }
        return kind.isItemFamily()
                ? measureItems(kind, items)
                : measureFluids(kind, fluids);
    }

    private static SensorReading measureItems(SensorMeasurementKind kind, IItemHandler items) {
        if (items == null) {
            return SensorReading.ZERO;
        }
        return org.gt6modern.core.machine.sensor.SensorContainerMeasurements.measureItems(
                kind, items.getSlots(), slot -> items.getStackInSlot(slot).getCount(), items::getSlotLimit);
    }

    private static SensorReading measureFluids(SensorMeasurementKind kind, IFluidHandler fluids) {
        if (fluids == null) {
            return SensorReading.ZERO;
        }
        return org.gt6modern.core.machine.sensor.SensorContainerMeasurements.measureFluids(
                kind, fluids.getTanks(), tank -> fluids.getFluidInTank(tank).getAmount(), fluids::getTankCapacity);
    }

    /**
     * Measures fluid held in the block behind the given state/block entity.
     * A non-null capability handler is authoritative (even with zero tanks),
     * otherwise the exact block identity decides.
     */
    static SensorReading measureFluidSource(SensorMeasurementKind kind, BlockState state, BlockEntity be,
            Supplier<IFluidHandler> capability) {
        requireFluidKind(kind);
        if (state == null) {
            return SensorReading.ZERO;
        }
        if (state.hasBlockEntity() && be == null) {
            return SensorReading.ZERO;
        }
        if (be != null && be.isRemoved()) {
            return SensorReading.ZERO;
        }
        IFluidHandler handler = capability.get();
        if (handler != null) {
            return measureFluids(kind, handler);
        }
        return measureBlockFluid(kind, state);
    }

    /** Classifies exact liquid blocks; ocean and swamp retain their all-level legacy amount. */
    static SensorReading measureBlockFluid(SensorMeasurementKind kind, BlockState state) {
        requireFluidKind(kind);
        if (state == null) {
            return SensorReading.ZERO;
        }
        Block block = state.getBlock();

        if (block == Blocks.WATER || block == Blocks.LAVA) {
            if (kind == SensorMeasurementKind.KILO_BUCKETOMETER) {
                return SensorReading.ZERO;
            }
            return org.gt6modern.core.machine.sensor.SensorContainerMeasurements.blockFluidReading(
                    kind, isLevelZero(state) ? 1000L : 0L);
        }
        if (block == Gt6Blocks.surfaceWaterBlock(OverworldSurfaceWaters.Kind.OCEAN.blockId())
                || block == Gt6Blocks.surfaceWaterBlock(OverworldSurfaceWaters.Kind.SWAMP.blockId())) {
            return org.gt6modern.core.machine.sensor.SensorContainerMeasurements.blockFluidReading(kind, 1000L);
        }
        if (block == Gt6Blocks.surfaceWaterBlock(OverworldSurfaceWaters.Kind.RIVER.blockId())) {
            return isLevelZero(state)
                    ? org.gt6modern.core.machine.sensor.SensorContainerMeasurements.blockFluidReading(kind, 1000L)
                    : SensorReading.ZERO;
        }
        for (Supplier<Block> supplier : Gt6Blocks.fluidBodyBlocks().values()) {
            if (supplier != null && supplier.get() == block) {
                return isLevelZero(state)
                        ? org.gt6modern.core.machine.sensor.SensorContainerMeasurements.blockFluidReading(kind, 1000L)
                        : SensorReading.ZERO;
            }
        }
        return SensorReading.ZERO;
    }

    /**
     * Fluid source measurement only applies to fluid-family kinds.
     * D169 uses modern six spring LEVEL0 1000 mB vs pinned legacy worldgen
     * meta15 2000 mB; finite partial amounts are not restored.
     */
    private static void requireFluidKind(SensorMeasurementKind kind) {
        if (kind == SensorMeasurementKind.FLUIDOMETER
                || kind == SensorMeasurementKind.BUCKETOMETER
                || kind == SensorMeasurementKind.KILO_BUCKETOMETER) {
            return;
        }
        throw new IllegalArgumentException("Not a fluid measurement kind: " + kind);
    }

    private static boolean isLevelZero(BlockState state) {
        return state.hasProperty(LiquidBlock.LEVEL) && state.getValue(LiquidBlock.LEVEL) == 0;
    }

    static SensorReading measureInventorySource(SensorMeasurementKind kind, BlockEntity terminal, Supplier<IItemHandler> capability) {
        requireItemKind(kind);
        if (terminal != null && (terminal.isRemoved() || hasPendingLoot(terminal))) {
            return SensorReading.ZERO;
        }
        IItemHandler handler = capability.get();
        if (handler == null) {
            return SensorReading.ZERO;
        }
        int savedSlotCount = handler.getSlots();
        if (savedSlotCount == 0) {
            return SensorReading.ZERO;
        }
        if (terminal instanceof MachineBlockEntity machine && machine.enderGarbageDump() != null && terminal.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            return measureEnderGarbageDump(kind, EnderGarbageItemPool.get(serverLevel), handler, savedSlotCount);
        }
        return org.gt6modern.core.machine.sensor.SensorContainerMeasurements.measureItems(
            kind,
            savedSlotCount,
            slot -> handler.getStackInSlot(slot).getCount(),
            handler::getSlotLimit
        );
    }

    static SensorReading measureEnderGarbageDump(SensorMeasurementKind kind, EnderGarbageItemPool pool, IItemHandler handler, int savedSlotCount) {
        requireItemKind(kind);
        if (handler == null || savedSlotCount <= 0) {
            return SensorReading.ZERO;
        }
        return org.gt6modern.core.machine.sensor.SensorContainerMeasurements.measureSparseItems(
            kind,
            savedSlotCount,
            pool::nextNonEmptySlot,
            slot -> handler.getStackInSlot(slot).isEmpty() ? 0L : (long) pool.getQuantityInSlot(slot),
            handler::getSlotLimit
        );
    }

    private static boolean hasPendingLoot(net.minecraft.world.level.block.entity.BlockEntity terminal) {
        return terminal instanceof net.minecraft.world.RandomizableContainer randomizable && randomizable.getLootTable() != null;
    }

    private static void requireItemKind(SensorMeasurementKind kind) {
        if (!kind.isItemFamily()) {
            throw new IllegalArgumentException("Sensor measurement kind must be item family: " + kind);
        }
    }

    static SensorReading measureTarget(
            SensorMeasurementKind kind,
            ExtenderTargetResolver.Target target,
            BlockPos originalNeighborPos) {
        if (!kind.isContainerFamily()) {
            throw new IllegalArgumentException("measureTarget requires container-family kind: " + kind);
        }
        if (target == null) {
            return SensorReading.ZERO;
        }
        BlockState state = target.state();
        BlockEntity targetEntity = target.blockEntity();
        if (state.hasBlockEntity() && targetEntity == null) {
            return SensorReading.ZERO;
        }
        if (targetEntity != null && targetEntity.isRemoved()) {
            return SensorReading.ZERO;
        }
        if (!kind.isItemFamily()) {
            return measureFluidSource(kind, state, targetEntity, () -> ExtenderTargetResolver.fluids(target));
        }
        if (targetEntity == null) {
            return measureInventorySource(kind, null, () -> routeItems(target, originalNeighborPos));
        }
        ExtenderTargetResolver.Target resolved = target;
        if (targetEntity instanceof MachineBlockEntity relay && relay.extender() != null) {
            ExtenderTargetResolver.Target terminal =
                    ExtenderTargetResolver.inventoryTarget(relay, target.face());
            if (terminal == null) {
                return measureInventorySource(kind, null, () -> routeItems(target, originalNeighborPos));
            }
            resolved = terminal;
        }
        final ExtenderTargetResolver.Target terminal = resolved;
        final ExtenderTargetResolver.Target original = target;
        return measureInventorySource(kind, terminal.blockEntity(), () -> {
            if (exactChest(terminal.state())) {
                IItemHandler chestEndpoint = checkedChestEndpoint(terminal);
                if (chestEndpoint == null) {
                    return null;
                }
                return terminal == original ? chestEndpoint : routeItems(original, originalNeighborPos);
            }
            return routeItems(target, originalNeighborPos);
        });
    }

    private static IItemHandler routeItems(
            ExtenderTargetResolver.Target target,
            BlockPos originalNeighborPos) {
        if (exactChest(target.state()) || !target.pos().equals(originalNeighborPos)) {
            return ExtenderTargetResolver.items(target);
        }
        return target.level().getCapability(
                Capabilities.ItemHandler.BLOCK,
                target.pos(),
                target.state(),
                target.blockEntity(),
                target.face());
    }

    private static boolean exactChest(BlockState state) {
        Block block = state.getBlock();
        return block == Blocks.CHEST
                || block == Blocks.TRAPPED_CHEST;
    }

    private static IItemHandler checkedChestEndpoint(
            ExtenderTargetResolver.Target terminal) {
        IItemHandler handler =
                ExtenderTargetResolver.items(terminal);
        if (handler == null) {
            return null;
        }
        if (!(handler instanceof InvWrapper wrapper)) {
            return null;
        }
        Container container = wrapper.getInv();
        if (!(container instanceof CompoundContainer compound)) {
            // transport may return a near-only InvWrapper, but a paired chest must expose the whole pair for the snapshot
            if (terminal.state().getValue(ChestBlock.TYPE) == net.minecraft.world.level.block.state.properties.ChestType.SINGLE) {
                return handler;
            }
            return null;
        }
        BlockEntity selfEntity = terminal.blockEntity();
        if (!(selfEntity instanceof Container selfContainer) || !compound.contains(selfContainer)) {
            return null;
        }
        BlockPos partnerPos = terminal.pos().relative(
                ChestBlock.getConnectedDirection(terminal.state()));
        LevelChunk chunk = terminal.level().getChunkSource().getChunkNow(
                partnerPos.getX() >> 4, partnerPos.getZ() >> 4);
        if (chunk == null) {
            return null;
        }
        BlockEntity partnerEntity = chunk.getBlockEntities().get(partnerPos);
        if (!(partnerEntity instanceof Container partnerContainer)
                || partnerEntity.isRemoved()
                || !compound.contains(partnerContainer)) {
            return null;
        }
        if (hasPendingLoot(partnerEntity)) {
            return null;
        }
        return handler;
    }
}
