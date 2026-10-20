// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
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

    private static Path locateResourceJar() {
        Path root = repositoryRoot();
        List<Path> artifactDirs = List.of(
            root.resolve("neoforge/build/moddev/artifacts"),
            root.resolve("build/moddev/artifacts"));
        for (Path dir : artifactDirs) {
            Path found = findFirst(dir, "-client-extra-", ".jar");
            if (found != null) {
                return found;
            }
        }
        Path gradleCache = Path.of(System.getProperty("user.home"), ".gradle/caches/neoformruntime");
        Path found = findFirst(gradleCache, "minecraft_", "_client.jar");
        if (found != null) {
            return found;
        }
        throw new AssertionError(
            "cannot locate the vanilla client resource pack; expected a "
                + "*-client-extra-*.jar under " + artifactDirs.get(0)
                + " (run :neoforge:createMinecraftArtifacts first)");
    }

    private static Path findFirst(Path dir, String mustContain, String mustEndWith) {
        if (dir == null || !Files.isDirectory(dir)) {
            return null;
        }
        try (Stream<Path> paths = Files.walk(dir, 3)) {
            return paths
                .filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().contains(mustContain))
                .filter(path -> path.getFileName().toString().endsWith(mustEndWith))
                .sorted()
                .findFirst()
                .orElse(null);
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
