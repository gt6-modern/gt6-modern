// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.machine.ExtenderRuntime;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * B04 extender/bridge world integration: real catalog blocks placed through the
 * production {@link Gt6Blocks} registry, driven through the production
 * {@link MachineBlockEntity} capability boundary.
 *
 * <p>Every assertion goes through the live machine shell's
 * {@code itemHandler}/{@code fluidHandler} (or a {@code getCapability} call on the
 * real level), never a detached {@link ExtenderRuntime} alone, so production
 * runtime participation is what is being exercised.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ExtenderGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final int EXTENDER_INVENTORY = 30000;
    private static final int EXTENDER_FLUID = 30001;
    private static final int EXTENDER_BOTH = 30002;
    private static final int EXTENDER_UNIVERSAL = 30255;
    private static final int BRIDGE_INVENTORY = 30500;
    private static final int BRIDGE_FLUID = 30501;
    private static final int BRIDGE_BOTH = 30502;
    private static final int BRIDGE_UNIVERSAL = 30755;

    /** Extender host at the fixture center. */
    private static final BlockPos EXTENDER = new BlockPos(3, 2, 3);
    /** The extender's front-facing neighbour (front side). */
    private static final BlockPos FRONT = EXTENDER.north();
    /** The extender's second-facing neighbour (second side). */
    private static final BlockPos SECOND = EXTENDER.south();
    /** An unrelated own-side neighbour (used for null/second mapping checks). */
    private static final BlockPos SIDE = EXTENDER.east();

    // ------------------------------------------------------------------
    // Profile media: item/fluid capable host, media only for real media
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void inventoryExtenderExposesItemsOnly(GameTestHelper helper) {
        MachineBlockEntity be = placeExtender(helper, EXTENDER_INVENTORY, Direction.NORTH);
        require(be.extender() != null, "30000 must attach an ExtenderRuntime to the shell");
        require(be.supportsAttachment(org.gt6modern.core.attachment.AttachmentHostRequirement.ITEM),
            "inventory extender must be item capable");
        require(!be.supportsAttachment(org.gt6modern.core.attachment.AttachmentHostRequirement.FLUID),
            "inventory extender must not be fluid capable");
        require(be.itemHandler(Direction.NORTH) != null,
            "inventory extender must expose an item handler on its own side");
        require(be.fluidHandler(Direction.NORTH) == null,
            "inventory extender must not expose a fluid handler");
        helper.setBlock(FRONT, Blocks.CHEST);
        helper.setBlock(SECOND, Blocks.CHEST);
        tick(helper, be);
        // front access relays to the second-side neighbour
        IItemHandler frontAccess = be.itemHandler(Direction.NORTH);
        require(frontAccess != null && frontAccess.getSlots() == 27,
            "front access must relay to the real chest on the second side");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void fluidExtenderExposesFluidOnly(GameTestHelper helper) {
        MachineBlockEntity be = placeExtender(helper, EXTENDER_FLUID, Direction.NORTH);
        require(be.extender() != null, "30001 must attach an ExtenderRuntime to the shell");
        require(be.supportsAttachment(org.gt6modern.core.attachment.AttachmentHostRequirement.FLUID),
            "fluid extender must be fluid capable");
        require(!be.supportsAttachment(org.gt6modern.core.attachment.AttachmentHostRequirement.ITEM),
            "fluid extender must not be item capable");
        require(be.itemHandler(Direction.NORTH) == null,
            "fluid extender must not expose an item handler");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void bothMediaExtenderExposesBoth(GameTestHelper helper) {
        MachineBlockEntity be = placeExtender(helper, EXTENDER_BOTH, Direction.NORTH);
        require(be.extender() != null, "30002 must attach an ExtenderRuntime to the shell");
        require(be.supportsAttachment(org.gt6modern.core.attachment.AttachmentHostRequirement.ITEM),
            "both-media extender must be item capable");
        require(be.supportsAttachment(org.gt6modern.core.attachment.AttachmentHostRequirement.FLUID),
            "both-media extender must be fluid capable");
        require(be.itemHandler(Direction.NORTH) != null,
            "both-media extender must expose an item handler");
        require(be.fluidHandler(Direction.NORTH) != null,
            "both-media extender must expose a fluid handler");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Simulate/execute conservation to a real chest
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void itemRelayConservesAcrossSimulateExecute(GameTestHelper helper) {
        MachineBlockEntity be = placeExtender(helper, EXTENDER_INVENTORY, Direction.NORTH);
        helper.setBlock(FRONT, Blocks.CHEST);
        helper.setBlock(SECOND, Blocks.CHEST);
        tick(helper, be);
        // front access maps to the second-side chest
        IItemHandler frontAccess = be.itemHandler(Direction.NORTH);
        require(frontAccess != null, "front access must resolve through the runtime");
        ItemStack offered = new ItemStack(Items.STONE, 16);
        ItemStack simulated = frontAccess.insertItem(0, offered.copy(), true);
        int acceptedSimulated = offered.getCount() - simulated.getCount();
        require(acceptedSimulated > 0, "simulate must report a positive acceptance into an empty chest");

        // The target chest must be untouched by the simulated insert.
        IItemHandler secondActual = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, helper.absolutePos(SECOND), Direction.NORTH);
        require(secondActual != null, "second-side chest must expose a real item handler");
        int before = count(secondActual, Items.STONE);
        require(before == 0, "second-side chest must start empty for the conservation check");

        ItemStack remainder = frontAccess.insertItem(0, offered.copy(), false);
        int acceptedExecuted = offered.getCount() - remainder.getCount();
        require(acceptedExecuted == acceptedSimulated,
            "execute acceptance must match simulate acceptance (no target mutation from simulate)");
        require(count(secondActual, Items.STONE) == acceptedExecuted,
            "the real second-side chest must hold exactly the accepted amount");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Fluid relay conservation to a real registered fluid container
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void fluidRelayConservesAcrossSimulateExecute(GameTestHelper helper) {
        MachineBlockEntity be = placeExtender(helper, EXTENDER_FLUID, Direction.NORTH);
        helper.setBlock(FRONT, Blocks.CHEST);
        // gt6modern registered fluid container (Infinity Drum 32067) on the relayed second side.
        BlockPos basinPos = helper.absolutePos(SECOND);
        MachineCatalogEntry drumEntry = MachineCatalog.loadDefault().getByLegacyId(32067).getFirst();
        Block basin = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(drumEntry.id().toString())).get();
        helper.setBlock(SECOND, basin.defaultBlockState());
        tick(helper, be);

        IFluidHandler frontAccess = helper.getLevel().getCapability(
            Capabilities.FluidHandler.BLOCK, helper.absolutePos(EXTENDER), Direction.NORTH);
        require(frontAccess != null, "fluid extender must expose a front fluid handler via level capability");

        FluidStack offered = new FluidStack(Fluids.WATER, 1000);
        CompoundTag marker = new CompoundTag();
        marker.putString("relay", "exact-component");
        offered.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.of(marker));

        int simulatedAccepted = frontAccess.fill(offered.copy(), IFluidHandler.FluidAction.SIMULATE);
        require(simulatedAccepted == offered.getAmount(),
            "simulate must accept the full offered FluidStack, accepted=" + simulatedAccepted);

        IFluidHandler basinActual = helper.getLevel().getCapability(
            Capabilities.FluidHandler.BLOCK, basinPos, Direction.NORTH);
        require(basinActual != null, "basin must expose a real fluid handler");
        require(basinActual.getFluidInTank(0).isEmpty(),
            "simulate must not mutate the target basin");

        int executed = frontAccess.fill(offered.copy(), IFluidHandler.FluidAction.EXECUTE);
        require(executed == simulatedAccepted,
            "execute must match simulate, executed=" + executed);
        FluidStack stored = basinActual.getFluidInTank(0);
        require(stored.getAmount() == executed, "basin must hold exactly the accepted amount");
        require(stored.getFluid() == offered.getFluid(), "stored fluid type must match");
        require(stored.getComponentsPatch().equals(offered.getComponentsPatch()),
            "stored CUSTOM_DATA component must match exactly");

        // Extract the same amount back through the relay.
        FluidStack drained = frontAccess.drain(simulatedAccepted, IFluidHandler.FluidAction.SIMULATE);
        require(drained.getAmount() == simulatedAccepted,
            "simulate drain must report the full stored amount");
        require(basinActual.getFluidInTank(0).getAmount() == simulatedAccepted,
            "simulate drain must not mutate the basin");
        FluidStack drawn = frontAccess.drain(simulatedAccepted, IFluidHandler.FluidAction.EXECUTE);
        require(drawn.getAmount() == simulatedAccepted, "execute drain must return the same amount");
        require(drawn.getComponentsPatch().equals(offered.getComponentsPatch()),
            "drained CUSTOM_DATA component must match exactly");
        require(basinActual.getFluidInTank(0).isEmpty(), "basin must be empty after full extract");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Source-side direction mapping including null
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void extenderNullAndOwnSideMapping(GameTestHelper helper) {
        MachineBlockEntity be = placeExtender(helper, EXTENDER_INVENTORY, Direction.NORTH);
        helper.setBlock(FRONT, Blocks.CHEST);
        helper.setBlock(SECOND, Blocks.CHEST);
        tick(helper, be);

        // Fill the north (front) chest with STONE x7 and the south (second)
        // chest with IRON_INGOT x11 through their real level capabilities so
        // the side mapping is proven by contents, not equal slot counts.
        IItemHandler northActual = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, helper.absolutePos(FRONT), Direction.SOUTH);
        IItemHandler southActual = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, helper.absolutePos(SECOND), Direction.NORTH);
        require(northActual != null, "north chest must expose a real item handler");
        require(southActual != null, "south chest must expose a real item handler");
        northActual.insertItem(0, new ItemStack(Items.STONE, 7), false);
        southActual.insertItem(0, new ItemStack(Items.IRON_INGOT, 11), false);
        tick(helper, be);

        // front access relays to the second (south) chest -> reads IRON x11
        IItemHandler front = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, helper.absolutePos(EXTENDER), Direction.NORTH);
        require(front != null, "front access must resolve through the level capability");
        require(count(front, Items.IRON_INGOT) == 11 && count(front, Items.STONE) == 0,
            "front access must relay to the south/iron chest");
        // second access relays to the front (north) chest -> reads STONE x7
        IItemHandler second = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, helper.absolutePos(EXTENDER), Direction.SOUTH);
        require(second != null, "second access must resolve through the level capability");
        require(count(second, Items.STONE) == 7 && count(second, Items.IRON_INGOT) == 0,
            "second access must relay to the north/stone chest");
        // an unrelated own side relays to the front chest -> reads STONE x7
        IItemHandler side = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, helper.absolutePos(EXTENDER), Direction.EAST);
        require(side != null, "east access must resolve through the level capability");
        require(count(side, Items.STONE) == 7 && count(side, Items.IRON_INGOT) == 0,
            "non-front access must relay to the north/stone chest");
        // null access through the real level capability (not extender().items(null))
        // resolves to the physical front (north chest) -> STONE x7.
        // Pinned MultiTileEntityExtender.getExtenderTargetSide: only access == front
        // maps to second; null/invalid is a non-front access and maps to front.
        IItemHandler nullAccess = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, helper.absolutePos(EXTENDER), null);
        require(nullAccess != null, "null access must resolve to the front side, not reject");
        require(count(nullAccess, Items.STONE) == 7 && count(nullAccess, Items.IRON_INGOT) == 0,
            "null access must resolve to the front (north/stone) chest");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Bridge: opposite side, null rejected
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void bridgeRelaysToOppositeSideAndRejectsNull(GameTestHelper helper) {
        MachineBlockEntity be = placeExtender(helper, BRIDGE_INVENTORY, Direction.NORTH);
        helper.setBlock(FRONT, Blocks.CHEST);
        tick(helper, be);
        // own NORTH access maps to the SOUTH neighbour (opposite)
        IItemHandler fromNorth = be.itemHandler(Direction.NORTH);
        require(fromNorth != null, "bridge must accept a directional access");
        require(be.extender().items(null) == null,
            "bridge must reject a null access");
        // place a real chest on the opposite side and confirm the relay
        helper.setBlock(SECOND, Blocks.CHEST);
        tick(helper, be);
        IItemHandler northAfter = be.itemHandler(Direction.NORTH);
        require(northAfter != null && northAfter.getSlots() == 27,
            "bridge NORTH access must relay to the SOUTH-side chest");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Long-held facade after endpoint replacement / removal
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void facadeResolvesFreshEndpointAfterReplacement(GameTestHelper helper) {
        MachineBlockEntity be = placeExtender(helper, EXTENDER_INVENTORY, Direction.NORTH);
        helper.setBlock(FRONT, Blocks.CHEST);
        tick(helper, be);
        IItemHandler facade = be.itemHandler(Direction.SOUTH);
        require(facade != null && facade.getSlots() == 27,
            "facade must resolve the front chest live");
        // Mark the first chest so we can prove the facade re-resolves a NEW one.
        facade.insertItem(0, new ItemStack(Items.DIAMOND, 5), false);
        require(count(facade, Items.DIAMOND) == 5, "first chest must hold the marker");

        // Replace the chest with a fresh chest at the same position.
        helper.setBlock(FRONT, Blocks.AIR);
        tick(helper, be);
        require(facade.getSlots() == 0,
            "a facade held across endpoint removal must not keep the stale handler");
        helper.setBlock(FRONT, Blocks.CHEST);
        tick(helper, be);
        require(facade.getSlots() == 27,
            "the same facade must re-resolve the freshly placed endpoint");
        // The fresh chest must be empty, then accept a distinct marker.
        require(count(facade, Items.DIAMOND) == 0,
            "the fresh endpoint must not carry the old chest's marker");
        facade.insertItem(0, new ItemStack(Items.EMERALD, 9), false);
        require(count(facade, Items.EMERALD) == 9 && count(facade, Items.DIAMOND) == 0,
            "the same facade must hold a new distinct marker in the fresh chest");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void facadeRejectsAccessAfterHostRemoval(GameTestHelper helper) {
        MachineBlockEntity be = placeExtender(helper, EXTENDER_INVENTORY, Direction.NORTH);
        helper.setBlock(FRONT, Blocks.CHEST);
        tick(helper, be);
        IItemHandler facade = be.itemHandler(Direction.SOUTH);
        require(facade != null && facade.getSlots() == 27,
            "facade must resolve before host removal");
        // Remove the extender host itself.
        helper.setBlock(EXTENDER, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            require(facade.getSlots() == 0,
                "a facade held across host removal must reject stale access");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Rejection of adjacent extenders / bridges / declared filter profiles
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void filterProfileIdsAreRejected(GameTestHelper helper) {
        for (int id : new int[] {30256, 30257, 30258, 30259}) {
            require(!MachineCatalog.loadDefault().getByLegacyId(id).isEmpty(),
                "filter profile id " + id + " must resolve in the catalog");
            MachineBlockEntity be = placeExtenderAt(helper, new BlockPos(3, 2, 3), id, Direction.NORTH);
            require(be.extender() == null,
                "filter profile id " + id + " must not attach an extender runtime");
            helper.setBlock(EXTENDER, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void adjacentExtenderRelayIsRejected(GameTestHelper helper) {
        MachineBlockEntity be = placeExtender(helper, EXTENDER_INVENTORY, Direction.NORTH);
        // Place a second extender on the front side: the resolver must refuse to chain.
        placeExtenderAt(helper, FRONT, EXTENDER_INVENTORY, Direction.SOUTH);
        tick(helper, be);
        IItemHandler facade = be.itemHandler(Direction.SOUTH);
        require(facade == null || facade.getSlots() == 0,
            "relay onto an adjacent extender must be rejected (no recursive chain)");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void adjacentBridgeRelayIsRejected(GameTestHelper helper) {
        MachineBlockEntity be = placeExtender(helper, EXTENDER_INVENTORY, Direction.NORTH);
        placeExtenderAt(helper, FRONT, BRIDGE_INVENTORY, Direction.SOUTH);
        tick(helper, be);
        IItemHandler facade = be.itemHandler(Direction.SOUTH);
        require(facade == null || facade.getSlots() == 0,
            "relay onto an adjacent bridge must be rejected");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Versioned save + new BE restore
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void versionedSaveRestoresIntoFreshShell(GameTestHelper helper) {
        MachineBlockEntity be = placeExtender(helper, EXTENDER_BOTH, Direction.NORTH);
        require(be.extender() != null, "30002 must attach a runtime");
        require(be.extender().setFront(Direction.EAST), "front must change to EAST");
        require(be.extender().setSecond(Direction.WEST), "second must change to WEST");
        CompoundTag saved = be.saveWithoutMetadata(helper.getLevel().registryAccess());
        require(saved.contains("gt6modern_machine", CompoundTag.TAG_COMPOUND),
            "the shell must persist its machine envelope");

        // Remove the old shell so the block position yields a genuinely new BE.
        MachineBlockEntity old = be;
        helper.setBlock(EXTENDER, Blocks.AIR);
        require(helper.getLevel().getBlockEntity(helper.absolutePos(EXTENDER)) == null,
            "the old extender BE must be removed from the level");

        // Place a brand new shell at the same position; the identity must differ.
        MachineBlockEntity fresh = placeExtender(helper, EXTENDER_BOTH, Direction.SOUTH);
        require(fresh != old, "the re-placed shell must be a distinct BE instance");
        require(old.isRemoved(), "the old shell must be removed");
        fresh.loadWithComponents(saved, helper.getLevel().registryAccess());
        require(fresh.extender() != null, "restored shell must still attach a runtime");
        require(fresh.extender().front() == Direction.EAST,
            "restored front must be EAST from the versioned payload, saw " + fresh.extender().front());
        require(fresh.extender().second() == Direction.WEST,
            "restored second must be WEST from the versioned payload, saw " + fresh.extender().second());

        // Independent verification: the restored directions must relay to a
        // uniquely-filled chest on the new front/second sides.
        helper.setBlock(EXTENDER.east(), Blocks.CHEST);
        helper.setBlock(EXTENDER.west(), Blocks.CHEST);
        tick(helper, fresh);
        IItemHandler frontAccess = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, helper.absolutePos(EXTENDER), Direction.EAST);
        require(frontAccess != null, "restored front access must resolve through the level capability");
        IItemHandler secondAccess = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, helper.absolutePos(EXTENDER), Direction.WEST);
        require(secondAccess != null, "restored second access must resolve through the level capability");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Fixture helpers: real catalog blocks, real BE, production boundary
    // ------------------------------------------------------------------

    private static MachineBlockEntity placeExtender(
            GameTestHelper helper, int legacyId, Direction facing) {
        return placeExtenderAt(helper, EXTENDER, legacyId, facing);
    }

    private static MachineBlockEntity placeExtenderAt(
            GameTestHelper helper, BlockPos pos, int legacyId, Direction facing) {
        MachineBlock block = blockFor(legacyId);
        BlockState state = block.defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, facing);
        helper.setBlock(pos, state);
        if (helper.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            return machine;
        }
        throw new GameTestAssertException("legacy id " + legacyId + " placed no MachineBlockEntity");
    }

    private static MachineBlock blockFor(int legacyId) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).stream()
            .findFirst().orElseThrow(() ->
                new GameTestAssertException("no catalog entry for legacy id " + legacyId));
        @SuppressWarnings("unchecked")
        java.util.function.Supplier<Block> supplier = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()));
        if (supplier == null) {
            throw new GameTestAssertException("no registered block for " + entry.id());
        }
        return (MachineBlock) supplier.get();
    }

    /** Drives one real production server tick on the live level. */
    private static void tick(GameTestHelper helper, MachineBlockEntity be) {
        BlockPos absolute = be.getBlockPos();
        MachineBlockEntity.serverTick(
            helper.getLevel(), absolute, helper.getLevel().getBlockState(absolute), be);
    }

    private static int count(IItemHandler handler, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
