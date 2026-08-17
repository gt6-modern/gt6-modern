// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment.covers;

/** Stable saved modes shared by the first item/fluid filter cover batch. */
public enum ResourceFilterMode {
    WHITELIST("whitelist"),
    BLACKLIST("blacklist");

    private final String serializedName;

    ResourceFilterMode(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    public ResourceFilterMode opposite() {
        return this == WHITELIST ? BLACKLIST : WHITELIST;
    }

    public static ResourceFilterMode parse(String value) {
        for (ResourceFilterMode mode : values()) {
            if (mode.serializedName.equals(value)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("Unknown resource filter mode: " + value);
    }
}
