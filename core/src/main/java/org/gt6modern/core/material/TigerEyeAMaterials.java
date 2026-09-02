// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G Tiger-Eye-A material slice for the legacy random-small-gem loop.
 *
 * <p>The three identities are copied from {@code MT.java L1409-L1411} in
 * legacy-id order. Their shared {@code tigereye(...)} factory at L213 fixes
 * {@code SET_GLASS}, alpha 200, a one-part SiO2 composition and the
 * {@code RANDOM_SMALL_GEM_ORE} property. The modern starter surface exposes
 * only the ore and dust forms required by this batch; gem/tool forms and the
 * exact SET_GLASS presentation family remain outside this material-ready
 * slice.</p>
 */
public final class TigerEyeAMaterials {
    public static final Material TIGER_EYE = tigerEye("tiger_eye", 142, 116, 61);
    public static final Material CAT_S_EYE = tigerEye("cat_s_eye", 77, 116, 81);
    public static final Material DRAGON_EYE = tigerEye("dragon_eye", 164, 95, 83);

    /** Stable source metadata, including legacy alternate names. */
    public record LegacyEntry(
        int legacyId,
        String legacySymbol,
        String legacyAlias,
        String legacyTextureSet,
        Material material
    ) {
    }

    private static final List<LegacyEntry> ENTRIES = List.of(
        new LegacyEntry(8430, "TigerEyeYellow", "YellowTigerEye", "SET_GLASS", TIGER_EYE),
        new LegacyEntry(8431, "TigerEyeGreen", "GreenTigerEye", "SET_GLASS", CAT_S_EYE),
        new LegacyEntry(8432, "TigerEyeRed", "RedTigerEye", "SET_GLASS", DRAGON_EYE)
    );

    private TigerEyeAMaterials() {
    }

    public static List<LegacyEntry> entries() {
        return ENTRIES;
    }

    /** Legacy-id order: 8430, 8431, 8432. */
    public static List<Material> values() {
        return ENTRIES.stream().map(LegacyEntry::material).toList();
    }

    private static Material tigerEye(String path, int red, int green, int blue) {
        return Material.alloy(
            MaterialId.gt6Modern(path),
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
