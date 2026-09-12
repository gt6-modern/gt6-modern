// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** Complete T127D catalog of concrete GT6 covers and their item-backed variants. */
public final class CompleteAttachmentCatalog {
    public static final String RESOURCE =
        "/org/gt6modern/core/attachment/generated/attachment-catalog.tsv";

    private final List<AttachmentCatalogEntry> entries;
    private final Map<AttachmentId, AttachmentCatalogEntry> byId;
    private final Map<NamespacedId, AttachmentCatalogEntry> byItem;

    public CompleteAttachmentCatalog(List<AttachmentCatalogEntry> definitions) {
        LinkedHashMap<AttachmentId, AttachmentCatalogEntry> ids = new LinkedHashMap<>();
        LinkedHashMap<NamespacedId, AttachmentCatalogEntry> items = new LinkedHashMap<>();
        definitions.stream().sorted().forEach(entry -> {
            if (ids.putIfAbsent(entry.id(), entry) != null) {
                throw new IllegalArgumentException("Duplicate attachment ID: " + entry.id());
            }
            entry.itemId().ifPresent(item -> {
                if (items.putIfAbsent(item, entry) != null) {
                    throw new IllegalArgumentException("Duplicate attachment item: " + item);
                }
            });
        });
        entries = List.copyOf(ids.values());
        byId = Collections.unmodifiableMap(ids);
        byItem = Collections.unmodifiableMap(items);
    }

    public static CompleteAttachmentCatalog loadDefault() {
        InputStream input = CompleteAttachmentCatalog.class.getResourceAsStream(RESOURCE);
        if (input == null) throw new IllegalStateException("Missing attachment catalog: " + RESOURCE);
        List<AttachmentCatalogEntry> values = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
            input, StandardCharsets.UTF_8
        ))) {
            if (!"schemaVersion\t1".equals(reader.readLine())) {
                throw new IllegalStateException("Unsupported attachment catalog header");
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] fields = line.split("\\t", -1);
                if (fields.length != 10) {
                    throw new IllegalStateException("Malformed attachment catalog row: " + fields.length);
                }
                values.add(new AttachmentCatalogEntry(
                    AttachmentId.parse(decode(fields[0])), decode(fields[1]),
                    AttachmentKind.valueOf(decode(fields[2])),
                    AttachmentHostRequirement.valueOf(decode(fields[3])),
                    optionalId(decode(fields[4])), optional(decode(fields[5])),
                    optional(decode(fields[6])), Long.parseLong(decode(fields[7])),
                    decode(fields[8]), Integer.parseInt(decode(fields[9]))
                ));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read attachment catalog", exception);
        }
        return new CompleteAttachmentCatalog(values);
    }

    public List<AttachmentCatalogEntry> entries() { return entries; }
    public Optional<AttachmentCatalogEntry> get(AttachmentId id) {
        return Optional.ofNullable(byId.get(Objects.requireNonNull(id, "id")));
    }
    public Optional<AttachmentCatalogEntry> byItem(NamespacedId itemId) {
        return Optional.ofNullable(byItem.get(Objects.requireNonNull(itemId, "itemId")));
    }
    public List<AttachmentCatalogEntry> itemBackedEntries() { return List.copyOf(byItem.values()); }

    public AttachmentRegistry createBehaviorRegistry() {
        AttachmentRegistry registry = new AttachmentRegistry();
        entries.forEach(entry -> registry.register(new CatalogAttachmentBehavior(entry)));
        // ISSUE-184: handwritten cover behaviors override data-driven defaults
        // for the IDs they own, providing real access-policy gating.
        registry.replace(new org.gt6modern.core.attachment.covers.CoverControllerBehavior());
        registry.replace(new org.gt6modern.core.attachment.covers.RedstoneEmitterCoverBehavior());
        registry.replace(new org.gt6modern.core.attachment.covers.ShutterCoverBehavior());
        return registry;
    }

    private static Optional<NamespacedId> optionalId(String value) {
        return optional(value).map(NamespacedId::parse);
    }

    private static Optional<String> optional(String value) {
        return value.isBlank() || value.equals("-") ? Optional.empty() : Optional.of(value);
    }

    private static String decode(String value) {
        if (value.equals("-")) return "";
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }
}
