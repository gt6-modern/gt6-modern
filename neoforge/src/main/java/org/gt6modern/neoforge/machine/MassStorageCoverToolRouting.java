// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import org.gt6modern.core.attachment.AttachmentId;

/**
 * Pure classification of cover tool-routing behavior. No side effects, no registry access.
 */
public final class MassStorageCoverToolRouting {

    private MassStorageCoverToolRouting() {
    }

    public enum Route {
        HOST,
        BLOCKED,
        EMITTER_CUTTER,
        EMITTER_MAGNIFIER
    }

    private static final AttachmentId CONDUCTOR_IN =
            AttachmentId.gt6Modern("cover_redstone_conductor_in");
    private static final AttachmentId CONDUCTOR_OUT =
            AttachmentId.gt6Modern("cover_redstone_conductor_out");
    private static final AttachmentId REDSTONE_EMITTER =
            AttachmentId.gt6Modern("redstone_emitter_cover");

    public static Route route(AttachmentId coverId, String tool) {
        if (coverId == null) {
            return Route.HOST;
        }
        if (CONDUCTOR_IN.equals(coverId) || CONDUCTOR_OUT.equals(coverId)) {
            return Route.HOST;
        }
        if (REDSTONE_EMITTER.equals(coverId)) {
            if ("cutter".equals(tool)) {
                return Route.EMITTER_CUTTER;
            }
            if ("magnifyingglass".equals(tool)) {
                return Route.EMITTER_MAGNIFIER;
            }
            return Route.HOST;
        }
        return Route.BLOCKED;
    }
}
