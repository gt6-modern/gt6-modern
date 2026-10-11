// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.BronzeDrumSnapshot;
import org.gt6modern.core.machine.BronzeDrumState;
import org.gt6modern.core.machine.BronzeDrumDefinition;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Server-authoritative tank and cap-nozzle target for the first metal-drum family. */
public final class BronzeDrumBlockEntity extends BlockEntity implements FluidCapNozzleHost, FluidFunnelHost, FluidTapHost, FluidNozzleHost {
    private static final String DATA = "gt6modern_bronze_drum", MACHINE_ID = "machine_id";
    private final NamespacedId machineId;
    private final BronzeDrumState state;
    private final BronzeDrumFluidTank tank;
    private final org.gt6modern.core.machine.BarrelOperatingState operating = new org.gt6modern.core.machine.BarrelOperatingState(true);
    private final IFluidHandler exposedTank;
    private final BarrelAttachmentSessions attachments;
    public BronzeDrumBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.BRONZE_DRUM.get(), pos, blockState);
        machineId = ((BronzeDrumBlock) blockState.getBlock()).machineId();
        var definition = BronzeDrumDefinition.forLegacyId(Integer.parseInt(machineId.path().substring(machineId.path().lastIndexOf('/') + 1)));
        state = new BronzeDrumState(definition);
        tank = new BronzeDrumFluidTank(state, definition, this::setChanged);
        attachments = new BarrelAttachmentSessions(tank, () -> operating.sealed() || tank.hasCapNozzleSession(), () -> {
            var registries = level == null ? net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
                net.minecraft.core.registries.BuiltInRegistries.REGISTRY) : level.registryAccess();
            var saved = tank.save(registries);
            return () -> { tank.load(saved, registries); setChanged(); };
        });
        exposedTank = BarrelOperatingData.gate(tank, operating, attachments::busy);
    }
    /** Legacy barrel exposes its one tank on all six faces and through unsided automation. */
    public IFluidHandler fluidHandler(Direction ignored) { return exposedTank; }
    SensorReading progressSensorReading() { return new SensorReading(operating.sealedTicks(), operating.maximumTicks()); }
    net.minecraft.world.ItemInteractionResult useTool(net.minecraft.world.item.ItemStack held,
        net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        if (attachments.busy() || tank.hasCapNozzleSession()) return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return BarrelToolInteraction.use(this, tank, operating, () -> { }, held, player, hand);
    }
    void serverTick() {
        if (attachments.busy() || tank.hasCapNozzleSession()) return;
        var saved = operating.snapshot();
        var input = tank.getFluidInTank(0);
        var completed = BarrelFermentation.tick(operating, input, input.getAmount());
        if (completed.isPresent()) {
            var output = completed.orElseThrow();
            try {
                tank.loadPortable(new FluidStack(org.gt6modern.neoforge.fluid.Gt6Fluids.source(output.fluidId()).get(),
                    Math.toIntExact(output.amountMb())));
                setChanged();
            } catch (IllegalArgumentException | ArithmeticException rejected) { /* Atomic restore retains the complete input. */ }
        } else if (operating.completedLastTick()) {
            tank.loadPortable(FluidStack.EMPTY);
            setChanged();
        }
        if (!saved.equals(operating.snapshot())) setChanged();
        BarrelAutomaticOutput.tick(this, tank, operating);
    }
    public void loadFromItem(net.minecraft.world.item.ItemStack stack) {
        if (attachments.busy() || tank.hasCapNozzleSession()) return;
        try {
            var portable = CatalogFluidStorageItemHandler.createTank(stack, () -> { });
            var mode = CatalogFluidStorageItemHandler.read(stack, portable);
            tank.loadPortable(portable.getFluidInTank(0));
            operating.restore(mode);
            setChanged();
        } catch (RuntimeException ignored) { }
    }
    public void writeToItem(net.minecraft.world.item.ItemStack stack) {
        var portable = CatalogFluidStorageItemHandler.createTank(stack, () -> { });
        portable.loadPortable(tank.getFluidInTank(0));
        CatalogFluidStorageItemHandler.write(stack, portable, operating);
    }
    @Override public FluidCapNozzleTransactionalTarget openFluidCapNozzleTarget(Direction side) {
        if (operating.sealed() || attachments.busy()) return null;
        Object session = tank.beginCapNozzleSession();
        if (session == null) return null;
        BronzeDrumSnapshot opening = tank.snapshotFor(session);
        FluidStack identity = tank.identitySnapshotFor(session);
        return new FluidCapNozzleTransactionalTarget() {
            private boolean terminal;
            @Override public int capnozzleFill(FluidStack stack, boolean simulate) {
                return terminal ? 0 : tank.transactionFill(session, stack,
                    simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
            }
            @Override public void commit() { if (!terminal) { tank.commit(session); terminal = true; } }
            @Override public void rollbackExactly() { if (!terminal) { tank.rollback(session, opening, identity); terminal = true; } }
            @Override public void close() {
                rollbackExactly();
            }
        };
    }
    @Override public FluidFunnelTransactionalTarget openFluidFunnelTarget(Direction side) {
        return side == null ? null : attachments.funnel();
    }
    @Override public FluidTapTransactionalSource openFluidTapSource(Direction side) {
        return side == null ? null : attachments.tap();
    }
    @Override public FluidTapTransactionalSource openFluidNozzleSource(Direction side) {
        return side == null ? null : attachments.tap();
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = tank.save(registries);
        data.putString(MACHINE_ID, machineId.toString());
        tag.put(DATA, data);
        BarrelOperatingData.write(tag, operating);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (attachments.busy() || tank.hasCapNozzleSession()) return;
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound(DATA);
        try {
            if (!data.contains(MACHINE_ID, Tag.TAG_STRING) || !machineId.toString().equals(data.getString(MACHINE_ID))) {
                throw new IllegalArgumentException("Wrong bronze drum machine id");
            }
            var mode = BarrelOperatingData.read(tag, true);
            tank.load(data, registries);
            operating.restore(mode);
        } catch (RuntimeException ignored) { }
    }
}
