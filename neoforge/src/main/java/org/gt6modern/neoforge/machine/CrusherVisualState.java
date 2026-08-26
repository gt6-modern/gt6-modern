// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.util.StringRepresentable;
import org.gt6modern.core.machine.ProcessingPhase;

/** Resource-facing projection of the server-owned Crusher processing phase. */
public enum CrusherVisualState implements StringRepresentable {
    IDLE("idle"),
    PROCESSING("processing"),
    OUTPUT_BLOCKED("output_blocked");

    private final String serializedName;

    CrusherVisualState(String serializedName) {
        this.serializedName = serializedName;
    }

    public static CrusherVisualState from(ProcessingPhase phase) {
        return switch (phase) {
            case IDLE -> IDLE;
            case PROCESSING -> PROCESSING;
            case AWAITING_COMPLETION -> PROCESSING;
            case OUTPUT_BLOCKED -> OUTPUT_BLOCKED;
        };
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
