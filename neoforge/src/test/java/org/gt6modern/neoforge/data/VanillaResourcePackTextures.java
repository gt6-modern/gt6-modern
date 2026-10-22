// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * D185 test helper: resolves whether a {@code minecraft:block/...} texture really
 * exists in the pinned vanilla client resource pack.
 *
 * <p>Motivation: the pre-D185 {@code ALLOWED_HOST_TEXTURES} allowlist was a
 * hand-written string set that included {@code minecraft:block/basalt}, a texture
 * that does not exist in 1.21.1. Code and test shared the wrong assumption, so the
 * defect was invisible while every real client rendered a magenta model. Any check
 * that both the generator and the test author write by hand has this failure mode;
 * resolving against the actual vanilla resource jar cannot.</p>
 *
 * <p>The vanilla resources are not exposed as classpath resources in the test
 * runtime ({@code getResourceAsStream("/assets/minecraft/...")} returns
 * {@code null}); ModDevGradle writes them to
 * {@code neoforge/build/moddev/artifacts/*-client-extra-*.jar}. Lookup order:
 * that build artifact first, then any {@code minecraft_*_client.jar} under the
 * Gradle dependency cache, then the classpath. Absence is a hard failure, never a
 * silent pass — a vacuous "no textures found, so nothing is missing" result would
 * recreate exactly the blind spot this helper exists to close.</p>
 */
public final class VanillaResourcePackTextures {

    private static final String TEXTURE_PREFIX = "assets/minecraft/textures/block/";

    private static volatile Set<String> cachedTextureNames;

    private VanillaResourcePackTextures() {
    }

    /**
     * {@code true} when the pinned vanilla pack ships this block texture.
     * Non-{@code minecraft:block/} ids are the mod's own and are not checked here.
     */
    public static boolean blockTextureExists(String textureId) {
        if (textureId == null || !textureId.startsWith("minecraft:block/")) {
            return false;
        }
        String name = textureId.substring("minecraft:block/".length()) + ".png";
        return textureNames().contains(name);
    }

    /** Every {@code assets/minecraft/textures/block/*.png} file name in the pack. */
    public static Set<String> textureNames() {
        Set<String> names = cachedTextureNames;
        if (names != null) {
            return names;
        }
        synchronized (VanillaResourcePackTextures.class) {
            if (cachedTextureNames == null) {
                cachedTextureNames = load();
            }
            return cachedTextureNames;
        }
    }

    private static Set<String> load() {
        Path jar = locateResourceJar();
        Set<String> names = new LinkedHashSet<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String path = entry.getName();
                if (path.startsWith(TEXTURE_PREFIX) && path.endsWith(".png")
                    && path.indexOf('/', TEXTURE_PREFIX.length()) < 0) {
                    names.add(path.substring(TEXTURE_PREFIX.length()));
                }
            }
        } catch (IOException exception) {
            throw new AssertionError(
                "could not read the vanilla resource pack at " + jar, exception);
        }
        if (names.isEmpty()) {
            throw new AssertionError(
                "vanilla resource pack at " + jar + " contains no block textures; "
                    + "the texture-existence guard would be vacuous");
        }
        return Set.copyOf(names);
    }

    /**
     * The Minecraft version this project pins, read from {@code gradle.properties}.
     *
     * <p>The fallback cache scan below must select a client jar for THIS version.
     * Picking the lexicographically first {@code minecraft_*_client.jar} in a shared
     * Gradle cache would still satisfy the positive {@code stone} control while
     * validating a completely different version's resource pack, so the guard would
     * quietly stop meaning anything on any machine that has other MC versions cached.
     */
    private static String pinnedMinecraftVersion() {
        Path props = repositoryRoot().resolve("gradle.properties");
        try (BufferedReader reader = Files.newBufferedReader(props, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.startsWith("minecraft_version=")) {
                    String value = trimmed.substring("minecraft_version=".length()).trim();
                    if (!value.isEmpty()) {
                        return value;
                    }
                }
            }
        } catch (IOException exception) {
            throw new AssertionError(
                "could not read the pinned Minecraft version from " + props, exception);
        }
        throw new AssertionError("no minecraft_version in " + props);
    }

    private static Path locateResourceJar() {
        Path root = repositoryRoot();
        // The ModDevGradle artifact for the configured NeoForm/Minecraft version is
        // authoritative when present: it is exactly the pack this build targets.
        String pinned = pinnedMinecraftVersion();
        List<Path> artifactDirs = List.of(
            root.resolve("neoforge/build/moddev/artifacts"),
            root.resolve("build/moddev/artifacts"));
        for (Path dir : artifactDirs) {
            // The build directory is reusable too: a stale artifact from another Minecraft
            // version would otherwise be preferred over the cache fallback and validated
            // silently, while the `stone` control still passes. Check its version first.
            Path found = findVersionedArtifact(dir, pinned);
            if (found != null) {
                return found;
            }
        }
        // Fallback: the reusable Gradle cache, restricted to the pinned version.
        Path gradleCache = Path.of(System.getProperty("user.home"), ".gradle/caches/neoformruntime");
        Path found = findVersionedClientJar(gradleCache, pinned, root);
        if (found != null) {
            return found;
        }
        throw new AssertionError(
            "cannot locate the vanilla client resource pack for Minecraft " + pinned
                + "; expected a *-client-extra-*.jar under " + artifactDirs.get(0)
                + " (run :neoforge:createMinecraftArtifacts first) or a cached"
                + " minecraft_" + pinned + "_client.jar");
    }

    /**
     * Find a cached {@code minecraft_<version>_client.jar}, or a jar whose embedded
     * {@code version.json} reports the pinned version. Returns null when the cache
     * holds no client jar for that version - never an arbitrary other version.
     */
    /**
     * A {@code *-client-extra-*.jar} under {@code dir} whose embedded {@code version.json}
     * reports the pinned version. Returns null when the build directory holds no artifact for
     * that version - a stale artifact from another Minecraft version must not be preferred,
     * because the {@code stone} control would still pass while a different pack was validated.
     */
    private static Path findVersionedArtifact(Path dir, String pinned) {
        if (dir == null || !Files.isDirectory(dir)) {
            return null;
        }
        List<Path> candidates;
        try (Stream<Path> paths = Files.walk(dir, 3)) {
            candidates = paths
                .filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().contains("-client-extra-"))
                .filter(path -> path.getFileName().toString().endsWith(".jar"))
                .sorted()
                .toList();
        } catch (IOException exception) {
            return null;
        }
        for (Path candidate : candidates) {
            if (pinned.equals(readVersionId(candidate))) {
                return candidate;
            }
        }
        return null;
    }

    private static Path findVersionedClientJar(Path dir, String pinned, Path root) {
        if (dir == null || !Files.isDirectory(dir)) {
            return null;
        }
        List<Path> candidates;
        try (Stream<Path> paths = Files.walk(dir, 6)) {
            candidates = paths
                .filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().startsWith("minecraft_"))
                .filter(path -> path.getFileName().toString().endsWith("_client.jar"))
                .sorted()
                .toList();
        } catch (IOException exception) {
            return null;
        }
        for (Path candidate : candidates) {
            String name = candidate.getFileName().toString();
            if (name.contains("_" + pinned + "_")) {
                return candidate;
            }
            String reported = readVersionId(candidate);
            if (pinned.equals(reported)) {
                return candidate;
            }
        }
        return null;
    }

    /** The {@code id} of a client jar's {@code version.json}, or null when unreadable. */
    private static String readVersionId(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry entry = zip.getEntry("version.json");
            if (entry == null) {
                return null;
            }
            try (InputStream stream = zip.getInputStream(entry)) {
                String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                Matcher matcher = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
                return matcher.find() ? matcher.group(1) : null;
            }
        } catch (IOException exception) {
            return null;
        }
    }


    private static Path repositoryRoot() {
        String configured = System.getProperty("gt6modern.repoRoot");
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured).toAbsolutePath();
        }
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve("settings.gradle"))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new AssertionError("repository root not found above "
                + System.getProperty("user.dir"));
        }
        return dir;
    }
}
