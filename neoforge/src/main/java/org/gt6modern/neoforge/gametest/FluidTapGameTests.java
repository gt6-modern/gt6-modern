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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.FluidTapBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Registered-world regression coverage for fluid-tap dispatch and player/world transactions. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidTapGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation CERAMIC_TAP =
        ResourceLocation.parse("gt6modern:machine/placeable/32728");
    private static final ResourceLocation MEASURING_POT =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32738");
    private static final ResourceLocation INFINITY_DRUM =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32067");
    private static final ResourceLocation ENDER_GARBAGE_BIN =
        ResourceLocation.parse("gt6modern:machine/storage_item/32709");
    private static final BlockPos SOURCE = new BlockPos(2, 2, 3);
    private static final BlockPos TAP = new BlockPos(3, 2, 3);
    private static final BlockPos BELOW = TAP.below();

    @GameTest(template = TEMPLATE)
    public void realItemPlacementFacesHostAndUsesItsExactPresentedSide(GameTestHelper helper) {
        helper.setBlock(SOURCE, Gt6Blocks.machineBlocks().get(MEASURING_POT).get().defaultBlockState());
        helper.setBlock(BELOW, Blocks.CAULDRON);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack tapItem = new ItemStack(Gt6Blocks.machineBlocks().get(CERAMIC_TAP).get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tapItem);
        BlockPos absoluteSource = helper.absolutePos(SOURCE);
        var placement = tapItem.useOn(new UseOnContext(
            player,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absoluteSource), Direction.EAST, absoluteSource, false)
        ));
        if (!placement.consumesAction()) {
            throw new GameTestAssertException("real fluid-tap item placement was not accepted: " + placement);
        }
        var placed = helper.getBlockState(TAP);
        if (!placed.is(Gt6Blocks.machineBlocks().get(CERAMIC_TAP).get())
            || placed.getValue(FluidTapBlock.FACING) != Direction.WEST) {
            throw new GameTestAssertException("real placement did not face the clicked host: " + placed);
        }

        fill(source(helper), new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1_000));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(TAP, player);
        assertEmpty(source(helper), "real placed tap did not open the exact host side");
        assertCauldronLevel(helper, 3, "real placed tap host-side dispatch");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void cauldronUsesExact1000_667_334IncrementsAndOnlyTheFacingHost(GameTestHelper helper) {
        setupSourceAndTap(helper, Direction.EAST);
        IFluidHandler source = source(helper);
        fill(source, new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1_000));
        helper.setBlock(BELOW, Blocks.CAULDRON);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        helper.useBlock(TAP, player);
        assertFluid(source, net.minecraft.world.level.material.Fluids.WATER, 1_000,
            "wrong-facing tap drained a non-host");
        if (!helper.getBlockState(BELOW).is(Blocks.CAULDRON)) {
            throw new GameTestAssertException("wrong-facing tap changed the cauldron");
        }

        helper.setBlock(TAP, tapState(Direction.WEST));
        helper.useBlock(TAP, player);
        assertEmpty(source, "1000 mB cauldron fill did not drain the source");
        assertCauldronLevel(helper, 3, "1000 mB empty-cauldron branch");

        fill(source, new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 667));
        helper.setBlock(BELOW, Blocks.WATER_CAULDRON.defaultBlockState()
            .setValue(LayeredCauldronBlock.LEVEL, 1));
        helper.useBlock(TAP, player);
        assertEmpty(source, "667 mB cauldron fill did not drain the source");
        assertCauldronLevel(helper, 3, "667 mB level-one branch");

        fill(source, new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 334));
        helper.setBlock(BELOW, Blocks.WATER_CAULDRON.defaultBlockState()
            .setValue(LayeredCauldronBlock.LEVEL, 2));
        helper.useBlock(TAP, player);
        assertEmpty(source, "334 mB cauldron fill did not drain the source");
        assertCauldronLevel(helper, 3, "334 mB level-two branch");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void cauldronAcceptsCatalogLegacyWaterMembers(GameTestHelper helper) {
        setupSourceAndTap(helper, Direction.WEST);
        IFluidHandler source = source(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        reset(source, fluid("gt6modern:distilled_water", 1_000));
        helper.setBlock(BELOW, Blocks.CAULDRON);
        helper.useBlock(TAP, player);
        assertEmpty(source, "distilled water did not use the legacy FL.water cauldron branch");
        assertCauldronLevel(helper, 3, "distilled-water cauldron branch");

        reset(source, fluid("gt6modern:riverwater", 1_000));
        helper.setBlock(BELOW, Blocks.CAULDRON);
        helper.useBlock(TAP, player);
        assertEmpty(source, "river water did not use the legacy FL.water cauldron branch");
        assertCauldronLevel(helper, 3, "river-water cauldron branch");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void tapHeldContainersRespectStackInventoryFullAndCreativeTransactions(GameTestHelper helper) {
        setupSourceAndTap(helper, Direction.WEST);
        IFluidHandler source = source(helper);

        fill(source, new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1_000));
        Player stacked = helper.makeMockPlayer(GameType.SURVIVAL);
        stacked.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET, 2));
        helper.useBlock(TAP, stacked);
        assertStack(stacked.getMainHandItem(), Items.BUCKET, 1, "survival stack was not consumed once");
        if (countItem(stacked, Items.WATER_BUCKET) != 1) {
            throw new GameTestAssertException("filled output was not inserted once");
        }
        assertEmpty(source, "successful held fill did not drain source");

        reset(source, new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1_000));
        Player full = fullInventoryPlayer(helper, GameType.SURVIVAL, 2);
        helper.useBlock(TAP, full);
        assertStack(full.getMainHandItem(), Items.BUCKET, 2, "inventory-full attempt consumed input");
        assertFluid(source, net.minecraft.world.level.material.Fluids.WATER, 1_000,
            "inventory-full attempt drained source");

        Player single = fullInventoryPlayer(helper, GameType.SURVIVAL, 1);
        helper.useBlock(TAP, single);
        assertStack(single.getMainHandItem(), Items.WATER_BUCKET, 1,
            "single held container did not replace itself with a full inventory");
        assertEmpty(source, "single held replacement did not drain source");

        reset(source, new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1_000));
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.getAbilities().instabuild = true;
        creative.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET, 2));
        helper.useBlock(TAP, creative);
        assertStack(creative.getMainHandItem(), Items.BUCKET, 2, "creative input was consumed");
        if (countItem(creative, Items.WATER_BUCKET) != 1) {
            throw new GameTestAssertException("creative output was not inserted exactly once");
        }
        assertEmpty(source, "creative fill did not drain source");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void registeredFiltersRejectGasAndAcidAcceptMagicAndVoidBeforeFiltering(GameTestHelper helper) {
        setupSourceAndTap(helper, Direction.WEST, INFINITY_DRUM);
        IFluidHandler source = source(helper);

        reset(source, fluid("gt6modern:cryotheum", 1_000));
        Player bucket = helper.makeMockPlayer(GameType.SURVIVAL);
        bucket.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(TAP, bucket);
        ResourceLocation filledId = BuiltInRegistries.ITEM.getKey(bucket.getMainHandItem().getItem());
        if (!ResourceLocation.parse("gt6modern:cryotheum_bucket").equals(filledId)) {
            throw new GameTestAssertException("magic liquid was not accepted by non-magicproof tap: " + filledId);
        }
        assertEmpty(source, "magic liquid container fill did not drain source");

        reset(source, fluid("gt6modern:sulfuric_acid", 1_000));
        Player acidBucket = helper.makeMockPlayer(GameType.SURVIVAL);
        acidBucket.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(TAP, acidBucket);
        assertStack(acidBucket.getMainHandItem(), Items.BUCKET, 1, "acid bypassed ceramic filter");
        assertAmount(source, 1_000, "acid rejection drained source");

        reset(source, fluid("gt6modern:heliumplasma", 1_000));
        Player plasmaBucket = helper.makeMockPlayer(GameType.SURVIVAL);
        plasmaBucket.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(TAP, plasmaBucket);
        assertStack(plasmaBucket.getMainHandItem(), Items.BUCKET, 1, "plasma bypassed gas filter");
        assertAmount(source, 1_000, "plasma rejection drained source");

        Player voider = helper.makeMockPlayer(GameType.SURVIVAL);
        voider.setItemInHand(InteractionHand.MAIN_HAND,
            new ItemStack(Gt6Blocks.machineBlocks().get(ENDER_GARBAGE_BIN).get()));
        reset(source, fluid("gt6modern:carbon_trioxide", 1_000));
        helper.useBlock(TAP, voider);
        assertEmpty(source, "voiding item did not drain gas before filtering");
        reset(source, fluid("gt6modern:sulfuric_acid", 1_000));
        helper.useBlock(TAP, voider);
        assertEmpty(source, "voiding item did not drain acid before filtering");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void registeredTopOpenFailureConservesSourceAndTapExposesNoFluidCapability(GameTestHelper helper) {
        setupSourceAndTap(helper, Direction.WEST);
        helper.setBlock(BELOW, Gt6Blocks.machineBlocks().get(MEASURING_POT).get().defaultBlockState());
        IFluidHandler source = source(helper);
        IFluidHandler target = fluidHandler(helper, BELOW, Direction.UP);
        fill(source, new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1_000));
        fill(target, new FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 1_000));

        helper.useBlock(TAP, helper.makeMockPlayer(GameType.SURVIVAL));
        assertFluid(source, net.minecraft.world.level.material.Fluids.WATER, 1_000,
            "rejected top-open target drained source");
        assertFluid(target, net.minecraft.world.level.material.Fluids.LAVA, 1_000,
            "rejected top-open transfer changed target");

        BlockPos absoluteTap = helper.absolutePos(TAP);
        for (Direction side : Direction.values()) {
            if (helper.getLevel().getCapability(
                    Capabilities.FluidHandler.BLOCK, absoluteTap, side
                ) != null) {
                throw new GameTestAssertException("tap exposed a fluid capability on " + side);
            }
        }
        if (helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, absoluteTap, null
            ) != null) {
            throw new GameTestAssertException("tap exposed an unsided fluid capability");
        }
        helper.succeed();
    }

    private static void setupSourceAndTap(GameTestHelper helper, Direction facing) {
        setupSourceAndTap(helper, facing, MEASURING_POT);
    }

    private static void setupSourceAndTap(GameTestHelper helper, Direction facing, ResourceLocation sourceId) {
        helper.setBlock(SOURCE, Gt6Blocks.machineBlocks().get(sourceId).get().defaultBlockState());
        helper.setBlock(TAP, tapState(facing));
    }

    private static net.minecraft.world.level.block.state.BlockState tapState(Direction facing) {
        return Gt6Blocks.machineBlocks().get(CERAMIC_TAP).get().defaultBlockState()
            .setValue(FluidTapBlock.FACING, facing);
    }

    private static IFluidHandler source(GameTestHelper helper) {
        return fluidHandler(helper, SOURCE, Direction.UP);
    }

    private static IFluidHandler fluidHandler(GameTestHelper helper, BlockPos pos, Direction side) {
        IFluidHandler handler = helper.getLevel().getCapability(
            Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), side
        );
        if (handler == null) throw new GameTestAssertException("missing registered fluid handler at " + pos);
        return handler;
    }

    private static FluidStack fluid(String id, int amount) {
        return new FluidStack(Gt6Fluids.source(FluidId.parse(id)).get(), amount);
    }

    private static void reset(IFluidHandler handler, FluidStack stack) {
        handler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        fill(handler, stack);
    }

    private static void fill(IFluidHandler handler, FluidStack stack) {
        int filled = handler.fill(stack, IFluidHandler.FluidAction.EXECUTE);
        if (filled != stack.getAmount()) {
            throw new GameTestAssertException("could not prepare fluid fixture: " + filled + "/" + stack.getAmount());
        }
    }

    private static Player fullInventoryPlayer(GameTestHelper helper, GameType gameType, int heldBuckets) {
        Player player = helper.makeMockPlayer(gameType);
        for (int slot = 0; slot < 36; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET, heldBuckets));
        return player;
    }

    private static int countItem(Player player, Item item) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static void assertCauldronLevel(GameTestHelper helper, int expected, String message) {
        var state = helper.getBlockState(BELOW);
        if (!state.is(Blocks.WATER_CAULDRON)
            || state.getValue(LayeredCauldronBlock.LEVEL) != expected) {
            throw new GameTestAssertException(message + ": " + state);
        }
    }

    private static void assertStack(ItemStack stack, Item item, int count, String message) {
        if (!stack.is(item) || stack.getCount() != count) {
            throw new GameTestAssertException(message + ": " + stack);
        }
    }

    private static void assertEmpty(IFluidHandler handler, String message) {
        if (!handler.getFluidInTank(0).isEmpty()) {
            throw new GameTestAssertException(message + ": " + handler.getFluidInTank(0));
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
