// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment;

/** Server-side operation requested by a catalog cover after deterministic evaluation. */
public enum AttachmentRuntimeAction {
    NONE,
    TRANSFER_FLUID,
    TRANSFER_ITEM,
    RETRIEVE_ITEM,
    RELEASE_PRESSURE,
    COLLECT_AIR,
    DRAIN_WORLD_FLUID,
    OPEN_CRAFTING,
    LOGISTICS,
    FORWARD_REDSTONE
}
