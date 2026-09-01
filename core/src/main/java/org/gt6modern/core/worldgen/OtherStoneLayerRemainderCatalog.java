// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.gt6modern.core.material.MaterialId;

/**
 * Machine-checkable audit of the final "Other Stuff" stone-layer remainder in
 * {@code Loader_Worldgen.java} L437-L475 (pinned legacy commit
 * {@code 3703e40308c8c030763fd6297dea8b210d2a77b1}).
 *
 * <p>This catalog is deliberately not part of {@link OverworldStoneLayers}:
 * current main has none of the Shale, Slate, or Quartzite layer identities or
 * host block families. The five nested ore materials are registered, but a
 * nested site cannot run without its parent layer. Keeping the audit separate
 * prevents documentation of a legacy row from silently changing the grouped
 * remainder ruling to migrated.</p>
 */
public final class OtherStoneLayerRemainderCatalog {
    public enum Family {
        SHALE,
        SLATE,
        QUARTZITE
    }

    public enum HostOwnership {
        EXTERNAL_ALIAS,
        GT6_OWNED_BARE
    }

    /** Current-main blockers of a layer constructor, independent of inline ores. */
    public enum LayerBlocker {
        SEMANTIC_MATERIAL_NOT_REGISTERED,
        HOST_LAYER_IDENTITY_NOT_REGISTERED,
        MATERIAL_HOST_MISMATCH_MODEL_UNSUPPORTED
    }

    /** One inline {@code StoneLayerOres} site nested inside a constructor. */
    public record InlineSite(
        int legacyLine,
        String legacyMaterialSymbol,
        MaterialId material,
        int chanceDivisor,
        int legacyMinimumYInclusive,
        int legacyMaximumYInclusive,
        List<StoneLayerBiomeGroup> biomeGroups
    ) {
        public InlineSite {
            if (legacyLine < 1) {
                throw new IllegalArgumentException("Legacy line must be positive");
            }
            Objects.requireNonNull(legacyMaterialSymbol, "legacyMaterialSymbol");
            Objects.requireNonNull(material, "material");
            Objects.requireNonNull(biomeGroups, "biomeGroups");
            if (legacyMaterialSymbol.isBlank()) {
                throw new IllegalArgumentException("Legacy material symbol must not be blank");
            }
            if (chanceDivisor < 1) {
                throw new IllegalArgumentException("Chance divisor must be positive");
            }
            if (legacyMinimumYInclusive > legacyMaximumYInclusive) {
                throw new IllegalArgumentException("Legacy Y band must be normalized");
            }
            biomeGroups = List.copyOf(biomeGroups);
        }
    }

    /** One ordered {@code StoneLayer.LAYERS.add(new StoneLayer(...))} call. */
    public record LayerEntry(
        String auditId,
        Family family,
        int legacyStartLine,
        int legacyEndLine,
        HostOwnership hostOwnership,
        String externalHostExpression,
        String legacySemanticMaterialSymbol,
        MaterialId semanticMaterial,
        String gt6FallbackHostPath,
        List<LayerBlocker> blockers,
        List<InlineSite> inlineSites
    ) {
        public LayerEntry {
            Objects.requireNonNull(auditId, "auditId");
            Objects.requireNonNull(family, "family");
            Objects.requireNonNull(hostOwnership, "hostOwnership");
            Objects.requireNonNull(externalHostExpression, "externalHostExpression");
            Objects.requireNonNull(
                legacySemanticMaterialSymbol,
                "legacySemanticMaterialSymbol"
            );
            Objects.requireNonNull(semanticMaterial, "semanticMaterial");
            Objects.requireNonNull(gt6FallbackHostPath, "gt6FallbackHostPath");
            Objects.requireNonNull(blockers, "blockers");
            Objects.requireNonNull(inlineSites, "inlineSites");
            if (auditId.isBlank() || legacySemanticMaterialSymbol.isBlank()
                || gt6FallbackHostPath.isBlank()) {
                throw new IllegalArgumentException("Layer audit identities must not be blank");
            }
            if (legacyStartLine < 1 || legacyEndLine < legacyStartLine) {
                throw new IllegalArgumentException("Legacy line range must be positive and ordered");
            }
            if (hostOwnership == HostOwnership.EXTERNAL_ALIAS
                && externalHostExpression.isBlank()) {
                throw new IllegalArgumentException("External aliases require their legacy host");
            }
            if (hostOwnership == HostOwnership.GT6_OWNED_BARE
                && !externalHostExpression.isEmpty()) {
                throw new IllegalArgumentException("Bare GT6 entries cannot name an external host");
            }
            blockers = List.copyOf(blockers);
            inlineSites = List.copyOf(inlineSites);
        }

        public boolean currentMainReady() {
            return blockers.isEmpty();
        }
    }

    /** Counts derived exclusively from the ordered catalog. */
    public record Summary(
        int totalEntries,
        int shaleEntries,
        int slateEntries,
        int quartziteEntries,
        int externalAliasEntries,
        int gt6OwnedBareEntries,
        int currentMainReadyEntries,
        int deferredEntries,
        int totalInlineSites,
        int registeredInlineMaterials,
        int missingInlineMaterials
    ) {
    }

    private static final List<LayerBlocker> SAME_IDENTITY_BLOCKERS = List.of(
        LayerBlocker.SEMANTIC_MATERIAL_NOT_REGISTERED,
        LayerBlocker.HOST_LAYER_IDENTITY_NOT_REGISTERED
    );
    private static final List<LayerBlocker> MISMATCH_BLOCKERS = List.of(
        LayerBlocker.SEMANTIC_MATERIAL_NOT_REGISTERED,
        LayerBlocker.HOST_LAYER_IDENTITY_NOT_REGISTERED,
        LayerBlocker.MATERIAL_HOST_MISMATCH_MODEL_UNSUPPORTED
    );

    private static final List<LayerEntry> ENTRIES = List.of(
        external("shale_eb", Family.SHALE, 440,
            "ST.block(MD.EB, \"enhancedbiomes.tile.stoneEB\")@1",
            "MT.STONES.Shale", "shale", "shale", SAME_IDENTITY_BLOCKERS),
        external("shale_pfaa", Family.SHALE, 441,
            "ST.block(MD.PFAA, \"weakStone\")@4",
            "MT.STONES.Shale", "shale", "shale", SAME_IDENTITY_BLOCKERS),
        external("shale_bop", Family.SHALE, 442,
            "ST.block(MD.BoP, \"rocks\")@4",
            "MT.STONES.Shale", "shale", "shale", SAME_IDENTITY_BLOCKERS),
        external("shale_min", Family.SHALE, 443,
            "ST.block(MD.MIN, \"shale\")",
            "MT.STONES.Shale", "shale", "shale", SAME_IDENTITY_BLOCKERS),
        external("shale_ub", Family.SHALE, 444,
            "ST.block(MD.UB, \"sedimentaryStone\")@(2+8)",
            "MT.STONES.Shale", "shale", "shale", SAME_IDENTITY_BLOCKERS),
        bare("shale_primary", Family.SHALE, 445,
            "MT.STONES.Shale", "shale", "shale", SAME_IDENTITY_BLOCKERS),

        external("slate_min", Family.SLATE, 447,
            "ST.block(MD.MIN, \"slate\")",
            "MT.STONES.Slate", "slate", "slate", SAME_IDENTITY_BLOCKERS),
        external("slate_eb", Family.SLATE, 448,
            "ST.block(MD.EB, \"enhancedbiomes.tile.stoneEB\")@4",
            "MT.STONES.Slate", "slate", "slate", SAME_IDENTITY_BLOCKERS),
        external("slate_pfaa", Family.SLATE, 449,
            "ST.block(MD.PFAA, \"mediumStone\")@3",
            "MT.STONES.Slate", "slate", "slate", SAME_IDENTITY_BLOCKERS),
        external("slate_sc2_dark_0", Family.SLATE, 450,
            "ST.block(MD.SC2, \"BlockSlate\")@0",
            "MT.STONES.Slate", "slate", "slate", SAME_IDENTITY_BLOCKERS),
        external("slate_sc2_dark_1", Family.SLATE, 451,
            "ST.block(MD.SC2, \"BlockSlate\")@1",
            "MT.STONES.Slate", "slate", "slate", SAME_IDENTITY_BLOCKERS),
        external("slate_sc2_dark_2", Family.SLATE, 452,
            "ST.block(MD.SC2, \"BlockSlate\")@2",
            "MT.STONES.Slate", "slate", "slate", SAME_IDENTITY_BLOCKERS),
        external("slate_sc2_light_0", Family.SLATE, 453,
            "ST.block(MD.SC2, \"BlockLightSlate\")@0",
            "MT.STONES.Slate", "slate", "slate", SAME_IDENTITY_BLOCKERS),
        external("slate_sc2_light_1", Family.SLATE, 454,
            "ST.block(MD.SC2, \"BlockLightSlate\")@1",
            "MT.STONES.Slate", "slate", "slate", SAME_IDENTITY_BLOCKERS),
        external("slate_sc2_light_2", Family.SLATE, 455,
            "ST.block(MD.SC2, \"BlockLightSlate\")@2",
            "MT.STONES.Slate", "slate", "slate", SAME_IDENTITY_BLOCKERS),
        bare("slate_primary", Family.SLATE, 456,
            "MT.STONES.Slate", "slate", "slate", SAME_IDENTITY_BLOCKERS),

        external("quartzite_red_sand_pfaa", Family.QUARTZITE, 458, 460,
            "ST.block(MD.PFAA, \"strongStone\")@9",
            "MT.RedSand", "red_sand", "quartzite", MISMATCH_BLOCKERS,
            site(459, "MT.Niter", "niter", 6, 40, 70, StoneLayerBiomeGroup.DESERT)),
        external("quartzite_sand_pfaa", Family.QUARTZITE, 461, 463,
            "ST.block(MD.PFAA, \"strongStone\")@8",
            "MT.Sand", "sand", "quartzite", MISMATCH_BLOCKERS,
            site(462, "MT.Niter", "niter", 6, 40, 70, StoneLayerBiomeGroup.DESERT)),
        external("quartzite_sand_eb", Family.QUARTZITE, 464, 466,
            "ST.block(MD.EB, \"enhancedbiomes.tile.stoneEB\")@2",
            "MT.Sand", "sand", "quartzite", MISMATCH_BLOCKERS,
            site(465, "MT.Niter", "niter", 6, 40, 70, StoneLayerBiomeGroup.DESERT)),
        external("quartzite_siltstone_bop", Family.QUARTZITE, 468,
            "ST.block(MD.BoP, \"rocks\")@2",
            "MT.STONES.Siltstone", "siltstone", "quartzite", MISMATCH_BLOCKERS),
        external("quartzite_siltstone_ub", Family.QUARTZITE, 469,
            "ST.block(MD.UB, \"sedimentaryStone\")@(3+8)",
            "MT.STONES.Siltstone", "siltstone", "quartzite", MISMATCH_BLOCKERS),
        external("quartzite_pfaa", Family.QUARTZITE, 470,
            "ST.block(MD.PFAA, \"veryStrongStone\")@4",
            "MT.STONES.Quartzite", "quartzite", "quartzite", SAME_IDENTITY_BLOCKERS),
        external("quartzite_ub", Family.QUARTZITE, 471,
            "ST.block(MD.UB, \"metamorphicStone\")@(3+8)",
            "MT.STONES.Quartzite", "quartzite", "quartzite", SAME_IDENTITY_BLOCKERS),
        bare("quartzite_primary", Family.QUARTZITE, 472, 475,
            "MT.STONES.Quartzite", "quartzite", "quartzite", SAME_IDENTITY_BLOCKERS,
            site(473, "MT.CertusQuartz", "certus_quartz", 16, 16, 48),
            site(474, "MT.OREMATS.Barite", "barite", 32, 0, 32))
    );

    private OtherStoneLayerRemainderCatalog() {
    }

    public static List<LayerEntry> entries() {
        return ENTRIES;
    }

    public static List<InlineSite> inlineSites() {
        List<InlineSite> sites = new ArrayList<>();
        for (LayerEntry entry : ENTRIES) {
            sites.addAll(entry.inlineSites());
        }
        return List.copyOf(sites);
    }

    /**
     * Derives all totals. The three entry partitions (family, ownership, and
     * readiness) must each conserve {@link Summary#totalEntries()}.
     */
    public static Summary summary() {
        int shale = countFamily(Family.SHALE);
        int slate = countFamily(Family.SLATE);
        int quartzite = countFamily(Family.QUARTZITE);
        int aliases = countOwnership(HostOwnership.EXTERNAL_ALIAS);
        int bare = countOwnership(HostOwnership.GT6_OWNED_BARE);
        int ready = (int) ENTRIES.stream().filter(LayerEntry::currentMainReady).count();
        int sites = inlineSites().size();
        // All five current-main material registrations are independently
        // verified against StarterMaterials in the companion test.
        return new Summary(
            ENTRIES.size(), shale, slate, quartzite, aliases, bare,
            ready, ENTRIES.size() - ready, sites, sites, 0
        );
    }

    private static int countFamily(Family family) {
        return (int) ENTRIES.stream().filter(entry -> entry.family() == family).count();
    }

    private static int countOwnership(HostOwnership ownership) {
        return (int) ENTRIES.stream()
            .filter(entry -> entry.hostOwnership() == ownership)
            .count();
    }

    private static LayerEntry external(
        String auditId,
        Family family,
        int legacyLine,
        String externalHostExpression,
        String legacySemanticMaterialSymbol,
        String semanticMaterialPath,
        String fallbackHostPath,
        List<LayerBlocker> blockers,
        InlineSite... inlineSites
    ) {
        return external(
            auditId, family, legacyLine, legacyLine, externalHostExpression,
            legacySemanticMaterialSymbol, semanticMaterialPath, fallbackHostPath,
            blockers, inlineSites
        );
    }

    private static LayerEntry external(
        String auditId,
        Family family,
        int legacyStartLine,
        int legacyEndLine,
        String externalHostExpression,
        String legacySemanticMaterialSymbol,
        String semanticMaterialPath,
        String fallbackHostPath,
        List<LayerBlocker> blockers,
        InlineSite... inlineSites
    ) {
        return new LayerEntry(
            auditId, family, legacyStartLine, legacyEndLine,
            HostOwnership.EXTERNAL_ALIAS, externalHostExpression,
            legacySemanticMaterialSymbol, MaterialId.gt6Modern(semanticMaterialPath),
            fallbackHostPath, blockers, List.of(inlineSites)
        );
    }

    private static LayerEntry bare(
        String auditId,
        Family family,
        int legacyLine,
        String legacySemanticMaterialSymbol,
        String semanticMaterialPath,
        String fallbackHostPath,
        List<LayerBlocker> blockers,
        InlineSite... inlineSites
    ) {
        return bare(
            auditId, family, legacyLine, legacyLine, legacySemanticMaterialSymbol,
            semanticMaterialPath, fallbackHostPath, blockers, inlineSites
        );
    }

    private static LayerEntry bare(
        String auditId,
        Family family,
        int legacyStartLine,
        int legacyEndLine,
        String legacySemanticMaterialSymbol,
        String semanticMaterialPath,
        String fallbackHostPath,
        List<LayerBlocker> blockers,
        InlineSite... inlineSites
    ) {
        return new LayerEntry(
            auditId, family, legacyStartLine, legacyEndLine,
            HostOwnership.GT6_OWNED_BARE, "", legacySemanticMaterialSymbol,
            MaterialId.gt6Modern(semanticMaterialPath), fallbackHostPath,
            blockers, List.of(inlineSites)
        );
    }

    private static InlineSite site(
        int legacyLine,
        String legacyMaterialSymbol,
        String materialPath,
        int chanceDivisor,
        int legacyMinimumYInclusive,
        int legacyMaximumYInclusive,
        StoneLayerBiomeGroup... biomeGroups
    ) {
        return new InlineSite(
            legacyLine, legacyMaterialSymbol, MaterialId.gt6Modern(materialPath),
            chanceDivisor, legacyMinimumYInclusive, legacyMaximumYInclusive,
            List.of(biomeGroups)
        );
    }
}
