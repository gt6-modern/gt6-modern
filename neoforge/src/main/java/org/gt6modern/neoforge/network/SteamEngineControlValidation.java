// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.network;

/** Immutable server-observed facts used to validate a steam-engine control request. */
public record SteamEngineControlValidation(
    boolean playerConnected,
    boolean playerAlive,
    boolean playerSpectator,
    boolean positionInWorld,
    boolean chunkLoaded,
    double distanceSquared,
    boolean playerMayInteract,
    boolean targetIsSteamEngine
) {
    public static final double MAX_DISTANCE_SQUARED = 64.0D;

    public SteamEngineControlDecision decision() {
        if (!playerConnected || !playerAlive || playerSpectator) {
            return SteamEngineControlDecision.REJECT_PLAYER;
        }
        if (!positionInWorld) {
            return SteamEngineControlDecision.REJECT_POSITION;
        }
        if (!chunkLoaded) {
            return SteamEngineControlDecision.REJECT_UNLOADED_CHUNK;
        }
        if (!Double.isFinite(distanceSquared)
            || distanceSquared > MAX_DISTANCE_SQUARED) {
            return SteamEngineControlDecision.REJECT_DISTANCE;
        }
        if (!playerMayInteract) {
            return SteamEngineControlDecision.REJECT_PERMISSION;
        }
        if (!targetIsSteamEngine) {
            return SteamEngineControlDecision.REJECT_TARGET;
        }
        return SteamEngineControlDecision.ALLOW;
    }
}
