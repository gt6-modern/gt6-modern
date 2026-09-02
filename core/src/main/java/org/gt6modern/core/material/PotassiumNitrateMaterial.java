// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G-MAT-KNO3-NODEEP runtime material required by the clean-install
 * Granite-hosted {@code StoneLayer.setNoDeep()} registration at
 * {@code Loader_Worldgen.java} L369.
 *
 * <p>The pinned declaration is {@code MT.KNO3}, legacy id 8205
 * ({@code MT.java} L1148): {@code oredustelec}, {@code SET_FINE},
 * RGBA 230/230/230/255, K + N + 3 O, and {@code heat(607)}. The modern
 * material model preserves the ore/dust/decomposition/mortar capabilities it
 * can express. Legacy FLAMMABLE, BRITTLE, ELECTROLYSER, aliases and priority
 * are already retained by the T127A semantic catalog; no new runtime tag or
 * alias API is invented in this narrow worldgen unlock.</p>
 */
public final class PotassiumNitrateMaterial {
    public static final MaterialId ID = MaterialId.gt6Modern("potassium_nitrate");

    public static final Material POTASSIUM_NITRATE = Material.alloy(
        ID,
        // OreDictMaterial.heat(607) sets boiling to 2 * 607 (L906-L913).
        new ThermalProperties(607, 1214),
        new RgbaColor(230, 230, 230, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE,
            MaterialTags.MORTAR_GRINDABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("potassium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("nitrogen"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    private PotassiumNitrateMaterial() {
    }

    public static List<Material> values() {
        return List.of(POTASSIUM_NITRATE);
    }
}
