// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ConveyorCoverCraftingRecipeProviderTest {
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer SERIALIZER = new SourceCraftingRecipe.Serializer();
    record Expected(String meta, String tier, String output, String motor, List<String> conductors,
            String rubber, List<String> pattern, int rubberCount, int motorCount, int conductorCount, int outputCount) {
        @Override public String toString() { return tier + " " + meta; }
    }

    static Stream<Expected> sourceRows() throws IOException {
        try (var input = ConveyorCoverCraftingRecipeProviderTest.class.getResourceAsStream(
                "/org/gt6modern/neoforge/attachment/conveyor-recipes-source.tsv")) {
            assertNotNull(input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(line -> line.split("\t", -1)).map(f -> new Expected(f[0], f[1], f[2], f[3],
                    List.of(f[4].split(",")), f[5], List.of(f[6].split("/")), Integer.parseInt(f[7]),
                    Integer.parseInt(f[8]), Integer.parseInt(f[9]), Integer.parseInt(f[10])))
                .toList().stream();
        }
    }

    @Test void allTenOutputsAndExactConductorAlternativesMatchIndependentSource() throws IOException {
        var rows = sourceRows().toList();
        var recipes = ConveyorCoverCraftingRecipeProvider.recipes();
        assertEquals(10, rows.size());
        assertEquals(rows.stream().map(Expected::meta).collect(Collectors.toSet()), recipes.keySet());
        for (var row : rows) {
            var json = recipes.get(row.meta());
            assertEquals(row.output(), json.getAsJsonObject("result").get("id").getAsString());
            Set<String> actual = new java.util.HashSet<>();
            json.getAsJsonObject("key").getAsJsonObject("C").getAsJsonArray("ingredient")
                .forEach(choice -> actual.add(choice.getAsJsonObject().get("item").getAsString()));
            assertEquals(Set.copyOf(row.conductors()), actual);
        }
    }

    @ParameterizedTest(name = "{0}: real matches, assemble and remaining items")
    @MethodSource("sourceRows")
    void eachTierCraftsFromEverySourceAlternativeWithoutMutatingInputs(Expected row) {
        var recipe = recipe(row);
        assertEquals(row.pattern(), recipe.pattern());
        assertFalse(recipe.mirrored());
        assertEquals("420", recipe.source().get("legacyLines"));
        assertEquals("CR.shaped", recipe.source().get("legacySymbol"));
        assertEquals("src/main/java/gregtech/items/MultiItemTechnological.java", recipe.source().get("legacyPath"));
        for (String conductor : row.conductors()) {
            var grid = grid(row, conductor);
            var before = copies(grid);
            assertEquals(row.rubberCount(), grid.stream().filter(s -> s.has(Gt6DataComponents.MATERIAL_ID.get())).count());
            assertEquals(row.motorCount(), grid.stream().filter(s -> s.is(stack(row.motor()).getItem())).count());
            assertEquals(row.conductorCount(), grid.stream().filter(s -> s.is(stack(conductor).getItem())).count());
            var input = input(grid);
            assertTrue(recipe.matches(input, null));
            var result = recipe.assemble(input, REG);
            assertEquals(row.output(), BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
            assertEquals(row.outputCount(), result.getCount());
            assertEquals(64, result.getMaxStackSize());
            assertTrue(ItemStack.matches(stack(row.output()), result));
            assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
            for (int slot = 0; slot < 9; slot++) assertTrue(ItemStack.matches(before.get(slot), grid.get(slot)));
            result.shrink(1);
            assertEquals(row.outputCount(), recipe.assemble(input, REG).getCount());
        }
    }

    @ParameterizedTest(name = "{0}: missing, wrong-tier, component and conductor rejection")
    @MethodSource("sourceRows")
    void eachTierRejectsWrongInputsThroughActualRecipeConsumer(Expected row) throws IOException {
        var recipe = recipe(row);
        var valid = grid(row, row.conductors().getFirst());
        for (int slot = 0; slot < 9; slot++) {
            var missing = copies(valid); missing.set(slot, ItemStack.EMPTY); rejected(recipe, missing);
            var dirt = copies(valid); dirt.set(slot, new ItemStack(Items.DIRT)); rejected(recipe, dirt);
            if (slot != 3 && slot != 4 && slot != 5) {
                var noMaterial = copies(valid); noMaterial.get(slot).remove(Gt6DataComponents.MATERIAL_ID.get()); rejected(recipe, noMaterial);
                var wrongMaterial = copies(valid); wrongMaterial.get(slot).set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:copper"); rejected(recipe, wrongMaterial);
                var invalidMaterial = copies(valid); invalidMaterial.get(slot).set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:unknown_rubber"); rejected(recipe, invalidMaterial);
            }
        }
        for (var other : sourceRows().toList()) if (!other.motor().equals(row.motor())) {
            for (int slot : List.of(3, 5)) {
                var wrongTier = copies(valid); wrongTier.set(slot, stack(other.motor())); rejected(recipe, wrongTier);
            }
        }
        // Known real bare wires cannot substitute for the six insulated cables, nor cables for Graphene wire.
        for (String wrongId : List.of("gt6modern:transport/electric_wire/28100", "gt6modern:transport/electric_wire/28350",
                "gt6modern:transport/electric_cable/28116", "gt6modern:transport/electric_cable/28366",
                "gt6modern:transport/electric_wire/29800")) {
            if (row.conductors().contains(wrongId)) continue;
            var wrongConductor = copies(valid); wrongConductor.set(4, stack(wrongId)); rejected(recipe, wrongConductor);
        }
        String material = switch (row.tier()) {
            case "ULV" -> "lead"; case "LV" -> "tin"; case "MV" -> "copper";
            case "HV" -> "gold"; case "EV" -> "aluminium"; case "IV" -> "platinum";
            default -> "graphene";
        };
        for (String form : List.of("cable_gt01", "wire_gt01")) {
            ItemStack generic = stack("gt6modern:form_" + form);
            generic.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:" + material);
            var counterfeit = copies(valid); counterfeit.set(4, generic); rejected(recipe, counterfeit);
        }
        var swapped = copies(valid);
        java.util.Collections.swap(swapped, 1, 4);
        rejected(recipe, swapped);
        assertFalse(recipe.matches(CraftingInput.of(2, 2, List.of(valid.get(0), valid.get(3), valid.get(4), valid.get(5))), null));
    }

    @ParameterizedTest(name = "{0}: codec and network preserve real component matching")
    @MethodSource("sourceRows")
    void eachTierCodecAndNetworkRoundTripsTheActualRecipe(Expected row) {
        var original = recipe(row);
        var json = SERIALIZER.codec().codec().encodeStart(REG.createSerializationContext(JsonOps.INSTANCE), original).getOrThrow();
        var decoded = SERIALIZER.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REG);
        try {
            SERIALIZER.streamCodec().encode(buffer, decoded);
            var copy = SERIALIZER.streamCodec().decode(buffer);
            assertEquals(0, buffer.readableBytes());
            assertEquals(original.source(), copy.source());
            assertEquals(row.pattern(), copy.pattern());
            for (String conductor : row.conductors()) {
                var valid = grid(row, conductor);
                assertTrue(copy.matches(input(valid), null));
                assertTrue(ItemStack.matches(stack(row.output()), copy.assemble(input(valid), REG)));
                valid.get(0).remove(Gt6DataComponents.MATERIAL_ID.get());
                rejected(copy, valid);
            }
        } finally { buffer.release(); }
    }

    private static SourceCraftingRecipe recipe(Expected row) {
        JsonObject json = ConveyorCoverCraftingRecipeProvider.recipes().get(row.meta());
        assertNotNull(json);
        return SERIALIZER.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
    }
    private static List<ItemStack> grid(Expected row, String conductor) {
        List<ItemStack> items = new ArrayList<>();
        for (String pattern : row.pattern()) for (char symbol : pattern.toCharArray()) items.add(switch (symbol) {
            case 'R' -> MaterialFormStacks.create(MaterialId.parse(row.rubber()), "plate", 1);
            case 'M' -> stack(row.motor());
            case 'C' -> stack(conductor);
            default -> throw new IllegalStateException();
        });
        return items;
    }
    private static List<ItemStack> copies(List<ItemStack> items) {
        return new ArrayList<>(items.stream().map(ItemStack::copy).toList());
    }
    private static CraftingInput input(List<ItemStack> grid) { return CraftingInput.of(3, 3, grid); }
    private static ItemStack stack(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        assertFalse(stack.isEmpty(), "Unregistered source input/output " + id);
        return stack;
    }
    private static void rejected(SourceCraftingRecipe recipe, List<ItemStack> grid) {
        var input = input(grid);
        assertFalse(recipe.matches(input, null));
        assertTrue(recipe.assemble(input, REG).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
    }
}
