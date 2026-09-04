// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127F batch D2 chemistry/ore catalog extension, unlocking the reviewed Autoclave bauxite
 * recipes (Loader_Recipes_Chem.java L273-284).
 *
 * <p>Every entry is locked to the T120 material catalog
 * ({@code migration/generated/material-catalog.json}, identities by {@code legacySymbol});
 * compositions are the legacy {@code setMcfg}/{@code uumMcfg} unit ratios, colors are the
 * legacy RGBA factory arguments, and thermal points follow the legacy {@code heat()} semantics
 * (single-argument {@code heat(x)} sets boiling to {@code 2*x}, OreDictMaterial.java L906-913;
 * materials without a {@code heat()} call keep the legacy defaults 1000 K / 3000 K,
 * OreDictMaterial.java L248).</p>
 *
 * <p>Compounds are represented through the composed-material kind ({@link Material#alloy});
 * the modern kind name covers any fixed composition, not only metal alloys.</p>
 */
public final class ChemistryMaterials {
    public static final MaterialId BAUXITE_ID = MaterialId.gt6Modern("bauxite");
    public static final MaterialId ILMENITE_ID = MaterialId.gt6Modern("ilmenite");
    public static final MaterialId KAOLINITE_ID = MaterialId.gt6Modern("kaolinite");
    public static final MaterialId ALUMINA_ID = MaterialId.gt6Modern("alumina");
    public static final MaterialId ARSENIC_ID = MaterialId.gt6Modern("arsenic");
    public static final MaterialId ALUMINIUM_HYDROXIDE_ID =
        MaterialId.gt6Modern("aluminium_hydroxide");

    // MT.OREMATS.Bauxite, legacy id 9105, MT.java L3749:
    // setMcfg(0, TiO2 1U, Ilmenite 2U, Al2O3 2U), heat(2800), SET_DULL 200/100/0.
    // ORE_FORMS added by the T127G W-A1 worldgen batch (D088): the legacy ore.large.bauxite
    // vein (Loader_Worldgen.java L890) places Bauxite in the top/bottom/between roles, so
    // the host ore blocks (and their ORE_FORMS-gated crushed forms) are required content.
    public static final Material BAUXITE = Material.alloy(
        BAUXITE_ID,
        new ThermalProperties(2800, 5600),
        new RgbaColor(200, 100, 0, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("rutile"), 1),
            new MaterialComponent(MaterialId.gt6Modern("ilmenite"), 2),
            new MaterialComponent(MaterialId.gt6Modern("alumina"), 2)
        )
    );

    // MT.OREMATS.Ilmenite, legacy id 9120, MT.java L3748:
    // uumMcfg(0, Fe 1U, Ti 1U, O 3U); no heat() call -> legacy defaults 1000/3000.
    // ORE_FORMS added by the T127G W-A1 worldgen batch (D088): the legacy ore.large.bauxite
    // vein (Loader_Worldgen.java L890) places Ilmenite in the spread role.
    public static final Material ILMENITE = Material.alloy(
        ILMENITE_ID,
        new ThermalProperties(1000, 3000),
        new RgbaColor(70, 55, 50, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1),
            new MaterialComponent(MaterialId.gt6Modern("titanium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.TiO2 "Rutile", legacy id 9192, MT.java L1086:
    // uumMcfg(1, Ti 1U, O 2U), heat(Ti.meltingPoint + 100, Ti.meltingPoint is 1941 K in the
    // reviewed core catalog, Ti boiling 3560 K).
    // ORE_FORMS added by the T127G task 4 worldgen batch (D089): the legacy
    // ore.large.titanium vein (Loader_Worldgen.java L911) places TiO2 in the
    // top/bottom roles, so the host ore blocks are required content.
    public static final Material RUTILE = Material.alloy(
        MaterialId.gt6Modern("rutile"),
        new ThermalProperties(2041, 3560),
        new RgbaColor(110, 80, 120, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("titanium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
        )
    );

    // MT.Kaolinite, legacy id 9167, MT.java L217/L1286:
    // clay(..., Ca) expands to Ca 1U + Clay 18U and heat(2000). The ore-processing profile
    // requires the legacy crushed/purified family in addition to its dust forms.
    public static final Material KAOLINITE = Material.alloy(
        KAOLINITE_ID,
        new ThermalProperties(2000, 4000),
        new RgbaColor(245, 235, 235, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("clay"), 18)
        )
    );

    // MT.Al2O3 "Alumina", legacy id 8008, MT.java L1081:
    // uumMcfg(0, Al 2U, O 3U), heat(2345, 3250), SET_METALLIC 120/195/235.
    public static final Material ALUMINA = Material.alloy(
        ALUMINA_ID,
        new ThermalProperties(2345, 3250),
        new RgbaColor(120, 195, 235, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("aluminium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.As "Arsenic", legacy id 330, MT.java L422:
    // metalloid("As", 33p/42n, 887/1090 K), SET_SHINY 103/103/86.
    public static final Material ARSENIC = Material.element(
        ARSENIC_ID,
        new ElementStats("As", 33, 42),
        new ThermalProperties(887, 1090),
        new RgbaColor(103, 103, 86, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS
        )
    );

    // MT.AlO3H3 "Aluminium Hydroxide", legacy id 8014, MT.java L1083:
    // uumMcfg(0, Al 1U, O 3U, H 3U), heat(573) -> boiling 1146.
    public static final Material ALUMINIUM_HYDROXIDE = Material.alloy(
        ALUMINIUM_HYDROXIDE_ID,
        new ThermalProperties(573, 1146),
        new RgbaColor(190, 190, 200, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("aluminium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3),
            new MaterialComponent(MaterialId.gt6Modern("hydrogen"), 3)
        )
    );

    // MT.KOH "Potassium Hydroxide", legacy id 8015, MT.java L1149:
    // uumMcfg(0, K 1U, O 1U, H 1U), heat(633, 1600).
    public static final Material POTASSIUM_HYDROXIDE = Material.alloy(
        MaterialId.gt6Modern("potassium_hydroxide"),
        new ThermalProperties(633, 1600),
        new RgbaColor(250, 220, 220, 255),
        Set.of(MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("potassium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1),
            new MaterialComponent(MaterialId.gt6Modern("hydrogen"), 1)
        )
    );

    // MT.NaOH "Sodium Hydroxide", legacy id 8268, MT.java L1131:
    // uumMcfg(0, Na 1U, O 1U, H 1U), heat(596, 1661).
    public static final Material SODIUM_HYDROXIDE = Material.alloy(
        MaterialId.gt6Modern("sodium_hydroxide"),
        new ThermalProperties(596, 1661),
        new RgbaColor(220, 250, 220, 255),
        Set.of(MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("sodium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1),
            new MaterialComponent(MaterialId.gt6Modern("hydrogen"), 1)
        )
    );

    // MT.KAlO2 "Potassium Aluminate", legacy id 8023, MT.java L1157:
    // uumMcfg(0, K 1U, Al 1U, O 2U), heat(1920) -> boiling 3840.
    public static final Material POTASSIUM_ALUMINATE = Material.alloy(
        MaterialId.gt6Modern("potassium_aluminate"),
        new ThermalProperties(1920, 3840),
        new RgbaColor(250, 230, 230, 255),
        Set.of(MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("potassium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("aluminium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
        )
    );

    // MT.NaAlO2 "Sodium Aluminate", legacy id 8012, MT.java L1140:
    // uumMcfg(0, Na 1U, Al 1U, O 2U), heat(1920) -> boiling 3840.
    public static final Material SODIUM_ALUMINATE = Material.alloy(
        MaterialId.gt6Modern("sodium_aluminate"),
        new ThermalProperties(1920, 3840),
        new RgbaColor(230, 230, 250, 255),
        Set.of(MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("sodium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("aluminium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
        )
    );

    private ChemistryMaterials() {
    }

    public static List<Material> values() {
        return List.of(
            BAUXITE,
            ILMENITE,
            RUTILE,
            KAOLINITE,
            ALUMINA,
            ARSENIC,
            ALUMINIUM_HYDROXIDE,
            POTASSIUM_HYDROXIDE,
            SODIUM_HYDROXIDE,
            POTASSIUM_ALUMINATE,
            SODIUM_ALUMINATE
        );
    }
}
