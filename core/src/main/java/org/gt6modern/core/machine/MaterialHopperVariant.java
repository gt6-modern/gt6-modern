// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** The two finite L145/L146 products of the pinned sixty-material metalset. */
public record MaterialHopperVariant(MachineCatalogEntry entry, Kind kind, MaterialId materialId) {
    private static final String SOURCE_PATH = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";

    public enum Kind { ORDINARY, QUEUE }

    public boolean ordinary() { return kind == Kind.ORDINARY; }
    public boolean queue() { return kind == Kind.QUEUE; }
    public boolean glowing() { return RuleMaterialProfiles.require(materialId).hasProperty("GLOWING"); }
    /** Keep the two published representatives legal in existing player and Ender Chest inventories. */
    public int maxItemStack() { return entry.legacyId() == (ordinary() ? 8000 : 8200) ? 64 : 16; }

    // Loader L186–245 tenth argument, indexed by aID, not call order.
    private static final int[] SOURCE_SLOTS = {
        1, 4, 6, 6, 18, 4, 5, 9, 4, 3, 5, 9, 12, 14, 27,
        36, 2, 27, 6, 7, 8, 4, 3, 5, 8, 7, 36, 9, 36, 36,
        18, 27, 36, 36, 36, 27, 36, 3, 4, 6, 9, 36, 18, 7, 9,
        18, 6, 2, 27, 8, 36, 12, 12, 9, 6, 27, 5, 4, 5, 36
    };

    public int slots() {
        return Math.max(queue() ? 2 : 1, SOURCE_SLOTS[entry.legacyId() - (queue() ? 8200 : 8000)]);
    }

    public static List<MaterialHopperVariant> all() {
        return MachineCatalog.loadDefault().entries().stream().map(MaterialHopperVariant::forEntry)
            .flatMap(Optional::stream).toList();
    }

    public static Optional<MaterialHopperVariant> forEntry(MachineCatalogEntry entry) {
        if (entry == null || entry.family() != MachineFamily.STORAGE_ITEM
                || !SOURCE_PATH.equals(entry.sourcePath())) return Optional.empty();
        Kind kind;
        int base;
        String oldTail;
        if (entry.sourceLine() == 145 && entry.legacyClass().equals("MultiTileEntityHopper")) {
            kind = Kind.ORDINARY; base = 8000; oldTail = "8000190";
        } else if (entry.sourceLine() == 146 && entry.legacyClass().equals("MultiTileEntityQueueHopper")) {
            kind = Kind.QUEUE; base = 8200; oldTail = "8200191";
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
        return Optional.of(new MaterialHopperVariant(entry, kind, MaterialId.parse(entry.materialId())));
    }
}
