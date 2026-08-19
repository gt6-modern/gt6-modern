// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

/** Capability a host must expose before a catalog cover can be attached. */
public enum AttachmentHostRequirement {
    ANY_TICKING,
    ENERGY_CAPACITOR,
    FLUID,
    ITEM,
    ITEM_PIPE,
    LOGISTICS,
    PROGRESS,
    REDSTONE_WIRE,
    RUNNING_STATE,
    SWITCHABLE_MODE
}
