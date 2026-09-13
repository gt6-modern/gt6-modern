// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * P12-F03: alkali-metal and salt-family dust materials consumed or produced by
 * the reviewed Mixer hydration / Electrolyzer water-electrolysis slices
 * (batch-010). All metadata is transcribed from the pinned MT.java entries
 * cited per constant.
 *
 * <p>Thermal values and tag sets are locked to the pinned legacy source
 * (gregapi/data/MT.java @ 3703e403): the {@code dust}/{@code dustdcmp}/
 * {@code dustelec} factories put {@code G_DUST + MORTAR}, the dcmp family adds
 * {@code DECOMPOSABLE}, and single-argument {@code heat(m)} means boiling =
 * 2 * melting (OreDictMaterial heat semantics, same rule as
 * ChemistryMaterialsTest). Form capability is deliberately restricted to
 * {@code DUST_FORMS} (4 dust variants each) per the reviewed registration
 * plan; legacy INGOTS/G_INGOT carriers stay out until their own form batch.
 *
 * <p>Na/K/Si elemental materials are in this class because the t87 runtime
 * probe confirmed they are NOT in GeneratedBulkMaterials.
 */
public final class SaltFamilyMaterials {
    // MT.java L399: Na = alkali( 110, "Sodium", "Na", 11, 11, 370, 1156, 0.971,
    // SET_ROUGH, 0, 0, 150); alkali puts METAL + MOLTEN.
    public static final Material SODIUM = Material.element(
        MaterialId.gt6Modern("sodium"),
        new ElementStats("Na", 11, 11),
        new ThermalProperties(370, 1156),
        new RgbaColor(0, 0, 150, 255),
        Set.of(MaterialTags.METAL, MaterialTags.DUST_FORMS, MaterialTags.MOLTEN)
    );

    // MT.java L407: K = alkali( 190, "Potassium", "K", 19, 20, 336, 1032, 0.862,
    // SET_ROUGH, 250, 250, 250); alkali puts METAL + MOLTEN.
    public static final Material POTASSIUM = Material.element(
        MaterialId.gt6Modern("potassium"),
        new ElementStats("K", 19, 20),
        new ThermalProperties(336, 1032),
        new RgbaColor(250, 250, 250, 255),
        Set.of(MaterialTags.METAL, MaterialTags.DUST_FORMS, MaterialTags.MOLTEN)
    );

    // MT.java L402: Si = metalloid( 140, "Silicon", "Si", 14, 14, 1687, 3538,
    // 2.3296, SET_COPPER, 60, 60, 80, 255, ..., CRYSTALLOGEN); metalloid puts
    // MOLTEN and grants MORTAR only when meltingPoint <= 1200 (1687 > 1200).
    public static final Material SILICON = Material.element(
        MaterialId.gt6Modern("silicon"),
        new ElementStats("Si", 14, 14),
        new ThermalProperties(1687, 3538),
        new RgbaColor(60, 60, 80, 255),
        Set.of(MaterialTags.METAL, MaterialTags.DUST_FORMS, MaterialTags.MOLTEN)
    );

    // MT.java L1090: MnO2 = oredustdcmp( 9126, "Pyrolusite", SET_DULL, 50, 50, 70,
    // 255, MELTING, INGOTS, MORTAR, MAGNETIC_PASSIVE).setSmelting(Mn, 3*U4).heat( 808, 2334).
    public static final Material MANGANESE_DIOXIDE = Material.simple(
        MaterialId.gt6Modern("manganese_dioxide"),
        new ThermalProperties(808, 2334),
        new RgbaColor(50, 50, 70, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE, MaterialTags.MAGNETIC_PASSIVE)
    );

    // MT.java L1126: LiOH = dustelec( 8032, "Lithium Hydroxide", SET_CUBE,
    // 222, 202, 250, 255).heat( 735, 1197); dustelec chain puts G_DUST + MORTAR
    // + DECOMPOSABLE (+ ELECTROLYSER, not modeled yet).
    public static final Material LITHIUM_HYDROXIDE = Material.simple(
        MaterialId.gt6Modern("lithium_hydroxide"),
        new ThermalProperties(735, 1197),
        new RgbaColor(222, 202, 250, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE)
    );

    // MT.java L1100: MgCl2 = oredustdcmp( 8018, "Magnesium Chloride", SET_CUBE,
    // 235, 235, 250, 255, MELTING, MOLTEN, INGOTS).heat( 987, 1685); the
    // oredustdcmp chain carries DECOMPOSABLE but no MORTAR.
    public static final Material MAGNESIUM_CHLORIDE = Material.simple(
        MaterialId.gt6Modern("magnesium_chloride"),
        new ThermalProperties(987, 1685),
        new RgbaColor(235, 235, 250, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE,
            MaterialTags.MOLTEN)
    );

    // MT.java L3763: Bischofite = oredustdcmp( 9221, "Bischofite", SET_ROUGH,
    // 99, 104, 118, 255, MORTAR, BLACKLISTED_SMELTER); no heat() call, so the
    // legacy defaults 1000/3000 apply.
    public static final Material BISCHOFITE = Material.simple(
        MaterialId.gt6Modern("bischofite"),
        new ThermalProperties(1000, 3000),
        new RgbaColor(99, 104, 118, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE)
    );

    // MT.java L1105: CaSO4 = dustdcmp( 8274, "Calcium Sulfate", SET_CUBE,
    // 240, 220, 210, 255, MORTAR, "CalciumSulphate").heat(1730, 3000).
    public static final Material CALCIUM_SULFATE = Material.simple(
        MaterialId.gt6Modern("calcium_sulfate"),
        new ThermalProperties(1730, 3000),
        new RgbaColor(240, 220, 210, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE)
    );

    // MT.java L1137: Na2SO4 = dustdcmp( 8270, "Sodium Sulfate", SET_CUBE,
    // 190, 190, 140, 255, "SodiumSulphate").heat(1157, 1702).
    public static final Material SODIUM_SULFATE = Material.simple(
        MaterialId.gt6Modern("sodium_sulfate"),
        new ThermalProperties(1157, 1702),
        new RgbaColor(190, 190, 140, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE)
    );

    // MT.java L1139: Na2CO3 = dustdcmp( 8013, "Sodium Carbonate", SET_FINE,
    // 230, 230, 230, 255, MELTING, MOLTEN, INGOTS).heat(1124); single-argument
    // heat: boiling = 2 * melting = 2248.
    public static final Material SODIUM_CARBONATE = Material.simple(
        MaterialId.gt6Modern("sodium_carbonate"),
        new ThermalProperties(1124, 2248),
        new RgbaColor(230, 230, 230, 255),
        Set.of(MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE, MaterialTags.MOLTEN)
    );

    private SaltFamilyMaterials() {
    }

    public static List<Material> values() {
        return List.of(SODIUM, POTASSIUM, SILICON, MANGANESE_DIOXIDE, LITHIUM_HYDROXIDE,
            MAGNESIUM_CHLORIDE, BISCHOFITE, CALCIUM_SULFATE, SODIUM_SULFATE, SODIUM_CARBONATE);
    }
}
