// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.material.MaterialId;

/**
 * Pure run economy of the Bedrock Mining Drill (legacy
 * {@code MultiTileEntityBedrockDrill}, pinned 3703e403).
 *
 * <p><b>Authority (legacy L149-L251, L274-L293):</b></p>
 * <ul>
 *   <li>Every server tick: when the single output slot holds an item it is
 *       first moved into the adjacent inventory <b>above</b> the controller
 *       ({@code ST.move(delegator(SIDE_TOP), getAdjacentInventory(SIDE_TOP))}).</li>
 *   <li>One extraction runs when, in this order, stored energy is at least
 *       {@value #ENERGY_PER_RUN}, the output slot is empty, the structure is
 *       valid and the lubricant tank can pay {@value #LUBRICANT_PER_RUN} mB
 *       <b>all-or-nothing</b> ({@code mTank.drainAll(100)}). Energy and
 *       lubricant are spent <b>before</b> anything is produced, so an
 *       extraction that rolls no ore still pays.</li>
 *   <li>Then, in this exact order: a 1/{@value #STONE_REROLL_DENOMINATOR}
 *       reroll of the remembered stone type, {@code tSelector =
 *       rng({@value #SELECTOR_BOUND})}; {@code tSelector < |mList|} produces the
 *       sampled material, otherwise the stone branch runs. A
 *       1/{@value #BYPRODUCT_DENOMINATOR} roll substitutes the material's
 *       byproduct, and Hexorium is split over
 *       {@value #HEXORIUM_BOUND} outcomes (10 white / 7 black / 1 each red,
 *       green, blue) before the output is built.</li>
 *   <li>The stone branch has its own 1/{@value #BEDROCK_DUST_DENOMINATOR}
 *       bedrock-dust roll first, then emits the remembered stone type.</li>
 * </ul>
 *
 * <p>The machine is a single-item machine: {@code tSelector >= |mList|} means
 * "no output this tick", never "no cost". The legacy per-dimension host block
 * table (Netherrack / Twilight Forest / Erebus / Atum / Betweenlands) has no
 * modern counterpart beyond the stone palette carried by {@link Spec}, and the
 * legacy {@code oreBroken*} blocks are replaced by the sampled material's
 * modern {@code ore} form (`gt6modern:form_ore` + the material component),
 * not the subset-only {@code ore_raw} form (D156).</p>
 */
public final class BedrockDrillRunState {
    /** Legacy {@code mEnergy >= 32768}. */
    public static final long ENERGY_PER_RUN = 32768L;
    /** Legacy {@code getEnergyCapacity} / the {@code mEnergy > 40000} injection guard. */
    public static final long ENERGY_CAPACITY = 40000L;
    /** Legacy {@code mTank.drainAll(100)}. */
    public static final int LUBRICANT_PER_RUN = 100;
    /** Legacy {@code rng(128)}. */
    public static final int SELECTOR_BOUND = 128;
    /** Legacy {@code rng(32) == 0} byproduct substitution. */
    public static final int BYPRODUCT_DENOMINATOR = 32;
    /** Legacy {@code rng(1000) == 0} stone-type reroll. */
    public static final int STONE_REROLL_DENOMINATOR = 1000;
    /** Legacy {@code rng(1000) == 0} bedrock dust in the stone branch. */
    public static final int BEDROCK_DUST_DENOMINATOR = 1000;
    /** Legacy {@code rng(20)} Hexorium colour split. */
    public static final int HEXORIUM_BOUND = 20;

    /** Legacy stone-type table entry, reduced to the modern vanilla surfaces. */
    public enum StoneKind {
        COBBLESTONE,
        COBBLED_DEEPSLATE,
        NETHERRACK
    }

    /** The modern Overworld stone palette (legacy {@code BlocksGT.stones[]}). */
    public static final List<StoneKind> OVERWORLD_STONES =
        List.of(StoneKind.COBBLESTONE, StoneKind.COBBLED_DEEPSLATE);
    /** The modern Nether palette (legacy emits Netherrack in that dimension). */
    public static final List<StoneKind> NETHER_STONES = List.of(StoneKind.NETHERRACK);

    /** What one extraction produced. */
    public enum OutputForm {
        /** The sampled deposit material (legacy {@code oreBroken*} block). */
        ORE,
        /** Legacy {@code rng(32) == 0} byproduct substitution. */
        BYPRODUCT,
        /** Legacy stone branch, the remembered stone type. */
        STONE,
        /** Legacy 1/1000 bedrock dust in the stone branch. */
        BEDROCK_DUST
    }

    /** One extracted item; {@code stone} is only set for {@link OutputForm#STONE}. */
    public record Output(OutputForm form, MaterialId material, StoneKind stone) {
        public Output {
            Objects.requireNonNull(form, "form");
            if (form == OutputForm.STONE) {
                Objects.requireNonNull(stone, "stone");
            } else {
                Objects.requireNonNull(material, "material");
            }
        }

        public static Output ore(MaterialId material) {
            return new Output(OutputForm.ORE, material, null);
        }

        public static Output byproduct(MaterialId material) {
            return new Output(OutputForm.BYPRODUCT, material, null);
        }

        public static Output stone(StoneKind kind) {
            return new Output(OutputForm.STONE, null, kind);
        }

        public static Output bedrockDust(MaterialId material) {
            return new Output(OutputForm.BEDROCK_DUST, material, null);
        }
    }

    /** Persisted machine state: the legacy {@code mEnergy}, tank and {@code mType}. */
    public record Snapshot(long energy, int lubricant, int stoneType) {
        public Snapshot {
            if (energy < 0) {
                throw new IllegalArgumentException("stored energy must not be negative");
            }
            if (lubricant < 0) {
                throw new IllegalArgumentException("lubricant must not be negative");
            }
            if (stoneType < 0) {
                throw new IllegalArgumentException("stone type must not be negative");
            }
        }

        public static Snapshot empty(int stoneType) {
            return new Snapshot(0L, 0, stoneType);
        }

        public Snapshot withEnergy(long newEnergy) {
            return new Snapshot(newEnergy, lubricant, stoneType);
        }

        public Snapshot withLubricant(int newLubricant) {
            return new Snapshot(energy, newLubricant, stoneType);
        }

        public Snapshot withStoneType(int newStoneType) {
            return new Snapshot(energy, lubricant, newStoneType);
        }
    }

    /** Outcome of one tick; {@code state} is the state the platform must persist. */
    public record Result(
        Snapshot state,
        boolean autoOutputRequested,
        boolean ran,
        Optional<Output> output
    ) {
        public Result {
            Objects.requireNonNull(state, "state");
            output = Objects.requireNonNull(output, "output");
        }
    }

    @FunctionalInterface
    public interface RollSource {
        int nextInt(int bound);
    }

    /** Legacy {@code mByProducts}; the platform supplies the reviewed profiles. */
    @FunctionalInterface
    public interface ByproductSource {
        ByproductSource NONE = material -> List.of();

        List<MaterialId> byproductsOf(MaterialId material);
    }

    /** Legacy {@code ANY.Hexorium} colour split; disabled when no variants exist. */
    public interface HexoriumSplit {
        HexoriumSplit NONE = new HexoriumSplit() {
            @Override
            public boolean isHexorium(MaterialId material) {
                return false;
            }

            @Override
            public MaterialId split(int roll) {
                throw new IllegalStateException("no Hexorium variants are registered");
            }
        };

        boolean isHexorium(MaterialId material);

        /** @param roll legacy {@code rng(20)}: 10 white, 7 black, 1 each red/green/blue */
        MaterialId split(int roll);
    }

    /**
     * Per-machine constants; the legacy values are the defaults so the platform
     * only overrides what the modern port changes (stone palette, bedrock dust).
     */
    public record Spec(
        List<StoneKind> stonePalette,
        Optional<MaterialId> bedrockDust,
        int selectorBound,
        int byproductDenominator,
        int stoneRerollDenominator,
        int bedrockDustDenominator
    ) {
        public Spec {
            Objects.requireNonNull(stonePalette, "stonePalette");
            Objects.requireNonNull(bedrockDust, "bedrockDust");
            if (stonePalette.isEmpty()) {
                throw new IllegalArgumentException("stone palette must not be empty");
            }
            stonePalette = List.copyOf(stonePalette);
            if (selectorBound <= 0 || byproductDenominator <= 0
                || stoneRerollDenominator <= 0 || bedrockDustDenominator <= 0) {
                throw new IllegalArgumentException("roll bounds must be positive");
            }
        }

        public static Spec forDimension(
            List<StoneKind> stonePalette,
            Optional<MaterialId> bedrockDust
        ) {
            return new Spec(stonePalette, bedrockDust, SELECTOR_BOUND,
                BYPRODUCT_DENOMINATOR, STONE_REROLL_DENOMINATOR, BEDROCK_DUST_DENOMINATOR);
        }
    }

    private BedrockDrillRunState() {
    }

    /** True while the legacy {@code getStateRunningPossible()} condition holds. */
    public static boolean runningPossible(
        Snapshot state, boolean structureFormed, Spec spec
    ) {
        return structureFormed && state.lubricant() >= LUBRICANT_PER_RUN;
    }

    /**
     * One server tick of the drill.
     *
     * <p>The platform performs the upward item move when
     * {@link Result#autoOutputRequested()} is set; legacy moves first and then
     * re-evaluates the empty slot in the same tick, so a caller that moved an
     * item may call this again with {@code outputSlotOccupied = false} in the
     * same tick.</p>
     *
     * @param depositMaterials the weighted list from {@link BedrockDrillDeposit}
     */
    public static Result tick(
        List<MaterialId> depositMaterials,
        Spec spec,
        Snapshot state,
        boolean outputSlotOccupied,
        boolean structureFormed,
        RollSource random,
        ByproductSource byproducts,
        HexoriumSplit hexorium
    ) {
        Objects.requireNonNull(depositMaterials, "depositMaterials");
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(byproducts, "byproducts");
        Objects.requireNonNull(hexorium, "hexorium");
        boolean autoOutput = outputSlotOccupied;
        if (outputSlotOccupied
            || !structureFormed
            || state.energy() < ENERGY_PER_RUN
            || state.lubricant() < LUBRICANT_PER_RUN) {
            return new Result(state, autoOutput, false, Optional.empty());
        }

        // Legacy L156-L157: both resources are spent before the rolls.
        long energy = state.energy() - ENERGY_PER_RUN;
        int lubricant = state.lubricant() - LUBRICANT_PER_RUN;
        int stoneType = state.stoneType();
        if (random.nextInt(spec.stoneRerollDenominator()) == 0) {
            stoneType = random.nextInt(spec.stonePalette().size());
        }
        int selector = random.nextInt(spec.selectorBound());
        Optional<Output> output = Optional.empty();
        if (selector < depositMaterials.size()) {
            MaterialId material = depositMaterials.get(selector);
            if (random.nextInt(spec.byproductDenominator()) == 0) {
                List<MaterialId> byproductList = byproducts.byproductsOf(material);
                if (!byproductList.isEmpty()) {
                    material = byproductList.get(random.nextInt(byproductList.size()));
                    output = Optional.of(Output.byproduct(material));
                } else {
                    output = Optional.of(Output.ore(material));
                }
            } else {
                output = Optional.of(Output.ore(material));
            }
            if (output.isPresent() && hexorium.isHexorium(output.get().material())) {
                MaterialId variant = hexorium.split(random.nextInt(HEXORIUM_BOUND));
                OutputForm form = output.get().form();
                output = Optional.of(form == OutputForm.BYPRODUCT
                    ? Output.byproduct(variant)
                    : Output.ore(variant));
            }
        } else {
            // Legacy L203-L247: the stone branch, with its own bedrock-dust roll.
            if (random.nextInt(spec.bedrockDustDenominator()) == 0) {
                output = spec.bedrockDust().map(Output::bedrockDust);
            } else {
                output = Optional.of(Output.stone(
                    spec.stonePalette().get(stoneType % spec.stonePalette().size())));
            }
        }
        Snapshot next = new Snapshot(energy, lubricant, stoneType);
        return new Result(next, autoOutput, true, output);
    }
}
