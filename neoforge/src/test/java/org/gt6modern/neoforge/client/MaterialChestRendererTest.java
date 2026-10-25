// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MaterialChestLockerVariant;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MaterialChestRendererTest {
    private static final List<Direction> FACINGS = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);

    @Test void storageDispatchBakesOnlySingleChestAndRendersAll120WithTwoAmbientLitMaterialLayers() {
        var layers = new SingleChestModels();
        var renderer = new MassStorageRenderer<MachineBlockEntity>(context(layers));
        int products = 0;
        for (var variant : MaterialChestLockerVariant.all()) {
            if (!variant.chest()) continue;
            products++;
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(variant.entry().id().toString())).get();
            int color = CompleteMaterialAppearance.require(variant.materialId()).argb() | 0xff000000;
            for (var facing : FACINGS) {
                var state = block.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, facing);
                var machine = new MachineBlockEntity(BlockPos.ZERO, state);
                assertEquals(new net.minecraft.world.phys.AABB(-1, 0, -1, 2, 2, 2), renderer.getRenderBoundingBox(machine));
                var poses = new PoseStack(); var before = new org.joml.Matrix4f(poses.last().pose());
                var capture = new Capture();
                renderer.render(machine, 0.5F, poses, capture, 0x00300040, 0x000a000b);
                assertEquals(before, poses.last().pose()); assertEquals(144, capture.seen.size());
                for (int layer = 0; layer < 2; layer++) {
                    var vertices = capture.seen.subList(layer * 72, (layer + 1) * 72);
                    for (var vertex : vertices) {
                        assertSame(RenderType.entityCutout(variant.woodChest()
                            ? (layer == 0 ? MaterialChestRenderer.WOOD_COLORED : MaterialChestRenderer.WOOD_PLAIN)
                            : (layer == 0 ? MaterialChestRenderer.COLORED : MaterialChestRenderer.PLAIN)), vertex.type());
                        assertEquals(layer == 0 ? color : 0xffffffff, vertex.argb());
                        assertEquals(0x00300040, vertex.light(), "GLOWING does not make source Chests emissive");
                        assertEquals(0x000a000b, vertex.overlay());
                    }
                    var lock = vertices.subList(24, 48);
                    double frontEdge = facing == Direction.NORTH ? min(lock, 2) : facing == Direction.SOUTH ? max(lock, 2)
                        : facing == Direction.WEST ? min(lock, 0) : max(lock, 0);
                    assertEquals(facing == Direction.NORTH || facing == Direction.WEST ? 0 : 1, frontEdge, 1e-6);
                    assertEquals(9 / 16D, min(vertices.subList(0, 24), 1), 1e-6);
                    assertEquals(14 / 16D, max(vertices.subList(0, 24), 1), 1e-6);
                    assertEquals(0, min(vertices.subList(48, 72), 1), 1e-6);
                    assertEquals(10 / 16D, max(vertices.subList(48, 72), 1), 1e-6);
                }
            }
        }
        assertEquals(120, products); assertEquals(1, layers.baked);
        // A new resource-reload-owned renderer takes a fresh model, with no cross-instance pose state.
        var reloaded = new MaterialChestRenderer(context(layers)); var capture = new Capture();
        reloaded.render(new PoseStack(), capture, Direction.SOUTH, 0, -1, 37, 0);
        assertEquals(2, layers.baked); assertEquals(144, capture.seen.size());
        for (String tail : List.of("7300183", "7500184", "4000185")) {
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/storage_item/" + tail)).get();
            var empty = new Capture();
            new MassStorageRenderer<MachineBlockEntity>(context(null)).render(
                new MachineBlockEntity(BlockPos.ZERO, block.defaultBlockState()), 0, new PoseStack(), empty, 0, 0);
            assertTrue(empty.seen.isEmpty(), tail + " must not enter the material Chest branch");
        }
    }

    @Test void standaloneLootChestUsesStoneTintAndLootSheetsWithoutJoiningMaterialFamily() {
        var layers = new SingleChestModels();
        var renderer = new MassStorageRenderer<MachineBlockEntity>(context(layers));
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/storage_item/32745")).get();
        int color = CompleteMaterialAppearance.require(org.gt6modern.core.material.MaterialId.gt6Modern("stone")).argb() | 0xff000000;
        for (var facing : FACINGS) {
            var machine = new MachineBlockEntity(BlockPos.ZERO, block.defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, facing));
            assertTrue(MaterialChestLockerVariant.forEntry(machine.entry()).isEmpty());
            assertFalse(machine.isMaterialChest());
            assertEquals(new net.minecraft.world.phys.AABB(-1, 0, -1, 2, 2, 2), renderer.getRenderBoundingBox(machine));
            var poses = new PoseStack(); var before = new org.joml.Matrix4f(poses.last().pose());
            var capture = new Capture();
            renderer.render(machine, 0.5F, poses, capture, 0x00300040, 0x000a000b);
            assertEquals(before, poses.last().pose()); assertEquals(144, capture.seen.size());
            var expected = new Capture();
            new MaterialChestRenderer(ChestRenderer.createSingleBodyLayer().bakeRoot()).render(
                new PoseStack(), expected, facing, 0, color, 0x00300040, 0x000a000b,
                MaterialChestRenderer.LOOT_COLORED, MaterialChestRenderer.LOOT_PLAIN);
            assertEquals(expected.seen, capture.seen);
            for (int i = 0; i < 144; i++) {
                var vertex = capture.seen.get(i);
                assertSame(RenderType.entityCutout(i < 72 ? MaterialChestRenderer.LOOT_COLORED : MaterialChestRenderer.LOOT_PLAIN), vertex.type());
                assertEquals(i < 72 ? color : 0xffffffff, vertex.argb());
                assertEquals(0x00300040, vertex.light()); assertEquals(0x000a000b, vertex.overlay());
            }
        }
        assertEquals(1, layers.baked);
        assertEquals(180, MaterialChestLockerVariant.all().size());
    }

    @Test void sourceCubicLidAndLockShareHingeWhileBodyAndTextureCoordinatesStayStill() {
        assertEquals(0.0F, MaterialChestRenderer.lidAngle(0), 0.0F);
        assertEquals(-(float) Math.PI / 2, MaterialChestRenderer.lidAngle(1), 1e-6);
        assertEquals(-0.875F * (float) Math.PI / 2, MaterialChestRenderer.lidAngle(0.5F), 1e-6);
        var renderer = new MaterialChestRenderer(ChestRenderer.createSingleBodyLayer().bakeRoot());
        var closed = new Capture(); renderer.render(new PoseStack(), closed, Direction.SOUTH, 0, -1, 0, 0);
        for (float openness : new float[]{0.1F, 0.5F, 1}) {
            var open = new Capture(); var poses = new PoseStack(); var before = new org.joml.Matrix4f(poses.last().pose());
            renderer.render(poses, open, Direction.SOUTH, openness, -1, 0, 0);
            assertEquals(before, poses.last().pose());
            float angle = MaterialChestRenderer.lidAngle(openness);
            for (int index = 0; index < 144; index++) {
                var old = closed.seen.get(index); var actual = open.seen.get(index);
                if (index % 72 >= 48) { assertEquals(old, actual); continue; }
                assertEquals(old.x(), actual.x(), 1e-6);
                double y = old.y() - 9 / 16D, z = old.z() - 1 / 16D;
                assertEquals(9 / 16D + y * Math.cos(angle) - z * Math.sin(angle), actual.y(), 1e-6);
                assertEquals(1 / 16D + y * Math.sin(angle) + z * Math.cos(angle), actual.z(), 1e-6);
                assertEquals(old.u(), actual.u()); assertEquals(old.v(), actual.v());
            }
        }
    }

    @Test void actualAnimatedSourceVerticesMatchEveryClosedItemFaceUvIncludingTopBottomAndLatch() throws Exception {
        for (String sheet : List.of("metal", "wood", "loot")) {
        JsonObject model;
        try (var stream = getClass().getResourceAsStream("/assets/gt6modern/models/block/machine/storage_item/" + sheet + "_chest_closed.json")) {
            assertNotNull(stream);
            model = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        var capture = new Capture();
        new MaterialChestRenderer(ChestRenderer.createSingleBodyLayer().bakeRoot())
            .render(new PoseStack(), capture, Direction.NORTH, 0, -1, 0, 0,
                ResourceLocation.parse("gt6modern:textures/block/machine/chests/" + sheet + "_colored.png"),
                ResourceLocation.parse("gt6modern:textures/block/machine/chests/" + sheet + "_plain.png"));
        var elements = model.getAsJsonArray("elements"); assertEquals(6, elements.size());
        for (int index = 0; index < elements.size(); index++) {
            var element = elements.get(index).getAsJsonObject();
            var dynamic = capture.seen.subList(index * 24, (index + 1) * 24);
            for (Direction direction : Direction.values()) {
                var face = element.getAsJsonObject("faces").getAsJsonObject(direction.getName());
                float[] uv = new float[4]; for (int i = 0; i < 4; i++) uv[i] = face.getAsJsonArray("uv").get(i).getAsFloat();
                var textureUv = new BlockFaceUV(uv, face.has("rotation") ? face.get("rotation").getAsInt() : 0);
                for (int vertex = 0; vertex < 4; vertex++) {
                    var info = FaceInfo.fromFacing(direction).getVertexInfo(vertex);
                    float x = coordinate(element, info.xFace, 0), y = coordinate(element, info.yFace, 1), z = coordinate(element, info.zFace, 2);
                    var actual = dynamic.stream().filter(p -> Math.abs(p.x() - x) < 1e-6 && Math.abs(p.y() - y) < 1e-6
                        && Math.abs(p.z() - z) < 1e-6 && Math.abs(p.nx() - direction.getStepX()) < 1e-6
                        && Math.abs(p.ny() - direction.getStepY()) < 1e-6 && Math.abs(p.nz() - direction.getStepZ()) < 1e-6)
                        .findFirst().orElseThrow();
                    assertEquals(textureUv.getU(vertex) / 16F, actual.u(), 1e-6, index + "/" + direction + " U");
                    assertEquals(textureUv.getV(vertex) / 16F, actual.v(), 1e-6, index + "/" + direction + " V");
                }
            }
        }
    }

    }

    private static float coordinate(JsonObject element, int face, int axis) {
        Direction direction = Direction.from3DDataValue(face);
        return element.getAsJsonArray(direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? "to" : "from").get(axis).getAsFloat() / 16F;
    }
    private static double min(List<Seen> vertices, int axis) { return vertices.stream().mapToDouble(v -> axis == 0 ? v.x() : axis == 1 ? v.y() : v.z()).min().orElseThrow(); }
    private static double max(List<Seen> vertices, int axis) { return vertices.stream().mapToDouble(v -> axis == 0 ? v.x() : axis == 1 ? v.y() : v.z()).max().orElseThrow(); }
    private static BlockEntityRendererProvider.Context context(EntityModelSet layers) { return new BlockEntityRendererProvider.Context(null, null, null, null, layers, null); }
    private static final class SingleChestModels extends EntityModelSet {
        int baked;
        @Override public ModelPart bakeLayer(ModelLayerLocation layer) {
            assertEquals(ModelLayers.CHEST, layer); baked++; return ChestRenderer.createSingleBodyLayer().bakeRoot();
        }
    }
    private record Seen(RenderType type, float x, float y, float z, float u, float v,
            int argb, int overlay, int light, float nx, float ny, float nz) { }
    private static final class Capture implements MultiBufferSource, VertexConsumer {
        final List<Seen> seen = new ArrayList<>();
        RenderType type;
        float x, y, z, u, v; int argb, overlay, light;
        @Override public VertexConsumer getBuffer(RenderType value) { type = value; return this; }
        @Override public VertexConsumer addVertex(float a, float b, float c) { x = a; y = b; z = c; return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { argb = (a << 24) | (r << 16) | (g << 8) | b; return this; }
        @Override public VertexConsumer setUv(float a, float b) { u = a; v = b; return this; }
        @Override public VertexConsumer setUv1(int a, int b) { overlay = a | (b << 16); return this; }
        @Override public VertexConsumer setUv2(int a, int b) { light = a | (b << 16); return this; }
        @Override public VertexConsumer setNormal(float nx, float ny, float nz) { seen.add(new Seen(type, x, y, z, u, v, argb, overlay, light, nx, ny, nz)); return this; }
    }
}
