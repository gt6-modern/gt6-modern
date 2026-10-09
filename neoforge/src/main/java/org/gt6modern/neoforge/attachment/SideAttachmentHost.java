// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentSide;

/** A BlockEntity that owns the six-side attachment component. */
public interface SideAttachmentHost {
    SideAttachmentComponent attachments();

    default boolean supportsAttachment(AttachmentHostRequirement requirement) {
        return requirement == AttachmentHostRequirement.ANY_TICKING
            || requirement == AttachmentHostRequirement.RUNNING_STATE;
    }

    /**
     * Reports whether this host can be commanded on/off by a Redstone Machine Switch.
     * Defaults to unsupported so pipes, sensors and other non-machine hosts do not
     * admit {@code CoverControllerRedstone} by the generic RUNNING_STATE requirement.
     */
    default boolean supportsMachineControl() {
        return false;
    }

    /**
     * Reports whether an attachment may be installed on the given side. Defaults to
     * permitting every side so existing hosts keep their prior behavior.
     */
    default boolean canInstallAttachment(AttachmentSide side) {
        return true;
    }

    /**
     * Applies a machine on/off command from an installed Redstone Machine Switch. Hosts
     * that support machine control override this. The default fails loudly so an
     * accidental invocation on a host that never advertised support is not silently
     * treated as a successful, ignored command.
     */
    default void setMachineOn(boolean on) {
        throw new UnsupportedOperationException(
            "Host does not support machine control"
        );
    }

    /**
     * Reads the current selector attachment mode for this host. Hosts that support
     * selector attachments override this. The default fails loudly so an accidental
     * invocation on a host that never advertised support is not silently treated as a
     * valid mode value.
     */
    default int attachmentMode() {
        throw new UnsupportedOperationException(
            "Host does not support attachment modes"
        );
    }

    /**
     * Applies a selector attachment mode to this host. Hosts that support selector
     * attachments override this. The default fails loudly so an accidental invocation
     * on a host that never advertised support is not silently ignored.
     */
    default void setAttachmentMode(int mode) {
        throw new UnsupportedOperationException(
            "Host does not support attachment modes"
        );
    }
}
