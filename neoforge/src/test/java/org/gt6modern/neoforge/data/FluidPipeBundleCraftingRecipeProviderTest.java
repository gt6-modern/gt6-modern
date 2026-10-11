// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.recipe.SourceShapelessRecipe;
import org.junit.jupiter.api.Test;

/**
 * Verifies the published bounded fluid pipe bundle crafting recipes through the
 * native source crafting serializers, pinned to the independent 40 material table.
 */
class FluidPipeBundleCraftingRecipeProviderTest {
    private static final RegistryAccess REGISTRY_ACCESS =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer SHAPED = new SourceCraftingRecipe.Serializer();
    private static final SourceShapelessRecipe.Serializer SHAPELESS = new SourceShapelessRecipe.Serializer();
    private static final String HASH = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String SOURCE_PATH = "src/main/java/gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java";
    private static final String MEDIUM_VARIANT = "medium";
    private static final String QUADRUPLE_VARIANT = "quadruple";
    private static final String SMALL_VARIANT = "small";
    private static final String NONUPLE_VARIANT = "nonuple";

    /**
     * Independent material/smallID/nonupleID table derived by a separate source
     * auditor, prefix {@code gt6modern:transport/fluid_pipe/}.
     */
    private static final String[][] INDEPENDENT_TABLE = {
        {"wood", "26001", "26006"},
        {"wood_treated", "26021", "26026"},
        {"tin_alloy", "26041", "26046"},
        {"plastic", "26061", "26066"},
        {"ironwood", "26081", "26086"},
        {"copper", "26101", "26106"},
        {"bronze", "26121", "26126"},
        {"steel", "26141", "26146"},
        {"stainless_steel", "26161", "26166"},
        {"titanium", "26181", "26186"},
        {"tungsten", "26201", "26206"},
        {"tungstensteel", "26221", "26226"},
        {"tungsten_carbide", "26241", "26246"},
        {"steel_galvanized", "26261", "26266"},
        {"chromium", "26281", "26286"},
        {"adamantium", "26301", "26306"},
        {"bedrock_hsla_alloy", "26321", "26326"},
        {"aluminium", "26341", "26346"},
        {"hsla_steel", "26361", "26366"},
        {"draconium", "26381", "26386"},
        {"invar", "26401", "26406"},
        {"draconium_awakened", "26421", "26426"},
        {"iridium", "26441", "26446"},
        {"thaumium", "26461", "26466"},
        {"void_metal", "26481", "26486"},
        {"carbon", "26501", "26506"},
        {"rubber", "26521", "26526"},
        {"manasteel", "26541", "26546"},
        {"gaia_spirit", "26561", "26566"},
        {"terrasteel", "26581", "26586"},
        {"infinity", "26601", "26606"},
        {"desh", "26621", "26626"},
        {"tantalum_hafnium_carbide", "26641", "26646"},
        {"netherite", "26661", "26666"},
        {"gold", "26681", "26686"},
        {"hsla_tungsten_alloy", "26701", "26706"},
        {"efrine", "26721", "26726"},
        {"vanadium_steel", "26741", "26746"},
        {"workers_alloy", "26761", "26766"},
        {"palladium", "26781", "26786"}
    };

    private static SourceCraftingRecipe parseShaped(JsonObject json) {
        return SHAPED.codec().codec()
            .parse(REGISTRY_ACCESS.createSerializationContext(JsonOps.INSTANCE), json)
            .getOrThrow();
    }

    private static SourceShapelessRecipe parseShapeless(JsonObject json) {
        return SHAPELESS.codec().codec()
            .parse(REGISTRY_ACCESS.createSerializationContext(JsonOps.INSTANCE), json)
            .getOrThrow();
    }

    private static SourceCraftingRecipe roundTrip(SourceCraftingRecipe recipe) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRY_ACCESS);
        try {
            SHAPED.streamCodec().encode(buffer, recipe);
            return SHAPED.streamCodec().decode(buffer);
        } finally {
            buffer.release();
        }
    }

    private static SourceShapelessRecipe roundTrip(SourceShapelessRecipe recipe) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRY_ACCESS);
        try {
            SHAPELESS.streamCodec().encode(buffer, recipe);
            return SHAPELESS.streamCodec().decode(buffer);
        } finally {
            buffer.release();
        }
    }

    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    private static CraftingInput grid(int width, int height, List<ItemStack> stacks) {
        return CraftingInput.of(width, height, stacks);
    }

    private static List<ItemStack> emptyGrid() {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < 9; i++) stacks.add(ItemStack.EMPTY);
        return stacks;
    }

    private static List<TransportCatalogEntry> quadruples() {
        List<TransportCatalogEntry> result = new ArrayList<>();
        for (TransportCatalogEntry entry : CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE)) {
            if (QUADRUPLE_VARIANT.equals(entry.variant())) result.add(entry);
        }
        return result;
    }

    private static List<TransportCatalogEntry> nonuples() {
        List<TransportCatalogEntry> result = new ArrayList<>();
        for (TransportCatalogEntry entry : CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE)) {
            if (NONUPLE_VARIANT.equals(entry.variant())) result.add(entry);
        }
        return result;
    }

    private static TransportCatalogEntry medium(TransportCatalogEntry quadruple) {
        return CompleteTransportCatalog.loadDefault()
            .find(TransportKind.FLUID_PIPE, quadruple.materialId(), MEDIUM_VARIANT)
            .orElseThrow();
    }

    private static TransportCatalogEntry small(TransportCatalogEntry entry) {
        return CompleteTransportCatalog.loadDefault()
            .find(TransportKind.FLUID_PIPE, entry.materialId(), SMALL_VARIANT)
            .orElseThrow();
    }

    private static TransportCatalogEntry otherQuadruple(TransportCatalogEntry self) {
        for (TransportCatalogEntry entry : quadruples()) {
            if (!entry.materialId().equals(self.materialId())) return entry;
        }
        throw new IllegalStateException("No other material with quadruple fluid pipe");
    }

    private static TransportCatalogEntry otherNonuple(TransportCatalogEntry self) {
        for (TransportCatalogEntry entry : nonuples()) {
            if (!entry.materialId().equals(self.materialId())) return entry;
        }
        throw new IllegalStateException("No other material with nonuple fluid pipe");
    }

    private static TransportCatalogEntry quadrupleFor(TransportCatalogEntry self) {
        return CompleteTransportCatalog.loadDefault()
            .find(TransportKind.FLUID_PIPE, self.materialId(), QUADRUPLE_VARIANT)
            .orElseThrow();
    }

    @Test
    void independentTableEnumeratesExactlyOneHundredSixtyRecipes() {
        Map<String, JsonObject> recipes = FluidPipeBundleCraftingRecipeProvider.recipes();
        assertEquals(40, INDEPENDENT_TABLE.length);
        assertEquals(160, recipes.size());

        List<TransportCatalogEntry> catalogQuads = quadruples();
        List<TransportCatalogEntry> catalogNonuples = nonuples();
        assertEquals(40, catalogQuads.size());
        assertEquals(40, catalogNonuples.size());

        for (String[] row : INDEPENDENT_TABLE) {
            String material = row[0];
            String smallId = "gt6modern:transport/fluid_pipe/" + row[1];
            String nonupleId = "gt6modern:transport/fluid_pipe/" + row[2];

            TransportCatalogEntry small = CompleteTransportCatalog.loadDefault()
                .find(TransportKind.FLUID_PIPE, org.gt6modern.core.material.MaterialId.gt6Modern(material), SMALL_VARIANT)
                .orElseThrow(() -> new IllegalStateException("missing small " + smallId));
            TransportCatalogEntry nonuple = CompleteTransportCatalog.loadDefault()
                .find(TransportKind.FLUID_PIPE, org.gt6modern.core.material.MaterialId.gt6Modern(material), NONUPLE_VARIANT)
                .orElseThrow(() -> new IllegalStateException("missing nonuple " + nonupleId));

            assertEquals(smallId, small.id().toString());
            assertEquals(nonupleId, nonuple.id().toString());

            assertEquals(material, small.materialId().value().path());
            assertEquals(material, nonuple.materialId().value().path());

            assertTrue(recipes.containsKey("quadruple/" + material));
            assertTrue(recipes.containsKey("unpack_quadruple/" + material));
            assertTrue(recipes.containsKey("nonuple/" + material));
            assertTrue(recipes.containsKey("unpack_nonuple/" + material));
        }
    }

    @Test
    void everyRecipeParsesRoundTripsAndChecksMetadata() {
        Map<String, JsonObject> recipes = FluidPipeBundleCraftingRecipeProvider.recipes();
        for (TransportCatalogEntry quad : quadruples()) {
            String material = quad.materialId().value().path();
            TransportCatalogEntry medium = medium(quad);

            JsonObject packJson = recipes.get("quadruple/" + material);
            assertNotNull(packJson);
            SourceCraftingRecipe pack = parseShaped(packJson);
            assertEquals(List.of("PP", "PP"), pack.pattern());
            assertFalse(pack.mirrored());
            assertTrue(ItemStack.isSameItemSameComponents(pack.getResultItem(REGISTRY_ACCESS), stack(quad.id().toString())));
            assertEquals(1, pack.getResultItem(REGISTRY_ACCESS).getCount());
            assertProvenance(packJson, 97, "addFluidPipes");

            SourceCraftingRecipe packed = roundTrip(pack);
            assertEquals(pack.source(), packed.source());
            assertEquals(List.of("PP", "PP"), packed.pattern());
            assertFalse(packed.mirrored());
            assertTrue(ItemStack.isSameItemSameComponents(packed.getResultItem(REGISTRY_ACCESS), pack.getResultItem(REGISTRY_ACCESS)));
            assertEquals(1, packed.getResultItem(REGISTRY_ACCESS).getCount());

            JsonObject unpackJson = recipes.get("unpack_quadruple/" + material);
            assertNotNull(unpackJson);
            SourceShapelessRecipe unpack = parseShapeless(unpackJson);
            assertEquals(1, unpack.ingredients().size());
            assertTrue(ItemStack.isSameItemSameComponents(unpack.getResultItem(REGISTRY_ACCESS), stack(medium.id().toString())));
            assertEquals(4, unpack.getResultItem(REGISTRY_ACCESS).getCount());
            assertProvenance(unpackJson, 100, "CR.shapeless");

            SourceShapelessRecipe unpacked = roundTrip(unpack);
            assertEquals(unpack.source(), unpacked.source());
            assertEquals(1, unpacked.ingredients().size());
            assertTrue(ItemStack.isSameItemSameComponents(unpacked.getResultItem(REGISTRY_ACCESS), unpack.getResultItem(REGISTRY_ACCESS)));
            assertEquals(4, unpacked.getResultItem(REGISTRY_ACCESS).getCount());
        }
        for (TransportCatalogEntry nonuple : nonuples()) {
            String material = nonuple.materialId().value().path();
            TransportCatalogEntry small = small(nonuple);

            JsonObject packJson = recipes.get("nonuple/" + material);
            assertNotNull(packJson);
            SourceCraftingRecipe pack = parseShaped(packJson);
            assertEquals(List.of("PPP", "PPP", "PPP"), pack.pattern());
            assertFalse(pack.mirrored());
            assertTrue(ItemStack.isSameItemSameComponents(pack.getResultItem(REGISTRY_ACCESS), stack(nonuple.id().toString())));
            assertEquals(1, pack.getResultItem(REGISTRY_ACCESS).getCount());
            assertProvenance(packJson, 98, "addFluidPipes");

            SourceCraftingRecipe packed = roundTrip(pack);
            assertEquals(pack.source(), packed.source());
            assertEquals(List.of("PPP", "PPP", "PPP"), packed.pattern());
            assertFalse(packed.mirrored());
            assertTrue(ItemStack.isSameItemSameComponents(packed.getResultItem(REGISTRY_ACCESS), pack.getResultItem(REGISTRY_ACCESS)));
            assertEquals(1, packed.getResultItem(REGISTRY_ACCESS).getCount());

            JsonObject unpackJson = recipes.get("unpack_nonuple/" + material);
            assertNotNull(unpackJson);
            SourceShapelessRecipe unpack = parseShapeless(unpackJson);
            assertEquals(1, unpack.ingredients().size());
            assertTrue(ItemStack.isSameItemSameComponents(unpack.getResultItem(REGISTRY_ACCESS), stack(small.id().toString())));
            assertEquals(9, unpack.getResultItem(REGISTRY_ACCESS).getCount());
            assertProvenance(unpackJson, 101, "CR.shapeless");

            SourceShapelessRecipe unpacked = roundTrip(unpack);
            assertEquals(unpack.source(), unpacked.source());
            assertEquals(1, unpacked.ingredients().size());
            assertTrue(ItemStack.isSameItemSameComponents(unpacked.getResultItem(REGISTRY_ACCESS), unpack.getResultItem(REGISTRY_ACCESS)));
            assertEquals(9, unpacked.getResultItem(REGISTRY_ACCESS).getCount());
        }
    }

    private static void assertProvenance(JsonObject json, int line, String symbol) {
        JsonObject source = json.getAsJsonObject("source");
        assertNotNull(source);
        assertEquals(4, source.size());
        assertEquals(SOURCE_PATH, source.get("legacyPath").getAsString());
        assertEquals(String.valueOf(line), source.get("legacyLines").getAsString());
        assertEquals(symbol, source.get("legacySymbol").getAsString());
        assertEquals("source/" + SOURCE_PATH + "#L" + line + "#" + symbol + "@" + HASH,
            source.get("sourceEntryKey").getAsString());
    }

    @Test
    void packMatchesAndRejects() {
        for (TransportCatalogEntry quad : quadruples()) {
            String material = quad.materialId().value().path();
            SourceCraftingRecipe recipe = parseShaped(FluidPipeBundleCraftingRecipeProvider.recipes().get("quadruple/" + material));
            ItemStack mediumStack = stack(medium(quad).id().toString());
            ItemStack quadStack = stack(quad.id().toString());

            List<ItemStack> slots = emptyGrid();
            for (int i : new int[]{4, 5, 7, 8}) slots.set(i, mediumStack.copy());
            CraftingInput match = grid(3, 3, slots);
            assertTrue(recipe.matches(match, null));
            ItemStack out = recipe.assemble(match, REGISTRY_ACCESS);
            assertTrue(ItemStack.isSameItemSameComponents(out, quadStack));
            assertEquals(1, out.getCount());
            for (ItemStack remainder : recipe.getRemainingItems(match)) assertTrue(remainder.isEmpty());
            for (int i : new int[]{4, 5, 7, 8}) assertEquals(1, slots.get(i).getCount());
            for (int i : new int[]{0, 1, 2, 3, 6}) assertEquals(0, slots.get(i).getCount());

            CraftingInput twoByTwo = grid(2, 2, List.of(mediumStack.copy(), mediumStack.copy(), mediumStack.copy(), mediumStack.copy()));
            assertTrue(recipe.matches(twoByTwo, null));

            TransportCatalogEntry otherQuad = otherQuadruple(quad);
            List<ItemStack> mixedSlots = emptyGrid();
            for (int i : new int[]{4, 5, 7, 8}) mixedSlots.set(i, mediumStack.copy());
            mixedSlots.set(8, stack(medium(otherQuad).id().toString()));
            assertFalse(recipe.matches(grid(3, 3, mixedSlots), null));

            List<ItemStack> smallSlots = emptyGrid();
            for (int i : new int[]{4, 5, 7, 8}) smallSlots.set(i, stack(small(quad).id().toString()));
            assertFalse(recipe.matches(grid(3, 3, smallSlots), null));

            List<ItemStack> missingSlots = emptyGrid();
            for (int i : new int[]{4, 5, 7}) missingSlots.set(i, mediumStack.copy());
            assertFalse(recipe.matches(grid(3, 3, missingSlots), null));

            List<ItemStack> extraSlots = emptyGrid();
            for (int i : new int[]{4, 5, 7, 8}) extraSlots.set(i, mediumStack.copy());
            extraSlots.set(0, mediumStack.copy());
            assertFalse(recipe.matches(grid(3, 3, extraSlots), null));
        }
    }

    @Test
    void unpackMatchesAndRejects() {
        for (TransportCatalogEntry quad : quadruples()) {
            String material = quad.materialId().value().path();
            SourceShapelessRecipe recipe = parseShapeless(FluidPipeBundleCraftingRecipeProvider.recipes().get("unpack_quadruple/" + material));
            ItemStack quadStack = stack(quad.id().toString());
            ItemStack mediumStack = stack(medium(quad).id().toString());
            TransportCatalogEntry otherQuad = otherQuadruple(quad);

            for (int slot = 0; slot < 9; slot++) {
                List<ItemStack> slots = emptyGrid();
                slots.set(slot, quadStack.copy());
                CraftingInput match = grid(3, 3, slots);
                assertTrue(recipe.matches(match, null));
                ItemStack out = recipe.assemble(match, REGISTRY_ACCESS);
                assertTrue(ItemStack.isSameItemSameComponents(out, mediumStack));
                assertEquals(4, out.getCount());
                for (ItemStack remainder : recipe.getRemainingItems(match)) assertTrue(remainder.isEmpty());
                assertEquals(1, slots.get(slot).getCount());
            }

            List<ItemStack> wrongSlots = emptyGrid();
            wrongSlots.set(0, stack(otherQuad.id().toString()));
            assertFalse(recipe.matches(grid(3, 3, wrongSlots), null));

            List<ItemStack> mediumSlots = emptyGrid();
            mediumSlots.set(0, mediumStack.copy());
            assertFalse(recipe.matches(grid(3, 3, mediumSlots), null));

            List<ItemStack> smallSlots = emptyGrid();
            smallSlots.set(0, stack(small(quad).id().toString()));
            assertFalse(recipe.matches(grid(3, 3, smallSlots), null));

            List<ItemStack> twoSlots = emptyGrid();
            twoSlots.set(0, quadStack.copy());
            twoSlots.set(1, quadStack.copy());
            assertFalse(recipe.matches(grid(3, 3, twoSlots), null));
        }
    }

    @Test
    void nonuplePackMatchesAndRejects() {
        for (TransportCatalogEntry nonuple : nonuples()) {
            String material = nonuple.materialId().value().path();
            SourceCraftingRecipe recipe = parseShaped(FluidPipeBundleCraftingRecipeProvider.recipes().get("nonuple/" + material));
            ItemStack smallStack = stack(small(nonuple).id().toString());
            ItemStack nonupleStack = stack(nonuple.id().toString());

            List<ItemStack> slots = new ArrayList<>();
            for (int i = 0; i < 9; i++) slots.add(smallStack.copy());
            CraftingInput match = grid(3, 3, slots);
            assertTrue(recipe.matches(match, null));
            ItemStack out = recipe.assemble(match, REGISTRY_ACCESS);
            assertTrue(ItemStack.isSameItemSameComponents(out, nonupleStack));
            assertEquals(1, out.getCount());
            for (ItemStack remainder : recipe.getRemainingItems(match)) assertTrue(remainder.isEmpty());
            for (int i = 0; i < 9; i++) assertEquals(1, slots.get(i).getCount());

            TransportCatalogEntry otherNon = otherNonuple(nonuple);
            List<ItemStack> mixedSlots = new ArrayList<>();
            for (int i = 0; i < 9; i++) mixedSlots.add(smallStack.copy());
            mixedSlots.set(8, stack(small(otherNon).id().toString()));
            assertFalse(recipe.matches(grid(3, 3, mixedSlots), null));

            List<ItemStack> mediumSlots = new ArrayList<>();
            TransportCatalogEntry sameMedium = medium(nonuple);
            for (int i = 0; i < 9; i++) mediumSlots.add(stack(sameMedium.id().toString()));
            assertFalse(recipe.matches(grid(3, 3, mediumSlots), null));

            List<ItemStack> missingSlots = new ArrayList<>();
            for (int i = 0; i < 9; i++) missingSlots.add(smallStack.copy());
            missingSlots.set(8, ItemStack.EMPTY);
            assertFalse(recipe.matches(grid(3, 3, missingSlots), null));

            List<ItemStack> twoByTwo = new ArrayList<>();
            for (int i = 0; i < 4; i++) twoByTwo.add(smallStack.copy());
            assertFalse(recipe.matches(grid(2, 2, twoByTwo), null));
        }
    }

    @Test
    void nonupleUnpackMatchesAndRejects() {
        for (TransportCatalogEntry nonuple : nonuples()) {
            String material = nonuple.materialId().value().path();
            SourceShapelessRecipe recipe = parseShapeless(FluidPipeBundleCraftingRecipeProvider.recipes().get("unpack_nonuple/" + material));
            ItemStack nonupleStack = stack(nonuple.id().toString());
            ItemStack smallStack = stack(small(nonuple).id().toString());
            TransportCatalogEntry otherNon = otherNonuple(nonuple);

            for (int slot = 0; slot < 9; slot++) {
                List<ItemStack> slots = emptyGrid();
                slots.set(slot, nonupleStack.copy());
                CraftingInput match = grid(3, 3, slots);
                assertTrue(recipe.matches(match, null));
                ItemStack out = recipe.assemble(match, REGISTRY_ACCESS);
                assertTrue(ItemStack.isSameItemSameComponents(out, smallStack));
                assertEquals(9, out.getCount());
                for (ItemStack remainder : recipe.getRemainingItems(match)) assertTrue(remainder.isEmpty());
                assertEquals(1, slots.get(slot).getCount());
            }

            List<ItemStack> wrongSlots = emptyGrid();
            wrongSlots.set(0, stack(otherNon.id().toString()));
            assertFalse(recipe.matches(grid(3, 3, wrongSlots), null));

            List<ItemStack> quadSlots = emptyGrid();
            quadSlots.set(0, stack(quadrupleFor(nonuple).id().toString()));
            assertFalse(recipe.matches(grid(3, 3, quadSlots), null));

            List<ItemStack> smallSlots = emptyGrid();
            smallSlots.set(0, smallStack.copy());
            assertFalse(recipe.matches(grid(3, 3, smallSlots), null));

            List<ItemStack> twoSlots = emptyGrid();
            twoSlots.set(0, nonupleStack.copy());
            twoSlots.set(1, nonupleStack.copy());
            assertFalse(recipe.matches(grid(3, 3, twoSlots), null));
        }
    }
}
