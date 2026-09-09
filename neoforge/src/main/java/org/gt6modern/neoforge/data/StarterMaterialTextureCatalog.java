// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.RgbaColor;
import org.gt6modern.core.material.StarterMaterials;

/**
 * Presentation-only mapping from stable material identities to legacy shape
 * families. Material color remains owned by the pure core catalog.
 */
public final class StarterMaterialTextureCatalog {
    public record Profile(
        MaterialId materialId,
        StaticMaterialTextureSet textureSet,
        int argb
    ) {
        public Profile {
            Objects.requireNonNull(materialId, "materialId");
            Objects.requireNonNull(textureSet, "textureSet");
        }

        public String colorHex() {
            // NeoForge 21.1.230 parses this field with radix 16 and does not
            // strip the newer documentation's optional 0x prefix.
            return String.format(Locale.ROOT, "%08X", argb);
        }
    }

    private static final Map<MaterialId, StaticMaterialTextureSet> TEXTURE_SETS =
        buildTextureSets();
    private static final Map<MaterialId, Profile> PROFILES = buildProfiles();

    private StarterMaterialTextureCatalog() {
    }

    public static Map<MaterialId, Profile> profiles() {
        return PROFILES;
    }

    public static Profile profile(Material material) {
        Objects.requireNonNull(material, "material");
        Profile profile = PROFILES.get(material.id());
        if (profile == null) {
            throw new IllegalArgumentException(
                "Missing static material texture profile: " + material.id()
            );
        }
        return profile;
    }

    public static ResourceLocation itemTexture(Material material, MaterialForm form) {
        return texture(
            "item/material_family/" + profile(material).textureSet().path() + "/"
                + legacyTextureName(form)
        );
    }

    public static ResourceLocation itemOverlayTexture(Material material, MaterialForm form) {
        ResourceLocation base = itemTexture(material, form);
        return ResourceLocation.fromNamespaceAndPath(
            base.getNamespace(),
            base.getPath() + "_overlay"
        );
    }

    public static ResourceLocation oreTexture(Material material) {
        return texture(
            "block/material_family/" + profile(material).textureSet().path() + "/ore"
        );
    }

    public static String formTextureName(MaterialForm form) {
        Objects.requireNonNull(form, "form");
        return switch (form.id().value().path()) {
            case "crushed" -> "crushed";
            case "crushed_tiny" -> "crushed_tiny";
            case "crushed_purified" -> "crushed_purified";
            case "crushed_purified_tiny" -> "crushed_purified_tiny";
            case "crushed_centrifuged" -> "crushed_centrifuged";
            case "crushed_centrifuged_tiny" -> "crushed_centrifuged_tiny";
            case "dust" -> "dust";
            case "dust_div72" -> "tiny_dust";
            case "small_dust" -> "small_dust";
            case "tiny_dust" -> "tiny_dust";
            case "gem" -> "gem";
            case "ingot" -> "ingot";
            case "nugget" -> "nugget";
            default -> throw new IllegalArgumentException(
                "Static item texture is not defined for form: " + form.id()
            );
        };
    }

    private static String legacyTextureName(MaterialForm form) {
        return switch (formTextureName(form)) {
            case "tiny_dust" -> "dusttiny";
            case "small_dust" -> "dustsmall";
            default -> formTextureName(form).replace("_", "");
        };
    }

    private static Map<MaterialId, Profile> buildProfiles() {
        Map<MaterialId, Profile> profiles = new LinkedHashMap<>();
        for (Material material : StarterMaterials.createRegistry().values()) {
            StaticMaterialTextureSet textureSet = TEXTURE_SETS.get(material.id());
            if (textureSet == null) {
                throw new IllegalStateException(
                    "Starter material has no static texture set: " + material.id()
                );
            }
            Profile profile = new Profile(
                material.id(),
                textureSet,
                argb(material.solidColor())
            );
            if (profiles.putIfAbsent(material.id(), profile) != null) {
                throw new IllegalStateException(
                    "Duplicate material texture profile: " + material.id()
                );
            }
        }
        if (!profiles.keySet().equals(TEXTURE_SETS.keySet())) {
            throw new IllegalStateException(
                "Static texture set map does not match the starter material catalog"
            );
        }
        return java.util.Collections.unmodifiableMap(profiles);
    }

    private static Map<MaterialId, StaticMaterialTextureSet> buildTextureSets() {
        Map<MaterialId, StaticMaterialTextureSet> textureSets = new LinkedHashMap<>();
        for (Material material : StarterMaterials.createRegistry().values()) {
            // The earlier static registration retained "osmium". The complete
            // catalog disambiguates the same MT.Os source as osmium_elemental.
            MaterialId sourceId = material.id().equals(MaterialId.gt6Modern("osmium"))
                ? MaterialId.gt6Modern("osmium_elemental") : material.id();
            textureSets.put(material.id(), StaticMaterialTextureSet.valueOf(
                CompleteMaterialAppearance.require(sourceId).textureSet()
            ));
        }
        return java.util.Collections.unmodifiableMap(textureSets);
    }

    private static int argb(RgbaColor color) {
        return color.alpha() << 24
            | color.red() << 16
            | color.green() << 8
            | color.blue();
    }

    private static ResourceLocation texture(String path) {
        return ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, path);
    }
}
