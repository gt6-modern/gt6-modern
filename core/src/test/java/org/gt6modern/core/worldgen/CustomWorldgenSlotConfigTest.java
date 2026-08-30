// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.BedrockOreDefinition.IndicatorFlower;
import org.gt6modern.core.worldgen.BedrockOreDefinition.IndicatorFlower.Palette;
import org.junit.jupiter.api.Test;

class CustomWorldgenSlotConfigTest {
    private static final NamespacedId OVERWORLD = NamespacedId.parse("minecraft:overworld");
    private static final NamespacedId NETHER = NamespacedId.parse("minecraft:the_nether");
    private static final NamespacedId PLAINS = NamespacedId.parse("minecraft:plains");
    private static final NamespacedId DESERT = NamespacedId.parse("minecraft:desert");

    @Test
    void cleanInstallTemplateContainsExactlyZeroCustomEntries() {
        String template = CustomWorldgenSlotConfig.emptyTemplate();
        CustomWorldgenSlotCatalog parsed = CustomWorldgenSlotConfig.parse(
            template,
            StarterMaterials.createRegistry()
        );

        assertTrue(parsed.isEmpty());
        assertEquals(0, parsed.size());
        assertEquals(List.of(), parsed.bedrockOres().definitions());
        assertEquals(List.of(), parsed.smallOres().definitions());
        assertEquals(List.of(), parsed.largeVeins().definitions());
        assertEquals(template, CustomWorldgenSlotConfig.generate(parsed));
        assertFalse(template.contains("\r"));
    }

    @Test
    void parsesValidExplicitSlotsIntoExistingTypedCatalogs() {
        CustomWorldgenSlotCatalog expected = sampleCatalog(false);
        String encoded = CustomWorldgenSlotConfig.generate(expected);

        CustomWorldgenSlotCatalog parsed = CustomWorldgenSlotConfig.parse(
            encoded,
            StarterMaterials.createRegistry(),
            carriers()
        );

        assertEquals(4, parsed.size());
        assertEquals(
            expected.bedrockOres().definitions(),
            parsed.bedrockOres().definitions()
        );
        assertEquals(expected.smallOres().definitions(), parsed.smallOres().definitions());
        assertEquals(expected.largeVeins().definitions(), parsed.largeVeins().definitions());
        assertEquals(
            List.of(
                NamespacedId.parse("gt6modern:custom/small_a"),
                NamespacedId.parse("gt6modern:custom/small_b")
            ),
            parsed.smallOres().definitions().stream().map(SmallOreDefinition::id).toList()
        );
    }

    @Test
    void generationIsByteAndOrderDeterministic() {
        byte[] forward = CustomWorldgenSlotConfig.generateBytes(sampleCatalog(false));
        byte[] reversed = CustomWorldgenSlotConfig.generateBytes(sampleCatalog(true));
        assertArrayEquals(forward, reversed);

        CustomWorldgenSlotCatalog reparsed = CustomWorldgenSlotConfig.parse(
            forward,
            StarterMaterials.createRegistry(),
            carriers()
        );
        assertArrayEquals(forward, CustomWorldgenSlotConfig.generateBytes(reparsed));

        String text = new String(forward, StandardCharsets.UTF_8);
        assertTrue(text.indexOf("bedrock\tgt6modern:custom/bedrock")
            < text.indexOf("small\tgt6modern:custom/small_a"));
        assertTrue(text.indexOf("small\tgt6modern:custom/small_b")
            < text.indexOf("large\tgt6modern:custom/large"));
        assertTrue(text.contains("minecraft:overworld,minecraft:the_nether"));
    }

    @Test
    void duplicateIdsAreRejectedWithinAndAcrossFamilies() {
        String valid = CustomWorldgenSlotConfig.generate(sampleCatalog(false));
        String smallRow = valid.lines()
            .filter(line -> line.startsWith("small\tgt6modern:custom/small_a"))
            .findFirst()
            .orElseThrow();

        IllegalArgumentException duplicateRow = assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.parse(
                valid + smallRow + "\n",
                StarterMaterials.createRegistry(),
                carriers()
            )
        );
        assertTrue(duplicateRow.getMessage().contains("Duplicate custom worldgen ID"));

        NamespacedId duplicate = NamespacedId.parse("gt6modern:custom/duplicate");
        IllegalArgumentException crossFamily = assertThrows(
            IllegalArgumentException.class,
            () -> new CustomWorldgenSlotCatalog(
                List.of(bedrock(duplicate)),
                List.of(small(duplicate, StarterMaterials.COPPER_ID)),
                List.of()
            )
        );
        assertTrue(crossFamily.getMessage().contains("Duplicate custom worldgen ID"));
    }

    @Test
    void malformedIdsUnknownMaterialsAndInvalidRangesAreRejected() {
        String valid = CustomWorldgenSlotConfig.generate(sampleCatalog(false));
        MaterialRegistry materials = StarterMaterials.createRegistry();

        assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.parse(
                valid.replace(
                    "gt6modern:custom/bedrock",
                    "GT6Modern:custom/bedrock"
                ),
                materials,
                carriers()
            )
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.parse(
                valid.replace("gt6modern:iron", "example:missing_material"),
                materials,
                carriers()
            )
        );

        String invalidBedrockProbability = valid.replace(
            "bedrock\tgt6modern:custom/bedrock\ttrue\t4000",
            "bedrock\tgt6modern:custom/bedrock\ttrue\t0"
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.parse(
                invalidBedrockProbability, materials, carriers()
            )
        );

        String invalidSmallRange = valid.replace(
            "small\tgt6modern:custom/small_a\ttrue\t-32\t48",
            "small\tgt6modern:custom/small_a\ttrue\t48\t48"
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.parse(invalidSmallRange, materials, carriers())
        );

        String invalidLargeRange = valid.replace(
            "large\tgt6modern:custom/large\ttrue\t-48\t72",
            "large\tgt6modern:custom/large\ttrue\t12\t17"
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.parse(invalidLargeRange, materials, carriers())
        );
    }

    @Test
    void explicitRowsFailClosedWithoutDeclaredFamilyCarriers() {
        String encoded = CustomWorldgenSlotConfig.generate(sampleCatalog(false));
        MaterialRegistry materials = StarterMaterials.createRegistry();

        IllegalArgumentException noCarriers = assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.parse(encoded, materials)
        );
        assertTrue(noCarriers.getMessage().contains("bedrock carrier"));

        CustomWorldgenCarrierCapabilities bedrockOnly = capabilities(
            Set.of(StarterMaterials.IRON_ID), Set.of(), Set.of()
        );
        IllegalArgumentException noSmallCarrier = assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.parse(encoded, materials, bedrockOnly)
        );
        assertTrue(noSmallCarrier.getMessage().contains("small_ore carrier"));

        CustomWorldgenCarrierCapabilities noLargeCarrier = capabilities(
            Set.of(StarterMaterials.IRON_ID),
            Set.of(StarterMaterials.COPPER_ID, StarterMaterials.TIN_ID),
            Set.of()
        );
        IllegalArgumentException noLarge = assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.parse(encoded, materials, noLargeCarrier)
        );
        assertTrue(noLarge.getMessage().contains("large_vein carrier"));
    }

    @Test
    void executableNumericBoundsRejectExtremeValues() {
        String valid = CustomWorldgenSlotConfig.generate(sampleCatalog(false));
        MaterialRegistry materials = StarterMaterials.createRegistry();

        assertInvalidReplacement(valid, materials, "\t4000\t", "\t1000001\t");
        assertInvalidReplacement(valid, materials, "\t-32\t48\t4\t", "\t-2033\t48\t4\t");
        assertInvalidReplacement(valid, materials, "\t-32\t48\t4\t", "\t-32\t2033\t4\t");
        assertInvalidReplacement(valid, materials, "\t-32\t48\t4\t", "\t-32\t48\t257\t");
        assertInvalidReplacement(valid, materials, "\t-48\t72\t40\t3\t24\t16\t", "\t-2032\t72\t40\t3\t24\t16\t");
        assertInvalidReplacement(valid, materials, "\t-48\t72\t40\t3\t24\t16\t", "\t-48\t2033\t40\t3\t24\t16\t");
        assertInvalidReplacement(valid, materials, "\t40\t3\t24\t16\t", "\t1000001\t3\t24\t16\t");
        assertInvalidReplacement(valid, materials, "\t40\t3\t24\t16\t", "\t40\t257\t24\t16\t");
        assertInvalidReplacement(valid, materials, "\t40\t3\t24\t16\t", "\t40\t3\t257\t16\t");
        assertInvalidReplacement(valid, materials, "\t40\t3\t24\t16\t", "\t40\t3\t24\t30000001\t");

        SmallOreDefinition excessiveAmount = new SmallOreDefinition(
            NamespacedId.parse("gt6modern:custom/excessive_amount"),
            true,
            0,
            1,
            CustomWorldgenSlotConfig.MAX_SMALL_ORE_AMOUNT + 1,
            StarterMaterials.COPPER_ID,
            scope()
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.generate(
                new CustomWorldgenSlotCatalog(
                    List.of(), List.of(excessiveAmount), List.of()
                )
            )
        );
    }

    @Test
    void inputSizeAndPerFamilySlotCountAreBounded() {
        MaterialRegistry materials = StarterMaterials.createRegistry();
        assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.parse(
                "x".repeat(CustomWorldgenSlotConfig.MAX_CONFIG_BYTES + 1),
                materials,
                carriers()
            )
        );

        StringBuilder rows = new StringBuilder("schemaVersion\t1\n");
        for (int index = 0; index <= CustomWorldgenSlotConfig.MAX_SLOTS_PER_FAMILY;
             index++) {
            rows.append("small\tgt6modern:custom/slot_")
                .append(index)
                .append("\ttrue\t0\t1\t1\tgt6modern:copper")
                .append("\tminecraft:overworld\t-\t-\t-\t-\t-\n");
        }
        IllegalArgumentException tooMany = assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.parse(rows.toString(), materials, carriers())
        );
        assertTrue(
            tooMany.getMessage().contains("at most 256 slots"),
            tooMany::getMessage
        );
    }

    @Test
    void stableIdOrderLocksTheFutureSharedRandomIterationOrder() {
        CustomWorldgenSlotCatalog parsed = CustomWorldgenSlotConfig.parse(
            CustomWorldgenSlotConfig.generate(sampleCatalog(true)),
            StarterMaterials.createRegistry(),
            carriers()
        );
        List<NamespacedId> expected = List.of(
            NamespacedId.parse("gt6modern:custom/small_a"),
            NamespacedId.parse("gt6modern:custom/small_b")
        );
        assertEquals(
            expected,
            parsed.executionOrder(CustomWorldgenSlotFamily.SMALL_ORE)
        );

        List<NamespacedId> plannedOrder = parsed.smallOres().plan(
            new WorldgenLocation(OVERWORLD, Set.of(), DESERT, Set.of()),
            bound -> 0
        ).stream().map(placement -> placement.definition().id()).toList();
        assertEquals(
            List.of(expected.get(0), expected.get(0), expected.get(1), expected.get(1)),
            plannedOrder
        );
    }

    private static CustomWorldgenSlotCatalog sampleCatalog(boolean reversed) {
        BedrockOreDefinition bedrock = bedrock(
            NamespacedId.parse("gt6modern:custom/bedrock")
        );
        SmallOreDefinition smallA = small(
            NamespacedId.parse("gt6modern:custom/small_a"),
            StarterMaterials.COPPER_ID
        );
        SmallOreDefinition smallB = small(
            NamespacedId.parse("gt6modern:custom/small_b"),
            StarterMaterials.TIN_ID
        );
        OreVeinDefinition large = new OreVeinDefinition(
            OreVeinId.parse("gt6modern:custom/large"),
            true,
            new OreVeinHeightRange(-48, 72),
            40,
            3,
            24,
            16,
            true,
            new OreVeinMaterials(
                Optional.of(StarterMaterials.GOLD_ID),
                Optional.of(StarterMaterials.IRON_ID),
                Optional.empty(),
                Optional.of(StarterMaterials.COPPER_ID)
            ),
            scope()
        );
        List<SmallOreDefinition> small = reversed
            ? List.of(smallB, smallA)
            : List.of(smallA, smallB);
        return new CustomWorldgenSlotCatalog(List.of(bedrock), small, List.of(large));
    }

    private static BedrockOreDefinition bedrock(NamespacedId id) {
        return new BedrockOreDefinition(
            id,
            true,
            4000,
            StarterMaterials.IRON_ID,
            true,
            new IndicatorFlower(Palette.FLOWERS_A, 7),
            scope()
        );
    }

    private static SmallOreDefinition small(NamespacedId id, MaterialId material) {
        return new SmallOreDefinition(
            id,
            true,
            -32,
            48,
            4,
            material,
            scope()
        );
    }

    private static WorldgenPlacementScope scope() {
        return new WorldgenPlacementScope(
            Set.of(NETHER, OVERWORLD),
            Set.of(),
            Set.of(),
            Set.of(),
            Set.of(PLAINS),
            Set.of()
        );
    }

    private static CustomWorldgenCarrierCapabilities carriers() {
        return capabilities(
            Set.of(StarterMaterials.IRON_ID),
            Set.of(StarterMaterials.COPPER_ID, StarterMaterials.TIN_ID),
            Set.of(
                StarterMaterials.GOLD_ID,
                StarterMaterials.IRON_ID,
                StarterMaterials.COPPER_ID
            )
        );
    }

    private static CustomWorldgenCarrierCapabilities capabilities(
        Set<MaterialId> bedrock,
        Set<MaterialId> small,
        Set<MaterialId> large
    ) {
        return new CustomWorldgenCarrierCapabilities(bedrock, small, large);
    }

    private static void assertInvalidReplacement(
        String valid,
        MaterialRegistry materials,
        String original,
        String replacement
    ) {
        String invalid = valid.replace(original, replacement);
        assertFalse(valid.equals(invalid), "replacement must mutate the fixture");
        assertThrows(
            IllegalArgumentException.class,
            () -> CustomWorldgenSlotConfig.parse(invalid, materials, carriers())
        );
    }
}
