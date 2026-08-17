// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment.covers;

import java.util.Map;
import org.gt6modern.core.attachment.AttachmentBehavior;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentInteractionAction;
import org.gt6modern.core.attachment.AttachmentInteractionResult;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.registry.NamespacedId;

/** Exact semantic controls for the legacy constant Redstone Emitter cover. */
public final class RedstoneEmitterCoverBehavior implements AttachmentBehavior {
    public static final AttachmentId ID = AttachmentId.gt6Modern("redstone_emitter_cover");
    public static final NamespacedId CUTTER_TOOL = new NamespacedId("minecraft", "shears");
    public static final NamespacedId SIGNAL_CHANGED = new NamespacedId(
        "gt6modern",
        "cover/redstone_emitter_signal_changed"
    );
    public static final NamespacedId OUTPUT_MODE_CHANGED = new NamespacedId(
        "gt6modern",
        "cover/redstone_emitter_output_mode_changed"
    );
    private static final String STRONG = "strong";
    private static final String SIGNAL = "signal";

    @Override
    public AttachmentId id() {
        return ID;
    }

    @Override
    public SideAttachment defaultAttachment() {
        return new SideAttachment(
            ID,
            AttachmentFields.of(STRONG, "0"),
            AttachmentFields.of(SIGNAL, "0")
        );
    }

    @Override
    public SideAttachment validate(SideAttachment attachment) {
        if (!ID.equals(attachment.id())) {
            throw new IllegalArgumentException("Wrong Redstone Emitter identity");
        }
        if (attachment.configuration().values().size() != 1
            || attachment.state().values().size() != 1) {
            throw new IllegalArgumentException("Unexpected Redstone Emitter fields");
        }
        parseBoolean(attachment.configuration().require(STRONG), STRONG);
        signal(attachment);
        return attachment;
    }

    @Override
    public AttachmentInteractionResult interact(
        AttachmentSide side,
        SideAttachment attachment,
        AttachmentInteraction interaction
    ) {
        validate(attachment);
        if (interaction.action() == AttachmentInteractionAction.TOOL) {
            if (!CUTTER_TOOL.equals(interaction.toolId().orElseThrow())) {
                return AttachmentInteractionResult.ignored(attachment);
            }
            boolean nextStrong = !strong(attachment);
            return AttachmentInteractionResult.handled(
                attachment.withConfiguration(AttachmentFields.of(
                    STRONG,
                    nextStrong ? "1" : "0"
                )),
                OUTPUT_MODE_CHANGED
            );
        }
        if (interaction.action() != AttachmentInteractionAction.USE) {
            return AttachmentInteractionResult.ignored(attachment);
        }

        int current = signal(attachment);
        int next = clickedSignal(current, interaction.faceU(), interaction.faceV());
        if (next == current) {
            return AttachmentInteractionResult.ignored(attachment);
        }
        return AttachmentInteractionResult.handled(
            attachment.withState(AttachmentFields.of(SIGNAL, Integer.toString(next))),
            SIGNAL_CHANGED
        );
    }

    @Override
    public AttachmentFields visualState(SideAttachment attachment) {
        return AttachmentFields.of(SIGNAL, Integer.toString(signal(validate(attachment))));
    }

    public int weakSignal(SideAttachment attachment) {
        return signal(validate(attachment));
    }

    public int strongSignal(SideAttachment attachment) {
        return strong(validate(attachment)) ? signal(attachment) : 0;
    }

    public boolean strong(SideAttachment attachment) {
        validateIdentity(attachment);
        return parseBoolean(attachment.configuration().require(STRONG), STRONG);
    }

    public int signal(SideAttachment attachment) {
        validateIdentity(attachment);
        int signal;
        try {
            signal = Integer.parseInt(attachment.state().require(SIGNAL));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid Redstone Emitter signal", exception);
        }
        if (signal < 0 || signal > 15) {
            throw new IllegalArgumentException("Redstone Emitter signal outside 0..15: " + signal);
        }
        return signal;
    }

    static int clickedSignal(int current, int faceU, int faceV) {
        if (faceV >= 1 && faceV <= 4) {
            if (faceU >= 1 && faceU <= 4) {
                return current == 0 ? 15 : current - 1;
            }
            if (faceU >= 12 && faceU <= 15) {
                return current == 15 ? 0 : current + 1;
            }
        }
        if (faceV >= 9 && faceV <= 12 && faceU >= 2 && faceU <= 14) {
            int bit = faceU <= 5 ? 8 : faceU <= 8 ? 4 : faceU <= 11 ? 2 : 1;
            return current ^ bit;
        }
        return current;
    }

    private static boolean parseBoolean(String value, String field) {
        if (value.equals("0")) {
            return false;
        }
        if (value.equals("1")) {
            return true;
        }
        throw new IllegalArgumentException(
            "Redstone Emitter " + field + " must be 0 or 1: " + value
        );
    }

    private static void validateIdentity(SideAttachment attachment) {
        if (!ID.equals(attachment.id())) {
            throw new IllegalArgumentException("Wrong Redstone Emitter identity");
        }
    }
}
