// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.portal.PortalEndpoint;
import org.gt6modern.core.machine.portal.PortalPairing;
import org.gt6modern.core.machine.portal.PortalSide;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;

/**
 * P12-E02/S2 portal-side cover integration.
 *
 * <p>The relay resolves a paired target's neighbour as
 * {@code targetPos.relative(side.getOpposite())}, so the fixture deliberately
 * builds the chest/pipe neighbours around the target endpoint rather than
 * reusing the endpoint position. Both endpoint BEs are real physical blocks in
 * the helper's own dimension with opposite {@link PortalSide}s, i.e. a
 * deliberately same-dimension controlled fixture; it exercises only the live
 * relay + per-resource filter path, not cross-dimensional discovery.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class PortalCoverGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final ResourceLocation PORTAL =
        ResourceLocation.parse("gt6modern:machine/portal/32001");

    private static final Direction ITEM_FACE = Direction.NORTH;
    private static final Direction FLUID_FACE = Direction.EAST;

    private static final long SOURCE_NODE_ID = 9_100_000_001L;
    private static final long TARGET_NODE_ID = 9_100_000_002L;

    private static final int AMOUNT = 100;

    @GameTest(template = TEMPLATE)
    public void portalCoverInstallAndRelayWhitelist(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        // Relay resolves targetPos.relative(side.getOpposite()); the target
        // endpoint sits one block away from each neighbour.
        BlockPos targetEndpointPos = new BlockPos(4, 1, 3);
        BlockPos chestPos = targetEndpointPos.relative(ITEM_FACE.getOpposite()); // (4,1,4)
        BlockPos pipePos = targetEndpointPos.relative(FLUID_FACE.getOpposite());   // (3,1,3)

        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(PORTAL).get());
        helper.setBlock(targetEndpointPos, Gt6Blocks.machineBlocks().get(PORTAL).get());
        helper.setBlock(chestPos, Blocks.CHEST);
        helper.setBlock(pipePos, Gt6Blocks.BRONZE_FLUID_PIPE.get());

        MachineBlockEntity machine = machineAt(helper, pos);
        MachineBlockEntity targetMachine = machineAt(helper, targetEndpointPos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        PortalPairing pairing = PortalChannels.pairingFor(machine.portal().channel());
        machine.portal().registerForTest(SOURCE_NODE_ID);
        targetMachine.portal().registerForTest(TARGET_NODE_ID);

        try {
            helper.assertTrue(targetMachine.activatePortalByPlayer(true),
                "target portal activation must succeed");
            // Item cover install while the runtime is inactive.
            ItemStack coverItem = new ItemStack(Gt6Items.ITEM_FILTER_COVER.get());
            ItemInteractionResult itemInstall = useItemOn(helper, pos, ITEM_FACE, player, coverItem);
            helper.assertTrue(itemInstall == ItemInteractionResult.SUCCESS,
                "item cover install should succeed, got " + itemInstall);
            helper.assertTrue(coverItem.isEmpty(), "the item cover stack must be consumed");
            AttachmentSide itemSide = AttachmentDirections.attachmentSide(ITEM_FACE);
            helper.assertTrue(machine.attachments().attachment(itemSide).isPresent(),
                "item cover attachment must be present");

            // Configure the item whitelist to iron only.
            ItemStack ironSample = new ItemStack(Items.IRON_INGOT, 2);
            ItemInteractionResult itemConfigure = useItemOn(helper, pos, ITEM_FACE, player, ironSample);
            helper.assertTrue(itemConfigure == ItemInteractionResult.SUCCESS,
                "item cover configure should succeed, got " + itemConfigure);

            // Fluid cover install while the runtime is inactive.
            ItemStack coverFluid = new ItemStack(Gt6Items.FLUID_FILTER_COVER.get());
            ItemInteractionResult fluidInstall = useItemOn(helper, pos, FLUID_FACE, player, coverFluid);
            helper.assertTrue(fluidInstall == ItemInteractionResult.SUCCESS,
                "fluid cover install should succeed, got " + fluidInstall);
            helper.assertTrue(coverFluid.isEmpty(), "the fluid cover stack must be consumed");
            AttachmentSide fluidSide = AttachmentDirections.attachmentSide(FLUID_FACE);
            helper.assertTrue(machine.attachments().attachment(fluidSide).isPresent(),
                "fluid cover attachment must be present");

            // Configure the fluid whitelist to water only.
            ItemStack waterBucket = new ItemStack(Items.WATER_BUCKET);
            ItemInteractionResult fluidConfigure = useItemOn(helper, pos, FLUID_FACE, player, waterBucket);
            helper.assertTrue(fluidConfigure == ItemInteractionResult.SUCCESS,
                "fluid cover configure should succeed, got " + fluidConfigure);

            // Inactive runtime exposes no relayed handlers.
            helper.assertTrue(machine.itemHandler(ITEM_FACE) == null,
                "inactive portal must not expose a relayed item handler");
            helper.assertTrue(machine.fluidHandler(FLUID_FACE) == null,
                "inactive portal must not expose a relayed fluid handler");

            // Activate but stay unpaired: handlers must STILL be null.
            helper.assertTrue(machine.activatePortalByPlayer(true), "activation must succeed");
            helper.assertTrue(machine.itemHandler(ITEM_FACE) == null,
                "active unpaired portal must not expose a relayed item handler");
            helper.assertTrue(machine.fluidHandler(FLUID_FACE) == null,
                "active unpaired portal must not expose a relayed fluid handler");

            // Now register the pair (same dimension, opposite sides — see class doc).
            pairing.register(sourceEndpoint(helper, pairing, pos));
            pairing.register(targetEndpoint(helper, pairing, targetEndpointPos));

            // Native dispatcher through the level; exercises the capability path.
            IItemHandler sourceItems = helper.getLevel().getCapability(
                Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), ITEM_FACE);
            helper.assertTrue(sourceItems != null, "active paired portal must expose an item handler");
            IFluidHandler sourceFluids = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), FLUID_FACE);
            helper.assertTrue(sourceFluids != null, "active paired portal must expose a fluid handler");

            IItemHandler rawChest = helper.getLevel().getCapability(
                Capabilities.ItemHandler.BLOCK, helper.absolutePos(chestPos), ITEM_FACE);
            helper.assertTrue(rawChest != null, "chest must expose an item handler");
            BronzeFluidPipeBlockEntity pipe = (BronzeFluidPipeBlockEntity) helper.getLevel()
                .getBlockEntity(helper.absolutePos(pipePos));
            IFluidHandler rawPipe = pipe.fluidHandler(FLUID_FACE);
            helper.assertTrue(rawPipe != null, "the fluid pipe must expose a fluid handler");

            // --- Item whitelist: allowed iron inserts/exits via EXECUTE ---
            ItemStack allowed = new ItemStack(Items.IRON_INGOT, 1);
            helper.assertTrue(countItem(rawChest, Items.IRON_INGOT) == 0,
                "chest must start with no iron before the item whitelist checks");
            helper.assertTrue(sourceItems.insertItem(0, allowed.copy(), true).isEmpty(),
                "iron must pass the item whitelist (simulate)");
            helper.assertTrue(countItem(rawChest, Items.IRON_INGOT) == 0,
                "simulated iron insert must not mutate the chest");
            helper.assertTrue(sourceItems.insertItem(0, allowed.copy(), false).isEmpty(),
                "iron insert must execute through the portal");
            helper.assertTrue(countItem(rawChest, Items.IRON_INGOT) == 1,
                "exactly one iron must land in the chest");

            helper.assertTrue(sourceItems.extractItem(0, 1, true).getCount() == 1,
                "iron must be extractable (simulate)");
            helper.assertTrue(countItem(rawChest, Items.IRON_INGOT) == 1,
                "simulated iron extract must not mutate the chest");
            ItemStack extracted = sourceItems.extractItem(0, 1, false);
            helper.assertTrue(extracted.getCount() == 1 && extracted.is(Items.IRON_INGOT),
                "exactly one iron must extract");
            helper.assertTrue(countItem(rawChest, Items.IRON_INGOT) == 0,
                "the chest must be empty after the executed iron extract");

            // --- Item whitelist: blocked gold, no mutation on SIMULATE/EXECUTE ---
            ItemStack rejected = new ItemStack(Items.GOLD_INGOT, 1);
            helper.assertTrue(sourceItems.insertItem(0, rejected.copy(), true).getCount() == 1,
                "gold must be rejected on simulate insert");
            helper.assertTrue(countItem(rawChest, Items.GOLD_INGOT) == 0,
                "rejected simulate insert must leave the chest with no gold");
            helper.assertTrue(sourceItems.insertItem(0, rejected.copy(), false).getCount() == 1,
                "gold must be rejected on execute insert");
            helper.assertTrue(countItem(rawChest, Items.GOLD_INGOT) == 0,
                "rejected execute insert must leave the chest with no gold");
            helper.assertTrue(sourceItems.extractItem(0, 1, true).isEmpty(),
                "nothing must be extractable (simulate) while the chest holds no gold");

            // Seed gold directly into the raw chest, then block extraction.
            helper.assertTrue(rawChest.insertItem(0, rejected.copy(), false).isEmpty(),
                "raw chest must accept the gold seed");
            helper.assertTrue(countItem(rawChest, Items.GOLD_INGOT) == 1,
                "the raw chest must hold exactly one seeded gold");
            int goldBefore = countItem(rawChest, Items.GOLD_INGOT);
            helper.assertTrue(sourceItems.extractItem(0, 1, true).isEmpty(),
                "gold must be rejected on simulate extract");
            helper.assertTrue(sourceItems.extractItem(0, 1, false).isEmpty(),
                "gold must be rejected on execute extract");
            helper.assertTrue(countItem(rawChest, Items.GOLD_INGOT) == goldBefore,
                "rejected gold extraction must not mutate the chest");
            rawChest.extractItem(0, goldBefore, false); // cleanup seed via raw access

            // --- Fluid whitelist: allowed water fill/drain via EXECUTE ---
            helper.assertTrue(rawPipeFill(rawPipe) == 0, "pipe must start empty");
            helper.assertTrue(sourceFluids.fill(new FluidStack(Fluids.WATER, AMOUNT),
                IFluidHandler.FluidAction.SIMULATE) == AMOUNT,
                "water must pass the fluid whitelist (simulate)");
            helper.assertTrue(rawPipeFill(rawPipe) == 0,
                "simulated water fill must not mutate the pipe");
            helper.assertTrue(sourceFluids.fill(new FluidStack(Fluids.WATER, AMOUNT),
                IFluidHandler.FluidAction.EXECUTE) == AMOUNT,
                "water fill must execute through the portal");
            FluidStack pipeAfterFill = rawPipe.drain(AMOUNT, IFluidHandler.FluidAction.SIMULATE);
            helper.assertTrue(pipeAfterFill.getAmount() == AMOUNT
                && pipeAfterFill.getFluid() == Fluids.WATER,
                "exactly " + AMOUNT + "mB of water must land in the pipe");

            helper.assertTrue(sourceFluids.drain(new FluidStack(Fluids.WATER, AMOUNT),
                IFluidHandler.FluidAction.SIMULATE).getAmount() == AMOUNT,
                "water must be drainable (simulate)");
            FluidStack pipeAfterDrainSimulate = rawPipe.drain(AMOUNT, IFluidHandler.FluidAction.SIMULATE);
            helper.assertTrue(pipeAfterDrainSimulate.getAmount() == AMOUNT
                && pipeAfterDrainSimulate.getFluid() == Fluids.WATER,
                "simulated water drain must not mutate the pipe");
            FluidStack drained = sourceFluids.drain(new FluidStack(Fluids.WATER, AMOUNT),
                IFluidHandler.FluidAction.EXECUTE);
            helper.assertTrue(drained.getAmount() == AMOUNT && drained.getFluid() == Fluids.WATER,
                "water drain must execute through the portal with identity and amount");
            helper.assertTrue(rawPipeFill(rawPipe) == 0,
                "the pipe must be empty after the drain");

            // --- Fluid whitelist: blocked distilled water, no mutation on SIMULATE/EXECUTE ---
            var blockedFluid = Gt6Fluids.DISTILLED_WATER.get();

            // Positive raw control: the pipe must accept the blocked fluid while empty.
            helper.assertTrue(rawPipe.fill(new FluidStack(blockedFluid, AMOUNT), IFluidHandler.FluidAction.SIMULATE) == AMOUNT,
                "the raw pipe must accept the rejected fluid in simulate mode");
            helper.assertTrue(rawPipeFill(rawPipe) == 0,
                "the raw pipe must still be empty after the simulate control");

            helper.assertTrue(sourceFluids.fill(new FluidStack(blockedFluid, AMOUNT),
                IFluidHandler.FluidAction.SIMULATE) == 0,
                "distilled water must be rejected on simulate fill");
            helper.assertTrue(rawPipeFill(rawPipe) == 0,
                "rejected distilled water simulate fill must not mutate the pipe");
            helper.assertTrue(sourceFluids.fill(new FluidStack(blockedFluid, AMOUNT),
                IFluidHandler.FluidAction.EXECUTE) == 0,
                "distilled water must be rejected on execute fill");
            helper.assertTrue(rawPipeFill(rawPipe) == 0,
                "rejected distilled water execute fill must not mutate the pipe");

            // Seed distilled water directly, then block both drain overloads.
            helper.assertTrue(rawPipe.fill(new FluidStack(blockedFluid, AMOUNT),
                IFluidHandler.FluidAction.EXECUTE) == AMOUNT,
                "raw pipe must accept the distilled water seed");
            FluidStack pipeAfterBlockedSeed = rawPipe.drain(AMOUNT, IFluidHandler.FluidAction.SIMULATE);
            helper.assertTrue(pipeAfterBlockedSeed.getAmount() == AMOUNT
                && pipeAfterBlockedSeed.getFluid() == blockedFluid,
                "the pipe must hold exactly " + AMOUNT + "mB of the distilled water seed");

            helper.assertTrue(sourceFluids.drain(new FluidStack(blockedFluid, AMOUNT),
                IFluidHandler.FluidAction.SIMULATE).isEmpty(),
                "distilled water must be rejected on simulate drain (typed)");
            helper.assertTrue(sourceFluids.drain(AMOUNT,
                IFluidHandler.FluidAction.SIMULATE).isEmpty(),
                "distilled water must be rejected on simulate drain (amount)");
            helper.assertTrue(sourceFluids.drain(new FluidStack(blockedFluid, AMOUNT),
                IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "distilled water must be rejected on execute drain (typed)");
            helper.assertTrue(sourceFluids.drain(AMOUNT,
                IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "distilled water must be rejected on execute drain (amount)");

            FluidStack pipeAfterBlockedDrains = rawPipe.drain(AMOUNT, IFluidHandler.FluidAction.SIMULATE);
            helper.assertTrue(pipeAfterBlockedDrains.getAmount() == AMOUNT
                && pipeAfterBlockedDrains.getFluid() == blockedFluid,
                "rejected distilled water drains must not mutate resource identity or amount");

            // Removing the target drops the relay entirely.
            pairing.unregister(TARGET_NODE_ID);
            helper.assertTrue(helper.getLevel().getCapability(
                Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), ITEM_FACE) == null,
                "unregistered target must drop the item relay");
            helper.assertTrue(helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), FLUID_FACE) == null,
                "unregistered target must drop the fluid relay");
        } finally {
            machine.portal().unregister();
            targetMachine.portal().unregister();
            pairing.unregister(TARGET_NODE_ID);
            helper.setBlock(pos, Blocks.AIR);
            helper.setBlock(targetEndpointPos, Blocks.AIR);
        }

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // P12-E02 S2 additive coverage: a real portal (gt6modern:machine/portal/32001)
    // relaying to a real ToolMixingBowl (gt6modern:machine/tool_machine/32706)
    // through the native capability path, so the actual registered drain path
    // (not a fake wrapper) is exercised against the fluid whitelist.
    // ------------------------------------------------------------------

    private static final ResourceLocation BOWL =
        ResourceLocation.parse("gt6modern:machine/tool_machine/32706");

    @GameTest(template = TEMPLATE)
    public void portalCoverRelaysRealMixingBowlDrainGate(GameTestHelper helper) {
        long sourceId = 9_100_000_011L;
        long targetId = 9_100_000_012L;

        BlockPos pos = new BlockPos(2, 1, 2);
        BlockPos targetPos = new BlockPos(4, 1, 3);
        BlockPos bowlPos = targetPos.relative(FLUID_FACE.getOpposite()); // (3,1,3)

        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(PORTAL).get());
        helper.setBlock(targetPos, Gt6Blocks.machineBlocks().get(PORTAL).get());
        helper.setBlock(bowlPos, Gt6Blocks.machineBlocks().get(BOWL).get());

        MachineBlockEntity machine = machineAt(helper, pos);
        MachineBlockEntity targetMachine = machineAt(helper, targetPos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        var blockedFluid = Gt6Fluids.DISTILLED_WATER.get();

        PortalPairing pairing = PortalChannels.pairingFor(machine.portal().channel());
        machine.portal().registerForTest(sourceId);
        targetMachine.portal().registerForTest(targetId);

        try {
            helper.assertTrue(targetMachine.activatePortalByPlayer(true),
                "target portal activation must succeed");
            // Install the fluid filter cover and configure a water whitelist via the
            // real interaction path (same as the existing test).
            ItemStack coverFluid = new ItemStack(Gt6Items.FLUID_FILTER_COVER.get());
            ItemInteractionResult fluidInstall = useItemOn(helper, pos, FLUID_FACE, player, coverFluid);
            helper.assertTrue(fluidInstall == ItemInteractionResult.SUCCESS,
                "fluid cover install should succeed, got " + fluidInstall);
            ItemStack waterBucket = new ItemStack(Items.WATER_BUCKET);
            ItemInteractionResult fluidConfigure = useItemOn(helper, pos, FLUID_FACE, player, waterBucket);
            helper.assertTrue(fluidConfigure == ItemInteractionResult.SUCCESS,
                "fluid cover configure should succeed, got " + fluidConfigure);

            helper.assertTrue(machine.activatePortalByPlayer(true), "activation must succeed");
            pairing.register(sourceEndpoint(helper, pairing, pos, sourceId));
            pairing.register(targetEndpoint(helper, pairing, targetPos, targetId));

            // Actual native handlers: portal side through the level capability, bowl raw
            // through the level capability as well.
            IFluidHandler portal = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), FLUID_FACE);
            helper.assertTrue(portal != null, "active paired portal must expose a fluid handler");
            IFluidHandler rawBowl = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(bowlPos), FLUID_FACE);
            helper.assertTrue(rawBowl != null, "the mixing bowl must expose a fluid handler");

            // --- Phase 1: input water / output distilled; portal must deny the drain ---
            seedBowlTanks(helper, bowlPos, Fluids.WATER, 250, blockedFluid, 200);

            FluidStack rawSim1 = rawBowl.drain(100, IFluidHandler.FluidAction.SIMULATE);
            helper.assertTrue(rawSim1.getAmount() == 100 && rawSim1.getFluid() == blockedFluid,
                "raw bowl SIMULATE drain must resolve the distilled output");
            helper.assertTrue(portal.drain(100, IFluidHandler.FluidAction.SIMULATE).isEmpty(),
                "distilled water must be rejected on portal SIMULATE drain");
            helper.assertTrue(portal.drain(100, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "distilled water must be rejected on portal EXECUTE drain");
            assertBowlTanks(helper, rawBowl, blockedFluid, 200, Fluids.WATER, 250,
                "rejected distilled drains must not mutate the bowl");

            // --- Phase 2: input distilled / output water; portal relays the drain ---
            seedBowlTanks(helper, bowlPos, blockedFluid, 250, Fluids.WATER, 200);

            FluidStack sim2 = portal.drain(100, IFluidHandler.FluidAction.SIMULATE);
            helper.assertTrue(sim2.getAmount() == 100 && sim2.getFluid() == Fluids.WATER,
                "water must be relayed on portal SIMULATE drain");
            assertBowlTanks(helper, rawBowl, Fluids.WATER, 200, blockedFluid, 250,
                "portal SIMULATE must not mutate the bowl");

            FluidStack exec2 = portal.drain(100, IFluidHandler.FluidAction.EXECUTE);
            helper.assertTrue(exec2.getAmount() == 100 && exec2.getFluid() == Fluids.WATER,
                "water must be relayed on portal EXECUTE drain");
            assertBowlTanks(helper, rawBowl, Fluids.WATER, 100, blockedFluid, 250,
                "portal EXECUTE must reduce the output to 100 and leave the input");

            FluidStack finish = portal.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
            helper.assertTrue(finish.getAmount() == 100 && finish.getFluid() == Fluids.WATER,
                "the remaining output must drain with a large max");
            assertBowlTanks(helper, rawBowl, Fluids.WATER, 0, blockedFluid, 250,
                "output must be empty and input untouched after the finish drain");
            helper.assertTrue(portal.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE).isEmpty(),
                "further SIMULATE drain on an empty output must be empty");
            helper.assertTrue(portal.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "further EXECUTE drain on an empty output must be empty");
        } finally {
            machine.portal().unregister();
            targetMachine.portal().unregister();
            pairing.unregister(targetId);
            helper.setBlock(pos, Blocks.AIR);
            helper.setBlock(targetPos, Blocks.AIR);
        }

        helper.succeed();
    }

    private static void seedBowlTanks(
        GameTestHelper helper, BlockPos bowlPos, Fluid input, int inputAmount,
        Fluid output, int outputAmount
    ) {
        ToolMixingBowlBlockEntity bowl =
            (ToolMixingBowlBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(bowlPos));
        var registries = helper.getLevel().registryAccess();
        var tag = bowl.saveWithoutMetadata(registries);
        var data = tag.getCompound("gt6modern_mixing_bowl");
        data.putInt("version", 1);
        var inputTanks = new net.minecraft.nbt.ListTag();
        var outputTanks = new net.minecraft.nbt.ListTag();
        for (int i = 0; i < 6; i++) {
            inputTanks.add(i == 0 ? tankTag(input, inputAmount) : new CompoundTag());
        }
        for (int i = 0; i < 2; i++) {
            outputTanks.add(i == 0 ? tankTag(output, outputAmount) : new CompoundTag());
        }
        data.put("input_tanks", inputTanks);
        data.put("output_tanks", outputTanks);
        tag.put("gt6modern_mixing_bowl", data);
        bowl.loadWithComponents(tag, registries);
    }

    private static CompoundTag tankTag(Fluid fluid, int amount) {
        var tag = new CompoundTag();
        tag.putString("fluid_id", BuiltInRegistries.FLUID.getKey(fluid).toString());
        tag.putLong("amount_mb", amount);
        return tag;
    }

    private static void assertBowlTanks(
        GameTestHelper helper, IFluidHandler bowl,
        Fluid output, int outputAmount, Fluid input, int inputAmount, String message
    ) {
        FluidStack seenInput = bowl.getFluidInTank(0);
        helper.assertTrue(seenInput.getAmount() == inputAmount && seenInput.getFluid() == input,
            message + ": input identity/amount must be preserved");
        if (outputAmount == 0) {
            helper.assertTrue(bowl.getFluidInTank(6).isEmpty(),
                message + ": output must be empty");
            helper.assertTrue(bowl.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE).isEmpty(),
                message + ": drain must report an empty output");
        } else {
            FluidStack seenOutput = bowl.getFluidInTank(6);
            helper.assertTrue(seenOutput.getAmount() == outputAmount && seenOutput.getFluid() == output,
                message + ": output identity/amount must be preserved");
        }
    }

    private static int rawPipeFill(IFluidHandler rawPipe) {
        return rawPipe.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE).getAmount();
    }

    private static int countItem(IItemHandler handler, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack candidate = handler.getStackInSlot(slot);
            if (candidate.is(item)) {
                total += candidate.getCount();
            }
        }
        return total;
    }

    private static MachineBlockEntity machineAt(GameTestHelper helper, BlockPos pos) {
        return (MachineBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }

    private static PortalEndpoint sourceEndpoint(
        GameTestHelper helper, PortalPairing pairing, BlockPos pos
    ) {
        return new PortalEndpoint(
            SOURCE_NODE_ID,
            pairing.channel(),
            PortalSide.A,
            helper.getLevel().dimension().location().toString(),
            helper.absolutePos(pos).getX(),
            helper.absolutePos(pos).getY(),
            helper.absolutePos(pos).getZ(),
            true
        );
    }

    private static PortalEndpoint sourceEndpoint(
        GameTestHelper helper, PortalPairing pairing, BlockPos pos, long nodeId
    ) {
        return new PortalEndpoint(
            nodeId,
            pairing.channel(),
            PortalSide.A,
            helper.getLevel().dimension().location().toString(),
            helper.absolutePos(pos).getX(),
            helper.absolutePos(pos).getY(),
            helper.absolutePos(pos).getZ(),
            true
        );
    }

    private static PortalEndpoint targetEndpoint(
        GameTestHelper helper, PortalPairing pairing, BlockPos targetEndpointPos
    ) {
        return new PortalEndpoint(
            TARGET_NODE_ID,
            pairing.channel(),
            PortalSide.B,
            helper.getLevel().dimension().location().toString(),
            helper.absolutePos(targetEndpointPos).getX(),
            helper.absolutePos(targetEndpointPos).getY(),
            helper.absolutePos(targetEndpointPos).getZ(),
            true
        );
    }

    private static PortalEndpoint targetEndpoint(
        GameTestHelper helper, PortalPairing pairing, BlockPos targetEndpointPos, long nodeId
    ) {
        return new PortalEndpoint(
            nodeId,
            pairing.channel(),
            PortalSide.B,
            helper.getLevel().dimension().location().toString(),
            helper.absolutePos(targetEndpointPos).getX(),
            helper.absolutePos(targetEndpointPos).getY(),
            helper.absolutePos(targetEndpointPos).getZ(),
            true
        );
    }

    private static ItemInteractionResult useItemOn(
        GameTestHelper helper,
        BlockPos pos,
        Direction face,
        Player player,
        ItemStack stack
    ) {
        var level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(
            Vec3.atCenterOf(absolute).add(
                face.getStepX() * 0.5D, face.getStepY() * 0.5D, face.getStepZ() * 0.5D),
            face,
            absolute,
            false
        );
        Block block = level.getBlockState(absolute).getBlock();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return ((MachineBlock) block).useItemOn(stack, level.getBlockState(absolute),
            level, absolute, player, InteractionHand.MAIN_HAND, hit);
    }
}
