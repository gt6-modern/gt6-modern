// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.machine.BronzeSteamEngineBlockEntity;
import org.gt6modern.neoforge.machine.SteamEngineVisualBands;

/** Renders only the server-synchronized 32-band energy core on the Engine front. */
public final class BronzeSteamEngineDynamicRenderer
    implements BlockEntityRenderer<BronzeSteamEngineBlockEntity> {
    private static final float HALF_PANEL = 3.0F / 16.0F;
    private static final float FRONT_OFFSET = 0.506F;
    private static final float LAYER_OFFSET = 0.0005F;
    private static final ResourceLocation COLORED_ENGINE = texture("colored/engine");
    private static final ResourceLocation ENGINE_OVERLAY = texture("overlay/engine");

    public BronzeSteamEngineDynamicRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(
        BronzeSteamEngineBlockEntity blockEntity,
        float partialTick,
        PoseStack poseStack,
        MultiBufferSource buffers,
        int packedLight,
        int packedOverlay
    ) {
        Direction facing = blockEntity.getBlockState().getValue(
            HorizontalDirectionalBlock.FACING
        );
        poseStack.pushPose();
        transformFront(poseStack, facing);
        renderLayer(
            poseStack,
            buffers,
            COLORED_ENGINE,
            SteamEngineVisualBands.argb(blockEntity.visualEnergyBand()),
            0,
            packedLight,
            packedOverlay
        );
        renderLayer(
            poseStack,
            buffers,
            ENGINE_OVERLAY,
            -1,
            1,
            packedLight,
            packedOverlay
        );
        poseStack.popPose();
    }

    private static void transformFront(PoseStack poseStack, Direction facing) {
        poseStack.translate(0.5F, 0.5F, 0.5F);
        switch (facing) {
            case SOUTH -> {
            }
            case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            case NORTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
            default -> throw new IllegalArgumentException(
                "Steam Engine dynamic renderer requires horizontal facing: " + facing
            );
        }
        poseStack.translate(0.0F, 0.0F, FRONT_OFFSET);
    }

    private static void renderLayer(
        PoseStack poseStack,
        MultiBufferSource buffers,
        ResourceLocation texture,
        int color,
        int layer,
        int packedLight,
        int packedOverlay
    ) {
        TextureAtlasSprite sprite = Minecraft.getInstance()
            .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
            .apply(texture);
        VertexConsumer vertices = buffers.getBuffer(Sheets.cutoutBlockSheet());
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, layer * LAYER_OFFSET);
        PoseStack.Pose pose = poseStack.last();
        addVertex(pose, vertices, -HALF_PANEL, -HALF_PANEL, sprite.getU0(), sprite.getV1(), color, packedLight, packedOverlay);
        addVertex(pose, vertices, HALF_PANEL, -HALF_PANEL, sprite.getU1(), sprite.getV1(), color, packedLight, packedOverlay);
        addVertex(pose, vertices, HALF_PANEL, HALF_PANEL, sprite.getU1(), sprite.getV0(), color, packedLight, packedOverlay);
        addVertex(pose, vertices, -HALF_PANEL, HALF_PANEL, sprite.getU0(), sprite.getV0(), color, packedLight, packedOverlay);
        poseStack.popPose();
    }

    private static void addVertex(
        PoseStack.Pose pose,
        VertexConsumer vertices,
        float x,
        float y,
        float u,
        float v,
        int color,
        int packedLight,
        int packedOverlay
    ) {
        vertices.addVertex(pose, x, y, 0.0F)
            .setColor(color)
            .setUv(u, v)
            .setOverlay(packedOverlay)
            .setLight(packedLight)
            .setNormal(pose, 0.0F, 0.0F, 1.0F);
    }

    private static ResourceLocation texture(String path) {
        return ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            "block/machine/bronze_steam_engine/" + path
        );
    }
}
