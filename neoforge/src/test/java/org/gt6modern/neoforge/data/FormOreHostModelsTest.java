// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/**
 * P12-H02 C1-second (T-H02-20) locks: every form_ore_&lt;host&gt; catalog form
 * block uses the host-aware ore presentation (vanilla stone-family host +
 * untinted GT6 ore mask per D136), with no iron placeholder remaining.
 *
 * <p><b>D185 — why the old allowlist was worthless.</b> This test used a
 * hand-maintained {@code Set} of allowed names that contained
 * {@code minecraft:block/basalt}. That texture does not exist in 1.21.1: vanilla
 * basalt is a {@code cube_column} of {@code basalt_top} + {@code basalt_side}.
 * The generator and the allowlist were written from the same wrong assumption, so
 * the suite stayed green while every real client logged
 * {@code Missing textures in model gt6modern:form_ore_basalt#} and drew a magenta
 * block. The checks below resolve each referenced name against the pinned vanilla
 * resource pack itself ({@link VanillaResourcePackTextures}), which no hand-written
 * string can re-blind.</p>
 */
class FormOreHostModelsTest {

    /**
     * Positive control: a texture every vanilla pack has. It proves the resolution
     * helper really read a pack, so {@code no missing textures} cannot be the
     * vacuous result of resolving nothing at all.
     */
    private static final String CONTROL_VANILLA_TEXTURE = "minecraft:block/stone";

    private static byte[] classpathResource(String path) throws IOException {
        try (InputStream input = FormOreHostModelsTest.class.getResourceAsStream(path)) {
            assertNotNull(input, "missing classpath resource " + path);
            return input.readAllBytes();
        }
    }

    private static List<String> generatedFormOreBlockModels() {
        List<String> ids = FormOreHostModelProvider.ownedFormOreBlocks();
        assertFalse(ids.isEmpty(), "catalog lost its form_ore blocks");
        return ids;
    }

// ------------------------------------------------- D185 provider-vs-tree lock

    /**
     * The provider must still produce the tree, not merely once have produced it.
     *
     * <p>The other assertions here parse the checked-in models, so a provider edit
     * that changed the face split while the committed JSON was left alone would keep
     * this suite green and only fail a datagen-diff run that CI does not perform.
     * This test renders each model from {@link FormOreHostModelProvider} itself and
     * compares it, field for field, with the committed file.</p>
     */
    @Test
    void providerOutputEqualsTheCommittedModels() {
        assertVanillaPackIsReadable();
        int compared = 0;
        for (String id : generatedFormOreBlockModels()) {
            JsonObject produced = FormOreHostModelProvider.oreModel(
                FormOreHostCatalog.hostTextures(id));
            JsonObject committed = blockModel(id);
            assertEquals(
                normalize(produced), normalize(committed),
                "generated model for " + id + " no longer matches what the provider "
                    + "emits; run :neoforge:runData and commit the result");
            compared++;
        }
        assertTrue(compared >= 70, "provider-vs-tree lock covered too few blocks: " + compared);
    }

    /**
     * Key-order-insensitive view of a model. {@code saveStable} serialises whatever
     * insertion order the provider used, so comparing raw strings would fail on a
     * harmless reordering while still catching a changed texture or element.
     */
    private static String normalize(JsonObject model) {
        StringBuilder builder = new StringBuilder();
        appendSorted(builder, model, "");
        return builder.toString();
    }

    private static void appendSorted(StringBuilder builder, com.google.gson.JsonElement element,
        String path) {
        if (element.isJsonObject()) {
            builder.append(path).append('{');
            List<String> keys = new ArrayList<>();
            element.getAsJsonObject().keySet().forEach(keys::add);
            keys.sort(String::compareTo);
            for (String key : keys) {
                appendSorted(builder, element.getAsJsonObject().get(key), path + "/" + key);
            }
            builder.append('}');
        } else if (element.isJsonArray()) {
            int index = 0;
            for (var child : element.getAsJsonArray()) {
                appendSorted(builder, child, path + "[" + index++ + "]");
            }
        } else {
            builder.append(path).append('=').append(element.toString()).append(';');
        }
    }

    private static void assertVanillaPackIsReadable() {
        assertTrue(VanillaResourcePackTextures.blockTextureExists(CONTROL_VANILLA_TEXTURE),
            "the vanilla resource pack did not yield its control texture "
                + CONTROL_VANILLA_TEXTURE + "; every resolution assertion below would be "
                + "vacuous");
    }

    // ---------------------------------------------------------------- D185 core

    /**
     * The assertion that would have caught D185: every vanilla texture a generated
     * form-ore model references must exist in the pinned vanilla resource pack.
     */
    @Test
    void everyReferencedHostTextureExistsInTheVanillaResourcePack() {
        assertVanillaPackIsReadable();
        Set<String> missing = new TreeSet<>();
        for (String id : generatedFormOreBlockModels()) {
            JsonObject textures = blockModel(id).getAsJsonObject("textures");
            for (String key : textures.keySet()) {
                String value = textures.get(key).getAsString();
                if (value.startsWith("minecraft:block/")
                    && !VanillaResourcePackTextures.blockTextureExists(value)) {
                    missing.add(id + " -> " + key + " = " + value);
                }
            }
        }
        assertEquals(Set.of(), missing,
            "generated form-ore models reference vanilla textures that do not exist "
                + "(a real client renders these as missing/magenta):");
    }

    /**
     * D185: {@code cube_column} hosts carry their own end texture on
     * {@code up}/{@code down}. Asserted on the emitted model JSON, so a provider
     * regression fails here even if the catalog is correct.
     */
    @Test
    void columnHostsCarryTheirEndTextureOnVerticalFaces() {
        assertVanillaPackIsReadable();
        JsonObject basalt = blockModel("form_ore_basalt");
        JsonObject textures = basalt.getAsJsonObject("textures");
        assertEquals("minecraft:block/basalt_side", textures.get("host").getAsString());
        assertEquals("minecraft:block/basalt_top", textures.get("host_end").getAsString());
        assertFalse(textures.toString().contains("\"minecraft:block/basalt\""),
            "bare minecraft:block/basalt must never be referenced again (D185)");

        JsonObject faces = basalt.getAsJsonArray("elements").get(0)
            .getAsJsonObject().getAsJsonObject("faces");
        assertEquals("#host_end",
            faces.getAsJsonObject("up").get("texture").getAsString());
        assertEquals("#host_end",
            faces.getAsJsonObject("down").get("texture").getAsString());
        for (String side : List.of("north", "south", "east", "west")) {
            assertEquals("#host",
                faces.getAsJsonObject(side).get("texture").getAsString(),
                "side face must keep the side texture: " + side);
        }
    }

    /**
     * A {@code cube_all} host keeps exactly one host texture, so its emitted model
     * stays byte-identical to the pre-D185 output (no gratuitous datagen churn).
     */
    @Test
    void cubeAllHostsStillEmitASingleHostTexture() {
        for (String host : List.of(
            "form_ore_andesite", "form_ore_bedrock", "form_ore_nether")) {
            JsonObject textures = blockModel(host).getAsJsonObject("textures");
            assertFalse(textures.has("host_end"),
                host + " is a cube_all host and must not gain an end texture");
        }
    }

    /**
     * The catalog itself is total and every entry is a real vanilla texture. This
     * replaces the old allowlist that merely re-stated the generator's own strings.
     */
    @Test
    void everyCatalogHostTextureResolvesInVanilla() {
        assertVanillaPackIsReadable();
        Set<String> unresolved = new TreeSet<>();
        int inspected = 0;
        for (String id : generatedFormOreBlockModels()) {
            FormOreHostCatalog.HostTextures host = FormOreHostCatalog.hostTextures(id);
            inspected++;
            for (String name : List.of(host.end(), host.side(), host.particle())) {
                if (!VanillaResourcePackTextures.blockTextureExists(name)) {
                    unresolved.add(id + " -> " + name);
                }
            }
        }
        assertEquals(Set.of(), unresolved,
            "catalog host textures that do not exist in the vanilla resource pack:");
        assertTrue(inspected >= 70, "form_ore catalog shrank unexpectedly: " + inspected);
    }

    // ------------------------------------------------------- pre-existing locks

    @Test
    void blockModelsUseHostAwareOrePresentationWithoutIronPlaceholder() throws IOException {
        assertVanillaPackIsReadable();
        for (String id : generatedFormOreBlockModels()) {
            String json = new String(classpathResource(
                "/assets/gt6modern/models/block/" + id + ".json"
            ), StandardCharsets.UTF_8);
            assertTrue(json.contains(FormOreHostCatalog.ORE_MASK_TEXTURE),
                "ore mask lost for " + id);
            assertTrue(json.contains("\"host\""), "host element lost for " + id);
            assertFalse(json.contains("minecraft:block/iron_block"),
                "iron placeholder survived for " + id);
        }
    }

    @Test
    void itemModelsParentToTheirBlockModel() throws IOException {
        for (String id : generatedFormOreBlockModels()) {
            String json = new String(classpathResource(
                "/assets/gt6modern/models/item/" + id + ".json"
            ), StandardCharsets.UTF_8);
            assertTrue(json.contains("gt6modern:block/" + id),
                "item model parent lost for " + id);
        }
    }

    @Test
    void coverageIsMaterial() {
        assertTrue(generatedFormOreBlockModels().size() >= 70,
            "form_ore coverage unexpectedly small");
    }

    private static JsonObject blockModel(String id) {
        try {
            String json = new String(classpathResource(
                "/assets/gt6modern/models/block/" + id + ".json"
            ), StandardCharsets.UTF_8);
            return JsonParser.parseReader(new StringReader(json)).getAsJsonObject();
        } catch (IOException exception) {
            throw new AssertionError("cannot read generated model for " + id, exception);
        }
    }
}
