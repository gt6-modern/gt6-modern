// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment.covers;

import java.util.Optional;
import org.gt6modern.core.attachment.AttachmentBehavior;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentInteractionAction;
import org.gt6modern.core.attachment.AttachmentInteractionResult;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;

/** Host-wide redstone controller matching legacy CoverControllerCovers. */
public final class CoverControllerBehavior implements AttachmentBehavior {
    public static final AttachmentId ID = AttachmentId.gt6Modern("cover_controller");
    public static final String MODE_FIELD = "mode";
    public static final NamespacedId MODE_CHANGED = new NamespacedId(
        "gt6modern",
        "cover/cover_controller_mode_changed"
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
            AttachmentFields.of(MODE_FIELD, CoverControllerMode.INPUT_ON.serializedName())
        );
    }

    @Override
    public SideAttachment validate(SideAttachment attachment) {
        if (!ID.equals(attachment.id())) {
            throw new IllegalArgumentException("Wrong Cover Controller identity");
        }
        if (!attachment.configuration().values().isEmpty()
            || attachment.state().values().size() != 1) {
            throw new IllegalArgumentException("Unexpected Cover Controller fields");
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
        CoverControllerMode next = mode(attachment).opposite();
        return AttachmentInteractionResult.handled(
            attachment.withState(AttachmentFields.of(MODE_FIELD, next.serializedName())),
            MODE_CHANGED
        );
    }

    @Override
    public Optional<Boolean> controlledHostStopped(
        AttachmentSide side,
        SideAttachment attachment,
        int incomingSignal
    ) {
        validate(attachment);
        if (incomingSignal < 0 || incomingSignal > 15) {
            throw new IllegalArgumentException(
                "Incoming Cover Controller signal outside 0..15: " + incomingSignal
            );
        }
        boolean powered = incomingSignal > 0;
        boolean worksWhenInputOff = mode(attachment) == CoverControllerMode.INPUT_OFF;
        return Optional.of(powered == worksWhenInputOff);
    }

    @Override
    public AttachmentFields visualState(SideAttachment attachment) {
        return AttachmentFields.of(MODE_FIELD, mode(validate(attachment)).serializedName());
    }

    public CoverControllerMode mode(SideAttachment attachment) {
        if (!ID.equals(attachment.id())) {
            throw new IllegalArgumentException("Wrong Cover Controller identity");
        }
        return CoverControllerMode.parse(attachment.state().require(MODE_FIELD));
    }
}
