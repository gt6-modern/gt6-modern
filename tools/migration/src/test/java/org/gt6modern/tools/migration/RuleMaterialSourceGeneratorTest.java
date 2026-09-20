// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RuleMaterialSourceGeneratorTest {
    @TempDir Path temporary;

    @Test
    void standaloneLateOreMultiplierIsNotDropped() throws Exception {
        Path legacy = temporary.resolve("legacy");
        Path data = legacy.resolve("src/main/java/gregapi/data");
        Files.createDirectories(data);
        Files.writeString(data.resolve("TD.java"), "");
        Files.writeString(data.resolve("ANY.java"), "");
        Files.writeString(data.resolve("OP.java"), "");
        // MT2005: Lapis has no other projected mutation on this line.
        Files.writeString(data.resolve("MT.java"), """
            class MT {
                Object TitaniumAluminide;
                static {
                }
                public static class TECH {
                    static void init() {
                        Lapis.setOreMultiplier(5);
                    }
                }
                public static class AFTER {}
            }
            """);
        Path outputRoot = temporary.resolve("output");
        RuleMaterialSourceGenerator.main(new String[] {legacy.toString(), outputRoot.toString()});
        String generated = Files.readString(outputRoot.resolve(
            "core/src/main/resources/org/gt6modern/core/recipe/rule/generated/material-rule-source.tsv"));
        assertTrue(generated.lines().anyMatch(line -> line.equals("late\tLapis\tsetOreMultiplier(5)")));
    }

    @Test
    void lateGenerifyingOverrideIsNotDropped() throws Exception {
        Path legacy = temporary.resolve("legacy");
        Path data = legacy.resolve("src/main/java/gregapi/data");
        Files.createDirectories(data);
        Files.writeString(data.resolve("TD.java"), "");
        Files.writeString(data.resolve("ANY.java"), "");
        Files.writeString(data.resolve("OP.java"), "");
        Files.writeString(data.resolve("MT.java"), """
            class MT {
                Object TitaniumAluminide;
                static {
                }
                public static class TECH {
                    static void init() {
                        Oilshale.setGenerifying(MT.STONES.Shale);
                    }
                }
                public static class AFTER {}
            }
            """);
        Path outputRoot = temporary.resolve("output");
        RuleMaterialSourceGenerator.main(new String[] {legacy.toString(), outputRoot.toString()});
        String generated = Files.readString(outputRoot.resolve(
            "core/src/main/resources/org/gt6modern/core/recipe/rule/generated/material-rule-source.tsv"));
        assertTrue(generated.lines().anyMatch(line ->
            line.equals("late\tOilshale\tsetGenerifying(MT.STONES.Shale)")));
    }

    @Test
    void verifyAcceptsCurrentDataAndRejectsStaleDataWithoutWriting() throws Exception {
        Path legacy = temporary.resolve("legacy");
        Path data = legacy.resolve("src/main/java/gregapi/data");
        Files.createDirectories(data);
        Files.writeString(data.resolve("TD.java"), "METAL = TagData.createTagData(\"METAL\");\n");
        Files.writeString(data.resolve("ANY.java"), "Plastic = any(\"Any Plastic\");\n");
        Files.writeString(data.resolve("OP.java"), "");
        Files.writeString(data.resolve("MT.java"), """
            class MT {
                Object TitaniumAluminide;
                static {
                    H2O.setSolidifying(Ice, U);
                }
                public static class TECH {
                    static void init() {
                        H2O.put(METAL);
                    }
                }
                public static class AFTER {}
            }
            """);
        Path outputRoot = temporary.resolve("output");
        RuleMaterialSourceGenerator.main(new String[] {legacy.toString(), outputRoot.toString()});
        Path output = outputRoot.resolve(
            "core/src/main/resources/org/gt6modern/core/recipe/rule/generated/material-rule-source.tsv");
        String generated = Files.readString(output);
        assertDoesNotThrow(() -> RuleMaterialSourceGenerator.main(
            new String[] {legacy.toString(), outputRoot.toString(), "verify"}));
        assertEquals(generated, Files.readString(output));
        Files.writeString(output, "stale\n");
        assertThrows(IllegalStateException.class, () -> RuleMaterialSourceGenerator.main(
            new String[] {legacy.toString(), outputRoot.toString(), "verify"}));
        assertEquals("stale\n", Files.readString(output));
    }

    @Test
    void formByproductsPreserveMultipleAppendsAndIgnoreCommentedRegistrations() throws Exception {
        Path legacy = temporary.resolve("legacy");
        Path data = legacy.resolve("src/main/java/gregapi/data");
        Files.createDirectories(data);
        Files.writeString(data.resolve("TD.java"), "");
        Files.writeString(data.resolve("ANY.java"), "");
        Files.writeString(data.resolve("MT.java"), """
            class MT {
                Object TitaniumAluminide;
                static {
                }
                public static class TECH {
                    static void init() {}
                }
                public static class AFTER {}
            }
            """);
        Files.writeString(data.resolve("OP.java"), """
            bulletGtSmall.mByProducts.add(OM.stack(MT.Brass, U9));
            // bucket.mByProducts.add(OM.stack(ANY.Fe, 3*U));
            bulletGtSmall.mByProducts.add(OM.stack(MT.Gunpowder, U9));
            pipeRestrictiveTiny.mByProducts.add(OM.stack(ANY.Steel, ring.mAmount));
            """);
        Path outputRoot = temporary.resolve("output");
        RuleMaterialSourceGenerator.main(new String[] {legacy.toString(), outputRoot.toString()});
        String generated = Files.readString(outputRoot.resolve(
            "core/src/main/resources/org/gt6modern/core/recipe/rule/generated/material-rule-source.tsv"));
        assertEquals(java.util.List.of(
            "form-byproduct\tbulletGtSmall\tMT.Brass, U9",
            "form-byproduct\tbulletGtSmall\tMT.Gunpowder, U9",
            "form-byproduct\tpipeRestrictiveTiny\tANY.Steel, ring.mAmount"),
            generated.lines().filter(line -> line.startsWith("form-byproduct\t")).toList());
    }
}
