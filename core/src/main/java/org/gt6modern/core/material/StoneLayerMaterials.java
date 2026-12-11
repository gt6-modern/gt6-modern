// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G task 7 (D093) stone-layer material catalog: the minimal set of legacy
 * rock identities required by the first Overworld stone-layer slice
 * ({@code OverworldStoneLayers}, legacy {@code Loader_Worldgen.java} L110-L475).
 *
 * <p>Every entry is locked to the T120 material catalog
 * ({@code migration/generated/material-catalog.json}, identities by
 * {@code legacySymbol}): compositions are the legacy {@code setMcfg} unit
 * ratios (relative parts; the leading common-divider argument normalizes),
 * colors are the legacy RGBA factory arguments, and thermal points follow the
 * legacy {@code heat()} semantics (single-argument {@code heat(x)} sets
 * boiling to {@code 2*x}, OreDictMaterial.java L906-913; no {@code heat()}
 * call keeps the legacy defaults 1000 K / 3000 K, OreDictMaterial.java L248).
 * The {@code stone}/{@code stonecent}/{@code stoneelec} factories without
 * {@code setMcfg} become {@link MaterialKind#SIMPLE} (Andesite, Diorite).</p>
 *
 * <p>The rocks deliberately carry no form tags: this batch registers only the
 * world-generation stone/cobble-replacement blocks, no ore/dust/ingot forms
 * (the rock-dust/rock-crusher capability is owned by its own future batch).
 * Legacy factory flags not yet modeled in the tag system (UNBURNABLE,
 * UNRECYCLABLE, BETWEENLANDS dimension gating) are not ported; composition
 * components reference not-yet-registered materials (flint, biotite,
 * potassium_feldspar) per the D081 precedent that components are owned by
 * their own batches.</p>
 */
public final class StoneLayerMaterials {

    // MT.STONES.Basalt, legacy id 8505, MT.java L3819:
    // stonecent ( 8505, "Basalt" ,  60,  50,  50, 255, UNBURNABLE, UNRECYCLABLE) .setMcfg( 0, Peridot , 1*U, CaCO3 , 3*U, Flint , 8*U, DarkAsh , 4*U) .aspects(TC.TENEBRAE, 1).qual(1, 3.0, 32, 2).setGenerifying(Stone).heat(1673)
    public static final Material BASALT = Material.alloy(
        MaterialId.gt6Modern("basalt"),
        // heat(1673): single-argument overload sets boiling to 2*1673 = 3346
        // (OreDictMaterial.java L906-913).
        new ThermalProperties(1673, 3346),
        new RgbaColor(60, 50, 50, 255),
        Set.of(),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("peridot"), 1),
            new MaterialComponent(MaterialId.gt6Modern("calcium_carbonate"), 3),
            new MaterialComponent(MaterialId.gt6Modern("flint"), 8),
            new MaterialComponent(MaterialId.gt6Modern("dark_ashes"), 4)
        )
    );

    // MT.STONES.Marble, legacy id 8506, MT.java L3820:
    // stonecent ( 8506, "Marble" , 200, 200, 200, 255) .setMcfg( 0, Mg , 1*U, CaCO3 , 7*U) .aspects(TC.PERFODIO, 1).qual(1, 2.5, 16, 1).setGenerifying(Stone).setSmelting(CaCO3, 2*U3)
    public static final Material MARBLE = Material.alloy(
        MaterialId.gt6Modern("marble"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(200, 200, 200, 255),
        Set.of(),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("magnesium"), 1),
            new MaterialComponent(MaterialId.gt6Modern("calcium_carbonate"), 7)
        )
    );

    // MT.STONES.Limestone, legacy id 9189, MT.java L3821:
    // stonecent ( 9189, "Limestone" , 230, 200, 130, 255, BETWEENLANDS) .setMcfg( 0, CaCO3 , 1*U) .aspects(TC.TERRA, 1).qual(1, 2.5, 16, 1).setGenerifying(Stone).setSmelting(CaCO3, U2)
    public static final Material LIMESTONE = Material.alloy(
        MaterialId.gt6Modern("limestone"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(230, 200, 130, 255),
        Set.of(),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("calcium_carbonate"), 1)
        )
    );

    // MT.STONES.GraniteRed, legacy id 8507, MT.java L3829:
    // stoneelec ( 8507, "GraniteRed" , 160,  60,  70, 255) .setMcfg( 0, Biotite , 1*U, PotassiumFeldspar, 1*U, Flint , 1*U) .aspects(TC.TUTAMEN, 1).qual(1, 3.0, 64, 3).setGenerifying(Stone).heat(1500).setLocal("Red Granite")
    public static final Material GRANITE_RED = Material.alloy(
        MaterialId.gt6Modern("granite_red"),
        // heat(1500) -> boiling 3000.
        new ThermalProperties(1500, 3000),
        new RgbaColor(160, 60, 70, 255),
        Set.of(),
        graniteComposition()
    );

    // MT.STONES.GraniteBlack, legacy id 8508, MT.java L3830:
    // stoneelec ( 8508, "GraniteBlack" ,  20,  20,  20, 255) .setMcfg( 0, Biotite , 1*U, PotassiumFeldspar, 1*U, Flint , 1*U) .aspects(TC.TUTAMEN, 1).qual(1, 3.0, 64, 3).setGenerifying(Stone).heat(1500).setLocal("Black Granite")
    public static final Material GRANITE_BLACK = Material.alloy(
        MaterialId.gt6Modern("granite_black"),
        new ThermalProperties(1500, 3000),
        new RgbaColor(20, 20, 20, 255),
        Set.of(),
        graniteComposition()
    );

    // MT.STONES.Granite, legacy id 8518, MT.java L3831:
    // stoneelec ( 8518, "Granite" , 160, 120, 130, 255) .setMcfg( 0, Biotite , 1*U, PotassiumFeldspar, 1*U, Flint , 1*U) .aspects(TC.TERRA, 1).qual(1, 3.0, 64, 1).setGenerifying(Stone).heat(1500)
    public static final Material GRANITE = Material.alloy(
        MaterialId.gt6Modern("granite"),
        new ThermalProperties(1500, 3000),
        new RgbaColor(160, 120, 130, 255),
        Set.of(),
        graniteComposition()
    );

    // MT.STONES.Andesite, legacy id 9188, MT.java L3832:
    // stone ( 9188, "Andesite" , 191, 191, 191, 255) .aspects(TC.TERRA, 1).qual(1, 2.5, 16, 1).setGenerifying(Stone)
    public static final Material ANDESITE = Material.simple(
        MaterialId.gt6Modern("andesite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(191, 191, 191, 255),
        Set.of()
    );

    // MT.STONES.Diorite, legacy id 8511, MT.java L3833:
    // stone ( 8511, "Diorite" , 240, 240, 240, 255, UNBURNABLE) .aspects(TC.TERRA, 1).qual(1, 2.5, 16, 1).setGenerifying(Stone)
    public static final Material DIORITE = Material.simple(
        MaterialId.gt6Modern("diorite"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(240, 240, 240, 255),
        Set.of()
    );

    private static List<MaterialComponent> graniteComposition() {
        // The three granites share the identical legacy setMcfg triple
        // (MT.java L3829-L3831).
        return List.of(
            new MaterialComponent(MaterialId.gt6Modern("biotite"), 1),
            new MaterialComponent(MaterialId.gt6Modern("potassium_feldspar"), 1),
            new MaterialComponent(MaterialId.gt6Modern("flint"), 1)
        );
    }

    private StoneLayerMaterials() {
    }

    public static List<Material> values() {
        return List.of(
            BASALT, MARBLE, LIMESTONE, GRANITE_RED, GRANITE_BLACK, GRANITE, ANDESITE, DIORITE
        );
    }
}
