// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTagVisitor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.StandaloneItemCatalogEntry;
import org.gt6modern.core.machine.filter.FilterState.ItemIdentity;
import org.gt6modern.neoforge.item.MaterialFormBlockItem;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.item.bumble.BumbleBeeItem;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.transport.CatalogTransportBlockItem;

/** Source item carrier + metadata, separately from the optional persisted component patch. */
public final class FilterItemIdentities {
    // Native passthrough-NBT codecs only. Shared with FilterStateCodec's lossless SNBT representation.
    static final Map<String, DataComponentType<CustomData>> CUSTOM_DATA_COMPONENTS = Map.of(
        "minecraft:custom_data", DataComponents.CUSTOM_DATA,
        "minecraft:entity_data", DataComponents.ENTITY_DATA,
        "minecraft:bucket_entity_data", DataComponents.BUCKET_ENTITY_DATA,
        "minecraft:block_entity_data", DataComponents.BLOCK_ENTITY_DATA);
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final Map<ResourceLocation, StandaloneItemCatalogEntry> STANDALONE =
        CONTENT.standaloneItems().stream().collect(Collectors.toUnmodifiableMap(
            entry -> ResourceLocation.fromNamespaceAndPath("gt6modern", entry.registryPath()),
            entry -> entry));
    // Loader_Items:41–46. These are six different Item instances in the source.
    private static final Map<String, String> MULTI_ITEM_CARRIERS = Map.of(
        "MultiItemTechnological", "gregtech:gt.multiitem.technological",
        "MultiItemRandomTools", "gregtech:gt.multiitem.randomtools",
        "MultiItemCans", "gregtech:gt.multiitem.cans",
        "MultiItemFood", "gregtech:gt.multiitem.food",
        "MultiItemBottles", "gregtech:gt.multiitem.bottles",
        "MultiItemBooks", "gregtech:gt.multiitem.books");

    private FilterItemIdentities() { }

    public static Optional<ItemIdentity> of(ItemStack stack, HolderLookup.Provider registries) {
        return identify(stack, registries, true);
    }

    /** Same reviewed carrier/variant extraction without optional component serialization. */
    public static Optional<ItemIdentity> metadataOnly(ItemStack stack, HolderLookup.Provider registries) {
        return identify(stack, registries, false);
    }

    private static Optional<ItemIdentity> identify(ItemStack stack, HolderLookup.Provider registries, boolean optional) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(registries, "registries");
        if (stack.isEmpty()) return Optional.empty();
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (itemId == null) return Optional.empty();
        String carrier = itemId.toString();
        JsonObject metadata = new JsonObject();
        Set<DataComponentType<?>> metadataTypes = new HashSet<>();

        String form = stack.getItem() instanceof MaterialFormItem item ? item.form().path()
            : stack.getItem() instanceof MaterialFormBlockItem item ? item.form().path() : null;
        if (form != null) {
            try {
                var material = MaterialFormStacks.material(stack);
                if (!CONTENT.supports(material, form)) return Optional.empty();
                metadata.addProperty("material", material.toString());
                metadataTypes.add(Gt6DataComponents.MATERIAL_ID.get());
            } catch (IllegalArgumentException invalidMaterial) {
                return Optional.empty();
            }
        } else if (stack.getItem() instanceof BumbleBeeItem bee) {
            Integer species = stack.get(Gt6DataComponents.BUMBLE_SPECIES.get());
            if (species == null || !BumbleSpeciesCatalog.exists(species)) return Optional.empty();
            carrier = "gregtech:gt.multiitem.bumblebee";
            metadata.addProperty("meta", species + bee.caste()
                + (stack.getOrDefault(Gt6DataComponents.BUMBLE_SCANNED.get(), false)
                    ? BumbleMeta.SCANNED_BIT : 0));
            metadataTypes.add(Gt6DataComponents.BUMBLE_SPECIES.get());
            metadataTypes.add(Gt6DataComponents.BUMBLE_SCANNED.get());
        } else if (stack.getItem() instanceof MachineBlockItem machine) {
            // Source Loader_Others:40 / MultiTileEntityRegistry:227–236. Modern entry ID
            // disambiguates source loop templates and duplicated numeric catalog IDs.
            carrier = "gregtech:gt.multitileentity";
            metadata.addProperty("entry", machine.entry().id().toString());
        } else if (stack.getItem() instanceof CatalogTransportBlockItem transport) {
            carrier = "gregtech:gt.multitileentity";
            metadata.addProperty("entry", transport.definition().id().toString());
        } else {
            StandaloneItemCatalogEntry entry = STANDALONE.get(itemId);
            if (entry != null) {
                String legacy = entry.legacyIdentity();
                int separator = legacy.indexOf(':');
                String sourceCarrier = separator < 0 ? null
                    : MULTI_ITEM_CARRIERS.get(legacy.substring(0, separator));
                if (sourceCarrier != null) {
                    carrier = sourceCarrier;
                    metadata.addProperty("meta", legacy.substring(separator + 1));
                } else if (legacy.startsWith("ToolsGT.")) {
                    // Loader_Tools creates one gt.metatool.01; material/wear/energy is NBT.
                    carrier = "gregtech:gt.metatool.01";
                    metadata.addProperty("kind", legacy.substring("ToolsGT.".length()));
                }
            }
        }

        // The selector's effective provider default is metadata as well as an explicit patch.
        if (stack.is(Gt6Items.SELECTOR_TAG.get()) || stack.has(Gt6DataComponents.SELECTOR_CONFIGURATION.get())) {
            int selector = stack.getOrDefault(Gt6DataComponents.SELECTOR_CONFIGURATION.get(), 0);
            if (selector < 0 || selector > 24) return Optional.empty();
            metadata.addProperty("selector", selector);
            metadataTypes.add(Gt6DataComponents.SELECTOR_CONFIGURATION.get());
        }
        // Vanilla item damage was ItemStack metadata. GT tool damage lives in TOOL_STATE instead.
        metadata.addProperty("damage", stack.getOrDefault(DataComponents.DAMAGE, 0));
        metadataTypes.add(DataComponents.DAMAGE);

        if (!optional) return Optional.of(new ItemIdentity(carrier, canonical(metadata).toString(), Map.of()));

        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        var patch = DataComponentPatch.CODEC.encodeStart(ops,
            stack.getComponentsPatch().forget(metadataTypes::contains)).result();
        if (patch.isEmpty() || !(patch.orElseThrow() instanceof CompoundTag components)) return Optional.empty();
        Map<String, String> optionalData = new TreeMap<>();
        // Persisted CustomData must retain numeric/array NBT types. JSON collapses
        // byte/int and byte[]/int[] values. The vanilla SNBT visitor retains these
        // types and recursively sorts compound keys without changing list order.
        components.getAllKeys().forEach(key ->
            optionalData.put(key, new StringTagVisitor().visit(components.get(key))));
        // CompoundTag.CODEC's conversion through RegistryOps also turns numeric
        // ListTags into primitive arrays. Read this passthrough payload from the
        // actual patch so list/array distinctions survive exact matching as well.
        CUSTOM_DATA_COMPONENTS.forEach((id, type) -> {
            var customData = stack.getComponentsPatch().get(type);
            if (customData != null && customData.isPresent()) {
                optionalData.put(id, new StringTagVisitor().visit(customData.orElseThrow().copyTag()));
            }
        });
        return Optional.of(new ItemIdentity(carrier, canonical(metadata).toString(), optionalData));
    }

    private static JsonElement canonical(JsonElement input) {
        if (input.isJsonObject()) {
            JsonObject result = new JsonObject();
            new TreeMap<>(input.getAsJsonObject().asMap()).forEach((key, value) ->
                result.add(key, canonical(value)));
            return result;
        }
        if (input.isJsonArray()) {
            JsonArray result = new JsonArray();
            input.getAsJsonArray().forEach(value -> result.add(canonical(value)));
            return result;
        }
        return input.deepCopy();
    }
}
