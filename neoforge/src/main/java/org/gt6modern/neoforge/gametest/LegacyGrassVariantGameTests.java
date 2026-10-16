// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Actual six-variant item, placement, pick, chunk persistence and dirt-drop closure. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class LegacyGrassVariantGameTests {
    private static final ResourceLocation GRASS_ID =
        ResourceLocation.fromNamespaceAndPath("gt6modern", "grass");
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = EMPTY_TEMPLATE, timeoutTicks = 500)
    public void allSixVariantsSurvivePlacementPickAndChunkReloadThenDropDirt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Block grass = BuiltInRegistries.BLOCK.get(GRASS_ID);
        check(grass != Blocks.AIR, "Missing real gt6modern:grass block");
        Property<?> variantProperty = grass.getStateDefinition().getProperty("variant");
        check(variantProperty != null, "Grass must expose source variant 0..5");
        check(value(grass.defaultBlockState(), variantProperty) == 0,
            "Grass default block state must be variant0");
        check(stateComponent(0).equals(new ItemStack(grass.asItem()).get(DataComponents.BLOCK_STATE)),
            "Grass BlockItem default component must be variant0");

        BlockPos distant = helper.absolutePos(new BlockPos(7_168, 4, 7_168));
        ChunkPos chunk = new ChunkPos(distant);
        BlockPos origin = new BlockPos(chunk.getMinBlockX() + 4, distant.getY(), chunk.getMinBlockZ() + 4);
        level.setChunkForced(chunk.x, chunk.z, true);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);

        for (int variant = 0; variant < 6; variant++) {
            BlockPos anchor = origin.offset(variant, 0, 0);
            BlockPos placedPos = anchor.above();
            level.setBlockAndUpdate(anchor, Blocks.DIRT.defaultBlockState());
            level.setBlockAndUpdate(placedPos, Blocks.AIR.defaultBlockState());
            ItemStack stack = stack(grass, variant);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(anchor).add(0.0D, 0.5D, 0.0D), Direction.UP, anchor, false
            );
            check(stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                "Grass BlockItem did not place variant" + variant);

            BlockState placed = level.getBlockState(placedPos);
            check(placed.is(grass) && value(placed, variantProperty) == variant,
                "Placement lost grass variant" + variant);
            check(ItemStack.isSameItemSameComponents(stack(grass, variant),
                    grass.getCloneItemStack(level, placedPos, placed)),
                "Pick block lost grass variant" + variant);
            check(placed.getDestroySpeed(level, placedPos)
                    == Blocks.GRASS_BLOCK.defaultBlockState().getDestroySpeed(level, placedPos),
                "Grass hardness must match vanilla grass block");
            check(grass.getExplosionResistance() == Blocks.GRASS_BLOCK.getExplosionResistance(),
                "Grass explosion resistance must match vanilla grass block");
            check(placed.getSoundType() == Blocks.GRASS_BLOCK.defaultBlockState().getSoundType(),
                "Grass sound must match vanilla grass block");
        }
        level.getChunkSource().save(true);

        helper.startSequence()
            .thenExecute(() -> level.setChunkForced(chunk.x, chunk.z, false))
            .thenIdle(160)
            .thenExecute(() -> {
                if (level.hasChunkAt(origin)) {
                    throw new GameTestAssertException("Far grass chunk did not unload");
                }
                level.setChunkForced(chunk.x, chunk.z, true);
            })
            .thenIdle(20)
            .thenExecute(() -> {
                for (int variant = 0; variant < 6; variant++) {
                    BlockPos placedPos = origin.offset(variant, 1, 0);
                    BlockState reloaded = level.getBlockState(placedPos);
                    check(reloaded.is(grass) && value(reloaded, variantProperty) == variant,
                        "Chunk reload lost grass variant" + variant);
                    var drops = Block.getDrops(reloaded, level, placedPos, null, player, ItemStack.EMPTY);
                    check(drops.size() == 1 && drops.getFirst().is(Blocks.DIRT.asItem())
                            && drops.getFirst().getCount() == 1,
                        "Ordinary break of grass variant" + variant + " must drop exactly one dirt");
                }
            })
            .thenExecute(() -> level.setChunkForced(chunk.x, chunk.z, false))
            .thenSucceed();
    }

    private static ItemStack stack(Block grass, int variant) {
        ItemStack result = new ItemStack(grass.asItem());
        result.set(DataComponents.BLOCK_STATE, stateComponent(variant));
        return result;
    }

    private static BlockItemStateProperties stateComponent(int variant) {
        return new BlockItemStateProperties(Map.of("variant", Integer.toString(variant)));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static int value(BlockState state, Property<?> property) {
        return Integer.parseInt(state.getValue((Property) property).toString());
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

