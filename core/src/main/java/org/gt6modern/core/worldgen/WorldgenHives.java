// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import org.gt6modern.core.bee.BumbleComb;

/**
 * Pure habitat → hive-seed rules for wild bumblehive world generation.
 *
 * <p>Behavioral port of {@code gregtech.worldgen.WorldgenHives} (pinned legacy
 * {@code 3703e403}): the surface pass short-circuits a water host to the
 * light-blue water hive (legacy L155-156), then classifies the hive site by the
 * surrounding biome categories (in the exact legacy check order) and finally by
 * the host block under/next to the contact block; the fallback is the magical
 * purple hive so every land biome can host one. Each seed carries the legacy paint color
 * and the species id of the stocked bees (a {@code BumbleSpeciesCatalog} family
 * base id: 0 normal, 100 water, 200 magic, 300 nether, 400 end, 500 rock,
 * 600 jungle, 700 frozen, 800 shroom, 900 sandy).</p>
 *
 * <p>The underground cave pass always yields the light-gray rock hive (species 500),
 * the Nether pass the dark-red hive (species 300) and the End pass the cyan hive
 * (species 400), matching the legacy dimension branches.</p>
 */
public final class WorldgenHives {

    /** One worldgen hive site decision: legacy paint color + stocked species id. */
    public record HiveSeed(int color, int speciesId) {

        /** Legacy {@code bumbleProductStack} comb family for the stocked species. */
        public BumbleComb comb() {
            return BumbleComb.forFamily(speciesId / 100);
        }
    }

    /** Biome categories the surface pass consults, in legacy check order. */
    public enum HiveBiomeCategory {
        MAGICAL,
        VOLCANIC,
        END,
        NETHER,
        SHROOM,
        OCEAN_BEACH,
        LAKE,
        JUNGLE,
        FROZEN
    }

    /** Host-block kinds the surface pass consults, in legacy check order. */
    public enum HiveHost {
        WATER,
        MYCELIUM,
        RED_SAND,
        SAND,
        GRAVEL_OR_ROCK,
        GRASS,
        DIRT,
        OTHER
    }

    /** Legacy dye colors (pinned {@code gregapi.data.CS} {@code DYE_INT_*} values). */
    public static final int COLOR_BROWN = 0x604000;
    public static final int COLOR_GREEN = 0x00FF00;
    public static final int COLOR_YELLOW = 0xFFFF00;
    public static final int COLOR_LIGHT_GRAY = 0xC0C0C0;
    public static final int COLOR_LIGHT_BLUE = 0x8080FF;
    public static final int COLOR_PURPLE = 0x800080;
    public static final int COLOR_BLACK = 0x202020;
    public static final int COLOR_PINK = 0xFFC0C0;
    public static final int COLOR_WHITE = 0xFFFFFF;
    public static final int COLOR_RED = 0xFF0000;
    public static final int COLOR_NETHER = 0xAA0000;
    public static final int COLOR_END = 0x00AAAA;
    public static final int COLOR_GRASS = 0xFFDD99;

    /** Cave pass (enclosed stone pocket): light gray, species 500. */
    public static final HiveSeed CAVE = new HiveSeed(COLOR_LIGHT_GRAY, 500);
    /** Nether dimension branch: dark red, species 300. */
    public static final HiveSeed NETHER = new HiveSeed(COLOR_NETHER, 300);
    /** End dimension branch: cyan, species 400. */
    public static final HiveSeed END = new HiveSeed(COLOR_END, 400);
    /** Water host beside the surface contact (legacy {@code Blocks.water} branch): light blue, species 100. */
    public static final HiveSeed WATER = new HiveSeed(COLOR_LIGHT_BLUE, 100);

    private WorldgenHives() {
    }

    /**
     * Surface-pass classification. Biome categories win over the host block, in the
     * legacy {@code WorldgenHives} check order; unknown combinations fall back to the
     * purple magic hive (species 200), the legacy "magical Bumbles are the default".
     *
     * @param categories biome categories present at the site (order irrelevant)
     * @param host       classified host block at the site
     */
    public static HiveSeed resolveSurface(List<HiveBiomeCategory> categories, HiveHost host) {
        // Legacy L155-156: a water block beside/below the contact short-circuits to the
        // light-blue water hive before any biome category is consulted (lake/sea edges).
        if (host == HiveHost.WATER) return WATER;
        if (categories != null) {
            if (categories.contains(HiveBiomeCategory.MAGICAL)) return new HiveSeed(COLOR_PURPLE, 200);
            if (categories.contains(HiveBiomeCategory.VOLCANIC)) return new HiveSeed(COLOR_BLACK, 300);
            if (categories.contains(HiveBiomeCategory.END)) return END;
            if (categories.contains(HiveBiomeCategory.NETHER)) return NETHER;
            if (categories.contains(HiveBiomeCategory.SHROOM)) return new HiveSeed(COLOR_PINK, 800);
            if (categories.contains(HiveBiomeCategory.OCEAN_BEACH)
                || categories.contains(HiveBiomeCategory.LAKE)) {
                return new HiveSeed(COLOR_LIGHT_BLUE, 100);
            }
            if (categories.contains(HiveBiomeCategory.JUNGLE)) return new HiveSeed(COLOR_GREEN, 600);
            if (categories.contains(HiveBiomeCategory.FROZEN)) return new HiveSeed(COLOR_WHITE, 700);
        }
        return resolveHost(host);
    }

    /** Host-only classification tail of {@link #resolveSurface}. */
    public static HiveSeed resolveHost(HiveHost host) {
        return switch (host) {
            case WATER -> WATER; // short-circuited in resolveSurface; unreachable in the tail
            case MYCELIUM -> new HiveSeed(COLOR_PINK, 800);
            case RED_SAND -> new HiveSeed(COLOR_RED, 900);
            case SAND -> new HiveSeed(COLOR_YELLOW, 900);
            case GRAVEL_OR_ROCK -> new HiveSeed(COLOR_LIGHT_GRAY, 500);
            case GRASS -> new HiveSeed(COLOR_GRASS, 0);
            case DIRT -> new HiveSeed(COLOR_BROWN, 0);
            case OTHER -> new HiveSeed(COLOR_PURPLE, 200);
        };
    }

    /**
     * Comb stack count stocked at generation: legacy
     * {@code UT.Code.units(getWorkForce(genes), 10000, 10, T)} — at least one comb,
     * scaled linearly from the workforce gene.
     */
    public static int combCount(int workforce) {
        // UT.Code.units(workforce, 10000, 10, T) rounds UP; the floor variant
        // starved low-workforce queens of their legacy comb stack.
        return Math.max(1, (workforce * 10 + 9999) / 10000);
    }
}
