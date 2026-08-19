// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.network;

/** Ordered result of validating one client request against server facts. */
public enum SteamEngineControlDecision {
    ALLOW,
    REJECT_PLAYER,
    REJECT_POSITION,
    REJECT_UNLOADED_CHUNK,
    REJECT_DISTANCE,
    REJECT_PERMISSION,
    REJECT_TARGET
}
