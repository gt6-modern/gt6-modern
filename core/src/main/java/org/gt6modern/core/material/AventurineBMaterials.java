// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G-MAT-RANDOM-GEM-AVENTURINE-B material slice.
 *
 * <p>The pinned {@code MT.java} Aventurine factory (L214) fixes
 * {@code SET_GLASS}, alpha 200, one unit of SiO2, the
 * {@code RANDOM_SMALL_GEM_ORE} flag and the VITREUS/LUCRUM/POTENTIA aspect
 * tuple. This minimal modern slice exposes only the ore/dust forms and the
 * decomposable semantic needed by the reviewed random-small-gem port; dye,
 * aspects, gem/tool forms and the unported legacy texture-set implementation
 * remain presentation or later-content concerns.</p>
 */
public final class AventurineBMaterials {
    // MT.AventurineBlack, legacy id 8449, MT.java L1420; DYE_INDEX_Black.
    public static final Material BLACK = aventurine("black_aventurine", 50, 50, 50);
    // MT.AventurineBlue, legacy id 8450, MT.java L1421; DYE_INDEX_Blue.
    public static final Material BLUE = aventurine("blue_aventurine", 67, 103, 138);
    // MT.AventurineRed, legacy id 8451, MT.java L1422; DYE_INDEX_Red.
    public static final Material RED = aventurine("red_aventurine", 116, 46, 33);

    private AventurineBMaterials() {
    }

    /** Legacy material-id order: 8449, 8450, 8451. */
    public static List<Material> values() {
        return List.of(BLACK, BLUE, RED);
    }

    private static Material aventurine(String path, int red, int green, int blue) {
        return Material.alloy(
            MaterialId.gt6Modern(path),
            new ThermalProperties(1000, 3000), // no heat() call -> legacy defaults
            new RgbaColor(red, green, blue, 200),
            Set.of(
                MaterialTags.ORE_FORMS,
                MaterialTags.DUST_FORMS,
                MaterialTags.DECOMPOSABLE
            ),
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)
            )
        );
    }
}
