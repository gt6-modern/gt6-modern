// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.gt6modern.core.material.MaterialId;

/**
 * Bedrock-deposit condition of the Bedrock Mining Drill (legacy
 * {@code MultiTileEntityBedrockDrill.checkStructure2}, pinned 3703e403
 * L82-L119).
 *
 * <p><b>This is a drill-specific condition, not a generalisation of the
 * multiblock framework.</b> Legacy evaluates the deposit layer through the
 * same {@code checkStructure2} pass as the part cells, but the layer sits at
 * {@code (i, -5, j)} — five blocks below the controller and outside every
 * required part cell — so {@link MultiblockFormationCheck} (which only visits
 * {@code definition.parts()}) cannot express it. The drill's own machine
 * logic composes this result with the framework's formation result to decide
 * whether the machine may run.</p>
 *
 * <p>Legacy contract, cell by cell ({@code i}, {@code j} swept from -1 to 1,
 * {@code i} outer): a bedrock-ore floor block contributes its material
 * <b>twice</b>, a small bedrock-ore floor block contributes it <b>once</b>,
 * plain bedrock contributes nothing and is still valid, and any other block
 * makes the whole pass fail ({@code tBedrock = F}). Legacy's HBM Coltan/Oil
 * override ({@code tOverride}) has no modern counterpart and is deliberately
 * dropped.</p>
 *
 * <p>The five-block height gate of the same legacy method is evaluated here as
 * well, so the machine has one place to ask "is my deposit valid". Pinned
 * legacy used an absolute {@code yCoord < 5} in zero-floor coordinates; the
 * modern platform layer instead supplies
 * {@code controllerWorldY - minBuildHeight} to the unchanged {@code >= 5}
 * gate, while the nine sampled cells remain at {@code controllerWorldY - 5}.
 * A deposit of nine plain-bedrock cells is <b>valid with an empty material
 * list</b>: the machine then runs and produces only stone, exactly like legacy
 * {@code tBedrock && mList.isEmpty()}.</p>
 */
public final class BedrockDrillDeposit {
    /** Legacy {@code if (yCoord < 5) return F;}. */
    public static final int MIN_CONTROLLER_Y = 5;
    /** Legacy sweeps {@code i, j} over -1..1 for the 3x3 deposit layer. */
    public static final int CELL_COUNT = 9;
    /** Legacy adds a bedrock-ore material twice, a small one once. */
    public static final int LARGE_ORE_WEIGHT = 2;
    /** @see #LARGE_ORE_WEIGHT */
    public static final int SMALL_ORE_WEIGHT = 1;

    /** What the sampled world block is, as classified by the platform layer. */
    public enum Cell {
        /** Plain bedrock: valid, contributes no material. */
        PLAIN_BEDROCK,
        /** Legacy {@code BlocksGT.oreBedrock}; weighted {@value #LARGE_ORE_WEIGHT}. */
        LARGE_ORE,
        /** Legacy {@code BlocksGT.oreSmallBedrock}; weighted {@value #SMALL_ORE_WEIGHT}. */
        SMALL_ORE,
        /** Anything else: the deposit is invalid. */
        FOREIGN
    }

    /** One deposit cell; {@code material} is required for the two ore kinds. */
    public record Sample(Cell cell, MaterialId material) {
        public Sample {
            Objects.requireNonNull(cell, "cell");
            if (cell == Cell.LARGE_ORE || cell == Cell.SMALL_ORE) {
                Objects.requireNonNull(material, "material");
            }
        }

        public static Sample plainBedrock() {
            return new Sample(Cell.PLAIN_BEDROCK, null);
        }

        public static Sample foreign() {
            return new Sample(Cell.FOREIGN, null);
        }

        public static Sample largeOre(MaterialId material) {
            return new Sample(Cell.LARGE_ORE, material);
        }

        public static Sample smallOre(MaterialId material) {
            return new Sample(Cell.SMALL_ORE, material);
        }
    }

    /** Why a deposit is not mineable. */
    public enum Failure {
        /** Legacy {@code yCoord < 5}. */
        CONTROLLER_TOO_LOW,
        /** Legacy {@code !WD.bedrock(block)} on a non-ore cell. */
        FOREIGN_BLOCK
    }

    /**
     * @param valid          legacy {@code tBedrock}
     * @param materials      the weighted material list in legacy add order
     * @param failure        the first failure, or {@code null} when valid
     * @param offendingIndex cell index of a {@link Failure#FOREIGN_BLOCK}
     */
    public record Result(
        boolean valid,
        List<MaterialId> materials,
        Failure failure,
        int offendingIndex
    ) {
        public Result {
            materials = List.copyOf(materials);
            if (valid == (failure != null)) {
                throw new IllegalArgumentException(
                    "a deposit result is either valid or carries exactly one failure");
            }
        }

        public static Result valid(List<MaterialId> materials) {
            return new Result(true, materials, null, -1);
        }

        public static Result invalid(Failure failure, int offendingIndex) {
            return new Result(false, List.of(), failure, offendingIndex);
        }
    }

    private BedrockDrillDeposit() {
    }

    /**
     * Evaluates the 3x3 deposit layer in legacy sweep order.
     *
     * @param controllerY the controller's height above the dimension's minimum build
     *                    height, i.e. {@code controllerWorldY - minBuildHeight}; the
     *                    platform layer passes this to the unchanged {@code >= 5} gate,
     *                    whereas the sampled cells remain at {@code controllerWorldY - 5}.
     * @param cells       nine samples, {@code i} outer then {@code j}, each -1..1
     */
    public static Result evaluate(int controllerY, List<Sample> cells) {
        Objects.requireNonNull(cells, "cells");
        if (cells.size() != CELL_COUNT) {
            throw new IllegalArgumentException(
                "the bedrock deposit layer is 3x3, got " + cells.size() + " cells");
        }
        if (controllerY < MIN_CONTROLLER_Y) {
            return Result.invalid(Failure.CONTROLLER_TOO_LOW, -1);
        }
        List<MaterialId> materials = new ArrayList<>();
        for (int index = 0; index < cells.size(); index++) {
            Sample sample = Objects.requireNonNull(cells.get(index), "cells[" + index + "]");
            switch (sample.cell()) {
                case LARGE_ORE -> {
                    materials.add(sample.material());
                    materials.add(sample.material());
                }
                case SMALL_ORE -> materials.add(sample.material());
                case PLAIN_BEDROCK -> {
                    // Valid and weightless, exactly like legacy WD.bedrock.
                }
                case FOREIGN -> {
                    return Result.invalid(Failure.FOREIGN_BLOCK, index);
                }
            }
        }
        return Result.valid(materials);
    }

    /** Legacy cell index for a definition-space {@code (i, j)} pair. */
    public static int indexOf(int i, int j) {
        if (i < -1 || i > 1 || j < -1 || j > 1) {
            throw new IllegalArgumentException("deposit cell out of range: " + i + "," + j);
        }
        return (i + 1) * 3 + (j + 1);
    }
}
