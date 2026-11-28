// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.machine.HotFluidGeneratorBlockEntity;
import org.junit.jupiter.api.Test;

class HotFluidGeneratorCoverRendererRegistrationTest {

    @Test
    void actualClientBootstrapRegistersHotFluidGeneratorCoverRenderer() {
        var bus = BusBuilder.builder().build();
        Gt6Client.bootstrap(bus);

        CapturingRegisterRenderers capture = new CapturingRegisterRenderers();
        bus.post(capture);

        BlockEntityRendererProvider<HotFluidGeneratorBlockEntity> provider =
            capture.providerFor(Gt6BlockEntities.HOT_FLUID_GENERATOR.get());
        assertNotNull(provider, "hot fluid generator renderer provider not registered");
        BlockEntityRenderer<HotFluidGeneratorBlockEntity> renderer = provider.create(null);
        assertInstanceOf(SideAttachmentRenderer.class, renderer,
            "hot fluid generator must use the side attachment cover renderer");
    }

    /**
     * Real EntityRenderersEvent.RegisterRenderers subclass that records
     * providers locally instead of touching the global renderer map, so the
     * test observes exactly what Gt6Client.bootstrap registers through the bus.
     */
    private static class CapturingRegisterRenderers
        extends EntityRenderersEvent.RegisterRenderers {

        private final Map<BlockEntityType<?>, BlockEntityRendererProvider<?>> providers =
            new HashMap<>();

        @Override
        public <T extends BlockEntity> void registerBlockEntityRenderer(
            BlockEntityType<? extends T> type,
            BlockEntityRendererProvider<T> provider
        ) {
            providers.put(type, provider);
        }

        @SuppressWarnings("unchecked")
        private <T extends BlockEntity> BlockEntityRendererProvider<T> providerFor(
            BlockEntityType<T> type
        ) {
            return (BlockEntityRendererProvider<T>) providers.get(type);
        }
    }
}
