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
        // P12-H02 retains each source material's reviewed texture family.
        assertProfile(CoalFamilyMaterials.COAL, StaticMaterialTextureSet.LIGNITE, "FF464646");
        assertProfile(CoalFamilyMaterials.OIL_SHALE, StaticMaterialTextureSet.STONE, "FF32323C");
        assertProfile(CoalFamilyMaterials.ASPHALT, StaticMaterialTextureSet.ROUGH, "FF585863");
        assertProfile(StoneLayerOreMaterials.BROMARGYRITE, StaticMaterialTextureSet.DULL, "FF5A2D0A");
        assertProfile(StoneLayerOreMaterials.DIOPTASE, StaticMaterialTextureSet.EMERALD, "7F00B4B4");
        assertProfile(StoneLayerOreMaterials.DOLOMITE, StaticMaterialTextureSet.FLINT, "FFE1CDCD");
        assertProfile(StoneLayerOreMaterials.PHOSPHORITE, StaticMaterialTextureSet.DIAMOND, "FF323241");
        assertProfile(StoneLayerOreMaterials.RED_PHOSPHORUS, StaticMaterialTextureSet.FLINT, "FF77040E");
        assertProfile(StoneLayerOreMaterials.ALEXANDRITE, StaticMaterialTextureSet.OPAL, "7FC8FFAA");
        // Shared source factories retain SET_GLASS for tiger-eye, jasper and aventurine.
        assertProfile(
            TigerEyeBMaterials.HAWKS_EYE,
            StaticMaterialTextureSet.GLASS,
            "C84C5E6D"
        );
        assertProfile(
            TigerEyeBMaterials.BLACK_EYE,
            StaticMaterialTextureSet.GLASS,
            "C8424442"
        );
        assertProfile(
            TigerEyeBMaterials.TIGER_IRON,
            StaticMaterialTextureSet.GLASS,
            "C86A5642"
        );
        assertProfile(OnyxJadeMaterials.JADE, StaticMaterialTextureSet.LAPIS, "FF64FF7D");
        assertProfile(OnyxJadeMaterials.ONYX_RED, StaticMaterialTextureSet.LAPIS, "FFFF584D");
        assertProfile(OnyxJadeMaterials.ONYX_BLACK, StaticMaterialTextureSet.LAPIS, "FF323232");
        assertProfile(JasperColorMaterials.BLUE_JASPER, StaticMaterialTextureSet.GLASS, "963C7C97");
        assertProfile(JasperColorMaterials.GREEN_JASPER, StaticMaterialTextureSet.GLASS, "965B836C");
        assertProfile(JasperColorMaterials.YELLOW_JASPER, StaticMaterialTextureSet.GLASS, "969C8027");
        // D099 adds Efrine; D100 adds five Nether bedrock primaries.
        // T127G-W-END (D122; renumbers the void predeclared D103): +4 End materials.
        // P12-F02 adds five special ore-washing reagents.
        assertEquals(211, StarterMaterialTextureCatalog.profiles().size());
        assertProfile(AmazoniteOpalMaterials.OPAL, StaticMaterialTextureSet.OPAL, "7F0000FF");
        assertProfile(AmazoniteOpalMaterials.AMAZONITE, StaticMaterialTextureSet.LAPIS, "FF47F1AA");
        assertProfile(TigerEyeAMaterials.TIGER_EYE, StaticMaterialTextureSet.GLASS, "C88E743D");
        assertProfile(TigerEyeAMaterials.CAT_S_EYE, StaticMaterialTextureSet.GLASS, "C84D7451");
        assertProfile(TigerEyeAMaterials.DRAGON_EYE, StaticMaterialTextureSet.GLASS, "C8A45F53");
        assertProfile(AventurineBMaterials.BLACK, StaticMaterialTextureSet.GLASS, "C8323232");
        assertProfile(AventurineBMaterials.BLUE, StaticMaterialTextureSet.GLASS, "C843678A");
        assertProfile(AventurineBMaterials.RED, StaticMaterialTextureSet.GLASS, "C8742E21");
        assertProfile(SpinelBalasMaterials.BALAS_RUBY, StaticMaterialTextureSet.GEM_VERTICAL, "7FFF6464");
        assertProfile(SpinelBalasMaterials.SPINEL, StaticMaterialTextureSet.GEM_VERTICAL, "7F006400");
        assertProfile(
            PotassiumNitrateMaterial.POTASSIUM_NITRATE,
            StaticMaterialTextureSet.FINE,
            "FFE6E6E6"
        );
        assertProfile(
            org.gt6modern.core.material.FluoriteMaterials.WHITE,
            StaticMaterialTextureSet.RUBY,
            "FFB4B4B4"
        );
        assertProfile(AventurineAMaterials.BROWN, StaticMaterialTextureSet.GLASS, "C8B96E23");
        assertProfile(AventurineAMaterials.GREEN, StaticMaterialTextureSet.GLASS, "C842BD85");
        assertProfile(WarmJasperMaterials.RED, StaticMaterialTextureSet.GLASS, "96C85050");
        assertProfile(WarmJasperMaterials.OCEAN, StaticMaterialTextureSet.GLASS, "968B7356");
        assertProfile(WarmJasperMaterials.RAINFOREST, StaticMaterialTextureSet.GLASS, "96817B37");
        // D099 adds Efrine; D100 adds five Nether bedrock primaries.
        // T127G-W-END (D122; renumbers the void predeclared D103): +4 End materials.
    }

    @Test
    void itemAndOrePathsAreStableLowercaseResourceLocations() {
        assertEquals(
            "gt6modern:item/material_family/shiny/dustsmall",
            StarterMaterialTextureCatalog.itemTexture(
                StarterMaterials.GOLD,
                StarterMaterialForms.SMALL_DUST
            ).toString()
        );
        assertEquals(
            "gt6modern:item/material_family/metallic/ingot_overlay",
            StarterMaterialTextureCatalog.itemOverlayTexture(
                StarterMaterials.IRON,
                StarterMaterialForms.INGOT
            ).toString()
        );
        assertEquals(
            "gt6modern:item/material_family/shiny/dusttiny",
            StarterMaterialTextureCatalog.itemTexture(
                StarterMaterials.GOLD,
                StarterMaterialForms.DUST_DIV72
            ).toString()
        );
        assertEquals(
            "gt6modern:item/material_family/redstone/gem",
            StarterMaterialTextureCatalog.itemTexture(
                org.gt6modern.core.material.LargeVeinMaterials.CINNABAR,
                StarterMaterialForms.GEM
            ).toString()
        );
        assertEquals(
            "gt6modern:block/material_family/copper/ore",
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
