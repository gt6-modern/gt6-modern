// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Source GrindStone 203-255 and MoldCoinage 177-240 geometry. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolRemainingShapeGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void grindstoneRetainsItsInsetFifteenSixteenthsSourceSelection(GameTestHelper helper) {
        var bounds = place(helper, 32703).getShape(helper.getLevel(), helper.absolutePos(RELATIVE)).bounds();
        require(bounds.minX == .125 && bounds.minY == 0 && bounds.minZ == .125
                && bounds.maxX == .875 && bounds.maxY == .9375 && bounds.maxZ == .875,
            "grindstone did not retain its source 2..14 by 0..15 selection bounds");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void coinageMoldRetainsItsThreeQuarterHeightSourceSelection(GameTestHelper helper) {
        var bounds = place(helper, 32701).getShape(helper.getLevel(), helper.absolutePos(RELATIVE)).bounds();
        require(bounds.minX == 0 && bounds.minY == 0 && bounds.minZ == 0
                && bounds.maxX == 1 && bounds.maxY == .75 && bounds.maxZ == 1,
            "coinage mold did not retain its source full-width three-quarter-height selection bounds");
        helper.succeed();
    }

    private static net.minecraft.world.level.block.state.BlockState place(GameTestHelper helper, int legacyId) {
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(
            "gt6modern:machine/tool_machine/" + legacyId)));
        return helper.getLevel().getBlockState(helper.absolutePos(RELATIVE));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
