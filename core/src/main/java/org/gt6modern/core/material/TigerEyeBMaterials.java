// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G random-small-gem tiger-eye batch B (legacy ids 8433..8435).
 *
 * <p>The shared legacy {@code tigereye(...)} factory (MT.java L213) fixes
 * {@code SET_GLASS}, alpha 200, {@code RANDOM_SMALL_GEM_ORE}, the VGE
 * decomposable capability and one unit of SiO2. This batch exposes only the
 * reviewed starter ore/dust forms; gem/tool forms and the unported
 * {@code SET_GLASS} shape assets remain outside this material slice.</p>
 */
public final class TigerEyeBMaterials {
    // MT.TigerEyeBlue, legacy id 8433, MT.java L1412. The T120 canonical
    // identity is hawk_s_eye; BlueTigerEye is the legacy compatibility name.
    public static final Material HAWKS_EYE = tigerEye("hawk_s_eye", 76, 94, 109);

    // MT.TigerEyeBlack, legacy id 8434, MT.java L1413. BlackTigerEye is the
    // legacy compatibility name retained in the T120 catalog evidence.
    public static final Material BLACK_EYE = tigerEye("black_eye", 66, 68, 66);

    // MT.TigerIron, legacy id 8435, MT.java L1414.
    public static final Material TIGER_IRON = tigerEye("tiger_iron", 106, 86, 66);

    private TigerEyeBMaterials() {
    }

    /** Legacy {@code MATERIAL_ARRAY} id order. */
    public static List<Material> values() {
        return List.of(HAWKS_EYE, BLACK_EYE, TIGER_IRON);
    }

    private static Material tigerEye(String path, int red, int green, int blue) {
        return Material.alloy(
            MaterialId.gt6Modern(path),
            // No heat() call: OreDictMaterial defaults are 1000/3000 K.
            new ThermalProperties(1000, 3000),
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
