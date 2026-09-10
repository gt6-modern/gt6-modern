// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;

/**
 * Common base for transport block entities that own the six-side
 * attachment component. Centralizes the persistent save/load keys, the
 * client visual-update sync, and the update-packet plumbing so concrete
 * pipes only supply their own payload and change notification.
 */
public abstract class SideAttachmentBlockEntity extends BlockEntity
        implements SideAttachmentHost {
    protected static final String ATTACHMENTS = "gt6modern_attachments";
    protected static final String ATTACHMENT_VISUALS = "gt6modern_attachment_visuals";

    protected final SideAttachmentComponent attachments =
        new SideAttachmentComponent(Gt6Attachments.REGISTRY, this::attachmentChanged);

    protected SideAttachmentBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public final SideAttachmentComponent attachments() {
        return attachments;
    }

    /** Notification invoked whenever the attachment component mutates. */
    protected abstract void attachmentChanged();

    /** The {@link SideAttachmentHost} default support contract, callable by subclasses. */
    protected final boolean defaultSupportsAttachment(AttachmentHostRequirement requirement) {
        return SideAttachmentHost.super.supportsAttachment(requirement);
    }

    /** Stores the persistent attachment state under the shared key. */
    protected final void putAttachments(CompoundTag tag) {
        tag.put(ATTACHMENTS, attachments.savePersistent());
    }

    /** Loads the persistent attachment state, if present. */
    protected final void loadAttachments(CompoundTag tag) {
        if (tag.contains(ATTACHMENTS, Tag.TAG_COMPOUND)) {
            attachments.loadPersistent(tag.getCompound(ATTACHMENTS));
        }
    }

    /** Applies a client visual update, refreshing the block when visuals changed. */
    protected final void applyAttachmentVisuals(CompoundTag tag) {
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
                Block.UPDATE_CLIENTS
            );
        }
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
}
