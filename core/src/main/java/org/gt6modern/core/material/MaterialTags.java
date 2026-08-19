// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

/** Starter semantic tags required by the first material/form processing slice. */
public final class MaterialTags {
    public static final MaterialTag METAL = MaterialTag.gt6Modern("category/metal");
    public static final MaterialTag ORE_FORMS = MaterialTag.gt6Modern("forms/ore");
    public static final MaterialTag DUST_FORMS = MaterialTag.gt6Modern("forms/dust");
    public static final MaterialTag INGOT_FORMS = MaterialTag.gt6Modern("forms/ingot");
    public static final MaterialTag DECOMPOSABLE =
        MaterialTag.gt6Modern("processing/decomposable");
    public static final MaterialTag FURNACE_SMELTABLE =
        MaterialTag.gt6Modern("processing/furnace_smeltable");
    public static final MaterialTag NEVER_FURNACE =
        MaterialTag.gt6Modern("processing/never_furnace");
    public static final MaterialTag MORTAR_GRINDABLE =
        MaterialTag.gt6Modern("processing/mortar_grindable");
    public static final MaterialTag MOLTEN = MaterialTag.gt6Modern("state/molten");
    public static final MaterialTag SOFT = MaterialTag.gt6Modern("property/soft");
    public static final MaterialTag MAGNETIC_PASSIVE =
        MaterialTag.gt6Modern("property/magnetic_passive");
    public static final MaterialTag SOLDERING_MATERIAL =
        MaterialTag.gt6Modern("property/soldering_material");

    private MaterialTags() {
    }
}
