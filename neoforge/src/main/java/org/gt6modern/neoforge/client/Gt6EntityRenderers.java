// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FallingBlockRenderer;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.entity.Gt6EntityTypes;
import org.gt6modern.neoforge.entity.MaterialArrowEntity;
import org.gt6modern.neoforge.entity.PrefixBlockFallingEntity;
import org.gt6modern.neoforge.registration.Gt6Registries;

/** Entity renderers for the GAP-3 arrows and the GAP-4 prefix falling block. */
public final class Gt6EntityRenderers {
    /** GT arrows reuse the vanilla arrow quad geometry and texture. */
    public static final class Gt6ArrowRenderer extends ArrowRenderer<MaterialArrowEntity> {
        public static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");

        public Gt6ArrowRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(MaterialArrowEntity entity) {
            return TEXTURE;
        }
    }

    public static void register(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Gt6EntityTypes.MATERIAL_ARROW.get(), Gt6ArrowRenderer::new);
        event.registerEntityRenderer(Gt6EntityTypes.POTION_ARROW.get(), Gt6ArrowRenderer::new);
        event.registerEntityRenderer(
            Gt6EntityTypes.FALLING_PREFIX_BLOCK.get(), FallingBlockRenderer::new);
    }

    private Gt6EntityRenderers() {}
}
