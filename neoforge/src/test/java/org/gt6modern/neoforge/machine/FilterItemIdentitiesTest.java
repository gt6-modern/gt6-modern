// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.filter.FilterProfile;
import org.gt6modern.core.bee.BumbleGenes;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.machine.filter.FilterState.ItemIdentity;
import org.gt6modern.core.machine.filter.FilterState.Mode;
import org.gt6modern.core.machine.filter.FilterState.Rule;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.item.bumble.BumbleGeneData;
import org.gt6modern.neoforge.registration.Gt6BumbleItems;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class FilterItemIdentitiesTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void retrieverMetadataOnlyReusesCarrierVariantWithoutOptionalSerialization() {
        ItemStack first = new ItemStack(Items.DIAMOND);
        first.set(DataComponents.CUSTOM_NAME, Component.literal("first"));
        ItemStack second = new ItemStack(Items.DIAMOND);
        second.set(DataComponents.CUSTOM_NAME, Component.literal("second"));
        var full = FilterItemIdentities.of(first, REGISTRIES).orElseThrow();
        var metadata = FilterItemIdentities.metadataOnly(first, REGISTRIES).orElseThrow();
        assertEquals(full.carrier(), metadata.carrier()); assertEquals(full.variant(), metadata.variant());
        assertTrue(metadata.optionalData().isEmpty());
        assertEquals(metadata, FilterItemIdentities.metadataOnly(second, REGISTRIES).orElseThrow());
        assertNotEquals(full, FilterItemIdentities.of(second, REGISTRIES).orElseThrow());
        ItemStack damaged = new ItemStack(Items.IRON_SWORD);
        var undamaged = FilterItemIdentities.metadataOnly(damaged, REGISTRIES).orElseThrow();
        damaged.setDamageValue(1);
        assertNotEquals(undamaged.variant(), FilterItemIdentities.metadataOnly(damaged, REGISTRIES).orElseThrow().variant());
    }

    @Test void plainStackStartsRelaxedAndCountNeverParticipates() {
        ItemStack stone = new ItemStack(Items.STONE, 64);
        ItemIdentity identity = identity(stone);
        assertTrue(identity.optionalData().isEmpty());
        assertEquals(Mode.RELAXED, Rule.item(identity).mode());
        assertEquals(identity, identity(stone.copyWithCount(1)));
        assertTrue(FilterItemIdentities.of(ItemStack.EMPTY, REGISTRIES).isEmpty());
    }

    @Test void materialMetadataSurvivesRelaxationAndWildcardIsLimitedToActualContainer() {
        ItemStack copper = form("copper", "plate_curved");
        ItemStack tin = form("tin", "plate_curved");
        copper.set(DataComponents.CUSTOM_NAME, Component.literal("copper only"));
        Rule exact = Rule.item(identity(copper));
        assertEquals(Mode.EXACT, exact.mode());
        assertFalse(exact.matches(identity(form("copper", "plate_curved"))));
        Rule relaxed = exact.relaxed();
        assertTrue(relaxed.matches(identity(form("copper", "plate_curved"))));
        assertFalse(relaxed.matches(identity(tin)));
        assertTrue(relaxed.relaxed().matches(identity(tin)));
        assertFalse(relaxed.relaxed().matches(identity(form("copper", "plate"))));
        assertEquals("gt6modern:form_plate_curved", identity(copper).carrier());
    }

    @Test void completeFormsBeyondStarterAndBlockFormsKeepTheirMaterialAndCanonicalAliases() {
        for (String form : List.of("casing_machine", "tool_head_raw_pickaxe", "block_plate")) {
            ItemStack copper = form("copper", form);
            ItemStack osmium = form("osmium_elemental", form);
            assertFalse(Rule.item(identity(copper)).matches(identity(osmium)), form);
            assertTrue(Rule.item(identity(copper)).relaxed().matches(identity(osmium)), form);
        }
        ItemStack canonical = form("osmium_elemental", "plate_curved");
        ItemStack runtimeAlias = canonical.copy();
        runtimeAlias.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:osmium");
        assertEquals(identity(canonical), identity(runtimeAlias));
    }

    @Test void invalidGenericMaterialFailsClosedAndForgedComponentDoesNotCreateMaterialIdentity() {
        ItemStack generic = form("copper", "plate_curved");
        generic.remove(Gt6DataComponents.MATERIAL_ID.get());
        assertTrue(FilterItemIdentities.of(generic, REGISTRIES).isEmpty());
        generic.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:not_registered");
        assertTrue(FilterItemIdentities.of(generic, REGISTRIES).isEmpty());
        generic.set(Gt6DataComponents.MATERIAL_ID.get(), "malformed material");
        assertTrue(FilterItemIdentities.of(generic, REGISTRIES).isEmpty());
        ItemStack stick = new ItemStack(Items.STICK);
        stick.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:copper");
        assertEquals("minecraft:stick", identity(stick).carrier());
        assertTrue(identity(stick).optionalData().containsKey("gt6modern:material_id"));
        assertTrue(Rule.item(identity(stick)).relaxed().matches(identity(new ItemStack(Items.STICK))));
    }

    @Test void sixMultiItemCarriersRemainDistinctButWildcardSpansEachReviewedMetadataFamily() {
        ItemIdentity previous = null;
        for (String family : List.of("MultiItemTechnological", "MultiItemRandomTools", "MultiItemCans",
                "MultiItemFood", "MultiItemBottles", "MultiItemBooks")) {
            var entries = CompleteContentCatalog.loadDefault().standaloneItems().stream()
                .filter(entry -> entry.legacyIdentity().startsWith(family + ":")).limit(2).toList();
            assertEquals(2, entries.size());
            ItemIdentity first = identity(item("gt6modern:" + entries.get(0).registryPath()));
            ItemIdentity second = identity(item("gt6modern:" + entries.get(1).registryPath()));
            assertFalse(Rule.item(first).matches(second));
            assertTrue(Rule.item(first).relaxed().matches(second));
            if (previous != null) assertFalse(Rule.item(first).relaxed().matches(previous));
            previous = first;
        }
    }

    @Test void toolsShareProvenCarrierWhileMaterialWearAndEnergyAreOptional() {
        ItemStack wrench = item("gt6modern:standalone_tool_wrench");
        wrench.set(Gt6DataComponents.TOOL_STATE.get(), tool("copper", 2, 0));
        ItemStack changed = wrench.copy();
        changed.set(Gt6DataComponents.TOOL_STATE.get(), tool("tin", 7, 0));
        Rule exact = Rule.item(identity(wrench));
        assertEquals("gregtech:gt.metatool.01", identity(wrench).carrier());
        assertFalse(exact.matches(identity(changed)));
        assertTrue(exact.relaxed().matches(identity(changed)));
        ItemStack screwdriver = item("gt6modern:standalone_tool_screwdriver");
        screwdriver.set(Gt6DataComponents.TOOL_STATE.get(), tool("copper", 2, 0));
        assertFalse(exact.relaxed().matches(identity(screwdriver)));
        assertTrue(exact.relaxed().relaxed().matches(identity(screwdriver)));
        ItemStack electric = item("gt6modern:standalone_tool_wrench_lv");
        electric.set(Gt6DataComponents.TOOL_STATE.get(), tool("copper", 2, 100));
        ItemStack spent = electric.copy();
        spent.set(Gt6DataComponents.TOOL_STATE.get(), tool("copper", 2, 99));
        assertFalse(Rule.item(identity(electric)).matches(identity(spent)));
        assertTrue(Rule.item(identity(electric)).relaxed().matches(identity(spent)));
    }

    @Test void ordinaryVanillaDamageRemainsMetadataAfterOptionalRelaxation() {
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.setDamageValue(17);
        pick.set(DataComponents.CUSTOM_NAME, Component.literal("mine"));
        ItemStack sameDamage = new ItemStack(Items.IRON_PICKAXE);
        sameDamage.setDamageValue(17);
        ItemStack otherDamage = sameDamage.copy();
        otherDamage.setDamageValue(18);
        Rule relaxed = Rule.item(identity(pick)).relaxed();
        assertTrue(relaxed.matches(identity(sameDamage)));
        assertFalse(relaxed.matches(identity(otherDamage)));
        assertTrue(relaxed.relaxed().matches(identity(otherDamage)));
        assertFalse(identity(pick).optionalData().containsKey("minecraft:damage"));
    }

    @Test void selectorEffectiveDefaultAndExplicitConfigurationAreMetadata() {
        ItemStack zero = new ItemStack(Gt6Items.SELECTOR_TAG.get());
        ItemStack explicitZero = zero.copy();
        explicitZero.set(Gt6DataComponents.SELECTOR_CONFIGURATION.get(), 0);
        assertEquals(identity(zero), identity(explicitZero));
        ItemStack seven = zero.copy();
        seven.set(Gt6DataComponents.SELECTOR_CONFIGURATION.get(), 7);
        seven.set(DataComponents.CUSTOM_NAME, Component.literal("selector"));
        Rule exact = Rule.item(identity(seven));
        assertFalse(exact.relaxed().matches(identity(zero)));
        assertTrue(exact.relaxed().relaxed().matches(identity(zero)));
        assertFalse(identity(seven).optionalData().containsKey("gt6modern:selector_configuration"));
        seven.set(Gt6DataComponents.SELECTOR_CONFIGURATION.get(), 25);
        assertTrue(FilterItemIdentities.of(seven, REGISTRIES).isEmpty());
    }

    @Test void bumbleCasteValidatedSpeciesAndScanAreMetadataButGenesAreOptional() {
        ItemStack drone = new ItemStack(Gt6BumbleItems.DRONE.get());
        drone.set(Gt6DataComponents.BUMBLE_SPECIES.get(), 10100);
        ItemStack named = drone.copy();
        named.set(Gt6DataComponents.BUMBLE_GENES.get(), new BumbleGeneData(new BumbleGenes(
            0.35F, 0.65F, 285, 315, 2, 500, 1000, 1200, true, false, true, false, true, false)));
        Rule exact = Rule.item(identity(named));
        assertFalse(exact.matches(identity(drone)));
        assertTrue(exact.relaxed().matches(identity(drone)));
        ItemStack scanned = drone.copy();
        scanned.set(Gt6DataComponents.BUMBLE_SCANNED.get(), true);
        ItemStack princess = new ItemStack(Gt6BumbleItems.PRINCESS.get());
        princess.set(Gt6DataComponents.BUMBLE_SPECIES.get(), 10100);
        ItemStack otherSpecies = drone.copy();
        otherSpecies.set(Gt6DataComponents.BUMBLE_SPECIES.get(), 100);
        for (ItemStack other : List.of(scanned, princess, otherSpecies)) {
            assertFalse(exact.relaxed().matches(identity(other)));
            assertTrue(exact.relaxed().relaxed().matches(identity(other)));
        }
        drone.set(Gt6DataComponents.BUMBLE_SPECIES.get(), -1);
        assertTrue(FilterItemIdentities.of(drone, REGISTRIES).isEmpty());
        assertTrue(FilterItemIdentities.of(new ItemStack(Gt6BumbleItems.DRONE.get()), REGISTRIES).isEmpty());
    }

    @Test void actualMachinesPortableSubclassesAndPipesShareOnlyTheProvenWildcardCarrier() {
        ItemIdentity filter = identity(item("gt6modern:machine/storage_item/30256"));
        for (String id : List.of("gt6modern:machine/fluid_tank/32611",
                "gt6modern:transport/item_pipe/25102", "gt6modern:transport/fluid_pipe/26262")) {
            ItemIdentity other = identity(item(id));
            assertEquals("gregtech:gt.multitileentity", other.carrier());
            assertFalse(Rule.item(filter).matches(other));
            assertTrue(Rule.item(filter).relaxed().matches(other));
        }
        ItemIdentity first = identity(item("gt6modern:machine/nuclear_reactor/9300-734"));
        ItemIdentity second = identity(item("gt6modern:machine/nuclear_reactor/9300-736"));
        assertNotEquals(first.variant(), second.variant(), "Duplicate source numbers must not alias catalog entries");
        assertFalse(Rule.item(first).matches(second));
    }

    @Test void optionalPatchPreservesRemovalsAndCanonicalNestedDataWithoutMutatingTheSample() {
        ItemStack first = new ItemStack(Items.STONE, 31);
        CompoundTag a = new CompoundTag();
        a.putInt("z", 2); a.putString("a", "one");
        first.set(DataComponents.CUSTOM_DATA, CustomData.of(a));
        first.remove(DataComponents.MAX_STACK_SIZE);
        ItemStack second = new ItemStack(Items.STONE);
        CompoundTag b = new CompoundTag();
        b.putString("a", "one"); b.putInt("z", 2);
        second.set(DataComponents.CUSTOM_DATA, CustomData.of(b));
        second.remove(DataComponents.MAX_STACK_SIZE);
        ItemStack before = first.copy();
        ItemIdentity identity = identity(first);
        assertEquals(identity, identity(second));
        assertTrue(identity.optionalData().containsKey("!minecraft:max_stack_size"));
        second.set(DataComponents.MAX_STACK_SIZE, 64);
        assertFalse(Rule.item(identity).matches(identity(second)));
        assertTrue(Rule.item(identity).relaxed().matches(identity(second)));
        assertTrue(ItemStack.isSameItemSameComponents(before, first));
        assertEquals(31, first.getCount());
        assertThrows(UnsupportedOperationException.class, () -> identity.optionalData().put("x", "y"));
    }

    @Test void sameNumericValueWithDifferentNbtTypesCannotMatchExactRules() {
        assertExactTypeSeparation(List.of(ByteTag.valueOf((byte) 1), ShortTag.valueOf((short) 1),
            IntTag.valueOf(1), LongTag.valueOf(1), FloatTag.valueOf(1), DoubleTag.valueOf(1)));
    }

    @Test void equalArrayContentsAndListContentsKeepDistinctNbtTypes() {
        assertExactTypeSeparation(List.of(new ByteArrayTag(new byte[]{1}), new IntArrayTag(new int[]{1}),
            new LongArrayTag(new long[]{1}), listOf(ByteTag.valueOf((byte) 1)),
            listOf(IntTag.valueOf(1)), listOf(LongTag.valueOf(1))));
    }

    @Test void nestedCompoundKeyOrderIsCanonicalButListOrderStillParticipates() {
        CompoundTag firstInner = new CompoundTag();
        firstInner.putByte("Aa", (byte) 1);
        firstInner.putIntArray("BB", new int[]{2, 3});
        CompoundTag secondInner = new CompoundTag();
        // Aa and BB collide as Java string hashes, so this also exercises differing map iteration order.
        secondInner.putIntArray("BB", new int[]{2, 3});
        secondInner.putByte("Aa", (byte) 1);
        ListTag firstList = new ListTag();
        firstList.add(firstInner);
        CompoundTag tail = new CompoundTag();
        tail.putString("name", "tail");
        firstList.add(tail);
        ListTag secondList = new ListTag();
        secondList.add(secondInner);
        secondList.add(tail.copy());
        ItemIdentity first = identity(customData(firstList));
        ItemIdentity same = identity(customData(secondList));
        assertEquals(first, same);
        assertTrue(Rule.item(first).matches(same));
        ListTag reversed = new ListTag();
        reversed.add(tail.copy());
        reversed.add(secondInner.copy());
        ItemIdentity reordered = identity(customData(reversed));
        assertFalse(Rule.item(first).matches(reordered));
        assertTrue(Rule.item(first).relaxed().matches(reordered));
    }

    @Test void runtimeSaveReloadPreservesTypedCustomDataForExactAndRelaxedRules() {
        assertTypedWorldAndPortableRoundTrip(DataComponents.CUSTOM_DATA);
    }

    @Test void otherNativeCustomDataComponentsKeepTypedIdentityAcrossWorldAndPortableCodecs() {
        for (var component : List.of(DataComponents.ENTITY_DATA, DataComponents.BUCKET_ENTITY_DATA,
                DataComponents.BLOCK_ENTITY_DATA)) {
            assertTypedWorldAndPortableRoundTrip(component);
        }
    }

    @Test void nativeEntityAndBlockDataStillRequireTheirCodecId() {
        for (var component : List.of(DataComponents.ENTITY_DATA, DataComponents.BLOCK_ENTITY_DATA)) {
            CompoundTag withoutId = new CompoundTag();
            withoutId.put("x", listOf(IntTag.valueOf(1)));
            ItemStack invalid = new ItemStack(Items.STONE);
            invalid.set(component, CustomData.of(withoutId));
            assertTrue(FilterItemIdentities.of(invalid, REGISTRIES).isEmpty());
            FilterRuntime source = runtime();
            assertFalse(source.setItemRule(0, invalid));
            assertTrue(source.setItemRule(0, customData(component, listOf(IntTag.valueOf(1)))));
            CompoundTag invalidSave = source.save(REGISTRIES);
            String key = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(component).toString();
            invalidSave.getList("rules", Tag.TAG_COMPOUND).getCompound(0).getCompound("item")
                .getCompound("components").put(key, StringTag.valueOf("{x:[1]}"));
            FilterRuntime restored = runtime();
            assertThrows(IllegalArgumentException.class, () -> restored.load(invalidSave, REGISTRIES));
        }
    }

    @Test void unrelatedVanillaAndModernProvidersRetainActualItemIdentity() {
        ItemIdentity vanilla = identity(new ItemStack(Items.IRON_INGOT));
        ItemIdentity generic = identity(form("copper", "ingot"));
        assertEquals("minecraft:iron_ingot", vanilla.carrier());
        assertFalse(Rule.item(vanilla).relaxed().matches(generic));
        assertFalse(Rule.item(vanilla).relaxed().matches(identity(new ItemStack(Items.GOLD_INGOT))));
    }

    private static void assertTypedWorldAndPortableRoundTrip(DataComponentType<CustomData> component) {
        List<Tag> values = List.of(ByteTag.valueOf((byte) 1), IntTag.valueOf(1),
            new ByteArrayTag(new byte[]{1}), new IntArrayTag(new int[]{1}), new LongArrayTag(new long[]{1}),
            listOf(ByteTag.valueOf((byte) 1)), listOf(IntTag.valueOf(1)), listOf(LongTag.valueOf(1)));
        FilterRuntime source = runtime();
        for (int i = 0; i < values.size(); i++) {
            ItemStack sample = customData(component, values.get(i));
            assertTrue(source.setItemRule(i, sample));
            assertTrue(source.setItemRule(i + values.size(), sample));
            assertTrue(source.relaxRule(i + values.size()));
        }
        CompoundTag saved = source.save(REGISTRIES);
        FilterRuntime restored = runtime();
        restored.load(saved, REGISTRIES);
        assertEquals(saved, restored.save(REGISTRIES));
        ItemStack filterItem = item("gt6modern:machine/storage_item/30256");
        ItemStack dropped = FilterPortable.decorateDrops(List.of(filterItem), filterItem.getItem(), source,
            REGISTRIES).getFirst();
        // The portable configuration itself passes through another CustomData codec.
        ItemStack persistedDrop = ItemStack.parse(REGISTRIES, dropped.save(REGISTRIES)).orElseThrow();
        FilterRuntime placed = runtime();
        placed.loadConfiguration(FilterPortable.read(persistedDrop, filterItem.getItem(), source.host().entry(),
            REGISTRIES).orElseThrow(), REGISTRIES);
        for (FilterRuntime decoded : List.of(restored, placed)) {
            assertEquals(source.state().rules(), decoded.state().rules());
            for (int i = 0; i < values.size(); i++) {
                assertTrue(ItemStack.isSameItemSameComponents(customData(component, values.get(i)), decoded.sample(i)));
                for (int j = 0; j < values.size(); j++) {
                    ItemIdentity candidate = identity(customData(component, values.get(j)));
                    assertEquals(i == j, decoded.state().rule(i).matches(candidate), i + " versus " + j);
                    assertTrue(decoded.state().rule(i + values.size()).matches(candidate));
                }
            }
        }
    }

    private static void assertExactTypeSeparation(List<Tag> values) {
        for (int i = 0; i < values.size(); i++) {
            ItemIdentity expected = identity(customData(values.get(i)));
            Rule rule = Rule.item(expected);
            assertEquals(Mode.EXACT, rule.mode());
            for (int j = 0; j < values.size(); j++) {
                ItemIdentity candidate = identity(customData(values.get(j)));
                assertEquals(i == j, rule.matches(candidate), i + " versus " + j);
                assertTrue(rule.relaxed().matches(candidate));
                if (i != j) assertNotEquals(expected.optionalData(), candidate.optionalData());
            }
        }
    }
    private static ListTag listOf(Tag value) {
        ListTag list = new ListTag();
        list.add(value);
        return list;
    }
    private static ItemStack customData(Tag value) {
        return customData(DataComponents.CUSTOM_DATA, value);
    }
    private static ItemStack customData(DataComponentType<CustomData> component, Tag value) {
        CompoundTag data = new CompoundTag();
        data.put("x", value.copy());
        if (component == DataComponents.ENTITY_DATA) data.putString("id", "minecraft:armor_stand");
        if (component == DataComponents.BUCKET_ENTITY_DATA) data.putString("id", "minecraft:salmon");
        if (component == DataComponents.BLOCK_ENTITY_DATA) data.putString("id", "minecraft:chest");
        ItemStack stack = new ItemStack(Items.STONE);
        stack.set(component, CustomData.of(data));
        return stack;
    }
    private static FilterRuntime runtime() {
        var entry = MachineCatalog.loadDefault().getByLegacyId(FilterProfile.ITEMS.legacyId()).stream()
            .filter(candidate -> FilterProfile.of(candidate) == FilterProfile.ITEMS).findFirst().orElseThrow();
        var host = new MachineBlockEntity(BlockEntityType.FURNACE, BlockPos.ZERO,
            Blocks.FURNACE.defaultBlockState(), entry);
        assertNotNull(host.filter());
        return host.filter();
    }
    private static ItemIdentity identity(ItemStack stack) {
        return FilterItemIdentities.of(stack, REGISTRIES).orElseThrow();
    }
    private static ItemStack form(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }
    private static ItemStack item(String id) {
        ItemStack result = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        assertFalse(result.isEmpty(), id);
        return result;
    }
    private static ToolItemState tool(String material, long damage, long energy) {
        return new ToolItemState(1, MaterialId.gt6Modern(material), MaterialId.gt6Modern("wood"),
            10000, damage, energy, energy == 0 ? 0 : 1000, energy == 0 ? 0 : 32, "default");
    }
}
