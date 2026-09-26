// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/** One reviewed legacy ore-prefix/form definition. */
public record FormCatalogEntry(
    String path,
    String legacyId,
    boolean active,
    String category,
    String preMaterial,
    String postMaterial,
    String capabilityRule,
    String materialAmountExpression,
    int stackSize,
    ContentKind kind,
    Set<String> legacyTags,
    String sourceEntryKey
) {
    public FormCatalogEntry {
        requireText(path, "path");
        requireText(legacyId, "legacyId");
        requireText(category, "category");
        Objects.requireNonNull(preMaterial, "preMaterial");
        Objects.requireNonNull(postMaterial, "postMaterial");
        Objects.requireNonNull(capabilityRule, "capabilityRule");
        Objects.requireNonNull(materialAmountExpression, "materialAmountExpression");
        if (stackSize < 1 || stackSize > 64) {
            throw new IllegalArgumentException("Invalid form stack size: " + stackSize);
        }
        Objects.requireNonNull(kind, "kind");
        legacyTags = Collections.unmodifiableSet(new TreeSet<>(
            Objects.requireNonNull(legacyTags, "legacyTags")
        ));
        requireText(sourceEntryKey, "sourceEntryKey");
    }

    public String registryPath() {
        return MaterialFormKeys.FORM_PATH_PREFIX + path;
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }
}
