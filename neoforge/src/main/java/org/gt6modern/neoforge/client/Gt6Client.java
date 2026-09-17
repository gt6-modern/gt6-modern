// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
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
        modEventBus.addListener(Gt6Client::bindCellModels);
        modEventBus.addListener(Gt6Client::registerPipelineBlockColors);
        modEventBus.addListener(Gt6Client::registerPipelineItemColors);
        // H03 S10: multiblock structure outline follows the crosshair (game bus event).
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(MultiblockOutlineRenderer::onRenderLevel);
    }

    private static void registerPipelineBlockColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event) {
        event.register((state, world, pos, tint) -> pipelineColor(tint), pipelineEndpoint());
    }

    private static void registerPipelineItemColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> pipelineColor(tint), pipelineEndpoint());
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

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(Gt6Menus.KINETIC_CRUSHER.get(), CrusherScreen::new);
    }

    private static void bindCellModels(net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult event) {
        CellModels.install(event.getModels(), event.getTextureGetter());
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
