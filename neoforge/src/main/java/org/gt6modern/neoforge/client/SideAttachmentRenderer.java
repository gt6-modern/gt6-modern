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
import net.minecraft.world.phys.AABB;
import org.gt6modern.neoforge.transport.TransportAttachmentGeometry;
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
            var valve = PressureValveCoverTexture.plan(visual);
            if (valve != null) {
                renderPressureValve(poseStack, buffers, direction, valve, packedLight, packedOverlay);
                continue; // Non-full, non-opaque valve never receives the generic full-face BASE.
            }
            poseStack.pushPose();
            transformPanel(poseStack, direction);
            renderLayer(poseStack, buffers, BASE, 0, packedLight, packedOverlay);
            var conveyor = ConveyorCoverTexture.plan(visual);
            String crafting = CraftingCoverTexture.surface(visual);
            if (crafting != null) {
                renderLayer(poseStack, buffers, texture(crafting), 1, packedLight, packedOverlay);
                poseStack.pushPose();
                poseStack.translate(0, 0, -0.01F);
                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                renderLayer(poseStack, buffers, BASE, 0, packedLight, packedOverlay);
                poseStack.popPose();
                renderVentEdges(poseStack, buffers, BASE, packedLight, packedOverlay);
            } else if (conveyor != null) {
                renderLayer(poseStack, buffers, texture(conveyor.front()), 1, packedLight, packedOverlay);
                // Thin attachment back, facing the block/pipe, has the reverse source arrow.
                poseStack.pushPose();
                poseStack.translate(0, 0, -0.01F);
                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                renderLayer(poseStack, buffers, BASE, 0, packedLight, packedOverlay);
                renderLayer(poseStack, buffers, texture(conveyor.back()), 1, packedLight, packedOverlay);
                poseStack.popPose();
            } else if (RetrieverCoverTexture.plan(visual) != null) {
                var retriever = RetrieverCoverTexture.plan(visual);
                renderLayer(poseStack, buffers, texture(retriever.front()), 1, packedLight, packedOverlay);
                poseStack.pushPose();
                poseStack.translate(0, 0, -0.01F);
                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                renderLayer(poseStack, buffers, BASE, 0, packedLight, packedOverlay);
                renderLayer(poseStack, buffers, texture(retriever.back()), 1, packedLight, packedOverlay);
                poseStack.popPose();
            } else if (RobotArmCoverTexture.plan(visual) != null) {
                var robotArm = RobotArmCoverTexture.plan(visual);
                renderLayer(poseStack, buffers, texture(robotArm.front()), 1, packedLight, packedOverlay);
                poseStack.pushPose();
                poseStack.translate(0, 0, -0.01F);
                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                renderLayer(poseStack, buffers, BASE, 0, packedLight, packedOverlay);
                renderLayer(poseStack, buffers, texture(robotArm.back()), 1, packedLight, packedOverlay);
                poseStack.popPose();
            } else if (VentCoverTexture.plan(visual) != null) {
                var vent = VentCoverTexture.plan(visual);
                renderLayer(poseStack, buffers, texture(vent.front()), 1, packedLight, packedOverlay);
                poseStack.pushPose();
                poseStack.translate(0, 0, -0.01F);
                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                renderLayer(poseStack, buffers, texture(vent.back()), 0, packedLight, packedOverlay);
                poseStack.popPose();
                renderVentEdges(poseStack, buffers, texture(vent.sides()), packedLight, packedOverlay);
            } else if (DrainCoverTexture.plan(visual) != null) {
                var drain = DrainCoverTexture.plan(visual);
                renderLayer(poseStack, buffers, texture(drain.front()), 1, packedLight, packedOverlay);
                poseStack.pushPose();
                poseStack.translate(0, 0, -0.01F);
                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                renderLayer(poseStack, buffers, texture(drain.back()), 0, packedLight, packedOverlay);
                poseStack.popPose();
                renderVentEdges(poseStack, buffers, texture(drain.sides()), packedLight, packedOverlay);
            } else if (PumpCoverTexture.plan(visual) != null) {
                var pump = PumpCoverTexture.plan(visual);
                renderLayer(poseStack, buffers, texture(pump.front()), 1, packedLight, packedOverlay);
                poseStack.pushPose();
                poseStack.translate(0, 0, -0.01F);
                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                renderLayer(poseStack, buffers, BASE, 0, packedLight, packedOverlay);
                renderLayer(poseStack, buffers, texture(pump.back()), 1, packedLight, packedOverlay);
                poseStack.popPose();
            } else {
                renderSurface(visual, poseStack, buffers, packedLight, packedOverlay);
            }
            poseStack.popPose();
        }
    }

    /** Source BOXES_VALVES: outer front plus four holder faces, with both holder axial faces hidden. */
    private static void renderPressureValve(PoseStack poses, MultiBufferSource buffers,
            Direction direction, PressureValveCoverTexture.Plan valve, int light, int overlay) {
        AABB bounds = TransportAttachmentGeometry.valve(direction).bounds();
        renderValveFace(poses, buffers, bounds, direction, texture(valve.front()), light, overlay);
        for (Direction face : Direction.values()) {
            if (face.getAxis() != direction.getAxis()) {
                renderValveFace(poses, buffers, bounds, face, texture(valve.side()), light, overlay);
            }
        }
    }

    private static void renderValveFace(PoseStack poses, MultiBufferSource buffers, AABB bounds,
            Direction face, ResourceLocation texture, int light, int overlay) {
        double x = (bounds.minX + bounds.maxX) / 2;
        double y = (bounds.minY + bounds.maxY) / 2;
        double z = (bounds.minZ + bounds.maxZ) / 2;
        float width = (float) (face.getAxis() == Direction.Axis.X ? bounds.getZsize() : bounds.getXsize());
        float height = (float) (face.getAxis() == Direction.Axis.Y ? bounds.getZsize() : bounds.getYsize());
        float uCenter = (float) switch (face) {
            case NORTH -> 1 - x;
            case EAST -> 1 - z;
            case WEST -> z;
            default -> x;
        };
        float vCenter = (float) switch (face) {
            case UP -> z;
            case DOWN -> 1 - z;
            default -> 1 - y;
        };
        poses.pushPose();
        poses.translate(x + face.getStepX() * bounds.getXsize() / 2,
            y + face.getStepY() * bounds.getYsize() / 2,
            z + face.getStepZ() * bounds.getZsize() / 2);
        switch (face) {
            case DOWN -> poses.mulPose(Axis.XP.rotationDegrees(90));
            case UP -> poses.mulPose(Axis.XP.rotationDegrees(-90));
            case NORTH -> poses.mulPose(Axis.YP.rotationDegrees(180));
            case SOUTH -> { }
            case WEST -> poses.mulPose(Axis.YP.rotationDegrees(-90));
            case EAST -> poses.mulPose(Axis.YP.rotationDegrees(90));
        }
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
        float du = sprite.getU1() - sprite.getU0(), dv = sprite.getV1() - sprite.getV0();
        float u0 = sprite.getU0() + (uCenter - width / 2) * du;
        float u1 = sprite.getU0() + (uCenter + width / 2) * du;
        float v0 = sprite.getV0() + (vCenter - height / 2) * dv;
        float v1 = sprite.getV0() + (vCenter + height / 2) * dv;
        VertexConsumer vertices = buffers.getBuffer(Sheets.cutoutBlockSheet());
        var pose = poses.last();
        addVertex(pose, vertices, -width / 2, -height / 2, u0, v1, light, overlay);
        addVertex(pose, vertices, width / 2, -height / 2, u1, v1, light, overlay);
        addVertex(pose, vertices, width / 2, height / 2, u1, v0, light, overlay);
        addVertex(pose, vertices, -width / 2, height / 2, u0, v0, light, overlay);
        poses.popPose();
    }

    /** The opaque panel hides the connector front without changing transport connectivity. */
    private static void renderVentEdges(PoseStack poseStack, MultiBufferSource buffers,
            ResourceLocation sides, int packedLight, int packedOverlay) {
        for (int edge = 0; edge < 4; edge++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(90 * edge));
            poseStack.translate(0, 0.5F, -0.005F);
            poseStack.mulPose(Axis.XP.rotationDegrees(-90));
            poseStack.scale(1, 0.01F, 1);
            renderLayer(poseStack, buffers, sides, 0, packedLight, packedOverlay);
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
