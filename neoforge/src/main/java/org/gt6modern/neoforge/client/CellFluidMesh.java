// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.List;
import java.util.ArrayList;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.data.CompleteMaterialAppearance;
import org.gt6modern.neoforge.machine.MachineBlockItem;

/** Source Cell layer mesh selected by its actual portable material and fluid state. */
public final class CellFluidMesh {
    private CellFluidMesh() { }
    public static List<BakedQuad> inventory(ItemStack stack,
            Function<ResourceLocation, TextureAtlasSprite> sprites) {
        return inventory(stack, sprites, fluid -> IClientFluidTypeExtensions.of(fluid.getFluid()));
    }

    /** The same bake inputs can be supplied by a client atlas or a headless mesh fixture. */
    public static List<BakedQuad> inventory(ItemStack stack,
            Function<ResourceLocation, TextureAtlasSprite> sprites,
            Function<FluidStack, IClientFluidTypeExtensions> fluidAppearance) {
        if (!(stack.getItem() instanceof MachineBlockItem item)
                || !item.entry().legacyClass().endsWith("MultiTileEntityCell")) return List.of();
        var fluid = FluidUtil.getFluidHandler(stack).map(handler -> handler.getFluidInTank(0))
            .orElse(FluidStack.EMPTY);
        return bake(MaterialId.parse(item.entry().materialId()), fluid, sprites, fluidAppearance);
    }

    public static List<BakedQuad> bake(MaterialId material, FluidStack fluid,
            Function<ResourceLocation, TextureAtlasSprite> sprites,
            Function<FluidStack, IClientFluidTypeExtensions> fluidAppearance) {
        int color = CompleteMaterialAppearance.display(material).argb();
        boolean glow = RuleMaterialProfiles.require(material).hasProperty("GLOWING");
        var appearance = fluid.isEmpty() ? null : fluidAppearance.apply(fluid);
        int[][] boxes = {{5,1,6,11,11,10}, {6,1,5,10,11,11}, {6,0,6,10,12,10}};
        var result = new ArrayList<BakedQuad>();
        for (int[] box : boxes) for (var direction : Direction.values()) {
            String face = direction == Direction.UP ? "top" : direction == Direction.DOWN ? "bottom" : "sides";
            if (direction.getAxis() != Direction.Axis.Y) {
                result.add(quad(box, direction, color, 0, glow, sprites.apply(texture("colored/insides"))));
                result.add(quad(box, direction, -1, -1, false, sprites.apply(texture("overlay/insides"))));
                if (appearance != null) result.add(quad(box, direction, appearance.getTintColor(fluid), 1,
                    false, fluid.getFluidType().getLightLevel(fluid) * 16,
                    sprites.apply(appearance.getStillTexture(fluid))));
            }
            result.add(quad(box, direction, color, 0, glow, sprites.apply(texture("colored/" + face))));
            result.add(quad(box, direction, -1, -1, false, sprites.apply(texture("overlay/" + face))));
        }
        return List.copyOf(result);
    }

    private static ResourceLocation texture(String layer) {
        return ResourceLocation.fromNamespaceAndPath("gt6modern", "block/machine/cell/" + layer);
    }

    private static BakedQuad quad(int[] box, Direction direction, int color, int tint,
            boolean glow, TextureAtlasSprite sprite) {
        return quad(box, direction, color, tint, glow, glow ? 0x00f000f0 : 0, sprite);
    }

    private static BakedQuad quad(int[] box, Direction direction, int color, int tint,
            boolean glow, int minimumLight, TextureAtlasSprite sprite) {
        float x1=box[0]/16F, y1=box[1]/16F, z1=box[2]/16F;
        float x2=box[3]/16F, y2=box[4]/16F, z2=box[5]/16F;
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
        builder.setTintIndex(tint);
        builder.setShade(!glow);
        builder.setHasAmbientOcclusion(!glow);
        for (float[] vertex : vertices) {
            float u = direction.getAxis() == Direction.Axis.X ? vertex[2] : vertex[0];
            float v = direction.getAxis() == Direction.Axis.Y ? vertex[2] : 1 - vertex[1];
            builder.addVertex(vertex[0], vertex[1], vertex[2])
                .setColor((color >>> 16) & 255, (color >>> 8) & 255, color & 255, color >>> 24)
                .setUv(sprite.getU(u), sprite.getV(v)).setLight(minimumLight)
                .setNormal(direction.getStepX(), direction.getStepY(), direction.getStepZ());
        }
        return builder.bakeQuad();
    }
}
