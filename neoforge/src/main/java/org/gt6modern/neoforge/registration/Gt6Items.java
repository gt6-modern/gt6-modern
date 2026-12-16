// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FixedFluidContainerDefinition;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.fluid.EmptyFixedFluidContainerHandler;
import org.gt6modern.neoforge.fluid.FixedFluidContainerHandler;
import org.gt6modern.neoforge.item.Gt6ItemStateAudit;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.ContentKind;
import org.gt6modern.core.content.StandaloneItemCatalogEntry;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.item.MaterialFormBlockItem;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.machine.MachineBlockItem;
import org.gt6modern.neoforge.machine.PortableFluidMachineBlockItem;
import org.gt6modern.neoforge.machine.PorcelainCupItemFluidHandler;
import org.gt6modern.neoforge.machine.CeramicJugItemFluidHandler;
import org.gt6modern.neoforge.machine.ThermosItemFluidHandler;
import org.gt6modern.neoforge.transport.CatalogTransportBlock;
import org.gt6modern.neoforge.transport.CatalogTransportBlockItem;

/** Generated deferred Item registrations for the approved starter material/form plan. */
public final class Gt6Items {
    public static final Map<ResourceLocation, Supplier<? extends Item>> LONG_DISTANCE_FLUID_SEGMENT_ITEMS = registerLongDistanceFluidSegmentItems();
    private static Map<ResourceLocation, Supplier<? extends Item>> registerLongDistanceFluidSegmentItems() {
        Map<ResourceLocation, Supplier<? extends Item>> result = new LinkedHashMap<>();
        Gt6Blocks.LONG_DISTANCE_FLUID_SEGMENTS.forEach((id, block) -> result.put(id,
            Gt6Registries.ITEMS.registerSimpleBlockItem(id.getPath(), block, new Item.Properties())));
        return Collections.unmodifiableMap(result);
    }
    private static final CompleteContentCatalog COMPLETE_CATALOG =
        CompleteContentCatalog.loadDefault();
    private static final CompleteFluidCatalog COMPLETE_FLUID_CATALOG =
        CompleteFluidCatalog.loadDefault();
    private static final Map<ResourceLocation, Supplier<? extends Item>> CATALOG_FORM_ITEMS =
        registerCatalogFormItems();
    private static final Map<ResourceLocation, Supplier<? extends Item>> CATALOG_STANDALONE_ITEMS =
        registerCatalogStandaloneItems();

    /** P12-G08 S4: BlockItem of the dungeon loot chest (GAP-7 replacement half). */
    public static final Supplier<net.minecraft.world.item.BlockItem> DUNGEON_CHEST_ITEM =
        Gt6Registries.ITEMS.registerSimpleBlockItem(
            "dungeon_chest", Gt6Blocks.DUNGEON_CHEST, new Item.Properties());

    /** P12-G08 S7: BlockItem of the key-locked dungeon safe (GAP-11 lock half). */
    public static final Supplier<net.minecraft.world.item.BlockItem> DUNGEON_SAFE_ITEM =
        Gt6Registries.ITEMS.registerSimpleBlockItem(
            "dungeon_safe", Gt6Blocks.DUNGEON_SAFE, new Item.Properties());

    /**
     * P12-G08 S3: the loot-bag behavior mapping (GAP-8). Legacy
     * {@code new Behavior_Drop_Loot(...)} constructor order is preserved —
     * the Gem Pouch rolls one flawless plus two random gems.
     */
    private static final Map<String, String[]> LOOT_BAG_TABLES = Map.of(
        "standalone_multi_item_random_tools_13000", new String[] {"gt.saplings"},
        "standalone_multi_item_random_tools_13001", new String[] {"gt.seeds"},
        "standalone_multi_item_random_tools_13002",
            new String[] {"gt.flawless", "gt.gems", "gt.gems"},
        "standalone_multi_item_random_tools_13003", new String[] {"gt.misc"});
    private static final Map<ResourceLocation, Supplier<? extends Item>> CATALOG_BLOCK_ITEMS =
        registerCatalogBlockItems();
    private static final Map<ResourceLocation, Supplier<? extends Item>> CATALOG_TRANSPORT_ITEMS =
        registerCatalogTransportItems();
    private static final Map<ResourceLocation, Supplier<? extends Item>> MATERIAL_FORM_ITEMS =
        registerMaterialFormItems();
    private static final Map<ResourceLocation, Supplier<? extends Item>> DEEPSLATE_ORE_ITEMS =
        registerDeepslateOreItems();
    // T127G-W-I2 (D100): normal netherrack-hosted ore BlockItems.
    private static final Map<ResourceLocation, Supplier<? extends Item>> NETHERRACK_ORE_ITEMS =
        registerNetherrackOreItems();
    // T127G-W-END (D122; renumbers the void predeclared D103): normal
    // end-stone-hosted ore BlockItems (End large-vein role materials).
    private static final Map<ResourceLocation, Supplier<? extends Item>> END_STONE_ORE_ITEMS =
        registerEndStoneOreItems();
    private static final Map<ResourceLocation, Supplier<? extends Item>> SMALL_ORE_ITEMS =
        registerSmallOreItems();
    // T127G task 10 (D097): BlockItems for the decoration blocks (the
    // surface-water fluid blocks deliberately have none).
    private static final Map<ResourceLocation, Supplier<? extends Item>> DECOR_ITEMS =
        registerDecorItems();
    // T127G-W-F2b (D105): ordinary BlockItems for the four colored clay targets.
    private static final Map<ResourceLocation, Supplier<? extends Item>> COLORED_CLAY_PIT_ITEMS =
        registerColoredClayPitItems();
    private static final Map<ResourceLocation, Supplier<? extends Item>> NETHER_CRYSTAL_ITEMS =
        registerNetherCrystalItems();
    public static Map<ResourceLocation, Supplier<? extends Item>> netherCrystalBlockItems() {
        return NETHER_CRYSTAL_ITEMS;
    }
    private static final Map<ResourceLocation, Supplier<? extends Item>> ORE_BLOCK_ITEMS =
        collectOreBlockItems();
    // T127G task 7 (D093): stone-layer block items (8 rocks x 2 hosts).
    private static final Map<ResourceLocation, Supplier<? extends Item>> STONE_LAYER_ITEMS =
        registerStoneLayerItems();
    private static final Map<ResourceLocation, Supplier<? extends Item>> FLUID_BUCKETS =
        registerFluidBuckets();
    private static final Map<ResourceLocation, Supplier<? extends Item>> CATALOG_MACHINE_BLOCK_ITEMS =
        registerMachineBlockItems();
    public static final Supplier<? extends Item> KINETIC_CRUSHER =
        Gt6Registries.ITEMS.registerSimpleBlockItem(
            Gt6Blocks.KINETIC_CRUSHER_ID.getPath(),
            Gt6Blocks.KINETIC_CRUSHER,
            new Item.Properties()
        );
    public static final Supplier<? extends Item> BRONZE_STEAM_ENGINE =
        Gt6Registries.ITEMS.registerSimpleBlockItem(
            Gt6Blocks.BRONZE_STEAM_ENGINE_ID.getPath(),
            Gt6Blocks.BRONZE_STEAM_ENGINE,
            new Item.Properties()
        );
    public static final Supplier<? extends Item> BRONZE_FLUID_PIPE =
        Gt6Registries.ITEMS.registerSimpleBlockItem(
            Gt6Blocks.BRONZE_FLUID_PIPE_ID.getPath(),
            Gt6Blocks.BRONZE_FLUID_PIPE,
            new Item.Properties()
        );
    public static final Supplier<? extends Item> BRASS_ITEM_PIPE =
        Gt6Registries.ITEMS.registerSimpleBlockItem(
            Gt6Blocks.BRASS_ITEM_PIPE_ID.getPath(),
            Gt6Blocks.BRASS_ITEM_PIPE,
            new Item.Properties()
        );
    public static final ResourceLocation REDSTONE_EMITTER_COVER_ID =
        ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            "redstone_emitter_cover"
        );
    public static final Supplier<? extends Item> REDSTONE_EMITTER_COVER =
        Gt6Registries.ITEMS.registerSimpleItem(
            REDSTONE_EMITTER_COVER_ID.getPath(),
            new Item.Properties()
        );
    public static final ResourceLocation SELECTOR_TAG_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "selector_tag");
    public static final Supplier<? extends Item> SELECTOR_TAG =
        Gt6Registries.ITEMS.registerSimpleItem(
            SELECTOR_TAG_ID.getPath(),
            new Item.Properties()
        );
    public static final ResourceLocation ITEM_FILTER_COVER_ID = attachmentId(
        "item_filter_cover"
    );
    public static final Supplier<? extends Item> ITEM_FILTER_COVER =
        Gt6Registries.ITEMS.registerSimpleItem(
            ITEM_FILTER_COVER_ID.getPath(),
            new Item.Properties()
        );
    public static final ResourceLocation FLUID_FILTER_COVER_ID = attachmentId(
        "fluid_filter_cover"
    );
    public static final Supplier<? extends Item> FLUID_FILTER_COVER =
        Gt6Registries.ITEMS.registerSimpleItem(
            FLUID_FILTER_COVER_ID.getPath(),
            new Item.Properties()
        );
    public static final ResourceLocation COVER_CONTROLLER_ID = attachmentId(
        "cover_controller"
    );
    public static final Supplier<? extends Item> COVER_CONTROLLER =
        Gt6Registries.ITEMS.registerSimpleItem(
            COVER_CONTROLLER_ID.getPath(),
            new Item.Properties()
        );
    public static final ResourceLocation SHUTTER_COVER_ID = attachmentId(
        "shutter_cover"
    );
    public static final Supplier<? extends Item> SHUTTER_COVER =
        Gt6Registries.ITEMS.registerSimpleItem(
            SHUTTER_COVER_ID.getPath(),
            new Item.Properties()
        );
    public static final ResourceLocation STEAM_BUCKET_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "steam_bucket");
    /** G03: the Prospector tool (legacy TOOL_prospector behavior). */
    public static final ResourceLocation PROSPECTOR_ID =
        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "prospector");
    public static final Supplier<? extends Item> PROSPECTOR =
        Gt6Registries.ITEMS.register(
            PROSPECTOR_ID.getPath(),
            () -> new org.gt6modern.neoforge.item.ProspectorItem(
                new Item.Properties().durability(256))
        );
    public static final Supplier<? extends Item> STEAM_BUCKET = fluidBucket(STEAM_BUCKET_ID);
    public static final ResourceLocation DISTILLED_WATER_BUCKET_ID = bucketId("distilled_water");
    public static final Supplier<? extends Item> DISTILLED_WATER_BUCKET =
        fluidBucket(DISTILLED_WATER_BUCKET_ID);
    public static final ResourceLocation MOLTEN_COPPER_BUCKET_ID = bucketId("molten_copper");
    public static final Supplier<? extends Item> MOLTEN_COPPER_BUCKET =
        fluidBucket(MOLTEN_COPPER_BUCKET_ID);
    public static final ResourceLocation MOLTEN_TIN_BUCKET_ID = bucketId("molten_tin");
    public static final Supplier<? extends Item> MOLTEN_TIN_BUCKET =
        fluidBucket(MOLTEN_TIN_BUCKET_ID);
    public static final ResourceLocation MOLTEN_BRONZE_BUCKET_ID = bucketId("molten_bronze");
    public static final Supplier<? extends Item> MOLTEN_BRONZE_BUCKET =
        fluidBucket(MOLTEN_BRONZE_BUCKET_ID);

    private Gt6Items() {
    }

    static void bootstrap(IEventBus modEventBus) {
        modEventBus.addListener(Gt6Items::onCommonSetup);
        modEventBus.addListener(Gt6Items::registerFluidContainerCapabilities);
    }

    public static Map<ResourceLocation, Supplier<? extends Item>> materialFormItems() {
        return MATERIAL_FORM_ITEMS;
    }

    public static Map<ResourceLocation, Supplier<? extends Item>> oreBlockItems() {
        return ORE_BLOCK_ITEMS;
    }

    public static Map<ResourceLocation, Supplier<? extends Item>> stoneLayerBlockItems() {
        return STONE_LAYER_ITEMS;
    }

    /** T127G task 10 (D097): the decoration BlockItems. */
    public static Map<ResourceLocation, Supplier<? extends Item>> decorBlockItems() {
        return DECOR_ITEMS;
    }

    public static Map<ResourceLocation, Supplier<? extends Item>> coloredClayPitBlockItems() {
        return COLORED_CLAY_PIT_ITEMS;
    }

    public static Map<ResourceLocation, Supplier<? extends Item>> catalogFormItems() {
        return CATALOG_FORM_ITEMS;
    }

    public static Map<ResourceLocation, Supplier<? extends Item>> catalogStandaloneItems() {
        return CATALOG_STANDALONE_ITEMS;
    }

    public static Map<ResourceLocation, Supplier<? extends Item>> catalogBlockItems() {
        return CATALOG_BLOCK_ITEMS;
    }

    public static Map<ResourceLocation, Supplier<? extends Item>> catalogTransportItems() {
        return CATALOG_TRANSPORT_ITEMS;
    }

    public static Map<ResourceLocation, Supplier<? extends Item>> catalogMachineBlockItems() {
        return CATALOG_MACHINE_BLOCK_ITEMS;
    }

    public static Map<ResourceLocation, Supplier<? extends Item>> fluidBuckets() {
        return FLUID_BUCKETS;
    }

    private static Map<ResourceLocation, Supplier<? extends Item>> registerCatalogFormItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        COMPLETE_CATALOG.activeForms().forEach(form -> {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, form.registryPath()
            );
            Supplier<? extends Item> item;
            if (form.kind() == ContentKind.BLOCK) {
                item = Gt6Registries.ITEMS.register(
                    id.getPath(),
                    () -> new MaterialFormBlockItem(
                        Gt6Blocks.catalogFormBlocks().get(id).get(), form, new Item.Properties()
                    )
                );
            } else {
                item = Gt6Registries.ITEMS.register(
                    id.getPath(),
                    () -> new MaterialFormItem(form, new Item.Properties())
                );
            }
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate catalog form Item: " + id);
            }
        });
        return Collections.unmodifiableMap(items);
    }

    private static Map<ResourceLocation, Supplier<? extends Item>> registerCatalogStandaloneItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        COMPLETE_CATALOG.standaloneItems().forEach(entry -> {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, entry.registryPath()
            );
            Supplier<? extends Item> item = Gt6Registries.ITEMS.register(
                id.getPath(), () -> standaloneItem(entry)
            );
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate catalog standalone Item: " + id);
            }
        });
        return Collections.unmodifiableMap(items);
    }

    private static Item standaloneItem(StandaloneItemCatalogEntry entry) {
        if (entry.family().equals("ARMOR")) {
            return new ArmorItem(
                ArmorMaterials.LEATHER,
                armorType(entry.legacyIdentity()),
                new Item.Properties().durability(128)
            );
        }
        FixedFluidContainerDefinition fixedContainer = COMPLETE_FLUID_CATALOG.fixedContainer(
            org.gt6modern.core.registry.NamespacedId.parse(
                Gt6ModernCore.MOD_ID + ":" + entry.registryPath()
            )
        ).orElse(null);
        if (fixedContainer != null) {
            return new Item(new Item.Properties()
                .craftRemainder(Items.GLASS_BOTTLE)
                .stacksTo(1));
        }
        // B04 S1: the six legacy standalone multi-item tape ids get the authorized
        // DuctTapeItem shell (DuctTapeStateAdapter-backed). Other registrations unchanged.
        if (org.gt6modern.neoforge.item.DuctTapeStateAdapter.matchesExactProfile(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                org.gt6modern.core.Gt6ModernCore.MOD_ID, entry.registryPath()))) {
            return new org.gt6modern.neoforge.item.DuctTapeItem(
                new Item.Properties().stacksTo(64));
        }
        // MultiItemBottles399/419-425: exact Mercury Bottle is quicksilver with a
        // glass-bottle crafting remainder, but retains its source stack64 limit.
        if (entry.registryPath().equals("standalone_multi_item_bottles_32765")) {
            return new Item(new Item.Properties().craftRemainder(Items.GLASS_BOTTLE).stacksTo(64));
        }
        // Exact lubricant identities only; generic material containers have no empty-item contract.
        if (entry.registryPath().equals("standalone_multi_item_bottles_32764")) {
            return new Item(new Item.Properties().craftRemainder(Items.GLASS_BOTTLE).stacksTo(64));
        }
        String emptyLubricantBucket = switch (entry.registryPath()) {
            case "standalone_multi_item_random_tools_2010" -> "standalone_multi_item_random_tools_2000";
            case "standalone_multi_item_random_tools_2110" -> "standalone_multi_item_random_tools_2100";
            case "standalone_multi_item_random_tools_2210" -> "standalone_multi_item_random_tools_2200";
            case "standalone_multi_item_random_tools_2310" -> "standalone_multi_item_random_tools_2300";
            case "standalone_multi_item_random_tools_2410" -> "standalone_multi_item_random_tools_2400";
            case "standalone_multi_item_random_tools_2510" -> "standalone_multi_item_random_tools_2500";
            case "standalone_multi_item_random_tools_2610" -> "standalone_multi_item_random_tools_2600";
            case "standalone_multi_item_random_tools_2710" -> "standalone_multi_item_random_tools_2700";
            case "standalone_multi_item_random_tools_2810" -> "standalone_multi_item_random_tools_2800";
            default -> null;
        };
        if (emptyLubricantBucket != null) {
            return new Item(new Item.Properties().stacksTo(1)) {
                @Override public boolean hasCraftingRemainingItem(ItemStack stack) { return true; }
                @Override public ItemStack getCraftingRemainingItem(ItemStack stack) {
                    return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                        ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, emptyLubricantBucket)));
                }
            };
        }
        Item.Properties properties = new Item.Properties();
        if (entry.stateOwnership().equals("VANILLA_DURABILITY")) {
            properties.durability(256);
        } else {
            properties.stacksTo(entry.stackSize());
        }
        // P12-E09 S6: the Builder's Wand gets its repair behavior (legacy
        // ToolsGT.BUILDERWAND / Behavior_Builderwand).
        if (entry.registryPath().equals("standalone_tool_builderwand")) {
            return new org.gt6modern.neoforge.tool.BuilderWandItem(properties);
        }
        if (entry.registryPath().startsWith("standalone_tool_") && entry.stateOwnership().equals("VANILLA_DURABILITY")) {
            return new Item(properties) {
                @Override public boolean isRepairable(ItemStack stack) {
                    // Vanilla repair assembles a fresh stack without the GT wear/material component.
                    return !stack.has(Gt6DataComponents.TOOL_STATE.get()) && super.isRepairable(stack);
                }
            };
        }
        // P12-G08 S3: the four loot bags get the Behavior_Drop_Loot port
        // (legacy MultiItemRandomTools L583-L586). The bags are consumables,
        // so the vanilla-durability default does not apply to them.
        var bagTables = LOOT_BAG_TABLES.get(entry.registryPath());
        if (bagTables != null) {
            return new org.gt6modern.neoforge.item.LootBagItem(
                new Item.Properties().stacksTo(64), bagTables);
        }
        var food = org.gt6modern.core.food.FoodItemDefinitions.find(
            org.gt6modern.core.registry.NamespacedId.parse(Gt6ModernCore.MOD_ID + ":" + entry.registryPath()));
        return food.<Item>map(definition -> new org.gt6modern.neoforge.item.CatalogFoodItem(properties, definition))
            .orElseGet(() -> new Item(properties));
    }

    private static Map<ResourceLocation, Supplier<? extends Item>> registerFluidBuckets() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        COMPLETE_FLUID_CATALOG.entries().forEach(entry -> {
            ResourceLocation id = bucketId(entry.id().value().path());
            Supplier<? extends Item> item = Gt6Registries.ITEMS.register(
                id.getPath(),
                () -> new BucketItem(
                    Gt6Fluids.source(entry.id()).get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)
                )
            );
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate fluid BucketItem: " + id);
            }
        });
        return Collections.unmodifiableMap(items);
    }

    private static Map<ResourceLocation, Supplier<? extends Item>> registerCatalogTransportItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        Gt6Blocks.catalogTransportBlocks().forEach((id, block) -> {
            Supplier<? extends Item> item = Gt6Registries.ITEMS.register(
                id.getPath(),
                () -> new CatalogTransportBlockItem(
                    (CatalogTransportBlock) block.get(), new Item.Properties()
                )
            );
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate catalog transport Item: " + id);
            }
        });
        return Collections.unmodifiableMap(items);
    }

    private static Map<ResourceLocation, Supplier<? extends Item>> registerMachineBlockItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        MachineCatalog catalog = MachineCatalog.loadDefault();
        for (MachineCatalogEntry entry : catalog.entries()) {
            // D188 / #496: no BlockItem for a row the generator marked as not ported.
            if (!Gt6Blocks.ownsItsCatalogShell(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            Supplier<Block> block = Gt6Blocks.machineBlocks().get(id);
            if (block == null) {
                throw new IllegalStateException("Missing machine Block for Item: " + id);
            }
            Supplier<? extends Item> item = Gt6Registries.ITEMS.register(
                id.getPath(),
                () -> entry.legacyId() == 10060
                    ? new org.gt6modern.neoforge.machine.LongDistanceItemPipelineBlockItem(block.get(), entry, new Item.Properties().stacksTo(16))
                    : Gt6Blocks.isCatalogFluidStorage(entry) || Gt6Blocks.isBronzeDrum(entry)
                    ? new org.gt6modern.neoforge.machine.CatalogFluidStorageBlockItem(block.get(), entry, new Item.Properties())
                    : Gt6Blocks.isPorcelainCup(entry)
                    ? new PortableFluidMachineBlockItem(
                        block.get(), entry, new Item.Properties(),
                        PorcelainCupItemFluidHandler::isValidPlacementState
                    )
                    : Gt6Blocks.isCeramicJug(entry)
                    ? new PortableFluidMachineBlockItem(
                        block.get(), entry, new Item.Properties(),
                        CeramicJugItemFluidHandler::isValidPlacementState
                    )
                    : Gt6Blocks.isThermos(entry)
                    ? new PortableFluidMachineBlockItem(block.get(), entry, new Item.Properties(), ThermosItemFluidHandler::isValidPlacementState)
                    : Gt6Blocks.isMeasuringPot(entry) || Gt6Blocks.isBarometerGasCylinder(entry)
                    ? new PortableFluidMachineBlockItem(block.get(), entry, new Item.Properties(),
                        org.gt6modern.neoforge.machine.AdjustableContainerItemFluidHandler::isValidPlacementState)
                    : entry.legacyClass().equals("MultiTileEntityCoin")
                    ? new org.gt6modern.neoforge.machine.ToolCoinBlockItem(block.get(), entry, new Item.Properties())
                    : new MachineBlockItem(block.get(), entry,
                        org.gt6modern.neoforge.machine.LegacyColoredPanelMachineBlock.handles(entry)
                            ? new Item.Properties().component(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                                org.gt6modern.neoforge.machine.LegacyColoredPanelMachineBlock.defaultItemState())
                            : entry.legacyId() == 32709 ? new Item.Properties().stacksTo(16) : new Item.Properties())
            );
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate machine BlockItem: " + id);
            }
        }
        return Collections.unmodifiableMap(items);
    }

    private static ArmorItem.Type armorType(String legacyIdentity) {
        if (legacyIdentity.endsWith(".head")) return ArmorItem.Type.HELMET;
        if (legacyIdentity.endsWith(".chest")) return ArmorItem.Type.CHESTPLATE;
        if (legacyIdentity.endsWith(".legs")) return ArmorItem.Type.LEGGINGS;
        if (legacyIdentity.endsWith(".boots")) return ArmorItem.Type.BOOTS;
        throw new IllegalArgumentException("Unknown legacy armor slot: " + legacyIdentity);
    }

    private static Map<ResourceLocation, Supplier<? extends Item>> registerCatalogBlockItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        Gt6Blocks.catalogStandaloneBlocks().forEach((id, block) -> {
            var properties = new Item.Properties();
            if (org.gt6modern.neoforge.block.CatalogBaleBlock.handles(id.getPath())) {
                properties.component(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                    org.gt6modern.neoforge.block.CatalogBaleBlock.itemState(0));
            } else if (org.gt6modern.neoforge.block.LegacyGrassVariantBlock.handles(id.getPath())) {
                properties.component(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                    org.gt6modern.neoforge.block.LegacyGrassVariantBlock.defaultItemState());
            } else if (org.gt6modern.neoforge.block.LegacyColoredMaterialBlock.handles(id.getPath())
                || org.gt6modern.neoforge.block.LegacyColoredMaterialSlabBlock.handles(id.getPath())) {
                properties.component(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                    org.gt6modern.neoforge.block.LegacyColoredMaterialBlock.defaultItemState());
            }
            Supplier<? extends Item> item = Gt6Registries.ITEMS.registerSimpleBlockItem(
                id.getPath(), block, properties
            );
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate catalog BlockItem: " + id);
            }
        });
        return Collections.unmodifiableMap(items);
    }

    private static Map<ResourceLocation, Supplier<? extends Item>> registerMaterialFormItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        for (MaterialFormRegistration registration
                : StarterRegistrationPlan.materialFormItems()) {
            Supplier<? extends Item> item;
            Supplier<net.minecraft.world.level.block.Block> block =
                Gt6Blocks.oreBlocks().get(registration.itemId());
            if (block == null) {
                item = Gt6Registries.ITEMS.registerSimpleItem(
                    registration.itemId().getPath(),
                    new Item.Properties()
                );
            } else {
                item = Gt6Registries.ITEMS.registerSimpleBlockItem(
                    registration.itemId().getPath(),
                    block,
                    new Item.Properties()
                );
            }
            Supplier<? extends Item> duplicate = items.putIfAbsent(
                registration.itemId(),
                item
            );
            if (duplicate != null) {
                throw new IllegalStateException(
                    "Duplicate deferred Item registration: " + registration.itemId()
                );
            }
        }
        return Collections.unmodifiableMap(items);
    }

    /** T127G task 7 (D093): stone-layer block items for the Overworld slice. */
    private static Map<ResourceLocation, Supplier<? extends Item>> registerDecorItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        Gt6Blocks.decorBlocks().forEach((id, block) -> {
            Supplier<? extends Item> item = id.getPath().equals("glowtus")
                ? Gt6Registries.ITEMS.register(id.getPath(), () -> new org.gt6modern.neoforge.item.GlowtusBlockItem(block.get(), new Item.Properties()))
                : Gt6Registries.ITEMS.registerSimpleBlockItem(
                id.getPath(), block, new Item.Properties()
            );
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate decoration Item: " + id);
            }
        });
        return Collections.unmodifiableMap(items);
    }

    private static Map<ResourceLocation, Supplier<? extends Item>> registerColoredClayPitItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        Gt6Blocks.coloredClayPitBlocks().forEach((id, block) -> {
            Supplier<? extends Item> item = Gt6Registries.ITEMS.registerSimpleBlockItem(
                id.getPath(), block, new Item.Properties()
            );
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate colored clay-pit Item: " + id);
            }
        });
        return Collections.unmodifiableMap(items);
    }

    private static Map<ResourceLocation, Supplier<? extends Item>> registerNetherCrystalItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        Gt6Blocks.netherCrystalBlocks().forEach((id, block) -> {
            Supplier<? extends Item> item = Gt6Registries.ITEMS.registerSimpleBlockItem(
                id.getPath(), block, new Item.Properties()
            );
            if (items.putIfAbsent(id, item) != null) throw new IllegalStateException("Duplicate crystal BlockItem: " + id);
        });
        return Collections.unmodifiableMap(items);
    }

    private static Map<ResourceLocation, Supplier<? extends Item>> registerStoneLayerItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        var layerBlocks = new LinkedHashMap<>(Gt6Blocks.stoneLayerBlocks());
        layerBlocks.putAll(Gt6Blocks.stoneLayerOreBlocks());
        layerBlocks.forEach((id, block) -> {
            Supplier<? extends Item> item = Gt6Registries.ITEMS.registerSimpleBlockItem(
                id.getPath(), block, new Item.Properties()
            );
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate stone-layer Item: " + id);
            }
        });
        return Collections.unmodifiableMap(items);
    }

    private static Map<ResourceLocation, Supplier<? extends Item>> registerDeepslateOreItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            ResourceLocation id = family.deepslateId();
            Supplier<? extends Item> item = Gt6Registries.ITEMS.registerSimpleBlockItem(
                id.getPath(),
                Gt6Blocks.oreBlocks().get(id),
                new Item.Properties()
            );
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate deepslate ore Item: " + id);
            }
        }
        return Collections.unmodifiableMap(items);
    }

    /** T127G-W-I2 (D100): netherrack-hosted ore items (Nether bedrock catalog). */
    private static Map<ResourceLocation, Supplier<? extends Item>> registerNetherrackOreItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            if (!family.hasNetherrackOre()) {
                continue;
            }
            ResourceLocation id = family.netherrackOreId();
            Supplier<? extends Item> item = Gt6Registries.ITEMS.registerSimpleBlockItem(
                id.getPath(),
                Gt6Blocks.oreBlocks().get(id),
                new Item.Properties()
            );
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate netherrack ore Item: " + id);
            }
        }
        return Collections.unmodifiableMap(items);
    }

    /**
     * T127G-W-END (D122; renumbers the void predeclared D103):
     * end-stone-hosted ore items (End large-vein catalog, the legacy
     * BlocksGT.oreEndstone lane).
     */
    private static Map<ResourceLocation, Supplier<? extends Item>> registerEndStoneOreItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            if (!family.hasEndStoneOre()) {
                continue;
            }
            ResourceLocation id = family.endStoneOreId();
            Supplier<? extends Item> item = Gt6Registries.ITEMS.registerSimpleBlockItem(
                id.getPath(),
                Gt6Blocks.oreBlocks().get(id),
                new Item.Properties()
            );
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate endstone ore Item: " + id);
            }
        }
        return Collections.unmodifiableMap(items);
    }

    /** T127G task 6 (D092): host-aware small-ore block items. */
    private static Map<ResourceLocation, Supplier<? extends Item>> registerSmallOreItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            for (ResourceLocation id : family.smallOreIds()) {
                Supplier<? extends Item> item = Gt6Registries.ITEMS.registerSimpleBlockItem(
                    id.getPath(),
                    Gt6Blocks.oreBlocks().get(id),
                    new Item.Properties()
                );
                if (items.putIfAbsent(id, item) != null) {
                    throw new IllegalStateException("Duplicate small-ore Item: " + id);
                }
            }
        }
        return Collections.unmodifiableMap(items);
    }

    private static Map<ResourceLocation, Supplier<? extends Item>> collectOreBlockItems() {
        Map<ResourceLocation, Supplier<? extends Item>> items = new LinkedHashMap<>();
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            items.put(family.stoneId(), MATERIAL_FORM_ITEMS.get(family.stoneId()));
            items.put(family.deepslateId(), DEEPSLATE_ORE_ITEMS.get(family.deepslateId()));
            for (ResourceLocation id : family.sedimentOreIds()) {
                items.put(id, Gt6Registries.ITEMS.registerSimpleBlockItem(
                    id.getPath(), Gt6Blocks.oreBlocks().get(id), new Item.Properties()));
            }
            if (family.hasSmallOre()) {
                items.put(family.smallStoneId(), SMALL_ORE_ITEMS.get(family.smallStoneId()));
                items.put(
                    family.smallDeepslateId(),
                    SMALL_ORE_ITEMS.get(family.smallDeepslateId())
                );
            }
            if (family.hasGravelSmallOre()) {
                items.put(
                    family.gravelSmallId(),
                    SMALL_ORE_ITEMS.get(family.gravelSmallId())
                );
            }
            if (family.hasSandSmallOre()) {
                items.put(
                    family.sandSmallId(),
                    SMALL_ORE_ITEMS.get(family.sandSmallId())
                );
            }
            if (family.hasNetherrackSmallOre()) {
                items.put(
                    family.netherrackSmallId(),
                    SMALL_ORE_ITEMS.get(family.netherrackSmallId())
                );
            }
            // T127G-W-I2 (D100): normal netherrack carriers.
            if (family.hasNetherrackOre()) {
                items.put(
                    family.netherrackOreId(),
                    NETHERRACK_ORE_ITEMS.get(family.netherrackOreId())
                );
            }
            // T127G-W-END (D122): the endstone carriers (small + the legacy
            // BlocksGT.oreEndstone normal lane).
            if (family.hasEndStoneSmallOre()) {
                items.put(
                    family.endStoneSmallId(),
                    SMALL_ORE_ITEMS.get(family.endStoneSmallId())
                );
            }
            if (family.hasEndStoneOre()) {
                items.put(
                    family.endStoneOreId(),
                    END_STONE_ORE_ITEMS.get(family.endStoneOreId())
                );
            }
        }
        if (items.values().stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalStateException("Incomplete starter ore BlockItem family");
        }
        return Collections.unmodifiableMap(items);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            validateRuntimeRegistry();
            Gt6ItemStateAudit.validateRuntime();
        });
    }

    private static void registerFluidContainerCapabilities(RegisterCapabilitiesEvent event) {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!Gt6Blocks.isMeasuringPot(entry) && !Gt6Blocks.isBarometerGasCylinder(entry)) continue;
            var item = CATALOG_MACHINE_BLOCK_ITEMS.get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()));
            event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, context) -> new org.gt6modern.neoforge.machine.AdjustableContainerItemFluidHandler(stack), item.get());
        }
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!Gt6Blocks.isCatalogFluidStorage(entry) && !Gt6Blocks.isBronzeDrum(entry)) continue;
            var item = CATALOG_MACHINE_BLOCK_ITEMS.get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()));
            event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, context) -> new org.gt6modern.neoforge.machine.CatalogFluidStorageItemHandler(stack), item.get());
        }
        COMPLETE_FLUID_CATALOG.fixedContainers().forEach(definition -> {
            ResourceLocation itemId = ResourceLocation.parse(definition.fullItemId().toString());
            Supplier<? extends Item> item = CATALOG_STANDALONE_ITEMS.get(itemId);
            if (item == null) {
                throw new IllegalStateException("Missing fixed-container item: " + itemId);
            }
            event.registerItem(
                Capabilities.FluidHandler.ITEM,
                (stack, ignored) -> new FixedFluidContainerHandler(
                    stack,
                    definition,
                    new FluidStack(
                        Gt6Fluids.source(definition.contents().fluidId()).get(),
                        Math.toIntExact(definition.contents().amountMb())
                    )
                ),
                item.get()
            );
        });
        event.registerItem(
            Capabilities.FluidHandler.ITEM,
            (stack, ignored) -> new EmptyFixedFluidContainerHandler(
                stack, COMPLETE_FLUID_CATALOG.fixedContainers()
            ),
            Items.GLASS_BOTTLE
        );
        ResourceLocation cupId = ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID, "machine/fluid_tank/32739"
        );
        Supplier<? extends Item> cup = CATALOG_MACHINE_BLOCK_ITEMS.get(cupId);
        if (cup == null) throw new IllegalStateException("Missing porcelain cup item: " + cupId);
        event.registerItem(
            Capabilities.FluidHandler.ITEM,
            (stack, ignored) -> new PorcelainCupItemFluidHandler(stack),
            cup.get()
        );
        ResourceLocation jugId = ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID, "machine/fluid_tank/32740"
        );
        Supplier<? extends Item> jug = CATALOG_MACHINE_BLOCK_ITEMS.get(jugId);
        if (jug == null) throw new IllegalStateException("Missing ceramic jug item: " + jugId);
        event.registerItem(
            Capabilities.FluidHandler.ITEM,
            (stack, ignored) -> new CeramicJugItemFluidHandler(stack),
            jug.get()
        );
        ResourceLocation thermosId = ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, "machine/fluid_tank/32737");
        Supplier<? extends Item> thermos = CATALOG_MACHINE_BLOCK_ITEMS.get(thermosId);
        if (thermos == null) throw new IllegalStateException("Missing thermos item: " + thermosId);
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ignored) -> new ThermosItemFluidHandler(stack), thermos.get());
    }

    private static void validateRuntimeRegistry() {
        var expectedStandaloneItemIds = COMPLETE_CATALOG.standaloneItems().stream()
            .map(entry -> ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, entry.registryPath()))
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
        var expectedStandaloneBlockIds = COMPLETE_CATALOG.standaloneBlocks().stream()
            .map(entry -> ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID, entry.registryPath()))
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
        if (CATALOG_FORM_ITEMS.size() != 326
                || !CATALOG_STANDALONE_ITEMS.keySet().equals(expectedStandaloneItemIds)
                || !CATALOG_BLOCK_ITEMS.keySet().equals(expectedStandaloneBlockIds)
                || CATALOG_TRANSPORT_ITEMS.size() != 1_096
                || COLORED_CLAY_PIT_ITEMS.size() != 4
                || FLUID_BUCKETS.size() != COMPLETE_FLUID_CATALOG.entries().size()
                || CATALOG_MACHINE_BLOCK_ITEMS.size() != Gt6Blocks.machineBlocks().size()) {
            throw new IllegalStateException("Incomplete catalog Item registration");
        }
        validateItems(CATALOG_FORM_ITEMS);
        validateItems(CATALOG_STANDALONE_ITEMS);
        validateItems(CATALOG_BLOCK_ITEMS);
        validateItems(CATALOG_TRANSPORT_ITEMS);
        validateItems(COLORED_CLAY_PIT_ITEMS);
        validateItems(CATALOG_MACHINE_BLOCK_ITEMS);
        validateItems(FLUID_BUCKETS);
        for (Map.Entry<ResourceLocation, Supplier<? extends Item>> entry
                : MATERIAL_FORM_ITEMS.entrySet()) {
            ResourceLocation actualId = BuiltInRegistries.ITEM.getKey(entry.getValue().get());
            if (!entry.getKey().equals(actualId)) {
                throw new IllegalStateException(
                    "Starter Item registry mismatch; expected " + entry.getKey()
                        + " but found " + actualId
                );
            }
        }
        for (Map.Entry<ResourceLocation, Supplier<? extends Item>> entry
                : DEEPSLATE_ORE_ITEMS.entrySet()) {
            ResourceLocation actualId = BuiltInRegistries.ITEM.getKey(entry.getValue().get());
            if (!entry.getKey().equals(actualId)) {
                throw new IllegalStateException(
                    "Deepslate ore Item registry mismatch; expected " + entry.getKey()
                        + " but found " + actualId
                );
            }
        }
        for (Map.Entry<ResourceLocation, Supplier<? extends Item>> entry
                : NETHERRACK_ORE_ITEMS.entrySet()) {
            ResourceLocation actualId = BuiltInRegistries.ITEM.getKey(entry.getValue().get());
            if (!entry.getKey().equals(actualId)) {
                throw new IllegalStateException(
                    "Netherrack ore Item registry mismatch; expected " + entry.getKey()
                        + " but found " + actualId
                );
            }
        }

        assertAbsent("bronze_ore");
        assertAbsent("bronze_crushed");
        ResourceLocation crusherId = Gt6Blocks.KINETIC_CRUSHER_ID;
        if (!crusherId.equals(BuiltInRegistries.ITEM.getKey(KINETIC_CRUSHER.get()))) {
            throw new IllegalStateException("Kinetic Crusher Item registry mismatch");
        }
        if (!Gt6Blocks.BRONZE_STEAM_ENGINE_ID.equals(
            BuiltInRegistries.ITEM.getKey(BRONZE_STEAM_ENGINE.get())
        )) {
            throw new IllegalStateException("Bronze Steam Engine Item registry mismatch");
        }
        if (!Gt6Blocks.BRONZE_FLUID_PIPE_ID.equals(
            BuiltInRegistries.ITEM.getKey(BRONZE_FLUID_PIPE.get())
        )) {
            throw new IllegalStateException("Bronze Fluid Pipe Item registry mismatch");
        }
        if (!Gt6Blocks.BRASS_ITEM_PIPE_ID.equals(
            BuiltInRegistries.ITEM.getKey(BRASS_ITEM_PIPE.get())
        )) {
            throw new IllegalStateException("Brass Item Pipe Item registry mismatch");
        }
        if (!REDSTONE_EMITTER_COVER_ID.equals(
            BuiltInRegistries.ITEM.getKey(REDSTONE_EMITTER_COVER.get())
        )) {
            throw new IllegalStateException("Redstone Emitter Cover Item registry mismatch");
        }
        validateItem(ITEM_FILTER_COVER_ID, ITEM_FILTER_COVER);
        validateItem(FLUID_FILTER_COVER_ID, FLUID_FILTER_COVER);
        validateItem(COVER_CONTROLLER_ID, COVER_CONTROLLER);
        validateItem(SHUTTER_COVER_ID, SHUTTER_COVER);
        if (!STEAM_BUCKET_ID.equals(BuiltInRegistries.ITEM.getKey(STEAM_BUCKET.get()))) {
            throw new IllegalStateException("Steam Bucket Item registry mismatch");
        }
        validateBucket(DISTILLED_WATER_BUCKET_ID, DISTILLED_WATER_BUCKET);
        validateBucket(MOLTEN_COPPER_BUCKET_ID, MOLTEN_COPPER_BUCKET);
        validateBucket(MOLTEN_TIN_BUCKET_ID, MOLTEN_TIN_BUCKET);
        validateBucket(MOLTEN_BRONZE_BUCKET_ID, MOLTEN_BRONZE_BUCKET);
    }

    private static void validateItems(
        Map<ResourceLocation, Supplier<? extends Item>> items
    ) {
        items.forEach(Gt6Items::validateItem);
    }

    private static ResourceLocation bucketId(String fluidPath) {
        return ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            fluidPath + "_bucket"
        );
    }

    private static ResourceLocation attachmentId(String path) {
        return ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, path);
    }

    private static Supplier<? extends Item> fluidBucket(ResourceLocation id) {
        Supplier<? extends Item> item = FLUID_BUCKETS.get(id);
        if (item == null) throw new IllegalStateException("Missing fluid bucket: " + id);
        return item;
    }

    private static void validateBucket(
        ResourceLocation expectedId,
        Supplier<? extends Item> item
    ) {
        if (!expectedId.equals(BuiltInRegistries.ITEM.getKey(item.get()))) {
            throw new IllegalStateException("Fluid Bucket Item registry mismatch: " + expectedId);
        }
    }

    private static void validateItem(
        ResourceLocation expectedId,
        Supplier<? extends Item> item
    ) {
        if (!expectedId.equals(BuiltInRegistries.ITEM.getKey(item.get()))) {
            throw new IllegalStateException("Item registry mismatch: " + expectedId);
        }
    }

    private static void assertAbsent(String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            path
        );
        if (BuiltInRegistries.ITEM.containsKey(id)) {
            throw new IllegalStateException("Invalid starter Item was registered: " + id);
        }
    }
}
