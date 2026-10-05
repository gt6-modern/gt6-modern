// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

/**
 * Legacy CS.V voltage table (pinned 3703e403, 16 tiers) shared by the machines
 * whose catalog rows carry literal {@code V[i]} expressions instead of numbers.
 */
public final class LegacyVoltages {
    public static final long[] V = {
        8, 32, 128, 512, 2048, 8192, 32768, 131072, 524288, 2097152,
        8_388_608, 33_554_432, 134_217_728, 536_870_912, 2_147_483_648L, 8_589_934_592L
    };

    private LegacyVoltages() {
    }
}
