// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.RetrieverCoverState;

/** Both axial faces use the same legacy1031 visual, not a Conveyor reverse arrow. */
final class RetrieverCoverTexture {
    record Plan(String front, String back) { }
    private RetrieverCoverTexture() { }
    static Plan plan(AttachmentVisual visual) {
        if (!RetrieverCoverState.isRetriever(visual.id())) return null;
        RetrieverCoverState.validateVisual(visual.fields());
        String path = "retrieveritem/" + ("1".equals(visual.fields().require("inverted")) ? "inverted" : "normal");
        return new Plan(path, path);
    }
}
