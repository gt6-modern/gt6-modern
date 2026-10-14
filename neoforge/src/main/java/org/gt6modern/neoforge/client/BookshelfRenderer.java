// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

/** The source bookshelf's28 dynamic book cuboids; the wood frame is baked JSON. */
public final class BookshelfRenderer {
    private BookshelfRenderer() {}
    // Geometry and file IDs contain no baked sprites or reload-owned resources.
    // Bound the lazy cache to28slots × the explicit source display tiers below.
    private static final java.util.concurrent.ConcurrentMap<Integer,List<Quad>> MESHES =
        new java.util.concurrent.ConcurrentHashMap<>();

    public static void render(MachineBlockEntity machine, PoseStack poses,
            MultiBufferSource buffers, int light, int overlay) {
        if (machine.bookshelf() == null) return;
        poses.pushPose();
        poses.translate(0.5, 0.5, 0.5);
        Direction facing = machine.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        poses.mulPose(Axis.YP.rotationDegrees(switch (facing) {
            case NORTH -> 0; case EAST -> -90; case SOUTH -> 180; case WEST -> 90;
            default -> throw new IllegalStateException("Bookshelf facing must be horizontal");
        }));
        poses.translate(-0.5, -0.5, -0.5);
        var pose = poses.last();
        for (int slot = 0; slot < 28; slot++) {
            for (Quad quad : quads(slot, machine.bookshelf().displayTier(slot))) {
                var consumer = buffers.getBuffer(RenderType.entityCutout(quad.texture()));
                for (Vertex v : quad.vertices()) {
                    consumer.addVertex(pose, v.x(), v.y(), v.z())
                        .setColor(quad.color()).setUv(v.u(), v.v())
                        .setOverlay(overlay).setLight(light)
                        .setNormal(pose, quad.nx(), quad.ny(), quad.nz());
                }
            }
        }
        poses.popPose();
    }

    record Vertex(float x, float y, float z, float u, float v) {}
    record Quad(int slot, ResourceLocation texture, int color, List<Vertex> vertices,
            float nx, float ny, float nz) {}

    /** Source passes7–34: six-pixel-high, two-pixel-wide books, two faces14slots each. */
    static List<Quad> quads(int slot, int tier) {
        if (slot < 0 || slot >= 28) throw new IndexOutOfBoundsException(slot);
        if (tier == 0) return List.of();
        String stem = textureStem(tier);
        if (stem == null) return List.of();
        return MESHES.computeIfAbsent(tier * 28 + slot, key -> buildQuads(slot, tier, stem));
    }

    private static List<Quad> buildQuads(int slot, int tier, String stem) {
        boolean back = slot >= 14;
        int local = slot % 14, column = local % 7;
        float x0 = (back ? 13 - column * 2 : 1 + column * 2) / 16.0F;
        float x1 = x0 + 2 / 16.0F;
        float y0 = (local < 7 ? 9 : 1) / 16.0F, y1 = y0 + 6 / 16.0F;
        float z0 = (back ? 9 : 2) / 16.0F, z1 = (back ? 14 : 7) / 16.0F;
        ResourceLocation spine = texture(stem, "back"), side = texture(stem, "side");
        int color = color(tier);
        List<Quad> quads = new ArrayList<>(3);
        if (back) {
            quads.add(new Quad(slot, spine, color, List.of(
                vertex(x1,y0,z1,x1,1-y0), vertex(x1,y1,z1,x1,1-y1),
                vertex(x0,y1,z1,x0,1-y1), vertex(x0,y0,z1,x0,1-y0)), 0,0,1));
        } else {
            quads.add(new Quad(slot, spine, color, List.of(
                vertex(x0,y0,z0,1-x0,1-y0), vertex(x0,y1,z0,1-x0,1-y1),
                vertex(x1,y1,z0,1-x1,1-y1), vertex(x1,y0,z0,1-x1,1-y0)), 0,0,-1));
        }
        quads.add(new Quad(slot, side, color, List.of(
            vertex(x0,y0,z1,z1,1-y0), vertex(x0,y1,z1,z1,1-y1),
            vertex(x0,y1,z0,z0,1-y1), vertex(x0,y0,z0,z0,1-y0)), -1,0,0));
        quads.add(new Quad(slot, side, color, List.of(
            vertex(x1,y0,z0,1-z0,1-y0), vertex(x1,y1,z0,1-z0,1-y1),
            vertex(x1,y1,z1,1-z1,1-y1), vertex(x1,y0,z1,1-z1,1-y0)), 1,0,0));
        return List.copyOf(quads);
    }

    private static Vertex vertex(float x,float y,float z,float u,float v) {
        return new Vertex(x,y,z,u,v);
    }

    static String textureStem(int tier) {
        return switch (tier) {
            case 1 -> "book_vanilla";
            case 2 -> "book_enchanted";
            case 3,4,5,6,7,8,9,10,12,48,49 -> "book_colored";
            case 11 -> "book_matdict";
            case 13 -> "book_thaumonomicon";
            case 18 -> "scroll";
            case 25 -> "folder";
            case 26 -> "folder_red";
            case 27 -> "folder_green";
            case 28 -> "folder_blue";
            case 30 -> "record";
            case 34 -> "frame";
            case 43 -> "tablet_computer_metallic";
            case 45 -> "extruder_shape";
            case 53 -> "book_dusty";
            case 54 -> "hard_drive";
            case 55 -> "extruder_simple_shape";
            case 57 -> "tape_white";
            case 58 -> "tape_gray";
            case 59 -> "tape_black";
            case 255 -> "cobblestone";
            default -> null;
        };
    }

    private static ResourceLocation texture(String stem, String face) {
        return stem.equals("cobblestone")
            ? ResourceLocation.withDefaultNamespace("textures/block/cobblestone.png")
            : ResourceLocation.fromNamespaceAndPath("gt6modern", "textures/block/legacy/books/" + stem + "_" + face + ".png");
    }

    /** Loader_Others dye constants; tier12 is the documented logo-free visual substitute. */
    static int color(int tier) {
        return switch (tier) {
            case 3 -> 0xff202020;
            case 5 -> 0xffff0000;
            case 6 -> 0xff00ff00;
            case 7 -> 0xff0000ff;
            case 8 -> 0xff00ffff;
            case 9 -> 0xffff00ff;
            case 10 -> 0xffffff00;
            case 12 -> 0xff000099;
            case 48 -> 0xffff8000;
            case 49 -> 0xff800080;
            default -> 0xffffffff;
        };
    }
}
