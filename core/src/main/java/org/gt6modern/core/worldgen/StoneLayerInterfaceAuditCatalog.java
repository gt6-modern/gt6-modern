// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.StarterMaterials;

/**
 * Machine-checkable audit catalog for the active legacy stone-layer interface
 * declarations in {@code Loader_Worldgen.java} L481-L571.
 *
 * <p>The pinned source contains 19 active {@code bothsides} declarations and
 * two active {@code topbottom} declarations. Expanding them in registration
 * order produces exactly 40 directed pairs. The duplicate-looking declaration
 * at L537-L540 is commented out and is deliberately absent. This catalog is an
 * audit oracle only: executable entries remain owned by
 * {@link StoneLayerOreTables#INTERFACE_ENTRIES}.</p>
 *
 * <p>The current-main audit distinguishes endpoint material registration from
 * an actual stone-layer host carrying the same semantic material. A pair is a
 * new runtime candidate only when both conditions hold at both endpoints and
 * the directed pair is not already present in the runtime table.</p>
 */
public final class StoneLayerInterfaceAuditCatalog {
    /** Legacy helper used by one source declaration. */
    public enum DirectionMode {
        BOTH_SIDES,
        TOP_BOTTOM
    }

    /** Clean-install activation of an individual legacy ore site. */
    public enum Activation {
        ALWAYS,
        HBM_ABSENT
    }

    /** Current-main disposition of one expanded directed pair. */
    public enum Disposition {
        ALREADY_MIGRATED,
        RUNTIME_READY_NEW,
        DEFERRED_ENDPOINT_NOT_READY
    }

    /** One active {@code StoneLayerOres} constructor in the pinned source. */
    public record LegacySite(
        int sourceLine,
        MaterialId oreMaterial,
        int chanceDivisor,
        int legacyMinimumYInclusive,
        int legacyMaximumYInclusive,
        List<StoneLayerBiomeGroup> biomes,
        Activation activation
    ) {
        public LegacySite {
            Objects.requireNonNull(oreMaterial, "oreMaterial");
            Objects.requireNonNull(biomes, "biomes");
            Objects.requireNonNull(activation, "activation");
            biomes = List.copyOf(biomes);
            if (sourceLine < 481 || sourceLine > 571) {
                throw new IllegalArgumentException("Site line outside the audited slice: " + sourceLine);
            }
            if (chanceDivisor <= 0) {
                throw new IllegalArgumentException("Chance divisor must be positive");
            }
            if (legacyMinimumYInclusive > legacyMaximumYInclusive) {
                throw new IllegalArgumentException("Legacy Y band is inverted");
            }
            if (new HashSet<>(biomes).size() != biomes.size()) {
                throw new IllegalArgumentException("Duplicate biome group in one site");
            }
        }

        public int remappedMinimumYInclusive() {
            return Math.max(legacyMinimumYInclusive - 64, -60);
        }

        public int remappedMaximumYInclusive() {
            return legacyMaximumYInclusive - 64;
        }
    }

    /** One active source-level {@code bothsides}/{@code topbottom} call. */
    public record SourceDeclaration(
        int sourceLine,
        DirectionMode mode,
        MaterialId firstMaterial,
        MaterialId secondMaterial,
        List<LegacySite> sites
    ) {
        public SourceDeclaration {
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(firstMaterial, "firstMaterial");
            Objects.requireNonNull(secondMaterial, "secondMaterial");
            Objects.requireNonNull(sites, "sites");
            sites = List.copyOf(sites);
            if (sourceLine < 481 || sourceLine > 571 || sourceLine == 537) {
                throw new IllegalArgumentException("Invalid active declaration line: " + sourceLine);
            }
            if (sites.isEmpty()) {
                throw new IllegalArgumentException("Interface declaration must contain sites");
            }
        }
    }

    /** One directed pair after expanding the legacy registration helper. */
    public record DirectedPair(
        int ordinal,
        int sourceLine,
        MaterialId topMaterial,
        MaterialId bottomMaterial,
        List<LegacySite> sites
    ) {
        public DirectedPair {
            Objects.requireNonNull(topMaterial, "topMaterial");
            Objects.requireNonNull(bottomMaterial, "bottomMaterial");
            Objects.requireNonNull(sites, "sites");
            sites = List.copyOf(sites);
            if (ordinal < 0) {
                throw new IllegalArgumentException("Directed-pair ordinal must be non-negative");
            }
        }
    }

    /** Readiness evidence and disposition for one current-main directed pair. */
    public record AuditEntry(
        DirectedPair pair,
        boolean topMaterialReady,
        boolean topHostReady,
        boolean bottomMaterialReady,
        boolean bottomHostReady,
        Disposition disposition
    ) {
        public AuditEntry {
            Objects.requireNonNull(pair, "pair");
            Objects.requireNonNull(disposition, "disposition");
        }

        public boolean bothEndpointsRuntimeReady() {
            return topMaterialReady && topHostReady && bottomMaterialReady && bottomHostReady;
        }
    }

    private record PairKey(MaterialId topMaterial, MaterialId bottomMaterial) {
    }

    private static final List<SourceDeclaration> SOURCE_DECLARATIONS = List.of(
        both(481, "coal", "stone",
            site(482, "amber", 4, 30, 70, StoneLayerBiomeGroup.OCEAN_BEACH),
            site(483, "amber", 8, 30, 70, StoneLayerBiomeGroup.RIVER_LAKE),
            site(484, "dominican_amber", 8, 30, 70, StoneLayerBiomeGroup.SHROOM)),
        both(486, "lignite", "stone",
            site(487, "amber", 4, 30, 70, StoneLayerBiomeGroup.OCEAN_BEACH),
            site(488, "amber", 8, 30, 70, StoneLayerBiomeGroup.RIVER_LAKE),
            site(489, "dominican_amber", 8, 30, 70, StoneLayerBiomeGroup.SHROOM)),
        both(491, "oil_shale", "stone",
            site(492, "amber", 4, 30, 70, StoneLayerBiomeGroup.OCEAN_BEACH),
            site(493, "amber", 8, 30, 70, StoneLayerBiomeGroup.RIVER_LAKE),
            site(494, "dominican_amber", 8, 30, 70, StoneLayerBiomeGroup.SHROOM)),
        both(496, "komatiite", "basalt", site(497, "perlite", 4, 0, 16)),
        both(499, "gabbro", "basalt", site(500, "perlite", 4, 0, 16)),
        both(502, "limestone", "basalt",
            site(503, "ilmenite", 8, 0, 32),
            site(504, "rutile", 12, 0, 32)),
        topBottom(506, "dolomite", "diorite",
            site(507, "opal", 64, 48, 64),
            site(508, "diatomite", 16, 16, 64)),
        both(510, "dolomite", "sylvite", site(511, "iodine_salt", 12, 32, 64)),
        both(513, "dolomite", "quartzite",
            site(514, "kyanite", 16, 32, 72),
            site(515, "lepidolite", 32, 16, 48),
            site(516, "spodumene", 32, 32, 64),
            hbmAbsentSite(517, "tantalite", 128, 16, 48),
            hbmAbsentSite(518, "columbite", 128, 16, 48),
            hbmAbsentSite(519, "coltan", 32, 8, 56)),
        both(521, "talc", "salt", site(522, "borax", 8, 16, 48)),
        both(524, "chalk", "quartzite",
            site(525, "asbestos", 4, 0, 48),
            site(526, "talc", 4, 0, 80),
            site(527, "glauconite", 4, 32, 80)),
        both(529, "rhyolite", "quartzite", site(530, "alunite", 4, 32, 80)),
        both(532, "gneiss", "gypsum",
            site(533, "mirabilite", 8, 16, 64),
            site(534, "trona", 8, 16, 64)),
        both(541, "granite", "salt", site(542, "zeolite", 8, 16, 48)),
        both(544, "granite", "sylvite", site(545, "pollucite", 8, 16, 48)),
        both(547, "granite_red", "gneiss",
            site(548, "vermiculite", 8, 48, 80),
            site(549, "asbestos", 64, 16, 48)),
        both(551, "granite_black", "gneiss",
            site(552, "mica", 8, 16, 48),
            site(553, "biotite", 16, 16, 48)),
        both(555, "granite_black", "marble",
            site(556, "lapis", 8, 0, 48),
            site(557, "sodalite", 16, 0, 48),
            site(558, "lazurite", 16, 0, 48),
            site(559, "pyrite", 16, 0, 48)),
        topBottom(561, "granite_black", "basalt",
            site(562, "diamond", 64, 0, 32),
            site(563, "pink_diamond", 32, 0, 32, StoneLayerBiomeGroup.JUNGLE),
            site(564, "graphite", 8, 0, 32)),
        both(566, "granite_black", "granite", site(567, "zircon", 24, 0, 32)),
        both(569, "granite_black", "granite_red", site(570, "zircon", 24, 0, 32))
    );

    private static final List<DirectedPair> DIRECTED_PAIRS = expand(SOURCE_DECLARATIONS);

    private StoneLayerInterfaceAuditCatalog() {
    }

    public static List<SourceDeclaration> sourceDeclarations() {
        return SOURCE_DECLARATIONS;
    }

    public static List<DirectedPair> directedPairs() {
        return DIRECTED_PAIRS;
    }

    /**
     * Classifies all 40 source pairs against the current-main material,
     * stone-layer-host and already-migrated runtime catalogs.
     */
    public static List<AuditEntry> currentMainAudit() {
        MaterialRegistry materials = StarterMaterials.createRegistry();
        Set<MaterialId> hostReadyMaterials = OverworldStoneLayers.layers().stream()
            .map(StoneLayerDefinition::material)
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
        Set<PairKey> migratedPairs = StoneLayerOreTables.INTERFACE_ENTRIES.stream()
            .map(entry -> new PairKey(entry.topMaterial(), entry.bottomMaterial()))
            .collect(java.util.stream.Collectors.toUnmodifiableSet());

        return DIRECTED_PAIRS.stream().map(pair -> {
            boolean topMaterialReady = materials.get(pair.topMaterial()).isPresent();
            boolean bottomMaterialReady = materials.get(pair.bottomMaterial()).isPresent();
            boolean topHostReady = hostReadyMaterials.contains(pair.topMaterial());
            boolean bottomHostReady = hostReadyMaterials.contains(pair.bottomMaterial());
            boolean bothEndpointsReady = topMaterialReady && topHostReady
                && bottomMaterialReady && bottomHostReady;
            PairKey key = new PairKey(pair.topMaterial(), pair.bottomMaterial());
            Disposition disposition;
            if (migratedPairs.contains(key)) {
                disposition = Disposition.ALREADY_MIGRATED;
            } else if (bothEndpointsReady) {
                disposition = Disposition.RUNTIME_READY_NEW;
            } else {
                disposition = Disposition.DEFERRED_ENDPOINT_NOT_READY;
            }
            return new AuditEntry(
                pair,
                topMaterialReady,
                topHostReady,
                bottomMaterialReady,
                bottomHostReady,
                disposition
            );
        }).toList();
    }

    private static List<DirectedPair> expand(List<SourceDeclaration> declarations) {
        List<DirectedPair> result = new ArrayList<>();
        for (SourceDeclaration declaration : declarations) {
            result.add(new DirectedPair(
                result.size(),
                declaration.sourceLine(),
                declaration.firstMaterial(),
                declaration.secondMaterial(),
                declaration.sites()
            ));
            if (declaration.mode() == DirectionMode.BOTH_SIDES) {
                result.add(new DirectedPair(
                    result.size(),
                    declaration.sourceLine(),
                    declaration.secondMaterial(),
                    declaration.firstMaterial(),
                    declaration.sites()
                ));
            }
        }
        return List.copyOf(result);
    }

    private static SourceDeclaration both(
        int sourceLine,
        String firstMaterial,
        String secondMaterial,
        LegacySite... sites
    ) {
        return declaration(sourceLine, DirectionMode.BOTH_SIDES, firstMaterial, secondMaterial, sites);
    }

    private static SourceDeclaration topBottom(
        int sourceLine,
        String topMaterial,
        String bottomMaterial,
        LegacySite... sites
    ) {
        return declaration(sourceLine, DirectionMode.TOP_BOTTOM, topMaterial, bottomMaterial, sites);
    }

    private static SourceDeclaration declaration(
        int sourceLine,
        DirectionMode mode,
        String firstMaterial,
        String secondMaterial,
        LegacySite... sites
    ) {
        return new SourceDeclaration(
            sourceLine,
            mode,
            material(firstMaterial),
            material(secondMaterial),
            List.of(sites)
        );
    }

    private static LegacySite site(
        int sourceLine,
        String oreMaterial,
        int chanceDivisor,
        int minimumY,
        int maximumY,
        StoneLayerBiomeGroup... biomes
    ) {
        return new LegacySite(
            sourceLine,
            material(oreMaterial),
            chanceDivisor,
            minimumY,
            maximumY,
            List.of(biomes),
            Activation.ALWAYS
        );
    }

    private static LegacySite hbmAbsentSite(
        int sourceLine,
        String oreMaterial,
        int chanceDivisor,
        int minimumY,
        int maximumY
    ) {
        return new LegacySite(
            sourceLine,
            material(oreMaterial),
            chanceDivisor,
            minimumY,
            maximumY,
            List.of(),
            Activation.HBM_ABSENT
        );
    }

    private static MaterialId material(String path) {
        return MaterialId.gt6Modern(path);
    }
}
