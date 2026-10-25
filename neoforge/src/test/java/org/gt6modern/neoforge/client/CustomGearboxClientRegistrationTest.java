// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.neoforge.data.CustomGearboxAssets;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.junit.jupiter.api.Test;

class CustomGearboxClientRegistrationTest {
    @Test void actualBootstrapInstallsThirteenBoxModelsButLeavesAllAxleShellModelsUntouched() {
        var bus = BusBuilder.builder().build(); Gt6Client.bootstrap(bus);
        var models = new HashMap<ModelResourceLocation,BakedModel>();
        var originals = new HashMap<ModelResourceLocation,BakedModel>();
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!CustomGearboxAssets.handles(entry) && !entry.legacyClass().equals("MultiTileEntityAxle")) continue;
            var id = ResourceLocation.parse(entry.id().toString());
            for (var key : new ModelResourceLocation[]{new ModelResourceLocation(id,""),ModelResourceLocation.inventory(id)}) {
                var original = new CustomGearboxModelsTest.EmptyModel(); models.put(key,original); originals.put(key,original);
            }
        }
        bus.post(new ModelEvent.ModifyBakingResult(models,material -> UnitTextureAtlasSprite.INSTANCE,null));
        int changed = 0;
        for (var entry : models.entrySet()) {
            if (entry.getValue() != originals.get(entry.getKey())) {
                changed++;
                assertEquals(6,entry.getValue().getQuads(null,null,RandomSource.create(0)).size());
            }
        }
        assertEquals(26,changed,"exactly block and inventory models of 13 boxes");
    }

    @Test void actualBootstrapRegistersOnlyExistingCoverRendererForDedicatedGearboxType() {
        var bus = BusBuilder.builder().build(); Gt6Client.bootstrap(bus);
        var capture = new Capture(); bus.post(capture);
        var provider = capture.providers.get(Gt6BlockEntities.CUSTOM_GEARBOX.get());
        assertNotNull(provider); assertEquals(1,capture.gearboxRegistrations);
        assertInstanceOf(SideAttachmentRenderer.class,provider.create(null));
    }

    private static final class Capture extends EntityRenderersEvent.RegisterRenderers {
        final Map<BlockEntityType<?>,BlockEntityRendererProvider<?>> providers = new HashMap<>();
        int gearboxRegistrations;
        @Override public <T extends BlockEntity> void registerBlockEntityRenderer(BlockEntityType<? extends T> type,
                BlockEntityRendererProvider<T> provider) {
            if (type == Gt6BlockEntities.CUSTOM_GEARBOX.get()) gearboxRegistrations++;
            providers.put(type,provider);
        }
    }
}
