// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G task 6 (D092) small-ore material catalog: the minimal set of legacy
 * identities required by the 37 fixed Overworld unconditional small-ore
 * registrations (Loader_Worldgen.java L800-L835, L848) that were still
 * missing after the D089/D091 batches (the other 30 fixed-entry primaries already exist; the 20 GEN_GEMS flag primaries all predate this batch).
 *
 * <p>Every entry is locked to the T120 material catalog
 * ({@code migration/generated/material-catalog.json}, identities by
 * {@code legacySymbol}): compositions are the legacy {@code setMcfg}/{@code uumMcfg}
 * unit ratios (relative parts, the leading common-divider argument normalizes),
 * colors are the legacy RGBA factory arguments, and thermal points follow the
 * legacy {@code heat()} semantics (single-argument {@code heat(x)} sets boiling
 * to {@code 2*x}, OreDictMaterial.java L906-913; no {@code heat()} call keeps
 * the legacy defaults 1000 K / 3000 K, OreDictMaterial.java L248).</p>
 *
 * <p>All entries carry {@link MaterialTags#ORE_FORMS} because the small-ore
 * generator places the primary material as host-aware small-ore blocks
 * (D092); {@link MaterialTags#DUST_FORMS} covers the legacy mortar/macerator
 * dust capability. MORTAR_GRINDABLE mirrors the legacy factory-chain flags
 * verbatim. ORE_PROCESSING (purified/centrifuged families) is deliberately
 * NOT granted: those forms stay owned by the reviewed ore-processing recipe
 * batches (D081/D087/D089 precedent). Composition components reference
 * not-yet-registered materials (zircon, sodium, calcium, caesium, ...) following
 * the D081 precedent that components are owned by their own batches.</p>
 */
public final class SmallOreMaterials {

    // MT.Efrine, legacy id 8747, MT.java L1835:
    // metalore (8747, "Efrine", 80,107,72, UNBURNABLE,
    // MAGNETIC_PASSIVE, WITHER_PROOF, MOLTEN, WASHING_MERCURY)
    //   .qual(3, 9.0, 500, 3).aspects(...).heat(MeteoricSteel)
    // MeteoricSteel (MT.java L1738) copies Steel's 2046/3134 K boundaries
    // with +200 K on each side, hence 2246/3334 K. This focused slice keeps
    // only the modeled form/magnetic capabilities required by T127G-W-I1.
    public static final Material EFRINE = Material.simple(
        MaterialId.gt6Modern("efrine"),
        new ThermalProperties(2246, 3334),
        new RgbaColor(80, 107, 72, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MAGNETIC_PASSIVE
        )
    );

    // MT.Amber, legacy id 8310, MT.java L1439:
    // valgem ( 8310, "Amber" , SET_RUBY , 255, 180, 0, 127 , MORTAR, CRYSTALLISABLE ).lens(DYE_INDEX_Orange ) .aspects(TC.VITREUS, 1, TC.VINCULUM , 2).qual(3, 4.0, 256, 3).heat(473)
    public static final Material AMBER = Material.simple(
        MaterialId.gt6Modern("amber"),
        // heat(473): single-argument overload sets boiling to 2*473 = 946
        // (OreDictMaterial.java L906-913).
        new ThermalProperties(473, 946),
        new RgbaColor(255, 180, 0, 127),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE)
    );

    // MT.Craponite, legacy id 8322, MT.java L1442:
    // valgem ( 8322, "Craponite" , SET_FLINT , 255, 170, 185, 127 , MORTAR, CRYSTALLISABLE ).lens(DYE_INDEX_Magenta ) .aspects(TC.VITREUS, 3, TC.LUCRUM, 3, TC.STRONTIO , 2).qual(3, 7.0, 256, 2)
    public static final Material CRAPONITE = Material.simple(
        MaterialId.gt6Modern("craponite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(255, 170, 185, 127),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE)
    );

    // MT.Eudialyte, legacy id 8421, MT.java L1513:
    // dcmp ( 8421, "Eudialyte" , SET_LAPIS , 155, 96, 114, 255, G_GEM_ORES, CRYSTAL, MORTAR, BRITTLE) .setMcfg( 0, Zircon ,18*U, MnO2 , 3*U, Na ,15*U, Ca , 6*U, Cl, U*2, SiO2, 75*U, O, 12*U) .aspects(TC.VITREUS, 2)
    public static final Material EUDIALYTE = Material.alloy(
        MaterialId.gt6Modern("eudialyte"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(155, 96, 114, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("zircon"), 18),
            new MaterialComponent(MaterialId.gt6Modern("pyrolusite"), 3),
            new MaterialComponent(MaterialId.gt6Modern("sodium"), 15),
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 6),
            new MaterialComponent(MaterialId.gt6Modern("chlorine"), 2),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 75),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 12)
        )
    );

    // MT.OREMATS.Malachite, legacy id 9156, MT.java L3755:
    // oredustelec( 9156, "Malachite" , SET_LAPIS , 5, 95, 5, 255, MORTAR, G_GEM_ORES, FURNACE, WASHING_PERSULFATE ).setSmelting(Cu , U6).addSourceOf(Cu ).setMcfg( 0, Cu , 2*U, CO3 , 4*U, H , 2*U, O , 2*U)
    public static final Material MALACHITE = Material.alloy(
        MaterialId.gt6Modern("malachite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(5, 95, 5, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("copper"), 2),
            // CO3 resolves through the T120 mechanical mapping (carbon_trioxide),
            // the same D089 precedent as MAGNESIUM_CARBONATE.
            new MaterialComponent(MaterialId.gt6Modern("carbon_trioxide"), 4),
            new MaterialComponent(MaterialId.gt6Modern("hydrogen"), 2),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
        )
    );

    // MT.OREMATS.Pollucite, legacy id 9147, MT.java L3738:
    // oredustelec( 9147, "Pollucite" , SET_DULL , 240, 210, 210, 255, MORTAR, BLACKLISTED_SMELTER ) .addSourceOf(Cs,Al ).setMcfg( 0, Al2O3 , 5*U, Cs , 2*U, SiO2 ,12*U, H2O , 6*U, O , 1*U)
    public static final Material POLLUCITE = Material.alloy(
        MaterialId.gt6Modern("pollucite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(240, 210, 210, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 5),
            new MaterialComponent(MaterialId.gt6Modern("caesium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 12),
            new MaterialComponent(MaterialId.gt6Modern("water"), 6),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    // MT.Pyrite, legacy id 9125, MT.java L1237:
    // oredustdcmp ( 9125, "Pyrite" , SET_SHINY , 255, 230, 80, 255, G_GEM_ORES, BLACKLISTED_SMELTER, MORTAR, MAGNETIC_PASSIVE) .uumMcfg( 0, Fe , 1*U, S , 2*U) .aspects(TC.IGNIS, 1, TC.METALLUM, 1, TC.STRONTIO, 1).qual(0).addSourceOf(Fe)
    public static final Material PYRITE = Material.alloy(
        MaterialId.gt6Modern("pyrite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(255, 230, 80, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.MAGNETIC_PASSIVE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 2)
        )
    );

    // MT.S, legacy id 160, MT.java L404 (elemental sulfur):
    // polyatomic ( 160, "Sulfur" , "S" , 16, 16, 388, 717, 2.067, SET_FINE, 234, 234, 0, 255, UUM, FUSION, CHALCOGEN, G_CRYSTAL_ORES, TICKS_PER_SMELT*5, FLAMMABLE, MELTING, MOLTEN, BRITTLE, MORTAR, "Sulphur").aspects(TC.IGNIS, 1)
    public static final Material SULFUR = Material.element(
        MaterialId.gt6Modern("sulfur"),
        new ElementStats("S", 16, 16),
        new ThermalProperties(388, 717),
        new RgbaColor(234, 234, 0, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE
        )
    );

    // MT.Nikolite, legacy id 8340, MT.java L1541 (T127G task 11, D098):
    // redstone( 8340, "Nikolite" , SET_REDSTONE ,  60, 180, 200, 255, MOLTEN, "Electrotine", "Teslatite").lens(DYE_INDEX_Cyan)
    //   .uumMcfg( 0, Sodalite , 5*U, Cu , 3*U, SiO2 , 1*U, Ar , 1*U).aspects(TC.ELECTRUM, 2).heat(1500, 3000).qual(0)
    // Registered because the legacy small-ore gate '!MT.Nikolite.mHidden' is
    // live in clean installs (mHidden defaults F) and the Overworld dim slice
    // is in scope. Tags are ORE_FORMS + DUST_FORMS only: the legacy SET_REDSTONE
    // chain grants no mortar/magnetic capability here.
    public static final Material NIKOLITE = Material.alloy(
        MaterialId.gt6Modern("nikolite"),
        new ThermalProperties(1500, 3000), // heat(1500, 3000) verbatim
        new RgbaColor(60, 180, 200, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("sodalite"), 5),
            new MaterialComponent(MaterialId.gt6Modern("copper"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1),
            // Ar (argon) is not yet a registered modern material; D081
            // component precedent (components are owned by their own batches).
            new MaterialComponent(MaterialId.gt6Modern("argon"), 1)
        )
    );

    private SmallOreMaterials() {
    }

    public static List<Material> values() {
        return List.of(
            AMBER,
            CRAPONITE,
            EUDIALYTE,
            MALACHITE,
            POLLUCITE,
            PYRITE,
            SULFUR,
            NIKOLITE,
            EFRINE
        );
    }
}
