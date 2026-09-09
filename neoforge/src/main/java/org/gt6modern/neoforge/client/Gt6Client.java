// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;
import org.gt6modern.neoforge.data.MaterialFormTint;
import org.gt6modern.neoforge.data.StandaloneToolPresentation;
import org.gt6modern.neoforge.data.StandaloneBlockColors;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Physical-client-only registrations kept out of common initialization. */
public final class Gt6Client {
    private Gt6Client() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        TreePlantColors.bootstrap(modEventBus);
        modEventBus.addListener(Gt6Client::registerScreens);
        modEventBus.addListener(Gt6Client::registerBlockEntityRenderers);
        modEventBus.addListener(Gt6Client::registerMaterialModels);
        modEventBus.addListener(Gt6Client::bindCoinModels);
        modEventBus.addListener(Gt6Client::registerItemColors);
        modEventBus.addListener(Gt6Client::registerBlockColors);
        modEventBus.addListener(Gt6Client::registerStandaloneVariants);
    }

    private static void registerStandaloneVariants(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(StandaloneCompassProperties::register);
        event.enqueueWork(() -> Gt6Blocks.catalogStandaloneBlocks().forEach((id, supplier) -> {
            var block = supplier.get();
            var variant = block.getStateDefinition().getProperty("variant");
            if (variant == null) return;
            net.minecraft.client.renderer.item.ItemProperties.register(block.asItem(),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gt6modern", "variant"),
                (stack, level, entity, seed) -> {
                    String encoded = stack.getOrDefault(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                        net.minecraft.world.item.component.BlockItemStateProperties.EMPTY).properties().get("variant");
                    if (encoded == null || variant.getValue(encoded).isEmpty()) return 0;
                    return Integer.parseInt(encoded) / 16.0F;
                });
        }));
    }

    private static void registerMaterialModels(ModelEvent.RegisterGeometryLoaders event) {
        event.register(MaterialFormModelLoader.ID, MaterialFormModelLoader.INSTANCE);
        event.register(StandaloneToolModelLoader.ID, StandaloneToolModelLoader.INSTANCE);
    }

    private static void bindCoinModels(ModelEvent.ModifyBakingResult event) {
        CoinModels.install(event.getModels(), event.getTextureGetter());
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        var fluidColors = new DynamicFluidContainerModel.Colors();
        Gt6Items.fluidBuckets().values().forEach(item -> event.register(fluidColors, item.get()));
        Gt6Items.catalogFormItems().values().forEach(item -> event.register(MaterialFormTint::item, item.get()));
        Gt6Items.catalogStandaloneItems().forEach((id, item) -> {
            if (id.getPath().startsWith("standalone_tool_")) {
                String tool = id.getPath().substring("standalone_tool_".length());
                event.register((stack, tint) -> StandaloneToolPresentation.tint(stack, tint, tool), item.get());
            }
        });
        Gt6Blocks.catalogStandaloneBlocks().forEach((id, block) -> {
            if (StandaloneBlockColors.contains(id.getPath()))
                event.register(StandaloneBlockColors::item, block.get().asItem());
        });
    }

    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        Gt6Blocks.catalogFormBlocks().values().forEach(block -> event.register(MaterialFormTint::block, block.get()));
        Gt6Blocks.catalogStandaloneBlocks().forEach((id, block) -> {
            if (StandaloneBlockColors.contains(id.getPath()))
                event.register(StandaloneBlockColors::block, block.get());
        });
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(Gt6Menus.KINETIC_CRUSHER.get(), CrusherScreen::new);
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
    }
}
