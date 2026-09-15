// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.util.StringRepresentable;
import org.gt6modern.core.machine.ProcessingPhase;

/**
 * H03 S2: generic server-owned presentation state for catalog machines.
 *
 * <p>Two presentation states, named after the legacy texture-layer convention so a
 * consumer batch can map {@code idle -> overlay} and {@code active -> overlay_active}
 * directly. Generalizes the per-machine enums ({@link CrusherVisualState},
 * {@link SteamEngineVisualState}): machines whose animation needs more than one
 * running layer keep their dedicated enum; the common overlay/overlay_active case
 * rides this shared one through the {@link MachineBlock#VISUAL_STATE} blockstate
 * property and the {@link MachineBlockEntity} update-tag channel.
 */
public enum MachineVisualState implements StringRepresentable {
    IDLE("idle"),
    ACTIVE("active");

    private final String serializedName;

    MachineVisualState(String serializedName) {
        this.serializedName = serializedName;
    }

    /** Processing machines are visually active whenever their state machine left IDLE. */
    public static MachineVisualState fromProcessing(ProcessingPhase phase) {
        return phase == ProcessingPhase.IDLE ? IDLE : ACTIVE;
    }

    /** Lenient client decode: unknown or missing values fall back to the static layer. */
    public static MachineVisualState parse(String name) {
        for (MachineVisualState state : values()) {
            if (state.serializedName.equals(name)) return state;
        }
        return IDLE;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
