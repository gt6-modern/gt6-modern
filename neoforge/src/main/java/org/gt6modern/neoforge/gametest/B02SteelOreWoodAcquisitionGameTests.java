// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Exact paid source workbench and machine processing; parts, inputs and energy are supplied fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02SteelOreWoodAcquisitionGameTests {
    private record Shape(int bronze, String pattern) {}
    private record Payment(String status, ItemStack machine) {}
    private static final List<Shape> SHAPES = List.of(
        new Shape(20011, "GDGhMw   "),
        new Shape(20021, "DMDhSw   "),
        new Shape(20041, "TDSdMG   "),
        new Shape(20051, "WxWRMRSwS"),
        new Shape(20061, "DGSwMS   ")
    );

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 240)
    public void steelOreWoodSourceAssemblyBaseline(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(pos, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(pos.getCenter().add(1, 0, 0));
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
        require(player.containerMenu instanceof CraftingMenu, "actual survival workbench did not open");
        var menu = (CraftingMenu) player.containerMenu;
        List<String> missing = new ArrayList<>();
        for (var shape : SHAPES) {
            String bronze = probe(helper, player, menu, shape, false).status();
            require(bronze.equals("PASS"), "paid Bronze positive control failed " + shape.bronze() + ": " + bronze);
            rejectWrongSteelPart(helper, player, menu, shape, 'M', form("bronze", "casing_machine_double"));
            if (shape.bronze() == 20061)
                rejectWrongSteelPart(helper, player, menu, shape, 'G', form("steel", "tool_head_buzz_saw"));
            String steel = probe(helper, player, menu, shape, true).status();
            if (!steel.equals("PASS")) missing.add((shape.bronze() + 1) + ":" + steel);
        }
        player.closeContainer();
        require(missing.isEmpty(), "legal Steel source workbench route absent or conflicting with paid Bronze controls: " + missing);
        helper.succeed();
    }

    private static void rejectWrongSteelPart(GameTestHelper helper, ServerPlayer player, CraftingMenu menu,
            Shape shape, char symbol, ItemStack wrong) {
        require(!wrong.isEmpty(), "missing wrong-part control fixture");
        int changed = shape.pattern().indexOf(symbol);
        require(changed >= 0, "wrong-part control has no target slot");
        List<ItemStack> before = new ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            var stack = slot == changed ? wrong.copy() : component(helper, shape, shape.pattern().charAt(slot), "steel");
            before.add(stack.copy());
            menu.getSlot(slot + 1).set(stack);
        }
        int id = shape.bronze() + 1;
        require(menu.getSlot(0).getItem().isEmpty(), "wrong source part previewed a machine " + id + " slot " + changed);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "wrong source part paid out " + id);
        for (int slot = 0; slot < 9; slot++) {
            require(ItemStack.matches(before.get(slot), menu.getSlot(slot + 1).getItem()), "wrong source part debited " + id + " slot " + slot);
            menu.getSlot(slot + 1).set(ItemStack.EMPTY);
        }
        System.out.println("B02_STEEL_ORE_WOOD_REJECT id=" + id + " sourceSlot=" + symbol + " noPreviewNoDebit=true");
    }

    private static Payment probe(GameTestHelper helper, ServerPlayer player, CraftingMenu menu, Shape shape, boolean steel) {
        String material = steel ? "steel" : "bronze";
        int id = shape.bronze() + (steel ? 1 : 0);
        String pattern = shape.pattern();
        require(pattern.length() == 9, "source grid width for " + id);
        List<ItemStack> before = new ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            var stack = component(helper, shape, pattern.charAt(slot), material);
            require(pattern.charAt(slot) == ' ' || !stack.isEmpty(), "missing legal fixture " + id + " slot " + slot);
            before.add(stack.copy());
            menu.getSlot(slot + 1).set(stack);
        }
        var expected = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id));
        require(expected != Items.AIR, "machine identity not registered " + id);
        var preview = menu.getSlot(0).getItem();
        for (int slot = 0; slot < 9; slot++)
            require(ItemStack.matches(before.get(slot), menu.getSlot(slot + 1).getItem()), "preview debited input " + id);
        String result;
        ItemStack paid = ItemStack.EMPTY;
        if (preview.isEmpty()) {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "empty preview returned item " + id);
            for (int slot = 0; slot < 9; slot++)
                require(ItemStack.matches(before.get(slot), menu.getSlot(slot + 1).getItem()), "missing preview debited input " + id);
            result = "ABSENT_NO_DEBIT";
        } else if (!preview.is(expected)) {
            result = "OTHER_PREVIEW:" + BuiltInRegistries.ITEM.getKey(preview.getItem());
        } else {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().is(expected) && menu.getCarried().getCount() == 1, "wrong single paid result " + id);
            paid = menu.getCarried().copy();
            menu.setCarried(ItemStack.EMPTY);
            for (int slot = 0; slot < 9; slot++) {
                char c = pattern.charAt(slot);
                var remain = menu.getSlot(slot + 1).getItem();
                if ("hwdx".indexOf(c) >= 0) {
                    var old = ToolItemStateAdapter.read(before.get(slot)).orElseThrow();
                    var now = ToolItemStateAdapter.read(remain).orElseThrow();
                    require(remain.is(before.get(slot).getItem()) && remain.getCount() == 1
                        && now.equals(old.use(c == 'w' ? 800 : 400, true).orElseThrow()), "wrong tool payment " + id + " slot " + slot);
                } else require(remain.isEmpty(), "unconsumed component " + id + " slot " + slot);
            }
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "repeat TAKE produced free result " + id);
            result = "PASS";
        }
        for (int slot = 0; slot < 9; slot++) menu.getSlot(slot + 1).set(ItemStack.EMPTY);
        System.out.println("B02_STEEL_ORE_WOOD_BASELINE id=" + id + " material=" + material + " result=" + result);
        return new Payment(result, paid);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 200)
    public void paidSteelShredderGrindsRefinedCopper(GameTestHelper helper) {
        process(helper, 20012, item("copper_crushed_centrifuged_tiny", 1),
            List.of(item("copper_tiny_dust", 1), item("copper_dust_div72", 3)), 16, 16, false);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 350)
    public void paidSteelCrusherCrushesCopperOre(GameTestHelper helper) {
        process(helper, 20022, new ItemStack(Items.COPPER_ORE),
            List.of(item("copper_crushed", 2)), 128, 16, false);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 200)
    public void paidSteelLatheMakesOakSticks(GameTestHelper helper) {
        process(helper, 20042, new ItemStack(Blocks.OAK_PLANKS),
            List.of(form("oak", "stick", 2)), 16, 16, false);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 1900)
    public void paidSteelSifterSiftsCopperPebbles(GameTestHelper helper) {
        process(helper, 20052, form("copper", "pebbles"),
            List.of(form("copper", "dust", 3)), 1536, 16, false);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 500)
    public void paidSteelBuzzsawCutsRedstoneAlloy(GameTestHelper helper) {
        process(helper, 20062, form("redstone_alloy", "plate_gem"),
            List.of(form("redstone_alloy", "plate_gem_tiny", 8), form("redstone_alloy", "dust_tiny")), 256, 32, true);
    }

    private static void process(GameTestHelper helper, int id, ItemStack input, List<ItemStack> outputs,
            long duration, long rate, boolean waterInput) {
        var shape = SHAPES.stream().filter(s -> s.bronze() + 1 == id).findFirst().orElseThrow();
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        use(player, table);
        require(player.containerMenu instanceof CraftingMenu, "survival workbench not opened");
        var payment = probe(helper, player, (CraftingMenu) player.containerMenu, shape, true);
        require(payment.status().equals("PASS"), "steel assembly not paid " + id);
        player.closeContainer();

        var rel = new BlockPos(3, 1, 3);
        var pos = helper.absolutePos(rel);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, payment.machine());
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(payment.machine().getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, payment.machine(), hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "placement did not spend acquired machine " + id);

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            use(player, pos);
            require(player.containerMenu instanceof BasicProcessingMenu, "actual machine menu not opened " + id);
            var menu = (BasicProcessingMenu) player.containerMenu;
            var host = MachineBlockEntities.machine(helper, rel);
            var runtime = host.basicProcessing();
            require(!input.isEmpty() && outputs.stream().noneMatch(ItemStack::isEmpty), "missing processing fixture");
            menu.setCarried(input.copy());
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty() && ItemStack.matches(input, menu.getSlot(0).getItem()), "input rejected");
            if (waterInput) {
                var fluid = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
                require(fluid != null && fluid.fill(new FluidStack(Fluids.WATER, 256), FluidAction.EXECUTE) == 256,
                    "cutter rejected water");
            }
            var side = switch (id) {
                case 20012 -> host.facing().getClockWise();
                case 20042 -> Direction.DOWN;
                default -> host.facing().getOpposite();
            };
            var energy = id == 20022 || id == 20052 ? StarterEnergyTypes.KINETIC_PUSH : StarterEnergyTypes.KINETIC_ROTATION;
            var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
            require(port != null && port.energyType().equals(energy)
                && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, host.facing()) == null,
                "incorrect input power port");
            var opposite = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side.getOpposite());
            require(id == 20012 ? opposite != null && opposite.energyType().equals(energy) : opposite == null,
                "incorrect opposite power port");
            require(runtime.config().minimumInputUnits() == 64 && runtime.config().recommendedInputUnits() == 128
                && runtime.config().maximumInputUnits() == 256, "tier two packet contract");
            long[] paid = {0};
            String[] selected = {null};
            long total = Math.multiplyExact(duration, rate);
            helper.startSequence().thenWaitUntil(() -> {
                var state = runtime.state();
                require(state.phase() == ProcessingPhase.PROCESSING, "no source processing plan");
                require(state.batchCount() == 1 && state.durationTicks() == duration && state.energyUnitsPerTick() == rate,
                    "unexpected selected source plan " + state);
                selected[0] = state.selectedRecipeId().orElseThrow().toString();
            }).thenWaitUntil(() -> {
                if (outputsMatch(menu, outputs)) return;
                if (paid[0] < total && runtime.energyBuffer().storedUnits() < rate) {
                    var receipt = port.receive(new EnergyPacket(energy, 128, 1), false);
                    require(receipt.acceptedPackets() == 1 && !receipt.overcharged(), "lawful 128-unit packet refused");
                    paid[0] += 128;
                }
                require(false, "waiting for paid outputs " + id);
            }).thenExecute(() -> {
                require(menu.getSlot(0).getItem().isEmpty() && runtime.state().phase() == ProcessingPhase.IDLE,
                    "paid batch did not finish exactly once");
                require(paid[0] - runtime.energyBuffer().storedUnits() == total, "energy not conserved");
                if (waterInput) {
                    var tank = runtime.fluids().inputView();
                    for (int i = 0; i < tank.getTanks(); i++)
                        require(tank.getFluidInTank(i).isEmpty(), "water not fully spent");
                }
                for (int slot = 12; slot < 24; slot++) {
                    if (!menu.getSlot(slot).getItem().isEmpty()) {
                        var expected = menu.getSlot(slot).getItem().copy();
                        menu.clicked(slot, 0, ClickType.PICKUP, player);
                        require(ItemStack.matches(expected, menu.getCarried()) && menu.getSlot(slot).getItem().isEmpty(),
                            "wrong payout " + id);
                        require(player.getInventory().add(menu.getCarried().copy()), "player inventory full");
                        menu.setCarried(ItemStack.EMPTY);
                    }
                    menu.clicked(slot, 0, ClickType.PICKUP, player);
                    require(menu.getCarried().isEmpty(), "repeat payout " + id);
                }
                System.out.println("B02_STEEL_ORE_WOOD_PROCESS id=" + id + " recipe=" + selected[0]
                    + " duration=" + duration + " rate=" + rate + " paid=" + paid[0] + " outputs=" + outputs);
                player.closeContainer();
            }).thenSucceed();
        });
    }

    private static boolean outputsMatch(BasicProcessingMenu menu, List<ItemStack> expected) {
        var actual = new ArrayList<ItemStack>();
        for (int slot = 12; slot < 24; slot++) {
            if (!menu.getSlot(slot).getItem().isEmpty()) actual.add(menu.getSlot(slot).getItem());
        }
        return actual.size() == expected.size()
            && expected.stream().allMatch(stack -> actual.stream().anyMatch(value -> ItemStack.matches(stack, value)));
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
    }

    private static ItemStack item(String path, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path)), count);
    }

    private static ItemStack component(GameTestHelper helper, Shape shape, char symbol, String material) {
        return switch (symbol) {
            case ' ' -> ItemStack.EMPTY;
            case 'h' -> tool(helper, "iron_hardhammer");
            case 'w' -> tool(helper, "iron_wrench");
            case 'd' -> tool(helper, "iron_screwdriver");
            case 'x' -> tool(helper, "iron_wirecutter");
            case 'M' -> form(material, "casing_machine_double");
            case 'G' -> shape.bronze() == 20061
                ? form(material.equals("steel") ? "cobalt_brass" : "steel", "tool_head_buzz_saw")
                : form(material, "gear_gt");
            case 'D' -> switch (shape.bronze()) {
                case 20011 -> form("diamond", "plate_gem");
                case 20021 -> new ItemStack(Items.DIAMOND);
                case 20041 -> form("diamond", "plate_gem_tiny");
                case 20061 -> form("diamond", "dust");
                default -> throw new IllegalArgumentException("unknown diamond slot");
            };
            case 'S' -> form(material, shape.bronze() == 20021 || shape.bronze() == 20051 ? "spring" : "gear_gt_small");
            case 'T' -> form(material, "screw");
            case 'W' -> form(material, "wire_fine");
            case 'R' -> form(material, "stick");
            default -> throw new IllegalArgumentException("unknown source symbol " + symbol);
        };
    }

    private static ItemStack tool(GameTestHelper helper, String name) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static ItemStack form(String material, String form) {
        return form(material, form, 1);
    }

    private static ItemStack form(String material, String form, int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, count);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
