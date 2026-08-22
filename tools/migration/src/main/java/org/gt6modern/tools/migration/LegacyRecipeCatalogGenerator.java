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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Generates the T127F batch B legacy recipe catalog.
 *
 * <p>Statically extracts every {@code RM.<Map>.addRecipeN(...)} (and every other
 * {@code *.addRecipeN(...)} receiver) call from the pinned legacy loaders tree,
 * records the raw symbol expressions plus everything that can be evaluated
 * without executing legacy code, and marks everything else {@code unresolved}
 * with a reason. Unresolved entries are the scope map for later batches, not
 * a failure.
 *
 * <p>Comment handling reuses {@link JavaSourceSanitizer} (offset preserving, so
 * recorded line numbers match the raw source). Multi-line calls are handled by
 * balanced-parenthesis extraction over the whole file text.
 */
public final class LegacyRecipeCatalogGenerator {
    public static final int SCHEMA_VERSION = 1;
    private static final String OUTPUT_JSON =
        "migration/generated/recipe-catalog.json";
    private static final String SUMMARY_JSON =
        "migration/generated/recipe-catalog-summary.json";
    private static final String LOADERS_ROOT =
        "legacy-reference/src/main/java/gregtech/loaders";
    private static final String COMPAT_ROOT =
        "legacy-reference/src/main/java/gregtech/compat";
    private static final String RM_HELPER =
        "legacy-reference/src/main/java/gregapi/data/RM.java";

    /** Receiver plus addRecipe-family method name. */
    private static final Pattern CALL_PATTERN = Pattern.compile(
        "([A-Za-z_$][A-Za-z0-9_$.]*)\\s*\\.\\s*(addRecipe\\d*|addFakeRecipe)\\s*\\("
    );
    private static final Pattern RM_RECEIVER = Pattern.compile(
        "RM\\.([A-Za-z_$][A-Za-z0-9_$]*)"
    );
    private static final Pattern NUMBER_LITERAL = Pattern.compile(
        "-?[0-9][0-9_]*[Ll]?"
    );
    private static final Pattern CHANCE_ARRAY = Pattern.compile(
        "new\\s+long\\s*\\[\\s*\\]\\s*\\{(.*)\\}\\s*,?\\s*"
    );
    private static final Pattern FL_MAKE = Pattern.compile(
        "FL\\.make_?\\(\\s*\"([^\"]+)\""
    );
    private static final Pattern SYMBOL_LEAF = Pattern.compile(
        "^(OP|OM|MT|FL|IL|ST|CS|ANY|UT|TD|RM)\\.([A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)*)"
    );
    /** Lowercase bare identifiers that are language keywords or helper method names. */
    private static final java.util.Set<String> LOWERCASE_WHITELIST = java.util.Set.of(
        "new", "long", "int", "tag", "array", "make", "make_", "mat", "dat",
        "amount", "mul_", "mul", "div", "divup", "get", "set", "of", "size",
        "value", "is", "max", "min", "bindstack", "units", "weight",
        "tostring", "wildcard", "wildcardused", "allstacksizes"
    );
    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    private LegacyRecipeCatalogGenerator() {
    }

    public static void main(String[] args) throws Exception {
        Cli cli = Cli.parse(args);
        GeneratedFiles generated = generate(cli.repoRoot());
        if (cli.operation().equals("generate")) {
            generated.writeTo(cli.repoRoot());
            System.out.printf(Locale.ROOT, "Generated T127F recipe catalog (%s).%n", generated.digest());
        } else {
            generated.verifyAgainst(cli.repoRoot());
            System.out.printf(Locale.ROOT, "Verified T127F recipe catalog (%s).%n", generated.digest());
        }
    }

    static GeneratedFiles generate(Path repoRoot) throws IOException {
        Path root = repoRoot.toAbsolutePath().normalize();
        JsonObject inventory = object(root.resolve("migration/generated/legacy-inventory.json"));
        JsonObject materialCatalog = object(root.resolve("migration/generated/material-catalog.json"));
        JsonObject formCatalog = object(root.resolve("migration/generated/form-item-block-catalog.json"));
        JsonObject fluidCatalog = object(root.resolve("migration/generated/fluid-catalog.json"));
        JsonObject machineCatalog = object(root.resolve("migration/generated/machine-catalog.json"));
        String legacyCommit = text(inventory, "legacyCommit");
        for (JsonObject dependent : List.of(materialCatalog, formCatalog, fluidCatalog, machineCatalog)) {
            if (!legacyCommit.equals(text(dependent, "legacyCommit"))) {
                throw new IllegalArgumentException("Upstream catalog legacy commits differ");
            }
        }
        SymbolTables tables = SymbolTables.from(materialCatalog, formCatalog, fluidCatalog);

        List<RecipeEntry> entries = new ArrayList<>();
        long fakeCalls = 0;
        long fakeFlagCalls = 0;
        long totalCalls = 0;
        Path loadersRoot = root.resolve(LOADERS_ROOT);
        List<Path> files = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(loadersRoot)) {
            stream.filter(path -> Files.isRegularFile(path)
                    && path.getFileName().toString().endsWith(".java"))
                .forEach(files::add);
        }
        files.sort(Comparator.comparing(path -> loadersRoot.relativize(path).toString()
            .replace('\\', '/')));
        for (Path file : files) {
            String relative = LOADERS_ROOT + "/"
                + loadersRoot.relativize(file).toString().replace('\\', '/');
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            String sanitized = JavaSourceSanitizer.stripComments(raw);
            List<Integer> lineStarts = lineStarts(sanitized);
            List<int[]> loopRegions = loopRegions(sanitized);
            Matcher matcher = CALL_PATTERN.matcher(sanitized);
            while (matcher.find()) {
                totalCalls++;
                String receiver = matcher.group(1);
                String method = matcher.group(2);
                int openParen = sanitized.indexOf('(', matcher.end() - 1);
                int closeParen = closeParen(sanitized, openParen);
                if (closeParen < 0) {
                    throw new IllegalArgumentException(
                        "Unclosed call at " + relative + " offset " + matcher.start());
                }
                if (method.equals("addFakeRecipe")) {
                    fakeCalls++;
                    continue;
                }
                List<String> args = splitArguments(
                    sanitized.substring(openParen + 1, closeParen));
                boolean inLoop = inLoop(loopRegions, matcher.start());
                RecipeEntry entry = classify(
                    relative, line(lineStarts, matcher.start()), receiver, method,
                    args, inLoop, tables);
                if (entry == null) {
                    // Extended-family call with a literal fake flag: skipped as fake.
                    fakeFlagCalls++;
                    fakeCalls++;
                    continue;
                }
                entries.add(entry);
            }
        }

        long compatCalls = countCalls(root.resolve(COMPAT_ROOT));
        long rmHelperCalls = 0;
        Path rmHelper = root.resolve(RM_HELPER);
        if (Files.exists(rmHelper)) {
            rmHelperCalls = countPattern(JavaSourceSanitizer.stripComments(
                Files.readString(rmHelper, StandardCharsets.UTF_8)));
        }

        JsonObject catalog = catalogJson(legacyCommit, entries);
        JsonObject summary = summaryJson(
            legacyCommit, entries, totalCalls, fakeCalls, fakeFlagCalls,
            compatCalls, rmHelperCalls, files.size(), tables);
        Map<String, String> out = new LinkedHashMap<>();
        out.put(OUTPUT_JSON, json(catalog));
        out.put(SUMMARY_JSON, json(summary));
        return new GeneratedFiles(out);
    }

    // ------------------------------------------------------------------
    // Classification
    // ------------------------------------------------------------------

    /** Classifies one call; returns null when the call is a fake recipe to skip. */
    static RecipeEntry classify(
        String sourcePath,
        int sourceLine,
        String receiver,
        String method,
        List<String> args,
        boolean inLoop,
        SymbolTables tables
    ) {
        Matcher rm = RM_RECEIVER.matcher(receiver);
        boolean rmReceiver = rm.matches();
        String mapSymbol = rmReceiver ? rm.group(1) : "";

        int leadingBooleans = 0;
        while (leadingBooleans < args.size()) {
            String arg = args.get(leadingBooleans);
            if (arg.equals("T") || arg.equals("F")) leadingBooleans++;
            else break;
        }
        String family;
        if (method.equals("addRecipe") && !rmReceiver) {
            // The raw 11-argument template is an RM RecipeMap signature. Calls on
            // other receivers (GameRegistry vanilla crafting, ArcFurnaceRecipe, ...)
            // must not be forced through it: their argument positions are unrelated,
            // so they stay "unknown" and no signature fields are extracted.
            family = "unknown";
        } else if (method.equals("addRecipe")) {
            family = "raw";
        } else if (leadingBooleans >= 5) {
            family = "extended";
        } else if (leadingBooleans >= 1) {
            family = "simple";
        } else {
            family = "unknown";
        }

        // Fake recipes reached through the extended aFakeRecipe flag are skipped
        // the same way explicit addFakeRecipe calls are.
        if (family.equals("extended") && args.size() > 2 && args.get(2).equals("T")) {
            return null;
        }

        int eutIndex;
        int durationIndex;
        int chanceIndex;
        int specialIndex;
        switch (family) {
            case "simple" -> {
                eutIndex = 1;
                durationIndex = 2;
                chanceIndex = 3;
                specialIndex = -1;
            }
            case "extended" -> {
                eutIndex = 5;
                durationIndex = 6;
                chanceIndex = 7;
                specialIndex = -1;
            }
            case "raw" -> {
                eutIndex = 8;
                durationIndex = 7;
                chanceIndex = 4;
                specialIndex = 9;
            }
            default -> {
                eutIndex = -1;
                durationIndex = -1;
                chanceIndex = -1;
                specialIndex = -1;
            }
        }

        Long eut = literalLong(args, eutIndex);
        Long duration = literalLong(args, durationIndex);
        Long specialValue = literalLong(args, specialIndex);
        ChanceParse chances = parseChances(args, chanceIndex);

        boolean anyDynamic = false;
        List<ArgInfo> argInfos = new ArrayList<>(args.size());
        for (int index = 0; index < args.size(); index++) {
            String arg = args.get(index);
            boolean dynamic = isDynamic(arg);
            anyDynamic |= dynamic;
            argInfos.add(argInfo(arg, dynamic, tables));
        }

        String status;
        String reason = "";
        if (!rmReceiver) {
            status = "unresolved";
            reason = "non-rm-receiver";
        } else if (inLoop) {
            status = "unresolved";
            reason = "loop-context";
        } else if (anyDynamic) {
            status = "unresolved";
            reason = "dynamic-argument";
        } else if (family.equals("unknown")) {
            status = "unresolved";
            reason = "unrecognized-signature";
        } else {
            status = "resolved";
        }
        if (status.equals("resolved")
                && (eut == null || duration == null || chances == null)) {
            status = "unresolved";
            reason = "dynamic-argument";
        }

        JsonObject flags = new JsonObject();
        flags.addProperty("optimize",
            family.equals("simple") || family.equals("extended") || family.equals("raw")
                ? (args.isEmpty() ? null : args.get(0))
                : null);
        if (family.equals("extended")) {
            flags.addProperty("checkForCollisions", args.size() > 1 ? args.get(1) : null);
            flags.addProperty("fakeRecipe", args.size() > 2 ? args.get(2) : null);
            flags.addProperty("hidden", args.size() > 3 ? args.get(3) : null);
            flags.addProperty("logErrors", args.size() > 4 ? args.get(4) : null);
        }

        return new RecipeEntry(
            sourcePath, sourceLine, receiver, mapSymbol, method, family,
            eut, duration, chances, specialValue, flags, argInfos, status, reason);
    }

    private static ArgInfo argInfo(String arg, boolean dynamic, SymbolTables tables) {
        String kind;
        JsonObject resolution = null;
        if (arg.equals("T") || arg.equals("F")) {
            kind = "boolean";
        } else if (NUMBER_LITERAL.matcher(arg).matches()) {
            kind = "number";
        } else if (arg.startsWith("\"")) {
            kind = "string";
        } else if (arg.startsWith("new long[]")) {
            kind = "chance-array";
        } else if (arg.equals("null") || arg.equals("NI") || arg.equals("NF")
                || arg.startsWith("ZL_")) {
            kind = "constant";
        } else {
            Matcher flMake = FL_MAKE.matcher(arg);
            Matcher symbol = SYMBOL_LEAF.matcher(arg);
            if (flMake.find()) {
                kind = "symbol";
                String target = tables.fluids.get(flMake.group(1));
                resolution = symbolResolution("FL.make(\"" + flMake.group(1) + "\")", target);
            } else if (symbol.find()) {
                kind = "symbol";
                String family = symbol.group(1);
                String leaf = symbol.group(2);
                String target = null;
                switch (family) {
                    case "MT" -> target = tables.materials.get("MT." + leaf);
                    case "OP" -> {
                        int dot = leaf.indexOf('.');
                        String form = dot < 0 ? leaf : leaf.substring(0, dot);
                        target = tables.forms.get(form);
                    }
                    case "FL" -> target = tables.fluids.get(leaf);
                    default -> {
                        // OM/IL/ST and utility families have no arbitration
                        // table yet; deliberately left unresolved.
                    }
                }
                resolution = symbolResolution(family + "." + leaf, target);
            } else {
                kind = "expression";
            }
        }
        return new ArgInfo(arg, kind, dynamic, resolution);
    }

    private static JsonObject symbolResolution(String symbol, String target) {
        JsonObject root = new JsonObject();
        root.addProperty("symbol", symbol);
        if (target == null) {
            root.addProperty("status", "unresolved");
        } else {
            root.addProperty("status", "resolved");
            root.addProperty("target", target);
        }
        return root;
    }

    /** True when the expression references runtime variables (e.g. {@code tStack}). */
    static boolean isDynamic(String arg) {
        // String literal contents are data, not identifiers.
        String withoutStrings = arg.replaceAll("\"(\\\\.|[^\"\\\\])*\"", "\"\"");
        Matcher matcher = Pattern.compile("\\b([a-z][A-Za-z0-9_]*)\\b").matcher(withoutStrings);
        while (matcher.find()) {
            int start = matcher.start();
            if (start > 0 && (arg.charAt(start - 1) == '.' || arg.charAt(start - 1) == '$')) {
                continue; // member access, not a bare identifier
            }
            int end = matcher.end();
            boolean followedByParen = end < arg.length() && arg.charAt(end) == '(';
            if (followedByParen) {
                continue; // helper method invocation
            }
            if (!LOWERCASE_WHITELIST.contains(matcher.group(1))) {
                return true;
            }
        }
        return false;
    }

    private static Long literalLong(List<String> args, int index) {
        if (index < 0 || index >= args.size()) return null;
        String arg = args.get(index);
        if (!NUMBER_LITERAL.matcher(arg).matches()) return null;
        return Long.parseLong(arg.replace("_", "").replaceFirst("[Ll]$", ""));
    }

    private static ChanceParse parseChances(List<String> args, int index) {
        if (index < 0 || index >= args.size()) return new ChanceParse(null, null);
        String arg = args.get(index);
        if (arg.equals("ZL_LONG")) return new ChanceParse(null, null);
        if (NUMBER_LITERAL.matcher(arg).matches()) {
            return new ChanceParse(
                Long.parseLong(arg.replace("_", "").replaceFirst("[Ll]$", "")), null);
        }
        Matcher array = CHANCE_ARRAY.matcher(arg);
        if (array.matches()) {
            List<Long> values = new ArrayList<>();
            for (String part : array.group(1).split(",")) {
                String trimmed = part.trim();
                if (!NUMBER_LITERAL.matcher(trimmed).matches()) {
                    return new ChanceParse(null, null);
                }
                values.add(Long.parseLong(
                    trimmed.replace("_", "").replaceFirst("[Ll]$", "")));
            }
            return new ChanceParse(null, values);
        }
        return new ChanceParse(null, null);
    }

    // ------------------------------------------------------------------
    // Source scanning helpers
    // ------------------------------------------------------------------

    private static String receiverOf(String captured) {
        return captured;
    }

    static List<Integer> lineStarts(String source) {
        List<Integer> starts = new ArrayList<>();
        starts.add(0);
        for (int index = 0; index < source.length(); index++) {
            if (source.charAt(index) == '\n') starts.add(index + 1);
        }
        return starts;
    }

    static int line(List<Integer> lineStarts, int offset) {
        int low = 0;
        int high = lineStarts.size() - 1;
        while (low < high) {
            int mid = (low + high + 1) / 2;
            if (lineStarts.get(mid) <= offset) low = mid;
            else high = mid - 1;
        }
        return low + 1;
    }

    /**
     * Returns [start, end) offset ranges that sit inside a for/while/do body.
     *
     * <p>Covers both braced bodies ({@code for(...) { ... }}) and brace-less
     * single-statement bodies ({@code for(...) stmt;}) — the latter ends at the
     * first top-level {@code ;} after the loop head.
     */
    static List<int[]> loopRegions(String source) {
        List<int[]> regions = new ArrayList<>();
        java.util.Deque<Boolean> loopStack = new java.util.ArrayDeque<>();
        int loopDepth = 0;
        int regionStart = -1;
        boolean pendingLoop = false;
        // Set after a for/while header whose next non-space char is not '{':
        // the body is the single statement up to the next top-level ';'.
        int statementBodyStart = -1;
        int escaped = -1;
        for (int index = 0; index < source.length(); index++) {
            char current = source.charAt(index);
            if (index == escaped) {
                continue;
            }
            if (current == '\\') {
                escaped = index + 1;
                continue;
            }
            if (current == '"') {
                index = skipString(source, index);
                continue;
            }
            if (current == '\'') {
                index = Math.min(source.length() - 1, index + 2);
                continue;
            }
            if (statementBodyStart >= 0) {
                // Tracking a brace-less loop body: it ends at the first ';'
                // outside any nested parentheses (e.g. the call's own argument
                // list). Nested blocks inside the statement (if/for) are
                // approximated conservatively: a ';' anywhere ahead still ends
                // the region, which is safe because a call starting inside the
                // statement is what matters.
                if (current == ';') {
                    regions.add(new int[] {statementBodyStart, index + 1});
                    statementBodyStart = -1;
                }
                continue;
            }
            if (Character.isLetter(current)) {
                int end = index;
                while (end < source.length()
                        && Character.isLetterOrDigit(source.charAt(end))) end++;
                String word = source.substring(index, end);
                if (word.equals("for") || word.equals("while") || word.equals("do")) {
                    int cursor = end;
                    if (!word.equals("do")) {
                        while (cursor < source.length()
                                && Character.isWhitespace(source.charAt(cursor))) cursor++;
                        if (cursor < source.length() && source.charAt(cursor) == '(') {
                            cursor = closeParen(source, cursor) + 1;
                            if (cursor <= 0) return regions;
                        }
                    }
                    while (cursor < source.length()
                            && Character.isWhitespace(source.charAt(cursor))) cursor++;
                    if (cursor < source.length() && source.charAt(cursor) == '{') {
                        pendingLoop = true;
                    } else if (cursor < source.length() && word.equals("do")) {
                        // do-while without braces or with braces both handled below.
                        pendingLoop = false;
                        statementBodyStart = cursor;
                    } else if (cursor < source.length()) {
                        // Brace-less single-statement body.
                        statementBodyStart = cursor;
                    }
                }
                index = end - 1;
                continue;
            }
            if (current == '{') {
                loopStack.push(pendingLoop);
                if (pendingLoop && loopDepth == 0) regionStart = index;
                if (pendingLoop) loopDepth++;
                pendingLoop = false;
            } else if (current == '}') {
                if (!loopStack.isEmpty()) {
                    boolean wasLoop = loopStack.pop();
                    if (wasLoop) {
                        loopDepth--;
                        if (loopDepth == 0 && regionStart >= 0) {
                            regions.add(new int[] {regionStart, index + 1});
                            regionStart = -1;
                        }
                    }
                }
            }
        }
        return regions;
    }

    private static int skipString(String source, int start) {
        for (int index = start + 1; index < source.length(); index++) {
            if (source.charAt(index) == '\\') {
                index++;
                continue;
            }
            if (source.charAt(index) == '"') return index;
        }
        return source.length() - 1;
    }

    static boolean inLoop(List<int[]> regions, int offset) {
        for (int[] region : regions) {
            if (offset >= region[0] && offset < region[1]) return true;
        }
        return false;
    }

    static int closeParen(String source, int open) {
        int depth = 0;
        for (int index = open; index < source.length(); index++) {
            char current = source.charAt(index);
            if (current == '"') {
                index = skipString(source, index);
                continue;
            }
            if (current == '\'') {
                index = Math.min(source.length() - 1, index + 2);
                continue;
            }
            if (current == '(') depth++;
            else if (current == ')') {
                depth--;
                if (depth == 0) return index;
            }
        }
        return -1;
    }

    static List<String> splitArguments(String body) {
        List<String> result = new ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int index = 0; index < body.length(); index++) {
            char current = body.charAt(index);
            if (current == '"') {
                index = skipString(body, index);
                continue;
            }
            if (current == '\'' ) {
                index = Math.min(body.length() - 1, index + 2);
                continue;
            }
            if (current == '(' || current == '[' || current == '{') depth++;
            else if (current == ')' || current == ']' || current == '}') depth--;
            else if (current == ',' && depth == 0) {
                result.add(normalize(body.substring(start, index)));
                start = index + 1;
            }
        }
        String tail = normalize(body.substring(start));
        if (!(tail.isEmpty() && result.isEmpty())) {
            result.add(tail);
        }
        return result;
    }

    /** Collapses whitespace runs (including newlines) into single spaces. */
    static String normalize(String expression) {
        return expression.replaceAll("\\s+", " ").trim();
    }

    private static long countCalls(Path root) throws IOException {
        if (!Files.exists(root)) return 0;
        long count = 0;
        List<Path> files = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(root)) {
            stream.filter(path -> Files.isRegularFile(path)
                    && path.getFileName().toString().endsWith(".java"))
                .forEach(files::add);
        }
        files.sort(Comparator.comparing(Path::toString));
        for (Path file : files) {
            count += countPattern(JavaSourceSanitizer.stripComments(
                Files.readString(file, StandardCharsets.UTF_8)));
        }
        return count;
    }

    private static long countPattern(String sanitized) {
        Matcher matcher = CALL_PATTERN.matcher(sanitized);
        long count = 0;
        while (matcher.find()) count++;
        return count;
    }

    // ------------------------------------------------------------------
    // JSON assembly
    // ------------------------------------------------------------------

    private static JsonObject catalogJson(String legacyCommit, List<RecipeEntry> entries) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        root.addProperty("legacyCommit", legacyCommit);
        root.addProperty("semantics",
            "Static call-site extraction of legacy gregtech/loaders recipe registrations."
                + " Symbol expressions are preserved verbatim; only arbitration-table"
                + " known symbols are resolved. Field semantics align with the core"
                + " ProcessingRecipe value model of T127F batch A (outputChances in"
                + " basis points with 10000 = 100%, specialValue unit declared by the"
                + " recipe map, euPerTick = legacy mEUt).");
        JsonArray array = new JsonArray();
        for (RecipeEntry entry : entries) {
            array.add(entryJson(entry));
        }
        root.add("recipeCalls", array);
        return root;
    }

    private static JsonObject entryJson(RecipeEntry entry) {
        JsonObject root = new JsonObject();
        JsonObject source = new JsonObject();
        source.addProperty("path", entry.sourcePath());
        source.addProperty("line", entry.sourceLine());
        root.add("source", source);
        root.addProperty("receiver", entry.receiver());
        if (!entry.mapSymbol().isEmpty()) {
            root.addProperty("mapSymbol", "RM." + entry.mapSymbol());
            root.addProperty("recipeMapId",
                "gt6modern:recipe_map/" + entry.mapSymbol().toLowerCase(Locale.ROOT));
        }
        root.addProperty("method", entry.method());
        root.addProperty("signatureFamily", entry.family());
        root.addProperty("status", entry.status());
        if (!entry.reason().isEmpty()) {
            root.addProperty("unresolvedReason", entry.reason());
        }
        numberField(root, "euPerTick", entry.eut());
        numberField(root, "duration", entry.duration());
        ChanceParse chanceParse = entry.chanceParse();
        if (chanceParse != null) {
            if (chanceParse.chance() != null) {
                numberField(root, "outputChance", chanceParse.chance());
            }
            if (chanceParse.chances() != null) {
                JsonArray chanceArray = new JsonArray();
                chanceParse.chances().forEach(chanceArray::add);
                root.add("outputChances", chanceArray);
            }
        }
        if (entry.specialValue() != null) {
            numberField(root, "specialValue", entry.specialValue());
        }
        root.add("flags", entry.flags());
        JsonArray args = new JsonArray();
        for (ArgInfo arg : entry.args()) {
            JsonObject argJson = new JsonObject();
            argJson.addProperty("text", arg.text());
            argJson.addProperty("kind", arg.kind());
            argJson.addProperty("dynamic", arg.dynamic());
            if (arg.resolution() != null) argJson.add("resolution", arg.resolution());
            args.add(argJson);
        }
        root.add("args", args);
        return root;
    }

    private static void numberField(JsonObject root, String name, Long value) {
        if (value == null) {
            root.add(name, com.google.gson.JsonNull.INSTANCE);
        } else {
            root.addProperty(name, value);
        }
    }

    private static JsonObject summaryJson(
        String legacyCommit,
        List<RecipeEntry> entries,
        long totalCalls,
        long fakeCalls,
        long fakeFlagCalls,
        long compatCalls,
        long rmHelperCalls,
        int loaderFileCount,
        SymbolTables tables
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        root.addProperty("legacyCommit", legacyCommit);
        root.addProperty("loaderFileCount", loaderFileCount);
        root.addProperty("totalCalls", totalCalls);
        root.addProperty("extractedEntries", entries.size());
        root.addProperty("skippedFakeCalls", fakeCalls);
        root.addProperty("skippedFakeFlagCalls", fakeFlagCalls);
        root.addProperty("skippedCompatCalls", compatCalls);
        root.addProperty("skippedRmHelperCalls", rmHelperCalls);
        JsonObject byStatus = new JsonObject();
        byStatus.addProperty("resolved", entries.stream()
            .filter(entry -> entry.status().equals("resolved")).count());
        byStatus.addProperty("unresolved", entries.stream()
            .filter(entry -> entry.status().equals("unresolved")).count());
        root.add("byStatus", byStatus);
        JsonObject reasons = new JsonObject();
        entries.stream().filter(entry -> !entry.reason().isEmpty()).collect(
            java.util.stream.Collectors.groupingBy(
                RecipeEntry::reason, TreeMap::new, java.util.stream.Collectors.counting())
        ).forEach(reasons::addProperty);
        root.add("unresolvedReasons", reasons);
        JsonObject byFile = new JsonObject();
        entries.stream().filter(entry -> entry.status().equals("unresolved")).collect(
            java.util.stream.Collectors.groupingBy(
                RecipeEntry::sourcePath, TreeMap::new, java.util.stream.Collectors.counting())
        ).forEach(byFile::addProperty);
        root.add("unresolvedByFile", byFile);
        JsonObject byFamily = new JsonObject();
        entries.stream().collect(java.util.stream.Collectors.groupingBy(
            RecipeEntry::family, TreeMap::new, java.util.stream.Collectors.counting())
        ).forEach(byFamily::addProperty);
        root.add("bySignatureFamily", byFamily);
        JsonObject byMap = new JsonObject();
        entries.stream().filter(entry -> !entry.mapSymbol().isEmpty()).collect(
            java.util.stream.Collectors.groupingBy(
                RecipeEntry::mapSymbol, TreeMap::new, java.util.stream.Collectors.counting())
        ).forEach(byMap::addProperty);
        root.add("byMapSymbol", byMap);
        JsonObject symbols = new JsonObject();
        symbols.addProperty("materialSymbolsKnown", tables.materials.size());
        symbols.addProperty("formSymbolsKnown", tables.forms.size());
        symbols.addProperty("fluidSymbolsKnown", tables.fluids.size());
        root.add("arbitrationTables", symbols);
        return root;
    }

    // ------------------------------------------------------------------
    // Support records
    // ------------------------------------------------------------------

    record ChanceParse(Long chance, List<Long> chances) {
    }

    record ArgInfo(String text, String kind, boolean dynamic, JsonObject resolution) {
    }

    record RecipeEntry(
        String sourcePath,
        int sourceLine,
        String receiver,
        String mapSymbol,
        String method,
        String family,
        Long eut,
        Long duration,
        ChanceParse chanceParse,
        Long specialValue,
        JsonObject flags,
        List<ArgInfo> args,
        String status,
        String reason
    ) {
    }

    static final class SymbolTables {
        final Map<String, String> materials;
        final Map<String, String> forms;
        final Map<String, String> fluids;

        private SymbolTables(
            Map<String, String> materials,
            Map<String, String> forms,
            Map<String, String> fluids
        ) {
            this.materials = materials;
            this.forms = forms;
            this.fluids = fluids;
        }

        static SymbolTables empty() {
            return new SymbolTables(Map.of(), Map.of(), Map.of());
        }

        static SymbolTables from(
            JsonObject materialCatalog,
            JsonObject formCatalog,
            JsonObject fluidCatalog
        ) {
            Map<String, String> materials = new TreeMap<>();
            for (JsonElement element : materialCatalog.getAsJsonArray("identities")) {
                JsonObject identity = element.getAsJsonObject();
                materials.put(text(identity, "legacySymbol"), text(identity, "modernId"));
            }
            Map<String, String> forms = new TreeMap<>();
            for (JsonElement element : formCatalog.getAsJsonArray("forms")) {
                JsonObject form = element.getAsJsonObject();
                forms.put(text(form, "legacyId"), "gt6modern:form/" + text(form, "modernPath"));
            }
            Map<String, String> fluids = new TreeMap<>();
            for (JsonElement element : fluidCatalog.getAsJsonArray("fluids")) {
                JsonObject fluid = element.getAsJsonObject();
                String id = text(fluid, "id");
                for (JsonElement name : fluid.getAsJsonArray("legacyNames")) {
                    fluids.put(name.getAsString(), id);
                }
                for (JsonElement label : fluid.getAsJsonArray("legacyAliasLabels")) {
                    fluids.putIfAbsent(label.getAsString(), id);
                }
            }
            return new SymbolTables(
                Map.copyOf(materials), Map.copyOf(forms), Map.copyOf(fluids));
        }
    }

    record GeneratedFiles(Map<String, String> files) {
        GeneratedFiles {
            files = Map.copyOf(files);
        }

        String digest() {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                files.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
                    digest.update(entry.getKey().getBytes(StandardCharsets.UTF_8));
                    digest.update((byte) 0);
                    digest.update(entry.getValue().getBytes(StandardCharsets.UTF_8));
                });
                return java.util.HexFormat.of().formatHex(digest.digest());
            } catch (NoSuchAlgorithmException exception) {
                throw new IllegalStateException(exception);
            }
        }

        void writeTo(Path root) throws IOException {
            for (Map.Entry<String, String> entry : files.entrySet()) {
                Path target = root.resolve(entry.getKey());
                Files.createDirectories(target.getParent());
                Files.writeString(target, entry.getValue(), StandardCharsets.UTF_8);
            }
        }

        void verifyAgainst(Path root) throws IOException {
            for (Map.Entry<String, String> entry : files.entrySet()) {
                Path target = root.resolve(entry.getKey());
                if (!Files.exists(target)) {
                    throw new IllegalStateException("Missing generated file " + entry.getKey());
                }
                String actual = Files.readString(target, StandardCharsets.UTF_8);
                if (!actual.equals(entry.getValue())) {
                    throw new IllegalStateException("Generated file is stale: " + entry.getKey());
                }
            }
        }
    }

    private static JsonObject object(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static String text(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive()) {
            throw new IllegalArgumentException("Missing text property " + key);
        }
        return value.getAsString();
    }

    private static String json(JsonObject value) {
        return GSON.toJson(value) + System.lineSeparator();
    }

    private record Cli(String operation, Path repoRoot) {
        private static Cli parse(String[] args) {
            if (args.length != 3 || (!args[0].equals("generate") && !args[0].equals("verify"))
                    || !args[1].equals("--repo-root")) {
                throw new IllegalArgumentException("Usage: generate|verify --repo-root PATH");
            }
            return new Cli(args[0], Path.of(args[2]).toAbsolutePath().normalize());
        }
    }
}
