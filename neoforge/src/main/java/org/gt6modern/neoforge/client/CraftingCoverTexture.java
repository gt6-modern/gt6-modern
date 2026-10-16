// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.CraftingCoverState;

/** Pinned six-design surface mapping; the renderer supplies the legacy cover background. */
final class CraftingCoverTexture {
    private CraftingCoverTexture() { }

    static String surface(AttachmentVisual visual) {
        if (!CraftingCoverState.isCrafting(visual.id())) return null;
        return "crafting/" + CraftingCoverState.design(Integer.parseInt(visual.fields().require("mode")));
    }
}
