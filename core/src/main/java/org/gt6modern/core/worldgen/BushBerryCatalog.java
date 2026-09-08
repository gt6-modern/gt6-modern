// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;

/** CS.BushesGT plus MultiItemFood's eight owned berry registrations at 3703e403. */
public final class BushBerryCatalog {
    public record Berry(String id, String itemId, String cropTag, int bush, int bloom, int immature, int mature) { }
    public static final List<Berry> ENTRIES = List.of(
        new Berry("string", "minecraft:string", "", 0x22cc22, 0x33cc33, 0x44cc44, 0xeeeeee),
        food("blueberry", 110, "crop_blueberry", 0x22ff22, 0xffcccc, 0x6666dd, 0x0000ff),
        food("candleberry", 130, "crop_candleberry", 0x44ff44, 0xccffcc, 0xaaffaa, 0xccffcc),
        food("cranberry", 140, "crop_cranberry", 0x00dd00, 0xffcccc, 0x66ff66, 0xff0000),
        food("currants_black", 150, "crop_currants_black", 0x33ff33, 0xaaaaaa, 0x66ff66, 0x111111),
        food("currants_white", 160, "crop_currants_white", 0x33ff33, 0xaaaaaa, 0x66ff66, 0xeeeedd),
        food("currants_red", 170, "crop_currants_red", 0x33ff33, 0xaaaaaa, 0x66ff66, 0xee0000),
        food("blackberry", 180, "crop_blackberry", 0x11ff11, 0xffcccc, 0x663333, 0x331111),
        food("raspberry", 190, "crop_raspberry", 0x11ff11, 0xffcccc, 0x664444, 0xffaaaa)
    );
    public static Berry at(long seed, int x, int z) {
        return ENTRIES.get(new StoneLayerNoise(seed).index(x / 2, 300, z / 2, ENTRIES.size()));
    }
    public static Berry named(String id) {
        return ENTRIES.stream().filter(berry -> berry.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("unknown bush berry: " + id));
    }
    private static Berry food(String name, int item, String tag, int bush, int bloom, int immature, int mature) {
        return new Berry(name, "gt6modern:standalone_multi_item_food_" + item, tag, bush, bloom, immature, mature);
    }
    private BushBerryCatalog() { }
}
