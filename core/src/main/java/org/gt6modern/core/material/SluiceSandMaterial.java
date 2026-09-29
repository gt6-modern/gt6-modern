// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * P12-F03: legacy Sluice Sand (the byproduct dust of every GT6 sluice pass).
 *
 * <p>Registered so the reviewed sluice-juice processing rows can resolve the
 * Drying/Centrifuge dust outputs through the starter material registry.</p>
 */
public final class SluiceSandMaterial {
    // MT.SluiceSand, legacy id 8102, MT.java L1623:
    // SluiceSand = dust(8102, "Sluice Sand", SET_SAND, 165, 165, 120, 255)
    //     .aspects(TC.TERRA, 1, TC.LUCRUM, 1).stealStatsElement(SiO2)
    public static final Material SLUICE_SAND = Material.simple(
        MaterialId.gt6Modern("sluice_sand"),
        // stealStatsElement(SiO2): silica melting 1983 K, boiling 2503 K.
        new ThermalProperties(1983, 2503),
        new RgbaColor(165, 165, 120, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE)
    );

    private SluiceSandMaterial() {
    }

    public static List<Material> values() {
        return List.of(SLUICE_SAND);
    }
}
