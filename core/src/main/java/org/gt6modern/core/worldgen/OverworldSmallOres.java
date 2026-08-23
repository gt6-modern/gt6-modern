// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.ChemistryMaterials;
import org.gt6modern.core.material.CoalFamilyMaterials;
import org.gt6modern.core.material.LargeVeinMaterials;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.SmallOreMaterials;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.material.BedrockOreMaterials;

/**
 * T127G task 6 (D092) small-ore catalog: the 37 Overworld unconditional
 * small-ore registrations of Loader_Worldgen.java L800-L835 plus L848,
 * migrated for the Overworld dimension slice only.
 *
 * <p>Amounts are the legacy constructor values verbatim
 * ({@code new WorldgenOresSmall(name, T, minY, maxY, amount, primary, lists...)}).
 * Registration order is the legacy line order and is behavior-relevant: the
 * catalog consumes one shared roll stream per chunk in this order. Heights
 * follow the D092 remap {@code y' = y - 64} (the 1.7.10 0..255 band maps to
 * the 1.21.1 signed band, preserving relative depth) with the bottom clamped
 * at -60 (above the modern bedrock floor, matching the deepest D088 band
 * precedent). The 23 condition-gated entries (AA/AE/ARS/HEX/TC/IHL/Ancient
 * Debris), the pure other-dimension entries and the GEN_GEMS loop template
 * (L878) are not part of this batch.</p>
 */
public final class OverworldSmallOres {
    public static final NamespacedId CATALOG_ID = NamespacedId.parse(
        "gt6modern:overworld_small_ores"
    );
    private static final WorldgenPlacementScope OVERWORLD =
        WorldgenPlacementScope.dimensions(Set.of(NamespacedId.parse("minecraft:overworld")));

    private static final SmallOreCatalog CATALOG = new SmallOreCatalog(List.of(
        // L800 ore.small.copper (60, 120, 16, MT.Cu)
        smallOre("copper", -4, 56, 16, StarterMaterials.COPPER_ID),
        // L801 ore.small.chalcopyrite (60, 120, 16, MT.OREMATS.Chalcopyrite)
        smallOre("chalcopyrite", -4, 56, 16, BedrockOreMaterials.CHALCOPYRITE.id()),
        // L802 ore.small.malachite (40, 70, 8, MT.OREMATS.Malachite)
        smallOre("malachite", -24, 6, 8, SmallOreMaterials.MALACHITE.id()),
        // L803 ore.small.tin (60, 120, 16, MT.Sn)
        smallOre("tin", -4, 56, 16, StarterMaterials.TIN_ID),
        // L804 ore.small.cassiterite (60, 120, 16, MT.OREMATS.Cassiterite)
        smallOre("cassiterite", -4, 56, 16, BedrockOreMaterials.CASSITERITE.id()),
        // L805 ore.small.zinc (40, 70, 4, MT.Zn)
        smallOre("zinc", -24, 6, 4, MaterialId.gt6Modern("zinc")),
        // L806 ore.small.sphalerite (30, 60, 12, MT.OREMATS.Sphalerite)
        smallOre("sphalerite", -34, -4, 12, BedrockOreMaterials.SPHALERITE.id()),
        // L807 ore.small.smithsonite (30, 60, 2, MT.OREMATS.Smithsonite)
        smallOre("smithsonite", -34, -4, 2, BedrockOreMaterials.SMITHSONITE.id()),
        // L808 ore.small.stibnite (20, 40, 2, MT.OREMATS.Stibnite)
        smallOre("stibnite", -44, -24, 2, LargeVeinMaterials.STIBNITE.id()),
        // L809 ore.small.bismuth (80, 120, 8, MT.Bi)
        smallOre("bismuth", 16, 56, 8, MaterialId.gt6Modern("bismuth")),
        // L810 ore.small.lead (40, 80, 16, MT.Pb)
        smallOre("lead", -24, 16, 16, MaterialId.gt6Modern("lead")),
        // L811 ore.small.galena (40, 80, 16, MT.OREMATS.Galena)
        smallOre("galena", -24, 16, 16, LargeVeinMaterials.GALENA.id()),
        // L812 ore.small.silver (20, 40, 4, MT.Ag)
        smallOre("silver", -44, -24, 4, MaterialId.gt6Modern("silver")),
        // L813 ore.small.gold (20, 40, 4, MT.Au)
        smallOre("gold", -44, -24, 4, StarterMaterials.GOLD_ID),
        // L814 ore.small.pyrite (20, 40, 4, MT.Pyrite)
        smallOre("pyrite", -44, -24, 4, MaterialId.gt6Modern("pyrite")),
        // L815 ore.small.hematite (40, 80, 24, MT.Fe2O3)
        smallOre("hematite", -24, 16, 24, BedrockOreMaterials.HEMATITE.id()),
        // L816 ore.small.pyrolusite (20, 40, 4, MT.MnO2)
        smallOre("pyrolusite", -44, -24, 4, LargeVeinMaterials.PYROLUSITE.id()),
        // L817 ore.small.garnierite (20, 40, 4, MT.OREMATS.Garnierite)
        smallOre("garnierite", -44, -24, 4, LargeVeinMaterials.GARNIERITE.id()),
        // L818 ore.small.pentlandite (20, 40, 4, MT.OREMATS.Pentlandite)
        smallOre("pentlandite", -44, -24, 4, LargeVeinMaterials.PENTLANDITE.id()),
        // L819 ore.small.scheelite (5, 50, 1, MT.OREMATS.Scheelite)
        smallOre("scheelite", -59, -14, 1, LargeVeinMaterials.SCHEELITE.id()),
        // L820 ore.small.salt (40, 80, 6, MT.NaCl)
        smallOre("salt", -24, 16, 6, MaterialId.gt6Modern("salt")),
        // L821 ore.small.rocksalt (40, 80, 6, MT.KCl)
        smallOre("rocksalt", -24, 16, 6, MaterialId.gt6Modern("sylvite")),
        // L822 ore.small.borax (10, 40, 4, MT.OREMATS.Borax)
        smallOre("borax", -54, -24, 4, MaterialId.gt6Modern("borax")),
        // L823 ore.small.asbestos (20, 40, 8, MT.Asbestos)
        smallOre("asbestos", -44, -24, 8, MaterialId.gt6Modern("asbestos")),
        // L824 ore.small.diamond (5, 10, 2, MT.Diamond)
        smallOre("diamond", -59, -54, 2, MaterialId.gt6Modern("diamond")),
        // L825 ore.small.amber (5, 70, 1, MT.Amber)
        smallOre("amber", -59, 6, 1, SmallOreMaterials.AMBER.id()),
        // L826 ore.small.craponite (5, 250, 2, MT.Craponite)
        smallOre("craponite", -59, 186, 2, SmallOreMaterials.CRAPONITE.id()),
        // L827 ore.small.redstone (5, 20, 16, MT.Redstone)
        smallOre("redstone", -59, -44, 16, LargeVeinMaterials.REDSTONE.id()),
        // L828 ore.small.redcinnabar (5, 20, 4, MT.OREMATS.Cinnabar)
        smallOre("redcinnabar", -59, -44, 4, MaterialId.gt6Modern("cinnabar")),
        // L829 ore.small.lapis (20, 40, 8, MT.Lapis)
        smallOre("lapis", -44, -24, 8, MaterialId.gt6Modern("lapis")),
        // L830 ore.small.eudialyte (20, 40, 4, MT.Eudialyte)
        smallOre("eudialyte", -44, -24, 4, SmallOreMaterials.EUDIALYTE.id()),
        // L831 ore.small.azurite (20, 40, 4, MT.Azurite)
        smallOre("azurite", -44, -24, 4, MaterialId.gt6Modern("azurite")),
        // L832 ore.small.coal (40, 100, 36, MT.Coal)
        smallOre("coal", -24, 36, 36, CoalFamilyMaterials.COAL_ID),
        // L833 ore.small.graphite (5, 10, 2, MT.Graphite)
        smallOre("graphite", -59, -54, 2, MaterialId.gt6Modern("graphite")),
        // L834 ore.small.pollucite (1, 250, 1, MT.OREMATS.Pollucite)
        smallOre("pollucite", -60, 186, 1, SmallOreMaterials.POLLUCITE.id()),
        // L835 ore.small.zeolite (1, 250, 1, MT.OREMATS.Zeolite)
        smallOre("zeolite", -60, 186, 1, MaterialId.gt6Modern("zeolite")),
        // L848 ore.small.sulfur (5, 15, 8, MT.S)
        smallOre("sulfur", -59, -49, 8, MaterialId.gt6Modern("sulfur"))
    ));

    private OverworldSmallOres() {
    }

    public static SmallOreCatalog catalog() {
        return CATALOG;
    }

    private static SmallOreDefinition smallOre(
        String path,
        int minimumYInclusive,
        int maximumYExclusive,
        int amount,
        MaterialId primary
    ) {
        return new SmallOreDefinition(
            NamespacedId.parse("gt6modern:small/" + path),
            true,
            minimumYInclusive,
            maximumYExclusive,
            amount,
            primary,
            OVERWORLD
        );
    }
}
