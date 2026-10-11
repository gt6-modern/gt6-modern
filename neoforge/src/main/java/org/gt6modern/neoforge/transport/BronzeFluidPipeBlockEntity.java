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
    private final SideAttachmentComponent attachments = new SideAttachmentComponent(
        Gt6Attachments.REGISTRY,
        this::attachmentChanged
    );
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
        return side != null
            && attachments.accessPolicy(AttachmentDirections.attachmentSide(side))
                .allowsConnection()
            && TypedTransportNodeHost.super.canConnectTransport(side, neighbor);
    }

    public IFluidHandler fluidHandler(Direction side) {
        return side == null ? tank : sidedHandlers.get(side);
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
        refreshAttachmentControl(level);
        observedServerTicks++;
        List<FluidPipeTransferEndpoint> targets = new ArrayList<>();
        FluidStack transferredFluid = tank.getFluidInTank(0);
        for (Direction side : Direction.values()) {
            if (!attachments.accessPolicy(AttachmentDirections.attachmentSide(side))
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
            BlockEntity neighborEntity = level.getBlockEntity(neighborPosition);
            if (neighborEntity instanceof TypedTransportNodeHost typedNeighbor
                && canConnectTransport(side, typedNeighbor)
                && typedNeighbor.canConnectTransport(side.getOpposite(), this)) {
                IFluidHandler handler = level.getCapability(
                    Capabilities.FluidHandler.BLOCK,
                    neighborPosition,
                    side.getOpposite()
                );
                if (handler != null) {
                    targets.add(new FluidPipeTransferEndpoint(true, handler));
                }
                continue;
            }
            IFluidHandler handler = level.getCapability(
                Capabilities.FluidHandler.BLOCK,
                neighborPosition,
                side.getOpposite()
            );
            if (handler != null) {
                targets.add(new FluidPipeTransferEndpoint(false, handler));
            }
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
    }

    private void refreshAttachmentControl(Level level) {
        attachments.refreshHostState(side -> {
            Direction direction = AttachmentDirections.direction(side);
            return level.getSignal(getBlockPos().relative(direction), direction);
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
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(PIPE_DATA, savePipeData(registries));
        tag.put(ATTACHMENTS, attachments.savePersistent());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(PIPE_DATA, Tag.TAG_COMPOUND)) {
            loadPipeData(tag.getCompound(PIPE_DATA), registries);
        }
        if (tag.contains(ATTACHMENTS, Tag.TAG_COMPOUND)) {
            attachments.loadPersistent(tag.getCompound(ATTACHMENTS));
        }
        applyAttachmentVisuals(tag);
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

    private void attachmentChanged() {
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
            return attachments.allowsFluidFill(
                AttachmentDirections.attachmentSide(side),
                stack
            ) && tank.isFluidValid(tankIndex, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!attachments.allowsFluidFill(
                    AttachmentDirections.attachmentSide(side),
                    resource
                )) {
                return 0;
            }
            int accepted = tank.fill(resource, action);
            if (action == FluidAction.EXECUTE && accepted > 0) {
                receivedFrom.add(side);
            }
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (!attachments.allowsFluidDrain(
                    AttachmentDirections.attachmentSide(side),
                    resource
                )) {
                return FluidStack.EMPTY;
            }
            return tank.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack available = tank.getFluidInTank(0);
            if (!attachments.allowsFluidDrain(
                    AttachmentDirections.attachmentSide(side),
                    available
                )) {
                return FluidStack.EMPTY;
            }
            return tank.drain(maxDrain, action);
        }
    }
}

