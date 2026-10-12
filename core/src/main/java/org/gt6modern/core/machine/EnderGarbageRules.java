// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Source Ender Garbage timing and overflow-safe quantity arithmetic. */
public final class EnderGarbageRules {
    private EnderGarbageRules() { }

    public static boolean shouldTrash(long timer, boolean neighborUpdated, boolean redstoneLocked) {
        return !redstoneLocked && (timer % 100 == 50 || neighborUpdated);
    }

    /** Saturation intentionally voids excess; it must never wrap a full tank negative. */
    public static long saturatedAdd(long stored, long incoming) {
        if (stored < 0 || incoming < 0) {
            throw new IllegalArgumentException("Garbage quantities must be nonnegative");
        }
        return incoming > Long.MAX_VALUE - stored ? Long.MAX_VALUE : stored + incoming;
    }
}
