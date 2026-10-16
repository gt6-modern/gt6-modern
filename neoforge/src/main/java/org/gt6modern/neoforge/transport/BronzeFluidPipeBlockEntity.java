// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.transport.StarterTransportTypes;
import org.gt6modern.core.transport.TransportType;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.core.attachment.AttachmentHostRequirement;

/** World identity and family connection policy for the medium Bronze fluid pipe. */
public final class BronzeFluidPipeBlockEntity extends BlockEntity
        implements TypedTransportNodeHost, SideAttachmentHost {
    public static final int CAPACITY_MB = 900;
    public static final int PER_CONNECTION_LIMIT_MB = CAPACITY_MB / 2;
    private static final int PERSISTENCE_SCHEMA_VERSION = 2;
    private static final int LEGACY_PERSISTENCE_SCHEMA_VERSION = 1;
    private static final FluidStackAdapter FLUID_ADAPTER = new FluidStackAdapter();
    private static final String PIPE_DATA = "gt6modern_pipe";
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String TANK = "tank";
    private static final String ATTACHMENTS = "gt6modern_attachments";
    private static final String ATTACHMENT_VISUALS = "gt6modern_attachment_visuals";

    private final ComponentFluidPipeTank tank = new ComponentFluidPipeTank(
        CAPACITY_MB,
        this::setChanged,
        stack -> FLUID_ADAPTER.toCore(stack).isPresent()
    );
    private final EnumSet<Direction> receivedFrom = EnumSet.noneOf(Direction.class);
    private final Map<Direction, IFluidHandler> sidedHandlers = createSidedHandlers();
    private final IFluidHandler unsidedHandler = new SidedHandler(null);
    private final SideAttachmentComponent attachments = new SideAttachmentComponent(
        Gt6Attachments.REGISTRY,
        this::attachmentChanged
    );
    private final PressureValveTankSource.DisconnectState valveDisconnect = new PressureValveTankSource.DisconnectState();
    private CompoundTag unreadablePressureValveSnapshot;
    private boolean omitEmptyPressureValveForgeData;
    private long observedServerTicks;
    private int lastTransferredMb;

    public BronzeFluidPipeBlockEntity(BlockPos pos, BlockState state) {
        this(Gt6BlockEntities.BRONZE_FLUID_PIPE.get(), pos, state);
    }

    BronzeFluidPipeBlockEntity(
        BlockEntityType<?> type,
        BlockPos pos,
        BlockState state
    ) {
        super(type, pos, state);
    }

    @Override
    public TransportType transportType() {
        return StarterTransportTypes.BRONZE_FLUID_PIPE;
    }

    @Override
    public SideAttachmentComponent attachments() {
        return attachments;
    }

    @Override
    public boolean supportsAttachment(AttachmentHostRequirement requirement) {
        return SideAttachmentHost.super.supportsAttachment(requirement)
            || requirement == AttachmentHostRequirement.FLUID;
    }

    @Override
    public boolean canConnectTransport(Direction side, TransportNodeHost neighbor) {
        return side != null && pressureValveFaceOpen(side)
            && !(org.gt6modern.neoforge.attachment.PressureValveCoverHosts.hasValve(this, side)
                && neighbor instanceof BlockEntity be && org.gt6modern.neoforge.attachment.PumpCoverHosts.isFluidPipe(be))
            && attachments.accessPolicy(AttachmentDirections.attachmentSide(side))
                .allowsConnection()
            && TypedTransportNodeHost.super.canConnectTransport(side, neighbor);
    }

    public org.gt6modern.neoforge.machine.FluidTapTransactionalSource pumpSource(Direction side) {
        if (side == null || !(getLevel() instanceof net.minecraft.server.level.ServerLevel server)
                || !org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, this)) return null;
        var owner = this;
        return new org.gt6modern.neoforge.machine.FluidTapTransactionalSource() {
            private final ComponentFluidPipeTank.TransferSession debit = tank.openTransfer(
                () -> org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, owner));
            private FluidStack outstanding = FluidStack.EMPTY;
            private boolean open = true;
            private void check() {
                if (!open || !org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, owner)) {
                    throw new IllegalStateException("Inactive Pump bronze-pipe session");
                }
            }
            private boolean allowed(FluidStack stack) {
                return pressureValveFaceOpen(side) && attachments.accessPolicy(AttachmentDirections.attachmentSide(side)).allowsConnection()
                    && attachments.allowsFluidDrain(AttachmentDirections.attachmentSide(side), stack);
            }
            @Override public int getTanks() { check(); return debit.getTanks(); }
            @Override public FluidStack getFluidInTank(int index) { check(); return debit.getFluidInTank(index); }
            @Override public int getTankCapacity(int index) { check(); return debit.getTankCapacity(index); }
            @Override public boolean isFluidValid(int index, FluidStack stack) { check(); return false; }
            @Override public int fill(FluidStack stack, FluidAction action) { check(); return 0; }
            @Override public FluidStack drain(int amount, FluidAction action) {
                check();
                if (action.execute()) throw new IllegalStateException("Pump pipe requires typed execution");
                FluidStack present = debit.getFluidInTank(0);
                return allowed(present) ? debit.drain(amount, action) : FluidStack.EMPTY;
            }
            @Override public FluidStack drain(FluidStack stack, FluidAction action) {
                check();
                if (!allowed(stack)) return FluidStack.EMPTY;
                FluidStack result = debit.drain(stack, action);
                if (action.execute()) outstanding = result.copy();
                return result;
            }
            @Override public void restoreExactly(FluidStack stack) {
                check();
                if (stack.isEmpty() || stack.getAmount() > outstanding.getAmount()
                        || !FluidStack.isSameFluidSameComponents(stack, outstanding)) {
                    throw new IllegalArgumentException("Pump rollback exceeds its bronze-pipe debit");
                }
                debit.restoreExactly(stack);
                outstanding.shrink(stack.getAmount());
            }
            @Override public void close() { debit.close(); outstanding = FluidStack.EMPTY; open = false; }
        };
    }

    public boolean hasUnreadablePressureValveState() { return unreadablePressureValveSnapshot != null || !valveDisconnect.readable(); }
    public boolean pressureValveDisconnected(Direction side) { return valveDisconnect.disconnected(side); }
    public boolean setPressureValveDisconnected(Direction side, boolean disconnected) {
        if (!(getLevel() instanceof net.minecraft.server.level.ServerLevel server)
                || !org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, this)) return false;
        if (!valveDisconnect.set(side, disconnected)) return false;
        pressureValveConnectionChanged();
        return true;
    }
    public org.gt6modern.neoforge.attachment.PressureValveOwnedSource openPressureValveSource(Direction side) {
        if (!(getLevel() instanceof net.minecraft.server.level.ServerLevel server)
                || hasUnreadablePressureValveState()
                || !org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, this)
                || !org.gt6modern.neoforge.attachment.PressureValveCoverHosts.hasValve(this, side)) return null;
        return new PressureValveTankSource(tank, () -> !hasUnreadablePressureValveState()
            && org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, this)
            && org.gt6modern.neoforge.attachment.PressureValveCoverHosts.hasValve(this, side));
    }
    public boolean pressureValveFaceOpen(Direction side) {
        return !isRemoved() && !hasUnreadablePressureValveState() && !pressureValveDisconnected(side)
            && (!(getLevel() instanceof net.minecraft.server.level.ServerLevel server)
                || org.gt6modern.neoforge.attachment.PumpCoverHosts.current(server, this));
    }
    public IFluidHandler fluidHandler(Direction side) {
        return side == null ? unsidedHandler : sidedHandlers.get(side);
    }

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
        if (!org.gt6modern.neoforge.attachment.DrainCoverHosts.active(this, coverFace)) return null;
        return new org.gt6modern.neoforge.attachment.DrainCoverHosts.OwnedCredit() {
            private final ComponentFluidPipeTank.CreditSession credit = tank.openCredit(
                () -> pressureValveFaceOpen(inputSide)
                    && org.gt6modern.neoforge.attachment.DrainCoverHosts.active(BronzeFluidPipeBlockEntity.this, coverFace));
            private int accepted;
            @Override public int fill(FluidStack stack, boolean requireFull) {
                if (!pressureValveFaceOpen(inputSide) || inputSide != null && !attachments.allowsFluidFill(
                        AttachmentDirections.attachmentSide(inputSide), stack)) return 0;
                accepted = credit.fill(stack, requireFull);
                return accepted;
            }
            @Override public boolean commit() {
                if (accepted <= 0 || !credit.commit()) return false;
                if (inputSide != null) receivedFrom.add(inputSide);
                markDrainCommitted();
                return true;
            }
            @Override public void close() { credit.close(); }
        };
    }

    public long observedServerTicks() {
        return observedServerTicks;
    }

    public int lastTransferredMb() {
        return lastTransferredMb;
    }

    public static void serverTick(
        Level level,
        BlockPos pos,
        BlockState state,
        BronzeFluidPipeBlockEntity pipe
    ) {
        pipe.tickServer(level);
    }

    void tickServer(Level level) {
        if (hasUnreadablePressureValveState()) return;
        attachments.normalizePumpPipe();
        refreshAttachmentControl(level);
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            org.gt6modern.neoforge.attachment.PumpCoverRuntime.tick(server, this);
            org.gt6modern.neoforge.attachment.VentCoverRuntime.tick(server, this);
            org.gt6modern.neoforge.attachment.DrainCoverRuntime.tick(server, this);
        }
        observedServerTicks++;
        List<FluidPipeTransferEndpoint> targets = new ArrayList<>();
        FluidStack transferredFluid = tank.getFluidInTank(0);
        for (Direction side : Direction.values()) {
            if (!pressureValveFaceOpen(side) || !attachments.accessPolicy(AttachmentDirections.attachmentSide(side))
                    .allowsConnection()) {
                continue;
            }
            if (receivedFrom.contains(side)) {
                continue;
            }
            if (!attachments.allowsFluidDrain(
                    AttachmentDirections.attachmentSide(side),
                    transferredFluid
                )) {
                continue;
            }
            BlockPos neighborPosition = getBlockPos().relative(side);
            if (!(level instanceof net.minecraft.server.level.ServerLevel server)) continue;
            var chunk = server.getChunkSource().getChunkNow(neighborPosition.getX() >> 4, neighborPosition.getZ() >> 4);
            if (chunk == null) continue;
            BlockEntity neighborEntity = chunk.getBlockEntities().get(neighborPosition);
            if (neighborEntity == null || neighborEntity.isRemoved()) continue;
            boolean pipeTarget = neighborEntity instanceof TypedTransportNodeHost;
            if (neighborEntity instanceof TransportNodeHost neighbor
                    && !(canConnectTransport(side, neighbor) && neighbor.canConnectTransport(side.getOpposite(), this))) continue;
            IFluidHandler handler = CatalogFluidPipeRuntime.loadedFluidEndpoint(level, neighborPosition, side.getOpposite());
            if (handler != null) targets.add(new FluidPipeTransferEndpoint(pipeTarget, handler));
        }
        lastTransferredMb = FluidPipeTransferController.distribute(
            tank,
            CAPACITY_MB,
            PER_CONNECTION_LIMIT_MB,
            targets
        );
        receivedFrom.clear();
        if (lastTransferredMb > 0) {
            setChanged();
        }
        if (level instanceof net.minecraft.server.level.ServerLevel server)
            org.gt6modern.neoforge.attachment.PressureValveCoverRuntime.tick(server, this);
    }

    private void refreshAttachmentControl(Level level) {
        var signalView = CatalogTransportBlockEntity.loadedSignalView(level);
        attachments.refreshHostState(side -> {
            Direction direction = AttachmentDirections.direction(side);
            return signalView.getSignal(getBlockPos().relative(direction), direction);
        });
    }

    CompoundTag savePipeData() {
        return savePipeData(
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)
        );
    }

    CompoundTag savePipeData(HolderLookup.Provider registries) {
        CompoundTag data = new CompoundTag();
        data.putInt(SCHEMA_VERSION, PERSISTENCE_SCHEMA_VERSION);
        data.put(TANK, tank.save(registries));
        valveDisconnect.save(data);
        return data;
    }

    void loadPipeData(CompoundTag data) {
        loadPipeData(
            data,
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)
        );
    }

    void loadPipeData(CompoundTag data, HolderLookup.Provider registries) {
        if (!data.contains(SCHEMA_VERSION, Tag.TAG_INT)) {
            throw new IllegalArgumentException(
                "Missing Bronze Fluid Pipe schema version"
            );
        }
        int schemaVersion = data.getInt(SCHEMA_VERSION);
        if (schemaVersion != PERSISTENCE_SCHEMA_VERSION
            && schemaVersion != LEGACY_PERSISTENCE_SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                "Unsupported Bronze Fluid Pipe schema: " + schemaVersion
            );
        }
        if (!data.contains(TANK, Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Incomplete Bronze Fluid Pipe state");
        }
        CompoundTag tankData = data.getCompound(TANK);
        if (schemaVersion == LEGACY_PERSISTENCE_SCHEMA_VERSION) {
            tank.loadLegacy(tankData);
        } else {
            tank.load(tankData, registries);
        }
        receivedFrom.clear();
        valveDisconnect.loadComplete(data);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (unreadablePressureValveSnapshot != null) {
            setComponents(net.minecraft.core.component.DataComponentMap.EMPTY);
            for (String key : java.util.List.copyOf(tag.getAllKeys())) tag.remove(key);
            tag.merge(unreadablePressureValveSnapshot.copy());
            return;
        }
        if (omitEmptyPressureValveForgeData && tag.contains("NeoForgeData", Tag.TAG_COMPOUND)
                && tag.getCompound("NeoForgeData").isEmpty()) tag.remove("NeoForgeData");
        tag.put(PIPE_DATA, savePipeData(registries));
        tag.put(ATTACHMENTS, attachments.savePersistent());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        if (handlePressureValveLoad(tag, registries)) return;
        loadReadable(tag, registries);
    }

    private void loadReadable(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(PIPE_DATA, Tag.TAG_COMPOUND)) {
            loadPipeData(tag.getCompound(PIPE_DATA), registries);
        }
        if (tag.contains(ATTACHMENTS, Tag.TAG_COMPOUND)) {
            attachments.loadPersistent(tag.getCompound(ATTACHMENTS));
            attachments.normalizePumpPipe();
        }
        applyAttachmentVisuals(tag);
    }

    /** A rejected opaque recovery never applies even one live owner field. */
    private boolean handlePressureValveLoad(CompoundTag tag, HolderLookup.Provider registries) {
        boolean opaque = hasUnreadablePressureValveState();
        boolean malformed = PressureValveTankSource.malformedMask(tag, PIPE_DATA);
        if (!opaque && !malformed) return false;
        boolean complete = tag.contains(PIPE_DATA) && tag.contains(ATTACHMENTS);
        if (unreadablePressureValveSnapshot == null) {
            if (!opaque && malformed) {
                // Partial incoming updates retain previously owned fields that were not supplied.
                if (complete) unreadablePressureValveSnapshot = tag.copy();
                else {
                    unreadablePressureValveSnapshot = PressureValveTankSource.retainPartial(
                        saveWithoutMetadata(registries), tag, PIPE_DATA);
                }
                return true;
            }
            unreadablePressureValveSnapshot = saveWithoutMetadata(registries).copy();
        }
        if (!complete || malformed) return true;
        try {
            var components = PressureValveTankSource.recoveryComponents(tag, registries, PIPE_DATA, false);
            var staged = new BronzeFluidPipeBlockEntity(getBlockPos(), getBlockState());
            staged.loadReadable(tag.copy(), registries); // Detached: never registered in any world.
            staged.setComponents(components);
            if (staged.hasUnreadablePressureValveState()) return true;
            CompoundTag normalized = staged.saveWithoutMetadata(registries);
            PressureValveTankSource.validateRecoveryRoundTrip(tag, normalized, PIPE_DATA, false);
            // An original held session must survive refused recovery, including its typed rollback.
            PressureValveTankSource.requireRecoveryIdle(tank);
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
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        applyAttachmentVisuals(tag);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void applyAttachmentVisuals(CompoundTag tag) {
        if (!tag.contains(ATTACHMENT_VISUALS, Tag.TAG_COMPOUND)) {
            return;
        }
        boolean changed = attachments.applyVisualUpdateTag(
            tag.getCompound(ATTACHMENT_VISUALS)
        );
        if (changed && level != null) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(
                getBlockPos(),
                state,
                state,
                net.minecraft.world.level.block.Block.UPDATE_CLIENTS
            );
        }
    }

    private void pressureValveConnectionChanged() {
        setChanged();
        if (level == null || level.isClientSide) return;
        BronzeFluidPipeBlock.refreshValveConnections(level, getBlockPos(), getBlockState());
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
        setChanged();
        if (level == null || level.isClientSide) {
            return;
        }
        BronzeFluidPipeBlock.refreshConnections(level, getBlockPos(), getBlockState());
        BlockState state = getBlockState();
        level.sendBlockUpdated(getBlockPos(), state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        level.updateNeighborsAt(getBlockPos(), state.getBlock());
        for (Direction direction : Direction.values()) {
            level.updateNeighborsAt(getBlockPos().relative(direction), state.getBlock());
        }
    }

    private Map<Direction, IFluidHandler> createSidedHandlers() {
        Map<Direction, IFluidHandler> handlers = new EnumMap<>(Direction.class);
        for (Direction side : Direction.values()) {
            handlers.put(side, new SidedHandler(side));
        }
        return handlers;
    }

    private final class SidedHandler implements IFluidHandler {
        private final Direction side;

        private SidedHandler(Direction side) {
            this.side = side;
        }

        @Override
        public int getTanks() {
            return tank.getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int tankIndex) {
            return tank.getFluidInTank(tankIndex);
        }

        @Override
        public int getTankCapacity(int tankIndex) {
            return tank.getTankCapacity(tankIndex);
        }

        @Override
        public boolean isFluidValid(int tankIndex, FluidStack stack) {
            return pressureValveFaceOpen(side) && (side == null || attachments.allowsFluidFill(
                AttachmentDirections.attachmentSide(side), stack)) && tank.isFluidValid(tankIndex, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!pressureValveFaceOpen(side) || side != null && !attachments.allowsFluidFill(
                    AttachmentDirections.attachmentSide(side), resource)) {
                return 0;
            }
            int accepted = tank.fill(resource, action);
            if (action == FluidAction.EXECUTE && accepted > 0 && side != null) {
                receivedFrom.add(side);
            }
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (!pressureValveFaceOpen(side) || side != null && !attachments.allowsFluidDrain(
                    AttachmentDirections.attachmentSide(side), resource)) {
                return FluidStack.EMPTY;
            }
            return tank.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack available = tank.getFluidInTank(0);
            if (!pressureValveFaceOpen(side) || side != null && !attachments.allowsFluidDrain(
                    AttachmentDirections.attachmentSide(side), available)) {
                return FluidStack.EMPTY;
            }
            return tank.drain(maxDrain, action);
        }
    }
}

