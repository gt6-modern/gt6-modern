// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.PressureValveCoverProfile;

/** Fixed source art for exact Pressure Valve 2000; generic mode fields do not apply. */
final class PressureValveCoverTexture {
    record Plan(String front, String side) { }
    private static final Plan PLAN = new Plan("pressurevalve/front", "pressurevalve/side");
    private PressureValveCoverTexture() { }
    static Plan plan(AttachmentVisual visual) {
        return PressureValveCoverProfile.find(visual.id()).isPresent() ? PLAN : null;
    }
}
