// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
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
    private static final int SCHEMA_VERSION = 2;
    private static final String SCHEMA = "schema_version";
    private static final String INPUTS = "inputs";
    private static final String OUTPUTS = "outputs";
    private static final String FLUID = "fluid";
    private static final String AMOUNT = "amount_mb";

    private final int tankCapacity;
    private final int adjustableInputBase;
    private final ToLongFunction<FluidId> maxInputAmount;
    private final boolean smelterLogicalInlet;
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
        this(tankCapacity, inputAdapter, outputAdapter, changeListener, 0, ignored -> 0L);
    }

    // Canner only: inputs adjust to source map capacity; outputs and valid old saves keep int-max.
    BasicProcessingFluidStorage(
        int tankCapacity,
        Function<FluidStack, Optional<FluidVolume>> inputAdapter,
        Function<FluidVolume, FluidStack> outputAdapter,
        Runnable changeListener,
        int adjustableInputBase,
        ToLongFunction<FluidId> maxInputAmount
    ) {
        this(tankCapacity, inputAdapter, outputAdapter, changeListener, adjustableInputBase, maxInputAmount, false);
    }

    // Smelter only: one fresh logical legal inlet over the retained six physical save slots.
    BasicProcessingFluidStorage(
        int tankCapacity,
        Function<FluidStack, Optional<FluidVolume>> inputAdapter,
        Function<FluidVolume, FluidStack> outputAdapter,
        Runnable changeListener,
        int adjustableInputBase,
        ToLongFunction<FluidId> maxInputAmount,
        boolean smelterLogicalInlet
    ) {
        if (tankCapacity <= 0) {
            throw new IllegalArgumentException("Tank capacity must be positive");
        }
        if (adjustableInputBase < 0 || adjustableInputBase > tankCapacity) {
            throw new IllegalArgumentException("Invalid adjustable fluid input capacity");
        }
        this.tankCapacity = tankCapacity;
        this.adjustableInputBase = adjustableInputBase;
        this.maxInputAmount = Objects.requireNonNull(maxInputAmount, "maxInputAmount");
        this.smelterLogicalInlet = smelterLogicalInlet;
        this.inputAdapter = Objects.requireNonNull(inputAdapter, "inputAdapter");
        this.outputAdapter = Objects.requireNonNull(outputAdapter, "outputAdapter");
        this.changeListener = Objects.requireNonNull(changeListener, "changeListener");
    }

    private int adjustableCapacity(FluidStack tank, long individualMapAmount) {
        if (adjustableInputBase == 0) return tankCapacity;
        int doubled = individualMapAmount > Integer.MAX_VALUE / 2L
            ? Integer.MAX_VALUE : (int) (Math.max(0L, individualMapAmount) * 2L);
        return Math.max(Math.max(adjustableInputBase, tank.getAmount()), doubled);
    }

    private long recipeRequirement(FluidStack stack) {
        return inputAdapter.apply(stack).map(volume -> maxInputAmount.applyAsLong(volume.fluidId())).orElse(0L);
    }

    private int smelterCapacity(long stored, long requirement) {
        long multiplied = requirement > Integer.MAX_VALUE / 2000L
            ? Integer.MAX_VALUE : Math.max(0L, requirement) * 2000L;
        return (int) Math.min(tankCapacity, Math.max(adjustableInputBase, Math.max(stored, multiplied)));
    }

    private long matchingInputAmount(FluidStack stack) {
        long amount = 0L;
        for (FluidStack input : inputs) {
            if (!input.isEmpty() && FluidStack.isSameFluidSameComponents(input, stack)) amount += input.getAmount();
        }
        return amount;
    }

    private int fillSmelterInlet(FluidStack resource, long requirement, IFluidHandler.FluidAction action) {
        if (requirement <= 0) return 0;
        int matching = -1, empty = -1;
        long amount = 0L;
        for (int i = 0; i < inputs.length; i++) {
            FluidStack stack = inputs[i];
            if (stack.isEmpty()) {
                if (empty < 0) empty = i;
            } else if (FluidStack.isSameFluidSameComponents(stack, resource)) {
                if (matching < 0) matching = i;
                amount += stack.getAmount();
            } else if (recipeRequirement(stack) > 0) {
                // All old slots remain where persisted. A competing legal identity prevents fresh fill.
                return 0;
            }
        }
        int slot = matching >= 0 ? matching : empty;
        if (slot < 0) return 0;
        long headroom = smelterCapacity(amount, requirement) - amount;
        if (headroom <= 0) return 0;
        int accepted = (int) Math.min(resource.getAmount(), headroom);
        if (action.execute() && accepted > 0) {
            inputs[slot] = resource.copyWithAmount(inputs[slot].getAmount() + accepted);
            changeListener.run();
        }
        return accepted;
    }

    public IFluidHandler inputView() {
        return inputView;
    }

    public IFluidHandler outputView() {
        return outputView;
    }

    /**
     * One synchronous Pump source. Actual extraction still traverses the caller's real sided
     * output policy. The only reverse operation restores this attempt's original tank debits;
     * the public output handler remains non-fillable.
     */
    public FluidTapTransactionalSource openPumpOutputSource(IFluidHandler sided,
            java.util.function.BooleanSupplier available) {
        Objects.requireNonNull(sided, "sided");
        Objects.requireNonNull(available, "available");
        return new FluidTapTransactionalSource() {
            private boolean open = true;
            private final int[] debits = new int[OUTPUT_TANKS];
            private FluidStack identity = FluidStack.EMPTY;
            private void check() {
                if (!open || !available.getAsBoolean()) throw new IllegalStateException("Inactive Pump output session");
            }
            @Override public int getTanks() { check(); return sided.getTanks(); }
            @Override public FluidStack getFluidInTank(int tank) { check(); return sided.getFluidInTank(tank); }
            @Override public int getTankCapacity(int tank) { check(); return sided.getTankCapacity(tank); }
            @Override public boolean isFluidValid(int tank, FluidStack stack) { check(); return false; }
            @Override public int fill(FluidStack stack, FluidAction action) { check(); return 0; }
            @Override public FluidStack drain(int amount, FluidAction action) {
                check();
                if (action.execute()) throw new IllegalStateException("Pump output requires typed execution");
                return sided.drain(amount, action);
            }
            @Override public FluidStack drain(FluidStack request, FluidAction action) {
                check();
                if (action.simulate()) return sided.drain(request, action);
                FluidStack[] before = copyTanks(outputs);
                FluidStack result = sided.drain(request, action);
                java.util.Arrays.fill(debits, 0);
                identity = result.copyWithAmount(1);
                int removed = 0;
                for (int tank = 0; tank < OUTPUT_TANKS; tank++) {
                    int delta = before[tank].getAmount() - outputs[tank].getAmount();
                    if (delta < 0 || delta > 0 && (result.isEmpty()
                            || !FluidStack.isSameFluidSameComponents(before[tank], result))) {
                        throw new IllegalStateException("Pump output debit changed an unrelated tank");
                    }
                    debits[tank] = delta;
                    removed = Math.addExact(removed, delta);
                }
                if (removed != result.getAmount()) throw new IllegalStateException("Pump output debit amount mismatch");
                return result;
            }
            @Override public void restoreExactly(FluidStack stack) {
                check();
                long outstanding = 0;
                for (int debit : debits) outstanding += debit;
                if (stack.isEmpty() || stack.getAmount() > outstanding
                        || !FluidStack.isSameFluidSameComponents(stack, identity)) {
                    throw new IllegalArgumentException("Pump output rollback exceeds its matching debit");
                }
                int left = stack.getAmount();
                // Drain order is ascending; the undelivered tail is returned in reverse order.
                FluidStack[] planned = copyTanks(outputs);
                int[] returned = new int[OUTPUT_TANKS];
                for (int tank = OUTPUT_TANKS - 1; tank >= 0 && left > 0; tank--) {
                    int amount = Math.min(left, debits[tank]);
                    if (amount == 0) continue;
                    if (!planned[tank].isEmpty() && !FluidStack.isSameFluidSameComponents(planned[tank], stack)
                            || amount > tankCapacity - planned[tank].getAmount()) {
                        throw new IllegalStateException("Pump original output tank cannot accept its rollback");
                    }
                    planned[tank] = stack.copyWithAmount(planned[tank].getAmount() + amount);
                    returned[tank] = amount; left -= amount;
                }
                if (left != 0) throw new IllegalStateException("Pump output rollback plan incomplete");
                replace(outputs, planned);
                for (int tank = 0; tank < OUTPUT_TANKS; tank++) debits[tank] -= returned[tank];
                changeListener.run();
            }
            @Override public void close() { open = false; java.util.Arrays.fill(debits, 0); identity = FluidStack.EMPTY; }
        };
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

    /** Compatibility for callers whose components use only built-in registries. */
    public CompoundTag save() {
        return save(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        Objects.requireNonNull(registries, "registries");
        CompoundTag root = new CompoundTag();
        root.putInt(SCHEMA, SCHEMA_VERSION);
        root.put(INPUTS, writeTanks(inputs, registries));
        root.put(OUTPUTS, writeTanks(outputs, registries));
        return root;
    }

    /** Compatibility for callers whose components use only built-in registries. */
    public void load(CompoundTag root) {
        load(root, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
    }

    public void load(CompoundTag root, HolderLookup.Provider registries) {
        Objects.requireNonNull(root, "root");
        Objects.requireNonNull(registries, "registries");
        if (!root.contains(SCHEMA, Tag.TAG_INT)
            || (root.getInt(SCHEMA) != 1 && root.getInt(SCHEMA) != SCHEMA_VERSION)
            || !root.contains(INPUTS, Tag.TAG_LIST) || !root.contains(OUTPUTS, Tag.TAG_LIST)) {
            throw new IllegalArgumentException("Invalid basic-processing fluid storage save");
        }
        int schema = root.getInt(SCHEMA);
        FluidStack[] restoredInputs = readTanks(
            root.getList(INPUTS, Tag.TAG_COMPOUND), INPUT_TANKS, schema, registries
        );
        FluidStack[] restoredOutputs = readTanks(
            root.getList(OUTPUTS, Tag.TAG_COMPOUND), OUTPUT_TANKS, schema, registries
        );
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

    private ListTag writeTanks(FluidStack[] tanks, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (FluidStack stack : tanks) {
            list.add(stack.saveOptional(registries));
        }
        return list;
    }

    private FluidStack[] readTanks(
        ListTag list, int expectedSize, int schema, HolderLookup.Provider registries
    ) {
        if (list.size() != expectedSize) {
            throw new IllegalArgumentException("Unexpected basic-processing tank count");
        }
        FluidStack[] restored = emptyTanks(expectedSize);
        for (int index = 0; index < expectedSize; index++) {
            CompoundTag entry = list.getCompound(index);
            if (entry.isEmpty()) {
                continue;
            }
            FluidStack stack;
            if (schema == 1) {
                if (!entry.contains(FLUID, Tag.TAG_STRING) || !entry.contains(AMOUNT, Tag.TAG_LONG)) {
                    throw new IllegalArgumentException("Incomplete basic-processing tank entry");
                }
                FluidVolume volume = new FluidVolume(
                    FluidId.parse(entry.getString(FLUID)), entry.getLong(AMOUNT)
                );
                if (volume.amountMb() > tankCapacity) {
                    throw new IllegalArgumentException("Basic-processing tank exceeds capacity");
                }
                stack = outputAdapter.apply(volume);
                Optional<FluidVolume> roundTrip = inputAdapter.apply(stack);
                if (roundTrip.isEmpty() || !roundTrip.orElseThrow().equals(volume)) {
                    throw new IllegalArgumentException("Unmappable basic-processing fluid save");
                }
            } else {
                if (!entry.contains("id", Tag.TAG_STRING) || !entry.contains("amount", Tag.TAG_INT)
                    || entry.contains("components") && !entry.contains("components", Tag.TAG_COMPOUND)) {
                    throw new IllegalArgumentException("Invalid basic-processing fluid stack entry");
                }
                // FluidStack.parse accepts partial codec results, which could drop invalid components.
                stack = FluidStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), entry)
                    .getOrThrow(IllegalArgumentException::new);
                if (stack.getAmount() > tankCapacity) {
                    throw new IllegalArgumentException("Basic-processing tank exceeds capacity");
                }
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
            FluidStack stored = tanks[requireTank(tank)];
            if (!allowFill || adjustableInputBase == 0) return tankCapacity;
            if (stored.isEmpty()) return adjustableInputBase;
            long amount = inputAdapter.apply(stored)
                .map(volume -> maxInputAmount.applyAsLong(volume.fluidId())).orElse(0L);
            if (smelterLogicalInlet) return smelterCapacity(matchingInputAmount(stored), amount);
            return adjustableCapacity(stored, amount);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            requireTank(tank);
            return allowFill && (smelterLogicalInlet ? recipeRequirement(stack) > 0
                : inputAdapter.apply(stack).isPresent());
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!allowFill || resource.isEmpty()) return 0;
            var offered = inputAdapter.apply(resource);
            if (offered.isEmpty()) return 0;
            long amount = adjustableInputBase == 0 ? 0L : maxInputAmount.applyAsLong(offered.orElseThrow().fluidId());
            if (smelterLogicalInlet) return fillSmelterInlet(resource, amount, action);
            FluidStack[] planned = copyTanks(tanks);
            int remaining = resource.getAmount();
            for (FluidStack tank : planned) {
                if (tank.isEmpty() || !FluidStack.isSameFluidSameComponents(tank, resource)) {
                    continue;
                }
                int inserted = Math.min(remaining, adjustableCapacity(tank, amount) - tank.getAmount());
                tank.grow(inserted);
                remaining -= inserted;
            }
            for (int index = 0; index < planned.length && remaining > 0; index++) {
                if (!planned[index].isEmpty()) {
                    continue;
                }
                int inserted = Math.min(remaining, adjustableCapacity(planned[index], amount));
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
                    // Draining may empty the live tank before subsequent matches and the return copy.
                    return drainMatching(tank.copy(), maxDrain, action);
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
