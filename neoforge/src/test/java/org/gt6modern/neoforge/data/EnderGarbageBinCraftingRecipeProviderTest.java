// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EnderGarbageBinCraftingRecipeProviderTest {
    private static final String DATA_PATH = "data/gt6modern/recipe/ender_garbage_bin/32709.json";
    private static final String OUTPUT = "gt6modern:machine/storage_item/32709";
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer SERIALIZER = new SourceCraftingRecipe.Serializer();

    @Test
    void generatesOnlyBinRecipeWithExactShapeAndProvenance(@TempDir Path directory) throws Exception {
        new EnderGarbageBinCraftingRecipeProvider(new PackOutput(directory)).run(CachedOutput.NO_CACHE).join();
        try (var files = Files.walk(directory)) {
            // Compare Path objects, not their text: Path.of("data/...") and relativize()
            // resolve the separator for the platform, so this stays exact on Windows
            // without rewriting '\', which is a legal filename character on POSIX.
            assertEquals(List.of(Path.of(DATA_PATH)), files.filter(Files::isRegularFile)
                .map(directory::relativize).toList());
        }
        JsonObject json = JsonParser.parseString(Files.readString(directory.resolve(DATA_PATH))).getAsJsonObject();
        assertEquals(EnderGarbageBinCraftingRecipeProvider.recipeJson(), json);
        assertEquals("gt6modern:source_crafting", json.get("type").getAsString());
        SourceCraftingRecipe recipe = parse(json);
        assertEquals(List.of("OOO", "OXO", "PPP"), recipe.pattern());
        assertFalse(recipe.mirrored());
        assertEquals(Set.of("O", "P", "X"), recipe.key().keySet());
        assertEquals(5L, recipe.pattern().stream().flatMapToInt(String::chars).filter(c -> c == 'O').count());
        assertEquals(3L, recipe.pattern().stream().flatMapToInt(String::chars).filter(c -> c == 'P').count());
        assertEquals(1L, recipe.pattern().stream().flatMapToInt(String::chars).filter(c -> c == 'X').count());
        assertEquals(OUTPUT, BuiltInRegistries.ITEM.getKey(recipe.result().getItem()).toString());
        assertEquals(1, recipe.result().getCount());
        assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java"
            + "#L2232#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1",
            recipe.source().get("sourceEntryKey"));
        assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", recipe.source().get("legacyPath"));
        assertEquals("2232", recipe.source().get("legacyLines"));
        assertEquals("aRegistry.add", recipe.source().get("legacySymbol"));
    }

    @Test
    void publishedRecipeMatchesProvider() throws Exception {
        try (var input = getClass().getResourceAsStream("/" + DATA_PATH)) {
            assertNotNull(input, "the Bin recipe must ship in the normal data pack");
            assertEquals(EnderGarbageBinCraftingRecipeProvider.recipeJson(),
                JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)));
        }
    }

    @Test
    void ironAlternativesAreOnlyRealSourceGroupPlates() {
        // ANY.java L119, independently resolved from the pinned declaration's eleven members.
        Set<MaterialId> sourceIron = new TreeSet<>();
        for (String symbol : List.of("MT.Fe", "MT.WroughtIron", "MT.IronCast", "MT.IronCompressed",
                "MT.PigIron", "MT.MeteoricIron", "MT.Meteorite", "MT.Enori", "MT.Steel",
                "MT.Knightmetal", "MT.MeteoricSteel")) {
            sourceIron.add(MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id());
        }
        assertEquals(sourceIron, new TreeSet<>(RuleMaterialProfiles.members("Iron").stream()
            .map(profile -> profile.materialId()).toList()));
        Set<String> expected = new TreeSet<>();
        for (MaterialId material : sourceIron) {
            if (CompleteContentCatalog.loadDefault().supports(material, "plate")) expected.add(material.toString());
        }
        assertFalse(expected.isEmpty());
        JsonObject keys = EnderGarbageBinCraftingRecipeProvider.recipeJson().getAsJsonObject("key");
        Set<String> actual = new TreeSet<>();
        var alternatives = keys.getAsJsonObject("P").getAsJsonArray("ingredient");
        for (var alternative : alternatives) {
            JsonObject plate = alternative.getAsJsonObject();
            assertEquals("neoforge:components", plate.get("type").getAsString());
            assertEquals("gt6modern:form_plate", plate.get("items").getAsString());
            assertTrue(actual.add(plate.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
        }
        assertEquals(expected, actual);
        JsonObject obsidian = keys.getAsJsonObject("O").getAsJsonObject("ingredient");
        assertEquals("neoforge:components", obsidian.get("type").getAsString());
        assertEquals("gt6modern:form_plate", obsidian.get("items").getAsString());
        assertEquals("gt6modern:obsidian", obsidian.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        JsonObject eye = keys.getAsJsonObject("X").getAsJsonObject("ingredient");
        assertEquals(Set.of("item"), eye.keySet());
        assertEquals("minecraft:ender_eye", eye.get("item").getAsString());
    }

    @Test
    void everyRealIronFamilyPlateCraftsOneBinWithoutRemainders() {
        SourceCraftingRecipe recipe = parse(EnderGarbageBinCraftingRecipeProvider.recipeJson());
        for (var profile : RuleMaterialProfiles.members("Iron")) {
            if (!CompleteContentCatalog.loadDefault().supports(profile.materialId(), "plate")) continue;
            CraftingInput input = input(profile.materialId());
            assertTrue(recipe.matches(input, null), "source Iron plate " + profile.materialId());
            ItemStack output = recipe.assemble(input, REGISTRIES);
            assertEquals(OUTPUT, BuiltInRegistries.ITEM.getKey(output.getItem()).toString());
            assertEquals(1, output.getCount());
            for (ItemStack remainder : recipe.getRemainingItems(input)) assertTrue(remainder.isEmpty());
        }
        assertFalse(recipe.canCraftInDimensions(2, 2));
        assertTrue(recipe.canCraftInDimensions(3, 3));
    }

    @Test
    void rejectsPearlWrongMaterialsWrongFormsMissingComponentsAndEveryMissingSlot() {
        SourceCraftingRecipe recipe = parse(EnderGarbageBinCraftingRecipeProvider.recipeJson());
        assertRejects(recipe, 4, new ItemStack(Items.ENDER_PEARL));
        assertRejects(recipe, 0, new ItemStack(Items.OBSIDIAN));
        assertRejects(recipe, 0, form("obsidian", "dust"));
        assertRejects(recipe, 0, form("iron", "plate"));
        assertRejects(recipe, 6, form("copper", "plate"));
        assertRejects(recipe, 6, new ItemStack(Items.IRON_INGOT));
        ItemStack noMaterial = form("obsidian", "plate");
        noMaterial.remove(Gt6DataComponents.MATERIAL_ID.get());
        assertRejects(recipe, 0, noMaterial);
        ItemStack fakeEyeGem = form("diamantine", "gem");
        fakeEyeGem.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:ender_eye");
        assertRejects(recipe, 4, fakeEyeGem);
        assertThrows(IllegalArgumentException.class,
            () -> MaterialFormStacks.create(MaterialId.gt6Modern("ender_eye"), "gem", 1));
        for (int slot = 0; slot < 9; slot++) assertRejects(recipe, slot, ItemStack.EMPTY);
    }

    @Test
    void networkRecipeKeepsComponentAndVanillaEyeBindings() {
        SourceCraftingRecipe recipe = parse(EnderGarbageBinCraftingRecipeProvider.recipeJson());
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
        try {
            SERIALIZER.streamCodec().encode(buffer, recipe);
            SourceCraftingRecipe decoded = SERIALIZER.streamCodec().decode(buffer);
            assertEquals(recipe.pattern(), decoded.pattern());
            assertEquals(recipe.source(), decoded.source());
            assertTrue(decoded.matches(input(MaterialId.gt6Modern("iron")), null));
            assertRejects(decoded, 4, new ItemStack(Items.ENDER_PEARL));
            assertRejects(decoded, 6, form("copper", "plate"));
        } finally {
            buffer.release();
        }
    }

    private static SourceCraftingRecipe parse(JsonObject json) {
        return SERIALIZER.codec().codec().parse(REGISTRIES.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
    }

    private static ItemStack form(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }

    private static CraftingInput input(MaterialId iron) {
        List<ItemStack> slots = new ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            slots.add(slot == 4 ? new ItemStack(Items.ENDER_EYE)
                : MaterialFormStacks.create(slot < 6 ? MaterialId.gt6Modern("obsidian") : iron, "plate", 1));
        }
        return CraftingInput.of(3, 3, slots);
    }

    private static void assertRejects(SourceCraftingRecipe recipe, int slot, ItemStack replacement) {
        CraftingInput valid = input(MaterialId.gt6Modern("iron"));
        List<ItemStack> slots = new ArrayList<>();
        for (int i = 0; i < 9; i++) slots.add(i == slot ? replacement : valid.getItem(i));
        CraftingInput invalid = CraftingInput.of(3, 3, slots);
        assertFalse(recipe.matches(invalid, null), "invalid ingredient in slot " + slot + ": " + replacement);
        assertTrue(recipe.assemble(invalid, REGISTRIES).isEmpty());
    }
}
