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

/** Source passes 360-428 and MixingBowlTable passes 34-66. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMixingBowlShapeGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void standaloneBowlRetainsItsHalfHeightHollowSourceGeometry(GameTestHelper helper) {
        var state = place(helper, 32706);
        var pos = helper.absolutePos(RELATIVE);
        var selection = state.getShape(helper.getLevel(), pos).bounds();
        require(selection.minY == 0 && selection.maxY == .5,
            "standalone bowl did not retain its source half-height selection bounds");
        var collision = state.getCollisionShape(helper.getLevel(), pos);
        require(collision.toAabbs().stream().noneMatch(box -> contains(box, .5, .25, .5)),
            "standalone bowl source cavity is obstructed above its one-eighth floor");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void tableBowlRetainsItsFullHeightStandAndUpperHollowSourceGeometry(GameTestHelper helper) {
        var state = place(helper, 32705);
        var pos = helper.absolutePos(RELATIVE);
        var selection = state.getShape(helper.getLevel(), pos).bounds();
        require(selection.minY == 0 && selection.maxY == 1,
            "table bowl did not retain its source full-height selection bounds");
        var collision = state.getCollisionShape(helper.getLevel(), pos);
        require(collision.toAabbs().stream().anyMatch(box -> contains(box, .5, .25, .5)),
            "table bowl lost its source lower stand");
        require(collision.toAabbs().stream().noneMatch(box -> contains(box, .5, .75, .5)),
            "table bowl source cavity is obstructed between its upper walls");
        helper.succeed();
    }

    private static net.minecraft.world.level.block.state.BlockState place(GameTestHelper helper, int legacyId) {
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(
            "gt6modern:machine/tool_machine/" + legacyId));
        helper.setBlock(RELATIVE, block);
        return helper.getLevel().getBlockState(helper.absolutePos(RELATIVE));
    }

    private static boolean contains(net.minecraft.world.phys.AABB box, double x, double y, double z) {
        return x > box.minX && x < box.maxX && y > box.minY && y < box.maxY
            && z > box.minZ && z < box.maxZ;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
