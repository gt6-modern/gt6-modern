// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FoodBaleIdentityGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void eachSourceBaleKeepsVarietyThroughPlacementAndDropsButReorientsOnPlacement(GameTestHelper helper) {
        // Replacing the actual block with a stateless block, dropping its variant, or reusing
        // an old axis instead of the clicked face breaks this real BlockItem -> world -> drop path.
        var level = helper.getLevel();
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        for (String path : new String[] {"bale_crop", "bale_grass"}) {
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("gt6modern", path));
            require(item instanceof BlockItem, "Source bale has no actual BlockItem: " + path);
            for (int variant = 0; variant < 4; variant++) {
                for (var face : new Direction[] {Direction.UP, Direction.EAST, Direction.SOUTH}) {
                    BlockPos support = helper.absolutePos(new BlockPos(2, 2, 2));
                    BlockPos placed = support.relative(face);
                    level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
                    level.setBlockAndUpdate(placed, Blocks.AIR.defaultBlockState());
                    player.setPos(support.getX() + 4, support.getY() + 1, support.getZ() + 4);
                    var stack = new ItemStack(item);
                    stack.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(
                        java.util.Map.of("variant", Integer.toString(variant))));
                    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    var hit = new BlockHitResult(Vec3.atCenterOf(support)
                        .add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5)), face, support, false);
                    require(((BlockItem) item).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit))
                        .consumesAction(), "Bale placement did not succeed: " + path);
                    var state = level.getBlockState(placed);
                    require(state.getBlock().asItem() == item, "Wrong placed bale identity");
                    var actualVariant = state.getValues().entrySet().stream()
                        .filter(entry -> entry.getKey().getName().equals("variant"))
                        .map(java.util.Map.Entry::getValue).findFirst();
                    require(actualVariant.isPresent() && actualVariant.orElseThrow().equals(variant),
                        "Actual bale lost its source variety " + path + "/" + variant);
                    require(state.hasProperty(BlockStateProperties.AXIS)
                        && state.getValue(BlockStateProperties.AXIS) == face.getAxis(), "Bale axis ignores clicked face");
                    var drops = Block.getDrops(state, level, placed, null, player, ItemStack.EMPTY);
                    require(drops.size() == 1 && drops.getFirst().is(item) && drops.getFirst().getCount() == 1,
                        "Bale drops changed source item/count");
                    var properties = drops.getFirst().get(DataComponents.BLOCK_STATE);
                    require(properties != null && Integer.toString(variant).equals(properties.properties().get("variant")),
                        "Bale drop lost variety");
                    require(!properties.properties().containsKey("axis"), "Source drops must not retain the old placement axis");
                    level.setBlockAndUpdate(placed, Blocks.AIR.defaultBlockState());
                }
            }
        }
        helper.succeed();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
