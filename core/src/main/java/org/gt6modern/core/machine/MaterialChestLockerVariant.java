// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** The three finite L132/L133/L138 families, backed by the generated pinned material identities. */
public record MaterialChestLockerVariant(MachineCatalogEntry entry, Kind kind, MaterialId materialId) {
    public enum Kind { CHEST, WOOD_CHEST, LOCKER }

    public boolean chest() { return metalChest() || woodChest(); }
    public boolean metalChest() { return kind == Kind.CHEST; }
    public boolean woodChest() { return kind == Kind.WOOD_CHEST; }
    public boolean locker() { return kind == Kind.LOCKER; }
    /** The source Chest renderer has no GLOWING branch; only Locker colored faces glow. */
    public boolean glowing() { return locker() && RuleMaterialProfiles.require(materialId).hasProperty("GLOWING"); }
    public int maxItemStack() { return entry.legacyId() == (woodChest() ? 500 : metalChest() ? 0 : 7300) ? 64 : 16; }

    public static List<MaterialChestLockerVariant> all() {
        return MachineCatalog.loadDefault().entries().stream().map(MaterialChestLockerVariant::forEntry)
            .flatMap(Optional::stream).toList();
    }

    public static Optional<MaterialChestLockerVariant> forEntry(MachineCatalogEntry entry) {
        if (entry == null || entry.family() != MachineFamily.STORAGE_ITEM) return Optional.empty();
        Kind kind;
        int base;
        String oldTail;
        if (entry.sourceLine() == 132 && entry.legacyClass().equals("MultiTileEntityChest")) {
            kind = Kind.CHEST; base = 0; oldTail = "0177";
        } else if (entry.sourceLine() == 133 && entry.legacyClass().equals("MultiTileEntityChest")) {
            kind = Kind.WOOD_CHEST; base = 500; oldTail = "500178";
        } else if (entry.sourceLine() == 138 && entry.legacyClass().equals("MultiTileEntityLocker")) {
            kind = Kind.LOCKER; base = 7300; oldTail = "7300183";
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
        return Optional.of(new MaterialChestLockerVariant(entry, kind, MaterialId.parse(entry.materialId())));
    }
}
