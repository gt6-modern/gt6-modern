// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.MaterialTags;

/**
 * Machine-checkable adjudication of the pinned Schist paragraph in
 * {@code Loader_Worldgen.java} L406-L434.
 *
 * <p>This catalog is deliberately not consumed by {@link OverworldStoneLayers}.
 * Current main registers none of the five layer materials, and it has no modern
 * equivalent of {@code BlocksGT.SchistGreen} or {@code BlocksGT.SchistBlue}.
 * In addition, the current {@link StoneLayerDefinition} model cannot represent
 * a distinct Schist/Gneiss semantic material on a vanilla-stone host. Ready ore
 * carriers therefore remain blocked by their parent layer instead of treating
 * a legacy fallback as model support or manufacturing a speculative host.</p>
 */
public final class SchistStoneLayerAuditCatalog {
    public static final String LEGACY_COMMIT =
        "3703e40308c8c030763fd6297dea8b210d2a77b1";
    public static final String LEGACY_FILE =
        "src/main/java/gregtech/loaders/b/Loader_Worldgen.java";
    public static final String MODERN_BASELINE_COMMIT =
        "d83dc89de9505eea32ad299764ea09c5f025a60b";

    /** Existing grouped-ledger totals; this audit is a classified subset, not a split. */
    public static final int GROUPED_LAYER_ADD_REMAINDER = 94;
    public static final int GROUPED_INTERFACE_DIRECTION_REMAINDER = 31;
    public static final int GROUPED_INLINE_SITE_REMAINDER = 85;

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9]+(?:_[a-z0-9]+)*");

    /** The block selected by the legacy constructors when optional mods are absent. */
    public enum CleanInstallHost {
        VANILLA_STONE("minecraft:stone", true, false),
        LEGACY_SCHIST_GREEN("BlocksGT.SchistGreen", false, true),
        LEGACY_SCHIST_BLUE("BlocksGT.SchistBlue", false, true);

        private final String legacyIdentity;
        private final boolean currentModernHostReady;
        private final boolean currentModelSupportsSemanticMaterialIdentity;

        CleanInstallHost(
            String legacyIdentity,
            boolean currentModernHostReady,
            boolean currentModelSupportsSemanticMaterialIdentity
        ) {
            this.legacyIdentity = legacyIdentity;
            this.currentModernHostReady = currentModernHostReady;
            this.currentModelSupportsSemanticMaterialIdentity =
                currentModelSupportsSemanticMaterialIdentity;
        }

        public String legacyIdentity() {
            return legacyIdentity;
        }

        public boolean currentModernHostReady() {
            return currentModernHostReady;
        }

        public boolean currentModelSupportsSemanticMaterialIdentity() {
            return currentModelSupportsSemanticMaterialIdentity;
        }
    }

    /** Optional provider used by the preferred legacy host expression. */
    public enum OptionalProvider {
        NONE,
        MIN,
        PFAA,
        UB,
        HBM,
        ENHANCED_BIOMES
    }

    public enum SiteGate {
        CLEAN_INSTALL,
        HBM_LOADED
    }

    public enum LayerRuling {
        READY,
        MODEL_UNSUPPORTED_MATERIAL_HOST_MISMATCH,
        DEFERRED_MATERIAL,
        DEFERRED_HOST,
        DEFERRED_MATERIAL_AND_HOST
    }

    /** One legacy {@code StoneLayerOres} call, preserving U/divisor and Y. */
    public record InlineSite(
        String id,
        int legacyLine,
        MaterialId material,
        int chanceDivisor,
        int legacyMinY,
        int legacyMaxY,
        SiteGate gate,
        boolean explicitForeignOreTarget
    ) {
        public InlineSite {
            requireId(id, "inline site");
            requireLine(legacyLine, "inline site");
            Objects.requireNonNull(material, "material");
            Objects.requireNonNull(gate, "gate");
            if (chanceDivisor <= 0) {
                throw new IllegalArgumentException("Chance divisor must be positive: " + id);
            }
            if (legacyMinY < 0 || legacyMinY > legacyMaxY) {
                throw new IllegalArgumentException("Invalid legacy Y range: " + id);
            }
        }
    }

    /** One legacy {@code StoneLayer.LAYERS.add} call in source order. */
    public record LayerEntry(
        String id,
        int legacyLine,
        MaterialId material,
        CleanInstallHost cleanInstallHost,
        OptionalProvider optionalProvider,
        List<InlineSite> inlineSites
    ) {
        public LayerEntry {
            requireId(id, "layer");
            requireLine(legacyLine, "layer");
            Objects.requireNonNull(material, "material");
            Objects.requireNonNull(cleanInstallHost, "cleanInstallHost");
            Objects.requireNonNull(optionalProvider, "optionalProvider");
            inlineSites = List.copyOf(Objects.requireNonNull(inlineSites, "inlineSites"));
        }
    }

    public record InlineSiteAssessment(
        InlineSite site,
        boolean materialRegistered,
        boolean oreCarrierReady,
        boolean cleanInstallEnabled,
        boolean executableThroughParentLayer
    ) {
        public InlineSiteAssessment {
            Objects.requireNonNull(site, "site");
        }
    }

    public record LayerAssessment(
        LayerEntry layer,
        boolean materialRegistered,
        boolean hostReady,
        boolean materialHostModelSupported,
        LayerRuling ruling,
        List<InlineSiteAssessment> inlineSites
    ) {
        public LayerAssessment {
            Objects.requireNonNull(layer, "layer");
            Objects.requireNonNull(ruling, "ruling");
            inlineSites = List.copyOf(Objects.requireNonNull(inlineSites, "inlineSites"));
        }

        public boolean runtimeReady() {
            return ruling == LayerRuling.READY;
        }
    }

    public record Summary(
        int layerEntries,
        int interfaceDirections,
        int inlineSites,
        int cleanInstallInlineSites,
        int externalGatedInlineSites,
        int currentOreCarriers,
        int runtimeReadyLayers,
        int runtimeExecutableInlineSites
    ) {
    }

    private static final List<LayerEntry> ENTRIES = List.of(
        layer("gneiss_min", 409, "gneiss", CleanInstallHost.VANILLA_STONE,
            OptionalProvider.MIN),
        layer("gneiss_pfaa", 410, "gneiss", CleanInstallHost.VANILLA_STONE,
            OptionalProvider.PFAA),
        layer("gneiss_ub", 411, "gneiss", CleanInstallHost.VANILLA_STONE,
            OptionalProvider.UB),
        layer("gneiss_hbm", 412, "gneiss", CleanInstallHost.VANILLA_STONE,
            OptionalProvider.HBM,
            site("gneiss_graphite", 413, "graphite", 8, 0, 64,
                SiteGate.CLEAN_INSTALL, false),
            site("gneiss_asbestos", 414, "asbestos", 8, 0, 48,
                SiteGate.CLEAN_INSTALL, true),
            site("gneiss_methane_hbm", 415, "methane", 6, 0, 48,
                SiteGate.HBM_LOADED, true),
            site("gneiss_uraninite_hbm", 416, "uraninite", 16, 0, 48,
                SiteGate.HBM_LOADED, true)),
        layer("pinkschist_pfaa", 419, "pinkschist", CleanInstallHost.VANILLA_STONE,
            OptionalProvider.PFAA),
        layer("grayschist_enhanced_biomes", 421, "grayschist",
            CleanInstallHost.VANILLA_STONE, OptionalProvider.ENHANCED_BIOMES),
        layer("greenschist_ub", 423, "greenschist",
            CleanInstallHost.LEGACY_SCHIST_GREEN, OptionalProvider.UB),
        layer("greenschist_pfaa", 424, "greenschist",
            CleanInstallHost.LEGACY_SCHIST_GREEN, OptionalProvider.PFAA),
        layer("greenschist_primary", 425, "greenschist",
            CleanInstallHost.LEGACY_SCHIST_GREEN, OptionalProvider.NONE,
            site("greenschist_andradite", 426, "andradite", 32, 8, 40,
                SiteGate.CLEAN_INSTALL, false),
            site("greenschist_almandine", 427, "almandine", 32, 16, 48,
                SiteGate.CLEAN_INSTALL, false)),
        layer("blueschist_ub", 429, "blueschist",
            CleanInstallHost.LEGACY_SCHIST_BLUE, OptionalProvider.UB),
        layer("blueschist_min", 430, "blueschist",
            CleanInstallHost.LEGACY_SCHIST_BLUE, OptionalProvider.MIN),
        layer("blueschist_primary", 431, "blueschist",
            CleanInstallHost.LEGACY_SCHIST_BLUE, OptionalProvider.NONE,
            site("blueschist_spessartine", 432, "spessartine", 32, 8, 40,
                SiteGate.CLEAN_INSTALL, false),
            site("blueschist_pyrope", 433, "pyrope", 32, 16, 48,
                SiteGate.CLEAN_INSTALL, false))
    );

    static {
        validateCatalog(ENTRIES);
        if (29 + GROUPED_LAYER_ADD_REMAINDER != 123
            || 9 + GROUPED_INTERFACE_DIRECTION_REMAINDER != 40
            || 71 + GROUPED_INLINE_SITE_REMAINDER != 156) {
            throw new IllegalStateException("Stone-layer aggregate remainder conservation failed");
        }
    }

    private SchistStoneLayerAuditCatalog() {
    }

    public static List<LayerEntry> entries() {
        return ENTRIES;
    }

    /** Evaluate the fixed legacy catalog against the current runtime material registry. */
    public static List<LayerAssessment> assess(MaterialRegistry runtimeMaterials) {
        Objects.requireNonNull(runtimeMaterials, "runtimeMaterials");
        return ENTRIES.stream().map(layer -> assess(layer, runtimeMaterials)).toList();
    }

    public static Summary summarize(MaterialRegistry runtimeMaterials) {
        List<LayerAssessment> assessments = assess(runtimeMaterials);
        List<InlineSiteAssessment> sites = assessments.stream()
            .flatMap(assessment -> assessment.inlineSites().stream())
            .toList();
        return new Summary(
            assessments.size(),
            0,
            sites.size(),
            (int) sites.stream().filter(InlineSiteAssessment::cleanInstallEnabled).count(),
            (int) sites.stream().filter(site -> !site.cleanInstallEnabled()).count(),
            (int) sites.stream().filter(InlineSiteAssessment::oreCarrierReady).count(),
            (int) assessments.stream().filter(LayerAssessment::runtimeReady).count(),
            (int) sites.stream().filter(InlineSiteAssessment::executableThroughParentLayer).count()
        );
    }

    private static LayerAssessment assess(
        LayerEntry layer,
        MaterialRegistry runtimeMaterials
    ) {
        boolean materialRegistered = runtimeMaterials.get(layer.material()).isPresent();
        boolean hostReady = layer.cleanInstallHost().currentModernHostReady();
        boolean materialHostModelSupported = layer.cleanInstallHost()
            .currentModelSupportsSemanticMaterialIdentity();
        LayerRuling ruling;
        if (!materialHostModelSupported) {
            ruling = LayerRuling.MODEL_UNSUPPORTED_MATERIAL_HOST_MISMATCH;
        } else if (materialRegistered && hostReady) {
            ruling = LayerRuling.READY;
        } else if (!materialRegistered && !hostReady) {
            ruling = LayerRuling.DEFERRED_MATERIAL_AND_HOST;
        } else if (!materialRegistered) {
            ruling = LayerRuling.DEFERRED_MATERIAL;
        } else {
            ruling = LayerRuling.DEFERRED_HOST;
        }
        boolean parentReady = ruling == LayerRuling.READY;
        List<InlineSiteAssessment> sites = layer.inlineSites().stream().map(site -> {
            var material = runtimeMaterials.get(site.material());
            boolean registered = material.isPresent();
            boolean carrierReady = material
                .map(value -> value.hasTag(MaterialTags.ORE_FORMS))
                .orElse(false);
            boolean cleanInstallEnabled = site.gate() == SiteGate.CLEAN_INSTALL;
            return new InlineSiteAssessment(
                site,
                registered,
                carrierReady,
                cleanInstallEnabled,
                parentReady && carrierReady && cleanInstallEnabled
            );
        }).toList();
        return new LayerAssessment(
            layer,
            materialRegistered,
            hostReady,
            materialHostModelSupported,
            ruling,
            sites
        );
    }

    private static LayerEntry layer(
        String id,
        int legacyLine,
        String materialPath,
        CleanInstallHost host,
        OptionalProvider provider,
        InlineSite... sites
    ) {
        return new LayerEntry(
            id,
            legacyLine,
            MaterialId.gt6Modern(materialPath),
            host,
            provider,
            List.of(sites)
        );
    }

    private static InlineSite site(
        String id,
        int legacyLine,
        String materialPath,
        int chanceDivisor,
        int legacyMinY,
        int legacyMaxY,
        SiteGate gate,
        boolean explicitForeignOreTarget
    ) {
        return new InlineSite(
            id,
            legacyLine,
            MaterialId.gt6Modern(materialPath),
            chanceDivisor,
            legacyMinY,
            legacyMaxY,
            gate,
            explicitForeignOreTarget
        );
    }

    static void validateCatalog(List<LayerEntry> entries) {
        Objects.requireNonNull(entries, "entries");
        Set<String> ids = new HashSet<>();
        Set<String> siteIds = new HashSet<>();
        int previousLine = 0;
        for (LayerEntry entry : entries) {
            if (!ids.add(entry.id())) {
                throw new IllegalArgumentException("Duplicate Schist layer id: " + entry.id());
            }
            if (entry.legacyLine() <= previousLine) {
                throw new IllegalArgumentException(
                    "Schist layer lines must be strictly increasing: " + entry.id()
                );
            }
            previousLine = entry.legacyLine();
            for (InlineSite site : entry.inlineSites()) {
                if (!siteIds.add(site.id())) {
                    throw new IllegalArgumentException("Duplicate Schist site id: " + site.id());
                }
                if (site.legacyLine() <= entry.legacyLine()) {
                    throw new IllegalArgumentException(
                        "Inline site must follow its layer declaration: " + site.id()
                    );
                }
            }
        }
    }

    private static void requireId(String id, String kind) {
        Objects.requireNonNull(id, "id");
        if (!ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid " + kind + " id: " + id);
        }
    }

    private static void requireLine(int line, String kind) {
        if (line <= 0) {
            throw new IllegalArgumentException(kind + " legacy line must be positive");
        }
    }
}
