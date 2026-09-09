// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/** Reviewed clean-install inline tables; Loader_Worldgen at pinned 3703e403. */
final class CompleteStoneLayerSites {
    private CompleteStoneLayerSites() {}

    static List<StoneLayerOreSite> forSourceLine(int line) {
        return switch (line) {
            case 133 -> List.of(
                site("peridot", 64, 32, 64, true, null) // L134
            );
            case 138 -> List.of(
                site("nikolite", 32, 0, 20, true, null) // L139
            );
            case 162 -> List.of(
                site("emerald", 48, 16, 60, false, "minecraft:emerald_ore", StoneLayerBiomeGroup.MOUNTAINS), // L163
                site("diamond", 128, 8, 24, false, "minecraft:diamond_ore"), // L164
                site("lapis", 48, 16, 48, false, "minecraft:lapis_ore"), // L165
                site("redstone", 32, 8, 24, false, "minecraft:redstone_ore"), // L166
                site("cinnabar", 128, 8, 24, false, null), // L167
                site("gold", 64, 8, 32, false, "minecraft:gold_ore"), // L168
                site("gold", 32, 33, 64, false, "minecraft:gold_ore", StoneLayerBiomeGroup.MESA), // L169
                site("copper", 16, 20, 50, false, null, StoneLayerBiomeGroup.MESA, StoneLayerBiomeGroup.DESERT, StoneLayerBiomeGroup.SAVANNA), // L170
                site("iron", 16, 40, 80, false, "minecraft:iron_ore"), // L171
                site("coal", 8, 60, 100, false, "minecraft:coal_ore"), // L172
                site("stone", 48, 0, 255, false, "minecraft:infested_stone"), // L173
                site("salt", 32, 50, 80, false, null) // L174
            );
            case 179 -> List.of(
                site("hematite", 6, 30, 70, true, null), // L180
                site("red_jasper", 64, 32, 64, true, null, StoneLayerBiomeGroup.MOUNTAINS), // L181
                site("blue_jasper", 64, 32, 64, true, null, StoneLayerBiomeGroup.FROZEN), // L182
                site("green_jasper", 64, 32, 64, true, null, StoneLayerBiomeGroup.DESERT), // L183
                site("yellow_jasper", 64, 32, 64, true, null, StoneLayerBiomeGroup.SAVANNA), // L184
                site("rainforest_jasper", 64, 32, 64, true, null, StoneLayerBiomeGroup.JUNGLE), // L185
                site("ocean_jasper", 64, 32, 64, true, null, StoneLayerBiomeGroup.OCEAN_BEACH), // L186
                site("tiger_eye", 64, 32, 64, true, null, StoneLayerBiomeGroup.TAIGA), // L187
                site("cat_s_eye", 64, 32, 64, true, null, StoneLayerBiomeGroup.SWAMP), // L188
                site("dragon_eye", 64, 32, 64, true, null, StoneLayerBiomeGroup.PLAINS), // L189
                site("hawk_s_eye", 64, 32, 64, true, null, StoneLayerBiomeGroup.RIVER_LAKE), // L190
                site("black_eye", 64, 32, 64, true, null, StoneLayerBiomeGroup.MESA), // L191
                site("tiger_iron", 64, 32, 64, true, null, StoneLayerBiomeGroup.SHROOM) // L192
            );
            case 217 -> List.of(
                site("magnesium_carbonate", 16, 20, 50, true, null), // L218
                site("cinnabar", 12, 0, 32, true, null), // L219
                site("redstone", 8, 0, 30, true, null), // L220
                site("pyrite", 12, 0, 30, true, null) // L221
            );
            case 225 -> List.of(
                site("diamond", 48, 0, 12, true, null), // L226
                site("spinel", 48, 24, 48, true, null, StoneLayerBiomeGroup.MOUNTAINS), // L227
                site("balas_ruby", 48, 24, 48, true, null, StoneLayerBiomeGroup.JUNGLE) // L228
            );
            case 237 -> List.of(
                site("asbestos", 16, 16, 48, true, null), // L238
                site("white_fluorite", 16, 0, 48, true, null), // L239
                site("sulfur", 8, 0, 32, true, null) // L240
            );
            case 242 -> List.of(
                site("bastnasite", 24, 24, 32, true, null), // L243
                site("monazite", 32, 24, 32, true, null), // L244
                site("pyrolusite", 8, 16, 48, true, null) // L245
            );
            case 247 -> List.of(
                site("peridot", 32, 0, 32, true, null), // L248
                site("uvarovite", 32, 8, 40, true, null), // L249
                site("grossular", 32, 16, 48, true, null), // L250
                site("chromite", 8, 32, 64, true, null) // L251
            );
            case 261 -> List.of(
                site("bromargyrite", 8, 0, 32, true, null) // L262
            );
            case 264 -> List.of(
                site("gold", 12, 0, 32, true, null), // L265
                site("gold", 8, 33, 64, true, null, StoneLayerBiomeGroup.MESA) // L266
            );
            case 284 -> List.of(
                site("cassiterite", 16, 20, 80, true, null), // L285
                site("dioptase", 64, 24, 48, true, null, StoneLayerBiomeGroup.MOUNTAINS) // L286
            );
            case 288 -> List.of(
                site("cassiterite", 16, 20, 80, true, null), // L289
                site("stannite", 16, 38, 82, true, null), // L290
                site("kesterite", 16, 38, 82, true, null), // L291
                site("sphalerite", 8, 10, 30, true, null), // L292
                site("chalcopyrite", 8, 0, 20, true, null), // L293
                site("pyrite", 12, 0, 30, true, null) // L294
            );
            case 299 -> List.of(
                site("bone", 8, 30, 60, true, null) // L300
            );
            case 307 -> List.of(
                site("salt", 8, 40, 80, true, null) // L308
            );
            case 310 -> List.of(
                site("stibnite", 24, 10, 30, true, null), // L311
                site("galena", 8, 30, 120, true, null), // L312
                site("lead", 16, 50, 70, true, null) // L313
            );
            case 315 -> List.of(
                site("pyrite", 16, 0, 30, true, null), // L316
                site("arsenopyrite", 16, 0, 20, true, null), // L317
                site("galena", 8, 5, 25, true, null), // L318
                site("galena", 8, 80, 120, true, null), // L319
                site("wulfenite", 32, 30, 45, true, null), // L320
                site("powellite", 32, 35, 50, true, null), // L321
                site("molybdenite", 128, 30, 50, true, null), // L322
                site("tetrahedrite", 8, 40, 80, true, null), // L323
                site("copper", 16, 40, 80, true, null) // L324
            );
            case 326 -> List.of(
                site("scheelite", 64, 0, 16, true, null), // L327
                site("wolframite", 64, 0, 16, true, null), // L328
                site("ferberite", 64, 0, 16, true, null), // L329
                site("huebnerite", 64, 0, 16, true, null), // L330
                site("tungstate", 64, 0, 16, true, null), // L331
                site("yellow_limonite", 8, 16, 48, true, null), // L332
                site("brown_limonite", 8, 32, 64, true, null), // L333
                site("malachite", 12, 16, 64, true, null), // L334
                site("azurite", 24, 16, 64, true, null) // L335
            );
            case 344 -> List.of(
                site("cooperite", 32, 0, 16, true, null), // L345
                site("sperrylite", 32, 0, 16, true, null), // L346
                site("iridium", 64, 0, 8, true, null), // L347
                site("emerald", 64, 24, 48, true, null, StoneLayerBiomeGroup.MOUNTAINS), // L348
                site("aquamarine", 64, 8, 32, true, null, StoneLayerBiomeGroup.OCEAN_BEACH), // L349
                site("morganite", 64, 24, 48, true, null, StoneLayerBiomeGroup.JUNGLE), // L350
                site("heliodor", 64, 24, 48, true, null, StoneLayerBiomeGroup.DESERT), // L351
                site("goshenite", 64, 24, 48, true, null, StoneLayerBiomeGroup.FROZEN), // L352
                site("bixbite", 64, 24, 48, true, null, StoneLayerBiomeGroup.SAVANNA), // L353
                site("maxixe", 64, 24, 48, true, null, StoneLayerBiomeGroup.TAIGA) // L354
            );
            case 359 -> List.of(
                site("pitchblende", 32, 0, 18, true, null), // L360
                site("uraninite", 32, 0, 16, true, null), // L361
                site("tantalite", 64, 30, 40, true, null), // L362
                site("columbite", 64, 30, 40, true, null), // L363
                site("coltan", 16, 20, 50, true, null) // L364
            );
            case 373 -> List.of(
                site("blue_topaz", 64, 8, 32, true, null, StoneLayerBiomeGroup.OCEAN_BEACH), // L374
                site("topaz", 64, 24, 48, true, null, StoneLayerBiomeGroup.FROZEN) // L375
            );
            case 377 -> List.of(
                site("apatite", 8, 32, 64, true, null), // L378
                site("phosphate", 24, 36, 60, true, null), // L379
                site("phosphorite", 24, 40, 56, true, null), // L380
                site("red_phosphorus", 24, 44, 52, true, null) // L381
            );
            case 387 -> List.of(
                site("sapphire", 64, 24, 48, true, null, StoneLayerBiomeGroup.FROZEN), // L388
                site("green_sapphire", 64, 24, 48, true, null, StoneLayerBiomeGroup.JUNGLE), // L389
                site("yellow_sapphire", 64, 24, 48, true, null, StoneLayerBiomeGroup.MOUNTAINS), // L390
                site("orange_sapphire", 64, 24, 48, true, null, StoneLayerBiomeGroup.SAVANNA), // L391
                site("blue_sapphire", 64, 8, 32, true, null, StoneLayerBiomeGroup.OCEAN_BEACH), // L392
                site("purple_sapphire", 64, 24, 48, true, null, StoneLayerBiomeGroup.TAIGA), // L393
                site("ruby", 64, 24, 48, true, null, StoneLayerBiomeGroup.DESERT) // L394
            );
            case 396 -> List.of(
                site("garnierite", 8, 16, 48, true, null), // L397
                site("pentlandite", 8, 24, 56, true, null), // L398
                site("cobaltite", 8, 32, 64, true, null), // L399
                site("craponite", 64, 24, 48, true, null, StoneLayerBiomeGroup.JUNGLE), // L400
                site("amethyst", 64, 24, 48, true, null, StoneLayerBiomeGroup.TAIGA), // L401
                site("alexandrite", 64, 24, 48, true, null, StoneLayerBiomeGroup.JUNGLE) // L402
            );
            case 412 -> List.of(
                site("graphite", 8, 0, 64, true, null), // L413
                site("asbestos", 8, 0, 48, true, null) // L414
            );
            case 425 -> List.of(
                site("andradite", 32, 8, 40, true, null), // L426
                site("almandine", 32, 16, 48, true, null) // L427
            );
            case 431 -> List.of(
                site("spessartine", 32, 8, 40, true, null), // L432
                site("pyrope", 32, 16, 48, true, null) // L433
            );
            case 458 -> List.of(
                site("niter", 6, 40, 70, true, null, StoneLayerBiomeGroup.DESERT) // L459
            );
            case 461 -> List.of(
                site("niter", 6, 40, 70, true, null, StoneLayerBiomeGroup.DESERT) // L462
            );
            case 464 -> List.of(
                site("niter", 6, 40, 70, true, null, StoneLayerBiomeGroup.DESERT) // L465
            );
            case 472 -> List.of(
                site("certus_quartz", 16, 16, 48, true, null), // L473
                site("barite", 32, 0, 32, true, null) // L474
            );
            default -> List.of();
        };
    }

    private static StoneLayerOreSite site(String material, int divisor, int min, int max,
        boolean indicators, String explicitBlock, StoneLayerBiomeGroup... biomes) {
        return new StoneLayerOreSite(MaterialId.gt6Modern(material), divisor,
            Math.max(-60, min - 64), max - 64, Set.of(biomes), indicators,
            Optional.ofNullable(explicitBlock).map(NamespacedId::parse));
    }
}
