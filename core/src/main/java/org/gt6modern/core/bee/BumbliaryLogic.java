// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Pure per-tick Bumbliary state machine: automatic bee processing (princess + drone
 * breeding, queen lifespan, offspring generation, death products, combs and swarm
 * stings).
 *
 * <p>Behavioral port of {@code gregtech.tileentity.tools.MultiTileEntityBumbliary} and
 * its {@code ...Advanced} twin (pinned legacy {@code 3703e403}). The Advanced variant
 * differs exactly where the legacy twin differs: a 2-block sting scan range instead of
 * 4, the product-chance roll denominator 20000 instead of 10000, the produce scan distance
 * 1 instead of 3, an anger cooldown of 1200 instead of 6000 and a floor (not a reset)
 * of the breeding countdown.</p>
 *
 * <p>The world block scan ({@code bumbleCanProduce}) crosses the platform boundary and
 * is passed in through {@link ProduceCheck}; everything else is decided here.</p>
 */
public final class BumbliaryLogic {

    /** One swarm-sting event emitted by a tick; the platform damages nearby entities. */
    public record Sting(int beeMeta, int range) {
    }

    /** Platform-side {@code bumbleCanProduce} ({@code distance}: legacy scan radius). */
    public interface ProduceCheck {
        boolean canProduce(int distance);
    }

    public static final long ANGER_COOLDOWN_BASIC = 6000;
    public static final long ANGER_COOLDOWN_ADVANCED = 1200;
    public static final int STING_RANGE_BASIC = 4;
    public static final int STING_RANGE_ADVANCED = 2;
    public static final int PRODUCE_DISTANCE_BASIC = 3;
    public static final int PRODUCE_DISTANCE_ADVANCED = 1;

    private BumbliaryLogic() {
    }

    /** Ticks the machine once; returns the sting events emitted this tick. */
    public static List<Sting> tick(
        BumbliaryState state,
        BumbliaryEnvironment env,
        boolean advanced,
        ProduceCheck produce,
        RandomGenerator rng
    ) {
        List<Sting> stings = new ArrayList<>(0);
        state.setEndedQueen(false);
        BumbliaryInventory inv = state.inventory();
        BumbleBee royal = inv.royal();
        if (royal == null || royal.isDead()) {
            state.setLife(0);
            state.offSpring().clear();
            state.setBreedingCountDown(advanced
                ? Math.max(state.breedingCountDown(), 1200) : 1200);
            return stings;
        }
        if (state.life() > 0 && royal.isQueen()) {
            tickQueen(state, env, advanced, produce, rng, stings);
        } else {
            state.setLife(0);
            state.offSpring().clear();
            if (royal.isPrincess()) {
                tickPrincess(state, env, advanced, rng);
            } else {
                state.setBreedingCountDown(advanced
                    ? Math.max(state.breedingCountDown(), 1200) : 1200);
            }
        }
        return stings;
    }

    /** Legacy queen branch ({@code mLife > 0 && bumbleType % 5 == 2}). */
    private static void tickQueen(
        BumbliaryState state,
        BumbliaryEnvironment env,
        boolean advanced,
        ProduceCheck produce,
        RandomGenerator rng,
        List<Sting> stings
    ) {
        BumbliaryInventory inv = state.inventory();
        BumbleBee royal = inv.royal();
        if (advanced) {
            state.setBreedingCountDown(Math.max(state.breedingCountDown(), 1200));
        } else {
            state.setBreedingCountDown(1200);
        }
        if (!checkEnvironment(royal.genes(), env)) {
            // Hostile environment kills the queen immediately.
            inv.setRoyal(null);
            inv.insertDead(royal.kill(), 1);
            return;
        }
        state.setLife(state.life() - 1);
        if (state.life() <= 0) {
            state.setEndedQueen(true);
            endQueenLife(state, env);
            return;
        }
        int meta = royal.meta();
        // Legacy L168: the workforce gate is rng(10000) for both tiers; only the
        // product chance (L171) uses the advanced 20000 denominator.
        int productChanceDenominator = advanced ? 20000 : 10000;
        if (state.life() % 300 == 150
            && rng.nextInt(10000) < royal.genes().aggressiveness()) {
            stings.add(new Sting(meta, advanced ? STING_RANGE_ADVANCED : STING_RANGE_BASIC));
        }
        if (state.life() % 1200 == 600
            && rng.nextInt(10000) < royal.genes().workforce()
            && checkWork(env, royal.genes())
            && produce.canProduce(advanced ? PRODUCE_DISTANCE_ADVANCED : PRODUCE_DISTANCE_BASIC)) {
            // Legacy bumbleProductCount is always 1; its per-product canProduct scan
            // targets the same block family as canProduce and is folded into it.
            if (rng.nextInt(productChanceDenominator) < BumbleBreeding.productChance(meta)) {
                inv.insertComb(BumbleComb.forMeta(meta), 1);
            }
        }
    }

    /** Legacy end-of-life branch: everything dies, offspring are placed, a princess is crowned. */
    private static void endQueenLife(BumbliaryState state, BumbliaryEnvironment env) {
        BumbliaryInventory inv = state.inventory();
        BumbleBee royal = inv.royal();
        // Legacy slotKill clears whatever sits in the dead slots first.
        for (int i = 0; i < inv.deadSlots().size(); i++) {
            BumbliaryInventory.clearSlot(inv.deadSlots(), i);
        }
        inv.setRoyal(null);
        inv.insertDead(royal.kill(), 1);
        for (int i = 0; i < inv.droneSlots().size(); i++) {
            var stack = inv.droneSlots().get(i);
            if (stack != null) {
                inv.insertDead(stack.bee().kill(), stack.count());
                BumbliaryInventory.clearSlot(inv.droneSlots(), i);
            }
        }
        for (BumbleBee offspring : state.offSpring()) {
            if (!checkEnvironment(offspring.genes(), env)) {
                inv.insertDead(offspring.kill(), 1);
                continue;
            }
            // The dedicated drone slot is drone-only (legacy isItemValidForSlotGUI);
            // a princess must land in the general drone slots or the promotion
            // scan below can never crown her and the colony stalls.
            boolean placed = offspring.isPrincess()
                ? insertInto(inv.droneSlots(), offspring, 1)
                : insertInto(inv.dedicatedDrone(), offspring, 1)
                    || insertInto(inv.droneSlots(), offspring, 1);
            // Legacy L137-L141: an offspring that fits nowhere dies into a dead slot.
            if (!placed) {
                inv.insertDead(offspring.kill(), 1);
            }
        }
        state.offSpring().clear();
        // Promote the most aggressive princess waiting in the drone slots.
        int best = -1;
        for (int i = 0; i < inv.droneSlots().size(); i++) {
            var stack = inv.droneSlots().get(i);
            if (stack == null || !stack.bee().isPrincess()) continue;
            if (best < 0 || stack.bee().genes().aggressiveness()
                > inv.droneSlots().get(best).bee().genes().aggressiveness()) {
                best = i;
            }
        }
        if (best >= 0) {
            inv.setRoyal(inv.droneSlots().get(best).bee());
            BumbliaryInventory.decrement(inv.droneSlots(), best, 1);
        }
    }

    /** Legacy princess branch: breeding countdown into offspring generation. */
    private static void tickPrincess(BumbliaryState state, BumbliaryEnvironment env,
        boolean advanced, RandomGenerator rng) {
        BumbliaryInventory inv = state.inventory();
        if (state.breedingCountDown() - 1 > 0) {
            state.setBreedingCountDown(state.breedingCountDown() - 1);
            return;
        }
        state.setBreedingCountDown(600);
        BumbleBee royal = inv.royal();
        int dedicatedIndex = indexIn(inv.dedicatedDrone());
        BumbleBee drone = dedicatedIndex >= 0 && inv.dedicatedDrone().get(dedicatedIndex).bee().isDrone()
            ? inv.dedicatedDrone().get(dedicatedIndex).bee() : null;
        int generalIndex = -1;
        if (drone == null) {
            for (int i = 0; i < inv.droneSlots().size(); i++) {
                var stack = inv.droneSlots().get(i);
                if (stack != null && stack.bee().isDrone()) {
                    drone = stack.bee();
                    generalIndex = i;
                    if (royal.sameSpecies(stack.bee())) break;
                }
            }
        }
        if (drone == null) {
            return;
        }
        state.setBreedingCountDown(1200);
        int princessCount = 1 + rng.nextInt(5) / 2;
        List<BumbleBee> offSpring = state.offSpring();
        offSpring.clear();
        for (int i = 0; i < royal.genes().offspring() + princessCount; i++) {
            offSpring.add(generateOffspring(royal, drone, i < princessCount, rng));
        }
        state.setLife(royal.genes().lifespan());
        int loss = dedicatedIndex >= 0 && inv.dedicatedDrone().get(dedicatedIndex).count() > 1 ? 2 : 1;
        if (dedicatedIndex >= 0) {
            BumbleBee consumed = inv.dedicatedDrone().get(dedicatedIndex).bee();
            inv.insertDead(consumed.kill(), loss);
            BumbliaryInventory.decrement(inv.dedicatedDrone(), dedicatedIndex, loss);
        } else {
            BumbleBee consumed = inv.droneSlots().get(generalIndex).bee();
            inv.insertDead(consumed.kill(), loss);
            BumbliaryInventory.decrement(inv.droneSlots(), generalIndex, loss);
        }
        inv.setRoyal(royal.crown());
        // Legacy kills every non-drone (princess/queen) left in the drone slots.
        for (int i = 0; i < inv.droneSlots().size(); i++) {
            var stack = inv.droneSlots().get(i);
            if (stack != null && !stack.bee().isDrone()) {
                inv.insertDead(stack.bee().kill(), stack.count());
                BumbliaryInventory.clearSlot(inv.droneSlots(), i);
            }
        }
    }

    /** Legacy offspring generation: same-species copies with mutation, cross-species combine. */
    private static BumbleBee generateOffspring(
        BumbleBee royal,
        BumbleBee drone,
        boolean princess,
        RandomGenerator rng
    ) {
        BumbleBee offspring;
        if (royal.sameSpecies(drone)) {
            offspring = princess
                ? royal.withCaste(BumbleMeta.PRINCESS)
                : royal.withCaste(BumbleMeta.DRONE);
            if (rng.nextInt(10000) < BumbleBreeding.mutateChance(offspring.meta())) {
                offspring = offspring.withSpecies(
                    BumbleMeta.species(BumbleBreeding.mutate(offspring.meta(), rng))
                        * BumbleMeta.SPECIES_ID_SCALE);
            }
        } else {
            int casteTarget = princess ? BumbleMeta.PRINCESS : BumbleMeta.DRONE;
            offspring = switch (rng.nextInt(4)) {
                case 0 -> royal.withCaste(casteTarget);
                case 1 -> drone.withCaste(casteTarget);
                case 2 -> withCaste(BumbleBreeding.combine(royal.meta(), drone.meta(), princess ? 1 : 0), royal.genes(), princess);
                default -> withCaste(BumbleBreeding.combine(drone.meta(), royal.meta(), princess ? 1 : 0), royal.genes(), princess);
            };
        }
        BumbleGenes genes = BumbleGenes.inherit(royal.genes(), drone.genes(), rng);
        return new BumbleBee(offspring.speciesId(), offspring.caste(), offspring.scanned(), genes);
    }

    private static BumbleBee withCaste(int meta, BumbleGenes genes, boolean princess) {
        // combine() answers in legacy meta space (species * 10 + caste); the
        // catalog species id is the legacy base meta, i.e. species * 10.
        return new BumbleBee(
            BumbleMeta.species(meta) * BumbleMeta.SPECIES_ID_SCALE,
            princess ? BumbleMeta.PRINCESS : BumbleMeta.DRONE,
            false,
            genes);
    }

    private static int indexIn(List<BumbliaryInventory.BeeStack> slots) {
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i) != null) return i;
        }
        return -1;
    }

    private static boolean insertInto(List<BumbliaryInventory.BeeStack> slots, BumbleBee bee, int count) {
        for (int i = 0; i < slots.size(); i++) {
            var existing = slots.get(i);
            if (existing != null && existing.matches(bee) && existing.count() < 64) {
                slots.set(i, new BumbliaryInventory.BeeStack(bee, existing.count() + 1));
                return true;
            }
        }
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i) == null) {
                slots.set(i, new BumbliaryInventory.BeeStack(bee, count));
                return true;
            }
        }
        return false;
    }

    /** Legacy {@code checkEnvironment}: temp/humidity windows plus inside/outside activity. */
    public static boolean checkEnvironment(BumbleGenes genes, BumbliaryEnvironment env) {
        return genes.temperatureSuits(env.temperatureK())
            && genes.humiditySuits(env.humidity())
            && (env.sky() ? genes.outsideActive() : genes.insideActive());
    }

    /** Legacy {@code checkWork}: rain/storm gates plus day/night activity. */
    public static boolean checkWork(BumbliaryEnvironment env, BumbleGenes genes) {
        if (env.sky()) {
            if (env.thundering() && !genes.stormproof()) return false;
            if (env.raining() && env.humidity() > 0 && !genes.rainproof()) return false;
        }
        return env.daytime() ? genes.dayActive() : genes.nightActive();
    }
}
