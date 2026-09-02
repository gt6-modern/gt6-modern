// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G fluorite-family material slice for the legacy random-small-gem loop.
 *
 * <p>The ten identities are copied from {@code MT.java L1109-L1118}. The
 * {@code fluorite(...)} factory fixes SET_RUBY, Ca:F = 1:2, 1633/3266 K,
 * RANDOM_SMALL_GEM_ORE and the common decomposable/mortar capabilities. This
 * batch exposes only the reviewed starter ore/dust forms; purified/refined,
 * gem and tool forms remain with their owning content/processing batches.
 * Base {@code fluorite} additionally keeps its explicit legacy INGOTS and
 * MOLTEN capabilities.</p>
 */
public final class FluoriteMaterials {
    public static final Material RED = fluorite("red_fluorite", 226, 56, 65, false);
    public static final Material PINK = fluorite("pink_fluorite", 226, 117, 148, false);
    public static final Material BLUE = fluorite("blue_fluorite", 88, 172, 180, false);
    public static final Material GREEN = fluorite("green_fluorite", 37, 168, 35, false);
    public static final Material BLACK = fluorite("black_fluorite", 48, 48, 48, false);
    public static final Material WHITE = fluorite("white_fluorite", 180, 180, 180, false);
    public static final Material YELLOW = fluorite("yellow_fluorite", 206, 182, 80, false);
    public static final Material ORANGE = fluorite("orange_fluorite", 255, 189, 88, false);
    public static final Material MAGENTA = fluorite("magenta_fluorite", 204, 88, 255, false);
    public static final Material FLUORITE = fluorite("fluorite", 225, 185, 140, true);

    private FluoriteMaterials() {
    }

    /** Legacy-id order: colored ids 8436..8444, then CaF2 id 9215. */
    public static List<Material> values() {
        return List.of(RED, PINK, BLUE, GREEN, BLACK, WHITE, YELLOW, ORANGE, MAGENTA, FLUORITE);
    }

    private static Material fluorite(String path, int red, int green, int blue, boolean base) {
        Set<MaterialTag> tags = base
            ? Set.of(
                MaterialTags.ORE_FORMS,
                MaterialTags.DUST_FORMS,
                MaterialTags.INGOT_FORMS,
                MaterialTags.DECOMPOSABLE,
                MaterialTags.MOLTEN,
                MaterialTags.MORTAR_GRINDABLE
            )
            : Set.of(
                MaterialTags.ORE_FORMS,
                MaterialTags.DUST_FORMS,
                MaterialTags.DECOMPOSABLE,
                MaterialTags.MORTAR_GRINDABLE
            );
        return Material.alloy(
            MaterialId.gt6Modern(path),
            new ThermalProperties(1633, 3266),
            new RgbaColor(red, green, blue, 255),
            tags,
            List.of(
                new MaterialComponent(MaterialId.gt6Modern("calcium"), 1),
                new MaterialComponent(MaterialId.gt6Modern("fluorine"), 2)
            )
        );
    }
}
