// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CatalogFluidPipeThermalStateTest {

    @Test
    void contactDamageUsesRetainedTemperatureThresholdsAndCapsWithoutMutation() {
        var state = new CatalogFluidPipeThermalState();
        long[] temperatures = {0, 145, 200, 245, 259, 260, 293, 320, 321, 350, 400, 550, Long.MAX_VALUE};
        float[] expected = {5, 5, 2.8F, 1, 1, 0, 0, 0, 1, 1, 2, 5, 5};
        for (int i = 0; i < temperatures.length; i++) {
            state.beginObservation();
            state.observeChannel(1, temperatures[i]);
            assertEquals(expected[i], state.contactDamage(), .0001F, "Kelvin " + temperatures[i]);
            assertEquals(temperatures[i], state.temperatureKelvin());
        }
        state.beginObservation();
        state.observeChannel(1, 321);
        state.endObservation(293);
        state.beginObservation();
        state.endObservation(293);
        assertEquals(0F, state.contactDamage());
    }

    @Test
    void newStateIs293AndInstancesAreIndependent() {
        CatalogFluidPipeThermalState first = new CatalogFluidPipeThermalState();
        assertEquals(293L, first.temperatureKelvin());
        first.beginObservation();
        first.observeChannel(1L, 900L);
        first.endObservation(300L);
        assertEquals(900L, first.temperatureKelvin());

        CatalogFluidPipeThermalState second = new CatalogFluidPipeThermalState();
        assertEquals(293L, second.temperatureKelvin());
    }

    @Test
    void beginPreservesTemperatureAndResetFlagLetsColderFirstFluidReplace() {
        CatalogFluidPipeThermalState state = new CatalogFluidPipeThermalState();
        state.beginObservation();
        state.observeChannel(1L, 800L);
        state.endObservation(300L);
        assertEquals(800L, state.temperatureKelvin());

        // Begin alone preserves the retained value; only end steps the empty round.
        state.beginObservation();
        assertEquals(800L, state.temperatureKelvin());
        state.endObservation(300L);
        assertEquals(799L, state.temperatureKelvin());

        // Reset flag lets a colder first fluid replace the old hot value.
        state.beginObservation();
        state.observeChannel(1L, 200L);
        state.endObservation(300L);
        assertEquals(200L, state.temperatureKelvin());
    }

    @Test
    void hotColdOccupiedThenEmptySequence() {
        CatalogFluidPipeThermalState state = new CatalogFluidPipeThermalState();

        state.beginObservation();
        state.observeChannel(5L, 700L);
        state.endObservation(400L);
        assertEquals(700L, state.temperatureKelvin());

        state.beginObservation();
        state.observeChannel(5L, 100L);
        state.endObservation(400L);
        assertEquals(100L, state.temperatureKelvin());

        state.beginObservation();
        state.endObservation(400L);
        assertEquals(101L, state.temperatureKelvin());
    }

    @Test
    void firstPositiveRaisesOrLowersOldTemperatureAndLaterPositivesTakeMax() {
        CatalogFluidPipeThermalState state = new CatalogFluidPipeThermalState();
        state.beginObservation();
        state.observeChannel(1L, 500L);
        state.endObservation(300L);
        assertEquals(500L, state.temperatureKelvin());

        // First positive lowers below the old retained value.
        state.beginObservation();
        state.observeChannel(1L, 10L);
        state.endObservation(300L);
        assertEquals(10L, state.temperatureKelvin());

        // First positive raises the old retained value.
        state.beginObservation();
        state.observeChannel(1L, 600L);
        state.endObservation(300L);
        assertEquals(600L, state.temperatureKelvin());

        // Subsequent positives take max, independent of amount weighting.
        state.beginObservation();
        state.observeChannel(1000L, 50L);
        state.observeChannel(1L, 90L);
        state.observeChannel(9999L, 80L);
        state.endObservation(300L);
        assertEquals(90L, state.temperatureKelvin());
    }

    @Test
    void allPermutationsOfThreeChannelsGiveSameMaximum() {
        long a = 100L;
        long b = 500L;
        long c = 900L;
        long expected = 900L;

        long[][] permutations = { { a, b, c }, { a, c, b }, { b, a, c }, { b, c, a }, { c, a, b }, { c, b, a } };
        for (long[] order : permutations) {
            CatalogFluidPipeThermalState state = new CatalogFluidPipeThermalState();
            state.beginObservation();
            for (long t : order) {
                state.observeChannel(1L, t);
            }
            state.endObservation(300L);
            assertEquals(expected, state.temperatureKelvin());
        }
    }

    @Test
    void realisticOneFourAndNineChannelRounds() {
        CatalogFluidPipeThermalState state = new CatalogFluidPipeThermalState();

        state.beginObservation();
        state.observeChannel(1L, 350L);
        state.endObservation(300L);
        assertEquals(350L, state.temperatureKelvin());

        state.beginObservation();
        state.observeChannel(1L, 350L);
        state.observeChannel(1L, 360L);
        state.observeChannel(1L, 340L);
        state.observeChannel(1L, 355L);
        state.endObservation(300L);
        assertEquals(360L, state.temperatureKelvin());

        state.beginObservation();
        state.observeChannel(1L, 310L);
        state.observeChannel(1L, 320L);
        state.observeChannel(1L, 330L);
        state.observeChannel(1L, 340L);
        state.observeChannel(1L, 350L);
        state.observeChannel(1L, 360L);
        state.observeChannel(1L, 370L);
        state.observeChannel(1L, 380L);
        state.observeChannel(1L, 390L);
        state.endObservation(300L);
        assertEquals(390L, state.temperatureKelvin());
    }

    @Test
    void zeroAndNegativeAmountsIgnoredBeforeAndAfterPositiveSamples() {
        CatalogFluidPipeThermalState state = new CatalogFluidPipeThermalState();

        // Ignored before any positive: round stays empty and approaches ambient.
        state.beginObservation();
        state.observeChannel(0L, 1000L);
        state.observeChannel(-5L, 1000L);
        state.observeChannel(Long.MIN_VALUE, 1000L);
        state.endObservation(300L);
        assertEquals(294L, state.temperatureKelvin());

        // Ignored after a positive: do not affect max.
        state.beginObservation();
        state.observeChannel(1L, 400L);
        state.observeChannel(0L, 9999L);
        state.observeChannel(-1L, 9999L);
        state.observeChannel(Long.MIN_VALUE, 9999L);
        state.observeChannel(1L, 410L);
        state.endObservation(300L);
        assertEquals(410L, state.temperatureKelvin());
    }

    @Test
    void ignoredChannelsDoNotSetFirstPositiveFlag() {
        CatalogFluidPipeThermalState state = new CatalogFluidPipeThermalState();

        // Zero and negative amounts before a positive in the same round must not
        // occupy the round; the later positive is the first positive.
        state.beginObservation();
        state.observeChannel(0L, 5000L);
        state.observeChannel(-1L, 5000L);
        state.observeChannel(Long.MIN_VALUE, 5000L);
        state.observeChannel(1L, 100L);
        state.endObservation(300L);
        assertEquals(100L, state.temperatureKelvin());
    }

    @Test
    void ignoredChannelsDoNotOccupyRoundSoEmptyStepStillApplies() {
        CatalogFluidPipeThermalState state = new CatalogFluidPipeThermalState();

        // Only non-positive amounts: round is empty and approaches ambient, even
        // though extreme temperatures were supplied with non-positive amounts.
        state.beginObservation();
        state.observeChannel(0L, Long.MAX_VALUE);
        state.observeChannel(-1L, Long.MIN_VALUE);
        state.observeChannel(Long.MIN_VALUE, 5000L);
        state.endObservation(300L);
        assertEquals(294L, state.temperatureKelvin());
    }

    @Test
    void emptyApproachesHotterColderAndEqualAmbientOnePerRound() {
        CatalogFluidPipeThermalState state = new CatalogFluidPipeThermalState();

        // Colder than ambient: increments.
        state.beginObservation();
        state.endObservation(300L);
        assertEquals(294L, state.temperatureKelvin());

        // Hotter than ambient: decrements.
        CatalogFluidPipeThermalState hot = new CatalogFluidPipeThermalState();
        hot.beginObservation();
        hot.observeChannel(1L, 320L);
        hot.endObservation(300L);
        assertEquals(320L, hot.temperatureKelvin());
        hot.beginObservation();
        hot.endObservation(300L);
        assertEquals(319L, hot.temperatureKelvin());

        // Equal to ambient: stays.
        CatalogFluidPipeThermalState equal = new CatalogFluidPipeThermalState();
        equal.beginObservation();
        equal.observeChannel(1L, 300L);
        equal.endObservation(300L);
        assertEquals(300L, equal.temperatureKelvin());
        equal.beginObservation();
        equal.endObservation(300L);
        assertEquals(300L, equal.temperatureKelvin());
    }

    @Test
    void emptyArrivesExactlyAndDoesNotOvershoot() {
        // Heating from below.
        CatalogFluidPipeThermalState heating = new CatalogFluidPipeThermalState();
        heating.beginObservation();
        heating.observeChannel(1L, 285L);
        heating.endObservation(300L);
        assertEquals(285L, heating.temperatureKelvin());

        for (int i = 0; i < 15; i++) {
            heating.beginObservation();
            heating.endObservation(300L);
        }
        assertEquals(300L, heating.temperatureKelvin());

        heating.beginObservation();
        heating.endObservation(300L);
        assertEquals(300L, heating.temperatureKelvin());

        // Cooling from above.
        CatalogFluidPipeThermalState cooling = new CatalogFluidPipeThermalState();
        cooling.beginObservation();
        cooling.observeChannel(1L, 315L);
        cooling.endObservation(300L);
        assertEquals(315L, cooling.temperatureKelvin());

        for (int i = 0; i < 15; i++) {
            cooling.beginObservation();
            cooling.endObservation(300L);
        }
        assertEquals(300L, cooling.temperatureKelvin());

        cooling.beginObservation();
        cooling.endObservation(300L);
        assertEquals(300L, cooling.temperatureKelvin());
    }

    @Test
    void positiveRoundsIgnoreHotterAndColderAmbient() {
        CatalogFluidPipeThermalState state = new CatalogFluidPipeThermalState();

        state.beginObservation();
        state.observeChannel(1L, 500L);
        state.endObservation(100L);
        assertEquals(500L, state.temperatureKelvin());

        state.beginObservation();
        state.observeChannel(1L, 500L);
        state.endObservation(900L);
        assertEquals(500L, state.temperatureKelvin());
    }

    @Test
    void rawLongExtremesAreAcceptedSafely() {
        CatalogFluidPipeThermalState state = new CatalogFluidPipeThermalState();

        // MIN -> MAX held positive round.
        state.beginObservation();
        state.observeChannel(Long.MIN_VALUE, Long.MIN_VALUE);
        state.observeChannel(Long.MAX_VALUE, Long.MAX_VALUE);
        state.endObservation(Long.MIN_VALUE);
        assertEquals(Long.MAX_VALUE, state.temperatureKelvin());

        // Finish a MIN occupied round unchanged, then step an empty round toward
        // MAX; direct comparison must advance MIN by exactly one, no overflow.
        CatalogFluidPipeThermalState min = new CatalogFluidPipeThermalState();
        min.beginObservation();
        min.observeChannel(1L, Long.MIN_VALUE);
        min.endObservation(Long.MAX_VALUE);
        assertEquals(Long.MIN_VALUE, min.temperatureKelvin());
        min.beginObservation();
        min.endObservation(Long.MAX_VALUE);
        assertEquals(Long.MIN_VALUE + 1L, min.temperatureKelvin());

        // MAX -> MIN empty round steps down by exactly one.
        CatalogFluidPipeThermalState max = new CatalogFluidPipeThermalState();
        max.beginObservation();
        max.observeChannel(1L, Long.MAX_VALUE);
        max.endObservation(Long.MIN_VALUE);
        assertEquals(Long.MAX_VALUE, max.temperatureKelvin());
        max.beginObservation();
        max.endObservation(Long.MIN_VALUE);
        assertEquals(Long.MAX_VALUE - 1L, max.temperatureKelvin());

        // Endpoint stability in EMPTY rounds at both extremes.
        CatalogFluidPipeThermalState minStable = new CatalogFluidPipeThermalState();
        minStable.beginObservation();
        minStable.observeChannel(1L, Long.MIN_VALUE);
        minStable.endObservation(Long.MIN_VALUE);
        assertEquals(Long.MIN_VALUE, minStable.temperatureKelvin());
        minStable.beginObservation();
        minStable.endObservation(Long.MIN_VALUE);
        assertEquals(Long.MIN_VALUE, minStable.temperatureKelvin());

        CatalogFluidPipeThermalState maxStable = new CatalogFluidPipeThermalState();
        maxStable.beginObservation();
        maxStable.observeChannel(1L, Long.MAX_VALUE);
        maxStable.endObservation(Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, maxStable.temperatureKelvin());
        maxStable.beginObservation();
        maxStable.endObservation(Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, maxStable.temperatureKelvin());

        // Adjacent endpoint steps arrive safely through an empty round.
        CatalogFluidPipeThermalState adjacentLow = new CatalogFluidPipeThermalState();
        adjacentLow.beginObservation();
        adjacentLow.observeChannel(1L, Long.MIN_VALUE);
        adjacentLow.endObservation(Long.MIN_VALUE + 1L);
        assertEquals(Long.MIN_VALUE, adjacentLow.temperatureKelvin());
        adjacentLow.beginObservation();
        adjacentLow.endObservation(Long.MIN_VALUE + 1L);
        assertEquals(Long.MIN_VALUE + 1L, adjacentLow.temperatureKelvin());

        CatalogFluidPipeThermalState adjacentHigh = new CatalogFluidPipeThermalState();
        adjacentHigh.beginObservation();
        adjacentHigh.observeChannel(1L, Long.MAX_VALUE);
        adjacentHigh.endObservation(Long.MAX_VALUE - 1L);
        assertEquals(Long.MAX_VALUE, adjacentHigh.temperatureKelvin());
        adjacentHigh.beginObservation();
        adjacentHigh.endObservation(Long.MAX_VALUE - 1L);
        assertEquals(Long.MAX_VALUE - 1L, adjacentHigh.temperatureKelvin());
    }

    @Test
    void positiveMultiChannelExtremesTakeMaxInBothOrders() {
        // MAX then MIN.
        CatalogFluidPipeThermalState maxThenMin = new CatalogFluidPipeThermalState();
        maxThenMin.beginObservation();
        maxThenMin.observeChannel(1L, Long.MAX_VALUE);
        maxThenMin.observeChannel(1L, Long.MIN_VALUE);
        maxThenMin.endObservation(300L);
        assertEquals(Long.MAX_VALUE, maxThenMin.temperatureKelvin());

        // MIN then MAX.
        CatalogFluidPipeThermalState minThenMax = new CatalogFluidPipeThermalState();
        minThenMax.beginObservation();
        minThenMax.observeChannel(1L, Long.MIN_VALUE);
        minThenMax.observeChannel(1L, Long.MAX_VALUE);
        minThenMax.endObservation(300L);
        assertEquals(Long.MAX_VALUE, minThenMax.temperatureKelvin());
    }

    @Test
    void repeatedReadsArePure() {
        CatalogFluidPipeThermalState state = new CatalogFluidPipeThermalState();

        // Reads before observation.
        assertEquals(293L, state.temperatureKelvin());
        assertEquals(293L, state.temperatureKelvin());

        state.beginObservation();
        assertEquals(293L, state.temperatureKelvin());

        state.observeChannel(1L, 700L);
        assertEquals(700L, state.temperatureKelvin());

        // Read between first positive and lower later positive must not clear flag.
        state.observeChannel(1L, 100L);
        assertEquals(700L, state.temperatureKelvin());

        state.endObservation(300L);
        assertEquals(700L, state.temperatureKelvin());
        assertEquals(700L, state.temperatureKelvin());
    }

    @Test
    void emptyStepsReachLongEndpointsWithoutOvershoot() {
        // Toward Long.MIN_VALUE: start occupied at MIN+1, finish unchanged.
        CatalogFluidPipeThermalState towardMin = new CatalogFluidPipeThermalState();
        towardMin.beginObservation();
        towardMin.observeChannel(1L, Long.MIN_VALUE + 1L);
        towardMin.endObservation(Long.MIN_VALUE);
        assertEquals(Long.MIN_VALUE + 1L, towardMin.temperatureKelvin());

        // Begin empty round with ambient MIN, assert MIN.
        towardMin.beginObservation();
        towardMin.endObservation(Long.MIN_VALUE);
        assertEquals(Long.MIN_VALUE, towardMin.temperatureKelvin());

        // One further empty round stays MIN.
        towardMin.beginObservation();
        towardMin.endObservation(Long.MIN_VALUE);
        assertEquals(Long.MIN_VALUE, towardMin.temperatureKelvin());

        // Toward Long.MAX_VALUE: start occupied at MAX-1, finish unchanged.
        CatalogFluidPipeThermalState towardMax = new CatalogFluidPipeThermalState();
        towardMax.beginObservation();
        towardMax.observeChannel(1L, Long.MAX_VALUE - 1L);
        towardMax.endObservation(Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE - 1L, towardMax.temperatureKelvin());

        // Begin empty round with ambient MAX, assert MAX.
        towardMax.beginObservation();
        towardMax.endObservation(Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, towardMax.temperatureKelvin());

        // One further empty round stays MAX (stability).
        towardMax.beginObservation();
        towardMax.endObservation(Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, towardMax.temperatureKelvin());
    }
    @org.junit.jupiter.api.Test
    void gasLeakUsesDoubleMagnitudeWithoutChangingObservation() {
        long[] temperatures = {Long.MIN_VALUE, 145, 259, 260, 320, 321, 329, 550, Long.MAX_VALUE};
        float[] damages = {10, 10, 1, 0, 0, 1, 1.16F, 10, 10};
        var state = new CatalogFluidPipeThermalState();
        for (int i = 0; i < temperatures.length; i++) {
            state.beginObservation(); state.observeChannel(1, temperatures[i]);
            org.junit.jupiter.api.Assertions.assertEquals(damages[i], state.gasLeakDamage(), .0001F);
            org.junit.jupiter.api.Assertions.assertEquals(temperatures[i], state.temperatureKelvin());
        }
    }
    @org.junit.jupiter.api.Test
    void overheatIsStrictAndRetainedEmptyChannelsPrecedeLaterObservation() {
        var state = new CatalogFluidPipeThermalState();
        for (long kelvin : new long[]{339, 340, 341, Long.MAX_VALUE}) {
            state.beginObservation(); state.observeChannel(1, kelvin);
            org.junit.jupiter.api.Assertions.assertEquals(kelvin > 340, state.overheated(340));
        }
        state.beginObservation(); state.observeChannel(1, 373); state.endObservation(293);
        state.beginObservation(); state.observeChannel(0, 300);
        org.junit.jupiter.api.Assertions.assertTrue(state.overheated(340));
        state.observeChannel(1, 300);
        org.junit.jupiter.api.Assertions.assertFalse(state.overheated(340));
        state.observeChannel(1, 373);
        org.junit.jupiter.api.Assertions.assertTrue(state.overheated(340));
        state.beginObservation(); state.endObservation(293);
        org.junit.jupiter.api.Assertions.assertEquals(372, state.temperatureKelvin());
    }
}
