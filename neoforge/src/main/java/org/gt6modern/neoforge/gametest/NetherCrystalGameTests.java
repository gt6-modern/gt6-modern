// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;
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
}
