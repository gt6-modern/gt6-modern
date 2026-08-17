// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** Immutable canonical string fields used by behavior-owned configuration or state. */
public record AttachmentFields(Map<String, String> values) {
    private static final Pattern KEY = Pattern.compile("[a-z0-9_.-]+");
    private static final AttachmentFields EMPTY = new AttachmentFields(Map.of());

    public AttachmentFields {
        Objects.requireNonNull(values, "values");
        TreeMap<String, String> copy = new TreeMap<>();
        values.forEach((key, value) -> {
            Objects.requireNonNull(key, "field key");
            Objects.requireNonNull(value, "field value");
            if (!KEY.matcher(key).matches()) {
                throw new IllegalArgumentException("Invalid attachment field key: " + key);
            }
            if (value.isEmpty()) {
                throw new IllegalArgumentException("Attachment field value must not be empty");
            }
            copy.put(key, value);
        });
        values = Collections.unmodifiableMap(copy);
    }

    public static AttachmentFields empty() {
        return EMPTY;
    }

    public static AttachmentFields of(String key, String value) {
        return new AttachmentFields(Map.of(key, value));
    }

    public Optional<String> value(String key) {
        return Optional.ofNullable(values.get(key));
    }

    public String require(String key) {
        String value = values.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing attachment field: " + key);
        }
        return value;
    }

    public AttachmentFields with(String key, String value) {
        TreeMap<String, String> updated = new TreeMap<>(values);
        updated.put(key, value);
        return new AttachmentFields(updated);
    }
}
