// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

/** Stable modern names for the legacy material shape families used by T110. */
public enum StaticMaterialTextureSet {
    METALLIC("metallic"),
    COPPER("copper"),
    SHINY("shiny");

    private final String path;

    StaticMaterialTextureSet(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }
}
