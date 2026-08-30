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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * T128-LEDGER-PREP: deterministic machine triage of every UNREVIEWED
 * ledger entry. This generator NEVER changes existing ledger state; it
 * only produces a tracked preprocessing artifact
 * ({@code migration/generated/t128-triage.json}) with two lists:
 *
 * <ul>
 *   <li>{@code machineDecisions}: entries whose suggested terminal state
 *       follows deterministically from symbol matching against already
 *       tracked migrated directories (material catalog, fluid catalog,
 *       machine catalog, StarterRecipeMaps and the T127G deferred
 *       adjudication ledger);</li>
 *   <li>{@code needsHuman}: entries whose terminal state cannot be
 *       machine-judged yet, each with a reason.</li>
 * </ul>
 *
 * <p>Suggestions are prefixed {@code CANDIDATE_} on purpose: terminal
 * rulings stay with the human-reviewed resolution batches (fail-closed
 * ledger discipline). Determinism: pure function of tracked inputs, no
 * timestamps, sorted output, canonical pretty JSON.</p>
 */
public final class T128TriageGenerator {
    public static final int SCHEMA_VERSION = 1;

    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    /** Legacy texture form prefixes (fixed, in matching priority order). */
    private static final List<String> FORM_PREFIXES = List.of(
        "toolheadraw", "toolhead", "toolhandle", "wirefine", "wire", "platecurved",
        "platedense", "platedouble", "plategemtiny", "plategem", "plate", "sticklong",
        "stick", "screw", "ring", "rotor", "gearsmall", "gear", "gemchipped",
        "gemflawed", "gemflawless", "gemregular", "gemtiny", "gem", "dusttiny",
        "dustsmall", "dustimpure", "dustpure", "dust", "ingothot", "ingotdouble",
        "ingot", "nugget", "crushedtiny", "crushedpurified", "crushedcentrifuged",
        "crushed", "foil", "bolt", "bulletgtlarge", "bulletgtmedium", "bulletgtsmall",
        "bullet", "crategems", "crate", "cellglass", "cell", "arrowgt", "arrow",
        "blockraw", "block", "rawore", "ore", "rock", "orebearing", "oreindicator"
    );

    /** Machine-face texture stems (legacy machine visual surface). */
    private static final Set<String> MACHINE_FACE_STEMS = Set.of(
        "top", "bottom", "front", "back", "left", "right", "sides", "side"
    );

    /** Foreign-dimension worldgen implementation packages (PHASE_13 scope). */
    private static final Set<String> FOREIGN_DIMENSION_PACKAGES = Set.of(
        "aether", "alfheim", "mars", "moon", "planets", "asteroids", "center",
        "erebus", "betweenlands", "twilight"
    );

    /** Adjudication ruling -> suggested terminal state. */
    private static final Map<String, String> RULING_TO_SUGGESTION = Map.of(
        "MIGRATED_NOW", "CANDIDATE_MIGRATED",
        "PHASE_13_COMPAT", "CANDIDATE_PHASE_13_COMPAT",
        "INTENTIONAL_DROP", "CANDIDATE_INTENTIONAL_DROP"
    );

    private static final Pattern MODERN_RECIPE_MAP = Pattern.compile(
        "RecipeMapId\\.gt6Modern\\(\"([a-z0-9_]+)\"\\)"
    );

    private T128TriageGenerator() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 3 || !(args[0].equals("generate") || args[0].equals("verify"))
                || !args[1].equals("--repo-root")) {
            throw new IllegalArgumentException(
                "Usage: T128TriageGenerator <generate|verify> --repo-root <path>"
            );
        }
        Path root = Path.of(args[2]).toAbsolutePath().normalize();
        GeneratedFiles generated = generate(root);
        if (args[0].equals("generate")) {
            generated.writeTo(root);
            System.out.printf(Locale.ROOT, "Generated T128 triage (%s).%n", generated.digest());
        } else {
            generated.verifyAgainst(root);
            System.out.printf(Locale.ROOT, "Verified current T128 triage (%s).%n", generated.digest());
        }
    }

    static GeneratedFiles generate(Path root) throws IOException {
        JsonObject ledger = loadObject(root.resolve("migration/generated/semantic-coverage-ledger.json"));
        String legacyCommit = requiredString(ledger, "legacyCommit");
        JsonArray entries = ledger.getAsJsonArray("entries");
        if (entries == null) {
            throw new IllegalArgumentException("Coverage ledger has no entries");
        }

        // R3 fail-closed: every entry must carry a well-formed resolution
        // of a KNOWN enum value as a JSON string primitive - unknown
        // spellings, raw non-string types or missing fields abort the run
        // instead of silently dropping rows out of the triage.
        Set<String> knownResolutions = Set.of(
            "UNREVIEWED", "PARTIALLY_MIGRATED", "MIGRATED", "CANONICAL_ALIAS",
            "MODERN_REPLACEMENT", "PHASE_13_COMPAT", "INTENTIONAL_DROP"
        );
        Set<String> seenKeys = new HashSet<>();
        List<JsonObject> unreviewed = new ArrayList<>();
        for (JsonElement element : entries) {
            if (!element.isJsonObject()) {
                throw new IllegalArgumentException(
                    "Coverage ledger entry is not a JSON object: " + element
                );
            }
            JsonObject entry = element.getAsJsonObject();
            JsonElement resolution = entry.get("resolution");
            if (resolution == null || !resolution.isJsonPrimitive()
                    || !resolution.getAsJsonPrimitive().isString()) {
                throw new IllegalArgumentException(
                    "Coverage ledger entry has a malformed resolution (missing or"
                        + " non-string): " + requiredString(entry, "sourceEntryKey")
                );
            }
            String value = resolution.getAsString();
            if (!knownResolutions.contains(value)) {
                throw new IllegalArgumentException(
                    "Coverage ledger entry has an unknown resolution '" + value
                        + "': " + requiredString(entry, "sourceEntryKey")
                );
            }
            String key = requiredString(entry, "sourceEntryKey");
            if (!seenKeys.add(key)) {
                throw new IllegalArgumentException(
                    "Coverage ledger entry key collision: " + key
                );
            }
            if ("UNREVIEWED".equals(value)) {
                unreviewed.add(entry);
            }
        }

        SymbolIndex index = buildSymbolIndex(root);
        List<JsonObject> machineDecisions = new ArrayList<>();
        List<JsonObject> needsHuman = new ArrayList<>();
        for (JsonObject entry : unreviewed) {
            Decision decision = classify(entry, index);
            JsonObject row = new JsonObject();
            row.addProperty("sourceEntryKey", requiredString(entry, "sourceEntryKey"));
            row.addProperty("category", requiredString(entry, "category"));
            row.addProperty("legacyId", requiredString(entry, "legacyId"));
            row.addProperty("kind", requiredString(entry, "kind"));
            if (decision.terminal() != null) {
                row.addProperty("suggestedTerminal", decision.terminal());
                row.addProperty("rule", decision.rule());
                if (decision.evidence() != null) {
                    row.addProperty("evidence", decision.evidence());
                }
                machineDecisions.add(row);
            } else {
                row.addProperty("reason", decision.rule());
                needsHuman.add(row);
            }
        }
        machineDecisions.sort(Comparator.comparing(row -> row.get("sourceEntryKey").getAsString()));
        needsHuman.sort(Comparator.comparing(row -> row.get("sourceEntryKey").getAsString()));

        // Guard: full, disjoint coverage of the UNREVIEWED population.
        Set<String> covered = new HashSet<>();
        for (JsonObject row : machineDecisions) {
            if (!covered.add(row.get("sourceEntryKey").getAsString())) {
                throw new IllegalStateException("Duplicate machine decision: " + row);
            }
        }
        for (JsonObject row : needsHuman) {
            if (!covered.add(row.get("sourceEntryKey").getAsString())) {
                throw new IllegalStateException("Duplicate needs-human row: " + row);
            }
        }
        if (covered.size() != unreviewed.size()) {
            throw new IllegalStateException(
                "Triage coverage gap: " + covered.size() + " of " + unreviewed.size()
            );
        }

        Map<String, Long> bySuggestion = new TreeMap<>();
        for (JsonObject row : machineDecisions) {
            bySuggestion.merge(row.get("suggestedTerminal").getAsString(), 1L, Long::sum);
        }
        Map<String, Long> needsHumanByCategory = new TreeMap<>();
        for (JsonObject row : needsHuman) {
            needsHumanByCategory.merge(row.get("category").getAsString(), 1L, Long::sum);
        }

        JsonObject output = new JsonObject();
        output.addProperty("schemaVersion", SCHEMA_VERSION);
        output.addProperty("legacyCommit", legacyCommit);
        JsonObject basis = new JsonObject();
        basis.addProperty("ledger", "migration/generated/semantic-coverage-ledger.json");
        basis.addProperty("adjudication", "migration/generated/t127g-deferred-adjudication.json");
        basis.addProperty("materialCatalog", "migration/generated/material-catalog.json");
        basis.addProperty("machineCatalog", "migration/generated/machine-catalog.json");
        basis.addProperty("recipeMaps", "core/src/main/java/org/gt6modern/core/recipe/StarterRecipeMaps.java");
        basis.addProperty("fluidCatalog", "core/src/main/resources/org/gt6modern/core/fluid/generated/fluid-catalog.tsv");
        output.add("basis", basis);
        JsonObject summary = new JsonObject();
        summary.addProperty("unreviewedTotal", unreviewed.size());
        summary.addProperty("machineDecided", machineDecisions.size());
        summary.addProperty("needsHuman", needsHuman.size());
        JsonObject suggestions = new JsonObject();
        bySuggestion.forEach(suggestions::addProperty);
        summary.add("bySuggestedTerminal", suggestions);
        JsonObject humanByCategory = new JsonObject();
        needsHumanByCategory.forEach(humanByCategory::addProperty);
        summary.add("needsHumanByCategory", humanByCategory);
        output.add("summary", summary);
        output.add("machineDecisions", array(machineDecisions));
        output.add("needsHuman", array(needsHuman));

        return new GeneratedFiles(Map.of(
            "migration/generated/t128-triage.json",
            GSON.toJson(output) + "\n"
        ));
    }

    private static Decision classify(JsonObject entry, SymbolIndex index) {
        String category = requiredString(entry, "category");
        String legacyId = requiredString(entry, "legacyId");
        String kind = requiredString(entry, "kind");
        switch (category) {
            case "worldgen" -> {
                return classifyWorldgen(entry, legacyId, kind, index);
            }
            case "recipes" -> {
                if (kind.startsWith("recipe-map:")) {
                    String suffix = legacyId.startsWith("gt.recipe.")
                        ? legacyId.substring("gt.recipe.".length())
                        : legacyId;
                    String normalized = normalizeSymbol(suffix);
                    if (index.recipeMaps.contains(normalized)) {
                        return Decision.machine(
                            "CANDIDATE_MODERN_REPLACEMENT",
                            "recipe-map-symbol",
                            "StarterRecipeMaps." + normalized
                        );
                    }
                    return Decision.human("recipe map has no modern StarterRecipeMaps symbol match");
                }
                return Decision.human(
                    "individual recipe registration call; terminal state requires the per-recipe"
                        + " batch mapping (inputs/outputs), not symbol matching"
                );
            }
            case "assets" -> {
                return classifyAsset(legacyId, index);
            }
            case "entities" -> {
                return Decision.human("entity classes are outside every migrated catalog so far");
            }
            default -> {
                return Decision.human("category has no triage rule yet");
            }
        }
    }

    private static Decision classifyWorldgen(
        JsonObject entry, String legacyId, String kind, SymbolIndex index
    ) {
        if (kind.startsWith("worldgen-registration:")) {
            AdjItem adjudication = index.adjudicationBySymbol.get(legacyId);
            if (adjudication == null) {
                adjudication = index.adjudicationBySymbol.get(legacyId.toLowerCase(Locale.ROOT));
            }
            if (adjudication != null) {
                String suggestion = RULING_TO_SUGGESTION.get(adjudication.ruling());
                if (suggestion != null) {
                    return Decision.machine(suggestion, "t127g-adjudication", adjudication.id());
                }
                return Decision.human(
                    "T127G adjudication rules " + adjudication.ruling()
                        + " (deferral); terminal state waits for its unlock batch"
                );
            }
            return Decision.human(
                "worldgen registration has no T127G adjudication row (not in any audited slice)"
            );
        }
        String path = requiredString(entry, "sourcePath");
        // R3: the center package is GT6-owned Overworld content ruled by
        // D123 (INTENTIONAL_DROP for the five debug structures) - it must
        // never fall through to the foreign-dimension rule even though
        // the classes live under worldgen/center/.
        if (path.endsWith("/worldgen/center/" + legacyId + ".java")) {
            return Decision.machine(
                "CANDIDATE_INTENTIONAL_DROP",
                "d123-center-structure",
                "D123"
            );
        }
        String[] segments = path.split("/");
        for (int i = 0; i < segments.length - 1; i++) {
            if ("worldgen".equals(segments[i]) && i + 1 < segments.length - 1) {
                if (FOREIGN_DIMENSION_PACKAGES.contains(segments[i + 1])) {
                    return Decision.machine(
                        "CANDIDATE_PHASE_13_COMPAT",
                        "foreign-dimension-package",
                        segments[i + 1]
                    );
                }
            }
        }
        return Decision.human(
            "worldgen class without a machine-readable modern mapping"
                + " (registration-level adjudication does not cover the class)"
        );
    }

    private static Decision classifyAsset(String legacyId, SymbolIndex index) {
        if (!legacyId.startsWith("textures/") || !legacyId.endsWith(".png")) {
            return Decision.human("non-texture asset; no triage rule");
        }
        // R2 path-ownership rule: legacy FORM-SET texture files live under
        // materialicons/<SET>/<form>.png (one overlay pair per legacy
        // TextureSet, e.g. oreBedrock/gemLegendary) - they encode a FORM,
        // not a material identity, and must never be decomposed by the
        // form-prefix rule (the #53 R2 finding: all 164 form-prefix hits
        // were such files mis-matched as ore+bedrock / gem+legendary).
        if (legacyId.startsWith("textures/items/materialicons/")
                || legacyId.startsWith("textures/blocks/materialicons/")) {
            return Decision.human(
                "legacy form-set texture (materialicons/<set>/<form>); owned by the"
                    + " material form-asset batch - a form file, not a decomposable"
                    + " prefix+material identity"
            );
        }
        // R2: machine-domain art (e.g. the grindstone stone/overlay pair)
        // belongs to the machine visual surface even when the stem ('stone')
        // collides with a material symbol.
        // R4: textures/model/ carries supporter player-model art
        // (PlayerModelRenderer evidence), not material assets.
        if (legacyId.startsWith("textures/model/")) {
            return Decision.human(
                "supporter player-model texture (textures/model/); not a material"
                    + " or fluid asset - owned by the player cosmetics surface"
            );
        }
        if (legacyId.startsWith("textures/blocks/machines/")
                || legacyId.startsWith("textures/items/machines/")) {
            return Decision.human(
                "machine-domain texture; deferred to the machine visual batch"
                    + " (path ownership beats stem/symbol matching)"
            );
        }
        String stem = legacyId.substring(legacyId.lastIndexOf('/') + 1,
            legacyId.length() - ".png".length());
        boolean overlay = stem.endsWith("_OVERLAY");
        if (overlay) {
            stem = stem.substring(0, stem.length() - "_OVERLAY".length());
        }
        if (stem.matches("[0-9]+")) {
            return Decision.human("numeric meta texture; owner machine not machine-resolvable");
        }
        if (MACHINE_FACE_STEMS.contains(stem.toLowerCase(Locale.ROOT))) {
            return Decision.human("machine face texture; deferred to the machine visual batch");
        }
        String normalized = normalizeSymbol(stem);
        // R4: legacy texture stems use dashes where modern ids use
        // underscores (helium-3 -> helium_3), and the legacy fluid texture
        // 'lithium' renders the modern molten_lithium fluid (elemental
        // lithium is not a fluid).
        normalized = normalized.replace('-', '_');
        if ("lithium".equals(normalized)) {
            normalized = "molten_lithium";
        }
        if (index.symbols.contains(normalized)) {
            return Decision.machine(
                "CANDIDATE_MODERN_REPLACEMENT",
                overlay ? "texture-overlay-symbol" : "texture-symbol",
                normalized
            );
        }
        for (String rawPrefix : FORM_PREFIXES) {
            String prefix = normalizeSymbol(rawPrefix);
            if (normalized.length() > prefix.length()
                    && normalized.startsWith(prefix)
                    && normalized.charAt(prefix.length()) == '_') {
                String core = normalized.substring(prefix.length() + 1);
                if (!core.isEmpty() && index.symbols.contains(core)) {
                    return Decision.machine(
                        "CANDIDATE_MODERN_REPLACEMENT",
                        "form-prefix+material-symbol",
                        prefix + "+" + core
                    );
                }
            }
        }
        return Decision.human(
            "texture stem does not match any migrated material/fluid/machine symbol"
                + " (unmatched art surface: tool heads, machine art, decorations)"
        );
    }

    private static SymbolIndex buildSymbolIndex(Path root) throws IOException {
        SymbolIndex index = new SymbolIndex();
        JsonObject materials = loadObject(root.resolve("migration/generated/material-catalog.json"));
        for (JsonElement element : materials.getAsJsonArray("identities")) {
            JsonObject identity = element.getAsJsonObject();
            addSymbol(index.symbols, requiredString(identity, "modernId"));
            if (identity.has("oreDictionaryName")) {
                addSymbol(index.symbols, identity.get("oreDictionaryName").getAsString());
            }
        }
        JsonObject machines = loadObject(root.resolve("migration/generated/machine-catalog.json"));
        for (JsonElement element : machines.getAsJsonArray("machineDefinitions")) {
            JsonObject definition = element.getAsJsonObject();
            addSymbol(index.symbols, requiredString(definition, "modernBlockId"));
        }
        for (String line : Files.readAllLines(
            root.resolve("core/src/main/java/org/gt6modern/core/recipe/StarterRecipeMaps.java"),
            StandardCharsets.UTF_8
        )) {
            Matcher matcher = MODERN_RECIPE_MAP.matcher(line);
            while (matcher.find()) {
                index.recipeMaps.add(matcher.group(1));
            }
        }
        JsonObject adjudication = loadObject(
            root.resolve("migration/generated/t127g-deferred-adjudication.json")
        );
        for (JsonElement element : adjudication.getAsJsonArray("items")) {
            JsonObject item = element.getAsJsonObject();
            String id = requiredString(item, "id");
            int dash = id.indexOf('-');
            String symbol = dash >= 0 ? id.substring(dash + 1) : id;
            index.adjudicationBySymbol.put(symbol, new AdjItem(id, requiredString(item, "ruling")));
        }
        // Fluid catalog: the tracked TSV stores fields base64-encoded.
        for (String line : Files.readAllLines(
            root.resolve("core/src/main/resources/org/gt6modern/core/fluid/generated/fluid-catalog.tsv"),
            StandardCharsets.UTF_8
        )) {
            if (!line.startsWith("fluid\t")) {
                continue;
            }
            String[] fields = line.split("\t", -1);
            addSymbol(index.symbols, decode(fields[1]));
        }
        return index;
    }

    private static void addSymbol(Set<String> symbols, String raw) {
        String normalized = normalizeSymbol(raw);
        if (!normalized.isEmpty()) {
            symbols.add(normalized);
        }
    }

    private static String decode(String base64) {
        return new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
    }

    /** camelCase / gt6modern:nspace/path -> flat snake symbol. */
    private static String normalizeSymbol(String raw) {
        StringBuilder builder = new StringBuilder();
        for (char character : raw.toCharArray()) {
            if (Character.isUpperCase(character)) {
                if (builder.length() > 0) {
                    builder.append('_');
                }
                builder.append(Character.toLowerCase(character));
            } else if (Character.isLetterOrDigit(character)) {
                builder.append(character);
            } else {
                builder.append('_');
            }
        }
        return builder.toString().replace("__", "_");
    }

    private static JsonArray array(List<JsonObject> rows) {
        JsonArray array = new JsonArray();
        rows.forEach(array::add);
        return array;
    }

    private static JsonObject loadObject(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("Missing tracked input: " + path);
        }
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8))
            .getAsJsonObject();
    }

    private static String requiredString(JsonObject object, String member) {
        JsonElement element = object.get(member);
        if (element == null || !element.isJsonPrimitive()) {
            throw new IllegalArgumentException("Missing member: " + member);
        }
        return element.getAsString();
    }

    private record Decision(String terminal, String rule, String evidence) {
        static Decision machine(String terminal, String rule, String evidence) {
            return new Decision(terminal, rule, evidence);
        }

        static Decision human(String reason) {
            return new Decision(null, reason, null);
        }
    }

    private record AdjItem(String id, String ruling) {
    }

    private static final class SymbolIndex {
        final Set<String> symbols = new HashSet<>();
        final Set<String> recipeMaps = new HashSet<>();
        final Map<String, AdjItem> adjudicationBySymbol = new HashMap<>();
    }

    static record GeneratedFiles(Map<String, String> files) {
        GeneratedFiles {
            files = Map.copyOf(files);
        }

        String digest() {
            StringBuilder joined = new StringBuilder();
            files.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry ->
                joined.append(entry.getKey()).append('\0').append(entry.getValue()).append('\0')
            );
            return sha256(joined.toString());
        }

        void writeTo(Path root) throws IOException {
            for (Map.Entry<String, String> entry : files.entrySet()) {
                Path path = root.resolve(entry.getKey());
                Files.createDirectories(path.getParent());
                Files.writeString(path, entry.getValue(), StandardCharsets.UTF_8);
            }
        }

        void verifyAgainst(Path root) throws IOException {
            for (Map.Entry<String, String> entry : files.entrySet()) {
                Path path = root.resolve(entry.getKey());
                if (!Files.exists(path)) {
                    throw new IllegalStateException("Missing generated file: " + path);
                }
                String actual = Files.readString(path, StandardCharsets.UTF_8);
                if (!actual.equals(entry.getValue())) {
                    throw new IllegalStateException("Stale generated file: " + path);
                }
            }
        }

        static String sha256(String value) {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                StringBuilder builder = new StringBuilder();
                for (byte item : digest.digest(value.getBytes(StandardCharsets.UTF_8))) {
                    builder.append(String.format("%02x", item));
                }
                return builder.toString();
            } catch (NoSuchAlgorithmException exception) {
                throw new IllegalStateException("SHA-256 unavailable", exception);
            }
        }
    }
}
