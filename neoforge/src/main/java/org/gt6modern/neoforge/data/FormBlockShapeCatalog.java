// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;

/**
 * P12-H02 C1-first (T-H02-17): maps content-catalog form block paths with a
 * direct legacy METALLIC shape match to the exact imported CC0 texture.
 * Zero-modification copies from the pinned legacy revision; every imported
 * file carries its SHA-256 in docs/assets/ASSET_PROVENANCE.md.
 */
public final class FormBlockShapeCatalog {
    private static final Map<String, String> LEGACY_SHAPES = Map.ofEntries(
        Map.entry("form_block_dust", "block_dust"),
        Map.entry("form_block_gem", "block_gem"),
        Map.entry("form_block_ingot", "block_ingot"),
        Map.entry("form_block_plate", "block_plate"),
        Map.entry("form_block_plate_gem", "block_plate_gem"),
        Map.entry("form_block_raw", "block_raw"),
        Map.entry("form_block_solid", "block_solid"),
        Map.entry("form_crate_gt_dust", "crate_gt_dust"),
        Map.entry("form_crate_gt_gem", "crate_gt_gem"),
        Map.entry("form_crate_gt_ingot", "crate_gt_ingot"),
        Map.entry("form_crate_gt_plate", "crate_gt_plate"),
        Map.entry("form_crate_gt_plate_gem", "crate_gt_plate_gem"),
        Map.entry("form_crate_gt_raw", "crate_gt_raw"),
        Map.entry("form_crate_gt64_dust", "crate_gt_dust"),
        Map.entry("form_crate_gt64_gem", "crate_gt_gem"),
        Map.entry("form_crate_gt64_ingot", "crate_gt_ingot"),
        Map.entry("form_crate_gt64_plate", "crate_gt_plate"),
        Map.entry("form_crate_gt64_plate_gem", "crate_gt_plate_gem"),
        Map.entry("form_crate_gt64_raw", "crate_gt_raw"),
        // C1-third (T-H02-27): generic stone-family shapes from the pinned
        // legacy stones/gt.stone.andesite template family (files renamed to
        // lowercase resource paths; provenance cites the CamelCase source).
        Map.entry("form_stone", "stone"),
        Map.entry("form_stone_bricks", "bricks"),
        Map.entry("form_stone_chiseled", "bricks_chiseled"),
        Map.entry("form_stone_cobble", "cobble"),
        Map.entry("form_stone_cracked", "bricks_cracked"),
        Map.entry("form_stone_mossy", "cobble_mossy"),
        Map.entry("form_stone_mossy_bricks", "bricks_mossy"),
        Map.entry("form_stone_polished", "smooth"),
        Map.entry("form_stone_smooth", "square_bricks"),
        Map.entry("form_cobblestone", "cobble")
    );

    private FormBlockShapeCatalog() {
    }

    /** Legacy shape texture for the form block, or null when uncovered. */
    public static String legacyShapeTexture(String formBlockPath) {
        String shape = LEGACY_SHAPES.get(formBlockPath.toLowerCase(Locale.ROOT));
        if (shape == null) {
            return null;
        }
        return ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            "block/material/metallic/" + shape
        ).toString();
    }

    public static int coveredShapeCount() {
        return LEGACY_SHAPES.size();
    }

    /**
     * C1-third (T-H02-27): material-less generic form blocks rendered with
     * the project-original {@code generic_block} FormIconShapeArt texture
     * (D136 untinted route; no legacy direct match).
     */
    public static final Set<String> GENERIC_BLOCK_FORMS = Set.of(
        "form_block", "form_block_bamboo", "form_block_glass",
        "form_block_secondary", "form_block_wool"
    );

    public static boolean isGenericBlockForm(String formBlockPath) {
        return GENERIC_BLOCK_FORMS.contains(formBlockPath.toLowerCase(Locale.ROOT));
    }
}
