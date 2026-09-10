// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.Map;

import org.gt6modern.neoforge.block.LegacyWoodPaletteBlock;
import org.gt6modern.neoforge.block.LegacyWoodVariantBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * PR205 review follow-up regression: the placed source wood-palette species
 * (variant block-state property) must survive both the survival loot path
 * (Block.getDrops) and the creative clone path (Block.getCloneItemStack).
 * Mirrors everySourceColorSurvivesActualBlockItemPlacementAndLoot in
 * MaterialPresentationGameTests, but for the wood palette and beam families.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class WoodPaletteVariantRoundTripGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final Map<String, IntegerProperty> SPECIES_PROPERTIES = Map.ofEntries(
        Map.entry("planks", LegacyWoodPaletteBlock.VARIANT),
        Map.entry("planks_fireproof", LegacyWoodPaletteBlock.VARIANT),
        Map.entry("planks_slab", LegacyWoodPaletteBlock.VARIANT),
        Map.entry("planks_fireproof_slab", LegacyWoodPaletteBlock.VARIANT),
        Map.entry("beam_1", LegacyWoodVariantBlock.VARIANT),
        Map.entry("beam_1_fireproof", LegacyWoodVariantBlock.VARIANT),
        Map.entry("beam_2", LegacyWoodVariantBlock.VARIANT),
        Map.entry("beam_2_fireproof", LegacyWoodVariantBlock.VARIANT),
        Map.entry("beam_3", LegacyWoodVariantBlock.VARIANT),
        Map.entry("beam_3_fireproof", LegacyWoodVariantBlock.VARIANT));

    @GameTest(template = TEMPLATE)
    public void placedSpeciesSurvivesSurvivalDropsAndCreativeClone(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos anchor = helper.absolutePos(new BlockPos(3, 1, 3));
        helper.getLevel().setBlockAndUpdate(anchor, Blocks.STONE.defaultBlockState());
        SPECIES_PROPERTIES.forEach((path, species) ->
            assertSpeciesRoundTrip(helper, player, anchor, path, species));
        helper.succeed();
    }

    private static void assertSpeciesRoundTrip(GameTestHelper helper, Player player, BlockPos anchor,
            String path, IntegerProperty species) {
        Block block = Gt6Blocks.catalogStandaloneBlocks()
            .get(ResourceLocation.fromNamespaceAndPath("gt6modern", path)).get();
        for (int variant : species.getPossibleValues()) {
            BlockItemStateProperties expected =
                new BlockItemStateProperties(Map.of("variant", Integer.toString(variant)));
            ItemStack stack = new ItemStack(block);
            stack.set(DataComponents.BLOCK_STATE, expected);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            BlockPos target = anchor.above();
            helper.getLevel().setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            var result = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false)));
            helper.assertTrue(result.consumesAction(),
                "Species item must place through its real BlockItem: " + path + "/" + variant);
            BlockState placed = helper.getLevel().getBlockState(target);
            helper.assertTrue(placed.is(block) && placed.hasProperty(species)
                && placed.getValue(species) == variant, "Placed species lost: " + path + "/" + variant);

            List<ItemStack> drops = Block.getDrops(placed, helper.getLevel(), target, null, player, ItemStack.EMPTY);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()),
                "Survival drop must be exactly one own item: " + path + "/" + variant);
            helper.assertTrue(expected.equals(drops.getFirst().get(DataComponents.BLOCK_STATE)),
                "Survival drop lost placed species " + variant + ": " + path);

            ItemStack clone = block.getCloneItemStack(helper.getLevel(), target, placed);
            helper.assertTrue(expected.equals(clone.get(DataComponents.BLOCK_STATE)),
                "Creative clone lost placed species " + variant + ": " + path);
        }
    }
}
