// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.AmazoniteOpalMaterials;
import org.gt6modern.core.material.AventurineAMaterials;
import org.gt6modern.core.material.AventurineBMaterials;
import org.gt6modern.core.material.ChemistryMaterials;
import org.gt6modern.core.material.CoalFamilyMaterials;
import org.gt6modern.core.material.JasperColorMaterials;
import org.gt6modern.core.material.LargeVeinMaterials;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.OnyxJadeMaterials;
import org.gt6modern.core.material.SmallOreMaterials;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.material.StoneLayerOreMaterials;
import org.gt6modern.core.material.TigerEyeAMaterials;
import org.gt6modern.core.material.WarmJasperMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.material.BedrockOreMaterials;

/**
 * T127G task 6 (D092) small-ore catalog: the complete Overworld unconditional
 * small-ore surface of Loader_Worldgen.java — the 37 fixed registrations of
 * L800-L835 plus L848, the L875 nikolite entry (T127G task 11, D098: the
 * legacy gate '!MT.Nikolite.mHidden' is live in clean installs), and
 * (controller final ruling plus the reviewed material slices) the 53
 * registered GEN_GEMS loop expansions of L878 in legacy-id-ascending order —
 * 91 definitions in total, migrated for
 * the Overworld dimension slice only.
 *
 * <p>Amounts are the legacy constructor values verbatim
 * ({@code new WorldgenOresSmall(name, T, minY, maxY, amount, primary, lists...)}).
 * Registration order is the legacy line order and is behavior-relevant: the
 * catalog consumes one shared roll stream per chunk in this order. Heights
 * follow the D092 remap {@code y' = y - 64} (the 1.7.10 0..255 band maps to
 * the 1.21.1 signed band, preserving relative depth) with the bottom clamped
 * at -60 (above the modern bedrock floor, matching the deepest D088 band
 * precedent). The 21 remaining mod-gated entries (AA/AE/ARS/HEX/TC/IHL), the
 * ancient-debris gate inversion (1.21.1 ships vanilla ancient debris, so the
 * faithful translation of the legacy clean-install state is NO registration
 * — parity by absence), the pure other-dimension entries, the custom-slot
 * template and the 8 not-yet-registered GEN_GEMS flag materials (of the
 * 61-material legacy flag census) are ruled in
 * migration/generated/t127g-deferred-adjudication.json (T127G task 11,
 * D098) and are not part of this catalog.</p>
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
        smallOre("sulfur", -59, -49, 8, MaterialId.gt6Modern("sulfur")),
        // L875 ore.small.nikolite (10, 40, 4, MT.Nikolite) — T127G task 11
        // (D098): the legacy gate '!MT.Nikolite.mHidden' is live in clean
        // installs (mHidden defaults F), so the entry migrates now.
        smallOre("nikolite", -54, -24, 4, SmallOreMaterials.NIKOLITE.id()),
        // L878 GEN_GEMS dynamic loop (T127G task 6 final state, controller
        // ruling): legacy registers one small ore per material carrying
        // TD.Properties.RANDOM_SMALL_GEM_ORE (MT.java sapphire L209 / emerald
        // L210 / garnet L211 factory families and direct put() carriers) at
        // (5, 250, 1, gem, GEN_GEMS); GEN_GEMS contains GEN_OVERWORLD
        // (CS.java L965). The loop iterates MATERIAL_ARRAY, i.e. legacy id
        // ascending order, appended after every fixed registration — the 53
        // registered flag materials migrate in that order (emerald 8301
        // first, garnets 9101-9135 last with almandine/andradite/grossular/
        // pyrope/spessartine/uvarovite in id order), so the appended order
        // now matches the legacy Overworld roll stream exactly. The legacy
        // flag census is 61 materials (two-pass MT.java scan: 48 call sites
        // of the 7 flag factories plus 13 direct-put carriers); task 11
        // (D098) adds the 5 already-registered materials sapphire 8304 /
        // topaz 8306 / blue_topaz 8307 / tanzanite 8308 / amethyst 8313 to
        // the task-6 20, and this batch inserts Jade 8321 / Onyx Red 8415 /
        // Onyx Black 8416 at their global legacy-id positions; the merged
        // material slices add the jasper, tiger-eye, and aventurine families.
        // T127G-MAT-STONE-SITES adds Dioptase 8325 at its legacy-id position.
        // The remaining 8 flag materials stay deferred, ruled per-material in
        // migration/generated/t127g-deferred-adjudication.json.
        smallOre("emerald", -59, 186, 1, MaterialId.gt6Modern("emerald")),
        smallOre("ruby", -59, 186, 1, MaterialId.gt6Modern("ruby")),
        smallOre("balas_ruby", -59, 186, 1, MaterialId.gt6Modern("balas_ruby")),
        smallOre("sapphire", -59, 186, 1, MaterialId.gt6Modern("sapphire")),
        smallOre("green_sapphire", -59, 186, 1, MaterialId.gt6Modern("green_sapphire")),
        smallOre("topaz", -59, 186, 1, MaterialId.gt6Modern("topaz")),
        smallOre("blue_topaz", -59, 186, 1, MaterialId.gt6Modern("blue_topaz")),
        smallOre("tanzanite", -59, 186, 1, MaterialId.gt6Modern("tanzanite")),
        smallOre("red_jasper", -59, 186, 1, WarmJasperMaterials.RED.id()),
        smallOre("peridot", -59, 186, 1, MaterialId.gt6Modern("peridot")),
        smallOre("opal", -59, 186, 1, AmazoniteOpalMaterials.OPAL.id()),
        smallOre("amethyst", -59, 186, 1, MaterialId.gt6Modern("amethyst")),
        smallOre("orange_sapphire", -59, 186, 1, MaterialId.gt6Modern("orange_sapphire")),
        smallOre("yellow_sapphire", -59, 186, 1, MaterialId.gt6Modern("yellow_sapphire")),
        smallOre("jade", -59, 186, 1, OnyxJadeMaterials.JADE.id()),
        smallOre("aquamarine", -59, 186, 1, MaterialId.gt6Modern("aquamarine")),
        smallOre("morganite", -59, 186, 1, MaterialId.gt6Modern("morganite")),
        smallOre("dioptase", -59, 186, 1, StoneLayerOreMaterials.DIOPTASE.id()),
        smallOre("spinel", -59, 186, 1, MaterialId.gt6Modern("spinel")),
        smallOre("blue_sapphire", -59, 186, 1, MaterialId.gt6Modern("blue_sapphire")),
        smallOre("purple_sapphire", -59, 186, 1, MaterialId.gt6Modern("purple_sapphire")),
        smallOre("heliodor", -59, 186, 1, MaterialId.gt6Modern("heliodor")),
        smallOre("goshenite", -59, 186, 1, MaterialId.gt6Modern("goshenite")),
        smallOre("bixbite", -59, 186, 1, MaterialId.gt6Modern("bixbite")),
        smallOre("maxixe", -59, 186, 1, MaterialId.gt6Modern("maxixe")),
        smallOre("onyx_red", -59, 186, 1, OnyxJadeMaterials.ONYX_RED.id()),
        smallOre("onyx_black", -59, 186, 1, OnyxJadeMaterials.ONYX_BLACK.id()),
        smallOre("amazonite", -59, 186, 1, AmazoniteOpalMaterials.AMAZONITE.id()),
        smallOre("hawk_s_eye", -59, 186, 1, MaterialId.gt6Modern("hawk_s_eye")),
        smallOre("black_eye", -59, 186, 1, MaterialId.gt6Modern("black_eye")),
        smallOre("tiger_iron", -59, 186, 1, MaterialId.gt6Modern("tiger_iron")),
        smallOre("red_fluorite", -59, 186, 1, MaterialId.gt6Modern("red_fluorite")),
        smallOre("pink_fluorite", -59, 186, 1, MaterialId.gt6Modern("pink_fluorite")),
        smallOre("blue_fluorite", -59, 186, 1, MaterialId.gt6Modern("blue_fluorite")),
        smallOre("green_fluorite", -59, 186, 1, MaterialId.gt6Modern("green_fluorite")),
        smallOre("black_fluorite", -59, 186, 1, MaterialId.gt6Modern("black_fluorite")),
        smallOre("white_fluorite", -59, 186, 1, MaterialId.gt6Modern("white_fluorite")),
        smallOre("yellow_fluorite", -59, 186, 1, MaterialId.gt6Modern("yellow_fluorite")),
        smallOre("orange_fluorite", -59, 186, 1, MaterialId.gt6Modern("orange_fluorite")),
        smallOre("magenta_fluorite", -59, 186, 1, MaterialId.gt6Modern("magenta_fluorite")),
        smallOre("fluorite", -59, 186, 1, MaterialId.gt6Modern("fluorite")),
        smallOre("ocean_jasper", -59, 186, 1, WarmJasperMaterials.OCEAN.id()),
        smallOre("rainforest_jasper", -59, 186, 1, WarmJasperMaterials.RAINFOREST.id()),
        smallOre("blue_jasper", -59, 186, 1, JasperColorMaterials.BLUE_JASPER.id()),
        smallOre("green_jasper", -59, 186, 1, JasperColorMaterials.GREEN_JASPER.id()),
        smallOre("yellow_jasper", -59, 186, 1, JasperColorMaterials.YELLOW_JASPER.id()),
        // MT.java L1409-L1411: ids 8430..8432 precede Aventurine-A ids
        // 8446..8448. Cat's Eye uses the canonical cat_s_eye path.
        smallOre("tiger_eye", -59, 186, 1, TigerEyeAMaterials.TIGER_EYE.id()),
        smallOre("cat_s_eye", -59, 186, 1, TigerEyeAMaterials.CAT_S_EYE.id()),
        smallOre("dragon_eye", -59, 186, 1, TigerEyeAMaterials.DRAGON_EYE.id()),
        smallOre("brown_aventurine", -59, 186, 1, AventurineAMaterials.BROWN.id()),
        smallOre("yellow_aventurine", -59, 186, 1, AventurineAMaterials.YELLOW.id()),
        smallOre("green_aventurine", -59, 186, 1, AventurineAMaterials.GREEN.id()),
        smallOre("black_aventurine", -59, 186, 1, AventurineBMaterials.BLACK.id()),
        smallOre("blue_aventurine", -59, 186, 1, AventurineBMaterials.BLUE.id()),
        smallOre("red_aventurine", -59, 186, 1, AventurineBMaterials.RED.id()),
        smallOre("almandine", -59, 186, 1, MaterialId.gt6Modern("almandine")),
        smallOre("andradite", -59, 186, 1, MaterialId.gt6Modern("andradite")),
        smallOre("grossular", -59, 186, 1, MaterialId.gt6Modern("grossular")),
        smallOre("pyrope", -59, 186, 1, MaterialId.gt6Modern("pyrope")),
        smallOre("spessartine", -59, 186, 1, MaterialId.gt6Modern("spessartine")),
        smallOre("uvarovite", -59, 186, 1, MaterialId.gt6Modern("uvarovite"))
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
