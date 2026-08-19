// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.util.StringRepresentable;

/** Small static presentation state; piston motion remains outside the T111 boundary. */
public enum SteamEngineVisualState implements StringRepresentable {
    STOPPED("stopped"),
    READY("ready"),
    RUNNING("running");

    private final String serializedName;

    SteamEngineVisualState(String serializedName) {
        this.serializedName = serializedName;
    }

    public static SteamEngineVisualState from(boolean stopped, boolean emissionOffered) {
        if (stopped) {
            return STOPPED;
        }
        return emissionOffered ? RUNNING : READY;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
