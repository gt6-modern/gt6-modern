// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.List;
import java.util.ArrayList;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;

/** Read-only source coin relief, baked per immutable E04 coin state. */
public final class CoinPatternMesh {
    private CoinPatternMesh() { }

    public static List<BakedQuad> inventory(ItemStack stack, TextureAtlasSprite face,
                                          TextureAtlasSprite side) {
        return inventory(CoinItemStateAdapter.read(stack).orElse(null), face, side);
    }

    public static List<BakedQuad> inventory(@Nullable CoinItemState state, TextureAtlasSprite face,
                                          TextureAtlasSprite side) {
        int color = state == null ? -1 : CompleteMaterialAppearance.display(state.materialId()).argb();
        List<BakedQuad> quads = new ArrayList<>();
        for (int row = 0; row < 16; row++) for (int bit = 0; bit < 16; bit++) {
            int relief = relief(state, row, bit);
            if (relief == 3) continue;
            float x1 = row / 16.0F, z1 = bit / 16.0F;
            float x2 = (row + 1) / 16.0F, z2 = (bit + 1) / 16.0F;
            float y1 = 7 / 16.0F, y2 = 9 / 16.0F - relief / 64.0F;
            for (Direction direction : Direction.values()) {
                int nextRow = row + direction.getStepX(), nextBit = bit + direction.getStepZ();
                if (direction.getAxis() != Direction.Axis.Y && nextRow >= 0 && nextRow < 16
                        && nextBit >= 0 && nextBit < 16 && relief(state, nextRow, nextBit) <= relief) continue;
                quads.add(face(direction, x1, y1, z1, x2, y2, z2, color,
                    direction.getAxis() == Direction.Axis.Y ? face : side));
            }
        }
        return List.copyOf(quads);
    }

    /** Source face0 bit subtracts one unit; face1 bit subtracts two, both cut a hole. */
    private static int relief(@Nullable CoinItemState state, int row, int bit) {
        return state == null ? 0 : ((state.frontRows().get(row) >>> bit) & 1)
            + (((state.backRows().get(row) >>> bit) & 1) * 2);
    }

    private static BakedQuad face(Direction direction, float x1, float y1, float z1,
            float x2, float y2, float z2, int color, TextureAtlasSprite sprite) {
        float[][] vertices = switch (direction) {
            case DOWN -> new float[][]{{x1,y1,z2},{x1,y1,z1},{x2,y1,z1},{x2,y1,z2}};
            case UP -> new float[][]{{x1,y2,z1},{x1,y2,z2},{x2,y2,z2},{x2,y2,z1}};
            case NORTH -> new float[][]{{x2,y1,z1},{x1,y1,z1},{x1,y2,z1},{x2,y2,z1}};
            case SOUTH -> new float[][]{{x1,y1,z2},{x2,y1,z2},{x2,y2,z2},{x1,y2,z2}};
            case WEST -> new float[][]{{x1,y1,z1},{x1,y1,z2},{x1,y2,z2},{x1,y2,z1}};
            case EAST -> new float[][]{{x2,y1,z2},{x2,y1,z1},{x2,y2,z1},{x2,y2,z2}};
        };
        var builder = new QuadBakingVertexConsumer();
        builder.setDirection(direction);
        builder.setSprite(sprite);
        builder.setShade(true);
        builder.setHasAmbientOcclusion(true);
        for (float[] vertex : vertices) {
            float u = direction.getAxis() == Direction.Axis.X ? vertex[2] : vertex[0];
            float v = direction.getAxis() == Direction.Axis.Y ? vertex[2] : 1 - vertex[1];
            builder.addVertex(vertex[0], vertex[1], vertex[2])
                .setColor((color >>> 16) & 255, (color >>> 8) & 255, color & 255, color >>> 24)
                .setUv(sprite.getU(u), sprite.getV(v))
                .setNormal(direction.getStepX(), direction.getStepY(), direction.getStepZ());
        }
        return builder.bakeQuad();
    }

    public static List<BakedQuad> world(CoinItemState state, List<Integer> piles,
                                       TextureAtlasSprite face, TextureAtlasSprite side) {
        List<BakedQuad> quads = new ArrayList<>();
        int color = CompleteMaterialAppearance.display(state.materialId()).argb();
        for (int cell = 0; cell < 16; cell++) {
            int count = piles.get(cell);
            if (count == 0) continue;
            float originX = (cell / 4) / 4.0F, originZ = (cell % 4) / 4.0F;
            for (int row = 0; row < 16; row++) for (int bit = 0; bit < 16; bit++) {
                int relief = relief(state, row, bit);
                if (relief == 3) continue;
                float x1 = originX + row / 64.0F, x2 = x1 + 1 / 64.0F;
                float z1 = originZ + bit / 64.0F, z2 = z1 + 1 / 64.0F;
                float y1 = relief / 64.0F, y2 = Math.max(1 / 16.0F, count / 16.0F) - relief / 64.0F;
                for (Direction direction : Direction.values()) {
                    int nextRow = row + direction.getStepX(), nextBit = bit + direction.getStepZ();
                    if (direction.getAxis() != Direction.Axis.Y && nextRow >= 0 && nextRow < 16
                            && nextBit >= 0 && nextBit < 16 && relief(state, nextRow, nextBit) <= relief) continue;
                    quads.add(face(direction, x1, y1, z1, x2, y2, z2, color,
                        direction.getAxis() == Direction.Axis.Y ? face : side));
                }
            }
        }
        return List.copyOf(quads);
    }
}
