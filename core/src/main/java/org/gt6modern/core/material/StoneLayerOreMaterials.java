// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G task 8 (D094) stone-layer ore material catalog: the minimal set of
 * legacy identities required by the migrated deepslate special-layer ore
 * table (Loader_Worldgen.java L62-L103) and the layer-interface conversion
 * ores whose both endpoints are already-migrated rock layers (L502-L571),
 * that were still missing after the D089/D091/D092/D093 batches.
 * T127G task 9 (D096) extends the catalog with the five primaries the
 * migrated inline in-layer site tables additionally require (Stannite,
 * Kesterite, Tantalite, Columbite, Sapphire).
 * T127G-MAT-STONE-SITES adds the six still-deferred non-fluorite material
 * identities needed by already-migrated stone-layer entries (Bromargyrite,
 * Dioptase, Dolomite, Phosphorite, Red Phosphorus, Alexandrite). White
 * Fluorite remains owned by the separate fluorite-family batch.
 *
 * <p>Every entry is locked to the T120 material catalog
 * ({@code migration/generated/material-catalog.json}, identities by
 * {@code legacySymbol}); compositions are the legacy {@code setMcfg}/
 * {@code uumMcfg} unit ratios, colors are the legacy RGBA factory
 * arguments, and thermal points follow the legacy {@code heat()} semantics
 * (single-argument {@code heat(x)} sets boiling to {@code 2*x},
 * OreDictMaterial.java L906-913; {@code heat(Material)} copies that
 * material's points; no {@code heat()} call keeps the legacy defaults
 * 1000 K / 3000 K, OreDictMaterial.java L248).</p>
 *
 * <p>All entries carry {@link MaterialTags#ORE_FORMS} because the
 * stone-layer pass places them as host-aware ore blocks (D094).
 * {@link MaterialTags#DUST_FORMS} covers the legacy mortar/macerator dust
 * capability where the legacy factory flags include MORTAR. ORE_PROCESSING
 * (purified/centrifuged families) is deliberately NOT granted: those forms
 * stay owned by the reviewed ore-processing recipe batches (D081/D087/D089
 * precedent). Composition components may reference not-yet-registered
 * materials (magic) following the D081 precedent that components are owned
 * by their own batches.</p>
 */
public final class StoneLayerOreMaterials {

    // MT.Amethyst, legacy id 8313, MT.java L1436:
    // valgemelec(8313, "Amethyst", SET_RUBY, 166, 120, 241, 127,
    // RANDOM_SMALL_GEM_ORE).uumMcfg(0, SiO2 4*U, Fe 1*U)
    // .aspects(...).qual(3, 6.0, 128, 3)
    public static final Material AMETHYST = Material.alloy(
        MaterialId.gt6Modern("amethyst"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(166, 120, 241, 127),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 4),
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1)
        )
    );

    // MT.Topaz, legacy id 8306, MT.java L1425:
    // valgemelec(8306, "Topaz", SET_GEM_HORIZONTAL, 255, 128, 0, 127,
    // RANDOM_SMALL_GEM_ORE).uumMcfg(0, Al2O3 5*U, SiO2 3*U, F 2*U, H2O 3*U)
    // .aspects(...).qual(3, 7.0, 256, 3)
    public static final Material TOPAZ = Material.alloy(
        MaterialId.gt6Modern("topaz"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(255, 128, 0, 127),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 3),
            new MaterialComponent(MaterialId.gt6Modern("fluorine"), 2),
            new MaterialComponent(MaterialId.gt6Modern("water"), 3)
        )
    );

    // MT.Tanzanite, legacy id 8308, MT.java L1427:
    // valgemelec(8308, "Tanzanite", SET_GEM_HORIZONTAL, 64, 0, 200, 127,
    // RANDOM_SMALL_GEM_ORE).uumMcfg(0, Al2O3 15*U, SiO2 18*U, Ca 4*U,
    // H2O 3*U, O 4*U).aspects(...).qual(3, 7.0, 256, 2)
    public static final Material TANZANITE = Material.alloy(
        MaterialId.gt6Modern("tanzanite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(64, 0, 200, 127),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 15),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 18),
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 4),
            new MaterialComponent(MaterialId.gt6Modern("water"), 3),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 4)
        )
    );

    // MT.BlueTopaz, legacy id 8307, MT.java L1426:
    // valgemelec(8307, "Blue Topaz", SET_GEM_HORIZONTAL, 123, 150, 220, 127,
    // RANDOM_SMALL_GEM_ORE).uumMcfg(0, Al2O3 5*U, SiO2 3*U, F 2*U, H2O 3*U)
    // .aspects(...).qual(3, 7.0, 256, 3).setGenerifying(Topaz)
    public static final Material BLUE_TOPAZ = Material.alloy(
        MaterialId.gt6Modern("blue_topaz"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(123, 150, 220, 127),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 3),
            new MaterialComponent(MaterialId.gt6Modern("fluorine"), 2),
            new MaterialComponent(MaterialId.gt6Modern("water"), 3)
        )
    );

    // MT.Mithril, legacy id 8678, MT.java L1681:
    // slloymachore(8678, "Mithril", 100, 140, 250, MAGICAL, MOLTEN,
    // WASHING_MERCURY, VALUABLE, CENTRIFUGE, "Mythril")
    // .setMcfg(2, Pt 2*U, Ma 1*U).aspects(...).qual(3, 14.0, 64, 3)
    // .heat(Pt).setGenerifying(Pt)
    // heat(Pt) copies platinum's points (2041/4098 in the modern catalog,
    // GeneratedBulkMaterials platinum). Ma = MT.Magic (MT.java L539) is a
    // fictional element owned by a future batch (D081 component precedent).
    public static final Material MITHRIL = Material.alloy(
        MaterialId.gt6Modern("mithril"),
        new ThermalProperties(2041, 4098),
        new RgbaColor(100, 140, 250, 255),
        Set.of(
            MaterialTags.METAL,
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS,
            MaterialTags.MOLTEN
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("platinum"), 2),
            new MaterialComponent(MaterialId.gt6Modern("magic"), 1)
        )
    );

    // MT.DiamondPink, legacy id 8424, MT.java L1364:
    // diamond(8424, "Pink Diamond", 240, 160, 160, DYE_INDEX_Pink)
    // .uumMcfg(1, C 4*U).aspects(...).setDensity(3.53)
    // .heat(4200, C.mBoilingPoint = 4300).qual(3, 12.0, 1600, 3)
    public static final Material DIAMOND_PINK = Material.alloy(
        MaterialId.gt6Modern("pink_diamond"),
        new ThermalProperties(4200, 4300),
        new RgbaColor(240, 160, 160, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(new MaterialComponent(MaterialId.gt6Modern("carbon"), 4))
    );

    // MT.OREMATS.BrownLimonite, legacy id 9106, MT.java L3740:
    // oredustdcmp(9106, "Brown Limonite", SET_METALLIC, 200, 100, 0, 255,
    // MORTAR, MELTING, MAGNETIC_PASSIVE).setSmelting(Fe2O3, U2)
    // .addSourceOf(Fe).setMcfg(0, Fe 1*U, H 1*U, O 2*U).qual(0).heat(1523)
    public static final Material BROWN_LIMONITE = Material.alloy(
        MaterialId.gt6Modern("brown_limonite"),
        // heat(1523): single-argument overload sets boiling to 2*1523 = 3046
        // (OreDictMaterial.java L906-913).
        new ThermalProperties(1523, 3046),
        new RgbaColor(200, 100, 0, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.MAGNETIC_PASSIVE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1),
            new MaterialComponent(MaterialId.gt6Modern("hydrogen"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
        )
    );

    // MT.OREMATS.YellowLimonite, legacy id 9137, MT.java L3741:
    // oredustdcmp(9137, "Yellow Limonite", SET_METALLIC, 200, 200, 0, 255,
    // MORTAR, MELTING, MAGNETIC_PASSIVE, "BogIron").setSmelting(Fe2O3, U2)
    // .addSourceOf(Fe).setMcfg(0, Fe 1*U, H 1*U, O 2*U).qual(0).heat(1523)
    public static final Material YELLOW_LIMONITE = Material.alloy(
        MaterialId.gt6Modern("yellow_limonite"),
        new ThermalProperties(1523, 3046),
        new RgbaColor(200, 200, 0, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.MAGNETIC_PASSIVE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1),
            new MaterialComponent(MaterialId.gt6Modern("hydrogen"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
        )
    );

    // ---- T127G task 9 (D096): inline stone-layer site primaries ---------

    // MT.OREMATS.Stannite, legacy id 9214, MT.java L3721:
    // oredustdcmp(9214, "Stannite", SET_METALLIC, 155, 145, 55, 255,
    // G_GEM_ORES, MORTAR, BLACKLISTED_SMELTER).setSmelting(Cu, U9)
    // .addSourceOf(Cu,Fe,Sn).uumMcfg(0, Cu 2*U, Fe 1*U, Sn 1*U, S 4*U)
    public static final Material STANNITE = Material.alloy(
        MaterialId.gt6Modern("stannite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(155, 145, 55, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("copper"), 2),
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1),
            new MaterialComponent(MaterialId.gt6Modern("tin"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 4)
        )
    );

    // MT.OREMATS.Kesterite, legacy id 9213, MT.java L3720:
    // oredustdcmp(9213, "Kesterite", SET_DULL, 105, 155, 105, 255,
    // G_GEM_ORES, MORTAR, BLACKLISTED_SMELTER).setSmelting(Cu, U9)
    // .addSourceOf(Cu,Zn,Sn).uumMcfg(0, Cu 2*U, Zn 1*U, Sn 1*U, S 4*U)
    public static final Material KESTERITE = Material.alloy(
        MaterialId.gt6Modern("kesterite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(105, 155, 105, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("copper"), 2),
            new MaterialComponent(MaterialId.gt6Modern("zinc"), 1),
            new MaterialComponent(MaterialId.gt6Modern("tin"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 4)
        )
    );

    // MT.OREMATS.Tantalite, legacy id 9148, MT.java L3744:
    // oredustelec(9148, "Tantalite", SET_METALLIC, 145, 80, 40, 255,
    // MORTAR, BLACKLISTED_SMELTER, WASHING_FIRESTONE)
    // .addSourceOf(Ta,Mn).setMcfg(0, Ta2O5 7*U, MnO2 1*U)
    public static final Material TANTALITE = Material.alloy(
        MaterialId.gt6Modern("tantalite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(145, 80, 40, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE
        ),
        List.of(
            // Components owned by their own batches (D081 precedent).
            new MaterialComponent(MaterialId.gt6Modern("tantalum_pentoxide"), 7),
            new MaterialComponent(MaterialId.gt6Modern("pyrolusite"), 1)
        )
    );

    // MT.OREMATS.Columbite, legacy id 9246, MT.java L3745:
    // oredustelec(9246, "Columbite", SET_METALLIC, 65, 77, 14, 255,
    // MORTAR, BLACKLISTED_SMELTER, WASHING_FIRESTONE)
    // .addSourceOf(Nb,Mn).setMcfg(0, Nb2O5 7*U, MnO2 1*U)
    public static final Material COLUMBITE = Material.alloy(
        MaterialId.gt6Modern("columbite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(65, 77, 14, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE
        ),
        List.of(
            // Components owned by their own batches (D081 precedent).
            new MaterialComponent(MaterialId.gt6Modern("niobium_pentoxide"), 7),
            new MaterialComponent(MaterialId.gt6Modern("pyrolusite"), 1)
        )
    );

    // MT.Sapphire, legacy id 8304, MT.java L1380:
    // sapphire ( 8304, "Sapphire" , 120, 120, 160, DYE_INDEX_Blue, "Saphire")
    // .uumMcfg( 6, Al2O3 , 5*U) .aspects(TC.LUCRUM , 1)
    public static final Material SAPPHIRE = Material.alloy(
        MaterialId.gt6Modern("sapphire"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(120, 120, 160, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5)
        )
    );

    // ---- T127G-MAT-STONE-SITES: material-ready deferred sites ---------

    // MT.OREMATS.Bromargyrite, legacy id 9210, MT.java L3756:
    // oredustelec(9210, "Bromargyrite", SET_DULL, 90, 45, 10, 255,
    // MORTAR, BLACKLISTED_SMELTER, WASHING_MERCURY).setSmelting(Ag, U3)
    // .addSourceOf(Ag,Br).setMcfg(0, Ag 1*U, Br 1*U)
    public static final Material BROMARGYRITE = Material.alloy(
        MaterialId.gt6Modern("bromargyrite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(90, 45, 10, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("silver"), 1),
            new MaterialComponent(MaterialId.gt6Modern("bromine"), 1)
        )
    );

    // MT.Dioptase, legacy id 8325, MT.java L1437:
    // valgemelec(8325, "Dioptase", SET_EMERALD, 0, 180, 180, 127,
    // RANDOM_SMALL_GEM_ORE).uumMcfg(0, SiO2 3*U, Cu 1*U, O 1*U,
    // H2O 3*U).qual(3, 7.0, 256, 2)
    public static final Material DIOPTASE = Material.alloy(
        MaterialId.gt6Modern("dioptase"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(0, 180, 180, 127),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 3),
            new MaterialComponent(MaterialId.gt6Modern("copper"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1),
            new MaterialComponent(MaterialId.gt6Modern("water"), 3)
        )
    );

    // MT.Dolomite, legacy id 9163, MT.java L1234:
    // oredustcent(9163, "Dolomite", SET_FLINT, 225, 205, 205, 255,
    // FURNACE, MORTAR).setSmelting(CaCO3, U2)
    // .setMcfg(0, CaCO3 1*U, MgCO3 1*U)
    public static final Material DOLOMITE = Material.alloy(
        MaterialId.gt6Modern("dolomite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(225, 205, 205, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE,
            MaterialTags.FURNACE_SMELTABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcite"), 1),
            new MaterialComponent(MaterialId.gt6Modern("magnesium_carbonate"), 1)
        )
    );

    // MT.Phosphorite, legacy id 8226, MT.java L1299:
    // elec(8226, "Phosphorite", SET_DIAMOND, 50, 50, 65, 255,
    // G_GEM_ORES, FLAMMABLE, BRITTLE, MORTAR, CRYSTAL, CRYSTALLISABLE)
    // .uumMcfg(0, Ca 5*U, PO4 3*U, F 1*U).addSourceOf(P,F)
    public static final Material PHOSPHORITE = Material.alloy(
        MaterialId.gt6Modern("phosphorite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(50, 50, 65, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 5),
            new MaterialComponent(MaterialId.gt6Modern("phosphate"), 3),
            new MaterialComponent(MaterialId.gt6Modern("fluorine"), 1)
        )
    );

    // MT.PhosphorusRed, legacy id 8459, MT.java L1296:
    // cent(8459, "Red Phosphorus", SET_FLINT, 119, 4, 14, 255,
    // G_GEM_ORES, FLAMMABLE, BRITTLE, MORTAR, EXPLOSIVE)
    // .uumMcfg(0, Ca 3*U, PO4 2*U).addSourceOf(P)
    public static final Material RED_PHOSPHORUS = Material.alloy(
        MaterialId.gt6Modern("red_phosphorus"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(119, 4, 14, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("phosphate"), 2)
        )
    );

    // MT.Alexandrite, legacy id 8388, MT.java L1430:
    // valgemelec(8388, "Alexandrite", SET_OPAL, 200, 255, 170, 127)
    // .uumMcfg(0, Al2O3 1*U, Be 1*U, O 1*U).qual(3, 7.0, 512, 3)
    // (the source explicitly excludes RANDOM_SMALL_GEM_ORE).
    public static final Material ALEXANDRITE = Material.alloy(
        MaterialId.gt6Modern("alexandrite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(200, 255, 170, 127),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.DECOMPOSABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 1),
            new MaterialComponent(MaterialId.gt6Modern("beryllium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    private StoneLayerOreMaterials() {
    }

    public static List<Material> values() {
        return List.of(
            AMETHYST,
            TOPAZ,
            TANZANITE,
            BLUE_TOPAZ,
            MITHRIL,
            DIAMOND_PINK,
            BROWN_LIMONITE,
            YELLOW_LIMONITE,
            STANNITE,
            KESTERITE,
            TANTALITE,
            COLUMBITE,
            SAPPHIRE,
            BROMARGYRITE,
            DIOPTASE,
            DOLOMITE,
            PHOSPHORITE,
            RED_PHOSPHORUS,
            ALEXANDRITE
        );
    }

    /**
     * Reviewed inline-site materials that need stone/deepslate small carriers
     * for {@code StoneLayerOreSelector}'s wide-window branch but do not carry
     * the legacy RANDOM_SMALL_GEM_ORE flag. Dioptase is intentionally absent:
     * its proven flag puts it in {@code OverworldSmallOres} directly.
     */
    public static Set<MaterialId> siteOnlySmallCarrierIds() {
        return Set.of(
            BROMARGYRITE.id(),
            DOLOMITE.id(),
            PHOSPHORITE.id(),
            RED_PHOSPHORUS.id(),
            ALEXANDRITE.id()
        );
    }
}
