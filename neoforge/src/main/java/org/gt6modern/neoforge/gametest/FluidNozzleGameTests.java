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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.BronzeDrumBlockEntity;
import org.gt6modern.neoforge.machine.FluidNozzleHost;
import org.gt6modern.neoforge.machine.FluidNozzleBlock;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Registered-world regression coverage for fluid-nozzle dispatch and player transactions. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidNozzleGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation PLASTIC_NOZZLE =
        ResourceLocation.parse("gt6modern:machine/placeable/32747");
    private static final ResourceLocation INFINITY_DRUM =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32067");
    private static final int[] METAL_DRUMS = {32102, 32064, 32716};
    private static final ResourceLocation ENDER_GARBAGE_BIN =
        ResourceLocation.parse("gt6modern:machine/storage_item/32709");
    private static final BlockPos SOURCE = new BlockPos(2, 2, 3);
    private static final BlockPos NOZZLE = new BlockPos(3, 2, 3);

    @GameTest(template = TEMPLATE)
    public void realPlacementFacesHostFillsGasAndExposesNoCapability(GameTestHelper helper) {
        helper.setBlock(SOURCE, Gt6Blocks.machineBlocks().get(INFINITY_DRUM).get().defaultBlockState());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack nozzleItem = new ItemStack(Gt6Blocks.machineBlocks().get(PLASTIC_NOZZLE).get());
        player.setItemInHand(InteractionHand.MAIN_HAND, nozzleItem);
        BlockPos absoluteSource = helper.absolutePos(SOURCE);
        var placement = nozzleItem.useOn(new UseOnContext(
            player,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absoluteSource), Direction.EAST, absoluteSource, false)
        ));
        if (!placement.consumesAction()) {
            throw new GameTestAssertException("real nozzle item placement was not accepted: " + placement);
        }
        var state = helper.getBlockState(NOZZLE);
        if (!state.is(Gt6Blocks.machineBlocks().get(PLASTIC_NOZZLE).get())
            || state.getValue(FluidNozzleBlock.FACING) != Direction.WEST) {
            throw new GameTestAssertException("real nozzle placement did not face its host: " + state);
        }

        IFluidHandler source = source(helper);
        fill(source, fluid("gt6modern:heliumplasma", 1_000));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(NOZZLE, player);
        assertItemId(player.getMainHandItem(), "gt6modern:heliumplasma_bucket",
            "real placed nozzle did not fill the gas container");
        assertEmpty(source, "successful real nozzle transfer did not drain its host");

        BlockPos absoluteNozzle = helper.absolutePos(NOZZLE);
        for (Direction side : Direction.values()) {
            if (helper.getLevel().getCapability(
                    Capabilities.FluidHandler.BLOCK, absoluteNozzle, side
                ) != null) {
                throw new GameTestAssertException("nozzle exposed a fluid capability on " + side);
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void registeredFiltersAcceptGasAndPlasmaAndVoidBeforeFiltering(GameTestHelper helper) {
        setupSourceAndNozzle(helper);
        IFluidHandler source = source(helper);

        reset(source, fluid("gt6modern:cryotheum", 1_000));
        Player liquid = bucketPlayer(helper, GameType.SURVIVAL, 1);
        helper.useBlock(NOZZLE, liquid);
        assertStack(liquid.getMainHandItem(), Items.BUCKET, 1, "liquid bypassed nozzle gas filter");
        assertAmount(source, 1_000, "liquid rejection drained source");

        reset(source, fluid("gt6modern:carbon_trioxide", 1_000));
        Player acidGas = bucketPlayer(helper, GameType.SURVIVAL, 1);
        helper.useBlock(NOZZLE, acidGas);
        assertStack(acidGas.getMainHandItem(), Items.BUCKET, 1, "acid gas bypassed plastic nozzle");
        assertAmount(source, 1_000, "acid gas rejection drained source");

        reset(source, fluid("gt6modern:nitrogenplasma", 1_000));
        Player plasma = bucketPlayer(helper, GameType.SURVIVAL, 1);
        helper.useBlock(NOZZLE, plasma);
        assertItemId(plasma.getMainHandItem(), "gt6modern:nitrogenplasma_bucket",
            "plasma did not pass legacy FL.gas");
        assertEmpty(source, "plasma transfer did not drain source");

        Player voider = helper.makeMockPlayer(GameType.SURVIVAL);
        voider.setItemInHand(InteractionHand.MAIN_HAND,
            new ItemStack(Gt6Blocks.machineBlocks().get(ENDER_GARBAGE_BIN).get()));
        reset(source, fluid("gt6modern:cryotheum", 1_000));
        helper.useBlock(NOZZLE, voider);
        assertEmpty(source, "voiding item did not drain liquid before nozzle filtering");
        reset(source, fluid("gt6modern:carbon_trioxide", 1_000));
        helper.useBlock(NOZZLE, voider);
        assertEmpty(source, "voiding item did not drain acid gas before nozzle filtering");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void nozzleHeldContainersRespectStackInventoryFullAndCreativeTransactions(GameTestHelper helper) {
        setupSourceAndNozzle(helper);
        IFluidHandler source = source(helper);

        fill(source, fluid("gt6modern:heliumplasma", 1_000));
        Player stacked = bucketPlayer(helper, GameType.SURVIVAL, 2);
        helper.useBlock(NOZZLE, stacked);
        assertStack(stacked.getMainHandItem(), Items.BUCKET, 1, "survival stack was not consumed once");
        assertInventoryItemId(stacked, "gt6modern:heliumplasma_bucket", 1);
        assertEmpty(source, "successful stacked fill did not drain source");

        reset(source, fluid("gt6modern:heliumplasma", 1_000));
        Player full = fullInventoryPlayer(helper, GameType.SURVIVAL, 2);
        helper.useBlock(NOZZLE, full);
        assertStack(full.getMainHandItem(), Items.BUCKET, 2, "inventory-full attempt consumed input");
        assertAmount(source, 1_000, "inventory-full attempt drained source");

        Player single = fullInventoryPlayer(helper, GameType.SURVIVAL, 1);
        helper.useBlock(NOZZLE, single);
        assertItemId(single.getMainHandItem(), "gt6modern:heliumplasma_bucket",
            "single held container did not replace itself with a full inventory");
        assertEmpty(source, "single held replacement did not drain source");

        reset(source, fluid("gt6modern:heliumplasma", 1_000));
        Player creative = bucketPlayer(helper, GameType.CREATIVE, 2);
        creative.getAbilities().instabuild = true;
        helper.useBlock(NOZZLE, creative);
        assertStack(creative.getMainHandItem(), Items.BUCKET, 2, "creative input was consumed");
        assertInventoryItemId(creative, "gt6modern:heliumplasma_bucket", 1);
        assertEmpty(source, "creative fill did not drain source");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void dedicatedMetalDrumsRealNozzlePlacementFillsNitrogen(GameTestHelper helper) {
        for (int drumId : METAL_DRUMS) {
            helper.setBlock(NOZZLE, Blocks.AIR.defaultBlockState());
            helper.setBlock(SOURCE, Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + drumId)).get().defaultBlockState());

            var entity = helper.getBlockEntity(SOURCE);
            if (!(entity instanceof BronzeDrumBlockEntity drum)) {
                throw new GameTestAssertException("drum " + drumId + " did not create a dedicated drum entity: " + entity);
            }
            if (drum.getType() != Gt6BlockEntities.BRONZE_DRUM.get()) {
                throw new GameTestAssertException("drum " + drumId + " registered the wrong type: " + drum.getType());
            }
            if (!(entity instanceof FluidNozzleHost)) {
                throw new GameTestAssertException("drum " + drumId + " lacks FluidNozzleHost");
            }

            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack nozzleItem = new ItemStack(Gt6Blocks.machineBlocks().get(PLASTIC_NOZZLE).get());
            player.setItemInHand(InteractionHand.MAIN_HAND, nozzleItem);
            BlockPos absoluteSource = helper.absolutePos(SOURCE);
            var placement = nozzleItem.useOn(new UseOnContext(
                player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absoluteSource), Direction.EAST, absoluteSource, false)
            ));
            if (!placement.consumesAction()) {
                throw new GameTestAssertException("drum " + drumId + " real nozzle placement was not accepted: " + placement);
            }
            var state = helper.getBlockState(NOZZLE);
            if (!state.is(Gt6Blocks.machineBlocks().get(PLASTIC_NOZZLE).get())
                || state.getValue(FluidNozzleBlock.FACING) != Direction.WEST) {
                throw new GameTestAssertException("drum " + drumId + " real nozzle placement did not face its host: " + state);
            }

            IFluidHandler source = source(helper);
            reset(source, fluid("gt6modern:nitrogen", 1_000));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            helper.useBlock(NOZZLE, player);
            assertItemId(player.getMainHandItem(), "gt6modern:nitrogen_bucket",
                "drum " + drumId + " did not fill a nitrogen bucket");
            assertEmpty(source, "drum " + drumId + " did not drain exactly one bucket");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void dedicatedMetalDrumsRespectFullInventoryAndSealedMode(GameTestHelper helper) {
        for (int drumId : METAL_DRUMS) {
            helper.setBlock(SOURCE, Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + drumId)).get().defaultBlockState());
            helper.setBlock(NOZZLE, Gt6Blocks.machineBlocks().get(PLASTIC_NOZZLE).get().defaultBlockState()
                .setValue(FluidNozzleBlock.FACING, Direction.WEST));

            var entity = helper.getBlockEntity(SOURCE);
            if (!(entity instanceof BronzeDrumBlockEntity drum)) {
                throw new GameTestAssertException("drum " + drumId + " lost its dedicated entity: " + entity);
            }
            if (drum.getType() != Gt6BlockEntities.BRONZE_DRUM.get()) {
                throw new GameTestAssertException("drum " + drumId + " registered the wrong type: " + drum.getType());
            }
            IFluidHandler source = source(helper);

            reset(source, fluid("gt6modern:nitrogen", 1_000));
            Player full = fullInventoryPlayer(helper, GameType.SURVIVAL, 2);
            helper.useBlock(NOZZLE, full);
            assertStack(full.getMainHandItem(), Items.BUCKET, 2,
                "drum " + drumId + " consumed input with a full inventory");
            assertAmount(source, 1_000, "drum " + drumId + " drained with a full inventory");

            var registries = helper.getLevel().registryAccess();
            var saved = drum.saveWithFullMetadata(registries);
            var barrel = new net.minecraft.nbt.CompoundTag();
            barrel.putInt("mode", 2);
            barrel.putLong("sealed_ticks", 0);
            saved.put("gt6modern_barrel", barrel);
            drum.loadWithComponents(saved, registries);

            Player sealedPlayer = bucketPlayer(helper, GameType.SURVIVAL, 1);
            helper.useBlock(NOZZLE, sealedPlayer);
            assertStack(sealedPlayer.getMainHandItem(), Items.BUCKET, 1,
                "sealed drum " + drumId + " allowed a nozzle transfer");
            assertAmount(source, 1_000, "sealed drum " + drumId + " lost its contents");

            var unsealed = drum.saveWithFullMetadata(registries);
            var openBarrel = new net.minecraft.nbt.CompoundTag();
            openBarrel.putInt("mode", 0);
            openBarrel.putLong("sealed_ticks", 0);
            unsealed.put("gt6modern_barrel", openBarrel);
            drum.loadWithComponents(unsealed, registries);
            reset(source, fluid("gt6modern:nitrogen", 1_000));
            Player restored = bucketPlayer(helper, GameType.SURVIVAL, 1);
            helper.useBlock(NOZZLE, restored);
            assertItemId(restored.getMainHandItem(), "gt6modern:nitrogen_bucket",
                "unsealed drum " + drumId + " did not resume nozzle access");
            assertEmpty(source, "unsealed drum " + drumId + " did not drain on resumed access");
        }
        helper.succeed();
    }

    private static void setupSourceAndNozzle(GameTestHelper helper) {
        helper.setBlock(SOURCE, Gt6Blocks.machineBlocks().get(INFINITY_DRUM).get().defaultBlockState());
        helper.setBlock(NOZZLE, Gt6Blocks.machineBlocks().get(PLASTIC_NOZZLE).get().defaultBlockState()
            .setValue(FluidNozzleBlock.FACING, Direction.WEST));
    }

    private static IFluidHandler source(GameTestHelper helper) {
        IFluidHandler handler = helper.getLevel().getCapability(
            Capabilities.FluidHandler.BLOCK, helper.absolutePos(SOURCE), Direction.UP
        );
        if (handler == null) throw new GameTestAssertException("missing infinity-drum fluid handler");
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

    private static Player bucketPlayer(GameTestHelper helper, GameType type, int count) {
        Player player = helper.makeMockPlayer(type);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET, count));
        return player;
    }

    private static Player fullInventoryPlayer(GameTestHelper helper, GameType type, int heldBuckets) {
        Player player = helper.makeMockPlayer(type);
        for (int slot = 0; slot < 36; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET, heldBuckets));
        return player;
    }

    private static void assertStack(ItemStack stack, Item item, int count, String message) {
        if (!stack.is(item) || stack.getCount() != count) {
            throw new GameTestAssertException(message + ": " + stack);
        }
    }

    private static void assertItemId(ItemStack stack, String expected, String message) {
        ResourceLocation actual = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!ResourceLocation.parse(expected).equals(actual) || stack.getCount() != 1) {
            throw new GameTestAssertException(message + ": " + stack + " / " + actual);
        }
    }

    private static void assertInventoryItemId(Player player, String expected, int count) {
        ResourceLocation id = ResourceLocation.parse(expected);
        int found = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (id.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))) found += stack.getCount();
        }
        if (found != count) {
            throw new GameTestAssertException("expected " + count + " of " + id + ", found " + found);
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
}
