// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

class LegacyInventoryGeneratorTest {
    @TempDir(cleanup = CleanupMode.NEVER)
    Path temporaryDirectory;

    /** D165 blob contract: fingerprints come from git blobs, so the fixture is committed. */
    private record Fixture(Path root, String commit) {
    }

    @Test
    void generationIsDeterministicAndEveryCandidateRequiresReview() throws IOException {
        Fixture fixture = fixture();

        var first = LegacyInventoryGenerator.generate(fixture.root(), fixture.commit());
        var second = LegacyInventoryGenerator.generate(fixture.root(), fixture.commit());

        assertEquals(first.files(), second.files());
        assertEquals(first.digest(), second.digest());
        var inventory = JsonParser.parseString(first.files().get("legacy-inventory.json"))
            .getAsJsonObject();
        assertEquals(fixture.commit(), inventory.get("legacyCommit").getAsString());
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
        Fixture fixture = fixture();
        var generated = LegacyInventoryGenerator.generate(fixture.root(), fixture.commit());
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

    @Test
    void pinnedCommitOutputIsIdenticalForLfAndCrlfCheckouts() throws IOException {
        Fixture fixture = fixture();
        var first = LegacyInventoryGenerator.generate(fixture.root(), fixture.commit());

        String relativeSample = "src/main/java/gregapi/data/MT.java";
        Path sample = fixture.root().resolve(relativeSample);
        byte[] originalLfBytes = Files.readAllBytes(sample);
        String expectedSha256 = sha256(originalLfBytes);
        long expectedSize = originalLfBytes.length;
        assertTrue(
            new String(originalLfBytes, StandardCharsets.UTF_8).indexOf('\r') < 0,
            "fixture sample is committed with LF line endings"
        );

        int rewritten = 0;
        List<Path> javaFiles;
        try (var paths = Files.walk(fixture.root().resolve("src"))) {
            javaFiles = paths
                .filter(Files::isRegularFile)
                .filter(path -> path.toString().endsWith(".java"))
                .toList();
        }
        for (Path file : javaFiles) {
            String lf = Files.readString(file, StandardCharsets.UTF_8);
            if (lf.indexOf('\r') >= 0) {
                continue;
            }
            Files.writeString(
                file,
                lf.replace("\n", "\r\n"),
                StandardCharsets.UTF_8
            );
            rewritten++;
        }
        assertTrue(rewritten > 0, "at least one fixture file rewritten to CRLF");

        byte[] rewrittenBytes = Files.readAllBytes(sample);
        assertTrue(
            rewrittenBytes.length > originalLfBytes.length,
            "working-tree sample bytes changed to CRLF"
        );

        var second = LegacyInventoryGenerator.generate(fixture.root(), fixture.commit());
        assertEquals(first.files(), second.files());
        assertEquals(first.digest(), second.digest());

        try (LegacyGitBlobDigests blobs = LegacyGitBlobDigests.open(fixture.root())) {
            var blob = blobs.info(fixture.commit(), relativeSample);
            assertEquals(expectedSha256, blob.sha256());
            assertEquals(expectedSize, blob.size());
        }
    }

    @Test
    void missingPinnedBlobFailsClosed() throws IOException {
        Fixture fixture = fixture();

        try (LegacyGitBlobDigests blobs = LegacyGitBlobDigests.open(fixture.root())) {
            assertThrows(
                IllegalStateException.class,
                () -> blobs.info(
                    fixture.commit(),
                    "src/main/java/gregapi/data/DoesNotExist.java"
                )
            );
            assertThrows(
                IllegalStateException.class,
                () -> blobs.info(
                    "0000000000000000000000000000000000000000",
                    "src/main/java/gregapi/data/MT.java"
                )
            );
            assertThrows(
                IllegalStateException.class,
                () -> blobs.content(
                    fixture.commit(),
                    "src/main/java/gregapi/data/DoesNotExist.java"
                )
            );
            assertThrows(
                IllegalStateException.class,
                () -> blobs.content(
                    "0000000000000000000000000000000000000000",
                    "src/main/java/gregapi/data/MT.java"
                )
            );
        }
    }

    @Test
    void contentRoundTripsExactPinnedLfBytesAndKeepsStreamInSync() throws IOException {
        Fixture fixture = fixture();
        String relative = "src/main/java/gregapi/data/MT.java";
        byte[] expected = Files.readAllBytes(fixture.root().resolve(relative));
        assertTrue(
            new String(expected, StandardCharsets.UTF_8).indexOf('\r') < 0,
            "fixture sample is committed with LF line endings"
        );

        try (LegacyGitBlobDigests blobs = LegacyGitBlobDigests.open(fixture.root())) {
            // content() followed by info() exercises shared-pipe request/response
            // synchronization: a desynchronized pair would misattribute headers.
            byte[] actual = blobs.content(fixture.commit(), relative);
            assertEquals(expected.length, actual.length);
            assertEquals(sha256(expected), sha256(actual));
            var blob = blobs.info(fixture.commit(), relative);
            assertEquals(sha256(expected), blob.sha256());
            assertEquals(expected.length, blob.size());
        }
    }

    @Test
    void dirtySourceChangesDoNotAlterPinnedInventory() throws IOException {
        Fixture fixture = fixture();
        var baseline = LegacyInventoryGenerator.generate(fixture.root(), fixture.commit());

        write(fixture.root(), "src/main/java/gregapi/data/MT.java", """
            class MT {
              public static final OreDictMaterial Cu = noblemetal(290, "Copper", "Cu");
              public static final OreDictMaterial Ag = noblemetal(291, "DirtySilver", "Ds");
            }
            """);
        write(fixture.root(), "src/main/java/gregtech/loaders/b/Loader.java", """
            class Loader {
              void load() {
                RM.Crusher.addRecipe999();
                CoverRegistry.put(stack, cover);
                new WorldgenOresLarge("ore.large.copper", true);
              }
            }
            """);

        var after = LegacyInventoryGenerator.generate(fixture.root(), fixture.commit());
        assertEquals(baseline.files(), after.files());
        assertEquals(baseline.digest(), after.digest());
    }

    @Test
    void deletedAndExtraFilesDoNotAlterPinnedInventory() throws IOException {
        Fixture fixture = fixture();
        var baseline = LegacyInventoryGenerator.generate(fixture.root(), fixture.commit());

        Files.delete(fixture.root().resolve("src/main/java/gregapi/data/OP.java"));
        Files.delete(fixture.root().resolve("src/main/resources/assets/gregtech/textures/items/test.png"));
        write(fixture.root(), "src/main/java/gregtech/loaders/a/NewLoader.java", """
            class NewLoader { void load() { RM.Crusher.addRecipe1(); } }
            """);
        write(fixture.root(), "src/main/resources/assets/gregtech/extra/extra.txt", "extra");

        var after = LegacyInventoryGenerator.generate(fixture.root(), fixture.commit());
        assertEquals(baseline.files(), after.files());
        assertEquals(baseline.digest(), after.digest());
    }

    @Test
    void otherCheckedOutRevisionDoesNotAlterSuppliedCommitOutput() throws IOException {
        Fixture fixture = fixture();
        var baseline = LegacyInventoryGenerator.generate(fixture.root(), fixture.commit());

        write(fixture.root(), "src/main/java/gregapi/data/MT.java", """
            class MT {
              public static final OreDictMaterial Cu = noblemetal(290, "Copper", "Cu");
              public static final OreDictMaterial Ag = noblemetal(292, "OtherSilver", "Os");
            }
            """);
        run(fixture.root(), "add", "-A");
        run(
            fixture.root(),
            "-c", "user.name=fixture",
            "-c", "user.email=fixture@example.invalid",
            "-c", "commit.gpgsign=false",
            "commit", "-q", "-m", "other"
        );

        var after = LegacyInventoryGenerator.generate(fixture.root(), fixture.commit());
        assertEquals(baseline.files(), after.files());
        assertEquals(baseline.digest(), after.digest());
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(content)
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private Fixture fixture() throws IOException {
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
        // Committed non-.java file under a scanned source directory: proves
        // javaFiles() filters by .java extension. Content mimics Java so that
        // any accidental inclusion would register a recipe call.
        write(
            root,
            "src/main/java/gregtech/loaders/notes.txt",
            "RM.Crusher.addRecipe999(); public class MultiTileEntityNotes {}\n"
        );
        return new Fixture(root, commitAll(root));
    }

    private static String commitAll(Path root) throws IOException {
        run(root, "init", "-q", ".");
        run(root, "add", "-A");
        run(
            root,
            "-c", "user.name=fixture",
            "-c", "user.email=fixture@example.invalid",
            "-c", "commit.gpgsign=false",
            "commit", "-q", "-m", "fixture"
        );
        return run(root, "rev-parse", "HEAD");
    }

    private static String run(Path dir, String... args) throws IOException {
        String[] command = new String[args.length + 1];
        command[0] = "git";
        System.arraycopy(args, 0, command, 1, args.length);
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(dir.toFile());
        // Isolate the fixture from developer/host git configuration (autocrlf,
        // hooks, ...). Pin the system-wide and global config to the OS null
        // device so the value is a valid path on every platform; a relative
        // "dev/null" would resolve under the fixture CWD (Linux) or break.
        String nullDevice = System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT)
            .contains("win") ? "NUL" : "/dev/null";
        pb.environment().put("GIT_CONFIG_GLOBAL", nullDevice);
        pb.environment().put("GIT_CONFIG_SYSTEM", nullDevice);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        try {
            if (process.waitFor() != 0) {
                throw new IOException("git " + String.join(" ", args) + " failed: " + output);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("interrupted while running git", e);
        }
        return output.trim();
    }

    private static void write(Path root, String relative, String content) throws IOException {
        Path file = root.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}