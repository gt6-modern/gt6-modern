// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;

/**
 * Machine-checkable audit of the complete pinned Granite natural section,
 * {@code Loader_Worldgen.java} L339-L382.
 *
 * <p>The catalog separates clean-install runtime parity from optional-mod
 * host parity. An optional host may be absent while its GT6 fallback still
 * contributes one ordered-list frequency share. The fallback rows are
 * therefore auditable without pretending that PFAA, UB or MIN block bindings
 * exist in the modern runtime. Seven rows name optional hosts; only the two
 * previously missing bare fallback shares at L343/L358 change this batch's
 * runtime list.</p>
 */
public final class GraniteStoneLayerRemainderCatalog {
    public static final int LEGACY_LAYER_ADD_TOTAL = 11;
    public static final int LEGACY_INLINE_SITE_TOTAL = 21;

    public enum MigrationStatus {
        MIGRATED_PREEXISTING,
        MIGRATED_THIS_BATCH,
        DEFERRED_MATERIAL
    }

    public enum HostStatus {
        GT6_OWNED,
        OPTIONAL_MOD_FALLBACK_MIGRATED
    }

    public enum SiteGate {
        ALWAYS,
        HBM_NOT_LOADED
    }

    public record LayerAudit(
        int legacyLine,
        String modernLayerId,
        MaterialId semanticMaterial,
        MaterialId fallbackFamily,
        String legacyHost,
        HostStatus hostStatus,
        boolean noDeep,
        int inlineSiteCount,
        MigrationStatus migrationStatus
    ) {
        public LayerAudit {
            if (legacyLine <= 0 || inlineSiteCount < 0) {
                throw new IllegalArgumentException("invalid Granite layer audit counts");
            }
            Objects.requireNonNull(modernLayerId, "modernLayerId");
            Objects.requireNonNull(semanticMaterial, "semanticMaterial");
            Objects.requireNonNull(fallbackFamily, "fallbackFamily");
            Objects.requireNonNull(legacyHost, "legacyHost");
            Objects.requireNonNull(hostStatus, "hostStatus");
            Objects.requireNonNull(migrationStatus, "migrationStatus");
            if (legacyHost.isBlank()) {
                throw new IllegalArgumentException("legacyHost must not be blank");
            }
            boolean deferred = migrationStatus == MigrationStatus.DEFERRED_MATERIAL;
            if (deferred != modernLayerId.isEmpty()) {
                throw new IllegalArgumentException(
                    "only deferred rows may omit modernLayerId: L" + legacyLine
                );
            }
        }
    }

    public record InlineSiteAudit(
        int legacyLine,
        String ownerLayerId,
        MaterialId material,
        int chanceDivisor,
        int legacyMinimumYInclusive,
        int legacyMaximumYInclusive,
        Set<StoneLayerBiomeGroup> biomes,
        SiteGate gate,
        MigrationStatus migrationStatus
    ) {
        public InlineSiteAudit {
            if (legacyLine <= 0 || chanceDivisor <= 0
                || legacyMaximumYInclusive < legacyMinimumYInclusive) {
                throw new IllegalArgumentException("invalid Granite inline-site audit values");
            }
            Objects.requireNonNull(ownerLayerId, "ownerLayerId");
            Objects.requireNonNull(material, "material");
            Objects.requireNonNull(biomes, "biomes");
            Objects.requireNonNull(gate, "gate");
            Objects.requireNonNull(migrationStatus, "migrationStatus");
            if (ownerLayerId.isBlank()) {
                throw new IllegalArgumentException("ownerLayerId must not be blank");
            }
            biomes = Set.copyOf(biomes);
        }
    }

    private static final List<LayerAudit> LAYERS = List.of(
        layer(342, "granite_black", "granite_black", "granite_black",
            "PFAA:strongStone@3/PFAA:strongCobble@3",
            HostStatus.OPTIONAL_MOD_FALLBACK_MIGRATED, false, 0,
            MigrationStatus.MIGRATED_PREEXISTING),
        layer(343, "granite_black_igneous_9", "granite_black", "granite_black",
            "UB:igneousStone@9/UB:igneousCobblestone@1",
            HostStatus.OPTIONAL_MOD_FALLBACK_MIGRATED, false, 0,
            MigrationStatus.MIGRATED_THIS_BATCH),
        layer(344, "granite_black_primary", "granite_black", "granite_black",
            "GT6:GraniteBlack", HostStatus.GT6_OWNED, false, 10,
            MigrationStatus.MIGRATED_PREEXISTING),
        layer(357, "granite_red", "granite_red", "granite_red",
            "UB:igneousStone@8/UB:igneousCobblestone@0",
            HostStatus.OPTIONAL_MOD_FALLBACK_MIGRATED, false, 0,
            MigrationStatus.MIGRATED_PREEXISTING),
        layer(358, "granite_red_min_granite", "granite_red", "granite_red",
            "MIN:granite@0", HostStatus.OPTIONAL_MOD_FALLBACK_MIGRATED, false, 0,
            MigrationStatus.MIGRATED_THIS_BATCH),
        layer(359, "granite_red_primary", "granite_red", "granite_red",
            "GT6:GraniteRed", HostStatus.GT6_OWNED, false, 5,
            MigrationStatus.MIGRATED_PREEXISTING),
        layer(367, "granite_sulfur", "sulfur", "granite",
            "MIN:sulfur_ore@0", HostStatus.OPTIONAL_MOD_FALLBACK_MIGRATED, true, 0,
            MigrationStatus.MIGRATED_PREEXISTING),
        layer(369, "granite_kno3", "potassium_nitrate", "granite",
            "MIN:nitrate_ore@0", HostStatus.OPTIONAL_MOD_FALLBACK_MIGRATED, true, 0,
            MigrationStatus.MIGRATED_THIS_BATCH),
        layer(371, "granite_lignite", "lignite", "granite",
            "UB:sedimentaryStone@12", HostStatus.OPTIONAL_MOD_FALLBACK_MIGRATED,
            true, 0, MigrationStatus.MIGRATED_PREEXISTING),
        layer(373, "granite_topaz", "granite", "granite",
            "GT6:Granite", HostStatus.GT6_OWNED, false, 2,
            MigrationStatus.MIGRATED_PREEXISTING),
        layer(377, "granite_apatite", "granite", "granite",
            "GT6:Granite", HostStatus.GT6_OWNED, false, 4,
            MigrationStatus.MIGRATED_PREEXISTING)
    );

    private static final List<InlineSiteAudit> INLINE_SITES = List.of(
        site(345, "granite_black_primary", "cooperite", 32, 0, 16),
        site(346, "granite_black_primary", "sperrylite", 32, 0, 16),
        site(347, "granite_black_primary", "iridium", 64, 0, 8),
        site(348, "granite_black_primary", "emerald", 64, 24, 48,
            StoneLayerBiomeGroup.MOUNTAINS),
        site(349, "granite_black_primary", "aquamarine", 64, 8, 32,
            StoneLayerBiomeGroup.OCEAN_BEACH),
        site(350, "granite_black_primary", "morganite", 64, 24, 48,
            StoneLayerBiomeGroup.JUNGLE),
        site(351, "granite_black_primary", "heliodor", 64, 24, 48,
            StoneLayerBiomeGroup.DESERT),
        site(352, "granite_black_primary", "goshenite", 64, 24, 48,
            StoneLayerBiomeGroup.FROZEN),
        site(353, "granite_black_primary", "bixbite", 64, 24, 48,
            StoneLayerBiomeGroup.SAVANNA),
        site(354, "granite_black_primary", "maxixe", 64, 24, 48,
            StoneLayerBiomeGroup.TAIGA),
        site(360, "granite_red_primary", "pitchblende", 32, 0, 18),
        site(361, "granite_red_primary", "uraninite", 32, 0, 16),
        gatedSite(362, "granite_red_primary", "tantalite", 64, 30, 40),
        gatedSite(363, "granite_red_primary", "columbite", 64, 30, 40),
        gatedSite(364, "granite_red_primary", "coltan", 16, 20, 50),
        site(374, "granite_topaz", "blue_topaz", 64, 8, 32,
            StoneLayerBiomeGroup.OCEAN_BEACH),
        site(375, "granite_topaz", "topaz", 64, 24, 48,
            StoneLayerBiomeGroup.FROZEN),
        site(378, "granite_apatite", "apatite", 8, 32, 64),
        site(379, "granite_apatite", "phosphate", 24, 36, 60),
        migratedSite(380, "granite_apatite", "phosphorite", 24, 40, 56),
        migratedSite(381, "granite_apatite", "red_phosphorus", 24, 44, 52)
    );

    private GraniteStoneLayerRemainderCatalog() {
    }

    public static List<LayerAudit> layers() {
        return LAYERS;
    }

    public static List<InlineSiteAudit> inlineSites() {
        return INLINE_SITES;
    }

    private static LayerAudit layer(
        int line,
        String layerId,
        String material,
        String fallback,
        String host,
        HostStatus hostStatus,
        boolean noDeep,
        int inlineCount,
        MigrationStatus status
    ) {
        return new LayerAudit(
            line,
            layerId,
            MaterialId.gt6Modern(material),
            MaterialId.gt6Modern(fallback),
            host,
            hostStatus,
            noDeep,
            inlineCount,
            status
        );
    }

    private static InlineSiteAudit site(
        int line,
        String owner,
        String material,
        int divisor,
        int minimumY,
        int maximumY,
        StoneLayerBiomeGroup... biomes
    ) {
        return new InlineSiteAudit(
            line,
            owner,
            MaterialId.gt6Modern(material),
            divisor,
            minimumY,
            maximumY,
            Set.copyOf(List.of(biomes)),
            SiteGate.ALWAYS,
            MigrationStatus.MIGRATED_PREEXISTING
        );
    }

    private static InlineSiteAudit gatedSite(
        int line,
        String owner,
        String material,
        int divisor,
        int minimumY,
        int maximumY
    ) {
        return new InlineSiteAudit(
            line,
            owner,
            MaterialId.gt6Modern(material),
            divisor,
            minimumY,
            maximumY,
            Set.of(),
            SiteGate.HBM_NOT_LOADED,
            MigrationStatus.MIGRATED_PREEXISTING
        );
    }

    private static InlineSiteAudit deferredSite(
        int line,
        String owner,
        String material,
        int divisor,
        int minimumY,
        int maximumY
    ) {
        return new InlineSiteAudit(
            line,
            owner,
            MaterialId.gt6Modern(material),
            divisor,
            minimumY,
            maximumY,
            Set.of(),
            SiteGate.ALWAYS,
            MigrationStatus.DEFERRED_MATERIAL
        );
    }

    private static InlineSiteAudit migratedSite(
        int line,
        String owner,
        String material,
        int divisor,
        int minimumY,
        int maximumY
    ) {
        return new InlineSiteAudit(
            line,
            owner,
            MaterialId.gt6Modern(material),
            divisor,
            minimumY,
            maximumY,
            Set.of(),
            SiteGate.ALWAYS,
            MigrationStatus.MIGRATED_THIS_BATCH
        );
    }
}
