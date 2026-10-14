// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** The six vanilla plank identities registered by the pinned loader at line 181. */
public enum BookshelfVariant {
    OAK(7000, "7000226", "oak", 64),
    SPRUCE(7001, "7001", "spruce", 16),
    BIRCH(7002, "7002", "birch", 16),
    JUNGLE(7003, "7003", "jungle", 16),
    ACACIA(7004, "7004", "acacia", 16),
    DARK_OAK(7005, "7005", "dark_oak", 16);

    private final int legacyId;
    private final NamespacedId id;
    private final String woodName;
    private final NamespacedId planksId;
    private final int maxItemStack;

    BookshelfVariant(int legacyId, String idTail, String woodName, int maxItemStack) {
        this.legacyId = legacyId;
        this.id = new NamespacedId("gt6modern", "machine/storage_item/" + idTail);
        this.woodName = woodName;
        this.planksId = new NamespacedId("minecraft", woodName + "_planks");
        this.maxItemStack = maxItemStack;
    }

    public int legacyId() { return legacyId; }
    public NamespacedId id() { return id; }
    public String woodName() { return woodName; }
    public NamespacedId planksId() { return planksId; }

    /** Oak keeps the already shipped stack size; the five new identities use source 16. */
    public int maxItemStack() { return maxItemStack; }

    /** Matching the class alone would incorrectly enable other collapsed wood/material rows. */
    public static Optional<BookshelfVariant> forEntry(MachineCatalogEntry entry) {
        Objects.requireNonNull(entry, "entry");
        if (entry.family() != MachineFamily.STORAGE_ITEM
                || !entry.legacyClass().equals("MultiTileEntityBookShelf")) {
            return Optional.empty();
        }
        for (BookshelfVariant variant : values()) {
            if (variant.legacyId == entry.legacyId() && variant.id.equals(entry.id())) {
                return Optional.of(variant);
            }
        }
        return Optional.empty();
    }
}
