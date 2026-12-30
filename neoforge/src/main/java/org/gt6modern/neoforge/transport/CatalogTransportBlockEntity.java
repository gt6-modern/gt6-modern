// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.energy.EnergyConductionResult;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.NativeTransportRuntime;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportFamilyId;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.core.transport.TransportMediumProperties;
import org.gt6modern.core.transport.TransportReservation;
import org.gt6modern.core.transport.TransportType;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

import java.util.Optional;

/** Persistent server-authoritative node for every data-driven transport definition. */
public final class CatalogTransportBlockEntity extends BlockEntity
        implements TypedTransportNodeHost, SideAttachmentHost, Gt6TransportHandler {
    private static final int PERSISTENCE_SCHEMA_VERSION = 1;
    private static final String TRANSPORT_DATA = "gt6modern_transport";
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String LEGACY_ID = "legacy_id";
    private static final String REDSTONE_SIGNAL = "redstone_signal";
    private static final String REDSTONE_WIRE_DATA = "gt6modern_redstone_wire";
    private static final String ATTACHMENTS = "gt6modern_attachments";
    private static final String ATTACHMENT_VISUALS = "gt6modern_attachment_visuals";
    private static final String ITEM_PIPE_DATA = "gt6modern_catalog_item_pipe";
    private static final String ITEM_PIPE_SIDES = "gt6modern_catalog_item_sides";
    private static final String FLUID_PIPE_DATA = "gt6modern_catalog_fluid_pipe";
    private static final String DISABLED_INPUTS = "disabled_inputs";
    private static final String DISABLED_OUTPUTS = "disabled_outputs";

    private static final String AXLE_DATA = "gt6modern_axle";
    private static final String AXLE_QUARANTINE = "gt6modern_axle_quarantined";
    private CompoundTag unreadableAxleSnapshot;
    public boolean hasUnreadableAxleState() { return unreadableAxleSnapshot != null; }

    private CompoundTag unreadablePressureValveSnapshot;
    private boolean omitEmptyPressureValveForgeData;
    private long observedServerTicks;
    private boolean drainBlockUpdate;
    public void requestDrainBlockUpdate() { drainBlockUpdate = true; }
    public boolean takeDrainBlockUpdate() { boolean pending = drainBlockUpdate; drainBlockUpdate = false; return pending; }
    private void markDrainCommitted() {
        if (!(getLevel() instanceof net.minecraft.server.level.ServerLevel server)) return;
        var chunk = org.gt6modern.neoforge.attachment.PumpCoverHosts.loadedChunk(server, getBlockPos());
        if (chunk != null && !isRemoved() && chunk.getBlockEntities().get(getBlockPos()) == this)
            chunk.setUnsaved(true); // Neither comparator recursion nor arbitrary neighbor callbacks.
    }
    public org.gt6modern.neoforge.attachment.DrainCoverHosts.OwnedCredit openDrainTarget(Direction coverFace, Direction inputSide) {
        if (inputSide != null && inputSide != coverFace) return null;
        return fluidPipe == null ? null : fluidPipe.drainTarget(inputSide,
            () -> org.gt6modern.neoforge.attachment.DrainCoverHosts.active(this, coverFace), this::markDrainCommitted);
    }

    public long observedServerTicks() { return observedServerTicks; }
    private boolean omitEmptyRetrieverForgeData;
    private CompoundTag unreadableRetrieverSnapshot;
    public boolean hasUnreadableRetrieverSnapshot() { return unreadableRetrieverSnapshot != null; }

    private final TransportCatalogEntry definition;
    private final NativeTransportRuntime runtime;
    private final TransportType transportType;
    private final SideAttachmentComponent attachments = new SideAttachmentComponent(
        Gt6Attachments.REGISTRY, this::attachmentChanged
    );
    private final CatalogItemPipeRuntime itemPipe;
    private final CatalogFluidPipeRuntime fluidPipe;
    private final CatalogFluidPipeFoam foam;
    public CatalogFluidPipeFoam foam() { return foam; }
    private final CatalogAxleRuntime axle;
    private final CatalogEnergyWireRuntime energyWire;
    private final CatalogLaserWireRuntime laserWire;
    private final CatalogRedstoneRuntime redstoneWire;

    public CatalogTransportBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.CATALOG_TRANSPORT.get(), pos, state);
        if (!(state.getBlock() instanceof CatalogTransportBlock block)) {
            throw new IllegalArgumentException("Catalog transport entity requires its catalog block");
        }
        definition = block.definition();
        runtime = new NativeTransportRuntime(definition);
        foam = definition.kind() == TransportKind.FLUID_PIPE ? new CatalogFluidPipeFoam(this) : null;
        transportType = new TransportType(
            definition.id(), family(definition.kind()), definition.materialId()
        );
        itemPipe = definition.kind() == TransportKind.ITEM_PIPE
            ? new CatalogItemPipeRuntime(
                definition, attachments, this::setChanged, () -> isRemoved() || hasUnreadableRetrieverSnapshot()
                    || getLevel() instanceof net.minecraft.server.level.ServerLevel server
                        && !org.gt6modern.neoforge.attachment.ConveyorCoverHosts.current(server, this)
            )
            : null;
        fluidPipe = definition.kind() == TransportKind.FLUID_PIPE
            ? new CatalogFluidPipeRuntime(
                definition, attachments, this::setChanged, () -> isRemoved() || hasUnreadableRetrieverSnapshot() || hasUnreadablePressureValveState()
                    || (hasPressureValveConnectionState() || org.gt6modern.neoforge.attachment.DrainCoverHosts.hasDrain(this))
                        && getLevel() instanceof net.minecraft.server.level.ServerLevel server
                        && !org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, this)
            )
            : null;
        axle = definition.kind() == TransportKind.ROTATIONAL_AXLE ? new CatalogAxleRuntime(this) : null;
        energyWire = CatalogEnergyWireRuntime.supports(definition.kind())
            ? new CatalogEnergyWireRuntime(this)
            : null;
        laserWire = definition.kind() == TransportKind.LASER_WIRE
            ? new CatalogLaserWireRuntime(this)
            : null;
        redstoneWire = definition.kind() == TransportKind.REDSTONE_WIRE
            ? new CatalogRedstoneRuntime(this)
            : null;
    }

    @Override public TransportCatalogEntry definition() { return definition; }
    @Override public TransportType transportType() { return transportType; }
    @Override public SideAttachmentComponent attachments() { return attachments; }
    public Gt6TransportHandler transportHandler(Direction side) { return this; }

    @Override public int attachmentMode() {
        if (redstoneWire == null) {
            throw new UnsupportedOperationException("No redstone wire attachment present");
        }
        return redstoneWire.mode();
    }

    @Override public void setAttachmentMode(int mode) {
        if (redstoneWire == null) {
            throw new UnsupportedOperationException("No redstone wire attachment present");
        }
        redstoneWire.setMode(mode);
    }

    public net.neoforged.neoforge.items.IItemHandler conveyorSource(Direction side) {
        return itemPipe == null ? null : itemPipe.conveyorSource(side);
    }

    public net.neoforged.neoforge.items.IItemHandler itemHandler(Direction side) {
        return itemPipe == null ? null : itemPipe.itemHandler(side);
    }

    CatalogItemPipeRuntime itemPipeRuntime() { return itemPipe; }

    public boolean hasUnreadablePressureValveState() { return unreadablePressureValveSnapshot != null
        || fluidPipe != null && fluidPipe.hasUnreadablePressureValveState(); }
    public boolean pressureValveDisconnected(Direction side) { return fluidPipe != null && fluidPipe.pressureValveDisconnected(side); }
    public boolean pressureValveFaceOpen(Direction side) { return !hasUnreadablePressureValveState() && !pressureValveDisconnected(side); }
    public boolean setPressureValveDisconnected(Direction side, boolean disconnected) {
        if (fluidPipe == null || !(getLevel() instanceof net.minecraft.server.level.ServerLevel server)
                || !org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, this)) return false;
        if (!fluidPipe.setPressureValveDisconnected(side, disconnected)) return false;
        pressureValveConnectionChanged(); return true;
    }
    public org.gt6modern.neoforge.attachment.PressureValveOwnedSource openPressureValveSource(Direction side) {
        return fluidPipe == null ? null : fluidPipe.pressureValveSource(() ->
            getLevel() instanceof net.minecraft.server.level.ServerLevel server
            && org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, this)
            && org.gt6modern.neoforge.attachment.PressureValveCoverHosts.hasValve(this, side));
    }

    public org.gt6modern.neoforge.machine.FluidTapTransactionalSource pumpSource(Direction side) {
        return fluidPipe == null ? null : fluidPipe.pumpSource(side, () -> getLevel() instanceof net.minecraft.server.level.ServerLevel server
            && org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, this));
    }

    public net.neoforged.neoforge.fluids.capability.IFluidHandler fluidHandler(Direction side) {
        return fluidPipe == null ? null : fluidPipe.fluidHandler(side);
    }

    CatalogFluidPipeRuntime fluidPipeRuntime() { return fluidPipe; }

    /**
     * Raw pipe pressure reading, in the pipe's own unit. Empty when this node
     * is not a fluid pipe. No scaling is applied; the sensor owns the divisor.
     */
    public Optional<SensorReading> pressureReading() {
        return fluidPipe == null ? Optional.empty() : Optional.of(fluidPipe.pressureReading());
    }

    /**
     * Projected item-pipe progress for the current item transport window
     * containing {@code gameTime}. Empty when this node is not an item pipe.
     * Delegates to the package-private provider without publishing or mutating
     * any state; the sensor owns all kind/removal gating and time selection.
     */
    public Optional<SensorReading> itemPipeProgressReading(long gameTime) {
        return itemPipe == null ? Optional.empty() : Optional.of(itemPipe.progressReading(gameTime));
    }

    /**
     * Raw persisted fluid-pipe progress reading, in the pipe's own outgoing
     * counter epoch (never the pressure divisor and never normalized to the
     * projected item window). Empty when this node is not a fluid pipe. No
     * mutable publication.
     */
    public Optional<SensorReading> fluidPipeProgressReading() {
        return fluidPipe == null ? Optional.empty() : Optional.of(fluidPipe.progressReading());
    }

    /**
     * Raw retained fluid-pipe temperature reading in Kelvin. Empty when this
     * node is not a fluid pipe.
     */
    public Optional<SensorReading> fluidPipeTemperatureReading() {
        return fluidPipe == null ? Optional.empty() : Optional.of(fluidPipe.temperatureReading());
    }

    public CatalogAxleRuntime axleRuntime() { return axle; }

    /** Raw committed prior-host-tick RU units; querying never advances accounting. */
    public Optional<SensorReading> axleRotationReading() {
        return axle == null || hasUnreadableAxleState() ? Optional.empty() : Optional.of(axle.reading());
    }

    public CatalogEnergyWireRuntime energyRuntime() { return energyWire; }

    public CatalogLaserWireRuntime laserRuntime() { return laserWire; }

    public CatalogRedstoneRuntime redstoneRuntime() { return redstoneWire; }

    public static net.minecraft.world.level.SignalGetter loadedSignalView(Level level) {
        return new LoadedSignalView(level);
    }

    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        if (axle != null) return axle.handler(side);
        if (energyWire != null) return energyWire.handler(side);
        if (laserWire != null) return laserWire.handler(side);
        return null;
    }

    @Override
    public boolean supportsAttachment(AttachmentHostRequirement requirement) {
        if (SideAttachmentHost.super.supportsAttachment(requirement)) return true;
        return switch (requirement) {
            case FLUID -> definition.kind() == TransportKind.FLUID_PIPE;
            case ITEM -> definition.kind() == TransportKind.ITEM_PIPE;
            case ITEM_PIPE -> definition.kind() == TransportKind.ITEM_PIPE;
            case LOGISTICS -> definition.kind() == TransportKind.LOGISTICS_WIRE;
            case REDSTONE_WIRE -> definition.kind() == TransportKind.REDSTONE_WIRE;
            case SWITCHABLE_MODE -> definition.kind() == TransportKind.REDSTONE_WIRE;
            default -> false;
        };
    }

    @Override
    public boolean canConnectTransport(Direction side, TransportNodeHost neighbor) {
        if (hasUnreadableAxleState() || hasUnreadableRetrieverSnapshot() || side == null || !pressureValveFaceOpen(side)) {
            return false;
        }
        if (definition.kind() == TransportKind.ITEM_PIPE
            && !(neighbor instanceof CatalogTransportBlockEntity)) {
            return false;
        }
        if (axle != null && !axle.allows(side)) return false;
        return !(org.gt6modern.neoforge.attachment.PressureValveCoverHosts.hasValve(this, side)
                && neighbor instanceof BlockEntity be && org.gt6modern.neoforge.attachment.PumpCoverHosts.isFluidPipe(be))
            && attachments.accessPolicy(AttachmentDirections.attachmentSide(side)).allowsConnection()
            && TypedTransportNodeHost.super.canConnectTransport(side, neighbor);
    }

    @Override public TransportReservation reserve(long offeredUnits, boolean simulate) {
        return runtime.reserve(offeredUnits, simulate);
    }
    @Override public boolean accepts(TransportMediumProperties medium) {
        return runtime.accepts(medium);
    }
    @Override public EnergyConductionResult transferEnergy(EnergyPacket packet, boolean simulate) {
        return runtime.transferEnergy(packet, simulate);
    }
    @Override public int redstoneSignal() {
        return redstoneWire == null ? runtime.redstoneSignal() : redstoneWire.visualSignal();
    }

    /**
     * Compatibility snapshot setter: restores an externally observed redstone level
     * without changing the wire's ongoing mode. Use {@link
     * org.gt6modern.neoforge.transport.CatalogRedstoneRuntime#setMode} to drive the
     * explicit runtime mode.
     */
    @Override public void setRedstoneSignal(int signal) {
        int before = redstoneSignal();
        if (redstoneWire != null) {
            redstoneWire.restoreLegacySignal(signal);
        } else {
            runtime.setRedstoneSignal(signal);
        }
        if (before != redstoneSignal()) attachmentChanged();
    }

    public static void serverTick(
        Level level, BlockPos pos, BlockState state, CatalogTransportBlockEntity entity
    ) {
        if (entity.hasUnreadableAxleState() || entity.hasUnreadableRetrieverSnapshot() || entity.hasUnreadablePressureValveState()) return;
        entity.observedServerTicks++;
        if (entity.foam != null) entity.foam.tick();
        if (entity.axle != null) entity.axle.tick();
        // beginTick() resets the compatibility reserve/energy layer only; it is not real
        // item accounting for the item pipe runtime.
        entity.runtime.beginTick();
        if (entity.fluidPipe != null) entity.attachments.normalizePumpPipe();
        entity.refreshAttachmentControl(level);
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            org.gt6modern.neoforge.attachment.ConveyorCoverRuntime.tick(server, entity);
            org.gt6modern.neoforge.attachment.RobotArmCoverRuntime.tick(server, entity);
            org.gt6modern.neoforge.attachment.RetrieverCoverRuntime.tick(server, entity);
            org.gt6modern.neoforge.attachment.PumpCoverRuntime.tick(server, entity);
            org.gt6modern.neoforge.attachment.VentCoverRuntime.tick(server, entity);
            org.gt6modern.neoforge.attachment.DrainCoverRuntime.tick(server, entity);
        }
        if (entity.redstoneWire != null
                && level instanceof net.minecraft.server.level.ServerLevel) {
            entity.dispatchSelectorEvent(
                org.gt6modern.core.attachment.SelectorAttachmentLogic.Event.PRE_TICK, level
            );
        }
        if (entity.energyWire != null) {
            entity.energyWire.tickServer(level);
        }
        if (entity.laserWire != null) {
            entity.laserWire.tickServer(level);
        }
        if (entity.redstoneWire != null) {
            entity.redstoneWire.tickServer(level);
        }
        if (entity.itemPipe != null && level instanceof net.minecraft.server.level.ServerLevel server) {
            entity.itemPipe.tickServer(server, entity);
        }
        if (entity.fluidPipe != null && level instanceof net.minecraft.server.level.ServerLevel server) {
            entity.fluidPipe.tickServer(server, entity);
            org.gt6modern.neoforge.attachment.PressureValveCoverRuntime.tick(server, entity);
        }
        if (entity.redstoneWire != null
                && level instanceof net.minecraft.server.level.ServerLevel) {
            entity.dispatchSelectorEvent(
                org.gt6modern.core.attachment.SelectorAttachmentLogic.Event.POST_TICK, level
            );
        }
    }

    void refreshAttachmentControl(Level actualLevel) {
        if (actualLevel == null) return;
        LoadedSignalView view = new LoadedSignalView(actualLevel);
        attachments.refreshHostState(side -> {
            Direction direction = AttachmentDirections.direction(side);
            return view.getSignal(getBlockPos().relative(direction), direction);
        });
    }

    @Override public void onLoad() {
        super.onLoad();
        Level actualLevel = getLevel();
        if (axle != null && actualLevel != null && !actualLevel.isClientSide) axle.projectConnections();
        if (actualLevel == null || actualLevel.isClientSide || redstoneWire == null) {
            return;
        }
        refreshAttachmentControl(actualLevel);
        dispatchSelectorEvent(
            org.gt6modern.core.attachment.SelectorAttachmentLogic.Event.LOADED, actualLevel
        );
    }

    private int incomingSignal(Level actualLevel, Direction direction) {
        return loadedSignalView(actualLevel).getSignal(getBlockPos().relative(direction), direction);
    }

    void dispatchSelectorEvent(
        org.gt6modern.core.attachment.SelectorAttachmentLogic.Event event, Level actualLevel
    ) {
        attachments.consumeSelectorRemoval(this);
        attachments.selectorEvent(event, this, side -> incomingSignal(
            actualLevel, AttachmentDirections.direction(side)
        ));
    }

    /**
     * Bounded vanilla + built-in GT6 host scope: reads only already-loaded chunks via
     * {@link CatalogItemPipeRuntime#loadedChunk} so observation cannot retain chunks. All
     * BlockGetter reads are served from the bounded view; built-in GT6 host signal callbacks
     * read committed fields through that view. Not a guarantee for arbitrary mod callbacks.
     */
    private static final class LoadedSignalView implements net.minecraft.world.level.SignalGetter {
        private final Level sourceLevel;

        private LoadedSignalView(Level sourceLevel) {
            this.sourceLevel = sourceLevel;
        }

        private net.minecraft.world.level.chunk.LevelChunk chunk(BlockPos pos) {
            return CatalogItemPipeRuntime.loadedChunk(sourceLevel, pos);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            net.minecraft.world.level.chunk.LevelChunk chunk = chunk(pos);
            return chunk != null ? chunk.getBlockState(pos) : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            net.minecraft.world.level.chunk.LevelChunk chunk = chunk(pos);
            if (chunk == null) return null;
            BlockEntity be = chunk.getBlockEntities().get(pos);
            return be != null && be.isRemoved() ? null : be;
        }

        @Override
        public net.minecraft.world.level.material.FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public int getHeight() {
            return sourceLevel.getHeight();
        }

        @Override
        public int getMinBuildHeight() {
            return sourceLevel.getMinBuildHeight();
        }

        private int coverWeakSignal(BlockPos pos, Direction direction, SideAttachmentHost host) {
            org.gt6modern.core.attachment.SideAttachment attachment = host.attachments()
                .attachment(AttachmentDirections.attachmentSide(direction.getOpposite()))
                .orElse(null);
            return attachment != null
                && org.gt6modern.core.attachment.covers.RedstoneEmitterCoverBehavior.ID.equals(attachment.id())
                ? Gt6Attachments.REDSTONE_EMITTER.weakSignal(attachment) : 0;
        }

        private int coverStrongSignal(BlockPos pos, Direction direction, SideAttachmentHost host) {
            org.gt6modern.core.attachment.SideAttachment attachment = host.attachments()
                .attachment(AttachmentDirections.attachmentSide(direction.getOpposite()))
                .orElse(null);
            return attachment != null
                && org.gt6modern.core.attachment.covers.RedstoneEmitterCoverBehavior.ID.equals(attachment.id())
                ? Gt6Attachments.REDSTONE_EMITTER.strongSignal(attachment) : 0;
        }

        @Override
        public int getDirectSignal(BlockPos pos, Direction direction) {
            if (chunk(pos) == null) return 0;
            BlockState state = getBlockState(pos);
            BlockEntity be = getBlockEntity(pos);
            int cover = be instanceof SideAttachmentHost host ? coverStrongSignal(pos, direction, host) : 0;
            if (be instanceof CatalogTransportBlockEntity) return Math.max(state.getDirectSignal(this, pos, direction), cover);
            if (cover > 0) return cover;
            return state.getDirectSignal(this, pos, direction);
        }

        @Override
        public int getSignal(BlockPos pos, Direction direction) {
            if (chunk(pos) == null) return 0;
            BlockState state = getBlockState(pos);
            BlockEntity be = getBlockEntity(pos);
            int weak;
            if (be instanceof CatalogTransportBlockEntity catalog) {
                weak = Math.max(
                    state.getSignal(this, pos, direction),
                    coverWeakSignal(pos, direction, catalog)
                );
            } else if (be instanceof SideAttachmentHost host) {
                int cover = coverWeakSignal(pos, direction, host);
                weak = cover > 0 ? cover : state.getSignal(this, pos, direction);
            } else {
                weak = state.getSignal(this, pos, direction);
            }
            return state.shouldCheckWeakPower(this, pos, direction) ? Math.max(weak, getDirectSignalTo(pos)) : weak;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (unreadableAxleSnapshot != null) {
            setComponents(net.minecraft.core.component.DataComponentMap.EMPTY);
            for (String key : java.util.List.copyOf(tag.getAllKeys())) tag.remove(key);
            tag.merge(unreadableAxleSnapshot.copy());
            return;
        }
        if (unreadableRetrieverSnapshot != null) {
            // saveWithoutMetadata writes components after this hook. Empty its optional
            // projection so that final engine write cannot overwrite the retained raw field.
            setComponents(net.minecraft.core.component.DataComponentMap.EMPTY);
            for (String key : java.util.List.copyOf(tag.getAllKeys())) tag.remove(key);
            tag.merge(unreadableRetrieverSnapshot.copy());
            return;
        }
        if (unreadablePressureValveSnapshot != null) {
            setComponents(net.minecraft.core.component.DataComponentMap.EMPTY);
            for (String key : java.util.List.copyOf(tag.getAllKeys())) tag.remove(key);
            tag.merge(unreadablePressureValveSnapshot.copy());
            return;
        }
        if (omitEmptyPressureValveForgeData && tag.contains("NeoForgeData", Tag.TAG_COMPOUND)
                && tag.getCompound("NeoForgeData").isEmpty()) tag.remove("NeoForgeData");
        if (omitEmptyRetrieverForgeData && tag.contains("NeoForgeData", Tag.TAG_COMPOUND)
                && tag.getCompound("NeoForgeData").isEmpty()) tag.remove("NeoForgeData");
        CompoundTag data = new CompoundTag();
        data.putInt(SCHEMA_VERSION, PERSISTENCE_SCHEMA_VERSION);
        data.putInt(LEGACY_ID, definition.legacyId());
        data.putInt(REDSTONE_SIGNAL, redstoneSignal());
        tag.put(TRANSPORT_DATA, data);
        tag.put(ATTACHMENTS, attachments.savePersistent());
        if (foam != null) tag.put(CatalogFluidPipeFoam.KEY, foam.save());
        if (axle != null) tag.put(AXLE_DATA, axle.save());
        if (itemPipe != null) {
            tag.put(ITEM_PIPE_DATA, itemPipe.save(registries));
        }
        if (fluidPipe != null) {
            tag.put(FLUID_PIPE_DATA, fluidPipe.save(registries));
        }
        if (redstoneWire != null) {
            tag.put(REDSTONE_WIRE_DATA, redstoneWire.save());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        if (axle != null) {
            loadAxleOwner(tag, registries);
            return;
        }
        boolean guarded = hasUnreadableRetrieverSnapshot()
            || java.util.Arrays.stream(org.gt6modern.core.attachment.AttachmentSide.values()).anyMatch(side ->
                attachments.attachment(side).map(cover -> org.gt6modern.core.attachment.RetrieverCoverState.isRetriever(cover.id())).orElse(false))
            || org.gt6modern.neoforge.attachment.RetrieverCoverSamples.containsRetriever(tag.get(ATTACHMENTS));
        if (guarded) {
            if (!org.gt6modern.neoforge.attachment.RetrieverCoverSamples.completeOwnerEnvelope(tag, true)) {
                if (unreadableRetrieverSnapshot == null) {
                    boolean paid = java.util.Arrays.stream(org.gt6modern.core.attachment.AttachmentSide.values()).anyMatch(side ->
                        attachments.attachment(side).map(cover -> org.gt6modern.core.attachment.RetrieverCoverState.isRetriever(cover.id())).orElse(false));
                    unreadableRetrieverSnapshot = paid ? saveWithoutMetadata(registries).copy() : tag.copy();
                }
                return; // An empty/partial update is never permission to discard an opaque paid record.
            }
            try {
                org.gt6modern.neoforge.attachment.RetrieverCoverSamples.validateOwnerEnvelope(tag, true, registries);
                // Validate the entire record on a fresh, detached owner before touching this one.
                var staged = new CatalogTransportBlockEntity(getBlockPos(), getBlockState());
                staged.loadReadable(tag.copy(), registries);
                CompoundTag normalized = new CompoundTag();
                staged.saveAdditional(normalized, registries);
                org.gt6modern.neoforge.attachment.RetrieverCoverSamples.validateEngineRoundTrip(tag, normalized);
                org.gt6modern.neoforge.attachment.RetrieverCoverSamples.clearEngineProjection(this, registries);
                omitEmptyRetrieverForgeData = !tag.contains("NeoForgeData");
                loadReadable(normalized, registries);
                unreadableRetrieverSnapshot = null;
                return;
            } catch (RuntimeException invalid) {
                unreadableRetrieverSnapshot = tag.copy();
                return;
            }
        }
        if (handlePressureValveLoad(tag, registries)) return;
        loadReadable(tag, registries);
        unreadableRetrieverSnapshot = null;
    }

    private void loadReadable(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (foam != null) foam.load(tag.get(CatalogFluidPipeFoam.KEY));
        if (tag.contains(TRANSPORT_DATA) && !tag.contains(TRANSPORT_DATA, Tag.TAG_COMPOUND))
            throw new IllegalArgumentException("Transport envelope must be a compound");
        if (tag.contains(TRANSPORT_DATA, Tag.TAG_COMPOUND)) {
            CompoundTag data = tag.getCompound(TRANSPORT_DATA);
            if (!data.contains(SCHEMA_VERSION, Tag.TAG_INT)
                    || data.getInt(SCHEMA_VERSION) != PERSISTENCE_SCHEMA_VERSION
                    || !data.contains(LEGACY_ID, Tag.TAG_INT)
                    || data.getInt(LEGACY_ID) != definition.legacyId()
                    || !data.contains(REDSTONE_SIGNAL, Tag.TAG_INT)) {
                throw new IllegalArgumentException("Incompatible catalog transport state");
            }
            if (definition.kind() == TransportKind.REDSTONE_WIRE) {
                if (!tag.contains(REDSTONE_WIRE_DATA)) {
                    redstoneWire.restoreLegacySignal(data.getInt(REDSTONE_SIGNAL));
                }
            } else if (data.getInt(REDSTONE_SIGNAL) != 0) {
                throw new IllegalArgumentException("Non-redstone transport saved a signal");
            }
        }
        if (tag.contains(ATTACHMENTS) && !tag.contains(ATTACHMENTS, Tag.TAG_COMPOUND))
            throw new IllegalArgumentException("Attachment envelope must be a compound");
        if (tag.contains(ATTACHMENTS, Tag.TAG_COMPOUND)) {
            attachments.loadPersistent(tag.getCompound(ATTACHMENTS));
            if (fluidPipe != null) attachments.normalizePumpPipe();
        }
        if (itemPipe != null && tag.contains(ITEM_PIPE_DATA)) {
            if (!tag.contains(ITEM_PIPE_DATA, Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException(
                    "Item pipe data must be a compound tag");
            }
            itemPipe.load(tag.getCompound(ITEM_PIPE_DATA), registries);
        }
        if (fluidPipe != null && tag.contains(FLUID_PIPE_DATA)) {
            if (!tag.contains(FLUID_PIPE_DATA, Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException(
                    "Fluid pipe data must be a compound tag");
            }
            fluidPipe.load(tag.getCompound(FLUID_PIPE_DATA), registries);
        }
        if (redstoneWire != null && tag.contains(REDSTONE_WIRE_DATA)) {
            if (!tag.contains(REDSTONE_WIRE_DATA, Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException(
                    "Redstone wire data must be a compound tag");
            }
            redstoneWire.load(tag.getCompound(REDSTONE_WIRE_DATA));
            if (level != null && level.isClientSide) {
                level.getChunkSource().getLightEngine().checkBlock(getBlockPos());
            }
        }
        if (axle != null && tag.contains(AXLE_DATA)) {
            if (!tag.contains(AXLE_DATA, Tag.TAG_COMPOUND)) throw new IllegalArgumentException("Axle envelope must be compound");
            axle.load(tag.getCompound(AXLE_DATA));
        }
        applyAttachmentVisuals(tag);
    }

    private void loadAxleOwner(CompoundTag tag, HolderLookup.Provider registries) {
        // Presence (even an unknown marker value/type) means opaque ownership, never valid legacy.
        if (tag.contains(AXLE_QUARANTINE)) {
            retainRejectedAxleOwner(tag, registries);
            return;
        }
        try {
            boolean legacy = !tag.contains(AXLE_DATA) && !hasUnreadableAxleState();
            if ((!legacy && !tag.contains(AXLE_DATA, Tag.TAG_COMPOUND))
                    || !tag.contains(TRANSPORT_DATA, Tag.TAG_COMPOUND)
                    || !tag.contains(ATTACHMENTS, Tag.TAG_COMPOUND)) throw new IllegalArgumentException("Incomplete axle owner");
            boolean retriever = org.gt6modern.neoforge.attachment.RetrieverCoverSamples.containsRetriever(tag.get(ATTACHMENTS));
            if (retriever) org.gt6modern.neoforge.attachment.RetrieverCoverSamples.validateOwnerEnvelope(tag, true, registries);
            var staged = new CatalogTransportBlockEntity(getBlockPos(), getBlockState());
            staged.loadReadable(tag.copy(), registries);
            if (retriever) {
                CompoundTag normalized = new CompoundTag();
                staged.saveAdditional(normalized, registries);
                org.gt6modern.neoforge.attachment.RetrieverCoverSamples.validateEngineRoundTrip(tag, normalized);
            }
            // A missing axle envelope is legacy only after the complete old owner validates.
            // All semantic fields validate before any live connection, latch or paid cover changes.
            if (legacy) axle.loadLegacy();
            loadReadable(tag, registries);
            unreadableAxleSnapshot = null;
        } catch (RuntimeException invalid) {
            retainRejectedAxleOwner(tag, registries);
        }
    }

    private void retainRejectedAxleOwner(CompoundTag tag, HolderLookup.Provider registries) {
        if (unreadableAxleSnapshot != null) return;
        CompoundTag retained = saveWithoutMetadata(registries).copy();
        // Replace each incoming field whole: recursive merge could repair invalid nested fields.
        for (String key : tag.getAllKeys()) retained.put(key, tag.get(key).copy());
        if (!tag.contains(AXLE_DATA)) retained.remove(AXLE_DATA);
        if (!tag.contains(TRANSPORT_DATA)) retained.remove(TRANSPORT_DATA);
        // Missing attachments retain only already-owned data, equally for marked and unmarked rejection.
        // Preserve an incoming marker verbatim, including an unknown value/type.
        if (!tag.contains(AXLE_QUARANTINE)) retained.putBoolean(AXLE_QUARANTINE, true);
        unreadableAxleSnapshot = retained;
    }

    /** A rejected opaque recovery never applies even one live owner field. */
    private boolean handlePressureValveLoad(CompoundTag tag, HolderLookup.Provider registries) {
        if (fluidPipe == null || definition.channelCount() != 1) return false;
        boolean opaque = hasUnreadablePressureValveState();
        boolean malformed = PressureValveTankSource.malformedMask(tag, FLUID_PIPE_DATA);
        if (!opaque && !malformed) return false;
        boolean complete = tag.contains(FLUID_PIPE_DATA) && tag.contains(ATTACHMENTS) && tag.contains(TRANSPORT_DATA);
        if (unreadablePressureValveSnapshot == null) {
            if (!opaque && malformed) {
                // Partial incoming updates retain previously owned fields that were not supplied.
                if (complete) unreadablePressureValveSnapshot = tag.copy();
                else {
                    unreadablePressureValveSnapshot = PressureValveTankSource.retainPartial(
                        saveWithoutMetadata(registries), tag, FLUID_PIPE_DATA);
                }
                return true;
            }
            unreadablePressureValveSnapshot = saveWithoutMetadata(registries).copy();
        }
        if (!complete || malformed) return true;
        try {
            var components = PressureValveTankSource.recoveryComponents(tag, registries, FLUID_PIPE_DATA, true);
            var staged = new CatalogTransportBlockEntity(getBlockPos(), getBlockState());
            staged.loadReadable(tag.copy(), registries); // Detached: never registered in any world.
            staged.setComponents(components);
            if (staged.hasUnreadablePressureValveState()) return true;
            CompoundTag normalized = staged.saveWithoutMetadata(registries);
            PressureValveTankSource.validateRecoveryRoundTrip(tag, normalized, FLUID_PIPE_DATA, true);
            // An original held session must survive refused recovery, including its typed rollback.
            for (ComponentFluidPipeTank tank : fluidPipe.tanks) PressureValveTankSource.requireRecoveryIdle(tank);
            // Validation is finished before clearing or applying any real owner projection.
            org.gt6modern.neoforge.attachment.RetrieverCoverSamples.clearEngineProjection(this, registries);
            loadReadable(normalized, registries);
            setComponents(components);
            omitEmptyPressureValveForgeData = !tag.contains("NeoForgeData");
            unreadablePressureValveSnapshot = null;
            pressureValveConnectionChanged();
        } catch (RuntimeException invalid) {
            // Keep the prior full opaque snapshot, including original paid covers and engine data.
        }
        return true;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put(ATTACHMENT_VISUALS, attachments.createVisualUpdateTag());
        if (foam != null) tag.put(CatalogFluidPipeFoam.KEY, foam.save());
        if (axle != null && !hasUnreadableAxleState()) tag.put(AXLE_DATA, axle.save());
        if (itemPipe != null) {
            org.gt6modern.core.transport.CatalogItemPipeState.Snapshot snapshot =
                itemPipe.state().snapshot();
            CompoundTag sides = new CompoundTag();
            sides.putInt(DISABLED_INPUTS, snapshot.disabledInputs());
            sides.putInt(DISABLED_OUTPUTS, snapshot.disabledOutputs());
            tag.put(ITEM_PIPE_SIDES, sides);
        }
        if (redstoneWire != null) {
            tag.put(REDSTONE_WIRE_DATA, redstoneWire.save());
        }
        return tag;
    }

    @Override
    public void onDataPacket(
        net.minecraft.network.Connection connection,
        ClientboundBlockEntityDataPacket packet,
        HolderLookup.Provider registries
    ) {
        CompoundTag tag = packet.getTag();
        if (!tag.isEmpty()) {
            handleUpdateTag(tag, registries);
        }
    }

    @Override public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        if (foam != null && tag.contains(CatalogFluidPipeFoam.KEY)) {
            foam.load(tag.get(CatalogFluidPipeFoam.KEY));
            requestModelDataUpdate();
            if (level != null) {
                level.getChunkSource().getLightEngine().checkBlock(getBlockPos());
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        if (axle != null && level != null && level.isClientSide && tag.contains(AXLE_DATA, Tag.TAG_COMPOUND)) {
            try { axle.load(tag.getCompound(AXLE_DATA)); } catch (IllegalArgumentException invalid) { return; }
        }
        applyAttachmentVisuals(tag);
        applyItemPipeSides(tag);
        if (redstoneWire != null && tag.contains(REDSTONE_WIRE_DATA, Tag.TAG_COMPOUND)) {
            try {
                redstoneWire.load(tag.getCompound(REDSTONE_WIRE_DATA));
            } catch (IllegalArgumentException malformed) {
                return;
            }
            if (level != null) {
                level.getChunkSource().getLightEngine().checkBlock(getBlockPos());
            }
        }
    }

    private void applyItemPipeSides(CompoundTag tag) {
        if (itemPipe == null) return;
        if (!tag.contains(ITEM_PIPE_SIDES, Tag.TAG_COMPOUND)) return;
        CompoundTag sides = tag.getCompound(ITEM_PIPE_SIDES);
        if (!sides.contains(DISABLED_INPUTS, Tag.TAG_INT)
                || !sides.contains(DISABLED_OUTPUTS, Tag.TAG_INT)) {
            return;
        }
        org.gt6modern.core.transport.CatalogItemPipeState.Snapshot current =
            itemPipe.state().snapshot();
        try {
            itemPipe.state().restore(new org.gt6modern.core.transport.CatalogItemPipeState.Snapshot(
                current.counterWindow(), current.transfers(),
                current.receivedFrom(), current.previousReceivedFrom(),
                sides.getInt(DISABLED_INPUTS), sides.getInt(DISABLED_OUTPUTS)
            ));
        } catch (IllegalArgumentException malformed) {
            // ignore malformed visual update
        }
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void applyAttachmentVisuals(CompoundTag tag) {
        if (!tag.contains(ATTACHMENT_VISUALS, Tag.TAG_COMPOUND)) return;
        if (attachments.applyVisualUpdateTag(tag.getCompound(ATTACHMENT_VISUALS))
                && level != null) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }
    }

    void cycleItemPipeSideConfiguration(Direction side) {
        if (itemPipe == null) return;
        itemPipe.cycleSideConfiguration(side);
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void setChanged() {
        CatalogRedstoneRuntime redstone = this.redstoneWire;
        if (redstone == null) {
            super.setChanged();
            return;
        }
        if (level == null || level.isClientSide) {
            return;
        }
        net.minecraft.world.level.chunk.LevelChunk chunk = CatalogItemPipeRuntime.loadedChunk(level, getBlockPos());
        if (chunk == null) {
            return;
        }
        if (chunk.getBlockEntities().get(getBlockPos()) != this) {
            return;
        }
        if (isRemoved()) {
            return;
        }
        chunk.setUnsaved(true);
    }

    private void pressureValveConnectionChanged() {
        setChanged();
        if (level == null || level.isClientSide) return;
        CatalogTransportBlock.refreshConnections(level, getBlockPos(), getBlockState());
        BlockState state = getBlockState();
        level.sendBlockUpdated(getBlockPos(), state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            for (Direction direction : Direction.values()) {
                BlockPos neighborPos = getBlockPos().relative(direction);
                var chunk = org.gt6modern.neoforge.attachment.PumpCoverHosts.loadedChunk(server, neighborPos);
                if (chunk == null) continue;
                var neighbor = chunk.getBlockEntities().get(neighborPos);
                if (neighbor instanceof BronzeFluidPipeBlockEntity bronze && !bronze.isRemoved())
                    BronzeFluidPipeBlock.refreshValveConnections(level, neighborPos, bronze.getBlockState());
                else if (neighbor instanceof CatalogTransportBlockEntity catalog && !catalog.isRemoved()
                        && catalog.definition().kind() == org.gt6modern.core.transport.TransportKind.FLUID_PIPE)
                    CatalogTransportBlock.refreshConnections(level, neighborPos, catalog.getBlockState());
            }
        }
    }
    private boolean hasPressureValveConnectionState() {
        for (Direction face : Direction.values()) if (pressureValveDisconnected(face)
                || org.gt6modern.neoforge.attachment.PressureValveCoverHosts.hasValve(this, face)) return true;
        return hasUnreadablePressureValveState();
    }
    private boolean hadDrain;
    private void attachmentChanged() {
        boolean drainChanged = hadDrain || org.gt6modern.neoforge.attachment.DrainCoverHosts.hasDrain(this);
        hadDrain = org.gt6modern.neoforge.attachment.DrainCoverHosts.hasDrain(this);
        if (drainChanged || hasPressureValveConnectionState()) { pressureValveConnectionChanged(); return; }
        CatalogRedstoneRuntime redstone = this.redstoneWire;
        if (redstone != null) {
            redstone.markDirty();
        } else {
            setChanged();
        }
        if (level == null || level.isClientSide) {
            return;
        }
        CatalogTransportBlock.refreshConnections(level, getBlockPos(), getBlockState());
        BlockState state = getBlockState();
        level.sendBlockUpdated(getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        if (redstone == null) {
            level.updateNeighborsAt(getBlockPos(), state.getBlock());
        }
    }

    private static TransportFamilyId family(TransportKind kind) {
        String path = switch (kind) {
            case ELECTRIC_WIRE, ELECTRIC_CABLE -> "electricity";
            case ROTATIONAL_AXLE -> "kinetic_rotation";
            case ITEM_PIPE -> "item_pipe";
            case FLUID_PIPE -> "fluid_pipe";
            case REDSTONE_WIRE -> "redstone_wire";
            case LASER_WIRE -> "laser_wire";
            case LOGISTICS_WIRE -> "logistics_wire";
        };
        return TransportFamilyId.gt6Modern(path);
    }
}
