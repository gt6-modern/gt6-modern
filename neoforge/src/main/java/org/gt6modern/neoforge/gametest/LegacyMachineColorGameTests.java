// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.serialization.JavaOps;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Actual color-state closure for the three F04 legacy machine-panel families. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class LegacyMachineColorGameTests {
    private static final String[] IDS = {
        "machine/placeable/324522090",
        "machine/placeable/324682094",
        "machine/placeable/324842098"
    };

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void panelsPreserveAllSixteenColorsThroughPlacementPickDropAndCodec(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos anchor = helper.absolutePos(new BlockPos(3, 2, 3));
        level.setBlockAndUpdate(anchor, Blocks.STONE.defaultBlockState());
        for (String path : IDS) {
            Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("gt6modern", path));
            check(block != Blocks.AIR, "Missing real colored machine panel " + path);
            Property<?> color = block.getStateDefinition().getProperty("color");
            check(color != null, "Colored machine panel has no color state " + path);
            for (int variant = 0; variant < 16; variant++) {
                BlockPos placedPos = anchor.above();
                level.setBlockAndUpdate(placedPos, Blocks.AIR.defaultBlockState());
                ItemStack expected = stack(block, variant);
                ItemStack held = expected.copy();
                player.setItemInHand(InteractionHand.MAIN_HAND, held);
                var hit = new BlockHitResult(Vec3.atCenterOf(anchor).add(0, .5, 0), Direction.UP, anchor, false);
                check(held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                    "Machine panel did not place " + path + " color " + variant);
                BlockState placed = level.getBlockState(placedPos);
                check(placed.is(block) && value(placed, color) == variant,
                    "Placement lost machine panel color " + variant + " for " + path);
                check(ItemStack.isSameItemSameComponents(expected, block.getCloneItemStack(level, placedPos, placed)),
                    "Pick block lost machine panel color " + variant + " for " + path);
                var drops = Block.getDrops(placed, level, placedPos, null, player, ItemStack.EMPTY);
                check(drops.size() == 1 && ItemStack.isSameItemSameComponents(expected, drops.getFirst()),
                    "Drop lost machine panel color " + variant + " for " + path);
                Object encoded = BlockState.CODEC.encodeStart(JavaOps.INSTANCE, placed).getOrThrow();
                check(BlockState.CODEC.parse(JavaOps.INSTANCE, encoded).getOrThrow().equals(placed),
                    "Codec lost machine panel color " + variant + " for " + path);
            }
        }
        helper.succeed();
    }

    private static ItemStack stack(Block block, int color) {
        ItemStack result = new ItemStack(block.asItem());
        result.set(DataComponents.BLOCK_STATE,
            new BlockItemStateProperties(Map.of("color", Integer.toString(color))));
        return result;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static int value(BlockState state, Property<?> property) {
        return Integer.parseInt(state.getValue((Property) property).toString());
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
