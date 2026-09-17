// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import org.gt6modern.core.multiblock.MultiblockFormationVisuals;
import org.gt6modern.core.multiblock.MultiblockStructureDefinition;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.MultiblockStructureRuntime;

/**
 * Client structure-outline rendering for multiblock controllers (H03 S10).
 *
 * <p>Legacy anchor: once a controller was formed, the composed box was only
 * implied by per-part texture switching. The port adds an explicit outline of
 * the structure bounds while the player's crosshair is on a multiblock
 * controller: green for formed, red for unformed. Geometry comes from pure
 * core code ({@link MultiblockFormationVisuals#outlineEdges}); formed state is
 * the server-authoritative {@code machine_state}/formed channel. No gameplay
 * logic depends on this renderer.</p>
 */
public final class MultiblockOutlineRenderer {

    private static final int FORMED_COLOR = 0xFF3FFF5F;
    private static final int UNFORMED_COLOR = 0xFFFF4040;

    private MultiblockOutlineRenderer() {
    }

    public static void onRenderLevel(net.neoforged.neoforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() != net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        HitResult hit = minecraft.hitResult;
        if (!(hit instanceof BlockHitResult blockHit) || blockHit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockEntity blockEntity = minecraft.level != null
            ? minecraft.level.getBlockEntity(blockHit.getBlockPos()) : null;
        if (!(blockEntity instanceof MachineBlockEntity machine)
                || !machine.isMultiblockController()) {
            return;
        }
        MultiblockStructureDefinition definition = machine.multiblockDefinition();
        if (definition == null) {
            return;
        }
        boolean formed = machine.multiblockFormedState() != null
            && machine.multiblockFormedState().formed();
        int color = formed ? FORMED_COLOR : UNFORMED_COLOR;

        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        BlockPos controllerPos = blockHit.getBlockPos();
        Direction facing = machine.getBlockState().hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)
            ? machine.getBlockState().getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)
            : Direction.NORTH;

        for (MultiblockFormationVisuals.Edge edge : MultiblockFormationVisuals
                .outlineEdges(MultiblockFormationVisuals.boundsOf(definition))) {
            drawEdge(lines, poseStack, camera, controllerPos, facing, edge, color);
        }
        buffers.endBatch(RenderType.lines());
    }

    private static void drawEdge(VertexConsumer lines, PoseStack poseStack, Vec3 camera,
                                 BlockPos controllerPos, Direction facing,
                                 MultiblockFormationVisuals.Edge edge, int argb) {
        Vec3 a = toWorld(controllerPos, facing, edge.a()).subtract(camera);
        Vec3 b = toWorld(controllerPos, facing, edge.b()).subtract(camera);
        Vec3 direction = b.subtract(a);
        double length = direction.length();
        float nx = length == 0 ? 0f : (float) (direction.x / length);
        float ny = length == 0 ? 0f : (float) (direction.y / length);
        float nz = length == 0 ? 1f : (float) (direction.z / length);
        vertex(lines, poseStack, a, argb, nx, ny, nz);
        vertex(lines, poseStack, b, argb, nx, ny, nz);
    }

    private static Vec3 toWorld(BlockPos controllerPos, Direction facing,
                                MultiblockFormationVisuals.Corner corner) {
        BlockPos pos = MultiblockStructureRuntime.offset(
            controllerPos, facing, corner.dx(), corner.dy(), corner.dz());
        return new Vec3(pos.getX(), pos.getY(), pos.getZ());
    }

    private static void vertex(VertexConsumer lines, PoseStack poseStack, Vec3 pos,
                               int argb, float nx, float ny, float nz) {
        lines.addVertex(poseStack.last(), (float) pos.x, (float) pos.y, (float) pos.z)
            .setColor(argb)
            .setNormal(nx, ny, nz);
    }
}
