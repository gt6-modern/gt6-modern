// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;

/**
 * Machine-checkable audit catalog for the pinned Andesite segment in
 * {@code Loader_Worldgen.java} L254-L267.
 *
 * <p>The legacy segment contains eight layer registrations: four Rhyolite
 * identities backed by the Andesite GT fallback block, followed by four
 * Andesite identities. External-mod hosts are tracked independently from the
 * clean-install frequency share because {@code StoneLayer} L65-L93 falls back
 * to the supplied GT block when an external block is absent.</p>
 */
public final class AndesiteStoneLayerRemainderCatalog {
    public static final String LEGACY_FILE =
        "src/main/java/gregtech/loaders/b/Loader_Worldgen.java";
    public static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";

    public static final int LEGACY_GLOBAL_LAYER_ADDS = 123;
    public static final int MODERN_GLOBAL_LAYER_ADDS = 42;
    public static final int DEFERRED_GLOBAL_LAYER_ADDS = 81;
    public static final int LEGACY_GLOBAL_INLINE_SITES = 156;
    public static final int MODERN_GLOBAL_INLINE_SITES = 71;
    public static final int DEFERRED_GLOBAL_INLINE_SITES = 85;
    public static final int LEGACY_GLOBAL_DIRECTED_SITES = 40;
    public static final int MODERN_GLOBAL_DIRECTED_SITES = 9;
    public static final int DEFERRED_GLOBAL_DIRECTED_SITES = 31;
    public static final String CLEAN_INSTALL_STONE_HOST = "BlocksGT.Andesite@0";
    public static final String CLEAN_INSTALL_COBBLE_HOST = "BlocksGT.Andesite@1";
    public static final String CLEAN_INSTALL_MOSSY_HOST = "BlocksGT.Andesite@2";

    private static final List<LayerEntry> LAYERS = List.of(
        layer("sl-andesite-rhyolite-min", 254, "MT.STONES.Rhyolite", "rhyolite",
            "MIN:rhyolite", 0, "minecraft:cobblestone", 0,
            "minecraft:mossy_cobblestone", 0,
            "", LayerResolution.DEFERRED_MATERIAL, HostResolution.DEFERRED_OPTIONAL_MOD,
            "rhyolite is cataloged but not runtime-registered"),
        layer("sl-andesite-rhyolite-ub-2", 255, "MT.STONES.Rhyolite", "rhyolite",
            "UB:igneousStone", 10, "UB:igneousCobblestone", 2,
            "minecraft:mossy_cobblestone", 0,
            "", LayerResolution.DEFERRED_MATERIAL, HostResolution.DEFERRED_OPTIONAL_MOD,
            "rhyolite is cataloged but not runtime-registered"),
        layer("sl-andesite-rhyolite-pfaa-7", 256, "MT.STONES.Rhyolite", "rhyolite",
            "PFAA:strongStone", 7, "PFAA:strongCobble", 7,
            "minecraft:mossy_cobblestone", 0,
            "", LayerResolution.DEFERRED_MATERIAL, HostResolution.DEFERRED_OPTIONAL_MOD,
            "rhyolite is cataloged but not runtime-registered"),
        layer("sl-andesite-rhyolite-eb-5", 257, "MT.STONES.Rhyolite", "rhyolite",
            "EB:enhancedbiomes.tile.stoneEB", 5,
            "EB:enhancedbiomes.tile.stoneCobbleEB", 5,
            "minecraft:mossy_cobblestone", 0,
            "", LayerResolution.DEFERRED_MATERIAL, HostResolution.DEFERRED_OPTIONAL_MOD,
            "rhyolite is cataloged but not runtime-registered"),
        layer("sl-andesite-min", 259, "MT.STONES.Andesite", "andesite",
            "MIN:andesite", 0, "minecraft:cobblestone", 0,
            "minecraft:mossy_cobblestone", 0,
            "andesite", LayerResolution.MIGRATED_PREEXISTING,
            HostResolution.DEFERRED_OPTIONAL_MOD, "MIN host adapter is not present"),
        layer("sl-andesite-pfaa-0", 260, "MT.STONES.Andesite", "andesite",
            "PFAA:strongStone", 0, "PFAA:strongCobble", 0,
            "minecraft:mossy_cobblestone", 0,
            "andesite_pfaa_0", LayerResolution.MIGRATED_THIS_BATCH,
            HostResolution.DEFERRED_OPTIONAL_MOD, "PFAA host adapter is not present"),
        layer("sl-andesite-ub-3", 261, "MT.STONES.Andesite", "andesite",
            "UB:igneousStone", 11, "UB:igneousCobblestone", 3,
            "minecraft:mossy_cobblestone", 0,
            "andesite_igneous_3", LayerResolution.MIGRATED_PREEXISTING,
            HostResolution.DEFERRED_OPTIONAL_MOD, "UB host adapter is not present"),
        layer("sl-andesite-primary", 264, "BlocksGT.Andesite", "andesite",
            "BlocksGT.Andesite", 0, "BlocksGT.Andesite", 1,
            "BlocksGT.Andesite", 2,
            "andesite_primary", LayerResolution.MIGRATED_PREEXISTING,
            HostResolution.MODERN_GT_FALLBACK, "")
    );

    private static final List<InlineSiteEntry> INLINE_SITES = List.of(
        new InlineSiteEntry(
            "sls-andesite-bromargyrite", 262, 261, "MT.OREMATS.Bromargyrite",
            "bromargyrite", 8, 0, 32, "",
            "andesite_igneous_3", SiteResolution.DEFERRED_MATERIAL,
            "bromargyrite is cataloged but not runtime-registered"
        ),
        new InlineSiteEntry(
            "sls-andesite-gold-low", 265, 264, "MT.Au", "gold", 12, 0, 32, "",
            "andesite_primary", SiteResolution.MIGRATED_PREEXISTING, ""
        ),
        new InlineSiteEntry(
            "sls-andesite-gold-mesa", 266, 264, "MT.Au", "gold", 8, 33, 64, "MESA",
            "andesite_primary", SiteResolution.MIGRATED_PREEXISTING, ""
        )
    );

    private AndesiteStoneLayerRemainderCatalog() {
    }

    public static List<LayerEntry> layers() {
        return LAYERS;
    }

    public static List<InlineSiteEntry> inlineSites() {
        return INLINE_SITES;
    }

    public static LayerEntry migratedThisBatch() {
        List<LayerEntry> migrated = LAYERS.stream()
            .filter(entry -> entry.resolution() == LayerResolution.MIGRATED_THIS_BATCH)
            .toList();
        if (migrated.size() != 1) {
            throw new IllegalStateException(
                "Expected one Andesite remainder layer, found " + migrated.size()
            );
        }
        return migrated.getFirst();
    }

    private static LayerEntry layer(
        String catalogId,
        int legacyLine,
        String legacySymbol,
        String semanticMaterial,
        String legacyStoneHost,
        int legacyStoneMeta,
        String legacyCobbleHost,
        int legacyCobbleMeta,
        String legacyMossyHost,
        int legacyMossyMeta,
        String modernLayerId,
        LayerResolution resolution,
        HostResolution hostResolution,
        String blocker
    ) {
        return new LayerEntry(
            catalogId,
            legacyLine,
            legacySymbol,
            semanticMaterial,
            legacyStoneHost,
            legacyStoneMeta,
            legacyCobbleHost,
            legacyCobbleMeta,
            legacyMossyHost,
            legacyMossyMeta,
            modernLayerId,
            resolution,
            hostResolution,
            blocker
        );
    }

    public enum LayerResolution {
        MIGRATED_PREEXISTING,
        MIGRATED_THIS_BATCH,
        DEFERRED_MATERIAL
    }

    public enum HostResolution {
        MODERN_GT_FALLBACK,
        DEFERRED_OPTIONAL_MOD
    }

    public enum SiteResolution {
        MIGRATED_PREEXISTING,
        DEFERRED_MATERIAL
    }

    public record LayerEntry(
        String catalogId,
        int legacyLine,
        String legacySymbol,
        String semanticMaterial,
        String legacyStoneHost,
        int legacyStoneMeta,
        String legacyCobbleHost,
        int legacyCobbleMeta,
        String legacyMossyHost,
        int legacyMossyMeta,
        String modernLayerId,
        LayerResolution resolution,
        HostResolution hostResolution,
        String blocker
    ) {
    }

    public record InlineSiteEntry(
        String catalogId,
        int legacyLine,
        int parentLayerLine,
        String legacySymbol,
        String material,
        int chanceDivisor,
        int legacyMinimumY,
        int legacyMaximumY,
        String biomeGroup,
        String modernLayerId,
        SiteResolution resolution,
        String blocker
    ) {
    }
}
