// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.util.StringRepresentable;

/**
 * Server-owned visual state of the Bumblelyzer, matching the legacy
 * {@code MultiTileEntityBasicMachine} texture choice (pinned legacy
 * {@code MultiTileEntityBasicMachine.java:1014}): an actively progressing job uses
 * {@code overlay_active}, an idle machine with enough stored energy for its tier minimum
 * uses {@code overlay_running}, and everything else uses the static {@code overlay}.
 */
public enum BumblelyzerVisualState implements StringRepresentable {
    IDLE("idle", "overlay"),
    RUNNING("running", "overlay_running"),
    ACTIVE("active", "overlay_active");

    private final String serializedName;
    private final String overlayDirectory;

    BumblelyzerVisualState(String serializedName, String overlayDirectory) {
        this.serializedName = serializedName;
        this.overlayDirectory = overlayDirectory;
    }

    /** Legacy overlay leaf directory under {@code machines/basicmachines/bumblelyzer}. */
    public String overlayDirectory() {
        return overlayDirectory;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
