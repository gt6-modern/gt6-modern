// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * T127G task 10 (D097): pure planner for the legacy ground-log formations
 * (WorldgenLogDry/Rotten/Mossy/Frozen.java, each {@code tryPlaceStuff}).
 *
 * <p>All four variants share the three {@code nextInt(3)} axis cases: a
 * vertical 4-cell pillar around the base (with an optional 5th below and
 * above), an X-axis row one above the base (optional 5th on either end)
 * and a Z-axis row the same. Variant differences:</p>
 *
 * <ul>
 * <li>rotten: the vertical case replaces the plain optional top cell with
 *     the water-surface ladder (WorldgenLogRotten L66-L70:
 *     {@code aY < tY || nextBoolean() -> aY+3},
 *     {@code aY < tY-1 -> aY+4}, {@code aY < tY-2 && nextBoolean() ->
 *     aY+5}, short-circuited exactly like the legacy disjunctions);</li>
 * <li>mossy: the horizontal cases roll one boolean per candidate mushroom
 *     on top of the three center row cells (LogMossy L88-L90/L95-L97; the
 *     Harvestcraft mushroom-garden third branch is mod-sliced off, D097,
 *     so the mushroom type stays the vanilla red/brown coin of the
 *     feature);</li>
 * <li>dry/frozen: the plain shape (frozen additionally requires a snow
 *     layer above the contact, a gate handled by the feature).</li>
 * </ul>
 *
 * <p>The base Y is the contact Y, except for the rotten water-surface case
 * where the feature already decremented it (legacy {@code aY--} when the
 * contact cell is water, L60).</p>
 */
public final class GroundLogShape {
    /** The rotation axis of a log cell. */
    public enum Axis {
        Y, X, Z
    }

    /** One planned cell relative to the base position (aX, aY, aZ). */
    public record Placement(int dx, int dy, int dz, Axis axis) {
    }

    /** One planned mushroom above a log cell (mossy only). */
    public record Mushroom(int dx, int dy, int dz) {
    }

    /** The planned formation of one placement roll. */
    public record Formation(List<Placement> logs, List<Mushroom> mushrooms) {
    }

    /**
     * Plans the formation of one roll.
     *
     * @param variant the ground-log variant
     * @param random the legacy roll family, consumed in exact legacy order
     * @param baseY the base Y (the contact Y, already decremented for the
     *        rotten water-surface case)
     * @param waterLevel the sea level (only the rotten ladder reads it)
     * @return the formation (never empty)
     */
    public static Formation plan(
        OverworldGroundLogs.Variant variant,
        Random random,
        int baseY,
        int waterLevel
    ) {
        List<Placement> logs = new ArrayList<>();
        List<Mushroom> mushrooms = new ArrayList<>();
        int axisCase = random.nextInt(3);
        switch (axisCase) {
            case 0 -> {
                // Legacy case 0: vertical pillar (aY-1..aY+3).
                if (random.nextBoolean()) {
                    logs.add(new Placement(0, -1, 0, Axis.Y));
                }
                logs.add(new Placement(0, 0, 0, Axis.Y));
                logs.add(new Placement(0, 1, 0, Axis.Y));
                logs.add(new Placement(0, 2, 0, Axis.Y));
                if (variant == OverworldGroundLogs.Variant.ROTTEN) {
                    // L66-L70 (short-circuit order preserved).
                    if (baseY < waterLevel || random.nextBoolean()) {
                        logs.add(new Placement(0, 3, 0, Axis.Y));
                    }
                    if (baseY < waterLevel - 1) {
                        logs.add(new Placement(0, 4, 0, Axis.Y));
                    }
                    if (baseY < waterLevel - 2 && random.nextBoolean()) {
                        logs.add(new Placement(0, 5, 0, Axis.Y));
                    }
                } else if (random.nextBoolean()) {
                    logs.add(new Placement(0, 3, 0, Axis.Y));
                }
            }
            case 1 -> {
                // Legacy case 1: X-axis row at aY+1.
                if (random.nextBoolean()) {
                    logs.add(new Placement(-2, 1, 0, Axis.X));
                }
                logs.add(new Placement(-1, 1, 0, Axis.X));
                logs.add(new Placement(0, 1, 0, Axis.X));
                logs.add(new Placement(1, 1, 0, Axis.X));
                if (random.nextBoolean()) {
                    logs.add(new Placement(2, 1, 0, Axis.X));
                }
                if (variant == OverworldGroundLogs.Variant.MOSSY) {
                    rollMushroom(mushrooms, random, -1);
                    rollMushroom(mushrooms, random, 0);
                    rollMushroom(mushrooms, random, 1);
                }
            }
            default -> {
                // Legacy case 2: Z-axis row at aY+1.
                if (random.nextBoolean()) {
                    logs.add(new Placement(0, 1, -2, Axis.Z));
                }
                logs.add(new Placement(0, 1, -1, Axis.Z));
                logs.add(new Placement(0, 1, 0, Axis.Z));
                logs.add(new Placement(0, 1, 1, Axis.Z));
                if (random.nextBoolean()) {
                    logs.add(new Placement(0, 1, 2, Axis.Z));
                }
                if (variant == OverworldGroundLogs.Variant.MOSSY) {
                    rollMushroomZ(mushrooms, random, -1);
                    rollMushroomZ(mushrooms, random, 0);
                    rollMushroomZ(mushrooms, random, 1);
                }
            }
        }
        return new Formation(List.copyOf(logs), List.copyOf(mushrooms));
    }

    /** Legacy L88-L90: {@code aY+2} mushrooms over the X-row center. */
    private static void rollMushroom(
        List<Mushroom> mushrooms, Random random, int dx
    ) {
        if (random.nextBoolean()) {
            mushrooms.add(new Mushroom(dx, 2, 0));
        }
    }

    /** Legacy L95-L97: {@code aY+2} mushrooms over the Z-row center. */
    private static void rollMushroomZ(
        List<Mushroom> mushrooms, Random random, int dz
    ) {
        if (random.nextBoolean()) {
            mushrooms.add(new Mushroom(0, 2, dz));
        }
    }

    private GroundLogShape() {
    }
}
