// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AutocrafterMinimumRateWorkTest {
    @Test
    void minimumRateWorkFollowsPinnedFiveTierOverclockBoundary() {
        long[] rates = {16, 64, 256, 1024, 4096};
        long[] durations = {1024, 512, 256, 128, 64};
        var catalog = MachineCatalog.loadDefault();
        for (int i = 0; i < rates.length; i++) {
            var config = BasicProcessingConfig.fromCatalog(catalog.getByLegacyId(20341 + i).getFirst());
            var work = AutocrafterMinimumRateWork.forConfig(config);
            assertEquals(rates[i], work.rate());
            assertEquals(durations[i], work.durationTicks());
            assertEquals(16384L << i, Math.multiplyExact(work.rate(), work.durationTicks()));
        }
    }
}
