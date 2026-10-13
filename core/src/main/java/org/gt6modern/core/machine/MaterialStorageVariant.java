// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** The two finite L143/L144 families, backed by the generated pinned material identities. */
public record MaterialStorageVariant(MachineCatalogEntry entry, Kind kind, MaterialId materialId) {
    public enum Kind { BOOKSHELF, BOTTLE_CRATE }

    public boolean bookshelf() { return kind == Kind.BOOKSHELF; }
    public boolean magical() { return RuleMaterialProfiles.require(materialId).hasProperty("MAGICAL"); }
    public boolean glowing() { return RuleMaterialProfiles.require(materialId).hasProperty("GLOWING"); }
    public int maxItemStack() { return entry.legacyId() == (bookshelf() ? 7100 : 8600) ? 64 : 16; }

    public static List<MaterialStorageVariant> all() {
        return MachineCatalog.loadDefault().entries().stream().map(MaterialStorageVariant::forEntry)
            .flatMap(Optional::stream).toList();
    }

    public static Optional<MaterialStorageVariant> forEntry(MachineCatalogEntry entry) {
        if (entry == null || entry.family() != MachineFamily.STORAGE_ITEM) return Optional.empty();
        Kind kind;
        int base;
        String oldTail;
        if (entry.sourceLine() == 143 && entry.legacyClass().equals("MultiTileEntityBookShelf")) {
            kind = Kind.BOOKSHELF; base = 7100; oldTail = "7100188";
        } else if (entry.sourceLine() == 144 && entry.legacyClass().equals("MultiTileEntityBottleCrate")) {
            kind = Kind.BOTTLE_CRATE; base = 8600; oldTail = "8600189";
        } else return Optional.empty();
        int offset = entry.legacyId() - base;
        if (offset < 0 || offset >= 60 || !entry.id().toString().equals(
                "gt6modern:machine/storage_item/" + (offset == 0 ? oldTail : Integer.toString(entry.legacyId())))) {
            return Optional.empty();
        }
        // Reject a lookalike entry carrying another material: the generated catalog is authoritative.
        var canonical = MachineCatalog.loadDefault().get(entry.id()).orElse(null);
        if (canonical == null || entry.materialId() == null || entry.materialId().isBlank()
                || !canonical.materialId().equals(entry.materialId())
                || !canonical.materialExpression().equals(entry.materialExpression())) return Optional.empty();
        return Optional.of(new MaterialStorageVariant(entry, kind, MaterialId.parse(entry.materialId())));
    }
}
