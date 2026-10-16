// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Arrays;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** The seventeen GT-owned PlankData identities used by Loader L181–184. */
public enum NativeWoodStorageVariant {
    RUBBERWOOD(6, 0, "rubberwood", "planks_rubber"),
    MAPLE(7, 1, "maple", "planks_maple"),
    WILLOW(37, 2, "willow", "planks_willow"),
    BLUE_MAHOE(38, 3, "blue_mahoe", "planks_bluemahoe"),
    HAZEL(39, 4, "hazel", "planks_hazel"),
    CINNAMON(97, 5, "cinnamon", "planks_cinnamon"),
    COCONUT(98, 6, "coconut", "planks_coconut"),
    RAINBOWOOD(99, 7, "rainbowood", "planks_rainbowood"),
    COMPRESSED_WOOD(54, 8, "compressed_wood", "planks_compressed"),
    WOOD(55, 9, "wood", "planks_wood"),
    TREATED(62, 10, "treated", "planks_treated"),
    CRATE(63, 11, "crate", "crate"),
    DEAD(100, 12, "dead", "planks_dry"),
    ROTTEN(101, 13, "rotten", "planks_rotten"),
    MOSSY(102, 14, "mossy", "planks_mossy"),
    FROZEN(103, 15, "frozen", "planks_frozen"),
    BLUE_SPRUCE(239, 0, "blue_spruce", "planks_bluespruce");

    public static final String SOURCE_PATH = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private final int plankIndex;
    private final int plankVariant;
    private final String woodName;
    private final String texture;
    private final NamespacedId planksId;
    private final NamespacedId bookshelfId;
    private final NamespacedId bottleCrateId;

    NativeWoodStorageVariant(int plankIndex, int plankVariant, String woodName, String texture) {
        this.plankIndex = plankIndex;
        this.plankVariant = plankVariant;
        this.woodName = woodName;
        this.texture = "gt6modern:block/legacy/standalone/iconsets/" + texture;
        this.planksId = new NamespacedId("gt6modern", plankIndex == 239 ? "planks2" : "planks");
        this.bookshelfId = new NamespacedId("gt6modern", "machine/storage_item/"
            + (plankIndex == 100 ? "7900227" : Integer.toString(legacyBookshelfId())));
        this.bottleCrateId = new NamespacedId("gt6modern", "machine/storage_item/" + legacyBottleCrateId());
    }

    public int plankIndex() { return plankIndex; }
    public int plankVariant() { return plankVariant; }
    public String woodName() { return woodName; }
    public String texture() { return texture; }
    public NamespacedId planksId() { return planksId; }
    public NamespacedId bookshelfId() { return bookshelfId; }
    public NamespacedId bottleCrateId() { return bottleCrateId; }
    public int legacyBookshelfId() { return plankIndex < 100 ? 7000 + plankIndex
        : plankIndex < 200 ? 7900 + plankIndex - 100 : 7800 + plankIndex - 200; }
    public int legacyBottleCrateId() { return 8700 + plankIndex; }
    public int bookshelfSourceLine() { return plankIndex < 100 ? 181 : plankIndex < 200 ? 182 : 183; }
    public NamespacedId id(boolean bookshelf) { return bookshelf ? bookshelfId : bottleCrateId; }
    public int maxItemStack(boolean bookshelf) { return bookshelf && this == DEAD ? 64 : 16; }
    public boolean bookshelf(MachineCatalogEntry entry) { return bookshelfId.equals(entry.id()); }

    public static Optional<NativeWoodStorageVariant> forPlankIndex(int index) {
        return Arrays.stream(values()).filter(wood -> wood.plankIndex == index).findFirst();
    }

    /** Exact finite source identity; neither foreign index200 nor material lookalikes qualify. */
    public static Optional<NativeWoodStorageVariant> forEntry(MachineCatalogEntry entry) {
        if (entry == null || entry.family() != MachineFamily.STORAGE_ITEM
                || !SOURCE_PATH.equals(entry.sourcePath())
                || !"".equals(entry.materialId()) || !"".equals(entry.materialExpression())) return Optional.empty();
        for (var wood : values()) {
            boolean shelf = wood.bookshelfId.equals(entry.id());
            if ((shelf || wood.bottleCrateId.equals(entry.id()))
                    && entry.legacyId() == (shelf ? wood.legacyBookshelfId() : wood.legacyBottleCrateId())
                    && entry.sourceLine() == (shelf ? wood.bookshelfSourceLine() : 184)
                    && entry.legacyClass().equals(shelf ? "MultiTileEntityBookShelf" : "MultiTileEntityBottleCrate")) {
                return Optional.of(wood);
            }
        }
        return Optional.empty();
    }
}
