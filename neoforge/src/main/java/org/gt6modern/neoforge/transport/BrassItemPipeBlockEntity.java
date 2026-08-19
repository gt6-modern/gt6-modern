// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.transport.ItemPipeRouting;
import org.gt6modern.core.transport.StarterTransportTypes;
import org.gt6modern.core.transport.TransportNodeId;
import org.gt6modern.core.transport.TransportType;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.core.attachment.AttachmentHostRequirement;

/** One-slot, one-stack-per-second medium Brass item-pipe endpoint and router. */
public final class BrassItemPipeBlockEntity extends BlockEntity
        implements TypedTransportNodeHost, SideAttachmentHost {
    public static final long STEP_SIZE = 32_768;
    public static final int TRANSFER_CAPACITY_PER_SECOND = 1;
    private static final int ATTEMPT_INTERVAL_TICKS = 10;
    private static final int PERSISTENCE_SCHEMA_VERSION = 1;
    private static final String PIPE_DATA = "gt6modern_item_pipe";
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String INVENTORY = "inventory";
    private static final String RECEIVED_FROM = "received_from";
    private static final String COUNTER_WINDOW = "counter_window";
    private static final String TRANSFERS = "transfers";
    private static final String ATTACHMENTS = "gt6modern_attachments";
    private static final String ATTACHMENT_VISUALS = "gt6modern_attachment_visuals";

    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final Map<Direction, IItemHandler> sidedHandlers = createSidedHandlers();
    private final SideAttachmentComponent attachments = new SideAttachmentComponent(
        Gt6Attachments.REGISTRY,
        this::attachmentChanged
    );
    private Direction receivedFrom;
    private long counterWindow = Long.MIN_VALUE;
    private int transfersThisWindow;
    private long observedServerTicks;
    private int lastTransferredItems;

    public BrassItemPipeBlockEntity(BlockPos pos, BlockState state) {
        this(Gt6BlockEntities.BRASS_ITEM_PIPE.get(), pos, state);
    }

    BrassItemPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public TransportType transportType() {
        return StarterTransportTypes.BRASS_ITEM_PIPE;
    }

    @Override
    public SideAttachmentComponent attachments() {
        return attachments;
    }

    @Override
    public boolean supportsAttachment(AttachmentHostRequirement requirement) {
        return SideAttachmentHost.super.supportsAttachment(requirement)
            || requirement == AttachmentHostRequirement.ITEM
            || requirement == AttachmentHostRequirement.ITEM_PIPE;
    }

    @Override
    public boolean canConnectTransport(Direction side, TransportNodeHost neighbor) {
        return side != null
            && attachments.accessPolicy(AttachmentDirections.attachmentSide(side))
                .allowsConnection()
            && TypedTransportNodeHost.super.canConnectTransport(side, neighbor);
    }

    public IItemHandler itemHandler(Direction side) {
        return side == null ? inventory : sidedHandlers.get(side);
    }

    public int lastTransferredItems() {
        return lastTransferredItems;
    }

    public long observedServerTicks() {
        return observedServerTicks;
    }

    public static void serverTick(
        Level level,
        BlockPos pos,
        BlockState state,
        BrassItemPipeBlockEntity pipe
    ) {
        if (level instanceof ServerLevel serverLevel) {
            pipe.tickServer(serverLevel);
        }
    }

    void tickServer(ServerLevel level) {
        refreshAttachmentControl(level);
        observedServerTicks++;
        long gameTime = level.getGameTime();
        prepareCounterWindow(gameTime);
        lastTransferredItems = 0;
        if (gameTime % ATTEMPT_INTERVAL_TICKS != 0
            || inventory.getStackInSlot(0).isEmpty()
            || !capacityAvailable(gameTime)) {
            return;
        }
        Gt6TransportNetworks.networkIfPresent(level).ifPresent(network -> {
            var component = network.componentAt(getBlockPos());
            if (component.isEmpty()) {
                return;
            }
            Map<TransportNodeId, Long> costs = new HashMap<>();
            for (TransportNodeId node : component.orElseThrow().nodes()) {
                BlockEntity blockEntity = level.getBlockEntity(blockPos(node));
                if (blockEntity instanceof BrassItemPipeBlockEntity pipe
                    && pipe.capacityAvailable(gameTime)) {
                    costs.put(node, STEP_SIZE);
                }
            }
            for (var route : ItemPipeRouting.routes(
                network.nodeIdAt(getBlockPos()),
                component.orElseThrow().nodes(),
                network.edges(),
                costs
            )) {
                BlockEntity blockEntity = level.getBlockEntity(blockPos(route.destination()));
                if (!(blockEntity instanceof BrassItemPipeBlockEntity outputPipe)) {
                    continue;
                }
                int moved = outputPipe.sendToAdjacentInventory(
                    level,
                    inventory,
                    outputPipe == this ? receivedFrom : null
                );
                if (moved <= 0) {
                    continue;
                }
                for (TransportNodeId node : route.path()) {
                    BlockEntity pathEntity = level.getBlockEntity(blockPos(node));
                    if (pathEntity instanceof BrassItemPipeBlockEntity pathPipe) {
                        pathPipe.incrementTransferCounter(gameTime);
                    }
                }
                lastTransferredItems = moved;
                if (inventory.getStackInSlot(0).isEmpty()) {
                    receivedFrom = null;
                }
                setChanged();
                break;
            }
        });
    }

    private void refreshAttachmentControl(ServerLevel level) {
        attachments.refreshHostState(side -> {
            Direction direction = AttachmentDirections.direction(side);
            return level.getSignal(getBlockPos().relative(direction), direction);
        });
    }

    private int sendToAdjacentInventory(
        ServerLevel level,
        IItemHandler source,
        Direction excludedSide
    ) {
        ItemStack candidate = source.getStackInSlot(0);
        if (candidate.isEmpty()) {
            return 0;
        }
        for (Direction side : Direction.values()) {
            if (side == excludedSide) {
                continue;
            }
            if (!attachments.allowsItemExtract(
                    AttachmentDirections.attachmentSide(side),
                    candidate
                )) {
                continue;
            }
            BlockPos neighborPosition = getBlockPos().relative(side);
            BlockEntity neighbor = level.getBlockEntity(neighborPosition);
            if (neighbor instanceof TypedTransportNodeHost typed
                && transportType().familyId().equals(typed.transportType().familyId())) {
                continue;
            }
            IItemHandler destination = level.getCapability(
                Capabilities.ItemHandler.BLOCK,
                neighborPosition,
                side.getOpposite()
            );
            if (destination != null) {
                int moved = TransactionalItemTransfer.move(source, 0, destination, 64);
                if (moved > 0) {
                    return moved;
                }
            }
        }
        return 0;
    }

    private boolean capacityAvailable(long gameTime) {
        prepareCounterWindow(gameTime);
        return transfersThisWindow < TRANSFER_CAPACITY_PER_SECOND;
    }

    private void incrementTransferCounter(long gameTime) {
        prepareCounterWindow(gameTime);
        transfersThisWindow = Math.addExact(transfersThisWindow, 1);
        setChanged();
    }

    private void prepareCounterWindow(long gameTime) {
        long window = Math.floorDiv(gameTime, 20);
        if (counterWindow != window) {
            counterWindow = window;
            transfersThisWindow = 0;
        }
    }

    CompoundTag savePipeData(HolderLookup.Provider registries) {
        CompoundTag data = new CompoundTag();
        data.putInt(SCHEMA_VERSION, PERSISTENCE_SCHEMA_VERSION);
        data.put(INVENTORY, inventory.serializeNBT(registries));
        if (receivedFrom != null) {
            data.putString(RECEIVED_FROM, receivedFrom.getName());
        }
        data.putLong(COUNTER_WINDOW, counterWindow);
        data.putInt(TRANSFERS, transfersThisWindow);
        return data;
    }

    void loadPipeData(CompoundTag data, HolderLookup.Provider registries) {
        if (data.getInt(SCHEMA_VERSION) != PERSISTENCE_SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                "Unsupported Brass Item Pipe schema: " + data.getInt(SCHEMA_VERSION)
            );
        }
        if (!data.contains(INVENTORY, Tag.TAG_COMPOUND)
            || !data.contains(COUNTER_WINDOW, Tag.TAG_LONG)
            || !data.contains(TRANSFERS, Tag.TAG_INT)) {
            throw new IllegalArgumentException("Incomplete Brass Item Pipe state");
        }
        inventory.deserializeNBT(registries, data.getCompound(INVENTORY));
        receivedFrom = data.contains(RECEIVED_FROM, Tag.TAG_STRING)
            ? Direction.byName(data.getString(RECEIVED_FROM))
            : null;
        if (data.contains(RECEIVED_FROM, Tag.TAG_STRING) && receivedFrom == null) {
            throw new IllegalArgumentException("Invalid saved item-pipe side");
        }
        counterWindow = data.getLong(COUNTER_WINDOW);
        transfersThisWindow = data.getInt(TRANSFERS);
        if (transfersThisWindow < 0
            || transfersThisWindow > TRANSFER_CAPACITY_PER_SECOND) {
            throw new IllegalArgumentException("Invalid item-pipe transfer counter");
        }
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
        BrassItemPipeBlock.refreshConnections(level, getBlockPos(), getBlockState());
        BlockState state = getBlockState();
        level.sendBlockUpdated(getBlockPos(), state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        level.updateNeighborsAt(getBlockPos(), state.getBlock());
        for (Direction direction : Direction.values()) {
            level.updateNeighborsAt(getBlockPos().relative(direction), state.getBlock());
        }
    }

    private Map<Direction, IItemHandler> createSidedHandlers() {
        Map<Direction, IItemHandler> handlers = new EnumMap<>(Direction.class);
        for (Direction side : Direction.values()) {
            handlers.put(side, new SidedHandler(side));
        }
        return handlers;
    }

    private static BlockPos blockPos(TransportNodeId node) {
        return new BlockPos(node.x(), node.y(), node.z());
    }

    private final class SidedHandler implements IItemHandler {
        private final Direction side;

        private SidedHandler(Direction side) {
            this.side = side;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!attachments.allowsItemInsert(
                    AttachmentDirections.attachmentSide(side),
                    stack
                )) {
                return stack;
            }
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                return stack;
            }
            ItemStack remainder = inventory.insertItem(slot, stack, simulate);
            if (!simulate && remainder.getCount() < stack.getCount()) {
                receivedFrom = side;
            }
            return remainder;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack candidate = inventory.getStackInSlot(slot);
            if (!attachments.allowsItemExtract(
                    AttachmentDirections.attachmentSide(side),
                    candidate
                )) {
                return ItemStack.EMPTY;
            }
            return inventory.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return attachments.allowsItemInsert(
                AttachmentDirections.attachmentSide(side),
                stack
            ) && inventory.isItemValid(slot, stack);
        }
    }
}
