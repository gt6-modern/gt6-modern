// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import java.util.List;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTankSnapshot;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.SingleFluidTank;

/** Source Juicer output preflight, bounded tanks and output-only transfer state. */
public final class JuicerState {
    public static final long CAPACITY_MB = 1_000_000;
    public record Output(FluidVolume volume, long temperatureKelvin, boolean lighterThanAir) {
        public Output { Objects.requireNonNull(volume, "volume"); }
    }
    public record Production(boolean processed, long discardedMb) { }
    public record Snapshot(int schemaVersion, List<FluidTankSnapshot> tanks) {
        public Snapshot { tanks = List.copyOf(tanks); }
    }
    private List<SingleFluidTank> tanks;

    public JuicerState(int tankCount) {
        if (tankCount <= 0) throw new IllegalArgumentException("Juicer needs output tanks");
        tanks = new ArrayList<>(tankCount);
        for (int i = 0; i < tankCount; i++) tanks.add(new SingleFluidTank(CAPACITY_MB));
    }
    public int tankCount() { return tanks.size(); }
    public Optional<FluidVolume> contents(int tank) { return tanks.get(tank).contents(); }

    public boolean canOutput(List<Output> outputs, boolean needsEmptyOutput, long meltingPointKelvin) {
        Objects.requireNonNull(outputs, "outputs");
        for (int i = 0; i < Math.min(tanks.size(), outputs.size()); i++) {
            var tank = tanks.get(i);
            if (tank.amountMb() == 0) continue; // The source deliberately exempts an empty first batch.
            if (needsEmptyOutput) return false;
            var next = outputs.get(i);
            if (next != null && (!tank.contents().orElseThrow().fluidId().equals(next.volume().fluidId())
                    || next.temperatureKelvin() >= meltingPointKelvin - 100 || next.lighterThanAir()
                    // stored >= max(1000, 1 + output), without an overflowing +1 intermediate.
                    || tank.amountMb() >= 1000 && tank.amountMb() > next.volume().amountMb())) return false;
        }
        return true;
    }

    public Production produce(List<Output> outputs, boolean needsEmptyOutput, long meltingPointKelvin) {
        if (!canOutput(outputs, needsEmptyOutput, meltingPointKelvin)) return new Production(false, 0);
        long discarded = 0;
        for (int i = 0; i < outputs.size(); i++) {
            var next = outputs.get(i);
            if (next == null) continue;
            long accepted = i < tanks.size() ? tanks.get(i).insert(next.volume(), false) : 0;
            // Legacy fill clamps over-capacity output and ignores slots beyond the configured tanks.
            discarded = Math.addExact(discarded, next.volume().amountMb() - accepted);
        }
        return new Production(true, discarded);
    }

    public Optional<FluidVolume> drain(FluidId fluid, long maximumMb, boolean simulate) {
        Objects.requireNonNull(fluid, "fluid");
        if (maximumMb <= 0) return Optional.empty();
        for (var tank : tanks) {
            long drained = tank.extract(fluid, maximumMb, simulate);
            if (drained > 0) return Optional.of(new FluidVolume(fluid, drained));
        }
        return Optional.empty();
    }

    public Optional<FluidVolume> drainAny(long maximumMb, long serverTicks, boolean simulate) {
        if (maximumMb <= 0) return Optional.empty();
        int start = Math.floorMod(serverTicks / 20, tanks.size());
        for (int offset = 0; offset < tanks.size(); offset++) {
            var tank = tanks.get((start + offset) % tanks.size());
            var content = tank.contents();
            if (content.isEmpty()) continue;
            long drained = tank.extract(content.get().fluidId(), maximumMb, simulate);
            return Optional.of(content.get().withAmount(drained));
        }
        return Optional.empty();
    }

    public long plunge(boolean simulate) {
        for (var tank : tanks) {
            var content = tank.contents();
            if (content.isPresent()) return tank.extract(content.get().fluidId(), 1000, simulate);
        }
        return 0;
    }
    public long storedAmount(FluidId fluid) {
        return tanks.stream().flatMap(tank -> tank.contents().stream())
            .filter(volume -> volume.fluidId().equals(fluid)).mapToLong(FluidVolume::amountMb).sum();
    }
    public Optional<FluidId> displayFluid() {
        return tanks.stream().flatMap(tank -> tank.contents().stream()).map(FluidVolume::fluidId).findFirst();
    }
    public Snapshot snapshot() { return new Snapshot(1, tanks.stream().map(SingleFluidTank::snapshot).toList()); }
    public void restore(Snapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.schemaVersion() != 1 || snapshot.tanks().size() != tanks.size())
            throw new IllegalArgumentException("Unsupported Juicer snapshot shape");
        var restored = new ArrayList<SingleFluidTank>(tanks.size());
        for (var value : snapshot.tanks()) {
            var tank = new SingleFluidTank(CAPACITY_MB);
            tank.restore(value);
            restored.add(tank);
        }
        tanks = restored;
    }
}
