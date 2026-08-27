// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Strict persisted payload for the semantic crank latch. */
public final class HandCrankNbt {
    private static final String SCHEMA = "schema_version";
    private static final String ACTIVE = "active";

    private HandCrankNbt() { }

    public static CompoundTag write(boolean active) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA, 1);
        tag.putBoolean(ACTIVE, active);
        return tag;
    }

    public static boolean read(CompoundTag tag) {
        if (!tag.contains(SCHEMA, Tag.TAG_INT) || tag.getInt(SCHEMA) != 1
            || !tag.contains(ACTIVE, Tag.TAG_BYTE)) {
            throw new IllegalArgumentException("Invalid hand crank persistent state");
        }
        return tag.getBoolean(ACTIVE);
    }
}
