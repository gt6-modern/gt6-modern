// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment.covers;

import org.gt6modern.core.attachment.AttachmentAccessPolicy;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentHostState;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;

/** Item-registry filter matching the legacy NBT-insensitive Item Filter cover. */
public final class ItemFilterCoverBehavior extends ResourceFilterCoverBehavior {
    public static final AttachmentId ID = AttachmentId.gt6Modern("item_filter_cover");
    private static final AttachmentAccessPolicy POLICY = new AttachmentAccessPolicy(
        false,
        true,
        true,
        true,
        true
    );

    public ItemFilterCoverBehavior() {
        super(ID);
    }

    @Override
    public AttachmentAccessPolicy accessPolicy(
        AttachmentSide side,
        SideAttachment attachment
    ) {
        validate(attachment);
        return POLICY;
    }

    @Override
    public boolean allowsItemInsert(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId itemId
    ) {
        return allowsResource(attachment, itemId);
    }

    @Override
    public boolean allowsItemInsert(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId itemId,
        AttachmentHostState hostState
    ) {
        return !hostState.stopped() && allowsResource(attachment, itemId);
    }

    @Override
    public boolean allowsItemExtract(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId itemId
    ) {
        return allowsResource(attachment, itemId);
    }

    @Override
    public boolean allowsItemExtract(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId itemId,
        AttachmentHostState hostState
    ) {
        return !hostState.stopped() && allowsResource(attachment, itemId);
    }
}
