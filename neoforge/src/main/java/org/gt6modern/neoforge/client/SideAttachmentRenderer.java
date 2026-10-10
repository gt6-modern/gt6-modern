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
import net.minecraft.world.level.block.entity.BlockEntity;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.neoforge.client.SelectorCoverTexture;
import org.gt6modern.core.attachment.covers.CoverControllerBehavior;
import org.gt6modern.core.attachment.covers.FluidFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.ItemFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.ResourceFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.ResourceFilterMode;
import org.gt6modern.core.attachment.covers.RedstoneEmitterCoverBehavior;
import org.gt6modern.core.attachment.covers.ShutterCoverBehavior;
import org.gt6modern.core.attachment.covers.ShutterMode;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;

/** Renders layered legacy-art cover surfaces without multiplying block states. */
public final class SideAttachmentRenderer<T extends BlockEntity>
    implements BlockEntityRenderer<T> {
    private static final float LAYER_OFFSET = 0.0005F;
    private static final ResourceLocation BASE = texture("base");

    public SideAttachmentRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(
        T blockEntity,
        float partialTick,
        PoseStack poseStack,
        MultiBufferSource buffers,
        int packedLight,
        int packedOverlay
    ) {
        if (!(blockEntity instanceof SideAttachmentHost host)) {
            return;
        }
        var visuals = host.attachments().visibleVisuals(true);
        for (Direction direction : Direction.values()) {
            AttachmentVisual visual = visuals.get(
                AttachmentDirections.attachmentSide(direction)
            );
            if (visual == null) {
                continue;
            }
            poseStack.pushPose();
            transformPanel(poseStack, direction);
            renderLayer(poseStack, buffers, BASE, 0, packedLight, packedOverlay);
            renderSurface(visual, poseStack, buffers, packedLight, packedOverlay);
            poseStack.popPose();
        }
    }

    private static void renderSurface(
        AttachmentVisual visual,
        PoseStack poseStack,
        MultiBufferSource buffers,
        int packedLight,
        int packedOverlay
    ) {
        if (ItemFilterCoverBehavior.ID.equals(visual.id())) {
            renderLayer(
                poseStack,
                buffers,
                texture("filteritem/" + filterMode(visual)),
                1,
                packedLight,
                packedOverlay
            );
            return;
        }
        if (FluidFilterCoverBehavior.ID.equals(visual.id())) {
            renderLayer(
                poseStack,
                buffers,
                texture("filterfluid/" + filterMode(visual)),
                1,
                packedLight,
                packedOverlay
            );
            return;
        }
        if (CoverControllerBehavior.ID.equals(visual.id())) {
            renderLayer(
                poseStack,
                buffers,
                texture("coverswitch/base"),
                1,
                packedLight,
                packedOverlay
            );
            renderLayer(
                poseStack,
                buffers,
                texture("coverswitch/circuit"),
                2,
                packedLight,
                packedOverlay
            );
            return;
        }
        if (ShutterCoverBehavior.ID.equals(visual.id())) {
            String mode = visual.fields()
                .value(ShutterCoverBehavior.MODE_FIELD)
                .map(ShutterMode.INVERTED.serializedName()::equals)
                .orElse(false)
                ? "inverted"
                : "normal";
            renderLayer(
                poseStack,
                buffers,
                texture("shutter/" + mode),
                1,
                packedLight,
                packedOverlay
            );
            return;
        }
        if (RedstoneEmitterCoverBehavior.ID.equals(visual.id())) {
            renderLayer(
                poseStack,
                buffers,
                texture("redstoneemitter/underlay"),
                1,
                packedLight,
                packedOverlay
            );
            renderLayer(
                poseStack,
                buffers,
                texture("redstoneemitter/" + redstoneSignal(visual)),
                2,
                packedLight,
                packedOverlay
            );
            return;
        }
        if (org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_scale_progress").equals(visual.id())) {
            renderLayer(poseStack, buffers, texture("progressredstone/circuit"), 1, packedLight, packedOverlay);
            return;
        }
        SelectorCoverTexture.Plan plan = SelectorCoverTexture.plan(visual);
        if (plan == null) {
            return;
        }
        for (SelectorCoverTexture.Layer layer : plan.layers()) {
            renderLayer(
                poseStack,
                buffers,
                texture(layer.path()),
                layer.index(),
                packedLight,
                packedOverlay
            );
        }
    }

    private static String filterMode(AttachmentVisual visual) {
        return visual.fields()
            .value(ResourceFilterCoverBehavior.MODE_FIELD)
            .map(ResourceFilterMode.BLACKLIST.serializedName()::equals)
            .orElse(false)
            ? "inverted"
            : "normal";
    }

    private static int redstoneSignal(AttachmentVisual visual) {
        return visual.fields()
            .value("signal")
            .map(value -> {
                try {
                    return Math.max(0, Math.min(15, Integer.parseInt(value)));
                } catch (NumberFormatException exception) {
                    return 0;
                }
            })
            .orElse(0);
    }

    private static void transformPanel(PoseStack poseStack, Direction direction) {
        poseStack.translate(
            0.5F + direction.getStepX() * 0.505F,
            0.5F + direction.getStepY() * 0.505F,
            0.5F + direction.getStepZ() * 0.505F
        );
        switch (direction) {
            case DOWN -> poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            case UP -> poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            case NORTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            case SOUTH -> {
            }
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
            case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        }
    }

    private static void renderLayer(
        PoseStack poseStack,
        MultiBufferSource buffers,
        ResourceLocation texture,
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
        addVertex(pose, vertices, -0.5F, -0.5F, sprite.getU0(), sprite.getV1(), packedLight, packedOverlay);
        addVertex(pose, vertices, 0.5F, -0.5F, sprite.getU1(), sprite.getV1(), packedLight, packedOverlay);
        addVertex(pose, vertices, 0.5F, 0.5F, sprite.getU1(), sprite.getV0(), packedLight, packedOverlay);
        addVertex(pose, vertices, -0.5F, 0.5F, sprite.getU0(), sprite.getV0(), packedLight, packedOverlay);
        poseStack.popPose();
    }

    private static void addVertex(
        PoseStack.Pose pose,
        VertexConsumer vertices,
        float x,
        float y,
        float u,
        float v,
        int packedLight,
        int packedOverlay
    ) {
        vertices.addVertex(pose, x, y, 0.0F)
            .setColor(-1)
            .setUv(u, v)
            .setOverlay(packedOverlay)
            .setLight(packedLight)
            .setNormal(pose, 0.0F, 0.0F, 1.0F);
    }

    private static ResourceLocation texture(String path) {
        return ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            "block/legacy/cover/" + path
        );
    }
}
