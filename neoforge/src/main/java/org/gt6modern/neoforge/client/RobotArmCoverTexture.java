// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.RobotArmCoverProfile;

/** Exact source mVisuals mapping, shared by all ten RobotArm identities. */
final class RobotArmCoverTexture {
    record Plan(String front, String back) { }
    private RobotArmCoverTexture() { }
    static Plan plan(AttachmentVisual visual) {
        if (RobotArmCoverProfile.find(visual.id()).isEmpty()) return null;
        boolean outward = visual.fields().value("outward").map("1"::equals).orElse(true);
        return outward ? new Plan("robotarm/out", "robotarm/in") : new Plan("robotarm/in", "robotarm/out");
    }
}
