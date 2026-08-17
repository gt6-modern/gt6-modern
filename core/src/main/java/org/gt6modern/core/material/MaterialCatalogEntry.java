// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Objects;

/** Lossless Phase 12 material identity record; forms and registrations are separate concerns. */
public record MaterialCatalogEntry(
    MaterialId id,
    String legacySymbol,
    String legacyId,
    String oreDictionaryName,
    String factory,
    MaterialCatalogFamily family,
    MaterialCatalogOwnership ownership,
    String resolution,
    String sourceEntryKey,
    List<String> aliases,
    List<String> factoryArgumentExpressions,
    List<String> propertyCallExpressions,
    String definitionSha256,
    int sourceLine
) {
    public MaterialCatalogEntry {
        Objects.requireNonNull(id, "id");
        requireText(legacySymbol, "legacySymbol");
        requireText(legacyId, "legacyId");
        requireText(oreDictionaryName, "oreDictionaryName");
        requireText(factory, "factory");
        Objects.requireNonNull(family, "family");
        Objects.requireNonNull(ownership, "ownership");
        requireText(resolution, "resolution");
        requireText(sourceEntryKey, "sourceEntryKey");
        aliases = List.copyOf(Objects.requireNonNull(aliases, "aliases"));
        factoryArgumentExpressions = List.copyOf(Objects.requireNonNull(
            factoryArgumentExpressions, "factoryArgumentExpressions"
        ));
        propertyCallExpressions = List.copyOf(Objects.requireNonNull(
            propertyCallExpressions, "propertyCallExpressions"
        ));
        if (!definitionSha256.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Invalid material definition SHA-256");
        }
        if (sourceLine < 1) {
            throw new IllegalArgumentException("Material source line must be positive");
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }
}
