// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.gt6modern.core.machine.control.AdvancedButtonState;

/** Strict, versioned button state. A failed decode must be quarantined by the host,
 * not overwritten with defaults. No old-world NBT compatibility is promised. */
public final class AdvancedButtonCodec {
    private AdvancedButtonCodec() {}
    public static final int SCHEMA_VERSION = 1;
    public record Loaded(AdvancedButtonState state, Direction facing) {}

    public static CompoundTag save(AdvancedButtonState.Snapshot s, Direction facing) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", SCHEMA_VERSION);
        tag.putString("facing", facing.getName());
        tag.putBoolean("active", s.active()); tag.putBoolean("inverted", s.inverted());
        tag.putBoolean("glow_inverted", s.glowInverted()); tag.putBoolean("lamp", s.lampMode());
        tag.putInt("strength", s.strength()); tag.putLong("remaining", s.remaining());
        tag.putLong("duration", s.duration()); tag.putInt("design_type", s.designType());
        tag.putInt("design_index", s.designIndex());
        return tag;
    }
    public static Optional<Loaded> load(CompoundTag tag) {
        // The owner retains the complete rejected envelope. Never silently erase future fields.
        if (!tag.getAllKeys().equals(java.util.Set.of("schema_version", "facing", "active", "inverted",
                "glow_inverted", "lamp", "strength", "remaining", "duration", "design_type", "design_index"))) {
            return Optional.empty();
        }
        if (!tag.contains("schema_version", Tag.TAG_INT) || tag.getInt("schema_version") != SCHEMA_VERSION
                || !tag.contains("facing", Tag.TAG_STRING)) return Optional.empty();
        for (String key : new String[]{"active", "inverted", "glow_inverted", "lamp"}) {
            if (!tag.contains(key, Tag.TAG_BYTE) || (tag.getByte(key) != 0 && tag.getByte(key) != 1)) return Optional.empty();
        }
        for (String key : new String[]{"strength", "design_type", "design_index"}) {
            if (!tag.contains(key, Tag.TAG_INT)) return Optional.empty();
        }
        if (!tag.contains("remaining", Tag.TAG_LONG) || !tag.contains("duration", Tag.TAG_LONG)) return Optional.empty();
        Direction facing = Direction.byName(tag.getString("facing"));
        if (facing == null) return Optional.empty();
        try {
            var snapshot = new AdvancedButtonState.Snapshot(tag.getBoolean("active"), tag.getBoolean("inverted"),
                    tag.getBoolean("glow_inverted"), tag.getBoolean("lamp"), tag.getInt("strength"),
                    tag.getLong("remaining"), tag.getLong("duration"), tag.getInt("design_type"), tag.getInt("design_index"));
            return Optional.of(new Loaded(AdvancedButtonState.restore(snapshot), facing));
        } catch (IllegalArgumentException malformed) { return Optional.empty(); }
    }
}
