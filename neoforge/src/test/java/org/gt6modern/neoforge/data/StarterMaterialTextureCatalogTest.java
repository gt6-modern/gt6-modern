// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.AmazoniteOpalMaterials;
import org.gt6modern.core.material.AventurineAMaterials;
import org.gt6modern.core.material.CoalFamilyMaterials;
import org.gt6modern.core.material.AventurineBMaterials;
import org.gt6modern.core.material.ElementStats;
import org.gt6modern.core.material.JasperColorMaterials;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.PotassiumNitrateMaterial;
import org.gt6modern.core.material.OnyxJadeMaterials;
import org.gt6modern.core.material.RgbaColor;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.material.SpinelBalasMaterials;
import org.gt6modern.core.material.StoneLayerOreMaterials;
import org.gt6modern.core.material.WarmJasperMaterials;
import org.gt6modern.core.material.ThermalProperties;
import org.gt6modern.core.material.TigerEyeAMaterials;
import org.gt6modern.core.material.TigerEyeBMaterials;
import org.junit.jupiter.api.Test;

class StarterMaterialTextureCatalogTest {
    @Test
    void starterMaterialsUseReviewedLegacyTextureFamiliesAndCoreColors() {
        assertProfile(StarterMaterials.IRON, StaticMaterialTextureSet.METALLIC, "FFC8C8C8");
        assertProfile(StarterMaterials.COPPER, StaticMaterialTextureSet.COPPER, "FFFF825A");
        assertProfile(StarterMaterials.GOLD, StaticMaterialTextureSet.SHINY, "FFFFE650");
        assertProfile(StarterMaterials.TIN, StaticMaterialTextureSet.COPPER, "FFDCDCDC");
        assertProfile(StarterMaterials.BRONZE, StaticMaterialTextureSet.COPPER, "FFD2823C");
        // T127G coal-family extension (D087): METALLIC placeholder shape family
        // (SET_LIGNITE/SET_STONE/SET_ROUGH are not ported yet).
        assertProfile(CoalFamilyMaterials.COAL, StaticMaterialTextureSet.METALLIC, "FF464646");
        assertProfile(CoalFamilyMaterials.OIL_SHALE, StaticMaterialTextureSet.METALLIC, "FF32323C");
        assertProfile(CoalFamilyMaterials.ASPHALT, StaticMaterialTextureSet.METALLIC, "FF585863");
        // The source SET_DULL/SET_EMERALD/SET_FLINT/SET_DIAMOND/SET_OPAL
        // shapes remain normalized to the reviewed METALLIC template until
        // those legacy shape families receive their own asset batch.
        assertProfile(StoneLayerOreMaterials.BROMARGYRITE, StaticMaterialTextureSet.METALLIC, "FF5A2D0A");
        assertProfile(StoneLayerOreMaterials.DIOPTASE, StaticMaterialTextureSet.METALLIC, "7F00B4B4");
        assertProfile(StoneLayerOreMaterials.DOLOMITE, StaticMaterialTextureSet.METALLIC, "FFE1CDCD");
        assertProfile(StoneLayerOreMaterials.PHOSPHORITE, StaticMaterialTextureSet.METALLIC, "FF323241");
        assertProfile(StoneLayerOreMaterials.RED_PHOSPHORUS, StaticMaterialTextureSet.METALLIC, "FF77040E");
        assertProfile(StoneLayerOreMaterials.ALEXANDRITE, StaticMaterialTextureSet.METALLIC, "7FC8FFAA");
        // Tiger-eye batch B: legacy SET_GLASS placeholder family.
        assertProfile(
            TigerEyeBMaterials.HAWKS_EYE,
            StaticMaterialTextureSet.METALLIC,
            "C84C5E6D"
        );
        assertProfile(
            TigerEyeBMaterials.BLACK_EYE,
            StaticMaterialTextureSet.METALLIC,
            "C8424442"
        );
        assertProfile(
            TigerEyeBMaterials.TIGER_IRON,
            StaticMaterialTextureSet.METALLIC,
            "C86A5642"
        );
        assertProfile(OnyxJadeMaterials.JADE, StaticMaterialTextureSet.METALLIC, "FF64FF7D");
        assertProfile(OnyxJadeMaterials.ONYX_RED, StaticMaterialTextureSet.METALLIC, "FFFF584D");
        assertProfile(OnyxJadeMaterials.ONYX_BLACK, StaticMaterialTextureSet.METALLIC, "FF323232");
        assertProfile(JasperColorMaterials.BLUE_JASPER, StaticMaterialTextureSet.METALLIC, "963C7C97");
        assertProfile(JasperColorMaterials.GREEN_JASPER, StaticMaterialTextureSet.METALLIC, "965B836C");
        assertProfile(JasperColorMaterials.YELLOW_JASPER, StaticMaterialTextureSet.METALLIC, "969C8027");
        // D099 adds Efrine; D100 adds five Nether bedrock primaries.
        // T127G-W-END (D122; renumbers the void predeclared D103): +4 End materials.
        // P12-F02 adds five special ore-washing reagents.
        // P12-F03 adds ten salt-family materials (METALLIC placeholder).
        // P12-F03 adds three calcium/silica prerequisites (METALLIC placeholder).
        assertEquals(211 + 44 + 3, StarterMaterialTextureCatalog.profiles().size());
        assertProfile(AmazoniteOpalMaterials.OPAL, StaticMaterialTextureSet.METALLIC, "7F0000FF");
        assertProfile(AmazoniteOpalMaterials.AMAZONITE, StaticMaterialTextureSet.METALLIC, "FF47F1AA");
        assertProfile(TigerEyeAMaterials.TIGER_EYE, StaticMaterialTextureSet.METALLIC, "C88E743D");
        assertProfile(TigerEyeAMaterials.CAT_S_EYE, StaticMaterialTextureSet.METALLIC, "C84D7451");
        assertProfile(TigerEyeAMaterials.DRAGON_EYE, StaticMaterialTextureSet.METALLIC, "C8A45F53");
        assertProfile(AventurineBMaterials.BLACK, StaticMaterialTextureSet.METALLIC, "C8323232");
        assertProfile(AventurineBMaterials.BLUE, StaticMaterialTextureSet.METALLIC, "C843678A");
        assertProfile(AventurineBMaterials.RED, StaticMaterialTextureSet.METALLIC, "C8742E21");
        assertProfile(SpinelBalasMaterials.BALAS_RUBY, StaticMaterialTextureSet.METALLIC, "7FFF6464");
        assertProfile(SpinelBalasMaterials.SPINEL, StaticMaterialTextureSet.METALLIC, "7F006400");
        assertProfile(
            PotassiumNitrateMaterial.POTASSIUM_NITRATE,
            StaticMaterialTextureSet.METALLIC,
            "FFE6E6E6"
        );
        assertProfile(
            org.gt6modern.core.material.FluoriteMaterials.WHITE,
            StaticMaterialTextureSet.METALLIC,
            "FFB4B4B4"
        );
        assertProfile(AventurineAMaterials.BROWN, StaticMaterialTextureSet.METALLIC, "C8B96E23");
        assertProfile(AventurineAMaterials.GREEN, StaticMaterialTextureSet.METALLIC, "C842BD85");
        assertProfile(WarmJasperMaterials.RED, StaticMaterialTextureSet.METALLIC, "96C85050");
        assertProfile(WarmJasperMaterials.OCEAN, StaticMaterialTextureSet.METALLIC, "968B7356");
        assertProfile(WarmJasperMaterials.RAINFOREST, StaticMaterialTextureSet.METALLIC, "96817B37");
        // D099 adds Efrine; D100 adds five Nether bedrock primaries.
        // T127G-W-END (D122; renumbers the void predeclared D103): +4 End materials.
    }

    @Test
    void itemAndOrePathsAreStableLowercaseResourceLocations() {
        assertEquals(
            "gt6modern:item/material/shiny/small_dust",
            StarterMaterialTextureCatalog.itemTexture(
                StarterMaterials.GOLD,
                StarterMaterialForms.SMALL_DUST
            ).toString()
        );
        assertEquals(
            "gt6modern:item/material/metallic/ingot_overlay",
            StarterMaterialTextureCatalog.itemOverlayTexture(
                StarterMaterials.IRON,
                StarterMaterialForms.INGOT
            ).toString()
        );
        assertEquals(
            "gt6modern:item/material/shiny/tiny_dust",
            StarterMaterialTextureCatalog.itemTexture(
                StarterMaterials.GOLD,
                StarterMaterialForms.DUST_DIV72
            ).toString()
        );
        assertEquals(
            "gt6modern:item/material/metallic/gem",
            StarterMaterialTextureCatalog.itemTexture(
                org.gt6modern.core.material.LargeVeinMaterials.CINNABAR,
                StarterMaterialForms.GEM
            ).toString()
        );
        assertEquals(
            "gt6modern:block/material/copper/ore",
            StarterMaterialTextureCatalog.oreTexture(StarterMaterials.TIN).toString()
        );
    }

    @Test
    void unsupportedMaterialAndOreItemFormFailClosed() {
        Material unsupported = Material.element(
            MaterialId.gt6Modern("unsupported"),
            new ElementStats("X", 1, 1),
            new ThermalProperties(100, 200),
            new RgbaColor(1, 2, 3, 255),
            Set.of()
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> StarterMaterialTextureCatalog.profile(unsupported)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> StarterMaterialTextureCatalog.formTextureName(StarterMaterialForms.ORE)
        );
    }

    private static void assertProfile(
        Material material,
        StaticMaterialTextureSet textureSet,
        String color
    ) {
        var profile = StarterMaterialTextureCatalog.profile(material);
        assertEquals(material.id(), profile.materialId());
        assertEquals(textureSet, profile.textureSet());
        assertEquals(color, profile.colorHex());
    }
}
