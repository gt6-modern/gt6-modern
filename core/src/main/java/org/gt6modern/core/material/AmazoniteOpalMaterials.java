// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G random-small-gem material slice for legacy Opal and Amazonite.
 *
 * <p>The identities are copied from {@code MT.java L1431/L1429}. Both use
 * the {@code valgemelec} chain, which carries the legacy decomposable gem-ore
 * capability. This focused modern surface exposes only the reviewed ore and
 * dust forms; gem/lens/electrolyser recipes and exact SET_OPAL/SET_LAPIS
 * presentation remain with their owning content and presentation batches.</p>
 */
public final class AmazoniteOpalMaterials {
    // MT.Opal, legacy id 8312, MT.java L1431:
    // valgemelec(8312, "Opal", SET_OPAL, 0,0,255,127,
    // RANDOM_SMALL_GEM_ORE).lens(DYE_INDEX_Blue).uumMcfg(0, SiO2, 1*U)
    public static final Material OPAL = Material.alloy(
        MaterialId.gt6Modern("opal"),
        new ThermalProperties(1000, 3000),
        new RgbaColor(0, 0, 255, 127),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)
        )
    );

    // MT.Amazonite, legacy id 8417, MT.java L1429:
    // valgemelec(8417, "Amazonite", SET_LAPIS, 71,241,170,255,
    // RANDOM_SMALL_GEM_ORE, MD.VOLTZ).lens(DYE_INDEX_Green)
    // .uumMcfg(0, Al2O3,5*U, SiO2,18*U, K,2*U, O,1*U)
    public static final Material AMAZONITE = Material.alloy(
        MaterialId.gt6Modern("amazonite"),
        new ThermalProperties(1000, 3000),
        new RgbaColor(71, 241, 170, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 18),
            new MaterialComponent(MaterialId.gt6Modern("potassium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    private AmazoniteOpalMaterials() {
    }

    /** Legacy material-array order by id: Opal 8312, Amazonite 8417. */
    public static List<Material> values() {
        return List.of(OPAL, AMAZONITE);
    }
}
