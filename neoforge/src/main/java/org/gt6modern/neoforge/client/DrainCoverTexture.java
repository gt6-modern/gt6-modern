// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.DrainCoverProfile;

/** CoverDrain has fixed opaque art, independent of historical generic mode fields. */
final class DrainCoverTexture {
    record Plan(String front, String back, String sides) { }
    private static final Plan PLAN = new Plan("drain/front", "drain/back", "drain/sides");
    private DrainCoverTexture() { }
    static Plan plan(AttachmentVisual visual) {
        return DrainCoverProfile.find(visual.id()).isPresent() ? PLAN : null;
    }
}
