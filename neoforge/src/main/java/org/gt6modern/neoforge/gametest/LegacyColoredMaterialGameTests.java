// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.serialization.JavaOps;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Actual item, placement, drop and serialized-state closure for the colored carriers. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class LegacyColoredMaterialGameTests {
    private static final String[] FULL_FAMILIES = {
        "glass", "glass_glow", "asphalt", "cfoam", "concrete", "concrete_reinforced"
    };
    private static final String[] SLAB_FAMILIES = {
        "glass", "glass_glow", "asphalt", "cfoam", "concrete", "concrete_reinforced"
    };

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void fullBlocksPreserveAllSixteenColors(GameTestHelper helper) {
        for (String family : FULL_FAMILIES) {
            for (int variant = 0; variant < 16; variant++) {
                exercisePlacement(helper, family, variant, Direction.UP, false);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void primarySlabsPreserveColorsSixDirectionsAndWater(GameTestHelper helper) {
        for (String family : SLAB_FAMILIES) {
            for (int variant = 0; variant < 16; variant++) {
                for (Direction face : Direction.values()) {
                    exercisePlacement(helper, family + "_slab", variant, face, (variant & 1) != 0);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void primarySlabMergeRequiresMatchingFamilyAndColor(GameTestHelper helper) {
        for (int familyIndex = 0; familyIndex < SLAB_FAMILIES.length; familyIndex++) {
            String family = SLAB_FAMILIES[familyIndex];
            String otherFamily = SLAB_FAMILIES[(familyIndex + 1) % SLAB_FAMILIES.length];
            for (int variant = 0; variant < 16; variant++) {
                for (Direction occupiedHalf : Direction.values()) {
                    exerciseMerge(helper, family, otherFamily, variant, occupiedHalf);
                }
            }
        }
        helper.succeed();
    }

    private static void exercisePlacement(
        GameTestHelper helper, String path, int variant, Direction face, boolean waterlogged
    ) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:" + path));
        check(block != Blocks.AIR, "Missing real colored carrier: " + path);
        var level = helper.getLevel();
        BlockPos anchor = helper.absolutePos(new BlockPos(3, 2, 3));
        BlockPos placedPos = anchor.relative(face);
        level.setBlockAndUpdate(anchor, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(placedPos, waterlogged ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());

        ItemStack stack = coloredStack(block, variant);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(
            Vec3.atCenterOf(anchor).add(face.getStepX() * .5, face.getStepY() * .5, face.getStepZ() * .5),
            face, anchor, false
        );
        var result = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        check(result.consumesAction(), "BlockItem did not place " + path + " variant " + variant);

        BlockState placed = level.getBlockState(placedPos);
        check(placed.is(block), "Placement lost registry identity for " + path);
        var color = placed.getBlock().getStateDefinition().getProperty("color");
        check(color != null && placed.getValue(color).toString().equals(Integer.toString(variant)),
            "Placement lost color " + variant + " for " + path);
        if (path.endsWith("_slab")) {
            check(placed.getValue(BlockStateProperties.FACING) == face.getOpposite(),
                "Primary slab lost source occupied half for " + face);
            check(placed.getValue(BlockStateProperties.WATERLOGGED) == waterlogged,
                "Primary slab lost water state");
        }

        ItemStack expected = coloredStack(block, variant);
        check(ItemStack.isSameItemSameComponents(expected, block.getCloneItemStack(level, placedPos, placed)),
            "Pick block lost colored item state for " + path);
        var drops = Block.getDrops(placed, level, placedPos, null, player, ItemStack.EMPTY);
        if (path.startsWith("glass")) {
            int count = path.endsWith("_slab") ? 40 : 80;
            check(drops.size() == 1 && drops.getFirst().is(item("form_scrap_gt"))
                    && drops.getFirst().getCount() == count
                    && "gt6modern:glass".equals(drops.getFirst().get(Gt6DataComponents.MATERIAL_ID.get())),
                "Ordinary glass break must return the source " + count + " Glass scraps");
            ItemStack silkTool = new ItemStack(Items.DIAMOND_PICKAXE);
            var silk = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH);
            EnchantmentHelper.updateEnchantments(silkTool, mutable -> mutable.set(silk, 1));
            var silkDrops = Block.getDrops(placed, level, placedPos, null, player, silkTool);
            check(silkDrops.size() == 1 && ItemStack.isSameItemSameComponents(expected, silkDrops.getFirst()),
                "Silk Touch must retain the source colored glass block");
        } else {
            check(drops.size() == 1 && ItemStack.isSameItemSameComponents(expected, drops.getFirst()),
                "Solid colored carrier drop lost colored item state");
        }

        Object encoded = BlockState.CODEC.encodeStart(JavaOps.INSTANCE, placed).getOrThrow();
        BlockState decoded = BlockState.CODEC.parse(JavaOps.INSTANCE, encoded).getOrThrow();
        check(decoded.equals(placed), "Serialized state reload lost color/half/water for " + path);
        level.setBlockAndUpdate(placedPos, Blocks.AIR.defaultBlockState());
    }

    private static void exerciseMerge(
        GameTestHelper helper, String family, String otherFamily, int variant, Direction occupiedHalf
    ) {
        Block slab = block(family + "_slab");
        Block full = block(family);
        Block otherSlab = block(otherFamily + "_slab");
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
        BlockState slabState = slab.defaultBlockState()
            .setValue(BlockStateProperties.FACING, occupiedHalf)
            .setValue(BlockStateProperties.WATERLOGGED, false);
        var color = (IntegerProperty) slab.getStateDefinition().getProperty("color");
        slabState = slabState.setValue(color, variant);
        level.setBlockAndUpdate(pos, slabState);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        Direction emptyFace = occupiedHalf.getOpposite();
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), emptyFace, pos, false);

        ItemStack wrongColor = coloredStack(slab, (variant + 1) & 15);
        player.setItemInHand(InteractionHand.MAIN_HAND, wrongColor);
        player.gameMode.useItemOn(player, level, wrongColor, InteractionHand.MAIN_HAND, hit);
        check(level.getBlockState(pos).equals(slabState), "Different color must not merge the occupied slab");
        assertAdjacentPlacement(level.getBlockState(pos.relative(emptyFace)), slab, (variant + 1) & 15,
            wrongColor, "different color");
        level.setBlockAndUpdate(pos.relative(emptyFace), Blocks.AIR.defaultBlockState());

        ItemStack wrongFamily = coloredStack(otherSlab, variant);
        player.setItemInHand(InteractionHand.MAIN_HAND, wrongFamily);
        player.gameMode.useItemOn(player, level, wrongFamily, InteractionHand.MAIN_HAND, hit);
        check(level.getBlockState(pos).equals(slabState), "Different family must not merge the occupied slab");
        assertAdjacentPlacement(level.getBlockState(pos.relative(emptyFace)), otherSlab, variant,
            wrongFamily, "different family");
        level.setBlockAndUpdate(pos.relative(emptyFace), Blocks.AIR.defaultBlockState());

        ItemStack matching = coloredStack(slab, variant);
        player.setItemInHand(InteractionHand.MAIN_HAND, matching);
        player.gameMode.useItemOn(player, level, matching, InteractionHand.MAIN_HAND, hit);
        BlockState merged = level.getBlockState(pos);
        var fullColor = (IntegerProperty) full.getStateDefinition().getProperty("color");
        check(merged.is(full) && merged.getValue(fullColor) == variant,
            "Matching slab must form its full block and preserve color");
        check(matching.isEmpty(), "Successful slab merge must consume exactly one item");
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    private static void assertAdjacentPlacement(
        BlockState placed, Block expectedBlock, int expectedColor, ItemStack source, String mismatch
    ) {
        var color = (IntegerProperty) expectedBlock.getStateDefinition().getProperty("color");
        check(placed.is(expectedBlock) && placed.getValue(color) == expectedColor,
            "A " + mismatch + " slab must place beside, not merge into, the occupied slab");
        check(source.isEmpty(), "Adjacent placement must consume exactly one " + mismatch + " slab");
    }

    private static Block block(String path) {
        Block result = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:" + path));
        check(result != Blocks.AIR, "Missing real colored carrier: " + path);
        return result;
    }

    private static net.minecraft.world.item.Item item(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path));
    }

    private static ItemStack coloredStack(Block block, int variant) {
        ItemStack stack = new ItemStack(block.asItem());
        stack.set(DataComponents.BLOCK_STATE,
            new BlockItemStateProperties(Map.of("color", Integer.toString(variant))));
        return stack;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}

