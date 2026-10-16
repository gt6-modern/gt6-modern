// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.VentCoverProfile;

/** CoverVent has fixed opaque art, independent of historical generic mode fields. */
final class VentCoverTexture {
    record Plan(String front, String back, String sides) { }
    private static final Plan PLAN = new Plan("vent/front", "vent/back", "vent/sides");
    private VentCoverTexture() { }
    static Plan plan(AttachmentVisual visual) {
        return VentCoverProfile.find(visual.id()).isPresent() ? PLAN : null;
    }
}
