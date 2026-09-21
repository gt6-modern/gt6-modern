// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

/**
 * Locks the pinned-legacy bumblebee meta arithmetic
 * ({@code gregtech.items.MultiItemBumbles}, legacy revision 3703e403): caste/scanned
 * variant encoding, the scan/kill/crown/caste transitions and the pure breeding tables.
 */
class BumbleMetaTest {
    @Test
    void decodesSpeciesTierFamilyAndCaste() {
        assertEquals(23, BumbleMeta.species(237));
        assertEquals(3, BumbleMeta.tier(237));
        assertEquals(2, BumbleMeta.family(237));
        assertEquals(2, BumbleMeta.caste(237));
        assertTrue(BumbleMeta.isScanned(237));

        assertEquals(90, BumbleMeta.species(905));
        assertEquals(9, BumbleMeta.family(905));
        assertEquals(0, BumbleMeta.caste(905));
        assertTrue(BumbleMeta.isScanned(905));
    }

    @Test
    void scanOnlyAffectsUnscannedVariants() {
        assertEquals(5, BumbleMeta.scan(0));
        assertEquals(6, BumbleMeta.scan(1));
        assertEquals(7, BumbleMeta.scan(2));
        assertEquals(9, BumbleMeta.scan(4));
        assertEquals(5, BumbleMeta.scan(5));
        assertEquals(237, BumbleMeta.scan(237));
    }

    @Test
    void killProducesTheDeadCasteKeepingTheScannedBit() {
        assertEquals(4, BumbleMeta.kill(0));
        assertEquals(4, BumbleMeta.kill(1));
        assertEquals(4, BumbleMeta.kill(2));
        assertEquals(4, BumbleMeta.kill(4));
        assertEquals(9, BumbleMeta.kill(5));
        assertEquals(9, BumbleMeta.kill(7));
        assertEquals(9, BumbleMeta.kill(9));
    }

    @Test
    void crownProducesTheQueenCasteKeepingTheScannedBit() {
        assertEquals(2, BumbleMeta.crown(0));
        assertEquals(2, BumbleMeta.crown(1));
        assertEquals(2, BumbleMeta.crown(2));
        assertEquals(7, BumbleMeta.crown(5));
        assertEquals(7, BumbleMeta.crown(6));
        assertEquals(7, BumbleMeta.crown(7));
    }

    @Test
    void casteConversionsKeepTheSpeciesAndScannedBit() {
        assertEquals(230, BumbleMeta.drone(231));
        assertEquals(231, BumbleMeta.princess(230));
        assertEquals(232, BumbleMeta.queen(230));
        assertEquals(234, BumbleMeta.dead(231));
        assertEquals(235, BumbleMeta.scannedDrone(237));
        assertEquals(236, BumbleMeta.scannedPrincess(237));
        assertEquals(237, BumbleMeta.scannedQueen(237));
        assertEquals(239, BumbleMeta.scannedDead(237));
    }

    @Test
    void speciesEqualityIgnoresCasteAndScannedBit() {
        assertTrue(BumbleMeta.sameSpecies(230, 239));
        assertTrue(BumbleMeta.sameSpecies(232, 234));
        assertFalse(BumbleMeta.sameSpecies(230, 240));
    }

    @Test
    void mutateChanceTableMatchesLegacy() {
        assertEquals(500, BumbleBreeding.mutateChance(0));
        assertEquals(500, BumbleBreeding.mutateChance(10));
        assertEquals(500, BumbleBreeding.mutateChance(105));
        assertEquals(250, BumbleBreeding.mutateChance(20));
        assertEquals(25, BumbleBreeding.mutateChance(30));
        assertEquals(0, BumbleBreeding.mutateChance(40));
    }

    @Test
    void productChanceTableMatchesLegacy() {
        assertEquals(2500, BumbleBreeding.productChance(0));
        assertEquals(5000, BumbleBreeding.productChance(10));
        assertEquals(7500, BumbleBreeding.productChance(20));
        assertEquals(10000, BumbleBreeding.productChance(30));
        assertEquals(10000, BumbleBreeding.productChance(40));
        assertEquals(1, BumbleBreeding.productCount(0));
    }

    @Test
    void mutationMovesAlongTheTierChain() {
        RandomGenerator up = new FixedBoolean(true);
        RandomGenerator down = new FixedBoolean(false);
        assertEquals(10, BumbleBreeding.mutate(0, up));
        assertEquals(20, BumbleBreeding.mutate(10, up));
        assertEquals(0, BumbleBreeding.mutate(10, down));
        // Tier 3 always drops.
        assertEquals(20, BumbleBreeding.mutate(30, up));
        assertEquals(20, BumbleBreeding.mutate(30, down));
        // Tiers beyond 3 never move.
        assertEquals(40, BumbleBreeding.mutate(40, up));
    }

    @Test
    void combineMatrixMatchesLegacyBreedingPairs() {
        // G08 review: combine answers in the unified catalog meta scale
        // (legacy speciesId x SPECIES_ID_SCALE + caste).
        // 3 + 13 -> 101 x100 = 10100 (Industrial), 3 + 53 -> 10000 (Creative), 3 + 93 -> 10200 (Royal)
        assertEquals(10100, BumbleBreeding.combine(30, 130, 0));
        assertEquals(10101, BumbleBreeding.combine(30, 130, 1));
        assertEquals(10000, BumbleBreeding.combine(30, 530, 0));
        assertEquals(10201, BumbleBreeding.combine(30, 930, 1));
        // 13 + 53 -> 104 (Amnesic)
        assertEquals(10400, BumbleBreeding.combine(130, 530, 0));
        // 33 + 43 -> 103 (Soul), 33 + 1053 -> 200 (Pyro)
        assertEquals(10300, BumbleBreeding.combine(330, 430, 0));
        assertEquals(20001, BumbleBreeding.combine(330, 10530, 1));
        // 43 + 1053 -> 202 (Aero)
        assertEquals(20200, BumbleBreeding.combine(430, 10530, 0));
        // 53 + 13 -> 104, 53 + 1053 -> 203 (Tera)
        assertEquals(10401, BumbleBreeding.combine(530, 130, 1));
        assertEquals(20300, BumbleBreeding.combine(530, 10530, 0));
        // 63 + 93 -> 105 (Military), 73 + 1053 -> 201 (Cryo), 93 + 63 -> 105
        assertEquals(10500, BumbleBreeding.combine(630, 930, 0));
        assertEquals(20101, BumbleBreeding.combine(730, 10530, 1));
        assertEquals(10500, BumbleBreeding.combine(930, 630, 0));
        // 1053 quads
        assertEquals(20000, BumbleBreeding.combine(10530, 330, 0));
        assertEquals(20201, BumbleBreeding.combine(10530, 430, 1));
        assertEquals(20300, BumbleBreeding.combine(10530, 530, 0));
        assertEquals(20101, BumbleBreeding.combine(10530, 730, 1));
        // Unrelated pairs keep the princess species.
        assertEquals(20, BumbleBreeding.combine(20, 930, 0));
        assertEquals(21, BumbleBreeding.combine(20, 930, 1));
    }

    private static final class FixedBoolean extends java.util.Random {
        private final boolean value;

        FixedBoolean(boolean value) {
            this.value = value;
        }

        @Override
        public boolean nextBoolean() {
            return value;
        }
    }
}
