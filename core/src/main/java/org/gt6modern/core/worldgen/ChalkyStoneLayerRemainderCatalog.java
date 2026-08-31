// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Line-locked audit of the pinned {@code Loader_Worldgen.java} L270-L295
 * Talc/Chalk/Marble paragraph.
 *
 * <p>The T127A material catalog is not a runtime-registration claim. These
 * rulings are intentionally based on {@code StarterMaterials.createRegistry()}
 * at the batch baseline: Talc and Marble are runtime-ready, while Chalk and
 * Dioptase are not. Optional 1.7.10 provider hosts remain written verbatim for
 * Phase 13; the migrated layer entries reproduce their clean-install
 * {@code BlocksGT.Marble} fallback and ordered-list frequency share.</p>
 */
public final class ChalkyStoneLayerRemainderCatalog {
    public enum Ruling {
        MIGRATED_BEFORE_BATCH,
        MIGRATED_NOW,
        DEFERRED_MATERIAL
    }

    public record LayerEntry(
        int legacyLine,
        String layerId,
        MaterialId material,
        NamespacedId fallbackStoneBlock,
        String optionalHostExpression,
        Ruling ruling
    ) {
        public LayerEntry {
            if (legacyLine < 270 || legacyLine > 295) {
                throw new IllegalArgumentException("Chalky layer line outside L270-L295: " + legacyLine);
            }
            Objects.requireNonNull(layerId, "layerId");
            Objects.requireNonNull(material, "material");
            Objects.requireNonNull(fallbackStoneBlock, "fallbackStoneBlock");
            Objects.requireNonNull(optionalHostExpression, "optionalHostExpression");
            Objects.requireNonNull(ruling, "ruling");
        }
    }

    public record InlineSite(
        int legacyLine,
        String ownerLayerId,
        MaterialId material,
        int chanceDivisor,
        int legacyMinimumYInclusive,
        int legacyMaximumYInclusive,
        Set<StoneLayerBiomeGroup> biomes,
        Ruling ruling
    ) {
        public InlineSite {
            if (legacyLine < 270 || legacyLine > 295) {
                throw new IllegalArgumentException("Chalky inline-site line outside L270-L295: " + legacyLine);
            }
            Objects.requireNonNull(ownerLayerId, "ownerLayerId");
            Objects.requireNonNull(material, "material");
            Objects.requireNonNull(biomes, "biomes");
            Objects.requireNonNull(ruling, "ruling");
            biomes = Set.copyOf(biomes);
            if (chanceDivisor <= 0) {
                throw new IllegalArgumentException("chanceDivisor must be positive");
            }
            if (legacyMaximumYInclusive < legacyMinimumYInclusive) {
                throw new IllegalArgumentException("inline-site legacy Y band is inverted");
            }
        }
    }

    private static final NamespacedId MARBLE_BLOCK = NamespacedId.parse("gt6modern:marble");

    private static final List<LayerEntry> LAYERS = List.of(
        layer(273, "marble_talc", "talc",
            "ST.block(MD.UB, metamorphicStone), meta 14; metamorphicCobblestone, meta 6",
            Ruling.MIGRATED_NOW),
        layer(275, "marble_chalk_ub", "chalk",
            "ST.block(MD.UB, sedimentaryStone), meta 9",
            Ruling.DEFERRED_MATERIAL),
        layer(276, "marble_chalk_eb", "chalk",
            "ST.block(MD.EB, enhancedbiomes.tile.stoneEB), meta 6; enhancedbiomes.tile.stoneCobbleEB, meta 6",
            Ruling.DEFERRED_MATERIAL),
        layer(278, "marble", "marble",
            "ST.block(MD.CHSL, marble), meta 0",
            Ruling.MIGRATED_BEFORE_BATCH),
        layer(279, "marble_rc", "marble",
            "ST.block(MD.RC, cube), meta 7",
            Ruling.MIGRATED_NOW),
        layer(280, "marble_pr_exploration", "marble",
            "ST.block(MD.PR_EXPLORATION, projectred.exploration.stone), meta 0",
            Ruling.MIGRATED_NOW),
        layer(281, "marble_bp", "marble",
            "ST.block(MD.BP, marble), meta 0",
            Ruling.MIGRATED_NOW),
        layer(282, "marble_eb", "marble",
            "ST.block(MD.EB, enhancedbiomes.tile.stoneEB), meta 7; enhancedbiomes.tile.stoneCobbleEB, meta 7",
            Ruling.MIGRATED_NOW),
        layer(283, "marble_pfaa", "marble",
            "ST.block(MD.PFAA, strongStone), meta 5; strongCobble, meta 5",
            Ruling.MIGRATED_NOW),
        layer(284, "marble_ub", "marble",
            "ST.block(MD.UB, metamorphicStone), meta 10; metamorphicCobblestone, meta 2",
            Ruling.MIGRATED_BEFORE_BATCH),
        layer(288, "marble_primary", "marble", "BlocksGT.Marble",
            Ruling.MIGRATED_BEFORE_BATCH)
    );

    private static final List<InlineSite> INLINE_SITES = List.of(
        site(285, "marble_ub", "cassiterite", 16, 20, 80,
            Ruling.MIGRATED_BEFORE_BATCH),
        new InlineSite(
            286,
            "marble_ub",
            MaterialId.gt6Modern("dioptase"),
            64,
            24,
            48,
            Set.of(StoneLayerBiomeGroup.MOUNTAINS),
            Ruling.DEFERRED_MATERIAL
        ),
        site(289, "marble_primary", "cassiterite", 16, 20, 80,
            Ruling.MIGRATED_BEFORE_BATCH),
        site(290, "marble_primary", "stannite", 16, 38, 82,
            Ruling.MIGRATED_BEFORE_BATCH),
        site(291, "marble_primary", "kesterite", 16, 38, 82,
            Ruling.MIGRATED_BEFORE_BATCH),
        site(292, "marble_primary", "sphalerite", 8, 10, 30,
            Ruling.MIGRATED_BEFORE_BATCH),
        site(293, "marble_primary", "chalcopyrite", 8, 0, 20,
            Ruling.MIGRATED_BEFORE_BATCH),
        site(294, "marble_primary", "pyrite", 12, 0, 30,
            Ruling.MIGRATED_BEFORE_BATCH)
    );

    private ChalkyStoneLayerRemainderCatalog() {
    }

    public static List<LayerEntry> layers() {
        return LAYERS;
    }

    public static List<InlineSite> inlineSites() {
        return INLINE_SITES;
    }

    private static LayerEntry layer(
        int line,
        String layerId,
        String materialPath,
        String optionalHostExpression,
        Ruling ruling
    ) {
        return new LayerEntry(
            line,
            layerId,
            MaterialId.gt6Modern(materialPath),
            MARBLE_BLOCK,
            optionalHostExpression,
            ruling
        );
    }

    private static InlineSite site(
        int line,
        String ownerLayerId,
        String materialPath,
        int chanceDivisor,
        int minimumY,
        int maximumY,
        Ruling ruling
    ) {
        return new InlineSite(
            line,
            ownerLayerId,
            MaterialId.gt6Modern(materialPath),
            chanceDivisor,
            minimumY,
            maximumY,
            Set.of(),
            ruling
        );
    }
}
