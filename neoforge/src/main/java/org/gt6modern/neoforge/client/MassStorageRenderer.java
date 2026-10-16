// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.MassStorageDisplayState;
import org.gt6modern.neoforge.machine.CatalogMassStorageRuntime;

/** Renders static numeric display and filter item for legacy mass storage machines. */
public final class MassStorageRenderer<T extends BlockEntity>
    implements BlockEntityRenderer<T> {


    private final SideAttachmentRenderer<T> coversRenderer;
    private final BlockEntityRendererProvider.Context context;
    private MaterialChestRenderer chestRenderer;
    private final Font font;
    private final ItemRenderer itemRenderer;

    public MassStorageRenderer(BlockEntityRendererProvider.Context context) {
        this.context = context;
        this.coversRenderer = new SideAttachmentRenderer<>(context);
        this.font = context.getFont();
        this.itemRenderer = context.getItemRenderer();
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
        coversRenderer.render(
            blockEntity,
            partialTick,
            poseStack,
            buffers,
            packedLight,
            packedOverlay
        );
        if (!(blockEntity instanceof MachineBlockEntity machine)) {
            return;
        }
        if (org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(machine.entry())
                .filter(org.gt6modern.core.machine.MaterialChestLockerVariant::chest).isPresent()) {
            if (chestRenderer == null) chestRenderer = new MaterialChestRenderer(context);
            chestRenderer.render(machine, partialTick, poseStack, buffers, packedLight, packedOverlay);
            return;
        }
        if (machine.bookshelf() != null) {
            BookshelfRenderer.render(machine, poseStack, buffers, packedLight, packedOverlay);
            return;
        }
        if (machine.bottleCrate() != null) {
            BottleCrateRenderer.render(machine.bottleCrate(), poseStack, buffers, packedLight, packedOverlay);
            return;
        }
        MassStorageDisplayState display = machine.massStorageDisplay();
        if (display == null) {
            return;
        }
        if (display.sealed()) {
            renderDuctTape(poseStack, buffers, packedLight, packedOverlay);
            return;
        }
        renderUnsealed(machine, display, poseStack, buffers, packedLight, packedOverlay);
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(T blockEntity) {
        if (blockEntity instanceof MachineBlockEntity machine
                && org.gt6modern.core.machine.MaterialChestLockerVariant.forEntry(machine.entry())
                    .filter(org.gt6modern.core.machine.MaterialChestLockerVariant::chest).isPresent()) {
            // Same single-chest envelope as vanilla: the open lid rises above and behind the block.
            var pos = blockEntity.getBlockPos();
            return net.minecraft.world.phys.AABB.encapsulatingFullBlocks(pos.offset(-1, 0, -1), pos.offset(1, 1, 1));
        }
        return BlockEntityRenderer.super.getRenderBoundingBox(blockEntity);
    }

    private static void renderDuctTape(
        PoseStack poseStack,
        MultiBufferSource buffers,
        int packedLight,
        int packedOverlay
    ) {
        ResourceLocation tape = ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            "block/machine/mass_storage/duct_tape"
        );
        TextureAtlasSprite sprite = Minecraft.getInstance()
            .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
            .apply(tape);
        VertexConsumer vertices = buffers.getBuffer(Sheets.cutoutBlockSheet());
        for (Direction direction : Direction.values()) {
            poseStack.pushPose();
            try {
                transformFace(
                    poseStack,
                    direction,
                    0.501F
                );
                PoseStack.Pose pose = poseStack.last();
                addVertex(pose, vertices, -0.5F, -0.5F, sprite.getU0(), sprite.getV1(), packedLight, packedOverlay);
                addVertex(pose, vertices, 0.5F, -0.5F, sprite.getU1(), sprite.getV1(), packedLight, packedOverlay);
                addVertex(pose, vertices, 0.5F, 0.5F, sprite.getU1(), sprite.getV0(), packedLight, packedOverlay);
                addVertex(pose, vertices, -0.5F, 0.5F, sprite.getU0(), sprite.getV0(), packedLight, packedOverlay);
            } finally {
                poseStack.popPose();
            }
        }
    }

    private void renderUnsealed(
        MachineBlockEntity machine,
        MassStorageDisplayState display,
        PoseStack poseStack,
        MultiBufferSource buffers,
        int packedLight,
        int packedOverlay
    ) {
        Direction front = machine.getBlockState()
            .getValue(HorizontalDirectionalBlock.FACING);
        ItemStack filter = display.filterStack();
        if (filter.isEmpty()) {
            return;
        }
        if (hiddenByCover(machine, front)) {
            return;
        }
        MachineCatalogEntry entry = machine.entry();
        MassStorageDisplayFormat.Display fmt = formatFor(entry, display);
        poseStack.pushPose();
        try {
            transformFace(poseStack, front, MassStorageDisplayFormat.frontDepth(
                machine.attachments().visibleVisuals(true)
                    .containsKey(AttachmentDirections.attachmentSide(front))));
            renderFilter(poseStack, buffers, filter, machine.getLevel(), packedLight, packedOverlay);
            renderText(poseStack, buffers, fmt, LightTexture.FULL_BRIGHT);
        } finally {
            poseStack.popPose();
        }
    }

    private static boolean hiddenByCover(
        MachineBlockEntity machine,
        Direction front
    ) {
        var visuals = machine.attachments()
            .visibleVisuals(true);
        AttachmentVisual visual = visuals.get(
            AttachmentDirections.attachmentSide(front)
        );
        if (visual == null) {
            return false;
        }
        AttachmentId id = visual.id();
        return AttachmentId.gt6Modern("cover_crafting").equals(id)
            || AttachmentId.gt6Modern("cover_texture_multi_1000").equals(id)
            || AttachmentId.gt6Modern("cover_texture_multi_1028").equals(id);
    }



    private void renderFilter(
        PoseStack poseStack,
        MultiBufferSource buffers,
        ItemStack filter,
        net.minecraft.world.level.Level level,
        int packedLight,
        int packedOverlay
    ) {
        poseStack.pushPose();
        try {
            poseStack.translate(0.0F, -0.125F, 0.0F);
            poseStack.scale(0.5F, 0.5F, 0.001F);
            itemRenderer.renderStatic(
                filter,
                ItemDisplayContext.GUI,
                LightTexture.FULL_BRIGHT,
                packedOverlay,
                poseStack,
                buffers,
                level,
                0
            );
        } finally {
            poseStack.popPose();
        }
    }

    private void renderText(
        PoseStack poseStack,
        MultiBufferSource buffers,
        MassStorageDisplayFormat.Display fmt,
        int packedLight
    ) {
        String cells = fmt.cells();
        int columns = fmt.columns();
        int argb = 0xFF000000 | fmt.rgb();
        float cellWidth = (fmt.xEnd() - fmt.xStart()) / columns;
        float cellHeight = fmt.yEnd() - fmt.yStart();
        float y = 1.0F - fmt.yEnd();
        for (int i = 0; i < cells.length() && i < columns; i++) {
            char glyph = cells.charAt(i);
            if (glyph == ' ') {
                continue;
            }
            String text = String.valueOf(glyph);
            float charWidth = font.width(text);
            if (charWidth <= 0.0F) {
                continue;
            }
            float scale = Math.min(
                cellWidth / charWidth,
                cellHeight / font.lineHeight
            );
            float x = fmt.xStart() + i * cellWidth
                + (cellWidth - charWidth * scale) / 2.0F;
            float yOffset = y
                + (cellHeight - font.lineHeight * scale) / 2.0F;
            poseStack.pushPose();
            try {
                poseStack.translate(x - 0.5F, 0.5F - yOffset, 0.0F);
                poseStack.scale(scale, -scale, 1.0F);
                font.drawInBatch(
                    Component.literal(text).getVisualOrderText(),
                    0.0F,
                    0.0F,
                    argb,
                    false,
                    poseStack.last().pose(),
                    buffers,
                    Font.DisplayMode.NORMAL,
                    0,
                    packedLight
                );
            } finally {
                poseStack.popPose();
            }
        }
    }

    private static MassStorageDisplayFormat.Display formatFor(
        MachineCatalogEntry entry,
        MassStorageDisplayState display
    ) {
        int legacyId = tailId(entry);
        int capacity = CatalogMassStorageRuntime.capacityFor(entry);
        return MassStorageDisplayFormat.format(
            legacyId,
            display.whole(),
            capacity
        );
    }

    private static int tailId(MachineCatalogEntry entry) {
        String id = entry.id().toString();
        int slash = id.lastIndexOf('/');
        String tail = slash >= 0 ? id.substring(slash + 1) : id;
        try {
            return Integer.parseInt(tail);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private static void transformFace(
        PoseStack poseStack,
        Direction direction,
        float offset
    ) {
        poseStack.translate(
            0.5F + direction.getStepX() * offset,
            0.5F + direction.getStepY() * offset,
            0.5F + direction.getStepZ() * offset
        );
        switch (direction) {
            case DOWN -> poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            case UP -> poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            case NORTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            case SOUTH -> { }
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
            case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        }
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
}
