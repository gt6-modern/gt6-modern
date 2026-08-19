// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

/** Host-wide semantic state shared by every attachment face. */
public record AttachmentHostState(boolean stopped) {
    public static final AttachmentHostState RUNNING = new AttachmentHostState(false);
    public static final AttachmentHostState STOPPED = new AttachmentHostState(true);

    public static AttachmentHostState of(boolean stopped) {
        return stopped ? STOPPED : RUNNING;
    }
}
