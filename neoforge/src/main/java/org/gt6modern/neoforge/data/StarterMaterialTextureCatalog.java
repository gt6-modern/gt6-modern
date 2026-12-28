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
import org.gt6modern.neoforge.data.generated.GeneratedBulkMaterialPresentation;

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

        /**
         * D213: colour for a model tint ({@code neoforge_data.color} on faces and
         * item-layer {@code layers.<n>.color}). Legacy renderers ignored the alpha
         * stored on {@code MT.mRGBa}/{@code RgbaColor} (RenderHelper.color forces
         * alpha 1.0, ITexture.Util.prepareRender* uses 255 unless aAllowAlpha is
         * set), while the modern cutout shaders discard fragments below alpha 0.5
         * and blend item layers by vertex alpha. The legacy RGBA value stays in
         * {@link #colorHex()} for core/material audits; the rendered tint is its
         * RGB with an opaque alpha.
         */
        public String renderColorHex() {
            return String.format(Locale.ROOT, "%08X", argb | 0xFF000000);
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
            "item/material/" + profile(material).textureSet().path() + "/"
                + formTextureName(form)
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
            "block/material/" + profile(material).textureSet().path() + "/ore"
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

    /**
     * P12-H02 B2-A: true when a content-catalog form path has an exact
     * METALLIC/COPPER/SHINY template texture (base and overlay both present).
     */
    public static boolean isStaticFormTextureName(String formPath) {
        return switch (formPath) {
            case "crushed", "crushed_tiny", "crushed_purified", "crushed_purified_tiny",
                "crushed_centrifuged", "crushed_centrifuged_tiny", "dust", "small_dust",
                "tiny_dust", "ingot", "nugget" -> true;
            case "gem" -> true;
            default -> false;
        };
    }

    /** METALLIC is the established D081 placeholder set for template reuse. */
    public static ResourceLocation templateBaseTexture(String textureName) {
        return texture("item/material/metallic/" + textureName);
    }

    public static ResourceLocation templateOverlayTexture(String textureName) {
        return texture("item/material/metallic/" + textureName + "_overlay");
    }

    /**
     * P12-H02 B2-A: resolves a content-catalog material name to the reviewed
     * starter profile color when the name matches a starter material id.
     */
    public static java.util.Optional<String> tintForMaterialName(String materialName) {
        try {
            MaterialId id = MaterialId.gt6Modern(materialName.toLowerCase(Locale.ROOT));
            Profile profile = PROFILES.get(id);
            return java.util.Optional.ofNullable(profile).map(Profile::renderColorHex);
        } catch (RuntimeException ignored) {
            return java.util.Optional.empty();
        }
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
        textureSets.put(StarterMaterials.IRON_ID, StaticMaterialTextureSet.METALLIC);
        textureSets.put(StarterMaterials.COPPER_ID, StaticMaterialTextureSet.COPPER);
        textureSets.put(StarterMaterials.GOLD_ID, StaticMaterialTextureSet.SHINY);
        textureSets.put(StarterMaterials.TIN_ID, StaticMaterialTextureSet.COPPER);
        textureSets.put(StarterMaterials.BRONZE_ID, StaticMaterialTextureSet.COPPER);
        // T127F batch D2 chemistry/ore extension. Placeholder shape family: the legacy
        // SET_DULL/SET_CUBE shape sets are not ported yet, so every extension material uses
        // METALLIC until its own shape batch lands.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.ChemistryMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate chemistry material texture set: " + material.id()
                );
            }
        }
        // P12-F02 special-wash reagents. Their legacy SET_COPPER/SET_CUBE/
        // SET_FIERY shape families are not ported, so retain the established
        // D081 METALLIC presentation placeholder while preserving core RGBA.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.OreProcessingReagentMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate ore-washing reagent texture set: " + material.id()
                );
            }
        }
        // T127G coal-system extension (D087). Placeholder shape family: the legacy
        // SET_LIGNITE/SET_STONE/SET_ROUGH shape sets are not ported yet (same D081
        // placeholder policy), so the coal-family materials use METALLIC.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.CoalFamilyMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate coal-family material texture set: " + material.id()
                );
            }
        }
        // T127G task 4 vein-role extension (D089). Placeholder shape family: the
        // legacy SET_DIAMOND/SET_LAPIS/SET_FINE gem shape sets are not ported yet
        // (same D081 placeholder policy), so the vein materials use METALLIC.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.LargeVeinMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate vein material texture set: " + material.id()
                );
            }
        }
        // T127G task 5 bedrock-ore extension (D091). Placeholder shape family:
        // the legacy SET_DULL/SET_METALLIC/SET_FINE/SET_FLINT shape sets are
        // not ported yet (same D081 placeholder policy), so the bedrock-ore
        // materials use METALLIC.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.BedrockOreMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate bedrock-ore material texture set: " + material.id()
                );
            }
        }
        // T127G task 6 small-ore extension (D092), task 11 (D098) and the
        // W-I1 Efrine addition (D099). Placeholder shape family:
        // the legacy SET_RUBY/SET_FLINT/SET_LAPIS gem shape sets are not
        // ported yet (same D081 placeholder policy).
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.SmallOreMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate small-ore material texture set: " + material.id()
                );
            }
        }
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.JasperColorMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate Jasper-colour material texture set: " + material.id()
                );
            }
        }
        // T127G Tiger-Eye-A extension. Legacy SET_GLASS has no modern static
        // shape family yet, so retain the reviewed D081 METALLIC placeholder.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.TigerEyeAMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate Tiger-Eye-A material texture set: " + material.id()
                );
            }
        }
        // T127G Balas Ruby/Spinel extension. SET_GEM_VERTICAL is not ported;
        // retain the reviewed D081 METALLIC presentation placeholder.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.SpinelBalasMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate Balas Ruby/Spinel material texture set: " + material.id()
                );
            }
        }
        // T127G fluorite family uses the established METALLIC placeholder for
        // the unported legacy ruby-shape texture set.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.FluoriteMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate fluorite material texture set: " + material.id()
                );
            }
        }
        // T127G random-gem Jade/Onyx extension. The legacy SET_LAPIS shape
        // family is not ported yet, so the reviewed placeholder stays METALLIC.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.OnyxJadeMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate Onyx/Jade material texture set: " + material.id()
                );
            }
        }
        // Aventurine-A preserves SET_GLASS in its core legacy metadata. The
        // GLASS shape family is not ported, so use the same D081 METALLIC
        // placeholder policy until the presentation batch owns that asset.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.AventurineAMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate Aventurine-A material texture set: " + material.id()
                );
            }
        }
        // T127G-MAT-RANDOM-GEM-AVENTURINE-B. SET_GLASS is not ported yet;
        // retain the established D081 METALLIC presentation placeholder.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.AventurineBMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate Aventurine-B material texture set: " + material.id()
                );
            }
        }
        // T127G warm Jasper slice. SET_GLASS is not a ported static shape
        // family, so these materials use the reviewed METALLIC placeholder.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.WarmJasperMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate warm Jasper material texture set: " + material.id()
                );
            }
        }
        // T127G random-small-gem tiger-eye batch B. Legacy uses SET_GLASS;
        // that shape family has no modern static asset set yet, so keep the
        // established D081 METALLIC placeholder boundary.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.TigerEyeBMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate tiger-eye-B material texture set: " + material.id()
                );
            }
        }
        // T127G deferred Opal/Amazonite random-gem slice. Exact legacy
        // SET_OPAL/SET_LAPIS shapes are not yet ported, so presentation uses
        // the existing D081 METALLIC placeholder while preserving core RGBA.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.AmazoniteOpalMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate Opal/Amazonite material texture set: " + material.id()
                );
            }
        }
        // T127G-W-I2 Nether bedrock-ore extension (D100). Placeholder shape
        // family: the legacy SET_QUARTZ/SET_REDSTONE/glowstone shape sets
        // are not ported yet (same D081 placeholder policy).
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.NetherBedrockOreMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate Nether bedrock-ore material texture set: " + material.id()
                );
            }
        }
        // T127G task 7 stone-layer extension (D093). Placeholder shape family:
        // the legacy stone shape sets are not ported yet (same D081 placeholder
        // policy); the rocks derive no item textures this batch, only the
        // tinted stone-layer block models.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.StoneLayerMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate stone-layer material texture set: " + material.id()
                );
            }
        }
        // T127G task 8 stone-layer ore extension (D094). Placeholder shape
        // family: the legacy SET_RUBY/SET_GEM_HORIZONTAL/SET_METALLIC sets
        // are not ported yet (same D081 placeholder policy).
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.StoneLayerOreMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate stone-layer-ore material texture set: " + material.id()
                );
            }
        }
        // T127G-MAT-KNO3-NODEEP. SET_FINE is not yet a modern static shape
        // family, so this batch follows the existing material-extension
        // placeholder policy and uses METALLIC without changing core color.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.PotassiumNitrateMaterial.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate potassium-nitrate material texture set: " + material.id()
                );
            }
        }
        // T127G-W-END End-dimension extension (D122; renumbers the void
        // predeclared D103). Placeholder shape family: the legacy
        // SET_INGOT_MACHINE_ORES/SET_SHINY/SET_LAPIS shape sets are not
        // ported yet (same D081 placeholder policy), so naquadah/trinium/
        // endium/sugilite use METALLIC.
        for (org.gt6modern.core.material.Material material
                : org.gt6modern.core.material.EndMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate End material texture set: " + material.id()
                );
            }
        }
        // Same D081/D094 shape fallback as existing layer/ore materials;
        // exact source RGBA remains in the core material.
        for (Material material
                : org.gt6modern.core.material.CompleteStoneLayerMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException("Duplicate complete-layer texture: " + material.id());
            }
        }
        // P12-F03: Sluice Sand (MT.SluiceSand 8102, legacy SET_SAND placeholder
        // fallback; exact source RGBA remains in the core material).
        for (Material material
                : org.gt6modern.core.material.SluiceSandMaterial.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException("Duplicate sluice-sand texture set: " + material.id());
            }
        }
        // P12-F03: salt-family dust materials. Their legacy SET_ROUGH/
        // SET_COPPER/SET_DULL/SET_CUBE/SET_FINE shape sets are not ported
        // yet (same D081 placeholder policy), so they use METALLIC while
        // preserving core RGBA.
        for (Material material
                : org.gt6modern.core.material.SaltFamilyMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException("Duplicate salt-family texture set: " + material.id());
            }
        }
        // P12-F03: calcium/silica prerequisite materials. Legacy
        // SET_METALLIC/SET_QUARTZ/SET_DULL shape sets are not ported yet
        // (same D081 placeholder policy), so they use METALLIC while
        // preserving core RGBA.
        for (Material material
                : org.gt6modern.core.material.CalciumSilicaMaterials.values()) {
            if (textureSets.putIfAbsent(material.id(), StaticMaterialTextureSet.METALLIC) != null) {
                throw new IllegalStateException(
                    "Duplicate calcium/silica texture set: " + material.id());
            }
        }
        GeneratedBulkMaterialPresentation.textureSets().forEach((path, textureSet) -> {
            MaterialId id = MaterialId.gt6Modern(path);
            if (textureSets.putIfAbsent(id, textureSet) != null) {
                throw new IllegalStateException("Duplicate material texture set: " + id);
            }
        });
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
