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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02SteelFormingAcquisitionGameTests {
    private record Shape(int id, String pattern, String casing, String small) {}
    private static final List<Shape> SHAPES = List.of(
        new Shape(20102, "PPRwMS   ", "casing_machine_double", "spring"),
        new Shape(20112, "Gh M  Gw ", "casing_machine_double", "gear_gt_small"),
        new Shape(20122, "wS GMG Sh", "casing_machine_double", "gear_gt_small"),
        new Shape(20132, "wG GMG Gh", "casing_machine_double", "gear_gt_small"),
        new Shape(20142, "SSSwGhSMS", "casing_machine_quadruple", "gear_gt_small"),
        new Shape(20152, "SGSwMh   ", "casing_machine", "gear_gt_small"));

    /** Scope baseline: same real survival menu, six known bronze controls and six source steel grids. */
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 120)
    public void steelFormingSourceAssemblyFromRealWorkbench(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0, .5, 0), Direction.UP, table, false));
        require(player.containerMenu instanceof CraftingMenu, "real survival workbench not opened");
        var menu = (CraftingMenu) player.containerMenu;
        var missing = new ArrayList<Integer>();
        for (var shape : SHAPES) {
            for (var material : List.of("bronze", "steel")) {
                int id = material.equals("bronze") ? shape.id() - 1 : shape.id();
                var grid = grid(helper, shape, material);
                for (int i = 0; i < 9; i++) menu.getSlot(i + 1).set(grid.get(i).copy());
                var expected = new ItemStack(BuiltInRegistries.ITEM.get(
                    ResourceLocation.parse("gt6modern:machine/basic_processing/" + id)));
                require(!expected.isEmpty(), "missing machine registration " + id);
                if (menu.getSlot(0).getItem().isEmpty()) {
                    require(material.equals("steel"), "bronze control missing preview " + id);
                    menu.clicked(0, 0, ClickType.PICKUP, player);
                    require(menu.getCarried().isEmpty(), "unpreviewed result " + id);
                    for (int i = 0; i < 9; i++)
                        require(ItemStack.matches(grid.get(i), menu.getSlot(i + 1).getItem()), "failed take debited " + id + " slot " + i);
                    missing.add(id);
                } else {
                    require(ItemStack.matches(expected, menu.getSlot(0).getItem()), "unexpected recipe preview " + id);
                    menu.clicked(0, 0, ClickType.PICKUP, player);
                    require(ItemStack.matches(expected, menu.getCarried()), "real take did not yield " + id);
                    for (int i = 0; i < 9; i++) {
                        var rem = menu.getSlot(i + 1).getItem();
                        char c = shape.pattern().charAt(i);
                        if (c == 'w' || c == 'h')
                            require(wear(rem) > wear(grid.get(i)), "tool did not pay wear " + id);
                        else require(rem.isEmpty(), "ingredient not debited " + id + " slot " + i);
                    }
                    menu.setCarried(ItemStack.EMPTY);
                    menu.clicked(0, 0, ClickType.PICKUP, player);
                    require(menu.getCarried().isEmpty(), "spent grid produced a second machine " + id);
                }
                System.out.println("B02_STEEL_WORKBENCH id=" + id + " material=" + material +
                    " previewPayment=" + (missing.contains(id) ? "ABSENT_NO_DEBIT" : "PASS"));
            }
        }
        player.closeContainer();
        require(missing.isEmpty(), "steel legal source workbench absent with bronze controls paid: " + missing);
        helper.succeed();
    }

    // Assembly components, starting stock and external KU/RU are fixtures. The
    // machine used for each job is the actual single survival-workbench payout.
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 400)
    public void paidSteelCompressorMakesDensePlate(GameTestHelper helper) {
        craftAndProcess(helper, 20102, form("bronze", "plate", 9), form("bronze", "plate_dense", 1),
            "forming/handlers_228/bronze", 144);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 2500)
    public void paidSteelRollingMillMakesSteelPlate(GameTestHelper helper) {
        var steel = org.gt6modern.core.recipe.rule.RuleMaterialProfiles.require(MaterialId.gt6Modern("steel"));
        boolean easy = steel.hasProperty("FURNACE") || steel.hasProperty("SOFT");
        craftAndProcess(helper, 20112, form("steel", "ingot", 1), form("steel", "plate", 1),
            "forming/handlers_" + (easy ? 276 : 264) + "/steel", easy ? 16 : 256L * (steel.toolQuality() + 1));
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 160)
    public void paidSteelRollBenderMakesCurvedPlate(GameTestHelper helper) {
        craftAndProcess(helper, 20122, form("bronze", "plate", 1), form("bronze", "plate_curved", 1),
            "forming/handlers_303/bronze", 16);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 160)
    public void paidSteelRollFormerMakesRails(GameTestHelper helper) {
        craftAndProcess(helper, 20132, form("bronze", "plate", 1), form("bronze", "rail_gt", 4),
            "forming/handlers_316/bronze", 16);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 160)
    public void paidSteelClusterMillMakesFoil(GameTestHelper helper) {
        craftAndProcess(helper, 20142, form("bronze", "plate", 1), form("bronze", "foil", 4),
            "forming/handlers_311/bronze", 16);
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 160)
    public void paidSteelWiremillMakesCopperWire(GameTestHelper helper) {
        var output = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:transport/electric_wire/28350")), 2);
        craftAndProcess(helper, 20152, form("copper", "ingot", 1), output, null, 16);
    }

    private static void craftAndProcess(GameTestHelper helper, int id, ItemStack input, ItemStack output,
            String recipePath, long duration) {
        var shape = SHAPES.stream().filter(value -> value.id() == id).findFirst().orElseThrow();
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        use(player, table);
        require(player.containerMenu instanceof CraftingMenu, "survival workbench not opened");
        var crafting = (CraftingMenu) player.containerMenu;
        var grid = grid(helper, shape, "steel");
        for (int i = 0; i < 9; i++) crafting.getSlot(i + 1).set(grid.get(i).copy());
        int casingSlot = shape.pattern().indexOf('M') + 1;
        crafting.getSlot(casingSlot).set(form("bronze", shape.casing(), 1));
        var invalid = java.util.stream.IntStream.rangeClosed(1, 9)
            .mapToObj(i -> crafting.getSlot(i).getItem().copy()).toList();
        require(crafting.getSlot(0).getItem().isEmpty(), "mixed wrong casing previewed machine " + id);
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty(), "wrong casing paid out");
        for (int i = 1; i <= 9; i++)
            require(ItemStack.matches(invalid.get(i - 1), crafting.getSlot(i).getItem()), "invalid grid debited slot " + i);
        crafting.getSlot(casingSlot).set(grid.get(casingSlot - 1).copy());
        var expected = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id)));
        require(!expected.isEmpty() && ItemStack.matches(expected, crafting.getSlot(0).getItem()), "wrong steel result " + id);
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        var paid = crafting.getCarried();
        require(ItemStack.matches(expected, paid), "steel payment did not yield " + id);
        for (int i = 0; i < 9; i++) {
            var rem = crafting.getSlot(i + 1).getItem();
            char c = shape.pattern().charAt(i);
            if (c == 'w' || c == 'h') {
                // GT_Tool_Wrench container craft costs 800; hard hammer costs 400.
                long cost = c == 'w' ? 800 : 400;
                long actual = wear(rem) - wear(grid.get(i));
                require(actual == cost, "wrong tool wear at slot " + (i + 1) + " expected=" + cost + " actual=" + actual);
            } else require(rem.isEmpty(), "unpaid slot " + (i + 1));
        }
        crafting.setCarried(ItemStack.EMPTY);
        crafting.clicked(0, 0, ClickType.PICKUP, player);
        require(crafting.getCarried().isEmpty(), "repeat steel payout " + id);
        player.closeContainer();

        var rel = new BlockPos(3, 1, 3);
        var pos = helper.absolutePos(rel);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(paid.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "placement did not consume acquired steel machine");
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            use(player, pos);
            require(player.containerMenu instanceof BasicProcessingMenu, "machine menu not opened");
            var menu = (BasicProcessingMenu) player.containerMenu;
            var host = MachineBlockEntities.machine(helper, rel);
            var runtime = host.basicProcessing();
            require(!input.isEmpty() && !output.isEmpty(), "missing processing fixture");
            menu.setCarried(input.copy());
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty() && ItemStack.matches(input, menu.getSlot(0).getItem()), "input rejected");
            var side = id == 20102 ? host.facing().getClockWise() : host.facing().getOpposite();
            var expectedEnergy = id == 20102 ? StarterEnergyTypes.KINETIC_PUSH : StarterEnergyTypes.KINETIC_ROTATION;
            var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
            require(port != null && port.energyType().equals(expectedEnergy)
                && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, host.facing()) == null
                && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side.getOpposite()) == null,
                "incorrect legal/illegal energy side");
            require(runtime.config().minimumInputUnits() == 64 && runtime.config().recommendedInputUnits() == 128
                && runtime.config().maximumInputUnits() == 256, "tier two packet contract");
            long[] paidEnergy = {0};
            String[] selected = {null};
            long total = Math.multiplyExact(duration, 16);
            helper.startSequence().thenWaitUntil(() -> {
                var state = runtime.state();
                require(state.phase() == ProcessingPhase.PROCESSING, "no source processing plan");
                require(state.batchCount() == 1 && state.durationTicks() == duration && state.energyUnitsPerTick() == 16,
                    "unexpected source plan duration or rate: " + state);
                selected[0] = state.selectedRecipeId().orElseThrow().toString();
                if (recipePath != null) require(state.selectedRecipeId().orElseThrow().equals(
                    org.gt6modern.core.recipe.RecipeId.gt6Modern(recipePath)), "incorrect source recipe " + state.selectedRecipeId());
            }).thenWaitUntil(() -> {
                if (ItemStack.matches(output, menu.getSlot(12).getItem())) return;
                if (paidEnergy[0] < total && runtime.energyBuffer().storedUnits() < 16) {
                    var result = port.receive(new EnergyPacket(expectedEnergy, 128, 1), false);
                    require(!result.overcharged() && result.acceptedPackets() == 1, "lawful 128-unit packet rejected");
                    paidEnergy[0] += 128;
                }
                require(false, "waiting for paid output " + id);
            }).thenExecute(() -> {
                require(runtime.state().phase() == ProcessingPhase.IDLE && menu.getSlot(0).getItem().isEmpty(),
                    "paid batch did not finish exactly once");
                require(paidEnergy[0] - runtime.energyBuffer().storedUnits() == total, "processing energy not conserved");
                menu.clicked(12, 0, ClickType.PICKUP, player);
                require(ItemStack.matches(output, menu.getCarried()) && menu.getSlot(12).getItem().isEmpty(), "wrong payout");
                require(player.getInventory().add(menu.getCarried().copy()), "player cannot store payout");
                menu.setCarried(ItemStack.EMPTY);
                menu.clicked(12, 0, ClickType.PICKUP, player);
                require(menu.getCarried().isEmpty(), "processing repeat payout");
                System.out.println("B02_STEEL_PROCESSING id=" + id + " recipe=" + selected[0]
                    + " output=" + output + " paid=" + paidEnergy[0] + " remaining="
                    + runtime.energyBuffer().storedUnits() + " used=" + total + " result=PASS");
                player.closeContainer();
            }).thenSucceed();
        });
    }

    private static ItemStack form(String material, String form, int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, count);
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
    }

    private static List<ItemStack> grid(GameTestHelper helper, Shape shape, String material) {
        var result = new ArrayList<ItemStack>();
        for (char c : shape.pattern().toCharArray()) {
            var item = switch (c) {
                case ' ' -> ItemStack.EMPTY;
                case 'w' -> tool(helper, "iron_wrench");
                case 'h' -> tool(helper, "iron_hardhammer");
                case 'P' -> material(material, "plate_quintuple");
                case 'R' -> material(material, "stick");
                case 'M' -> material(material, shape.casing());
                case 'G' -> material(material, "gear_gt");
                case 'S' -> material(material, shape.small());
                default -> throw new IllegalArgumentException("unknown pattern symbol " + c);
            };
            require(c == ' ' || !item.isEmpty(), "missing registered fixture " + material + " for " + c);
            result.add(item);
        }
        return result;
    }

    private static ItemStack material(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }

    private static ItemStack tool(GameTestHelper helper, String name) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static long wear(ItemStack item) {
        return ToolItemStateAdapter.read(item).orElseThrow().damage();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
