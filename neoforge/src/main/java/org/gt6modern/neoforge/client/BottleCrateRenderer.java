// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.gt6modern.neoforge.machine.CatalogBottleCrateRuntime;

/** Source BottleCrate render passes 9–35, using actual inventory contents and modern fluid appearance. */
public final class BottleCrateRenderer {
    private BottleCrateRenderer() {}

    public static void render(CatalogBottleCrateRuntime crate, PoseStack poseStack, MultiBufferSource buffers,
            int light, int overlay) {
        TextureAtlasSprite sides = sprite(texture("bottle_sides"));
        TextureAtlasSprite top = sprite(texture("bottle_top"));
        TextureAtlasSprite cap = sprite(texture("bottle_cap"));
        for (int slot = 0; slot < CatalogBottleCrateRuntime.SLOT_COUNT; slot++) {
            ItemStack stack = crate.getItem(slot);
            if (stack.isEmpty()) continue;
            float x = 1 + 5 * (slot % 3), z = 1 + 5 * (slot / 3);
            if (!stack.is(Items.GLASS_BOTTLE)) {
                FluidStack contents = FluidUtil.getFluidHandler(stack.copyWithCount(1))
                    .map(handler -> handler.getFluidInTank(0)).orElse(FluidStack.EMPTY);
                if (contents.isEmpty()) contents = new FluidStack(Fluids.WATER, 250);
                IClientFluidTypeExtensions appearance = IClientFluidTypeExtensions.of(contents.getFluid());
                int color = appearance.getTintColor(contents);
                PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
                if (potion != null) color = 0xff000000 | potion.getColor();
                if (stack.is(Items.EXPERIENCE_BOTTLE)) color = 0xff000000 | new PotionContents(Potions.LEAPING).getColor();
                TextureAtlasSprite fluid = sprite(appearance.getStillTexture(contents));
                box(poseStack, buffers.getBuffer(Sheets.translucentCullBlockSheet()),
                    x + 0.16F, 1, z + 0.16F, x + 4 - 0.16F, 12, z + 4 - 0.16F,
                    fluid, fluid, color, light, overlay);
            }
            VertexConsumer glass = buffers.getBuffer(Sheets.cutoutBlockSheet());
            box(poseStack, glass, x + 0.08F, 1, z + 0.08F, x + 4 - 0.08F, 13, z + 4 - 0.08F,
                sides, top, -1, light, overlay);
            box(poseStack, glass, x + 1, 13, z + 1, x + 3, 16, z + 3,
                sides, cap, -1, light, overlay);
        }
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("gt6modern", "block/machine/bottle_crate/" + name);
    }
    private static TextureAtlasSprite sprite(ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }
    private static void box(PoseStack poses, VertexConsumer output, float x1, float y1, float z1,
            float x2, float y2, float z2, TextureAtlasSprite sides, TextureAtlasSprite top,
            int color, int light, int overlay) {
        x1 /= 16; y1 /= 16; z1 /= 16; x2 /= 16; y2 /= 16; z2 /= 16;
        for (Direction side : Direction.values()) {
            if (side == Direction.DOWN) continue;
            float[][] points = switch (side) {
                case UP -> new float[][]{{x1,y2,z1},{x1,y2,z2},{x2,y2,z2},{x2,y2,z1}};
                case NORTH -> new float[][]{{x2,y1,z1},{x1,y1,z1},{x1,y2,z1},{x2,y2,z1}};
                case SOUTH -> new float[][]{{x1,y1,z2},{x2,y1,z2},{x2,y2,z2},{x1,y2,z2}};
                case WEST -> new float[][]{{x1,y1,z1},{x1,y1,z2},{x1,y2,z2},{x1,y2,z1}};
                case EAST -> new float[][]{{x2,y1,z2},{x2,y1,z1},{x2,y2,z1},{x2,y2,z2}};
                default -> throw new IllegalStateException();
            };
            TextureAtlasSprite texture = side == Direction.UP ? top : sides;
            for (float[] point : points) {
                // Legacy block textures use absolute block-local UVs; the CC0 sheet contains all three columns.
                float u = side.getAxis() == Direction.Axis.X ? point[2] : point[0];
                float v = side == Direction.UP ? point[2] : 1 - point[1];
                output.addVertex(poses.last(), point[0], point[1], point[2]).setColor(color)
                    .setUv(texture.getU(u), texture.getV(v)).setOverlay(overlay).setLight(light)
                    .setNormal(poses.last(), side.getStepX(), side.getStepY(), side.getStepZ());
            }
        }
    }
}
