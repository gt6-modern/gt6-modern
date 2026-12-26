// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.List;

/**
 * B10 (D210): the ten plain metal rails {@code rail_<metal>} (legacy {@code Loader_Rails}
 * {@code BlocksGT.Rail<Metal>}, the GA12 "straight" tracks of {@code BlockBaseRail}) draw the
 * already-imported, PXL-locked legacy iconsets
 * {@code textures/block/legacy/standalone/iconsets/rail_straight_<metal>.png} instead of the
 * vanilla-stone {@code cube_all} placeholder. The P12-H02 census deferred exactly these ten
 * rows with this iconset as the named next-batch candidate; the art was already packaged.
 *
 * <p>{@code rail_road} is deliberately not in this set: the census defers it for the
 * stripe/reflector variant ambiguity, so it keeps its placeholder until that mapping is
 * settled. The modern carrier stays a plain cube (no direction state, no minecart or
 * redstone behaviour); only the surface texture changes.</p>
 */
public final class PlainRailAssets {
    /** The ten metal suffixes, matching {@code RAIL_STRAIGHT_<METAL>.png} in lower case. */
    public static final List<String> METALS = List.of(
        "adamantium", "aluminium", "bronze", "magnalium", "stainlesssteel",
        "steel", "titanium", "tungsten", "tungstencarbide", "tungstensteel"
    );
    private static final String PREFIX = "rail_";
    private static final String ICONSETS = "gt6modern:block/legacy/standalone/iconsets/rail_straight_";

    private PlainRailAssets() {
    }

    /**
     * Imported iconset texture reference for a plain metal rail block path, or {@code null}
     * for every other block and for the deferred {@code rail_road}.
     */
    public static String texture(String blockPath) {
        if (blockPath == null || !blockPath.startsWith(PREFIX)) {
            return null;
        }
        String metal = blockPath.substring(PREFIX.length());
        return METALS.contains(metal) ? ICONSETS + metal : null;
    }

    /**
     * Whether the block is one of the ten plain metal rails. The registration uses this to give
     * only these blocks {@code noOcclusion()}: their cutout sprites have transparent gaps, so a
     * full-cube occlusion shape would cull the facing surfaces of adjacent opaque blocks.
     */
    public static boolean isPlainRail(String blockPath) {
        return texture(blockPath) != null;
    }
}
