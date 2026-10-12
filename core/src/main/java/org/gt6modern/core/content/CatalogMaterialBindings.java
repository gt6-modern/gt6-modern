// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialCatalogEntry;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.MaterialTag;
import org.gt6modern.core.material.MaterialTags;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Authoritative catalog/runtime material identity bindings plus explicit canonical
 * vanilla provider records for legacy form items that have no reviewed form item.
 *
 * <p>Exact runtime-to-catalog aliases (only these three):
 * {@code gt6modern:calcium_carbonate -> gt6modern:calcite} (MT.java:1108),
 * {@code gt6modern:manganese_dioxide -> gt6modern:pyrolusite} (MT.java:1090),
 * {@code gt6modern:osmium -> gt6modern:osmium_elemental} (MT.java:633).</p>
 *
 * <p>Plain gem providers (LoaderUnificationTargets.java:1288-1289,1291-1293,1295):
 * lapis, ender_eye, diamond, emerald, coal, nether_quartz.</p>
 *
 * <p>Existing providers (LoaderUnificationTargets.java:1298-1310):
 * gold/iron ingot, sugar/bone/redstone/gunpowder/glowstone dust, blaze dust_tiny.</p>
 */
public final class CatalogMaterialBindings {
    private static final MaterialId CALCIUM_CARBONATE = MaterialId.gt6Modern("calcium_carbonate");
    private static final MaterialId CALCITE = MaterialId.gt6Modern("calcite");
    private static final MaterialId MANGANESE_DIOXIDE = MaterialId.gt6Modern("manganese_dioxide");
    private static final MaterialId PYROLUSITE = MaterialId.gt6Modern("pyrolusite");
    private static final MaterialId OSMIUM = MaterialId.gt6Modern("osmium");
    private static final MaterialId OSMIUM_ELEMENTAL = MaterialId.gt6Modern("osmium_elemental");

    private static final Map<MaterialId, MaterialId> CATALOG_ID_BY_RUNTIME = Map.of(
        CALCIUM_CARBONATE, CALCITE,
        MANGANESE_DIOXIDE, PYROLUSITE,
        OSMIUM, OSMIUM_ELEMENTAL
    );

    private static final Map<MaterialId, MaterialId> RUNTIME_ID_BY_CATALOG = Map.of(
        CALCITE, CALCIUM_CARBONATE,
        PYROLUSITE, MANGANESE_DIOXIDE,
        OSMIUM_ELEMENTAL, OSMIUM
    );

    private static final List<VanillaProvider> VANILLA_PROVIDERS = List.of(
        new VanillaProvider(MaterialId.gt6Modern("lapis"), "gem", NamespacedId.parse("minecraft:lapis_lazuli")),
        new VanillaProvider(MaterialId.gt6Modern("ender_eye"), "gem", NamespacedId.parse("minecraft:ender_eye")),
        new VanillaProvider(MaterialId.gt6Modern("diamond"), "gem", NamespacedId.parse("minecraft:diamond")),
        new VanillaProvider(MaterialId.gt6Modern("emerald"), "gem", NamespacedId.parse("minecraft:emerald")),
        new VanillaProvider(MaterialId.gt6Modern("coal"), "gem", NamespacedId.parse("minecraft:coal")),
        new VanillaProvider(MaterialId.gt6Modern("nether_quartz"), "gem", NamespacedId.parse("minecraft:quartz")),
        new VanillaProvider(MaterialId.gt6Modern("gold"), "ingot", NamespacedId.parse("minecraft:gold_ingot")),
        new VanillaProvider(MaterialId.gt6Modern("iron"), "ingot", NamespacedId.parse("minecraft:iron_ingot")),
        new VanillaProvider(MaterialId.gt6Modern("sugar"), "dust", NamespacedId.parse("minecraft:sugar")),
        new VanillaProvider(MaterialId.gt6Modern("bone"), "dust", NamespacedId.parse("minecraft:bone_meal")),
        new VanillaProvider(MaterialId.gt6Modern("redstone"), "dust", NamespacedId.parse("minecraft:redstone")),
        new VanillaProvider(MaterialId.gt6Modern("gunpowder"), "dust", NamespacedId.parse("minecraft:gunpowder")),
        new VanillaProvider(MaterialId.gt6Modern("glowstone"), "dust", NamespacedId.parse("minecraft:glowstone_dust")),
        new VanillaProvider(MaterialId.gt6Modern("blaze"), "dust_tiny", NamespacedId.parse("minecraft:blaze_powder"))
    );

    private CatalogMaterialBindings() {}

    /** Immutable canonical vanilla provider records. */
    public static List<VanillaProvider> vanillaForms() {
        return VANILLA_PROVIDERS;
    }

    /** Runtime material id to authoritative catalog material id (exact three aliases). */
    public static MaterialId catalogId(MaterialId runtimeId) {
        Objects.requireNonNull(runtimeId, "runtimeId");
        return CATALOG_ID_BY_RUNTIME.getOrDefault(runtimeId, runtimeId);
    }

    /** Catalog material id back to its runtime alias, if one exists. */
    public static MaterialId registryId(MaterialId catalogId) {
        Objects.requireNonNull(catalogId, "catalogId");
        return RUNTIME_ID_BY_CATALOG.getOrDefault(catalogId, catalogId);
    }

    /**
     * Runtime lookup id for a catalog material, preferring the registered canonical
     * material when present and otherwise retaining the explicit runtime alias fallback
     * (calcite -> calcium_carbonate, osmium_elemental -> osmium).
     */
    public static MaterialId registryLookupId(MaterialId catalogId, MaterialRegistry registry) {
        Objects.requireNonNull(catalogId, "catalogId");
        Objects.requireNonNull(registry, "registry");
        MaterialId canonical = catalogId(catalogId);
        if (registry.get(canonical).isPresent()) return canonical;
        return registryId(canonical);
    }

    /** Canonical vanilla item id for a catalog material and catalog form, if declared. */
    public static Optional<NamespacedId> vanillaItem(MaterialId catalogMaterialId, String catalogFormPath) {
        Objects.requireNonNull(catalogMaterialId, "catalogMaterialId");
        Objects.requireNonNull(catalogFormPath, "catalogFormPath");
        MaterialId normalizedMaterial = catalogId(catalogMaterialId);
        String canonicalForm = CatalogFormVocabulary.catalogPath(catalogFormPath);
        for (VanillaProvider provider : VANILLA_PROVIDERS) {
            if (provider.materialId().equals(normalizedMaterial)
                    && provider.formPath().equals(canonicalForm)) {
                return Optional.of(provider.itemId());
            }
        }
        return Optional.empty();
    }

    /**
     * Require that every registry material maps into the material catalog and that
     * each of the four direct base form tags is either backed by a content-catalog
     * form or an exact declared vanilla provider.
     */
    public static void requireRegistrySupported(
            MaterialRegistry registry,
            MaterialCatalog materialCatalog,
            CompleteContentCatalog content) {
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(materialCatalog, "materialCatalog");
        Objects.requireNonNull(content, "content");
        for (Material material : registry.values()) {
            MaterialId catalogMaterial = catalogId(material.id());
            Optional<MaterialCatalogEntry> entry = materialCatalog.get(catalogMaterial);
            if (entry.isEmpty()) {
                throw new IllegalStateException(
                    "Material registry id absent from material catalog: " + material.id()
                        + " (catalog: " + catalogMaterial + ")");
            }
            requireBaseForm(material, catalogMaterial, content, MaterialTags.ORE_FORMS, "ore");
            requireBaseForm(material, catalogMaterial, content, MaterialTags.DUST_FORMS, "dust");
            requireBaseForm(material, catalogMaterial, content, MaterialTags.GEM_FORMS, "gem");
            requireBaseForm(material, catalogMaterial, content, MaterialTags.INGOT_FORMS, "ingot");
        }
    }

    private static void requireBaseForm(
            Material material,
            MaterialId catalogMaterial,
            CompleteContentCatalog content,
            MaterialTag tag,
            String baseForm) {
        if (!material.hasTag(tag)) return;
        if (content.supports(catalogMaterial, baseForm)) return;
        if (vanillaItem(catalogMaterial, baseForm).isPresent()) return;
        throw new IllegalStateException(
            "Registry material " + material.id() + " (catalog " + catalogMaterial + ") declares tag "
                + tag + " but neither content catalog nor vanilla provider supplies base form '"
                + baseForm + "'");
    }

    /** Immutable canonical vanilla provider record; form is normalized to a catalog path. */
    public record VanillaProvider(MaterialId materialId, String formPath, NamespacedId itemId) {
        public VanillaProvider {
            Objects.requireNonNull(materialId, "materialId");
            Objects.requireNonNull(formPath, "formPath");
            Objects.requireNonNull(itemId, "itemId");
            formPath = CatalogFormVocabulary.catalogPath(formPath);
        }
    }
}
