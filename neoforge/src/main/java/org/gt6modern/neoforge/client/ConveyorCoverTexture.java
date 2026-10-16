// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.ConveyorCoverProfile;

/** Exact source mVisuals mapping, shared by all ten Conveyor identities. */
final class ConveyorCoverTexture {
    record Plan(String front, String back) { }
    private ConveyorCoverTexture() { }
    static Plan plan(AttachmentVisual visual) {
        if (ConveyorCoverProfile.find(visual.id()).isEmpty()) return null;
        boolean outward = visual.fields().value("outward").map("1"::equals).orElse(true);
        return outward ? new Plan("conveyor/out", "conveyor/in") : new Plan("conveyor/in", "conveyor/out");
    }
}
