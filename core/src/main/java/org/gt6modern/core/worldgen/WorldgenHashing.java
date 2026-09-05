// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.gt6modern.core.registry.NamespacedId;

/**
 * Deterministic mixing and stable-identity hashing primitives shared by the
 * worldgen planners and the platform features that schedule them. The
 * constants and algorithms are verbatim from the previously duplicated
 * private copies; changing either would shift worldgen placement.
 */
public final class WorldgenHashing {
    private static final long HASH_OFFSET = 0xcbf2_9ce4_8422_2325L;
    private static final long HASH_PRIME = 0x0000_0100_0000_01b3L;

    private WorldgenHashing() {
    }

    public static long mix64(long value) {
        long mixed = value;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58_476d_1ce4_e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d0_49bb_1331_11ebL;
        return mixed ^ (mixed >>> 31);
    }

    public static long stableIdHash(NamespacedId id) {
        return stableIdHash(id.toString());
    }

    public static long stableIdHash(String value) {
        long hash = HASH_OFFSET;
        for (int index = 0; index < value.length(); index++) {
            hash ^= value.charAt(index);
            hash *= HASH_PRIME;
        }
        return hash;
    }
}
