// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class BumbleGeneCodecTest {
    private static final BumbleGenes SAMPLE = new BumbleGenes(
        0.35F, 0.65F, 285, 315, 2, 500, 1000, 1200, true, false, true, false, true, false);

    @Test
    void roundTripsExactlyAndDeterministically() {
        String encoded = BumbleGeneCodec.encode(SAMPLE);
        assertTrue(encoded.startsWith("bumble.genes/1;"));
        assertEquals(encoded, BumbleGeneCodec.encode(SAMPLE));
        assertEquals(Optional.of(SAMPLE), BumbleGeneCodec.decode(encoded));
    }

    @Test
    void roundTripsEveryRandomGeneShape() {
        RandomGenerator random = new java.util.Random(42);
        for (int i = 0; i < 200; i++) {
            BumbleGenes genes = BumbleGenes.randomOutsider(random);
            assertEquals(Optional.of(genes), BumbleGeneCodec.decode(BumbleGeneCodec.encode(genes)));
        }
    }

    @Test
    void rejectsUnknownVersionsAndMalformedPayloads() {
        assertTrue(BumbleGeneCodec.decode(null).isEmpty());
        assertTrue(BumbleGeneCodec.decode("").isEmpty());
        assertTrue(BumbleGeneCodec.decode("bumble.genes/2;hmMin=0.1").isEmpty());
        assertTrue(BumbleGeneCodec.decode("bumble.genes/1").isEmpty());
        assertTrue(BumbleGeneCodec.decode(
            BumbleGeneCodec.encode(SAMPLE) + ";hmMin=0.9").isEmpty());
        assertTrue(BumbleGeneCodec.decode(
            BumbleGeneCodec.encode(SAMPLE).replace("hmMin=0.35;", "")).isEmpty());
        assertTrue(BumbleGeneCodec.decode(
            BumbleGeneCodec.encode(SAMPLE).replace("day=1", "day=yes")).isEmpty());
        assertTrue(BumbleGeneCodec.decode(
            BumbleGeneCodec.encode(SAMPLE).replace("offspring=2", "offspring=2=2")).isEmpty());
    }

    @Test
    void decodingClampsThroughTheGeneInvariants() {
        String mutated = BumbleGeneCodec.encode(SAMPLE)
            .replace("offspring=2", "offspring=999999")
            .replace("lifespan=1200", "lifespan=1");
        Optional<BumbleGenes> decoded = BumbleGeneCodec.decode(mutated);
        assertTrue(decoded.isPresent());
        assertEquals(64, decoded.orElseThrow().offspring());
        assertEquals(1200, decoded.orElseThrow().lifespan());
        assertNotEquals(SAMPLE, decoded.orElseThrow());
    }
}
