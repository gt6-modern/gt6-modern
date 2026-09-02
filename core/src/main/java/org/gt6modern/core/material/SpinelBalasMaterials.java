// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G random-small-gem material slice for Balas Ruby and Spinel.
 *
 * <p>The two identities are locked to pinned {@code MT.java L1389-L1390} and
 * are exposed in legacy-id order: Balas Ruby 8303, then Spinel 8326. Both use
 * {@code valgemelec(..., SET_GEM_VERTICAL, ..., RANDOM_SMALL_GEM_ORE)}, whose
 * {@code valgemdcmp} parent grants DECOMPOSABLE. This batch models only the
 * ore/dust forms needed by the active random-small-gem lanes. Balas Ruby's
 * legacy presentation also records the red lens, {@code FoolsRuby} input
 * fact, and local/steal relationship to Ruby; those presentation/compatibility
 * facts do not become stable modern identity aliases.</p>
 */
public final class SpinelBalasMaterials {
    // MT.BalasRuby, legacy id 8303, MT.java L1390:
    // valgemelec(8303, "Balas Ruby", SET_GEM_VERTICAL, 255,100,100,127,
    // RANDOM_SMALL_GEM_ORE, "FoolsRuby").setLocal("Ruby").steal(Ruby)
    // .lens(DYE_INDEX_Red).uumMcfg(0, Cr,2*U, Mg,1*U, O,4*U)
    public static final Material BALAS_RUBY = Material.alloy(
        MaterialId.gt6Modern("balas_ruby"),
        new ThermalProperties(1000, 3000),
        new RgbaColor(255, 100, 100, 127),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("chromium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("magnesium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 4)
        )
    );

    // MT.Spinel, legacy id 8326, MT.java L1389:
    // valgemelec(8326, "Spinel", SET_GEM_VERTICAL, 0,100,0,127,
    // RANDOM_SMALL_GEM_ORE).lens(DYE_INDEX_Green)
    // .uumMcfg(0, Al2O3,5*U, Mg,1*U, O,1*U)
    public static final Material SPINEL = Material.alloy(
        MaterialId.gt6Modern("spinel"),
        new ThermalProperties(1000, 3000),
        new RgbaColor(0, 100, 0, 127),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("magnesium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    private SpinelBalasMaterials() {
    }

    /** Legacy numeric-id order; never title or declaration order. */
    public static List<Material> values() {
        return List.of(BALAS_RUBY, SPINEL);
    }
}
