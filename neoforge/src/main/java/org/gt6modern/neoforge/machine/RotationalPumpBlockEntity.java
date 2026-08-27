// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.RotationalPumpScanPlan;
import org.gt6modern.core.machine.RotationalPumpSnapshot;
import org.gt6modern.core.machine.RotationalPumpState;
import org.gt6modern.core.machine.RotationalPumpTier;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.fluid.TransactionalFluidTransfer;
import org.gt6modern.neoforge.fluid.VersionedFluidTank;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Server-owned controller for the four cataloged RU rotational pumps. */
public final class RotationalPumpBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_rotational_pump";
    private static final String MACHINE_ID = "machine_id";
    private static final String STATE = "state";
    private static final String TANK = "tank";
    private static final int TANK_CAPACITY_MB = 1_000;
    private static final long EMPTY_LEVEL_RETRY_TICKS = 20;

    private final NamespacedId machineId;
    private final RotationalPumpTier tier;
    private final VersionedFluidTank tank = new VersionedFluidTank(TANK_CAPACITY_MB, this::setChanged);
    private final IFluidHandler drainOnlyTank = new DrainOnlyFluidHandler(tank);
    private final RotationalPumpScanPlan scan = new RotationalPumpScanPlan();
    private final Gt6EnergyHandler nativeEnergy = new PumpEnergyHandler();

    private RotationalPumpState pumpState;
    private Fluid scannedFluid;
    private Direction lastFacing;

    public RotationalPumpBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.ROTATIONAL_PUMP.get(), pos, state);
        machineId = ((RotationalPumpBlock) state.getBlock()).machineId();
        int legacyId = MachineCatalog.loadDefault().get(machineId).orElseThrow(
            () -> new IllegalArgumentException("Unknown rotational pump id " + machineId)
        ).legacyId();
        tier = RotationalPumpTier.forLegacyId(legacyId);
        pumpState = new RotationalPumpState(tier);
        lastFacing = facing();
    }

    public RotationalPumpSnapshot state() {
        return pumpState.snapshot();
    }

    public void toggleStopped() {
        pumpState.setStopped(!pumpState.stopped());
        setChanged();
    }

    /** Native RU reception is intentionally rear-only and never exposed unsided. */
    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        return side != null && side == facing().getOpposite() ? nativeEnergy : null;
    }

    /** Automation may drain only through the four faces perpendicular to the pump axis. */
    public IFluidHandler fluidHandler(Direction side) {
        return isOutputSide(facing(), side) ? drainOnlyTank : null;
    }

    static boolean isOutputSide(Direction facing, Direction side) {
        return side != null && side.getAxis() != facing.getAxis();
    }

    public static void serverTick(
        Level level, BlockPos pos, BlockState state, RotationalPumpBlockEntity blockEntity
    ) {
        blockEntity.tickServer(level);
    }

    void tickServer(Level level) {
        pushBufferedFluid(level);
        Direction currentFacing = facing();
        if (currentFacing != lastFacing) {
            scan.clear();
            scannedFluid = null;
            pumpState.scheduleRescanAfter(level.getGameTime(), 1);
            lastFacing = currentFacing;
        }

        RotationalPumpSnapshot before = pumpState.snapshot();
        boolean tankHasFluid = !tank.getFluidInTank(0).isEmpty();
        if (pumpState.beginWork(tankHasFluid)) {
            tickPumpWork(level, currentFacing);
        }
        if (!pumpState.snapshot().equals(before)) setChanged();
    }

    private void pushBufferedFluid(Level level) {
        Direction facing = facing();
        for (Direction side : Direction.values()) {
            if (!isOutputSide(facing, side) || tank.getFluidInTank(0).isEmpty()) continue;
            BlockPos targetPos = getBlockPos().relative(side);
            if (!level.hasChunkAt(targetPos)) continue;
            IFluidHandler target = level.getCapability(
                Capabilities.FluidHandler.BLOCK, targetPos, side.getOpposite()
            );
            if (target != null) {
                TransactionalFluidTransfer.move(tank, target, tank.getFluidInTank(0).getAmount());
            }
        }
    }

    private void tickPumpWork(Level level, Direction facing) {
        long now = level.getGameTime();
        if (scan.hasScanWork()) {
            scan.scanNextLayer(pos -> matchesScannedFluid(level, pos));
            pumpState.scheduleRescan(now);
            return;
        }

        if (scan.hasDrainWork()) {
            drainOne(level, scan.pollDrain(), now);
            return;
        }

        if (!pumpState.rescanDue(now)) {
            if (pumpState.nextRescanTick() > now + EMPTY_LEVEL_RETRY_TICKS) {
                pumpState.scheduleRescanAfter(now, EMPTY_LEVEL_RETRY_TICKS);
            }
            return;
        }

        BlockPos front = getBlockPos().relative(facing);
        var inspected = RotationalPumpSourceAdapter.inspectLoadedFluid(level, front);
        pumpState.scheduleRescan(now);
        if (inspected.isEmpty()) {
            pumpState.commitNoPumpableFront();
            scan.clear();
            scannedFluid = null;
            return;
        }

        FluidStack seed = inspected.orElseThrow().stack();
        scannedFluid = seed.getFluid();
        int verticalDirection = seed.getFluidType().getDensity() < 0 ? -1 : 1;
        scan.begin(toPumpPosition(front), verticalDirection);
    }

    private void drainOne(Level level, RotationalPumpScanPlan.PumpPosition candidate, long now) {
        BlockPos pos = toBlockPos(candidate);
        if (!matchesScannedFluid(level, candidate)) {
            requestImmediateRescan(now);
            return;
        }
        int yielded = RotationalPumpSourceAdapter.drainFluidBlockAtomically(level, pos, tank);
        if (yielded < 0 || !pumpState.commitRemovedFluid(yielded)) {
            requestImmediateRescan(now);
            return;
        }
        if (matchesScannedFluid(level, candidate.offset(0, verticalDirection(), 0))
            || isSurroundedByScannedFluid(level, candidate)) {
            requestImmediateRescan(now);
        }
    }

    private int verticalDirection() {
        if (scannedFluid == null) return 1;
        return scannedFluid.getFluidType().getDensity() < 0 ? -1 : 1;
    }

    private boolean isSurroundedByScannedFluid(Level level, RotationalPumpScanPlan.PumpPosition pos) {
        return matchesScannedFluid(level, pos.offset(1, 0, 0))
            && matchesScannedFluid(level, pos.offset(-1, 0, 0))
            && matchesScannedFluid(level, pos.offset(0, 0, 1))
            && matchesScannedFluid(level, pos.offset(0, 0, -1));
    }

    private void requestImmediateRescan(long now) {
        scan.clear();
        scannedFluid = null;
        pumpState.scheduleRescanAfter(now, 0);
    }

    private boolean matchesScannedFluid(Level level, RotationalPumpScanPlan.PumpPosition candidate) {
        if (scannedFluid == null) return false;
        return RotationalPumpSourceAdapter.inspectLoadedFluid(level, toBlockPos(candidate))
            .map(inspected -> scannedFluid.isSame(inspected.stack().getFluid()))
            .orElse(false);
    }

    private Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(RotationalPumpBlock.FACING)
            ? state.getValue(RotationalPumpBlock.FACING) : Direction.NORTH;
    }

    private static RotationalPumpScanPlan.PumpPosition toPumpPosition(BlockPos pos) {
        return new RotationalPumpScanPlan.PumpPosition(pos.getX(), pos.getY(), pos.getZ());
    }

    private static BlockPos toBlockPos(RotationalPumpScanPlan.PumpPosition pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(DATA, savePumpData());
    }

    CompoundTag savePumpData() {
        CompoundTag data = new CompoundTag();
        data.putString(MACHINE_ID, machineId.toString());
        data.put(STATE, RotationalPumpNbt.write(pumpState.snapshot()));
        data.put(TANK, tank.save());
        return data;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return;
        loadPumpData(tag.getCompound(DATA));
    }

    void loadPumpData(CompoundTag data) {
        try {
            if (!data.contains(MACHINE_ID, Tag.TAG_STRING)
                || !machineId.toString().equals(data.getString(MACHINE_ID))
                || !data.contains(STATE, Tag.TAG_COMPOUND)
                || !data.contains(TANK, Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("Incomplete rotational pump persistent state");
            }
            RotationalPumpSnapshot restored = RotationalPumpNbt.read(data.getCompound(STATE), tier);
            VersionedFluidTank validatedTank = new VersionedFluidTank(TANK_CAPACITY_MB, () -> { });
            validatedTank.load(data.getCompound(TANK));
            pumpState = new RotationalPumpState(restored);
            tank.load(data.getCompound(TANK));
        } catch (IllegalArgumentException exception) {
            pumpState = new RotationalPumpState(tier);
            pumpState.setStopped(true);
        }
        scan.clear();
        scannedFluid = null;
        lastFacing = facing();
    }

    private final class PumpEnergyHandler implements Gt6EnergyHandler {
        @Override
        public EnergyTypeId energyType() {
            return StarterEnergyTypes.KINETIC_ROTATION;
        }

        @Override
        public EnergyReception receive(EnergyPacket packet, boolean simulate) {
            Objects.requireNonNull(packet, "packet");
            if (!packet.energyType().equals(energyType()) || pumpState.stopped()) {
                return new EnergyReception(0, pumpState.storedRu(), false);
            }
            long accepted = pumpState.receiveRu(packet.signedSize(), packet.packetCount(), simulate);
            if (!simulate && accepted > 0) setChanged();
            // Legacy overspeed eventually enters its destructive overload path. Until that shared
            // subsystem exists, this adapter rejects oversize packets without consuming them.
            return new EnergyReception(accepted, pumpState.storedRu(), false);
        }
    }

    private static final class DrainOnlyFluidHandler implements IFluidHandler {
        private final IFluidHandler delegate;

        private DrainOnlyFluidHandler(IFluidHandler delegate) {
            this.delegate = Objects.requireNonNull(delegate, "delegate");
        }

        @Override public int getTanks() { return delegate.getTanks(); }
        @Override public FluidStack getFluidInTank(int tank) { return delegate.getFluidInTank(tank); }
        @Override public int getTankCapacity(int tank) { return delegate.getTankCapacity(tank); }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) { return delegate.drain(resource, action); }
        @Override public FluidStack drain(int maxDrain, FluidAction action) { return delegate.drain(maxDrain, action); }
    }
}
