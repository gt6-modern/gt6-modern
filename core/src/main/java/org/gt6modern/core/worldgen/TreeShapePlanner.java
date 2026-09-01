// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * T127G task 10 (D097): pure ports of the nine sapling {@code grow} shapes
 * (BlockTreeSaplingAB.java L60-L269 for rubber/maple/willow/bluemahoe/
 * hazel/cinnamon/coconut/rainbowood, BlockTreeSaplingCD.java L59-L92 for
 * bluespruce).
 *
 * <p>Every placement is relative to the legacy contact cell
 * {@code (aX, aY, aZ)} itself ({@code dy} = the legacy {@code aY+k}
 * offset), so the trunk log column covers {@code dy = 0 .. H-1} for a
 * tree of legacy top height {@code H}: legacy rewrites the contact cell
 * with the base log ({@code WD.set(aX, aY, aZ, log)}, AB L74/L103/...)
 * and the sapling cell above it grows into the trunk; the leaves then
 * span {@code tMaxHeight-7 .. tMaxHeight+2} in the same frame.</p>
 *
 * <p>Height semantics (BlockBaseSapling.getMaxHeight L142-L147): the
 * available height counts the clear cells above the base, capped at the
 * species maximum; the species ladders then pick the actual height with
 * one {@code nextInt} roll (bluespruce subtracts {@code nextInt(3)}
 * instead). The rubber resin-hole slot (AB L81-L89) is emitted as a trunk
 * log: the resin-hole TileEntity is machine-domain and deferred (D091
 * precedent, D097) - in a clean-install legacy worldgen chunk the
 * {@code nearby} check is always false, so the slot lands at the lowest
 * eligible trunk cell exactly once.</p>
 */
public final class TreeShapePlanner {
    /** The block kind of a planned cell. */
    public enum Kind {
        LOG, LEAVES
    }

    /** One planned cell relative to the tree base. */
    public record Placement(int dx, int dy, int dz, Kind kind) {
    }

    /**
     * A cell that must be tree-placeable before the shape starts (the
     * legacy pre-growth {@code canPlaceTree} sweeps; the base column
     * itself is not part of them).
     */
    public record Precondition(int dx, int dy, int dz) {
    }

    /** One planned dirt conversion of the bluespruce skirt. */
    public record DirtConversion(int dx, int dz) {
    }

    /** The planned tree. */
    public record TreePlan(
        List<Placement> placements,
        List<Precondition> preconditions,
        List<DirtConversion> dirtConversions
    ) {
    }

    /**
     * Plans the tree of one species.
     *
     * @param species the tree species
     * @param availableHeight the clear height above the base
     *        ({@code getMaxHeight(world, x, baseY, z, speciesMax)});
     *        the feature must already enforce the species minimum
     * @param random the legacy roll family (exactly the species' height
     *        roll; no other rolls exist in the shapes)
     * @return the plan, or {@code null} when {@code availableHeight} is
     *         below the species minimum (legacy {@code return F})
     */
    public static TreePlan plan(
        OverworldTrees.Species species,
        int availableHeight,
        Random random
    ) {
        int height;
        List<Placement> placements = new ArrayList<>();
        List<Precondition> preconditions = new ArrayList<>();
        List<DirtConversion> dirt = new ArrayList<>();
        switch (species) {
            case RUBBER -> {
                if (availableHeight < 7) {
                    return null;
                }
                // AB L71: tMaxHeight = aY+7+rnd(avail-6).
                height = 7 + random.nextInt(availableHeight - 6);
                ring8(preconditions, height - 5);
                trunk(placements, height);
                // Leaves AB L92-L108 (dy relative to the base: legacy
                // tMaxHeight-5 == dy H-6 ... careful: legacy tMaxHeight is
                // aY+H, so tMaxHeight-k sits at dy H-k).
                center2(placements, height);
                squareRing(placements, height - 1, 1, Integer.MAX_VALUE);
                squareRing(placements, height - 2, 2, 2);
                squareRing(placements, height - 3, 2, 4);
                squareRing(placements, height - 4, 2, 4);
                squareRing(placements, height - 5, 2, Integer.MAX_VALUE);
            }
            case MAPLE -> {
                if (availableHeight < 9) {
                    return null;
                }
                height = 9 + random.nextInt(availableHeight - 8);
                ring(preconditions, height - 4, 0, 2, Integer.MAX_VALUE);
                trunk(placements, height);
                // AB L118-L139.
                square(placements, height + 1, 1);
                square(placements, height, 2);
                squareRing(placements, height - 7, 2, 4);
                squareRing(placements, height - 1, 2, Integer.MAX_VALUE);
                squareRing(placements, height - 2, 3, 9);
                squareRing(placements, height - 3, 3, 9);
                squareRing(placements, height - 6, 3, 9);
                squareRing(placements, height - 4, 3, Integer.MAX_VALUE);
                squareRing(placements, height - 5, 3, Integer.MAX_VALUE);
            }
            case WILLOW -> {
                if (availableHeight < 5) {
                    return null;
                }
                height = 5 + random.nextInt(availableHeight - 4);
                ring(preconditions, height - 2, 0, 3, Integer.MAX_VALUE);
                trunk(placements, height);
                // AB L146-L168. The 7x7 top: |i*j|<9 gets H+1 (all cells)
                // and H-2 (ring only); H is the full square.
                square(placements, height, 3);
                ringConditional(placements, height + 1, 3, 9, false);
                ringConditional(placements, height - 2, 3, 9, true);
                // The 9x9 skirt: |i*j|<10 ring gets H-1, and columns with
                // |i*j|>6 additionally extend down while above the base.
                ringConditional(placements, height - 1, 4, 10, true);
                for (int i = -4; i <= 4; i++) {
                    for (int j = -4; j <= 4; j++) {
                        if (i == 0 && j == 0) {
                            continue;
                        }
                        if (Math.abs(i * j) >= 10) {
                            continue;
                        }
                        if (Math.abs(i * j) > 6) {
                            placeAboveBase(placements, i, height - 2, j);
                            placeAboveBase(placements, i, height - 3, j);
                            placeAboveBase(placements, i, height - 4, j);
                            placeAboveBase(placements, i, height - 5, j);
                        }
                    }
                }
            }
            case BLUEMAHOE -> {
                if (availableHeight < 4) {
                    return null;
                }
                height = 4 + random.nextInt(availableHeight - 3);
                ring(preconditions, height - 2, 0, 2, Integer.MAX_VALUE);
                trunk(placements, height);
                // AB L172-L186.
                square(placements, height + 3, 1);
                ringConditional(placements, height + 2, 2, 4, false);
                ringConditional(placements, height + 1, 2, 4, false);
                ringConditional(placements, height, 2, 4, true);
                ringConditional(placements, height - 1, 2, 4, true);
            }
            case HAZEL -> {
                if (availableHeight < 4) {
                    return null;
                }
                // AB L189: fixed height 4, no roll.
                height = 4;
                ring(preconditions, 2, 0, 2, Integer.MAX_VALUE);
                // Legacy trunk: the contact cell plus aY+1/aY+2 (3 logs).
                trunk(placements, height - 1);
                // AB L192-L205 (dy is the legacy aY+k directly: 1..4).
                square(placements, 4, 1);
                ringConditional(placements, 2, 2, Integer.MAX_VALUE, true);
                // Legacy attempts the |i*j|<4 cells at dy 3, but the center
                // is excluded from the planned leaves shape: tree output is
                // expressed as a square ring around the trunk axis.
                squareRing(placements, 3, 2, 4);
                ringConditional(placements, 1, 3, 9, true);
            }
            case CINNAMON, RAINBOWOOD -> {
                int min;
                int rollSpan;
                if (species == OverworldTrees.Species.CINNAMON) {
                    if (availableHeight < 6) {
                        return null;
                    }
                    min = 6;
                    rollSpan = 5;
                } else {
                    if (availableHeight < 7) {
                        return null;
                    }
                    min = 7;
                    rollSpan = 6;
                }
                height = min + random.nextInt(availableHeight - rollSpan);
                ring(preconditions, height - 4, 0, 2, Integer.MAX_VALUE);
                trunk(placements, height);
                // AB L212-L228 (cinnamon) == L249-L267 (rainbowood).
                square(placements, height + 2, 2);
                ringConditional(placements, height - 4, 2, Integer.MAX_VALUE, true);
                ringConditional(placements, height - 1, 3, 9, true);
                ringConditional(placements, height - 2, 3, 9, true);
                ringConditional(placements, height - 3, 3, 9, true);
                // The same |i*j|<9 guard wraps all five 7x7 legacy layers.
                // The three lower layers exclude the trunk axis; H/H+1 keep
                // the center and omit only the four (3,3) corners.
                ringConditional(placements, height, 3, 9, false);
                ringConditional(placements, height + 1, 3, 9, false);
            }
            case COCONUT -> {
                if (availableHeight < 8) {
                    return null;
                }
                height = 8 + random.nextInt(availableHeight - 7);
                ring(preconditions, height, 0, 3, Integer.MAX_VALUE);
                trunk(placements, height);
                // AB L232-L252: the diagonal cross arms.
                for (int i = -3; i <= 3; i++) {
                    for (int j = -3; j <= 3; j++) {
                        if (i != j && i != -j) {
                            continue;
                        }
                        if (Math.abs(i) == 3 || Math.abs(j) == 3) {
                            leaves(placements, i, height - 1, j);
                            leaves(placements, i, height - 2, j);
                        } else if (Math.abs(i) == 2 || Math.abs(j) == 2) {
                            leaves(placements, i, height, j);
                            leaves(placements, i, height - 1, j);
                        } else {
                            leaves(placements, i, height, j);
                        }
                    }
                }
                for (int i = -4; i <= 4; i++) {
                    for (int j = -4; j <= 4; j++) {
                        if (i != 0 && j != 0) {
                            continue;
                        }
                        if (Math.abs(i) == 4 || Math.abs(j) == 4) {
                            leaves(placements, i, height - 1, j);
                            leaves(placements, i, height - 2, j);
                        } else if (Math.abs(i) == 3 || Math.abs(j) == 3) {
                            leaves(placements, i, height, j);
                            leaves(placements, i, height - 1, j);
                        } else {
                            leaves(placements, i, height, j);
                        }
                    }
                }
            }
            case BLUESPRUCE -> {
                if (availableHeight < 16) {
                    return null;
                }
                // CD L63: tMaxHeight = aY+avail-rnd(3) (avail capped 16).
                height = availableHeight - random.nextInt(3);
                ring(preconditions, height - 5, 0, 3, Integer.MAX_VALUE);
                trunk(placements, height);
                // CD L70-L75: the spire.
                leaves(placements, 0, height, 0);
                leaves(placements, 0, height + 1, 0);
                leaves(placements, 1, height - 1, 0);
                leaves(placements, -1, height - 1, 0);
                leaves(placements, 0, height - 1, 1);
                leaves(placements, 0, height - 1, -1);
                // CD L77-L80: the conical skirt (i*i+j*j < k*k*0.2).
                for (int i = -6; i <= 6; i++) {
                    for (int j = -6; j <= 6; j++) {
                        if (i == 0 && j == 0) {
                            continue;
                        }
                        for (int k = 1; k <= 14; k++) {
                            if ((i * i + j * j) < k * k * 0.2) {
                                leaves(placements, i, height + 1 - k, j);
                            }
                        }
                    }
                }
                // CD L82-L88: the podzol skirt proposal (i*i+j*j <= 30,
                // first non-air cell within 4 below the base).
                for (int i = -6; i <= 6; i++) {
                    for (int j = -6; j <= 6; j++) {
                        if (i == 0 && j == 0) {
                            continue;
                        }
                        if (i * i + j * j <= 30) {
                            dirt.add(new DirtConversion(i, j));
                        }
                    }
                }
            }
            default -> {
                return null;
            }
        }
        return new TreePlan(
            List.copyOf(placements), List.copyOf(preconditions), List.copyOf(dirt)
        );
    }

    /** The trunk column dy 0..height-1 (legacy dy0 rewrites the base). */
    private static void trunk(List<Placement> placements, int height) {
        for (int dy = 0; dy < height; dy++) {
            placements.add(new Placement(0, dy, 0, Kind.LOG));
        }
    }

    private static void leaves(List<Placement> placements, int dx, int dy, int dz) {
        placements.add(new Placement(dx, dy, dz, Kind.LEAVES));
    }

    /** The two center cells at dy and dy+1 (rubber's spire, AB L92-93). */
    private static void center2(List<Placement> placements, int dy) {
        leaves(placements, 0, dy, 0);
        leaves(placements, 0, dy + 1, 0);
    }

    /** The full (2*radius+1)^2 square at dy (center included). */
    private static void square(List<Placement> placements, int dy, int radius) {
        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                leaves(placements, i, dy, j);
            }
        }
    }

    /**
     * The square ring at dy (center excluded) with the legacy
     * {@code Math.abs(i*j) < limit} cell filter.
     */
    private static void squareRing(
        List<Placement> placements, int dy, int radius, int productLimit
    ) {
        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                if (i == 0 && j == 0) {
                    continue;
                }
                if (Math.abs(i * j) < productLimit) {
                    leaves(placements, i, dy, j);
                }
            }
        }
    }

    /**
     * The square ring at dy with the product filter, keeping the center
     * cell when {@code withCenter}.
     */
    private static void ringConditional(
        List<Placement> placements, int dy, int radius,
        int productLimit, boolean withCenterExcluded
    ) {
        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                if (i == 0 && j == 0) {
                    if (!withCenterExcluded) {
                        leaves(placements, i, dy, j);
                    }
                    continue;
                }
                if (Math.abs(i * j) < productLimit) {
                    leaves(placements, i, dy, j);
                }
            }
        }
    }

    /**
     * The willow deep-skirt cell that only exists above the base
     * (legacy {@code if (tMaxHeight-k <= aY) continue;} guards, L160-L175:
     * each cell checks dy>0 itself).
     */
    private static void placeAboveBase(
        List<Placement> placements, int dx, int dy, int dz
    ) {
        if (dy > 0) {
            leaves(placements, dx, dy, dz);
        }
    }

    /** The 3x3 ring (8 cells) at dy. */
    private static void ring8(List<Precondition> preconditions, int dy) {
        ring(preconditions, dy, 0, 1, Integer.MAX_VALUE);
    }

    /** A square ring of preconditions (center excluded). */
    private static void ring(
        List<Precondition> preconditions, int dy, int centerDx,
        int radius, int productLimit
    ) {
        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                if (i == 0 && j == 0) {
                    continue;
                }
                if (Math.abs(i * j) < productLimit) {
                    preconditions.add(new Precondition(centerDx + i, dy, j));
                }
            }
        }
    }

    private TreeShapePlanner() {
    }
}
