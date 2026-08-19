// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment.covers;

import org.gt6modern.core.attachment.AttachmentAccessPolicy;
import org.gt6modern.core.attachment.AttachmentBehavior;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentHostState;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentInteractionAction;
import org.gt6modern.core.attachment.AttachmentInteractionResult;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;

/** Connection and resource gate matching the legacy normal/inverted Shutter. */
public final class ShutterCoverBehavior implements AttachmentBehavior {
    public static final AttachmentId ID = AttachmentId.gt6Modern("shutter_cover");
    public static final String MODE_FIELD = "mode";
    public static final NamespacedId MODE_CHANGED = new NamespacedId(
        "gt6modern",
        "cover/shutter_mode_changed"
    );

    @Override
    public AttachmentId id() {
        return ID;
    }

    @Override
    public SideAttachment defaultAttachment() {
        return new SideAttachment(
            ID,
            AttachmentFields.empty(),
            AttachmentFields.of(MODE_FIELD, ShutterMode.NORMAL.serializedName())
        );
    }

    @Override
    public SideAttachment validate(SideAttachment attachment) {
        if (!ID.equals(attachment.id())) {
            throw new IllegalArgumentException("Wrong Shutter identity");
        }
        if (!attachment.configuration().values().isEmpty()
            || attachment.state().values().size() != 1) {
            throw new IllegalArgumentException("Unexpected Shutter fields");
        }
        mode(attachment);
        return attachment;
    }

    @Override
    public AttachmentInteractionResult interact(
        AttachmentSide side,
        SideAttachment attachment,
        AttachmentInteraction interaction
    ) {
        validate(attachment);
        if (interaction.action() != AttachmentInteractionAction.USE) {
            return AttachmentInteractionResult.ignored(attachment);
        }
        ShutterMode next = mode(attachment).opposite();
        return AttachmentInteractionResult.handled(
            attachment.withState(AttachmentFields.of(MODE_FIELD, next.serializedName())),
            MODE_CHANGED
        );
    }

    @Override
    public AttachmentAccessPolicy accessPolicy(
        AttachmentSide side,
        SideAttachment attachment,
        AttachmentHostState hostState
    ) {
        return blocked(attachment, hostState)
            ? AttachmentAccessPolicy.BLOCK_ALL
            : AttachmentAccessPolicy.ALLOW_ALL;
    }

    @Override
    public AttachmentFields visualState(SideAttachment attachment) {
        return AttachmentFields.of(MODE_FIELD, mode(validate(attachment)).serializedName());
    }

    public boolean blocked(SideAttachment attachment, AttachmentHostState hostState) {
        boolean normal = mode(validate(attachment)) == ShutterMode.NORMAL;
        return normal == hostState.stopped();
    }

    public ShutterMode mode(SideAttachment attachment) {
        if (!ID.equals(attachment.id())) {
            throw new IllegalArgumentException("Wrong Shutter identity");
        }
        return ShutterMode.parse(attachment.state().require(MODE_FIELD));
    }
}
