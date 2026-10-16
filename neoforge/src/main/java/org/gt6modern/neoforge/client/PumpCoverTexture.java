// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.PumpCoverProfile;

/** Exact source mVisuals mapping, shared by all ten Pump identities. */
final class PumpCoverTexture {
    record Plan(String front, String back) { }
    private PumpCoverTexture() { }
    static Plan plan(AttachmentVisual visual) {
        if (PumpCoverProfile.find(visual.id()).isEmpty()) return null;
        boolean outward = visual.fields().value("outward").map("1"::equals).orElse(true);
        return outward ? new Plan("pump/out", "pump/in") : new Plan("pump/in", "pump/out");
    }
}
