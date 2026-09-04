// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G task 5 (D091) bedrock-ore material catalog: the minimal set of legacy
 * OREMATS/simple identities required by the 34 GEN_FLOOR bedrock-ore
 * registrations (Loader_Worldgen.java L725-L757) that were still missing after
 * the D089 vein-role batch (22 of the 34 primaries already exist).
 *
 * <p>Every entry is locked to the T120 material catalog
 * ({@code migration/generated/material-catalog.json}, identities by {@code legacySymbol}):
 * compositions are the legacy {@code setMcfg}/{@code uumMcfg} unit ratios (relative
 * parts, the leading common-divider argument normalizes), colors are the legacy RGBA
 * factory arguments, and thermal points follow the legacy {@code heat()} semantics
 * (single-argument {@code heat(x)} sets boiling to {@code 2*x}, OreDictMaterial.java
 * L906-913; integer expressions like {@code 3 * Sn.mMeltingPoint / 2} evaluate with
 * legacy integer division against the pinned element melting points; no {@code heat()}
 * call keeps the legacy defaults 1000 K / 3000 K, OreDictMaterial.java L248).</p>
 *
 * <p>All entries carry {@link MaterialTags#ORE_FORMS} because the bedrock-ore
 * deposits place the primary material as deepslate-hosted ore blocks (D091);
 * {@link MaterialTags#DUST_FORMS} covers the legacy mortar/macerator dust
 * capability. MORTAR_GRINDABLE / MAGNETIC_PASSIVE mirror the legacy
 * factory-chain flags verbatim. P12-F02 grants ORE_PROCESSING only to
 * Wolframite, Huebnerite, Arsenopyrite and Hematite because the reviewed Tin,
 * Bauxite and Copper chains emit their purified/centrifuged tiny forms. Other
 * entries remain deferred. Composition components may reference materials owned
 * by other reviewed batches.</p>
 */
public final class BedrockOreMaterials {

    // MT.OREMATS.Ferberite, legacy id 9194, MT.java L3727:
    // oredustdcmp( 9194, "Ferberite" , SET_DULL , 55, 50, 35, 255, BLACKLISTED_SMELTER, WASHING_FIRESTONE ) .addSourceOf(W,Fe ).uumMcfg( 0, Fe , 1*U, WO3 , 4*U, O , 1*U) .qual(3)
    public static final Material FERBERITE = Material.alloy(
        MaterialId.gt6Modern("ferberite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(55, 50, 35, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1),
            new MaterialComponent(MaterialId.gt6Modern("tungsten_trioxide"), 4),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    // MT.OREMATS.Wolframite, legacy id 9217, MT.java L3726:
    // oredustdcmp( 9217, "Wolframite" , SET_DULL , 55, 50, 35, 255, BLACKLISTED_SMELTER, WASHING_FIRESTONE ) .addSourceOf(W ).uumMcfg( 0, Mg , 1*U, WO3 , 4*U, O , 1*U) .qual(3)
    public static final Material WOLFRAMITE = Material.alloy(
        MaterialId.gt6Modern("wolframite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(55, 50, 35, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.ORE_PROCESSING, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("magnesium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("tungsten_trioxide"), 4),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    // MT.OREMATS.Stolzite, legacy id 9193, MT.java L3731:
    // oredustdcmp( 9193, "Stolzite" , SET_DULL , 55, 50, 35, 255, BLACKLISTED_SMELTER, WASHING_FIRESTONE, "Raspite" ).setSmelting(WO3 ,4* U6).addSourceOf(W,Pb ).uumMcfg( 0, Pb , 1*U, WO3 , 4*U, O , 1*U) .qual(3)
    public static final Material STOLZITE = Material.alloy(
        MaterialId.gt6Modern("stolzite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(55, 50, 35, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("lead"), 1),
            new MaterialComponent(MaterialId.gt6Modern("tungsten_trioxide"), 4),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    // MT.OREMATS.Huebnerite, legacy id 9195, MT.java L3728:
    // oredustdcmp( 9195, "Huebnerite" , SET_DULL , 55, 50, 35, 255, BLACKLISTED_SMELTER, WASHING_FIRESTONE, "Gyubnera" ).addSourceOf(W,Mn ).uumMcfg( 0, Mn , 1*U, WO3 , 4*U, O , 1*U) .qual(3)
    public static final Material HUEBNERITE = Material.alloy(
        MaterialId.gt6Modern("huebnerite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(55, 50, 35, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.ORE_PROCESSING, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("manganese"), 1),
            new MaterialComponent(MaterialId.gt6Modern("tungsten_trioxide"), 4),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 1)
        )
    );

    // MT.OREMATS.Arsenopyrite, legacy id 9216, MT.java L3715:
    // oredustdcmp( 9216, "Arsenopyrite" , SET_CUBE_SHINY, 250, 240, 30, 255, G_GEM_ORES, MORTAR, BLACKLISTED_SMELTER ).setSmelting(As , U4).addSourceOf(Fe,As ).uumMcfg( 0, Fe , 1*U, As , 1*U, S , 1*U) .qual(0)
    public static final Material ARSENOPYRITE = Material.alloy(
        MaterialId.gt6Modern("arsenopyrite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(250, 240, 30, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1),
            new MaterialComponent(MaterialId.gt6Modern("arsenic"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 1)
        )
    );

    // MT.V2O5, legacy id 8234, MT.java L1065:
    // oredustelec ( 8234, "Vanadium Pentoxide" , SET_FINE , 50, 50, 50, 255, WASHING_FIRESTONE, MAGNETIC_PASSIVE) .uumMcfg( 0, V , 2*U, O , 5*U) .addSourceOf(V).setSmelting(V, U7)
    public static final Material VANADIUM_PENTOXIDE = Material.alloy(
        MaterialId.gt6Modern("vanadium_pentoxide"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(50, 50, 50, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.DUST_FORMS,
            MaterialTags.MAGNETIC_PASSIVE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("vanadium"), 2),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 5)
        )
    );

    // MT.Fe2O3, legacy id 9104, MT.java L1094:
    // oredustdcmp ( 9104, "Hematite" , SET_DULL , 145, 90, 90, 255, MELTING, MOLTEN, MORTAR, MAGNETIC_PASSIVE, "BandedIron", "IronOxide") .uumMcfg( 0, Fe , 2*U, O , 3*U) .heat(2 * Fe.mMeltingPoint / 3).addSourceOf(Fe).qual(0)
    public static final Material HEMATITE = Material.alloy(
        MaterialId.gt6Modern("hematite"),
        // heat(2 * Fe.mMeltingPoint / 3): Fe melting 1811 K -> 2*1811/3 = 1207
        // (legacy integer division), boiling 2*1207 = 2414.
        new ThermalProperties(1207, 2414),
        new RgbaColor(145, 90, 90, 255),
        Set.of(
            MaterialTags.ORE_FORMS,
            MaterialTags.ORE_PROCESSING,
            MaterialTags.DUST_FORMS,
            MaterialTags.MORTAR_GRINDABLE,
            MaterialTags.MAGNETIC_PASSIVE
        ),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("iron"), 2),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.OREMATS.Sphalerite, legacy id 9130, MT.java L3711:
    // oredustdcmp( 9130, "Sphalerite" , SET_DULL , 222, 222, 0, 255, G_GEM_ORES, MORTAR, FURNACE, WASHING_PERSULFATE ).setSmelting(Zn , U3).addSourceOf(Zn ).uumMcfg( 0, Zn , 1*U, S , 1*U)
    public static final Material SPHALERITE = Material.alloy(
        MaterialId.gt6Modern("sphalerite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(222, 222, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("zinc"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 1)
        )
    );

    // MT.OREMATS.Smithsonite, legacy id 9211, MT.java L3757:
    // oredustelec( 9211, "Smithsonite" , SET_DULL , 110, 223, 210, 255, MORTAR, BLACKLISTED_SMELTER, WASHING_MERCURY, WASHING_PERSULFATE ).setSmelting(Zn , U6).addSourceOf(Zn ).setMcfg( 0, Zn , 1*U, C , 1*U, O , 3*U)
    public static final Material SMITHSONITE = Material.alloy(
        MaterialId.gt6Modern("smithsonite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(110, 223, 210, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("zinc"), 1),
            new MaterialComponent(MaterialId.gt6Modern("carbon"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 3)
        )
    );

    // MT.Niter, legacy id 8206, MT.java L1293:
    // oredustcent ( 8206, "Niter" , SET_FLINT , 255, 200, 200, 255, G_GEM_ORES, FLAMMABLE, BRITTLE, MORTAR, CRYSTAL, "Nitre") .uumMcfg( 0, KNO3 , 1*U, NaNO3 , 1*U) .addSourceOf(Na,K).heat(607)
    public static final Material NITER = Material.alloy(
        MaterialId.gt6Modern("niter"),
        // heat(607): single-argument overload sets boiling to 2*607 = 1214
        // (OreDictMaterial.java L906-913).
        new ThermalProperties(607, 1214),
        new RgbaColor(255, 200, 200, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("potassium_nitrate"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sodium_nitrate"), 1)
        )
    );

    // MT.OREMATS.Cassiterite, legacy id 9108, MT.java L3701:
    // oredustelec( 9108, "Cassiterite" , SET_METALLIC , 220, 220, 220, 255, MORTAR, FURNACE, "CassiteriteSand" ).setSmelting(Sn , 3*U4).addSourceOf(Sn ).setMcfg( 1, Sn , 1*U, O , 2*U) .heat(3 * Sn.mMeltingPoint / 2)
    public static final Material CASSITERITE = Material.alloy(
        MaterialId.gt6Modern("cassiterite"),
        // heat(3 * Sn.mMeltingPoint / 2): Sn melting 505 K -> 3*505/2 = 757
        // (legacy integer division), boiling 2*757 = 1514.
        new ThermalProperties(757, 1514),
        new RgbaColor(220, 220, 220, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("tin"), 1),
            new MaterialComponent(MaterialId.gt6Modern("oxygen"), 2)
        )
    );

    // MT.OREMATS.Chalcopyrite, legacy id 9111, MT.java L3714:
    // oredustdcmp( 9111, "Chalcopyrite" , SET_DULL , 160, 120, 40, 255, G_GEM_ORES, MORTAR, FURNACE ).setSmelting(Cu , 2*U9).addSourceOf(Cu,Fe ).uumMcfg( 0, Cu , 1*U, Fe , 1*U, S , 2*U) .qual(0)
    public static final Material CHALCOPYRITE = Material.alloy(
        MaterialId.gt6Modern("chalcopyrite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(160, 120, 40, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("copper"), 1),
            new MaterialComponent(MaterialId.gt6Modern("iron"), 1),
            new MaterialComponent(MaterialId.gt6Modern("sulfur"), 2)
        )
    );

    private BedrockOreMaterials() {
    }

    public static java.util.List<Material> values() {
        return List.of(
            FERBERITE, WOLFRAMITE, STOLZITE, HUEBNERITE, ARSENOPYRITE,
            VANADIUM_PENTOXIDE, HEMATITE, SPHALERITE, SMITHSONITE, NITER,
            CASSITERITE, CHALCOPYRITE
        );
    }
}
