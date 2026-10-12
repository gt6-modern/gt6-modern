// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.filter.FilterProfile;
import org.gt6modern.core.machine.filter.FilterState;
import org.gt6modern.neoforge.recipe.SourceShapelessRecipe;
import org.junit.jupiter.api.Test;

class FilterPortableTest {
    private static final HolderLookup.Provider REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test
    void everyProfileCarriesOnlyConfigurationAndInversionAndPreservesNewPlacementFacings() {
        for (FilterProfile profile : FilterProfile.values()) {
            FilterRuntime source = configured(profile);
            source.setFront(Direction.UP);
            source.setSecond(Direction.UP);
            Item expected = item(source.host().entry());
            ItemStack drop = FilterPortable.decorateDrops(List.of(new ItemStack(expected)), expected, source, REGISTRIES).getFirst();
            CompoundTag envelope = drop.get(DataComponents.CUSTOM_DATA).copyTag().getCompound(FilterPortable.ROOT_KEY);
            assertEquals(1, envelope.getInt("schema"));
            assertEquals(source.host().entry().id().toString(), envelope.getString("machine_id"));
            assertEquals(1, drop.getCount());
            CompoundTag configuration = FilterPortable.read(drop, expected, source.host().entry(), REGISTRIES).orElseThrow();
            assertTrue(configuration.getBoolean("inverted"));
            assertFalse(configuration.contains("front"));
            assertFalse(configuration.contains("second"));
            assertEquals(FilterStateCodec.save(source, REGISTRIES, false), configuration);
            FilterRuntime placed = runtime(profile);
            placed.setFront(Direction.DOWN);
            placed.setSecond(Direction.SOUTH);
            placed.loadConfiguration(configuration, REGISTRIES);
            assertEquals(Direction.DOWN, placed.front());
            assertEquals(Direction.SOUTH, placed.second());
            assertEquals(source.state().rules(), placed.state().rules());
            assertEquals(source.state().prefix(), placed.state().prefix());
            assertTrue(placed.state().inverted());
            assertEquals(configuration, FilterStateCodec.save(placed, REGISTRIES, false));
        }
    }

    @Test
    void decorateCopiesEveryDropAndDecoratesOnlyOneEligibleHost() {
        FilterRuntime runtime = configured(FilterProfile.BOTH);
        Item expected = item(runtime.host().entry());
        ItemStack other = new ItemStack(Items.STONE, 8);
        ItemStack plural = new ItemStack(expected, 4);
        ItemStack eligible = new ItemStack(expected);
        eligible.set(DataComponents.CUSTOM_NAME, Component.literal("Keep this name"));
        CompoundTag custom = new CompoundTag();
        custom.putString("unrelated", "keep");
        eligible.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        ItemStack originalEligible = eligible.copy();
        ItemStack later = new ItemStack(expected);
        List<ItemStack> input = List.of(other, plural, eligible, later);
        CompoundTag before = runtime.save(REGISTRIES);
        List<ItemStack> result = FilterPortable.decorateDrops(input, expected, runtime, REGISTRIES);
        assertEquals(input.size(), result.size());
        assertEquals(14, result.stream().mapToInt(ItemStack::getCount).sum());
        assertNotSame(other, result.get(0));
        assertTrue(ItemStack.isSameItemSameComponents(other, result.get(0)));
        assertEquals(other.getCount(), result.get(0).getCount());
        assertNotSame(plural, result.get(1));
        assertTrue(ItemStack.isSameItemSameComponents(plural, result.get(1)));
        assertEquals(plural.getCount(), result.get(1).getCount());
        assertNotSame(later, result.get(3));
        assertTrue(ItemStack.isSameItemSameComponents(later, result.get(3)));
        assertEquals(later.getCount(), result.get(3).getCount());
        assertNotSame(eligible, result.get(2));
        assertEquals(1, result.get(2).getCount());
        assertEquals("keep", result.get(2).get(DataComponents.CUSTOM_DATA).copyTag().getString("unrelated"));
        assertEquals(eligible.get(DataComponents.CUSTOM_NAME), result.get(2).get(DataComponents.CUSTOM_NAME));
        assertTrue(ItemStack.isSameItemSameComponents(originalEligible, eligible));
        assertEquals(1, eligible.getCount());
        assertFalse(eligible.get(DataComponents.CUSTOM_DATA).copyTag().contains(FilterPortable.ROOT_KEY));
        assertFalse(later.has(DataComponents.CUSTOM_DATA));
        assertEquals(before, runtime.save(REGISTRIES));
        assertThrows(UnsupportedOperationException.class, () -> result.add(new ItemStack(expected)));
        assertTrue(FilterPortable.decorateDrops(List.of(), expected, runtime, REGISTRIES).isEmpty());
        List<ItemStack> ineligible = List.of(other, plural);
        List<ItemStack> untouched = FilterPortable.decorateDrops(ineligible, expected, runtime, REGISTRIES);
        assertEquals(ineligible.size(), untouched.size());
        assertNotSame(other, untouched.get(0));
        assertTrue(ItemStack.isSameItemSameComponents(other, untouched.get(0)));
        assertEquals(other.getCount(), untouched.get(0).getCount());
        assertNotSame(plural, untouched.get(1));
        assertTrue(ItemStack.isSameItemSameComponents(plural, untouched.get(1)));
        assertEquals(plural.getCount(), untouched.get(1).getCount());
    }

    @Test
    void plainHostHasNoPortablePayloadAndReadReturnsAnIndependentCopy() {
        FilterRuntime source = configured(FilterProfile.ITEMS);
        Item expected = item(source.host().entry());
        assertTrue(FilterPortable.read(new ItemStack(expected), expected, source.host().entry(), REGISTRIES).isEmpty());
        ItemStack drop = decorated(source);
        CompoundTag storedBefore = drop.get(DataComponents.CUSTOM_DATA).copyTag();
        CompoundTag configuration = FilterPortable.read(drop, expected, source.host().entry(), REGISTRIES).orElseThrow();
        configuration.putBoolean("inverted", false);
        configuration.remove("rules");
        assertEquals(storedBefore, drop.get(DataComponents.CUSTOM_DATA).copyTag());
        assertTrue(FilterPortable.read(drop, expected, source.host().entry(), REGISTRIES).orElseThrow().getBoolean("inverted"));
    }

    @Test
    void portableIdentityMustMatchBothThePhysicalItemAndExactMachineEntry() {
        FilterRuntime source = configured(FilterProfile.ITEMS);
        Item expected = item(source.host().entry());
        ItemStack drop = decorated(source);
        assertThrows(IllegalArgumentException.class,
            () -> FilterPortable.read(ItemStack.EMPTY, expected, source.host().entry(), REGISTRIES));
        ItemStack wrongItem = new ItemStack(Items.STONE);
        wrongItem.set(DataComponents.CUSTOM_DATA, drop.get(DataComponents.CUSTOM_DATA));
        assertThrows(IllegalArgumentException.class,
            () -> FilterPortable.read(wrongItem, expected, source.host().entry(), REGISTRIES));
        FilterRuntime otherProfile = runtime(FilterProfile.BOTH);
        ItemStack transferred = new ItemStack(item(otherProfile.host().entry()));
        transferred.set(DataComponents.CUSTOM_DATA, drop.get(DataComponents.CUSTOM_DATA));
        assertThrows(IllegalArgumentException.class, () -> FilterPortable.read(transferred,
            transferred.getItem(), otherProfile.host().entry(), REGISTRIES));
        MachineCatalogEntry ordinaryExtender = MachineCatalog.loadDefault().getByLegacyId(30000).getFirst();
        assertThrows(IllegalArgumentException.class,
            () -> FilterPortable.read(drop, expected, ordinaryExtender, REGISTRIES));
        assertEquals(1, wrongItem.getCount());
        assertEquals(1, transferred.getCount());
        assertEquals(1, drop.getCount());
    }

    @Test
    void rejectsMalformedEnvelopeAndStoredWorldFacingsWithoutChangingTheStack() {
        FilterRuntime source = configured(FilterProfile.BOTH);
        ItemStack valid = decorated(source);
        List<Mutation> corruptions = List.of(
            new Mutation("wrong root type", tag -> tag.putString(FilterPortable.ROOT_KEY, "wrong")),
            new Mutation("missing schema", tag -> envelope(tag).remove("schema")),
            new Mutation("unknown schema", tag -> envelope(tag).putInt("schema", 2)),
            new Mutation("schema wrong type", tag -> envelope(tag).putString("schema", "1")),
            new Mutation("missing machine id", tag -> envelope(tag).remove("machine_id")),
            new Mutation("machine id wrong type", tag -> envelope(tag).putInt("machine_id", 30258)),
            new Mutation("wrong machine id", tag -> envelope(tag).putString("machine_id", "gt6modern:machine/storage_item/30256")),
            new Mutation("missing configuration", tag -> envelope(tag).remove("configuration")),
            new Mutation("configuration wrong type", tag -> envelope(tag).putString("configuration", "empty")),
            new Mutation("invalid inner schema", tag -> configuration(tag).putInt("schema", 5)),
            new Mutation("wrong inner profile", tag -> configuration(tag).putInt("profile", 30256)),
            new Mutation("stored front", tag -> configuration(tag).putString("front", "up")),
            new Mutation("stored second", tag -> configuration(tag).putString("second", "west"))
        );
        for (Mutation mutation : corruptions) {
            ItemStack corrupted = valid.copy();
            CompoundTag custom = corrupted.get(DataComponents.CUSTOM_DATA).copyTag();
            mutation.apply().accept(custom);
            corrupted.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
            ItemStack before = corrupted.copy();
            assertThrows(IllegalArgumentException.class, () -> FilterPortable.read(corrupted,
                corrupted.getItem(), source.host().entry(), REGISTRIES), mutation.name());
            assertTrue(ItemStack.isSameItemSameComponents(before, corrupted), mutation.name());
            assertEquals(before.getCount(), corrupted.getCount(), mutation.name());
        }
    }

    @Test
    void clearingRuntimeResetsConfigurationAndInversionWithoutChangingFacingsOrOldDrops() {
        for (FilterProfile profile : FilterProfile.values()) {
            FilterRuntime source = configured(profile);
            source.setFront(Direction.UP);
            source.setSecond(Direction.WEST);
            ItemStack oldDrop = decorated(source);
            CompoundTag oldPayload = oldDrop.get(DataComponents.CUSTOM_DATA).copyTag();
            assertTrue(source.clear());
            assertFalse(source.clear());
            assertFalse(source.state().inverted());
            assertEquals("", source.state().prefix());
            assertTrue(source.state().rules().stream().allMatch(rule -> rule.mode() == FilterState.Mode.EMPTY));
            assertEquals(Direction.UP, source.front());
            assertEquals(Direction.WEST, source.second());
            ItemStack resetDrop = decorated(source);
            CompoundTag reset = FilterPortable.read(resetDrop, resetDrop.getItem(), source.host().entry(), REGISTRIES).orElseThrow();
            assertFalse(reset.getBoolean("inverted"));
            assertEquals(0, reset.getList("rules", net.minecraft.nbt.Tag.TAG_COMPOUND).size());
            assertEquals(oldPayload, oldDrop.get(DataComponents.CUSTOM_DATA).copyTag());
        }
    }

    @Test
    void actualSourceResetRecipesReturnFreshHostsWithoutInheritedConfiguration() throws Exception {
        Map<FilterProfile, String> names = Map.of(FilterProfile.ITEMS, "items", FilterProfile.FLUIDS, "fluids",
            FilterProfile.BOTH, "items_fluids", FilterProfile.PREFIX, "prefix");
        for (FilterProfile profile : FilterProfile.values()) {
            FilterRuntime source = configured(profile);
            ItemStack dirty = decorated(source);
            dirty.set(DataComponents.CUSTOM_NAME, Component.literal("Discard on crafting reset"));
            ItemStack before = dirty.copy();
            String resource = "/data/gt6modern/recipe/b04/filter_blocks/reset_" + names.get(profile) + ".json";
            SourceShapelessRecipe recipe;
            try (var stream = FilterPortableTest.class.getResourceAsStream(resource)) {
                assertNotNull(stream, "actual generated reset recipe must be packaged: " + resource);
                try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                    recipe = new SourceShapelessRecipe.Serializer().codec().codec()
                        .parse(REGISTRIES.createSerializationContext(JsonOps.INSTANCE), JsonParser.parseReader(reader)).getOrThrow();
                }
            }
            CraftingInput input = CraftingInput.of(1, 1, List.of(dirty));
            assertTrue(recipe.matches(input, null), resource);
            ItemStack clean = recipe.assemble(input, REGISTRIES);
            assertEquals(dirty.getItem(), clean.getItem());
            assertEquals(1, clean.getCount());
            assertFalse(clean.has(DataComponents.CUSTOM_NAME));
            assertTrue(FilterPortable.read(clean, clean.getItem(), source.host().entry(), REGISTRIES).isEmpty());
            assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
            assertTrue(ItemStack.isSameItemSameComponents(before, dirty));
            assertEquals(before.getCount(), dirty.getCount());
            clean.setCount(0);
            assertEquals(1, recipe.assemble(input, REGISTRIES).getCount(), "each crafting preview returns a fresh result");
        }
    }

    private static FilterRuntime configured(FilterProfile profile) {
        FilterRuntime source = runtime(profile);
        if (profile.prefix()) source.state().setPrefix("ingot");
        else {
            if (profile.inventory()) source.setItemRule(0, new ItemStack(Items.IRON_INGOT, 32));
            if (profile.fluid()) source.setFluidRule(53, new FluidStack(Fluids.WATER, 1_000));
        }
        source.toggleInverted();
        return source;
    }

    private static FilterRuntime runtime(FilterProfile profile) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(profile.legacyId()).stream()
            .filter(candidate -> FilterProfile.of(candidate) == profile).findFirst().orElseThrow();
        MachineBlockEntity host = new MachineBlockEntity(BlockEntityType.FURNACE, BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), entry);
        assertNotNull(host.filter());
        return host.filter();
    }

    private static Item item(MachineCatalogEntry entry) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(entry.id().toString()));
        assertNotEquals(Items.AIR, item, "portable tests require the actual registered machine item");
        return item;
    }
    private static ItemStack decorated(FilterRuntime runtime) {
        Item item = item(runtime.host().entry());
        return FilterPortable.decorateDrops(List.of(new ItemStack(item)), item, runtime, REGISTRIES).getFirst();
    }
    private static CompoundTag envelope(CompoundTag custom) { return custom.getCompound(FilterPortable.ROOT_KEY); }
    private static CompoundTag configuration(CompoundTag custom) { return envelope(custom).getCompound("configuration"); }
    private record Mutation(String name, Consumer<CompoundTag> apply) { }
}
