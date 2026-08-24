// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * T127G-W-I2 (D100): the five still-missing pure-Nether bedrock-ore
 * primaries (Loader_Worldgen.java L758-L763; Efrine is already registered by
 * W-I1 in {@link SmallOreMaterials}).
 *
 * <p>Entries are locked to the T120 material catalog
 * ({@code migration/generated/material-catalog.json} by {@code legacySymbol});
 * colors are the legacy RGBA factory arguments and thermal points follow the
 * legacy {@code heat()} calls verbatim. {@link MaterialTags#ORE_FORMS} is
 * required because the Nether bedrock deposits place the primary as
 * netherrack-hosted ore blocks; {@link MaterialTags#DUST_FORMS} covers the
 * legacy mortar/glowstone-family grind capability. ORE_PROCESSING stays with
 * the reviewed ore-processing batches (D081/D087/D089 precedent), and
 * composition components reference not-yet-registered materials
 * (phosphorite, helium) following the D081 unregistered-component
 * precedent.</p>
 */
public final class NetherBedrockOreMaterials {

    // MT.VoidQuartz, legacy id 8457, MT.java L1555:
    // quartz ( 8457, "Void Quartz", 183, 120, 212, 255, CRYSTALLISABLE)
    //   .uumMcfg( 0, SiO2, 1*U).qual(1, 2.5, 48, 3).setGenerifying(NetherQuartz)
    public static final Material VOID_QUARTZ = Material.alloy(
        MaterialId.gt6Modern("void_quartz"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults (OreDictMaterial.java L248)
        new RgbaColor(183, 120, 212, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)
        )
    );

    // MT.Glowstone, legacy id 8341, MT.java L1544:
    // glowstone ( 8341, "Glowstone", SET_REDSTONE, 255, 255, 0, 255)
    //   .uumMcfg( 0, Phosphorite, 5*U, Au, 3*U, SiO2, 1*U, He, 1*U).heat(500, 600)
    public static final Material GLOWSTONE = Material.alloy(
        MaterialId.gt6Modern("glowstone"),
        new ThermalProperties(500, 600),
        new RgbaColor(255, 255, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("phosphorite"), 5),
            new MaterialComponent(MaterialId.gt6Modern("gold"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1),
            new MaterialComponent(MaterialId.gt6Modern("helium"), 1)
        )
    );

    // MT.Gloomstone, legacy id 8456, MT.java L1550:
    // glowstone ( 8456, "Gloomstone", SET_REDSTONE, 19, 250, 255, 255)
    //   .uumMcfg( 0, Phosphorite, 5*U, Au, 3*U, SiO2, 1*U, He, 1*U)
    //   .heat(500, 600).setGenerifying(Glowstone)
    public static final Material GLOOMSTONE = Material.alloy(
        MaterialId.gt6Modern("gloomstone"),
        new ThermalProperties(500, 600),
        new RgbaColor(19, 250, 255, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("phosphorite"), 5),
            new MaterialComponent(MaterialId.gt6Modern("gold"), 3),
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1),
            new MaterialComponent(MaterialId.gt6Modern("helium"), 1)
        )
    );

    // MT.NetherQuartz, legacy id 8346, MT.java L1554:
    // quartz ( 8346, "Nether Quartz", 230, 210, 210, 255, CRYSTALLISABLE)
    //   .uumMcfg( 0, SiO2, 1*U).qual(1, 2.5, 32, 3).setGenerifying(MilkyQuartz)
    public static final Material NETHER_QUARTZ = Material.alloy(
        MaterialId.gt6Modern("nether_quartz"),
        new ThermalProperties(1000, 3000), // no heat() -> legacy defaults
        new RgbaColor(230, 210, 210, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS),
        List.of(
            new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 1)
        )
    );

    // MT.Firestone, legacy id 8342, MT.java L1537:
    // create ( 8342, "Firestone", SET_QUARTZ, 200, 20, 0, 255, G_QUARTZ_ORES,
    //   CRYSTAL, BRITTLE, CRYSTALLISABLE, MAGICAL, QUARTZ, UNBURNABLE, BURNING)
    //   .qual(3, 6.0, 1280, 3).heat(3000, 3700)
    public static final Material FIRESTONE = Material.simple(
        MaterialId.gt6Modern("firestone"),
        new ThermalProperties(3000, 3700),
        new RgbaColor(200, 20, 0, 255),
        Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS)
    );

    private NetherBedrockOreMaterials() {
    }

    public static List<Material> values() {
        return List.of(VOID_QUARTZ, GLOWSTONE, GLOOMSTONE, NETHER_QUARTZ, FIRESTONE);
    }
}
