// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.gametest.GameTestPlayers;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Acquisition and registered-fixture runtime diagnostics, not a product implementation. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03SolidBurningBoxFamilyDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final int[] IDS = {1100, 1101, 1102, 1111, 1112, 1103, 1104, 1105, 1106, 1110, 1107, 1108, 1109};
    private static final String[] MATERIALS = {"lead", "bismuth", "bronze", "arsenic_copper", "arsenic_bronze",
        "invar", "steel", "chromium", "titanium", "netherite", "tungsten", "tungstensteel", "tantalum_hafnium_carbide"};

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void metalSolidBurningBoxesSourceWorkbenchBaseline(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0, .5, 0), Direction.UP, table, false));
        require(player.containerMenu instanceof CraftingMenu, "actual survival workbench not open");
        var menu = (CraftingMenu) player.containerMenu;
        var plate = form("bronze", "plate_double");
        var control = List.of(ItemStack.EMPTY, plate, ItemStack.EMPTY, plate, tool(player, "iron_wrench"), plate,
            plate, tool(player, "iron_hardhammer"), plate);
        require(probe(player, menu, "gt6modern:machine/boiler_tank/1202", control, Map.of(4, 800, 7, 400))
            .equals("PASS"), "paid Bronze boiler workbench control failed");
        var absent = new ArrayList<String>();
        var invalidFixtures = new ArrayList<Integer>();
        for (int dense = 0; dense < 2; dense++) {
            for (int i = 0; i < IDS.length; i++) {
                int id = IDS[i] + dense * 50;
                try {
                    var own = form(MATERIALS[i], dense == 0 ? "plate" : "plate_quintuple");
                    var copper = form("copper", dense == 0 ? "plate_double" : "plate_dense");
                    var brick = new ItemStack(Items.BRICKS);
                    var grid = List.of(own, copper, own, own, tool(player, "iron_wrench"), own, brick, brick, brick);
                    if (grid.stream().anyMatch(ItemStack::isEmpty)) {
                        invalidFixtures.add(id);
                        System.out.println("B03_SOLID_METAL_WORKBENCH id=" + id + " result=FIXTURE_UNAVAILABLE");
                        continue;
                    }
                    String actual = probe(player, menu, "gt6modern:machine/burning_box_generator/" + id,
                        grid, Map.of(4, 800));
                    System.out.println("B03_SOLID_METAL_WORKBENCH id=" + id + " material=" + MATERIALS[i]
                        + " dense=" + (dense != 0) + " result=" + actual);
                    if (!actual.equals("PASS")) absent.add(id + ":" + actual);
                } catch (IllegalArgumentException fixtureFailure) {
                    invalidFixtures.add(id);
                    System.out.println("B03_SOLID_METAL_WORKBENCH id=" + id + " result=FIXTURE_UNAVAILABLE "
                        + fixtureFailure.getMessage());
                }
            }
        }
        player.closeContainer();
        require(invalidFixtures.isEmpty(), "unverified fixtures " + invalidFixtures + "; other measured routes " + absent);
        require(absent.isEmpty(), "legal source acquisition absent/conflicting with paid control: " + absent);
        helper.succeed();
    }

    private static String probe(ServerPlayer player, CraftingMenu menu, String expectedId, List<ItemStack> grid,
            Map<Integer, Integer> toolCosts) {
        require(grid.size() == 9, "source grid size");
        for (int i = 0; i < 9; i++) menu.getSlot(i + 1).set(grid.get(i).copy());
        for (int i = 0; i < 9; i++)
            require(ItemStack.matches(grid.get(i), menu.getSlot(i + 1).getItem()), "preview debited input " + expectedId);
        var expected = BuiltInRegistries.ITEM.get(ResourceLocation.parse(expectedId));
        require(expected != Items.AIR, "unregistered host " + expectedId);
        var preview = menu.getSlot(0).getItem();
        String result;
        if (preview.isEmpty()) {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "empty preview paid out " + expectedId);
            for (int i = 0; i < 9; i++)
                require(ItemStack.matches(grid.get(i), menu.getSlot(i + 1).getItem()), "absent preview debited input " + expectedId);
            result = "ABSENT_NO_DEBIT";
        } else if (!preview.is(expected)) {
            result = "OTHER_PREVIEW:" + BuiltInRegistries.ITEM.getKey(preview.getItem());
        } else {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().is(expected) && menu.getCarried().getCount() == 1, "incorrect paid host " + expectedId);
            menu.setCarried(ItemStack.EMPTY);
            for (int i = 0; i < 9; i++) {
                var remain = menu.getSlot(i + 1).getItem();
                if (toolCosts.containsKey(i)) {
                    var old = ToolItemStateAdapter.read(grid.get(i)).orElseThrow();
                    var now = ToolItemStateAdapter.read(remain).orElseThrow();
                    require(remain.is(grid.get(i).getItem()) && remain.getCount() == 1
                        && now.equals(old.use(toolCosts.get(i), true).orElseThrow()), "wrong paid tool " + expectedId);
                } else require(remain.isEmpty(), "unconsumed component " + expectedId + " slot " + i);
            }
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "repeated free TAKE " + expectedId);
            result = "PASS";
        }
        for (int i = 0; i < 9; i++) menu.getSlot(i + 1).set(ItemStack.EMPTY);
        return result;
    }

    private record HostProbe(int id, MachineBlockEntity box, MachineBlockEntity boiler,
            boolean legalItemSide, boolean coalPaid, boolean ignition) {}

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void metalSolidBurningBoxFamilyRuntimeBaseline(GameTestHelper helper) {
        var level = helper.getLevel();
        var worker = helper.makeMockPlayer(GameType.SURVIVAL);
        int[] ids = {1102, 1199, 1100, 1104, 1152, 1154};
        var probes = new ArrayList<HostProbe>();
        for (int index = 0; index < ids.length; index++) {
            int id = ids[index];
            var pos = helper.absolutePos(new BlockPos(1 + 2 * (index % 3), 1, 2 + 3 * (index / 3)));
            // Explicit registered host fixtures. No claim that the placed stack was obtained.
            level.setBlockAndUpdate(pos, Gt6Blocks.machineBlocks().get(
                ResourceLocation.parse("gt6modern:machine/burning_box_generator/" + id)).get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
            level.setBlockAndUpdate(pos.relative(Direction.NORTH), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.above(), Gt6Blocks.machineBlocks().get(
                ResourceLocation.parse("gt6modern:machine/boiler_tank/1202")).get().defaultBlockState());
            var box = (MachineBlockEntity) level.getBlockEntity(pos);
            var boiler = (MachineBlockEntity) level.getBlockEntity(pos.above());
            require(box != null && boiler != null && boiler.survivalSteam() != null,
                "registered fixture or heat consumer missing " + id);
            var sideItems = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN);
            var block = (MachineBlock) box.getBlockState().getBlock();
            var hit = new BlockHitResult(pos.getCenter(), Direction.NORTH, pos, false);
            worker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL));
            block.useItemOn(worker.getMainHandItem(), box.getBlockState(), level, pos, worker, InteractionHand.MAIN_HAND, hit);
            boolean coalPaid = worker.getMainHandItem().isEmpty();
            worker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
            block.useItemOn(worker.getMainHandItem(), box.getBlockState(), level, pos, worker, InteractionHand.MAIN_HAND, hit);
            boolean ignition = box.survivalSteam() != null && box.survivalSteam().box != null
                && box.survivalSteam().box.snapshot().burning();
            probes.add(new HostProbe(id, box, boiler, sideItems != null, coalPaid, ignition));
        }
        helper.startSequence().thenIdle(12).thenExecute(() -> {
            var missing = new ArrayList<Integer>();
            for (var probe : probes) {
                var runtime = probe.box().survivalSteam();
                boolean bound = runtime != null && runtime.box != null;
                long fuel = bound ? runtime.box.snapshot().fuelCount() : -1;
                long boxHeat = bound ? runtime.box.snapshot().heat() : -1;
                long consumerHeat = probe.boiler().survivalSteam().boiler.snapshot().heat();
                boolean worked = probe.legalItemSide() && probe.coalPaid() && probe.ignition()
                    && bound && fuel == 0 && consumerHeat > 0;
                System.out.println("B03_SOLID_METAL_RUNTIME id=" + probe.id() + " placement=REGISTERED_FIXTURE"
                    + " legalSide=" + probe.legalItemSide() + " coalPaid=" + probe.coalPaid()
                    + " ignition=" + probe.ignition() + " bound=" + bound + " fuel=" + fuel
                    + " boxHeat=" + boxHeat + " consumerHeat=" + consumerHeat
                    + " observed=" + probe.box().observedServerTicks() + " result=" + (worked ? "PASS" : "NO_REAL_FUEL_HEAT"));
                if (probe.id() == 1102 || probe.id() == 1199)
                    require(worked, "actual positive-control coal/heat failed " + probe.id());
                else if (!worked) missing.add(probe.id());
            }
            require(missing.isEmpty(), "representative registered fixtures lacked real fuel/heat behavior " + missing);
        }).thenSucceed();
    }

    private static ItemStack form(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }

    private static ItemStack tool(ServerPlayer player, String name) {
        var level = player.serverLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
