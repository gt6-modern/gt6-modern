// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * Shared factory for the T127G random-small-gem tiger-eye batches (issue #281).
 *
 * <p>The legacy {@code tigereye(...)} factory (MT.java L213) fixes
 * {@code SET_GLASS}, alpha 200, a one-part SiO2 composition and the
 * {@code RANDOM_SMALL_GEM_ORE} property. Both {@link TigerEyeAMaterials} and
 * {@link TigerEyeBMaterials} previously duplicated this construction verbatim;
 * they now delegate here so the shared semantics live in exactly one place.</p>
 */
final class TigerEyeMaterials {
    private TigerEyeMaterials() {
    }

    static Material tigerEye(String path, int red, int green, int blue) {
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
