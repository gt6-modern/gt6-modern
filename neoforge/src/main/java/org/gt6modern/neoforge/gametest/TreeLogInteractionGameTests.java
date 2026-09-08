// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.neoforge.block.Gt6SaplingBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class TreeLogInteractionGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos BASE = new BlockPos(4, 2, 4);

    @GameTest(template = EMPTY_TEMPLATE)
    public void realMapleLogAcceptsDrillOnlyOnHorizontalFace(GameTestHelper helper) {
        grow(helper, OverworldTrees.Species.MAPLE);
        var pos = helper.absolutePos(BASE.above());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var drill = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(
            "gt6modern:standalone_tool_hand_drill")));
        var toolState = new org.gt6modern.core.machine.tool.ToolItemState(1,
            org.gt6modern.core.material.MaterialId.gt6Modern("steel"), org.gt6modern.core.material.MaterialId.gt6Modern("steel"),
            100_000, 0, 0, 0, 0, "default");
        org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.write(drill, toolState);
        player.setItemInHand(InteractionHand.MAIN_HAND, drill);
        helper.getLevel().getBlockState(pos).useItemOn(drill, helper.getLevel(), player,
            InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        if (helper.getLevel().getBlockEntity(pos) != null || !org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.read(drill).filter(toolState::equals).isPresent()) {
            throw new GameTestAssertException("top-face drill changed maple or charged durability");
        }
        helper.getLevel().getBlockState(pos).useItemOn(drill, helper.getLevel(), player,
            InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        if (helper.getLevel().getBlockEntity(pos) == null || org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.read(drill).orElseThrow().damage() != 10) {
            throw new GameTestAssertException("horizontal maple drilling did not create harvestable sap-hole and charge tool");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void grownCinnamonStripsIntoItsOwnBeamAndOneBark(GameTestHelper helper) {
        grow(helper, OverworldTrees.Species.CINNAMON);
        var pos = helper.absolutePos(BASE.above());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var axe = new ItemStack(Items.IRON_AXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        helper.getLevel().getBlockState(pos).useItemOn(axe, helper.getLevel(), player,
            InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        if (!BuiltInRegistries.BLOCK.getKey(helper.getLevel().getBlockState(pos).getBlock())
                .equals(ResourceLocation.parse("gt6modern:cinnamon_beam"))) {
            throw new GameTestAssertException("cinnamon stripping did not preserve species as cinnamon_beam");
        }
        var bark = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_food_280"));
        int count = player.getInventory().items.stream().filter(stack -> stack.is(bark)).mapToInt(ItemStack::getCount).sum();
        if (count != 1 || axe.getDamageValue() != 1) throw new GameTestAssertException("stripping must give one Cinnamon Bark and charge one axe use");
        helper.succeed();
    }

    private static void grow(GameTestHelper helper, OverworldTrees.Species species) {
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 15; y++) for (int z = -3; z <= 3; z++) {
            helper.setBlock(BASE.offset(x, y, z), Blocks.AIR);
        }
        helper.setBlock(BASE.below(), Blocks.DIRT);
        var sapling = (Gt6SaplingBlock) Gt6Blocks.decorBlock(species.saplingBlock());
        helper.setBlock(BASE, sapling);
        for (int n = 0; n < 2; n++) {
            if (!sapling.advanceTree(helper.getLevel(), helper.absolutePos(BASE),
                    helper.getBlockState(BASE), RandomSource.create(6L))) {
                throw new GameTestAssertException("cleared " + species + " growth fixture failed at trigger " + n);
            }
        }
    }
}
