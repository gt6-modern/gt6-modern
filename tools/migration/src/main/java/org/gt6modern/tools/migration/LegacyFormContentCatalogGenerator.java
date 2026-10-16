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
import java.util.Base64;
import java.util.Collection;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Generates T127B's reviewed form, material-variant, standalone-item and block catalog. */
public final class LegacyFormContentCatalogGenerator {
    public static final int SCHEMA_VERSION = 1;
    private static final String OUTPUT_JSON =
        "migration/generated/form-item-block-catalog.json";
    private static final String SUMMARY_JSON =
        "migration/generated/form-item-block-summary.json";
    private static final String CORE_RESOURCE =
        "core/src/main/resources/org/gt6modern/core/content/generated/form-item-block-catalog.tsv";
    private static final String RESOLUTION_FILE =
        "migration/resolutions/003-t127b-forms-items-blocks.json";
    private static final String REVIEWED_VARIANT_ADDITIONS =
        "migration/overrides/form-variant-additions.json";
    // Previously reviewed worldgen acquisition proofs remain provenance after setOreStats is restored.
    // These exact fourteen identities were independently enumerated through condition/exception logic.
    private static final Set<String> SOURCE_DERIVED_CRYSTAL_ORES = Set.of(
        "gt6modern:arsenopyrite", "gt6modern:chalcopyrite", "gt6modern:cinnabar", "gt6modern:cobaltite",
        "gt6modern:galena", "gt6modern:kesterite", "gt6modern:molybdenite", "gt6modern:pyrite",
        "gt6modern:sphalerite", "gt6modern:stannite", "gt6modern:stibnite", "gt6modern:tetrahedrite");
    private static final Pattern CAMEL_BOUNDARY = Pattern.compile("([a-z0-9])([A-Z])");
    private static final Pattern TOKEN = Pattern.compile("(?<![A-Za-z0-9_.])([A-Z][A-Z0-9_]{1,})(?![A-Za-z0-9_])");
    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    private LegacyFormContentCatalogGenerator() {
    }

    public static void main(String[] args) throws Exception {
        Cli cli = Cli.parse(args);
        GeneratedFiles generated = generate(cli.repoRoot());
        if (cli.operation().equals("generate")) {
            generated.writeTo(cli.repoRoot());
            System.out.printf(
                Locale.ROOT,
                "Generated T127B form/item/block catalog (%s).%n",
                generated.digest()
            );
        } else {
            generated.verifyAgainst(cli.repoRoot());
            System.out.printf(
                Locale.ROOT,
                "Verified T127B form/item/block catalog (%s).%n",
                generated.digest()
            );
        }
    }

    static GeneratedFiles generate(Path repoRoot) throws IOException {
        Path root = repoRoot.toAbsolutePath().normalize();
        JsonObject inventory = loadObject(root.resolve(
            "migration/generated/legacy-inventory.json"
        ));
        JsonObject materialCatalog = loadObject(root.resolve(
            "migration/generated/material-catalog.json"
        ));
        String legacyCommit = requiredString(inventory, "legacyCommit");
        if (!legacyCommit.equals(requiredString(materialCatalog, "legacyCommit"))) {
            throw new IllegalArgumentException("T120 and T127A legacy commits differ");
        }

        Map<String, ToolMetric> factoryToolMetrics = factoryToolMetrics(materialCatalog);
        List<MaterialInfo> materials = materialInfos(materialCatalog, factoryToolMetrics);
        Map<String, Set<String>> factoryTags = factoryTags(materialCatalog);
        materials = materials.stream()
            .map(material -> material.withCapabilities(capabilities(material, factoryTags)))
            .toList();

        JsonArray prefixCandidates = inventory.getAsJsonObject("categories")
            .getAsJsonArray("prefixes_forms");
        Path opPath = root.resolve("legacy-reference/src/main/java/gregapi/data/OP.java");
        List<FormInfo> forms = forms(prefixCandidates, opPath);
        Map<String, Set<String>> forced = materialExceptions(
            opPath,
            "forceItemGeneration"
        );
        Map<String, Set<String>> blocked = materialExceptions(
            opPath,
            "disableItemGeneration"
        );
        List<ReviewedVariantAddition> reviewedAdditions = reviewedVariantAdditions(
            root.resolve(REVIEWED_VARIANT_ADDITIONS),
            legacyCommit
        );
        Map<String, MaterialInfo> materialsBySymbol = materialSymbolIndex(materials);
        List<VariantInfo> variants = variants(
            forms, materials, materialsBySymbol, forced, blocked, reviewedAdditions
        );
        List<StandaloneInfo> standalone = standaloneItems(
            inventory.getAsJsonObject("categories").getAsJsonArray("items")
        );
        List<BlockInfo> blocks = blocks(
            inventory.getAsJsonObject("categories").getAsJsonArray("blocks"), root
        );

        JsonObject catalog = catalogJson(
            legacyCommit, forms, variants, reviewedAdditions, standalone, blocks
        );
        JsonObject summary = summaryJson(
            legacyCommit, forms, variants, reviewedAdditions, standalone, blocks
        );
        JsonObject resolutions = resolutionJson(
            legacyCommit, prefixCandidates,
            inventory.getAsJsonObject("categories").getAsJsonArray("items"),
            inventory.getAsJsonObject("categories").getAsJsonArray("blocks")
        );

        Map<String, String> files = new LinkedHashMap<>();
        files.put(OUTPUT_JSON, json(catalog));
        files.put(SUMMARY_JSON, json(summary));
        files.put(CORE_RESOURCE, tsv(forms, variants, standalone, blocks));
        files.put(RESOLUTION_FILE, json(resolutions));
        return new GeneratedFiles(files);
    }

    private static List<MaterialInfo> materialInfos(
        JsonObject catalog,
        Map<String, ToolMetric> factoryToolMetrics
    ) {
        List<MaterialInfo> result = new ArrayList<>();
        for (JsonElement element : catalog.getAsJsonArray("identities")) {
            JsonObject identity = element.getAsJsonObject();
            List<String> arguments = strings(identity.getAsJsonArray(
                "factoryArgumentExpressions"
            ));
            List<PropertyCall> calls = new ArrayList<>();
            for (JsonElement callElement : identity.getAsJsonArray("propertyCalls")) {
                JsonObject call = callElement.getAsJsonObject();
                calls.add(new PropertyCall(
                    requiredString(call, "name"),
                    strings(call.getAsJsonArray("argumentExpressions"))
                ));
            }
            ToolMetric toolMetric = materialToolMetric(
                calls,
                factoryToolMetrics.getOrDefault(
                    requiredString(identity, "factory"), ToolMetric.NONE
                )
            );
            result.add(new MaterialInfo(
                requiredString(identity, "modernId"),
                requiredString(identity, "legacySymbol"),
                requiredString(identity, "oreDictionaryName"),
                requiredString(identity, "factory"),
                requiredString(identity, "ownership"),
                arguments,
                List.copyOf(calls),
                Set.of(),
                toolMetric.type(),
                toolMetric.quality(),
                meltingPoint(identity, calls)
            ));
        }
        return result.stream().sorted(Comparator.comparing(MaterialInfo::modernId)).toList();
    }

    private static Map<String, ToolMetric> factoryToolMetrics(JsonObject catalog) {
        Map<String, List<String>> profiles = new LinkedHashMap<>();
        for (JsonElement element : catalog.getAsJsonArray("factoryProfiles")) {
            JsonObject profile = element.getAsJsonObject();
            profiles.computeIfAbsent(requiredString(profile, "factory"), ignored -> new ArrayList<>())
                .add(requiredString(profile, "normalizedSource"));
        }
        Map<String, ToolMetric> cache = new HashMap<>();
        profiles.keySet().forEach(factory -> resolveFactoryToolMetric(
            factory, profiles, cache, new HashSet<>()
        ));
        return Map.copyOf(cache);
    }

    private static ToolMetric resolveFactoryToolMetric(
        String factory,
        Map<String, List<String>> profiles,
        Map<String, ToolMetric> cache,
        Set<String> visiting
    ) {
        ToolMetric existing = cache.get(factory);
        if (existing != null) return existing;
        if (!visiting.add(factory)) return ToolMetric.NONE;
        ToolMetric metric = ToolMetric.NONE;
        for (String source : profiles.getOrDefault(factory, List.of())) {
            Matcher returned = Pattern.compile("\\breturn\\s+([A-Za-z_$][A-Za-z0-9_$]*)\\s*\\(")
                .matcher(source);
            if (returned.find() && !returned.group(1).equals(factory)) {
                metric = metric.merge(resolveFactoryToolMetric(
                    returned.group(1), profiles, cache, visiting
                ));
            }
            int offset = 0;
            while ((offset = source.indexOf(".qual(", offset)) >= 0) {
                int open = source.indexOf('(', offset);
                int close = matching(source, open, '(', ')');
                if (close < 0) break;
                metric = metric.merge(toolMetric(splitTopLevel(source.substring(open + 1, close))));
                offset = close + 1;
            }
        }
        visiting.remove(factory);
        cache.put(factory, metric);
        return metric;
    }

    private static ToolMetric materialToolMetric(
        List<PropertyCall> calls,
        ToolMetric fallback
    ) {
        ToolMetric metric = fallback;
        for (PropertyCall call : calls) {
            if (call.name().equals("qual")) {
                metric = metric.merge(toolMetric(call.arguments()));
            }
        }
        return metric;
    }

    private static ToolMetric toolMetric(List<String> arguments) {
        if (arguments.size() >= 4) {
            return new ToolMetric(integer(arguments.get(0)), integer(arguments.get(3)));
        }
        if (arguments.size() == 3) {
            return new ToolMetric(null, integer(arguments.get(2)));
        }
        if (arguments.size() == 1) {
            return new ToolMetric(null, integer(arguments.get(0)));
        }
        return ToolMetric.NONE;
    }

    private static Map<String, Set<String>> factoryTags(JsonObject catalog) {
        Map<String, List<String>> profiles = new LinkedHashMap<>();
        for (JsonElement element : catalog.getAsJsonArray("factoryProfiles")) {
            JsonObject profile = element.getAsJsonObject();
            profiles.computeIfAbsent(requiredString(profile, "factory"), ignored -> new ArrayList<>())
                .add(requiredString(profile, "normalizedSource"));
        }
        Map<String, Set<String>> cache = new HashMap<>();
        profiles.keySet().forEach(factory -> resolveFactoryTags(
            factory, profiles, cache, new HashSet<>()
        ));
        return Map.copyOf(cache);
    }

    private static Set<String> resolveFactoryTags(
        String factory,
        Map<String, List<String>> profiles,
        Map<String, Set<String>> cache,
        Set<String> visiting
    ) {
        Set<String> existing = cache.get(factory);
        if (existing != null) {
            return existing;
        }
        if (!visiting.add(factory)) {
            return Set.of();
        }
        Set<String> tags = new LinkedHashSet<>();
        for (String source : profiles.getOrDefault(factory, List.of())) {
            tags.addAll(expandTokens(tokens(source)));
            Matcher returned = Pattern.compile("\\breturn\\s+([A-Za-z_$][A-Za-z0-9_$]*)\\s*\\(")
                .matcher(source);
            if (returned.find() && !returned.group(1).equals(factory)) {
                tags.addAll(resolveFactoryTags(
                    returned.group(1), profiles, cache, visiting
                ));
            }
        }
        visiting.remove(factory);
        Set<String> resolved = Set.copyOf(tags);
        cache.put(factory, resolved);
        return resolved;
    }

    private static Set<String> capabilities(
        MaterialInfo material,
        Map<String, Set<String>> factoryTags
    ) {
        Set<String> tags = new LinkedHashSet<>(factoryTags.getOrDefault(
            material.factory(), Set.of()
        ));
        tags.addAll(expandTokens(tokens(String.join(" ", material.factoryArguments()))));
        for (PropertyCall call : material.propertyCalls()) {
            Set<String> values = expandTokens(tokens(String.join(" ", call.arguments())));
            if (call.name().equals("remove")) {
                tags.removeAll(values);
            } else if (call.name().equals("put") || call.name().equals("add")) {
                tags.addAll(values);
            }
        }
        if (material.toolType() > 0) {
            tags.add("HAS_TOOL_STATS");
            tags.add("PARTS");
            tags.add("STICKS");
            tags.add("PLATES");
            if (material.toolType() < 3) {
                tags.add("NO_ADVANCED_TOOLS");
            }
        }
        if (material.legacySymbol().equals("MT.Empty")) {
            tags.add("EMPTY");
        }
        return Set.copyOf(tags);
    }

    private static Set<String> expandTokens(Collection<String> values) {
        Map<String, Set<String>> groups = generatorGroups();
        Set<String> result = new LinkedHashSet<>();
        for (String value : values) {
            Set<String> expanded = groups.get(value);
            if (expanded == null) {
                result.add(value);
            } else {
                result.addAll(expanded);
            }
        }
        return result;
    }

    private static Map<String, Set<String>> generatorGroups() {
        Map<String, Set<String>> groups = new LinkedHashMap<>();
        groups.put("G_ALL", set("GEMS ORES EMPTY DUSTS PARTS PIPES WIRES FOILS RAILS LENSES STICKS ARMORS INGOTS INGOTS_HOT PLATES PLANTS PROJECTILES CONTAINERS MULTIINGOTS MULTIPLATES DENSEPLATES CONTAINERS_GAS CONTAINERS_SOLID CONTAINERS_FLUID CONTAINERS_PLASMA"));
        groups.put("G_CONTAINERS", set("CONTAINERS PLANTS"));
        groups.put("G_DUST", set("DUSTS PLANTS"));
        groups.put("G_DUST_ORES", set("DUSTS PLANTS ORES"));
        groups.put("G_CRYSTAL", set("PROJECTILES DUSTS PLANTS GEMS"));
        groups.put("G_CRYSTAL_ORES", set("PROJECTILES DUSTS PLANTS GEMS ORES"));
        groups.put("G_BLAZE", set("PROJECTILES DUSTS PLANTS STICKS"));
        groups.put("G_PEARL", set("PROJECTILES DUSTS PLANTS PLATES GEMS"));
        groups.put("G_PEARL_TRANSPARENT", set("PROJECTILES DUSTS PLANTS PLATES GEMS LENSES TRANSPARENT"));
        groups.put("G_GLASS", set("PROJECTILES DUSTS PLANTS PLATES STICKS GEMS ARMORS LENSES TRANSPARENT"));
        groups.put("G_QUARTZ", set("PROJECTILES DUSTS PLANTS PLATES STICKS GEMS"));
        groups.put("G_QUARTZ_ORES", set("PROJECTILES DUSTS PLANTS PLATES STICKS GEMS ORES"));
        groups.put("G_GEM", set("PROJECTILES DUSTS PLANTS PLATES STICKS GEMS ARMORS"));
        groups.put("G_GEM_ORES", set("PROJECTILES DUSTS PLANTS PLATES STICKS GEMS ARMORS ORES"));
        groups.put("G_GEM_TRANSPARENT", set("PROJECTILES DUSTS PLANTS PLATES STICKS GEMS ARMORS LENSES TRANSPARENT"));
        groups.put("G_GEM_ORES_TRANSPARENT", set("PROJECTILES DUSTS PLANTS PLATES STICKS GEMS ARMORS LENSES TRANSPARENT ORES"));
        groups.put("G_WOOD", set("PROJECTILES DUSTS PLANTS PLATES STICKS FOILS"));
        groups.put("G_STONE", set("PROJECTILES DUSTS PLANTS PLATES STICKS"));
        groups.put("G_BRICK", set("PROJECTILES DUSTS PLANTS PLATES STICKS INGOTS"));
        groups.put("G_INGOT", set("PROJECTILES DUSTS PLANTS PLATES STICKS ARMORS INGOTS INGOTS_HOT MULTIINGOTS DENSEPLATES MULTIPLATES FOILS"));
        groups.put("G_INGOT_ORES", union(groups.get("G_INGOT"), set("ORES")));
        groups.put("G_INGOT_MACHINE", union(groups.get("G_INGOT"), set("PARTS")));
        groups.put("G_INGOT_MACHINE_ORES", union(groups.get("G_INGOT_MACHINE"), set("ORES")));
        groups.put("G_INGOT_ND", set("PROJECTILES PLATES STICKS ARMORS INGOTS INGOTS_HOT MULTIINGOTS DENSEPLATES MULTIPLATES FOILS"));
        groups.put("G_INGOT_ND_MACHINE", union(groups.get("G_INGOT_ND"), set("PARTS")));
        groups.put("G_MACHINE", set("PROJECTILES PLATES STICKS ARMORS WIRES FOILS PARTS"));
        return Map.copyOf(groups);
    }

    private static List<FormInfo> forms(JsonArray candidates, Path opPath) throws IOException {
        List<String> legacyLines = Files.readAllLines(opPath, StandardCharsets.UTF_8);
        List<FormInfo> result = new ArrayList<>();
        for (JsonElement element : candidates) {
            JsonObject candidate = element.getAsJsonObject();
            JsonObject source = candidate.getAsJsonObject("source");
            String id = requiredString(candidate, "legacyId");
            int sourceLine = source.get("line").getAsInt();
            if (sourceLine < 1 || sourceLine > legacyLines.size()) {
                throw new IllegalArgumentException("OP source line is outside the pinned file: " + sourceLine);
            }
            String evidence = legacyLines.get(sourceLine - 1).strip();
            boolean active = requiredString(candidate, "kind").endsWith(":create");
            List<String> createArguments = callArguments(
                evidence, active ? "create" : "unused"
            );
            String internalName = createArguments.isEmpty()
                ? id : unquote(createArguments.getFirst());
            String modernPath = slug(internalName);
            if (id.endsWith("_")) {
                modernPath += "_secondary";
            }
            String category = createArguments.size() > 1 && active
                ? unquote(createArguments.get(1)) : "Unused";
            String pre = createArguments.size() > 2 ? unquote(createArguments.get(2)) : "";
            String post = createArguments.size() > 3 ? unquote(createArguments.get(3)) : "";
            String condition = callBody(evidence, "setCondition");
            List<String> materialArgs = callArguments(evidence, "setMaterialStats");
            String amount = callBody(evidence, "setMaterialStats");
            String weight = callBody(evidence, "setOreStats");
            String stack = callBody(evidence, "setStacksize");
            Set<String> tags = expandTokens(tokens(callBody(evidence, "add")));
            if (!weight.isEmpty()) {
                // OreDictPrefix174-179: the argument is weight, not material amount. All
                // 72 pinned OP calls inherit ORES and these four tags from this helper.
                if (condition.isEmpty()) condition = "ORES";
                if (amount.isEmpty()) amount = "-1";
                tags = union(tags, set("MATERIAL_BASED UNIFICATABLE ORE TOOLTIP_ENCHANTS"));
            } else if (!materialArgs.isEmpty()) {
                // setMaterialStats(a) sets amount=a and weight=a; overload(a,w) uses
                // index1 as weight. The pinned source contract is mWeight=U when unset.
                weight = materialArgs.size() > 1 ? materialArgs.get(1) : materialArgs.get(0);
            }
            if (weight.isBlank()) weight = "U";
            String kind = formKind(id, tags);
            result.add(new FormInfo(
                requiredString(candidate, "entryKey"), id, modernPath, active,
                category, pre, post, condition, amount, weight,
                parseInt(stack, kind.equals("ARMOR") || kind.equals("TOOL") ? 1 : 64),
                kind, tags, sourceLine, evidence
            ));
        }
        return result.stream().sorted(Comparator.comparing(FormInfo::modernPath)).toList();
    }

    private static List<VariantInfo> variants(
        List<FormInfo> forms,
        List<MaterialInfo> materials,
        Map<String, MaterialInfo> materialsBySymbol,
        Map<String, Set<String>> forced,
        Map<String, Set<String>> blocked,
        List<ReviewedVariantAddition> reviewedAdditions
    ) {
        List<VariantInfo> result = new ArrayList<>();
        Map<String, VariantInfo> ids = new HashMap<>();
        Map<String, FormInfo> formsByLegacy = new HashMap<>();
        forms.forEach(form -> formsByLegacy.put(form.legacyId(), form));
        Map<VariantKey, ReviewedVariantAddition> additions = new LinkedHashMap<>();
        for (ReviewedVariantAddition addition : reviewedAdditions) {
            VariantKey key = new VariantKey(addition.materialId(), addition.formPath());
            if (additions.putIfAbsent(key, addition) != null) {
                throw new IllegalArgumentException("Duplicate reviewed form variant: " + key);
            }
        }
        for (FormInfo form : forms) {
            if (!form.active()) {
                continue;
            }
            for (MaterialInfo material : materials) {
                if (material.ownership().equals("PHASE_13_COMPATIBILITY")) {
                    continue;
                }
                boolean isForced = references(forced.get(form.legacyId()), material, materialsBySymbol);
                boolean isBlocked = references(blocked.get(form.legacyId()), material, materialsBySymbol);
                VariantKey key = new VariantKey(material.modernId(), form.modernPath());
                ReviewedVariantAddition reviewedAddition = additions.remove(key);
                // setOreStats describes a host-specific legacy ore prefix. It supplies
                // inherited form metadata, but it does not approve registering that
                // host prefix as one item for every material with ORES capability.
                // Those identities remain limited to force lists and reviewed additions.
                boolean hostOrePrefix = isHostOrePrefix(form);
                boolean conditionAllows = !isBlocked && !hostOrePrefix && condition(
                    form.condition(), material, formsByLegacy, new HashSet<>()
                );
                boolean sourceAnnotation = reviewedAddition != null && conditionAllows && !isBlocked && !isForced
                    && form.modernPath().equals("ore_raw") && form.condition().equals("ORES")
                    && isSourceDerivedOreAnnotation(reviewedAddition);
                if (reviewedAddition != null && (isBlocked || isForced || (conditionAllows && !sourceAnnotation))) {
                    throw new IllegalArgumentException(
                        "Reviewed form variant is blocked or redundant: " + key
                    );
                }
                if (!isForced && reviewedAddition == null && !conditionAllows) {
                    continue;
                }
                String materialPath = material.modernId().substring("gt6modern:".length())
                    .replace('/', '_');
                String registryPath = materialPath + "_" + form.modernPath();
                VariantInfo variant = new VariantInfo(
                    material.modernId(), form.modernPath(), registryPath, form.kind(),
                    form.stackSize(), form.category(),
                    displayName(form, material.englishName()),
                    "GT6 " + displayName(form, material.englishName()),
                    reviewedAddition == null
                        ? "DEFERRED_RECIPE"
                        : reviewedAddition.obtainability(),
                    stateOwnership(form),
                    commonTag(form, materialPath), form.sourceEntryKey()
                );
                VariantInfo duplicate = ids.putIfAbsent(registryPath, variant);
                if (duplicate != null) {
                    throw new IllegalArgumentException(
                        "Duplicate material/form registry path: " + registryPath
                    );
                }
                result.add(variant);
            }
        }
        if (!additions.isEmpty()) {
            throw new IllegalArgumentException(
                "Reviewed form variants reference unknown material/form pairs: "
                    + additions.keySet()
            );
        }
        return result.stream().sorted(Comparator.comparing(VariantInfo::registryPath)).toList();
    }

    private static boolean isSourceDerivedOreAnnotation(ReviewedVariantAddition addition) {
        return switch (addition.batchId()) {
            case "t127g-w-f1-surface-rocks" -> addition.materialId().equals("gt6modern:meteoric_iron");
            case "t127g-w-i3b-nether-racks" -> addition.materialId().equals("gt6modern:ancient_debris");
            case "t127g-w-i3c-nether-crystals" -> SOURCE_DERIVED_CRYSTAL_ORES.contains(addition.materialId());
            default -> false;
        };
    }

    private static List<ReviewedVariantAddition> reviewedVariantAdditions(
        Path path,
        String legacyCommit
    ) throws IOException {
        JsonObject reviewed = loadObject(path);
        if (reviewed.get("schemaVersion").getAsInt() != SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                "Unsupported reviewed form-variant schema: " + path
            );
        }
        if (!legacyCommit.equals(requiredString(reviewed, "legacyCommit"))) {
            throw new IllegalArgumentException(
                "Reviewed form variants use a different legacy commit"
            );
        }
        if (!"APPROVED_FOR_RUNTIME".equals(requiredString(reviewed, "reviewStatus"))) {
            throw new IllegalArgumentException(
                "Reviewed form variants are not approved for runtime use"
            );
        }
        List<ReviewedVariantAddition> additions = new ArrayList<>();
        Set<VariantKey> keys = new HashSet<>();
        for (JsonElement element : reviewed.getAsJsonArray("additions")) {
            JsonObject addition = element.getAsJsonObject();
            ReviewedVariantAddition parsed = new ReviewedVariantAddition(
                requiredString(addition, "batchId"),
                requiredString(addition, "materialId"),
                requiredString(addition, "formPath"),
                requiredString(addition, "obtainability"),
                requiredString(addition, "reason")
            );
            if (!keys.add(new VariantKey(parsed.materialId(), parsed.formPath()))) {
                throw new IllegalArgumentException(
                    "Duplicate reviewed form variant: " + parsed.materialId()
                        + "/" + parsed.formPath()
                );
            }
            additions.add(parsed);
        }
        return List.copyOf(additions);
    }

    static int validateReviewedVariantAdditions(Path path, String legacyCommit)
            throws IOException {
        return reviewedVariantAdditions(path, legacyCommit).size();
    }

    private static boolean condition(
        String expression,
        MaterialInfo material,
        Map<String, FormInfo> forms,
        Set<String> visiting
    ) {
        String value = stripOuter(expression == null ? "" : expression.strip());
        if (value.isBlank() || value.equals("ICondition.FALSE") || value.equals("FALSE")) {
            return false;
        }
        if (value.equals("ICondition.TRUE") || value.equals("TRUE")) {
            return true;
        }
        if (value.endsWith(".NOT")) {
            return !condition(value.substring(0, value.length() - 4), material, forms, visiting);
        }
        if (value.startsWith("new ")) {
            int open = value.indexOf('(');
            int close = matching(value, open, '(', ')');
            if (open < 0 || close < 0) {
                throw new IllegalArgumentException("Malformed OP condition: " + value);
            }
            String operator = value.substring(4, open).replace("<>", "").strip();
            List<String> arguments = splitTopLevel(value.substring(open + 1, close));
            List<Boolean> outcomes = arguments.stream()
                .map(argument -> condition(argument, material, forms, visiting)).toList();
            return switch (operator) {
                case "And" -> outcomes.stream().allMatch(Boolean::booleanValue);
                case "Or" -> outcomes.stream().anyMatch(Boolean::booleanValue);
                case "Nor" -> outcomes.stream().noneMatch(Boolean::booleanValue);
                case "Nand" -> !outcomes.stream().allMatch(Boolean::booleanValue);
                case "Xor" -> outcomes.stream().filter(Boolean::booleanValue).count() == 1;
                case "Equal" -> outcomes.stream().distinct().count() <= 1;
                default -> throw new IllegalArgumentException("Unsupported OP condition: " + value);
            };
        }
        Matcher numeric = Pattern.compile("(?:OreDictMaterialCondition\\.)?(type|qual|melt)(min|max)\\(([-0-9]+)\\)")
            .matcher(value);
        if (numeric.matches()) {
            long actual = switch (numeric.group(1)) {
                case "type" -> material.toolType();
                case "qual" -> material.toolQuality();
                case "melt" -> material.meltingPoint();
                default -> throw new IllegalStateException("Unreachable metric");
            };
            long expected = Long.parseLong(numeric.group(3));
            return numeric.group(2).equals("min") ? actual >= expected : actual <= expected;
        }
        String simple = value.replace("TD.ItemGenerator.", "")
            .replace("TD.Properties.", "")
            .replace("TD.Processing.", "");
        FormInfo referenced = forms.get(simple);
        if (referenced != null) {
            // A storage form conditioned on a host ore prefix (oreRaw -> blockRaw,
            // crateGtRaw -> crateGt64Raw) inherits the same registration boundary.
            if (isHostOrePrefix(referenced)) {
                return false;
            }
            if (!visiting.add(simple)) {
                throw new IllegalArgumentException("Cyclic OP condition: " + visiting);
            }
            boolean result = condition(referenced.condition(), material, forms, visiting);
            visiting.remove(simple);
            return result;
        }
        return material.capabilities().contains(simple);
    }

    private static boolean isHostOrePrefix(FormInfo form) {
        return !callBody(form.evidence(), "setOreStats").isEmpty();
    }

    private static Map<String, Set<String>> materialExceptions(Path opPath, String method)
            throws IOException {
        String source = JavaSourceSanitizer.stripComments(
            Files.readString(opPath, StandardCharsets.UTF_8)
        );
        Map<String, Set<String>> result = new LinkedHashMap<>();
        Pattern call = Pattern.compile("([A-Za-z_$][A-Za-z0-9_$]*)\\s*\\." + method + "\\s*\\(");
        Matcher matcher = call.matcher(source);
        while (matcher.find()) {
            int open = source.indexOf('(', matcher.start());
            int close = matching(source, open, '(', ')');
            if (close < 0) {
                throw new IllegalArgumentException("Unterminated OP " + method + " call");
            }
            Set<String> symbols = new LinkedHashSet<>();
            Matcher material = Pattern.compile("MT(?:\\.[A-Za-z_$][A-Za-z0-9_$]*)+")
                .matcher(source.substring(open + 1, close));
            while (material.find()) {
                symbols.add(material.group());
            }
            result.computeIfAbsent(matcher.group(1), ignored -> new LinkedHashSet<>())
                .addAll(symbols);
        }
        Map<String, Set<String>> immutable = new LinkedHashMap<>();
        result.forEach((key, value) -> immutable.put(key, Set.copyOf(value)));
        return Map.copyOf(immutable);
    }

    private static List<StandaloneInfo> standaloneItems(JsonArray candidates) {
        List<StandaloneInfo> result = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (JsonElement element : candidates) {
            JsonObject candidate = element.getAsJsonObject();
            String kind = requiredString(candidate, "kind");
            if (kind.equals("standalone-tool-registration")
                    || kind.equals("standalone-armour-registration")) {
                JsonObject source = candidate.getAsJsonObject("source");
                String legacyIdentity = requiredString(candidate, "legacyId");
                String family = kind.equals("standalone-tool-registration") ? "TOOL" : "ARMOR";
                String identityPath = legacyIdentity
                    .replaceFirst("^ToolsGT\\.", "")
                    .replaceFirst("^gt\\.armor\\.", "");
                String registryPath = "standalone_" + slug(family) + "_" + slug(identityPath);
                if (!ids.add(registryPath)) {
                    throw new IllegalArgumentException("Duplicate standalone item: " + registryPath);
                }
                String label = requiredString(candidate, "label");
                result.add(new StandaloneInfo(
                    requiredString(candidate, "entryKey"), registryPath,
                    legacyIdentity, label, chineseStandaloneName(family, label),
                    family, "DEFERRED_RECIPE", "VANILLA_DURABILITY", 1,
                    "gt6modern:standalone/" + slug(family),
                    source.get("line").getAsInt(), requiredString(source, "evidence")
                ));
                continue;
            }
            if (!kind.equals("multi-item-registration")) {
                continue;
            }
            JsonObject source = candidate.getAsJsonObject("source");
            String sourcePath = requiredString(source, "path");
            int line = source.get("line").getAsInt();
            String expression = requiredString(candidate, "legacyId");
            expression = expression.substring(expression.lastIndexOf(':') + 1);
            for (int meta : expandMeta(sourcePath, line, expression)) {
                String container = sourcePath.substring(sourcePath.lastIndexOf('/') + 1)
                    .replace(".java", "");
                String registryPath = "standalone_" + slug(container) + "_" + meta;
                if (!ids.add(registryPath)) {
                    throw new IllegalArgumentException("Duplicate standalone item: " + registryPath);
                }
                String label = requiredString(candidate, "label");
                String evidence = requiredString(source, "evidence");
                String family = standaloneFamily(container);
                // The registration scanner keeps the first literal of the VN[i] expression.
                // Restore only the ten Conveyor labels from pinned CS.VN and L51.
                boolean conveyor = container.equals("MultiItemTechnological") && meta >= 12040 && meta <= 12049;
                String chineseLabel;
                if (conveyor) {
                    String tier = List.of("ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "PUV1")
                        .get(meta - 12040);
                    label = "Compact Electric Conveyor (" + tier + ")";
                    chineseLabel = "紧凑型电动输送带（" + tier + "）";
                } else if (container.equals("MultiItemTechnological") && meta >= 12020 && meta <= 12029) {
                    String tier = List.of("ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "PUV1")
                        .get(meta - 12020);
                    label = "Compact Electric Pump (" + tier + ")";
                    chineseLabel = "紧凑型电动泵（" + tier + "）";
                } else {
                    chineseLabel = chineseStandaloneName(family, label);
                }
                // MultiItemRandomTools:64-74 alloy compounds and421-423 generator
                // modules are not durable tools; getDefaultStackLimit697-703 returns64.
                boolean statelessFormingItem = container.equals("MultiItemRandomTools")
                    && (meta >= 0 && meta <= 4 || meta >= 6000 && meta <= 6002);
                result.add(new StandaloneInfo(
                    requiredString(candidate, "entryKey"), registryPath,
                    container + ":" + meta, label, chineseLabel,
                    family, evidence.contains("TD.Creative.HIDDEN") ? "HIDDEN" : "DEFERRED_RECIPE",
                    statelessFormingItem ? "STATELESS_STANDALONE" : standaloneState(family),
                    statelessFormingItem ? 64 : family.equals("RANDOM_TOOL") ? 1 : 64,
                    "gt6modern:standalone/" + slug(family), line, evidence
                ));
            }
        }
        return result.stream().sorted(Comparator.comparing(StandaloneInfo::registryPath)).toList();
    }

    private static List<Integer> expandMeta(String sourcePath, int line, String expression) {
        if (expression.matches("[0-9]+")) {
            return List.of(Integer.parseInt(expression));
        }
        int count;
        if (sourcePath.endsWith("MultiItemBooks.java")) {
            count = 11;
        } else if (sourcePath.endsWith("MultiItemBottles.java")) {
            count = 16;
        } else if (sourcePath.endsWith("MultiItemTechnological.java")) {
            count = 10;
        } else if (sourcePath.endsWith("MultiItemRandomTools.java") && line >= 243 && line <= 260) {
            count = 16;
        } else if (sourcePath.endsWith("MultiItemRandomTools.java") && line >= 307 && line <= 327) {
            count = 9;
        } else {
            throw new IllegalArgumentException(
                "Unreviewed standalone item meta expression: " + sourcePath + ":" + line
                    + " " + expression
            );
        }
        List<Integer> values = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            int value;
            if (expression.equals("i")) {
                value = index;
            } else if (expression.matches("[0-9]+\\+i")) {
                value = Integer.parseInt(expression.substring(0, expression.indexOf('+'))) + index;
            } else if (expression.matches("[0-9]+\\+2\\*i")) {
                value = Integer.parseInt(expression.substring(0, expression.indexOf('+'))) + 2 * index;
            } else if (expression.matches("[0-9]+ \\+ i\\*100")) {
                value = Integer.parseInt(expression.substring(0, expression.indexOf(' '))) + 100 * index;
            } else if (expression.equals("mLastID+1")) {
                if (line == 244) value = 1001 + 2 * index;
                else if (line == 252) value = 1101 + 2 * index;
                else if (line == 260) value = 1133 + 2 * index;
                else if (line >= 310 && line <= 327) value = 2000 + 100 * index + line - 309;
                else throw new IllegalArgumentException("Unreviewed mLastID expansion at line " + line);
            } else {
                throw new IllegalArgumentException("Unreviewed meta expression: " + expression);
            }
            values.add(value);
        }
        return List.copyOf(values);
    }

    private static List<BlockInfo> blocks(JsonArray candidates, Path root) throws IOException {
        List<BlockInfo> result = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        String slabSourcePath = "src/main/java/gregapi/block/metatype/BlockMetaType.java";
        String slabSource = JavaSourceSanitizer.stripComments(Files.readString(
            root.resolve("legacy-reference").resolve(slabSourcePath)));
        String[] slabLines = slabSource.split("\\R", -1);
        int slabLine = -1;
        for (int index = 0; index < slabLines.length; index++) {
            if (slabLines[index].contains("makeSlab(") && slabLines[index].contains("SIDE_DOWN")) {
                if (slabLine != -1) throw new IllegalStateException("Ambiguous canonical wood slab factory");
                slabLine = index + 1;
            }
        }
        if (slabLine == -1 || !slabSource.contains("aName+\".slab.\"+aSlabType")) {
            throw new IllegalStateException("Pinned canonical slab source identity is unresolved");
        }
        for (JsonElement element : candidates) {
            JsonObject candidate = element.getAsJsonObject();
            String kind = requiredString(candidate, "kind");
            if (!kind.startsWith("block-registration:")) {
                continue;
            }
            JsonObject source = candidate.getAsJsonObject("source");
            String legacyId = requiredString(candidate, "legacyId");
            String registryPath = slug(legacyId.replaceFirst("^gt\\.block\\.", ""));
            if (!ids.add(registryPath)) {
                throw new IllegalArgumentException("Duplicate standalone block: " + registryPath);
            }
            String family = blockFamily(kind.substring("block-registration:".length()), legacyId);
            String label = title(registryPath);
            result.add(new BlockInfo(
                requiredString(candidate, "entryKey"), registryPath, legacyId,
                label, "GT6 " + label, family,
                family.equals("FLUID") ? "T127C" : family.equals("TRANSPORT") ? "T127D" : "DEFERRED_RECIPE",
                "BLOCK_ENTITY".equals(family) ? "BLOCK_ENTITY_OWNED" : "STATELESS_BLOCK",
                "gt6modern:blocks/" + slug(family),
                source.get("line").getAsInt(), requiredString(source, "evidence")
            ));
            // F04 reviewed narrow bridge: the four wood palettes call this inherited slab factory.
            // The remaining BlockMetaType families are not inferred or added here.
            if (Set.of("planks", "planks_fireproof", "planks2", "planks2_fireproof").contains(registryPath)) {
                String expectedClass = switch (registryPath) {
                    case "planks" -> "BlockTreePlanks";
                    case "planks_fireproof" -> "BlockTreePlanksFireProof";
                    case "planks2" -> "BlockTreePlanks2";
                    case "planks2_fireproof" -> "BlockTreePlanks2FireProof";
                    default -> throw new IllegalStateException(registryPath);
                };
                if (!kind.equals("block-registration:" + expectedClass)) {
                    throw new IllegalStateException("Wood slab source class mismatch: " + kind);
                }
                String slabPath = registryPath + "_slab";
                if (!ids.add(slabPath)) throw new IllegalArgumentException("Duplicate wood slab: " + slabPath);
                boolean blueSpruce = registryPath.startsWith("planks2");
                boolean fireproof = registryPath.endsWith("fireproof");
                String slabName = (fireproof ? "Fireproof " : "") + (blueSpruce ? "Blue Spruce" : "Wood") + " Slab";
                String chinese = (fireproof ? "防火" : "") + (blueSpruce ? "蓝云杉" : "木") + "台阶";
                result.add(new BlockInfo(requiredString(candidate, "entryKey") + "/slab.0",
                    slabPath, legacyId + ".slab.0", slabName, chinese, family,
                    "DEFERRED_RECIPE", "BLOCK_STATE_OWNED", "gt6modern:blocks/" + slug(family), slabLine,
                    slabSourcePath + " L" + slabLine + " makeSlab(SIDE_DOWN,this), inherited by " + expectedClass
                        + "; source canonical .slab.0 item; six world-side variants share that drop identity"));
            }
            if (Set.of("glass", "glass_glow", "asphalt", "cfoam", "concrete", "concrete_reinforced")
                    .contains(registryPath)) {
                String expectedClass = switch (registryPath) {
                    case "glass" -> "BlockGlassClear";
                    case "glass_glow" -> "BlockGlassGlow";
                    case "asphalt" -> "BlockAsphalt";
                    case "cfoam" -> "BlockCFoam";
                    case "concrete" -> "BlockConcrete";
                    case "concrete_reinforced" -> "BlockConcreteReinforced";
                    default -> throw new IllegalStateException(registryPath);
                };
                if (!kind.equals("block-registration:" + expectedClass)) {
                    throw new IllegalStateException("Colored slab source class mismatch: " + kind);
                }
                String slabPath = registryPath + "_slab";
                if (!ids.add(slabPath)) throw new IllegalArgumentException("Duplicate colored slab: " + slabPath);
                String slabName = title(registryPath) + " Slab";
                String chinese = switch (registryPath) {
                    case "glass" -> "玻璃台阶";
                    case "glass_glow" -> "发光玻璃台阶";
                    case "asphalt" -> "沥青台阶";
                    case "cfoam" -> "建筑泡沫台阶";
                    case "concrete" -> "混凝土台阶";
                    case "concrete_reinforced" -> "钢筋混凝土台阶";
                    default -> throw new IllegalStateException(registryPath);
                };
                result.add(new BlockInfo(requiredString(candidate, "entryKey") + "/slab.0",
                    slabPath, legacyId + ".slab.0", slabName, chinese, family,
                    "DEFERRED_RECIPE", "BLOCK_STATE_OWNED", "gt6modern:blocks/" + slug(family), slabLine,
                    slabSourcePath + " L" + slabLine + " makeSlab(SIDE_DOWN,this), inherited by " + expectedClass
                        + "; source canonical .slab.0 item; color and six world-side variants share that identity"));
            }
        }
        return result.stream().sorted(Comparator.comparing(BlockInfo::registryPath)).toList();
    }

    private static JsonObject catalogJson(
        String legacyCommit,
        List<FormInfo> forms,
        List<VariantInfo> variants,
        List<ReviewedVariantAddition> reviewedAdditions,
        List<StandaloneInfo> standalone,
        List<BlockInfo> blocks
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        root.addProperty("legacyCommit", legacyCommit);
        root.addProperty("formDefinitionCount", forms.size());
        root.addProperty("materialFormVariantCount", variants.size());
        root.addProperty("standaloneItemCount", standalone.size());
        root.addProperty("standaloneBlockCount", blocks.size());
        root.addProperty(
            "semantics",
            "Material/form availability is evaluated from pinned MT factory/property capabilities, exact OP conditions, force lists and blacklists, plus narrowly reviewed call-site additions; it is not a Cartesian product."
        );
        JsonObject variantRepresentation = new JsonObject();
        variantRepresentation.addProperty(
            "runtimeIdentity",
            "One form container plus a stable namespaced material Data Component; no numeric ordinals and no registry Cartesian product."
        );
        variantRepresentation.addProperty(
            "obtainability",
            "DEFERRED_RECIPE unless reviewedVariantAdditions records a narrower runtime source."
        );
        variantRepresentation.addProperty(
            "presentation",
            "Registry model and form translation are container-owned; material translation and tint are selected from the material identity."
        );
        root.add("variantRepresentation", variantRepresentation);
        root.add("forms", formJson(forms));
        root.add("materialFormVariants", variantJson(variants));
        root.add("reviewedVariantAdditions", reviewedVariantJson(reviewedAdditions));
        root.add("standaloneItems", standaloneJson(standalone));
        root.add("standaloneBlocks", blockJson(blocks));
        return root;
    }

    private static JsonObject summaryJson(
        String legacyCommit,
        List<FormInfo> forms,
        List<VariantInfo> variants,
        List<ReviewedVariantAddition> reviewedAdditions,
        List<StandaloneInfo> standalone,
        List<BlockInfo> blocks
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        root.addProperty("legacyCommit", legacyCommit);
        root.addProperty("formDefinitionCount", forms.size());
        root.addProperty("activeFormCount", forms.stream().filter(FormInfo::active).count());
        root.addProperty("unusedFormCount", forms.stream().filter(form -> !form.active()).count());
        root.addProperty("materialFormVariantCount", variants.size());
        root.addProperty("reviewedVariantAdditionCount", reviewedAdditions.size());
        root.addProperty("standaloneItemCount", standalone.size());
        root.addProperty("standaloneBlockCount", blocks.size());
        root.add("variantKindCounts", counts(variants, VariantInfo::kind));
        root.add("standaloneFamilyCounts", counts(standalone, StandaloneInfo::family));
        root.add("blockFamilyCounts", counts(blocks, BlockInfo::family));
        return root;
    }

    private static JsonObject resolutionJson(
        String legacyCommit,
        JsonArray forms,
        JsonArray items,
        JsonArray blocks
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", 1);
        root.addProperty("batchId", "t127b-complete-forms-items-blocks");
        root.addProperty("legacyCommit", legacyCommit);
        root.addProperty("reviewStatus", "APPROVED_FOR_COVERAGE");
        JsonArray entries = new JsonArray();
        addResolutions(entries, forms, "MIGRATED", "gt6modern:form_item_block_catalog/forms", false);
        addResolutions(entries, items, "PARTIALLY_MIGRATED", "gt6modern:form_item_block_catalog/items", false);
        addResolutions(entries, blocks, "PARTIALLY_MIGRATED", "gt6modern:form_item_block_catalog/blocks", false);
        root.add("entries", entries);
        return root;
    }

    private static void addResolutions(
        JsonArray output,
        JsonArray candidates,
        String resolution,
        String target,
        boolean decisionRequired
    ) {
        for (JsonElement element : candidates) {
            JsonObject candidate = element.getAsJsonObject();
            JsonObject row = new JsonObject();
            row.addProperty("sourceEntryKey", requiredString(candidate, "entryKey"));
            row.addProperty("resolution", resolution);
            row.addProperty("target", target);
            if (decisionRequired) {
                row.addProperty("decision", "D071");
            }
            row.addProperty(
                "evidence",
                "T127B catalog records the reviewed identity, source provenance, runtime owner, obtainability and item-state classification; behavior owned by T127C-G remains explicitly in progress."
            );
            JsonArray tests = new JsonArray();
            tests.add("LegacyFormContentCatalogGeneratorTest");
            tests.add("CompleteContentCatalogTest");
            row.add("testEvidence", tests);
            output.add(row);
        }
    }

    private static String tsv(
        List<FormInfo> forms,
        List<VariantInfo> variants,
        List<StandaloneInfo> standalone,
        List<BlockInfo> blocks
    ) {
        StringBuilder out = new StringBuilder("schemaVersion\t2\n");
        forms.forEach(form -> row(out, "FORM", List.of(
            form.modernPath(), form.legacyId(), Boolean.toString(form.active()),
            form.category(), form.preMaterial(), form.postMaterial(), form.condition(),
            form.amountExpression(), Integer.toString(form.stackSize()), form.kind(),
            String.join("\u001f", form.tags().stream().sorted().toList()), form.sourceEntryKey(),
            form.weightExpression()
        )));
        variantsByMaterial(variants).forEach((materialId, materialVariants) -> row(
            out,
            "VARIANTS",
            List.of(
                materialId,
                materialVariants.stream().map(VariantInfo::formPath)
                    .collect(java.util.stream.Collectors.joining("\u001f")),
                Integer.toString(materialVariants.size()),
                "DEFERRED_RECIPE",
                "MATERIAL_COMPONENT",
                "CAPABILITY_DERIVED",
                "",
                "",
                "",
                "",
                "",
                ""
            )
        ));
        standalone.forEach(item -> row(out, "ITEM", List.of(
            item.registryPath(), item.legacyIdentity(), item.enUs(), item.zhCn(), item.family(),
            item.obtainability(), item.stateOwnership(), Integer.toString(item.stackSize()),
            item.commonTag(), item.sourceEntryKey(), Integer.toString(item.sourceLine()), item.evidence()
        )));
        blocks.forEach(block -> row(out, "BLOCK", List.of(
            block.registryPath(), block.legacyIdentity(), block.enUs(), block.zhCn(), block.family(),
            block.obtainability(), block.stateOwnership(), block.commonTag(),
            block.sourceEntryKey(), Integer.toString(block.sourceLine()), block.evidence(), ""
        )));
        return out.toString();
    }

    private static void row(StringBuilder out, String type, List<String> fields) {
        int expected = "FORM".equals(type) ? 13 : 12;
        if (fields.size() != expected) {
            throw new IllegalArgumentException(
                "Catalog rows require " + expected + " fields for " + type
            );
        }
        out.append(type);
        fields.forEach(field -> out.append('\t').append(encode(field)));
        out.append('\n');
    }

    private static JsonArray formJson(List<FormInfo> forms) {
        JsonArray array = new JsonArray();
        forms.forEach(form -> {
            JsonObject row = new JsonObject();
            row.addProperty("sourceEntryKey", form.sourceEntryKey());
            row.addProperty("legacyId", form.legacyId());
            row.addProperty("modernPath", form.modernPath());
            row.addProperty("active", form.active());
            row.addProperty("category", form.category());
            row.addProperty("preMaterial", form.preMaterial());
            row.addProperty("postMaterial", form.postMaterial());
            row.addProperty("condition", form.condition());
            row.addProperty("amountExpression", form.amountExpression());
            row.addProperty("weightExpression", form.weightExpression());
            row.addProperty("stackSize", form.stackSize());
            row.addProperty("kind", form.kind());
            row.add("tags", strings(form.tags()));
            row.add("source", source(form.sourceLine(), form.evidence()));
            array.add(row);
        });
        return array;
    }

    private static JsonArray variantJson(List<VariantInfo> variants) {
        JsonArray array = new JsonArray();
        variantsByMaterial(variants).forEach((materialId, materialVariants) -> {
            JsonObject row = new JsonObject();
            row.addProperty("materialId", materialId);
            row.addProperty("variantCount", materialVariants.size());
            JsonArray formPaths = new JsonArray();
            materialVariants.stream().map(VariantInfo::formPath).sorted().forEach(formPaths::add);
            row.add("formPaths", formPaths);
            array.add(row);
        });
        return array;
    }

    private static JsonArray reviewedVariantJson(
        List<ReviewedVariantAddition> reviewedAdditions
    ) {
        JsonArray array = new JsonArray();
        reviewedAdditions.stream()
            .sorted(Comparator.comparing(ReviewedVariantAddition::materialId)
                .thenComparing(ReviewedVariantAddition::formPath))
            .forEach(addition -> {
                JsonObject row = new JsonObject();
                row.addProperty("batchId", addition.batchId());
                row.addProperty("materialId", addition.materialId());
                row.addProperty("formPath", addition.formPath());
                row.addProperty("obtainability", addition.obtainability());
                row.addProperty("reason", addition.reason());
                array.add(row);
            });
        return array;
    }

    private static Map<String, List<VariantInfo>> variantsByMaterial(
        List<VariantInfo> variants
    ) {
        Map<String, List<VariantInfo>> grouped = new TreeMap<>();
        variants.forEach(variant -> grouped.computeIfAbsent(
            variant.materialId(), ignored -> new ArrayList<>()
        ).add(variant));
        grouped.replaceAll((ignored, values) -> values.stream()
            .sorted(Comparator.comparing(VariantInfo::formPath)).toList());
        return grouped;
    }

    private static JsonArray standaloneJson(List<StandaloneInfo> items) {
        JsonArray array = new JsonArray();
        items.forEach(item -> {
            JsonObject row = new JsonObject();
            row.addProperty("sourceEntryKey", item.sourceEntryKey());
            row.addProperty("registryId", "gt6modern:" + item.registryPath());
            row.addProperty("legacyIdentity", item.legacyIdentity());
            row.addProperty("enUs", item.enUs());
            row.addProperty("zhCn", item.zhCn());
            row.addProperty("family", item.family());
            row.addProperty("obtainability", item.obtainability());
            row.addProperty("stateOwnership", item.stateOwnership());
            row.addProperty("stackSize", item.stackSize());
            row.addProperty("commonTag", item.commonTag());
            row.add("source", source(item.sourceLine(), item.evidence()));
            array.add(row);
        });
        return array;
    }

    private static JsonArray blockJson(List<BlockInfo> blocks) {
        JsonArray array = new JsonArray();
        blocks.forEach(block -> {
            JsonObject row = new JsonObject();
            row.addProperty("sourceEntryKey", block.sourceEntryKey());
            row.addProperty("registryId", "gt6modern:" + block.registryPath());
            row.addProperty("legacyIdentity", block.legacyIdentity());
            row.addProperty("enUs", block.enUs());
            row.addProperty("zhCn", block.zhCn());
            row.addProperty("family", block.family());
            row.addProperty("obtainability", block.obtainability());
            row.addProperty("stateOwnership", block.stateOwnership());
            row.addProperty("commonTag", block.commonTag());
            row.add("source", source(block.sourceLine(), block.evidence()));
            array.add(row);
        });
        return array;
    }

    private static JsonObject source(int line, String evidence) {
        JsonObject source = new JsonObject();
        source.addProperty("line", line);
        source.addProperty("evidence", evidence);
        return source;
    }

    private static String formKind(String id, Set<String> tags) {
        String lower = id.toLowerCase(Locale.ROOT);
        if (lower.startsWith("armor")) return "ARMOR";
        if (lower.startsWith("tool") || lower.startsWith("arrow") || lower.startsWith("bullet")) return "TOOL";
        if (tags.contains("BLOCK_BASED") || tags.contains("STORAGE_BASED")
                || lower.startsWith("block") || lower.startsWith("crate")
                || lower.startsWith("ore")) return "BLOCK";
        return "ITEM";
    }

    private static String stateOwnership(FormInfo form) {
        return switch (form.kind()) {
            case "TOOL", "ARMOR" -> "VANILLA_DURABILITY";
            default -> "STATELESS_MATERIAL_FORM";
        };
    }

    private static String commonTag(FormInfo form, String materialPath) {
        return "c:" + plural(slug(form.legacyId())) + "/" + materialPath;
    }

    private static String plural(String value) {
        return value.endsWith("s") ? value : value + "s";
    }

    private static String displayName(FormInfo form, String material) {
        String name = (form.preMaterial() + material + form.postMaterial()).strip();
        return name.isBlank() ? material + " " + title(form.modernPath()) : name;
    }

    private static String standaloneFamily(String container) {
        return switch (container) {
            case "MultiItemBooks" -> "BOOK";
            case "MultiItemBottles" -> "BOTTLE";
            case "MultiItemCans" -> "CAN";
            case "MultiItemFood" -> "FOOD";
            case "MultiItemRandomTools" -> "RANDOM_TOOL";
            case "MultiItemTechnological" -> "TECH_COMPONENT";
            default -> throw new IllegalArgumentException("Unknown standalone family: " + container);
        };
    }

    private static String chineseStandaloneName(String family, String label) {
        String prefix = switch (family) {
            case "BOOK" -> "GT6书籍：";
            case "BOTTLE" -> "GT6瓶装物品：";
            case "CAN" -> "GT6罐装物品：";
            case "FOOD" -> "GT6食物：";
            case "RANDOM_TOOL", "TOOL" -> "GT6工具：";
            case "ARMOR" -> "GT6护甲：";
            case "TECH_COMPONENT" -> "GT6技术部件：";
            default -> "GT6物品：";
        };
        return prefix + label;
    }

    private static String standaloneState(String family) {
        return switch (family) {
            case "BOTTLE", "CAN" -> "VANILLA_CONTAINER_COMPONENT";
            case "BOOK" -> "VANILLA_BOOK_COMPONENT";
            case "RANDOM_TOOL" -> "VANILLA_DURABILITY";
            default -> "STATELESS_STANDALONE";
        };
    }

    private static String blockFamily(String className, String legacyId) {
        String lower = (className + " " + legacyId).toLowerCase(Locale.ROOT);
        if (lower.contains("fluid") || lower.contains("ocean") || lower.contains("river")) return "FLUID";
        if (lower.contains("rail") || lower.contains("pipe") || lower.contains("wire")) return "TRANSPORT";
        if (lower.contains("ore")) return "ORE";
        if (lower.contains("tree") || lower.contains("flower") || lower.contains("grass")
                || lower.contains("swamp") || lower.contains("bale")) return "WORLD_CONTENT";
        return "BUILDING";
    }

    private static Map<String, MaterialInfo> materialSymbolIndex(List<MaterialInfo> materials) {
        Map<String, MaterialInfo> result = new HashMap<>();
        for (MaterialInfo material : materials) {
            result.put(material.legacySymbol(), material);
            result.put(material.legacySymbol().substring(material.legacySymbol().lastIndexOf('.') + 1), material);
        }
        return Map.copyOf(result);
    }

    private static boolean references(
        Set<String> symbols,
        MaterialInfo material,
        Map<String, MaterialInfo> materialsBySymbol
    ) {
        if (symbols == null) return false;
        for (String symbol : symbols) {
            MaterialInfo referenced = materialsBySymbol.get(symbol);
            if (referenced != null && referenced.modernId().equals(material.modernId())) {
                return true;
            }
        }
        return false;
    }

    private static long metric(
        JsonObject identity,
        List<PropertyCall> calls,
        String callName,
        int argument,
        long fallback
    ) {
        for (int index = calls.size() - 1; index >= 0; index--) {
            PropertyCall call = calls.get(index);
            if (call.name().equals(callName) && call.arguments().size() > argument) {
                Long parsed = integer(call.arguments().get(argument));
                if (parsed != null) return parsed;
            }
        }
        String definition = requiredString(identity, "normalizedDefinition");
        Matcher matcher = Pattern.compile("\\." + callName + "\\(([-0-9]+)(?:,([^)]*))?\\)")
            .matcher(definition);
        long value = fallback;
        while (matcher.find()) {
            List<String> args = splitTopLevel(matcher.group().substring(
                matcher.group().indexOf('(') + 1, matcher.group().length() - 1
            ));
            if (args.size() > argument) {
                Long parsed = integer(args.get(argument));
                if (parsed != null) value = parsed;
            }
        }
        return value;
    }

    private static long meltingPoint(JsonObject identity, List<PropertyCall> calls) {
        long explicit = metric(identity, calls, "heat", 0, Long.MIN_VALUE);
        if (explicit != Long.MIN_VALUE) return explicit;
        List<String> args = strings(identity.getAsJsonArray("factoryArgumentExpressions"));
        String factory = requiredString(identity, "factory");
        if (Set.of("element", "actinide", "alkali", "alkaline", "diatomic", "diatomicgas",
                "lanthanide", "metalloid", "noblegas", "noblemetal", "platingroup",
                "polyatomic", "posttrans", "precmetal", "refractmetal", "transmetal")
                .contains(factory) && args.size() > 5) {
            Long parsed = integer(args.get(5));
            if (parsed != null) return parsed;
        }
        return 1000;
    }

    private static List<String> callArguments(String source, String method) {
        String body = callBody(source, method);
        return body.isBlank() ? List.of() : splitTopLevel(body);
    }

    private static String callBody(String source, String method) {
        int name = source.indexOf(method + "(");
        if (name < 0) return "";
        int open = source.indexOf('(', name + method.length());
        int close = matching(source, open, '(', ')');
        if (close < 0) throw new IllegalArgumentException("Unterminated " + method + " in " + source);
        return source.substring(open + 1, close).strip();
    }

    private static List<String> splitTopLevel(String value) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        int parentheses = 0;
        int brackets = 0;
        int braces = 0;
        boolean string = false;
        boolean escaped = false;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (string) {
                if (escaped) escaped = false;
                else if (current == '\\') escaped = true;
                else if (current == '"') string = false;
                continue;
            }
            if (current == '"') string = true;
            else if (current == '(') parentheses++;
            else if (current == ')') parentheses--;
            else if (current == '[') brackets++;
            else if (current == ']') brackets--;
            else if (current == '{') braces++;
            else if (current == '}') braces--;
            else if (current == ',' && parentheses == 0 && brackets == 0 && braces == 0) {
                parts.add(value.substring(start, index).strip());
                start = index + 1;
            }
        }
        parts.add(value.substring(start).strip());
        return parts.stream().filter(part -> !part.isBlank()).toList();
    }

    private static int matching(String value, int open, char opening, char closing) {
        if (open < 0) return -1;
        int depth = 0;
        boolean string = false;
        boolean escaped = false;
        for (int index = open; index < value.length(); index++) {
            char current = value.charAt(index);
            if (string) {
                if (escaped) escaped = false;
                else if (current == '\\') escaped = true;
                else if (current == '"') string = false;
                continue;
            }
            if (current == '"') string = true;
            else if (current == opening) depth++;
            else if (current == closing && --depth == 0) return index;
        }
        return -1;
    }

    private static String stripOuter(String value) {
        String result = value;
        while (result.startsWith("(") && matching(result, 0, '(', ')') == result.length() - 1) {
            result = result.substring(1, result.length() - 1).strip();
        }
        return result;
    }

    private static Set<String> tokens(String value) {
        Set<String> result = new LinkedHashSet<>();
        Matcher matcher = TOKEN.matcher(value == null ? "" : value);
        while (matcher.find()) result.add(matcher.group(1));
        return result;
    }

    private static Set<String> set(String values) {
        return Set.of(values.split(" "));
    }

    private static Set<String> union(Set<String> first, Set<String> second) {
        Set<String> result = new LinkedHashSet<>(first);
        result.addAll(second);
        return Set.copyOf(result);
    }

    private static Long integer(String expression) {
        String value = expression.strip().replace("L", "");
        return value.matches("-?[0-9]+") ? Long.parseLong(value) : null;
    }

    private static int parseInt(String expression, int fallback) {
        Long parsed = integer(expression == null || expression.isBlank() ? "" : expression);
        if (parsed == null || parsed < 1 || parsed > 64) return fallback;
        return parsed.intValue();
    }

    private static String unquote(String value) {
        String stripped = value.strip();
        if (stripped.length() >= 2 && stripped.startsWith("\"") && stripped.endsWith("\"")) {
            return stripped.substring(1, stripped.length() - 1)
                .replace("\\\"", "\"").replace("\\\\", "\\");
        }
        return stripped;
    }

    private static String slug(String value) {
        String separated = CAMEL_BOUNDARY.matcher(value).replaceAll("$1_$2");
        String result = separated.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_")
            .replaceAll("^_+|_+$", "");
        if (result.isBlank()) throw new IllegalArgumentException("Cannot slug: " + value);
        return result;
    }

    private static String title(String value) {
        StringBuilder result = new StringBuilder();
        for (String part : value.split("_")) {
            if (!part.isBlank()) {
                if (!result.isEmpty()) result.append(' ');
                result.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
            }
        }
        return result.toString();
    }

    private static <T> JsonObject counts(List<T> values, java.util.function.Function<T, String> classifier) {
        Map<String, Long> counts = new TreeMap<>();
        values.forEach(value -> counts.merge(classifier.apply(value), 1L, Long::sum));
        JsonObject result = new JsonObject();
        counts.forEach(result::addProperty);
        return result;
    }

    private static List<String> strings(JsonArray values) {
        List<String> result = new ArrayList<>();
        values.forEach(value -> result.add(value.getAsString()));
        return List.copyOf(result);
    }

    private static JsonArray strings(Collection<String> values) {
        JsonArray result = new JsonArray();
        values.stream().sorted().forEach(result::add);
        return result;
    }

    private static String encode(String value) {
        if (value.isEmpty()) {
            return "-";
        }
        return Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static JsonObject loadObject(Path path) throws IOException {
        if (!Files.isRegularFile(path)) throw new IllegalArgumentException("Missing JSON: " + path);
        JsonElement parsed = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
        if (!parsed.isJsonObject()) throw new IllegalArgumentException("JSON root must be object: " + path);
        return parsed.getAsJsonObject();
    }

    private static String requiredString(JsonObject object, String key) {
        if (!object.has(key) || !object.get(key).isJsonPrimitive()) {
            throw new IllegalArgumentException("Missing string field: " + key);
        }
        return object.get(key).getAsString();
    }

    private static String json(JsonObject object) {
        return GSON.toJson(object) + "\n";
    }

    private static String sha256(String text) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    record GeneratedFiles(Map<String, String> files) {
        GeneratedFiles {
            files = Map.copyOf(files);
        }

        void writeTo(Path root) throws IOException {
            for (Map.Entry<String, String> file : files.entrySet()) {
                Path target = root.resolve(file.getKey());
                Files.createDirectories(target.getParent());
                Files.writeString(target, file.getValue(), StandardCharsets.UTF_8);
            }
        }

        void verifyAgainst(Path root) throws IOException {
            for (Map.Entry<String, String> file : files.entrySet()) {
                Path target = root.resolve(file.getKey());
                if (!Files.isRegularFile(target)
                        || !Files.readString(target, StandardCharsets.UTF_8).equals(file.getValue())) {
                    throw new IllegalStateException(
                        "Stale T127B catalog file: " + target
                            + " (run :migration-tools:generateFormContentCatalog)"
                    );
                }
            }
        }

        String digest() {
            StringBuilder joined = new StringBuilder();
            files.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry ->
                joined.append(entry.getKey()).append('\0').append(entry.getValue()).append('\0')
            );
            return sha256(joined.toString());
        }
    }

    private record PropertyCall(String name, List<String> arguments) {
    }

    private record ToolMetric(Long typeValue, Long qualityValue) {
        private static final ToolMetric NONE = new ToolMetric(null, null);

        ToolMetric merge(ToolMetric override) {
            return new ToolMetric(
                override.typeValue == null ? typeValue : override.typeValue,
                override.qualityValue == null ? qualityValue : override.qualityValue
            );
        }

        long type() {
            return typeValue == null ? 0 : typeValue;
        }

        long quality() {
            return qualityValue == null ? 0 : qualityValue;
        }
    }

    private record MaterialInfo(
        String modernId,
        String legacySymbol,
        String englishName,
        String factory,
        String ownership,
        List<String> factoryArguments,
        List<PropertyCall> propertyCalls,
        Set<String> capabilities,
        long toolType,
        long toolQuality,
        long meltingPoint
    ) {
        MaterialInfo withCapabilities(Set<String> values) {
            return new MaterialInfo(
                modernId, legacySymbol, englishName, factory, ownership,
                factoryArguments, propertyCalls, values, toolType, toolQuality, meltingPoint
            );
        }
    }

    private record FormInfo(
        String sourceEntryKey,
        String legacyId,
        String modernPath,
        boolean active,
        String category,
        String preMaterial,
        String postMaterial,
        String condition,
        String amountExpression,
        String weightExpression,
        int stackSize,
        String kind,
        Set<String> tags,
        int sourceLine,
        String evidence
    ) {
    }

    private record VariantInfo(
        String materialId,
        String formPath,
        String registryPath,
        String kind,
        int stackSize,
        String category,
        String enUs,
        String zhCn,
        String obtainability,
        String stateOwnership,
        String commonTag,
        String sourceEntryKey
    ) {
    }

    private record VariantKey(String materialId, String formPath) {
    }

    private record ReviewedVariantAddition(
        String batchId,
        String materialId,
        String formPath,
        String obtainability,
        String reason
    ) {
        ReviewedVariantAddition {
            if (batchId.isBlank() || materialId.isBlank() || formPath.isBlank()
                    || obtainability.isBlank() || reason.isBlank()) {
                throw new IllegalArgumentException(
                    "Reviewed form-variant fields must not be blank"
                );
            }
            if (!materialId.startsWith("gt6modern:")
                    || !formPath.matches("[a-z0-9_./-]+")) {
                throw new IllegalArgumentException(
                    "Reviewed form variant uses an invalid material/form identity: "
                        + materialId + "/" + formPath
                );
            }
        }
    }

    private record StandaloneInfo(
        String sourceEntryKey,
        String registryPath,
        String legacyIdentity,
        String enUs,
        String zhCn,
        String family,
        String obtainability,
        String stateOwnership,
        int stackSize,
        String commonTag,
        int sourceLine,
        String evidence
    ) {
    }

    private record BlockInfo(
        String sourceEntryKey,
        String registryPath,
        String legacyIdentity,
        String enUs,
        String zhCn,
        String family,
        String obtainability,
        String stateOwnership,
        String commonTag,
        int sourceLine,
        String evidence
    ) {
    }

    private record Cli(String operation, Path repoRoot) {
        private static Cli parse(String[] args) {
            if (args.length != 3 || (!args[0].equals("generate") && !args[0].equals("verify"))
                    || !args[1].equals("--repo-root")) {
                throw new IllegalArgumentException("Usage: generate|verify --repo-root PATH");
            }
            return new Cli(args[0], Path.of(args[2]));
        }
    }
}
