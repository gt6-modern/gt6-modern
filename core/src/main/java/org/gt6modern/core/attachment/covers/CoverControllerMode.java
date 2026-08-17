// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment.covers;

/** Redstone condition under which attachments on the host are allowed to work. */
public enum CoverControllerMode {
    INPUT_ON("input_on"),
    INPUT_OFF("input_off");

    private final String serializedName;

    CoverControllerMode(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    public CoverControllerMode opposite() {
        return this == INPUT_ON ? INPUT_OFF : INPUT_ON;
    }

    public static CoverControllerMode parse(String value) {
        for (CoverControllerMode mode : values()) {
            if (mode.serializedName.equals(value)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("Unknown Cover Controller mode: " + value);
    }
}
