// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class SurfaceStickSupportGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void surfaceStickIsThinNonCollidingAndSupportOrLiquidRemovalDropsOnlyOne(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(3, 2, 3));
        var stick = Gt6Blocks.decorBlock(NamespacedId.parse("gt6modern:sticks"));
        helper.getLevel().setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 3);
        helper.getLevel().setBlock(pos, stick.defaultBlockState(), 3);
        var state = helper.getLevel().getBlockState(pos);
        if (!state.getCollisionShape(helper.getLevel(), pos).isEmpty()
                || state.getShape(helper.getLevel(), pos).bounds().getYsize() != 0.125) {
            throw new GameTestAssertException("surface stick remained a colliding full cube instead of2/16high stick");
        }
        helper.getLevel().removeBlock(pos.below(), false);
        if (!helper.getLevel().isEmptyBlock(pos)) throw new GameTestAssertException("unsupported stick remained floating");
        int count = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream()
            .mapToInt(entity -> entity.getItem().getCount()).sum();
        if (count != 1) throw new GameTestAssertException("unsupported stick yielded " + count + " items");
        helper.getLevel().setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 3);
        helper.getLevel().setBlock(pos, stick.defaultBlockState(), 3);
        helper.getLevel().setBlock(pos.east(), Blocks.WATER.defaultBlockState(), 3);
        if (!helper.getLevel().isEmptyBlock(pos)) throw new GameTestAssertException("liquid-adjacent stick failed source removal");
        int total = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream()
            .mapToInt(entity -> entity.getItem().getCount()).sum();
        if (total != 2) throw new GameTestAssertException("two removed sticks must total2items not " + total);
        helper.succeed();
    }
}
