// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment.covers;

/** Whether a Shutter blocks while its attachment host is stopped or running. */
public enum ShutterMode {
    NORMAL("normal"),
    INVERTED("inverted");

    private final String serializedName;

    ShutterMode(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    public ShutterMode opposite() {
        return this == NORMAL ? INVERTED : NORMAL;
    }

    public static ShutterMode parse(String value) {
        for (ShutterMode mode : values()) {
            if (mode.serializedName.equals(value)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("Unknown Shutter mode: " + value);
    }
}
