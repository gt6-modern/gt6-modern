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
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Generates the complete T127A identity/property/alias catalog from the pinned GT6 source. */
public final class LegacyMaterialCatalogGenerator {
    public static final int SCHEMA_VERSION = 1;
    private static final String RESOLUTION_FILE =
        "migration/resolutions/002-t127a-material-catalog.json";
    private static final String LIST_SEPARATOR = "\u001f";
    private static final Pattern CAMEL_BOUNDARY = Pattern.compile("([a-z0-9])([A-Z])");
    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    private LegacyMaterialCatalogGenerator() {
    }

    public static void main(String[] args) throws Exception {
        Cli cli = Cli.parse(args);
        GeneratedFiles generated = generate(cli.repoRoot(), cli.legacyRoot());
        if (cli.operation().equals("generate")) {
            generated.writeTo(cli.repoRoot());
            System.out.printf(Locale.ROOT, "Generated T127A material catalog (%s).%n", generated.digest());
        } else {
            generated.verifyAgainst(cli.repoRoot());
            System.out.printf(Locale.ROOT, "Verified T127A material catalog (%s).%n", generated.digest());
        }
    }

    static GeneratedFiles generate(Path repoRoot, Path legacyRoot) throws IOException {
        Path root = repoRoot.toAbsolutePath().normalize();
        Path legacy = legacyRoot.toAbsolutePath().normalize();
        JsonObject inventory = loadObject(root.resolve("migration/generated/legacy-inventory.json"));
        String legacyCommit = requiredString(inventory, "legacyCommit");
        List<InventoryMaterial> inventoryMaterials = inventoryMaterials(inventory);
        LegacyMaterialParser.ParsedCatalog parsed = LegacyMaterialParser.parse(
            legacy.resolve("src/main/java/gregapi/data/MT.java")
        );
        Map<String, InventoryMaterial> inventoryByMatch = new LinkedHashMap<>();
        for (InventoryMaterial material : inventoryMaterials) {
            String key = matchKey(material.factory(), material.oreDictionaryName(), material.line());
            if (inventoryByMatch.put(key, material) != null) {
                throw new IllegalArgumentException("Ambiguous T120 material match: " + key);
            }
        }

        Map<String, LegacyMaterialParser.ParsedMaterial> parsedBySource = new LinkedHashMap<>();
        for (LegacyMaterialParser.ParsedMaterial material : parsed.materials()) {
            String key = matchKey(material.factory(), material.oreDictionaryName(), material.line());
            InventoryMaterial candidate = inventoryByMatch.get(key);
            if (candidate == null) {
                throw new IllegalArgumentException(
                    "Material declaration is absent from T120: " + material.qualifiedSymbol()
                        + " (" + key + ")"
                );
            }
            if (parsedBySource.put(candidate.sourceEntryKey(), material) != null) {
                throw new IllegalArgumentException("T120 material matched twice: " + candidate.sourceEntryKey());
            }
        }
        if (parsedBySource.size() != inventoryMaterials.size()) {
            Set<String> missing = new LinkedHashSet<>();
            inventoryMaterials.stream().map(InventoryMaterial::sourceEntryKey).forEach(missing::add);
            missing.removeAll(parsedBySource.keySet());
            throw new IllegalArgumentException("Unmapped T120 materials: " + missing);
        }

        List<CatalogMaterial> materials = assignModernIds(parsedBySource, inventoryMaterials);
        JsonObject catalog = catalogJson(legacyCommit, materials, parsed);
        JsonObject summary = summaryJson(legacyCommit, materials, parsed);
        String tsv = catalogTsv(materials);
        String factoryProfilesTsv = factoryProfilesTsv(parsed.factoryProfiles());
        JsonObject resolutions = resolutionJson(
            root, legacyCommit, materials, existingResolutionKeys(root)
        );

        Map<String, String> files = new LinkedHashMap<>();
        files.put("migration/generated/material-catalog.json", json(catalog));
        files.put("migration/generated/material-catalog-summary.json", json(summary));
        files.put(
            "core/src/main/resources/org/gt6modern/core/material/generated/material-catalog.tsv",
            tsv
        );
        files.put(
            "core/src/main/resources/org/gt6modern/core/material/generated/material-factory-profiles.tsv",
            factoryProfilesTsv
        );
        files.put(RESOLUTION_FILE, json(resolutions));
        return new GeneratedFiles(files);
    }

    private static List<CatalogMaterial> assignModernIds(
        Map<String, LegacyMaterialParser.ParsedMaterial> parsedBySource,
        List<InventoryMaterial> inventoryMaterials
    ) {
        List<MaterialDraft> drafts = new ArrayList<>();
        for (InventoryMaterial candidate : inventoryMaterials) {
            LegacyMaterialParser.ParsedMaterial parsed = parsedBySource.get(candidate.sourceEntryKey());
            String ownership = ownership(parsed);
            String prefix = switch (ownership) {
                case "TECHNICAL" -> "technical/";
                case "PHASE_13_COMPATIBILITY" -> "compat/";
                default -> "";
            };
            drafts.add(new MaterialDraft(
                candidate,
                parsed,
                prefix + slug(parsed.oreDictionaryName()),
                family(parsed, ownership),
                ownership,
                ownership.equals("PHASE_13_COMPATIBILITY") ? "PHASE_13_COMPAT" : "MIGRATED"
            ));
        }

        Map<String, Long> baseCounts = drafts.stream().collect(java.util.stream.Collectors.groupingBy(
            MaterialDraft::baseModernPath,
            TreeMap::new,
            java.util.stream.Collectors.counting()
        ));
        Set<String> assigned = new HashSet<>();
        List<CatalogMaterial> result = new ArrayList<>();
        for (MaterialDraft draft : drafts.stream()
                .sorted(Comparator.comparing(value -> value.parsed().qualifiedSymbol())).toList()) {
            String path = draft.baseModernPath();
            if (baseCounts.get(path) > 1) {
                path += "_" + slug(draft.parsed().symbol());
            }
            if (!assigned.add(path)) {
                throw new IllegalArgumentException("Duplicate modern material path: " + path);
            }
            result.add(new CatalogMaterial(
                draft.candidate(), draft.parsed(), "gt6modern:" + path,
                draft.family(), draft.ownership(), draft.resolution(),
                sha256(draft.parsed().normalizedExpression())
            ));
        }
        return result.stream().sorted(Comparator.comparing(CatalogMaterial::modernId)).toList();
    }

    private static JsonObject catalogJson(
        String legacyCommit,
        List<CatalogMaterial> materials,
        LegacyMaterialParser.ParsedCatalog parsed
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        root.addProperty("legacyCommit", legacyCommit);
        root.addProperty("identityCount", materials.size());
        root.addProperty("internalAliasCount", parsed.aliases().stream()
            .filter(alias -> alias.resolution().equals("CANONICAL_ALIAS")).count());
        root.addProperty("compatibilityAliasCount", parsed.aliases().stream()
            .filter(alias -> alias.resolution().equals("PHASE_13_COMPAT")).count());
        root.addProperty("factoryProfileCount", parsed.factoryProfiles().size());
        root.addProperty(
            "semantics",
            "Factory arguments and every chained property call are preserved as exact normalized expressions; forms are intentionally deferred to T127B."
        );

        JsonArray identities = new JsonArray();
        for (CatalogMaterial material : materials) {
            JsonObject item = new JsonObject();
            item.addProperty("sourceEntryKey", material.candidate().sourceEntryKey());
            item.addProperty("modernId", material.modernId());
            item.addProperty("legacySymbol", material.parsed().qualifiedSymbol());
            item.addProperty("legacyId", material.candidate().legacyId());
            item.addProperty("oreDictionaryName", material.parsed().oreDictionaryName());
            item.addProperty("factory", material.parsed().factory());
            item.addProperty("family", material.family());
            item.addProperty("ownership", material.ownership());
            item.addProperty("resolution", material.resolution());
            item.add("aliases", strings(material.parsed().aliases()));
            item.add("factoryArgumentExpressions", strings(material.parsed().factoryArguments()));
            JsonArray calls = new JsonArray();
            for (LegacyMaterialParser.PropertyCall call : material.parsed().propertyCalls()) {
                JsonObject property = new JsonObject();
                property.addProperty("name", call.name());
                property.add("argumentExpressions", strings(call.arguments()));
                calls.add(property);
            }
            item.add("propertyCalls", calls);
            item.addProperty("normalizedDefinition", material.parsed().normalizedExpression());
            item.addProperty("definitionSha256", material.definitionSha256());
            JsonObject source = new JsonObject();
            source.addProperty("path", "src/main/java/gregapi/data/MT.java");
            source.addProperty("line", material.candidate().line());
            source.addProperty("evidence", material.candidate().evidence());
            item.add("source", source);
            identities.add(item);
        }
        root.add("identities", identities);

        JsonArray aliases = new JsonArray();
        parsed.aliases().forEach(alias -> {
            JsonObject item = new JsonObject();
            item.addProperty("alias", alias.alias());
            item.addProperty("target", alias.target());
            item.addProperty("resolution", alias.resolution());
            item.addProperty("line", alias.line());
            item.addProperty("evidence", LegacyMaterialParser.normalize(alias.sourceLine()));
            aliases.add(item);
        });
        root.add("aliasResolutions", aliases);

        JsonArray profiles = new JsonArray();
        parsed.factoryProfiles().forEach(profile -> {
            JsonObject item = new JsonObject();
            item.addProperty("factory", profile.factory());
            item.addProperty("line", profile.line());
            item.addProperty("normalizedSource", profile.normalizedSource());
            item.addProperty("sha256", sha256(profile.normalizedSource()));
            profiles.add(item);
        });
        root.add("factoryProfiles", profiles);
        return root;
    }

    private static JsonObject summaryJson(
        String legacyCommit,
        List<CatalogMaterial> materials,
        LegacyMaterialParser.ParsedCatalog parsed
    ) {
        JsonObject summary = new JsonObject();
        summary.addProperty("schemaVersion", SCHEMA_VERSION);
        summary.addProperty("legacyCommit", legacyCommit);
        summary.addProperty("identityCount", materials.size());
        summary.addProperty("aliasResolutionCount", parsed.aliases().size());
        summary.addProperty("factoryProfileCount", parsed.factoryProfiles().size());
        summary.add("familyCounts", counts(materials, CatalogMaterial::family));
        summary.add("ownershipCounts", counts(materials, CatalogMaterial::ownership));
        summary.add("resolutionCounts", counts(materials, CatalogMaterial::resolution));
        summary.addProperty("unmappedInventoryCount", 0);
        summary.addProperty("ambiguousIdentityCount", 0);
        summary.addProperty("unresolvedInternalAliasCount", 0);
        return summary;
    }

    private static JsonObject resolutionJson(
        Path root,
        String legacyCommit,
        List<CatalogMaterial> materials,
        Set<String> existingKeys
    ) {
        JsonObject batch = new JsonObject();
        batch.addProperty("schemaVersion", 1);
        batch.addProperty("batchId", "t127a-complete-material-catalog");
        batch.addProperty("legacyCommit", legacyCommit);
        batch.addProperty("reviewStatus", "APPROVED_FOR_COVERAGE");
        JsonArray entries = new JsonArray();
        for (CatalogMaterial material : materials) {
            if (existingKeys.contains(material.candidate().sourceEntryKey())) {
                continue;
            }
            JsonObject entry = new JsonObject();
            entry.addProperty("sourceEntryKey", material.candidate().sourceEntryKey());
            entry.addProperty("resolution", material.resolution());
            if (material.resolution().equals("MIGRATED")) {
                entry.addProperty("target", material.modernId().replace(":", ":material_catalog/"));
                entry.addProperty(
                    "evidence",
                    "T127A catalog preserves the canonical identity, aliases, factory arguments and chained property expressions from pinned MT.java."
                );
                entry.add("testEvidence", strings(List.of(
                    "LegacyMaterialCatalogGeneratorTest",
                    "MaterialCatalogTest"
                )));
            } else {
                entry.addProperty("decision", "D070");
                entry.addProperty(
                    "evidence",
                    "The legacy UNUSED compatibility namespace is cataloged but deferred to Phase 13 because it has no GT6-owned base progression role."
                );
            }
            entries.add(entry);
        }
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("T127A resolution batch would be empty");
        }
        batch.add("entries", entries);
        return batch;
    }

    private static String catalogTsv(List<CatalogMaterial> materials) {
        StringBuilder result = new StringBuilder("schemaVersion\t1\n");
        for (CatalogMaterial material : materials) {
            List<String> calls = material.parsed().propertyCalls().stream()
                .map(call -> call.name() + "(" + String.join(", ", call.arguments()) + ")")
                .toList();
            List<String> fields = List.of(
                material.modernId(),
                material.parsed().qualifiedSymbol(),
                material.candidate().legacyId(),
                material.parsed().oreDictionaryName(),
                material.parsed().factory(),
                material.family(),
                material.ownership(),
                material.resolution(),
                material.candidate().sourceEntryKey(),
                String.join(LIST_SEPARATOR, material.parsed().aliases()),
                String.join(LIST_SEPARATOR, material.parsed().factoryArguments()),
                String.join(LIST_SEPARATOR, calls),
                material.definitionSha256(),
                Integer.toString(material.candidate().line())
            );
            result.append(fields.stream().map(LegacyMaterialCatalogGenerator::encode)
                .reduce((left, right) -> left + "\t" + right).orElseThrow()).append('\n');
        }
        return result.toString();
    }

    private static String factoryProfilesTsv(
        List<LegacyMaterialParser.FactoryProfile> profiles
    ) {
        StringBuilder result = new StringBuilder("schemaVersion\t1\n");
        for (LegacyMaterialParser.FactoryProfile profile : profiles) {
            result.append(encode(profile.factory())).append('\t')
                .append(encode(Integer.toString(profile.line()))).append('\t')
                .append(encode(profile.normalizedSource())).append('\t')
                .append(encode(sha256(profile.normalizedSource()))).append('\n');
        }
        return result.toString();
    }

    private static Set<String> existingResolutionKeys(Path root) throws IOException {
        Path directory = root.resolve("migration/resolutions");
        Set<String> keys = new HashSet<>();
        try (Stream<Path> stream = Files.list(directory)) {
            for (Path file : stream.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .filter(path -> !path.getFileName().toString().equals(Path.of(RESOLUTION_FILE).getFileName().toString()))
                    .toList()) {
                JsonObject batch = loadObject(file);
                batch.getAsJsonArray("entries").forEach(entry ->
                    keys.add(requiredString(entry.getAsJsonObject(), "sourceEntryKey"))
                );
            }
        }
        return Set.copyOf(keys);
    }

    private static List<InventoryMaterial> inventoryMaterials(JsonObject inventory) {
        List<InventoryMaterial> materials = new ArrayList<>();
        for (JsonElement element : inventory.getAsJsonObject("categories")
                .getAsJsonArray("materials")) {
            JsonObject item = element.getAsJsonObject();
            JsonObject source = item.getAsJsonObject("source");
            materials.add(new InventoryMaterial(
                requiredString(item, "entryKey"),
                requiredString(item, "legacyId"),
                requiredString(item, "kind").substring("material-call:".length()),
                requiredString(item, "label"),
                source.get("line").getAsInt(),
                requiredString(source, "evidence")
            ));
        }
        return List.copyOf(materials);
    }

    private static String ownership(LegacyMaterialParser.ParsedMaterial material) {
        if (material.section().equals("UNUSED")
                || material.factory().equals("unused")
                || material.factory().equals("deprecated")) {
            return "PHASE_13_COMPATIBILITY";
        }
        if (material.section().equals("TECH")
                || material.symbol().equals("NULL")
                || material.symbol().equals("Empty")) {
            return "TECHNICAL";
        }
        return "GT6_OWNED";
    }

    private static String family(
        LegacyMaterialParser.ParsedMaterial material,
        String ownership
    ) {
        String factory = material.factory().toLowerCase(Locale.ROOT);
        if (ownership.equals("TECHNICAL") || factory.matches("invalid|unused|deprecated")) {
            return "TECHNICAL";
        }
        if (factory.equals("element") || factory.equals("unknown") || factory.matches(
                "actinide|alkali|alkaline|lanthanide|metalloid|noblemetal|platingroup|posttrans|precmetal|refractmetal|transmetal"
            )) {
            return "ELEMENT";
        }
        if (factory.contains("alloy") || factory.startsWith("clloy")
                || factory.startsWith("slloy") || factory.startsWith("setal")) {
            return "ALLOY";
        }
        if (factory.startsWith("gas") || factory.equals("noblegas")
                || factory.equals("diatomicgas")) {
            return "GAS";
        }
        if (factory.startsWith("lqud")) {
            return "LIQUID";
        }
        if (factory.contains("wood")) {
            return "WOOD";
        }
        if (factory.contains("stone") || factory.equals("brick") || factory.equals("clay")) {
            return "ROCK";
        }
        if (factory.contains("gem") || factory.matches(
                "aventurine|crystal(?:_tc|cent)?|diamond|emerald|garnet|jasper|quartz|sapphire|tigereye"
            )) {
            return "GEM";
        }
        if (factory.contains("food") || factory.matches("blaze|coal|grain|meat|wax")) {
            return "ORGANIC";
        }
        if (factory.contains("ore") || factory.contains("dust")
                || factory.matches("fluorite|dcmp|elec|cent")) {
            return "MINERAL";
        }
        return "GENERIC";
    }

    private static String slug(String value) {
        String separated = CAMEL_BOUNDARY.matcher(value).replaceAll("$1_$2");
        String slug = separated.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_")
            .replaceAll("^_+|_+$", "");
        if (slug.isBlank()) {
            throw new IllegalArgumentException("Cannot create material ID from: " + value);
        }
        return slug;
    }

    private static String matchKey(String factory, String name, int line) {
        return factory + "\0" + name + "\0" + line;
    }

    private static JsonObject counts(
        List<CatalogMaterial> materials,
        java.util.function.Function<CatalogMaterial, String> classifier
    ) {
        Map<String, Long> counts = materials.stream().collect(java.util.stream.Collectors.groupingBy(
            classifier,
            TreeMap::new,
            java.util.stream.Collectors.counting()
        ));
        JsonObject result = new JsonObject();
        counts.forEach(result::addProperty);
        return result;
    }

    private static JsonArray strings(java.util.Collection<String> values) {
        JsonArray result = new JsonArray();
        values.forEach(result::add);
        return result;
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.getBytes(StandardCharsets.UTF_8));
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
            throw new IllegalStateException("SHA-256 is unavailable", exception);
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
                        "Stale T127A material catalog file: " + target
                            + " (run :migration-tools:generateMaterialCatalog)"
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

    private record InventoryMaterial(
        String sourceEntryKey,
        String legacyId,
        String factory,
        String oreDictionaryName,
        int line,
        String evidence
    ) {
    }

    private record MaterialDraft(
        InventoryMaterial candidate,
        LegacyMaterialParser.ParsedMaterial parsed,
        String baseModernPath,
        String family,
        String ownership,
        String resolution
    ) {
    }

    private record CatalogMaterial(
        InventoryMaterial candidate,
        LegacyMaterialParser.ParsedMaterial parsed,
        String modernId,
        String family,
        String ownership,
        String resolution,
        String definitionSha256
    ) {
    }

    private record Cli(String operation, Path repoRoot, Path legacyRoot) {
        private static Cli parse(String[] args) {
            if (args.length != 5 || (!args[0].equals("generate") && !args[0].equals("verify"))
                    || !args[1].equals("--repo-root") || !args[3].equals("--legacy-root")) {
                throw new IllegalArgumentException(
                    "Usage: generate|verify --repo-root PATH --legacy-root PATH"
                );
            }
            return new Cli(args[0], Path.of(args[2]), Path.of(args[4]));
        }
    }
}
