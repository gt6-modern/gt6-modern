// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.gt6modern.core.worldgen.ClayPitColumnScanner.BlockKind.DIRT;
import static org.gt6modern.core.worldgen.ClayPitColumnScanner.BlockKind.NON_SOLID;
import static org.gt6modern.core.worldgen.ClayPitColumnScanner.BlockKind.OTHER_SOLID;
import static org.gt6modern.core.worldgen.ClayPitColumnScanner.BlockKind.ROCK_OR_GRAVEL;
import static org.gt6modern.core.worldgen.ClayPitColumnScanner.BlockKind.SAND;
import static org.gt6modern.core.worldgen.ClayPitColumnScanner.BlockKind.TARGET_CLAY;
import static org.gt6modern.core.worldgen.ClayPitColumnScanner.BlockKind.VANILLA_CLAY;
import static org.gt6modern.core.worldgen.ClayPitColumnScanner.Decision.COUNT_EXISTING;
import static org.gt6modern.core.worldgen.ClayPitColumnScanner.Decision.PLACE;
import static org.gt6modern.core.worldgen.ClayPitColumnScanner.Decision.SKIP;
import static org.gt6modern.core.worldgen.ClayPitColumnScanner.Decision.STOP;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ClayPitColumnScannerTest {
    @Test
    void startsOnlyInDirtSandOrExistingClayAndProtectsCoveredDirt() {
        assertEquals(PLACE, ClayPitColumnScanner.decide(DIRT, 0, false));
        assertEquals(SKIP, ClayPitColumnScanner.decide(DIRT, 0, true));
        assertEquals(PLACE, ClayPitColumnScanner.decide(SAND, 0, false));
        assertEquals(PLACE, ClayPitColumnScanner.decide(VANILLA_CLAY, 0, false));
        assertEquals(COUNT_EXISTING, ClayPitColumnScanner.decide(TARGET_CLAY, 0, false));
        assertEquals(SKIP, ClayPitColumnScanner.decide(ROCK_OR_GRAVEL, 0, false));
        assertEquals(SKIP, ClayPitColumnScanner.decide(OTHER_SOLID, 0, false));
        assertEquals(SKIP, ClayPitColumnScanner.decide(NON_SOLID, 0, false));
    }

    @Test
    void afterStartingItCanDeepenThroughRockOrGravelAndStopsAtGapsOrOtherSolids() {
        assertEquals(PLACE, ClayPitColumnScanner.decide(DIRT, 1, true));
        assertEquals(PLACE, ClayPitColumnScanner.decide(SAND, 1, false));
        assertEquals(PLACE, ClayPitColumnScanner.decide(VANILLA_CLAY, 1, false));
        assertEquals(PLACE, ClayPitColumnScanner.decide(ROCK_OR_GRAVEL, 1, false));
        assertEquals(COUNT_EXISTING, ClayPitColumnScanner.decide(TARGET_CLAY, 1, false));
        assertEquals(STOP, ClayPitColumnScanner.decide(NON_SOLID, 1, false));
        assertEquals(STOP, ClayPitColumnScanner.decide(OTHER_SOLID, 1, false));
    }
}
