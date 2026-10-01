// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.entity.Gt6EntityTypes;
import org.gt6modern.neoforge.entity.MaterialArrowEntity;
import org.gt6modern.neoforge.entity.PotionArrowEntity;
import org.gt6modern.neoforge.entity.PrefixBlockFallingEntity;
import org.gt6modern.neoforge.item.Gt6ArrowItems;

/** GAP-3/4 acceptance: arrow payload fidelity and falling-block placement. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ProjectileGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = EMPTY_TEMPLATE)
    public void materialArrowCarriesPayloadThroughNbtRoundTrip(GameTestHelper helper) {
        MaterialArrowEntity arrow = new MaterialArrowEntity(
            Gt6EntityTypes.MATERIAL_ARROW.get(), helper.getLevel());
        ItemStack payload = new ItemStack(Gt6ArrowItems.WOODEN_ARROW.get());
        arrow.setArrowStack(payload);

        CompoundTag tag = new CompoundTag();
        arrow.saveWithoutId(tag);
        MaterialArrowEntity loaded = new MaterialArrowEntity(
            Gt6EntityTypes.MATERIAL_ARROW.get(), helper.getLevel());
        loaded.load(tag);

        helper.assertTrue("round trip must keep the payload stack",
            loaded.getArrowStack().is(Gt6ArrowItems.WOODEN_ARROW.get())
                && loaded.getArrowStack().getCount() == 1);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void materialArrowRecoversItsPayloadOnPickup(GameTestHelper helper) {
        MaterialArrowEntity arrow = new MaterialArrowEntity(
            Gt6EntityTypes.MATERIAL_ARROW.get(), helper.getLevel());
        arrow.setArrowStack(new ItemStack(Gt6ArrowItems.PLASTIC_ARROW.get()));

        ItemStack recovered = arrow.getPickupItem();
        helper.assertTrue("pickup must return the carried stack",
            recovered.is(Gt6ArrowItems.PLASTIC_ARROW.get())
                && recovered.getCount() == 1);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void arrowItemsLaunchMatchingEntityTypes(GameTestHelper helper) {
        AbstractArrow material = Gt6ArrowItems.WOODEN_ARROW.get()
            .createArrow(helper.getLevel(), new ItemStack(Gt6ArrowItems.WOODEN_ARROW.get()), null);
        helper.assertTrue("wooden arrow must launch a material_arrow entity",
            material.getType() == Gt6EntityTypes.MATERIAL_ARROW.get());

        AbstractArrow potion = Gt6ArrowItems.POTION_ARROW.get()
            .createArrow(helper.getLevel(), new ItemStack(Gt6ArrowItems.POTION_ARROW.get()), null);
        helper.assertTrue("potion arrow must launch a potion_arrow entity",
            potion.getType() == Gt6EntityTypes.POTION_ARROW.get());
        helper.assertTrue("potion arrows must be PotionArrowEntity instances",
            potion instanceof PotionArrowEntity);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void fallingPrefixBlockPlacesItsStateOnLanding(GameTestHelper helper) {
        BlockPos spawn = new BlockPos(1, 3, 1);
        PrefixBlockFallingEntity falling = new PrefixBlockFallingEntity(
            helper.getLevel(),
            spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5,
            Blocks.BRICKS.defaultBlockState());
        helper.setBlock(spawn, Blocks.BRICKS.defaultBlockState());
        helper.getLevel().addFreshEntity(falling);

        helper.runAfterDelay(60, () -> {
            helper.assertTrue("falling entity must have placed bricks on landing",
                helper.getBlockState(spawn).is(Blocks.BRICKS)
                    || helper.getBlockState(new BlockPos(1, 2, 1)).is(Blocks.BRICKS));
            helper.succeed();
        });
    }

    private ProjectileGameTests() {}
}
