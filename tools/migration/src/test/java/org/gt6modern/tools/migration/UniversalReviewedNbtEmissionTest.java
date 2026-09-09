// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UniversalReviewedNbtEmissionTest {
    private static final String RESOURCE =
        "neoforge/src/generated/resources/data/gt6modern/gt6modern/universal_recipes/f08/nbt_codec_fixture.json";
    @TempDir Path root;
    @Test void resourceEmitterPreservesExplicitWholeCompoundConstraint() {
        var resource=JsonParser.parseString(generated().get(RESOURCE)).getAsJsonObject();
        var selector=resource.getAsJsonArray("item_inputs").get(0).getAsJsonObject().getAsJsonObject("selector");
        assertTrue(selector.has("legacy_nbt"));
        assertEquals(JsonParser.parseString("{\"x\":1}"),selector.get("legacy_nbt"));
    }
    @Test void resourceEmitterUsesTheRuntimeDefaultFieldPolicy() {
        String emitted=generated().get(RESOURCE);
        assertTrue(emitted.startsWith("{\n"));
        var resource=JsonParser.parseString(emitted).getAsJsonObject();
        assertEquals(0,resource.get("selector").getAsInt());
        assertFalse(resource.getAsJsonArray("item_inputs").get(0).getAsJsonObject()
            .has("return_container"));

        var row=fixture();
        row.getAsJsonArray("itemInputs").get(0).getAsJsonObject()
            .addProperty("returnContainer",true);
        var retained=JsonParser.parseString(UniversalReviewedRecipes.generate(List.of(row)).get(RESOURCE))
            .getAsJsonObject();
        assertTrue(retained.getAsJsonArray("item_inputs").get(0).getAsJsonObject()
            .get("return_container").getAsBoolean());
    }
    @Test void emittedJavaActuallyConstructsTheSameLegacyConstraint() throws Exception {
        var file=root.resolve("GeneratedReviewedUniversalRecipes.java");
        Files.writeString(file,generated().get(
            "core/src/main/java/org/gt6modern/core/recipe/generated/GeneratedReviewedUniversalRecipes.java"));
        var classes=Files.createDirectories(root.resolve("classes"));
        URL core=org.gt6modern.core.recipe.UniversalProcessingRecipe.class.getProtectionDomain().getCodeSource().getLocation();
        assertEquals(0,javax.tools.ToolProvider.getSystemJavaCompiler().run(null,null,null,
            "-classpath",Path.of(core.toURI()).toString(),"-d",classes.toString(),file.toString()));
        // Isolate emitted class from the checked-in generated class, without sharing its application classloader.
        try(var loader=new URLClassLoader(new URL[]{classes.toUri().toURL(),core},null)) {
            var type=loader.loadClass("org.gt6modern.core.recipe.generated.GeneratedReviewedUniversalRecipes");
            var recipe=((List<?>)type.getMethod("all").invoke(null)).getFirst();
            var ingredient=((List<?>)recipe.getClass().getMethod("itemInputs").invoke(recipe)).getFirst();
            var selector=ingredient.getClass().getMethod("selector").invoke(ingredient);
            assertEquals(Optional.of("{\"x\":1}"),selector.getClass().getMethod("legacyNbt").invoke(selector));
        }
    }
    @Test void integralDecimalAndExponentChanceValuesEmitCompilableIntegerLiterals() throws Exception {
        URL core=org.gt6modern.core.recipe.UniversalProcessingRecipe.class.getProtectionDomain().getCodeSource().getLocation();
        for(String chance:List.of("10000.0","1e4")) {
            var row=JsonParser.parseString("""
                {"modernId":"gt6modern:f08/chance_codec_fixture","sourceEntryKey":"codec-fixture","legacyProvenance":{},
                 "recipeMap":"gt6modern:mortar","itemInputs":[{"count":1,"selector":{"kind":"item","id":"minecraft:stone"}}],
                 "outputs":[{"item":"minecraft:apple","count":1}],"durationTicks":16,
                 "energyType":"gt6modern:kinetic_push","energyUnitsPerTick":16}
                """).getAsJsonObject();
            row.add("outputChances",JsonParser.parseString("["+chance+"]"));
            assertEquals(10000,row.getAsJsonArray("outputChances").get(0).getAsBigDecimal().intValueExact());
            var file=root.resolve("GeneratedReviewedUniversalRecipes.java");
            Files.writeString(file,UniversalReviewedRecipes.generate(List.of(row)).get(
                "core/src/main/java/org/gt6modern/core/recipe/generated/GeneratedReviewedUniversalRecipes.java"));
            var classes=Files.createDirectories(root.resolve("chance-classes"));
            assertEquals(0,javax.tools.ToolProvider.getSystemJavaCompiler().run(null,null,null,
                "-classpath",Path.of(core.toURI()).toString(),"-d",classes.toString(),file.toString()),chance);
        }
    }
    private static Map<String,String> generated() {
        return UniversalReviewedRecipes.generate(List.of(fixture()));
    }
    private static com.google.gson.JsonObject fixture() {
        // Deliberate serialization-shape fixture, not a claimed reviewed/pinned source recipe.
        // Real source-key validation is independently covered by UniversalReviewedGenerationTest.
        return JsonParser.parseString("""
            {"modernId":"gt6modern:f08/nbt_codec_fixture","sourceEntryKey":"codec-fixture","legacyProvenance":{},
             "recipeMap":"gt6modern:mortar","itemInputs":[{"count":1,"returnContainer":false,"selector":{
                "kind":"item","id":"minecraft:stone","legacyNbt":{"x":1}}}],
             "outputs":[{"item":"minecraft:apple","count":1}],"durationTicks":16,
             "energyType":"gt6modern:kinetic_push","energyUnitsPerTick":16}
            """).getAsJsonObject();
    }
}
