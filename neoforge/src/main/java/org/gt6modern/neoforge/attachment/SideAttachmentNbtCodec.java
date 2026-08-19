// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.SideAttachmentSetSnapshot;
import org.gt6modern.core.attachment.SideAttachmentVisualSnapshot;

/** Strict NBT boundary for complete saved state and deliberately smaller client visuals. */
public final class SideAttachmentNbtCodec {
    private static final String SCHEMA_VERSION = "schema_version";
    private static final String SOURCE_REVISION = "source_revision";
    private static final String SIDES = "sides";
    private static final String SIDE = "side";
    private static final String ID = "id";
    private static final String CONFIGURATION = "configuration";
    private static final String STATE = "state";
    private static final String VISUAL = "visual";

    private SideAttachmentNbtCodec() {
    }

    public static CompoundTag writePersistent(SideAttachmentSetSnapshot snapshot) {
        CompoundTag root = new CompoundTag();
        root.putInt(SCHEMA_VERSION, snapshot.schemaVersion());
        ListTag sides = new ListTag();
        for (AttachmentSide side : AttachmentSide.stableOrder()) {
            SideAttachment attachment = snapshot.attachments().get(side);
            if (attachment == null) {
                continue;
            }
            CompoundTag entry = identity(side, attachment.id());
            entry.put(CONFIGURATION, writeFields(attachment.configuration()));
            entry.put(STATE, writeFields(attachment.state()));
            sides.add(entry);
        }
        root.put(SIDES, sides);
        return root;
    }

    public static SideAttachmentSetSnapshot readPersistent(CompoundTag root) {
        requireCompound(root);
        int schemaVersion = requireInt(root, SCHEMA_VERSION);
        requireCurrent(schemaVersion, SideAttachmentSetSnapshot.CURRENT_SCHEMA_VERSION, "saved");
        EnumMap<AttachmentSide, SideAttachment> attachments = new EnumMap<>(
            AttachmentSide.class
        );
        for (CompoundTag entry : entries(root)) {
            AttachmentSide side = readUniqueSide(entry, attachments.keySet());
            AttachmentId id = readId(entry);
            attachments.put(side, new SideAttachment(
                id,
                readFields(entry, CONFIGURATION),
                readFields(entry, STATE)
            ));
        }
        return new SideAttachmentSetSnapshot(schemaVersion, attachments);
    }

    public static CompoundTag writeVisual(SideAttachmentVisualSnapshot snapshot) {
        CompoundTag root = new CompoundTag();
        root.putInt(SCHEMA_VERSION, snapshot.schemaVersion());
        root.putLong(SOURCE_REVISION, snapshot.sourceRevision());
        ListTag sides = new ListTag();
        for (AttachmentSide side : AttachmentSide.stableOrder()) {
            AttachmentVisual visual = snapshot.attachments().get(side);
            if (visual == null) {
                continue;
            }
            CompoundTag entry = identity(side, visual.id());
            entry.put(VISUAL, writeFields(visual.fields()));
            sides.add(entry);
        }
        root.put(SIDES, sides);
        return root;
    }

    public static SideAttachmentVisualSnapshot readVisual(CompoundTag root) {
        requireCompound(root);
        int schemaVersion = requireInt(root, SCHEMA_VERSION);
        requireCurrent(
            schemaVersion,
            SideAttachmentVisualSnapshot.CURRENT_SCHEMA_VERSION,
            "visual"
        );
        if (!root.contains(SOURCE_REVISION, Tag.TAG_LONG)) {
            throw new IllegalArgumentException("Missing attachment visual source revision");
        }
        long sourceRevision = root.getLong(SOURCE_REVISION);
        EnumMap<AttachmentSide, AttachmentVisual> visuals = new EnumMap<>(
            AttachmentSide.class
        );
        for (CompoundTag entry : entries(root)) {
            AttachmentSide side = readUniqueSide(entry, visuals.keySet());
            visuals.put(side, new AttachmentVisual(
                readId(entry),
                readFields(entry, VISUAL)
            ));
        }
        return new SideAttachmentVisualSnapshot(schemaVersion, sourceRevision, visuals);
    }

    private static CompoundTag identity(AttachmentSide side, AttachmentId id) {
        CompoundTag entry = new CompoundTag();
        entry.putString(SIDE, side.serializedName());
        entry.putString(ID, id.toString());
        return entry;
    }

    private static CompoundTag writeFields(AttachmentFields fields) {
        CompoundTag tag = new CompoundTag();
        fields.values().forEach(tag::putString);
        return tag;
    }

    private static AttachmentFields readFields(CompoundTag entry, String key) {
        if (!entry.contains(key, Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Missing attachment field group: " + key);
        }
        CompoundTag tag = entry.getCompound(key);
        Map<String, String> fields = new java.util.TreeMap<>();
        for (String field : tag.getAllKeys()) {
            if (!tag.contains(field, Tag.TAG_STRING)) {
                throw new IllegalArgumentException(
                    "Attachment field must be a string: " + key + '.' + field
                );
            }
            fields.put(field, tag.getString(field));
        }
        return new AttachmentFields(fields);
    }

    private static java.util.List<CompoundTag> entries(CompoundTag root) {
        if (!root.contains(SIDES, Tag.TAG_LIST)) {
            throw new IllegalArgumentException("Missing attachment side list");
        }
        ListTag list = root.getList(SIDES, Tag.TAG_COMPOUND);
        java.util.ArrayList<CompoundTag> entries = new java.util.ArrayList<>(list.size());
        for (int index = 0; index < list.size(); index++) {
            entries.add(list.getCompound(index));
        }
        return java.util.List.copyOf(entries);
    }

    private static AttachmentSide readUniqueSide(
        CompoundTag entry,
        Set<AttachmentSide> existing
    ) {
        if (!entry.contains(SIDE, Tag.TAG_STRING)) {
            throw new IllegalArgumentException("Missing attachment side name");
        }
        AttachmentSide side = AttachmentSide.parse(entry.getString(SIDE));
        if (existing.contains(side)) {
            throw new IllegalArgumentException("Duplicate attachment side: " + side);
        }
        return side;
    }

    private static AttachmentId readId(CompoundTag entry) {
        if (!entry.contains(ID, Tag.TAG_STRING)) {
            throw new IllegalArgumentException("Missing attachment identity");
        }
        return AttachmentId.parse(entry.getString(ID));
    }

    private static int requireInt(CompoundTag root, String key) {
        if (!root.contains(key, Tag.TAG_INT)) {
            throw new IllegalArgumentException("Missing attachment integer: " + key);
        }
        return root.getInt(key);
    }

    private static void requireCurrent(int actual, int expected, String kind) {
        if (actual != expected) {
            throw new IllegalArgumentException(
                "Unsupported attachment " + kind + " schema: " + actual
            );
        }
    }

    private static void requireCompound(CompoundTag root) {
        if (root == null) {
            throw new NullPointerException("root");
        }
    }
}
