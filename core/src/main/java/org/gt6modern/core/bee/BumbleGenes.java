// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import java.util.random.RandomGenerator;

/**
 * Pure model of the 14 legacy bumblebee genes.
 *
 * <p>Behavioral port of {@code gregapi.item.bumble.IItemBumbleBee.Util} (pinned legacy
 * {@code 3703e403}): gene generation bounds, read-side clamping and the two-parent
 * inheritance with the day/night and inside/outside completeness fixes.</p>
 *
 * <p>Temperatures are Kelvin; humidity is the legacy {@code BiomeGenBase.rainfall}
 * scale (0..1).</p>
 */
public record BumbleGenes(
        float humidityMin,
        float humidityMax,
        long temperatureMin,
        long temperatureMax,
        int offspring,
        int workforce,
        int aggressiveness,
        int lifespan,
        boolean rainproof,
        boolean stormproof,
        boolean dayActive,
        boolean nightActive,
        boolean insideActive,
        boolean outsideActive) {

    private static final int OFFSPRING_MIN = 1;
    private static final int OFFSPRING_MAX = 64;
    private static final int WORKFORCE_MIN = 1;
    private static final int WORKFORCE_MAX = 10000;
    private static final int AGGRESSIVENESS_MIN = 100;
    private static final int AGGRESSIVENESS_MAX = 10000;
    private static final int LIFESPAN_MIN = 1200;
    private static final int LIFESPAN_MAX = 144000;

    public BumbleGenes {
        humidityMin = Math.max(0.0F, humidityMin);
        humidityMax = Math.max(0.01F, humidityMax);
        offspring = bind(offspring, OFFSPRING_MIN, OFFSPRING_MAX);
        workforce = bind(workforce, WORKFORCE_MIN, WORKFORCE_MAX);
        aggressiveness = bind(aggressiveness, AGGRESSIVENESS_MIN, AGGRESSIVENESS_MAX);
        lifespan = bind(lifespan, LIFESPAN_MIN, LIFESPAN_MAX);
    }

    /**
     * Random "outsider plains" genes: legacy {@code getBumbleGenes(Random)}.
     * Legacy plains rainfall is 0.5 and its environment temperature 300 K.
     */
    public static BumbleGenes randomOutsider(RandomGenerator random) {
        return generate(300, 0.5F, true, true, false, random);
    }

    /**
     * Environment-driven random genes: legacy
     * {@code getBumbleGenes(long, BiomeGenBase, boolean, boolean, boolean, Random)}.
     *
     * @param temperature environment temperature in Kelvin
     * @param rainfall    biome rainfall/humidity in 0..1
     * @param hasSky      whether the location sees the sky
     * @param day         whether it is currently day
     * @param night       whether it is currently night
     */
    public static BumbleGenes generate(long temperature, float rainfall, boolean hasSky,
            boolean day, boolean night, RandomGenerator random) {
        float humidityMin = rainfall - 0.10F - random.nextInt(41) / 100.0F;
        float humidityMax = rainfall + 0.10F + random.nextInt(41) / 100.0F;
        boolean dayActive = day || !night;
        boolean nightActive = night || !day;
        boolean insideActive;
        boolean outsideActive;
        boolean rainproof = false;
        boolean stormproof = false;
        if (hasSky) {
            insideActive = false;
            outsideActive = true;
            if (random.nextInt(10000) < rainfall * 10000) rainproof = true;
            if (random.nextInt(20000) < rainfall * 10000) stormproof = true;
        } else {
            insideActive = true;
            outsideActive = false;
        }
        return new BumbleGenes(
                humidityMin,
                humidityMax,
                temperature - 15 - random.nextInt(31),
                temperature + 15 + random.nextInt(31),
                1 + random.nextInt(4),
                1 + random.nextInt(10000),
                100 + random.nextInt(9901),
                1200 + random.nextInt(142801),
                rainproof,
                stormproof,
                dayActive,
                nightActive,
                insideActive,
                outsideActive);
    }

    /**
     * Two-parent inheritance: legacy {@code getBumbleGenes(ItemStack, ItemStack, Random)}.
     * Each gene is picked from a random parent; the night/inside picks are plain random
     * and the day/outside picks receive the legacy completeness fix so that the
     * "works nowhere" false/false cases cannot occur.
     */
    public static BumbleGenes inherit(BumbleGenes princess, BumbleGenes drone, RandomGenerator random) {
        boolean nightActive = pick(princess.nightActive, drone.nightActive, random);
        boolean dayActive = pick(princess.dayActive, drone.dayActive, random) || !nightActive;
        boolean insideActive = pick(princess.insideActive, drone.insideActive, random);
        boolean outsideActive = pick(princess.outsideActive, drone.outsideActive, random)
                || !insideActive;
        return new BumbleGenes(
                pick(princess.humidityMin, drone.humidityMin, random),
                pick(princess.humidityMax, drone.humidityMax, random),
                pick(princess.temperatureMin, drone.temperatureMin, random),
                pick(princess.temperatureMax, drone.temperatureMax, random),
                pick(princess.offspring, drone.offspring, random),
                pick(princess.workforce, drone.workforce, random),
                pick(princess.aggressiveness, drone.aggressiveness, random),
                pick(princess.lifespan, drone.lifespan, random),
                pick(princess.rainproof, drone.rainproof, random),
                pick(princess.stormproof, drone.stormproof, random),
                dayActive,
                nightActive,
                insideActive,
                outsideActive);
    }

    private static boolean pick(boolean a, boolean b, RandomGenerator random) {
        return random.nextBoolean() ? a : b;
    }

    private static float pick(float a, float b, RandomGenerator random) {
        return random.nextBoolean() ? a : b;
    }

    private static long pick(long a, long b, RandomGenerator random) {
        return random.nextBoolean() ? a : b;
    }

    private static int pick(int a, int b, RandomGenerator random) {
        return random.nextBoolean() ? a : b;
    }

    private static int bind(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /** Legacy temperature check: inclusive on both bounds ({@code UT.Code.inside}). */
    public boolean temperatureSuits(long temperature) {
        return temperatureMin <= temperature && temperature <= temperatureMax;
    }

    /** Legacy humidity check uses the exclusive-upper variant ({@code UT.Code.inside_}). */
    public boolean humiditySuits(float humidity) {
        return humidityMin <= humidity && humidity < humidityMax;
    }
}
