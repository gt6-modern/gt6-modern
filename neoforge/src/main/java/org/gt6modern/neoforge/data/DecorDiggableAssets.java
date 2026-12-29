// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Map;

/**
 * B10 (D212): the two decoration blocks that are legacy {@code BlockDiggable} carriers
 * ({@code gt.block.diggable}, {@code Textures.BlockIcons.DIGGABLES}) draw the already-imported,
 * PXL-locked legacy iconsets instead of the vanilla-stone {@code cube_all} placeholder:
 *
 * <ul>
 *   <li>{@code peat} = legacy meta 2, {@code TURF} (the block's English name is literally
 *       "Turf" and {@code MT.Peat.mTextureSolid} points at {@code BlockDiggable} meta 2);</li>
 *   <li>{@code red_clay} = legacy meta 3, {@code CLAY_RED}.</li>
 * </ul>
 *
 * <p>Both iconsets were already packaged under
 * {@code textures/block/legacy/standalone/iconsets/} (imported during P12-H02/E04 and used by
 * the tool-mold art) and are byte-identical to the pinned legacy
 * {@code assets/gregtech/textures/blocks/iconsets/{TURF,CLAY_RED}.png}; no generated model
 * referenced them until this stage. The other {@code BlockDiggable} metadata values are not
 * separate modern blocks, so they are out of scope.</p>
 */
final class DecorDiggableAssets {
    private static final String ICONSETS = "gt6modern:block/legacy/standalone/iconsets/";
    private static final Map<String, String> ICONSET_BY_BLOCK = Map.of(
        "peat", ICONSETS + "turf",
        "red_clay", ICONSETS + "clay_red"
    );

    private DecorDiggableAssets() {
    }

    /**
     * Imported iconset texture reference for the decoration block path, or {@code null} for
     * every block outside the two {@code BlockDiggable} decoration carriers.
     */
    static String texture(String blockPath) {
        return blockPath == null ? null : ICONSET_BY_BLOCK.get(blockPath);
    }
}
