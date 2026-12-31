// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.gt6modern.neoforge.block.BumbliaryScreen;
import org.gt6modern.neoforge.block.BumblelyzerScreen;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Physical-client-only registrations kept out of common initialization. */
public final class Gt6Client {
    private Gt6Client() {
    }

    /**
     * Every baked-model replacement the client wires into ModifyBakingResult,
     * in one inspectable place. Issue #313: a tool-machine model class that is
     * implemented and unit-tested but missing from this list ships without its
     * baked model on real clients — the JUnit gap it must not be able to hide.
     */
    @FunctionalInterface
    interface BakedModelInstaller {
        void install(Map<ModelResourceLocation, BakedModel> models,
            Function<Material, TextureAtlasSprite> textureGetter);
    }

    static final List<BakedModelInstaller> BAKED_MODEL_INSTALLERS = List.of(
        CellModels::install,
        ToolMoldModels::install,
        CustomGearboxModels::install,
        ToolJuicerModels::install,
        FilterModels::install,
        MaterialBookshelfModels::install,
        MaterialLockerModels::install,
        AdvancedButtonModels::install,
        CrossingModels::install);

    public static void bootstrap(IEventBus modEventBus) {
        TreePlantColors.bootstrap(modEventBus);
        AdvancedButtonColors.bootstrap(modEventBus);
        modEventBus.addListener(Gt6Client::registerScreens);
        modEventBus.addListener(Gt6Client::registerBlockEntityRenderers);
        modEventBus.addListener(Gt6EntityRenderers::register);
        modEventBus.addListener(Gt6Client::bindBakedModels);
        modEventBus.addListener(Gt6Client::registerPipelineBlockColors);
        modEventBus.addListener(Gt6Client::registerPipelineItemColors);
        modEventBus.addListener(Gt6Client::registerF04BlockColors);
        modEventBus.addListener(Gt6Client::registerF04ItemColors);
        modEventBus.addListener(Gt6Client::registerMassStorageBlockColors);
        modEventBus.addListener(Gt6Client::registerMultiblockMainBlockColors);
        modEventBus.addListener(Gt6Client::registerMassStorageItemColors);
        modEventBus.addListener(Gt6Client::registerMultiblockMainItemColors);
        modEventBus.addListener(Gt6Client::registerCrossingBlockColors);
        modEventBus.addListener(Gt6Client::registerCrossingItemColors);
        // #456: axle/wire shells are imported iconsets tinted by the entry material colour.
        modEventBus.addListener(Gt6Client::registerTransportBlockColors);
        modEventBus.addListener(Gt6Client::registerTransportItemColors);
        // #849: the dungeon chest draws the 32745 loot-chest model, tinted Stone.
        modEventBus.addListener(Gt6Client::registerDungeonChestBlockColors);
        modEventBus.addListener(Gt6Client::registerDungeonChestItemColors);
        // D187: the bee blocks' colored/* masks are greyscale and need a material colour.
        modEventBus.addListener(BeeBlockColors::registerBlockColors);
        modEventBus.addListener(BeeBlockColors::registerItemColors);
    }

    /**
     * The 39 tool crossings draw their shell from the material's solid block texture with a
     * tintindex on every base face, so without a tint source they render neutral grey. Legacy
     * tints them with the material colour ({@code BlockTextureDefault.get(..., mRGBa, glowing)});
     * row 1868 carries no material id and keeps the neutral white so its texture is unmodified.
     */
    private static void registerCrossingBlockColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event
    ) {
        org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().forEach((id, block) -> {
            if (!(block.get() instanceof org.gt6modern.neoforge.machine.MachineBlock machineBlock)) return;
            if (!isToolCrossing(machineBlock.entry())) return;
            int color = crossingTint(machineBlock.entry());
            event.register((state, world, pos, tint) -> tint == 0 ? color : -1, block.get());
        });
    }

    private static void registerCrossingItemColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event
    ) {
        org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().forEach((id, block) -> {
            if (!(block.get() instanceof org.gt6modern.neoforge.machine.MachineBlock machineBlock)) return;
            if (!isToolCrossing(machineBlock.entry())) return;
            int color = crossingTint(machineBlock.entry());
            event.register((stack, tint) -> tint == 0 ? color : -1, block.get().asItem());
        });
    }

    static boolean isToolCrossing(org.gt6modern.core.machine.MachineCatalogEntry entry) {
        return entry != null && entry.legacyClass().equals("MultiTileEntityCrossing");
    }

    /** Namespaced material ids resolve through the shared appearance authority; anything else is neutral. */
    static int crossingTint(org.gt6modern.core.machine.MachineCatalogEntry entry) {
        String material = entry == null ? null : entry.materialId();
        if (material == null || material.indexOf(':') <= 0) return 0xFFFFFFFF;
        return org.gt6modern.neoforge.data.CompleteMaterialAppearance.display(
            org.gt6modern.core.material.MaterialId.parse(material)).argb();
    }

    /**
     * #456: the axle and wire shells draw imported iconsets whose legacy counterparts take the
     * tile entity's material colour as their tint ({@code BlockTextureDefault.get(icon, mRGBa)}).
     * Entries without an iconset keep the untinted placeholder and are not registered.
     */
    static void registerTransportBlockColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event
    ) {
        org.gt6modern.neoforge.registration.Gt6Blocks.catalogTransportBlocks().forEach((id, block) -> {
            if (!(block.get() instanceof org.gt6modern.neoforge.transport.CatalogTransportBlock transport)) return;
            int tint = org.gt6modern.neoforge.data.TransportIconsetAssets.tintOf(transport.definition());
            if (tint == org.gt6modern.neoforge.data.TransportIconsetAssets.NO_TINT) return;
            event.register((state, level, pos, tintIndex) -> tintIndex == 0 ? tint : -1, block.get());
        });
    }

    static void registerTransportItemColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event
    ) {
        org.gt6modern.neoforge.registration.Gt6Blocks.catalogTransportBlocks().forEach((id, block) -> {
            if (!(block.get() instanceof org.gt6modern.neoforge.transport.CatalogTransportBlock transport)) return;
            int tint = org.gt6modern.neoforge.data.TransportIconsetAssets.tintOf(transport.definition());
            if (tint == org.gt6modern.neoforge.data.TransportIconsetAssets.NO_TINT) return;
            event.register((stack, tintIndex) -> tintIndex == 0 ? tint : -1, block.get().asItem());
        });
    }

    /**
     * #849: the dungeon chest draws the closed 32745 loot-chest model whose colored layer
     * carries {@code tintindex: 0}; legacy tints that layer with Stone (Loader L151 binds the
     * lootchest MTE to {@code MT.Stone}) and leaves the plain overlay white.
     */
    static int dungeonChestTint() {
        return org.gt6modern.neoforge.data.CompleteMaterialAppearance.display(
            org.gt6modern.core.material.MaterialId.parse("gt6modern:stone")).argb();
    }

    static void registerDungeonChestBlockColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event
    ) {
        int tint = dungeonChestTint();
        event.register((state, level, pos, tintIndex) -> tintIndex == 0 ? tint : -1,
            org.gt6modern.neoforge.registration.Gt6Blocks.DUNGEON_CHEST.get());
    }

    static void registerDungeonChestItemColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event
    ) {
        int tint = dungeonChestTint();
        event.register((stack, tintIndex) -> tintIndex == 0 ? tint : -1,
            org.gt6modern.neoforge.registration.Gt6Items.DUNGEON_CHEST_ITEM.get());
    }

    private static void registerMassStorageBlockColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event
    ) {
        org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().forEach((id, block) -> {
            org.gt6modern.core.machine.MachineCatalogEntry entry =
                block.get() instanceof org.gt6modern.neoforge.machine.MachineBlock machineBlock ? machineBlock.entry()
                : block.get() instanceof org.gt6modern.neoforge.machine.MechanicalSafeBlock safeBlock ? safeBlock.entry()
                : block.get() instanceof org.gt6modern.neoforge.machine.KeyLockedSafeBlock keySafeBlock ? keySafeBlock.entry()
                : block.get() instanceof org.gt6modern.neoforge.machine.CatalogLockerBlock lockerBlock ? lockerBlock.entry()
                : block.get() instanceof org.gt6modern.neoforge.machine.CatalogDrawerBlock drawerBlock ? drawerBlock.entry()
                : block.get() instanceof org.gt6modern.neoforge.machine.CatalogHopperBlock hopperBlock ? hopperBlock.entry() : null;
            if (entry != null) {
                if (org.gt6modern.neoforge.machine.CatalogMassStorageRuntime.handles(entry)
                    || org.gt6modern.neoforge.machine.CatalogMechanicalSafeRuntime.handles(entry)
                    || org.gt6modern.neoforge.machine.CatalogKeyLockedSafeRuntime.handles(entry)
                    || org.gt6modern.core.machine.MaterialStorageVariant.forEntry(entry).isPresent()
                    || org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(entry).isPresent()
                    || org.gt6modern.neoforge.machine.CatalogChestRuntime.isLootChest(entry)
                    || org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(entry).isPresent()
                    || org.gt6modern.core.machine.MaterialHopperVariant.forEntry(entry).isPresent()
                    || org.gt6modern.neoforge.machine.CatalogEnderGarbageBinRuntime.handles(entry)) {
                    String material = entry.materialId();
                    int color = material.isEmpty()
                        ? -1
                        : org.gt6modern.neoforge.data.CompleteMaterialAppearance.display(
                            org.gt6modern.core.material.MaterialId.parse(material)).argb();
                    event.register((state, world, pos, tint) -> tint == 0 ? color : -1, block.get());
                }
            }
        });
    }

    /**
     * The multiblock_energy mains are registered with distinct materials (the heat exchanger, the
     * three turbine tiers, the dynamo tiers and the large boiler), and their models carry a
     * tintindex on the colored layer only, so the static shell is drawn tinted per material.
     */
    private static void registerMultiblockMainBlockColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event
    ) {
        org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().forEach((id, block) -> {
            org.gt6modern.core.machine.MachineCatalogEntry entry =
                block.get() instanceof org.gt6modern.neoforge.machine.MachineBlock machineBlock ? machineBlock.entry()
                : null;
            if (entry == null || entry.family() != org.gt6modern.core.machine.MachineFamily.MULTIBLOCK_ENERGY) return;
            String material = entry.materialId();
            if (material.isEmpty() || material.indexOf(':') < 0) return;
            int color = org.gt6modern.neoforge.data.CompleteMaterialAppearance.display(
                org.gt6modern.core.material.MaterialId.parse(material)).argb();
            event.register((state, world, pos, tint) -> tint == 0 ? color : -1, block.get());
        });
    }

    private static void registerMultiblockMainItemColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event
    ) {
        org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().forEach((id, block) -> {
            org.gt6modern.core.machine.MachineCatalogEntry entry =
                block.get() instanceof org.gt6modern.neoforge.machine.MachineBlock machineBlock ? machineBlock.entry()
                : null;
            if (entry == null || entry.family() != org.gt6modern.core.machine.MachineFamily.MULTIBLOCK_ENERGY) return;
            String material = entry.materialId();
            if (material.isEmpty() || material.indexOf(':') < 0) return;
            int color = org.gt6modern.neoforge.data.CompleteMaterialAppearance.display(
                org.gt6modern.core.material.MaterialId.parse(material)).argb();
            event.register((stack, tint) -> tint == 0 ? color : -1, block.get().asItem());
        });
    }
    private static void registerMassStorageItemColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event
    ) {
        org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().forEach((id, block) -> {
            org.gt6modern.core.machine.MachineCatalogEntry entry =
                block.get() instanceof org.gt6modern.neoforge.machine.MachineBlock machineBlock ? machineBlock.entry()
                : block.get() instanceof org.gt6modern.neoforge.machine.MechanicalSafeBlock safeBlock ? safeBlock.entry()
                : block.get() instanceof org.gt6modern.neoforge.machine.KeyLockedSafeBlock keySafeBlock ? keySafeBlock.entry()
                : block.get() instanceof org.gt6modern.neoforge.machine.CatalogLockerBlock lockerBlock ? lockerBlock.entry()
                : block.get() instanceof org.gt6modern.neoforge.machine.CatalogDrawerBlock drawerBlock ? drawerBlock.entry()
                : block.get() instanceof org.gt6modern.neoforge.machine.CatalogHopperBlock hopperBlock ? hopperBlock.entry() : null;
            if (entry != null) {
                if (org.gt6modern.neoforge.machine.CatalogMassStorageRuntime.handles(entry)
                    || org.gt6modern.neoforge.machine.CatalogMechanicalSafeRuntime.handles(entry)
                    || org.gt6modern.neoforge.machine.CatalogKeyLockedSafeRuntime.handles(entry)
                    || org.gt6modern.core.machine.MaterialStorageVariant.forEntry(entry).isPresent()
                    || org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(entry).isPresent()
                    || org.gt6modern.neoforge.machine.CatalogChestRuntime.isLootChest(entry)
                    || org.gt6modern.core.machine.MaterialDrawerMassVariant.forEntry(entry).isPresent()
                    || org.gt6modern.core.machine.MaterialHopperVariant.forEntry(entry).isPresent()
                    || org.gt6modern.neoforge.machine.CatalogEnderGarbageBinRuntime.handles(entry)) {
                    String material = entry.materialId();
                    int color = material.isEmpty()
                        ? -1
                        : org.gt6modern.neoforge.data.CompleteMaterialAppearance.display(
                            org.gt6modern.core.material.MaterialId.parse(material)).argb();
                    event.register((stack, tint) -> tint == 0 ? color : -1, block.get().asItem());
                }
            }
        });
    }

    private static void registerF04BlockColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event
    ) {
        org.gt6modern.neoforge.registration.Gt6Blocks.catalogStandaloneBlocks().forEach((id, block) -> {
            if (org.gt6modern.neoforge.data.StandaloneBlockColors.contains(id.getPath())) {
                event.register(org.gt6modern.neoforge.data.StandaloneBlockColors::block, block.get());
            }
        });
        org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().forEach((id, block) -> {
            if (org.gt6modern.neoforge.data.StandaloneBlockColors.containsMachine(id.getPath())) {
                event.register(org.gt6modern.neoforge.data.StandaloneBlockColors::block, block.get());
            }
        });
    }

    private static void registerF04ItemColors(
        net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event
    ) {
        org.gt6modern.neoforge.registration.Gt6Blocks.catalogStandaloneBlocks().forEach((id, block) -> {
            if (org.gt6modern.neoforge.data.StandaloneBlockColors.contains(id.getPath())) {
                event.register(org.gt6modern.neoforge.data.StandaloneBlockColors::item, block.get().asItem());
            }
        });
        org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().forEach((id, block) -> {
            if (org.gt6modern.neoforge.data.StandaloneBlockColors.containsMachine(id.getPath())) {
                event.register(org.gt6modern.neoforge.data.StandaloneBlockColors::item, block.get().asItem());
            }
        });
    }

    private static void registerPipelineBlockColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event) {
        event.register((state, world, pos, tint) -> pipelineColor(tint), pipelineEndpoint());
        event.register((state, world, pos, tint) -> itemPipelineTint(tint), itemPipelineEndpoint());
    }

    private static void registerPipelineItemColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> pipelineColor(tint), pipelineEndpoint());
        event.register((stack, tint) -> itemPipelineTint(tint), itemPipelineEndpoint());
    }

    private static net.minecraft.world.level.block.Block pipelineEndpoint() {
        return org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(
            net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/fluid_tank/10061")).get();
    }

    private static final org.gt6modern.core.material.MaterialId PIPELINE_MATERIAL = org.gt6modern.core.material.MaterialId.parse(
        org.gt6modern.core.machine.MachineCatalog.loadDefault().entries().stream().filter(entry -> entry.legacyId() == 10061)
            .findFirst().orElseThrow().materialId());

    private static int pipelineColor(int tint) {
        return tint == 0 ? org.gt6modern.neoforge.data.CompleteMaterialAppearance.display(PIPELINE_MATERIAL).argb() : -1;
    }

    private static net.minecraft.world.level.block.Block itemPipelineEndpoint() {
        return org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks().get(
            net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/10060")).get();
    }

    private static final org.gt6modern.core.material.MaterialId ITEM_PIPELINE_MATERIAL = org.gt6modern.core.material.MaterialId.parse(
        org.gt6modern.core.machine.MachineCatalog.loadDefault().entries().stream().filter(entry -> entry.legacyId() == 10060)
            .findFirst().orElseThrow().materialId());

    /** The platinum item endpoint has its own catalog tint; overlays remain white. */
    public static int itemPipelineTint(int tintIndex) {
        return tintIndex == 0 ? org.gt6modern.neoforge.data.CompleteMaterialAppearance.display(ITEM_PIPELINE_MATERIAL).argb() : -1;
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(Gt6Menus.BASIC_PROCESSING.get(), BasicProcessingScreen::new);
        event.register(Gt6Menus.LV_AUTOCRAFTER.get(), BasicProcessingScreen::new);
        event.register(Gt6Menus.ENDER_GARBAGE_BIN.get(), EnderGarbageBinScreen::new);
        event.register(Gt6Menus.MECHANICAL_SAFE.get(), MechanicalSafeScreen::new);
        event.register(Gt6Menus.KINETIC_CRUSHER.get(), CrusherScreen::new);
        event.register(Gt6Menus.TOOL_CRAFTING_TABLE.get(), ToolCraftingTableScreen::new);
        event.register(Gt6Menus.TOOL_CRAFTING_STORAGE.get(), ToolCraftingTableScreen::new);
        event.register(Gt6Menus.BUMBLIARY.get(), BumbliaryScreen::new);
        event.register(Gt6Menus.BUMBLELYZER.get(), BumblelyzerScreen::new);
        event.register(Gt6Menus.FILTER.get(), FilterScreen::new);
        event.register(Gt6Menus.USB_SWITCH.get(), UsbSwitchScreen::new);
        event.register(Gt6Menus.HDD_SWITCH.get(), UsbSwitchScreen::new);
        event.register(Gt6Menus.FILTER_PREFIX.get(), FilterScreen::new);
    }

    private static void bindBakedModels(net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult event) {
        for (BakedModelInstaller installer : BAKED_MODEL_INSTALLERS) {
            installer.install(event.getModels(), event.getTextureGetter());
        }
    }

    private static void registerBlockEntityRenderers(
        EntityRenderersEvent.RegisterRenderers event
    ) {
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.BRONZE_STEAM_ENGINE.get(),
            BronzeSteamEngineDynamicRenderer::new
        );
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.BRONZE_FLUID_PIPE.get(),
            SideAttachmentRenderer::new
        );
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.BRASS_ITEM_PIPE.get(),
            SideAttachmentRenderer::new
        );
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.CATALOG_TRANSPORT.get(),
            SideAttachmentRenderer::new
        );
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.LONG_DISTANCE_ITEM_PIPELINE.get(),
            SideAttachmentRenderer::new
        );
        // P12-E06: dedicated energy endpoint hosts carry the same cover renderer.
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.BATTERY_BOX.get(),
            SideAttachmentRenderer::new
        );
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.ENERGY_CONVERTER.get(),
            SideAttachmentRenderer::new
        );
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.STEAM_TURBINE.get(),
            SideAttachmentRenderer::new
        );
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.HOT_FLUID_GENERATOR.get(),
            SideAttachmentRenderer::new
        );
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.LIQUID_MOTOR.get(),
            SideAttachmentRenderer::new
        );
        event.registerBlockEntityRenderer(
            Gt6BlockEntities.CUSTOM_GEARBOX.get(),
            SideAttachmentRenderer::new
        );
        // P12-E02 S2: machines host covers too, so their family shells need the same renderer.
        for (org.gt6modern.core.machine.MachineFamily family
            : org.gt6modern.core.machine.MachineFamily.values()) {
            net.minecraft.world.level.block.entity.BlockEntityType
                <net.minecraft.world.level.block.entity.BlockEntity> type =
                Gt6BlockEntities.familyType(family);
            if (type != null) {
                if (family == org.gt6modern.core.machine.MachineFamily.SENSOR) {
                    event.registerBlockEntityRenderer(type, SensorPanelRenderer::new);
                } else if (family == org.gt6modern.core.machine.MachineFamily.STORAGE_ITEM) {
                    event.registerBlockEntityRenderer(type, MassStorageRenderer::new);
                } else {
                    event.registerBlockEntityRenderer(type, SideAttachmentRenderer::new);
                }
            }
        }
    }
}
