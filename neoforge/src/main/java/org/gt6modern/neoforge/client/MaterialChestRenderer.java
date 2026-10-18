// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MaterialChestLockerVariant;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.CatalogChestRuntime;

/** The source single chest's two sheets and moving lid; no double-chest or holiday behavior. */
public final class MaterialChestRenderer {
    static final ResourceLocation COLORED = ResourceLocation.parse("gt6modern:textures/block/machine/chests/metal_colored.png");
    static final ResourceLocation PLAIN = ResourceLocation.parse("gt6modern:textures/block/machine/chests/metal_plain.png");
    static final ResourceLocation WOOD_COLORED = ResourceLocation.parse("gt6modern:textures/block/machine/chests/wood_colored.png");
    static final ResourceLocation WOOD_PLAIN = ResourceLocation.parse("gt6modern:textures/block/machine/chests/wood_plain.png");
    static final ResourceLocation LOOT_COLORED = ResourceLocation.parse("gt6modern:textures/block/machine/chests/loot_colored.png");
    static final ResourceLocation LOOT_PLAIN = ResourceLocation.parse("gt6modern:textures/block/machine/chests/loot_plain.png");
    private final ModelPart bottom;
    private final ModelPart lid;
    private final ModelPart lock;

    public MaterialChestRenderer(BlockEntityRendererProvider.Context context) {
        this(context.bakeLayer(ModelLayers.CHEST));
    }

    MaterialChestRenderer(ModelPart root) {
        bottom = root.getChild("bottom");
        lid = root.getChild("lid");
        lock = root.getChild("lock");
        // Reuse the vanilla cubes/64x64 UVs, but restore the source coordinate system.
        // Modern vanilla moved the pivot and inverted Y/Z without converting this legacy sheet.
        bottom.setPos(0, 0, 0);
        lid.setPos(0, 0, 0);
        lock.setPos(0, 0, 0);
    }

    public void render(MachineBlockEntity machine, float partialTick, PoseStack poses,
            MultiBufferSource buffers, int light, int overlay) {
        if (CatalogChestRuntime.isLootChest(machine.entry())) {
            render(poses, buffers, machine.facing(), machine.materialChestLid(partialTick),
                CompleteMaterialAppearance.require(org.gt6modern.core.material.MaterialId.parse(machine.entry().materialId())).argb(),
                light, overlay, LOOT_COLORED, LOOT_PLAIN);
            return;
        }
        var variant = MaterialChestLockerVariant.forEntry(machine.entry()).orElseThrow();
        render(poses, buffers, machine.facing(), machine.materialChestLid(partialTick),
            CompleteMaterialAppearance.require(variant.materialId()).argb(), light, overlay, variant.woodChest());
    }

    void render(PoseStack poses, MultiBufferSource buffers, Direction facing, float openness,
            int materialColor, int light, int overlay) {
        render(poses, buffers, facing, openness, materialColor, light, overlay, false);
    }

    void render(PoseStack poses, MultiBufferSource buffers, Direction facing, float openness,
            int materialColor, int light, int overlay, boolean wood) {
        render(poses, buffers, facing, openness, materialColor, light, overlay,
            wood ? WOOD_COLORED : COLORED, wood ? WOOD_PLAIN : PLAIN);
    }

    void render(PoseStack poses, MultiBufferSource buffers, Direction facing, float openness,
            int materialColor, int light, int overlay, ResourceLocation colored, ResourceLocation plain) {
        poses.pushPose();
        try {
            poses.translate(0.5F, 0.5F, 0.5F);
            poses.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
            poses.translate(-0.5F, -0.5F, -0.5F);
            poses.translate(0, 1, 1);
            poses.scale(1, -1, -1);
            float angle = lidAngle(openness);
            // Neither sheet is emissive, including the source GLOWING materials.
            renderLayer(poses, buffers.getBuffer(RenderType.entityCutout(colored)), angle, materialColor | 0xff000000, light, overlay);
            renderLayer(poses, buffers.getBuffer(RenderType.entityCutout(plain)), angle, 0xffffffff, light, overlay);
        } finally {
            poses.popPose();
        }
    }

    static float lidAngle(float openness) {
        float closed = 1 - openness;
        return -(1 - closed * closed * closed) * (float) (Math.PI / 2);
    }

    private void renderLayer(PoseStack poses, VertexConsumer vertices, float angle, int color, int light, int overlay) {
        poses.pushPose();
        poses.translate(0, 7 / 16F, 15 / 16F);
        poses.mulPose(Axis.XP.rotation(angle));
        poses.pushPose();
        poses.translate(0, -5 / 16F, -14 / 16F);
        lid.render(poses, vertices, light, overlay, color);
        poses.popPose();
        poses.translate(0, 0, -29 / 16F);
        lock.render(poses, vertices, light, overlay, color);
        poses.popPose();

        poses.pushPose();
        poses.translate(0, 6 / 16F, 0);
        bottom.render(poses, vertices, light, overlay, color);
        poses.popPose();
    }
}
