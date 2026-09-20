// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolFaucetHeightGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void faucetReachesActualReceiverBelowLegacyZero(GameTestHelper helper) {
        var anchor = helper.absolutePos(new BlockPos(3, 1, 3));
        ToolFaucetFlowGameTests.checkFlow(helper, new BlockPos(anchor.getX(), -8, anchor.getZ()));
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void faucetChecksReceiverAtActualMinimumBuildHeight(GameTestHelper helper) {
        var anchor = helper.absolutePos(new BlockPos(3, 1, 3));
        ToolFaucetFlowGameTests.checkFlow(helper,
            new BlockPos(anchor.getX(), helper.getLevel().getMinBuildHeight(), anchor.getZ()));
    }
}
