// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02CarbidePlateRouteGameTests {
    private static final int OUTPUT = 12;
    private static final int SELECTOR = 5;
    private static final int RATE = 16;
    private static final MaterialId CARBIDE = MaterialId.gt6Modern("tungsten_carbide");

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 3500)
    public void rollSingleAndWeldThenRollDoubleCarbidePlate(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var singlePos = helper.absolutePos(new BlockPos(1, 1, 2));
        var welderPos = helper.absolutePos(new BlockPos(3, 1, 2));
        var doublePos = helper.absolutePos(new BlockPos(5, 1, 2));
        var single = place(helper, player, singlePos, 20111, StarterEnergyTypes.KINETIC_ROTATION, 1280);
        var welder = place(helper, player, welderPos, 20331, StarterEnergyTypes.LIGHT, 640);
        var doubler = place(helper, player, doublePos, 20111, StarterEnergyTypes.KINETIC_ROTATION, 2560);
        var tag = item("selector_tag");
        tag.set(Gt6DataComponents.SELECTOR_CONFIGURATION.get(), 2);
        var doubled = form("ingot_double", 1);
        var expectedSingle = form("plate", 1);
        var expectedDouble = form("plate_double", 1);
        require(count(player, doubled) == 0 && count(player, expectedSingle) == 0 && count(player, expectedDouble) == 0,
            "player already holds acceptance outputs");

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            var singleMenu = menu(player, singlePos);
            insert(player, singleMenu, 0, form("ingot", 1));
            player.closeContainer();
            var weldMenu = menu(player, welderPos);
            insert(player, weldMenu, 0, form("ingot", 2));
            insert(player, weldMenu, SELECTOR, tag.copy());
        }).thenExecuteFor(642, () -> {
            welder.offer();
            single.offer();
        }).thenWaitUntil(() -> require(ItemStack.matches(doubled, welder.output()), "waiting for physical selector-2 double ingot"))
            .thenExecute(() -> {
                var weldMenu = (BasicProcessingMenu) player.containerMenu;
                require(welder.paid() && ItemStack.matches(tag, weldMenu.getSlot(SELECTOR).getItem()),
                    "welder did not consume two ingots and retain selector at exact charge");
                collect(player, weldMenu, doubled);
                player.closeContainer();
                var paidDouble = takeOne(player, doubled);
                require(count(player, doubled) == 0, "welded input was not transferred exactly once");
                insert(player, menu(player, doublePos), 0, paidDouble);
            }).thenExecuteFor(2562, () -> {
                single.offer();
                doubler.offer();
            }).thenWaitUntil(() -> require(ItemStack.matches(expectedDouble, doubler.output())
                && ItemStack.matches(expectedSingle, single.output()), "waiting for both paid carbide plates"))
            .thenExecute(() -> {
                require(single.paid() && doubler.paid() && count(player, doubled) == 0
                    && level.getBlockEntity(singlePos) == single.machine
                    && level.getBlockEntity(doublePos) == doubler.machine && level.getBlockEntity(welderPos) == welder.machine,
                    "carbide material/energy balance or physical machines changed");
                collect(player, (BasicProcessingMenu) player.containerMenu, expectedDouble);
                player.closeContainer();
                collect(player, menu(player, singlePos), expectedSingle);
                require(count(player, expectedSingle) == 1 && count(player, expectedDouble) == 1,
                    "final survival inventory is not one plate of each exact form");
                player.closeContainer();
            }).thenSucceed();
    }

    private static final class Lane {
        final MachineBlockEntity machine;
        final Gt6EnergyHandler energy;
        final long total;
        long accepted;
        Lane(MachineBlockEntity machine, Gt6EnergyHandler energy, int ticks) {
            this.machine = machine;
            this.energy = energy;
            total = (long) RATE * ticks;
        }
        void offer() {
            if (accepted == total) return;
            var result = energy.receive(new EnergyPacket(energy.energyType(), RATE, 1), false);
            require(!result.overcharged() && result.acceptedPackets() == 1, "source-facing 16-unit packet rejected");
            accepted += RATE;
        }
        ItemStack output() {
            return machine.basicProcessing().inventory().getStackInSlot(OUTPUT);
        }
        boolean paid() {
            var runtime = machine.basicProcessing();
            return accepted == total && runtime.energyBuffer().storedUnits() == 0
                && runtime.inventory().getStackInSlot(0).isEmpty();
        }
    }

    private static Lane place(GameTestHelper helper, ServerPlayer player, BlockPos pos, int id, EnergyTypeId type, int ticks) {
        var level = helper.getLevel();
        var support = pos.below();
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(0, 0, 2));
        var machineItem = item("machine/basic_processing/" + id);
        player.setItemInHand(InteractionHand.MAIN_HAND, machineItem);
        var hit = new BlockHitResult(support.getCenter().add(0, .5, 0), Direction.UP, support, false);
        require(machineItem.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, machineItem, hit)).consumesAction()
            && player.getMainHandItem().isEmpty() && level.getBlockEntity(pos) instanceof MachineBlockEntity,
            "survival placement failed for " + id);
        var side = id == 20331 ? Direction.UP
            : level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING).getOpposite();
        var energy = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
        require(energy != null && energy.energyType().equals(type), "source energy face not available on " + id);
        return new Lane((MachineBlockEntity) level.getBlockEntity(pos), energy, ticks);
    }

    private static BasicProcessingMenu menu(ServerPlayer player, BlockPos pos) {
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
        require(player.containerMenu instanceof BasicProcessingMenu, "could not open real survival machine menu");
        return (BasicProcessingMenu) player.containerMenu;
    }

    private static void insert(ServerPlayer player, BasicProcessingMenu menu, int slot, ItemStack stack) {
        var expected = stack.copy();
        menu.setCarried(stack);
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty() && ItemStack.matches(expected, menu.getSlot(slot).getItem()),
            "survival menu did not accept exact input in slot " + slot);
    }

    private static void collect(ServerPlayer player, BasicProcessingMenu menu, ItemStack expected) {
        require(ItemStack.matches(expected, menu.getSlot(OUTPUT).getItem()) && count(player, expected) == 0,
            "paid output slot or initial player inventory differs");
        require(!menu.quickMoveStack(player, OUTPUT).isEmpty() && menu.quickMoveStack(player, OUTPUT).isEmpty()
            && count(player, expected) == 1, "actual output did not pay exactly once");
    }

    private static ItemStack takeOne(ServerPlayer player, ItemStack expected) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            if (ItemStack.matches(expected, stack)) return player.getInventory().removeItem(i, 1);
        }
        throw new GameTestAssertException("paid double ingot missing from survival inventory");
    }

    private static int count(ServerPlayer player, ItemStack expected) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, expected)) count += stack.getCount();
        }
        return count;
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("gt6modern", path)));
    }

    private static ItemStack form(String path, int count) {
        var stack = MaterialFormStacks.create(CARBIDE, path, count);
        require(!stack.isEmpty(), "missing exact carbide form " + path);
        return stack;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
