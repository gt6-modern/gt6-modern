// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.energy;

/** Physical phase carried by the sign of a KU packet. */
public enum KineticPhase {
    PUSH("push"),
    PULL("pull");

    private final String persistentName;

    KineticPhase(String persistentName) {
        this.persistentName = persistentName;
    }

    public String persistentName() {
        return persistentName;
    }

    public static KineticPhase fromSignedSize(long signedSize) {
        if (signedSize == 0) {
            throw new IllegalArgumentException("Kinetic phase requires a non-zero size");
        }
        return signedSize > 0 ? PUSH : PULL;
    }

    public static KineticPhase parse(String value) {
        for (KineticPhase phase : values()) {
            if (phase.persistentName.equals(value)) {
                return phase;
            }
        }
        throw new IllegalArgumentException("Unknown kinetic phase: " + value);
    }
}
