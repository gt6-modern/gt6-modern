// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * Batch-local RANDOM_SMALL_GEM_ORE material identities for the three late
 * legacy Jasper colours (MT.java L1404-L1406, ids 8427-8429).
 *
 * <p>The shared {@code jasper()} factory (MT.java L212) supplies alpha 150,
 * {@code SET_GLASS}, the RANDOM_SMALL_GEM_ORE marker and the normalized
 * {@code SiO2 * 2 + Fe} composition. Its {@code valgemelec} chain passes
 * through {@code valgemdcmp}, so DECOMPOSABLE is part of the minimal modeled
 * capability set. Lens dye indices Blue/Green/Yellow are provenance-only:
 * the current material model has no lens-colour field.</p>
 */
public final class JasperColorMaterials {
    public static final Material BLUE_JASPER = jasper(
        "blue_jasper",
        new RgbaColor(60, 124, 151, 150)
    );
    public static final Material GREEN_JASPER = jasper(
        "green_jasper",
        new RgbaColor(91, 131, 108, 150)
    );
    public static final Material YELLOW_JASPER = jasper(
        "yellow_jasper",
        new RgbaColor(156, 128, 39, 150)
    );

    private JasperColorMaterials() {
    }

    /** Legacy-id order: 8427, 8428, 8429. */
    public static List<Material> values() {
        return List.of(BLUE_JASPER, GREEN_JASPER, YELLOW_JASPER);
    }

    private static Material jasper(String path, RgbaColor color) {
        return Material.alloy(
            MaterialId.gt6Modern(path),
            // jasper() has no heat() call: OreDictMaterial defaults 1000/3000 K.
            new ThermalProperties(1000, 3000),
            color,
            Set.of(
                MaterialTags.ORE_FORMS,
                MaterialTags.DUST_FORMS,
                MaterialTags.DECOMPOSABLE
            ),
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 2),
                new MaterialComponent(MaterialId.gt6Modern("iron"), 1)
            )
        );
    }
}
