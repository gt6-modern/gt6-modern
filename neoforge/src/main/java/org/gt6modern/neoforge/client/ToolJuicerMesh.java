// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.gt6modern.core.fluid.FluidId;

/** Source Juicer shell and fluid surface; skeleton for mesh RED tests. */
public final class ToolJuicerMesh {
    public record FluidSurface(TextureAtlasSprite sprite, int argb) { }
    private ToolJuicerMesh() { }
    public static List<BakedQuad> bake(Optional<FluidId> display, int ceramicArgb,
            Function<String, TextureAtlasSprite> textures, Function<FluidId, FluidSurface> fluids) {
        var quads = new ArrayList<BakedQuad>();
        layer(quads, textures, "insides", "sides", "top", ceramicArgb,
            2, 0, 2, 4, 4, 14, Direction.EAST, Direction.WEST);
        layer(quads, textures, "insides", "sides", "top", ceramicArgb,
            12, 0, 2, 14, 4, 14, Direction.WEST, Direction.EAST);
        layer(quads, textures, "insides", "sides", "top", ceramicArgb,
            2, 0, 2, 14, 4, 4, Direction.SOUTH, Direction.NORTH);
        layer(quads, textures, "insides", "sides", "top", ceramicArgb,
            2, 0, 12, 14, 4, 14, Direction.NORTH, Direction.SOUTH);
        texturedFace(quads, Direction.UP, 2, 0, 2, 14, 1, 14, ceramicArgb, textures, "top");
        texturedFace(quads, Direction.DOWN, 2, 0, 2, 14, 1, 14, ceramicArgb, textures, "bottom");
        texturedFace(quads, Direction.UP, 6, 0, 6, 10, 7, 10, ceramicArgb, textures, "middletop");
        for (Direction side : Direction.Plane.HORIZONTAL)
            texturedFace(quads, side, 6, 0, 6, 10, 7, 10, ceramicArgb, textures, "middleside");
        display.ifPresent(fluid -> {
            var surface = fluids.apply(fluid);
            quads.add(face(Direction.UP, 2, 0, 2, 14, 3, 14, surface.argb(), surface.sprite()));
        });
        return List.copyOf(quads);
    }

    private static void layer(List<BakedQuad> quads, Function<String, TextureAtlasSprite> textures,
            String inside, String outside, String top, int color, float x1, float y1, float z1,
            float x2, float y2, float z2, Direction insideFace, Direction outsideFace) {
        texturedFace(quads, insideFace, x1, y1, z1, x2, y2, z2, color, textures, inside);
        texturedFace(quads, outsideFace, x1, y1, z1, x2, y2, z2, color, textures, outside);
        texturedFace(quads, Direction.UP, x1, y1, z1, x2, y2, z2, color, textures, top);
    }
    private static void texturedFace(List<BakedQuad> quads, Direction side,
            float x1, float y1, float z1, float x2, float y2, float z2, int color,
            Function<String, TextureAtlasSprite> textures, String name) {
        String prefix = "gt6modern:block/legacy/machines/tools/juicer/";
        quads.add(face(side, x1, y1, z1, x2, y2, z2, color, textures.apply(prefix + "colored/" + name)));
        quads.add(face(side, x1, y1, z1, x2, y2, z2, -1, textures.apply(prefix + "overlay/" + name)));
    }
    private static BakedQuad face(Direction side, float x1, float y1, float z1,
            float x2, float y2, float z2, int color, TextureAtlasSprite sprite) {
        x1 /= 16; y1 /= 16; z1 /= 16; x2 /= 16; y2 /= 16; z2 /= 16;
        float[][] vertices = switch (side) {
            case DOWN -> new float[][]{{x1,y1,z2},{x1,y1,z1},{x2,y1,z1},{x2,y1,z2}};
            case UP -> new float[][]{{x1,y2,z1},{x1,y2,z2},{x2,y2,z2},{x2,y2,z1}};
            case NORTH -> new float[][]{{x2,y1,z1},{x1,y1,z1},{x1,y2,z1},{x2,y2,z1}};
            case SOUTH -> new float[][]{{x1,y1,z2},{x2,y1,z2},{x2,y2,z2},{x1,y2,z2}};
            case WEST -> new float[][]{{x1,y1,z1},{x1,y1,z2},{x1,y2,z2},{x1,y2,z1}};
            case EAST -> new float[][]{{x2,y1,z2},{x2,y1,z1},{x2,y2,z1},{x2,y2,z2}};
        };
        var builder = new QuadBakingVertexConsumer();
        builder.setDirection(side); builder.setSprite(sprite); builder.setShade(true); builder.setHasAmbientOcclusion(false);
        for (float[] vertex : vertices) {
            float u = side.getAxis() == Direction.Axis.X ? vertex[2] : vertex[0];
            float v = side.getAxis() == Direction.Axis.Y ? vertex[2] : 1 - vertex[1];
            builder.addVertex(vertex[0], vertex[1], vertex[2])
                .setColor((color >>> 16) & 255, (color >>> 8) & 255, color & 255, color >>> 24)
                .setUv(sprite.getU(u), sprite.getV(v)).setLight(0)
                .setNormal(side.getStepX(), side.getStepY(), side.getStepZ());
        }
        return builder.bakeQuad();
    }
}
