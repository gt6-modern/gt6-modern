// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.ChemistryMaterials;
import org.gt6modern.core.material.CoalFamilyMaterials;
import org.gt6modern.core.material.LargeVeinMaterials;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.material.BedrockOreMaterials;

/**
 * T127G task 5 (D090) bedrock-ore catalog: the 33 unconditional GEN_FLOOR
 * registrations of Loader_Worldgen.java L725-L757, migrated for the
 * Overworld dimension slice only.
 *
 * <p>Probabilities and indicator-flower pairs are the legacy constructor
 * values verbatim ({@code new WorldgenOresBedrock(name, T, T, probability,
 * primary, BlocksGT.FlowersA/B, flowerMeta, GEN_FLOOR)}). Registration order
 * is the legacy line order and is behavior-relevant: the catalog rolls each
 * chunk in this order. The legacy list membership {@code GEN_FLOOR} spans 29
 * dimension lists including {@code GEN_NETHER} and mod dimensions (CS.java
 * L966); this batch scopes placement to the Overworld, and the Nether/mod
 * membership plus the HEX-conditional {@code ore.bedrock.hexorium} (L772) and
 * the 13 pure other-dimension entries (L758-L770) stay deferred.</p>
 */
public final class OverworldBedrockOres {
    public static final NamespacedId CATALOG_ID = NamespacedId.parse(
        "gt6modern:overworld_bedrock_ores"
    );
    private static final WorldgenPlacementScope OVERWORLD =
        WorldgenPlacementScope.dimensions(Set.of(NamespacedId.parse("minecraft:overworld")));

    private static final BedrockOreCatalog CATALOG = new BedrockOreCatalog(List.of(
        // L725 ore.bedrock.diamond (128000, FlowersB 6, MT.Diamond)
        bedrockOre("diamond", 128000, MaterialId.gt6Modern("diamond"), "B", 6),
        // L726 ore.bedrock.tungstate (96000, FlowersB 7, MT.OREMATS.Tungstate)
        bedrockOre("tungstate", 96000, LargeVeinMaterials.TUNGSTATE.id(), "B", 7),
        // L727 ore.bedrock.ferberite (96000, FlowersB 7, MT.OREMATS.Ferberite)
        bedrockOre("ferberite", 96000, BedrockOreMaterials.FERBERITE.id(), "B", 7),
        // L728 ore.bedrock.wolframite (96000, FlowersB 7, MT.OREMATS.Wolframite)
        bedrockOre("wolframite", 96000, BedrockOreMaterials.WOLFRAMITE.id(), "B", 7),
        // L729 ore.bedrock.stolzite (96000, FlowersB 7, MT.OREMATS.Stolzite)
        bedrockOre("stolzite", 96000, BedrockOreMaterials.STOLZITE.id(), "B", 7),
        // L730 ore.bedrock.scheelite (96000, FlowersB 7, MT.OREMATS.Scheelite)
        bedrockOre("scheelite", 96000, LargeVeinMaterials.SCHEELITE.id(), "B", 7),
        // L731 ore.bedrock.huebnerite (96000, FlowersB 7, MT.OREMATS.Huebnerite)
        bedrockOre("huebnerite", 96000, BedrockOreMaterials.HUEBNERITE.id(), "B", 7),
        // L732 ore.bedrock.russelite (96000, FlowersB 7, MT.OREMATS.Russellite)
        bedrockOre("russellite", 96000, LargeVeinMaterials.RUSSELLITE.id(), "B", 7),
        // L733 ore.bedrock.pinalite (96000, FlowersB 7, MT.OREMATS.Pinalite)
        bedrockOre("pinalite", 96000, LargeVeinMaterials.PINALITE.id(), "B", 7),
        // L734 ore.bedrock.uraninite (60000, FlowersA 5, MT.OREMATS.Uraninite)
        bedrockOre("uraninite", 60000, LargeVeinMaterials.URANINITE.id(), "A", 5),
        // L735 ore.bedrock.pitchblende (60000, FlowersB 5, MT.OREMATS.Pitchblende)
        bedrockOre("pitchblende", 60000, LargeVeinMaterials.PITCHBLENDE.id(), "B", 5),
        // L736 ore.bedrock.gold.a (32000, FlowersA 0, MT.Au)
        bedrockOre("gold_a", 32000, StarterMaterials.GOLD_ID, "A", 0),
        // L737 ore.bedrock.gold.b (32000, FlowersB 2, MT.Au)
        bedrockOre("gold_b", 32000, StarterMaterials.GOLD_ID, "B", 2),
        // L738 ore.bedrock.cooperite (16000, FlowersA 6, MT.OREMATS.Cooperite)
        bedrockOre("cooperite", 16000, LargeVeinMaterials.COOPERITE.id(), "A", 6),
        // L739 ore.bedrock.copper (16000, FlowersB 3, MT.Cu)
        bedrockOre("copper", 16000, StarterMaterials.COPPER_ID, "B", 3),
        // L740 ore.bedrock.monazite (16000, FlowersA 9, MT.Monazite)
        bedrockOre("monazite", 16000, LargeVeinMaterials.MONAZITE.id(), "A", 9),
        // L741 ore.bedrock.powellite (14000, FlowersA 7, MT.OREMATS.Powellite)
        bedrockOre("powellite", 14000, LargeVeinMaterials.POWELLITE.id(), "A", 7),
        // L742 ore.bedrock.bastnasite (8000, FlowersA 9, MT.OREMATS.Bastnasite)
        bedrockOre("bastnasite", 8000, LargeVeinMaterials.BASTNASITE.id(), "A", 9),
        // L743 ore.bedrock.stibnite (8000, FlowersB 0, MT.OREMATS.Arsenopyrite).
        // The legacy symbol is a duplicate of the L749 entry's name; this entry
        // keeps the legacy primary (Arsenopyrite) under a distinct modern id.
        bedrockOre("arsenopyrite", 8000, BedrockOreMaterials.ARSENOPYRITE.id(), "B", 0),
        // L744 ore.bedrock.redstone (7000, FlowersB 4, MT.Redstone)
        bedrockOre("redstone", 7000, LargeVeinMaterials.REDSTONE.id(), "B", 4),
        // L745 ore.bedrock.vanadium (6000, FlowersA 7, MT.V2O5)
        bedrockOre(
            "vanadium", 6000, BedrockOreMaterials.VANADIUM_PENTOXIDE.id(), "A", 7
        ),
        // L746 ore.bedrock.galena (6000, FlowersA 1, MT.OREMATS.Galena)
        bedrockOre("galena", 6000, LargeVeinMaterials.GALENA.id(), "A", 1),
        // L747 ore.bedrock.coal (5000, FlowersA 7, MT.Coal)
        bedrockOre("coal", 5000, CoalFamilyMaterials.COAL_ID, "A", 7),
        // L748 ore.bedrock.graphite (5000, FlowersA 7, MT.Graphite)
        bedrockOre("graphite", 5000, LargeVeinMaterials.GRAPHITE.id(), "A", 7),
        // L749 ore.bedrock.stibnite (4000, FlowersB 1, MT.OREMATS.Stibnite)
        bedrockOre("stibnite", 4000, LargeVeinMaterials.STIBNITE.id(), "B", 1),
        // L750 ore.bedrock.hematite (4000, FlowersA 7, MT.Fe2O3)
        bedrockOre("hematite", 4000, BedrockOreMaterials.HEMATITE.id(), "A", 7),
        // L751 ore.bedrock.sphalerite (3000, FlowersA 3, MT.OREMATS.Sphalerite)
        bedrockOre("sphalerite", 3000, BedrockOreMaterials.SPHALERITE.id(), "A", 3),
        // L752 ore.bedrock.smithsonite (3000, FlowersA 3, MT.OREMATS.Smithsonite)
        bedrockOre("smithsonite", 3000, BedrockOreMaterials.SMITHSONITE.id(), "A", 3),
        // L753 ore.bedrock.pentlandite (3000, FlowersA 4, MT.OREMATS.Pentlandite)
        bedrockOre("pentlandite", 3000, LargeVeinMaterials.PENTLANDITE.id(), "A", 4),
        // L754 ore.bedrock.saltpeter (3000, FlowersA 7, MT.Niter)
        bedrockOre("saltpeter", 3000, BedrockOreMaterials.NITER.id(), "A", 7),
        // L755 ore.bedrock.bauxite (2000, FlowersA 7, MT.OREMATS.Bauxite)
        bedrockOre("bauxite", 2000, ChemistryMaterials.BAUXITE_ID, "A", 7),
        // L756 ore.bedrock.cassiterite (2000, FlowersA 7, MT.OREMATS.Cassiterite)
        bedrockOre("cassiterite", 2000, BedrockOreMaterials.CASSITERITE.id(), "A", 7),
        // L757 ore.bedrock.chalcopyrite (2000, FlowersA 2, MT.OREMATS.Chalcopyrite)
        bedrockOre("chalcopyrite", 2000, BedrockOreMaterials.CHALCOPYRITE.id(), "A", 2)
    ));

    private OverworldBedrockOres() {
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
            NamespacedId.parse("gt6modern:bedrock/" + path),
            true,
            probability,
            primary,
            true,
            new BedrockOreDefinition.IndicatorFlower(palette, flowerMeta),
            OVERWORLD
        );
    }
}
