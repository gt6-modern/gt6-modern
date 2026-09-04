// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;

/** Shared 6-input/9-output fluid storage with atomic internal transactions. */
public final class BasicProcessingFluidStorage {
    public static final int INPUT_TANKS = 6;
    public static final int OUTPUT_TANKS = 9;
    private static final int SCHEMA_VERSION = 1;
    private static final String SCHEMA = "schema_version";
    private static final String INPUTS = "inputs";
    private static final String OUTPUTS = "outputs";
    private static final String FLUID = "fluid";
    private static final String AMOUNT = "amount_mb";

    private final int tankCapacity;
    private final Function<FluidStack, Optional<FluidVolume>> inputAdapter;
    private final Function<FluidVolume, FluidStack> outputAdapter;
    private final Runnable changeListener;
    private final FluidStack[] inputs = emptyTanks(INPUT_TANKS);
    private final FluidStack[] outputs = emptyTanks(OUTPUT_TANKS);
    private final IFluidHandler inputView = new TankView(inputs, true, false);
    private final IFluidHandler outputView = new TankView(outputs, false, true);

    public BasicProcessingFluidStorage(Runnable changeListener) {
        this(Integer.MAX_VALUE, new FluidStackAdapter(), changeListener);
    }

    private BasicProcessingFluidStorage(
        int tankCapacity,
        FluidStackAdapter adapter,
        Runnable changeListener
    ) {
        this(tankCapacity, adapter::toCore, adapter::toPlatform, changeListener);
    }

    BasicProcessingFluidStorage(
        int tankCapacity,
        Function<FluidStack, Optional<FluidVolume>> inputAdapter,
        Function<FluidVolume, FluidStack> outputAdapter,
        Runnable changeListener
    ) {
        if (tankCapacity <= 0) {
            throw new IllegalArgumentException("Tank capacity must be positive");
        }
        this.tankCapacity = tankCapacity;
        this.inputAdapter = Objects.requireNonNull(inputAdapter, "inputAdapter");
        this.outputAdapter = Objects.requireNonNull(outputAdapter, "outputAdapter");
        this.changeListener = Objects.requireNonNull(changeListener, "changeListener");
    }

    public IFluidHandler inputView() {
        return inputView;
    }

    public IFluidHandler outputView() {
        return outputView;
    }

    public List<FluidVolume> semanticInputs() {
        List<FluidVolume> result = new ArrayList<>();
        for (FluidStack stack : inputs) {
            inputAdapter.apply(stack).ifPresent(result::add);
        }
        return List.copyOf(result);
    }

    public void consumeInputsExact(List<FluidVolume> consumed) {
        Map<FluidId, Long> required = aggregate(consumed);
        Map<FluidId, Long> available = aggregate(semanticInputs());
        for (var entry : required.entrySet()) {
            if (available.getOrDefault(entry.getKey(), 0L) < entry.getValue()) {
                throw new IllegalStateException("Basic-processing fluid inputs changed after preflight");
            }
        }
        for (var entry : required.entrySet()) {
            long remaining = entry.getValue();
            for (int tank = 0; tank < inputs.length && remaining > 0; tank++) {
                Optional<FluidVolume> semantic = inputAdapter.apply(inputs[tank]);
                if (semantic.isEmpty() || !semantic.orElseThrow().fluidId().equals(entry.getKey())) {
                    continue;
                }
                int extracted = Math.toIntExact(Math.min(remaining, inputs[tank].getAmount()));
                inputs[tank].shrink(extracted);
                if (inputs[tank].isEmpty()) {
                    inputs[tank] = FluidStack.EMPTY;
                }
                remaining -= extracted;
            }
        }
        if (!required.isEmpty()) {
            changeListener.run();
        }
    }

    public boolean outputsFit(List<FluidVolume> pending) {
        return plannedOutputs(pending).isPresent();
    }

    public boolean outputsEmpty() {
        for (FluidStack output : outputs) {
            if (!output.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public boolean tryInsertOutputs(List<FluidVolume> pending) {
        Optional<FluidStack[]> planned = plannedOutputs(pending);
        if (planned.isEmpty()) {
            return false;
        }
        replace(outputs, planned.orElseThrow());
        if (!pending.isEmpty()) {
            changeListener.run();
        }
        return true;
    }

    public void insertOutputsExact(List<FluidVolume> pending) {
        if (!tryInsertOutputs(pending)) {
            throw new IllegalStateException("Basic-processing fluid outputs changed after preflight");
        }
    }

    public CompoundTag save() {
        CompoundTag root = new CompoundTag();
        root.putInt(SCHEMA, SCHEMA_VERSION);
        root.put(INPUTS, writeTanks(inputs));
        root.put(OUTPUTS, writeTanks(outputs));
        return root;
    }

    public void load(CompoundTag root) {
        Objects.requireNonNull(root, "root");
        if (!root.contains(SCHEMA, Tag.TAG_INT) || root.getInt(SCHEMA) != SCHEMA_VERSION
            || !root.contains(INPUTS, Tag.TAG_LIST) || !root.contains(OUTPUTS, Tag.TAG_LIST)) {
            throw new IllegalArgumentException("Invalid basic-processing fluid storage save");
        }
        FluidStack[] restoredInputs = readTanks(root.getList(INPUTS, Tag.TAG_COMPOUND), INPUT_TANKS);
        FluidStack[] restoredOutputs = readTanks(root.getList(OUTPUTS, Tag.TAG_COMPOUND), OUTPUT_TANKS);
        replace(inputs, restoredInputs);
        replace(outputs, restoredOutputs);
    }

    private Optional<FluidStack[]> plannedOutputs(List<FluidVolume> pending) {
        Objects.requireNonNull(pending, "pending");
        FluidStack[] planned = copyTanks(outputs);
        for (FluidVolume volume : pending) {
            Objects.requireNonNull(volume, "volume");
            FluidStack prototype = outputAdapter.apply(volume.withAmount(1));
            if (prototype.isEmpty()) {
                throw new IllegalArgumentException("Fluid output adapter returned empty");
            }
            long remaining = volume.amountMb();
            for (FluidStack tank : planned) {
                if (remaining == 0) {
                    break;
                }
                if (tank.isEmpty() || !FluidStack.isSameFluidSameComponents(tank, prototype)) {
                    continue;
                }
                int inserted = Math.toIntExact(Math.min(remaining, tankCapacity - tank.getAmount()));
                tank.grow(inserted);
                remaining -= inserted;
            }
            for (int index = 0; index < planned.length && remaining > 0; index++) {
                if (!planned[index].isEmpty()) {
                    continue;
                }
                int inserted = Math.toIntExact(Math.min(remaining, tankCapacity));
                planned[index] = prototype.copyWithAmount(inserted);
                remaining -= inserted;
            }
            if (remaining > 0) {
                return Optional.empty();
            }
        }
        return Optional.of(planned);
    }

    private ListTag writeTanks(FluidStack[] tanks) {
        ListTag list = new ListTag();
        for (FluidStack stack : tanks) {
            CompoundTag entry = new CompoundTag();
            inputAdapter.apply(stack).ifPresent(volume -> {
                entry.putString(FLUID, volume.fluidId().toString());
                entry.putLong(AMOUNT, volume.amountMb());
            });
            list.add(entry);
        }
        return list;
    }

    private FluidStack[] readTanks(ListTag list, int expectedSize) {
        if (list.size() != expectedSize) {
            throw new IllegalArgumentException("Unexpected basic-processing tank count");
        }
        FluidStack[] restored = emptyTanks(expectedSize);
        for (int index = 0; index < expectedSize; index++) {
            CompoundTag entry = list.getCompound(index);
            if (entry.isEmpty()) {
                continue;
            }
            if (!entry.contains(FLUID, Tag.TAG_STRING) || !entry.contains(AMOUNT, Tag.TAG_LONG)) {
                throw new IllegalArgumentException("Incomplete basic-processing tank entry");
            }
            FluidVolume volume = new FluidVolume(
                FluidId.parse(entry.getString(FLUID)), entry.getLong(AMOUNT)
            );
            if (volume.amountMb() > tankCapacity) {
                throw new IllegalArgumentException("Basic-processing tank exceeds capacity");
            }
            FluidStack stack = outputAdapter.apply(volume);
            Optional<FluidVolume> roundTrip = inputAdapter.apply(stack);
            if (roundTrip.isEmpty() || !roundTrip.orElseThrow().equals(volume)) {
                throw new IllegalArgumentException("Unmappable basic-processing fluid save");
            }
            restored[index] = stack;
        }
        return restored;
    }

    private static Map<FluidId, Long> aggregate(List<FluidVolume> volumes) {
        Objects.requireNonNull(volumes, "volumes");
        Map<FluidId, Long> result = new HashMap<>();
        for (FluidVolume volume : volumes) {
            Objects.requireNonNull(volume, "volume");
            result.merge(volume.fluidId(), volume.amountMb(), Math::addExact);
        }
        return result;
    }

    private static FluidStack[] emptyTanks(int count) {
        FluidStack[] result = new FluidStack[count];
        java.util.Arrays.fill(result, FluidStack.EMPTY);
        return result;
    }

    private static FluidStack[] copyTanks(FluidStack[] source) {
        FluidStack[] result = new FluidStack[source.length];
        for (int index = 0; index < source.length; index++) {
            result[index] = source[index].copy();
        }
        return result;
    }

    private static void replace(FluidStack[] target, FluidStack[] source) {
        for (int index = 0; index < target.length; index++) {
            target[index] = source[index].copy();
        }
    }

    private final class TankView implements IFluidHandler {
        private final FluidStack[] tanks;
        private final boolean allowFill;
        private final boolean allowDrain;

        private TankView(FluidStack[] tanks, boolean allowFill, boolean allowDrain) {
            this.tanks = tanks;
            this.allowFill = allowFill;
            this.allowDrain = allowDrain;
        }

        @Override
        public int getTanks() {
            return tanks.length;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tanks[requireTank(tank)].copy();
        }

        @Override
        public int getTankCapacity(int tank) {
            requireTank(tank);
            return tankCapacity;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            requireTank(tank);
            return allowFill && inputAdapter.apply(stack).isPresent();
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!allowFill || resource.isEmpty() || inputAdapter.apply(resource).isEmpty()) {
                return 0;
            }
            FluidStack[] planned = copyTanks(tanks);
            int remaining = resource.getAmount();
            for (FluidStack tank : planned) {
                if (tank.isEmpty() || !FluidStack.isSameFluidSameComponents(tank, resource)) {
                    continue;
                }
                int inserted = Math.min(remaining, tankCapacity - tank.getAmount());
                tank.grow(inserted);
                remaining -= inserted;
            }
            for (int index = 0; index < planned.length && remaining > 0; index++) {
                if (!planned[index].isEmpty()) {
                    continue;
                }
                int inserted = Math.min(remaining, tankCapacity);
                planned[index] = resource.copyWithAmount(inserted);
                remaining -= inserted;
            }
            int accepted = resource.getAmount() - remaining;
            if (action.execute() && accepted > 0) {
                replace(tanks, planned);
                changeListener.run();
            }
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (!allowDrain || resource.isEmpty()) {
                return FluidStack.EMPTY;
            }
            return drainMatching(resource, resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (!allowDrain || maxDrain <= 0) {
                return FluidStack.EMPTY;
            }
            for (FluidStack tank : tanks) {
                if (!tank.isEmpty()) {
                    return drainMatching(tank, maxDrain, action);
                }
            }
            return FluidStack.EMPTY;
        }

        private FluidStack drainMatching(FluidStack identity, int maximum, FluidAction action) {
            int remaining = maximum;
            for (FluidStack tank : tanks) {
                if (FluidStack.isSameFluidSameComponents(tank, identity)) {
                    remaining -= Math.min(remaining, tank.getAmount());
                }
            }
            int drained = maximum - remaining;
            if (action.execute() && drained > 0) {
                int toRemove = drained;
                for (int index = 0; index < tanks.length && toRemove > 0; index++) {
                    if (!FluidStack.isSameFluidSameComponents(tanks[index], identity)) {
                        continue;
                    }
                    int amount = Math.min(toRemove, tanks[index].getAmount());
                    tanks[index].shrink(amount);
                    if (tanks[index].isEmpty()) {
                        tanks[index] = FluidStack.EMPTY;
                    }
                    toRemove -= amount;
                }
                changeListener.run();
            }
            return drained == 0 ? FluidStack.EMPTY : identity.copyWithAmount(drained);
        }

        private int requireTank(int tank) {
            if (tank < 0 || tank >= tanks.length) {
                throw new IndexOutOfBoundsException("Basic-processing tank: " + tank);
            }
            return tank;
        }
    }
}
