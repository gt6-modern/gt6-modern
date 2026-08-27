// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;

/** T127G-W-I3c (D107): pinned legacy CrystalOres meta order. */
public final class NetherCrystalCatalog {
    public static final int GROWTH_ATTEMPTS = 1500;
    public static final List<String> MATERIAL_IDS = List.of(
        "arsenopyrite", "chalcopyrite", "cinnabar", "cobaltite", "galena", "kesterite",
        "molybdenite", "pyrite", "sphalerite", "stannite", "stibnite", "tetrahedrite"
    );

    private NetherCrystalCatalog() { }

    public static String materialAt(int legacyMeta) {
        return MATERIAL_IDS.get(legacyMeta);
    }
}
