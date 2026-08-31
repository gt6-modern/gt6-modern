// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Objects;

/**
 * Machine-checkable audit of the Dolomite/Limestone natural paragraph in
 * pinned {@code Loader_Worldgen.java} L297-L336.
 *
 * <p>The three legacy add families stay distinct: Dolomite host aliases,
 * Limestone host aliases, and the two bare Limestone inline-ore groups.
 * Resolution is deliberately source-unit based: one layer add can already
 * exist while one of its inline sites remains material-deferred. This keeps
 * the add/inline/interface totals auditable without treating an aggregate as
 * a runtime implementation.</p>
 */
public final class LimestoneStoneLayerRemainderCatalog {
    public enum AddFamily {
        DOLOMITE_ALIAS,
        LIMESTONE_ALIAS,
        BARE_INLINE
    }

    public enum Resolution {
        ALREADY_MIGRATED,
        MIGRATED_NOW,
        DEFERRED_MATERIAL
    }

    public record InlineOre(
        int parentAddLine,
        int sourceLine,
        String materialPath,
        int chanceDivisor,
        int legacyMinimumY,
        int legacyMaximumY,
        Resolution resolution
    ) {
        public InlineOre {
            Objects.requireNonNull(materialPath, "materialPath");
            Objects.requireNonNull(resolution, "resolution");
            if (parentAddLine < 1 || sourceLine <= parentAddLine) {
                throw new IllegalArgumentException("Invalid inline-ore provenance lines");
            }
            if (materialPath.isBlank() || chanceDivisor < 1) {
                throw new IllegalArgumentException("Invalid inline-ore identity or divisor");
            }
            if (legacyMinimumY > legacyMaximumY) {
                throw new IllegalArgumentException("Inline-ore Y band must be normalized");
            }
        }
    }

    public record LayerAdd(
        int sourceLine,
        AddFamily family,
        String auditId,
        String runtimeLayerId,
        String legacyMaterialPath,
        String legacyHostAlias,
        Resolution resolution,
        List<InlineOre> inlineOres
    ) {
        public LayerAdd {
            Objects.requireNonNull(family, "family");
            Objects.requireNonNull(auditId, "auditId");
            Objects.requireNonNull(runtimeLayerId, "runtimeLayerId");
            Objects.requireNonNull(legacyMaterialPath, "legacyMaterialPath");
            Objects.requireNonNull(legacyHostAlias, "legacyHostAlias");
            Objects.requireNonNull(resolution, "resolution");
            Objects.requireNonNull(inlineOres, "inlineOres");
            inlineOres = List.copyOf(inlineOres);
            if (sourceLine < 1 || auditId.isBlank() || runtimeLayerId.isBlank()
                || legacyMaterialPath.isBlank() || legacyHostAlias.isBlank()) {
                throw new IllegalArgumentException("Invalid layer-add audit row");
            }
            for (InlineOre ore : inlineOres) {
                if (ore.parentAddLine() != sourceLine) {
                    throw new IllegalArgumentException(
                        "Inline ore parent mismatch at line " + ore.sourceLine()
                    );
                }
            }
        }
    }

    public record InterfaceOre(int sourceLine) {
        public InterfaceOre {
            if (sourceLine < 1) {
                throw new IllegalArgumentException("Invalid interface-ore source line");
            }
        }
    }

    public record Summary(
        int addTotal,
        int addAlreadyMigrated,
        int addMigratedNow,
        int addDeferredMaterial,
        int inlineTotal,
        int inlineAlreadyMigrated,
        int inlineMigratedNow,
        int inlineDeferredMaterial,
        int interfaceTotal
    ) {
    }

    private static final List<LayerAdd> ADDS = List.of(
        add(297, AddFamily.DOLOMITE_ALIAS, "dolomite_min", "limestone",
            "dolomite", "MD.MIN:dolomite", Resolution.ALREADY_MIGRATED),
        add(298, AddFamily.DOLOMITE_ALIAS, "dolomite_eb_8", "dolomite_eb_8",
            "dolomite", "MD.EB:stoneEB@8/cobbleEB@8", Resolution.DEFERRED_MATERIAL),
        add(299, AddFamily.DOLOMITE_ALIAS, "dolomite_ub_sedimentary_5",
            "limestone_sedimentary_5", "dolomite", "MD.UB:sedimentaryStone@13",
            Resolution.ALREADY_MIGRATED,
            ore(299, 300, "bone", 8, 30, 60, Resolution.DEFERRED_MATERIAL)),

        add(303, AddFamily.LIMESTONE_ALIAS, "limestone_pfaa_medium_0",
            "limestone_pfaa_medium_0", "limestone",
            "MD.PFAA:mediumStone@0/mediumCobble@0", Resolution.MIGRATED_NOW),
        add(304, AddFamily.LIMESTONE_ALIAS, "limestone_min",
            "limestone_min", "limestone", "MD.MIN:limestone", Resolution.MIGRATED_NOW),
        add(305, AddFamily.LIMESTONE_ALIAS, "limestone_eb_3",
            "limestone_eb_3", "limestone", "MD.EB:stoneEB@3/cobbleEB@3",
            Resolution.MIGRATED_NOW),
        add(306, AddFamily.LIMESTONE_ALIAS, "limestone_bop_rocks",
            "limestone_bop_rocks", "limestone", "MD.BoP:rocks",
            Resolution.MIGRATED_NOW),
        add(307, AddFamily.LIMESTONE_ALIAS, "limestone_chsl",
            "limestone_chsl", "limestone", "MD.CHSL:limestone",
            Resolution.ALREADY_MIGRATED,
            ore(307, 308, "salt", 8, 40, 80, Resolution.ALREADY_MIGRATED)),
        add(310, AddFamily.LIMESTONE_ALIAS, "limestone_ub_sedimentary_0",
            "limestone_sedimentary_0", "limestone", "MD.UB:sedimentaryStone@8",
            Resolution.ALREADY_MIGRATED,
            ore(310, 311, "stibnite", 24, 10, 30, Resolution.ALREADY_MIGRATED),
            ore(310, 312, "galena", 8, 30, 120, Resolution.ALREADY_MIGRATED),
            ore(310, 313, "lead", 16, 50, 70, Resolution.ALREADY_MIGRATED)),

        add(315, AddFamily.BARE_INLINE, "limestone_primary", "limestone_primary",
            "limestone", "BlocksGT.Limestone", Resolution.ALREADY_MIGRATED,
            ore(315, 316, "pyrite", 16, 0, 30, Resolution.ALREADY_MIGRATED),
            ore(315, 317, "arsenopyrite", 16, 0, 20, Resolution.ALREADY_MIGRATED),
            ore(315, 318, "galena", 8, 5, 25, Resolution.ALREADY_MIGRATED),
            ore(315, 319, "galena", 8, 80, 120, Resolution.ALREADY_MIGRATED),
            ore(315, 320, "wulfenite", 32, 30, 45, Resolution.ALREADY_MIGRATED),
            ore(315, 321, "powellite", 32, 35, 50, Resolution.ALREADY_MIGRATED),
            ore(315, 322, "molybdenite", 128, 30, 50, Resolution.ALREADY_MIGRATED),
            ore(315, 323, "tetrahedrite", 8, 40, 80, Resolution.ALREADY_MIGRATED),
            ore(315, 324, "copper", 16, 40, 80, Resolution.ALREADY_MIGRATED)),
        add(326, AddFamily.BARE_INLINE, "limestone_tungsten", "limestone_tungsten",
            "limestone", "BlocksGT.Limestone", Resolution.ALREADY_MIGRATED,
            ore(326, 327, "scheelite", 64, 0, 16, Resolution.ALREADY_MIGRATED),
            ore(326, 328, "wolframite", 64, 0, 16, Resolution.ALREADY_MIGRATED),
            ore(326, 329, "ferberite", 64, 0, 16, Resolution.ALREADY_MIGRATED),
            ore(326, 330, "huebnerite", 64, 0, 16, Resolution.ALREADY_MIGRATED),
            ore(326, 331, "tungstate", 64, 0, 16, Resolution.ALREADY_MIGRATED),
            ore(326, 332, "yellow_limonite", 8, 16, 48, Resolution.ALREADY_MIGRATED),
            ore(326, 333, "brown_limonite", 8, 32, 64, Resolution.ALREADY_MIGRATED),
            ore(326, 334, "malachite", 12, 16, 64, Resolution.ALREADY_MIGRATED),
            ore(326, 335, "azurite", 24, 16, 64, Resolution.ALREADY_MIGRATED))
    );

    private static final List<InlineOre> INLINE_ORES = ADDS.stream()
        .flatMap(add -> add.inlineOres().stream())
        .toList();
    private static final List<InterfaceOre> INTERFACES = List.of();
    private static final Summary SUMMARY = summarize();

    private LimestoneStoneLayerRemainderCatalog() {
    }

    public static List<LayerAdd> adds() {
        return ADDS;
    }

    public static List<InlineOre> inlineOres() {
        return INLINE_ORES;
    }

    /** L297-L336 contains no bothsides/topbottom registration. */
    public static List<InterfaceOre> interfaces() {
        return INTERFACES;
    }

    public static Summary summary() {
        return SUMMARY;
    }

    public static List<String> migratedNowLayerIds() {
        return ADDS.stream()
            .filter(add -> add.resolution() == Resolution.MIGRATED_NOW)
            .map(LayerAdd::runtimeLayerId)
            .toList();
    }

    private static LayerAdd add(
        int line,
        AddFamily family,
        String auditId,
        String runtimeLayerId,
        String material,
        String host,
        Resolution resolution,
        InlineOre... ores
    ) {
        return new LayerAdd(
            line, family, auditId, runtimeLayerId, material, host, resolution, List.of(ores)
        );
    }

    private static InlineOre ore(
        int parentLine,
        int line,
        String material,
        int divisor,
        int minimumY,
        int maximumY,
        Resolution resolution
    ) {
        return new InlineOre(
            parentLine, line, material, divisor, minimumY, maximumY, resolution
        );
    }

    private static Summary summarize() {
        return new Summary(
            ADDS.size(),
            countAdds(Resolution.ALREADY_MIGRATED),
            countAdds(Resolution.MIGRATED_NOW),
            countAdds(Resolution.DEFERRED_MATERIAL),
            INLINE_ORES.size(),
            countInline(Resolution.ALREADY_MIGRATED),
            countInline(Resolution.MIGRATED_NOW),
            countInline(Resolution.DEFERRED_MATERIAL),
            INTERFACES.size()
        );
    }

    private static int countAdds(Resolution resolution) {
        return Math.toIntExact(ADDS.stream().filter(add -> add.resolution() == resolution).count());
    }

    private static int countInline(Resolution resolution) {
        return Math.toIntExact(
            INLINE_ORES.stream().filter(ore -> ore.resolution() == resolution).count()
        );
    }
}
