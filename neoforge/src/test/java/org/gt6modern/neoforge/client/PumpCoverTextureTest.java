// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.junit.jupiter.api.Test;
class PumpCoverTextureTest {
    @Test void tenExactIdentitiesHaveSourceReversedFrontAndBack() {
        for (int meta : new int[] {12020,12021,12022,12023,12024,12025,12026,12027,12028,12029}) {
            var id = AttachmentId.gt6Modern("cover_pump_" + meta);
            var out = PumpCoverTexture.plan(new AttachmentVisual(id, new AttachmentFields(Map.of("outward", "1"))));
            var in = PumpCoverTexture.plan(new AttachmentVisual(id, new AttachmentFields(Map.of("outward", "0"))));
            assertEquals("pump/out", out.front()); assertEquals("pump/in", out.back());
            assertEquals("pump/in", in.front()); assertEquals("pump/out", in.back());
        }
        assertNull(PumpCoverTexture.plan(new AttachmentVisual(AttachmentId.gt6Modern("cover_robot_arm_12030"), new AttachmentFields(Map.of()))));
    }
}
