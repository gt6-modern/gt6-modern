// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTankSnapshot;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.SingleFluidTank;

/** NeoForge fluid handler backed by the pure-core bounded tank and a schema-v1 NBT adapter. */
public final class VersionedFluidTank implements IFluidHandler {
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String FLUID_ID = "fluid_id";
    private static final String AMOUNT_MB = "amount_mb";

    private final SingleFluidTank tank;
    private final FluidStackAdapter adapter;
    private final Runnable changed;
    private final Predicate<FluidId> acceptedFluid;

    public VersionedFluidTank(long capacityMb, Runnable changed) {
        this(new SingleFluidTank(capacityMb), changed, fluidId -> true, new FluidStackAdapter());
    }

    VersionedFluidTank(long capacityMb, Runnable changed, FluidStackAdapter adapter) {
        this(new SingleFluidTank(capacityMb), changed, fluidId -> true, adapter);
    }

    public VersionedFluidTank(
        SingleFluidTank tank,
        Runnable changed,
        Predicate<FluidId> acceptedFluid
    ) {
        this(tank, changed, acceptedFluid, new FluidStackAdapter());
    }

    private VersionedFluidTank(
        SingleFluidTank tank,
        Runnable changed,
        Predicate<FluidId> acceptedFluid,
        FluidStackAdapter adapter
    ) {
        this.tank = java.util.Objects.requireNonNull(tank, "tank");
        this.changed = java.util.Objects.requireNonNull(changed, "changed");
        this.acceptedFluid = java.util.Objects.requireNonNull(acceptedFluid, "acceptedFluid");
        this.adapter = java.util.Objects.requireNonNull(adapter, "adapter");
    }

    public FluidTankSnapshot snapshot() {
        return tank.snapshot();
    }

    public long extract(FluidId fluidId, long amountMb, boolean simulate) {
        long extracted = tank.extract(fluidId, amountMb, simulate);
        if (!simulate && extracted > 0) {
            changed.run();
        }
        return extracted;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tankIndex) {
        requireTank(tankIndex);
        return tank.contents().map(adapter::toPlatform).orElse(FluidStack.EMPTY);
    }

    @Override
    public int getTankCapacity(int tankIndex) {
        requireTank(tankIndex);
        return Math.toIntExact(tank.capacityMb());
    }

    @Override
    public boolean isFluidValid(int tankIndex, FluidStack stack) {
        requireTank(tankIndex);
        return adapter.toCore(stack)
            .map(FluidVolume::fluidId)
            .filter(acceptedFluid)
            .isPresent();
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        Optional<FluidVolume> offered = adapter.toCore(resource);
        if (offered.isEmpty()) {
            return 0;
        }
        if (!acceptedFluid.test(offered.orElseThrow().fluidId())) {
            return 0;
        }
        boolean simulate = action == FluidAction.SIMULATE;
        int accepted = Math.toIntExact(tank.insert(offered.orElseThrow(), simulate));
        if (!simulate && accepted > 0) {
            changed.run();
        }
        return accepted;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        Optional<FluidVolume> requested = adapter.toCore(resource);
        if (requested.isEmpty()) {
            return FluidStack.EMPTY;
        }
        FluidVolume volume = requested.orElseThrow();
        long extracted = extract(
            volume.fluidId(),
            volume.amountMb(),
            action == FluidAction.SIMULATE
        );
        return extracted == 0
            ? FluidStack.EMPTY
            : adapter.toPlatform(volume.withAmount(extracted));
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (maxDrain <= 0 || tank.contents().isEmpty()) {
            return FluidStack.EMPTY;
        }
        FluidVolume contents = tank.contents().orElseThrow();
        long extracted = extract(
            contents.fluidId(),
            maxDrain,
            action == FluidAction.SIMULATE
        );
        return extracted == 0
            ? FluidStack.EMPTY
            : adapter.toPlatform(contents.withAmount(extracted));
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        FluidTankSnapshot snapshot = tank.snapshot();
        tag.putInt(SCHEMA_VERSION, snapshot.schemaVersion());
        snapshot.contents().ifPresent(contents -> {
            tag.putString(FLUID_ID, contents.fluidId().toString());
            tag.putLong(AMOUNT_MB, contents.amountMb());
        });
        return tag;
    }

    public void load(CompoundTag tag) {
        int schemaVersion = tag.getInt(SCHEMA_VERSION);
        Optional<FluidVolume> contents = Optional.empty();
        boolean hasFluid = tag.contains(FLUID_ID, Tag.TAG_STRING);
        boolean hasAmount = tag.contains(AMOUNT_MB, Tag.TAG_LONG);
        if (hasFluid != hasAmount) {
            throw new IllegalArgumentException("Incomplete fluid tank persistent state");
        }
        if (hasFluid) {
            contents = Optional.of(new FluidVolume(
                FluidId.parse(tag.getString(FLUID_ID)),
                tag.getLong(AMOUNT_MB)
            ));
        }
        tank.restore(new FluidTankSnapshot(schemaVersion, contents));
    }

    private static void requireTank(int tankIndex) {
        if (tankIndex != 0) {
            throw new IndexOutOfBoundsException("Fluid tank index: " + tankIndex);
        }
    }
}
