// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.EnumMap;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.PolicyGatedItemHandler;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** An insertion-only remote proxy: no local slots and no autonomous item transfer. */
public final class LongDistanceItemPipelineBlockEntity extends BlockEntity implements SideAttachmentHost {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("gt6modern.item_pipeline");
    private boolean stopped;
    private BlockPos targetHint;
    private final SideAttachmentComponent attachments = new SideAttachmentComponent(Gt6Attachments.REGISTRY, this::coverChanged);
    private final EnumMap<Direction, IItemHandler> sidedHandlers = new EnumMap<>(Direction.class);
    private final IItemHandler raw = new IItemHandler() {
        @Override public int getSlots() { return LongDistanceItemPipelines.slots(LongDistanceItemPipelineBlockEntity.this); }
        @Override public ItemStack getStackInSlot(int slot) { return LongDistanceItemPipelines.stackInSlot(LongDistanceItemPipelineBlockEntity.this, slot); }
        @Override public int getSlotLimit(int slot) { return LongDistanceItemPipelines.slotLimit(LongDistanceItemPipelineBlockEntity.this, slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return LongDistanceItemPipelines.valid(LongDistanceItemPipelineBlockEntity.this, slot, stack); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return LongDistanceItemPipelines.insert(LongDistanceItemPipelineBlockEntity.this, slot, stack, simulate);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
    };

    public LongDistanceItemPipelineBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.LONG_DISTANCE_ITEM_PIPELINE.get(), pos, state);
        // Install gates even on currently bare faces: capabilities held across later cover changes stay gated.
        for (Direction side : Direction.values()) {
            sidedHandlers.put(side, new PolicyGatedItemHandler(raw, attachments, AttachmentDirections.attachmentSide(side)));
        }
    }
    public IItemHandler itemHandler(Direction side) { return side == null ? raw : sidedHandlers.get(side); }
    @Override public SideAttachmentComponent attachments() { return attachments; }
    @Override public boolean supportsAttachment(AttachmentHostRequirement requirement) {
        return requirement == AttachmentHostRequirement.ITEM || SideAttachmentHost.super.supportsAttachment(requirement);
    }
    @Override public boolean supportsMachineControl() { return true; }
    @Override public void setMachineOn(boolean on) { setStopped(!on); }
    public boolean stopped() { return stopped; }
    Optional<BlockPos> targetHint() { return Optional.ofNullable(targetHint); }
    void setTargetHint(BlockPos hint) {
        BlockPos immutable = hint == null ? null : hint.immutable();
        if (java.util.Objects.equals(targetHint, immutable)) return;
        targetHint = immutable;
        setChanged();
    }
    public void setStopped(boolean stopped) {
        if (level != null && level.isClientSide || this.stopped == stopped) return;
        this.stopped = stopped;
        setChanged();
        // The network updates source eligibility without releasing its receiver claim.
        LongDistanceItemPipelines.endpointChanged(this);
    }
    private int incomingSignal(AttachmentSide side) {
        Direction direction = AttachmentDirections.direction(side);
        return level.getSignal(worldPosition.relative(direction), direction);
    }
    public void refreshMachineControl() {
        if (level != null && !level.isClientSide) attachments.refreshMachineControl(this::incomingSignal, this::setMachineOn);
    }
    public static void serverTick(Level level, BlockPos pos, BlockState state, LongDistanceItemPipelineBlockEntity endpoint) {
        // Covers keep their established pre-tick timing; no pipeline scan or transfer runs here.
        endpoint.attachments.refreshHostState(endpoint::incomingSignal);
        endpoint.refreshMachineControl();
    }
    private void coverChanged() {
        setChanged();
        if (level == null || level.isClientSide) return;
        refreshMachineControl();
        level.invalidateCapabilities(worldPosition);
        BlockState state = getBlockState();
        level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        level.updateNeighborsAt(worldPosition, state.getBlock());
    }
    void loadPortableCovers(CompoundTag covers) {
        // ItemPipelineState has validated the whole component before this single commit.
        attachments.loadPersistent(covers);
        coverChanged();
    }
    @Override public void onLoad() {
        super.onLoad();
        LongDistanceItemPipelines.endpointChanged(this);
        refreshMachineControl();
    }
    @Override public void setRemoved() {
        super.setRemoved();
        LongDistanceItemPipelines.removed(level, worldPosition);
    }
    @Override public void setBlockState(BlockState state) {
        BlockState before = getBlockState();
        super.setBlockState(state);
        if (before.hasProperty(BlockStateProperties.FACING) && state.hasProperty(BlockStateProperties.FACING)
                && before.getValue(BlockStateProperties.FACING) != state.getValue(BlockStateProperties.FACING)) setTargetHint(null);
        LongDistanceItemPipelines.endpointChanged(this);
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(ItemPipelineState.WORLD_KEY, ItemPipelineState.saveWorld(stopped, targetHint, worldPosition, attachments));
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        try {
            var loaded = ItemPipelineState.readWorld(tag, worldPosition);
            if (loaded.isEmpty()) return;
            var state = loaded.orElseThrow();
            attachments.loadPersistent(state.covers());
            stopped = state.stopped();
            targetHint = state.targetHint();
        } catch (IllegalArgumentException invalid) {
            LOGGER.warn("Ignoring invalid item pipeline state: {}", invalid.getMessage());
            return;
        }
        LongDistanceItemPipelines.endpointChanged(this);
        refreshMachineControl();
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("gt6modern_cover_visuals", attachments.createVisualUpdateTag());
        return tag;
    }
    @Override public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        if (!tag.contains("gt6modern_cover_visuals", Tag.TAG_COMPOUND)) return;
        try { attachments.applyVisualUpdateTag(tag.getCompound("gt6modern_cover_visuals")); }
        catch (IllegalArgumentException invalid) { LOGGER.warn("Ignoring invalid item pipeline visuals: {}", invalid.getMessage()); }
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        if (!packet.getTag().isEmpty()) handleUpdateTag(packet.getTag(), registries);
    }
}
