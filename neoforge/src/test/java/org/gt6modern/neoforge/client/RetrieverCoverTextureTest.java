// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.gt6modern.core.attachment.*;
import org.junit.jupiter.api.Test;
class RetrieverCoverTextureTest {
    @Test void exact1031UsesSameStaticSpriteOnBothAxialFaces() {
        for (String inverted : new String[] {"0", "1"}) {
            var plan = RetrieverCoverTexture.plan(new AttachmentVisual(AttachmentId.gt6Modern("cover_retriever_item"), AttachmentFields.of("inverted", inverted)));
            assertEquals("retrieveritem/" + (inverted.equals("1") ? "inverted" : "normal"), plan.front());
            assertEquals(plan.front(), plan.back());
        }
        assertNull(RetrieverCoverTexture.plan(new AttachmentVisual(AttachmentId.gt6Modern("cover_item_filter"), AttachmentFields.empty())));
        assertThrows(IllegalArgumentException.class, () -> RetrieverCoverTexture.plan(new AttachmentVisual(AttachmentId.gt6Modern("cover_retriever_item"), new AttachmentFields(Map.of("inverted", "0", "sample_raw", "private")))));
    }
}
