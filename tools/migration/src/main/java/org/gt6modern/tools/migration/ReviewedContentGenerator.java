// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Generates modern content only from an explicitly reviewed Phase 12 batch. */
public final class ReviewedContentGenerator {
    public static final int SCHEMA_VERSION = 1;
    private static final String APPROVED = "APPROVED_FOR_GENERATION";
    private static final Set<String> STARTER_MATERIALS = Set.of(
        "bronze", "copper", "gold", "iron", "tin"
    );
    private static final Set<String> ALLOWED_FORMS = Set.of(
        "dust", "small_dust", "tiny_dust", "ingot", "nugget"
    );
    private static final Set<String> ALLOWED_TAGS = Set.of(
        "METAL", "DUST_FORMS", "INGOT_FORMS", "MOLTEN", "MORTAR_GRINDABLE",
        "FURNACE_SMELTABLE", "NEVER_FURNACE", "SOFT", "MAGNETIC_PASSIVE",
        "SOLDERING_MATERIAL"
    );
    /**
     * T127G task 4 (D089): optional per-material capability tags beyond the
     * required metal triple, granted by reviewed batches when a later batch
     * (here: worldgen veins placing Ag/Pb/Nd/Pd/Ir/Mo/Ni as ore blocks)
     * requires the host ore-block pipeline for an already-generated element.
     * (Thorium is not in this list: it was registered by the hand-written core
     * LargeVeinMaterials family because it was never part of batch-001.)
     */
    private static final Set<String> ALLOWED_EXTRA_TAGS = Set.of(
        "ORE_FORMS", "ORE_PROCESSING"
    );
    private static final Set<String> ALLOWED_TEXTURE_SETS = Set.of(
        "METALLIC", "COPPER", "SHINY"
    );
    private static final Pattern ID = Pattern.compile("[a-z0-9_]+(?:/[a-z0-9_]+)*");
    private static final Pattern FLUID_ID = Pattern.compile("gt6modern:[a-z0-9_]+");
    private static final Set<String> ALLOWED_FLUID_RECIPE_MAPS = Set.of(
        "smelter", "mixer", "heat_mixer", "burn_mixer", "cryo_mixer", "centrifuge",
        "drying", "distillery", "distillation_tower", "cryo_distillation_tower",
        "steam_cracking", "catalytic_cracking", "electrolyzer", "roasting",
        "autoclave", "injector", "fermenter", "lightning", "melter"
    );
    /** D129: fluid-only batches may use only reviewed catalog-backed machine families. */
    private static final Set<String> ALLOWED_FLUID_RECIPE_ENERGY_TYPES = Set.of(
        "electricity", "heat", "kinetic_rotation", "cryo"
    );
    /** Maps allowed for reviewed generalized (item+fluid, chance-bearing) recipes. */
    private static final Set<String> ALLOWED_GENERALIZED_RECIPE_MAPS = Set.of(
        "autoclave", "coke_oven", "distillery",
        // P12-F03: Mixer hydration and Drying salt-family slices.
        "mixer", "drying"
    );
    /**
     * P12-F06: fuel maps a reviewed fuel batch may fill. The furnace map stays
     * out: its legacy counterpart derives every entry at runtime from vanilla
     * burn values (RecipeMapFurnaceFuel), so there is no static row to review.
     */
    private static final Set<String> ALLOWED_FUEL_MAPS = Set.of(
        "fluid_bed", "burn", "gas", "hot", "plasma", "engine", "turbine", "magic"
    );
    private static final Set<String> ALLOWED_ORE_PROCESSING_WASHES = Set.of(
        "MERCURY", "PERSULFATE", "FIRESTONE"
    );
    /**
     * Catalog-extension materials registered by hand-written core families, usable by reviewed
     * recipes even though they are not part of a generated materials batch.
     */
    private static final Set<String> HAND_WRITTEN_CORE_MATERIALS = Set.of(
        "bauxite", "ilmenite", "rutile", "potassium_hydroxide", "sodium_hydroxide",
        "potassium_aluminate", "sodium_aluminate",
        "coal", "coal_coke", "lignite", "lignite_coke", "oil_shale", "asphalt",
        "hematite", "cinnabar", "sluice_sand", "arsenic",
        // P12-F03 salt-family (SaltFamilyMaterials).
        "manganese_dioxide", "lithium_hydroxide",
        "magnesium_chloride", "bischofite", "calcium_sulfate", "sodium_sulfate",
        "sodium_carbonate", "gypsum", "mirabilite", "trona",
        // P12-F03 batch-012: alkali-metal elemental dusts from SaltFamilyMaterials
        // (lithium itself is a batch-001 reviewed material).
        // P12-F03 batch-013: Si/Mn hydration + Ca/Mg carbonation rows. Manganese
        // and magnesium are batch-001 reviewed materials; silicon/calcium and
        // silicon_dioxide/calcium_carbonate come from the hand-written core
        // SaltFamilyMaterials and CalciumSilicaMaterials families.
        "sodium", "potassium", "silicon", "calcium",
        "silicon_dioxide", "calcium_carbonate", "magnesium_carbonate"
    );
    /** Core form-catalog paths (D081 extension + T127G crushed_tiny) usable in generalized recipes. */
    private static final Set<String> ALLOWED_GENERALIZED_FORMS = Set.of(
        "ore", "crushed", "crushed_tiny", "crushed_purified", "crushed_purified_tiny",
        "crushed_centrifuged", "crushed_centrifuged_tiny",
        "dust", "small_dust", "tiny_dust", "gem", "ingot", "nugget"
    );
    private static final Pattern SYMBOL = Pattern.compile("[A-Z][a-z]?");
    private static final Pattern PLACEHOLDER = Pattern.compile("%\\d+\\$[a-zA-Z]");
    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    private ReviewedContentGenerator() {
    }

    public static void main(String[] args) throws Exception {
        Cli cli = Cli.parse(args);
        GeneratedFiles generated = generate(cli.repoRoot(), cli.batch());
        if (cli.operation().equals("generate")) {
            generated.writeTo(cli.repoRoot());
            System.out.printf(
                Locale.ROOT,
                "Generated reviewed Phase 12 content (%s).%n",
                generated.digest()
            );
        } else {
            generated.verifyAgainst(cli.repoRoot());
            System.out.printf(
                Locale.ROOT,
                "Verified reviewed Phase 12 content (%s).%n",
                generated.digest()
            );
        }
    }

    public static GeneratedFiles generate(Path repoRoot, Path batchPath) throws IOException {
        Path root = repoRoot.toAbsolutePath().normalize();
        Path reviewed = batchPath.toAbsolutePath().normalize();
        if (!reviewed.startsWith(root)
                || (!Files.isRegularFile(reviewed) && !Files.isDirectory(reviewed))) {
            throw new IllegalArgumentException(
                "Reviewed batch input must be a file or directory inside the repository"
            );
        }
        List<Batch> batches = Batch.loadAll(reviewed);
        Batch batch = Batch.combine(batches);
        JsonObject inventory = loadObject(root.resolve("migration/generated/legacy-inventory.json"));
        Set<String> inventoryKeys = inventoryKeys(inventory);
        Set<String> generalizedMaterials = new HashSet<>(STARTER_MATERIALS);
        generalizedMaterials.addAll(HAND_WRITTEN_CORE_MATERIALS);
        batch.materials().forEach(material -> generalizedMaterials.add(material.modernId()));
        validate(batches, batch, inventory, inventoryKeys, generalizedMaterials);
        UniversalReviewedRecipes.validate(root, batch.universalRecipes(), batch.legacyCommit(), inventory);

        Map<String, String> existingEn = loadStringCatalog(
            root.resolve("neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json")
        );
        Map<String, String> existingZh = loadStringCatalog(
            root.resolve("neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json")
        );
        Map<String, String> additionalLocale = loadStringCatalog(
            root.resolve("neoforge/src/test/resources/assets/gt6modern/lang/en_ud.json")
        );
        JsonObject baseLegacyMappings = loadObject(
            root.resolve("localization/mappings/legacy_gt6_keys.json")
        );

        ContentCatalog content = contentCatalog(batch, existingEn, existingZh);
        Map<String, String> files = new LinkedHashMap<>();
        files.putAll(UniversalReviewedRecipes.generate(batch.universalRecipes()));
        files.put(
            "core/src/main/java/org/gt6modern/core/material/GeneratedBulkMaterials.java",
            generateMaterialsJava(batch)
        );
        files.put(
            "core/src/main/java/org/gt6modern/core/recipe/generated/GeneratedReviewedProcessingRecipes.java",
            generateRecipesJava(batch)
        );
        files.put(
            "core/src/main/java/org/gt6modern/core/recipe/ore/generated/"
                + "GeneratedReviewedOreProcessingProfiles.java",
            generateOreProcessingProfilesJava(batch)
        );
        files.put(
            "core/src/main/java/org/gt6modern/core/recipe/generated/GeneratedReviewedFluidProcessingRecipes.java",
            generateFluidRecipesJava(batch)
        );
        files.put(
            "core/src/main/java/org/gt6modern/core/recipe/generated/GeneratedReviewedGeneralizedRecipes.java",
            generateGeneralizedRecipesJava(batch)
        );
        files.put(
            "core/src/main/java/org/gt6modern/core/fuel/generated/GeneratedReviewedFuelEntries.java",
            generateFuelEntriesJava(batch)
        );
        files.put(
            "neoforge/src/main/java/org/gt6modern/neoforge/data/generated/GeneratedBulkMaterialPresentation.java",
            generatePresentationJava(batch, content)
        );
        files.put(
            "migration/generated/bulk-material-forms.json",
            json(formsReport(batch))
        );
        files.put(
            "migration/generated/bulk-content-catalog.json",
            json(content.catalog())
        );
        files.put(
            "migration/generated/bulk-translation-diff.json",
            json(translationDiff(batch, content, existingEn, existingZh))
        );
        JsonObject communityMapping = communityMapping(batch, content);
        files.put(
            "localization/mappings/generated_bulk_gt6_keys.json",
            json(communityMapping)
        );
        files.put(
            "migration/generated/community-translation-reconciliation.json",
            json(communityReconciliation(batch, content, baseLegacyMappings, existingEn, existingZh))
        );
        files.put(
            "migration/generated/localization-qa.json",
            json(localizationQa(batch, content, existingEn, existingZh, additionalLocale))
        );

        String payloadDigest = digest(files);
        JsonObject manifest = new JsonObject();
        manifest.addProperty("schemaVersion", SCHEMA_VERSION);
        manifest.addProperty("batchId", batch.batchId());
        manifest.addProperty("batchCount", batch.sourceBatchIds().size());
        manifest.add("batchIds", stringArray(batch.sourceBatchIds()));
        manifest.addProperty("legacyCommit", batch.legacyCommit());
        manifest.addProperty("materialCount", batch.materials().size());
        manifest.addProperty("formVariantCount", batch.materials().size() * batch.forms().size());
        manifest.addProperty("recipeCount", batch.recipes().size());
        manifest.addProperty("oreProfileCount", batch.oreProfiles().size());
        manifest.addProperty("fluidRecipeCount", batch.fluidRecipes().size());
        manifest.addProperty("generalizedRecipeCount", batch.generalizedRecipes().size());
        manifest.addProperty("fuelEntryCount", batch.fuelEntries().size());
        manifest.addProperty("universalRecipeCount", batch.universalRecipes().size());
        manifest.addProperty("handlerRuleCount", batch.handlerRuleCount());
        manifest.addProperty("translationKeyCount", content.entries().size());
        manifest.addProperty("payloadDigest", payloadDigest);
        manifest.add("recipeBatchIds", stringArray(batch.recipeBatchIds()));
        manifest.add("oreProfileBatchIds", stringArray(batch.oreProfileBatchIds()));
        manifest.add("fluidRecipeBatchIds", stringArray(batch.fluidRecipeBatchIds()));
        manifest.add("generalizedRecipeBatchIds", stringArray(batch.generalizedRecipeBatchIds()));
        manifest.add("fuelEntryBatchIds", stringArray(batch.fuelEntryBatchIds()));
        manifest.add("handlerRuleBatchIds", stringArray(batch.handlerRuleBatchIds()));
        manifest.add("runtimeRecipeCarriers", stringArray(batch.runtimeRecipeCarriers()));
        manifest.addProperty("reviewBoundary", "Only APPROVED_FOR_GENERATION mappings are emitted");
        files.put("migration/generated/reviewed-content-manifest.json", json(manifest));
        return new GeneratedFiles(files);
    }

    private static void validate(
        List<Batch> batches,
        Batch batch,
        JsonObject inventory,
        Set<String> inventoryKeys,
        Set<String> generalizedMaterials
    ) {
        Set<String> batchIds = new HashSet<>();
        for (Batch reviewed : batches) {
            if (!reviewed.reviewStatus().equals(APPROVED)) {
                throw new IllegalArgumentException(
                    "Batch is not approved for generation: " + reviewed.batchId()
                );
            }
            if (!reviewed.legacyCommit().equals(inventory.get("legacyCommit").getAsString())) {
                throw new IllegalArgumentException(
                    "Batch and T120 inventory commits differ: " + reviewed.batchId()
                );
            }
            if (!batchIds.add(reviewed.batchId())) {
                throw new IllegalArgumentException("Duplicate reviewed batch ID: " + reviewed.batchId());
            }
            if (!reviewed.kind().equals("processing-recipes")
                    && !reviewed.oreProfiles().isEmpty()) {
                throw new IllegalArgumentException(
                    "Only a processing-recipe batch may define ore profiles: "
                        + reviewed.batchId()
                );
            }
            if (reviewed.kind().equals("universal-recipes")) {
                if (reviewed.universalRecipes().isEmpty() || !reviewed.materials().isEmpty()
                        || !reviewed.forms().isEmpty() || !reviewed.recipes().isEmpty()
                        || !reviewed.fluidRecipes().isEmpty() || !reviewed.generalizedRecipes().isEmpty()) {
                    throw new IllegalArgumentException("Universal batch must contain only universal recipes");
                }
                continue;
            }
            if (reviewed.kind().equals("processing-recipes")) {
                if (!reviewed.materials().isEmpty() || !reviewed.forms().isEmpty()) {
                    throw new IllegalArgumentException(
                        "A processing-recipe batch must not define materials/forms: " + reviewed.batchId()
                    );
                }
                if (reviewed.recipes().isEmpty()) {
                    throw new IllegalArgumentException(
                        "A processing-recipe batch must contain recipes: " + reviewed.batchId()
                    );
                }
                for (RecipeDef recipe : reviewed.recipes()) {
                    if (recipe.legacyProvenance().isEmpty()
                            || !recipe.legacyProvenance().keySet().containsAll(
                                Set.of("reviewBasis", "legacyFile", "legacyLines", "registrationSite"))
                            || recipe.legacyProvenance().values().stream().anyMatch(String::isBlank)
                            || !recipe.legacyProvenance().get("legacyFile")
                                .startsWith("legacy-reference/")) {
                        throw new IllegalArgumentException(
                            "Reviewed processing recipe lacks legacy provenance: " + recipe.modernId()
                        );
                    }
                }
                continue;
            }
            if (reviewed.kind().equals("fluid-processing-recipes")) {
                if (!reviewed.materials().isEmpty() || !reviewed.forms().isEmpty()
                        || !reviewed.recipes().isEmpty()) {
                    throw new IllegalArgumentException(
                        "A fluid-processing-recipe batch must not define materials/forms/item recipes: "
                            + reviewed.batchId()
                    );
                }
                if (reviewed.fluidRecipes().isEmpty()) {
                    throw new IllegalArgumentException(
                        "A fluid-processing-recipe batch must contain fluid recipes: " + reviewed.batchId()
                    );
                }
                for (FluidRecipeDef recipe : reviewed.fluidRecipes()) {
                    validateFluidRecipe(recipe);
                }
                continue;
            }
            if (reviewed.kind().equals("generalized-recipes")) {
                if (!reviewed.materials().isEmpty() || !reviewed.forms().isEmpty()
                        || !reviewed.recipes().isEmpty()
                        || !reviewed.fluidRecipes().isEmpty()) {
                    throw new IllegalArgumentException(
                        "A generalized-recipe batch must not define materials/forms, crusher"
                            + " recipes or fluid recipes: " + reviewed.batchId()
                    );
                }
                if (reviewed.generalizedRecipes().isEmpty()) {
                    throw new IllegalArgumentException(
                        "A generalized-recipe batch must contain generalized recipes: "
                            + reviewed.batchId()
                    );
                }
                for (GeneralizedRecipeDef recipe : reviewed.generalizedRecipes()) {
                    validateGeneralizedRecipe(recipe, generalizedMaterials);
                }
                continue;
            }
            if (reviewed.kind().equals("fuel-entries")) {
                if (!reviewed.materials().isEmpty() || !reviewed.forms().isEmpty()
                        || !reviewed.recipes().isEmpty()
                        || !reviewed.fluidRecipes().isEmpty()
                        || !reviewed.generalizedRecipes().isEmpty()) {
                    throw new IllegalArgumentException(
                        "A fuel-entries batch must not define materials/forms or recipes: "
                            + reviewed.batchId()
                    );
                }
                if (reviewed.fuelEntries().isEmpty()) {
                    throw new IllegalArgumentException(
                        "A fuel-entries batch must contain fuel entries: " + reviewed.batchId()
                    );
                }
                for (FuelEntryDef entry : reviewed.fuelEntries()) {
                    validateFuelEntry(entry);
                }
                continue;
            }
            if (reviewed.kind().equals("handler-rules")) {
                if (!reviewed.materials().isEmpty() || !reviewed.forms().isEmpty()
                        || !reviewed.recipes().isEmpty()
                        || !reviewed.fluidRecipes().isEmpty()
                        || !reviewed.generalizedRecipes().isEmpty()) {
                    throw new IllegalArgumentException(
                        "A handler-rule batch must not emit static reviewed content: "
                            + reviewed.batchId()
                    );
                }
                if (reviewed.handlerRuleCount() <= 0
                        || reviewed.runtimeRecipeCarriers().size() != 1
                        || !reviewed.runtimeRecipeCarriers().getFirst()
                            .matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) {
                    throw new IllegalArgumentException(
                        "A handler-rule batch needs non-empty rules and one runtime carrier: "
                            + reviewed.batchId()
                    );
                }
                continue;
            }
            if (!reviewed.kind().equals("materials")) {
                throw new IllegalArgumentException("Unknown reviewed batch kind: " + reviewed.kind());
            }
            if (reviewed.materials().size() < 20 || reviewed.materials().size() > 50) {
                throw new IllegalArgumentException(
                    "A material review batch must contain 20-50 entries: " + reviewed.batchId()
                );
            }
            if (!new LinkedHashSet<>(reviewed.forms()).equals(ALLOWED_FORMS)
                    || reviewed.forms().size() != ALLOWED_FORMS.size()) {
                throw new IllegalArgumentException(
                    "Batch must review exactly the current five item forms: " + reviewed.batchId()
                );
            }
        }

        Set<String> ids = new HashSet<>(STARTER_MATERIALS);
        Set<String> symbols = new HashSet<>();
        Set<String> materialSourceKeys = new HashSet<>();
        for (MaterialDef material : batch.materials()) {
            requireInventoryKey(material.sourceEntryKey(), "materials/", inventoryKeys);
            if (!materialSourceKeys.add(material.sourceEntryKey())) {
                throw new IllegalArgumentException(
                    "Duplicate reviewed material source key: " + material.sourceEntryKey()
                );
            }
            if (!ID.matcher(material.modernId()).matches() || material.modernId().contains("/")) {
                throw new IllegalArgumentException("Invalid material ID: " + material.modernId());
            }
            if (!ids.add(material.modernId())) {
                throw new IllegalArgumentException("Duplicate/colliding material ID: " + material.modernId());
            }
            if (!SYMBOL.matcher(material.symbol()).matches() || !symbols.add(material.symbol())) {
                throw new IllegalArgumentException("Invalid/duplicate element symbol: " + material.symbol());
            }
            if (material.protons() <= 0 || material.neutrons() < 0
                    || material.meltingPointKelvin() <= 0
                    || material.boilingPointKelvin() <= material.meltingPointKelvin()) {
                throw new IllegalArgumentException("Invalid element values: " + material.modernId());
            }
            if (material.rgba().size() != 4
                    || material.rgba().stream().anyMatch(channel -> channel < 0 || channel > 255)) {
                throw new IllegalArgumentException("Invalid RGBA: " + material.modernId());
            }
            if (!ALLOWED_TAGS.containsAll(material.tags())
                    || !material.tags().containsAll(Set.of("METAL", "DUST_FORMS", "INGOT_FORMS"))) {
                throw new IllegalArgumentException("Invalid/incomplete material tags: " + material.modernId());
            }
            if (!ALLOWED_EXTRA_TAGS.containsAll(material.extraTags())
                    || !java.util.Collections.disjoint(material.tags(), material.extraTags())) {
                throw new IllegalArgumentException(
                    "Invalid extra tags: " + material.modernId() + " " + material.extraTags()
                );
            }
            if (!ALLOWED_TEXTURE_SETS.contains(material.textureSet())) {
                throw new IllegalArgumentException("Invalid texture set: " + material.textureSet());
            }
            if (material.enUs().isBlank() || material.zhCn().isBlank()
                    || material.legacyTranslationStem().isBlank()) {
                throw new IllegalArgumentException("Missing reviewed names: " + material.modernId());
            }
        }

        Set<String> oreProfileMaterials = new HashSet<>();
        for (OreProfileDef profile : batch.oreProfiles()) {
            requireInventoryKey(profile.sourceEntryKey(), "materials/", inventoryKeys);
            if (!ID.matcher(profile.material()).matches()
                    || !oreProfileMaterials.add(profile.material())) {
                throw new IllegalArgumentException(
                    "Duplicate ore-processing profile material: " + profile.material()
                );
            }
            validateOreTarget(profile.material(), "crushing", profile.crushingTarget());
            validateOreTarget(profile.material(), "pulver", profile.pulverTarget());
            if (profile.oreMultiplier() <= 0 || profile.oreProcessingMultiplier() <= 0) {
                throw new IllegalArgumentException(
                    "Ore-processing profile requires positive multipliers: " + profile.material()
                );
            }
            if (profile.toolQuality() < 0) {
                throw new IllegalArgumentException(
                    "Ore-processing profile tool quality must not be negative: "
                        + profile.material()
                );
            }
            Set<String> byproducts = new HashSet<>();
            for (String byproduct : profile.byproducts()) {
                if (!ID.matcher(byproduct).matches() || byproduct.equals(profile.material())
                        || !byproducts.add(byproduct)) {
                    throw new IllegalArgumentException(
                        "Invalid ore-processing byproduct for " + profile.material()
                            + ": " + byproduct
                    );
                }
            }
            for (String wash : profile.specialWashes()) {
                if (!ALLOWED_ORE_PROCESSING_WASHES.contains(wash)) {
                    throw new IllegalArgumentException(
                        "Unknown ore-processing wash for " + profile.material() + ": " + wash
                    );
                }
            }
            if (profile.legacyProvenance().isEmpty()
                    || !profile.legacyProvenance().keySet().containsAll(
                        Set.of("reviewBasis", "legacyFile", "legacyLines", "registrationSite"))
                    || profile.legacyProvenance().values().stream().anyMatch(String::isBlank)
                    || !profile.legacyProvenance().get("legacyFile")
                        .startsWith("legacy-reference/")) {
                throw new IllegalArgumentException(
                    "Reviewed ore-processing profile lacks legacy provenance: "
                        + profile.material()
                );
            }
        }

        Set<String> recipeIds = new HashSet<>();
        for (RecipeDef recipe : batch.recipes()) {
            requireInventoryKey(recipe.sourceEntryKey(), "recipes/", inventoryKeys);
            if (!ID.matcher(recipe.modernId()).matches() || !recipeIds.add(recipe.modernId())) {
                throw new IllegalArgumentException("Invalid/duplicate recipe ID: " + recipe.modernId());
            }
            if (!recipe.recipeMap().equals("crusher") || recipe.outputs().isEmpty()
                    || recipe.durationTicks() <= 0 || recipe.kineticUnitsPerTick() <= 0) {
                throw new IllegalArgumentException("Unsupported reviewed recipe: " + recipe.modernId());
            }
            validateStack(recipe.input(), generalizedMaterials);
            recipe.outputs().forEach(stack -> validateStack(stack, generalizedMaterials));
            if (recipe.outputChances().size() != recipe.outputs().size()) {
                throw new IllegalArgumentException(
                    "Reviewed recipe chance count must match output count: " + recipe.modernId()
                );
            }
            for (int chance : recipe.outputChances()) {
                if (chance < 0 || chance > 10_000) {
                    throw new IllegalArgumentException(
                        "Reviewed recipe chance must be within [0, 10000]: "
                            + recipe.modernId()
                    );
                }
            }
        }

        Set<String> fluidRecipeIds = new HashSet<>();
        for (FluidRecipeDef recipe : batch.fluidRecipes()) {
            requireInventoryKey(recipe.sourceEntryKey(), "recipes/", inventoryKeys);
            if (!ID.matcher(recipe.modernId()).matches() || !fluidRecipeIds.add(recipe.modernId())) {
                throw new IllegalArgumentException(
                    "Invalid/duplicate fluid recipe ID: " + recipe.modernId()
                );
            }
        }

        Set<String> generalizedIds = new HashSet<>();
        for (GeneralizedRecipeDef recipe : batch.generalizedRecipes()) {
            requireInventoryKey(recipe.sourceEntryKey(), "recipes/", inventoryKeys);
            if (!ID.matcher(recipe.modernId()).matches() || !generalizedIds.add(recipe.modernId())) {
                throw new IllegalArgumentException(
                    "Invalid/duplicate generalized recipe ID: " + recipe.modernId()
                );
            }
        }

        Set<String> fuelEntryIds = new HashSet<>();
        for (FuelEntryDef entry : batch.fuelEntries()) {
            requireInventoryKey(entry.sourceEntryKey(), "recipes/", inventoryKeys);
            if (!ID.matcher(entry.modernId()).matches() || !fuelEntryIds.add(entry.modernId())) {
                throw new IllegalArgumentException(
                    "Invalid/duplicate fuel entry ID: " + entry.modernId()
                );
            }
        }
    }

    private static void validateOreTarget(String material, String kind, TargetDef target) {
        if (!ID.matcher(target.material()).matches()
                || target.numerator() <= 0 || target.denominator() <= 0) {
            throw new IllegalArgumentException(
                "Invalid ore-processing " + kind + " target for " + material
            );
        }
        long units = Math.multiplyExact(648_648_000L, target.numerator());
        if (units % target.denominator() != 0) {
            throw new IllegalArgumentException(
                "Inexact ore-processing " + kind + " target for " + material
            );
        }
    }

    private static void validateGeneralizedRecipe(
        GeneralizedRecipeDef recipe, Set<String> materials
    ) {
        if (recipe.legacyProvenance().isEmpty()
                || !recipe.legacyProvenance().keySet().containsAll(
                    Set.of("reviewBasis", "legacyFile", "legacyLines", "registrationSite"))
                || recipe.legacyProvenance().values().stream().anyMatch(String::isBlank)
                || !recipe.legacyProvenance().get("legacyFile").startsWith("legacy-reference/")) {
            throw new IllegalArgumentException(
                "Reviewed generalized recipe lacks legacy provenance: " + recipe.modernId()
            );
        }
        if (!ALLOWED_GENERALIZED_RECIPE_MAPS.contains(recipe.recipeMap())) {
            throw new IllegalArgumentException(
                "Unsupported generalized recipe map: " + recipe.recipeMap()
            );
        }
        if (!ALLOWED_FLUID_RECIPE_ENERGY_TYPES.contains(recipe.energyType())) {
            throw new IllegalArgumentException(
                "Unsupported generalized recipe energy type: " + recipe.energyType()
            );
        }
        if (recipe.energyUnitsPerTick() < 0 || recipe.durationTicks() <= 0) {
            throw new IllegalArgumentException(
                "Generalized recipe energy must be non-negative and duration positive: "
                    + recipe.modernId()
            );
        }
        if (recipe.itemInputs().isEmpty() || recipe.itemInputs().getFirst().count() <= 0) {
            throw new IllegalArgumentException(
                "Generalized recipe requires a consumed primary item input: " + recipe.modernId()
            );
        }
        Set<String> inputVariants = new HashSet<>();
        for (StackDef input : recipe.itemInputs()) {
            if (!inputVariants.add(input.material() + "/" + input.form())) {
                throw new IllegalArgumentException(
                    "Duplicate generalized item input variant: " + recipe.modernId()
                );
            }
            if (input.count() < 0) {
                throw new IllegalArgumentException(
                    "Generalized item input count must not be negative: " + recipe.modernId()
                );
            }
        }
        if (recipe.outputs().isEmpty() && recipe.fluidOutputs().isEmpty()) {
            throw new IllegalArgumentException(
                "Generalized recipe must declare item or fluid outputs: " + recipe.modernId()
            );
        }
        if (recipe.outputChances().size() != recipe.outputs().size()) {
            throw new IllegalArgumentException(
                "Generalized recipe chance count must match output count: " + recipe.modernId()
            );
        }
        for (int chance : recipe.outputChances()) {
            if (chance < 0 || chance > 10_000) {
                throw new IllegalArgumentException(
                    "Generalized recipe chance out of basis-point range: " + recipe.modernId()
                );
            }
        }
        validateFluidVolumes(recipe.fluidInputs(), recipe.modernId(), false);
        validateFluidVolumes(recipe.fluidOutputs(), recipe.modernId(), false);
        if (recipe.fluidInputs().isEmpty() && recipe.fluidOutputs().isEmpty()) {
            throw new IllegalArgumentException(
                "Generalized recipe must declare at least one fluid side: " + recipe.modernId()
            );
        }
        for (StackDef input : recipe.itemInputs()) {
            validateGeneralizedStack(input, materials, recipe.modernId());
        }
        recipe.outputs().forEach(output ->
            validateGeneralizedStack(output, materials, recipe.modernId()));
    }

    private static void validateGeneralizedStack(
        StackDef stack, Set<String> materials, String modernId
    ) {
        if (!materials.contains(stack.material()) || stack.count() <= 0
                || !ALLOWED_GENERALIZED_FORMS.contains(stack.form())) {
            throw new IllegalArgumentException(
                "Invalid generalized recipe stack in " + modernId + ": " + stack
            );
        }
    }

    private static void validateFluidRecipe(FluidRecipeDef recipe) {
        if (recipe.legacyProvenance().isEmpty()
                || !recipe.legacyProvenance().keySet().containsAll(
                    Set.of("reviewBasis", "legacyFile", "legacyLines", "registrationSite"))
                || recipe.legacyProvenance().values().stream().anyMatch(String::isBlank)
                || !recipe.legacyProvenance().get("legacyFile").startsWith("legacy-reference/")) {
            throw new IllegalArgumentException(
                "Reviewed fluid recipe lacks legacy provenance: " + recipe.modernId()
            );
        }
        if (!ALLOWED_FLUID_RECIPE_MAPS.contains(recipe.recipeMap())) {
            throw new IllegalArgumentException(
                "Unsupported fluid recipe map: " + recipe.recipeMap()
            );
        }
        if (!ALLOWED_FLUID_RECIPE_ENERGY_TYPES.contains(recipe.energyType())) {
            throw new IllegalArgumentException(
                "Unsupported fluid recipe energy type: " + recipe.energyType()
            );
        }
        if (recipe.selector() < 0 || recipe.durationTicks() <= 0
                || recipe.energyUnitsPerTick() <= 0) {
            throw new IllegalArgumentException(
                "Fluid recipe selector/duration/energy must be positive: " + recipe.modernId()
            );
        }
        if (recipe.fluidInputs().isEmpty() || (recipe.fluidOutputs().isEmpty() && recipe.safeItemOutputs().isEmpty())) {
            throw new IllegalArgumentException(
                "Fluid recipe must declare input and output fluids: " + recipe.modernId()
            );
        }
        validateFluidVolumes(recipe.fluidInputs(), recipe.modernId(), false);
        validateFluidVolumes(recipe.fluidOutputs(), recipe.modernId(), false);
    }

    /**
     * P12-F06: a reviewed fuel row must carry the signed legacy rate semantics
     * (negative = net generation), a positive burn duration, at least one
     * input, and legacy provenance. Outputs stay optional: several fuel maps
     * (Hot) have rows whose only by-product is the input carrier itself, and
     * the legacy aNeedsOutputs check operates on the runtime row, which the
     * reviewed batch mirrors honestly.
     */
    private static void validateFuelEntry(FuelEntryDef entry) {
        if (entry.legacyProvenance().isEmpty()
                || !entry.legacyProvenance().keySet().containsAll(
                    Set.of("reviewBasis", "legacyFile", "legacyLines", "registrationSite"))
                || entry.legacyProvenance().values().stream().anyMatch(String::isBlank)
                || !entry.legacyProvenance().get("legacyFile").startsWith("legacy-reference/")) {
            throw new IllegalArgumentException(
                "Reviewed fuel entry lacks legacy provenance: " + entry.modernId()
            );
        }
        if (!ALLOWED_FUEL_MAPS.contains(entry.fuelMap())) {
            throw new IllegalArgumentException(
                "Unsupported fuel map: " + entry.fuelMap() + " in " + entry.modernId()
            );
        }
        if (entry.burnRatePerTick() >= 0) {
            throw new IllegalArgumentException(
                "Fuel rate is generation semantics and must be negative: " + entry.modernId()
            );
        }
        if (entry.burnDurationTicks() <= 0) {
            throw new IllegalArgumentException(
                "Fuel burn duration must be positive: " + entry.modernId()
            );
        }
        boolean hasFluidInput = entry.safeInputFluid() != null;
        boolean hasMaterialInput = !entry.safeInputMaterial().isEmpty();
        if (!hasFluidInput && !hasMaterialInput) {
            throw new IllegalArgumentException(
                "Fuel entry needs a fluid or material-form input: " + entry.modernId()
            );
        }
        if (hasMaterialInput != !entry.safeInputForm().isEmpty()) {
            throw new IllegalArgumentException(
                "Fuel entry material and form inputs must come in pairs: " + entry.modernId()
            );
        }
        if (hasFluidInput) {
            validateFluidVolumes(List.of(entry.safeInputFluid()), entry.modernId(), true);
        }
        if (entry.safeFluidOutputs().size() > 2 || entry.safeItemOutputs().size() > 2) {
            throw new IllegalArgumentException(
                "Fuel entry exceeds the two-output fluidized-bed shape: " + entry.modernId()
            );
        }
        validateFluidVolumes(entry.safeFluidOutputs(), entry.modernId(), true);
    }

    private static void validateFluidVolumes(List<FluidVolumeDef> volumes, String modernId,
            boolean fuelLane) {
        Set<String> seen = new HashSet<>();
        for (FluidVolumeDef volume : volumes) {
            // Native identities: minecraft:water is allowed on every lane
            // (pre-existing rule); P12-F06 additionally allows minecraft:lava
            // on the fuel lane only (FM.Hot lava row, Loader_Fuels L192).
            String nativeSuffix = volume.fluid().startsWith("minecraft:")
                ? volume.fluid().substring("minecraft:".length()) : null;
            boolean allowedNative = nativeSuffix != null
                && ("water".equals(nativeSuffix)
                    || (fuelLane && "lava".equals(nativeSuffix)));
            if (!FLUID_ID.matcher(volume.fluid()).matches() && !allowedNative) {
                throw new IllegalArgumentException(
                    "Fluid id must be a gt6modern identity or an allowed native identity: "
                        + volume.fluid()
                );
            }
            if (volume.amountMb() <= 0) {
                throw new IllegalArgumentException(
                    "Fluid amount must be positive: " + modernId + " " + volume.fluid()
                );
            }
            if (!seen.add(volume.fluid())) {
                throw new IllegalArgumentException(
                    "Duplicate fluid identity in " + modernId + ": " + volume.fluid()
                );
            }
        }
    }

    private static void validateStack(StackDef stack, Set<String> materials) {
        if (!materials.contains(stack.material()) || stack.count() <= 0
                || !Set.of("ore", "crushed", "dust", "small_dust", "tiny_dust", "gem", "ingot", "nugget")
                    .contains(stack.form())) {
            throw new IllegalArgumentException("Invalid recipe stack: " + stack);
        }
    }

    private static void requireInventoryKey(String key, String prefix, Set<String> inventoryKeys) {
        if (!key.startsWith(prefix) || !inventoryKeys.contains(key)) {
            throw new IllegalArgumentException("Reviewed source key is absent from T120: " + key);
        }
    }

    private static Set<String> inventoryKeys(JsonObject inventory) {
        Set<String> keys = new HashSet<>();
        inventory.getAsJsonObject("categories").entrySet().forEach(category ->
            category.getValue().getAsJsonArray().forEach(entry ->
                keys.add(entry.getAsJsonObject().get("entryKey").getAsString())
            )
        );
        return keys;
    }

    private static String generateMaterialsJava(Batch batch) {
        StringBuilder source = new StringBuilder("""
            // SPDX-License-Identifier: AGPL-3.0-or-later
            // Generated by ReviewedContentGenerator from approved migration/reviewed batches.
            package org.gt6modern.core.material;

            import java.util.List;
            import java.util.Set;

            public final class GeneratedBulkMaterials {
                private GeneratedBulkMaterials() {
                }

                public static List<Material> values() {
                    return List.of(
            """);
        for (int index = 0; index < batch.materials().size(); index++) {
            MaterialDef material = batch.materials().get(index);
            source.append("            Material.element(\n")
                .append("                MaterialId.gt6Modern(\"").append(material.modernId()).append("\"),\n")
                .append("                new ElementStats(\"").append(material.symbol()).append("\", ")
                .append(material.protons()).append(", ").append(material.neutrons()).append("),\n")
                .append("                new ThermalProperties(").append(material.meltingPointKelvin())
                .append(", ").append(material.boilingPointKelvin()).append("),\n")
                .append("                new RgbaColor(").append(joinIntegers(material.rgba())).append("),\n")
                .append("                Set.of(")
                .append(java.util.stream.Stream.concat(
                        material.tags().stream(), material.extraTags().stream())
                    .map(tag -> "MaterialTags." + tag)
                    .sorted().reduce((left, right) -> left + ", " + right).orElseThrow())
                .append(")\n            )")
                .append(index + 1 == batch.materials().size() ? "\n" : ",\n");
        }
        source.append("""
                    );
                }
            }
            """);
        return source.toString();
    }

    private static String generateRecipesJava(Batch batch) {
        StringBuilder source = new StringBuilder("""
            // SPDX-License-Identifier: AGPL-3.0-or-later
            // Generated by ReviewedContentGenerator from approved migration/reviewed batches.
            package org.gt6modern.core.recipe.generated;

            import java.util.List;
            import org.gt6modern.core.form.MaterialFormId;
            import org.gt6modern.core.form.MaterialFormRegistry;
            import org.gt6modern.core.form.MaterialFormStack;
            import org.gt6modern.core.form.MaterialFormVariant;
            import org.gt6modern.core.form.StarterMaterialForms;
            import org.gt6modern.core.material.MaterialId;
            import org.gt6modern.core.material.MaterialRegistry;
            import org.gt6modern.core.material.StarterMaterials;
            import org.gt6modern.core.energy.StarterEnergyTypes;
            import org.gt6modern.core.recipe.EnergyRequirement;
            import org.gt6modern.core.recipe.ProcessingRecipe;
            import org.gt6modern.core.recipe.RecipeFlags;
            import org.gt6modern.core.recipe.RecipeId;
            import org.gt6modern.core.recipe.RecipeItemInput;
            import org.gt6modern.core.recipe.StarterRecipeMaps;

            public final class GeneratedReviewedProcessingRecipes {
                private GeneratedReviewedProcessingRecipes() {
                }

                public static List<ProcessingRecipe> all() {
                    MaterialRegistry materials = StarterMaterials.createRegistry();
                    MaterialFormRegistry forms = StarterMaterialForms.createRegistry();
                    return List.of(
            """);
        for (int index = 0; index < batch.recipes().size(); index++) {
            RecipeDef recipe = batch.recipes().get(index);
            source.append("            ProcessingRecipe.generalized(\n")
                .append("                RecipeId.gt6Modern(\"").append(recipe.modernId()).append("\"),\n")
                .append("                StarterRecipeMaps.CRUSHER,\n")
                .append("                List.of(RecipeItemInput.of(")
                .append(stackJava(recipe.input())).append(")),\n")
                .append("                List.of(")
                .append(recipe.outputs().stream().map(ReviewedContentGenerator::stackJava)
                    .reduce((left, right) -> left + ", " + right).orElseThrow())
                .append("),\n")
                .append("                List.of(")
                .append(chancesJava(recipe.outputChances())).append("),\n")
                .append("                List.of(),\n")
                .append("                List.of(),\n")
                .append("                ").append(recipe.durationTicks()).append(",\n")
                .append("                new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, ")
                .append(recipe.kineticUnitsPerTick()).append("),\n")
                .append("                ProcessingRecipe.NO_SPECIAL_VALUE,\n")
                .append("                RecipeFlags.LEGACY_DEFAULTS\n            )")
                .append(index + 1 == batch.recipes().size() ? "\n" : ",\n");
        }
        source.append("""
                    );
                }

                private static MaterialFormStack stack(
                    MaterialRegistry materials,
                    MaterialFormRegistry forms,
                    String material,
                    String form,
                    long count
                ) {
                    return new MaterialFormStack(
                        new MaterialFormVariant(
                            materials.require(MaterialId.gt6Modern(material)),
                            forms.require(MaterialFormId.gt6Modern(form))
                        ),
                        count
                    );
                }
            }
            """);
        return source.toString();
    }

    private static String generateOreProcessingProfilesJava(Batch batch) {
        StringBuilder source = new StringBuilder("""
            // SPDX-License-Identifier: AGPL-3.0-or-later
            // Generated by ReviewedContentGenerator from approved migration/reviewed batches.
            package org.gt6modern.core.recipe.ore.generated;

            import java.util.List;
            import java.util.Map;
            import java.util.Set;
            import org.gt6modern.core.material.MaterialAmount;
            import org.gt6modern.core.material.MaterialId;
            import org.gt6modern.core.recipe.ore.OreProcessingProfile;
            import org.gt6modern.core.recipe.ore.OreProcessingWash;

            public final class GeneratedReviewedOreProcessingProfiles {
                private GeneratedReviewedOreProcessingProfiles() {
                }

                public static List<OreProcessingProfile> all() {
                    return List.of(
            """);
        for (int index = 0; index < batch.oreProfiles().size(); index++) {
            OreProfileDef profile = batch.oreProfiles().get(index);
            source.append("            new OreProcessingProfile(\n")
                .append("                MaterialId.gt6Modern(\"")
                .append(profile.material()).append("\"),\n")
                .append(targetJava(profile.crushingTarget()))
                .append(",\n")
                .append(targetJava(profile.pulverTarget()))
                .append(",\n")
                .append("                ").append(profile.oreMultiplier()).append(",\n")
                .append("                ").append(profile.oreProcessingMultiplier()).append(",\n")
                .append("                ").append(profile.toolQuality()).append(",\n")
                .append("                List.of(")
                .append(profile.byproducts().stream()
                    .map(material -> "MaterialId.gt6Modern(\"" + material + "\")")
                    .reduce((left, right) -> left + ", " + right).orElse(""))
                .append("),\n")
                .append("                Set.of(")
                .append(profile.specialWashes().stream().sorted()
                    .map(wash -> "OreProcessingWash." + wash)
                    .reduce((left, right) -> left + ", " + right).orElse(""))
                .append("),\n")
                .append("                \"").append(javaString(profile.sourceEntryKey()))
                .append("\",\n")
                .append("                Map.ofEntries(\n")
                .append(profile.legacyProvenance().entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .map(entry -> "                    Map.entry(\""
                        + javaString(entry.getKey()) + "\", \""
                        + javaString(entry.getValue()) + "\")")
                    .reduce((left, right) -> left + ",\n" + right).orElseThrow())
                .append("\n                )\n")
                .append("            )")
                .append(index + 1 == batch.oreProfiles().size() ? "\n" : ",\n");
        }
        source.append("""
                    );
                }
            }
            """);
        return source.toString();
    }

    private static String targetJava(TargetDef target) {
        return "                MaterialId.gt6Modern(\"" + target.material() + "\"),\n"
            + "                MaterialAmount.ofWholeFraction(" + target.numerator() + ", "
            + target.denominator() + ")";
    }

    private static String stackJava(StackDef stack) {
        return "stack(materials, forms, \"" + stack.material() + "\", \""
            + stack.form() + "\", " + stack.count() + ")";
    }

    private static String generateFluidRecipesJava(Batch batch) {
        StringBuilder source = new StringBuilder("""
            // SPDX-License-Identifier: AGPL-3.0-or-later
            // Generated by ReviewedContentGenerator from approved migration/reviewed batches.
            package org.gt6modern.core.recipe.generated;

            import java.util.List;
            import org.gt6modern.core.energy.StarterEnergyTypes;
            import org.gt6modern.core.fluid.FluidId;
            import org.gt6modern.core.form.MaterialFormId;
            import org.gt6modern.core.form.MaterialFormRegistry;
            import org.gt6modern.core.form.MaterialFormStack;
            import org.gt6modern.core.form.MaterialFormVariant;
            import org.gt6modern.core.form.StarterMaterialForms;
            import org.gt6modern.core.material.MaterialId;
            import org.gt6modern.core.material.MaterialRegistry;
            import org.gt6modern.core.material.StarterMaterials;
            import org.gt6modern.core.fluid.FluidVolume;
            import org.gt6modern.core.recipe.EnergyRequirement;
            import org.gt6modern.core.recipe.FluidProcessingRecipe;
            import org.gt6modern.core.recipe.RecipeId;
            import org.gt6modern.core.recipe.StarterRecipeMaps;

            public final class GeneratedReviewedFluidProcessingRecipes {
                private GeneratedReviewedFluidProcessingRecipes() {
                }

                public static List<FluidProcessingRecipe> all() {
                    MaterialRegistry materials = StarterMaterials.createRegistry();
                    MaterialFormRegistry forms = StarterMaterialForms.createRegistry();
                    return List.of(
            """);
        for (int index = 0; index < batch.fluidRecipes().size(); index++) {
            FluidRecipeDef recipe = batch.fluidRecipes().get(index);
            source.append("            new FluidProcessingRecipe(\n")
                .append("                RecipeId.gt6Modern(\"").append(recipe.modernId()).append("\"),\n")
                .append("                StarterRecipeMaps.").append(recipeMapConstant(recipe.recipeMap())).append(",\n")
                .append("                ").append(recipe.selector()).append(",\n")
                .append("                ").append(fluidVolumesJava(recipe.fluidInputs())).append(",\n")
                .append("                ").append(fluidVolumesJava(recipe.fluidOutputs())).append(",\n")
                .append("                List.of(").append(stacksJava(recipe.safeItemOutputs())).append("),\n")
                .append("                List.of(").append(chancesJava(recipe.safeItemOutputChances())).append("),\n")
                .append("                ").append(recipe.durationTicks()).append(",\n")
                .append("                new EnergyRequirement(StarterEnergyTypes.")
                .append(fluidEnergyTypeConstant(recipe.energyType())).append(", ")
                .append(recipe.energyUnitsPerTick()).append(")\n")
                .append("            )")
                .append(index + 1 == batch.fluidRecipes().size() ? "\n" : ",\n");
        }
        source.append("""
                    );
                }

                private static MaterialFormStack stack(
                    MaterialRegistry materials,
                    MaterialFormRegistry forms,
                    String material,
                    String form,
                    long count
                ) {
                    return new MaterialFormStack(
                        new MaterialFormVariant(
                            materials.require(MaterialId.gt6Modern(material)),
                            forms.require(MaterialFormId.gt6Modern(form))
                        ),
                        count
                    );
                }
            }
            """);
        return source.toString();
    }

    private static String generateGeneralizedRecipesJava(Batch batch) {
        if (batch.generalizedRecipes().isEmpty()) {
            return """
                // SPDX-License-Identifier: AGPL-3.0-or-later
                // Generated by ReviewedContentGenerator from approved migration/reviewed batches.
                package org.gt6modern.core.recipe.generated;

                import java.util.List;
                import org.gt6modern.core.recipe.ProcessingRecipe;

                public final class GeneratedReviewedGeneralizedRecipes {
                    private GeneratedReviewedGeneralizedRecipes() {
                    }

                    public static List<ProcessingRecipe> all() {
                        return List.of();
                    }
                }
                """;
        }
        StringBuilder source = new StringBuilder("""
            // SPDX-License-Identifier: AGPL-3.0-or-later
            // Generated by ReviewedContentGenerator from approved migration/reviewed batches.
            package org.gt6modern.core.recipe.generated;

            import java.util.List;
            import org.gt6modern.core.energy.StarterEnergyTypes;
            import org.gt6modern.core.fluid.FluidId;
            import org.gt6modern.core.fluid.FluidVolume;
            import org.gt6modern.core.form.MaterialFormId;
            import org.gt6modern.core.form.MaterialFormRegistry;
            import org.gt6modern.core.form.MaterialFormStack;
            import org.gt6modern.core.form.MaterialFormVariant;
            import org.gt6modern.core.form.StarterMaterialForms;
            import org.gt6modern.core.material.MaterialId;
            import org.gt6modern.core.material.MaterialRegistry;
            import org.gt6modern.core.material.StarterMaterials;
            import org.gt6modern.core.recipe.EnergyRequirement;
            import org.gt6modern.core.recipe.ProcessingRecipe;
            import org.gt6modern.core.recipe.RecipeFlags;
            import org.gt6modern.core.recipe.RecipeId;
            import org.gt6modern.core.recipe.RecipeItemInput;
            import org.gt6modern.core.recipe.StarterRecipeMaps;

            public final class GeneratedReviewedGeneralizedRecipes {
                private GeneratedReviewedGeneralizedRecipes() {
                }

                public static List<ProcessingRecipe> all() {
                    MaterialRegistry materials = StarterMaterials.createRegistry();
                    MaterialFormRegistry forms = StarterMaterialForms.createRegistry();
                    return List.of(
            """);
        for (int index = 0; index < batch.generalizedRecipes().size(); index++) {
            GeneralizedRecipeDef recipe = batch.generalizedRecipes().get(index);
            source.append("            ProcessingRecipe.generalized(\n")
                .append("                RecipeId.gt6Modern(\"").append(recipe.modernId()).append("\"),\n")
                .append("                StarterRecipeMaps.").append(recipeMapConstant(recipe.recipeMap())).append(",\n")
                .append("                List.of(").append(itemInputsJava(recipe)).append("),\n")
                .append("                List.of(").append(stacksJava(recipe.outputs())).append("),\n")
                .append("                List.of(").append(chancesJava(recipe.outputChances())).append("),\n")
                .append("                ").append(fluidVolumesJava(recipe.fluidInputs())).append(",\n")
                .append("                ").append(fluidVolumesJava(recipe.fluidOutputs())).append(",\n")
                .append("                ").append(recipe.durationTicks()).append(",\n")
                .append("                new EnergyRequirement(StarterEnergyTypes.")
                .append(recipe.energyType().toUpperCase(Locale.ROOT)).append(", ")
                .append(recipe.energyUnitsPerTick()).append("),\n")
                .append("                0,\n")
                .append("                RecipeFlags.LEGACY_DEFAULTS\n")
                .append("            )")
                .append(index + 1 == batch.generalizedRecipes().size() ? "\n" : ",\n");
        }
        source.append("""
                    );
                }

                private static RecipeItemInput input(
                    MaterialRegistry materials,
                    MaterialFormRegistry forms,
                    String material,
                    String form,
                    long count
                ) {
                    return new RecipeItemInput(
                        new MaterialFormVariant(
                            materials.require(MaterialId.gt6Modern(material)),
                            forms.require(MaterialFormId.gt6Modern(form))
                        ),
                        count
                    );
                }

                private static MaterialFormStack stack(
                    MaterialRegistry materials,
                    MaterialFormRegistry forms,
                    String material,
                    String form,
                    long count
                ) {
                    return new MaterialFormStack(
                        new MaterialFormVariant(
                            materials.require(MaterialId.gt6Modern(material)),
                            forms.require(MaterialFormId.gt6Modern(form))
                        ),
                        count
                    );
                }
            }
            """);
        return source.toString();
    }

    private static java.util.List<StackDef> stacks(com.google.gson.JsonArray array) {
        java.util.List<StackDef> stacks = new java.util.ArrayList<>();
        if (array != null) {
            for (com.google.gson.JsonElement element : array) {
                com.google.gson.JsonObject object = element.getAsJsonObject();
                stacks.add(new StackDef(
                    string(object, "material"),
                    string(object, "form"),
                    number(object, "count")
                ));
            }
        }
        return stacks;
    }    private static java.util.List<Integer> chances(com.google.gson.JsonArray array) {        java.util.List<Integer> chances = new java.util.ArrayList<>();        if (array != null) {            for (com.google.gson.JsonElement element : array) {                chances.add(element.getAsInt());            }        }        return chances;    }    private static String itemInputsJava(GeneralizedRecipeDef recipe) {
        return recipe.itemInputs().stream()
            .map(input -> "input(materials, forms, \"" + input.material() + "\", \""
                + input.form() + "\", " + input.count() + ")")
            .reduce((left, right) -> left + ", " + right).orElseThrow();
    }

    private static String stacksJava(List<StackDef> stacks) {
        return stacks.stream()
            .map(stack -> "stack(materials, forms, \"" + stack.material() + "\", \""
                + stack.form() + "\", " + stack.count() + ")")
            .reduce((left, right) -> left + ", " + right).orElse("");
    }

    private static String chancesJava(List<Integer> chances) {
        return chances.stream().map(String::valueOf)
            .reduce((left, right) -> left + ", " + right).orElse("");
    }

    /**
     * P12-F06: emits the reviewed fuel rows as one static list per fuel map.
     * The furnace map is intentionally absent (runtime-derived in legacy);
     * {@code plasma} and {@code magic} carry no reviewed rows yet and still
     * get empty lists so the core registry can bind all nine maps uniformly.
     */
    private static String generateFuelEntriesJava(Batch batch) {
        StringBuilder source = new StringBuilder("""
            // SPDX-License-Identifier: AGPL-3.0-or-later
            // Generated by ReviewedContentGenerator from approved migration/reviewed batches.
            package org.gt6modern.core.fuel.generated;

            import java.util.List;
            import org.gt6modern.core.fluid.FluidId;
            import org.gt6modern.core.fluid.FluidVolume;
            import org.gt6modern.core.fuel.FuelEntry;
            import org.gt6modern.core.fuel.FuelMapId;
            import org.gt6modern.core.registry.NamespacedId;

            public final class GeneratedReviewedFuelEntries {
                private GeneratedReviewedFuelEntries() {
                }

                public static List<FuelEntry> fluidBed() {
                    return List.of(
            """);
        appendFuelEntries(source, batch, "fluid_bed");
        source.append("""
                );
                }

                public static List<FuelEntry> burn() {
                    return List.of(
            """);
        appendFuelEntries(source, batch, "burn");
        source.append("""
                );
                }

                public static List<FuelEntry> gas() {
                    return List.of(
            """);
        appendFuelEntries(source, batch, "gas");
        source.append("""
                );
                }

                public static List<FuelEntry> hot() {
                    return List.of(
            """);
        appendFuelEntries(source, batch, "hot");
        source.append("""
                );
                }

                public static List<FuelEntry> engine() {
                    return List.of(
            """);
        appendFuelEntries(source, batch, "engine");
        source.append("""
                );
                }

                public static List<FuelEntry> turbine() {
                    return List.of(
            """);
        appendFuelEntries(source, batch, "turbine");
        source.append("""
                );
                }

                public static List<FuelEntry> plasma() {
                    return List.of();
                }

                public static List<FuelEntry> magic() {
                    return List.of();
                }
            }
            """);
        return source.toString();
    }

    private static void appendFuelEntries(StringBuilder source, Batch batch, String fuelMap) {
        List<FuelEntryDef> entries = batch.fuelEntries().stream()
            .filter(entry -> entry.fuelMap().equals(fuelMap)).toList();
        for (int index = 0; index < entries.size(); index++) {
            FuelEntryDef entry = entries.get(index);
            source.append("            new FuelEntry(\n")
                .append("                FuelMapId.").append(recipeMapConstant(fuelMap)).append(",\n")
                .append("                null,\n");
            if (entry.safeInputMaterial().isEmpty()) {
                source.append("                null,\n                null,\n");
            } else {
                source.append("                NamespacedId.parse(\"").append(entry.safeInputMaterial()).append("\"),\n")
                    .append("                \"").append(entry.safeInputForm()).append("\",\n");
            }
            if (entry.safeInputFluid() != null) {
                source.append("                new FluidVolume(FluidId.parse(\"")
                    .append(entry.safeInputFluid().fluid()).append("\"), ")
                    .append(entry.safeInputFluid().amountMb()).append("),\n");
            } else {
                source.append("                null,\n");
            }
            source.append("                ").append(entry.burnRatePerTick()).append(",\n")
                .append("                ").append(entry.burnDurationTicks()).append(",\n")
                .append("                ").append(fluidVolumesJava(entry.safeFluidOutputs())).append(",\n")
                .append("                List.of(").append(itemYieldsJava(entry.safeItemOutputs())).append(")\n")
                .append("            )")
                .append(index + 1 == entries.size() ? "\n" : ",\n");
        }
    }

    private static String itemYieldsJava(List<StackDef> outputs) {
        return outputs.stream()
            .map(stack -> "new FuelEntry.ItemYield(NamespacedId.parse(\""
                + stack.material() + "\"), \"" + stack.form() + "\", " + stack.count() + ")")
            .reduce((left, right) -> left + ", " + right).orElse("");
    }

    private static String recipeMapConstant(String recipeMap) {
        String constant = recipeMap.toUpperCase(Locale.ROOT);
        if (!constant.matches("[A-Z0-9_]+")) {
            throw new IllegalArgumentException("Malformed recipe map id: " + recipeMap);
        }
        return constant;
    }

    private static String fluidEnergyTypeConstant(String energyType) {
        return switch (energyType) {
            case "electricity" -> "ELECTRICITY";
            case "heat" -> "HEAT";
            case "kinetic_rotation" -> "KINETIC_ROTATION";
            default -> throw new IllegalArgumentException(
                "Unsupported fluid recipe energy type: " + energyType
            );
        };
    }

    private static String fluidVolumesJava(List<FluidVolumeDef> volumes) {
        if (volumes.isEmpty()) {
            // T127G/D087: generalized recipes may declare only one fluid side
            // (e.g. CokeOven rows consume no fluid input).
            return "List.of()";
        }
        return "List.of(" + volumes.stream()
            .map(volume -> "new FluidVolume(FluidId.parse(\""
                + volume.fluid() + "\"), " + volume.amountMb() + ")")
            .reduce((left, right) -> left + ", " + right).orElseThrow() + ")";
    }

    private static String generatePresentationJava(Batch batch, ContentCatalog content) {
        StringBuilder source = new StringBuilder("""
            // SPDX-License-Identifier: AGPL-3.0-or-later
            // Generated by ReviewedContentGenerator from approved migration/reviewed batches.
            package org.gt6modern.neoforge.data.generated;

            import java.util.Map;
            import java.util.Optional;
            import org.gt6modern.neoforge.data.StaticMaterialTextureSet;

            public final class GeneratedBulkMaterialPresentation {
                private static final Map<String, StaticMaterialTextureSet> TEXTURE_SETS = Map.ofEntries(
            """);
        for (int index = 0; index < batch.materials().size(); index++) {
            MaterialDef material = batch.materials().get(index);
            source.append("        Map.entry(\"").append(material.modernId()).append("\", StaticMaterialTextureSet.")
                .append(material.textureSet()).append(")")
                .append(index + 1 == batch.materials().size() ? "\n" : ",\n");
        }
        source.append("""
                );
                private static final Map<String, String> EN_US = Map.ofEntries(
            """);
        appendTranslationEntries(source, content.entries(), true);
        source.append("""
                );
                private static final Map<String, String> ZH_CN = Map.ofEntries(
            """);
        appendTranslationEntries(source, content.entries(), false);
        source.append("""
                );

                private GeneratedBulkMaterialPresentation() {
                }

                public static Map<String, StaticMaterialTextureSet> textureSets() {
                    return TEXTURE_SETS;
                }

                public static Optional<String> translation(String locale, String key) {
                    return Optional.ofNullable(switch (locale) {
                        case "en_us" -> EN_US.get(key);
                        case "zh_cn" -> ZH_CN.get(key);
                        default -> null;
                    });
                }
            }
            """);
        return source.toString();
    }

    private static void appendTranslationEntries(
        StringBuilder source,
        List<ContentEntry> entries,
        boolean english
    ) {
        for (int index = 0; index < entries.size(); index++) {
            ContentEntry entry = entries.get(index);
            source.append("        Map.entry(\"").append(entry.key()).append("\", \"")
                .append(javaString(english ? entry.enUs() : entry.zhCn())).append("\")")
                .append(index + 1 == entries.size() ? "\n" : ",\n");
        }
    }

    private static JsonObject formsReport(Batch batch) {
        JsonObject report = new JsonObject();
        report.addProperty("schemaVersion", SCHEMA_VERSION);
        report.addProperty("batchId", batch.batchId());
        report.addProperty("materialCount", batch.materials().size());
        JsonArray variants = new JsonArray();
        for (MaterialDef material : batch.materials()) {
            for (String form : batch.forms().stream().sorted().toList()) {
                JsonObject variant = new JsonObject();
                variant.addProperty("material", "gt6modern:" + material.modernId());
                variant.addProperty("form", "gt6modern:" + form);
                variant.addProperty("itemId", "gt6modern:" + material.modernId() + "_" + form);
                variant.addProperty("capability", form.contains("dust") ? "DUST_FORMS" : "INGOT_FORMS");
                variants.add(variant);
            }
        }
        report.addProperty("variantCount", variants.size());
        report.add("variants", variants);
        return report;
    }

    private static ContentCatalog contentCatalog(
        Batch batch,
        Map<String, String> existingEn,
        Map<String, String> existingZh
    ) {
        List<ContentEntry> entries = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        for (MaterialDef material : batch.materials()) {
            for (String form : batch.forms()) {
                String key = "item.gt6modern." + material.modernId() + "_" + form;
                if (!keys.add(key)) {
                    throw new IllegalArgumentException("Translation key collision: " + key);
                }
                String reviewedEn = englishFormName(material.enUs(), form);
                String reviewedZh = chineseFormName(material.zhCn(), form);
                String en = existingEn.getOrDefault(key, reviewedEn);
                String zh = existingZh.getOrDefault(key, reviewedZh);
                entries.add(new ContentEntry(
                    key,
                    en,
                    zh,
                    legacyTranslationKey(material.legacyTranslationStem(), form),
                    existingEn.containsKey(key) ? "existing" : "reviewed_batch",
                    existingZh.containsKey(key) ? "existing" : "reviewed_batch"
                ));
            }
        }
        entries.sort(Comparator.comparing(ContentEntry::key));
        JsonObject catalog = new JsonObject();
        catalog.addProperty("schemaVersion", SCHEMA_VERSION);
        catalog.addProperty("batchId", batch.batchId());
        catalog.addProperty("keyCount", entries.size());
        JsonArray rows = new JsonArray();
        entries.forEach(entry -> rows.add(GSON.toJsonTree(entry)));
        catalog.add("entries", rows);
        return new ContentCatalog(entries, catalog);
    }

    private static JsonObject translationDiff(
        Batch batch,
        ContentCatalog content,
        Map<String, String> existingEn,
        Map<String, String> existingZh
    ) {
        Set<String> expected = content.entries().stream().map(ContentEntry::key)
            .collect(java.util.stream.Collectors.toCollection(TreeSet::new));
        JsonObject report = new JsonObject();
        report.addProperty("schemaVersion", SCHEMA_VERSION);
        report.addProperty("batchId", batch.batchId());
        report.add("missingEnUs", stringArray(expected.stream().filter(key -> !existingEn.containsKey(key)).toList()));
        report.add("missingZhCn", stringArray(expected.stream().filter(key -> !existingZh.containsKey(key)).toList()));
        report.add("staleEnUs", stringArray(staleBatchKeys(batch, existingEn.keySet(), expected)));
        report.add("staleZhCn", stringArray(staleBatchKeys(batch, existingZh.keySet(), expected)));
        report.addProperty(
            "preservedExistingZhCount",
            content.entries().stream().filter(entry -> entry.zhSource().equals("existing")).count()
        );
        report.addProperty("collisionCount", 0);
        return report;
    }

    private static List<String> staleBatchKeys(Batch batch, Set<String> actual, Set<String> expected) {
        Set<String> stale = new TreeSet<>();
        for (MaterialDef material : batch.materials()) {
            Set<String> ownedKeys = batch.forms().stream()
                .map(form -> "item.gt6modern." + material.modernId() + "_" + form)
                .collect(java.util.stream.Collectors.toSet());
            actual.stream().filter(key -> ownedKeys.contains(key) && !expected.contains(key))
                .forEach(stale::add);
        }
        return List.copyOf(stale);
    }

    private static JsonObject communityMapping(Batch batch, ContentCatalog content) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        root.addProperty("batchId", batch.batchId());
        root.addProperty("reviewStatus", batch.reviewStatus());
        root.addProperty("source", "TeamNED mapping extension; source values remain external");
        JsonObject mappings = new JsonObject();
        content.entries().forEach(entry -> {
            JsonArray targets = new JsonArray();
            targets.add(entry.key());
            mappings.add(entry.legacyKey(), targets);
        });
        root.add("mappings", mappings);
        return root;
    }

    private static JsonObject communityReconciliation(
        Batch batch,
        ContentCatalog content,
        JsonObject baseMappings,
        Map<String, String> existingEn,
        Map<String, String> existingZh
    ) {
        JsonObject report = new JsonObject();
        report.addProperty("schemaVersion", SCHEMA_VERSION);
        report.addProperty("batchId", batch.batchId());
        report.addProperty("communitySourceAvailable", false);
        report.addProperty(
            "communitySourceBoundary",
            "Pinned CC-BY-NC-SA source is not bundled; reviewed key remaps are generated without values"
        );
        report.add("exactMatches", new JsonArray());
        JsonArray remaps = new JsonArray();
        content.entries().forEach(entry -> {
            JsonObject remap = new JsonObject();
            remap.addProperty("legacyKey", entry.legacyKey());
            remap.addProperty("modernKey", entry.key());
            remap.addProperty("reviewStatus", batch.reviewStatus());
            remaps.add(remap);
        });
        report.add("reviewedRemaps", remaps);
        report.add("manualReviewQueue", new JsonArray());
        report.add("missingTranslations", stringArray(content.entries().stream()
            .filter(entry -> entry.enUs().isBlank() || entry.zhCn().isBlank())
            .map(ContentEntry::key).toList()));

        Set<String> canonical = new HashSet<>(existingEn.keySet());
        canonical.addAll(content.entries().stream().map(ContentEntry::key).toList());
        Set<String> staleTargets = new TreeSet<>();
        JsonObject mappings = baseMappings.getAsJsonObject("mappings");
        mappings.entrySet().forEach(mapping -> mapping.getValue().getAsJsonArray().forEach(target -> {
            if (!canonical.contains(target.getAsString())) {
                staleTargets.add(mapping.getKey() + " -> " + target.getAsString());
            }
        }));
        report.add("staleLegacyEntries", stringArray(staleTargets));

        JsonObject terminology = new JsonObject();
        terminology.addProperty("materialCount", batch.materials().size());
        terminology.addProperty("checkedKeyCount", content.entries().size());
        terminology.addProperty("issueCount", content.entries().stream().filter(entry ->
            entry.enUs().isBlank() || entry.zhCn().isBlank()).count());
        terminology.add("issues", new JsonArray());
        report.add("terminologyConsistency", terminology);
        report.addProperty("canonicalZhValuesAvailable", existingZh.size());
        return report;
    }

    private static JsonObject localizationQa(
        Batch batch,
        ContentCatalog content,
        Map<String, String> en,
        Map<String, String> zh,
        Map<String, String> additional
    ) {
        JsonObject report = new JsonObject();
        report.addProperty("schemaVersion", SCHEMA_VERSION);
        report.addProperty("batchId", batch.batchId());
        Set<String> enKeys = new TreeSet<>(en.keySet());
        Set<String> zhKeys = new TreeSet<>(zh.keySet());
        Set<String> missingZh = new TreeSet<>(enKeys);
        missingZh.removeAll(zhKeys);
        Set<String> staleZh = new TreeSet<>(zhKeys);
        staleZh.removeAll(enKeys);
        report.add("missingZhCn", stringArray(missingZh));
        report.add("staleZhCn", stringArray(staleZh));

        JsonArray placeholderIssues = new JsonArray();
        Set<String> shared = new TreeSet<>(enKeys);
        shared.retainAll(zhKeys);
        for (String key : shared) {
            if (!placeholders(en.get(key)).equals(placeholders(zh.get(key)))) {
                placeholderIssues.add(key);
            }
        }
        report.add("placeholderIssues", placeholderIssues);
        Set<String> expectedBulk = content.entries().stream().map(ContentEntry::key)
            .collect(java.util.stream.Collectors.toCollection(TreeSet::new));
        report.add("missingBulkEnUs", stringArray(expectedBulk.stream().filter(key -> !en.containsKey(key)).toList()));
        report.add("missingBulkZhCn", stringArray(expectedBulk.stream().filter(key -> !zh.containsKey(key)).toList()));

        JsonObject locales = new JsonObject();
        locales.add("en_us", localeStats(en, en.size(), true));
        locales.add("zh_cn", localeStats(zh, en.size(), zhKeys.equals(enKeys)));
        locales.add("en_ud", localeStats(additional, en.size(), false));
        report.add("locales", locales);
        report.addProperty(
            "additionalLocaleBoundary",
            "en_ud is a structurally distinct resource-only test locale and is intentionally partial"
        );
        return report;
    }

    private static JsonObject localeStats(Map<String, String> catalog, int canonicalCount, boolean complete) {
        JsonObject stats = new JsonObject();
        stats.addProperty("keyCount", catalog.size());
        stats.addProperty("canonicalKeyCount", canonicalCount);
        stats.addProperty("complete", complete);
        stats.addProperty("utf8", true);
        return stats;
    }

    private static List<String> placeholders(String value) {
        List<String> placeholders = new ArrayList<>();
        Matcher matcher = PLACEHOLDER.matcher(value);
        while (matcher.find()) {
            placeholders.add(matcher.group());
        }
        return placeholders;
    }

    private static String englishFormName(String material, String form) {
        return switch (form) {
            case "dust" -> material + " Dust";
            case "small_dust" -> "Small Pile of " + material + " Dust";
            case "tiny_dust" -> "Tiny Pile of " + material + " Dust";
            case "ingot" -> material + " Ingot";
            case "nugget" -> material + " Nugget";
            default -> throw new IllegalArgumentException("Unsupported reviewed form: " + form);
        };
    }

    private static String chineseFormName(String material, String form) {
        return switch (form) {
            case "dust" -> material + "粉";
            case "small_dust" -> "小堆" + material + "粉";
            case "tiny_dust" -> "微小堆" + material + "粉";
            case "ingot" -> material + "锭";
            case "nugget" -> material + "粒";
            default -> throw new IllegalArgumentException("Unsupported reviewed form: " + form);
        };
    }

    private static String legacyTranslationKey(String stem, String form) {
        String prefix = switch (form) {
            case "dust" -> "dust";
            case "small_dust" -> "dustSmall";
            case "tiny_dust" -> "dustTiny";
            case "ingot" -> "ingot";
            case "nugget" -> "nugget";
            default -> throw new IllegalArgumentException("Unsupported reviewed form: " + form);
        };
        return "oredict." + prefix + stem;
    }

    public record GeneratedFiles(Map<String, String> files) {
        public GeneratedFiles {
            files = Map.copyOf(files);
        }

        public void writeTo(Path root) throws IOException {
            for (Map.Entry<String, String> file : files.entrySet()) {
                Path target = root.resolve(file.getKey());
                Files.createDirectories(target.getParent());
                Files.writeString(target, file.getValue(), StandardCharsets.UTF_8);
            }
        }

        public void verifyAgainst(Path root) throws IOException {
            for (Map.Entry<String, String> file : files.entrySet()) {
                Path target = root.resolve(file.getKey());
                if (!Files.isRegularFile(target)
                        || !Files.readString(target, StandardCharsets.UTF_8).equals(file.getValue())) {
                    throw new IllegalStateException(
                        "Stale reviewed generated file: " + target
                            + " (run :migration-tools:generateReviewedContent)"
                    );
                }
            }
        }

        public String digest() {
            return ReviewedContentGenerator.digest(files);
        }
    }

    private record MaterialDef(
        String sourceEntryKey,
        String modernId,
        String legacyName,
        String legacyTranslationStem,
        String enUs,
        String zhCn,
        String symbol,
        int protons,
        int neutrons,
        long meltingPointKelvin,
        long boilingPointKelvin,
        List<Integer> rgba,
        Set<String> tags,
        Set<String> extraTags,
        String textureSet
    ) {
    }

    private record StackDef(String material, String form, long count) {
    }

    private record FluidVolumeDef(String fluid, long amountMb) {
    }

    private record FluidRecipeDef(
        String sourceEntryKey,
        String modernId,
        String recipeMap,
        int selector,
        List<FluidVolumeDef> fluidInputs,
        List<FluidVolumeDef> fluidOutputs,
        List<StackDef> itemOutputs,
        List<Integer> itemOutputChances,
        long durationTicks,
        String energyType,
        long energyUnitsPerTick,
        Map<String, String> legacyProvenance
    ) {
        List<StackDef> safeItemOutputs() {
            return itemOutputs == null ? List.of() : List.copyOf(itemOutputs);
        }

        List<Integer> safeItemOutputChances() {
            return itemOutputChances == null ? List.of() : List.copyOf(itemOutputChances);
        }
    }

    private record GeneralizedRecipeDef(
        String sourceEntryKey,
        String modernId,
        String recipeMap,
        List<StackDef> itemInputs,
        List<StackDef> outputs,
        List<Integer> outputChances,
        List<FluidVolumeDef> fluidInputs,
        List<FluidVolumeDef> fluidOutputs,
        long durationTicks,
        String energyType,
        long energyUnitsPerTick,
        Map<String, String> legacyProvenance
    ) {
    }

    /**
     * P12-F06: one reviewed fuel-map row. The rate is the signed legacy
     * {@code mEUt} (negative = net generation); {@code abs(rate * duration)} is
     * the total EU yield of one input unit (Recipe.getAbsoluteTotalPower). An
     * entry has at least one input: a fluid volume, or a material form stack
     * (fluidized-bed rows carry both). Runtime-honest drops (rows whose legacy
     * {@code addRecipe} call returns null) never become entries; they live in
     * the batch JSON notes and the resolution ledger.
     */
    private record FuelEntryDef(
        String sourceEntryKey,
        String modernId,
        String fuelMap,
        String inputMaterial,
        String inputForm,
        FluidVolumeDef inputFluid,
        long burnRatePerTick,
        long burnDurationTicks,
        List<FluidVolumeDef> fluidOutputs,
        List<StackDef> itemOutputs,
        Map<String, String> legacyProvenance
    ) {
        String safeInputMaterial() {
            return inputMaterial == null ? "" : inputMaterial;
        }

        String safeInputForm() {
            return inputForm == null ? "" : inputForm;
        }

        FluidVolumeDef safeInputFluid() {
            return inputFluid;
        }

        List<FluidVolumeDef> safeFluidOutputs() {
            return fluidOutputs == null ? List.of() : List.copyOf(fluidOutputs);
        }

        List<StackDef> safeItemOutputs() {
            return itemOutputs == null ? List.of() : List.copyOf(itemOutputs);
        }
    }

    private record TargetDef(String material, long numerator, long denominator) {
    }

    private record OreProfileDef(
        String sourceEntryKey,
        String material,
        TargetDef crushingTarget,
        TargetDef pulverTarget,
        long oreMultiplier,
        long oreProcessingMultiplier,
        int toolQuality,
        List<String> byproducts,
        Set<String> specialWashes,
        Map<String, String> legacyProvenance
    ) {
    }

    private record RecipeDef(
        String sourceEntryKey,
        String modernId,
        String recipeMap,
        StackDef input,
        List<StackDef> outputs,
        List<Integer> outputChances,
        long durationTicks,
        long kineticUnitsPerTick,
        Map<String, String> legacyProvenance
    ) {
    }

    private record ContentEntry(
        String key,
        String enUs,
        String zhCn,
        String legacyKey,
        String enSource,
        String zhSource
    ) {
    }

    private record ContentCatalog(List<ContentEntry> entries, JsonObject catalog) {
    }

    private record Batch(
        String batchId,
        String legacyCommit,
        String reviewStatus,
        String kind,
        List<String> forms,
        List<MaterialDef> materials,
        List<RecipeDef> recipes,
        List<OreProfileDef> oreProfiles,
        List<FluidRecipeDef> fluidRecipes,
        List<GeneralizedRecipeDef> generalizedRecipes,
        List<FuelEntryDef> fuelEntries,
        List<JsonObject> universalRecipes,
        int handlerRuleCount,
        List<String> runtimeRecipeCarriers,
        List<String> sourceBatchIds,
        List<String> recipeBatchIds,
        List<String> oreProfileBatchIds,
        List<String> fluidRecipeBatchIds,
        List<String> generalizedRecipeBatchIds,
        List<String> fuelEntryBatchIds,
        List<String> handlerRuleBatchIds
    ) {
        private static List<Batch> loadAll(Path input) throws IOException {
            if (Files.isRegularFile(input)) {
                return List.of(load(input));
            }
            List<Path> files;
            try (var paths = Files.list(input)) {
                files = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                    .toList();
            }
            if (files.isEmpty()) {
                throw new IllegalArgumentException("Reviewed batch directory contains no JSON files");
            }
            List<Batch> batches = new ArrayList<>();
            for (Path file : files) {
                batches.add(load(file));
            }
            return List.copyOf(batches);
        }

        private static Batch combine(List<Batch> batches) {
            if (batches.isEmpty()) {
                throw new IllegalArgumentException("At least one reviewed batch is required");
            }
            List<String> batchIds = batches.stream().map(Batch::batchId).sorted().toList();
            List<MaterialDef> materials = batches.stream().flatMap(batch -> batch.materials().stream())
                .sorted(Comparator.comparing(MaterialDef::modernId)).toList();
            List<RecipeDef> recipes = batches.stream().flatMap(batch -> batch.recipes().stream())
                .sorted(Comparator.comparing(RecipeDef::modernId)).toList();
            List<String> recipeBatchIds = batches.stream()
                .filter(batch -> !batch.recipes().isEmpty())
                .map(Batch::batchId).sorted().toList();
            List<OreProfileDef> oreProfiles = batches.stream()
                .flatMap(batch -> batch.oreProfiles().stream())
                .sorted(Comparator.comparing(OreProfileDef::material)).toList();
            List<String> oreProfileBatchIds = batches.stream()
                .filter(batch -> !batch.oreProfiles().isEmpty())
                .map(Batch::batchId).sorted().toList();
            List<FluidRecipeDef> fluidRecipes = batches.stream()
                .flatMap(batch -> batch.fluidRecipes().stream())
                .sorted(Comparator.comparing(FluidRecipeDef::modernId)).toList();
            List<String> fluidRecipeBatchIds = batches.stream()
                .filter(batch -> !batch.fluidRecipes().isEmpty())
                .map(Batch::batchId).sorted().toList();
            List<GeneralizedRecipeDef> generalizedRecipes = batches.stream()
                .flatMap(batch -> batch.generalizedRecipes().stream())
                .sorted(Comparator.comparing(GeneralizedRecipeDef::modernId)).toList();
            List<String> generalizedRecipeBatchIds = batches.stream()
                .filter(batch -> !batch.generalizedRecipes().isEmpty())
                .map(Batch::batchId).sorted().toList();
            List<FuelEntryDef> fuelEntries = batches.stream()
                .flatMap(batch -> batch.fuelEntries().stream())
                .sorted(Comparator.comparing(FuelEntryDef::modernId)).toList();
            List<String> fuelEntryBatchIds = batches.stream()
                .filter(batch -> !batch.fuelEntries().isEmpty())
                .map(Batch::batchId).sorted().toList();
            int handlerRuleCount = batches.stream().mapToInt(Batch::handlerRuleCount).sum();
            List<String> runtimeRecipeCarriers = batches.stream()
                .flatMap(batch -> batch.runtimeRecipeCarriers().stream()).sorted().toList();
            if (new LinkedHashSet<>(runtimeRecipeCarriers).size() != runtimeRecipeCarriers.size()) {
                throw new IllegalArgumentException("Duplicate reviewed runtime recipe carrier");
            }
            List<String> handlerRuleBatchIds = batches.stream()
                .filter(batch -> batch.handlerRuleCount() > 0)
                .map(Batch::batchId).sorted().toList();
            List<String> forms = batches.stream()
                .filter(batch -> !batch.forms().isEmpty())
                .map(Batch::forms)
                .findFirst().orElse(List.of());
            Batch first = batches.getFirst();
            return new Batch(
                String.join("+", batchIds),
                first.legacyCommit(),
                APPROVED,
                first.kind(),
                forms,
                materials,
                recipes,
                oreProfiles,
                fluidRecipes,
                generalizedRecipes,
                fuelEntries,
                batches.stream().flatMap(value -> value.universalRecipes().stream())
                    .sorted(Comparator.comparing(value -> string(value, "modernId"))).toList(),
                handlerRuleCount,
                runtimeRecipeCarriers,
                batchIds,
                recipeBatchIds,
                oreProfileBatchIds,
                fluidRecipeBatchIds,
                generalizedRecipeBatchIds,
                fuelEntryBatchIds,
                handlerRuleBatchIds
            );
        }

        private static Batch load(Path path) throws IOException {
            JsonObject root = loadObject(path);
            boolean universal = root.has("kind") && string(root, "kind").equals("universal-recipes");
            if (root.get("schemaVersion").getAsInt() != (universal ? 2 : SCHEMA_VERSION)) {
                throw new IllegalArgumentException("Unsupported reviewed batch schema");
            }
            List<String> forms = root.has("forms") ? strings(root.getAsJsonArray("forms")) : List.of();
            List<MaterialDef> materials = new ArrayList<>();
            for (JsonElement element : root.has("materials") ? root.getAsJsonArray("materials") : new JsonArray()) {
                JsonObject material = element.getAsJsonObject();
                materials.add(new MaterialDef(
                    string(material, "sourceEntryKey"),
                    string(material, "modernId"),
                    string(material, "legacyName"),
                    string(material, "legacyTranslationStem"),
                    string(material, "enUs"),
                    string(material, "zhCn"),
                    string(material, "symbol"),
                    integer(material, "protons"),
                    integer(material, "neutrons"),
                    number(material, "meltingPointKelvin"),
                    number(material, "boilingPointKelvin"),
                    integers(material.getAsJsonArray("rgba")),
                    Set.copyOf(strings(material.getAsJsonArray("tags"))),
                    material.has("extraTags")
                        ? Set.copyOf(strings(material.getAsJsonArray("extraTags")))
                        : Set.of(),
                    string(material, "textureSet")
                ));
            }
            materials.sort(Comparator.comparing(MaterialDef::modernId));
            List<RecipeDef> recipes = new ArrayList<>();
            if (root.has("recipes")) {
                for (JsonElement element : root.getAsJsonArray("recipes")) {
                    JsonObject recipe = element.getAsJsonObject();
                    List<StackDef> outputs = new ArrayList<>();
                    recipe.getAsJsonArray("outputs").forEach(output ->
                        outputs.add(stack(output.getAsJsonObject()))
                    );
                    List<Integer> outputChances = new ArrayList<>();
                    if (recipe.has("outputChances")) {
                        recipe.getAsJsonArray("outputChances").forEach(chance ->
                            outputChances.add(chance.getAsInt())
                        );
                    } else {
                        outputs.forEach(output -> outputChances.add(10_000));
                    }
                    recipes.add(new RecipeDef(
                        string(recipe, "sourceEntryKey"),
                        string(recipe, "modernId"),
                        string(recipe, "recipeMap"),
                        stack(recipe.getAsJsonObject("input")),
                        List.copyOf(outputs),
                        List.copyOf(outputChances),
                        number(recipe, "durationTicks"),
                        number(recipe, "kineticUnitsPerTick"),
                        provenance(recipe)
                    ));
                }
            }
            recipes.sort(Comparator.comparing(RecipeDef::modernId));
            List<OreProfileDef> oreProfiles = new ArrayList<>();
            if (root.has("oreProfiles")) {
                for (JsonElement element : root.getAsJsonArray("oreProfiles")) {
                    JsonObject profile = element.getAsJsonObject();
                    oreProfiles.add(new OreProfileDef(
                        string(profile, "sourceEntryKey"),
                        string(profile, "material"),
                        target(profile.getAsJsonObject("crushingTarget")),
                        target(profile.getAsJsonObject("pulverTarget")),
                        number(profile, "oreMultiplier"),
                        number(profile, "oreProcessingMultiplier"),
                        integer(profile, "toolQuality"),
                        strings(profile.getAsJsonArray("byproducts")),
                        Set.copyOf(strings(profile.getAsJsonArray("specialWashes"))),
                        provenance(profile)
                    ));
                }
            }
            oreProfiles.sort(Comparator.comparing(OreProfileDef::material));
            List<FluidRecipeDef> fluidRecipes = new ArrayList<>();
            if (root.has("fluidRecipes")) {
                for (JsonElement element : root.getAsJsonArray("fluidRecipes")) {
                    JsonObject recipe = element.getAsJsonObject();
                    fluidRecipes.add(new FluidRecipeDef(
                        string(recipe, "sourceEntryKey"),
                        string(recipe, "modernId"),
                        string(recipe, "recipeMap"),
                        integer(recipe, "selector"),
                        fluidVolumes(recipe.getAsJsonArray("fluidInputs")),
                        fluidVolumes(recipe.getAsJsonArray("fluidOutputs")),
                        stacks(recipe.getAsJsonArray("item_outputs")),
                        chances(recipe.getAsJsonArray("item_output_chances")),
                        number(recipe, "durationTicks"),
                        string(recipe, "energyType"),
                        number(recipe, "energyUnitsPerTick"),
                        provenance(recipe)
                    ));
                }
            }
            fluidRecipes.sort(Comparator.comparing(FluidRecipeDef::modernId));
            List<GeneralizedRecipeDef> generalizedRecipes = new ArrayList<>();
            if (root.has("generalizedRecipes")) {
                for (JsonElement element : root.getAsJsonArray("generalizedRecipes")) {
                    JsonObject recipe = element.getAsJsonObject();
                    List<StackDef> itemInputs = new ArrayList<>();
                    recipe.getAsJsonArray("itemInputs").forEach(input ->
                        itemInputs.add(stack(input.getAsJsonObject()))
                    );
                    List<StackDef> outputs = new ArrayList<>();
                    recipe.getAsJsonArray("outputs").forEach(output ->
                        outputs.add(stack(output.getAsJsonObject()))
                    );
                    List<Integer> outputChances = new ArrayList<>();
                    for (JsonElement chance : recipe.getAsJsonArray("outputChances")) {
                        outputChances.add(chance.getAsInt());
                    }
                    generalizedRecipes.add(new GeneralizedRecipeDef(
                        string(recipe, "sourceEntryKey"),
                        string(recipe, "modernId"),
                        string(recipe, "recipeMap"),
                        List.copyOf(itemInputs),
                        List.copyOf(outputs),
                        List.copyOf(outputChances),
                        fluidVolumes(recipe.getAsJsonArray("fluidInputs")),
                        fluidVolumes(recipe.getAsJsonArray("fluidOutputs")),
                        number(recipe, "durationTicks"),
                        string(recipe, "energyType"),
                        number(recipe, "energyUnitsPerTick"),
                        provenance(recipe)
                    ));
                }
            }
            generalizedRecipes.sort(Comparator.comparing(GeneralizedRecipeDef::modernId));
            List<FuelEntryDef> fuelEntries = new ArrayList<>();
            if (root.has("fuelEntries")) {
                for (JsonElement element : root.getAsJsonArray("fuelEntries")) {
                    JsonObject entry = element.getAsJsonObject();
                    fuelEntries.add(new FuelEntryDef(
                        string(entry, "sourceEntryKey"),
                        string(entry, "modernId"),
                        string(entry, "fuelMap"),
                        entry.has("inputMaterial") ? string(entry, "inputMaterial") : null,
                        entry.has("inputForm") ? string(entry, "inputForm") : null,
                        entry.has("inputFluid")
                            ? fluidVolume(entry.getAsJsonObject("inputFluid"))
                            : null,
                        number(entry, "burnRatePerTick"),
                        number(entry, "burnDurationTicks"),
                        fluidVolumes(entry.getAsJsonArray("fluidOutputs")),
                        stacks(entry.getAsJsonArray("itemOutputs")),
                        provenance(entry)
                    ));
                }
            }
            fuelEntries.sort(Comparator.comparing(FuelEntryDef::modernId));
            return new Batch(
                string(root, "batchId"),
                string(root, "legacyCommit"),
                string(root, "reviewStatus"),
                root.has("kind") ? string(root, "kind") : "materials",
                List.copyOf(forms),
                List.copyOf(materials),
                List.copyOf(recipes),
                List.copyOf(oreProfiles),
                List.copyOf(fluidRecipes),
                List.copyOf(generalizedRecipes),
                List.copyOf(fuelEntries),
                universal ? root.getAsJsonArray("universalRecipes").asList().stream()
                    .map(JsonElement::getAsJsonObject).toList() : List.of(),
                root.has("handlerRules") ? root.getAsJsonArray("handlerRules").size() : 0,
                root.has("runtimeRecipe")
                    ? List.of(string(root, "runtimeRecipe")) : List.of(),
                List.of(string(root, "batchId")),
                recipes.isEmpty() ? List.of() : List.of(string(root, "batchId")),
                oreProfiles.isEmpty() ? List.of() : List.of(string(root, "batchId")),
                fluidRecipes.isEmpty() ? List.of() : List.of(string(root, "batchId")),
                generalizedRecipes.isEmpty() ? List.of() : List.of(string(root, "batchId")),
                fuelEntries.isEmpty() ? List.of() : List.of(string(root, "batchId")),
                root.has("handlerRules") && !root.getAsJsonArray("handlerRules").isEmpty()
                    ? List.of(string(root, "batchId")) : List.of()
            );
        }

        private static List<FluidVolumeDef> fluidVolumes(JsonArray array) {
            List<FluidVolumeDef> volumes = new ArrayList<>();
            for (JsonElement element : array) {
                volumes.add(fluidVolume(element.getAsJsonObject()));
            }
            return List.copyOf(volumes);
        }

        private static FluidVolumeDef fluidVolume(JsonObject volume) {
            return new FluidVolumeDef(
                string(volume, "fluid"),
                number(volume, "amountMb")
            );
        }

        private static Map<String, String> provenance(JsonObject recipe) {
            if (!recipe.has("legacyProvenance")) {
                return Map.of();
            }
            JsonObject object = recipe.getAsJsonObject("legacyProvenance");
            Map<String, String> values = new LinkedHashMap<>();
            object.entrySet().forEach(entry -> values.put(entry.getKey(), entry.getValue().getAsString()));
            return Map.copyOf(values);
        }

        private static StackDef stack(JsonObject object) {
            return new StackDef(
                string(object, "material"),
                string(object, "form"),
                number(object, "count")
            );
        }

        private static TargetDef target(JsonObject object) {
            if (object == null) {
                throw new IllegalArgumentException("Missing ore-processing target");
            }
            return new TargetDef(
                string(object, "material"),
                number(object, "numerator"),
                number(object, "denominator")
            );
        }
    }

    private record Cli(String operation, Path repoRoot, Path batch) {
        private static Cli parse(String[] args) {
            if (args.length != 5 || (!args[0].equals("generate") && !args[0].equals("verify"))) {
                throw new IllegalArgumentException(
                    "Usage: generate|verify --repo-root PATH --batch PATH"
                );
            }
            Map<String, String> values = new HashMap<>();
            for (int index = 1; index < args.length; index += 2) {
                values.put(args[index], args[index + 1]);
            }
            if (!values.keySet().equals(Set.of("--repo-root", "--batch"))) {
                throw new IllegalArgumentException("Expected --repo-root and --batch");
            }
            return new Cli(args[0], Path.of(values.get("--repo-root")), Path.of(values.get("--batch")));
        }
    }

    private static JsonObject loadObject(Path path) throws IOException {
        if (!Files.isRegularFile(path)) {
            throw new IllegalArgumentException("Missing required JSON: " + path);
        }
        JsonElement parsed = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
        if (!parsed.isJsonObject()) {
            throw new IllegalArgumentException("JSON root must be an object: " + path);
        }
        return parsed.getAsJsonObject();
    }

    private static Map<String, String> loadStringCatalog(Path path) throws IOException {
        JsonObject object = loadObject(path);
        Map<String, String> result = new TreeMap<>();
        object.entrySet().forEach(entry -> {
            if (!entry.getValue().isJsonPrimitive()
                    || !entry.getValue().getAsJsonPrimitive().isString()) {
                throw new IllegalArgumentException("Catalog value must be a string: " + path + ":" + entry.getKey());
            }
            result.put(entry.getKey(), entry.getValue().getAsString());
        });
        return result;
    }

    private static String string(JsonObject object, String key) {
        if (!object.has(key) || !object.get(key).isJsonPrimitive()) {
            throw new IllegalArgumentException("Missing string field: " + key);
        }
        return object.get(key).getAsString();
    }

    private static int integer(JsonObject object, String key) {
        return Math.toIntExact(number(object, key));
    }

    private static long number(JsonObject object, String key) {
        if (!object.has(key) || !object.get(key).isJsonPrimitive()) {
            throw new IllegalArgumentException("Missing numeric field: " + key);
        }
        return object.get(key).getAsLong();
    }

    private static List<String> strings(JsonArray array) {
        List<String> values = new ArrayList<>();
        array.forEach(value -> values.add(value.getAsString()));
        return List.copyOf(values);
    }

    private static List<Integer> integers(JsonArray array) {
        List<Integer> values = new ArrayList<>();
        array.forEach(value -> values.add(value.getAsInt()));
        return List.copyOf(values);
    }

    private static String joinIntegers(List<Integer> values) {
        return values.stream().map(String::valueOf)
            .reduce((left, right) -> left + ", " + right).orElseThrow();
    }

    private static JsonArray stringArray(java.util.Collection<String> values) {
        JsonArray array = new JsonArray();
        values.stream().sorted().forEach(array::add);
        return array;
    }

    private static String json(JsonObject object) {
        return GSON.toJson(object) + "\n";
    }

    private static String javaString(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\r", "\\r").replace("\n", "\\n");
    }

    private static String digest(Map<String, String> files) {
        StringBuilder joined = new StringBuilder();
        files.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry ->
            joined.append(entry.getKey()).append('\0').append(entry.getValue()).append('\0')
        );
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(joined.toString().getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}

