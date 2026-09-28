// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * T127F batch F: offline progression-chain reachability checker.
 *
 * <p>Reads the migrated recipe set (every reviewed batch under
 * {@code migration/reviewed} plus the one hand-written core starter recipe),
 * applies an explicitly declared initial-obtainable set (world-generation ore
 * items; no fluids), and computes the fixpoint closure: which migrated recipes
 * a player could actually run, which are unreachable and why (missing input
 * with no producer at all, or producers that are themselves unreachable),
 * which obtainable products are dead ends within the migrated set, and which
 * recipes participate in dependency cycles.</p>
 *
 * <p>Semantics (documented in the emitted report so no consumer has to read
 * this source): an item input with {@code count > 0} is required (count 0 is
 * the D082 reserved template-input slot and is ignored); item outputs with a
 * 0-in-10000 chance never contribute to the closure; chanced outputs with a
 * positive chance do, because progression-wise a repeatable machine makes any
 * positive chance a guaranteed long-run source. Machine availability and
 * energy wiring are deliberately NOT modeled: the closure answers graph
 * reachability of materials/fluids only. Runtime rule carriers are counted
 * explicitly but are not converted into fake static graph rows: their
 * material-set expansion is dynamic and is reported separately.</p>
 */
public final class ProgressionReachabilityChecker {
    private static final String OUTPUT_JSON = "migration/generated/progression-report.json";
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    /**
     * Initial obtainable items: the four starter Overworld ore veins
     * (core/worldgen/StarterOverworldOreVeins.java, T103/D048-D057) mined
     * with vanilla tools. No fluid is initially obtainable: every catalog
     * fluid needs a machine or recipe the migrated set does not provide, and
     * granting vanilla water would be a platform assumption — the reviewed
     * batches consume no plain water anyway (D080 kept those rows
     * arbitrated).
     */
    private static final Map<String, String> INITIAL_ITEMS = initialItems();

    private static Map<String, String> initialItems() {
        // TreeMap: Map.of iteration order is unspecified and varies across
        // JVM runs, which would break byte-identical regeneration.
        Map<String, String> items = new TreeMap<>();
        items.put("item:copper/ore", "StarterOverworldOreVeins starter/copper vein (mineable with vanilla tools)");
        items.put("item:gold/ore", "StarterOverworldOreVeins starter/gold vein (mineable with vanilla tools)");
        items.put("item:iron/ore", "StarterOverworldOreVeins starter/iron vein (mineable with vanilla tools)");
        items.put("item:tin/ore", "StarterOverworldOreVeins starter/tin vein (mineable with vanilla tools)");
        return java.util.Collections.unmodifiableMap(items);
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 3 || !args[1].equals("--repo-root")) {
            throw new IllegalArgumentException("Usage: generate|verify --repo-root PATH");
        }
        Path root = Path.of(args[2]).toAbsolutePath().normalize();
        Map<String, String> files = Map.of(OUTPUT_JSON, render(load(root), root));
        if (args[0].equals("generate")) {
            Path target = root.resolve(OUTPUT_JSON);
            Files.createDirectories(target.getParent());
            Files.writeString(target, files.get(OUTPUT_JSON), StandardCharsets.UTF_8);
        } else if (args[0].equals("verify")) {
            Path target = root.resolve(OUTPUT_JSON);
            if (!Files.exists(target)) {
                throw new IllegalStateException("Missing tracked file: " + target);
            }
            String tracked = Files.readString(target, StandardCharsets.UTF_8);
            if (!tracked.equals(files.get(OUTPUT_JSON))) {
                throw new IllegalStateException("Stale tracked file (rerun the generator): " + target);
            }
        } else {
            throw new IllegalArgumentException("Unknown operation: " + args[0]);
        }
    }

    // ------------------------------------------------------------------ //
    // Input model                                                        //
    // ------------------------------------------------------------------ //

    /** One migrated recipe in the progression graph. */
    record GraphRecipe(
        String modernId,
        String batchId,
        List<ItemInput> itemInputs,
        List<FluidInput> fluidInputs,
        List<ItemOutput> itemOutputs,
        List<FluidInput> fluidOutputs,
        String provenance
    ) {
    }

    record ItemInput(String node, long count) {
    }

    record FluidInput(String node, long amountMb) {
    }

    record ItemOutput(String node, long count, long chanceBp) {
    }

    record RuntimeCarrier(String runtimeRecipe, String batchId, String kind, int ruleCount) {
    }

    record RecipeSet(
        List<GraphRecipe> recipes,
        List<RuntimeCarrier> runtimeCarriers,
        Map<String, String> initialItems
    ) {
    }

    /** Loads every reviewed recipe batch plus the core starter recipe. */
    static RecipeSet load(Path repoRoot) throws IOException {
        Path reviewed = repoRoot.resolve("migration/reviewed");
        List<Path> batchFiles;
        try (var stream = Files.list(reviewed)) {
            batchFiles = stream.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().toList();
        }
        List<GraphRecipe> recipes = new ArrayList<>();
        List<RuntimeCarrier> runtimeCarriers = new ArrayList<>();
        for (Path batchFile : batchFiles) {
            JsonObject batch = JsonParser.parseString(
                Files.readString(batchFile, StandardCharsets.UTF_8)).getAsJsonObject();
            String batchId = batch.get("batchId").getAsString();
            String kind = batch.has("kind") ? batch.get("kind").getAsString() : null;
            boolean hasAny = !readArray(batch, "recipes").isEmpty()
                || !readArray(batch, "fluidRecipes").isEmpty()
                || !readArray(batch, "generalizedRecipes").isEmpty()
                || !readArray(batch, "universalRecipes").isEmpty();
            if ("handler-rules".equals(kind)) {
                if (hasAny) {
                    throw new IllegalStateException(
                        "Handler-rule batch " + batchId + " must not carry static recipe arrays");
                }
                JsonArray handlerRules = readArray(batch, "handlerRules");
                if (handlerRules.isEmpty() || !batch.has("runtimeRecipe")
                        || batch.get("runtimeRecipe").getAsString().isBlank()) {
                    throw new IllegalStateException(
                        "Handler-rule batch " + batchId + " lacks runtime carrier metadata");
                }
                Set<String> sourceKeys = new TreeSet<>();
                Set<Integer> sourceLines = new TreeSet<>();
                for (var element : handlerRules) {
                    JsonObject rule = element.getAsJsonObject();
                    if (!sourceKeys.add(rule.get("sourceEntryKey").getAsString())
                            || !sourceLines.add(rule.get("sourceLine").getAsInt())) {
                        throw new IllegalStateException(
                            "Handler-rule batch " + batchId + " has duplicate source identity");
                    }
                }
                runtimeCarriers.add(new RuntimeCarrier(
                    batch.get("runtimeRecipe").getAsString(), batchId, kind, handlerRules.size()
                ));
                continue;
            }
            if (!hasAny) {
                if (kind != null) {
                    throw new IllegalStateException(
                        "Batch " + batchId + " declares kind " + kind + " but carries no recipes");
                }
                continue; // content-only batch (materials/forms), no recipes to graph
            }
            switch (kind) {
                case "processing-recipes" -> readArray(batch, "recipes").forEach(e ->
                    recipes.add(itemRecipe(e.getAsJsonObject(), batchId)));
                case "fluid-processing-recipes" -> readArray(batch, "fluidRecipes").forEach(e ->
                    recipes.add(fluidRecipe(e.getAsJsonObject(), batchId)));
                case "generalized-recipes" -> readArray(batch, "generalizedRecipes").forEach(e ->
                    recipes.add(generalizedRecipe(e.getAsJsonObject(), batchId)));
                case "universal-recipes" -> readArray(batch, "universalRecipes").forEach(e ->
                    recipes.add(universalRecipe(e.getAsJsonObject(), batchId)));
                default -> throw new IllegalStateException(
                    "Batch " + batchId + " has recipe arrays under unknown kind " + kind);
            }
        }
        Set<String> seenIds = new TreeSet<>();
        for (GraphRecipe recipe : recipes) {
            if (!seenIds.add(recipe.modernId())) {
                throw new IllegalStateException("Duplicate recipe id across inputs: " + recipe.modernId());
            }
        }
        recipes.add(bronzeStarter());
        Set<String> carrierIds = new TreeSet<>();
        runtimeCarriers.forEach(carrier -> {
            if (!carrierIds.add(carrier.runtimeRecipe())) {
                throw new IllegalStateException("Duplicate runtime recipe carrier: " + carrier.runtimeRecipe());
            }
        });
        return new RecipeSet(List.copyOf(recipes), List.copyOf(runtimeCarriers), INITIAL_ITEMS);
    }

    private static JsonArray readArray(JsonObject batch, String member) {
        return batch.has(member) ? batch.getAsJsonArray(member) : new JsonArray();
    }

    private static GraphRecipe itemRecipe(JsonObject recipe, String batchId) {
        List<ItemInput> inputs = new ArrayList<>();
        inputs.add(itemInput(recipe.getAsJsonObject("input")));
        List<ItemOutput> outputs = new ArrayList<>();
        for (var element : recipe.getAsJsonArray("outputs")) {
            outputs.add(itemOutput(element.getAsJsonObject(), 10000));
        }
        return new GraphRecipe(
            recipe.get("modernId").getAsString(),
            batchId,
            List.copyOf(inputs),
            List.of(),
            List.copyOf(outputs),
            List.of(),
            provenance(recipe)
        );
    }

    private static GraphRecipe fluidRecipe(JsonObject recipe, String batchId) {
        // Codex review on PR #258 (2026-09-27, #2): a fluid batch may declare item
        // byproducts (batch-009 sluice juice). Mirror generalizedRecipe so those
        // outputs become producer nodes instead of silently vanishing.
        List<ItemOutput> itemOutputs = new ArrayList<>();
        if (recipe.has("item_outputs")) {
            JsonArray outputs = recipe.getAsJsonArray("item_outputs");
            JsonArray chances = recipe.has("item_output_chances")
                ? recipe.getAsJsonArray("item_output_chances") : null;
            for (int index = 0; index < outputs.size(); index++) {
                long chance = chances != null ? chances.get(index).getAsLong() : 10000;
                itemOutputs.add(itemOutput(outputs.get(index).getAsJsonObject(), chance));
            }
        }
        return new GraphRecipe(
            recipe.get("modernId").getAsString(),
            batchId,
            List.of(),
            fluidList(recipe, "fluidInputs"),
            List.copyOf(itemOutputs),
            fluidList(recipe, "fluidOutputs"),
            provenance(recipe)
        );
    }

    private static GraphRecipe generalizedRecipe(JsonObject recipe, String batchId) {
        List<ItemInput> itemInputs = new ArrayList<>();
        for (var element : recipe.getAsJsonArray("itemInputs")) {
            itemInputs.add(itemInput(element.getAsJsonObject()));
        }
        JsonArray outputs = recipe.getAsJsonArray("outputs");
        JsonArray chances = recipe.has("outputChances")
            ? recipe.getAsJsonArray("outputChances")
            : null;
        List<ItemOutput> itemOutputs = new ArrayList<>();
        for (int index = 0; index < outputs.size(); index++) {
            long chance = chances != null ? chances.get(index).getAsLong() : 10000;
            itemOutputs.add(itemOutput(outputs.get(index).getAsJsonObject(), chance));
        }
        return new GraphRecipe(
            recipe.get("modernId").getAsString(),
            batchId,
            List.copyOf(itemInputs),
            fluidList(recipe, "fluidInputs"),
            List.copyOf(itemOutputs),
            fluidList(recipe, "fluidOutputs"),
            provenance(recipe)
        );
    }

    private static GraphRecipe universalRecipe(JsonObject recipe, String batchId) {
        List<ItemInput> itemInputs = new ArrayList<>();
        for (var element : recipe.getAsJsonArray("itemInputs")) {
            JsonObject input = element.getAsJsonObject();
            itemInputs.add(new ItemInput(
                universalItemNode(input.getAsJsonObject("selector")),
                input.get("count").getAsLong()
            ));
        }
        return new GraphRecipe(
            recipe.get("modernId").getAsString(),
            batchId,
            List.copyOf(itemInputs),
            fluidList(recipe, "fluidInputs"),
            List.of(),
            fluidList(recipe, "fluidOutputs"),
            provenance(recipe)
        );
    }

    private static String universalItemNode(JsonObject selector) {
        return switch (selector.get("kind").getAsString()) {
            case "item" -> "item:" + selector.get("id").getAsString();
            case "catalog_material" -> {
                String material = selector.get("material").getAsString();
                int separator = material.indexOf(':');
                if (separator >= 0) {
                    material = material.substring(separator + 1);
                }
                yield "item:" + material + "/" + selector.get(selector.has("formPath") ? "formPath" : "form").getAsString();
            }
            default -> throw new IllegalStateException(
                "Unsupported universal item selector kind " + selector.get("kind").getAsString()
            );
        };
    }

    /**
     * The single hand-written core starter recipe (molten Bronze Mixer) is
     * declared here rather than parsed from core Java source; its values are
     * locked by {@code ChemFluidRecipeBatchTest} in core.
     */
    private static GraphRecipe bronzeStarter() {
        return new GraphRecipe(
            "mixer/molten_bronze",
            "core-starter",
            List.of(),
            List.of(new FluidInput("fluid:gt6modern:molten_copper", 3),
                new FluidInput("fluid:gt6modern:molten_tin", 1)),
            List.of(),
            List.of(new FluidInput("fluid:gt6modern:molten_bronze", 4)),
            "core/src/main/java/org/gt6modern/core/recipe/StarterFluidProcessingRecipes.java"
                + " (MOLTEN_BRONZE, hand-written starter; values locked by ChemFluidRecipeBatchTest)"
        );
    }

    private static ItemInput itemInput(JsonObject input) {
        return new ItemInput(
            "item:" + input.get("material").getAsString() + "/" + input.get("form").getAsString(),
            input.get("count").getAsLong()
        );
    }

    private static ItemOutput itemOutput(JsonObject output, long chanceBp) {
        return new ItemOutput(
            "item:" + output.get("material").getAsString() + "/" + output.get("form").getAsString(),
            output.get("count").getAsLong(),
            chanceBp
        );
    }

    private static List<FluidInput> fluidList(JsonObject recipe, String member) {
        List<FluidInput> fluids = new ArrayList<>();
        if (!recipe.has(member)) {
            return List.of();
        }
        for (var element : recipe.getAsJsonArray(member)) {
            JsonObject fluid = element.getAsJsonObject();
            fluids.add(new FluidInput(
                "fluid:" + fluid.get("fluid").getAsString(),
                fluid.get("amountMb").getAsLong()
            ));
        }
        return List.copyOf(fluids);
    }

    private static String provenance(JsonObject recipe) {
        JsonObject legacy = recipe.getAsJsonObject("legacyProvenance");
        return legacy.get("legacyFile").getAsString() + " L" + legacy.get("legacyLines").getAsString();
    }

    // ------------------------------------------------------------------ //
    // Closure analysis (pure, unit-testable)                             //
    // ------------------------------------------------------------------ //

    /** Input-blocking classification for one unreachable recipe. */
    record Blocking(String node, String status, List<String> producerRecipes) {
    }

    record RecipeVerdict(
        GraphRecipe recipe,
        boolean reachable,
        List<Blocking> blocking,
        Set<String> unlockedNodes
    ) {
    }

    record Cycle(List<String> recipeIds, boolean reachable) {
    }

    record Analysis(
        List<RecipeVerdict> verdicts,
        Map<String, Boolean> nodeObtainable,
        Map<String, Set<String>> producers,
        Map<String, Set<String>> consumers,
        List<String> deadEnds,
        List<Cycle> cycles
    ) {
    }

    static Analysis compute(List<GraphRecipe> recipes, Map<String, String> initialItems) {
        Map<String, Set<String>> producers = new TreeMap<>();
        Map<String, Set<String>> consumers = new TreeMap<>();
        for (GraphRecipe recipe : recipes) {
            for (ItemInput input : recipe.itemInputs()) {
                if (input.count() > 0) {
                    consumers.computeIfAbsent(input.node(), k -> new TreeSet<>()).add(recipe.modernId());
                }
            }
            for (FluidInput input : recipe.fluidInputs()) {
                consumers.computeIfAbsent(input.node(), k -> new TreeSet<>()).add(recipe.modernId());
            }
            for (ItemOutput output : recipe.itemOutputs()) {
                if (output.count() > 0 && output.chanceBp() > 0) {
                    producers.computeIfAbsent(output.node(), k -> new TreeSet<>()).add(recipe.modernId());
                }
            }
            for (FluidInput output : recipe.fluidOutputs()) {
                producers.computeIfAbsent(output.node(), k -> new TreeSet<>()).add(recipe.modernId());
            }
        }

        // Fixpoint closure over the initial set.
        Map<String, Boolean> obtainable = new TreeMap<>();
        initialItems.keySet().forEach(node -> obtainable.put(node, true));
        Set<String> reachable = new TreeSet<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (GraphRecipe recipe : recipes) {
                if (reachable.contains(recipe.modernId())) {
                    continue;
                }
                boolean allInputsObtainable = requiredNodes(recipe).stream().allMatch(obtainable::containsKey);
                if (allInputsObtainable) {
                    reachable.add(recipe.modernId());
                    for (String node : producedNodes(recipe)) {
                        changed |= obtainable.put(node, true) == null;
                    }
                    changed = true;
                }
            }
        }

        // Per-recipe verdicts.
        Map<String, GraphRecipe> byId = new TreeMap<>();
        recipes.forEach(recipe -> byId.put(recipe.modernId(), recipe));
        List<RecipeVerdict> verdicts = new ArrayList<>();
        for (GraphRecipe recipe : recipes) {
            boolean isReachable = reachable.contains(recipe.modernId());
            List<Blocking> blocking = new ArrayList<>();
            if (!isReachable) {
                for (String node : requiredNodes(recipe)) {
                    if (obtainable.containsKey(node)) {
                        continue; // satisfied; some OTHER input is blocking
                    }
                    Set<String> nodeProducers = producers.getOrDefault(node, Set.of());
                    blocking.add(new Blocking(
                        node,
                        nodeProducers.isEmpty() ? "no-producer" : "unreachable-producers",
                        List.copyOf(nodeProducers)
                    ));
                }
            }
            Set<String> unlocked = new TreeSet<>();
            for (String node : producedNodes(recipe)) {
                if (!initialItems.containsKey(node)) {
                    unlocked.add(node);
                }
            }
            verdicts.add(new RecipeVerdict(recipe, isReachable, List.copyOf(blocking), unlocked));
        }

        // Dead ends: obtainable non-initial products no recipe consumes.
        List<String> deadEnds = new ArrayList<>();
        for (Map.Entry<String, Boolean> entry : obtainable.entrySet()) {
            String node = entry.getKey();
            if (!initialItems.containsKey(node) && !consumers.containsKey(node)) {
                deadEnds.add(node);
            }
        }

        return new Analysis(
            List.copyOf(verdicts),
            obtainable,
            producers,
            consumers,
            List.copyOf(deadEnds),
            cycles(recipes, byId, consumers, producers, reachable)
        );
    }

    private static List<String> requiredNodes(GraphRecipe recipe) {
        List<String> nodes = new ArrayList<>();
        for (ItemInput input : recipe.itemInputs()) {
            if (input.count() > 0) {
                nodes.add(input.node());
            }
        }
        recipe.fluidInputs().forEach(input -> nodes.add(input.node()));
        return nodes;
    }

    private static List<String> producedNodes(GraphRecipe recipe) {
        List<String> nodes = new ArrayList<>();
        for (ItemOutput output : recipe.itemOutputs()) {
            if (output.count() > 0 && output.chanceBp() > 0) {
                nodes.add(output.node());
            }
        }
        recipe.fluidOutputs().forEach(output -> nodes.add(output.node()));
        return nodes;
    }

    /**
     * Strongly connected components (Tarjan, iterative) over the
     * recipe-dependency graph recipe A -> recipe B when A consumes a node
     * that B produces. Components with at least two members, or a single
     * recipe consuming its own output, are cycles.
     */
    private static List<Cycle> cycles(
        List<GraphRecipe> recipes,
        Map<String, GraphRecipe> byId,
        Map<String, Set<String>> consumers,
        Map<String, Set<String>> producers,
        Set<String> reachable
    ) {
        Map<String, List<String>> edges = new TreeMap<>();
        for (GraphRecipe recipe : recipes) {
            Set<String> targets = new TreeSet<>();
            for (String node : requiredNodes(recipe)) {
                for (String producer : producers.getOrDefault(node, Set.of())) {
                    if (!producer.equals(recipe.modernId())) {
                        targets.add(producer);
                    }
                }
            }
            boolean selfLoop = requiredNodes(recipe).stream()
                .anyMatch(node -> producers.getOrDefault(node, Set.of()).contains(recipe.modernId()));
            targets.add(recipe.modernId() + (selfLoop ? "#self" : ""));
            edges.put(recipe.modernId(), new ArrayList<>(targets));
        }

        List<Cycle> result = new ArrayList<>();
        Map<String, Integer> index = new TreeMap<>();
        Map<String, Integer> low = new TreeMap<>();
        Map<String, Boolean> onStack = new TreeMap<>();
        Deque<String> stack = new ArrayDeque<>();
        int[] counter = {0};
        for (String root : edges.keySet()) {
            if (index.containsKey(root)) {
                continue;
            }
            // Iterative Tarjan.
            Deque<String> frames = new ArrayDeque<>();
            Deque<java.util.Iterator<String>> iterators = new ArrayDeque<>();
            frames.push(root);
            iterators.push(edges.get(root).iterator());
            index.put(root, counter[0]);
            low.put(root, counter[0]);
            counter[0]++;
            stack.push(root);
            onStack.put(root, true);
            while (!frames.isEmpty()) {
                String current = frames.peek();
                java.util.Iterator<String> iterator = iterators.peek();
                if (iterator.hasNext()) {
                    String next = iterator.next();
                    boolean selfMarker = next.endsWith("#self");
                    if (selfMarker) {
                        next = next.substring(0, next.length() - 5);
                    }
                    if (!index.containsKey(next)) {
                        index.put(next, counter[0]);
                        low.put(next, counter[0]);
                        counter[0]++;
                        stack.push(next);
                        onStack.put(next, true);
                        frames.push(next);
                        iterators.push(edges.get(next).iterator());
                    } else if (onStack.getOrDefault(next, false)) {
                        low.put(current, Math.min(low.get(current), index.get(next)));
                    }
                } else {
                    frames.pop();
                    iterators.pop();
                    if (!frames.isEmpty()) {
                        String parent = frames.peek();
                        low.put(parent, Math.min(low.get(parent), low.get(current)));
                    }
                    if (low.get(current).equals(index.get(current))) {
                        List<String> component = new ArrayList<>();
                        String member;
                        do {
                            member = stack.pop();
                            onStack.put(member, false);
                            component.add(member);
                        } while (!member.equals(current));
                        boolean selfLoop = requiredNodes(byId.get(current)).stream()
                            .anyMatch(node -> producers.getOrDefault(node, Set.of()).contains(current));
                        if (component.size() >= 2 || selfLoop) {
                            java.util.Collections.sort(component);
                            result.add(new Cycle(
                                List.copyOf(component),
                                component.stream().anyMatch(reachable::contains)
                            ));
                        }
                    }
                }
            }
        }
        return result;
    }

    // ------------------------------------------------------------------ //
    // Rendering                                                          //
    // ------------------------------------------------------------------ //

    static String render(RecipeSet set, Path repoRoot) throws IOException {
        String legacyCommit = Files.readString(repoRoot.resolve("gradle.properties"), StandardCharsets.UTF_8)
            .lines().filter(line -> line.startsWith("legacy_reference_commit="))
            .map(line -> line.substring("legacy_reference_commit=".length()).trim())
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("gradle.properties lacks legacy_reference_commit"));

        Analysis analysis = compute(set.recipes(), set.initialItems());
        int reachableCount = (int) analysis.verdicts().stream().filter(RecipeVerdict::reachable).count();
        Map<String, Integer> unreachableByCause = new TreeMap<>();
        for (RecipeVerdict verdict : analysis.verdicts()) {
            if (!verdict.reachable()) {
                for (Blocking blocking : verdict.blocking()) {
                    unreachableByCause.merge(blocking.status(), 1, Integer::sum);
                }
            }
        }

        JsonObject report = new JsonObject();
        report.addProperty("schemaVersion", 1);
        report.addProperty("legacyCommit", legacyCommit);
        report.addProperty("generatedBy", "ProgressionReachabilityChecker");
        int runtimeRuleCount = set.runtimeCarriers().stream().mapToInt(RuntimeCarrier::ruleCount).sum();
        report.addProperty("migratedRecipeTotal", set.recipes().size() + runtimeRuleCount);
        report.addProperty("progressionModeledRecipeTotal", set.recipes().size());
        report.addProperty("runtimeCarrierCount", set.runtimeCarriers().size());
        report.addProperty("runtimeRuleCount", runtimeRuleCount);
        report.addProperty("reachableRecipeCount", reachableCount);
        report.addProperty("unreachableRecipeCount", set.recipes().size() - reachableCount);
        report.addProperty("progressionUnmodeledRuntimeRuleCount", runtimeRuleCount);

        JsonObject assumptions = new JsonObject();
        JsonObject initial = new JsonObject();
        set.initialItems().forEach(initial::addProperty);
        assumptions.add("initialItems", initial);
        assumptions.addProperty("initialFluids", "none: every catalog fluid needs a machine or recipe the"
            + " migrated set does not provide; granting vanilla water would be a platform assumption and no"
            + " reviewed recipe consumes plain water (D080 kept those rows arbitrated)");
        assumptions.addProperty("chancePolicy", "item outputs with chance 0/10000 never contribute to the"
            + " closure; positive chances do (a repeatable machine makes any positive chance a guaranteed"
            + " long-run source)");
        assumptions.addProperty("templateInputPolicy", "item inputs with count 0 (D082 reserved template"
            + " slots) are ignored; only count > 0 inputs are required");
        assumptions.addProperty("outOfScope", "machine availability, energy wiring and multi-block"
            + " structure requirements are not modeled: this closure answers graph reachability of"
            + " materials/fluids only; dynamic runtime rule carriers are counted separately and are"
            + " not expanded into invented static graph recipes");
        report.add("assumptions", assumptions);

        JsonObject runtimeCarriers = new JsonObject();
        for (RuntimeCarrier carrier : set.runtimeCarriers()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("batch", carrier.batchId());
            entry.addProperty("kind", carrier.kind());
            entry.addProperty("ruleCount", carrier.ruleCount());
            entry.addProperty("progressionMode", "UNMODELED_DYNAMIC_MATERIAL_SET");
            runtimeCarriers.add(carrier.runtimeRecipe(), entry);
        }
        report.add("runtimeCarriers", runtimeCarriers);

        JsonObject counts = new JsonObject();
        unreachableByCause.forEach(counts::addProperty);
        report.add("unreachableBlockingInputCounts", counts);
        report.addProperty("deadEndCount", analysis.deadEnds().size());
        report.addProperty("cycleCount", analysis.cycles().size());

        JsonObject recipes = new JsonObject();
        for (RecipeVerdict verdict : analysis.verdicts()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("batch", verdict.recipe().batchId());
            entry.addProperty("recipeMap", verdict.recipe().modernId().substring(0,
                verdict.recipe().modernId().indexOf('/')));
            entry.addProperty("reachable", verdict.reachable());
            entry.addProperty("legacyProvenance", verdict.recipe().provenance());
            if (!verdict.reachable()) {
                JsonArray blockers = new JsonArray();
                for (Blocking blocking : verdict.blocking()) {
                    JsonObject blocker = new JsonObject();
                    blocker.addProperty("input", blocking.node());
                    blocker.addProperty("status", blocking.status());
                    JsonArray producerArray = new JsonArray();
                    blocking.producerRecipes().forEach(producerArray::add);
                    blocker.add("producerRecipes", producerArray);
                    blockers.add(blocker);
                }
                entry.add("blockingInputs", blockers);
            } else {
                JsonArray unlocked = new JsonArray();
                verdict.unlockedNodes().forEach(unlocked::add);
                entry.add("unlockedNodes", unlocked);
            }
            recipes.add(verdict.recipe().modernId(), entry);
        }
        report.add("recipes", recipes);

        JsonObject deadEnds = new JsonObject();
        for (String node : analysis.deadEnds()) {
            JsonArray producersOfNode = new JsonArray();
            analysis.producers().getOrDefault(node, Set.of()).forEach(producersOfNode::add);
            deadEnds.add(node, producersOfNode);
        }
        report.add("deadEnds", deadEnds);

        JsonArray cycles = new JsonArray();
        for (Cycle cycle : analysis.cycles()) {
            JsonObject cycleEntry = new JsonObject();
            JsonArray members = new JsonArray();
            cycle.recipeIds().forEach(members::add);
            cycleEntry.add("recipes", members);
            cycleEntry.addProperty("anyMemberReachable", cycle.reachable());
            cycles.add(cycleEntry);
        }
        report.add("cycles", cycles);

        return GSON.toJson(report) + "\n";
    }
}
