// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.gt6modern.core.machine.RotationalPumpSnapshot;
import org.gt6modern.core.machine.RotationalPumpTier;

/** Strict persistence adapter for the pure rotational-pump state; platform BE ownership remains with the controller. */
public final class RotationalPumpNbt {
    private static final String SCHEMA = "schema_version";
    private static final String TIER = "tier_legacy_id";
    private static final String STORED = "stored_ru";
    private static final String STOPPED = "stopped";
    private static final String ACTIVE = "active";

    private RotationalPumpNbt() { }

    public static CompoundTag write(RotationalPumpSnapshot snapshot) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA, snapshot.schemaVersion());
        tag.putInt(TIER, snapshot.tier().legacyId());
        tag.putLong(STORED, snapshot.storedRu());
        tag.putBoolean(STOPPED, snapshot.stopped());
        tag.putBoolean(ACTIVE, snapshot.active());
        return tag;
    }

    public static RotationalPumpSnapshot read(CompoundTag tag, RotationalPumpTier expectedTier) {
        require(tag, SCHEMA, Tag.TAG_INT); require(tag, TIER, Tag.TAG_INT);
        require(tag, STORED, Tag.TAG_LONG); require(tag, STOPPED, Tag.TAG_BYTE);
        require(tag, ACTIVE, Tag.TAG_BYTE);
        RotationalPumpTier tier = RotationalPumpTier.forLegacyId(tag.getInt(TIER));
        if (tier != expectedTier) throw new IllegalArgumentException("Rotational pump tier does not match block variant");
        // Legacy does not persist mNextCheck; reload must rescan instead of trusting an old frontier deadline.
        return new RotationalPumpSnapshot(tag.getInt(SCHEMA), tier,
            tag.getLong(STORED), tag.getBoolean(STOPPED), tag.getBoolean(ACTIVE), 0);
    }

    private static void require(CompoundTag tag, String key, int type) {
        if (!tag.contains(key, type)) throw new IllegalArgumentException("Missing rotational pump field: " + key);
    }
}
