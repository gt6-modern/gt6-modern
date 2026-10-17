// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.BrassItemPipeProgress;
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
    private static final int PERSISTENCE_SCHEMA_VERSION = 2;
    private static final String PIPE_DATA = "gt6modern_item_pipe";
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String INVENTORY = "inventory";
    private static final String RECEIVED_FROM = "received_from";
    private static final String COUNTER_WINDOW = "counter_window";
    private static final String TRANSFERS = "transfers";
    private static final String DISABLED_INPUTS = "disabled_inputs";
    private static final String DISABLED_OUTPUTS = "disabled_outputs";
    private static final String ATTACHMENTS = "gt6modern_attachments";
    private static final String ATTACHMENT_VISUALS = "gt6modern_attachment_visuals";
    private static final String SIDE_CONFIGURATION = "gt6modern_item_pipe_sides";
    private static final int VALID_SIDE_MASK = 0b11_1111;

    private boolean omitEmptyRetrieverForgeData;
    private CompoundTag unreadableRetrieverSnapshot;
    public boolean hasUnreadableRetrieverSnapshot() { return unreadableRetrieverSnapshot != null; }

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
    private int disabledInputs;
    private int disabledOutputs;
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
        if (hasUnreadableRetrieverSnapshot() || side == null || !(neighbor instanceof BrassItemPipeBlockEntity)) {
            return false;
        }
        return attachments.accessPolicy(AttachmentDirections.attachmentSide(side))
                .allowsConnection()
            && TypedTransportNodeHost.super.canConnectTransport(side, neighbor);
    }

    public IItemHandler conveyorSource(Direction side) {
        if (side == null) return null;
        return org.gt6modern.neoforge.attachment.ConveyorCoverHosts.ownedSource(
            itemHandler(side), (slot, stack) -> unavailableItemOwner() ? stack.copy() : inventory.insertItem(slot, stack, false));
    }

    public IItemHandler itemHandler(Direction side) {
        return guardedRetrieverHandler(side == null ? inventory : sidedHandlers.get(side));
    }

    private boolean unavailableItemOwner() {
        return hasUnreadableRetrieverSnapshot() || isRemoved()
            || getLevel() instanceof ServerLevel server
                && !org.gt6modern.neoforge.attachment.ConveyorCoverHosts.current(server, this);
    }

    private IItemHandler guardedRetrieverHandler(IItemHandler delegate) {
        return new IItemHandler() {
            @Override public int getSlots() { return delegate.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) { return unavailableItemOwner() ? ItemStack.EMPTY : delegate.getStackInSlot(slot).copy(); }
            @Override public int getSlotLimit(int slot) { return delegate.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return !unavailableItemOwner() && delegate.isItemValid(slot, stack); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return unavailableItemOwner() ? stack.copy() : delegate.insertItem(slot, stack, simulate);
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return unavailableItemOwner() ? ItemStack.EMPTY : delegate.extractItem(slot, amount, simulate);
            }
        };
    }

    /**
     * Read-only projection of the real stack-transfer budget in the supplied server epoch.
     * Legacy PipeItem progress is transfer count * 64 / capacity * 64, not moved item count.
     * An expired window reads zero without resetting the persisted counter or dirtying the host.
     */
    public SensorReading progressSensorReading(long gameTime) {
        if (hasUnreadableRetrieverSnapshot()) return SensorReading.ZERO;
        return BrassItemPipeProgress.reading(
            counterWindow, transfersThisWindow, TRANSFER_CAPACITY_PER_SECOND, gameTime);
    }

    public int lastTransferredItems() {
        return lastTransferredItems;
    }

    public long observedServerTicks() {
        return observedServerTicks;
    }

    /**
     * Cycles one face through the legacy empty-hand temporary-tool states:
     * open, input-only, output-only and closed. Physical connectivity is not
     * part of this state; these masks gate transfer direction only.
     */
    void cycleSideConfiguration(Direction side) {
        int bit = sideBit(side);
        boolean inputDisabled = (disabledInputs & bit) != 0;
        boolean outputDisabled = (disabledOutputs & bit) != 0;
        if (!inputDisabled && !outputDisabled) {
            disabledOutputs |= bit;
        } else if (!inputDisabled) {
            disabledInputs |= bit;
            disabledOutputs &= ~bit;
        } else if (!outputDisabled) {
            disabledOutputs |= bit;
        } else {
            disabledInputs &= ~bit;
            disabledOutputs &= ~bit;
        }
        sideConfigurationChanged();
    }

    int disabledInputs() {
        return disabledInputs;
    }

    int disabledOutputs() {
        return disabledOutputs;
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
        if (hasUnreadableRetrieverSnapshot()) return;
        refreshAttachmentControl(level);
        org.gt6modern.neoforge.attachment.ConveyorCoverRuntime.tick(level, this);
        org.gt6modern.neoforge.attachment.RobotArmCoverRuntime.tick(level, this);
        org.gt6modern.neoforge.attachment.RetrieverCoverRuntime.tick(level, this);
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
        var signalView = org.gt6modern.neoforge.attachment.ConveyorCoverHosts.signalView(level, this);
        attachments.refreshHostState(side -> {
            Direction direction = AttachmentDirections.direction(side);
            return signalView.getSignal(getBlockPos().relative(direction), direction);
        });
    }

    private int sendToAdjacentInventory(
        ServerLevel level,
        IItemHandler source,
        Direction excludedSide
    ) {
        return sendToAdjacentInventory(source, excludedSide, side -> {
            BlockPos neighborPosition = getBlockPos().relative(side);
            BlockEntity neighbor = level.getBlockEntity(neighborPosition);
            if (neighbor instanceof TypedTransportNodeHost typed
                && transportType().familyId().equals(typed.transportType().familyId())) {
                return null;
            }
            return level.getCapability(
                Capabilities.ItemHandler.BLOCK,
                neighborPosition,
                side.getOpposite()
            );
        });
    }

    int sendToAdjacentInventory(
        IItemHandler source,
        Direction excludedSide,
        Function<Direction, IItemHandler> destinationForSide
    ) {
        ItemStack candidate = source.getStackInSlot(0);
        if (candidate.isEmpty()) {
            return 0;
        }
        for (Direction side : Direction.values()) {
            if (side == excludedSide || isOutputDisabled(side)) {
                continue;
            }
            if (!attachments.allowsItemExtract(
                    AttachmentDirections.attachmentSide(side),
                    candidate
                )) {
                continue;
            }
            IItemHandler destination = destinationForSide.apply(side);
            if (destination != null) {
                int moved = TransactionalItemTransfer.move(source, 0, destination, 64);
                if (moved > 0) {
                    return moved;
                }
            }
        }
        return 0;
    }

    boolean capacityAvailable(long gameTime) {
        prepareCounterWindow(gameTime);
        return transfersThisWindow < TRANSFER_CAPACITY_PER_SECOND;
    }

    void incrementTransferCounter(long gameTime) {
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

    Direction receivedFrom() {
        return receivedFrom;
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
        data.putInt(DISABLED_INPUTS, disabledInputs);
        data.putInt(DISABLED_OUTPUTS, disabledOutputs);
        return data;
    }

    void loadPipeData(CompoundTag data, HolderLookup.Provider registries) {
        int schema = data.getInt(SCHEMA_VERSION);
        if (schema != 1 && schema != PERSISTENCE_SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                "Unsupported Brass Item Pipe schema: " + schema
            );
        }
        if (!data.contains(INVENTORY, Tag.TAG_COMPOUND)
            || !data.contains(COUNTER_WINDOW, Tag.TAG_LONG)
            || !data.contains(TRANSFERS, Tag.TAG_INT)) {
            throw new IllegalArgumentException("Incomplete Brass Item Pipe state");
        }
        if (data.contains(RECEIVED_FROM) && !data.contains(RECEIVED_FROM, Tag.TAG_STRING)) {
            throw new IllegalArgumentException("Invalid saved item-pipe side type");
        }
        Direction loadedReceivedFrom = data.contains(RECEIVED_FROM, Tag.TAG_STRING)
            ? Direction.byName(data.getString(RECEIVED_FROM))
            : null;
        if (data.contains(RECEIVED_FROM, Tag.TAG_STRING) && loadedReceivedFrom == null) {
            throw new IllegalArgumentException("Invalid saved item-pipe side");
        }
        long loadedCounterWindow = data.getLong(COUNTER_WINDOW);
        int loadedTransfers = data.getInt(TRANSFERS);
        if (loadedTransfers < 0 || loadedTransfers > TRANSFER_CAPACITY_PER_SECOND) {
            throw new IllegalArgumentException("Invalid item-pipe transfer counter");
        }
        int loadedDisabledInputs;
        int loadedDisabledOutputs;
        if (schema == 1) {
            loadedDisabledInputs = 0;
            loadedDisabledOutputs = 0;
        } else {
            if (!data.contains(DISABLED_INPUTS, Tag.TAG_INT)
                || !data.contains(DISABLED_OUTPUTS, Tag.TAG_INT)) {
                throw new IllegalArgumentException("Incomplete item-pipe side configuration");
            }
            loadedDisabledInputs = data.getInt(DISABLED_INPUTS);
            loadedDisabledOutputs = data.getInt(DISABLED_OUTPUTS);
            validateSideMasks(loadedDisabledInputs, loadedDisabledOutputs);
        }
        ItemStackHandler loadedInventory = readInventory(data.getCompound(INVENTORY), registries);

        inventory.setStackInSlot(0, loadedInventory.getStackInSlot(0));
        receivedFrom = loadedReceivedFrom;
        counterWindow = loadedCounterWindow;
        transfersThisWindow = loadedTransfers;
        disabledInputs = loadedDisabledInputs;
        disabledOutputs = loadedDisabledOutputs;
    }

    private static ItemStackHandler readInventory(
        CompoundTag savedInventory,
        HolderLookup.Provider registries
    ) {
        if (!savedInventory.contains("Size", Tag.TAG_INT)
            || savedInventory.getInt("Size") != 1
            || !savedInventory.contains("Items", Tag.TAG_LIST)) {
            throw new IllegalArgumentException("Invalid Brass Item Pipe inventory");
        }
        ListTag items = savedInventory.getList("Items", Tag.TAG_COMPOUND);
        if (items.size() > 1) {
            throw new IllegalArgumentException("Invalid Brass Item Pipe inventory slots");
        }
        if (items.size() == 1 && (!items.getCompound(0).contains("Slot", Tag.TAG_INT)
            || items.getCompound(0).getInt("Slot") != 0)) {
            throw new IllegalArgumentException("Invalid Brass Item Pipe inventory slot");
        }
        ItemStackHandler loadedInventory = new ItemStackHandler(1);
        loadedInventory.deserializeNBT(registries, savedInventory);
        if (!loadedInventory.serializeNBT(registries).equals(savedInventory)) {
            throw new IllegalArgumentException("Invalid Brass Item Pipe inventory entry");
        }
        return loadedInventory;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (unreadableRetrieverSnapshot != null) {
            // saveWithoutMetadata writes components after this hook. Empty its optional
            // projection so that final engine write cannot overwrite the retained raw field.
            setComponents(net.minecraft.core.component.DataComponentMap.EMPTY);
            for (String key : java.util.List.copyOf(tag.getAllKeys())) tag.remove(key);
            tag.merge(unreadableRetrieverSnapshot.copy());
            return;
        }
        if (omitEmptyRetrieverForgeData && tag.contains("NeoForgeData", Tag.TAG_COMPOUND)
                && tag.getCompound("NeoForgeData").isEmpty()) tag.remove("NeoForgeData");
        tag.put(PIPE_DATA, savePipeData(registries));
        tag.put(ATTACHMENTS, attachments.savePersistent());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        boolean guarded = hasUnreadableRetrieverSnapshot()
            || java.util.Arrays.stream(org.gt6modern.core.attachment.AttachmentSide.values()).anyMatch(side ->
                attachments.attachment(side).map(cover -> org.gt6modern.core.attachment.RetrieverCoverState.isRetriever(cover.id())).orElse(false))
            || org.gt6modern.neoforge.attachment.RetrieverCoverSamples.containsRetriever(tag.get(ATTACHMENTS));
        if (guarded) {
            if (!org.gt6modern.neoforge.attachment.RetrieverCoverSamples.completeOwnerEnvelope(tag, false)) {
                if (unreadableRetrieverSnapshot == null) {
                    boolean paid = java.util.Arrays.stream(org.gt6modern.core.attachment.AttachmentSide.values()).anyMatch(side ->
                        attachments.attachment(side).map(cover -> org.gt6modern.core.attachment.RetrieverCoverState.isRetriever(cover.id())).orElse(false));
                    unreadableRetrieverSnapshot = paid ? saveWithoutMetadata(registries).copy() : tag.copy();
                }
                return; // An empty/partial update is never permission to discard an opaque paid record.
            }
            try {
                org.gt6modern.neoforge.attachment.RetrieverCoverSamples.validateOwnerEnvelope(tag, false, registries);
                // Validate the entire record on a fresh, detached owner before touching this one.
                var staged = new BrassItemPipeBlockEntity(getBlockPos(), getBlockState());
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
        loadReadable(tag, registries);
        unreadableRetrieverSnapshot = null;
    }

    private void loadReadable(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(PIPE_DATA) && !tag.contains(PIPE_DATA, Tag.TAG_COMPOUND))
            throw new IllegalArgumentException("Item pipe envelope must be a compound");
        if (tag.contains(PIPE_DATA, Tag.TAG_COMPOUND)) {
            loadPipeData(tag.getCompound(PIPE_DATA), registries);
        }
        if (tag.contains(ATTACHMENTS) && !tag.contains(ATTACHMENTS, Tag.TAG_COMPOUND))
            throw new IllegalArgumentException("Attachment envelope must be a compound");
        if (tag.contains(ATTACHMENTS, Tag.TAG_COMPOUND)) {
            attachments.loadPersistent(tag.getCompound(ATTACHMENTS));
        }
        applyAttachmentVisuals(tag);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put(ATTACHMENT_VISUALS, attachments.createVisualUpdateTag());
        tag.put(SIDE_CONFIGURATION, sideConfigurationTag());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        applyAttachmentVisuals(tag);
        applySideConfigurationUpdate(tag);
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

    private void sideConfigurationChanged() {
        setChanged();
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = getBlockState();
        level.sendBlockUpdated(getBlockPos(), state, state, Block.UPDATE_CLIENTS);
    }

    private CompoundTag sideConfigurationTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(DISABLED_INPUTS, disabledInputs);
        tag.putInt(DISABLED_OUTPUTS, disabledOutputs);
        return tag;
    }

    private void applySideConfigurationUpdate(CompoundTag tag) {
        if (!tag.contains(SIDE_CONFIGURATION, Tag.TAG_COMPOUND)) {
            return;
        }
        CompoundTag configuration = tag.getCompound(SIDE_CONFIGURATION);
        if (!configuration.contains(DISABLED_INPUTS, Tag.TAG_INT)
            || !configuration.contains(DISABLED_OUTPUTS, Tag.TAG_INT)) {
            return;
        }
        int inputs = configuration.getInt(DISABLED_INPUTS);
        int outputs = configuration.getInt(DISABLED_OUTPUTS);
        try {
            validateSideMasks(inputs, outputs);
        } catch (IllegalArgumentException ignored) {
            return;
        }
        disabledInputs = inputs;
        disabledOutputs = outputs;
    }

    private boolean isInputDisabled(Direction side) {
        return (disabledInputs & sideBit(side)) != 0;
    }

    private boolean isOutputDisabled(Direction side) {
        return (disabledOutputs & sideBit(side)) != 0;
    }

    private static void validateSideMasks(int inputs, int outputs) {
        if ((inputs & ~VALID_SIDE_MASK) != 0 || (outputs & ~VALID_SIDE_MASK) != 0) {
            throw new IllegalArgumentException("Invalid item-pipe side mask");
        }
    }

    private static int sideBit(Direction side) {
        return switch (java.util.Objects.requireNonNull(side, "side")) {
            case DOWN -> 0b00_0001;
            case UP -> 0b00_0010;
            case NORTH -> 0b00_0100;
            case SOUTH -> 0b00_1000;
            case WEST -> 0b01_0000;
            case EAST -> 0b10_0000;
        };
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
            if (isInputDisabled(side) || !attachments.allowsItemInsert(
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
            if (isOutputDisabled(side) || !attachments.allowsItemExtract(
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
            return !isInputDisabled(side) && attachments.allowsItemInsert(
                AttachmentDirections.attachmentSide(side),
                stack
            ) && inventory.isItemValid(slot, stack);
        }
    }
}
