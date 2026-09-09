// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.material.StoneLayerOreMaterials;
import org.gt6modern.core.worldgen.NetherBedrockOres;
import org.gt6modern.core.worldgen.NetherSmallOres;
import org.gt6modern.core.worldgen.OverworldBedrockOres;
import org.gt6modern.core.worldgen.OverworldSmallOres;

/**
 * The complete host-aware ore block family required by starter world generation.
 *
 * <p>T127G task 6 (D092): materials that are primaries of the migrated
 * Overworld small-ore catalog additionally carry host-aware small-ore block
 * ids ({@code small_<m>_ore} / {@code deepslate_small_<m>_ore}); the legacy
 * {@code WD.setSmallOre} family is the same block family the bedrock-ore
 * trails consume.</p>
 */
public final class StarterOreBlockFamilies {
    public record Family(
        Material material,
        ResourceLocation stoneId,
        ResourceLocation deepslateId,
        ResourceLocation smallStoneId,
        ResourceLocation smallDeepslateId,
        ResourceLocation gravelSmallId,
        ResourceLocation sandSmallId,
        ResourceLocation netherrackSmallId,
        ResourceLocation netherrackOreId,
        ResourceLocation endStoneSmallId,
        ResourceLocation endStoneOreId
    ) {
        /** Normal sediment carriers required by active Overworld vein roles. */
        public boolean hasSedimentOre() {
            return OVERWORLD_VEIN_MATERIAL_PATHS.contains(material.id().value().path());
        }

        public ResourceLocation gravelOreId() {
            return ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, "gravel_" + material.id().value().path() + "_ore");
        }

        public ResourceLocation sandOreId() {
            return ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, "sand_" + material.id().value().path() + "_ore");
        }

        public List<ResourceLocation> sedimentOreIds() {
            return hasSedimentOre() ? List.of(gravelOreId(), sandOreId()) : List.of();
        }

        public List<ResourceLocation> oreIds() {
            var ids = new java.util.ArrayList<ResourceLocation>();
            ids.add(stoneId);
            ids.add(deepslateId);
            ids.addAll(smallOreIds());
            ids.addAll(sedimentOreIds());
            if (hasNetherrackOre()) ids.add(netherrackOreId);
            if (hasEndStoneOre()) ids.add(endStoneOreId);
            return List.copyOf(ids);
        }

        public boolean hasSmallOre() {
            return smallStoneId != null;
        }

        public boolean hasNetherrackSmallOre() {
            return netherrackSmallId != null;
        }

        public boolean hasGravelSmallOre() {
            return gravelSmallId != null;
        }

        public boolean hasSandSmallOre() {
            return sandSmallId != null;
        }

        /**
         * T127G-W-I2 (D100): normal netherrack-hosted ore carrier
         * ({@code netherrack_<m>_ore}) for the Nether bedrock-ore catalog
         * primaries - the modern equivalent of the legacy
         * {@code BlocksGT.oreNetherrack} lane (WD.setOre, WD.java L744-L757).
         */
        public boolean hasNetherrackOre() {
            return netherrackOreId != null;
        }

        /**
         * T127G-W-END (D122; renumbers the void predeclared D103):
         * end-stone small-ore carrier ({@code end_stone_small_<m>_ore})
         * for the End small-ore catalog primaries - the modern equivalent
         * of the legacy {@code BlocksGT.oreSmallEndstone} lane
         * (WD.setSmallOre, WD.java L777).
         */
        public boolean hasEndStoneSmallOre() {
            return endStoneSmallId != null;
        }

        /**
         * T127G-W-END (D122): normal end-stone-hosted ore carrier
         * ({@code end_stone_<m>_ore}) for the End large-vein role
         * materials - the modern equivalent of the legacy
         * {@code BlocksGT.oreEndstone} lane (WD.setOre, WD.java L756).
         */
        public boolean hasEndStoneOre() {
            return endStoneOreId != null;
        }

        /** Stable host order used by registration, tags and generated resources. */
        public List<ResourceLocation> smallOreIds() {
            java.util.ArrayList<ResourceLocation> ids = new java.util.ArrayList<>();
            if (hasSmallOre()) {
                ids.add(smallStoneId);
                ids.add(smallDeepslateId);
            }
            if (hasGravelSmallOre()) {
                ids.add(gravelSmallId);
            }
            if (hasSandSmallOre()) {
                ids.add(sandSmallId);
            }
            if (hasNetherrackSmallOre()) {
                ids.add(netherrackSmallId);
            }
            if (hasEndStoneSmallOre()) {
                ids.add(endStoneSmallId);
            }
            return List.copyOf(ids);
        }
    }

    private static final Set<String> OVERWORLD_VEIN_MATERIAL_PATHS =
        org.gt6modern.core.worldgen.StarterOverworldOreVeins.catalog().definitions()
            .stream().flatMap(definition -> definition.materials().distinctMaterials().stream())
            .map(material -> material.value().path())
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
    private static final Set<String> SMALL_ORE_MATERIAL_PATHS = smallOrePaths();
    private static final Set<String> ACTIVE_SMALL_ORE_MATERIAL_PATHS =
        activeSmallOrePaths();
    private static final Set<String> NETHERRACK_SMALL_ORE_MATERIAL_PATHS =
        netherrackSmallOrePaths();
    private static final Set<String> NETHERRACK_ORE_MATERIAL_PATHS =
        netherrackOrePaths();
    private static final Set<String> END_SMALL_ORE_MATERIAL_PATHS =
        endSmallOrePaths();
    private static final Set<String> END_ORE_MATERIAL_PATHS = endOrePaths();

    private static final List<Family> FAMILIES = StarterMaterials.createRegistry().values()
        .stream()
        .filter(material -> StarterMaterialForms.ORE.supports(material))
        .map(StarterOreBlockFamilies::family)
        .toList();

    private StarterOreBlockFamilies() {
    }

    public static List<Family> entries() {
        return FAMILIES;
    }

    private static Set<String> smallOrePaths() {
        Set<String> paths = new HashSet<>();
        for (var definition : OverworldSmallOres.catalog().definitions()) {
            paths.add(definition.primaryMaterial().value().path());
        }
        // T127G-MAT-STONE-SITES: legacy StoneLayerOres selects the small lane
        // at a wide-window boundary. These five reviewed inline-site materials
        // therefore need the same stone/deepslate small carriers even though
        // they do not carry RANDOM_SMALL_GEM_ORE. Dioptase joins through the
        // OverworldSmallOres catalog above and is deliberately not duplicated.
        StoneLayerOreMaterials.siteOnlySmallCarrierIds().forEach(
            id -> paths.add(id.value().path())
        );
        return Set.copyOf(paths);
    }

    private static Set<String> netherrackSmallOrePaths() {
        Set<String> paths = new HashSet<>();
        for (var definition : NetherSmallOres.catalog().definitions()) {
            paths.add(definition.primaryMaterial().value().path());
        }
        // T127G-W-I2 (D100): the Nether bedrock deposits also place small
        // ores (muffin scatter + upward trails) through WD.setSmallOre.
        for (var definition : NetherBedrockOres.catalog().definitions()) {
            paths.add(definition.primaryMaterial().value().path());
        }
        return Set.copyOf(paths);
    }

    /**
     * Every material that an active vanilla-dimension producer can pass to
     * {@code WD.setSmallOre}: the three small-ore catalogs plus both active
     * bedrock-ore catalogs, whose muffin/trail plans emit {@code SMALL_ORE}.
     * Gravel and sand are cross-dimensional exact hosts, but registering
     * their carriers must not add definitions, materials or dimension
     * membership to any catalog.
     */
    private static Set<String> activeSmallOrePaths() {
        Set<String> paths = new HashSet<>();
        addSmallOrePaths(paths, OverworldSmallOres.catalog().definitions());
        addSmallOrePaths(paths, NetherSmallOres.catalog().definitions());
        addSmallOrePaths(
            paths,
            org.gt6modern.core.worldgen.EndSmallOres.catalog().definitions()
        );
        addBedrockSmallOrePaths(paths, OverworldBedrockOres.catalog().definitions());
        addBedrockSmallOrePaths(paths, NetherBedrockOres.catalog().definitions());
        return Set.copyOf(paths);
    }

    private static void addSmallOrePaths(
        Set<String> paths,
        List<org.gt6modern.core.worldgen.SmallOreDefinition> definitions
    ) {
        for (var definition : definitions) {
            paths.add(definition.primaryMaterial().value().path());
        }
    }

    private static void addBedrockSmallOrePaths(
        Set<String> paths,
        List<org.gt6modern.core.worldgen.BedrockOreDefinition> definitions
    ) {
        for (var definition : definitions) {
            paths.add(definition.primaryMaterial().value().path());
        }
    }

    private static Set<String> netherrackOrePaths() {
        Set<String> paths = new HashSet<>();
        for (var definition : NetherBedrockOres.catalog().definitions()) {
            paths.add(definition.primaryMaterial().value().path());
        }
        return Set.copyOf(paths);
    }

    // T127G-W-END (D122; renumbers the void predeclared D103).
    private static Set<String> endSmallOrePaths() {
        Set<String> paths = new HashSet<>();
        for (var definition : org.gt6modern.core.worldgen.EndSmallOres.catalog()
            .definitions()) {
            paths.add(definition.primaryMaterial().value().path());
        }
        return Set.copyOf(paths);
    }

    private static Set<String> endOrePaths() {
        Set<String> paths = new HashSet<>();
        for (var definition : org.gt6modern.core.worldgen.EndLargeOreVeins.catalog()
            .definitions()) {
            definition.materials().distinctMaterials().forEach(material
                -> paths.add(material.value().path()));
        }
        return Set.copyOf(paths);
    }

    private static Family family(Material material) {
        ResourceLocation stoneId = RegistryNames.materialFormItem(
            new MaterialFormVariant(material, StarterMaterialForms.ORE)
        );
        String path = material.id().value().path();
        boolean small = SMALL_ORE_MATERIAL_PATHS.contains(path);
        boolean alternateSmall = ACTIVE_SMALL_ORE_MATERIAL_PATHS.contains(path);
        boolean netherrackSmall = NETHERRACK_SMALL_ORE_MATERIAL_PATHS.contains(path);
        boolean netherrackOre = NETHERRACK_ORE_MATERIAL_PATHS.contains(path);
        boolean endSmall = END_SMALL_ORE_MATERIAL_PATHS.contains(path);
        boolean endOre = END_ORE_MATERIAL_PATHS.contains(path);
        return new Family(
            material,
            stoneId,
            ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID,
                "deepslate_" + path + "_ore"
            ),
            small
                ? ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, "small_" + path + "_ore"
                )
                : null,
            small
                ? ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, "deepslate_small_" + path + "_ore"
                )
                : null,
            alternateSmall
                ? ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, "gravel_small_" + path + "_ore"
                )
                : null,
            alternateSmall
                ? ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, "sand_small_" + path + "_ore"
                )
                : null,
            netherrackSmall
                ? ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, "netherrack_small_" + path + "_ore"
                )
                : null,
            netherrackOre
                ? ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, "netherrack_" + path + "_ore"
                )
                : null,
            endSmall
                ? ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, "end_stone_small_" + path + "_ore"
                )
                : null,
            endOre
                ? ResourceLocation.fromNamespaceAndPath(
                    Gt6ModernCore.MOD_ID, "end_stone_" + path + "_ore"
                )
                : null
        );
    }
}
