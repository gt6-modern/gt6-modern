// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.junit.jupiter.api.Test;
class ConveyorCoverTextureTest {
    @Test void tenExactIdentitiesHaveSourceReversedFrontAndBack() {
        for (int meta : new int[] {12040,12041,12042,12043,12044,12045,12046,12047,12048,12049}) {
            var id = AttachmentId.gt6Modern("cover_conveyor_" + meta);
            var out = ConveyorCoverTexture.plan(new AttachmentVisual(id, new AttachmentFields(Map.of("outward", "1"))));
            var in = ConveyorCoverTexture.plan(new AttachmentVisual(id, new AttachmentFields(Map.of("outward", "0"))));
            assertEquals("conveyor/out", out.front()); assertEquals("conveyor/in", out.back());
            assertEquals("conveyor/in", in.front()); assertEquals("conveyor/out", in.back());
        }
        assertNull(ConveyorCoverTexture.plan(new AttachmentVisual(AttachmentId.gt6Modern("cover_robot_arm_12030"), new AttachmentFields(Map.of()))));
    }
}
