// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.BedrockOreDefinition.IndicatorFlower;
import org.gt6modern.core.worldgen.BedrockOreDefinition.IndicatorFlower.Palette;

/**
 * Strict, deterministic text surface for user-defined worldgen entries.
 *
 * <p>Legacy {@code Loader_Worldgen} used three count keys, all defaulting to
 * zero: {@code AmountOfCustomBedrockOreSlots} and
 * {@code AmountOfCustomSmallOreSlots} in {@code WorldGenerationNew.cfg}, and
 * {@code AmountOfCustomLargeVeinSlots} in the legacy GT5-style worldgen file.
 * Each allocated placeholder was disabled and invalid until configured. The
 * modern equivalent writes no placeholder rows at all: {@link #emptyTemplate}
 * parses to exactly zero definitions.</p>
 *
 * <p>Rows are tab separated. ID sets are comma separated in ordinal order;
 * {@code -} is the only empty-set/empty-material marker. The generator always
 * emits {@code \n}, stable family order and stable definition order.</p>
 */
public final class CustomWorldgenSlotConfig {
    public static final int SCHEMA_VERSION = 1;

    private static final String HEADER = "schemaVersion\t" + SCHEMA_VERSION;
    private static final String EMPTY = "-";
    private static final List<String> COMMENTS = List.of(
        "# Explicit custom worldgen rows follow; no rows means zero custom entries.",
        "# scope fields: dimensions,dimensionTags,biomes,biomeTags,excludedBiomes,excludedBiomeTags; use comma-separated IDs or -.",
        "# bedrock\tid\tenabled\tprobability\tmaterial\tindicatorRocks\tflowerPalette\tflowerMeta\t<scope>",
        "# small\tid\tenabled\tminimumYInclusive\tmaximumYExclusive\tamount\tmaterial\t<scope>",
        "# large\tid\tenabled\tminimumBaseYInclusive\tmaximumLayerYExclusive\tweight\tdensity\tsize\tminimumDistanceFromSpawn\tindicatorRocks\ttop\tbottom\tbetween\tspread\t<scope>"
    );

    private CustomWorldgenSlotConfig() {
    }

    /** Returns the canonical clean-install template, containing no slot rows. */
    public static String emptyTemplate() {
        return generate(CustomWorldgenSlotCatalog.empty());
    }

    public static byte[] emptyTemplateBytes() {
        return emptyTemplate().getBytes(StandardCharsets.UTF_8);
    }

    /** Generates canonical UTF-8-ready text from a validated catalog. */
    public static String generate(CustomWorldgenSlotCatalog catalog) {
        Objects.requireNonNull(catalog, "catalog");
        StringBuilder output = new StringBuilder();
        output.append(HEADER).append('\n');
        COMMENTS.forEach(comment -> output.append(comment).append('\n'));
        catalog.bedrockOres().definitions().forEach(definition ->
            output.append(encodeBedrock(definition)).append('\n')
        );
        catalog.smallOres().definitions().forEach(definition ->
            output.append(encodeSmall(definition)).append('\n')
        );
        catalog.largeVeins().definitions().forEach(definition ->
            output.append(encodeLarge(definition)).append('\n')
        );
        return output.toString();
    }

    public static byte[] generateBytes(CustomWorldgenSlotCatalog catalog) {
        return generate(catalog).getBytes(StandardCharsets.UTF_8);
    }

    public static CustomWorldgenSlotCatalog parse(
        byte[] input,
        MaterialRegistry materials
    ) {
        Objects.requireNonNull(input, "input");
        return parse(new String(input, StandardCharsets.UTF_8), materials);
    }

    public static CustomWorldgenSlotCatalog parse(
        String input,
        MaterialRegistry materials
    ) {
        Objects.requireNonNull(materials, "materials");
        return parse(input, materials.values().stream().map(Material::id).toList());
    }

    /**
     * Parses the strict surface and rejects unknown runtime material references.
     */
    public static CustomWorldgenSlotCatalog parse(
        String input,
        Collection<MaterialId> knownMaterials
    ) {
        Objects.requireNonNull(input, "input");
        Set<MaterialId> known = knownMaterialSet(knownMaterials);
        List<BedrockOreDefinition> bedrock = new ArrayList<>();
        List<SmallOreDefinition> small = new ArrayList<>();
        List<OreVeinDefinition> large = new ArrayList<>();

        boolean headerSeen = false;
        String[] lines = input.split("\\R", -1);
        for (int index = 0; index < lines.length; index++) {
            String line = lines[index];
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            int lineNumber = index + 1;
            if (!headerSeen) {
                if (!HEADER.equals(line)) {
                    throw error(lineNumber, "expected " + HEADER);
                }
                headerSeen = true;
                continue;
            }

            String[] fields = line.split("\\t", -1);
            try {
                switch (fields[0]) {
                    case "bedrock" -> bedrock.add(parseBedrock(fields, known));
                    case "small" -> small.add(parseSmall(fields, known));
                    case "large" -> large.add(parseLarge(fields, known));
                    default -> throw new IllegalArgumentException(
                        "unknown slot family: " + fields[0]
                    );
                }
            } catch (IllegalArgumentException exception) {
                throw error(lineNumber, exception.getMessage(), exception);
            }
        }
        if (!headerSeen) {
            throw new IllegalArgumentException("Missing custom worldgen schema header");
        }
        return new CustomWorldgenSlotCatalog(bedrock, small, large);
    }

    private static BedrockOreDefinition parseBedrock(
        String[] fields,
        Set<MaterialId> known
    ) {
        requireFields(fields, 14, "bedrock");
        Palette palette = parsePalette(fields[6]);
        int meta = parseInt(fields[7], "flowerMeta");
        if (palette == Palette.NONE && meta != 0) {
            throw new IllegalArgumentException("NONE flower palette requires flowerMeta 0");
        }
        return new BedrockOreDefinition(
            parseId(fields[1], "id"),
            parseBoolean(fields[2], "enabled"),
            parseInt(fields[3], "probability"),
            parseMaterial(fields[4], "material", known),
            parseBoolean(fields[5], "indicatorRocks"),
            new IndicatorFlower(palette, meta),
            parseScope(fields, 8)
        );
    }

    private static SmallOreDefinition parseSmall(
        String[] fields,
        Set<MaterialId> known
    ) {
        requireFields(fields, 13, "small");
        return new SmallOreDefinition(
            parseId(fields[1], "id"),
            parseBoolean(fields[2], "enabled"),
            parseInt(fields[3], "minimumYInclusive"),
            parseInt(fields[4], "maximumYExclusive"),
            parseInt(fields[5], "amount"),
            parseMaterial(fields[6], "material", known),
            parseScope(fields, 7)
        );
    }

    private static OreVeinDefinition parseLarge(
        String[] fields,
        Set<MaterialId> known
    ) {
        requireFields(fields, 20, "large");
        return new OreVeinDefinition(
            new OreVeinId(parseId(fields[1], "id")),
            parseBoolean(fields[2], "enabled"),
            new OreVeinHeightRange(
                parseInt(fields[3], "minimumBaseYInclusive"),
                parseInt(fields[4], "maximumLayerYExclusive")
            ),
            parseInt(fields[5], "weight"),
            parseInt(fields[6], "density"),
            parseInt(fields[7], "size"),
            parseInt(fields[8], "minimumDistanceFromSpawn"),
            parseBoolean(fields[9], "indicatorRocks"),
            new OreVeinMaterials(
                parseOptionalMaterial(fields[10], "top", known),
                parseOptionalMaterial(fields[11], "bottom", known),
                parseOptionalMaterial(fields[12], "between", known),
                parseOptionalMaterial(fields[13], "spread", known)
            ),
            parseScope(fields, 14)
        );
    }

    private static String encodeBedrock(BedrockOreDefinition definition) {
        List<String> fields = new ArrayList<>(List.of(
            "bedrock",
            definition.id().toString(),
            Boolean.toString(definition.enabledByDefault()),
            Integer.toString(definition.probabilityPerChunk()),
            definition.primaryMaterial().toString(),
            Boolean.toString(definition.indicatorRocks()),
            definition.indicatorFlower().palette().name().toLowerCase(Locale.ROOT),
            Integer.toString(definition.indicatorFlower().meta())
        ));
        addScope(fields, definition.placementScope());
        return String.join("\t", fields);
    }

    private static String encodeSmall(SmallOreDefinition definition) {
        List<String> fields = new ArrayList<>(List.of(
            "small",
            definition.id().toString(),
            Boolean.toString(definition.enabledByDefault()),
            Integer.toString(definition.minimumYInclusive()),
            Integer.toString(definition.maximumYExclusive()),
            Integer.toString(definition.amount()),
            definition.primaryMaterial().toString()
        ));
        addScope(fields, definition.placementScope());
        return String.join("\t", fields);
    }

    private static String encodeLarge(OreVeinDefinition definition) {
        List<String> fields = new ArrayList<>(List.of(
            "large",
            definition.id().toString(),
            Boolean.toString(definition.enabledByDefault()),
            Integer.toString(definition.heightRange().minimumBaseYInclusive()),
            Integer.toString(definition.heightRange().maximumLayerYExclusive()),
            Integer.toString(definition.selectionWeight()),
            Integer.toString(definition.density()),
            Integer.toString(definition.horizontalSizeBlocks()),
            Integer.toString(definition.minimumDistanceFromSpawnBlocks()),
            Boolean.toString(definition.indicatorRocks()),
            encodeMaterial(definition.materials().top()),
            encodeMaterial(definition.materials().bottom()),
            encodeMaterial(definition.materials().between()),
            encodeMaterial(definition.materials().spread())
        ));
        addScope(fields, definition.placementScope());
        return String.join("\t", fields);
    }

    private static WorldgenPlacementScope parseScope(String[] fields, int offset) {
        return new WorldgenPlacementScope(
            parseIdSet(fields[offset], "dimensions"),
            parseIdSet(fields[offset + 1], "dimensionTags"),
            parseIdSet(fields[offset + 2], "biomes"),
            parseIdSet(fields[offset + 3], "biomeTags"),
            parseIdSet(fields[offset + 4], "excludedBiomes"),
            parseIdSet(fields[offset + 5], "excludedBiomeTags")
        );
    }

    private static void addScope(List<String> fields, WorldgenPlacementScope scope) {
        fields.add(encodeIds(scope.dimensionIds()));
        fields.add(encodeIds(scope.dimensionTags()));
        fields.add(encodeIds(scope.biomeIds()));
        fields.add(encodeIds(scope.biomeTags()));
        fields.add(encodeIds(scope.excludedBiomeIds()));
        fields.add(encodeIds(scope.excludedBiomeTags()));
    }

    private static Set<NamespacedId> parseIdSet(String value, String name) {
        if (EMPTY.equals(value)) {
            return Set.of();
        }
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must use - for an empty set");
        }
        TreeSet<NamespacedId> ids = new TreeSet<>();
        for (String token : value.split(",", -1)) {
            NamespacedId id = parseId(token, name);
            if (!ids.add(id)) {
                throw new IllegalArgumentException("Duplicate " + name + " ID: " + id);
            }
        }
        return Collections.unmodifiableSet(ids);
    }

    private static String encodeIds(Set<NamespacedId> ids) {
        if (ids.isEmpty()) {
            return EMPTY;
        }
        return String.join(",", ids.stream().sorted().map(NamespacedId::toString).toList());
    }

    private static NamespacedId parseId(String value, String name) {
        try {
            return NamespacedId.parse(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid " + name + ": " + value, exception);
        }
    }

    private static MaterialId parseMaterial(
        String value,
        String name,
        Set<MaterialId> known
    ) {
        if (EMPTY.equals(value)) {
            throw new IllegalArgumentException(name + " requires a material ID");
        }
        MaterialId material;
        try {
            material = MaterialId.parse(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid " + name + " material ID: " + value, exception);
        }
        if (!known.contains(material)) {
            throw new IllegalArgumentException("Unknown " + name + " material: " + material);
        }
        return material;
    }

    private static Optional<MaterialId> parseOptionalMaterial(
        String value,
        String name,
        Set<MaterialId> known
    ) {
        return EMPTY.equals(value)
            ? Optional.empty()
            : Optional.of(parseMaterial(value, name, known));
    }

    private static String encodeMaterial(Optional<MaterialId> material) {
        return material.map(MaterialId::toString).orElse(EMPTY);
    }

    private static boolean parseBoolean(String value, String name) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException(
                name + " must be exactly true or false"
            );
        };
    }

    private static int parseInt(String value, String name) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(name + " must be a 32-bit integer", exception);
        }
    }

    private static Palette parsePalette(String value) {
        return switch (value) {
            case "none" -> Palette.NONE;
            case "flowers_a" -> Palette.FLOWERS_A;
            case "flowers_b" -> Palette.FLOWERS_B;
            default -> throw new IllegalArgumentException(
                "flowerPalette must be none, flowers_a or flowers_b"
            );
        };
    }

    private static void requireFields(String[] fields, int expected, String kind) {
        if (fields.length != expected) {
            throw new IllegalArgumentException(
                kind + " row requires " + expected + " fields, got " + fields.length
            );
        }
    }

    private static Set<MaterialId> knownMaterialSet(Collection<MaterialId> materials) {
        Objects.requireNonNull(materials, "knownMaterials");
        Set<MaterialId> known = new HashSet<>();
        for (MaterialId material : materials) {
            if (material == null) {
                throw new IllegalArgumentException("knownMaterials must not contain null");
            }
            known.add(material);
        }
        return known;
    }

    private static IllegalArgumentException error(int line, String message) {
        return new IllegalArgumentException(
            "Invalid custom worldgen config at line " + line + ": " + message
        );
    }

    private static IllegalArgumentException error(
        int line,
        String message,
        IllegalArgumentException cause
    ) {
        return new IllegalArgumentException(
            "Invalid custom worldgen config at line " + line + ": " + message,
            cause
        );
    }
}
