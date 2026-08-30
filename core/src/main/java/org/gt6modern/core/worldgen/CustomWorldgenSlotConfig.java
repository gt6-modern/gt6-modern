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
    public static final int MAX_CONFIG_BYTES = 1024 * 1024;
    public static final int MAX_SLOTS_PER_FAMILY = 256;
    public static final int MAX_SCOPE_IDS = 256;
    public static final int MINIMUM_WORLD_Y = -2032;
    public static final int MAXIMUM_WORLD_Y_EXCLUSIVE = 2032;
    public static final int MAX_BEDROCK_PROBABILITY = 1_000_000;
    public static final int MAX_SMALL_ORE_AMOUNT = 16 * 16;
    public static final int MAX_LARGE_VEIN_WEIGHT = 1_000_000;
    public static final int MAX_LARGE_VEIN_DENSITY = 16 * 16;
    public static final int MAX_LARGE_VEIN_SIZE = 16 * 16;
    public static final int MAXIMUM_DISTANCE_FROM_SPAWN = 30_000_000;

    private static final String HEADER = "schemaVersion\t" + SCHEMA_VERSION;
    private static final String EMPTY = "-";
    private static final List<String> COMMENTS = List.of(
        "# Explicit custom worldgen rows follow; no rows means zero custom entries.",
        "# Execution order is stable ID order within each family; input row order is ignored.",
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
        validateExecutableBounds(catalog);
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
        String generated = output.toString();
        requireInputSize(generated.getBytes(StandardCharsets.UTF_8).length);
        return generated;
    }

    public static byte[] generateBytes(CustomWorldgenSlotCatalog catalog) {
        return generate(catalog).getBytes(StandardCharsets.UTF_8);
    }

    public static CustomWorldgenSlotCatalog parse(
        byte[] input,
        MaterialRegistry materials
    ) {
        Objects.requireNonNull(input, "input");
        requireInputSize(input.length);
        return parse(new String(input, StandardCharsets.UTF_8), materials);
    }

    public static CustomWorldgenSlotCatalog parse(
        byte[] input,
        MaterialRegistry materials,
        CustomWorldgenCarrierCapabilities carriers
    ) {
        Objects.requireNonNull(input, "input");
        requireInputSize(input.length);
        return parse(new String(input, StandardCharsets.UTF_8), materials, carriers);
    }

    public static CustomWorldgenSlotCatalog parse(
        String input,
        MaterialRegistry materials
    ) {
        return parse(input, materials, CustomWorldgenCarrierCapabilities.none());
    }

    /**
     * Parses using explicit family carrier capabilities supplied by a caller.
     */
    public static CustomWorldgenSlotCatalog parse(
        String input,
        MaterialRegistry materials,
        CustomWorldgenCarrierCapabilities carriers
    ) {
        Objects.requireNonNull(materials, "materials");
        return parse(
            input,
            materials.values().stream().map(Material::id).toList(),
            carriers
        );
    }

    /**
     * Parses the strict surface and rejects unknown runtime material references.
     */
    public static CustomWorldgenSlotCatalog parse(
        String input,
        Collection<MaterialId> knownMaterials
    ) {
        return parse(input, knownMaterials, CustomWorldgenCarrierCapabilities.none());
    }

    /**
     * Parses the strict surface, rejects unknown materials, and fails closed
     * unless every referenced material has a declared carrier for its family.
     */
    public static CustomWorldgenSlotCatalog parse(
        String input,
        Collection<MaterialId> knownMaterials,
        CustomWorldgenCarrierCapabilities carriers
    ) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(carriers, "carriers");
        if (input.length() > MAX_CONFIG_BYTES) {
            requireInputSize(input.length());
        }
        requireInputSize(input.getBytes(StandardCharsets.UTF_8).length);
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
                    case "bedrock" -> {
                        requireSlotCapacity(bedrock.size(), "bedrock");
                        bedrock.add(parseBedrock(fields, known, carriers));
                    }
                    case "small" -> {
                        requireSlotCapacity(small.size(), "small");
                        small.add(parseSmall(fields, known, carriers));
                    }
                    case "large" -> {
                        requireSlotCapacity(large.size(), "large");
                        large.add(parseLarge(fields, known, carriers));
                    }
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
        Set<MaterialId> known,
        CustomWorldgenCarrierCapabilities carriers
    ) {
        requireFields(fields, 14, "bedrock");
        Palette palette = parsePalette(fields[6]);
        int meta = parseInt(fields[7], "flowerMeta");
        if (palette == Palette.NONE && meta != 0) {
            throw new IllegalArgumentException("NONE flower palette requires flowerMeta 0");
        }
        MaterialId material = parseMaterial(fields[4], "material", known);
        requireCarrier(carriers, CustomWorldgenSlotFamily.BEDROCK, material);
        return new BedrockOreDefinition(
            parseId(fields[1], "id"),
            parseBoolean(fields[2], "enabled"),
            parseBoundedInt(fields[3], "probability", 1, MAX_BEDROCK_PROBABILITY),
            material,
            parseBoolean(fields[5], "indicatorRocks"),
            new IndicatorFlower(palette, meta),
            parseScope(fields, 8)
        );
    }

    private static SmallOreDefinition parseSmall(
        String[] fields,
        Set<MaterialId> known,
        CustomWorldgenCarrierCapabilities carriers
    ) {
        requireFields(fields, 13, "small");
        MaterialId material = parseMaterial(fields[6], "material", known);
        requireCarrier(carriers, CustomWorldgenSlotFamily.SMALL_ORE, material);
        return new SmallOreDefinition(
            parseId(fields[1], "id"),
            parseBoolean(fields[2], "enabled"),
            parseBoundedInt(
                fields[3], "minimumYInclusive", MINIMUM_WORLD_Y,
                MAXIMUM_WORLD_Y_EXCLUSIVE - 1
            ),
            parseBoundedInt(
                fields[4], "maximumYExclusive", MINIMUM_WORLD_Y + 1,
                MAXIMUM_WORLD_Y_EXCLUSIVE
            ),
            parseBoundedInt(fields[5], "amount", 1, MAX_SMALL_ORE_AMOUNT),
            material,
            parseScope(fields, 7)
        );
    }

    private static OreVeinDefinition parseLarge(
        String[] fields,
        Set<MaterialId> known,
        CustomWorldgenCarrierCapabilities carriers
    ) {
        requireFields(fields, 20, "large");
        OreVeinMaterials materials = new OreVeinMaterials(
            parseOptionalMaterial(fields[10], "top", known),
            parseOptionalMaterial(fields[11], "bottom", known),
            parseOptionalMaterial(fields[12], "between", known),
            parseOptionalMaterial(fields[13], "spread", known)
        );
        materials.distinctMaterials().forEach(material ->
            requireCarrier(carriers, CustomWorldgenSlotFamily.LARGE_VEIN, material)
        );
        return new OreVeinDefinition(
            new OreVeinId(parseId(fields[1], "id")),
            parseBoolean(fields[2], "enabled"),
            new OreVeinHeightRange(
                parseBoundedInt(
                    fields[3], "minimumBaseYInclusive", MINIMUM_WORLD_Y + 1,
                    MAXIMUM_WORLD_Y_EXCLUSIVE - 6
                ),
                parseBoundedInt(
                    fields[4], "maximumLayerYExclusive", MINIMUM_WORLD_Y + 6,
                    MAXIMUM_WORLD_Y_EXCLUSIVE
                )
            ),
            parseBoundedInt(fields[5], "weight", 1, MAX_LARGE_VEIN_WEIGHT),
            parseBoundedInt(fields[6], "density", 1, MAX_LARGE_VEIN_DENSITY),
            parseBoundedInt(fields[7], "size", 1, MAX_LARGE_VEIN_SIZE),
            parseBoundedInt(
                fields[8], "minimumDistanceFromSpawn", 0,
                MAXIMUM_DISTANCE_FROM_SPAWN
            ),
            parseBoolean(fields[9], "indicatorRocks"),
            materials,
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
            if (ids.size() >= MAX_SCOPE_IDS) {
                throw new IllegalArgumentException(
                    name + " permits at most " + MAX_SCOPE_IDS + " IDs"
                );
            }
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

    private static int parseBoundedInt(String value, String name, int minimum, int maximum) {
        int parsed = parseInt(value, name);
        requireBoundedInt(parsed, name, minimum, maximum);
        return parsed;
    }

    private static void requireBoundedInt(
        int value,
        String name,
        int minimum,
        int maximum
    ) {
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException(
                name + " must be between " + minimum + " and " + maximum
            );
        }
    }

    private static void validateExecutableBounds(CustomWorldgenSlotCatalog catalog) {
        requireFamilySize(catalog.bedrockOres().definitions().size(), "bedrock");
        requireFamilySize(catalog.smallOres().definitions().size(), "small");
        requireFamilySize(catalog.largeVeins().definitions().size(), "large");
        catalog.bedrockOres().definitions().forEach(definition -> {
            requireBoundedInt(
                definition.probabilityPerChunk(), "probability", 1,
                MAX_BEDROCK_PROBABILITY
            );
            validateScopeSize(definition.placementScope());
        });
        catalog.smallOres().definitions().forEach(definition -> {
            requireBoundedInt(
                definition.minimumYInclusive(), "minimumYInclusive", MINIMUM_WORLD_Y,
                MAXIMUM_WORLD_Y_EXCLUSIVE - 1
            );
            requireBoundedInt(
                definition.maximumYExclusive(), "maximumYExclusive", MINIMUM_WORLD_Y + 1,
                MAXIMUM_WORLD_Y_EXCLUSIVE
            );
            requireBoundedInt(
                definition.amount(), "amount", 1, MAX_SMALL_ORE_AMOUNT
            );
            validateScopeSize(definition.placementScope());
        });
        catalog.largeVeins().definitions().forEach(definition -> {
            requireBoundedInt(
                definition.heightRange().minimumBaseYInclusive(),
                "minimumBaseYInclusive", MINIMUM_WORLD_Y + 1,
                MAXIMUM_WORLD_Y_EXCLUSIVE - 6
            );
            requireBoundedInt(
                definition.heightRange().maximumLayerYExclusive(),
                "maximumLayerYExclusive", MINIMUM_WORLD_Y + 6,
                MAXIMUM_WORLD_Y_EXCLUSIVE
            );
            requireBoundedInt(
                definition.selectionWeight(), "weight", 1, MAX_LARGE_VEIN_WEIGHT
            );
            requireBoundedInt(
                definition.density(), "density", 1, MAX_LARGE_VEIN_DENSITY
            );
            requireBoundedInt(
                definition.horizontalSizeBlocks(), "size", 1, MAX_LARGE_VEIN_SIZE
            );
            requireBoundedInt(
                definition.minimumDistanceFromSpawnBlocks(),
                "minimumDistanceFromSpawn", 0, MAXIMUM_DISTANCE_FROM_SPAWN
            );
            validateScopeSize(definition.placementScope());
        });
    }

    private static void validateScopeSize(WorldgenPlacementScope scope) {
        requireIdSetSize(scope.dimensionIds(), "dimensions");
        requireIdSetSize(scope.dimensionTags(), "dimensionTags");
        requireIdSetSize(scope.biomeIds(), "biomes");
        requireIdSetSize(scope.biomeTags(), "biomeTags");
        requireIdSetSize(scope.excludedBiomeIds(), "excludedBiomes");
        requireIdSetSize(scope.excludedBiomeTags(), "excludedBiomeTags");
    }

    private static void requireIdSetSize(Set<NamespacedId> ids, String name) {
        if (ids.size() > MAX_SCOPE_IDS) {
            throw new IllegalArgumentException(
                name + " permits at most " + MAX_SCOPE_IDS + " IDs"
            );
        }
    }

    private static void requireCarrier(
        CustomWorldgenCarrierCapabilities carriers,
        CustomWorldgenSlotFamily family,
        MaterialId material
    ) {
        if (!carriers.supports(family, material)) {
            throw new IllegalArgumentException(
                "No declared " + family.name().toLowerCase(Locale.ROOT)
                    + " carrier for material " + material
            );
        }
    }

    private static void requireInputSize(int bytes) {
        if (bytes > MAX_CONFIG_BYTES) {
            throw new IllegalArgumentException(
                "Custom worldgen config exceeds " + MAX_CONFIG_BYTES + " UTF-8 bytes"
            );
        }
    }

    private static void requireSlotCapacity(int currentSize, String family) {
        if (currentSize >= MAX_SLOTS_PER_FAMILY) {
            throw new IllegalArgumentException(
                family + " permits at most " + MAX_SLOTS_PER_FAMILY + " slots"
            );
        }
    }

    private static void requireFamilySize(int size, String family) {
        if (size > MAX_SLOTS_PER_FAMILY) {
            throw new IllegalArgumentException(
                family + " permits at most " + MAX_SLOTS_PER_FAMILY + " slots"
            );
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
