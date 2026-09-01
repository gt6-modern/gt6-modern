// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Batch-local first Aventurine slice, preserving the three adjacent legacy
 * {@code MATERIAL_ARRAY} identities in numeric-id order.
 *
 * <p>Legacy {@code MT.aventurine} delegates through the VGE decomposition
 * factory chain, uses {@code SET_GLASS}, adds {@code RANDOM_SMALL_GEM_ORE},
 * and assigns exactly {@code SiO2 * 1U}. The modern minimum therefore keeps
 * only ore forms, dust forms and decomposability; later presentation and
 * processing batches continue to own broader gem behavior.</p>
 */
public final class AventurineAMaterials {
    public static final String LEGACY_TEXTURE_SET = "SET_GLASS";
    public static final List<String> LEGACY_DYE_ORDER = List.of("brown", "yellow", "green");

    // MT.AventurineBrown, legacy id 8446, MT.java L1418.
    public static final Material BROWN = aventurine("brown_aventurine", 185, 110, 35);
    // MT.AventurineYellow, legacy id 8447, MT.java L1419.
    public static final Material YELLOW = aventurine("yellow_aventurine", 200, 179, 121);
    // MT.AventurineGreen, legacy id 8448, MT.java L1417; alias "Aventurine".
    public static final Material GREEN = aventurine("green_aventurine", 66, 189, 133);

    /** Legacy name aliases represented outside the language-neutral material record. */
    public static final Map<String, MaterialId> LEGACY_ALIASES = Map.of(
        "Aventurine", GREEN.id()
    );

    private AventurineAMaterials() {
    }

    /** Legacy id order; do not sort by display name or colour. */
    public static List<Material> values() {
        return List.of(BROWN, YELLOW, GREEN);
    }

    private static Material aventurine(String path, int red, int green, int blue) {
        return Material.alloy(
            MaterialId.gt6Modern(path),
            // MT.aventurine has no heat() call: OreDictMaterial defaults.
            new ThermalProperties(1000, 3000),
            new RgbaColor(red, green, blue, 200),
            Set.of(
                MaterialTags.ORE_FORMS,
                MaterialTags.DUST_FORMS,
                MaterialTags.DECOMPOSABLE
            ),
            List.of(new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1))
        );
    }
}
