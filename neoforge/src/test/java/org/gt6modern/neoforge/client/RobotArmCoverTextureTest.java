// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.junit.jupiter.api.Test;
class RobotArmCoverTextureTest {
    @Test void tenExactIdentitiesHaveSourceReversedFrontAndBack() {
        for (int meta : new int[] {12080,12081,12082,12083,12084,12085,12086,12087,12088,12089}) {
            var id = AttachmentId.gt6Modern("cover_robot_arm_" + meta);
            var out = RobotArmCoverTexture.plan(new AttachmentVisual(id, new AttachmentFields(Map.of("outward", "1"))));
            var in = RobotArmCoverTexture.plan(new AttachmentVisual(id, new AttachmentFields(Map.of("outward", "0"))));
            assertEquals("robotarm/out", out.front()); assertEquals("robotarm/in", out.back());
            assertEquals("robotarm/in", in.front()); assertEquals("robotarm/out", in.back());
        }
        for (String id : java.util.List.of("gt6modern:cover_robot_arm_12079", "gt6modern:cover_robot_arm_12090",
                "other:cover_robot_arm_12080", "gt6modern:cover_conveyor_12040", "gt6modern:cover_pump_12020")) {
            assertNull(RobotArmCoverTexture.plan(new AttachmentVisual(AttachmentId.parse(id), new AttachmentFields(Map.of()))));
        }
        var initial = RobotArmCoverTexture.plan(new AttachmentVisual(AttachmentId.gt6Modern("cover_robot_arm_12080"),
            new AttachmentFields(Map.of())));
        assertEquals("robotarm/out", initial.front());
        assertEquals("robotarm/in", initial.back());
    }
}
