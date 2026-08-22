// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * T127F batch E: builds the machine-readable manifest of legacy GT6 vanilla
 * recipe changes ({@code migration/generated/vanilla-recipe-changes.json}).
 *
 * <p>The legacy 1.7.10 runtime rewrote the vanilla crafting table at load time
 * through {@code gregapi/util/CR.java}: {@code CR.remove(...)} deleted recipes
 * by input grid, {@code CR.shaped/shapeless(...)} registered GT replacements
 * (usually guarded by {@code DEL_OTHER_*} flags that first delete every
 * colliding vanilla recipe for the same output), and further {@code CR.*}
 * calls added new vanilla-item recipes. This generator does NOT implement any
 * runtime rewriting (decision D084): it inventories every {@code CR.remove} /
 * {@code DEL_OTHER*}-flagged / vanilla-output {@code CR.shaped|shapeless} call
 * site in the pinned legacy loader files and emits the delete / modify / add
 * manifest that a later datapack-era implementation batch consumes.</p>
 *
 * <p>Out of scope by design (recorded in the manifest {@code scopeNote}):
 * crafting recipes whose output is a GT material-form item (those belong to
 * the future crafting-migration batch) and the vanilla furnace mirror (its
 * modern carrier is blocked on the ingredient side: vanilla smelting
 * ingredients cannot filter component-backed form item ids by MATERIAL_ID,
 * see D083 and the correction therein).</p>
 */
public final class VanillaRecipeChangesGenerator {
    private static final String OUTPUT_JSON = "migration/generated/vanilla-recipe-changes.json";
    private static final String SUMMARY_JSON = "migration/generated/vanilla-recipe-changes-summary.json";
    private static final String LOADERS_ROOT = "legacy-reference/src/main/java/gregtech/loaders/c";
    private static final List<String> SCANNED_FILES = List.of(
        "Loader_Recipes_Food.java",
        "Loader_Recipes_OreDict.java",
        "Loader_Recipes_Other.java",
        "Loader_Recipes_Temporary.java",
        "Loader_Recipes_Vanilla.java",
        "Loader_Recipes_Woods.java"
    );

    /**
     * Legacy 1.7.10 {@code Blocks./Items.} tokens to modern 1.21.1
     * {@code minecraft:} item ids, restricted to the tokens the scanned
     * loaders actually reference on change-relevant call sites. Unknown
     * tokens stay unmapped and keep their legacy token in the manifest.
     */
    private static final Map<String, String> VANILLA_ITEM_IDS = Map.ofEntries(
        Map.entry("Blocks.anvil", "minecraft:anvil"),
        Map.entry("Blocks.bookshelf", "minecraft:bookshelf"),
        Map.entry("Blocks.brick_block", "minecraft:bricks"),
        Map.entry("Blocks.brick_stairs", "minecraft:brick_stairs"),
        Map.entry("Blocks.chest", "minecraft:chest"),
        Map.entry("Blocks.cobblestone", "minecraft:cobblestone"),
        Map.entry("Blocks.crafting_table", "minecraft:crafting_table"),
        Map.entry("Blocks.dispenser", "minecraft:dispenser"),
        Map.entry("Blocks.dirt", "minecraft:dirt"),
        Map.entry("Blocks.enchanting_table", "minecraft:enchanting_table"),
        Map.entry("Blocks.ender_chest", "minecraft:ender_chest"),
        Map.entry("Blocks.end_stone", "minecraft:end_stone"),
        Map.entry("Blocks.fence_gate", "minecraft:oak_fence_gate"),
        Map.entry("Blocks.furnace", "minecraft:furnace"),
        Map.entry("Blocks.glass", "minecraft:glass"),
        Map.entry("Blocks.glass_pane", "minecraft:glass_pane"),
        Map.entry("Blocks.glowstone", "minecraft:glowstone"),
        Map.entry("Blocks.grass", "minecraft:grass_block"),
        Map.entry("Blocks.gravel", "minecraft:gravel"),
        Map.entry("Blocks.hopper", "minecraft:hopper"),
        Map.entry("Blocks.iron_bars", "minecraft:iron_bars"),
        Map.entry("Blocks.ladder", "minecraft:ladder"),
        Map.entry("Blocks.lever", "minecraft:lever"),
        Map.entry("Blocks.mossy_cobblestone", "minecraft:mossy_cobblestone"),
        Map.entry("Blocks.nether_brick", "minecraft:nether_bricks"),
        Map.entry("Blocks.nether_brick_fence", "minecraft:nether_brick_fence"),
        Map.entry("Blocks.nether_brick_stairs", "minecraft:nether_brick_stairs"),
        Map.entry("Blocks.netherrack", "minecraft:netherrack"),
        Map.entry("Blocks.noteblock", "minecraft:note_block"),
        Map.entry("Blocks.obsidian", "minecraft:obsidian"),
        Map.entry("Blocks.piston", "minecraft:piston"),
        Map.entry("Blocks.planks", "minecraft:oak_planks"),
        Map.entry("Blocks.pumpkin", "minecraft:carved_pumpkin"),
        Map.entry("Blocks.quartz_block", "minecraft:quartz_block"),
        Map.entry("Blocks.quartz_stairs", "minecraft:quartz_stairs"),
        Map.entry("Blocks.redstone_block", "minecraft:redstone_block"),
        Map.entry("Blocks.redstone_lamp", "minecraft:redstone_lamp"),
        Map.entry("Blocks.redstone_torch", "minecraft:redstone_torch"),
        Map.entry("Blocks.sand", "minecraft:sand"),
        Map.entry("Blocks.sandstone", "minecraft:sandstone"),
        Map.entry("Blocks.snow", "minecraft:snow_block"),
        Map.entry("Blocks.stained_glass", "minecraft:white_stained_glass"),
        Map.entry("Blocks.stained_glass_pane", "minecraft:white_stained_glass_pane"),
        Map.entry("Blocks.sticky_piston", "minecraft:sticky_piston"),
        Map.entry("Blocks.stone", "minecraft:stone"),
        Map.entry("Blocks.stone_button", "minecraft:stone_button"),
        Map.entry("Blocks.stone_pressure_plate", "minecraft:stone_pressure_plate"),
        Map.entry("Blocks.stone_slab", "minecraft:stone_block_slab"),
        Map.entry("Blocks.stone_stairs", "minecraft:cobblestone_stairs"),
        Map.entry("Blocks.stonebrick", "minecraft:stone_bricks"),
        Map.entry("Blocks.tallgrass", "minecraft:short_grass"),
        Map.entry("Blocks.trapdoor", "minecraft:oak_trapdoor"),
        Map.entry("Blocks.trapped_chest", "minecraft:trapped_chest"),
        Map.entry("Blocks.tripwire_hook", "minecraft:tripwire_hook"),
        Map.entry("Blocks.tnt", "minecraft:tnt"),
        Map.entry("Blocks.vine", "minecraft:vine"),
        Map.entry("Blocks.web", "minecraft:cobweb"),
        Map.entry("Blocks.wooden_button", "minecraft:oak_button"),
        Map.entry("Blocks.wooden_door", "minecraft:oak_door"),
        Map.entry("Blocks.wooden_pressure_plate", "minecraft:oak_pressure_plate"),
        Map.entry("Blocks.wooden_slab", "minecraft:oak_slab"),
        Map.entry("Blocks.wool", "minecraft:white_wool"),
        Map.entry("Items.blaze_powder", "minecraft:blaze_powder"),
        Map.entry("Items.blaze_rod", "minecraft:blaze_rod"),
        Map.entry("Items.bone", "minecraft:bone"),
        Map.entry("Items.book", "minecraft:book"),
        Map.entry("Items.bowl", "minecraft:bowl"),
        Map.entry("Items.brick", "minecraft:brick"),
        Map.entry("Items.bucket", "minecraft:bucket"),
        Map.entry("Items.clock", "minecraft:clock"),
        Map.entry("Items.coal", "minecraft:coal"),
        Map.entry("Items.compass", "minecraft:compass"),
        Map.entry("Items.dye", "minecraft:white_dye"),
        Map.entry("Items.egg", "minecraft:egg"),
        Map.entry("Items.fermented_spider_eye", "minecraft:fermented_spider_eye"),
        Map.entry("Items.fire_charge", "minecraft:fire_charge"),
        Map.entry("Items.flint", "minecraft:flint"),
        Map.entry("Items.glass_bottle", "minecraft:glass_bottle"),
        Map.entry("Items.glowstone_dust", "minecraft:glowstone_dust"),
        Map.entry("Items.gold_ingot", "minecraft:gold_ingot"),
        Map.entry("Items.iron_ingot", "minecraft:iron_ingot"),
        Map.entry("Items.iron_door", "minecraft:iron_door"),
        Map.entry("Items.item_frame", "minecraft:item_frame"),
        Map.entry("Items.magma_cream", "minecraft:magma_cream"),
        Map.entry("Items.minecart", "minecraft:minecart"),
        Map.entry("Items.paper", "minecraft:paper"),
        Map.entry("Items.quartz", "minecraft:quartz"),
        Map.entry("Items.reeds", "minecraft:sugar_cane"),
        Map.entry("Items.slime_ball", "minecraft:slime_ball"),
        Map.entry("Items.snowball", "minecraft:snowball"),
        Map.entry("Items.spider_eye", "minecraft:spider_eye"),
        Map.entry("Items.stick", "minecraft:stick"),
        Map.entry("Items.string", "minecraft:string"),
        Map.entry("Items.water_bucket", "minecraft:water_bucket"),
        Map.entry("Items.wheat", "minecraft:wheat")
    );

    /**
     * 1.21.1 vanilla recipe-id anchors for the outputs GT6 replaces. Used as
     * {@code inferredVanillaRecipeIds}: identifiers inside the vanilla data
     * pack's {@code recipe/} directory that a datapack-era implementation
     * must override or delete. Absent ids mean "grid-anchored, no stable
     * vanilla id" and stay empty.
     */
    private static final Map<String, List<String>> VANILLA_RECIPE_IDS = Map.ofEntries(
        Map.entry("minecraft:anvil", List.of("minecraft:anvil")),
        Map.entry("minecraft:book", List.of("minecraft:book")),
        Map.entry("minecraft:bucket", List.of("minecraft:bucket")),
        Map.entry("minecraft:clock", List.of("minecraft:clock")),
        Map.entry("minecraft:compass", List.of("minecraft:compass")),
        Map.entry("minecraft:enchanting_table", List.of("minecraft:enchanting_table")),
        Map.entry("minecraft:ender_chest", List.of("minecraft:ender_chest")),
        Map.entry("minecraft:furnace", List.of("minecraft:furnace")),
        Map.entry("minecraft:glass_bottle", List.of("minecraft:glass_bottle")),
        Map.entry("minecraft:glowstone", List.of("minecraft:glowstone")),
        Map.entry("minecraft:iron_bars", List.of("minecraft:iron_bars")),
        Map.entry("minecraft:iron_door", List.of("minecraft:iron_door")),
        Map.entry("minecraft:paper", List.of("minecraft:paper")),
        Map.entry("minecraft:quartz_block", List.of("minecraft:quartz_block")),
        Map.entry("minecraft:sticky_piston", List.of("minecraft:sticky_piston")),
        Map.entry("minecraft:stone_button", List.of("minecraft:stone_button")),
        Map.entry("minecraft:stone_pressure_plate", List.of("minecraft:stone_pressure_plate"))
    );

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    private VanillaRecipeChangesGenerator() {
    }

    public static void main(String[] args) throws Exception {
        Cli cli = Cli.parse(args);
        GeneratedFiles generated = generate(cli.repoRoot());
        if (cli.operation().equals("generate")) {
            generated.writeTo(cli.repoRoot());
        } else {
            generated.verifyAgainst(cli.repoRoot());
        }
    }

    record GeneratedFiles(Map<String, String> files) {
        GeneratedFiles {
            files = Map.copyOf(files);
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
                    throw new IllegalStateException("Missing tracked file: " + target);
                }
                String tracked = Files.readString(target, StandardCharsets.UTF_8);
                if (!tracked.equals(entry.getValue())) {
                    throw new IllegalStateException("Stale tracked file (rerun the generator): " + target);
                }
            }
        }
    }

    static GeneratedFiles generate(Path repoRoot) throws IOException {
        Path root = repoRoot.toAbsolutePath().normalize();
        String legacyCommit = Files.readString(root.resolve("gradle.properties"), StandardCharsets.UTF_8)
            .lines().filter(line -> line.startsWith("legacy_reference_commit="))
            .map(line -> line.substring("legacy_reference_commit=".length()).trim())
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("gradle.properties lacks legacy_reference_commit"));

        JsonArray deletes = new JsonArray();
        JsonArray modifies = new JsonArray();
        JsonArray adds = new JsonArray();
        Map<String, Integer> byFile = new TreeMap<>();
        Set<String> changeIds = new LinkedHashSet<>();
        int ignoredGtOutputCrafting = 0;

        for (String fileName : SCANNED_FILES) {
            Path file = root.resolve(LOADERS_ROOT).resolve(fileName);
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            String stripped = JavaSourceSanitizer.stripComments(raw);
            int fileDeletes = 0;
            int fileModifies = 0;
            int fileAdds = 0;
            List<CallSite> sites = findCallSites(stripped, fileName);
            for (CallSite site : sites) {
                List<String> args = splitArguments(site.arguments());
                if (site.kind() == CallKind.REMOVE) {
                    deletes.add(deleteEntry(site, args, raw));
                    changeIds.add(site.changeId());
                    fileDeletes++;
                    continue;
                }
                if (args.size() < 2) {
                    throw new IllegalStateException("Unparsable " + site.kind() + " call at " + site.changeId());
                }
                String output = collapse(args.get(0));
                String flags = collapse(args.get(1));
                boolean replacesOthers = flags.contains("DEL_OTHER");
                boolean vanillaOutput = output.contains("ST.make(Blocks.") || output.contains("ST.make(Items.");
                if (replacesOthers) {
                    modifies.add(modifyOrAddEntry(site, output, flags, true, raw));
                    changeIds.add(site.changeId());
                    fileModifies++;
                } else if (vanillaOutput) {
                    adds.add(modifyOrAddEntry(site, output, flags, false, raw));
                    changeIds.add(site.changeId());
                    fileAdds++;
                } else {
                    // GT material-form output without DEL_OTHER flags: a GT
                    // crafting recipe, not a vanilla change; out of scope.
                    ignoredGtOutputCrafting++;
                }
            }
            if (fileDeletes + fileModifies + fileAdds > 0) {
                byFile.put(fileName, fileDeletes + fileModifies + fileAdds);
            }
        }
        if (changeIds.size() != deletes.size() + modifies.size() + adds.size()) {
            throw new IllegalStateException("Duplicate change ids");
        }

        JsonObject manifest = new JsonObject();
        manifest.addProperty("schemaVersion", 1);
        manifest.addProperty("legacyCommit", legacyCommit);
        manifest.addProperty("generatedBy", "VanillaRecipeChangesGenerator");
        manifest.addProperty(
            "scopeNote",
            "Inventory of legacy GT6 vanilla crafting-table rewrites (CR.remove / DEL_OTHER*-flagged"
                + " CR.shaped|shapeless replacements / vanilla-output CR additions) in the pinned legacy"
                + " loaders. This manifest is a machine-readable migration input only: no runtime recipe"
                + " rewriting is implemented in GT6 Modern (D084; datapack-era landing deferred to the"
                + " implementation batch). GT material-form-output crafting recipes without DEL_OTHER"
                + " flags are out of scope (future crafting batch), as is the vanilla furnace mirror"
                + " (blocked on the ingredient side: vanilla smelting ingredients cannot filter"
                + " component-backed form item ids by MATERIAL_ID, D083).");
        manifest.addProperty(
            "furnaceMirrorPolicy",
            "Loader_Recipes_Furnace.java mirrors the vanilla FurnaceRecipes tables, deletes every"
                + " recipe whose input and output both resolve through the OreDict and re-adds proper"
                + " GT smelting via the Listener_Furnace_Smelting OreDict listener (L143-L170) plus the"
                + " ANY.Clay direct additions (L132-L140). The modern mirror stays deferred on the"
                + " INPUT side: 1.21.1 smelting ingredients cannot filter by data component value, so"
                + " the component-backed single-item gt6modern:form_* ids cannot be routed per"
                + " material (copper dust would smelt into any material's ingot). The result side"
                + " supports components since 1.20.5 (ItemStack codec components field) and is NOT a"
                + " blocker (D083 correction).");
        JsonObject counts = new JsonObject();
        counts.addProperty("delete", deletes.size());
        counts.addProperty("modify", modifies.size());
        counts.addProperty("add", adds.size());
        manifest.add("categoryCounts", counts);
        JsonObject perFile = new JsonObject();
        byFile.forEach(perFile::addProperty);
        manifest.add("callsPerFile", perFile);
        manifest.addProperty("outOfScopeGtOutputCraftingCalls", ignoredGtOutputCrafting);
        JsonObject changes = new JsonObject();
        changes.add("delete", deletes);
        changes.add("modify", modifies);
        changes.add("add", adds);
        manifest.add("changes", changes);

        JsonObject summary = new JsonObject();
        summary.addProperty("schemaVersion", 1);
        summary.addProperty("legacyCommit", legacyCommit);
        summary.addProperty("delete", deletes.size());
        summary.addProperty("modify", modifies.size());
        summary.addProperty("add", adds.size());
        summary.add("callsPerFile", perFile);
        summary.addProperty("outOfScopeGtOutputCraftingCalls", ignoredGtOutputCrafting);

        Map<String, String> out = new LinkedHashMap<>();
        out.put(OUTPUT_JSON, json(manifest));
        out.put(SUMMARY_JSON, json(summary));
        return new GeneratedFiles(out);
    }

    // ------------------------------------------------------------------ //

    private enum CallKind {
        REMOVE("delete"),
        SHAPED("shaped"),
        SHAPELESS("shapeless");

        final String recipeKind;

        CallKind(String recipeKind) {
            this.recipeKind = recipeKind;
        }
    }

    record CallSite(CallKind kind, String file, int line, String arguments) {
        String changeId() {
            return kind.recipeKind + "/" + file.toLowerCase() + "/" + line;
        }
    }

    private static List<CallSite> findCallSites(String stripped, String fileName) {
        List<CallSite> sites = new ArrayList<>();
        int search = 0;
        while (true) {
            int best = -1;
            CallKind bestKind = null;
            for (CallKind kind : CallKind.values()) {
                int index = stripped.indexOf(callToken(kind), search);
                if (index >= 0 && (best < 0 || index < best)) {
                    best = index;
                    bestKind = kind;
                }
            }
            if (best < 0) {
                return sites;
            }
            int open = stripped.indexOf('(', best);
            int close = matchParen(stripped, open);
            if (close < 0) {
                throw new IllegalStateException("Unbalanced call in " + fileName + " near offset " + best);
            }
            int line = 1 + (int) stripped.chars().limit(best).filter(c -> c == '\n').count();
            sites.add(new CallSite(
                bestKind,
                fileName,
                line,
                stripped.substring(open + 1, close)
            ));
            search = close + 1;
        }
    }

    private static String callToken(CallKind kind) {
        return switch (kind) {
            case REMOVE -> "CR.remove(";
            case SHAPED -> "CR.shaped(";
            case SHAPELESS -> "CR.shapeless(";
        };
    }

    private static int matchParen(String text, int open) {
        int depth = 0;
        for (int index = open; index < text.length(); index++) {
            char current = text.charAt(index);
            if (current == '"' || current == '\'') {
                index = skipQuoted(text, index, current);
            } else if (current == '(') {
                depth++;
            } else if (current == ')') {
                depth--;
                if (depth == 0) {
                    return index;
                }
            }
        }
        return -1;
    }

    private static int skipQuoted(String text, int start, char quote) {
        boolean escaped = false;
        for (int index = start + 1; index < text.length(); index++) {
            char current = text.charAt(index);
            if (escaped) {
                escaped = false;
            } else if (current == '\\') {
                escaped = true;
            } else if (current == quote) {
                return index;
            }
        }
        return text.length() - 1;
    }

    private static List<String> splitArguments(String arguments) {
        List<String> args = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        for (int index = 0; index < arguments.length(); index++) {
            char c = arguments.charAt(index);
            if (c == '"' || c == '\'') {
                int end = skipQuoted(arguments, index, c);
                current.append(arguments, index, end + 1);
                index = end;
                continue;
            }
            if (c == '(' || c == '[' || c == '{') {
                depth++;
            } else if (c == ')' || c == ']' || c == '}') {
                depth--;
            }
            if (c == ',' && depth == 0) {
                args.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (!current.toString().isBlank()) {
            args.add(current.toString());
        }
        return args;
    }

    /** Collapses an argument to a canonical single-space form for matching. */
    private static String collapse(String argument) {
        return argument.replaceAll("\\s+", " ").trim();
    }

    private static JsonObject deleteEntry(CallSite site, List<String> args, String rawSource) {
        JsonObject entry = baseEntry(site, rawSource);
        JsonArray grid = new JsonArray();
        JsonArray dynamicSlots = new JsonArray();
        for (int index = 0; index < args.size(); index++) {
            String slot = collapse(args.get(index));
            if (slot.contains("=")) {
                slot = collapse(slot.substring(slot.indexOf('=') + 1));
            }
            grid.add(slot);
            if (isDynamicSlot(slot)) {
                dynamicSlots.add(index);
            }
        }
        entry.add("grid", grid);
        entry.add("dynamicSlots", dynamicSlots);
        entry.add("vanillaItems", vanillaItemsIn(grid));
        entry.add("inferredVanillaRecipeIds", new JsonArray());
        return entry;
    }

    /**
     * A grid slot is dynamic when it cannot be resolved to a concrete legacy
     * item expression at the call site: bare loop/lambda variables, OreDict
     * event stacks, or loop-indexed arrays.
     */
    private static boolean isDynamicSlot(String slot) {
        if (slot.equals("NI") || slot.equals("NF") || slot.equals("null")) {
            return false;
        }
        if (slot.matches("[a-z][A-Za-z0-9_]*")) {
            return true;
        }
        return slot.contains("aEvent")
            || slot.contains("tStack")
            || slot.contains("tMat")
            || slot.contains("tPrefix")
            || slot.contains("[i]")
            || slot.contains("DYED_")
            || slot.startsWith("ST.item_");
    }

    private static JsonObject modifyOrAddEntry(
        CallSite site, String output, String flags, boolean replacesOthers, String rawSource
    ) {
        JsonObject entry = baseEntry(site, rawSource);
        entry.addProperty("recipeKind", site.kind().recipeKind);
        entry.addProperty("outputText", output);
        String vanillaItem = null;
        java.util.regex.Matcher matcher = ST_MAKE_PATTERN.matcher(output);
        if (matcher.find()) {
            vanillaItem = VANILLA_ITEM_IDS.get(matcher.group(1) + "." + matcher.group(2));
            if (vanillaItem == null) {
                entry.addProperty("unmappedLegacyItem", matcher.group(1) + "." + matcher.group(2));
            }
        } else {
            // Dynamic replacement output (tStack captured from CR.remove).
            entry.addProperty("unmappedLegacyItem", output);
        }
        if (vanillaItem != null) {
            entry.addProperty("outputVanillaItem", vanillaItem);
        }
        JsonArray ids = new JsonArray();
        if (vanillaItem != null) {
            for (String id : VANILLA_RECIPE_IDS.getOrDefault(vanillaItem, List.of())) {
                ids.add(id);
            }
        }
        entry.add("inferredVanillaRecipeIds", ids);
        JsonArray deleteFlags = new JsonArray();
        for (String flag : new String[] {
            "DEL_OTHER_RECIPES_IF_SAME_NBT", "DEL_OTHER_SHAPED_RECIPES", "DEL_OTHER_NATIVE_RECIPES",
            "DEL_OTHER_RECIPES", "DEL_IF_NO_DYES"
        }) {
            if (flags.contains(flag)) {
                deleteFlags.add(flag);
            }
        }
        entry.add("deleteFlags", deleteFlags);
        entry.addProperty("changeKind", replacesOthers ? "modify" : "add");
        if (replacesOthers && deleteFlags.isEmpty()) {
            throw new IllegalStateException("Modify entry without DEL flag at " + site.changeId());
        }
        return entry;
    }

    private static final java.util.regex.Pattern ST_MAKE_PATTERN =
        java.util.regex.Pattern.compile("ST\\.make\\((Blocks|Items)\\.([A-Za-z_][A-Za-z0-9_]*)");

    private static JsonObject baseEntry(CallSite site, String rawSource) {
        JsonObject entry = new JsonObject();
        entry.addProperty("changeId", site.changeId());
        entry.addProperty("legacyFile", "legacy-reference/src/main/java/gregtech/loaders/c/" + site.file());
        entry.addProperty("legacyLine", site.line());
        String context = precedingComment(rawSource, site.line());
        if (context != null) {
            entry.addProperty("legacyContext", context);
        }
        return entry;
    }

    private static JsonArray vanillaItemsIn(JsonArray grid) {
        JsonArray items = new JsonArray();
        Set<String> seen = new LinkedHashSet<>();
        for (var element : grid) {
            String slot = element.getAsString();
            java.util.regex.Matcher matcher = ST_MAKE_PATTERN.matcher(slot);
            while (matcher.find()) {
                String token = matcher.group(1) + "." + matcher.group(2);
                String id = VANILLA_ITEM_IDS.get(token);
                seen.add(id != null ? id : "unmapped:" + token);
            }
        }
        seen.forEach(items::add);
        return items;
    }

    /** Nearest preceding {@code //} comment line within three lines above the call. */
    private static String precedingComment(String rawSource, int line) {
        String[] lines = rawSource.split("\n", -1);
        for (int index = line - 2; index >= 0 && index >= line - 4; index--) {
            String trimmed = lines[index].trim();
            if (trimmed.startsWith("//")) {
                String text = trimmed.replaceFirst("^//\\s*", "");
                return text.isBlank() ? null : text;
            }
            if (!trimmed.isEmpty() && index != line - 2) {
                break;
            }
        }
        return null;
    }

    private static String json(JsonObject value) {
        return GSON.toJson(value) + System.lineSeparator();
    }

    private record Cli(String operation, Path repoRoot) {
        static Cli parse(String[] args) {
            if (args.length != 3 || !args[1].equals("--repo-root")) {
                throw new IllegalArgumentException("Usage: generate|verify --repo-root PATH");
            }
            return new Cli(args[0], Path.of(args[2]));
        }
    }
}
