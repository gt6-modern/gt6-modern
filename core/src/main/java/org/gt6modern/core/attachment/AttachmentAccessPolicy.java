// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment;

/** Behavior hooks for the resource and topology operations a cover may intercept. */
public record AttachmentAccessPolicy(
    boolean allowsConnection,
    boolean allowsItemInsert,
    boolean allowsItemExtract,
    boolean allowsFluidFill,
    boolean allowsFluidDrain
) {
    public static final AttachmentAccessPolicy ALLOW_ALL = new AttachmentAccessPolicy(
        true,
        true,
        true,
        true,
        true
    );

    public static final AttachmentAccessPolicy BLOCK_ALL = new AttachmentAccessPolicy(
        false,
        false,
        false,
        false,
        false
    );
}
