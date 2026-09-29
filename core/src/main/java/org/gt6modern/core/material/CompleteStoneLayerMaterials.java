// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.List;
import java.util.Set;

/**
 * Required clean-install layer/ore identities from pinned MT.java (3703e403).
 * Existing identities stay in their original catalogs. Rock-only entries keep
 * the established StoneLayerMaterials no-form policy; site primaries expose
 * the same ore/dust capabilities as the existing worldgen catalogs.
 */
public final class CompleteStoneLayerMaterials {
    private CompleteStoneLayerMaterials() {}

    private static final List<Material> VALUES = List.of(
        // MT.Stone, MT.java L1631, legacy id 8500. P12-F03: DUST_FORMS is the
        // legacy stone-dust capability (dustTiny.mat(MT.Stone, ...)) that the
        // Crusher/Drying/Centrifuge byproducts resolve against.
        Material.simple(MaterialId.gt6Modern("stone"),
            new ThermalProperties(1100, 2200), new RgbaColor(205, 205, 205, 255),
            Set.of(MaterialTags.DUST_FORMS)),
        // MT.STONES.Chert, MT.java L3839, legacy id 9186
        Material.simple(MaterialId.gt6Modern("chert"),
            new ThermalProperties(1000, 3000), new RgbaColor(105, 10, 10, 255),
            Set.of()),
        // MT.STONES.Pumice, MT.java L3817, legacy id 9000
        Material.alloy(MaterialId.gt6Modern("pumice"),
            new ThermalProperties(1673, 3346), new RgbaColor(220, 216, 127, 255),
            Set.of(),
            List.of(new MaterialComponent(MaterialId.gt6Modern("peridot"), 3),
                new MaterialComponent(MaterialId.gt6Modern("magnesium_carbonate"), 2),
                new MaterialComponent(MaterialId.gt6Modern("flint"), 4),
                new MaterialComponent(MaterialId.gt6Modern("dark_ashes"), 2))),
        // MT.STONES.Eclogite, MT.java L3843, legacy id 9191
        Material.simple(MaterialId.gt6Modern("eclogite"),
            new ThermalProperties(1000, 3000), new RgbaColor(90, 40, 40, 255),
            Set.of()),
        // MT.STONES.Greywacke, MT.java L3835, legacy id 9173
        Material.simple(MaterialId.gt6Modern("greywacke"),
            new ThermalProperties(1000, 3000), new RgbaColor(176, 176, 176, 255),
            Set.of()),
        // MT.STONES.Migmatite, MT.java L3838, legacy id 9181
        Material.simple(MaterialId.gt6Modern("migmatite"),
            new ThermalProperties(1000, 3000), new RgbaColor(70, 40, 40, 255),
            Set.of()),
        // MT.STONES.Dacite, MT.java L3840, legacy id 9187
        Material.simple(MaterialId.gt6Modern("dacite"),
            new ThermalProperties(1000, 3000), new RgbaColor(131, 131, 131, 255),
            Set.of()),
        // MT.STONES.Gabbro, MT.java L3818, legacy id 9176
        Material.alloy(MaterialId.gt6Modern("gabbro"),
            new ThermalProperties(1673, 3346), new RgbaColor(65, 60, 60, 255),
            Set.of(),
            List.of(new MaterialComponent(MaterialId.gt6Modern("peridot"), 1),
                new MaterialComponent(MaterialId.gt6Modern("calcite"), 3),
                new MaterialComponent(MaterialId.gt6Modern("flint"), 8),
                new MaterialComponent(MaterialId.gt6Modern("dark_ashes"), 4))),
        // MT.STONES.Komatiite, MT.java L3816, legacy id 9177
        Material.alloy(MaterialId.gt6Modern("komatiite"),
            new ThermalProperties(1673, 3346), new RgbaColor(190, 190, 105, 255),
            Set.of(),
            List.of(new MaterialComponent(MaterialId.gt6Modern("peridot"), 1),
                new MaterialComponent(MaterialId.gt6Modern("magnesium_carbonate"), 2),
                new MaterialComponent(MaterialId.gt6Modern("flint"), 6),
                new MaterialComponent(MaterialId.gt6Modern("dark_ashes"), 3))),
        // MT.STONES.Kimberlite, MT.java L3827, legacy id 9218
        Material.simple(MaterialId.gt6Modern("kimberlite"),
            new ThermalProperties(1000, 3000), new RgbaColor(100, 70, 10, 255),
            Set.of()),
        // MT.STONES.Rhyolite, MT.java L3837, legacy id 9179
        Material.simple(MaterialId.gt6Modern("rhyolite"),
            new ThermalProperties(1000, 3000), new RgbaColor(121, 121, 121, 255),
            Set.of()),
        // MT.Chalk, MT.java L1233, legacy id 9112
        Material.alloy(MaterialId.gt6Modern("chalk"),
            new ThermalProperties(1000, 3000), new RgbaColor(250, 250, 250, 255),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE, MaterialTags.FURNACE_SMELTABLE),
            List.of(new MaterialComponent(MaterialId.gt6Modern("calcite"), 1))),
        // MT.Bone, MT.java L1307, legacy id 8219
        Material.alloy(MaterialId.gt6Modern("bone"),
            new ThermalProperties(1000, 3000), new RgbaColor(250, 250, 250, 255),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
            List.of(new MaterialComponent(MaterialId.gt6Modern("calcium"), 1))),
        // MT.STONES.Gneiss, MT.java L3826, legacy id 9170
        Material.simple(MaterialId.gt6Modern("gneiss"),
            new ThermalProperties(1000, 3000), new RgbaColor(255, 201, 134, 255),
            Set.of()),
        // MT.STONES.Pinkschist, MT.java L3825, legacy id 9245
        Material.simple(MaterialId.gt6Modern("pinkschist"),
            new ThermalProperties(1000, 3000), new RgbaColor(220, 195, 195, 255),
            Set.of()),
        // MT.STONES.Grayschist, MT.java L3824, legacy id 9244
        Material.simple(MaterialId.gt6Modern("grayschist"),
            new ThermalProperties(1000, 3000), new RgbaColor(145, 140, 145, 255),
            Set.of()),
        // MT.STONES.Greenschist, MT.java L3822, legacy id 9171
        Material.simple(MaterialId.gt6Modern("greenschist"),
            new ThermalProperties(1000, 3000), new RgbaColor(105, 190, 105, 255),
            Set.of()),
        // MT.STONES.Blueschist, MT.java L3823, legacy id 9184
        Material.simple(MaterialId.gt6Modern("blueschist"),
            new ThermalProperties(1000, 3000), new RgbaColor(105, 105, 190, 255),
            Set.of()),
        // MT.STONES.Shale, MT.java L3814, legacy id 9190
        Material.alloy(MaterialId.gt6Modern("shale"),
            new ThermalProperties(1000, 3000), new RgbaColor(142, 142, 168, 255),
            Set.of(),
            List.of(new MaterialComponent(MaterialId.gt6Modern("calcite"), 2),
                new MaterialComponent(MaterialId.gt6Modern("milky_quartz"), 1),
                new MaterialComponent(MaterialId.gt6Modern("clay"), 1))),
        // MT.STONES.Slate, MT.java L3841, legacy id 9222
        Material.simple(MaterialId.gt6Modern("slate"),
            new ThermalProperties(1000, 3000), new RgbaColor(148, 151, 156, 255),
            Set.of()),
        // MT.RedSand, MT.java L1619, legacy id 8104
        Material.simple(MaterialId.gt6Modern("red_sand"),
            new ThermalProperties(1000, 3000), new RgbaColor(170, 86, 35, 255),
            Set.of()),
        // MT.Sand, MT.java L1618, legacy id 8100
        Material.simple(MaterialId.gt6Modern("sand"),
            new ThermalProperties(1000, 3000), new RgbaColor(250, 250, 200, 255),
            Set.of()),
        // MT.STONES.Siltstone, MT.java L3836, legacy id 9178
        Material.simple(MaterialId.gt6Modern("siltstone"),
            new ThermalProperties(1000, 3000), new RgbaColor(250, 205, 205, 255),
            Set.of()),
        // MT.STONES.Quartzite, MT.java L3828, legacy id 9180
        Material.simple(MaterialId.gt6Modern("quartzite"),
            new ThermalProperties(1000, 3000), new RgbaColor(230, 205, 205, 255),
            Set.of()),
        // MT.AmberDominican, MT.java L1441, legacy id 8422
        Material.simple(MaterialId.gt6Modern("dominican_amber"),
            new ThermalProperties(473, 946), new RgbaColor(80, 80, 240, 127),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE)),
        // MT.OREMATS.Perlite, MT.java L3760, legacy id 9138
        Material.alloy(MaterialId.gt6Modern("perlite"),
            new ThermalProperties(1000, 3000), new RgbaColor(30, 20, 30, 255),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
            List.of(new MaterialComponent(MaterialId.gt6Modern("obsidian"), 1),
                new MaterialComponent(MaterialId.gt6Modern("water"), 1))),
        // MT.OREMATS.Diatomite, MT.java L3766, legacy id 9001
        Material.alloy(MaterialId.gt6Modern("diatomite"),
            new ThermalProperties(1000, 3000), new RgbaColor(225, 225, 225, 255),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
            List.of(new MaterialComponent(MaterialId.gt6Modern("flint"), 8),
                new MaterialComponent(MaterialId.gt6Modern("hematite"), 1),
                new MaterialComponent(MaterialId.gt6Modern("sapphire"), 1))),
        // MT.OREMATS.Alunite, MT.java L3775, legacy id 9162
        Material.alloy(MaterialId.gt6Modern("alunite"),
            new ThermalProperties(1000, 3000), new RgbaColor(225, 180, 65, 255),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
            List.of(new MaterialComponent(MaterialId.gt6Modern("alumina"), 15),
                new MaterialComponent(MaterialId.gt6Modern("potassium_hydroxide"), 6),
                new MaterialComponent(MaterialId.gt6Modern("sulfur_trioxide"), 16),
                new MaterialComponent(MaterialId.gt6Modern("water"), 15),
                new MaterialComponent(MaterialId.gt6Modern("oxygen"), 9))),
        // MT.OREMATS.Mirabilite, MT.java L3762, legacy id 9157
        Material.alloy(MaterialId.gt6Modern("mirabilite"),
            new ThermalProperties(1000, 3000), new RgbaColor(240, 250, 210, 255),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
            List.of(new MaterialComponent(MaterialId.gt6Modern("sodium_sulfate"), 7),
                new MaterialComponent(MaterialId.gt6Modern("water"), 30))),
        // MT.OREMATS.Trona, MT.java L3761, legacy id 9159
        Material.alloy(MaterialId.gt6Modern("trona"),
            new ThermalProperties(1000, 3000), new RgbaColor(135, 135, 95, 255),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
            List.of(new MaterialComponent(MaterialId.gt6Modern("sodium_carbonate"), 6),
                new MaterialComponent(MaterialId.gt6Modern("water"), 6))),
        // MT.OREMATS.Vermiculite, MT.java L3772, legacy id 9152
        Material.alloy(MaterialId.gt6Modern("vermiculite"),
            new ThermalProperties(1000, 3000), new RgbaColor(200, 180, 15, 255),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
            List.of(new MaterialComponent(MaterialId.gt6Modern("alumina"), 10),
                new MaterialComponent(MaterialId.gt6Modern("iron"), 3),
                new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 12),
                new MaterialComponent(MaterialId.gt6Modern("water"), 12),
                new MaterialComponent(MaterialId.gt6Modern("hydrogen"), 2))),
        // MT.OREMATS.Mica, MT.java L3773, legacy id 9158
        Material.alloy(MaterialId.gt6Modern("mica"),
            new ThermalProperties(1000, 3000), new RgbaColor(195, 195, 205, 255),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.MORTAR_GRINDABLE, MaterialTags.DECOMPOSABLE),
            List.of(new MaterialComponent(MaterialId.gt6Modern("alumina"), 15),
                new MaterialComponent(MaterialId.gt6Modern("potassium"), 2),
                new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 18),
                new MaterialComponent(MaterialId.gt6Modern("fluorine"), 4))),
        // MT.Biotite, MT.java L1239, legacy id 9141
        Material.alloy(MaterialId.gt6Modern("biotite"),
            new ThermalProperties(1000, 3000), new RgbaColor(20, 30, 20, 255),
            Set.of(MaterialTags.ORE_FORMS, MaterialTags.DUST_FORMS, MaterialTags.DECOMPOSABLE),
            List.of(new MaterialComponent(MaterialId.gt6Modern("potassium"), 2),
                new MaterialComponent(MaterialId.gt6Modern("magnesium"), 6),
                new MaterialComponent(MaterialId.gt6Modern("alumina"), 15),
                new MaterialComponent(MaterialId.gt6Modern("fluorine"), 4),
                new MaterialComponent(MaterialId.gt6Modern("silicon_dioxide"), 18)))
    );

    public static List<Material> values() {
        return VALUES;
    }
}
