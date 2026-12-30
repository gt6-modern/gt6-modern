// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.CeramicJugFluid;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.CatalogFluidPipeThermalState;
import org.gt6modern.core.transport.NativeTransportRuntime;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.core.transport.TransportMediumProperties;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.PumpCoverHosts;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.CeramicJugFluidPolicy;
import org.gt6modern.neoforge.machine.ToolThermalEnvironment;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;

/**
 * Storage / capability / persistence phase for a catalog-defined fluid pipe.
 * World-flow methods are added in a later phase.
 */
final class CatalogFluidPipeRuntime {

    private static final int SCHEMA = 2;

    private final TransportCatalogEntry definition;
    private final SideAttachmentComponent attachments;
    private final Runnable changed;
    private final BooleanSupplier unavailable;
    private final PressureValveTankSource.DisconnectState valveDisconnect = new PressureValveTankSource.DisconnectState();

    /** Ephemeral per-tick thermal observation; never persisted. */
    private final CatalogFluidPipeThermalState thermalState = new CatalogFluidPipeThermalState();

    // Reason: arrays are swapped atomically on load, so reference cannot be final.
    ComponentFluidPipeTank[] tanks;
    private final int[] receivedFrom;
    private long lastFlowGameTime = Long.MIN_VALUE;
    private long transferredAmount;

    private final IFluidHandler[] sideHandlers = new IFluidHandler[Direction.values().length];
    private final IFluidHandler unsidedHandler;

    /**
     * Cached classification runtime. Built lazily once; never reallocated per call.
     */
    private @Nullable NativeTransportRuntime cachedRuntime;

    CatalogFluidPipeRuntime(TransportCatalogEntry definition,
                            SideAttachmentComponent attachments,
                            Runnable changed,
                            BooleanSupplier unavailable) {
        if (definition == null) {
            throw new IllegalArgumentException("definition must not be null");
        }
        if (definition.kind() != TransportKind.FLUID_PIPE) {
            throw new IllegalArgumentException("definition must be a FLUID_PIPE");
        }
        if (definition.capacity() <= 0L) {
            throw new IllegalArgumentException("definition capacity must be > 0");
        }
        if (attachments == null) {
            throw new IllegalArgumentException("attachments must not be null");
        }
        if (changed == null) {
            throw new IllegalArgumentException("changed callback must not be null");
        }
        if (unavailable == null) {
            throw new IllegalArgumentException("unavailable supplier must not be null");
        }
        this.definition = definition;
        this.attachments = attachments;
        this.changed = changed;
        this.unavailable = unavailable;

        int count = definition.channelCount();
        if (count != 1 && count != 4 && count != 9) {
            throw new IllegalArgumentException("FLUID_PIPE channel count must be 1, 4 or 9");
        }
        this.tanks = new ComponentFluidPipeTank[count];
        for (int i = 0; i < count; i++) {
            this.tanks[i] = new ComponentFluidPipeTank(definition.capacity(), changed, this::accepts);
        }
        this.receivedFrom = new int[count];

        this.unsidedHandler = new PipeFluidHandler(null);
        for (Direction side : Direction.values()) {
            this.sideHandlers[side.get3DDataValue()] = new PipeFluidHandler(side);
        }
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    TransportCatalogEntry definition() {
        return definition;
    }

    boolean hasUnreadablePressureValveState() { return !valveDisconnect.readable(); }
    boolean pressureValveDisconnected(Direction side) { return valveDisconnect.disconnected(side); }
    boolean setPressureValveDisconnected(Direction side, boolean disconnected) { return valveDisconnect.set(side, disconnected); }
    org.gt6modern.neoforge.attachment.PressureValveOwnedSource pressureValveSource(BooleanSupplier current) {
        if (tanks.length != 1 || !isAvailable() || !current.getAsBoolean()) return null;
        ComponentFluidPipeTank original = tanks[0];
        return new PressureValveTankSource(original, () -> tanks.length == 1 && tanks[0] == original
            && isAvailable() && current.getAsBoolean());
    }

    long storedAmount(int channel) {
        return tanks[channel].storedAmount();
    }

    ComponentFluidPipeTank channel(int channel) {
        return tanks[channel];
    }

    IFluidHandler fluidHandler(@Nullable Direction side) {
        if (side == null) {
            return unsidedHandler;
        }
        return sideHandlers[side.get3DDataValue()];
    }

    /** A Drain credit is pinned to one original channel; ANY is a separate attempt. */
    org.gt6modern.neoforge.attachment.DrainCoverHosts.OwnedCredit drainTarget(Direction inputSide,
            BooleanSupplier currentOwner, Runnable committed) {
        if (!isAvailable() || !currentOwner.getAsBoolean()) return null;
        ComponentFluidPipeTank[] original = tanks;
        return new org.gt6modern.neoforge.attachment.DrainCoverHosts.OwnedCredit() {
            private ComponentFluidPipeTank.CreditSession credit;
            private int channel = -1;
            private int accepted;
            private boolean open = true;
            private boolean live() { return open && tanks == original && isAvailable() && currentOwner.getAsBoolean()
                && (inputSide == null || !valveDisconnect.disconnected(inputSide)); }
            @Override public int fill(FluidStack stack, boolean requireFull) {
                if (!live() || credit != null || !sideAllowsFill(inputSide, stack)) return 0;
                channel = fillableChannel(stack);
                if (channel < 0) return 0;
                credit = original[channel].openCredit(this::live);
                accepted = credit.fill(stack, requireFull);
                return accepted;
            }
            @Override public boolean commit() {
                if (!live() || credit == null || accepted <= 0 || !credit.commit()) return false;
                if (inputSide != null) receivedFrom[channel] |= 1 << inputSide.get3DDataValue();
                open = false;
                committed.run();
                return true;
            }
            @Override public void close() {
                if (credit != null) credit.close();
                // receivedFrom is written only by commit; aborted credits leave its exact prior mask.
                open = false;
            }
        };
    }

    /** Pump-owned channel rollback, reusing the tank's existing exclusive transfer session. */
    org.gt6modern.neoforge.machine.FluidTapTransactionalSource pumpSource(Direction side,
            BooleanSupplier currentOwner) {
        if (side == null || !isAvailable() || !currentOwner.getAsBoolean()) return null;
        ComponentFluidPipeTank[] ownedTanks = tanks;
        IFluidHandler sided = fluidHandler(side);
        return new org.gt6modern.neoforge.machine.FluidTapTransactionalSource() {
            private ComponentFluidPipeTank.TransferSession debit;
            private FluidStack outstanding = FluidStack.EMPTY;
            private boolean open = true;
            private boolean live() { return open && tanks == ownedTanks && isAvailable() && currentOwner.getAsBoolean(); }
            private void check() { if (!live()) throw new IllegalStateException("Inactive Pump pipe session"); }
            @Override public int getTanks() { check(); return sided.getTanks(); }
            @Override public FluidStack getFluidInTank(int tank) { check(); return sided.getFluidInTank(tank); }
            @Override public int getTankCapacity(int tank) { check(); return sided.getTankCapacity(tank); }
            @Override public boolean isFluidValid(int tank, FluidStack stack) { check(); return false; }
            @Override public int fill(FluidStack stack, FluidAction action) { check(); return 0; }
            @Override public FluidStack drain(int amount, FluidAction action) {
                check();
                if (action.execute()) throw new IllegalStateException("Pump pipe requires typed execution");
                return sided.drain(amount, action);
            }
            @Override public FluidStack drain(FluidStack stack, FluidAction action) {
                check();
                if (action.simulate()) return sided.drain(stack, action);
                if (debit != null) { debit.close(); debit = null; }
                outstanding = FluidStack.EMPTY;
                for (ComponentFluidPipeTank tank : ownedTanks) {
                    FluidStack present = tank.getFluidInTank(0);
                    if (present.isEmpty() || !FluidStack.isSameFluidSameComponents(present, stack)
                            || !sideAllowsDrain(side, present)) continue;
                    debit = tank.openTransfer(this::live);
                    FluidStack result = debit.drain(stack, action);
                    outstanding = result.copy();
                    return result;
                }
                return FluidStack.EMPTY;
            }
            @Override public void restoreExactly(FluidStack stack) {
                check();
                if (debit == null) throw new IllegalStateException("Pump pipe has no original-channel debit");
                if (stack.isEmpty() || stack.getAmount() > outstanding.getAmount()
                        || !FluidStack.isSameFluidSameComponents(stack, outstanding)) {
                    throw new IllegalArgumentException("Pump rollback exceeds its original-channel debit");
                }
                debit.restoreExactly(stack); // direct original channel; never marks receivedFrom as new input
                outstanding.shrink(stack.getAmount());
            }
            @Override public void close() { if (debit != null) debit.close(); debit = null; open = false; }
        };
    }

    /**
     * Raw pressure reading in the pipe's own unit: the sum of every channel's
     * stored amount against {@code capacity * channelCount}. No scaling or
     * division is applied here; the consuming sensor owns /1000 or /1000000.
     */
    SensorReading pressureReading() {
        long sum = 0L;
        for (ComponentFluidPipeTank tank : tanks) {
            sum = Math.addExact(sum, tank.storedAmount());
        }
        long max = Math.multiplyExact(definition.capacity(), (long) tanks.length);
        return new SensorReading(sum, max);
    }

    /**
     * Progressmeter reading: total fluid moved by the flow phase since the
     * last server tick reset, against the pipe's nominal volume. Counter is
     * intentionally not clamped. Pure; no scaling or division is applied here.
     */
    SensorReading progressReading() {
        return new SensorReading(transferredAmount, Math.multiplyExact(definition.capacity(), (long) tanks.length));
    }

    /**
     * Raw retained fluid temperature reading in Kelvin: the latest retained
     * channel observation against the catalog / thermal definition maximum.
     */
    SensorReading temperatureReading() {
        return new SensorReading(thermalState.temperatureKelvin(), definition.maximumTemperature());
    }

    /** Contact uses the last admitted thermal observation, never a new flow/temperature tick. */
    void entityInside(CatalogTransportBlockEntity owner, net.minecraft.world.entity.Entity entity) {
        if (!isAvailable() || owner.isRemoved() || owner.fluidPipeRuntime() != this
                || owner.foam() != null && owner.foam().state().dried()
                || !definition.hasFlag("CONTACT_DAMAGE")
                || !(entity instanceof net.minecraft.world.entity.LivingEntity living)
                || !living.isAlive()
                || !(owner.getLevel() instanceof net.minecraft.server.level.ServerLevel level)
                || entity.level() != level) return;
        var pos = owner.getBlockPos();
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null || chunk.getBlockEntities().get(pos) != owner) return;
        float damage = thermalState.contactDamage();
        long kelvin = thermalState.temperatureKelvin();
        if (damage > 0 && !org.gt6modern.neoforge.machine.ToolThermalProtection.protects(living, kelvin)) {
            living.hurt(kelvin > 320 ? level.damageSources().hotFloor() : level.damageSources().freeze(), damage);
        }
    }

    // ------------------------------------------------------------------
    // Fluid acceptance
    // ------------------------------------------------------------------

    private boolean accepts(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (cachedRuntime == null) {
            cachedRuntime = new NativeTransportRuntime(definition);
        }
        return CeramicJugFluidPolicy.classify(stack)
                .map(fluid -> cachedRuntime.accepts(new TransportMediumProperties(
                        fluid.temperatureKelvin(),
                        fluid.phase() == CeramicJugFluid.Phase.GAS,
                        fluid.acid(),
                        fluid.plasma(),
                        fluid.magic())))
                .orElse(false);
    }

    // ------------------------------------------------------------------
    // Channel selection
    // ------------------------------------------------------------------

    /**
     * Returns the channel index that the given fluid should be filled into.
     * Prefers a channel holding the identical full fluid stack (even when
     * full, to avoid spilling the same fluid into an extra channel), then the
     * first empty channel. Returns -1 when no channel is usable.
     */
    int fillableChannel(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return -1;
        }
        if (!accepts(stack)) {
            return -1;
        }
        for (int i = 0; i < tanks.length; i++) {
            FluidStack existing = tanks[i].getFluidInTank(0);
            if (!existing.isEmpty() && FluidStack.isSameFluidSameComponents(existing, stack)) {
                return i;
            }
        }
        for (int i = 0; i < tanks.length; i++) {
            if (tanks[i].getFluidInTank(0).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // Side gating helpers
    // ------------------------------------------------------------------

    private boolean sideAllowsFill(Direction side, FluidStack stack) {
        if (side == null) {
            return true;
        }
        var face = AttachmentDirections.attachmentSide(side);
        return !valveDisconnect.disconnected(side) && attachments.accessPolicy(face).allowsConnection()
                && attachments.allowsFluidFill(face, stack);
    }

    private boolean sideAllowsDrain(Direction side, FluidStack stack) {
        if (side == null) {
            return true;
        }
        var face = AttachmentDirections.attachmentSide(side);
        return !valveDisconnect.disconnected(side) && attachments.accessPolicy(face).allowsConnection()
                && attachments.allowsFluidDrain(face, stack);
    }

    private boolean isAvailable() {
        return valveDisconnect.readable() && !unavailable.getAsBoolean();
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema", SCHEMA);
        tag.putInt("legacy_id", definition.legacyId());
        tag.putLong("last_flow_game_time", lastFlowGameTime);
        tag.putLong("transferred_amount", transferredAmount);

        ListTag channels = new ListTag();
        for (int i = 0; i < tanks.length; i++) {
            CompoundTag entry = new CompoundTag();
            entry.put("tank", tanks[i].save(registries));
            entry.putInt("received_from", clampMask(receivedFrom[i]));
            channels.add(entry);
        }
        tag.put("channels", channels);
        if (tanks.length == 1) valveDisconnect.save(tag);
        return tag;
    }

    /**
     * Loads state from the given tag without mutating this instance until the
     * entire envelope has been validated. Malformed data leaves current state
     * untouched.
     */
    void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag == null) {
            throw new IllegalArgumentException("fluid pipe state tag must not be null");
        }
        if (!tag.contains("schema", Tag.TAG_INT)) {
            throw new IllegalArgumentException("fluid pipe state missing schema");
        }
        int schema = tag.getInt("schema");
        if (schema != 1 && schema != SCHEMA) {
            throw new IllegalArgumentException("unsupported fluid pipe schema: " + schema);
        }
        if (!tag.contains("legacy_id", Tag.TAG_INT)) {
            throw new IllegalArgumentException("fluid pipe state missing legacy_id");
        }
        if (tag.getInt("legacy_id") != definition.legacyId()) {
            throw new IllegalArgumentException("fluid pipe legacy_id mismatch");
        }
        if (!tag.contains("last_flow_game_time", Tag.TAG_LONG)) {
            throw new IllegalArgumentException("fluid pipe state missing last_flow_game_time");
        }
        long loadedLastFlow = tag.getLong("last_flow_game_time");

        long loadedTransferred = 0L;
        if (schema >= 2) {
            if (!tag.contains("transferred_amount", Tag.TAG_LONG)) {
                throw new IllegalArgumentException("fluid pipe state missing transferred_amount");
            }
            loadedTransferred = tag.getLong("transferred_amount");
            if (loadedTransferred < 0L) {
                throw new IllegalArgumentException("fluid pipe transferred_amount must be >= 0");
            }
        }

        if (!tag.contains("channels", Tag.TAG_LIST)) {
            throw new IllegalArgumentException("fluid pipe state missing channels");
        }
        ListTag channels = tag.getList("channels", Tag.TAG_COMPOUND);
        if (channels.size() != tanks.length) {
            throw new IllegalArgumentException("fluid pipe channel count mismatch");
        }

        ComponentFluidPipeTank[] loadedTanks = new ComponentFluidPipeTank[tanks.length];
        int[] loadedMasks = new int[receivedFrom.length];

        for (int i = 0; i < channels.size(); i++) {
            CompoundTag entry = channels.getCompound(i);
            if (!entry.contains("tank", Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("fluid pipe channel missing tank");
            }
            if (!entry.contains("received_from", Tag.TAG_INT)) {
                throw new IllegalArgumentException("fluid pipe channel missing received_from");
            }
            int mask = entry.getInt("received_from");
            if (mask < 0 || mask > 63) {
                throw new IllegalArgumentException("fluid pipe received_from mask out of range: " + mask);
            }
            ComponentFluidPipeTank restored =
                    new ComponentFluidPipeTank(definition.capacity(), changed, this::accepts);
            restored.load(entry.getCompound("tank"), registries);
            loadedTanks[i] = restored;
            loadedMasks[i] = mask;
        }

        // Existing owned debit/credit sessions must finish before replacing their channels.
        for (ComponentFluidPipeTank original : tanks) PressureValveTankSource.requireRecoveryIdle(original);
        // Commit atomically.
        this.tanks = loadedTanks;
        if (tanks.length == 1) valveDisconnect.loadComplete(tag);
        System.arraycopy(loadedMasks, 0, this.receivedFrom, 0, loadedMasks.length);
        this.lastFlowGameTime = loadedLastFlow;
        this.transferredAmount = loadedTransferred;
    }

    private static int clampMask(int mask) {
        if (mask < 0) {
            return 0;
        }
        if (mask > 63) {
            return 63;
        }
        return mask;
    }

    // ------------------------------------------------------------------
    // Handlers
    // ------------------------------------------------------------------

private static final int DIRECTION_COUNT = 6;

    private static long fluidTemperatureKelvin(FluidStack stack) {
        Fluid original = stack.getFluid();
        Fluid candidate = original instanceof FlowingFluid ? ((FlowingFluid) original).getSource() : original;
        ResourceLocation key = BuiltInRegistries.FLUID.getKey(candidate);
        var entry = Gt6Fluids.catalog().get(new FluidId(key.getNamespace(), key.getPath()));
        if (entry.isPresent() && candidate.isSame(original)) {
            return entry.get().temperatureKelvin();
        }
        return original.getFluidType().getTemperature(stack);
    }

    private boolean leaksGas(FluidStack stack) {
        if (definition.hasFlag("GAS_PROOF") || stack.isEmpty()) return false;
        Fluid original = stack.getFluid();
        Fluid candidate = original instanceof FlowingFluid flowing ? flowing.getSource() : original;
        ResourceLocation key = BuiltInRegistries.FLUID.getKey(candidate);
        var entry = Gt6Fluids.catalog().get(new FluidId(key.getNamespace(), key.getPath()));
        return entry.isPresent() && candidate.isSame(original)
            ? (entry.get().phase() == org.gt6modern.core.fluid.FluidPhase.GAS
                || entry.get().phase() == org.gt6modern.core.fluid.FluidPhase.PLASMA)
            : original.getFluidType().isLighterThanAir();
    }

    private boolean leaksPlasma(FluidStack stack) {
        if (definition.hasFlag("PLASMA_PROOF") || stack.isEmpty()) return false;
        return CeramicJugFluidPolicy.classify(stack).map(CeramicJugFluid::plasma).orElse(false);
    }

    private boolean leaksAcid(FluidStack stack) {
        if (definition.hasFlag("ACID_PROOF") || stack.isEmpty()) return false;
        return CeramicJugFluidPolicy.classify(stack).map(CeramicJugFluid::acid).orElse(false);
    }

    int leakAcidChannel(int channel, FluidStack observed,
                        org.gt6modern.neoforge.machine.EnderGarbageFluidPool pool, BooleanSupplier current) {
        if (!leaksAcid(observed)) return -1;
        return leakChannel(channel, 16, pool, current);
    }

    int leakGasChannel(int channel, org.gt6modern.neoforge.machine.EnderGarbageFluidPool pool,
                       BooleanSupplier current) {
        if (!leaksGas(tanks[channel].getFluidInTank(0))) return 0;
        return Math.max(0, leakChannel(channel, 8, pool, current));
    }

    /** The initial sample survives gas drainage. Zero is a valid empty remainder; -1 rejects effects. */
    int leakPlasmaChannel(int channel, FluidStack observed,
                          org.gt6modern.neoforge.machine.EnderGarbageFluidPool pool, BooleanSupplier current) {
        if (!leaksPlasma(observed)) return -1;
        return leakChannel(channel, 64, pool, current);
    }

    /** Full-component pool transaction shared by both caps. Failed ownership restores the exact debit. */
    private int leakChannel(int channel, int amount,
                            org.gt6modern.neoforge.machine.EnderGarbageFluidPool pool, BooleanSupplier current) {
        ComponentFluidPipeTank tank = tanks[channel];
        if (!isAvailable() || !current.getAsBoolean()) return -1;
        try (var session = tank.openTransfer(() -> isAvailable() && current.getAsBoolean() && tanks[channel] == tank)) {
            FluidStack debit = session.drain(amount, IFluidHandler.FluidAction.EXECUTE);
            if (debit.isEmpty()) return tank.storedAmount() == 0 ? 0 : -1;
            boolean committed = false;
            try {
                if (!isAvailable() || !current.getAsBoolean() || tanks[channel] != tank) return -1;
                committed = pool.deposit(debit, debit.getAmount()) == debit.getAmount();
                if (!committed) return -1;
                transferredAmount += debit.getAmount();
                changed.run();
                return debit.getAmount();
            } finally {
                if (!committed) session.restoreExactly(debit);
            }
        }
    }

    private void gasLeakEffects(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.LAVA_EXTINGUISH,
            net.minecraft.sounds.SoundSource.BLOCKS, .5F, 2F);
        float damage = thermalState.gasLeakDamage();
        long kelvin = thermalState.temperatureKelvin();
        if (damage <= 0) return;
        var box = new net.minecraft.world.phys.AABB(pos.getX() - 2, pos.getY() - 2, pos.getZ() - 2,
            pos.getX() + 3, pos.getY() + 3, pos.getZ() + 3);
        for (var living : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, box)) {
            if (living.isAlive() && !org.gt6modern.neoforge.machine.ToolThermalProtection.protects(living, kelvin)) {
                living.hurt(kelvin > 320 ? level.damageSources().hotFloor() : level.damageSources().freeze(), damage);
            }
        }
    }

private record LoadedTarget(IFluidHandler handler, boolean pipe, long stored, long capacity, Direction side) {}

long tickServer(net.minecraft.server.level.ServerLevel level, CatalogTransportBlockEntity owner) {
    return tickServer(level, owner, bound -> level.random.nextInt(bound));
}

/** Narrow bounded-RNG seam; production always uses the server level's random source. */
long tickServer(net.minecraft.server.level.ServerLevel level, CatalogTransportBlockEntity owner,
                java.util.function.IntUnaryOperator random) {
    if (level == null || owner == null) {
        return 0L;
    }
    if (!isAvailable()) {
        return 0L;
    }
    if (level.isClientSide()) {
        return 0L;
    }
    if (owner.fluidPipeRuntime() != this || !PumpCoverHosts.current(level, owner)) return 0L;
    long now = level.getGameTime();
    if (this.lastFlowGameTime == now) {
        return 0L;
    }
    this.lastFlowGameTime = now;
    this.transferredAmount = 0L;
    changed.run();
    this.thermalState.beginObservation();
    long totalMoved = 0L;
    for (int channel = 0; channel < tanks.length; channel++) {
        ComponentFluidPipeTank tank = tanks[channel];
        long amount = tank.storedAmount();
        if (amount > 0L) {
            FluidStack observed = tank.getFluidInTank(0).copy();
            if (!observed.isEmpty()) {
                this.thermalState.observeChannel(amount, fluidTemperatureKelvin(observed));
                if (leaksGas(observed) && PumpCoverHosts.current(level, owner)) {
                    int leaked = leakGasChannel(channel, org.gt6modern.neoforge.machine.EnderGarbageFluidPool.get(level),
                        () -> !owner.isRemoved() && owner.fluidPipeRuntime() == this
                            && PumpCoverHosts.current(level, owner));
                    if (leaked > 0) {
                        totalMoved += leaked;
                        gasLeakEffects(level, owner.getBlockPos());
                    }
                }
                // Source captures tFluid before either debit, including gas-emptied channels.
                if (leaksPlasma(observed) && PumpCoverHosts.current(level, owner)) {
                    int leaked = leakPlasmaChannel(channel, observed,
                        org.gt6modern.neoforge.machine.EnderGarbageFluidPool.get(level),
                        () -> !owner.isRemoved() && owner.fluidPipeRuntime() == this
                            && PumpCoverHosts.current(level, owner));
                    if (leaked >= 0) {
                        totalMoved += leaked;
                        gasLeakEffects(level, owner.getBlockPos());
                    }
                }
                if (leaksAcid(observed) && PumpCoverHosts.current(level, owner)) {
                    int leaked = leakAcidChannel(channel, observed,
                        org.gt6modern.neoforge.machine.EnderGarbageFluidPool.get(level),
                        () -> !owner.isRemoved() && owner.fluidPipeRuntime() == this
                            && PumpCoverHosts.current(level, owner));
                    if (leaked >= 0) {
                        totalMoved += leaked;
                        ChemicalPipeDamage.apply(level, owner.getBlockPos());
                        if (!PumpCoverHosts.current(level, owner)) return totalMoved;
                        if (random.applyAsInt(100) == 0) {
                            for (int remaining = 0; remaining < tanks.length; remaining++) {
                                if (tanks[remaining].storedAmount() > 0) {
                                    recoverRemovalRemainder(remaining,
                                        org.gt6modern.neoforge.machine.EnderGarbageFluidPool.get(level),
                                        () -> PumpCoverHosts.current(level, owner));
                                    if (tanks[remaining].storedAmount() > 0) return totalMoved;
                                }
                            }
                            if (PumpCoverHosts.current(level, owner)) level.removeBlock(owner.getBlockPos(), false);
                            return totalMoved;
                        }
                    }
                }
            }
        }
        // Source checks outside the occupied guard: empty channels retain the current prefix heat.
        if (thermalState.overheated(definition.maximumTemperature())) {
            for (Direction side : Direction.values()) igniteNeighbor(level, owner.getBlockPos().relative(side));
            if (!PumpCoverHosts.current(level, owner)) return totalMoved;
            if (random.applyAsInt(100) == 0) {
                for (int remaining = 0; remaining < tanks.length; remaining++) {
                    if (tanks[remaining].storedAmount() > 0) {
                        recoverRemovalRemainder(remaining,
                            org.gt6modern.neoforge.machine.EnderGarbageFluidPool.get(level),
                            () -> PumpCoverHosts.current(level, owner));
                        if (tanks[remaining].storedAmount() > 0) return totalMoved;
                    }
                }
                if (PumpCoverHosts.current(level, owner)) {
                    level.setBlock(owner.getBlockPos(), net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState(), 3);
                }
                return totalMoved;
            }
        }
        totalMoved += fillCauldrons(level, owner, channel);
        long sourceLong = tanks[channel].storedAmount();
        if (sourceLong > 0L) {
            totalMoved += flowChannel(level, owner, channel, sourceLong);
        }
        if (receivedFrom[channel] != 0) {
            receivedFrom[channel] = 0;
            changed.run();
        }
    }
    this.thermalState.endObservation(ToolThermalEnvironment.ambientKelvin(level, owner.getBlockPos()));
    return totalMoved;
}

/** Source IItemGT counterparts which can pass the neutral collision gate. */
static boolean ignitionProtected(net.minecraft.world.level.block.Block block) {
    if (block instanceof org.gt6modern.neoforge.block.SurfaceRockBlock
        || block instanceof org.gt6modern.neoforge.block.StoneLayerIndicatorRockBlock
        || block instanceof org.gt6modern.neoforge.block.NetherRackBlock
        || block instanceof org.gt6modern.neoforge.block.SurfaceStickBlock
        || block instanceof org.gt6modern.neoforge.block.SapBagBlock
        || block instanceof org.gt6modern.neoforge.machine.AdvancedButtonBlock
        || block instanceof org.gt6modern.neoforge.block.Gt6SaplingBlock
        || block instanceof org.gt6modern.neoforge.block.BedrockIndicatorFlowerBlock) return true;
    var registered = org.gt6modern.neoforge.registration.Gt6Blocks.surfaceWaterBlocks()
        .get(BuiltInRegistries.BLOCK.getKey(block));
    return registered != null && registered.get() == block;
}

/** WD.fire(..., false): flammable candidates precede source-owned protection. */
static boolean igniteNeighbor(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos) {
    var chunk = PumpCoverHosts.loadedChunk(level, pos);
    if (chunk == null || !level.getWorldBorder().isWithinBounds(pos)) return false;
    var state = chunk.getBlockState(pos);
    if (state.is(net.minecraft.world.level.block.Blocks.FIRE)
        || state.is(net.minecraft.world.level.block.Blocks.SOUL_FIRE)
        || state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)) return false;
    if (!(state.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock)
        && !state.getCollisionShape(CatalogTransportBlockEntity.loadedSignalView(level), pos).isEmpty()) return false;
    if (!state.isFlammable(level, pos, Direction.UP) && ignitionProtected(state.getBlock())) return false;
    return level.setBlock(pos, net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState(), 3);
}

private long transferSlices(net.minecraft.server.level.ServerLevel level, CatalogTransportBlockEntity owner, int channel, Direction side, long amountLong, boolean removing) {
    if (amountLong <= 0L) {
        return 0L;
    }
    ComponentFluidPipeTank tank = tanks[channel];
    long movedTotal = 0L;
    long remaining = amountLong;
    try (ComponentFluidPipeTank.TransferSession session = tank.openTransfer(
        () -> isAvailable()
            && !owner.isRemoved()
            && CatalogItemPipeRuntime.loadedChunk(level, owner.getBlockPos()) != null
            && CatalogItemPipeRuntime.loadedChunk(level, owner.getBlockPos())
                .getBlockEntities().get(owner.getBlockPos()) == owner
            && sideAllowsDrain(side, tank.getFluidInTank(0)))) {
        while (remaining > 0L) {
            if (!isAvailable() || owner.isRemoved() || !sideAllowsDrain(side, tank.getFluidInTank(0))) {
                break;
            }
            // Pressure was validated during planning; per-slice validation checks only live room and identity.
            LoadedTarget live = loadedTarget(level, owner, side, tank.getFluidInTank(0), tank.storedAmount(), true);
            if (live == null) break;
            var ownChunk = CatalogItemPipeRuntime.loadedChunk(level, owner.getBlockPos());
            if (ownChunk == null || ownChunk.getBlockEntities().get(owner.getBlockPos()) != owner) break;
            if (live == null) {
                break;
            }
            int slice = (int) Math.min(Integer.MAX_VALUE, remaining);
            int moved = org.gt6modern.neoforge.fluid.TransactionalFluidTransfer.move(session, live.handler(), slice);
            if (moved <= 0) {
                break;
            }
            remaining -= moved;
            movedTotal += moved;
            this.transferredAmount += moved;
            if (moved < slice) {
                break;
            }
        }
    }
    return movedTotal;
}

private java.util.List<LoadedTarget> collectTargets(net.minecraft.server.level.ServerLevel level,
                                                    CatalogTransportBlockEntity owner,
                                                    int channel,
                                                    FluidStack sourceStack,
                                                    boolean removing) {
    java.util.List<LoadedTarget> result = new java.util.ArrayList<>(DIRECTION_COUNT);
    if (sourceStack == null || sourceStack.isEmpty()) {
        return result;
    }
    net.minecraft.core.BlockPos origin = owner.getBlockPos();
    int channelMask = 1 << channel;
    int receivedMask = receivedFrom[channel];
    long sourceLong = tanks[channel].storedAmount();
    for (Direction side : Direction.values()) {
        int sideIndex = side.get3DDataValue();
        int bit = 1 << sideIndex;
        if (!removing && (receivedMask & bit) != 0) {
            continue;
        }
        if (!sideAllowsDrain(side, sourceStack)) {
            continue;
        }
        LoadedTarget probe = loadedTarget(level, owner, side, sourceStack, sourceLong, removing);
        if (probe != null) {
            result.add(probe);
        }
    }
    return result;
}

private static long[] probeTypedPipe(IFluidHandler handler, FluidStack sourceStack, long sourceLong, boolean removing) {
    {
        int tanks = handler.getTanks();
        for (int i = 0; i < tanks; i++) {
            FluidStack existing = handler.getFluidInTank(i);
            boolean match = existing != null
                    && !existing.isEmpty()
                    && FluidStack.isSameFluidSameComponents(existing, sourceStack);
            FluidStack probe;
            if (match) {
                long existingAmount = existing.getAmount();
                if (!removing && existingAmount >= sourceLong) {
                    return null;
                }
                long room = (long) handler.getTankCapacity(i) - existingAmount;
                if (room <= 0L) {
                    return null;
                }
                probe = sourceStack.copyWithAmount((int) Math.min(Integer.MAX_VALUE, room));
            } else if (existing == null || existing.isEmpty()) {
                int cap = handler.getTankCapacity(i);
                if (cap <= 0) {
                    continue;
                }
                probe = sourceStack.copyWithAmount(Math.min(Integer.MAX_VALUE, cap));
            } else {
                continue;
            }
            int sim = handler.fill(probe, IFluidHandler.FluidAction.SIMULATE);
            if (sim > 0) {
                long stored = match ? existing.getAmount() : 0L;
                long capacity = handler.getTankCapacity(i);
                return new long[]{stored, capacity};
            }
        }
    }
    return null;
}

private static long acceptedAgainst(IFluidHandler handler, FluidStack sourceStack) {
    FluidStack probe = sourceStack.copyWithAmount(sourceStack.getAmount());
    int accepted = handler.fill(probe, IFluidHandler.FluidAction.SIMULATE);
    if (accepted <= 0) {
        return 0L;
    }
    return accepted;
}

long flushOnRemoval(net.minecraft.server.level.ServerLevel level, CatalogTransportBlockEntity owner) {
    if (level == null || owner == null || !isAvailable() || owner.fluidPipeRuntime() != this
            || !PumpCoverHosts.current(level, owner)) {
        return 0L;
    }
    long recoveredTotal = 0L;
    for (int channel = 0; channel < tanks.length; channel++) {
        long sourceLong = tanks[channel].storedAmount();
        if (sourceLong > 0L) {
            FluidStack sourceStack = tanks[channel].getFluidInTank(0);
            if (sourceStack != null && !sourceStack.isEmpty()) {
                java.util.List<LoadedTarget> targets = collectTargets(level, owner, channel, sourceStack, true);
                ComponentFluidPipeTank tank = tanks[channel];
                for (LoadedTarget target : targets) {
                    long remaining = tank.storedAmount();
                    if (remaining <= 0L) {
                        break;
                    }
                    long moved = transferSlices(level, owner, channel, target.side(), remaining, true);
                    if (moved <= 0L) {
                        continue;
                    }
                }
            }
            long remainder = tanks[channel].storedAmount();
            if (remainder > 0L) {
                recoveredTotal += recoverRemovalRemainder(channel,
                    org.gt6modern.neoforge.machine.EnderGarbageFluidPool.get(level),
                    () -> PumpCoverHosts.current(level, owner));
            }
        }
        if (receivedFrom[channel] != 0) {
            receivedFrom[channel] = 0;
        }
    }
    changed.run();
    return recoveredTotal;
}

/** Recover only the remaining channel contents; rejection restores this helper's debit. */
long recoverRemovalRemainder(int channel, org.gt6modern.neoforge.machine.EnderGarbageFluidPool pool,
                             BooleanSupplier current) {
    ComponentFluidPipeTank tank = tanks[channel];
    if (!isAvailable() || !current.getAsBoolean() || tank.storedAmount() <= 0) return 0;
    long recovered = 0;
    try (var session = tank.openTransfer(() -> isAvailable() && current.getAsBoolean() && tanks[channel] == tank)) {
        while (tank.storedAmount() > 0) {
            FluidStack debit = session.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
            if (debit.isEmpty()) break;
            boolean committed = false;
            try {
                if (!isAvailable() || !current.getAsBoolean() || tanks[channel] != tank) break;
                committed = pool.deposit(debit, debit.getAmount()) == debit.getAmount();
                if (!committed) break;
                recovered += debit.getAmount();
            } finally {
                if (!committed) session.restoreExactly(debit);
            }
        }
    }
    return recovered;
}

private long flowChannel(net.minecraft.server.level.ServerLevel level, CatalogTransportBlockEntity owner, int channel, long sourceLong) {
    var stack = tanks[channel].getFluidInTank(0);
    java.util.List<LoadedTarget> targets = collectTargets(level, owner, channel, stack, false);
    java.util.List<org.gt6modern.core.transport.FluidPipeFlowTarget> snapshots = new java.util.ArrayList<>(targets.size());
    for (int i = 0; i < targets.size(); i++) {
        LoadedTarget t = targets.get(i);
        snapshots.add(new org.gt6modern.core.transport.FluidPipeFlowTarget(i, t.pipe(), t.stored(), t.capacity()));
    }
    org.gt6modern.core.transport.FluidPipeFlowPlan plan = org.gt6modern.core.transport.FluidPipeFlow.plan(sourceLong, tanks[channel].capacity(), Math.max(1L, tanks[channel].capacity() / 2), snapshots);
    long movedTotal = 0L;
    for (org.gt6modern.core.transport.FluidPipeFlowAllocation a : plan.allocations()) {
        movedTotal += transferSlices(level, owner, channel, targets.get(a.targetIndex()).side(), a.amountMb(), false);
    }
    return movedTotal;
}

static IFluidHandler loadedFluidEndpoint(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, Direction side) {
    net.minecraft.world.level.chunk.LevelChunk chunk = CatalogItemPipeRuntime.loadedChunk(level, pos);
    if (chunk == null) return null;
    net.minecraft.world.level.block.state.BlockState state = chunk.getBlockState(pos);
    net.minecraft.world.level.block.entity.BlockEntity be = chunk.getBlockEntities().get(pos);
    if (be != null && be.isRemoved()) return null;
    if (state.hasBlockEntity() && be == null) return null;
    return level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, pos, state, be, side);
}

private LoadedTarget loadedTarget(net.minecraft.server.level.ServerLevel level, CatalogTransportBlockEntity owner, Direction side, FluidStack sourceStack, long sourceLong, boolean removing) {
    net.minecraft.world.level.chunk.LevelChunk chunk = CatalogItemPipeRuntime.loadedChunk(level, owner.getBlockPos().relative(side));
    if (chunk == null) {
        return null;
    }
    net.minecraft.core.BlockPos pos = owner.getBlockPos().relative(side);
    net.minecraft.world.level.block.entity.BlockEntity be = chunk.getBlockEntities().get(pos);
    if (be != null && be.isRemoved()) {
        return null;
    }
    if (be == null) {
        if (chunk.getBlockState(pos).hasBlockEntity()) {
            return null;
        }
    }
    if (be instanceof TransportNodeHost) {
        TransportNodeHost node = (TransportNodeHost) be;
        if (!(owner.canConnectTransport(side, node) && node.canConnectTransport(side.getOpposite(), owner))) {
            return null;
        }
    }
    net.minecraft.world.level.block.state.BlockState state = chunk.getBlockState(pos);
    if (state.is(net.minecraft.world.level.block.Blocks.CAULDRON) || state.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON)) {
        return null;
    }
    IFluidHandler handler = loadedFluidEndpoint(level, pos, side.getOpposite());
    if (handler == null) {
        return null;
    }
    if (be instanceof CatalogTransportBlockEntity) {
        CatalogTransportBlockEntity catalog = (CatalogTransportBlockEntity) be;
        CatalogFluidPipeRuntime runtime = catalog.fluidPipeRuntime();
        if (runtime == null) {
            return null;
        }
        int index = runtime.fillableChannel(sourceStack);
        if (index < 0) {
            return null;
        }
        long stored = runtime.storedAmount(index);
        long capacity = runtime.channel(index).capacity();
        if (stored >= capacity) {
            return null;
        }
        if (!removing && stored >= sourceLong) {
            return null;
        }
        if (handler.fill(sourceStack, IFluidHandler.FluidAction.SIMULATE) <= 0) {
            return null;
        }
        return new LoadedTarget(handler, true, stored, capacity, side);
    }
    if (be instanceof BronzeFluidPipeBlockEntity) {
        long[] probe = probeTypedPipe(handler, sourceStack, sourceLong, removing);
        if (probe == null) {
            return null;
        }
        return new LoadedTarget(handler, true, probe[0], probe[1], side);
    }
    if (be instanceof TransportNodeHost) {
        return null;
    }
    long accepted = acceptedAgainst(handler, sourceStack);
    if (accepted <= 0L) {
        return null;
    }
    if (accepted == Integer.MAX_VALUE) {
        accepted = this.definition.capacity();
    }
    return new LoadedTarget(handler, false, 0L, accepted, side);
}

    private long fillCauldrons(
        net.minecraft.server.level.ServerLevel level,
        CatalogTransportBlockEntity owner,
        int channel
    ) {
        if (channel < 0 || channel >= tanks.length) return 0L;
        if (definition.capacity() < 334) return 0L;
        FluidStack stack = tanks[channel].getFluidInTank(0);
        if (stack.isEmpty()) return 0L;
        FluidStack defaultWater =
            new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1);
        if (!FluidStack.isSameFluidSameComponents(stack, defaultWater)) return 0L;

        long moved = 0L;
        net.minecraft.core.BlockPos ownerPos = owner.getBlockPos();
        for (net.minecraft.core.Direction direction :
                net.minecraft.core.Direction.values()) {
            net.minecraft.core.BlockPos pos = ownerPos.relative(direction);
            if (CatalogItemPipeRuntime.loadedChunk(level, pos) == null) continue;
            if (!sideAllowsDrain(direction, stack)) continue;
            if (!isAvailable()) continue;
            if (owner.isRemoved()) break;
            net.minecraft.world.level.chunk.LevelChunk ownerChunk =
                CatalogItemPipeRuntime.loadedChunk(level, ownerPos);
            if (ownerChunk == null) break;
            if (ownerChunk.getBlockEntities().get(ownerPos) != owner) break;

            net.minecraft.world.level.block.state.BlockState state = CatalogItemPipeRuntime.loadedChunk(level, pos).getBlockState(pos);
            int currentLevel;
            if (state.is(net.minecraft.world.level.block.Blocks.CAULDRON)) {
                currentLevel = 0;
            } else if (state.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON)) {
                currentLevel = state.getValue(
                    net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL
                );
            } else {
                continue;
            }

            java.util.Optional<org.gt6modern.core.machine.FluidTapCauldronPlan> plan =
                org.gt6modern.core.machine.FluidTapCauldronPlan.forWater(
                    currentLevel, tanks[channel].storedAmount()
                );
            if (plan.isEmpty()) continue;

            net.minecraft.world.level.block.state.BlockState before = state;
            try (ComponentFluidPipeTank.TransferSession session =
                     tanks[channel].openTransfer()) {
                boolean ok = org.gt6modern.neoforge.machine.FluidTapBlock.transferToCauldron(
                    session,
                    stack,
                    plan.get(),
                    before,
                    new org.gt6modern.neoforge.machine.FluidTapBlock.CauldronWorldAccess() {
                        @Override
                        public net.minecraft.world.level.block.state.BlockState current() {
                            if (CatalogItemPipeRuntime.loadedChunk(level, pos) == null) {
                                return net.minecraft.world.level.block.Blocks.AIR
                                    .defaultBlockState();
                            }
                            return CatalogItemPipeRuntime.loadedChunk(level, pos).getBlockState(pos);
                        }

                        @Override
                        public boolean set(net.minecraft.world.level.block.state.BlockState s) {
                            if (CatalogItemPipeRuntime.loadedChunk(level, pos) == null) return false;
                            return level.setBlock(
                                pos, s, net.minecraft.world.level.block.Block.UPDATE_ALL
                            );
                        }
                    }
                );
                if (ok) moved += plan.get().drainMb();
            }
        }
        return moved;
    }

    private final class PipeFluidHandler implements IFluidHandler {

        private final @Nullable Direction side;

        PipeFluidHandler(@Nullable Direction side) {
            this.side = side;
        }

        @Override
        public int getTanks() {
            return tanks.length;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            if (tank < 0 || tank >= tanks.length) {
                return FluidStack.EMPTY;
            }
            return tanks[tank].getFluidInTank(0).copy();
        }

        @Override
        public int getTankCapacity(int tank) {
            if (tank < 0 || tank >= tanks.length) {
                return 0;
            }
            return (int) Math.min(Integer.MAX_VALUE, tanks[tank].capacity());
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            if (tank < 0 || tank >= tanks.length) {
                return false;
            }
            if (!isAvailable()) {
                return false;
            }
            int target = fillableChannel(stack);
            return target == tank && sideAllowsFill(side, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource == null || resource.isEmpty()) {
                return 0;
            }
            if (!isAvailable()) {
                return 0;
            }
            int target = fillableChannel(resource);
            if (target < 0) {
                return 0;
            }
            if (!sideAllowsFill(side, resource)) {
                return 0;
            }
            int accepted = tanks[target].fill(resource, action);
            if (accepted > 0 && action == FluidAction.EXECUTE) {
                if (side != null) {
                    receivedFrom[target] |= (1 << side.get3DDataValue());
                }
            }
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource == null || resource.isEmpty()) {
                return FluidStack.EMPTY;
            }
            if (!isAvailable()) {
                return FluidStack.EMPTY;
            }
            for (int i = 0; i < tanks.length; i++) {
                FluidStack existing = tanks[i].getFluidInTank(0);
                if (existing.isEmpty()) {
                    continue;
                }
                if (!FluidStack.isSameFluidSameComponents(existing, resource)) {
                    continue;
                }
                if (!sideAllowsDrain(side, tanks[i].getFluidInTank(0))) {
                    continue;
                }
                return tanks[i].drain(resource, action);
            }
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0) {
                return FluidStack.EMPTY;
            }
            if (!isAvailable()) {
                return FluidStack.EMPTY;
            }
            for (int i = 0; i < tanks.length; i++) {
                if (tanks[i].storedAmount() <= 0) {
                    continue;
                }
                if (!sideAllowsDrain(side, tanks[i].getFluidInTank(0))) {
                    continue;
                }
                FluidStack drained = tanks[i].drain(maxDrain, action);
                if (!drained.isEmpty()) {
                    return drained;
                }
            }
            return FluidStack.EMPTY;
        }
    }
}

