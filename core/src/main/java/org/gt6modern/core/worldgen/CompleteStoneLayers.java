// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Complete ordered clean-install layer shares from Loader_Worldgen L110-L472,
 * pinned 3703e40308c8c030763fd6297dea8b210d2a77b1.
 * Every source add remains an independent identity even when host and material
 * repeat. Optional blocks use StoneLayer L55-L123's exact fallback.
 */
final class CompleteStoneLayers {
    private CompleteStoneLayers() {}

    static List<StoneLayerDefinition> ordered() {
        var result = new ArrayList<StoneLayerDefinition>();
        add(result, "stone_l110", "gt6modern:stone", "minecraft:stone", false, 110); // L110
        add(result, "stone_l111", "gt6modern:stone", "minecraft:stone", false, 111); // L111
        add(result, "stone_l112", "gt6modern:stone", "minecraft:stone", false, 112); // L112
        add(result, "stone_l113", "gt6modern:stone", "minecraft:stone", false, 113); // L113
        add(result, "stone_l114", "gt6modern:stone", "minecraft:stone", false, 114); // L114
        add(result, "stone_l115", "gt6modern:stone", "minecraft:stone", false, 115); // L115
        add(result, "stone_l116", "gt6modern:stone", "minecraft:stone", false, 116); // L116
        add(result, "stone_l117", "gt6modern:stone", "minecraft:stone", false, 117); // L117
        add(result, "stone_l118", "gt6modern:stone", "minecraft:stone", false, 118); // L118
        add(result, "stone_l119", "gt6modern:stone", "minecraft:stone", false, 119); // L119
        add(result, "chert_l121", "gt6modern:chert", "minecraft:stone", false, 121); // L121
        add(result, "chert_l122", "gt6modern:chert", "minecraft:stone", false, 122); // L122
        add(result, "chert_l123", "gt6modern:chert", "minecraft:stone", false, 123); // L123
        add(result, "pumice_l125", "gt6modern:pumice", "minecraft:stone", false, 125); // L125
        add(result, "eclogite_l127", "gt6modern:eclogite", "minecraft:stone", false, 127); // L127
        add(result, "greywacke_l129", "gt6modern:greywacke", "minecraft:stone", false, 129); // L129
        add(result, "migmatite_l131", "gt6modern:migmatite", "minecraft:stone", false, 131); // L131
        add(result, "stone_l133", "gt6modern:stone", "minecraft:stone", false, 133); // L133
        add(result, "dacite_l137", "gt6modern:dacite", "minecraft:stone", false, 137); // L137
        add(result, "dacite_l138", "gt6modern:dacite", "minecraft:stone", false, 138); // L138
        add(result, "stone_l141", "gt6modern:stone", "minecraft:stone", false, 141); // L141
        add(result, "stone_l151", "gt6modern:stone", "minecraft:stone", false, 151); // L151
        add(result, "stone_l162", "gt6modern:stone", "minecraft:stone", false, 162); // L162
        add(result, "stone_l179", "gt6modern:stone", "minecraft:stone", false, 179); // L179
        add(result, "stone_l197", "gt6modern:stone", "minecraft:stone", false, 197); // L197
        add(result, "gabbro_l212", "gt6modern:gabbro", "gt6modern:komatiite", false, 212); // L212
        add(result, "gabbro_l213", "gt6modern:gabbro", "gt6modern:komatiite", false, 213); // L213
        add(result, "gabbro_l214", "gt6modern:gabbro", "gt6modern:komatiite", false, 214); // L214
        add(result, "komatiite_l216", "gt6modern:komatiite", "gt6modern:komatiite", false, 216); // L216
        add(result, "komatiite_l217", "gt6modern:komatiite", "gt6modern:komatiite", false, 217); // L217
        add(result, "kimberlite_l224", "gt6modern:kimberlite", "gt6modern:kimberlite", false, 224); // L224
        add(result, "kimberlite_l225", "gt6modern:kimberlite", "gt6modern:kimberlite", false, 225); // L225
        add(result, "basalt", "gt6modern:basalt", "gt6modern:basalt", false, 231); // L231
        add(result, "basalt_projectred_exploration", "gt6modern:basalt", "gt6modern:basalt", false, 232); // L232
        add(result, "basalt_bluepower", "gt6modern:basalt", "gt6modern:basalt", false, 233); // L233
        add(result, "basalt_pfaa_strong_1", "gt6modern:basalt", "gt6modern:basalt", false, 234); // L234
        add(result, "basalt_min", "gt6modern:basalt", "gt6modern:basalt", false, 235); // L235
        add(result, "basalt_enhanced_biomes", "gt6modern:basalt", "gt6modern:basalt", false, 236); // L236
        add(result, "basalt_hbm", "gt6modern:basalt", "gt6modern:basalt", false, 237); // L237
        add(result, "basalt_igneous_5", "gt6modern:basalt", "gt6modern:basalt", false, 242); // L242
        add(result, "basalt_primary", "gt6modern:basalt", "gt6modern:basalt", false, 247); // L247
        add(result, "rhyolite_l254", "gt6modern:rhyolite", "gt6modern:andesite", false, 254); // L254
        add(result, "rhyolite_l255", "gt6modern:rhyolite", "gt6modern:andesite", false, 255); // L255
        add(result, "rhyolite_l256", "gt6modern:rhyolite", "gt6modern:andesite", false, 256); // L256
        add(result, "rhyolite_l257", "gt6modern:rhyolite", "gt6modern:andesite", false, 257); // L257
        add(result, "andesite", "gt6modern:andesite", "gt6modern:andesite", false, 259); // L259
        add(result, "andesite_pfaa_0", "gt6modern:andesite", "gt6modern:andesite", false, 260); // L260
        add(result, "andesite_igneous_3", "gt6modern:andesite", "gt6modern:andesite", false, 261); // L261
        add(result, "andesite_primary", "gt6modern:andesite", "gt6modern:andesite", false, 264); // L264
        add(result, "marble_talc", "gt6modern:talc", "gt6modern:marble", false, 273); // L273
        add(result, "chalk_l275", "gt6modern:chalk", "gt6modern:marble", false, 275); // L275
        add(result, "chalk_l276", "gt6modern:chalk", "gt6modern:marble", false, 276); // L276
        add(result, "marble", "gt6modern:marble", "gt6modern:marble", false, 278); // L278
        add(result, "marble_rc", "gt6modern:marble", "gt6modern:marble", false, 279); // L279
        add(result, "marble_pr_exploration", "gt6modern:marble", "gt6modern:marble", false, 280); // L280
        add(result, "marble_bp", "gt6modern:marble", "gt6modern:marble", false, 281); // L281
        add(result, "marble_eb", "gt6modern:marble", "gt6modern:marble", false, 282); // L282
        add(result, "marble_pfaa", "gt6modern:marble", "gt6modern:marble", false, 283); // L283
        add(result, "marble_ub", "gt6modern:marble", "gt6modern:marble", false, 284); // L284
        add(result, "marble_primary", "gt6modern:marble", "gt6modern:marble", false, 288); // L288
        add(result, "limestone", "gt6modern:dolomite", "gt6modern:limestone", false, 297); // L297
        add(result, "dolomite_l298", "gt6modern:dolomite", "gt6modern:limestone", false, 298); // L298
        add(result, "limestone_sedimentary_5", "gt6modern:dolomite", "gt6modern:limestone", false, 299); // L299
        add(result, "limestone_pfaa_medium_0", "gt6modern:limestone", "gt6modern:limestone", false, 303); // L303
        add(result, "limestone_min", "gt6modern:limestone", "gt6modern:limestone", false, 304); // L304
        add(result, "limestone_eb_3", "gt6modern:limestone", "gt6modern:limestone", false, 305); // L305
        add(result, "limestone_bop_rocks", "gt6modern:limestone", "gt6modern:limestone", false, 306); // L306
        add(result, "limestone_chsl", "gt6modern:limestone", "gt6modern:limestone", false, 307); // L307
        add(result, "limestone_sedimentary_0", "gt6modern:limestone", "gt6modern:limestone", false, 310); // L310
        add(result, "limestone_primary", "gt6modern:limestone", "gt6modern:limestone", false, 315); // L315
        add(result, "limestone_tungsten", "gt6modern:limestone", "gt6modern:limestone", false, 326); // L326
        add(result, "granite_black", "gt6modern:granite_black", "gt6modern:granite_black", false, 342); // L342
        add(result, "granite_black_igneous_9", "gt6modern:granite_black", "gt6modern:granite_black", false, 343); // L343
        add(result, "granite_black_primary", "gt6modern:granite_black", "gt6modern:granite_black", false, 344); // L344
        add(result, "granite_red", "gt6modern:granite_red", "gt6modern:granite_red", false, 357); // L357
        add(result, "granite_red_min_granite", "gt6modern:granite_red", "gt6modern:granite_red", false, 358); // L358
        add(result, "granite_red_primary", "gt6modern:granite_red", "gt6modern:granite_red", false, 359); // L359
        add(result, "granite_sulfur", "gt6modern:sulfur", "gt6modern:granite", true, 367); // L367
        add(result, "granite_kno3", "gt6modern:potassium_nitrate", "gt6modern:granite", true, 369); // L369
        add(result, "granite_lignite", "gt6modern:lignite", "gt6modern:granite", true, 371); // L371
        add(result, "granite_topaz", "gt6modern:granite", "gt6modern:granite", false, 373); // L373
        add(result, "granite_apatite", "gt6modern:granite", "gt6modern:granite", false, 377); // L377
        add(result, "diorite", "gt6modern:diorite", "gt6modern:diorite", false, 384); // L384
        add(result, "diorite_mineralogy", "gt6modern:diorite", "gt6modern:diorite", false, 385); // L385
        add(result, "diorite_primary", "gt6modern:diorite", "gt6modern:diorite", false, 386); // L386
        add(result, "diorite_sapphire", "gt6modern:diorite", "gt6modern:diorite", false, 387); // L387
        add(result, "diorite_nickel", "gt6modern:diorite", "gt6modern:diorite", false, 396); // L396
        add(result, "gneiss_l409", "gt6modern:gneiss", "minecraft:stone", false, 409); // L409
        add(result, "gneiss_l410", "gt6modern:gneiss", "minecraft:stone", false, 410); // L410
        add(result, "gneiss_l411", "gt6modern:gneiss", "minecraft:stone", false, 411); // L411
        add(result, "gneiss_l412", "gt6modern:gneiss", "minecraft:stone", false, 412); // L412
        add(result, "pinkschist_l419", "gt6modern:pinkschist", "minecraft:stone", false, 419); // L419
        add(result, "grayschist_l421", "gt6modern:grayschist", "minecraft:stone", false, 421); // L421
        add(result, "greenschist_l423", "gt6modern:greenschist", "gt6modern:greenschist", false, 423); // L423
        add(result, "greenschist_l424", "gt6modern:greenschist", "gt6modern:greenschist", false, 424); // L424
        add(result, "greenschist_l425", "gt6modern:greenschist", "gt6modern:greenschist", false, 425); // L425
        add(result, "blueschist_l429", "gt6modern:blueschist", "gt6modern:blueschist", false, 429); // L429
        add(result, "blueschist_l430", "gt6modern:blueschist", "gt6modern:blueschist", false, 430); // L430
        add(result, "blueschist_l431", "gt6modern:blueschist", "gt6modern:blueschist", false, 431); // L431
        add(result, "shale_l440", "gt6modern:shale", "gt6modern:shale", false, 440); // L440
        add(result, "shale_l441", "gt6modern:shale", "gt6modern:shale", false, 441); // L441
        add(result, "shale_l442", "gt6modern:shale", "gt6modern:shale", false, 442); // L442
        add(result, "shale_l443", "gt6modern:shale", "gt6modern:shale", false, 443); // L443
        add(result, "shale_l444", "gt6modern:shale", "gt6modern:shale", false, 444); // L444
        add(result, "shale_l445", "gt6modern:shale", "gt6modern:shale", false, 445); // L445
        add(result, "slate_l447", "gt6modern:slate", "gt6modern:slate", false, 447); // L447
        add(result, "slate_l448", "gt6modern:slate", "gt6modern:slate", false, 448); // L448
        add(result, "slate_l449", "gt6modern:slate", "gt6modern:slate", false, 449); // L449
        add(result, "slate_l450", "gt6modern:slate", "gt6modern:slate", false, 450); // L450
        add(result, "slate_l451", "gt6modern:slate", "gt6modern:slate", false, 451); // L451
        add(result, "slate_l452", "gt6modern:slate", "gt6modern:slate", false, 452); // L452
        add(result, "slate_l453", "gt6modern:slate", "gt6modern:slate", false, 453); // L453
        add(result, "slate_l454", "gt6modern:slate", "gt6modern:slate", false, 454); // L454
        add(result, "slate_l455", "gt6modern:slate", "gt6modern:slate", false, 455); // L455
        add(result, "slate_l456", "gt6modern:slate", "gt6modern:slate", false, 456); // L456
        add(result, "red_sand_l458", "gt6modern:red_sand", "gt6modern:quartzite", false, 458); // L458
        add(result, "sand_l461", "gt6modern:sand", "gt6modern:quartzite", false, 461); // L461
        add(result, "sand_l464", "gt6modern:sand", "gt6modern:quartzite", false, 464); // L464
        add(result, "siltstone_l468", "gt6modern:siltstone", "gt6modern:quartzite", false, 468); // L468
        add(result, "siltstone_l469", "gt6modern:siltstone", "gt6modern:quartzite", false, 469); // L469
        add(result, "quartzite_l470", "gt6modern:quartzite", "gt6modern:quartzite", false, 470); // L470
        add(result, "quartzite_l471", "gt6modern:quartzite", "gt6modern:quartzite", false, 471); // L471
        add(result, "quartzite_l472", "gt6modern:quartzite", "gt6modern:quartzite", false, 472); // L472
        return List.copyOf(result);
    }

    private static void add(List<StoneLayerDefinition> result,
        String id, String material, String host, boolean noDeep, int sourceLine) {
        var stone = NamespacedId.parse(host);
        var deep = host.equals("minecraft:stone")
            ? NamespacedId.parse("minecraft:deepslate")
            : new NamespacedId(stone.namespace(), "deepslate_" + stone.path());
        result.add(new StoneLayerDefinition(id, new MaterialId(NamespacedId.parse(material)),
            stone, deep, CompleteStoneLayerSites.forSourceLine(sourceLine), noDeep, true));
    }
}
