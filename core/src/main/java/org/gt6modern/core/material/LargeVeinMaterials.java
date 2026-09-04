// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G task 4 (D089) vein-role material catalog: the minimal set of legacy gem,
 * simple and OREMATS identities required by the 24 remaining Overworld large-vein
 * registrations (Loader_Worldgen.java L888-L916, W-A2/W-A3 balance).
 *
 * <p>Every entry is locked to the T120 material catalog
 * ({@code migration/generated/material-catalog.json}, identities by {@code legacySymbol}):
 * compositions are the legacy {@code setMcfg}/{@code uumMcfg} unit ratios (relative
 * parts, the leading common-divider argument normalizes), colors are the legacy RGBA
 * factory arguments, and thermal points follow the legacy {@code heat()} semantics
 * (single-argument {@code heat(x)} sets boiling to {@code 2*x}, OreDictMaterial.java
 * L906-913; no {@code heat()} call keeps the legacy defaults 1000 K / 3000 K,
 * OreDictMaterial.java L248; {@code C.mBoilingPoint} resolves to 4300 K from the
 * pinned {@code carbon()} definition, MT.java L392, same as D087).</p>
 *
 * <p>All entries carry {@link MaterialTags#ORE_FORMS} because the migrated veins place
 * each role material as host ore blocks (D088 precedent); {@link MaterialTags#DUST_FORMS}
 * covers the legacy mortar/macerator dust capability. Additional processing tags
 * (MORTAR_GRINDABLE / DECOMPOSABLE / MAGNETIC_PASSIVE) mirror the legacy factory-chain
 * flags verbatim. P12-F02 grants ORE_PROCESSING only to the eight reviewed
 * byproducts used by this capability package; all other entries stay deferred.
 * Composition components may reference materials owned by other reviewed batches.</p>
 */
public final class LargeVeinMaterials {
    // ====================================================================================================
    // T127G task 4 vein-role materials, grouped by ore family.

    // MT.Apatite, legacy id 8209, MT.java L1298:
    // elec ( 8209, "Apatite" , SET_DIAMOND , 120, 180, 250, 255, G_GEM_ORES, FLAMMABLE, BRITTLE, MORTAR, CRYSTAL, CRYSTALLISABLE) .uumMcfg( 0, Ca , 5*U, PO4 , 3*U, Cl , 1*U) .addSourceOf(P).aspects(TC.MESSIS, 2)
    public static final Material APATITE = Material.alloy(
        MaterialId.gt6Modern("apatite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(120, 180, 250, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.ORE_PROCESSING, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 5),
            new MaterialComponent(MaterialId.gt6Modern("phosphate"), 3),
            new MaterialComponent(MaterialId.gt6Modern("chlorine"), 1)
        )
    );

    // MT.PhosphorusBlue, legacy id 8458, MT.java L1295:
    // cent ( 8458, "Blue Phosphorus" , SET_FLINT , 155, 227, 228, 255, G_GEM_ORES, FLAMMABLE, BRITTLE, MORTAR, EXPLOSIVE) .uumMcfg( 0, Ca , 3*U, PO4 , 2*U) .addSourceOf(P)
    public static final Material BLUE_PHOSPHORUS = Material.alloy(
        MaterialId.gt6Modern("blue_phosphorus"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(155, 227, 228, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("phosphate"), 2)
        )
    );

    // MT.PO4, legacy id 8207, MT.java L1074:
    // oredustelec ( 8207, "Phosphate" , SET_DULL , 255, 255, 0, 255, FLAMMABLE, EXPLOSIVE, BRITTLE, MORTAR) .uumMcfg( 0, P , 1*U, O , 4*U) .heat( 400, 800).addSourceOf(P)
    public static final Material PHOSPHATE = Material.alloy(
        MaterialId.gt6Modern("phosphate"),
        new ThermalProperties(400, 800),
        new RgbaColor(255, 255, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("phosphor"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 4)
        )
    );

    // MT.Lazurite, legacy id 8330, MT.java L1516:
    // elec ( 8330, "Lazurite" , SET_LAPIS , 100, 120, 255, 255, G_GEM_ORES, DENSEPLATES, CRYSTAL, CRYSTALLISABLE, MORTAR, BRITTLE) .uumMcfg( 0, Al2O3 , 6*U, SiO2 , 6*U, Ca , 8*U, Na , 8*U) .aspects(TC.SENSUS, 1)
    public static final Material LAZURITE = Material.alloy(
        MaterialId.gt6Modern("lazurite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(100, 120, 255, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 6),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 6),
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 8),
            new MaterialComponent(MaterialId.gt6Modern("sodium"), 8)
        )
    );

    // MT.Sodalite, legacy id 8331, MT.java L1517:
    // elec ( 8331, "Sodalite" , SET_LAPIS , 20, 20, 255, 255, G_GEM_ORES, DENSEPLATES, CRYSTAL, CRYSTALLISABLE, MORTAR, BRITTLE) .uumMcfg( 0, Al2O3 , 3*U, SiO2 , 3*U, Na , 4*U, Cl , 1*U) .aspects(TC.SENSUS, 1)
    public static final Material SODALITE = Material.alloy(
        MaterialId.gt6Modern("sodalite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(20, 20, 255, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 3),
            new MaterialComponent(MaterialId.gt6Modern("sodium"), 4),
            new MaterialComponent(MaterialId.gt6Modern("chlorine"), 1)
        )
    );

    // MT.Lapis, legacy id 8332, MT.java L1518:
    // cent ( 8332, "Lapis" , SET_LAPIS , 70, 70, 220, 255, G_GEM_ORES, DENSEPLATES, CRYSTAL, CRYSTALLISABLE, MORTAR, BRITTLE) .uumMcfg( 0, Lazurite ,12*U, Sodalite , 2*U, Pyrite , 1*U, CaCO3 , 1*U) .aspects(TC.SENSUS, 1)
    public static final Material LAPIS = Material.alloy(
        MaterialId.gt6Modern("lapis"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(70, 70, 220, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("lazurite"), 12),
            new MaterialComponent(MaterialId.gt6Modern("sodalite"), 2),
            new MaterialComponent(MaterialId.gt6Modern("pyrite"), 1),
            new MaterialComponent(MaterialId.gt6Modern("calcite"), 1)
        )
    );

    // MT.Azurite, legacy id 8420, MT.java L1512:
    // elec ( 8420, "Azurite" , SET_QUARTZ , 109, 164, 247, 255, G_GEM_ORES, CRYSTAL, MORTAR, BRITTLE, FURNACE) .uumMcfg( 0, Cu , 3*U, CO3 , 8*U, O , 1*U, H2O , 3*U) .aspects(TC.SENSUS , 1).setSmelting(Cu, U9)
    public static final Material AZURITE = Material.alloy(
        MaterialId.gt6Modern("azurite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(109, 164, 247, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("copper"), 3),
            new MaterialComponent(MaterialId.gt6Modern("carbon_trioxide"), 8),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1),
            new MaterialComponent(MaterialId.gt6Modern("water"), 3)
        )
    );

    // MT.BlueSapphire, legacy id 8328, MT.java L1382:
    // sapphire ( 8328, "Blue Sapphire" , 100, 100, 200, DYE_INDEX_Blue ) .uumMcfg( 6, Al2O3 , 5*U, Fe , 1*U) .aspects(TC.METALLUM , 1)
    public static final Material BLUE_SAPPHIRE = Material.alloy(
        MaterialId.gt6Modern("blue_sapphire"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(100, 100, 200, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1)
        )
    );

    // MT.OrangeSapphire, legacy id 8314, MT.java L1386:
    // sapphire ( 8314, "Orange Sapphire" , 220, 150, 50, DYE_INDEX_Orange ) .uumMcfg( 6, Al2O3 , 5*U, Cu , 1*U) .aspects(TC.PERMUTATIO , 1)
    public static final Material ORANGE_SAPPHIRE = Material.alloy(
        MaterialId.gt6Modern("orange_sapphire"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(220, 150, 50, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("copper"), 1)
        )
    );

    // MT.YellowSapphire, legacy id 8315, MT.java L1385:
    // sapphire ( 8315, "Yellow Sapphire" , 220, 220, 50, DYE_INDEX_Yellow ) .uumMcfg( 6, Al2O3 , 5*U, TiO2 , 1*U) .aspects(TC.TUTAMEN , 1)
    public static final Material YELLOW_SAPPHIRE = Material.alloy(
        MaterialId.gt6Modern("yellow_sapphire"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(220, 220, 50, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("rutile"), 1)
        )
    );

    // MT.GreenSapphire, legacy id 8305, MT.java L1383:
    // sapphire ( 8305, "Green Sapphire" , 100, 200, 130, DYE_INDEX_Green ) .uumMcfg( 6, Al2O3 , 5*U, Mg , 1*U) .aspects(TC.SANO , 1)
    public static final Material GREEN_SAPPHIRE = Material.alloy(
        MaterialId.gt6Modern("green_sapphire"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(100, 200, 130, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("magnesium"), 1)
        )
    );

    // MT.PurpleSapphire, legacy id 8383, MT.java L1384:
    // sapphire ( 8383, "Purple Sapphire" , 220, 50, 255, DYE_INDEX_Purple ) .uumMcfg( 6, Al2O3 , 5*U, V , 1*U) .aspects(TC.ELECTRUM , 1)
    public static final Material PURPLE_SAPPHIRE = Material.alloy(
        MaterialId.gt6Modern("purple_sapphire"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(220, 50, 255, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("vanadium"), 1)
        )
    );

    // MT.Ruby, legacy id 8302, MT.java L1381:
    // sapphire ( 8302, "Ruby" , 255, 100, 100, DYE_INDEX_Red ) .uumMcfg( 6, Al2O3 , 5*U, Cr , 1*U) .aspects(TC.MACHINA , 1)
    public static final Material RUBY = Material.alloy(
        MaterialId.gt6Modern("ruby"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(255, 100, 100, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("chromium"), 1)
        )
    );

    // MT.Almandine, legacy id 9101, MT.java L1393:
    // garnet ( 9101, "Almandine" , 255, 0, 0, DYE_INDEX_Red , "GarnetRed") .uumMcfg( 0, Al2O3 , 5*U, Fe , 3*U, SiO2 , 9*U, O , 3*U) .aspects(TC.METALLUM , 1)
    public static final Material ALMANDINE = Material.alloy(
        MaterialId.gt6Modern("almandine"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(255, 0, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("iron"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 9),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Pyrope, legacy id 9127, MT.java L1395:
    // garnet ( 9127, "Pyrope" , 120, 50, 100, DYE_INDEX_Purple , "GarnetPurple") .uumMcfg( 0, Al2O3 , 5*U, Mg , 3*U, SiO2 , 9*U, O , 3*U) .aspects(TC.SANO , 1)
    public static final Material PYROPE = Material.alloy(
        MaterialId.gt6Modern("pyrope"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(120, 50, 100, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("magnesium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 9),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Andradite, legacy id 9102, MT.java L1397:
    // garnet ( 9102, "Andradite" , 150, 120, 0, DYE_INDEX_Yellow , "GarnetYellow") .uumMcfg( 0, Ca , 3*U, Fe , 2*U, SiO2 , 9*U, O , 6*U) .aspects(TC.TUTAMEN , 1)
    public static final Material ANDRADITE = Material.alloy(
        MaterialId.gt6Modern("andradite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(150, 120, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("iron"), 2),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 9),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 6)
        )
    );

    // MT.Uvarovite, legacy id 9135, MT.java L1398:
    // garnet ( 9135, "Uvarovite" , 180, 255, 180, DYE_INDEX_Lime , "GarnetGreen") .uumMcfg( 0, Ca , 3*U, Cr , 2*U, SiO2 , 9*U, O , 6*U) .aspects(TC.MACHINA , 1)
    public static final Material UVAROVITE = Material.alloy(
        MaterialId.gt6Modern("uvarovite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(180, 255, 180, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("chromium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 9),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 6)
        )
    );

    // MT.Grossular, legacy id 9119, MT.java L1394:
    // garnet ( 9119, "Grossular" , 200, 100, 0, DYE_INDEX_Orange , "GarnetOrange") .uumMcfg( 0, Al2O3 , 5*U, Ca , 3*U, SiO2 , 9*U, O , 3*U) .aspects(TC.VOLATUS , 1)
    public static final Material GROSSULAR = Material.alloy(
        MaterialId.gt6Modern("grossular"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(200, 100, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 9),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Spessartine, legacy id 9129, MT.java L1396:
    // garnet ( 9129, "Spessartine" , 255, 100, 100, DYE_INDEX_Red , "Garnet") .uumMcfg( 0, Al2O3 , 5*U, Mn , 3*U, SiO2 , 9*U, O , 3*U) .aspects(TC.METALLUM , 1)
    public static final Material SPESSARTINE = Material.alloy(
        MaterialId.gt6Modern("spessartine"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(255, 100, 100, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("manganese"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 9),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Graphite, legacy id 9174, MT.java L1292:
    // oredustdcmp ( 9174, "Graphite" , SET_DULL , 128, 128, 128, 255, BLACKLISTED_SMELTER, BRITTLE, MORTAR, STICKS) .uumMcfg( 0, C , 1*U) .qual(1, 5.0, 32, 2).setSmelting(C, U2).setBurning(Ash, U4).heat(1700, C.mBoilingPoint)
    public static final Material GRAPHITE = Material.alloy(
        MaterialId.gt6Modern("graphite"),
        new ThermalProperties(1700, 4300),
        new RgbaColor(128, 128, 128, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("carbon"), 1)
        )
    );

    // MT.Diamond, legacy id 8300, MT.java L1358:
    // diamond ( 8300, "Diamond" , 200, 255, 255, DYE_INDEX_White ) .uumMcfg( 1, C , 4*U) .setDensity(3.53).heat(4200, C.mBoilingPoint)
    public static final Material DIAMOND = Material.alloy(
        MaterialId.gt6Modern("diamond"),
        new ThermalProperties(4200, 4300),
        new RgbaColor(200, 255, 255, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("carbon"), 4)
        )
    );

    // MT.Aquamarine, legacy id 8323, MT.java L1372:
    // emerald ( 8323, "Aquamarine" , 200, 220, 255, DYE_INDEX_Cyan ) .uumMcfg( 0, Al2O3 , 5*U, Be , 3*U, SiO2 ,18*U, O , 3*U) .aspects(TC.AQUA , 2)
    public static final Material AQUAMARINE = Material.alloy(
        MaterialId.gt6Modern("aquamarine"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(200, 220, 255, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("beryllium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 18),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Maxixe, legacy id 8387, MT.java L1377:
    // emerald ( 8387, "Maxixe" , 80, 80, 255, DYE_INDEX_Blue ) .uumMcfg( 0, Al2O3 , 5*U, Be , 3*U, SiO2 ,18*U, O , 3*U) .aspects(TC.RADIO , 2)
    public static final Material MAXIXE = Material.alloy(
        MaterialId.gt6Modern("maxixe"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(80, 80, 255, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("beryllium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 18),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Emerald, legacy id 8301, MT.java L1371:
    // emerald ( 8301, "Emerald" , 80, 255, 80, DYE_INDEX_Green ) .uumMcfg( 0, Al2O3 , 5*U, Be , 3*U, SiO2 ,18*U, O , 3*U) .aspects(TC.LUCRUM , 2)
    public static final Material EMERALD = Material.alloy(
        MaterialId.gt6Modern("emerald"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(80, 255, 80, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("beryllium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 18),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Bixbite, legacy id 8386, MT.java L1376:
    // emerald ( 8386, "Bixbite" , 255, 80, 80, DYE_INDEX_Red , "ScarletEmerald") .uumMcfg( 0, Al2O3 , 5*U, Be , 3*U, SiO2 ,18*U, O , 3*U) .aspects(TC.SANO , 2)
    public static final Material BIXBITE = Material.alloy(
        MaterialId.gt6Modern("bixbite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(255, 80, 80, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("beryllium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 18),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Goshenite, legacy id 8385, MT.java L1375:
    // emerald ( 8385, "Goshenite" , 240, 240, 240, DYE_INDEX_White ) .uumMcfg( 0, Al2O3 , 5*U, Be , 3*U, SiO2 ,18*U, O , 3*U) .aspects(TC.VACUOS , 2)
    public static final Material GOSHENITE = Material.alloy(
        MaterialId.gt6Modern("goshenite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(240, 240, 240, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("beryllium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 18),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Heliodor, legacy id 8384, MT.java L1374:
    // emerald ( 8384, "Heliodor" , 255, 255, 150, DYE_INDEX_Yellow ) .uumMcfg( 0, Al2O3 , 5*U, Be , 3*U, SiO2 ,18*U, O , 3*U) .aspects(TC.LUX , 2)
    public static final Material HELIODOR = Material.alloy(
        MaterialId.gt6Modern("heliodor"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(255, 255, 150, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("beryllium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 18),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Morganite, legacy id 8324, MT.java L1373:
    // emerald ( 8324, "Morganite" , 255, 200, 200, DYE_INDEX_Pink ) .uumMcfg( 0, Al2O3 , 5*U, Be , 3*U, SiO2 ,18*U, O , 3*U) .aspects(TC.TEMPESTAS , 2)
    public static final Material MORGANITE = Material.alloy(
        MaterialId.gt6Modern("morganite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(255, 200, 200, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("beryllium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 18),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.KIO3, legacy id 8242, MT.java L1146:
    // oredustelec ( 8242, "Iodine Salt" , SET_CUBE , 240, 200, 240, 255, BRITTLE, MORTAR) .uumMcfg( 0, K , 1*U, I , 1*U, O , 3*U) .aspects(TC.TEMPESTAS, 1).addSourceOf(K).heat(300, 370)
    public static final Material IODINE_SALT = Material.alloy(
        MaterialId.gt6Modern("iodine_salt"),
        new ThermalProperties(300, 370),
        new RgbaColor(240, 200, 240, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("potassium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("iodine"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.NaCl, legacy id 8204, MT.java L1129:
    // oredustdcmp ( 8204, "Salt" , SET_CUBE , 250, 250, 250, 255, BRITTLE, MORTAR, FOOD) .uumMcfg( 0, Na , 1*U, Cl , 1*U) .aspects(TC.FAMES, 1).addSourceOf(Na).setPriorityPrefix(2).heat(1074, 1686)
    public static final Material SALT = Material.alloy(
        MaterialId.gt6Modern("salt"),
        new ThermalProperties(1074, 1686),
        new RgbaColor(250, 250, 250, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("sodium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("chlorine"), 1)
        )
    );

    // MT.KCl, legacy id 8203, MT.java L1147:
    // oredustdcmp ( 8203, "Sylvite" , SET_CUBE , 240, 200, 200, 255, BRITTLE, MORTAR, "RockSalt", "Sylvine") .uumMcfg( 0, K , 1*U, Cl , 1*U) .aspects(TC.FAMES, 1).addSourceOf(K).setPriorityPrefix(2).heat(1040, 1690)
    public static final Material SYLVITE = Material.alloy(
        MaterialId.gt6Modern("sylvite"),
        new ThermalProperties(1040, 1690),
        new RgbaColor(240, 200, 200, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("potassium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("chlorine"), 1)
        )
    );

    // MT.Redstone, legacy id 8333, MT.java L1540:
    // redstone ( 8333, "Redstone" , SET_REDSTONE , 200, 0, 0, 255, PULVERIZING_CINNABAR).lens(DYE_INDEX_Red) .uumMcfg( 0, Pyrite , 5*U, Hg , 3*U, SiO2 , 1*U, Ruby , 1*U) .aspects(TC.MACHINA, 1, TC.POTENTIA, 2).heat(500, 1500).qual(0)
    public static final Material REDSTONE = Material.alloy(
        MaterialId.gt6Modern("redstone"),
        new ThermalProperties(500, 1500),
        new RgbaColor(200, 0, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("pyrite"), 5),
            new MaterialComponent(MaterialId.gt6Modern("mercury"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1),
            new MaterialComponent(MaterialId.gt6Modern("ruby"), 1)
        )
    );

    // MT.MilkyQuartz, legacy id 8445, MT.java L1553:
    // quartz ( 8445, "Milky Quartz" , 210, 210, 210, 255, CRYSTALLISABLE) .uumMcfg( 0, SiO2 , 1*U) .aspects(TC.POTENTIA, 1, TC.VITREUS , 1).qual(1, 2.5, 32, 3)
    public static final Material MILKY_QUARTZ = Material.alloy(
        MaterialId.gt6Modern("milky_quartz"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(210, 210, 210, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)
        )
    );

    // MT.CertusQuartz, legacy id 8347, MT.java L1564:
    // quartz ( 8347, "Certus Quartz" , 210, 210, 230, 255, CRYSTALLISABLE) .uumMcfg( 0, SiO2 , 1*U) .aspects(TC.POTENTIA, 1, TC.VITREUS , 1).qual(1, 5.0, 32, 3).setGenerifying(MilkyQuartz)
    public static final Material CERTUS_QUARTZ = Material.alloy(
        MaterialId.gt6Modern("certus_quartz"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(210, 210, 230, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)
        )
    );

    // MT.Peridot, legacy id 8311, MT.java L1435:
    // valgemelec ( 8311, "Peridot" , SET_RUBY , 150, 255, 150, 127, RANDOM_SMALL_GEM_ORE, "Olivine" ).lens(DYE_INDEX_Lime ) .uumMcfg( 0, SiO2 , 2*U, Fe , 1*U, Mg , 2*U) .aspects(TC.VITREUS, 2, TC.LUCRUM , 4).qual(3, 7.0, 256, 2)
    public static final Material PERIDOT = Material.alloy(
        MaterialId.gt6Modern("peridot"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(150, 255, 150, 127),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 2),
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1),
            new MaterialComponent(MaterialId.gt6Modern("magnesium"), 2)
        )
    );

    // MT.Zircon, legacy id 8419, MT.java L1511:
    // valgemelec ( 8419, "Zircon" , SET_EMERALD , 99, 24, 29, 255, WASHING_FIRESTONE).lens(DYE_INDEX_Red) .uumMcfg( 0, Zr , 1*U, SiO2 , 3*U, O , 2*U) .aspects(TC.VITREUS, 4).setSmelting(Zr, U9).qual(3, 8.0, 384, 2)
    public static final Material ZIRCON = Material.alloy(
        MaterialId.gt6Modern("zircon"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(99, 24, 29, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.ORE_PROCESSING, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("zirconium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 3),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
        )
    );

    // MT.MnO2, legacy id 9126, MT.java L1090:
    // oredustdcmp ( 9126, "Pyrolusite" , SET_DULL , 50, 50, 70, 255, MELTING, INGOTS, MORTAR, MAGNETIC_PASSIVE).setSmelting(Mn, 3*U4) .uumMcfg( 1, Mn , 1*U, O , 2*U) .heat( 808, 2334).addSourceOf(Mn)
    public static final Material PYROLUSITE = Material.alloy(
        MaterialId.gt6Modern("pyrolusite"),
        new ThermalProperties(808, 2334),
        new RgbaColor(50, 50, 70, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.ORE_PROCESSING, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE, MaterialTags.MAGNETIC_PASSIVE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("manganese"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
        )
    );

    // MT.MgCO3, legacy id 8016, MT.java L1101:
    // oredustdcmp ( 8016, "Magnesium Carbonate" , SET_DULL , 240, 230, 230, 255, MELTING, MOLTEN, INGOTS, "Magnesite") .uumMcfg( 0, Mg , 1*U, CO3 , 4*U) .heat( 623, 3000)
    public static final Material MAGNESIUM_CARBONATE = Material.alloy(
        MaterialId.gt6Modern("magnesium_carbonate"),
        new ThermalProperties(623, 3000),
        new RgbaColor(240, 230, 230, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.ORE_PROCESSING, MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("magnesium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("carbon_trioxide"), 4)
        )
    );

    // MT.Talc, legacy id 9169, MT.java L1236:
    // oredustelec ( 9169, "Talc" , SET_DULL , 95, 145, 95, 255, "Soapstone") .uumMcfg( 0, Mg , 3*U, SiO2 ,12*U, H2O , 3*U, O , 3*U)
    public static final Material TALC = Material.alloy(
        MaterialId.gt6Modern("talc"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(95, 145, 95, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("magnesium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 12),
            new MaterialComponent(MaterialId.gt6Modern("water"), 3),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Gypsum, legacy id 9161, MT.java L1106:
    // oredustdcmp ( 9161, "Gypsum" , SET_POWDER , 240, 240, 240, 255, MORTAR) .uumMcfg( 6, CaSO4 , 6*U, H2O , 6*U) .heat(1730, 3000)
    public static final Material GYPSUM = Material.alloy(
        MaterialId.gt6Modern("gypsum"),
        new ThermalProperties(1730, 3000),
        new RgbaColor(240, 240, 240, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcium_sulfate"), 6),
            new MaterialComponent(MaterialId.gt6Modern("water"), 6)
        )
    );

    // MT.Asbestos, legacy id 9103, MT.java L1235:
    // oredustelec ( 9103, "Asbestos" , SET_LAPIS , 230, 230, 230, 255, FURNACE, MORTAR, PLATES, INGOTS, MELTING, EXTRUDER, EXTRUDER_SIMPLE, "Chrysotile") .uumMcfg( 0, Mg , 3*U, SiO2 , 6*U, H2O , 6*U, O , 3*U)
    public static final Material ASBESTOS = Material.alloy(
        MaterialId.gt6Modern("asbestos"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(230, 230, 230, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("magnesium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 6),
            new MaterialComponent(MaterialId.gt6Modern("water"), 6),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Monazite, legacy id 8338, MT.java L1626:
    // elec ( 8338, "Monazite" , SET_REDSTONE , 50, 70, 50, 255, G_GEM_ORES, CRYSTAL, BRITTLE, CRYSTALLISABLE, BLACKLISTED_SMELTER) .setMcfg( 0, RareEarth , 1*U, PO4 , 1*U) .aspects(TC.POTENTIA , 1, TC.NEBRISUM, 1).addSourceOf(He)
    public static final Material MONAZITE = Material.alloy(
        MaterialId.gt6Modern("monazite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(50, 70, 50, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("rare_earth"), 1),
            new MaterialComponent(MaterialId.gt6Modern("phosphate"), 1)
        )
    );

    // MT.OREMATS.Borax, legacy id 9139, MT.java L3765:
    // oredustdcmp( 9139, "Borax" , SET_FINE , 250, 250, 250, 255, MORTAR, BLACKLISTED_SMELTER ) .addSourceOf(B,Na ).setMcfg( 0, Na , 2*U, B , 4*U, H2O ,30*U, O , 7*U)
    public static final Material BORAX = Material.alloy(
        MaterialId.gt6Modern("borax"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(250, 250, 250, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("sodium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("boron"), 4),
            new MaterialComponent(MaterialId.gt6Modern("water"), 30),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 7)
        )
    );

    // MT.OREMATS.Zeolite, legacy id 9165, MT.java L3737:
    // oredustelec( 9165, "Zeolite" , SET_DULL , 240, 230, 230, 255, MORTAR, BLACKLISTED_SMELTER ) .addSourceOf(Na,Al ).setMcfg( 0, Al2O3 , 5*U, Na , 2*U, SiO2 ,12*U, H2O , 6*U, O , 1*U)
    public static final Material ZEOLITE = Material.alloy(
        MaterialId.gt6Modern("zeolite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(240, 230, 230, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("sodium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 12),
            new MaterialComponent(MaterialId.gt6Modern("water"), 6),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    // MT.OREMATS.Coltan, legacy id 9247, MT.java L3746:
    // oredustcent( 9247, "Coltan" , SET_METALLIC , 105, 83, 66, 255, MORTAR, BLACKLISTED_SMELTER, WASHING_FIRESTONE ) .addSourceOf(Ta,Nb,Mn ).setMcfg( 0, Tantalite , 1*U, Columbite , 1*U)
    public static final Material COLTAN = Material.alloy(
        MaterialId.gt6Modern("coltan"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(105, 83, 66, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("tantalite"), 1),
            new MaterialComponent(MaterialId.gt6Modern("columbite"), 1)
        )
    );

    // MT.OREMATS.Lepidolite, legacy id 9149, MT.java L3769:
    // oredustelec( 9149, "Lepidolite" , SET_FINE , 240, 50, 140, 255, MORTAR, BLACKLISTED_SMELTER ) .addSourceOf(Al,K,Li,F).setMcfg( 0, Al2O3 ,10*U, K , 1*U, Li , 3*U, F , 2*U, O , 6*U)
    public static final Material LEPIDOLITE = Material.alloy(
        MaterialId.gt6Modern("lepidolite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(240, 50, 140, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 10),
            new MaterialComponent(MaterialId.gt6Modern("potassium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("lithium"), 3),
            new MaterialComponent(MaterialId.gt6Modern("fluorine"), 2),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 6)
        )
    );

    // MT.OREMATS.Spodumene, legacy id 9146, MT.java L3768:
    // oredustelec( 9146, "Spodumene" , SET_DULL , 190, 170, 170, 255, MORTAR, BLACKLISTED_SMELTER ) .addSourceOf(Al,Li ).setMcfg( 0, Al2O3 , 5*U, Li , 2*U, SiO2 ,12*U, O , 1*U)
    public static final Material SPODUMENE = Material.alloy(
        MaterialId.gt6Modern("spodumene"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(190, 170, 170, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("lithium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 12),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    // MT.OREMATS.Chromite, legacy id 9113, MT.java L3750:
    // oredustelec( 9113, "Chromite" , SET_METALLIC , 35, 20, 15, 255, MORTAR, BLACKLISTED_SMELTER, WASHING_FIRESTONE ).setSmelting(Cr , 2*U9).addSourceOf(Cr,Fe ).setMcfg( 0, Fe , 1*U, Cr , 2*U, O , 4*U) .qual(0)
    public static final Material CHROMITE = Material.alloy(
        MaterialId.gt6Modern("chromite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(35, 20, 15, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1),
            new MaterialComponent(MaterialId.gt6Modern("chromium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 4)
        )
    );

    // MT.OREMATS.Pitchblende, legacy id 9155, MT.java L3754:
    // oredustcent( 9155, "Pitchblende" , SET_RAD , 100, 110, 0, 255, MORTAR, BLACKLISTED_SMELTER ).setSmelting(U_238, U5).addSourceOf(U_238,Th ).setMcfg( 0, Uraninite , 3*U, Th , 1*U, Pb , 1*U)
    public static final Material PITCHBLENDE = Material.alloy(
        MaterialId.gt6Modern("pitchblende"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(100, 110, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("uraninite"), 3),
            new MaterialComponent(MaterialId.gt6Modern("thorium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("lead"), 1)
        )
    );

    // MT.OREMATS.Uraninite, legacy id 9134, MT.java L3703:
    // oredustdcmp( 9134, "Uraninite" , SET_RAD , 35, 35, 35, 255, BLACKLISTED_SMELTER ).setSmelting(U_238, U3).addSourceOf(U_238 ).setMcfg( 1, U_238 , 1*U, O , 2*U)
    public static final Material URANINITE = Material.alloy(
        MaterialId.gt6Modern("uraninite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(35, 35, 35, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("uranium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
        )
    );

    // MT.OREMATS.Bastnasite, legacy id 9144, MT.java L3753:
    // oredustelec( 9144, "Bastnasite" , SET_FINE , 200, 110, 45, 255, MORTAR, BLACKLISTED_SMELTER ).setSmelting(Ce , U9).addSourceOf(Ce,F ).setMcfg( 0, Ce , 1*U, C , 1*U, F , 1*U, O , 3*U)
    public static final Material BASTNASITE = Material.alloy(
        MaterialId.gt6Modern("bastnasite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(200, 110, 45, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("cerium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("carbon"), 1),
            new MaterialComponent(MaterialId.gt6Modern("fluorine"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.OREMATS.Galena, legacy id 9117, MT.java L3717:
    // oredustdcmp( 9117, "Galena" , SET_DULL , 100, 60, 100, 255, G_GEM_ORES, MORTAR, FURNACE ).setSmelting(Pb , U3).addSourceOf(Pb,Ag ).uumMcfg( 0, Pb , 3*U, Ag , 3*U, S , 2*U)
    public static final Material GALENA = Material.alloy(
        MaterialId.gt6Modern("galena"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(100, 60, 100, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("lead"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silver"), 3),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 2)
        )
    );

    // MT.OREMATS.Barite, legacy id 9160, MT.java L3722:
    // oredustelec( 9160, "Barite" , SET_DULL , 230, 235, 255, 255, G_GEM_ORES, MORTAR, BLACKLISTED_SMELTER ).setSmelting(Ba , U9).addSourceOf(Ba ).uumMcfg( 0, Ba , 1*U, S , 1*U, O , 4*U) .heat(1853)
    public static final Material BARITE = Material.alloy(
        MaterialId.gt6Modern("barite"),
        new ThermalProperties(1853, 3706),
        new RgbaColor(230, 235, 255, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("barium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 4)
        )
    );

    // MT.OREMATS.Kyanite, legacy id 9166, MT.java L3774:
    // oredustelec( 9166, "Kyanite" , SET_FLINT , 110, 110, 250, 255, MORTAR, BLACKLISTED_SMELTER ) .addSourceOf(Al ).setMcfg( 0, Al2O3 , 5*U, SiO2 , 3*U)
    public static final Material KYANITE = Material.alloy(
        MaterialId.gt6Modern("kyanite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(110, 110, 250, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 3)
        )
    );

    // MT.OREMATS.Glauconite, legacy id 9150, MT.java L3770:
    // oredustelec( 9150, "Glauconite" , SET_DULL , 130, 180, 60, 255, MORTAR, BLACKLISTED_SMELTER, "GlauconiteSand" ) .addSourceOf(Al,K ).setMcfg( 0, Al2O3 ,10*U, K , 1*U, Mg , 2*U, H2O , 3*U, O , 7*U)
    public static final Material GLAUCONITE = Material.alloy(
        MaterialId.gt6Modern("glauconite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(130, 180, 60, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 10),
            new MaterialComponent(MaterialId.gt6Modern("potassium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("magnesium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("water"), 3),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 7)
        )
    );

    // MT.OREMATS.Cooperite, legacy id 9116, MT.java L3718:
    // oredustdcmp( 9116, "Cooperite" , SET_METALLIC , 130, 160, 230, 255, G_GEM_ORES, MORTAR, BLACKLISTED_SMELTER, WASHING_MERCURY, "Sheldonite" ).setSmelting(Pt , U3).addSourceOf(Pt,Ni,Pd ).uumMcfg( 0, Pt , 3*U, Ni , 1*U, Pd , 1*U, S , 1*U) .setLocal("Sheldonite")
    public static final Material COOPERITE = Material.alloy(
        MaterialId.gt6Modern("cooperite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(130, 160, 230, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("platinum"), 3),
            new MaterialComponent(MaterialId.gt6Modern("nickel"), 1),
            new MaterialComponent(MaterialId.gt6Modern("palladium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 1)
        )
    );

    // MT.OREMATS.Sperrylite, legacy id 9212, MT.java L3758:
    // oredustelec( 9212, "Sperrylite" , SET_SHINY , 105, 105, 105, 255, MORTAR, BLACKLISTED_SMELTER, WASHING_MERCURY ).setSmelting(Pt , U4).addSourceOf(Pt,As ).setMcfg( 0, Pt , 1*U, As , 2*U)
    public static final Material SPERRYLITE = Material.alloy(
        MaterialId.gt6Modern("sperrylite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(105, 105, 105, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.ORE_PROCESSING, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("platinum"), 1),
            new MaterialComponent(MaterialId.gt6Modern("arsenic"), 2)
        )
    );

    // MT.OREMATS.Wulfenite, legacy id 9136, MT.java L3752:
    // oredustcent( 9136, "Wulfenite" , SET_DULL , 255, 128, 0, 255, MORTAR, BLACKLISTED_SMELTER ).setSmelting(Mo , U9).addSourceOf(Mo,Pb ).setMcfg( 0, Pb , 1*U, Mo , 1*U, O , 4*U)
    public static final Material WULFENITE = Material.alloy(
        MaterialId.gt6Modern("wulfenite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(255, 128, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("lead"), 1),
            new MaterialComponent(MaterialId.gt6Modern("molybdenum"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 4)
        )
    );

    // MT.OREMATS.Molybdenite, legacy id 9123, MT.java L3710:
    // oredustdcmp( 9123, "Molybdenite" , SET_METALLIC , 25, 25, 25, 255, G_GEM_ORES, MORTAR, BLACKLISTED_SMELTER, WASHING_FIRESTONE ).setSmelting(Mo , U4).addSourceOf(Mo ).uumMcfg( 0, Mo , 1*U, S , 2*U)
    public static final Material MOLYBDENITE = Material.alloy(
        MaterialId.gt6Modern("molybdenite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(25, 25, 25, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.ORE_PROCESSING, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("molybdenum"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 2)
        )
    );

    // MT.OREMATS.Powellite, legacy id 9124, MT.java L3751:
    // oredustcent( 9124, "Powellite" , SET_DULL , 255, 255, 0, 255, MORTAR, BLACKLISTED_SMELTER ).setSmelting(Mo , U9).addSourceOf(Mo ).setMcfg( 0, Ca , 1*U, Mo , 1*U, O , 4*U)
    public static final Material POWELLITE = Material.alloy(
        MaterialId.gt6Modern("powellite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(255, 255, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("molybdenum"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 4)
        )
    );

    // MT.OREMATS.Scheelite, legacy id 9128, MT.java L3725:
    // oredustdcmp( 9128, "Scheelite" , SET_DULL , 200, 140, 20, 255, BLACKLISTED_SMELTER, WASHING_FIRESTONE, "CalciumTungstate" ) .addSourceOf(W ).uumMcfg( 0, Ca , 1*U, WO3 , 4*U, O , 1*U) .qual(3)
    public static final Material SCHEELITE = Material.alloy(
        MaterialId.gt6Modern("scheelite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(200, 140, 20, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("tungsten_trioxide"), 4),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    // MT.OREMATS.Russellite, legacy id 9196, MT.java L3732:
    // oredustdcmp( 9196, "Russellite" , SET_DULL , 55, 50, 35, 255, BLACKLISTED_SMELTER, WASHING_FIRESTONE ).setSmelting(WO3 ,4* U9).addSourceOf(W,Bi ).setMcfg( 0, Bi , 2*U, WO3 , 4*U, O , 3*U) .qual(3)
    public static final Material RUSSELLITE = Material.alloy(
        MaterialId.gt6Modern("russellite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(55, 50, 35, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("bismuth"), 2),
            new MaterialComponent(MaterialId.gt6Modern("tungsten_trioxide"), 4),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.OREMATS.Tungstate, legacy id 9133, MT.java L3729:
    // oredustdcmp( 9133, "Tungstate" , SET_DULL , 55, 50, 35, 255, BLACKLISTED_SMELTER, WASHING_FIRESTONE ) .addSourceOf(W,Li ).uumMcfg( 0, Li , 2*U, WO3 , 4*U, O , 1*U) .qual(3)
    public static final Material TUNGSTATE = Material.alloy(
        MaterialId.gt6Modern("tungstate"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(55, 50, 35, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("lithium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("tungsten_trioxide"), 4),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    // MT.OREMATS.Pinalite, legacy id 9197, MT.java L3733:
    // oredustdcmp( 9197, "Pinalite" , SET_DULL , 55, 50, 35, 255, BLACKLISTED_SMELTER, WASHING_FIRESTONE ).setSmelting(WO3 ,4*U11).addSourceOf(W,Pb ).uumMcfg( 0, Pb , 3*U, WO3 , 4*U, Cl , 2*U, O , 2*U) .qual(3)
    public static final Material PINALITE = Material.alloy(
        MaterialId.gt6Modern("pinalite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(55, 50, 35, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("lead"), 3),
            new MaterialComponent(MaterialId.gt6Modern("tungsten_trioxide"), 4),
            new MaterialComponent(MaterialId.gt6Modern("chlorine"), 2),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
        )
    );

    // MT.OREMATS.Garnierite, legacy id 9118, MT.java L3702:
    // oredustelec( 9118, "Garnierite" , SET_METALLIC , 50, 200, 70, 255, MORTAR, BLACKLISTED_SMELTER, MAGNETIC_PASSIVE, WASHING_PERSULFATE ).setSmelting(Ni , 3*U4).addSourceOf(Ni ).setMcfg( 1, Ni , 1*U, O , 1*U) .qual(0)
    public static final Material GARNIERITE = Material.alloy(
        MaterialId.gt6Modern("garnierite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(50, 200, 70, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.MAGNETIC_PASSIVE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("nickel"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    // MT.OREMATS.Cobaltite, legacy id 9115, MT.java L3716:
    // oredustdcmp( 9115, "Cobaltite" , SET_METALLIC , 80, 80, 250, 255, G_GEM_ORES, MORTAR, BLACKLISTED_SMELTER, MAGNETIC_PASSIVE, WASHING_PERSULFATE ).setSmelting(Co , U4).addSourceOf(Co,As ).uumMcfg( 0, Co , 1*U, As , 1*U, S , 1*U) .qual(0)
    public static final Material COBALTITE = Material.alloy(
        MaterialId.gt6Modern("cobaltite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(80, 80, 250, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.ORE_PROCESSING, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE, MaterialTags.MAGNETIC_PASSIVE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("cobalt"), 1),
            new MaterialComponent(MaterialId.gt6Modern("arsenic"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 1)
        )
    );

    // MT.OREMATS.Pentlandite, legacy id 9145, MT.java L3713:
    // oredustdcmp( 9145, "Pentlandite" , SET_DULL , 165, 150, 5, 255, G_GEM_ORES, MORTAR, BLACKLISTED_SMELTER, MAGNETIC_PASSIVE, WASHING_PERSULFATE ).setSmelting(Ni , U3).addSourceOf(Ni ).uumMcfg( 0, Ni , 9*U, S , 8*U) .qual(0)
    public static final Material PENTLANDITE = Material.alloy(
        MaterialId.gt6Modern("pentlandite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(165, 150, 5, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE, MaterialTags.MAGNETIC_PASSIVE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("nickel"), 9),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 8)
        )
    );

    // MT.OREMATS.Cinnabar, legacy id 9114, MT.java L3709:
    // oredustcent( 9114, "Cinnabar" , SET_REDSTONE , 150, 0, 0, 255, G_GEM_ORES_TRANSPARENT, MORTAR, BRITTLE, CRYSTAL, PULVERIZING_CINNABAR ).setSmelting(Hg , U3).addSourceOf(Hg ).uumMcfg( 0, Hg , 1*U, S , 1*U)
    public static final Material CINNABAR = Material.alloy(
        MaterialId.gt6Modern("cinnabar"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(150, 0, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.ORE_PROCESSING, MaterialTags.DUST_FORMS, MaterialTags.GEM_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("mercury"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 1)
        )
    );

    // MT.OREMATS.Tetrahedrite, legacy id 9132, MT.java L3719:
    // oredustdcmp( 9132, "Tetrahedrite" , SET_DULL , 200, 32, 0, 255, G_GEM_ORES, MORTAR, FURNACE, WASHING_PERSULFATE ).setSmelting(Cu , U4).addSourceOf(Cu,Sb,Fe ).uumMcfg( 0, Cu , 3*U, Sb , 1*U, Fe , 1*U, S , 3*U)
    public static final Material TETRAHEDRITE = Material.alloy(
        MaterialId.gt6Modern("tetrahedrite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(200, 32, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("copper"), 3),
            new MaterialComponent(MaterialId.gt6Modern("antimony"), 1),
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 3)
        )
    );

    // MT.OREMATS.Stibnite, legacy id 9131, MT.java L3712:
    // oredustdcmp( 9131, "Stibnite" , SET_METALLIC , 70, 70, 70, 255, G_GEM_ORES, MORTAR, BLACKLISTED_SMELTER ).setSmelting(Sb , U4).addSourceOf(Sb ).uumMcfg( 0, Sb , 2*U, S , 3*U) .heat(823)
    public static final Material STIBNITE = Material.alloy(
        MaterialId.gt6Modern("stibnite"),
        new ThermalProperties(823, 1646),
        new RgbaColor(70, 70, 70, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("antimony"), 2),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 3)
        )
    );

    // MT.Th "Thorium", legacy id 900, MT.java L480:
    // actinide( 900, "Thorium", "Th", 90, 142, 2115, 5061, 11.72, SET_RAD, 0, 30, 0,
    // "Thorium232", "Th232").aspects_met_rad(2, 1). Registered here (not in the
    // bulk metal batch) because only the T127G task 4 ore.large.beryllium spread
    // role (L909) requires it; element stats/thermal/color are the factory values.
    public static final Material THORIUM = Material.element(
        MaterialId.gt6Modern("thorium"),
        new ElementStats("Th", 90, 142),
        new ThermalProperties(2115, 5061),
        new RgbaColor(0, 30, 0, 255),
        Set.of(
            MaterialTags.METAL,
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.INGOT_FORMS
        )
    );

    private LargeVeinMaterials() {
    }

    public static List<Material> values() {
        return List.of(            APATITE,
            BLUE_PHOSPHORUS,
            PHOSPHATE,
            LAZURITE,
            SODALITE,
            LAPIS,
            AZURITE,
            BLUE_SAPPHIRE,
            ORANGE_SAPPHIRE,
            YELLOW_SAPPHIRE,
            GREEN_SAPPHIRE,
            PURPLE_SAPPHIRE,
            RUBY,
            ALMANDINE,
            PYROPE,
            ANDRADITE,
            UVAROVITE,
            GROSSULAR,
            SPESSARTINE,
            GRAPHITE,
            DIAMOND,
            AQUAMARINE,
            MAXIXE,
            EMERALD,
            BIXBITE,
            GOSHENITE,
            HELIODOR,
            MORGANITE,
            IODINE_SALT,
            SALT,
            SYLVITE,
            REDSTONE,
            MILKY_QUARTZ,
            CERTUS_QUARTZ,
            PERIDOT,
            ZIRCON,
            PYROLUSITE,
            MAGNESIUM_CARBONATE,
            TALC,
            GYPSUM,
            ASBESTOS,
            MONAZITE,
            BORAX,
            ZEOLITE,
            COLTAN,
            LEPIDOLITE,
            SPODUMENE,
            CHROMITE,
            PITCHBLENDE,
            URANINITE,
            BASTNASITE,
            GALENA,
            BARITE,
            KYANITE,
            GLAUCONITE,
            COOPERITE,
            SPERRYLITE,
            WULFENITE,
            MOLYBDENITE,
            POWELLITE,
            SCHEELITE,
            RUSSELLITE,
            TUNGSTATE,
            PINALITE,
            GARNIERITE,
            COBALTITE,
            PENTLANDITE,
            CINNABAR,
            TETRAHEDRITE,
            STIBNITE,
            THORIUM
        );
    }
}
