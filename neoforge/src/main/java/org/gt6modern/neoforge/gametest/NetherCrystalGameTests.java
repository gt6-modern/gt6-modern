// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Random;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.block.NetherCrystalOreBlock;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.worldgen.CrystalPlacementPlanner;

/** ServerLevel integration: this invokes the same real level adapter used by the Feature. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class NetherCrystalGameTests {
    private static final String EMPTY_TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = EMPTY_TEMPLATE)
    public void plannerPlacesSeedAndGrowthIntoRealServerLevel(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(new BlockPos(3, 0, 3));
        BlockPos contact = new BlockPos(base.getX(), 42, base.getZ());
        helper.getLevel().setBlock(contact, Blocks.NETHERRACK.defaultBlockState(), 3);
        boolean placed = CrystalPlacementPlanner.place(helper.getLevel(),
            base.getX(), base.getZ(), helper.getLevel().getMinBuildHeight(), 128, 9L,
            new Random(0L) { @Override public boolean nextBoolean() { return false; } @Override public int nextInt(int bound) { return 0; } });
        if (!placed) throw new GameTestAssertException("production planner rejected the prepared ServerLevel fixture");
        if (!Gt6Blocks.netherCrystalBlocks().values().stream().anyMatch(s -> helper.getLevel().getBlockState(contact.below()).is(s.get()))) {
            throw new GameTestAssertException("production planner did not persist the crystal seed in ServerLevel");
        }
        helper.succeed();
    }

    /** Real Block lifecycle: the generated tag makes a wooden pickaxe valid and the block breaks in ServerLevel. */
    @GameTest(template = EMPTY_TEMPLATE)
    public void woodenPickaxeTagAndActualServerLevelBreakAreValid(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        BlockPos pos = helper.absolutePos(relative);
        NetherCrystalOreBlock crystal = (NetherCrystalOreBlock) Gt6Blocks.netherCrystalBlocks().values()
            .iterator().next().get();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack woodenPickaxe = new ItemStack(Items.WOODEN_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, woodenPickaxe);
        helper.setBlock(relative, crystal);
        if (!woodenPickaxe.isCorrectToolForDrops(crystal.defaultBlockState())) {
            throw new GameTestAssertException("minecraft:mineable/pickaxe did not make the wooden pickaxe correct");
        }
        BlockPos wrongRelative = new BlockPos(5, 1, 3);
        BlockPos wrongPos = helper.absolutePos(wrongRelative);
        ItemStack wrongTool = new ItemStack(Items.STICK);
        assertExactlyOneRawOre(
            Block.getDrops(crystal.defaultBlockState(), helper.getLevel(), pos, null, player, woodenPickaxe),
            crystal, 2
        );
        if (!Block.getDrops(crystal.defaultBlockState(), helper.getLevel(), wrongPos, null, player, wrongTool).isEmpty()) {
            throw new GameTestAssertException("actual LootParams getDrops accepted an incorrect tool");
        }
        helper.startSequence()
            .thenExecute(() -> helper.getLevel().destroyBlock(pos, true, player))
            .thenExecute(() -> helper.assertBlockNotPresent(crystal, relative))
            .thenExecute(() -> {
                helper.setBlock(wrongRelative, crystal);
                player.setItemInHand(InteractionHand.MAIN_HAND, wrongTool);
                helper.getLevel().destroyBlock(wrongPos, true, player);
            })
            .thenExecute(() -> helper.assertBlockNotPresent(crystal, wrongRelative))
            .thenSucceed();
    }

    private static void assertExactlyOneRawOre(List<ItemStack> drops, NetherCrystalOreBlock crystal, int expectedCount) {
        if (drops.size() != 1) {
            throw new GameTestAssertException("expected exactly one actual getDrops stack, found " + drops.size());
        }
        ItemStack drop = drops.getFirst();
        if (drop.getCount() != expectedCount || drop.getItem() == crystal.asItem()
                || !MaterialFormStacks.material(drop).toString().equals("gt6modern:" + crystal.material())) {
            throw new GameTestAssertException("wrong actual crystal getDrops stack: " + drop);
        }
    }
}
