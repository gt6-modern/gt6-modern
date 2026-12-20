// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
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
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BronzeSluiceCentrifugeAcquisitionGameTests {
    private static final int OUTPUT = 12;

    // Feed all nine real refined pieces directly into the paid shredder.
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 1200)
    public void paidMachinesCrushWashAndCentrifugeSameCopper(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());

        var casing = bronze("casing_machine_double");
        var gear = bronze("gear_gt");
        var plate = bronze("plate_double");
        var rotor = bronze("rotor");
        var wrench = tool(helper, "iron_wrench");
        var hammer = tool(helper, "iron_hardhammer");
        var diamond = new ItemStack(Items.DIAMOND);

        var crusher = assemble(player, table, 20021, List.of(diamond, casing, diamond, hammer,
            bronze("spring"), wrench), Set.of(4, 6), 2, bronze("casing_machine"));
        var sluice = assemble(player, table, 20291,
            List.of(plate, plate, plate, rotor, gear, rotor, gear, casing, gear),
            Set.of(), 1, bronze("plate"));
        var centrifuge = assemble(player, table, 20081,
            List.of(gear, wrench, ItemStack.EMPTY, bronze("stick_long"), casing, ItemStack.EMPTY, gear, hammer),
            Set.of(2, 8), 4, bronze("stick"));

        var diamondPlate = MaterialFormStacks.create(MaterialId.gt6Modern("diamond"), "plate_gem", 1);
        var tinyDiamondPlate = MaterialFormStacks.create(MaterialId.gt6Modern("diamond"), "plate_gem_tiny", 1);
        var shredder = assemble(player, table, 20011, List.of(gear, diamondPlate, gear, hammer, casing, wrench),
            Set.of(4, 6), 2, tinyDiamondPlate);
        var shredPos = place(helper, player, new BlockPos(2, 1, 5), shredder);
        var crushPos = place(helper, player, new BlockPos(2, 1, 3), crusher);
        var washPos = place(helper, player, new BlockPos(4, 1, 3), sluice);
        var spinPos = place(helper, player, new BlockPos(6, 1, 3), centrifuge);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            var crushing = openMachine(player, crushPos, new ItemStack(Items.COPPER_ORE));
            var crushHost = (MachineBlockEntity) level.getBlockEntity(crushPos);
            var crushed = item("copper_crushed", 2);
            runPaid(helper, crushHost, crushPos, crushing, true, StarterEnergyTypes.KINETIC_PUSH, 128,
                crushed, () -> {
                    // Pick up precisely one of the two actual outputs; the same stack enters the sluice.
                    crushing.clicked(OUTPUT, 1, ClickType.PICKUP, player);
                    var oneCrushed = takeCursor(crushing);
                    var oneExpected = item("copper_crushed", 1);
                    require(ItemStack.matches(oneExpected, oneCrushed)
                        && ItemStack.matches(oneExpected, crushing.getSlot(OUTPUT).getItem()),
                        "half take did not conserve the two real Crusher outputs");
                    player.closeContainer();

                    var washing = openMachine(player, washPos, oneCrushed);
                    var washHost = (MachineBlockEntity) level.getBlockEntity(washPos);
                    var water = level.getCapability(Capabilities.FluidHandler.BLOCK, washPos, Direction.UP);
                    require(water != null
                        && water.fill(new FluidStack(Fluids.WATER, 901), FluidAction.EXECUTE) == 901,
                        "source top inlet must accept water");
                    var purified = item("copper_crushed_purified", 1);
                    runPaid(helper, washHost, washPos, washing, true, StarterEnergyTypes.KINETIC_ROTATION,
                        144, purified, () -> {
                            var inputTanks = washHost.basicProcessing().fluids().inputView();
                            int remaining = 0;
                            for (int i = 0; i < inputTanks.getTanks(); i++) {
                                remaining += inputTanks.getFluidInTank(i).getAmount();
                            }
                            require(remaining == 1, "sluice must debit exactly 900 mB from 901 supplied");
                            var juice = BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:sluicejuice"));
                            var drain = level.getCapability(Capabilities.FluidHandler.BLOCK, washPos, Direction.DOWN);
                            require(drain != null, "source bottom drain is absent");
                            var recovered = drain.drain(1000, FluidAction.EXECUTE);
                            require(!recovered.isEmpty() && recovered.getFluid() == juice
                                && recovered.getAmount() == 900 && drain.drain(1000, FluidAction.EXECUTE).isEmpty(),
                                "wrong output fluid or repeated drain");
                            var actualPurified = takeOnce(player, washing, purified);
                            player.closeContainer();

                            var spinning = openMachine(player, spinPos, actualPurified);
                            var spinHost = (MachineBlockEntity) level.getBlockEntity(spinPos);
                            var refined = item("copper_crushed_centrifuged_tiny", 9);
                            runPaid(helper, spinHost, spinPos, spinning, false, StarterEnergyTypes.KINETIC_ROTATION,
                                144, refined, () -> {
                                    var actualRefined = takeOnce(player, spinning, refined);
                                    require(ItemStack.matches(refined, actualRefined), "real nine refined items not retained");
                                    require(ItemStack.matches(oneExpected, crushing.getSlot(OUTPUT).getItem()),
                                        "downstream processing modified the other Crusher output");
                                    player.closeContainer();
                                    grindActualBatch(helper, player, shredPos, actualRefined);
                                });
                        });
                });
        });
    }

    private static void grindActualBatch(GameTestHelper helper, ServerPlayer player, BlockPos pos, ItemStack actualRefined) {
        var level = helper.getLevel();
        var menu = openMachine(player, pos, actualRefined);
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        require(host != null, "paid shredder placement absent");
        var side = host.facing().getClockWise();
        var energy = StarterEnergyTypes.KINETIC_ROTATION;
        var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
        var other = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, host.facing().getCounterClockWise());
        require(port != null && port.energyType().equals(energy) && other != null && other.energyType().equals(energy)
            && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, host.facing()) == null,
            "shredder input side contract changed");
        var wantTiny = item("copper_tiny_dust", 9);
        var wantFrac = item("copper_dust_div72", 27);
        int[] packets = {0};
        helper.startSequence().thenWaitUntil(() -> {
            if (packets[0] == 144) return;
            var accepted = port.receive(new EnergyPacket(energy, 16, 1), false);
            require(accepted.acceptedPackets() == 1 && !accepted.overcharged(), "shredder rejected exact RU packet");
            packets[0]++;
            require(packets[0] == 144, "awaiting all 144 paid processing ticks");
        }).thenWaitUntil(() -> {
            int tiny = 0, fractions = 0;
            for (int slot = 12; slot < 24; slot++) {
                var stack = menu.getSlot(slot).getItem();
                if (stack.is(wantTiny.getItem())) tiny += stack.getCount();
                else if (stack.is(wantFrac.getItem())) fractions += stack.getCount();
                else require(stack.isEmpty(), "unexpected copper batch output");
            }
            require(tiny == 9 && fractions == 27, "waiting actual batch; tiny=" + tiny + " fractions=" + fractions);
        }).thenExecute(() -> {
            require(menu.getSlot(0).getItem().isEmpty() && host.basicProcessing().energyBuffer().storedUnits() == 0,
                "copper batch did not conserve input/energy");
            var inv = player.getInventory();
            int beforeTiny = inv.countItem(wantTiny.getItem()), beforeFrac = inv.countItem(wantFrac.getItem());
            for (int slot = 12; slot < 24; slot++)
                if (menu.getSlot(slot).hasItem()) require(!menu.quickMoveStack(player, slot).isEmpty(), "paid slot could not be taken");
            for (int slot = 12; slot < 24; slot++)
                require(menu.quickMoveStack(player, slot).isEmpty(), "spent batch paid out twice");
            require(inv.countItem(wantTiny.getItem()) - beforeTiny == 9
                && inv.countItem(wantFrac.getItem()) - beforeFrac == 27, "incorrect collected four-machine copper totals");
            com.mojang.logging.LogUtils.getLogger().info("B02_COPPER_CHAIN_OK ore=1 leftoverCrushed=1 refinedConsumed=9 tinyDust=9 fractionalDust=27 shredderPackets={}", packets[0]);
            player.closeContainer();
            packAndSmelt(helper, player, wantTiny, wantFrac);
        });
    }

    private static void packAndSmelt(GameTestHelper helper, ServerPlayer player, ItemStack tiny, ItemStack fractional) {
        var level = helper.getLevel();
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        var inv = player.getInventory();
        open(player, table);
        require(player.containerMenu instanceof CraftingMenu, "no real workbench for recovered dust");
        var menu = (CraftingMenu) player.containerMenu;
        for (int slot = 1; slot <= 9; slot++) {
            int found = -1;
            for (int i = 0; i < 36; i++) if (inv.getItem(i).is(tiny.getItem())) { found = i; break; }
            require(found >= 0, "lost actual tiny dust before workbench");
            menu.getSlot(slot).set(inv.removeItem(found, 1));
        }
        require(inv.countItem(tiny.getItem()) == 0 && inv.countItem(fractional.getItem()) == 27,
            "unexpected tiny dust or fractional count before consolidation");
        var expected = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 1);
        var recovered = menu.getSlot(9).getItem().copy();
        var wrong = MaterialFormStacks.create(MaterialId.gt6Modern("tin"), "dust_tiny", 1);
        require(!wrong.isEmpty(), "wrong-material control missing");
        menu.getSlot(9).set(wrong);
        require(menu.getSlot(0).getItem().isEmpty(), "mixed material previewed copper dust");
        menu.clicked(0,0,ClickType.PICKUP,player);
        require(menu.getCarried().isEmpty() && ItemStack.matches(wrong, menu.getSlot(9).getItem()),
            "wrong-material packing paid out or debited input");
        for (int slot = 1; slot < 9; slot++) {
            require(menu.getSlot(slot).getItem().is(tiny.getItem()) && menu.getSlot(slot).getItem().getCount() == 1,
                "wrong-material packing debited actual copper");
        }
        menu.getSlot(9).set(recovered);
        var output = menu.getSlot(0).getItem().copy();
        require(ItemStack.matches(expected, output), "nine actual tiny copper products did not preview one full copper dust");
        menu.clicked(0,0,ClickType.PICKUP,player);
        var paid = menu.getCarried();
        menu.setCarried(ItemStack.EMPTY);
        require(ItemStack.matches(expected, paid), "actual tiny copper dust payout missing");
        for (int i = 1; i <= 9; i++) require(menu.getSlot(i).getItem().isEmpty(), "packing did not consume actual piece");
        menu.clicked(0,0,ClickType.PICKUP,player);
        require(menu.getCarried().isEmpty(), "dust could be collected twice");
        player.closeContainer();

        var furnacePos = helper.absolutePos(new BlockPos(4, 1, 5));
        level.setBlockAndUpdate(furnacePos, Blocks.FURNACE.defaultBlockState());
        open(player, furnacePos);
        require(player.containerMenu instanceof net.minecraft.world.inventory.AbstractFurnaceMenu,
            "no real vanilla furnace menu for recovered full dust");
        var furnace = (net.minecraft.world.inventory.AbstractFurnaceMenu) player.containerMenu;
        furnace.setCarried(paid);
        furnace.clicked(0,0,ClickType.PICKUP,player);
        require(furnace.getCarried().isEmpty() && ItemStack.matches(expected, furnace.getSlot(0).getItem()),
            "furnace did not accept source-backed paid dust");
        furnace.setCarried(new ItemStack(Items.COAL));
        furnace.clicked(1,0,ClickType.PICKUP,player);
        require(furnace.getCarried().isEmpty(), "furnace did not accept supplied coal");
        var ingot = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1);
        helper.startSequence().thenWaitUntil(() ->
            require(ItemStack.matches(ingot, furnace.getSlot(2).getItem()), "waiting source copper furnace output"))
            .thenExecute(() -> {
                require(furnace.getSlot(0).getItem().isEmpty() && furnace.getSlot(1).getItem().isEmpty(),
                    "paid input or fuel was not consumed");
                furnace.clicked(2,0,ClickType.PICKUP,player);
                require(ItemStack.matches(ingot, furnace.getCarried()), "expected one actually paid copper ingot");
                furnace.setCarried(ItemStack.EMPTY);
                furnace.clicked(2,0,ClickType.PICKUP,player);
                require(furnace.getCarried().isEmpty() && inv.countItem(fractional.getItem()) == 27,
                    "duplicate ingot or lost fractional dust");
                com.mojang.logging.LogUtils.getLogger().info("B02_COPPER_INGOT_OK actual9TinyToOneDustToOneIngot retained27Fractional=true");
                player.closeContainer();
            }).thenSucceed();
    }

    private static void runPaid(GameTestHelper helper, MachineBlockEntity host, BlockPos pos,
            BasicProcessingMenu menu, boolean rear, EnergyTypeId energy, int ticks, ItemStack output, Runnable next) {
        require(host != null, "paid machine block entity missing");
        var side = rear ? host.facing().getOpposite() : Direction.DOWN;
        var level = helper.getLevel();
        var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
        require(port != null && port.energyType().equals(energy)
            && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side.getOpposite()) == null,
            "wrong source power side or type");
        int[] accepted = {0};
        helper.startSequence().thenWaitUntil(() -> {
            if (accepted[0] == ticks) return;
            var result = port.receive(new EnergyPacket(energy, 16, 1), false);
            require(result.acceptedPackets() == 1 && !result.overcharged(), "source packet rejected");
            accepted[0]++;
            require(accepted[0] == ticks, "waiting to pay all real input packets");
        }).thenWaitUntil(() -> require(ItemStack.matches(output, menu.getSlot(OUTPUT).getItem()),
            "awaiting guaranteed output " + output)).thenExecute(() -> {
                require(menu.getSlot(0).getItem().isEmpty() && host.basicProcessing().energyBuffer().storedUnits() == 0,
                    "input or energy remained after counted processing");
                next.run();
            });
    }

    private static ItemStack assemble(ServerPlayer player, BlockPos table, int id, List<ItemStack> grid,
            Set<Integer> tools, int badSlot, ItemStack wrong) {
        open(player, table);
        require(player.containerMenu instanceof CraftingMenu, "ordinary survival workbench did not open");
        var menu = (CraftingMenu) player.containerMenu;
        require(!wrong.isEmpty() && !grid.get(badSlot - 1).isEmpty(), "invalid wrong-part control");
        for (int i = 0; i < grid.size(); i++) {
            boolean unusedThirdColumn = id == 20081 && (i == 2 || i == 5);
            require(grid.get(i).isEmpty() == unusedThirdColumn, "missing binding or wrong width at slot " + (i + 1));
            menu.getSlot(i + 1).set(grid.get(i).copy());
        }
        menu.getSlot(badSlot).set(wrong);
        var snapshot = IntStream.rangeClosed(1, grid.size()).mapToObj(i -> menu.getSlot(i).getItem().copy()).toList();
        require(menu.getSlot(0).getItem().isEmpty(), "wrong part previewed a machine");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "wrong part gave a machine");
        for (int i = 1; i <= grid.size(); i++)
            require(ItemStack.matches(snapshot.get(i - 1), menu.getSlot(i).getItem()), "invalid take debited slot " + i);
        menu.getSlot(badSlot).set(grid.get(badSlot - 1).copy());

        var expected = item("machine/basic_processing/" + id, 1);
        require(ItemStack.matches(expected, menu.getSlot(0).getItem()), "missing required paid preview for " + id);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        var paid = menu.getCarried();
        require(ItemStack.matches(expected, paid), "wrong assembly payout for " + id);
        for (int i = 1; i <= grid.size(); i++) {
            var left = menu.getSlot(i).getItem();
            if (tools.contains(i)) {
                require(wear(left) > wear(grid.get(i - 1)), "missing actual tool wear for " + id);
            } else {
                require(left.isEmpty(), "assembly did not pay a required part for " + id);
            }
        }
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "spent workbench paid twice");
        player.closeContainer();
        return paid;
    }

    private static BlockPos place(GameTestHelper helper, ServerPlayer player, BlockPos relative, ItemStack paid) {
        var pos = helper.absolutePos(relative);
        helper.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(paid.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "placement did not consume the acquired machine");
        return pos;
    }

    private static BasicProcessingMenu openMachine(ServerPlayer player, BlockPos pos, ItemStack input) {
        open(player, pos);
        require(player.containerMenu instanceof BasicProcessingMenu, "paid machine menu did not open");
        var menu = (BasicProcessingMenu) player.containerMenu;
        var expected = input.copy();
        menu.setCarried(input);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty() && ItemStack.matches(expected, menu.getSlot(0).getItem()),
            "actual preceding output was not accepted by the next machine");
        return menu;
    }

    private static ItemStack takeOnce(ServerPlayer player, BasicProcessingMenu menu, ItemStack expected) {
        menu.clicked(OUTPUT, 0, ClickType.PICKUP, player);
        var paid = takeCursor(menu);
        require(ItemStack.matches(expected, paid), "wrong physical output");
        menu.clicked(OUTPUT, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty() && menu.getSlot(OUTPUT).getItem().isEmpty(),
            "spent input could be taken twice");
        return paid;
    }

    private static ItemStack takeCursor(BasicProcessingMenu menu) {
        var paid = menu.getCarried();
        menu.setCarried(ItemStack.EMPTY);
        return paid;
    }

    private static void open(ServerPlayer player, BlockPos pos) {
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
    }

    private static ItemStack item(String path, int count) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path)), count);
        require(!stack.isEmpty(), "unregistered fixture " + path);
        return stack;
    }

    private static ItemStack bronze(String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern("bronze"), form, 1);
    }

    private static ItemStack tool(GameTestHelper helper, String id) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + id))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static long wear(ItemStack tool) {
        return ToolItemStateAdapter.read(tool).orElseThrow().damage();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
