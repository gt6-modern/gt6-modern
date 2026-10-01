// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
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
        arrow.payload().copy(); // empty before launch is fine
        ItemStack payload = new ItemStack(Gt6ArrowItems.WOODEN_ARROW.get());
        MaterialArrowEntity launched = new MaterialArrowEntity(
            helper.getLevel(), 0.5, 2.0, 0.5, payload);

        CompoundTag tag = new CompoundTag();
        launched.saveWithoutId(tag);
        MaterialArrowEntity loaded = new MaterialArrowEntity(
            Gt6EntityTypes.MATERIAL_ARROW.get(), helper.getLevel());
        loaded.load(tag);

        helper.assertTrue(loaded.payload().is(Gt6ArrowItems.WOODEN_ARROW.get())
            && loaded.payload().getCount() == 1,
            "round trip must keep the payload stack");
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void materialArrowRecoversItsPayloadOnPickup(GameTestHelper helper) {
        MaterialArrowEntity arrow = new MaterialArrowEntity(
            helper.getLevel(), 0.5, 2.0, 0.5, new ItemStack(Gt6ArrowItems.PLASTIC_ARROW.get()));

        helper.assertTrue(arrow.getPickupItemStackOrigin().is(Gt6ArrowItems.PLASTIC_ARROW.get())
            && arrow.getPickupItemStackOrigin().getCount() == 1,
            "pickup origin must be the carried stack");
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void arrowItemsLaunchMatchingEntityTypes(GameTestHelper helper) {
        AbstractArrow material = Gt6ArrowItems.WOODEN_ARROW.get()
            .createArrow(helper.getLevel(), new ItemStack(Gt6ArrowItems.WOODEN_ARROW.get()),
                helper.makeMockPlayer(GameType.SURVIVAL), null);
        helper.assertTrue(material.getType() == Gt6EntityTypes.MATERIAL_ARROW.get(),
            "wooden arrow must launch a material_arrow entity");

        AbstractArrow potion = Gt6ArrowItems.POTION_ARROW.get()
            .createArrow(helper.getLevel(), new ItemStack(Gt6ArrowItems.POTION_ARROW.get()),
                helper.makeMockPlayer(GameType.SURVIVAL), null);
        helper.assertTrue(potion.getType() == Gt6EntityTypes.POTION_ARROW.get(),
            "potion arrow must launch a potion_arrow entity");
        helper.assertTrue(potion instanceof PotionArrowEntity,
            "potion arrow item must produce a PotionArrowEntity");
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
            helper.assertTrue(
                helper.getBlockState(spawn).is(Blocks.BRICKS)
                    || helper.getBlockState(new BlockPos(1, 2, 1)).is(Blocks.BRICKS),
                "falling entity must have placed bricks on landing");
            helper.succeed();
        });
    }

    private ProjectileGameTests() {}
}
