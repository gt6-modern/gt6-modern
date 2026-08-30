// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G-W-END (D122; renumbers the void predeclared D103) End-dimension material catalog: the four legacy
 * identities required by the End small-ore and large-vein registrations
 * (Loader_Worldgen.java L836-L845, L904-L919) that were still missing
 * after the D089/D092 batches (platinum/iridium/palladium exist in the
 * bulk catalog; cooperite/sperrylite/coltan in LargeVeinMaterials).
 *
 * <p>No {@code MORTAR_GRINDABLE} anywhere in this catalog: the legacy
 * registrations (MT.java L744/L696 G_INGOT_MACHINE_ORES for Nq/Ke,
 * metalore/L1824 G_INGOT_ORES for Endium, valgemelec/L1434 G_GEM_ORES
 * for Sugilite) carry no MORTAR flag - TD.java L601-L610 tag groups do
 * not include it - so no End material may enable the mortar recipe
 * path (R1 review finding 1).
 *
 * <p>Entries are locked to the T120 material catalog
 * ({@code migration/generated/material-catalog.json}): colors are the
 * legacy RGBA factory arguments, thermal points follow the legacy
 * {@code heat()} semantics (no {@code heat()} call keeps the legacy
 * defaults 1000 K / 3000 K, OreDictMaterial.java L248), and compositions
 * are the legacy {@code setMcfg}/{@code uumMcfg} unit ratios. Components
 * may reference not-yet-registered materials (D081 precedent).</p>
 */
public final class EndMaterials {

    // MT.Nq, legacy id 1740, MT.java L744:
    // element( 1740, "Naquadah", "Nq", 174, 352, 1500, 3000, 21.0, SET_RAD,
    //   50, 50, 50, 255, G_INGOT_MACHINE_ORES, UUM, METAL, SMITHABLE,
    //   MELTING, MOLTEN, EXTRUDER, "Unseptquadium")
    public static final Material NAQUADAH = Material.element(
        MaterialId.gt6Modern("naquadah"),
        new ElementStats("Nq", 174, 352),
        new ThermalProperties(1500, 3000),
        new RgbaColor(50, 50, 50, 255),
        Set.of(
            MaterialTags.METAL,
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS,
            MaterialTags.MOLTEN
        )
    );

    // MT.Ke, legacy id 1260, MT.java L696:
    // element( 1260, "Trinium", "Ke", 126, 192, 2645, 4523, 1.06874,
    //   SET_COPPER, 234, 234, 234, 255, G_INGOT_MACHINE_ORES, UUM, METAL,
    //   SMITHABLE, MELTING, MOLTEN, EXTRUDER, "Unbihexium")
    public static final Material TRINIUM = Material.element(
        MaterialId.gt6Modern("trinium"),
        new ElementStats("Ke", 126, 192),
        new ThermalProperties(2645, 4523),
        new RgbaColor(234, 234, 234, 255),
        Set.of(
            MaterialTags.METAL,
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS,
            MaterialTags.MOLTEN
        )
    );

    // MT.Endium, legacy id 8736, MT.java L1824:
    // metalore( 8736, "Endium", SET_SHINY, 169, 215, 254, MAGICAL,
    //   "HeeEndium").qual(3, 12.0, 256, 3)
    public static final Material ENDIUM = Material.simple(
        MaterialId.gt6Modern("endium"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(169, 215, 254, 255),
        Set.of(
            MaterialTags.METAL,
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS
        )
    );

    // MT.Sugilite, legacy id 8463, MT.java L1434:
    // valgemelec( 8463, "Sugilite", SET_LAPIS, 153, 100, 196, 255)
    //   .lens(DYE_INDEX_Purple)
    //   .uumMcfg( 0, K, 1*U, Na, 2*U, MnO2, 2*U, Li, 3*U, SiO2, 36*U, O, 2*U)
    //   // KNa2(Fe,Mn,Al)2Li3Si12O30
    public static final Material SUGILITE = Material.alloy(
        MaterialId.gt6Modern("sugilite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(153, 100, 196, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("potassium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sodium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("pyrolusite"), 2),
            new MaterialComponent(MaterialId.gt6Modern("lithium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 36),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
        )
    );

    private EndMaterials() {
    }

    public static List<Material> values() {
        return List.of(NAQUADAH, TRINIUM, ENDIUM, SUGILITE);
    }

}
