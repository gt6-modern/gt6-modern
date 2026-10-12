// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.filter.FilterProfile;
import org.gt6modern.core.machine.filter.FilterState;
import org.junit.jupiter.api.Test;

class FilterStateCodecTest {
    private static final HolderLookup.Provider REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test
    void allFourProfilesRoundTripConfigurationAndEveryLegalFacingPair() {
        for (FilterProfile profile : FilterProfile.values()) {
            FilterRuntime source = configured(profile);
            for (Direction front : Direction.values()) {
                for (Direction second : Direction.values()) {
                    source.setFront(front);
                    source.setSecond(second);
                    CompoundTag saved = source.save(REGISTRIES);
                    assertEquals(FilterStateCodec.SCHEMA_VERSION, saved.getInt("schema"));
                    assertEquals(profile.legacyId(), saved.getInt("profile"));
                    FilterRuntime restored = runtime(profile);
                    restored.load(saved, REGISTRIES);
                    assertEquals(saved, restored.save(REGISTRIES), profile + " " + front + "/" + second);
                    assertEquals(source.state().rules(), restored.state().rules());
                    assertEquals(source.state().prefix(), restored.state().prefix());
                    assertTrue(restored.state().inverted());
                    assertEquals(front, restored.front());
                    assertEquals(second, restored.second());
                }
            }
        }
    }

    @Test
    void ghostCountsAreNormalizedWithoutConsumingSamplesAndAllThreeModesSurviveReload() {
        FilterRuntime source = runtime(FilterProfile.ITEMS);
        ItemStack held = namedSword(37);
        ItemStack before = held.copy();
        assertTrue(source.setItemRule(0, held));
        assertTrue(source.setItemRule(1, held));
        assertTrue(source.relaxRule(1));
        assertTrue(source.setItemRule(2, held));
        assertTrue(source.relaxRule(2));
        assertTrue(source.relaxRule(2));
        assertEquals(37, held.getCount());
        assertTrue(ItemStack.isSameItemSameComponents(before, held));
        assertEquals(FilterState.Mode.EXACT, source.state().rule(0).mode());
        assertEquals(FilterState.Mode.RELAXED, source.state().rule(1).mode());
        assertEquals(FilterState.Mode.WILDCARD, source.state().rule(2).mode());
        assertEquals(1, source.sample(0).getCount());
        assertTrue(ItemStack.isSameItemSameComponents(held, source.sample(0)));
        ItemStack leaked = source.sample(0);
        leaked.set(DataComponents.CUSTOM_NAME, Component.literal("mutated returned sample"));
        leaked.setCount(12);
        assertEquals(1, source.sample(0).getCount());
        assertTrue(ItemStack.isSameItemSameComponents(before, source.sample(0)));
        held.set(DataComponents.CUSTOM_NAME, Component.literal("changed cursor"));
        held.setDamageValue(9);
        FilterRuntime restored = runtime(FilterProfile.ITEMS);
        restored.load(source.save(REGISTRIES), REGISTRIES);
        for (int slot = 0; slot < 3; slot++) {
            assertEquals(source.state().rule(slot), restored.state().rule(slot));
            assertEquals(1, restored.sample(slot).getCount());
            assertEquals(7, restored.sample(slot).getDamageValue());
            assertTrue(ItemStack.isSameItemSameComponents(before, restored.sample(slot)));
        }
        ItemStack countOne = before.copyWithCount(1);
        ItemStack count64 = before.copyWithCount(64);
        assertEquals(FilterItemIdentities.of(countOne, REGISTRIES), FilterItemIdentities.of(count64, REGISTRIES));
        assertTrue(restored.state().rule(0).matches(FilterItemIdentities.of(count64, REGISTRIES).orElseThrow()));
    }

    @Test
    void malformedWorldPayloadsAreRejectedWithoutPartiallyApplyingAnyState() {
        FilterRuntime incoming = configured(FilterProfile.BOTH);
        incoming.setFront(Direction.UP);
        incoming.setSecond(Direction.DOWN);
        CompoundTag valid = incoming.save(REGISTRIES);
        List<Mutation> corruptions = List.of(
            new Mutation("missing schema", tag -> tag.remove("schema")),
            new Mutation("unknown schema", tag -> tag.putInt("schema", 99)),
            new Mutation("schema wrong numeric type", tag -> tag.putLong("schema", 1)),
            new Mutation("profile wrong numeric type", tag -> tag.putByte("profile", (byte) 0)),
            new Mutation("wrong profile", tag -> tag.putInt("profile", FilterProfile.ITEMS.legacyId())),
            new Mutation("inversion wrong type", tag -> tag.putString("inverted", "true")),
            new Mutation("missing inversion", tag -> tag.remove("inverted")),
            new Mutation("prefix wrong type", tag -> tag.putInt("prefix", 0)),
            new Mutation("slot profile has prefix", tag -> tag.putString("prefix", "ingot")),
            new Mutation("missing front", tag -> tag.remove("front")),
            new Mutation("missing second", tag -> tag.remove("second")),
            new Mutation("direction wrong type", tag -> tag.putInt("front", 1)),
            new Mutation("unknown direction", tag -> tag.putString("second", "diagonal")),
            new Mutation("missing rules", tag -> tag.remove("rules")),
            new Mutation("rules wrong type", tag -> tag.putString("rules", "empty")),
            new Mutation("rules wrong element type", tag -> {
                ListTag list = new ListTag(); list.add(StringTag.valueOf("not a rule")); tag.put("rules", list);
            }),
            new Mutation("missing slot", tag -> firstRule(tag).remove("slot")),
            new Mutation("slot wrong type", tag -> firstRule(tag).putString("slot", "0")),
            new Mutation("negative slot", tag -> firstRule(tag).putInt("slot", -1)),
            new Mutation("slot above bound", tag -> firstRule(tag).putInt("slot", 54)),
            new Mutation("missing mode", tag -> firstRule(tag).remove("mode")),
            new Mutation("mode wrong type", tag -> firstRule(tag).putInt("mode", 1)),
            new Mutation("unknown mode", tag -> firstRule(tag).putString("mode", "GUESS")),
            new Mutation("empty mode in occupied entry", tag -> firstRule(tag).putString("mode", "EMPTY")),
            new Mutation("item missing", tag -> firstRule(tag).remove("item")),
            new Mutation("item wrong type", tag -> firstRule(tag).putString("item", "minecraft:stone")),
            new Mutation("unknown item", tag -> firstRule(tag).getCompound("item").putString("id", "gt6modern:no_such_filter_sample")),
            new Mutation("air item", tag -> firstRule(tag).getCompound("item").putString("id", "minecraft:air")),
            new Mutation("empty item count", tag -> firstRule(tag).getCompound("item").putInt("count", 0)),
            new Mutation("non-ghost item count", tag -> firstRule(tag).getCompound("item").putInt("count", 2)),
            new Mutation("item count wrong type", tag -> firstRule(tag).getCompound("item").putString("count", "1")),
            new Mutation("item components wrong type", tag -> firstRule(tag).getCompound("item").putString("components", "invalid")),
            new Mutation("invalid component", tag -> firstRule(tag).getCompound("item")
                .getCompound("components").putString("minecraft:damage", "not a number")),
            new Mutation("both item and fluid fields", tag -> firstRule(tag).putString("fluid", "minecraft:water")),
            new Mutation("unknown fluid", tag -> lastRule(tag).putString("fluid", "gt6modern:no_such_fluid")),
            new Mutation("empty fluid identity", tag -> lastRule(tag).putString("fluid", "minecraft:empty")),
            new Mutation("fluid wrong type", tag -> lastRule(tag).putInt("fluid", 1)),
            new Mutation("duplicate slot after valid rule", tag -> rules(tag).add(firstRule(tag).copy())),
            new Mutation("oversized rules", tag -> {
                ListTag list = rules(tag);
                while (list.size() <= FilterState.SLOT_COUNT) list.add(firstRule(tag).copy());
            })
        );
        FilterRuntime live = runtime(FilterProfile.BOTH);
        live.setItemRule(17, new ItemStack(Items.DIRT, 4));
        live.setFluidRule(23, new FluidStack(Fluids.LAVA, 300));
        live.setFront(Direction.EAST);
        live.setSecond(Direction.EAST);
        CompoundTag before = live.save(REGISTRIES);
        for (Mutation corruption : corruptions) {
            CompoundTag invalid = valid.copy();
            corruption.apply().accept(invalid);
            assertThrows(IllegalArgumentException.class, () -> live.load(invalid, REGISTRIES), corruption.name());
            assertEquals(before, live.save(REGISTRIES), corruption.name() + " must leave live state unchanged");
        }
    }

    @Test
    void absentItemCountUsesTheVanillaCountOneDefault() {
        CompoundTag saved = configured(FilterProfile.ITEMS).save(REGISTRIES);
        firstRule(saved).getCompound("item").remove("count");
        FilterRuntime restored = runtime(FilterProfile.ITEMS);
        restored.load(saved, REGISTRIES);
        assertEquals(1, restored.sample(0).getCount());
    }

    @Test
    void ordinaryCompoundCustomDataKeepsNumericListsWithoutMutatingInput() {
        CompoundTag custom = new CompoundTag();
        ListTag numbers = new ListTag();
        numbers.add(net.minecraft.nbt.IntTag.valueOf(1));
        custom.put("values", numbers);
        ItemStack sample = new ItemStack(Items.STONE);
        sample.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(custom));
        FilterRuntime source = runtime(FilterProfile.ITEMS);
        source.setItemRule(0, sample);
        CompoundTag saved = source.save(REGISTRIES);
        CompoundTag components = firstRule(saved).getCompound("item").getCompound("components");
        assertTrue(components.contains("minecraft:custom_data", Tag.TAG_STRING));
        components.put("minecraft:custom_data", custom.copy());
        CompoundTag before = saved.copy();
        FilterRuntime restored = runtime(FilterProfile.ITEMS);
        restored.load(saved, REGISTRIES);
        assertEquals(custom, restored.sample(0).get(DataComponents.CUSTOM_DATA).copyTag());
        assertTrue(ItemStack.isSameItemSameComponents(sample, restored.sample(0)));
        assertEquals(before, saved);
    }

    @Test
    void wrongMediumAndPrefixSlotPayloadAreRejectedByStagedProfileValidation() {
        CompoundTag item = configured(FilterProfile.ITEMS).save(REGISTRIES);
        item.putInt("profile", FilterProfile.FLUIDS.legacyId());
        FilterRuntime fluids = configured(FilterProfile.FLUIDS);
        assertAtomicRejection(fluids, item);
        CompoundTag fluid = configured(FilterProfile.FLUIDS).save(REGISTRIES);
        fluid.putInt("profile", FilterProfile.ITEMS.legacyId());
        FilterRuntime items = configured(FilterProfile.ITEMS);
        assertAtomicRejection(items, fluid);
        CompoundTag illegalPrefixRules = configured(FilterProfile.ITEMS).save(REGISTRIES);
        illegalPrefixRules.putInt("profile", FilterProfile.PREFIX.legacyId());
        illegalPrefixRules.putString("prefix", "ingot");
        FilterRuntime prefix = configured(FilterProfile.PREFIX);
        assertAtomicRejection(prefix, illegalPrefixRules);
        CompoundTag unknownPrefix = prefix.save(REGISTRIES);
        unknownPrefix.putString("prefix", "no_such_registered_prefix");
        assertAtomicRejection(prefix, unknownPrefix);
    }

    @Test
    void portableCodecOmitsFacingsAndKeepsPlacementFacingsWhenApplied() {
        for (FilterProfile profile : FilterProfile.values()) {
            FilterRuntime source = configured(profile);
            source.setFront(Direction.UP);
            source.setSecond(Direction.UP);
            CompoundTag saved = FilterStateCodec.save(source, REGISTRIES, false);
            assertFalse(saved.contains("front"));
            assertFalse(saved.contains("second"));
            FilterRuntime placed = runtime(profile);
            placed.setFront(Direction.DOWN);
            placed.setSecond(Direction.WEST);
            placed.loadConfiguration(saved, REGISTRIES);
            assertEquals(Direction.DOWN, placed.front());
            assertEquals(Direction.WEST, placed.second());
            assertEquals(saved, FilterStateCodec.save(placed, REGISTRIES, false));
            CompoundTag withFacing = saved.copy();
            withFacing.putString("front", "north");
            CompoundTag before = placed.save(REGISTRIES);
            assertThrows(IllegalArgumentException.class, () -> placed.loadConfiguration(withFacing, REGISTRIES));
            assertEquals(before, placed.save(REGISTRIES));
            assertThrows(IllegalArgumentException.class, () -> placed.load(saved, REGISTRIES));
            assertEquals(before, placed.save(REGISTRIES));
        }
    }

    @Test
    void snapshotCopiesGhostSamplesAndRuleListsBeforeTheCallerCanChangeThem() {
        List<FilterState.Rule> rules = new ArrayList<>(java.util.Collections.nCopies(54, FilterState.Rule.empty()));
        List<ItemStack> samples = new ArrayList<>(java.util.Collections.nCopies(54, ItemStack.EMPTY));
        ItemStack sample = namedSword(1);
        samples.set(0, sample);
        rules.set(0, FilterState.Rule.item(FilterItemIdentities.of(sample, REGISTRIES).orElseThrow()));
        var snapshot = new FilterStateCodec.Snapshot(false, "", rules, samples, Direction.UP, Direction.UP);
        sample.setDamageValue(99);
        samples.set(0, ItemStack.EMPTY);
        rules.set(0, FilterState.Rule.empty());
        assertEquals(7, snapshot.samples().getFirst().getDamageValue());
        assertEquals(FilterState.Mode.EXACT, snapshot.rules().getFirst().mode());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.rules().clear());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.samples().clear());
    }

    private static FilterRuntime configured(FilterProfile profile) {
        FilterRuntime runtime = runtime(profile);
        if (profile.prefix()) {
            assertTrue(FilterPrefixResolver.validPrefix("ingot"));
            runtime.state().setPrefix("ingot");
        } else {
            if (profile.inventory()) runtime.setItemRule(0, namedSword(19));
            if (profile.fluid()) runtime.setFluidRule(53, new FluidStack(Fluids.WATER, 750));
        }
        runtime.toggleInverted();
        return runtime;
    }

    private static ItemStack namedSword(int count) {
        ItemStack sample = new ItemStack(Items.IRON_SWORD, count);
        sample.setDamageValue(7);
        sample.set(DataComponents.CUSTOM_NAME, Component.literal("Filter sample"));
        return sample;
    }

    private static FilterRuntime runtime(FilterProfile profile) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(profile.legacyId()).stream()
            .filter(candidate -> FilterProfile.of(candidate) == profile).findFirst().orElseThrow();
        MachineBlockEntity host = new MachineBlockEntity(BlockEntityType.FURNACE, BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), entry);
        assertNotNull(host.filter(), "real host constructor must install the Filter runtime");
        return host.filter();
    }

    private static ListTag rules(CompoundTag tag) { return tag.getList("rules", Tag.TAG_COMPOUND); }
    private static CompoundTag firstRule(CompoundTag tag) { return rules(tag).getCompound(0); }
    private static CompoundTag lastRule(CompoundTag tag) { return rules(tag).getCompound(rules(tag).size() - 1); }
    private static void assertAtomicRejection(FilterRuntime live, CompoundTag invalid) {
        CompoundTag before = live.save(REGISTRIES);
        assertThrows(IllegalArgumentException.class, () -> live.load(invalid, REGISTRIES));
        assertEquals(before, live.save(REGISTRIES));
    }
    private record Mutation(String name, Consumer<CompoundTag> apply) { }
}
