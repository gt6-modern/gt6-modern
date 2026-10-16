// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTankSnapshot;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.SingleFluidTank;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;

/**
 * Narrowly scoped full-identity fluid tank for the catalog fluid pipe runtime and the
 * Bronze pipe component fix. Pure long storage count is delegated to the core
 * {@link SingleFluidTank}; the complete {@link FluidStack} identity (including NBT
 * components) is owned solely here.
 */
final class ComponentFluidPipeTank implements IFluidHandler {
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String AMOUNT_MB = "amount_mb";
    private static final String CONTENTS = "contents";
    private static final String LEGACY_FLUID_ID = "fluid_id";
    private static final String LEGACY_AMOUNT_MB = "amount_mb";
    private static final int CURRENT_SCHEMA = 1;

    private final SingleFluidTank tank;
    private final Runnable changed;
    private final Predicate<FluidStack> policy;
    private final FluidStackAdapter adapter = new FluidStackAdapter();

    private FluidStack identity = FluidStack.EMPTY;
    private TransferSession activeSession;
    private CreditSession activeCredit;

    ComponentFluidPipeTank(long capacity, Runnable changed, Predicate<FluidStack> policy) {
        this.tank = new SingleFluidTank(capacity);
        this.changed = Objects.requireNonNull(changed, "changed");
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    long storedAmount() {
        return tank.amountMb();
    }

    long capacity() {
        return tank.capacityMb();
    }

    // ---- IFluidHandler ----

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tankIndex) {
        requireTank(tankIndex);
        return identity.isEmpty()
            ? FluidStack.EMPTY
            : identity.copyWithAmount(clampToInt(tank.amountMb()));
    }

    @Override
    public int getTankCapacity(int tankIndex) {
        requireTank(tankIndex);
        return clampToInt(tank.capacityMb());
    }

    @Override
    public boolean isFluidValid(int tankIndex, FluidStack stack) {
        requireTank(tankIndex);
        if (stack.isEmpty()) {
            return false;
        }
        return policy.test(stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        // Ordinary tank execute mutations are rejected while any session is active.
        if ((activeSession != null || activeCredit != null) && !action.simulate()) {
            return 0;
        }
        return internalFill(resource, action);
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if ((activeSession != null || activeCredit != null) && !action.simulate()) {
            return FluidStack.EMPTY;
        }
        if (resource.isEmpty()) {
            return FluidStack.EMPTY;
        }
        return internalDrain(resource, resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if ((activeSession != null || activeCredit != null) && !action.simulate()) {
            return FluidStack.EMPTY;
        }
        if (maxDrain <= 0 || identity.isEmpty()) {
            return FluidStack.EMPTY;
        }
        return internalDrain(identity, maxDrain, action);
    }

    private int internalFill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) {
            return 0;
        }
        if (!policy.test(resource)) {
            return 0;
        }
        if (!identity.isEmpty() && !sameIdentity(identity, resource)) {
            return 0;
        }
        if (action.simulate()) {
            long room = tank.capacityMb() - tank.amountMb();
            return clampToInt(Math.min(resource.getAmount(), room));
        }
        FluidVolume offered = new FluidVolume(toFluidId(resource), resource.getAmount());
        long accepted = tank.insert(offered, false);
        if (accepted <= 0) {
            return 0;
        }
        if (tank.amountMb() == accepted) {
            identity = resource.copyWithAmount(1);
        }
        changed.run();
        return clampToInt(accepted);
    }

    private FluidStack internalDrain(FluidStack requested, int maxAmount, FluidAction action) {
        if (requested.isEmpty() || maxAmount <= 0 || identity.isEmpty()) {
            return FluidStack.EMPTY;
        }
        if (!sameIdentity(identity, requested)) {
            return FluidStack.EMPTY;
        }
        // Capture the full identity BEFORE any clearing so the last drain retains semantics.
        FluidStack result = identity.copyWithAmount(1);
        long extracted;
        if (action.simulate()) {
            extracted = Math.min(maxAmount, tank.amountMb());
        } else {
            FluidVolume current = new FluidVolume(toFluidId(identity), tank.amountMb());
            extracted = tank.extract(current.fluidId(), maxAmount, false);
            if (extracted > 0) {
                if (tank.amountMb() == 0) {
                    identity = FluidStack.EMPTY;
                }
                changed.run();
            }
        }
        if (extracted <= 0) {
            return FluidStack.EMPTY;
        }
        return result.copyWithAmount(clampToInt(extracted));
    }

    // ---- persistence ----

    CompoundTag save(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA_VERSION, CURRENT_SCHEMA);
        tag.putLong(AMOUNT_MB, tank.amountMb());
        if (!identity.isEmpty()) {
            FluidStack unit = identity.copyWithAmount(1);
            tag.put(CONTENTS, (Tag) unit.save(provider));
        }
        return tag;
    }

    void load(CompoundTag tag, HolderLookup.Provider provider) {
        Objects.requireNonNull(tag, "tag");
        Objects.requireNonNull(provider, "provider");
        if (activeSession != null || activeCredit != null) {
            throw new IllegalStateException("Cannot load during active transfer session");
        }
        if (!tag.contains(SCHEMA_VERSION, Tag.TAG_INT)) {
            throw new IllegalArgumentException("Missing schema_version");
        }
        int schema = tag.getInt(SCHEMA_VERSION);
        if (schema != CURRENT_SCHEMA) {
            throw new IllegalArgumentException("Unsupported tank schema: " + schema);
        }
        if (!tag.contains(AMOUNT_MB, Tag.TAG_LONG)) {
            throw new IllegalArgumentException("Missing amount_mb");
        }
        long amount = tag.getLong(AMOUNT_MB);
        if (amount < 0 || amount > tank.capacityMb()) {
            throw new IllegalArgumentException("Tank amount out of bounds: " + amount);
        }
        FluidStack loadedIdentity = FluidStack.EMPTY;
        if (tag.contains(CONTENTS)) {
            if (!tag.contains(CONTENTS, Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("Tank contents has wrong tag type");
            }
            CompoundTag contents = tag.getCompound(CONTENTS);
            FluidStack parsed;
            try {
                parsed = FluidStack.parse(provider, contents).orElseThrow(
                    () -> new IllegalArgumentException("Malformed tank contents")
                );
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException("Malformed tank contents", exception);
            }
            if (parsed.getAmount() != 1) {
                throw new IllegalArgumentException("Tank contents must be one unit");
            }
            if (!isKnownIdentity(parsed)) {
                throw new IllegalArgumentException("Unknown fluid identity");
            }
            if (amount <= 0) {
                throw new IllegalArgumentException("Positive identity with nonpositive amount");
            }
            if (!policy.test(parsed)) {
                throw new IllegalArgumentException("Tank contents rejected by policy");
            }
            loadedIdentity = parsed;
        } else if (amount != 0) {
            throw new IllegalArgumentException("Amount without identity");
        }

        // Detached validation complete; commit atomically.
        if (loadedIdentity.isEmpty()) {
            this.tank.restore(FluidTankSnapshot.empty());
            this.identity = FluidStack.EMPTY;
        } else {
            this.tank.restore(FluidTankSnapshot.of(
                new FluidVolume(toFluidId(loadedIdentity), amount)
            ));
            this.identity = loadedIdentity.copyWithAmount(1);
        }
    }

    void loadLegacy(CompoundTag tag) {
        Objects.requireNonNull(tag, "tag");
        if (activeSession != null || activeCredit != null) {
            throw new IllegalStateException("Cannot load during active transfer session");
        }
        if (!tag.contains(SCHEMA_VERSION, Tag.TAG_INT)) {
            throw new IllegalArgumentException("Missing schema_version");
        }
        if (tag.getInt(SCHEMA_VERSION) != CURRENT_SCHEMA) {
            throw new IllegalArgumentException("Unsupported legacy tank schema");
        }
        boolean hasId = tag.contains(LEGACY_FLUID_ID);
        boolean hasAmount = tag.contains(LEGACY_AMOUNT_MB);
        if (!hasId && !hasAmount) {
            tank.restore(FluidTankSnapshot.empty());
            identity = FluidStack.EMPTY;
            return;
        }
        if (!tag.contains(LEGACY_FLUID_ID, Tag.TAG_STRING)
            || !tag.contains(LEGACY_AMOUNT_MB, Tag.TAG_LONG)) {
            throw new IllegalArgumentException("Malformed legacy tank state");
        }
        long amount = tag.getLong(LEGACY_AMOUNT_MB);
        if (amount <= 0 || amount > tank.capacityMb()) {
            throw new IllegalArgumentException("Legacy amount out of bounds: " + amount);
        }
        FluidStack legacy;
        try {
            legacy = adapter.toPlatform(
                new FluidVolume(FluidId.parse(tag.getString(LEGACY_FLUID_ID)), 1)
            );
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Unknown legacy fluid identity", exception);
        }
        if (legacy.isEmpty() || !isRegistered(legacy)) {
            throw new IllegalArgumentException("Unknown legacy fluid identity");
        }
        if (!policy.test(legacy.copyWithAmount(1))) {
            throw new IllegalArgumentException("Legacy contents rejected by policy");
        }
        tank.restore(FluidTankSnapshot.of(new FluidVolume(toFluidId(legacy), amount)));
        identity = legacy.copyWithAmount(1);
    }

    // ---- transfer session ----

    TransferSession openTransfer() {
        return openTransfer(() -> true);
    }

    TransferSession openTransfer(BooleanSupplier drainAllowed) {
        if (activeSession != null || activeCredit != null) {
            throw new IllegalStateException("Transfer session already active");
        }
        TransferSession session = new TransferSession(drainAllowed);
        activeSession = session;
        return session;
    }

    /** Drain-owned credit, distinct from the existing debit/restore session. */
    CreditSession openCredit(BooleanSupplier allowed) {
        if (activeSession != null || activeCredit != null) {
            throw new IllegalStateException("Transfer session already active");
        }
        CreditSession credit = new CreditSession(allowed);
        activeCredit = credit;
        return credit;
    }

    final class CreditSession implements AutoCloseable {
        private final BooleanSupplier allowed;
        private final FluidStack beforeIdentity = identity.copy();
        private final long beforeAmount = tank.amountMb();
        private FluidStack pending = FluidStack.EMPTY;
        private boolean open = true;
        private CreditSession(BooleanSupplier allowed) {
            this.allowed = Objects.requireNonNull(allowed, "allowed");
        }
        private boolean live() { return open && activeCredit == this && allowed.getAsBoolean(); }
        int fill(FluidStack offered, boolean requireFull) {
            if (!live() || !pending.isEmpty() || offered.isEmpty()) return 0;
            int accepted = internalFill(offered, FluidAction.SIMULATE);
            if (accepted <= 0 || requireFull && accepted != offered.getAmount() || !live()) return 0;
            // Reserved credit is not inventory. Reads and saves (including the owner's first
            // opaque snapshot) still see only the committed original contents. No callback.
            pending = offered.copyWithAmount(accepted);
            return accepted;
        }
        boolean commit() {
            if (!live() || pending.isEmpty() || tank.amountMb() != beforeAmount
                    || !(identity.isEmpty() && beforeIdentity.isEmpty()
                        || sameIdentity(identity, beforeIdentity))) return false;
            // Revalidate policy/capacity at commit, then recheck current ownership. This is the
            // only mutation, and it is deliberately silent; the owner marks its loaded chunk.
            if (internalFill(pending, FluidAction.SIMULATE) != pending.getAmount() || !live()) return false;
            tank.restore(FluidTankSnapshot.of(new FluidVolume(toFluidId(pending),
                Math.addExact(beforeAmount, pending.getAmount()))));
            identity = pending.copyWithAmount(1);
            pending = FluidStack.EMPTY;
            open = false;
            activeCredit = null;
            return true;
        }
        @Override public void close() {
            if (!open) return;
            pending = FluidStack.EMPTY;
            open = false;
            if (activeCredit == this) activeCredit = null;
        }
    }

    final class TransferSession implements IFluidHandler, org.gt6modern.neoforge.machine.FluidTapTransactionalSource {

        private final BooleanSupplier drainAllowed;

        private TransferSession(BooleanSupplier drainAllowed) {
            this.drainAllowed = Objects.requireNonNull(drainAllowed, "drainAllowed");
        }

        @Override
        public void restoreExactly(FluidStack stack) {
            int n = fill(stack, FluidAction.EXECUTE);
            if (n != stack.getAmount()) {
                throw new IllegalStateException(
                    "Fluid tap rollback could not restore exact amount: expected "
                        + stack.getAmount() + " but filled " + n
                );
            }
        }
        private boolean open = true;
        private FluidStack outstandingIdentity = FluidStack.EMPTY;
        private long outstandingAmount = 0L;

        boolean isActive() {
            return open && activeSession == TransferSession.this;
        }

        @Override
        public int getTanks() {
            return 1;
        }
        
        @Override
        public FluidStack getFluidInTank(int tankIndex) {
            return ComponentFluidPipeTank.this.getFluidInTank(tankIndex);
        }

        @Override
        public int getTankCapacity(int tankIndex) {
            return ComponentFluidPipeTank.this.getTankCapacity(tankIndex);
        }

        @Override
        public boolean isFluidValid(int tankIndex, FluidStack stack) {
            return ComponentFluidPipeTank.this.isFluidValid(tankIndex, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!isActive() || resource.isEmpty()) {
                return 0;
            }
            // Session fill is a rollback: only accept same full identity up to outstanding.
            if (outstandingAmount <= 0L
                || outstandingIdentity.isEmpty()
                || !sameIdentity(outstandingIdentity, resource)) {
                return 0;
            }
            long accepted = Math.min(resource.getAmount(), outstandingAmount);
            if (accepted <= 0) {
                return 0;
            }
            if (action.simulate()) {
                return clampToInt(accepted);
            }
            int restored = internalFillBypassingPolicy(resource.copyWithAmount(clampToInt(accepted)));
            if (restored > 0) {
                outstandingAmount -= restored;
                if (outstandingAmount <= 0L) {
                    outstandingAmount = 0L;
                    outstandingIdentity = FluidStack.EMPTY;
                }
            }
            return restored;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (!isActive() || resource.isEmpty()) {
                return FluidStack.EMPTY;
            }
            if (!drainAllowed.getAsBoolean()) {
                return FluidStack.EMPTY;
            }
            FluidStack drained = internalDrain(resource, resource.getAmount(), action);
            if (!drained.isEmpty() && !action.simulate()) {
                trackOutstanding(drained, resource);
            }
            return drained;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (!isActive() || maxDrain <= 0 || identity.isEmpty()) {
                return FluidStack.EMPTY;
            }
            if (!drainAllowed.getAsBoolean()) {
                return FluidStack.EMPTY;
            }
            FluidStack drained = internalDrain(identity, maxDrain, action);
            if (!drained.isEmpty() && !action.simulate()) {
                trackOutstanding(drained, drained);
            }
            return drained;
        }

        private void trackOutstanding(FluidStack drained, FluidStack requested) {
            if (!outstandingIdentity.isEmpty() && !sameIdentity(outstandingIdentity, drained)) {
                throw new IllegalStateException("Session drained a different identity");
            }
            if (requested != drained && !sameIdentity(requested, drained)) {
                throw new IllegalStateException("Session drain identity mismatch");
            }
            if (outstandingAmount <= 0L) {
                outstandingIdentity = drained.copyWithAmount(1);
                outstandingAmount = drained.getAmount();
            } else {
                outstandingAmount += drained.getAmount();
            }
        }

        @Override
        public void close() {
            if (!open) {
                return;
            }
            open = false;
            outstandingIdentity = FluidStack.EMPTY;
            outstandingAmount = 0L;
            if (activeSession == TransferSession.this) {
                activeSession = null;
            }
        }
    }

    private int internalFillBypassingPolicy(FluidStack resource) {
        // Rollback-only fill: policy already approved the original contents; skip policy test
        // but retain identity compatibility and capacity enforcement.
        if (resource.isEmpty()) {
            return 0;
        }
        if (!identity.isEmpty() && !sameIdentity(identity, resource)) {
            return 0;
        }
        FluidVolume offered = new FluidVolume(toFluidId(resource), resource.getAmount());
        long accepted = tank.insert(offered, false);
        if (accepted <= 0) {
            return 0;
        }
        if (tank.amountMb() == accepted) {
            identity = resource.copyWithAmount(1);
        }
        changed.run();
        return clampToInt(accepted);
    }

    // ---- helpers ----

    private boolean isKnownIdentity(FluidStack stack) {
        return isRegistered(stack);
    }

    private static boolean isRegistered(FluidStack stack) {
        ResourceLocation key = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        return BuiltInRegistries.FLUID.getOptional(key).isPresent();
    }

    private static boolean sameIdentity(FluidStack a, FluidStack b) {
        return FluidStack.isSameFluidSameComponents(a, b);
    }

    private static FluidId toFluidId(FluidStack stack) {
        return FluidId.parse(BuiltInRegistries.FLUID.getKey(stack.getFluid()).toString());
    }

    private static int clampToInt(long value) {
        return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
    }

    private static void requireTank(int tankIndex) {
        if (tankIndex != 0) {
            throw new IndexOutOfBoundsException("Fluid tank index: " + tankIndex);
        }
    }
}

