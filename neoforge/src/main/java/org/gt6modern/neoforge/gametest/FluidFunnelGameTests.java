// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.FluidFunnelBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Registered-world coverage for funnel placement, filtering and player transactions. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidFunnelGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation POT =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32738");
    private static final ResourceLocation CERAMIC =
        ResourceLocation.parse("gt6modern:machine/placeable/32723");
    private static final ResourceLocation INFINITY_DRUM =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32067");
    private static final ResourceLocation STAINLESS =
        ResourceLocation.parse("gt6modern:machine/placeable/32725");
    private static final BlockPos POT_POS = new BlockPos(3, 1, 3);
    private static final BlockPos FUNNEL_POS = POT_POS.above();

    @GameTest(template = TEMPLATE)
    public void realTopPlacementFillsTheExactHostAndExposesNoCapability(GameTestHelper helper) {
        setupPot(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack funnel = new ItemStack(Gt6Blocks.machineBlocks().get(CERAMIC).get());
        player.setItemInHand(InteractionHand.MAIN_HAND, funnel);
        BlockPos absolutePot = helper.absolutePos(POT_POS);
        var placement = funnel.useOn(new UseOnContext(
            player,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolutePot), Direction.UP, absolutePot, false)
        ));
        if (!placement.consumesAction()) {
            throw new GameTestAssertException("real fluid-funnel item placement failed: " + placement);
        }
        var placed = helper.getBlockState(FUNNEL_POS);
        if (!placed.is(Gt6Blocks.machineBlocks().get(CERAMIC).get())
            || placed.getValue(FluidFunnelBlock.FACING) != Direction.DOWN) {
            throw new GameTestAssertException("funnel did not face the top host: " + placed);
        }

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(FUNNEL_POS, player);
        assertStack(player.getMainHandItem(), Items.BUCKET, 1, "water input was not emptied");
        assertFluid(top(helper), net.minecraft.world.level.material.Fluids.WATER, 1_000,
            "real placed funnel did not fill its exact host");
        assertNoCapability(helper);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void registeredPhaseAndAcidFiltersRunBeforeHostMutation(GameTestHelper helper) {
        setup(helper, CERAMIC, INFINITY_DRUM);
        IFluidHandler pot = top(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        for (String id : new String[] {
            "gt6modern:carbon_trioxide_bucket",
            "gt6modern:heliumplasma_bucket",
            "gt6modern:nitrogenplasma_bucket",
            "gt6modern:sulfuric_acid_bucket"
        }) {
            Item bucket = registeredItem(id);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(bucket));
            helper.useBlock(FUNNEL_POS, player);
            assertStack(player.getMainHandItem(), bucket, 1, id + " bypassed ceramic filter");
            if (!pot.getFluidInTank(0).isEmpty()) {
                throw new GameTestAssertException(id + " mutated host before rejection");
            }
        }

        helper.setBlock(FUNNEL_POS, Gt6Blocks.machineBlocks().get(STAINLESS).get()
            .defaultBlockState().setValue(FluidFunnelBlock.FACING, Direction.DOWN));
        player.setItemInHand(
            InteractionHand.MAIN_HAND,
            new ItemStack(registeredItem("gt6modern:sulfuric_acid_bucket"))
        );
        helper.useBlock(FUNNEL_POS, player);
        assertStack(player.getMainHandItem(), Items.BUCKET, 1,
            "acid-proof funnel did not consume the acid container");
        assertAmount(pot, 1_000, "acid-proof funnel did not fill the host");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void stackInventoryAndCreativePathsConserveTheContainerAndFluid(GameTestHelper helper) {
        setup(helper, CERAMIC);
        IFluidHandler pot = top(helper);

        Player stacked = helper.makeMockPlayer(GameType.SURVIVAL);
        stacked.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET, 2));
        helper.useBlock(FUNNEL_POS, stacked);
        assertStack(stacked.getMainHandItem(), Items.WATER_BUCKET, 1,
            "stacked input was not consumed exactly once");
        if (countItem(stacked, Items.BUCKET) != 1) {
            throw new GameTestAssertException("empty output was not inserted exactly once");
        }
        assertAmount(pot, 1_000, "stacked transfer did not fill the host");

        reset(pot);
        Player full = fullInventoryPlayer(helper, 2);
        helper.useBlock(FUNNEL_POS, full);
        assertStack(full.getMainHandItem(), Items.WATER_BUCKET, 2,
            "inventory-full preflight consumed the input");
        assertAmount(pot, 0, "inventory-full preflight mutated the host");

        Player single = fullInventoryPlayer(helper, 1);
        helper.useBlock(FUNNEL_POS, single);
        assertStack(single.getMainHandItem(), Items.BUCKET, 1,
            "single container did not replace itself with a full inventory");
        assertAmount(pot, 1_000, "single replacement did not fill the host");

        reset(pot);
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.getAbilities().instabuild = true;
        creative.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(FUNNEL_POS, creative);
        assertStack(creative.getMainHandItem(), Items.BUCKET, 1,
            "creative path preserved a full container and duplicated fluid");
        assertAmount(pot, 1_000, "creative consuming path did not fill the host");
        helper.succeed();
    }

    private static void setup(GameTestHelper helper, ResourceLocation funnelId) {
        setup(helper, funnelId, POT);
    }

    private static void setup(GameTestHelper helper, ResourceLocation funnelId, ResourceLocation potId) {
        helper.setBlock(POT_POS, Gt6Blocks.machineBlocks().get(potId).get().defaultBlockState());
        helper.setBlock(FUNNEL_POS, Gt6Blocks.machineBlocks().get(funnelId).get()
            .defaultBlockState().setValue(FluidFunnelBlock.FACING, Direction.DOWN));
    }

    private static void setupPot(GameTestHelper helper) {
        helper.setBlock(POT_POS, Gt6Blocks.machineBlocks().get(POT).get().defaultBlockState());
    }

    private static IFluidHandler top(GameTestHelper helper) {
        IFluidHandler handler = helper.getLevel().getCapability(
            Capabilities.FluidHandler.BLOCK, helper.absolutePos(POT_POS), Direction.UP
        );
        if (handler == null) throw new GameTestAssertException("measuring pot has no top capability");
        return handler;
    }

    private static Item registeredItem(String id) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (item == Items.AIR) throw new GameTestAssertException("missing registered item " + id);
        return item;
    }

    private static void assertNoCapability(GameTestHelper helper) {
        BlockPos absolute = helper.absolutePos(FUNNEL_POS);
        for (Direction side : Direction.values()) {
            if (helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, absolute, side)
                    != null) {
                throw new GameTestAssertException("funnel exposed a fluid capability on " + side);
            }
        }
        if (helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, absolute, null)
                != null) {
            throw new GameTestAssertException("funnel exposed an unsided fluid capability");
        }
    }

    private static Player fullInventoryPlayer(GameTestHelper helper, int heldCount) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int slot = 0; slot < 36; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        }
        player.setItemInHand(
            InteractionHand.MAIN_HAND,
            new ItemStack(Items.WATER_BUCKET, heldCount)
        );
        return player;
    }

    private static void reset(IFluidHandler handler) {
        handler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
    }

    private static int countItem(Player player, Item item) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static void assertStack(ItemStack stack, Item item, int count, String message) {
        if (!stack.is(item) || stack.getCount() != count) {
            throw new GameTestAssertException(message + ": " + stack);
        }
    }

    private static void assertAmount(IFluidHandler handler, int amount, String message) {
        if (handler.getFluidInTank(0).getAmount() != amount) {
            throw new GameTestAssertException(message + ": " + handler.getFluidInTank(0));
        }
    }

    private static void assertFluid(
        IFluidHandler handler,
        net.minecraft.world.level.material.Fluid fluid,
        int amount,
        String message
    ) {
        FluidStack stack = handler.getFluidInTank(0);
        if (!stack.is(fluid) || stack.getAmount() != amount) {
            throw new GameTestAssertException(message + ": " + stack);
        }
    }
}
