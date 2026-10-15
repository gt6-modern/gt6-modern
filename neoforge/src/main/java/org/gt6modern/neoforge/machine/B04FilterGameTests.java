// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04FilterTestSupport.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.machine.filter.FilterProfile;
import org.gt6modern.core.machine.filter.FilterState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Actual registered endpoints, ordinary in-process players and server-owned ghost-menu configuration. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FilterGameTests {
    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP,
        Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
    private static final IFluidHandler.FluidAction SIMULATE = IFluidHandler.FluidAction.SIMULATE;
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void exactFourProfilesRegisterOnlyTheirMediaAndRemainOutsideExtender(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        try {
            for (FilterProfile expected : FilterProfile.values()) {
                var host = placeMachine(helper, pos, expected.legacyId(), Direction.EAST);
                require(host.filter() != null && host.filter().profile() == expected, "wrong Filter profile " + expected);
                require(host.extender() == null && !ExtenderRuntime.supports(host.entry()), "Filter became ordinary extender");
                require(host.filter().slotCount() == (expected.prefix() ? 1 : 54), "wrong ghost count");
                for (Direction side : SIDES) {
                    require((items(helper, pos, side) != null) == expected.inventory(), "item registration " + expected + "/" + side);
                    require((fluids(helper, pos, side) != null) == expected.fluid(), "fluid registration " + expected + "/" + side);
                    require(helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side) == null,
                        "Filter acquired energy relay " + expected + "/" + side);
                }
                helper.getLevel().setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                for (Direction side : Direction.values()) {
                    require(helper.getLevel().getBlockState(pos).getSignal(helper.getLevel(), pos, side) == 0,
                        "Filter relayed adjacent redstone");
                }
                cleanup(helper, pos.east(), pos);
            }
            var ordinary = placeMachine(helper, pos, 30000, Direction.EAST);
            require(ordinary.filter() == null && ordinary.extender() != null, "ordinary extender changed profile");
        } finally { cleanup(helper, pos.east(), pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void ghostConfiguredItemFiltersConservePartialChestTransfersAndComponents(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        for (int id : new int[] {30256, 30258}) {
            ServerPlayer player = null;
            try {
                var host = placeMachine(helper, pos, id, Direction.EAST);
                helper.getLevel().setBlockAndUpdate(pos.east(), Blocks.CHEST.defaultBlockState());
                player = player(helper, pos);
                var menu = openMenu(player, host);
                ItemStack alpha = named(10, "filter-alpha");
                ghost(player, menu, 0, alpha);
                require(host.filter().state().rule(0).mode() == FilterState.Mode.EXACT, "component sample was not exact");
                var facade = items(helper, pos, Direction.NORTH);
                var raw = items(helper, pos.east(), Direction.WEST);
                require(facade != null && raw != null, "chest capability missing");
                require(raw.insertItem(0, named(62, "filter-alpha"), false).isEmpty(), "chest seed rejected");
                exact(facade.insertItem(0, alpha, true), named(8, "filter-alpha"), "partial simulated remainder");
                exact(raw.getStackInSlot(0), named(62, "filter-alpha"), "simulate mutated chest");
                exact(alpha, named(10, "filter-alpha"), "simulate mutated caller");
                exact(facade.insertItem(0, alpha, false), named(8, "filter-alpha"), "partial execute remainder");
                exact(raw.getStackInSlot(0), named(64, "filter-alpha"), "partial execute contents");
                exact(alpha, named(10, "filter-alpha"), "execute mutated caller");
                ItemStack snapshot = facade.getStackInSlot(0);
                snapshot.setCount(1);
                snapshot.set(DataComponents.CUSTOM_NAME, Component.literal("tampered"));
                exact(raw.getStackInSlot(0), named(64, "filter-alpha"), "returned inventory snapshot aliased chest");
                exact(facade.extractItem(0, 7, true), named(7, "filter-alpha"), "simulate extract components");
                exact(raw.getStackInSlot(0), named(64, "filter-alpha"), "simulate extract mutated chest");
                exact(facade.extractItem(0, 7, false), named(7, "filter-alpha"), "execute extract components");
                exact(raw.getStackInSlot(0), named(57, "filter-alpha"), "execute conservation");
                exact(facade.insertItem(1, named(5, "filter-beta"), false), named(5, "filter-beta"), "optional data mismatch accepted");
                require(raw.insertItem(1, named(4, "filter-beta"), false).isEmpty(), "raw disallowed seed");
                require(facade.extractItem(1, 3, true).isEmpty() && facade.extractItem(1, 3, false).isEmpty(),
                    "filtered item extracted");
                exact(raw.getStackInSlot(1), named(4, "filter-beta"), "rejected extraction lost items");
                menu.clicked(0, 1, ClickType.PICKUP, player);
                require(host.filter().state().rule(0).mode() == FilterState.Mode.RELAXED, "right click did not relax optional data");
                exact(facade.extractItem(1, 4, false), named(4, "filter-beta"), "relaxed data mismatch failed");
                require(facade.insertItem(-1, alpha, false).getCount() == alpha.getCount(), "negative slot accepted");
                require(facade.extractItem(9999, 3, false).isEmpty(), "invalid extraction slot accepted");
                require(facade.extractItem(0, 0, false).isEmpty(), "zero extraction changed state");
                exact(raw.getStackInSlot(0), named(57, "filter-alpha"), "invalid operation mutated endpoint");
                // InvWrapper's empty-slot/full-acceptance branch retains its input object.
                // The Filter boundary must hand it an owned copy, not our caller's sample.
                ItemStack whole = named(4, "filter-alpha");
                require(facade.insertItem(2, whole, false).isEmpty(), "empty-slot full insertion rejected");
                exact(whole, named(4, "filter-alpha"), "full insertion mutated caller");
                whole.setCount(1);
                whole.set(DataComponents.CUSTOM_NAME, Component.literal("caller edited after insert"));
                exact(raw.getStackInSlot(2), named(4, "filter-alpha"), "full insertion leaked caller ownership into chest");
                exact(facade.extractItem(2, 4, false), named(4, "filter-alpha"), "owned-copy extraction conservation");
                exact(whole, named(1, "caller edited after insert"), "endpoint extraction mutated caller-owned sample");
            } finally { closePlayer(player); cleanup(helper, pos.east(), pos); }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void ghostConfiguredFluidFiltersConserveDrumFillAndBothDrainForms(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        for (int id : new int[] {30257, 30258}) {
            ServerPlayer player = null;
            try {
                var host = placeMachine(helper, pos, id, Direction.EAST);
                helper.getLevel().setBlockAndUpdate(pos.east(), machineBlock(32066).defaultBlockState());
                require(helper.getLevel().getBlockEntity(pos.east()) instanceof CatalogFluidStorageBlockEntity,
                    "endpoint is not the registered drum");
                player = player(helper, pos);
                fluidGhost(player, openMenu(player, host), 0);
                require(host.filter().state().rule(0).mode() == FilterState.Mode.FLUID, "bucket menu did not configure fluid rule");
                var facade = fluids(helper, pos, Direction.NORTH);
                var raw = fluids(helper, pos.east(), Direction.WEST);
                require(facade != null && raw != null, "drum capability missing");
                int capacity = raw.getTankCapacity(0);
                require(capacity > 1000 && capacity < Integer.MAX_VALUE - 500, "bounded drum fixture expected");
                FluidStack sample = water(700, "filter-fluid");
                require(raw.fill(water(capacity - 250, "filter-fluid"), EXECUTE) == capacity - 250, "drum seed failed");
                require(facade.fill(sample, SIMULATE) == 250, "partial simulated fill");
                fluidExact(raw.getFluidInTank(0), water(capacity - 250, "filter-fluid"), "simulate changed tank");
                require(facade.fill(sample, EXECUTE) == 250, "partial executed fill");
                fluidExact(sample, water(700, "filter-fluid"), "fill changed caller sample");
                fluidExact(raw.getFluidInTank(0), water(capacity, "filter-fluid"), "fill conservation/components");
                FluidStack snapshot = facade.getFluidInTank(0);
                snapshot.setAmount(1);
                snapshot.set(DataComponents.CUSTOM_NAME, Component.literal("tampered"));
                fluidExact(raw.getFluidInTank(0), water(capacity, "filter-fluid"), "fluid snapshot aliased tank");
                fluidExact(facade.drain(water(125, "filter-fluid"), SIMULATE), water(125, "filter-fluid"), "typed simulated drain");
                fluidExact(facade.drain(175, SIMULATE), water(175, "filter-fluid"), "amount simulated drain");
                require(raw.getFluidInTank(0).getAmount() == capacity, "drain simulation mutated tank");
                fluidExact(facade.drain(water(125, "filter-fluid"), EXECUTE), water(125, "filter-fluid"), "typed execute drain");
                fluidExact(facade.drain(175, EXECUTE), water(175, "filter-fluid"), "amount execute drain");
                require(raw.getFluidInTank(0).getAmount() == capacity - 300, "drain conservation");
                require(facade.fill(new FluidStack(Fluids.LAVA, 200), SIMULATE) == 0
                    && facade.fill(new FluidStack(Fluids.LAVA, 200), EXECUTE) == 0, "lava fill passed water filter");
                require(facade.drain(new FluidStack(Fluids.LAVA, 10), EXECUTE).isEmpty(), "wrong typed drain accepted");
                require(facade.drain(0, EXECUTE).isEmpty() && facade.drain(-1, EXECUTE).isEmpty(), "nonpositive drain accepted");
                raw.drain(Integer.MAX_VALUE, EXECUTE);
                // A denied amount-only drain must first inspect a candidate without removing it.
                require(raw.fill(new FluidStack(Fluids.LAVA, 500), EXECUTE) == 500, "raw lava seed failed");
                require(facade.drain(200, SIMULATE).isEmpty() && facade.drain(200, EXECUTE).isEmpty(),
                    "amount-only drain bypassed filter");
                require(raw.getFluidInTank(0).getAmount() == 500, "denied amount drain lost lava");
            } finally { closePlayer(player); cleanup(helper, pos.east(), pos); }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void fluidIdentityRulesIgnoreSampleComponentsButPreserveTransferredComponents(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        for (int id : new int[] {30257, 30258}) {
            try {
                var host = placeMachine(helper, pos, id, Direction.EAST);
                helper.getLevel().setBlockAndUpdate(pos.east(), machineBlock(32066).defaultBlockState());
                var runtime = host.filter();
                FluidStack configured = water(1000, "rule-alpha");
                require(runtime.setFluidRule(0, configured), "fluid identity rule not configured");
                var save = runtime.save(helper.getLevel().registryAccess());
                require(!runtime.setFluidRule(0, water(1, "rule-beta")), "component-only sample changed source ID rule");
                runtime.load(save, helper.getLevel().registryAccess());
                var facade = fluids(helper, pos, Direction.NORTH);
                var raw = fluids(helper, pos.east(), Direction.WEST);
                require(facade != null && raw != null, "native fluid endpoint missing");
                for (FluidStack variant : new FluidStack[] {configured, water(1000, "rule-beta"), new FluidStack(Fluids.WATER, 1000)}) {
                    require(facade.fill(variant, SIMULATE) == 1000 && raw.getFluidInTank(0).isEmpty(),
                        "source whitelist must accept same ID independently of components");
                    require(facade.fill(variant, EXECUTE) == 1000, "same-ID execute rejected");
                    fluidExact(raw.getFluidInTank(0), variant, "accepted variant components lost");
                    fluidExact(facade.drain(variant.copyWithAmount(250), SIMULATE), variant.copyWithAmount(250), "typed simulation");
                    fluidExact(facade.drain(250, SIMULATE), variant.copyWithAmount(250), "amount simulation");
                    require(raw.getFluidInTank(0).getAmount() == 1000, "simulated drain mutated target");
                    fluidExact(facade.drain(variant.copyWithAmount(250), EXECUTE), variant.copyWithAmount(250), "typed drain components");
                    fluidExact(facade.drain(750, EXECUTE), variant.copyWithAmount(750), "amount drain components");
                    require(raw.getFluidInTank(0).isEmpty(), "whitelist transfer not conserved");
                    require(variant.getAmount() == 1000, "transfer mutated offered stack");
                }
                runtime.toggleInverted();
                runtime.load(runtime.save(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
                for (FluidStack variant : new FluidStack[] {configured, water(1000, "rule-beta"), new FluidStack(Fluids.WATER, 1000)}) {
                    require(facade.fill(variant, SIMULATE) == 0 && facade.fill(variant, EXECUTE) == 0,
                        "source blacklist must reject every component variant of same ID");
                    require(raw.fill(variant, EXECUTE) == 1000, "raw blacklist fixture failed");
                    require(facade.drain(variant, SIMULATE).isEmpty() && facade.drain(variant, EXECUTE).isEmpty(), "typed drain bypassed blacklist");
                    require(facade.drain(1000, SIMULATE).isEmpty() && facade.drain(1000, EXECUTE).isEmpty(), "amount drain bypassed blacklist");
                    fluidExact(raw.getFluidInTank(0), variant, "blacklist lost original variant");
                    fluidExact(raw.drain(1000, EXECUTE), variant, "raw cleanup components");
                }
                FluidStack lava = new FluidStack(Fluids.LAVA, 500);
                require(facade.fill(lava, EXECUTE) == 500, "blacklist rejected distinct fluid");
                fluidExact(facade.drain(500, EXECUTE), lava, "distinct fluid conservation");
            } finally { cleanup(helper, pos.east(), pos); }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter", timeoutTicks = 200)
    public void realWrenchesRouteHeldItemFacadesAcrossAllThirtySixDirectionPairs(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        ServerPlayer player = null;
        try {
            var host = placeMachine(helper, pos, 30256, Direction.EAST);
            for (Direction direction : Direction.values()) helper.getLevel().setBlockAndUpdate(pos.relative(direction), Blocks.CHEST.defaultBlockState());
            player = player(helper, pos);
            ghost(player, openMenu(player, host), 0, new ItemStack(Items.GOLD_INGOT));
            player.closeContainer();
            IItemHandler[] held = new IItemHandler[SIDES.length];
            for (int i = 0; i < SIDES.length; i++) held[i] = items(helper, pos, SIDES[i]);
            for (Direction front : Direction.values()) {
                for (Direction second : Direction.values()) {
                    Direction oldSecond = host.filter().second();
                    useTool(player, pos, "wrench", front, 100);
                    require(host.filter().front() == front && host.filter().second() == oldSecond,
                        "primary wrench altered legal second");
                    useTool(player, pos, "monkey_wrench", second, 100);
                    require(host.filter().second() == second, "secondary wrench geometry");
                    for (int i = 0; i < SIDES.length; i++) {
                        Direction access = SIDES[i];
                        Direction outbound = access == front ? second : front;
                        var endpoint = items(helper, pos.relative(outbound), outbound.getOpposite());
                        require(held[i] != null && endpoint != null, "registered side handler absent");
                        ItemStack sample = new ItemStack(Items.IRON_INGOT, 3);
                        boolean bypass = access == front;
                        require(held[i].insertItem(0, sample, true).getCount() == (bypass ? 0 : 3), "simulate route/bypass " + front + "/" + second + "/" + access);
                        require(endpoint.getStackInSlot(0).isEmpty(), "route simulation wrote endpoint");
                        require(held[i].insertItem(0, sample, false).getCount() == (bypass ? 0 : 3), "execute route/bypass");
                        require(endpoint.getStackInSlot(0).getCount() == (bypass ? 3 : 0), "wrong destination endpoint");
                        if (bypass) {
                            exact(held[i].extractItem(0, 3, false), new ItemStack(Items.IRON_INGOT, 3), "front extraction bypass");
                        }
                        exact(sample, new ItemStack(Items.IRON_INGOT, 3), "insert/extract route mutated caller-owned sample");
                        require(held[i].insertItem(0, new ItemStack(Items.GOLD_INGOT, 2), false).isEmpty(), "allowed sample route");
                        require(endpoint.getStackInSlot(0).is(Items.GOLD_INGOT), "allowed sample reached wrong endpoint");
                        require(held[i].extractItem(0, 2, false).getCount() == 2, "allowed sample return");
                    }
                }
            }
        } finally {
            closePlayer(player);
            for (Direction side : Direction.values()) cleanup(helper, pos.relative(side));
            cleanup(helper, pos);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void fluidNullAndSixSidesKeepFrontBypassAndArbitrarySecond(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        ServerPlayer player = null;
        try {
            var host = placeMachine(helper, pos, 30257, Direction.EAST);
            for (Direction side : Direction.values()) helper.getLevel().setBlockAndUpdate(pos.relative(side), machineBlock(32067).defaultBlockState());
            player = player(helper, pos);
            fluidGhost(player, openMenu(player, host), 0);
            IFluidHandler[] held = new IFluidHandler[SIDES.length];
            for (int i = 0; i < SIDES.length; i++) held[i] = fluids(helper, pos, SIDES[i]);
            for (Direction front : Direction.values()) for (Direction second : Direction.values()) {
                host.filter().setFront(front);
                host.filter().setSecond(second);
                for (int i = 0; i < SIDES.length; i++) {
                    Direction outbound = SIDES[i] == front ? second : front;
                    var raw = fluids(helper, pos.relative(outbound), outbound.getOpposite());
                    int accepted = SIDES[i] == front ? 30 : 0;
                    FluidStack lava = new FluidStack(Fluids.LAVA, 30);
                    require(held[i].fill(lava, SIMULATE) == accepted && raw.getFluidInTank(0).isEmpty(), "fluid route simulation");
                    require(held[i].fill(lava, EXECUTE) == accepted && raw.getFluidInTank(0).getAmount() == accepted, "fluid bypass route");
                    if (accepted != 0) require(held[i].drain(30, EXECUTE).getAmount() == 30, "front amount drain bypass");
                    require(held[i].fill(new FluidStack(Fluids.WATER, 20), EXECUTE) == 20, "allowed fluid route");
                    require(raw.getFluidInTank(0).getAmount() == 20, "allowed fluid reached wrong endpoint");
                    require(held[i].drain(new FluidStack(Fluids.WATER, 20), EXECUTE).getAmount() == 20, "allowed typed return");
                }
            }
        } finally {
            closePlayer(player);
            for (Direction side : Direction.values()) cleanup(helper, pos.relative(side));
            cleanup(helper, pos);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void heldFacadesObserveLateCoversEvenOnFrontBypass(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        ServerPlayer player = null;
        try {
            var host = placeMachine(helper, pos, 30258, Direction.EAST);
            host.filter().setSecond(Direction.SOUTH);
            helper.getLevel().setBlockAndUpdate(pos.east(), Blocks.CHEST.defaultBlockState());
            helper.getLevel().setBlockAndUpdate(pos.south(), Blocks.CHEST.defaultBlockState());
            player = player(helper, pos);
            var menu = openMenu(player, host);
            ghost(player, menu, 0, new ItemStack(Items.IRON_INGOT));
            fluidGhost(player, menu, 1);
            for (Direction access : new Direction[] {Direction.NORTH, Direction.EAST}) {
                var held = items(helper, pos, access);
                require(held != null && held.insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false).isEmpty(), "pre-cover insert");
                host.installCover(access, Gt6Attachments.ITEM_FILTER.defaultAttachment().withConfiguration(
                    AttachmentFields.of("filter", "minecraft:gold_ingot")));
                for (boolean simulate : new boolean[] {true, false}) {
                    require(held.insertItem(1, new ItemStack(Items.IRON_INGOT, 2), simulate).getCount() == 2, "late cover insert bypass");
                    require(held.extractItem(0, 2, simulate).isEmpty(), "late cover extraction bypass");
                }
                host.removeCover(access);
                require(held.extractItem(0, 3, false).getCount() == 3, "held facade failed after cover removal");
            }
            cleanup(helper, pos.east(), pos.south());
            helper.getLevel().setBlockAndUpdate(pos.east(), machineBlock(32067).defaultBlockState());
            helper.getLevel().setBlockAndUpdate(pos.south(), machineBlock(32067).defaultBlockState());
            for (Direction access : new Direction[] {Direction.NORTH, Direction.EAST}) {
                var held = fluids(helper, pos, access);
                require(held != null && held.fill(new FluidStack(Fluids.WATER, 300), EXECUTE) == 300, "pre-cover fill");
                host.installCover(access, Gt6Attachments.FLUID_FILTER.defaultAttachment().withConfiguration(
                    AttachmentFields.of("filter", "minecraft:lava")));
                for (var action : IFluidHandler.FluidAction.values()) {
                    require(held.fill(new FluidStack(Fluids.WATER, 100), action) == 0, "late cover fill bypass");
                    require(held.drain(new FluidStack(Fluids.WATER, 100), action).isEmpty(), "late cover typed drain bypass");
                    require(held.drain(100, action).isEmpty(), "late cover amount drain bypass");
                }
                host.removeCover(access);
                require(held.drain(300, EXECUTE).getAmount() == 300, "held fluid facade failed after cover removal");
            }
        } finally { closePlayer(player); cleanup(helper, pos.east(), pos.south(), pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void prefixSelectionCrossesMaterialsAndUsesActualMediumPipeItems(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        ServerPlayer player = null;
        try {
            var host = placeMachine(helper, pos, 30259, Direction.EAST);
            helper.getLevel().setBlockAndUpdate(pos.east(), Blocks.CHEST.defaultBlockState());
            player = player(helper, pos);
            var menu = openMenu(player, host);
            var facade = items(helper, pos, Direction.NORTH);
            ItemStack copper = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3);
            ItemStack steel = MaterialFormStacks.create(MaterialId.gt6Modern("steel"), "ingot", 4);
            require(facade.insertItem(0, copper, false).getCount() == 3, "unset prefix accepted item");
            player.closeContainer();
            useTool(player, pos, "screwdriver", Direction.NORTH, 20);
            require(facade.insertItem(0, copper, false).getCount() == 3, "inverted unset prefix accepted item");
            useTool(player, pos, "screwdriver", Direction.NORTH, 20);
            menu = openMenu(player, host);
            ghost(player, menu, 0, copper);
            require(host.filter().state().prefix().equals("ingot"), "copper did not select actual ingot prefix");
            require(facade.insertItem(0, copper, false).isEmpty() && facade.insertItem(1, steel, false).isEmpty(), "prefix did not span material variants");
            require(facade.insertItem(2, MaterialFormStacks.create(MaterialId.gt6Modern("steel"), "plate", 2), false).getCount() == 2,
                "ingot prefix accepted plate");
            exact(facade.extractItem(0, 64, false), MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3),
                "copper prefix extraction conservation");
            exact(facade.extractItem(1, 64, false), MaterialFormStacks.create(MaterialId.gt6Modern("steel"), "ingot", 4),
                "steel prefix extraction conservation");
            exact(copper, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3), "prefix transfer mutated caller-owned copper sample");
            exact(steel, MaterialFormStacks.create(MaterialId.gt6Modern("steel"), "ingot", 4), "prefix transfer mutated caller-owned steel sample");
            player.closeContainer();
            useTool(player, pos, "screwdriver", Direction.NORTH, 20);
            exact(facade.insertItem(0, steel, false), MaterialFormStacks.create(MaterialId.gt6Modern("steel"), "ingot", 4),
                "inverted ingot prefix accepted ingot");
            ItemStack plate = MaterialFormStacks.create(MaterialId.gt6Modern("steel"), "plate", 2);
            require(facade.insertItem(0, plate, false).isEmpty(), "inverted ingot prefix rejected plate");
            require(facade.extractItem(0, 2, false).getCount() == 2, "inverted prefix plate conservation");
            useTool(player, pos, "screwdriver", Direction.NORTH, 20);
            menu = openMenu(player, host);
            ItemStack itemPipe = new ItemStack(transportBlock("item_pipe", 25102));
            ItemStack fluidPipe = new ItemStack(transportBlock("fluid_pipe", 26262));
            ghost(player, menu, 0, itemPipe);
            require(host.filter().state().prefix().equals("pipe_medium"), "real item pipe did not select pipe_medium");
            require(facade.insertItem(0, itemPipe, false).isEmpty(), "real medium item pipe rejected");
            require(facade.insertItem(1, fluidPipe, false).isEmpty(), "real medium fluid pipe rejected by shared prefix");
            require(facade.insertItem(2, copper, false).getCount() == 3, "pipe prefix accepted ingot");
            facade.extractItem(0, 64, false);
            facade.extractItem(1, 64, false);
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(host.filter().state().prefix().isEmpty(), "empty-cursor prefix clear failed");
            cleanup(helper, pos.east());
            helper.getLevel().setBlockAndUpdate(pos.east(), machineBlock(32067).defaultBlockState());
            var fluid = fluids(helper, pos, Direction.NORTH);
            require(fluid.fill(new FluidStack(Fluids.WATER, 200), EXECUTE) == 200, "unset prefix filtered water");
            require(fluid.drain(200, EXECUTE).getAmount() == 200, "unset prefix filtered amount drain");
            player.closeContainer();
            useTool(player, pos, "screwdriver", Direction.NORTH, 20);
            require(fluid.fill(new FluidStack(Fluids.LAVA, 150), EXECUTE) == 150, "inverted prefix filtered lava");
            require(fluid.drain(new FluidStack(Fluids.LAVA, 150), EXECUTE).getAmount() == 150, "inverted prefix filtered typed drain");
        } finally { closePlayer(player); cleanup(helper, pos.east(), pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void emptyInvertedAndClearedListsFollowRealSourceTools(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        ServerPlayer player = null;
        try {
            var host = placeMachine(helper, pos, 30258, Direction.EAST);
            helper.getLevel().setBlockAndUpdate(pos.east(), Blocks.CHEST.defaultBlockState());
            player = player(helper, pos);
            var facade = items(helper, pos, null);
            ItemStack iron = new ItemStack(Items.IRON_INGOT, 5);
            require(facade.insertItem(0, iron, false).getCount() == 5, "empty whitelist accepted items");
            useTool(player, pos, "screwdriver", Direction.NORTH, 20);
            require(host.filter().state().inverted() && facade.insertItem(0, iron, false).isEmpty(), "empty blacklist rejected items");
            exact(facade.extractItem(0, 5, false), new ItemStack(Items.IRON_INGOT, 5), "empty blacklist extraction");
            exact(iron, new ItemStack(Items.IRON_INGOT, 5), "blacklist transfer mutated caller-owned iron sample");
            var menu = openMenu(player, host);
            ghost(player, menu, 0, iron);
            require(facade.insertItem(0, iron, false).getCount() == 5, "blacklisted item accepted");
            require(facade.insertItem(1, new ItemStack(Items.GOLD_INGOT), false).isEmpty(), "unlisted blacklist item rejected");
            player.closeContainer();
            useTool(player, pos, "softhammer", Direction.NORTH, 100);
            require(!host.filter().state().inverted() && host.filter().displayStack(0).isEmpty(), "soft hammer failed full reset");
            require(facade.extractItem(1, 1, false).isEmpty(), "clear did not restore rejecting whitelist");
            require(items(helper, pos.east(), Direction.WEST).getStackInSlot(1).getCount() == 1, "clear consumed endpoint storage");
            cleanup(helper, pos.east());
            helper.getLevel().setBlockAndUpdate(pos.east(), machineBlock(32067).defaultBlockState());
            var fluid = fluids(helper, pos, null);
            require(fluid.fill(new FluidStack(Fluids.WATER, 50), EXECUTE) == 0, "empty whitelist accepted fluid");
            useTool(player, pos, "screwdriver", Direction.NORTH, 20);
            require(fluid.fill(new FluidStack(Fluids.WATER, 50), EXECUTE) == 50, "empty blacklist rejected fluid");
            useTool(player, pos, "softhammer", Direction.NORTH, 100);
            require(fluid.drain(50, EXECUTE).isEmpty(), "cleared whitelist allowed fluid extraction");
            require(fluids(helper, pos.east(), Direction.WEST).getFluidInTank(0).getAmount() == 50, "clear consumed endpoint fluid");
        } finally { closePlayer(player); cleanup(helper, pos.east(), pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void actualCatalogPipesAreUsableFilterEndpoints(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        ServerPlayer player = null;
        try {
            var host = placeMachine(helper, pos, 30258, Direction.EAST);
            player = player(helper, pos);
            var menu = openMenu(player, host);
            ghost(player, menu, 0, named(6, "pipe-sample"));
            fluidGhost(player, menu, 1);
            helper.getLevel().setBlockAndUpdate(pos.east(), transportBlock("item_pipe", 25102).defaultBlockState());
            require(helper.getLevel().getBlockEntity(pos.east()) instanceof CatalogTransportBlockEntity, "real item pipe BE missing");
            var items = items(helper, pos, Direction.NORTH);
            var pipe = (CatalogTransportBlockEntity) helper.getLevel().getBlockEntity(pos.east());
            require(items.insertItem(0, named(6, "pipe-sample"), true).isEmpty(), "pipe item simulate");
            require(pipe.itemHandler(Direction.WEST).getStackInSlot(0).isEmpty(), "pipe item simulate mutated");
            require(items.insertItem(0, named(6, "pipe-sample"), false).isEmpty(), "pipe item execute");
            exact(pipe.itemHandler(Direction.WEST).getStackInSlot(0), named(6, "pipe-sample"), "pipe physical contents");
            exact(items.extractItem(0, 6, false), named(6, "pipe-sample"), "pipe item return");
            cleanup(helper, pos.east());
            helper.getLevel().setBlockAndUpdate(pos.east(), transportBlock("fluid_pipe", 26262).defaultBlockState());
            require(helper.getLevel().getBlockEntity(pos.east()) instanceof CatalogTransportBlockEntity, "real fluid pipe BE missing");
            var fluids = fluids(helper, pos, Direction.NORTH);
            var raw = fluids(helper, pos.east(), Direction.WEST);
            require(raw != null, "actual registered pipe fluid endpoint missing");
            FluidStack water = water(100, "pipe-fluid");
            int simulated = fluids.fill(water, SIMULATE);
            require(simulated > 0 && simulated <= 100 && raw.getFluidInTank(0).isEmpty(), "pipe fluid simulation");
            require(fluids.fill(water, EXECUTE) == simulated, "pipe accepted different amount from simulation");
            fluidExact(raw.getFluidInTank(0), water(simulated, "pipe-fluid"), "pipe fluid physical contents");
            fluidExact(fluids.drain(simulated, EXECUTE), water(simulated, "pipe-fluid"), "pipe fluid conservation/components");
        } finally { closePlayer(player); cleanup(helper, pos.east(), pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void filtersNeverChainThroughExtendersBridgesOrOtherFilters(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(2, 3, 3));
        ServerPlayer player = null;
        try {
            var host = placeMachine(helper, pos, 30258, Direction.EAST);
            player = player(helper, pos);
            var menu = openMenu(player, host);
            ghost(player, menu, 0, new ItemStack(Items.IRON_INGOT));
            fluidGhost(player, menu, 1);
            var heldItems = items(helper, pos, Direction.NORTH);
            var heldFluids = fluids(helper, pos, Direction.NORTH);
            for (int id : new int[] {30000, 30001, 30002, 30255, 30500, 30501, 30502, 30755,
                    30256, 30257, 30258, 30259}) {
                placeMachine(helper, pos.east(), id, Direction.EAST);
                helper.getLevel().setBlockAndUpdate(pos.east(2), Blocks.CHEST.defaultBlockState());
                var chest = items(helper, pos.east(2), Direction.WEST);
                chest.insertItem(0, new ItemStack(Items.IRON_INGOT, 4), false);
                require(heldItems.getSlots() == 0 && heldItems.extractItem(0, 4, false).isEmpty(), "relay chain extracted through " + id);
                require(heldItems.insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false).getCount() == 3, "relay chain inserted through " + id);
                require(chest.getStackInSlot(0).getCount() == 4, "rejected chain mutated terminal");
                cleanup(helper, pos.east(2));
                helper.getLevel().setBlockAndUpdate(pos.east(2), machineBlock(32067).defaultBlockState());
                var drum = fluids(helper, pos.east(2), Direction.WEST);
                drum.fill(new FluidStack(Fluids.WATER, 500), EXECUTE);
                require(heldFluids.getTanks() == 0 && heldFluids.fill(new FluidStack(Fluids.WATER, 100), EXECUTE) == 0,
                    "relay chain filled through " + id);
                require(heldFluids.drain(100, EXECUTE).isEmpty()
                    && heldFluids.drain(new FluidStack(Fluids.WATER, 100), EXECUTE).isEmpty(), "relay chain drained through " + id);
                require(drum.getFluidInTank(0).getAmount() == 500, "rejected fluid chain mutated terminal");
                cleanup(helper, pos.east(2), pos.east());
            }
            // Missing endpoint rejects both media; stale-host denial is exercised here without a physical unload.
            require(heldItems.insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false).getCount() == 3, "missing endpoint accepted");
            host.setRemoved();
            require(heldItems.getSlots() == 0 && heldItems.getStackInSlot(0).isEmpty(), "removed host exposed items");
            require(heldFluids.fill(new FluidStack(Fluids.WATER, 100), EXECUTE) == 0 && heldFluids.drain(100, EXECUTE).isEmpty(),
                "removed host exposed fluids");
        } finally { closePlayer(player); cleanup(helper, pos.east(2), pos.east(), pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void catalogChestIsReachedThroughTheRegisteredFilterCapability(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        ServerPlayer player = null;
        try {
            var host = placeMachine(helper, pos, 30256, Direction.EAST);
            var chest = placeMachine(helper, pos.east(), 32745, Direction.NORTH);
            require(chest.chest() != null, "catalog chest fixture missing runtime");
            player = player(helper, pos);
            ghost(player, openMenu(player, host), 0, named(7, "catalog-chest"));
            var facade = items(helper, pos, Direction.NORTH);
            var raw = items(helper, pos.east(), Direction.WEST);
            require(facade != null && raw != null && facade.getSlots() == raw.getSlots(), "catalog chest registered route");
            require(facade.insertItem(0, named(7, "catalog-chest"), true).isEmpty() && raw.getStackInSlot(0).isEmpty(), "catalog chest simulation");
            require(facade.insertItem(0, named(7, "catalog-chest"), false).isEmpty(), "catalog chest insertion");
            exact(raw.getStackInSlot(0), named(7, "catalog-chest"), "catalog chest direct contents");
            exact(facade.extractItem(0, 7, false), named(7, "catalog-chest"), "catalog chest conserved return");
            require(raw.getStackInSlot(0).isEmpty(), "catalog chest duplicated extracted items");
        } finally { closePlayer(player); cleanup(helper, pos.east(), pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void endpointFaceIsOppositeTheOutboundDirectionOnRealSidedFurnaces(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        ServerPlayer player = null;
        try {
            var host = placeMachine(helper, pos, 30256, Direction.EAST);
            helper.getLevel().setBlockAndUpdate(pos.below(), Blocks.FURNACE.defaultBlockState());
            helper.getLevel().setBlockAndUpdate(pos.above(), Blocks.FURNACE.defaultBlockState());
            player = player(helper, pos);
            var menu = openMenu(player, host);
            ghost(player, menu, 0, new ItemStack(Items.IRON_ORE));
            ghost(player, menu, 1, new ItemStack(Items.IRON_INGOT));
            player.closeContainer();
            var held = items(helper, pos, Direction.NORTH);
            useTool(player, pos, "wrench", Direction.DOWN, 100);
            require(held.insertItem(0, new ItemStack(Items.IRON_ORE, 3), false).isEmpty(), "outbound DOWN must query furnace UP input");
            var lower = (net.minecraft.world.Container) helper.getLevel().getBlockEntity(pos.below());
            require(lower.getItem(0).getCount() == 3, "ore did not reach actual furnace input");
            useTool(player, pos, "wrench", Direction.UP, 100);
            require(held.insertItem(0, new ItemStack(Items.IRON_ORE, 2), false).getCount() == 2,
                "outbound UP must query furnace DOWN output, not UP input");
            var upper = (net.minecraft.world.Container) helper.getLevel().getBlockEntity(pos.above());
            upper.setItem(2, new ItemStack(Items.IRON_INGOT, 4));
            require(held.extractItem(0, 4, false).getCount() == 4 && upper.getItem(2).isEmpty(), "furnace DOWN output not exposed");
        } finally { closePlayer(player); cleanup(helper, pos.above(), pos.below(), pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_filter")
    public void livePairedPortalEndpointIsRejectedWithoutFollowingItsTarget(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(2, 3, 3));
        BlockPos near = pos.east();
        BlockPos far = pos.east(3);
        BlockPos terminal = far.east();
        ServerPlayer player = null;
        MachineBlockEntity nearPortal = null;
        MachineBlockEntity farPortal = null;
        try {
            var host = placeMachine(helper, pos, 30258, Direction.EAST);
            nearPortal = placeMachine(helper, near, 32001, Direction.NORTH);
            farPortal = placeMachine(helper, far, 32001, Direction.NORTH);
            require(nearPortal.activatePortalByPlayer(true) && farPortal.activatePortalByPlayer(true), "portal fixture activation");
            long sourceId = 9_104_302_581L;
            long targetId = 9_104_302_582L;
            nearPortal.portal().registerForTest(sourceId);
            farPortal.portal().registerForTest(targetId);
            var pair = PortalChannels.pairingFor(nearPortal.portal().channel());
            String dimension = helper.getLevel().dimension().location().toString();
            pair.register(new org.gt6modern.core.machine.portal.PortalEndpoint(sourceId, pair.channel(),
                org.gt6modern.core.machine.portal.PortalSide.A, dimension, near.getX(), near.getY(), near.getZ(), true));
            pair.register(new org.gt6modern.core.machine.portal.PortalEndpoint(targetId, pair.channel(),
                org.gt6modern.core.machine.portal.PortalSide.B, dimension, far.getX(), far.getY(), far.getZ(), true));
            require(nearPortal.portal().targetNodeId() == targetId, "portal fixture is not actually paired");
            player = player(helper, pos);
            var menu = openMenu(player, host);
            ghost(player, menu, 0, new ItemStack(Items.IRON_INGOT));
            fluidGhost(player, menu, 1);
            helper.getLevel().setBlockAndUpdate(terminal, Blocks.CHEST.defaultBlockState());
            var direct = items(helper, near, Direction.WEST);
            require(direct != null && direct.insertItem(0, new ItemStack(Items.IRON_INGOT, 4), false).isEmpty(),
                "paired portal must independently reach its physical chest");
            var filtered = items(helper, pos, Direction.NORTH);
            require(filtered.getSlots() == 0 && filtered.extractItem(0, 4, false).isEmpty(), "Filter followed paired item relay");
            require(items(helper, terminal, Direction.WEST).getStackInSlot(0).getCount() == 4, "rejected portal chain lost items");
            cleanup(helper, terminal);
            helper.getLevel().setBlockAndUpdate(terminal, machineBlock(32067).defaultBlockState());
            var directFluid = fluids(helper, near, Direction.WEST);
            require(directFluid != null && directFluid.fill(new FluidStack(Fluids.WATER, 500), EXECUTE) == 500,
                "paired portal must independently reach its physical drum");
            var filteredFluid = fluids(helper, pos, Direction.NORTH);
            require(filteredFluid.getTanks() == 0 && filteredFluid.drain(100, EXECUTE).isEmpty(), "Filter followed paired fluid relay");
            require(fluids(helper, terminal, Direction.WEST).getFluidInTank(0).getAmount() == 500, "rejected portal chain lost fluid");
        } finally {
            closePlayer(player);
            if (nearPortal != null) nearPortal.portal().unregister();
            if (farPortal != null) farPortal.portal().unregister();
            cleanup(helper, terminal, far, near, pos);
        }
        helper.succeed();
    }

    private static void useTool(ServerPlayer player, BlockPos pos, String suffix, Direction target, long wear) {
        player.setItemInHand(InteractionHand.MAIN_HAND, tool(suffix));
        ItemStack before = player.getMainHandItem().copy();
        require(click(player, pos, target).consumesAction(), "real tool click was not handled: " + suffix);
        assertWear(before, player.getMainHandItem(), wear);
    }

    private static IItemHandler items(GameTestHelper helper, BlockPos pos, Direction side) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
    }

    private static IFluidHandler fluids(GameTestHelper helper, BlockPos pos, Direction side) {
        return helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
    }

    private static ItemStack named(int count, String name) {
        ItemStack stack = new ItemStack(Items.IRON_INGOT, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static FluidStack water(int amount, String name) {
        FluidStack fluid = new FluidStack(Fluids.WATER, amount);
        fluid.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return fluid;
    }

    private static void exact(ItemStack actual, ItemStack expected, String reason) {
        require(ItemStack.matches(actual, expected), reason + ": " + actual + " != " + expected);
    }

    private static void fluidExact(FluidStack actual, FluidStack expected, String reason) {
        require(actual.getAmount() == expected.getAmount() && FluidStack.isSameFluidSameComponents(actual, expected),
            reason + ": " + actual + " != " + expected);
    }
}
