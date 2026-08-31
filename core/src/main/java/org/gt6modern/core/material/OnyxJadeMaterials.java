// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G-MAT-RANDOM-GEM-ONYX-JADE: the three reviewed RANDOM_SMALL_GEM_ORE
 * carriers in legacy numeric-id order.
 *
 * <p>The modern forms are intentionally minimal: every entry needs only the
 * ore/crushed and dust families used by the small-ore lane. Jade keeps the
 * explicit legacy MORTAR capability and stays simple because its factory chain
 * has no composition call. The two valgemelec Onyx identities keep their
 * one-part SiO2 composition and therefore carry DECOMPOSABLE.</p>
 */
public final class OnyxJadeMaterials {

    // MT.Jade, legacy id 8321, MT.java L1443:
    // valgem(8321, "Jade", SET_LAPIS, 100,255,125,255,
    // RANDOM_SMALL_GEM_ORE, MORTAR, CRYSTALLISABLE).lens(Green)
    // No composition call occurs in the chain, so this remains Material.simple.
    public static final Material JADE = Material.simple(
        MaterialId.gt6Modern("jade"),
        new ThermalProperties(1000, 3000),
        new RgbaColor(100, 255, 125, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE
        )
    );

    // MT.OnyxRed, legacy id 8415, MT.java L1432:
    // valgemelec(..., SET_LAPIS, 255,88,77,255,
    // RANDOM_SMALL_GEM_ORE, MD.VOLTZ).lens(Red).uumMcfg(0, SiO2, 1*U)
    // .setLocal("Red Onyx"). VOLTZ/local/lens facts are evidence only until
    // those presentation and compatibility domains have modern models.
    public static final Material ONYX_RED = Material.alloy(
        MaterialId.gt6Modern("onyx_red"),
        new ThermalProperties(1000, 3000),
        new RgbaColor(255, 88, 77, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1))
    );

    // MT.OnyxBlack, legacy id 8416, MT.java L1433:
    // valgemelec(..., SET_LAPIS, 50,50,50,255,
    // RANDOM_SMALL_GEM_ORE, MD.VOLTZ, "Onyx").lens(Black)
    // .uumMcfg(0, SiO2, 1*U).setLocal("Black Onyx"). "Onyx" is the
    // reviewed legacy alias; the canonical modern identity is onyx_black.
    public static final Material ONYX_BLACK = Material.alloy(
        MaterialId.gt6Modern("onyx_black"),
        new ThermalProperties(1000, 3000),
        new RgbaColor(50, 50, 50, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1))
    );

    private OnyxJadeMaterials() {
    }

    /** Legacy global numeric-id order: Jade 8321, Onyx Red 8415, Onyx Black 8416. */
    public static List<Material> values() {
        return List.of(JADE, ONYX_RED, ONYX_BLACK);
    }
}
