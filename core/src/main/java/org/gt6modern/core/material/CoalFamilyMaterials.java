// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G coal-system catalog extension, unlocking the reviewed CokeOven recipes
 * (Loader_Recipes_Other.java L775-L815; migrated slice batch-005).
 *
 * <p>Every entry is locked to the T120 material catalog
 * ({@code migration/generated/material-catalog.json}, identities by {@code legacySymbol});
 * compositions are the legacy {@code setMcfg}/{@code uumMcfg} unit ratios (the leading
 * common-divider argument normalizes them, so the relative unit ratios are stored, exactly
 * as the D081 ChemistryMaterials convention), colors are the legacy RGBA factory
 * arguments, and thermal points follow the legacy {@code heat()} semantics (materials
 * without a {@code heat()} call keep the legacy defaults 1000 K / 3000 K,
 * OreDictMaterial.java L248).</p>
 *
 * <p>{@code MT.Coal}/{@code MT.CoalCoke} reference the legacy {@code C.mBoilingPoint}
 * argument, resolved to 4300 K from the pinned carbon definition (MT.java L392,
 * {@code carbon()}: melting 3800, boiling 4300). Composition components reference
 * not-yet-registered materials (carbon/water/dark_ashes/calcium_carbonate/milky_quartz/clay)
 * following the D081 precedent that components are owned by their own batches.</p>
 */
public final class CoalFamilyMaterials {
    public static final MaterialId COAL_ID = MaterialId.gt6Modern("coal");
    public static final MaterialId LIGNITE_ID = MaterialId.gt6Modern("lignite");

    // MT.Coal, legacy id 8334, MT.java L1522:
    // coal(8334, "Coal", SET_LIGNITE, 70, 70, 70, 255, ...).setBurning(DarkAsh, U4)
    // .uumMcfg(0, C 1U).setSmelting(C, U2).heat(1700, C.mBoilingPoint = 4300).
    public static final Material COAL = Material.alloy(
        COAL_ID,
        new ThermalProperties(1700, 4300),
        new RgbaColor(70, 70, 70, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(new MaterialComponent(MaterialId.gt6Modern("carbon"), 1))
    );

    // MT.CoalCoke, legacy id 8349, MT.java L1523:
    // coal(8349, "Coal Coke", SET_LIGNITE, 140, 140, 170, 255, ..., "Coke")
    // .setBurning(DarkAsh, U9).uumMcfg(0, C 1U).setSmelting(C, U)
    // .heat(1700, C.mBoilingPoint = 4300).steal(Coal).
    public static final Material COAL_COKE = Material.alloy(
        MaterialId.gt6Modern("coal_coke"),
        new ThermalProperties(1700, 4300),
        new RgbaColor(140, 140, 170, 255),
        Set.of(
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(new MaterialComponent(MaterialId.gt6Modern("carbon"), 1))
    );

    // MT.Lignite, legacy id 8337, MT.java L1527:
    // coal(8337, "Lignite", SET_LIGNITE, 100, 70, 70, 255, ...).setBurning(DarkAsh, U4)
    // .setMcfg(7, C 2U, H2O 4U, DarkAsh 1U).setDensity(0.865); no heat() -> 1000/3000.
    public static final Material LIGNITE = Material.alloy(
        LIGNITE_ID,
        new ThermalProperties(1000, 3000),
        new RgbaColor(100, 70, 70, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("carbon"), 2),
            new MaterialComponent(MaterialId.gt6Modern("water"), 4),
            new MaterialComponent(MaterialId.gt6Modern("dark_ashes"), 1)
        )
    );

    // MT.LigniteCoke, legacy id 8365, MT.java L1528:
    // coal(8365, "Lignite Coke", SET_LIGNITE, 140, 100, 100, 255, ...)
    // .setBurning(DarkAsh, U9).setMcfg(7, C 2U, DarkAsh 1U); no heat() -> 1000/3000.
    public static final Material LIGNITE_COKE = Material.alloy(
        MaterialId.gt6Modern("lignite_coke"),
        new ThermalProperties(1000, 3000),
        new RgbaColor(140, 100, 100, 255),
        Set.of(
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("carbon"), 2),
            new MaterialComponent(MaterialId.gt6Modern("dark_ashes"), 1)
        )
    );

    // MT.Oilshale, legacy id 9853, MT.java L1646:
    // oredustcent(9853, "Oil Shale", SET_STONE, 50, 50, 60, 255, FLAMMABLE, ...,
    // "Oilshale").setBurning(Stone, U2).setMcfg(0, CaCO3 2U, MilkyQuartz 1U, Clay 1U)
    // .heat(500, 1000); oredustcent = ore + dust + DECOMPOSABLE + CENTRIFUGE families.
    public static final Material OIL_SHALE = Material.alloy(
        MaterialId.gt6Modern("oil_shale"),
        new ThermalProperties(500, 1000),
        new RgbaColor(50, 50, 60, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcium_carbonate"), 2),
            new MaterialComponent(MaterialId.gt6Modern("milky_quartz"), 1),
            new MaterialComponent(MaterialId.gt6Modern("clay"), 1)
        )
    );

    // MT.Asphalt, legacy id 8266, MT.java L1311:
    // dust(8266, "Asphalt", SET_ROUGH, 88, 88, 99, 255, FURNACE, MELTING, EXTRUDER,
    // EXTRUDER_SIMPLE, MOLTEN).aspects(...); no mcfg -> SIMPLE kind, no heat() -> 1000/3000.
    public static final Material ASPHALT = Material.simple(
        MaterialId.gt6Modern("asphalt"),
        new ThermalProperties(1000, 3000),
        new RgbaColor(88, 88, 99, 255),
        Set.of(
            MaterialTags.DUST_FORMS,
            MaterialTags.FURNACE_SMELTABLE,
            MaterialTags.MORTAR_GRINDABLE
        )
    );

    private CoalFamilyMaterials() {
    }

    public static List<Material> values() {
        return List.of(
            COAL,
            COAL_COKE,
            LIGNITE,
            LIGNITE_COKE,
            OIL_SHALE,
            ASPHALT
        );
    }
}