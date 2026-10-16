// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import org.gt6modern.core.registry.NamespacedId;

/** Six designs within the existing versioned attachment envelope; no new save schema. */
public final class CraftingCoverState {
    public static final AttachmentId ID = AttachmentId.gt6Modern("cover_crafting");
    public static final NamespacedId ITEM_ID = new NamespacedId("gt6modern", "standalone_multi_item_technological_1001");
    public static final int DESIGN_COUNT = 6;
    public static final int CHISEL_COST = 100;
    public static final int CROWBAR_COST = 10_000;

    private CraftingCoverState() { }

    public static boolean isCrafting(AttachmentId id) { return ID.equals(id); }

    /** Old catalog modes 0..15 remain legal and are not rewritten merely for display. */
    public static int design(int mode) {
        if (mode < 0 || mode > 15) throw new IllegalArgumentException("Invalid crafting cover mode");
        return mode % DESIGN_COUNT;
    }

    public static int design(SideAttachment attachment) {
        if (!isCrafting(attachment.id())) throw new IllegalArgumentException("Not Crafting Cover1001");
        return design(Integer.parseInt(attachment.state().require("mode")));
    }

    /** Payment and server authority belong to the caller; only the mode changes here. */
    public static SideAttachment cycle(SideAttachment attachment) {
        int next = (design(attachment) + 1) % DESIGN_COUNT;
        return attachment.withState(attachment.state().with("mode", Integer.toString(next)));
    }
}
