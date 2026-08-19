// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import java.util.Objects;

/** One stable modern identity replacing a legacy standalone/meta item entry. */
public record StandaloneItemCatalogEntry(
    String registryPath,
    String legacyIdentity,
    String enUs,
    String zhCn,
    String family,
    String obtainability,
    String stateOwnership,
    int stackSize,
    String commonTag,
    String sourceEntryKey,
    int sourceLine,
    String evidence
) {
    public StandaloneItemCatalogEntry {
        requireText(registryPath, "registryPath");
        requireText(legacyIdentity, "legacyIdentity");
        requireText(enUs, "enUs");
        requireText(zhCn, "zhCn");
        requireText(family, "family");
        requireText(obtainability, "obtainability");
        requireText(stateOwnership, "stateOwnership");
        if (stackSize < 1 || stackSize > 64) {
            throw new IllegalArgumentException("Invalid item stack size: " + stackSize);
        }
        requireText(commonTag, "commonTag");
        requireText(sourceEntryKey, "sourceEntryKey");
        if (sourceLine < 1) throw new IllegalArgumentException("sourceLine must be positive");
        requireText(evidence, "evidence");
    }

    private static void requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) throw new IllegalArgumentException(field + " must not be blank");
    }
}
