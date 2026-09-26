// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class BumbleItemStateTest {
    @Test
    void mapsLegacyMetaRoundTripForAllVariants() {
        int[] variants = {0, 1, 2, 4, 5, 6, 7, 9};
        for (BumbleSpecies species : BumbleSpeciesCatalog.all()) {
            for (int variant : variants) {
                int meta = species.id() + variant;
                BumbleItemState state = BumbleItemState.fromMeta(meta).orElseThrow();
                assertEquals(meta - variant, state.speciesId());
                assertEquals(BumbleMeta.caste(meta), state.caste());
                assertEquals(BumbleMeta.isScanned(meta), state.scanned());
                assertEquals(meta, state.toMeta());
            }
        }
    }

    @Test
    void rejectsUnknownSpeciesAndVariants() {
        // meta 1 is species 0 princess in the legacy arithmetic; these are the real rejects.
        assertTrue(BumbleItemState.fromMeta(3).isEmpty());
        assertTrue(BumbleItemState.fromMeta(8).isEmpty());
        assertTrue(BumbleItemState.fromMeta(40).isEmpty());
        assertTrue(BumbleItemState.fromMeta(9999).isEmpty());
        assertTrue(BumbleItemState.fromMeta(30009).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new BumbleItemState(40, 0, false));
        assertThrows(IllegalArgumentException.class, () -> new BumbleItemState(0, 3, false));
    }

    @Test
    void scanTransitionsMatchLegacyBumbleScan() {
        BumbleItemState drone = BumbleItemState.of(0, BumbleMeta.DRONE);
        assertEquals(Optional.of(new BumbleItemState(0, BumbleMeta.DRONE, true)), drone.scan());
        assertTrue(drone.scan().orElseThrow().scan().isEmpty());
        assertEquals(Optional.of(new BumbleItemState(0, BumbleMeta.DEAD, true)),
            new BumbleItemState(0, BumbleMeta.DEAD, false).scan());
    }

    @Test
    void killTransitionsMatchLegacyBumbleKill() {
        for (int caste : new int[] {BumbleMeta.DRONE, BumbleMeta.PRINCESS, BumbleMeta.QUEEN}) {
            BumbleItemState state = BumbleItemState.of(330, caste);
            assertEquals(Optional.of(BumbleItemState.of(330, BumbleMeta.DEAD)), state.kill());
        }
        assertTrue(BumbleItemState.of(330, BumbleMeta.DEAD).kill().isEmpty());
        // Scanned-ness persists through death.
        assertEquals(Optional.of(new BumbleItemState(330, BumbleMeta.DEAD, true)),
            new BumbleItemState(330, BumbleMeta.QUEEN, true).kill());
    }

    @Test
    void crownTransitionsMatchLegacyBumbleCrown() {
        for (int caste : new int[] {BumbleMeta.DRONE, BumbleMeta.PRINCESS, BumbleMeta.DEAD}) {
            BumbleItemState state = BumbleItemState.of(10500, caste);
            assertEquals(Optional.of(BumbleItemState.of(10500, BumbleMeta.QUEEN)), state.crown());
        }
        assertTrue(BumbleItemState.of(10500, BumbleMeta.QUEEN).crown().isEmpty());
    }

    @Test
    void speciesIdentityIgnoresCasteAndScan() {
        BumbleItemState drone = BumbleItemState.of(230, BumbleMeta.DRONE);
        assertTrue(drone.sameSpecies(new BumbleItemState(230, BumbleMeta.DEAD, true)));
        assertTrue(drone.isDead() == false);
        assertTrue(BumbleItemState.of(230, BumbleMeta.DEAD).isDead());
    }
}
