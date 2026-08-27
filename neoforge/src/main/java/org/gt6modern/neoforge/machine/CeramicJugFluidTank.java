// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.CeramicJugFluid;
import org.gt6modern.core.machine.CeramicJugSnapshot;
import org.gt6modern.core.machine.CeramicJugState;

/**
 * Component-preserving platform adapter for the ceramic jug's one liquid tank.
 * Registration, weather, crops and source-block mutation intentionally belong to the later host slice.
 */
public final class CeramicJugFluidTank implements IFluidHandler {
    private static final String SCHEMA = "schema_version";
    private static final String CONTENTS = "contents";
    private final CeramicJugState state;
    private final Runnable changed;
    private final Function<FluidStack, Optional<CeramicJugFluid>> classifier;
    private FluidStack identity = FluidStack.EMPTY;

    public CeramicJugFluidTank(CeramicJugState state, Runnable changed,
                               Function<FluidStack, Optional<CeramicJugFluid>> classifier) {
        this.state = Objects.requireNonNull(state, "state");
        this.changed = Objects.requireNonNull(changed, "changed");
        this.classifier = Objects.requireNonNull(classifier, "classifier");
    }

    @Override public int getTanks() { return 1; }
    @Override public FluidStack getFluidInTank(int tank) {
        requireTank(tank);
        return state.contents().map(contents -> identity.copyWithAmount(Math.toIntExact(contents.amountMb())))
            .orElse(FluidStack.EMPTY);
    }
    @Override public int getTankCapacity(int tank) { requireTank(tank); return Math.toIntExact(state.capacityMb()); }
    @Override public boolean isFluidValid(int tank, FluidStack stack) {
        requireTank(tank);
        return classify(stack).filter(state::accepts).isPresent()
            && (identity.isEmpty() || FluidStack.isSameFluidSameComponents(identity, stack));
    }
    @Override public int fill(FluidStack stack, FluidAction action) {
        Optional<CeramicJugFluid> offered = classify(stack);
        if (offered.isEmpty() || !isFluidValid(0, stack)) return 0;
        long accepted = state.insert(offered.orElseThrow(), action == FluidAction.SIMULATE);
        if (accepted > 0 && action == FluidAction.EXECUTE) {
            if (identity.isEmpty()) identity = stack.copyWithAmount(1);
            changed.run();
        }
        return Math.toIntExact(accepted);
    }
    @Override public FluidStack drain(FluidStack request, FluidAction action) {
        Optional<CeramicJugFluid> requested = classify(request);
        if (requested.isEmpty() || identity.isEmpty()
            || !FluidStack.isSameFluidSameComponents(identity, request)) return FluidStack.EMPTY;
        long extracted = state.extract(requested.orElseThrow(), action == FluidAction.SIMULATE);
        return drained(extracted, action);
    }
    @Override public FluidStack drain(int maximum, FluidAction action) {
        if (maximum <= 0 || identity.isEmpty()) return FluidStack.EMPTY;
        long extracted = state.extractAny(maximum, action == FluidAction.SIMULATE);
        return drained(extracted, action);
    }

    /** Exact schema validation; malformed or unresolvable data leaves the previous state untouched. */
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (!tag.contains(SCHEMA, Tag.TAG_INT) || !tag.contains(CONTENTS, Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Incomplete ceramic jug persistent state");
        }
        CompoundTag encodedContents = tag.getCompound(CONTENTS);
        FluidStack restored = encodedContents.isEmpty() ? FluidStack.EMPTY
            : FluidStack.parse(registries, encodedContents).orElseThrow(() ->
                new IllegalArgumentException("Unparseable ceramic jug fluid")
            );
        Optional<CeramicJugFluid> classified = restored.isEmpty() ? Optional.empty() : classify(restored);
        if (!restored.isEmpty() && classified.isEmpty()) throw new IllegalArgumentException("Unacceptable jug fluid");
        CeramicJugSnapshot snapshot = new CeramicJugSnapshot(tag.getInt(SCHEMA), classified);
        state.restore(snapshot);
        identity = restored.isEmpty() ? FluidStack.EMPTY : restored.copyWithAmount(1);
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA, CeramicJugSnapshot.CURRENT_SCHEMA_VERSION);
        tag.put(CONTENTS, state.contents().isEmpty() ? new CompoundTag()
            : identity.copyWithAmount(Math.toIntExact(state.contents().orElseThrow().amountMb())).saveOptional(registries));
        return tag;
    }

    public FluidStack portableContents() {
        return getFluidInTank(0);
    }

    /** Loads the synchronized item component without reducing it to core-only identity. */
    public void loadPortable(FluidStack restored) {
        if (restored == null || restored.isEmpty()) {
            state.restore(new CeramicJugSnapshot(
                CeramicJugSnapshot.CURRENT_SCHEMA_VERSION, Optional.empty()
            ));
            identity = FluidStack.EMPTY;
            return;
        }
        Optional<CeramicJugFluid> classified = classify(restored);
        if (classified.isEmpty() || !state.accepts(classified.orElseThrow())
            || classified.orElseThrow().amountMb() > CeramicJugState.CAPACITY_MB) {
            throw new IllegalArgumentException("Invalid portable ceramic jug contents");
        }
        state.restore(new CeramicJugSnapshot(
            CeramicJugSnapshot.CURRENT_SCHEMA_VERSION, classified
        ));
        identity = restored.copyWithAmount(1);
    }

    private FluidStack drained(long extracted, FluidAction action) {
        if (extracted == 0) return FluidStack.EMPTY;
        FluidStack result = identity.copyWithAmount(Math.toIntExact(extracted));
        if (action == FluidAction.EXECUTE) {
            if (state.contents().isEmpty()) identity = FluidStack.EMPTY;
            changed.run();
        }
        return result;
    }
    private Optional<CeramicJugFluid> classify(FluidStack stack) {
        return stack == null || stack.isEmpty() ? Optional.empty() : classifier.apply(stack);
    }
    private static void requireTank(int tank) {
        if (tank != 0) throw new IndexOutOfBoundsException("Ceramic jug tank: " + tank);
    }
}
