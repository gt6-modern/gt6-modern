// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.BedrockOreMaterials;
import org.gt6modern.core.material.ChemistryMaterials;
import org.gt6modern.core.material.CoalFamilyMaterials;
import org.gt6modern.core.material.LargeVeinMaterials;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.NetherBedrockOreMaterials;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G-W-I2 (D100) Nether bedrock-ore catalog: the 39 registrations that
 * legacy generated in the Nether dimension.
 *
 * <p>Legacy {@code GEN_FLOOR} (CS.java L966) expands to include
 * {@code GEN_NETHER}, so the 33 unconditional Overworld floor registrations
 * (Loader_Worldgen.java L725-L757) also ran in the Nether; the six pure-Nether
 * entries (L758-L763) were registered after them. This catalog mirrors that
 * expansion semantics as a per-dimension catalog split (the same split D091
 * applied to the Overworld slice) instead of re-using one shared list: the
 * two dimensions roll their catalogs from independent chunk-seed streams and
 * the Nether registration order keeps the legacy L725-L763 sequence
 * verbatim.</p>
 *
 * <p>The 33 duplicated entries carry the legacy probability/flower data
 * verbatim (same constructor values as {@link OverworldBedrockOres}); the six
 * pure entries use the flowerless constructor (indicatorRocks=T, no flower,
 * Loader_Worldgen.java L758-L763). ancientdebris (L764) stays parity-by-
 * absence (D098) and naquadah (L765) is Mars-only.</p>
 */
public final class NetherBedrockOres {
    public static final NamespacedId CATALOG_ID = NamespacedId.parse(
        "gt6modern:nether_bedrock_ores"
    );
    private static final WorldgenPlacementScope NETHER =
        WorldgenPlacementScope.dimensions(Set.of(
            NamespacedId.parse("minecraft:the_nether")
        ));

    private static final BedrockOreCatalog CATALOG = new BedrockOreCatalog(List.of(
        // --- GEN_FLOOR membership duplicated into the Nether (L725-L757) ---
        // L725 ore.bedrock.diamond (128000, FlowersB 6, MT.Diamond)
        bedrockOre("diamond", 128000, MaterialId.gt6Modern("diamond"), "B", 6),
        // L726 ore.bedrock.tungstate (96000, FlowersB 7, Tungstate)
        bedrockOre("tungstate", 96000, LargeVeinMaterials.TUNGSTATE.id(), "B", 7),
        // L727 ore.bedrock.ferberite (96000, FlowersB 7, Ferberite)
        bedrockOre("ferberite", 96000, BedrockOreMaterials.FERBERITE.id(), "B", 7),
        // L728 ore.bedrock.wolframite (96000, FlowersB 7, Wolframite)
        bedrockOre("wolframite", 96000, BedrockOreMaterials.WOLFRAMITE.id(), "B", 7),
        // L729 ore.bedrock.stolzite (96000, FlowersB 7, Stolzite)
        bedrockOre("stolzite", 96000, BedrockOreMaterials.STOLZITE.id(), "B", 7),
        // L730 ore.bedrock.scheelite (96000, FlowersB 7, Scheelite)
        bedrockOre("scheelite", 96000, LargeVeinMaterials.SCHEELITE.id(), "B", 7),
        // L731 ore.bedrock.huebnerite (96000, FlowersB 7, Huebnerite)
        bedrockOre("huebnerite", 96000, BedrockOreMaterials.HUEBNERITE.id(), "B", 7),
        // L732 ore.bedrock.russellite (96000, FlowersB 7, Russellite)
        bedrockOre("russellite", 96000, LargeVeinMaterials.RUSSELLITE.id(), "B", 7),
        // L733 ore.bedrock.pinalite (96000, FlowersB 7, Pinalite)
        bedrockOre("pinalite", 96000, LargeVeinMaterials.PINALITE.id(), "B", 7),
        // L734 ore.bedrock.uraninite (60000, FlowersA 5, Uraninite)
        bedrockOre("uraninite", 60000, LargeVeinMaterials.URANINITE.id(), "A", 5),
        // L735 ore.bedrock.pitchblende (60000, FlowersB 5, Pitchblende)
        bedrockOre("pitchblende", 60000, LargeVeinMaterials.PITCHBLENDE.id(), "B", 5),
        // L736 ore.bedrock.gold.a (32000, FlowersA 0, Au)
        bedrockOre("gold_a", 32000, StarterMaterials.GOLD_ID, "A", 0),
        // L737 ore.bedrock.gold.b (32000, FlowersB 2, Au)
        bedrockOre("gold_b", 32000, StarterMaterials.GOLD_ID, "B", 2),
        // L738 ore.bedrock.cooperite (16000, FlowersA 6, Cooperite)
        bedrockOre("cooperite", 16000, LargeVeinMaterials.COOPERITE.id(), "A", 6),
        // L739 ore.bedrock.copper (16000, FlowersB 3, Cu)
        bedrockOre("copper", 16000, StarterMaterials.COPPER_ID, "B", 3),
        // L740 ore.bedrock.monazite (16000, FlowersA 9, Monazite)
        bedrockOre("monazite", 16000, LargeVeinMaterials.MONAZITE.id(), "A", 9),
        // L741 ore.bedrock.powellite (14000, FlowersA 7, Powellite)
        bedrockOre("powellite", 14000, LargeVeinMaterials.POWELLITE.id(), "A", 7),
        // L742 ore.bedrock.bastnasite (8000, FlowersA 9, Bastnasite)
        bedrockOre("bastnasite", 8000, LargeVeinMaterials.BASTNASITE.id(), "A", 9),
        // L743 ore.bedrock.stibnite (8000, FlowersB 0, Arsenopyrite)
        bedrockOre("arsenopyrite", 8000, BedrockOreMaterials.ARSENOPYRITE.id(), "B", 0),
        // L744 ore.bedrock.redstone (7000, FlowersB 4, Redstone)
        bedrockOre("redstone", 7000, LargeVeinMaterials.REDSTONE.id(), "B", 4),
        // L745 ore.bedrock.vanadium (6000, FlowersA 7, V2O5)
        bedrockOre(
            "vanadium", 6000, BedrockOreMaterials.VANADIUM_PENTOXIDE.id(), "A", 7
        ),
        // L746 ore.bedrock.galena (6000, FlowersA 1, Galena)
        bedrockOre("galena", 6000, LargeVeinMaterials.GALENA.id(), "A", 1),
        // L747 ore.bedrock.coal (5000, FlowersA 7, Coal)
        bedrockOre("coal", 5000, CoalFamilyMaterials.COAL_ID, "A", 7),
        // L748 ore.bedrock.graphite (5000, FlowersA 7, Graphite)
        bedrockOre("graphite", 5000, LargeVeinMaterials.GRAPHITE.id(), "A", 7),
        // L749 ore.bedrock.stibnite (4000, FlowersB 1, Stibnite)
        bedrockOre("stibnite", 4000, LargeVeinMaterials.STIBNITE.id(), "B", 1),
        // L750 ore.bedrock.hematite (4000, FlowersA 7, Fe2O3)
        bedrockOre("hematite", 4000, BedrockOreMaterials.HEMATITE.id(), "A", 7),
        // L751 ore.bedrock.sphalerite (3000, FlowersA 3, Sphalerite)
        bedrockOre("sphalerite", 3000, BedrockOreMaterials.SPHALERITE.id(), "A", 3),
        // L752 ore.bedrock.smithsonite (3000, FlowersA 3, Smithsonite)
        bedrockOre("smithsonite", 3000, BedrockOreMaterials.SMITHSONITE.id(), "A", 3),
        // L753 ore.bedrock.pentlandite (3000, FlowersA 4, Pentlandite)
        bedrockOre("pentlandite", 3000, LargeVeinMaterials.PENTLANDITE.id(), "A", 4),
        // L754 ore.bedrock.saltpeter (3000, FlowersA 7, Niter)
        bedrockOre("saltpeter", 3000, BedrockOreMaterials.NITER.id(), "A", 7),
        // L755 ore.bedrock.bauxite (2000, FlowersA 7, Bauxite)
        bedrockOre("bauxite", 2000, ChemistryMaterials.BAUXITE_ID, "A", 7),
        // L756 ore.bedrock.cassiterite (2000, FlowersA 7, Cassiterite)
        bedrockOre("cassiterite", 2000, BedrockOreMaterials.CASSITERITE.id(), "A", 7),
        // L757 ore.bedrock.chalcopyrite (2000, FlowersA 2, Chalcopyrite)
        bedrockOre("chalcopyrite", 2000, BedrockOreMaterials.CHALCOPYRITE.id(), "A", 2),
        // --- six pure-Nether registrations (L758-L763, no flowers) ---
        // L758 ore.bedrock.voidquartz (4000, indicator rocks only)
        pureNether("voidquartz", 4000, NetherBedrockOreMaterials.VOID_QUARTZ.id()),
        // L759 ore.bedrock.glowstone (4000)
        pureNether("glowstone", 4000, NetherBedrockOreMaterials.GLOWSTONE.id()),
        // L760 ore.bedrock.gloomstone (4000)
        pureNether("gloomstone", 4000, NetherBedrockOreMaterials.GLOOMSTONE.id()),
        // L761 ore.bedrock.efrine (2000)
        pureNether("efrine", 2000, org.gt6modern.core.material.SmallOreMaterials.EFRINE.id()),
        // L762 ore.bedrock.netherquartz (2000)
        pureNether("netherquartz", 2000, NetherBedrockOreMaterials.NETHER_QUARTZ.id()),
        // L763 ore.bedrock.firestone (8000)
        pureNether("firestone", 8000, NetherBedrockOreMaterials.FIRESTONE.id())
    ));

    private NetherBedrockOres() {
    }

    public static BedrockOreCatalog catalog() {
        return CATALOG;
    }

    private static BedrockOreDefinition bedrockOre(
        String path,
        int probability,
        MaterialId primary,
        String flowerPalette,
        int flowerMeta
    ) {
        BedrockOreDefinition.IndicatorFlower.Palette palette =
            switch (flowerPalette) {
                case "A" -> BedrockOreDefinition.IndicatorFlower.Palette.FLOWERS_A;
                case "B" -> BedrockOreDefinition.IndicatorFlower.Palette.FLOWERS_B;
                default -> throw new IllegalArgumentException(flowerPalette);
            };
        return new BedrockOreDefinition(
            NamespacedId.parse("gt6modern:nether_bedrock/" + path),
            true,
            probability,
            primary,
            true,
            new BedrockOreDefinition.IndicatorFlower(palette, flowerMeta),
            NETHER
        );
    }

    private static BedrockOreDefinition pureNether(
        String path,
        int probability,
        MaterialId primary
    ) {
        return new BedrockOreDefinition(
            NamespacedId.parse("gt6modern:nether_bedrock/" + path),
            true,
            probability,
            primary,
            true,
            BedrockOreDefinition.IndicatorFlower.none(),
            NETHER
        );
    }
}
