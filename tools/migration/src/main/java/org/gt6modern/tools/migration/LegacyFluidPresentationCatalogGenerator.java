// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Generates the H02 visual-only projection of the pinned complete fluid catalog. */
public final class LegacyFluidPresentationCatalogGenerator {
    private static final String INPUT = "migration/generated/fluid-catalog.json";
    private static final String OUTPUT =
        "neoforge/src/main/resources/org/gt6modern/neoforge/fluid/generated/fluid-presentation.tsv";
    private static final String LOADER =
        "legacy-reference/src/main/java/gregtech/loaders/a/Loader_Fluids.java";
    private static final String MATERIALS =
        "legacy-reference/src/main/java/gregapi/data/MT.java";
    private static final String SOURCE_TEXTURES =
        "legacy-reference/src/main/resources/assets/gregtech/textures/blocks/fluids";
    private static final Pattern POTION_COLOR = Pattern.compile(
        "Potion\\.([A-Za-z0-9_]+)\\s*\\.getLiquidColor\\(\\)"
    );
    private static final Pattern CREATE_NAME = Pattern.compile(
        "FL\\.create\\(\\s*\"((?:\\\\.|[^\"\\\\])*)\""
    );
    private static final List<String> DYE_PATHS = List.of(
        "black", "red", "green", "brown", "blue", "purple", "cyan", "lightgray",
        "gray", "pink", "lime", "yellow", "lightblue", "magenta", "orange", "white"
    );
    private static final int[] DYE_RGB = {
        0x202020, 0xFF0000, 0x00FF00, 0x604000,
        0x0000FF, 0x800080, 0x00FFFF, 0xC0C0C0,
        0x808080, 0xFFC0C0, 0x80FF80, 0xFFFF00,
        0x8080FF, 0xFF00FF, 0xFF8000, 0xFFFFFF
    };
    // net.minecraft.potion.Potion 1.7.10 constructor colors consumed by Loader_Fluids.
    private static final Map<String, Integer> POTION_RGB = Map.ofEntries(
        Map.entry("damageBoost", 9643043),
        Map.entry("fireResistance", 14981690),
        Map.entry("harm", 4393481),
        Map.entry("heal", 16262179),
        Map.entry("invisibility", 8356754),
        Map.entry("jump", 7889559),
        Map.entry("moveSlowdown", 5926017),
        Map.entry("moveSpeed", 8171462),
        Map.entry("nightVision", 2039713),
        Map.entry("poison", 5149489),
        Map.entry("regeneration", 13458603),
        Map.entry("waterBreathing", 3035801),
        Map.entry("weakness", 4738376)
    );

    private LegacyFluidPresentationCatalogGenerator() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 3 || !args[1].equals("--repo-root")
                || !(args[0].equals("generate") || args[0].equals("verify"))) {
            throw new IllegalArgumentException(
                "Usage: generate|verify --repo-root <path>"
            );
        }
        Path root = Path.of(args[2]).toAbsolutePath().normalize();
        String generated = generate(root);
        Path output = root.resolve(OUTPUT);
        if (args[0].equals("generate")) {
            Files.createDirectories(output.getParent());
            Files.writeString(output, generated, StandardCharsets.UTF_8);
            System.out.println("Generated 681 source fluid presentations.");
        } else {
            if (!Files.exists(output)
                    || !Files.readString(output, StandardCharsets.UTF_8).equals(generated)) {
                throw new IllegalStateException("Stale generated fluid presentation: " + output);
            }
            System.out.println("Verified 681 source fluid presentations.");
        }
    }

    static String generate(Path root) throws IOException {
        JsonObject catalog = JsonParser.parseString(Files.readString(
            root.resolve(INPUT), StandardCharsets.UTF_8
        )).getAsJsonObject();
        if (catalog.get("ownedFluidCount").getAsInt() != 681) {
            throw new IllegalStateException("Expected 681 fluid identities");
        }
        String loader = Files.readString(root.resolve(LOADER), StandardCharsets.UTF_8);
        List<String> sourceLines = Files.readAllLines(root.resolve(LOADER), StandardCharsets.UTF_8);
        List<String> materialLines = Files.readAllLines(root.resolve(MATERIALS), StandardCharsets.UTF_8);
        List<Row> rows = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (JsonElement element : catalog.getAsJsonArray("fluids")) {
            JsonObject fluid = element.getAsJsonObject();
            String id = required(fluid, "id");
            if (!ids.add(id)) throw new IllegalStateException("Duplicate fluid ID: " + id);
            String provenance = required(fluid, "provenance");
            rows.add(switch (provenance) {
                case "AUTOGENERATED_LIQUID", "AUTOGENERATED_MOLTEN", "AUTOGENERATED_GAS" ->
                    materialRow(fluid, "");
                case "EXPLICIT_CREATE_MOLTEN" -> explicitMoltenRow(
                    fluid, loader, materialLines
                );
                case "EXPANDED_DYE_LOOP" -> dyeRow(root, fluid);
                case "EXPLICIT_CREATE" -> explicitRow(root, fluid, sourceLines, loader);
                default -> throw new IllegalStateException(
                    "Unclassified fluid presentation provenance: " + provenance
                );
            });
        }
        if (rows.size() != 681) throw new IllegalStateException("Expected 681 presentation rows");
        rows.sort(Comparator.comparing(Row::id));
        StringBuilder output = new StringBuilder("schemaVersion\t1\n");
        for (Row row : rows) {
            output.append("fluid");
            append(output, row.id());
            append(output, row.kind());
            append(output, row.materialId());
            append(output, row.phase());
            append(output, row.texture());
            append(output, String.format(Locale.ROOT, "%08x", row.tint()));
            output.append('\n');
        }
        return output.toString();
    }

    private static Row materialRow(JsonObject fluid, String familyOverride) {
        String materialId = required(fluid, "materialId");
        if (materialId.isBlank()) {
            throw new IllegalStateException("Material fluid lacks material identity: " + required(fluid, "id"));
        }
        return new Row(required(fluid, "id"), "MATERIAL", materialId,
            required(fluid, "phase"), familyOverride, 0);
    }

    private static Row explicitMoltenRow(
        JsonObject fluid,
        String loader,
        List<String> materialLines
    ) {
        JsonObject source = fluid.getAsJsonObject("source");
        int materialLine = source.get("materialLine").getAsInt();
        if (materialLine < 1 || materialLine > materialLines.size()) {
            throw new IllegalStateException("Invalid material source line: " + materialLine);
        }
        Matcher symbol = Pattern.compile("^\\s*([A-Za-z0-9_]+)\\s*=")
            .matcher(materialLines.get(materialLine - 1));
        if (!symbol.find()) {
            throw new IllegalStateException("Cannot resolve material source symbol: " + materialLine);
        }
        Matcher call = Pattern.compile(
            "FL\\.createMolten\\(\\s*MT\\." + Pattern.quote(symbol.group(1)) + "\\b([^\\r\\n]*)"
        ).matcher(loader);
        if (!call.find()) {
            throw new IllegalStateException(
                "Cannot resolve explicit molten source call: " + required(fluid, "id")
            );
        }
        String familyOverride = call.group(1).contains("TextureSet.SET_FLUID") ? "FLUID" : "";
        return materialRow(fluid, familyOverride);
    }

    private static Row dyeRow(Path root, JsonObject fluid) {
        String id = required(fluid, "id");
        String path = id.substring(id.indexOf(':') + 1);
        int dye = -1;
        for (int index = 0; index < DYE_PATHS.size(); index++) {
            if (path.endsWith("_" + DYE_PATHS.get(index))) {
                dye = index;
                break;
            }
        }
        if (dye < 0) throw new IllegalStateException("Unknown dye fluid color: " + id);
        String icon;
        if (path.startsWith("dye_watermixed_")) icon = "dyes.water";
        else if (path.startsWith("dye_flower_")) icon = "dyes.flower";
        else if (path.startsWith("dye_chemical_")) icon = "dyes.chemical";
        else if (path.startsWith("cfoam_")) icon = "cfoam";
        else throw new IllegalStateException("Unknown dye fluid family: " + id);
        return explicit(root, id, icon, DYE_RGB[dye]);
    }

    private static Row explicitRow(
        Path root,
        JsonObject fluid,
        List<String> sourceLines,
        String loader
    ) {
        JsonObject source = fluid.getAsJsonObject("source");
        if (!required(source, "path").equals(LOADER)) {
            throw new IllegalStateException("Unexpected explicit fluid source: " + required(fluid, "id"));
        }
        int lineNumber = source.get("line").getAsInt();
        if (lineNumber < 1 || lineNumber > sourceLines.size()) {
            throw new IllegalStateException("Invalid explicit fluid source line: " + lineNumber);
        }
        String line = sourceLines.get(lineNumber - 1);
        if (!line.contains("FL.create(")) {
            throw new IllegalStateException("Explicit source line does not contain FL.create: " + lineNumber);
        }
        Matcher nameMatcher = CREATE_NAME.matcher(line);
        if (!nameMatcher.find()) {
            throw new IllegalStateException("Explicit fluid lacks literal source name: " + lineNumber);
        }
        String sourceName = nameMatcher.group(1).replace("\\\"", "\"").replace("\\\\", "\\")
            .toLowerCase(Locale.ROOT);
        if (line.contains("tIconPotion")) {
            Matcher matcher = POTION_COLOR.matcher(line);
            if (!matcher.find()) throw new IllegalStateException("Potion fluid lacks source color: " + sourceName);
            Integer rgb = POTION_RGB.get(matcher.group(1));
            if (rgb == null) throw new IllegalStateException("Unknown potion color source: " + matcher.group(1));
            return explicit(root, required(fluid, "id"), "potion", rgb);
        }
        if (!loader.contains("FL.create(\"" + escapeProbe(sourceName) + "\"")
                && !loader.toLowerCase(Locale.ROOT).contains(
                    "fl.create(\"" + escapeProbe(sourceName) + "\"")) {
            throw new IllegalStateException("Cannot trace explicit fluid name: " + sourceName);
        }
        return explicit(root, required(fluid, "id"), sourceName, 0xFFFFFF);
    }

    private static String escapeProbe(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static Row explicit(Path root, String id, String icon, int rgb) {
        if (!Files.isRegularFile(root.resolve(SOURCE_TEXTURES).resolve(icon + ".png"))) {
            throw new IllegalStateException("Missing pinned source fluid texture: " + icon);
        }
        String safe = icon.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]+", "_");
        return new Row(id, "EXPLICIT", "", "", "gt6modern:block/fluid/source/" + safe,
            0xFF000000 | rgb & 0xFFFFFF);
    }

    private static String required(JsonObject object, String name) {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            throw new IllegalStateException("Missing field: " + name);
        }
        return object.get(name).getAsString();
    }

    private static void append(StringBuilder output, String value) {
        output.append('\t').append(Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.getBytes(StandardCharsets.UTF_8)));
    }

    private record Row(
        String id,
        String kind,
        String materialId,
        String phase,
        String texture,
        int tint
    ) {
    }
}
