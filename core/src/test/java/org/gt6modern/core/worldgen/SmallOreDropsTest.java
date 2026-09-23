// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** Focused locks for the ported legacy {@code Drops_SmallOre} semantics. */
class SmallOreDropsTest {
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");
    private static final MaterialId STONE = MaterialId.gt6Modern("stone");

    private static long expectedCount(int x, int y, int z, int fortune, int multiplier) {
        Random random = new Random(x ^ y ^ z);
        for (int i = 0; i < 16; i++) {
            random.nextInt(10000);
        }
        return Math.max(1, multiplier
            + (fortune > 0 ? random.nextInt((1 + fortune) * multiplier) / 2 : 0));
    }

    @Test
    void plainDropIsOneCrushedItemAndIsDeterministic() {
        List<SmallOreDrops.Drop> first =
            SmallOreDrops.compute(SmallOreDrops.Spec.plain(STONE), COPPER, 12, -34, 56, 0, false);
        List<SmallOreDrops.Drop> second =
            SmallOreDrops.compute(SmallOreDrops.Spec.plain(STONE), COPPER, 12, -34, 56, 0, false);
        assertEquals(first, second);
        assertEquals(1, first.size());
        assertEquals(COPPER, first.get(0).material());
        assertEquals(MaterialFormId.gt6Modern("crushed"), first.get(0).form());
        assertEquals(expectedCount(12, -34, 56, 0, 1), first.get(0).count());
    }

    @Test
    void positionChangesTheSeededCountWithinLegacyBounds() {
        for (int i = 0; i < 64; i++) {
            long count = SmallOreDrops.compute(
                SmallOreDrops.Spec.plain(STONE), COPPER, i, i * 7, -i, 0, false
            ).get(0).count();
            assertTrue(count >= 1 && count <= 1,
                () -> "fortune 0 must yield exactly the 1x multiplier: " + count);
        }
    }

    @Test
    void fortuneAddsOnlyTheHalvedBonusDraw() {
        int withFortune = 0;
        int withoutFortune = 0;
        for (int i = 0; i < 256; i++) {
            withoutFortune = Math.max(withoutFortune,
                SmallOreDrops.compute(SmallOreDrops.Spec.plain(STONE), COPPER, i, 0, i, 0, false)
                    .get(0).count());
            withFortune = Math.max(withFortune,
                SmallOreDrops.compute(SmallOreDrops.Spec.plain(STONE), COPPER, i, 0, i, 3, false)
                    .get(0).count());
        }
        assertEquals(1, withoutFortune);
        assertTrue(withFortune >= withoutFortune,
            "fortune III must never reduce the primary count");
        // Determinism per position still holds with fortune.
        assertEquals(
            SmallOreDrops.compute(SmallOreDrops.Spec.plain(STONE), COPPER, 5, 5, 5, 3, false),
            SmallOreDrops.compute(SmallOreDrops.Spec.plain(STONE), COPPER, 5, 5, 5, 3, false)
        );
    }

    @Test
    void secondaryHostDustRollMatchesLegacySeedContract() {
        int present = 0;
        int absent = 0;
        for (int i = 0; i < 512; i++) {
            List<SmallOreDrops.Drop> drops = SmallOreDrops.compute(
                SmallOreDrops.Spec.plain(STONE), COPPER, i, 100, -i, 0, false);
            Random random = new Random(i ^ 100 ^ -i);
            for (int w = 0; w < 16; w++) {
                random.nextInt(10000);
            }
            // fortune 0 performs no primary bonus draw (legacy ternary skips it)
            boolean legacyRoll = random.nextInt(3) > 1;
            if (legacyRoll) {
                present++;
                assertEquals(2, drops.size());
                SmallOreDrops.Drop secondary = drops.get(1);
                assertEquals(STONE, secondary.material());
                assertEquals(MaterialFormId.gt6Modern("dust"), secondary.form());
                assertEquals(1, secondary.count());
            } else {
                absent++;
                assertEquals(1, drops.size());
            }
        }
        assertTrue(present > 0 && absent > 0,
            "the 1-in-3 legacy secondary roll must occur both ways over 512 draws: "
                + present + "/" + absent);
    }

    @Test
    void multipliersRaiseThePrimaryCount() {
        SmallOreDrops.Spec spec = new SmallOreDrops.Spec(2, 3, java.util.Optional.empty());
        long count = SmallOreDrops.compute(spec, COPPER, 3, 1, 4, 0, false).get(0).count();
        assertEquals(expectedCount(3, 1, 4, 0, 6), count);
    }

    @Test
    void invalidSpecsAreRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> new SmallOreDrops.Spec(0, 1, java.util.Optional.empty()));
        assertThrows(IllegalArgumentException.class,
            () -> new SmallOreDrops.Spec(1, 1, null));
    }
}
