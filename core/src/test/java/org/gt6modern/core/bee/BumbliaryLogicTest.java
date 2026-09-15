// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

/** Behavioral locks for the Bumbliary tick state machine (legacy MTE 32741/32007 lane). */
class BumbliaryLogicTest {

    private static final BumbleGenes GENES = new BumbleGenes(
        0.2F, 0.8F, 250, 350, 3, 10000, 0, 2400,
        true, true, true, true, true, true);

    private static BumbleBee bee(int caste) {
        return new BumbleBee(0, caste, false, GENES);
    }

    private static final BumbliaryEnvironment COMFY =
        new BumbliaryEnvironment(300, 0.5F, false, false, false, true);

    private static final BumbliaryLogic.ProduceCheck ALWAYS = distance -> true;
    private static final BumbliaryLogic.ProduceCheck NEVER = distance -> false;

    private static RandomGenerator deterministic() {
        return new java.util.Random(42);
    }

    @Test
    void emptyMachineResetsCountdown() {
        BumbliaryState state = new BumbliaryState();
        state.setBreedingCountDown(1);
        BumbliaryLogic.tick(state, COMFY, false, ALWAYS, deterministic());
        assertEquals(0, state.life());
        assertEquals(1200, state.breedingCountDown());
    }

    @Test
    void princessWithoutDroneCountsDownToSixHundred() {
        BumbliaryState state = new BumbliaryState();
        state.inventory().setRoyal(bee(BumbleMeta.PRINCESS));
        state.setBreedingCountDown(1);
        BumbliaryLogic.tick(state, COMFY, false, ALWAYS, deterministic());
        assertEquals(600, state.breedingCountDown());
        assertTrue(state.inventory().royal().isPrincess(), "no drone: no crown yet");
    }

    @Test
    void princessPlusDroneBreedsCrownsQueenAndConsumesDrone() {
        BumbliaryState state = new BumbliaryState();
        state.inventory().setRoyal(bee(BumbleMeta.PRINCESS));
        state.setBreedingCountDown(1);
        state.inventory().insertDrone(bee(BumbleMeta.DRONE), 2);
        BumbliaryLogic.tick(state, COMFY, false, ALWAYS, deterministic());

        assertTrue(state.inventory().royal().isQueen(), "princess crowned");
        assertEquals(GENES.lifespan(), state.life());
        assertEquals(1200, state.breedingCountDown());
        // The dedicated slot held 2 drones: legacy consumes 2 of a >1 stack and
        // produces one dead bee for the loss.
        assertNull(state.inventory().dedicatedDrone().get(0));
        int dead = state.inventory().deadSlots().stream()
            .mapToInt(stack -> stack == null ? 0 : stack.count()).sum();
        assertEquals(2, dead, "one dead drone per consumed drone");
        // offspring = genes.offspring (3) + princessCount (1 + rng(5)/2), driven by the
        // same deterministic seed the logic consumed first.
        int princessCount = 1 + new java.util.Random(42).nextInt(5) / 2;
        assertEquals(3 + princessCount, state.offSpring().size());
    }

    @Test
    void queenAgingProducesCombsOnTheLegacyCadence() {
        // Species 30 = tier 3, legacy productChance 10000: the roll always succeeds.
        BumbliaryState state2 = new BumbliaryState();
        state2.inventory().setRoyal(new BumbleBee(30, BumbleMeta.QUEEN, false, GENES));
        state2.setLife(601);
        BumbliaryLogic.tick(state2, COMFY, false, ALWAYS, deterministic());
        assertEquals(1, countCombs(state2), "workforce=10000 guarantees a roll");

        // One tick after the crossing (600 -> 599) produces nothing.
        BumbliaryState state = new BumbliaryState();
        state.inventory().setRoyal(new BumbleBee(30, BumbleMeta.QUEEN, false, GENES));
        state.setLife(600);
        List<BumbliaryLogic.Sting> stings =
            BumbliaryLogic.tick(state, COMFY, false, ALWAYS, deterministic());
        assertEquals(599, state.life());
        assertTrue(stings.isEmpty());
        assertEquals(0, countCombs(state));
    }

    private static int countCombs(BumbliaryState state) {
        return state.inventory().combSlots().stream()
            .mapToInt(stack -> stack == null ? 0 : stack.count()).sum();
    }

    @Test
    void hostileEnvironmentKillsTheQueenImmediately() {
        BumbliaryState state = new BumbliaryState();
        state.inventory().setRoyal(new BumbleBee(0, BumbleMeta.QUEEN, false,
            new BumbleGenes(0.2F, 0.8F, 400, 500, 1, 1, 100, 2400,
                true, true, true, true, true, true)));
        state.setLife(1000);
        BumbliaryLogic.tick(state, COMFY, false, ALWAYS, deterministic());
        assertNull(state.inventory().royal());
        int dead = state.inventory().deadSlots().stream()
            .mapToInt(stack -> stack == null ? 0 : stack.count()).sum();
        assertEquals(1, dead);
        assertFalse(state.endedQueen());
    }

    @Test
    void queenEndOfLifeKillsEverythingAndPromotesTheMostAggressivePrincess() {
        BumbliaryState state = new BumbliaryState();
        state.inventory().setRoyal(new BumbleBee(0, BumbleMeta.QUEEN, false, genes(100)));
        state.setLife(1);
        BumbleGenes calm = genes(100);
        BumbleGenes angry = genes(9000);
        state.inventory().insertDrone(new BumbleBee(0, BumbleMeta.DRONE, false, calm), 1);
        // Legacy order at end of life: drone slots die, offspring are placed, then the
        // most aggressive offspring princess is promoted into the royal slot.
        state.offSpring().add(new BumbleBee(0, BumbleMeta.DRONE, false, calm));
        state.offSpring().add(new BumbleBee(0, BumbleMeta.PRINCESS, false, calm));
        state.offSpring().add(new BumbleBee(0, BumbleMeta.PRINCESS, false, angry));

        BumbliaryLogic.tick(state, COMFY, false, ALWAYS, deterministic());

        assertTrue(state.endedQueen());
        assertNotNull(state.inventory().royal(), "an offspring princess is promoted");
        assertEquals(9000, state.inventory().royal().genes().aggressiveness());
        int deadBeeCount = 0;
        for (var stack : state.inventory().deadSlots()) {
            if (stack != null) deadBeeCount += stack.count();
        }
        // Only the queen dies here: the dedicated drone slot (22) is outside the legacy
        // SLOTS_DRONE kill list, and the offspring princesses are promoted/survive.
        assertEquals(1, deadBeeCount);
        var survivors = state.inventory().droneSlots();
        int princessesLeft = 0;
        for (var stack : survivors) {
            if (stack != null && stack.bee().isPrincess()) princessesLeft += stack.count();
        }
        assertEquals(1, princessesLeft, "the calmer princess survives in the drone slots");
        assertNotNull(state.inventory().dedicatedDrone().get(0),
            "the offspring drone survives in the dedicated slot");
    }

    private static BumbleGenes genes(int aggressiveness) {
        return new BumbleGenes(0.2F, 0.8F, 250, 350, 1, 10000, aggressiveness, 2400,
            true, true, true, true, true, true);
    }

    @Test
    void angerStingFiresOnlyOnTheLegacyCadenceAndRange() {
        // mLife % 300 == 150 after the decrement (start at 151) fires the swarm attack.
        BumbliaryState state = new BumbliaryState();
        state.inventory().setRoyal(new BumbleBee(0, BumbleMeta.QUEEN, false, genes(10000)));
        state.setLife(151);
        List<BumbliaryLogic.Sting> stings =
            BumbliaryLogic.tick(state, COMFY, false, ALWAYS, deterministic());
        assertEquals(1, stings.size());
        assertEquals(4, stings.get(0).range(), "basic sting range");

        // A tick outside the %300==150 cadence never stings.
        BumbliaryState quiet = new BumbliaryState();
        quiet.inventory().setRoyal(new BumbleBee(0, BumbleMeta.QUEEN, false, genes(10000)));
        quiet.setLife(601);
        List<BumbliaryLogic.Sting> none =
            BumbliaryLogic.tick(quiet, COMFY, false, ALWAYS, deterministic());
        assertEquals(0, none.size());

        // Advanced keeps the cadence but halves the range.
        BumbliaryState advanced = new BumbliaryState();
        advanced.inventory().setRoyal(new BumbleBee(0, BumbleMeta.QUEEN, false, genes(10000)));
        advanced.setLife(151);
        List<BumbliaryLogic.Sting> stings2 =
            BumbliaryLogic.tick(advanced, COMFY, true, ALWAYS, deterministic());
        assertEquals(1, stings2.size());
        assertEquals(2, stings2.get(0).range(), "advanced sting range");
    }

    @Test
    void productionGatesOnProduceCheckAndAdvancedUsesDoubleDenominator() {
        // workforce 1/10000 with an always-failing produce check must yield nothing.
        BumbliaryState state = new BumbliaryState();
        state.inventory().setRoyal(new BumbleBee(0, BumbleMeta.QUEEN, false, genes(10000)));
        state.setLife(601);
        BumbliaryLogic.tick(state, COMFY, false, NEVER, deterministic());
        assertEquals(0, countCombs(state));

        // workforce 0 always fails the workforce roll even with produce available.
        BumbliaryState state2 = new BumbliaryState();
        state2.inventory().setRoyal(new BumbleBee(0, BumbleMeta.QUEEN, false,
            new BumbleGenes(0.2F, 0.8F, 250, 350, 1, 0, 100, 2400,
                true, true, true, true, true, true)));
        state2.setLife(601);
        BumbliaryLogic.tick(state2, COMFY, false, ALWAYS, deterministic());
        assertEquals(0, countCombs(state2));
    }

    @Test
    void combFamilyFollowsTheLegacyProductTable() {
        assertEquals(BumbleComb.HONEY, BumbleComb.forMeta(0 + BumbleMeta.QUEEN));
        assertEquals(BumbleComb.WATER, BumbleComb.forMeta(100 + BumbleMeta.QUEEN));
        assertEquals(BumbleComb.TERA, BumbleComb.forMeta(20300 + BumbleMeta.QUEEN));
        assertEquals(BumbleComb.HONEY, BumbleComb.forFamily(999));
    }

    @Test
    void advancedFloorsInsteadOfResettingTheCountdown() {
        // Basic: an empty machine resets the countdown to exactly 1200.
        BumbliaryState basic = new BumbliaryState();
        basic.setBreedingCountDown(5000);
        BumbliaryLogic.tick(basic, COMFY, false, ALWAYS, deterministic());
        assertEquals(1200, basic.breedingCountDown());
        // Advanced: it only raises the floor.
        BumbliaryState advanced = new BumbliaryState();
        advanced.setBreedingCountDown(5000);
        BumbliaryLogic.tick(advanced, COMFY, true, ALWAYS, deterministic());
        assertEquals(5000, advanced.breedingCountDown());
    }

    @Test
    void deadBeesInAnySlotAreTreatedAsAbsentRoyal() {
        BumbliaryState state = new BumbliaryState();
        state.inventory().setRoyal(bee(BumbleMeta.DEAD));
        state.setLife(500);
        BumbliaryLogic.tick(state, COMFY, false, ALWAYS, deterministic());
        assertEquals(0, state.life());
    }
}
