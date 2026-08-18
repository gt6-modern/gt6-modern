// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LegacyInventoryGeneratorTest {
    private static final String COMMIT = "3703e40308c8c030763fd6297dea8b210d2a77b1";

    @TempDir
    Path temporaryDirectory;

    @Test
    void generationIsDeterministicAndEveryCandidateRequiresReview() throws IOException {
        Path legacy = fixture();

        var first = LegacyInventoryGenerator.generate(legacy, COMMIT);
        var second = LegacyInventoryGenerator.generate(legacy, COMMIT);

        assertEquals(first.files(), second.files());
        assertEquals(first.digest(), second.digest());
        var inventory = JsonParser.parseString(first.files().get("legacy-inventory.json"))
            .getAsJsonObject();
        assertEquals(COMMIT, inventory.get("legacyCommit").getAsString());
        assertEquals(26, inventory.get("entryCount").getAsInt());
        inventory.getAsJsonObject("categories").entrySet().forEach(category -> {
            assertTrue(category.getValue().getAsJsonArray().size() > 0, category.getKey());
            category.getValue().getAsJsonArray().forEach(entry ->
                assertEquals(
                    LegacyInventoryGenerator.REVIEW_STATE,
                    entry.getAsJsonObject().get("reviewState").getAsString()
                )
            );
        });
        var summary = JsonParser.parseString(first.files().get("legacy-inventory-summary.json"))
            .getAsJsonObject();
        assertEquals(0, summary.get("approvedEntryCount").getAsInt());
        assertEquals(26, summary.get("reviewRequiredEntryCount").getAsInt());
    }

    @Test
    void verificationRejectsTrackedOutputDrift() throws IOException {
        var generated = LegacyInventoryGenerator.generate(fixture(), COMMIT);
        Path output = temporaryDirectory.resolve("generated");
        generated.writeTo(output);
        generated.verifyAgainst(output);

        Files.writeString(
            output.resolve("legacy-inventory-summary.json"),
            "{}\n",
            StandardCharsets.UTF_8
        );
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> generated.verifyAgainst(output)
        );
        assertTrue(exception.getMessage().contains("Stale generated inventory file"));
    }

    @Test
    void malformedCommitIsRejectedBeforeScanning() {
        assertThrows(
            IllegalArgumentException.class,
            () -> LegacyInventoryGenerator.generate(temporaryDirectory, "not-a-commit")
        );
    }

    private Path fixture() throws IOException {
        Path root = temporaryDirectory.resolve("legacy");
        write(root, "src/main/java/gregapi/data/MT.java", """
            class MT {
              // public static final OreDictMaterial Fake = noblemetal(999, "Fake", "Fk");
              public static final OreDictMaterial Cu = noblemetal(290, "Copper", "Cu");
            }
            """);
        write(root, "src/main/java/gregapi/data/OP.java", """
            class OP {
              Object dust = create("dust", "Dusts", "", " Dust");
            }
            """);
        write(root, "src/main/java/gregapi/data/RM.java", """
            class RM {
              Object Crusher = new RecipeMap(null, "gt.recipe.crusher", "Crusher");
            }
            """);
        write(root, "src/main/java/gregapi/data/FL.java", """
            enum FL {
              Error("error"),
              Steam("steam");
            }
            """);
        write(
            root,
            "src/main/java/gregtech/tileentity/energy/MultiTileEntityEngineSteam.java",
            "public class MultiTileEntityEngineSteam {}\n"
        );
        write(
            root,
            "src/main/java/gregapi/cover/covers/CoverShutter.java",
            "public class CoverShutter {}\n"
        );
        write(
            root,
            "src/main/java/gregapi/worldgen/WorldgenOresLarge.java",
            "public class WorldgenOresLarge {}\n"
        );
        write(
            root,
            "src/main/java/gregtech/worldgen/WorldgenRocks.java",
            "public class WorldgenRocks {}\n"
        );
        write(root, "src/main/java/gregtech/loaders/b/Loader.java", """
            class Loader {
              void load() {
                RM.Crusher.addRecipe1();
                CoverRegistry.put(stack, cover);
                new WorldgenOresLarge("ore.large.copper", true);
              }
            }
            """);
        write(
            root,
            "src/main/java/gregtech/old/Loader_Old.java",
            "class Loader_Old {}\n"
        );
        write(root, "src/main/java/gregtech/items/MultiItemTest.java", """
            public class MultiItemTest {
              Object item = addItem(7, "Test Part", "fixture");
            }
            """);
        write(root, "src/main/java/gregtech/blocks/BlockTest.java", "public class BlockTest {}\n");
        write(root, "src/main/java/gregtech/entities/EntityTest.java", "public class EntityTest {}\n");
        write(
            root,
            "src/main/java/gregapi/tileentity/energy/ITileEntityEnergy.java",
            "public interface ITileEntityEnergy {}\n"
        );
        write(
            root,
            "src/main/java/gregapi/tileentity/connectors/ITileEntityConnector.java",
            "public interface ITileEntityConnector {}\n"
        );
        write(
            root,
            "src/main/java/gregtech/tileentity/energy/MultiTileEntityEnergyTest.java",
            "public class MultiTileEntityEnergyTest {}\n"
        );
        write(root, "src/main/java/gregtech/loaders/a/Loader_Blocks.java", """
            class Loader_Blocks {
              Object block = new BlockTest("gt.block.test");
              void register() { aRegistry.add("Test Machine", "Machines", 42, test); }
            }
            """);
        write(root, "src/main/java/gregtech/loaders/a/Loader_Tools.java", """
            class Loader_Tools {
              Object armor = new ItemArmorBase(MD.GT.mID, "gt.armor.test.head", "Test Hood");
              Object tool = ToolsGT.sMetaTool.addTool(ToolsGT.HAMMER, "Hammer", "fixture");
            }
            """);
        write(
            root,
            "src/main/resources/assets/gregtech/textures/items/test.png",
            "fixture-resource"
        );
        return root;
    }

    private static void write(Path root, String relative, String content) throws IOException {
        Path file = root.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
