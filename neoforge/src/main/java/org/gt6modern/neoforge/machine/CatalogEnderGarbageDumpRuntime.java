// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.function.BooleanSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import org.gt6modern.core.machine.MachineCatalogEntry;

/**
 * Runtime capability holder for the Ender Garbage Dump (legacy id 32710).
 *
 * <p>Exposes a stable, cached {@link IItemHandler} view backed by the shared
 * {@link org.gt6modern.neoforge.machine.EnderGarbageItemPool} for the current save's overworld.
 * Every access revalidates the machine's active state and server level before touching the pool,
 * so a stale cached capability can never create or access a pool for an unloaded/null world.</p>
 */
public final class CatalogEnderGarbageDumpRuntime {

    private static final int DUMP_LEGACY_ID = 32710;

    private final MachineBlockEntity host;
    private final BooleanSupplier active;

    private final IItemHandler cachedView = new IItemHandler() {
        @Override
        public int getSlots() {
            if (!isActiveServerLevel()) {
                return 0;
            }
            return pool().getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (!isActiveServerLevel()) {
                return ItemStack.EMPTY;
            }
            return pool().getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!isActiveServerLevel()) {
                return ItemStack.EMPTY;
            }
            return pool().extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            if (!isActiveServerLevel()) {
                return 0;
            }
            return pool().getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    private final IFluidHandler cachedFluidView = new IFluidHandler() {
        private EnderGarbageFluidPool existing() {
            return isActiveServerLevel() ? EnderGarbageFluidPool.find((ServerLevel) host.getLevel()) : null;
        }
        @Override public int getTanks() {
            EnderGarbageFluidPool pool = existing();
            return pool == null ? 0 : pool.getTanks();
        }
        @Override public FluidStack getFluidInTank(int tank) {
            EnderGarbageFluidPool pool = existing();
            return pool == null ? FluidStack.EMPTY : pool.getFluidInTank(tank);
        }
        @Override public int getTankCapacity(int tank) {
            EnderGarbageFluidPool pool = existing();
            return pool == null ? 0 : pool.getTankCapacity(tank);
        }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }
        @Override public int fill(FluidStack stack, FluidAction action) { return 0; }
        @Override public FluidStack drain(FluidStack request, FluidAction action) {
            EnderGarbageFluidPool pool = existing();
            return pool == null ? FluidStack.EMPTY : pool.drain(request, action);
        }
        @Override public FluidStack drain(int maximum, FluidAction action) {
            EnderGarbageFluidPool pool = existing();
            return pool == null ? FluidStack.EMPTY : pool.drain(maximum, action);
        }
    };

    public IFluidHandler fluidHandler() { return cachedFluidView; }

    public FluidTapTransactionalSource openFluidTapSource(Direction side) {
        return openSource(side, false);
    }

    public FluidTapTransactionalSource openFluidNozzleSource(Direction side) {
        return openSource(side, true);
    }

    private FluidTapTransactionalSource openSource(Direction side, boolean gasFirst) {
        if (side == null || !isActiveServerLevel()) return null;
        EnderGarbageFluidPool pool = EnderGarbageFluidPool.find((ServerLevel) host.getLevel());
        return pool == null ? null : pool.openSource(gasFirst, this::isActiveServerLevel);
    }

    public CatalogEnderGarbageDumpRuntime(MachineBlockEntity host, BooleanSupplier active) {
        this.host = host;
        this.active = active;
    }

    public static boolean handles(MachineCatalogEntry entry) {
        return entry != null && entry.legacyId() == DUMP_LEGACY_ID;
    }

    public IItemHandler itemHandler() {
        return cachedView;
    }

    private boolean isActiveServerLevel() {
        if (!active.getAsBoolean()) {
            return false;
        }
        return host.getLevel() instanceof ServerLevel level && HopperWorldRuntime.current(host, level);
    }

    private IItemHandler pool() {
        return EnderGarbageItemPool.get((ServerLevel) host.getLevel());
    }
    /**
     * Advances one dump tick: moves at most 64 items total from the machine's source inventory
     * to a valid endpoint, or spawns a single dropped {@link net.minecraft.world.entity.item.ItemEntity}
     * when no endpoint is present. Returns the number of items actually moved (0 when nothing happens).
     *
     * <p>Both media run independently: an item rejection or empty item pool never skips fluid output.</p>
     */
    public int tick() {
        int moved = tickItems();
        tickFluids();
        return moved;
    }

    private int tickItems() {
        if (!isActiveServerLevel()) {
            return 0;
        }
        final ServerLevel level = (ServerLevel) host.getLevel();
        final EnderGarbageItemPool pool = EnderGarbageItemPool.get(level);
        final IItemHandler sourceView = host.itemHandler(net.minecraft.core.Direction.DOWN);
        if (sourceView == null) {
            return 0;
        }

        final net.minecraft.core.BlockPos below = host.getBlockPos().below();
        if (below.getY() < level.getMinBuildHeight()) {
            return 0;
        }
        final net.minecraft.world.level.chunk.LevelChunk chunk =
                HopperWorldRuntime.loadedChunk(level, below);
        if (chunk == null) {
            return 0;
        }
        final net.minecraft.world.level.block.state.BlockState belowState = chunk.getBlockState(below);
        if (belowState.getBlock() instanceof net.minecraft.world.level.block.BaseRailBlock) {
            return 0;
        }
        if (belowState.is(net.minecraft.tags.BlockTags.FIRE)) {
            return 0;
        }
        if (belowState.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)) {
            return 0;
        }
        final net.minecraft.world.level.block.entity.BlockEntity targetBE =
                chunk.getBlockEntities().get(below);
        if (belowState.hasBlockEntity() && targetBE == null) {
            return 0;
        }
        if (targetBE != null && targetBE.isRemoved()) {
            return 0;
        }
        if (targetBE instanceof org.gt6modern.neoforge.machine.MachineBlockEntity candidate
                && candidate.entry() != null
                && candidate.entry().legacyId() == 32709) {
            return 0;
        }

        final IItemHandler targetView = HopperWorldRuntime.endpoint(level, below, net.minecraft.core.Direction.UP);

        final int sourceSlots = sourceView.getSlots();
        for (int slot = pool.nextNonEmptySlot(0); slot >= 0 && slot < sourceSlots; slot = pool.nextNonEmptySlot(slot + 1)) {
            final ItemStack simulated = sourceView.extractItem(slot, 1, true);
            if (simulated.isEmpty()) {
                continue;
            }

            if (targetView != null) {
                final int targetSlots = targetView.getSlots();
                boolean anyAccepted = false;
                for (int t = 0; t < targetSlots; t++) {
                    final int targetSlot = t;
                    final int moved = pool.transfer(slot, Math.min(64, simulated.getMaxStackSize()), offer -> {
                        final ItemStack remainder = targetView.insertItem(targetSlot, offer.copy(), false);
                        java.util.Objects.requireNonNull(remainder, "targetView.insertItem returned null");
                        if (!remainder.isEmpty()) {
                            if (!ItemStack.isSameItemSameComponents(offer, remainder)) {
                                throw new IllegalStateException("Remainder is not identical to offer");
                            }
                            final int remainderCount = remainder.getCount();
                            if (remainderCount <= 0 || remainderCount > offer.getCount()) {
                                throw new IllegalStateException("Remainder count out of range: " + remainderCount);
                            }
                        }
                        final int accepted = offer.getCount() - remainder.getCount();
                        return accepted;
                    });
                    if (moved > 0) {
                        return moved;
                    }
                }
                if (!anyAccepted) {
                    // all target slots rejected current source item; continue to next outer source slot
                    // (this branch sits inside the source loop)
                    continue;
                }
                return 0;
            }

            if (targetBE instanceof net.minecraft.world.Container) {
                return 0;
            }
            if (!belowState.getCollisionShape(org.gt6modern.neoforge.transport.CatalogTransportBlockEntity.loadedSignalView(level), below).isEmpty()) {
                return 0;
            }

            final int moved = pool.transfer(slot, 64, offer -> {
                final ItemStack drop = offer.copy();
                final net.minecraft.world.entity.item.ItemEntity entity =
                        new net.minecraft.world.entity.item.ItemEntity(
                                level,
                                below.getX() + 0.5D,
                                below.getY() + 0.5D,
                                below.getZ() + 0.5D,
                                drop);
                entity.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                entity.setNoPickUpDelay();
                return level.addFreshEntity(entity) ? offer.getCount() : 0;
            });
            return moved;
        }
        return 0;
    }


    /** The legacy iterable FL.move offers each fluid once, bounded by its int-based handler API. */
    private void tickFluids() {
        if (!isActiveServerLevel()) return;
        ServerLevel level = (ServerLevel) host.getLevel();
        EnderGarbageFluidPool pool = EnderGarbageFluidPool.find(level);
        if (pool == null) return;
        BlockPos below = host.getBlockPos().below();
        if (below.getY() < level.getMinBuildHeight()) return;
        int tanks = pool.getTanks();
        for (int tank = 0; tank < tanks; tank++) {
            if (!isActiveServerLevel()) return;
            var chunk = HopperWorldRuntime.loadedChunk(level, below);
            if (chunk == null) return;
            var state = chunk.getBlockState(below);
            var target = chunk.getBlockEntities().get(below);
            if (state.hasBlockEntity() && target == null || target != null && target.isRemoved()) return;
            if (target instanceof MachineBlockEntity machine && machine.entry() != null
                && machine.entry().legacyId() == 32709) return;
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, below, state, target, Direction.UP);
            if (handler == null) return;
            pool.transfer(tank, offer -> handler.fill(offer, IFluidHandler.FluidAction.EXECUTE));
        }
    }


}
