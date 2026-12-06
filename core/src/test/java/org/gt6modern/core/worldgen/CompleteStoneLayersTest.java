// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CompleteStoneLayers} (zero test references): the complete ordered
 * clean-install layer table from Loader_Worldgen L110-L472 (pinned 3703e403). A typo or reordering
 * here silently changes worldgen strata, so every row's ordered semantic tuple is pinned: layer id,
 * material, host block, the source `noDeep` flag and the source line (which fixes the derived
 * deepslate block and inline ore sites). */
class CompleteStoneLayersTest {
    /** Ordered `layerId|material|hostBlock|noDeep|sourceLine` tuples, one per source add. */
    private static final String[] EXPECTED = {
        "stone_l110|gt6modern:stone|minecraft:stone|false|110",
        "stone_l111|gt6modern:stone|minecraft:stone|false|111",
        "stone_l112|gt6modern:stone|minecraft:stone|false|112",
        "stone_l113|gt6modern:stone|minecraft:stone|false|113",
        "stone_l114|gt6modern:stone|minecraft:stone|false|114",
        "stone_l115|gt6modern:stone|minecraft:stone|false|115",
        "stone_l116|gt6modern:stone|minecraft:stone|false|116",
        "stone_l117|gt6modern:stone|minecraft:stone|false|117",
        "stone_l118|gt6modern:stone|minecraft:stone|false|118",
        "stone_l119|gt6modern:stone|minecraft:stone|false|119",
        "chert_l121|gt6modern:chert|minecraft:stone|false|121",
        "chert_l122|gt6modern:chert|minecraft:stone|false|122",
        "chert_l123|gt6modern:chert|minecraft:stone|false|123",
        "pumice_l125|gt6modern:pumice|minecraft:stone|false|125",
        "eclogite_l127|gt6modern:eclogite|minecraft:stone|false|127",
        "greywacke_l129|gt6modern:greywacke|minecraft:stone|false|129",
        "migmatite_l131|gt6modern:migmatite|minecraft:stone|false|131",
        "stone_l133|gt6modern:stone|minecraft:stone|false|133",
        "dacite_l137|gt6modern:dacite|minecraft:stone|false|137",
        "dacite_l138|gt6modern:dacite|minecraft:stone|false|138",
        "stone_l141|gt6modern:stone|minecraft:stone|false|141",
        "stone_l151|gt6modern:stone|minecraft:stone|false|151",
        "stone_l162|gt6modern:stone|minecraft:stone|false|162",
        "stone_l179|gt6modern:stone|minecraft:stone|false|179",
        "stone_l197|gt6modern:stone|minecraft:stone|false|197",
        "gabbro_l212|gt6modern:gabbro|gt6modern:komatiite|false|212",
        "gabbro_l213|gt6modern:gabbro|gt6modern:komatiite|false|213",
        "gabbro_l214|gt6modern:gabbro|gt6modern:komatiite|false|214",
        "komatiite_l216|gt6modern:komatiite|gt6modern:komatiite|false|216",
        "komatiite_l217|gt6modern:komatiite|gt6modern:komatiite|false|217",
        "kimberlite_l224|gt6modern:kimberlite|gt6modern:kimberlite|false|224",
        "kimberlite_l225|gt6modern:kimberlite|gt6modern:kimberlite|false|225",
        "basalt|gt6modern:basalt|gt6modern:basalt|false|231",
        "basalt_projectred_exploration|gt6modern:basalt|gt6modern:basalt|false|232",
        "basalt_bluepower|gt6modern:basalt|gt6modern:basalt|false|233",
        "basalt_pfaa_strong_1|gt6modern:basalt|gt6modern:basalt|false|234",
        "basalt_min|gt6modern:basalt|gt6modern:basalt|false|235",
        "basalt_enhanced_biomes|gt6modern:basalt|gt6modern:basalt|false|236",
        "basalt_hbm|gt6modern:basalt|gt6modern:basalt|false|237",
        "basalt_igneous_5|gt6modern:basalt|gt6modern:basalt|false|242",
        "basalt_primary|gt6modern:basalt|gt6modern:basalt|false|247",
        "rhyolite_l254|gt6modern:rhyolite|gt6modern:andesite|false|254",
        "rhyolite_l255|gt6modern:rhyolite|gt6modern:andesite|false|255",
        "rhyolite_l256|gt6modern:rhyolite|gt6modern:andesite|false|256",
        "rhyolite_l257|gt6modern:rhyolite|gt6modern:andesite|false|257",
        "andesite|gt6modern:andesite|gt6modern:andesite|false|259",
        "andesite_pfaa_0|gt6modern:andesite|gt6modern:andesite|false|260",
        "andesite_igneous_3|gt6modern:andesite|gt6modern:andesite|false|261",
        "andesite_primary|gt6modern:andesite|gt6modern:andesite|false|264",
        "marble_talc|gt6modern:talc|gt6modern:marble|false|273",
        "chalk_l275|gt6modern:chalk|gt6modern:marble|false|275",
        "chalk_l276|gt6modern:chalk|gt6modern:marble|false|276",
        "marble|gt6modern:marble|gt6modern:marble|false|278",
        "marble_rc|gt6modern:marble|gt6modern:marble|false|279",
        "marble_pr_exploration|gt6modern:marble|gt6modern:marble|false|280",
        "marble_bp|gt6modern:marble|gt6modern:marble|false|281",
        "marble_eb|gt6modern:marble|gt6modern:marble|false|282",
        "marble_pfaa|gt6modern:marble|gt6modern:marble|false|283",
        "marble_ub|gt6modern:marble|gt6modern:marble|false|284",
        "marble_primary|gt6modern:marble|gt6modern:marble|false|288",
        "limestone|gt6modern:dolomite|gt6modern:limestone|false|297",
        "dolomite_l298|gt6modern:dolomite|gt6modern:limestone|false|298",
        "limestone_sedimentary_5|gt6modern:dolomite|gt6modern:limestone|false|299",
        "limestone_pfaa_medium_0|gt6modern:limestone|gt6modern:limestone|false|303",
        "limestone_min|gt6modern:limestone|gt6modern:limestone|false|304",
        "limestone_eb_3|gt6modern:limestone|gt6modern:limestone|false|305",
        "limestone_bop_rocks|gt6modern:limestone|gt6modern:limestone|false|306",
        "limestone_chsl|gt6modern:limestone|gt6modern:limestone|false|307",
        "limestone_sedimentary_0|gt6modern:limestone|gt6modern:limestone|false|310",
        "limestone_primary|gt6modern:limestone|gt6modern:limestone|false|315",
        "limestone_tungsten|gt6modern:limestone|gt6modern:limestone|false|326",
        "granite_black|gt6modern:granite_black|gt6modern:granite_black|false|342",
        "granite_black_igneous_9|gt6modern:granite_black|gt6modern:granite_black|false|343",
        "granite_black_primary|gt6modern:granite_black|gt6modern:granite_black|false|344",
        "granite_red|gt6modern:granite_red|gt6modern:granite_red|false|357",
        "granite_red_min_granite|gt6modern:granite_red|gt6modern:granite_red|false|358",
        "granite_red_primary|gt6modern:granite_red|gt6modern:granite_red|false|359",
        "granite_sulfur|gt6modern:sulfur|gt6modern:granite|true|367",
        "granite_kno3|gt6modern:potassium_nitrate|gt6modern:granite|true|369",
        "granite_lignite|gt6modern:lignite|gt6modern:granite|true|371",
        "granite_topaz|gt6modern:granite|gt6modern:granite|false|373",
        "granite_apatite|gt6modern:granite|gt6modern:granite|false|377",
        "diorite|gt6modern:diorite|gt6modern:diorite|false|384",
        "diorite_mineralogy|gt6modern:diorite|gt6modern:diorite|false|385",
        "diorite_primary|gt6modern:diorite|gt6modern:diorite|false|386",
        "diorite_sapphire|gt6modern:diorite|gt6modern:diorite|false|387",
        "diorite_nickel|gt6modern:diorite|gt6modern:diorite|false|396",
        "gneiss_l409|gt6modern:gneiss|minecraft:stone|false|409",
        "gneiss_l410|gt6modern:gneiss|minecraft:stone|false|410",
        "gneiss_l411|gt6modern:gneiss|minecraft:stone|false|411",
        "gneiss_l412|gt6modern:gneiss|minecraft:stone|false|412",
        "pinkschist_l419|gt6modern:pinkschist|minecraft:stone|false|419",
        "grayschist_l421|gt6modern:grayschist|minecraft:stone|false|421",
        "greenschist_l423|gt6modern:greenschist|gt6modern:greenschist|false|423",
        "greenschist_l424|gt6modern:greenschist|gt6modern:greenschist|false|424",
        "greenschist_l425|gt6modern:greenschist|gt6modern:greenschist|false|425",
        "blueschist_l429|gt6modern:blueschist|gt6modern:blueschist|false|429",
        "blueschist_l430|gt6modern:blueschist|gt6modern:blueschist|false|430",
        "blueschist_l431|gt6modern:blueschist|gt6modern:blueschist|false|431",
        "shale_l440|gt6modern:shale|gt6modern:shale|false|440",
        "shale_l441|gt6modern:shale|gt6modern:shale|false|441",
        "shale_l442|gt6modern:shale|gt6modern:shale|false|442",
        "shale_l443|gt6modern:shale|gt6modern:shale|false|443",
        "shale_l444|gt6modern:shale|gt6modern:shale|false|444",
        "shale_l445|gt6modern:shale|gt6modern:shale|false|445",
        "slate_l447|gt6modern:slate|gt6modern:slate|false|447",
        "slate_l448|gt6modern:slate|gt6modern:slate|false|448",
        "slate_l449|gt6modern:slate|gt6modern:slate|false|449",
        "slate_l450|gt6modern:slate|gt6modern:slate|false|450",
        "slate_l451|gt6modern:slate|gt6modern:slate|false|451",
        "slate_l452|gt6modern:slate|gt6modern:slate|false|452",
        "slate_l453|gt6modern:slate|gt6modern:slate|false|453",
        "slate_l454|gt6modern:slate|gt6modern:slate|false|454",
        "slate_l455|gt6modern:slate|gt6modern:slate|false|455",
        "slate_l456|gt6modern:slate|gt6modern:slate|false|456",
        "red_sand_l458|gt6modern:red_sand|gt6modern:quartzite|false|458",
        "sand_l461|gt6modern:sand|gt6modern:quartzite|false|461",
        "sand_l464|gt6modern:sand|gt6modern:quartzite|false|464",
        "siltstone_l468|gt6modern:siltstone|gt6modern:quartzite|false|468",
        "siltstone_l469|gt6modern:siltstone|gt6modern:quartzite|false|469",
        "quartzite_l470|gt6modern:quartzite|gt6modern:quartzite|false|470",
        "quartzite_l471|gt6modern:quartzite|gt6modern:quartzite|false|471",
        "quartzite_l472|gt6modern:quartzite|gt6modern:quartzite|false|472",
    };

    private static final List<StoneLayerDefinition> LAYERS = CompleteStoneLayers.ordered();

    @Test
    void orderedTableMatchesEveryPinnedTuple() {
        assertEquals(EXPECTED.length, LAYERS.size(), "row count");
        assertEquals(123, EXPECTED.length, "the table itself must stay at 123 rows");
        for (int index = 0; index < EXPECTED.length; index++) {
            String[] parts = EXPECTED[index].split("\\|", -1);
            assertEquals(5, parts.length, EXPECTED[index]);
            StoneLayerDefinition layer = LAYERS.get(index);
            assertEquals(parts[0], layer.layerId(), "row " + index);
            assertEquals(new MaterialId(NamespacedId.parse(parts[1])), layer.material(), parts[0]);
            assertEquals(NamespacedId.parse(parts[2]), layer.stoneBlock(), parts[0]);
            assertEquals(Boolean.parseBoolean(parts[3]), layer.noDeep(), parts[0]);
            assertEquals(CompleteStoneLayerSites.forSourceLine(Integer.parseInt(parts[4])),
                    layer.inlineSites(), parts[0]);
            assertTrue(layer.randomSmallGemEligible(), parts[0]);
            assertNotNull(layer.deepslateBlock(), parts[0]);
        }
    }

    @Test
    void deepslateBlockIsDerivedFromTheHostBlock() {
        for (StoneLayerDefinition layer : LAYERS) {
            NamespacedId stone = layer.stoneBlock();
            NamespacedId expectedDeep = stone.toString().equals("minecraft:stone")
                    ? NamespacedId.parse("minecraft:deepslate")
                    : new NamespacedId(stone.namespace(), "deepslate_" + stone.path());
            assertEquals(expectedDeep, layer.deepslateBlock(), layer.layerId());
        }
    }
}