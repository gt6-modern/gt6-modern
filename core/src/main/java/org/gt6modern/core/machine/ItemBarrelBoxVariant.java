// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.registry.NamespacedId;

/** Exactly the seventeen existing Loader L155–172 identities; not a catalog expansion. */
public enum ItemBarrelBoxVariant {
    LEAD(6998, 155, "wood", 5000, 3, 100, "plankAnyWood", "lead"),
    BISMUTH(6992, 156, "wood", 5000, 3, 100, "plankAnyWood", "bismuth"),
    BRONZE(6991, 157, "wood", 5000, 3, 100, "plankAnyWood", "bronze"),
    BRASS(6990, 158, "wood", 5000, 3, 100, "plankAnyWood", "brass"),
    TREATED(6999, 159, "wood_treated", 10000, 3, 100, "plate", "ANY.Iron"),
    SKYROOT(6983, 160, "skyroot", 10000, 4, 100, "plankSkyroot", "ANY.Iron"),
    WEEDWOOD(6989, 161, "weedwood", 5000, 4, 0, "plankWeedwood", "syrmorite"),
    LIVINGWOOD(6988, 162, "livingwood", 10000, 3, 100, "plate", "ANY.Iron"),
    DREAMWOOD(6987, 163, "dreamwood", 10000, 5, 0, "plate", "ANY.MagicIron"),
    SHIMMERWOOD(6986, 164, "shimmerwood", 10000, 5, 0, "plate", "ANY.MagicIron"),
    IRONWOOD(6997, 165, "ironwood", 10000, 4, 0, "plate", "ANY.Iron"),
    GREATWOOD(6985, 166, "greatwood", 10000, 3, 100, "plate", "ANY.Iron"),
    SILVERWOOD(6984, 167, "silverwood", 10000, 5, 0, "plate", "ANY.MagicIron"),
    BOX_1024(6996, 169, "plastic", 1024, 4, 0, "plate", "plastic"),
    BOX_512(6995, 170, "plastic", 512, 4, 0, "plate", "plastic"),
    BOX_256(6994, 171, "plastic", 256, 4, 0, "plate", "plastic"),
    BOX_128(6993, 172, "plastic", 128, 4, 0, "plate", "plastic");

    public static final String SOURCE_PATH = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private final int legacyId, sourceLine, capacity, hardness, fire;
    private final MaterialId materialId;
    private final NamespacedId id;
    private final String plankInput, fasteningMaterial;
    ItemBarrelBoxVariant(int legacyId, int sourceLine, String material, int capacity, int hardness,
            int fire, String plankInput, String fasteningMaterial) {
        this.legacyId = legacyId; this.sourceLine = sourceLine; this.capacity = capacity;
        this.hardness = hardness; this.fire = fire; this.plankInput = plankInput;
        this.fasteningMaterial = fasteningMaterial; this.materialId = MaterialId.gt6Modern(material);
        this.id = NamespacedId.parse("gt6modern:machine/storage_item/" + legacyId);
    }
    public int legacyId() { return legacyId; }
    public int sourceLine() { return sourceLine; }
    public int capacity() { return capacity; }
    public int hardness() { return hardness; }
    public int fire() { return fire; }
    public MaterialId materialId() { return materialId; }
    public NamespacedId id() { return id; }
    public String plankInput() { return plankInput; }
    public String fasteningMaterial() { return fasteningMaterial; }
    public boolean box() { return sourceLine >= 169; }
    public boolean nativeRecipe() { return this != SKYROOT && this != WEEDWOOD; }
    /** Historical modern empty stacks64 are retained; portable payload uses the shared max-stack1. */
    public int maxItemStack() { return 64; }
    /** Source aUtilWood reports clamped material quality, but redstoneLight does not require a tool. */
    public int sourceHarvestLevel() { return Math.clamp(RuleMaterialProfiles.require(materialId).toolQuality(), 0, 15); }
    public MachineCatalogEntry entry() { return MachineCatalog.loadDefault().get(id).orElseThrow(); }
    public List<String> pattern() {
        return switch (this) {
            case BOX_1024 -> List.of("dPT", "PCP", "TPT");
            case BOX_512 -> List.of("TPd", "PCP", "TPT");
            case BOX_256 -> List.of("TPT", "PCP", "dPT");
            case BOX_128 -> List.of("TPT", "PCP", "TPd");
            default -> List.of("rCs", "PSP", "PSP");
        };
    }
    /** Source reset only: input state is discarded, never migrated to the destination. */
    public ItemBarrelBoxVariant resetTarget() {
        return switch (this) {
            case BOX_1024 -> BOX_128; case BOX_128 -> BOX_256;
            case BOX_256 -> BOX_512; case BOX_512 -> BOX_1024;
            default -> throw new IllegalStateException("Only plastic boxes have reset conversions");
        };
    }
    public int resetSourceLine() {
        return switch (this) {
            case BOX_512 -> 175; case BOX_256 -> 176; case BOX_128 -> 177; case BOX_1024 -> 178;
            default -> throw new IllegalStateException("Only plastic boxes have reset conversions");
        };
    }
    public static Optional<ItemBarrelBoxVariant> forEntry(MachineCatalogEntry entry) {
        if (entry == null || entry.family() != MachineFamily.STORAGE_ITEM || !SOURCE_PATH.equals(entry.sourcePath())) return Optional.empty();
        return Arrays.stream(values()).filter(v -> v.id.equals(entry.id()) && v.legacyId == entry.legacyId()
            && v.sourceLine == entry.sourceLine() && v.materialId.toString().equals(entry.materialId())
            && entry.legacyClass().equals(v.box() ? "MultiTileEntityMassStorageBox" : "MultiTileEntityMassStorageBarrel")
            && java.util.Objects.equals(entry.materialExpression(), v.entry().materialExpression())).findFirst();
    }
}
