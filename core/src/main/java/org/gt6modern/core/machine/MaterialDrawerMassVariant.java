// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.registry.NamespacedId;

/** The two finite L140/L141 products of the pinned sixty-material metalset. */
public record MaterialDrawerMassVariant(MachineCatalogEntry entry, Kind kind, MaterialId materialId) {
    private static final String SOURCE_PATH = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";

    public enum Kind { DRAWER, STANDARD_MASS_STORAGE }

    public boolean drawer() { return kind == Kind.DRAWER; }
    public boolean standardMassStorage() { return kind == Kind.STANDARD_MASS_STORAGE; }
    public boolean glowing() { return RuleMaterialProfiles.require(materialId).hasProperty("GLOWING"); }
    /** Keep the two published representatives legal in existing player and Ender Chest inventories. */
    public int maxItemStack() { return entry.legacyId() == (drawer() ? 4000 : 6000) ? 64 : 16; }

    public NamespacedId metalChestId() {
        int offset = entry.legacyId() - (drawer() ? 4000 : 6000);
        return NamespacedId.parse("gt6modern:machine/storage_item/" + (offset == 0 ? "0177" : Integer.toString(offset)));
    }

    public static List<MaterialDrawerMassVariant> all() {
        return MachineCatalog.loadDefault().entries().stream().map(MaterialDrawerMassVariant::forEntry)
            .flatMap(Optional::stream).toList();
    }

    public static Optional<MaterialDrawerMassVariant> forEntry(MachineCatalogEntry entry) {
        if (entry == null || entry.family() != MachineFamily.STORAGE_ITEM
                || !SOURCE_PATH.equals(entry.sourcePath())) return Optional.empty();
        Kind kind;
        int base;
        String oldTail;
        if (entry.sourceLine() == 140 && entry.legacyClass().equals("MultiTileEntityDrawerQuad")) {
            kind = Kind.DRAWER; base = 4000; oldTail = "4000185";
        } else if (entry.sourceLine() == 141 && entry.legacyClass().equals("MultiTileEntityMassStorageStandard")) {
            kind = Kind.STANDARD_MASS_STORAGE; base = 6000; oldTail = "6000186";
        } else return Optional.empty();
        int offset = entry.legacyId() - base;
        if (offset < 0 || offset >= 60 || !entry.id().toString().equals(
                "gt6modern:machine/storage_item/" + (offset == 0 ? oldTail : Integer.toString(entry.legacyId())))) {
            return Optional.empty();
        }
        var canonical = MachineCatalog.loadDefault().get(entry.id()).orElse(null);
        if (canonical == null || entry.materialId() == null || entry.materialId().isBlank()
                || !entry.materialId().equals(canonical.materialId())
                || !java.util.Objects.equals(entry.materialExpression(), canonical.materialExpression())) return Optional.empty();
        return Optional.of(new MaterialDrawerMassVariant(entry, kind, MaterialId.parse(entry.materialId())));
    }
}
