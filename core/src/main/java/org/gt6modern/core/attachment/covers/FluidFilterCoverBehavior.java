// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment.covers;

import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentHostState;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;

/** Fluid-registry filter matching the legacy NBT-insensitive Fluid Filter cover. */
public final class FluidFilterCoverBehavior extends ResourceFilterCoverBehavior {
    public static final AttachmentId ID = AttachmentId.gt6Modern("fluid_filter_cover");

    public FluidFilterCoverBehavior() {
        super(ID);
    }

    @Override
    public boolean allowsFluidFill(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId fluidId
    ) {
        return allowsResource(attachment, fluidId);
    }

    @Override
    public boolean allowsFluidFill(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId fluidId,
        AttachmentHostState hostState
    ) {
        return !hostState.stopped() && allowsResource(attachment, fluidId);
    }

    @Override
    public boolean allowsFluidDrain(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId fluidId
    ) {
        return allowsResource(attachment, fluidId);
    }

    @Override
    public boolean allowsFluidDrain(
        AttachmentSide side,
        SideAttachment attachment,
        NamespacedId fluidId,
        AttachmentHostState hostState
    ) {
        return !hostState.stopped() && allowsResource(attachment, fluidId);
    }
}
