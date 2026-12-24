// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.rule.RecipeRuleArithmetic;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BronzeHeavyStockSupplyGameTests {
    private static final int SELECTOR = 5;
    private static final int OUTPUT = 12;
    private static final int RATE = 16;

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 850)
    public void paidQuintupleBronzeStockBuildsWorkingCompressor(GameTestHelper helper) {
        var bench = new Bench(helper, 5);
        bench.seed(bronze("ingot", 10), bronze("plate", 9));
        var ingot = bronze("ingot_quintuple", 1);
        var plate = bronze("plate_quintuple", 1);
        var sequence = helper.startSequence().thenIdle(2);
        appendStock(bench, sequence, 2, 5, 80, ingot, plate);

        var machine = new MachineBlockEntity[1];
        sequence.thenExecute(() -> {
            require(count(bench.player, ingot) == 0 && count(bench.player, plate) == 2
                && count(bench.player, bronze("ingot", 1)) == 0, "quintuple stock was not produced from ten paid ingots");
            var paid = bench.assemble(20101, List.of(takeActual(bench.player, plate), takeActual(bench.player, plate),
                bronze("stick", 1), bench.tool("iron_wrench"), bronze("casing_machine_double", 1),
                bronze("spring", 1)), Set.of(4));
            require(count(bench.player, plate) == 0, "paid five-layer plates were left behind");
            machine[0] = bench.place(6, paid);
        }).thenIdle(2);
        bench.job(sequence, () -> machine[0], host -> host.facing().getClockWise(), StarterEnergyTypes.KINETIC_PUSH,
            0, List.of(bronze("plate", 9)), 144, bronze("plate_dense", 1));
        sequence.thenSucceed();
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 2_000)
    public void paidQuadrupleBronzeCasingBuildsWorkingClusterMill(GameTestHelper helper) {
        var bench = new Bench(helper, 4);
        bench.seed(bronze("ingot", 24), bronze("stick", 4), bronze("plate", 1));
        var ingot = bronze("ingot_quadruple", 1);
        var plate = bronze("plate_quadruple", 1);
        var casing = bronze("casing_machine_quadruple", 1);
        var sequence = helper.startSequence().thenIdle(2);
        appendStock(bench, sequence, 6, 4, 64, ingot, plate);
        bench.job(sequence, () -> bench.welder, host -> Direction.UP, StarterEnergyTypes.LIGHT, 0,
            List.of(bronze("plate_quadruple", 6), bronze("stick", 4)), 416, casing);

        var machine = new MachineBlockEntity[1];
        sequence.thenExecute(() -> {
            require(count(bench.player, ingot) == 0 && count(bench.player, plate) == 0
                && count(bench.player, bronze("ingot", 1)) == 0 && count(bench.player, bronze("stick", 1)) == 0
                && count(bench.player, casing) == 1, "quadruple stock and caster-supplied input were not conserved");
            var small = bronze("gear_gt_small", 1);
            var paid = bench.assemble(20141, List.of(small, small, small, bench.tool("iron_wrench"),
                bronze("gear_gt", 1), bench.tool("iron_hardhammer"), small, takeActual(bench.player, casing), small),
                Set.of(4, 6));
            require(count(bench.player, casing) == 0, "the real manufactured casing was left behind");
            machine[0] = bench.place(6, paid);
        }).thenIdle(2);
        bench.job(sequence, () -> machine[0], host -> host.facing().getOpposite(), StarterEnergyTypes.KINETIC_ROTATION,
            0, List.of(bronze("plate", 1)), 16, bronze("foil", 4));
        sequence.thenSucceed();
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 14_000)
    public void paidQuintupleSteelStockBuildsWorkingCompressor(GameTestHelper helper) {
        var bench = new Bench(helper, 5);
        bench.seed(steel("ingot", 10), bronze("plate", 9));
        var ingot = steel("ingot_quintuple", 1);
        var plate = steel("plate_quintuple", 1);
        var sequence = helper.startSequence().thenIdle(2);
        appendSteelStock(bench, sequence, 2, 5, "quintuple", 322, 268);
        var machine = new MachineBlockEntity[1];
        sequence.thenExecute(() -> {
            require(count(bench.player, ingot) == 0 && count(bench.player, plate) == 2
                && count(bench.player, steel("ingot", 1)) == 0, "ten ordinary steel ingots did not pay both quintuple plates");
            var paid = bench.assemble(20102, List.of(takeActual(bench.player, plate), takeActual(bench.player, plate),
                steel("stick", 1), bench.tool("iron_wrench"), steel("casing_machine_double", 1),
                steel("spring", 1)), Set.of(4));
            require(count(bench.player, plate) == 0, "real steel plates left after crafting");
            machine[0] = bench.place(6, paid);
        }).thenIdle(2);
        bench.job(sequence, () -> machine[0], host -> host.facing().getClockWise(), StarterEnergyTypes.KINETIC_PUSH,
            0, List.of(bronze("plate", 9)), 144, bronze("plate_dense", 1), 128, "forming/handlers_228/bronze");
        sequence.thenExecute(() -> System.out.println("B02_STEEL_HEAVY_STOCK compressor=20102 ingots=10 quintuplePlates=2 result=PASS")).thenSucceed();
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 40_000)
    public void paidQuadrupleSteelCasingBuildsWorkingClusterMill(GameTestHelper helper) {
        var bench = new Bench(helper, 4);
        bench.seed(steel("ingot", 24), steel("stick", 4), bronze("plate", 1));
        var ingot = steel("ingot_quadruple", 1);
        var plate = steel("plate_quadruple", 1);
        var casing = steel("casing_machine_quadruple", 1);
        var sequence = helper.startSequence().thenIdle(2);
        appendSteelStock(bench, sequence, 6, 4, "quadruple", 321, 267);
        var inputAmount = RuleMaterialProfiles.formAmount("plate_quadruple").times(6)
            .plus(RuleMaterialProfiles.formAmount("stick").times(4));
        int casingTicks = Math.toIntExact(RecipeRuleArithmetic.prefixDuration(inputAmount,
            RuleMaterialProfiles.formAmount("casing_machine_quadruple"), 64,
            RuleMaterialProfiles.require(MaterialId.gt6Modern("steel"))));
        bench.job(sequence, () -> bench.welder, host -> Direction.UP, StarterEnergyTypes.LIGHT, 0,
            List.of(steel("plate_quadruple", 6), steel("stick", 4)), casingTicks, casing,
            RATE, "forming/handlers_357/steel");
        var machine = new MachineBlockEntity[1];
        sequence.thenExecute(() -> {
            require(count(bench.player, ingot) == 0 && count(bench.player, plate) == 0
                && count(bench.player, steel("ingot", 1)) == 0 && count(bench.player, steel("stick", 1)) == 0
                && count(bench.player, casing) == 1, "quadruple steel supply was not conserved");
            var small = steel("gear_gt_small", 1);
            var paid = bench.assemble(20142, List.of(small, small, small, bench.tool("iron_wrench"),
                steel("gear_gt", 1), bench.tool("iron_hardhammer"), small, takeActual(bench.player, casing), small),
                Set.of(4, 6));
            require(count(bench.player, casing) == 0, "the real steel casing was left behind");
            machine[0] = bench.place(6, paid);
        }).thenIdle(2);
        bench.job(sequence, () -> machine[0], host -> host.facing().getOpposite(), StarterEnergyTypes.KINETIC_ROTATION,
            0, List.of(bronze("plate", 1)), 16, bronze("foil", 4), 128, "forming/handlers_311/bronze");
        sequence.thenExecute(() -> System.out.println("B02_STEEL_HEAVY_STOCK cluster=20142 ingots=24 plates=6 rods=4 result=PASS")).thenSucceed();
    }

    private static void appendSteelStock(Bench bench, GameTestSequence sequence, int batches,
            int mode, String thickness, int weldLine, int rollLine) {
        var profile = RuleMaterialProfiles.require(MaterialId.gt6Modern("steel"));
        require(!profile.hasProperty("FURNACE") && !profile.hasProperty("SOFT"), "expected hard steel source branch");
        var ingot = steel("ingot_" + thickness, 1);
        var plate = steel("plate_" + thickness, 1);
        int weldTicks = Math.toIntExact(RecipeRuleArithmetic.prefixDuration(
            RuleMaterialProfiles.formAmount("ingot").times(mode),
            RuleMaterialProfiles.formAmount("ingot_" + thickness), 64, profile));
        int rollTicks = Math.toIntExact(256L * mode * (profile.toolQuality() + 1L));
        for (int batch = 0; batch < batches; batch++) {
            bench.job(sequence, () -> bench.welder, host -> Direction.UP, StarterEnergyTypes.LIGHT, mode,
                List.of(steel("ingot", mode)), weldTicks, ingot, RATE, "forming/handlers_" + weldLine + "/steel");
            bench.job(sequence, () -> bench.roller, host -> host.facing().getOpposite(),
                StarterEnergyTypes.KINETIC_ROTATION, 0, List.of(ingot), rollTicks, plate,
                RATE, "forming/handlers_" + rollLine + "/steel");
        }
    }

    private static void appendStock(Bench bench, GameTestSequence sequence, int batches, int mode,
            int ticks, ItemStack ingot, ItemStack plate) {
        for (int batch = 0; batch < batches; batch++) {
            bench.job(sequence, () -> bench.welder, host -> Direction.UP, StarterEnergyTypes.LIGHT, mode,
                List.of(bronze("ingot", mode)), ticks, ingot);
            bench.job(sequence, () -> bench.roller, host -> host.facing().getOpposite(),
                StarterEnergyTypes.KINETIC_ROTATION, 0, List.of(ingot), ticks, plate);
        }
    }

    private static final class Bench {
        private final GameTestHelper helper;
        private final ServerPlayer player;
        private final BlockPos table;
        private final MachineBlockEntity welder;
        private final MachineBlockEntity roller;
        private ItemStack tag;

        Bench(GameTestHelper helper, int initialMode) {
            this.helper = helper;
            player = B02CraftingResultSelectionGameTests.realPlayer(helper);
            player.setGameMode(GameType.SURVIVAL);
            table = helper.absolutePos(new BlockPos(1, 1, 1));
            helper.getLevel().setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
            welder = place(2, item("machine/basic_processing/20331"));
            roller = place(4, item("machine/basic_processing/20111"));
            // The already configured physical tag is a fixture; actual selection is only via the menu slot.
            tag = item("selector_tag");
            tag.set(Gt6DataComponents.SELECTOR_CONFIGURATION.get(), initialMode);
        }

        void seed(ItemStack... materials) {
            for (ItemStack material : materials) {
                require(player.getInventory().add(material), "input fixture did not fit player inventory");
            }
        }

        void job(GameTestSequence sequence, Supplier<MachineBlockEntity> machine, Function<MachineBlockEntity, Direction> face,
                EnergyTypeId energy, int selector, List<ItemStack> inputs, int ticks, ItemStack expected) {
            job(sequence, machine, face, energy, selector, inputs, ticks, expected, RATE, null);
        }

        void job(GameTestSequence sequence, Supplier<MachineBlockEntity> machine, Function<MachineBlockEntity, Direction> face,
                EnergyTypeId energy, int selector, List<ItemStack> inputs, int ticks, ItemStack expected,
                int packetUnits, String recipePath) {
            long totalUnits = Math.multiplyExact((long) ticks, RATE);
            require(totalUnits % packetUnits == 0, "source duration not aligned with legal packet size");
            int requiredPackets = Math.toIntExact(totalUnits / packetUnits);
            var menu = new BasicProcessingMenu[1];
            var port = new Gt6EnergyHandler[1];
            var observedTag = new ItemStack[1];
            int[] packets = {0};
            int[] priorCount = {0};
            sequence.thenExecute(() -> {
                var host = machine.get();
                require(host != null, "paid machine missing");
                use(player, host.getBlockPos());
                require(player.containerMenu instanceof BasicProcessingMenu, "actual survival machine menu did not open");
                menu[0] = (BasicProcessingMenu) player.containerMenu;
                require(menu[0].getSlot(OUTPUT).getItem().isEmpty(), "worker had a fixture output");
                if (selector != 0) {
                    observedTag[0] = tag.copy();
                    require(!tag.isEmpty() && tag.get(Gt6DataComponents.SELECTOR_CONFIGURATION.get()) == selector,
                        "incorrect physical tag fixture");
                    insert(menu[0], SELECTOR, tag);
                    tag = ItemStack.EMPTY;
                    require(menu[0].recipeSelector() == selector, "machine did not read actual tag on menu insertion");
                } else {
                    require(menu[0].recipeSelector() == 0, "expected the default selector");
                }
                for (int i = 0; i < inputs.size(); i++) {
                    insert(menu[0], i, takeActual(player, inputs.get(i)));
                }
                port[0] = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                    host.getBlockPos(), face.apply(host));
                require(port[0] != null && port[0].energyType().equals(energy), "unexpected physical energy entry");
                priorCount[0] = count(player, expected);
            });
            if (recipePath != null) sequence.thenWaitUntil(() -> {
                var state = machine.get().basicProcessing().state();
                require(state.selectedRecipeId().isPresent(), "waiting for loaded source plan");
                require(state.selectedRecipeId().orElseThrow().equals(RecipeId.gt6Modern(recipePath))
                    && state.durationTicks() == ticks && state.energyUnitsPerTick() == RATE && state.batchCount() == 1,
                    "loaded recipe did not match pinned source duration/rate: " + state);
            });
            sequence.thenWaitUntil(() -> {
                if (packets[0] == requiredPackets) return;
                if (packetUnits > RATE && machine.get().basicProcessing().energyBuffer().storedUnits() >= RATE)
                    require(false, "waiting for buffered energy to be used");
                var paid = port[0].receive(new EnergyPacket(energy, packetUnits, 1), false);
                require(paid.acceptedPackets() == 1 && !paid.overcharged(), "valid packet rejected");
                packets[0]++;
                require(packets[0] == requiredPackets, "waiting for every paid packet");
            }).thenWaitUntil(() -> require(ItemStack.matches(expected, menu[0].getSlot(OUTPUT).getItem()),
                "awaiting real output " + expected)).thenExecute(() -> {
                    for (int i = 0; i < inputs.size(); i++)
                        require(menu[0].getSlot(i).getItem().isEmpty(), "input remained after exact payment");
                    require(machine.get().basicProcessing().energyBuffer().storedUnits() == 0, "unpaid energy remained");
                    require(!menu[0].quickMoveStack(player, OUTPUT).isEmpty()
                        && menu[0].quickMoveStack(player, OUTPUT).isEmpty()
                        && count(player, expected) == priorCount[0] + expected.getCount(),
                        "exact real output was not paid once into the player inventory");
                    if (selector != 0) {
                        require(ItemStack.matches(observedTag[0], menu[0].getSlot(SELECTOR).getItem()),
                            "selector tag changed in the paid operation");
                        menu[0].clicked(SELECTOR, 0, ClickType.PICKUP, player);
                        tag = menu[0].getCarried();
                        require(ItemStack.matches(observedTag[0], tag), "could not retrieve the same physical tag");
                        menu[0].setCarried(ItemStack.EMPTY);
                        require(menu[0].recipeSelector() == 0, "recovered tag still selected its recipe");
                    }
                    if (recipePath != null) System.out.println("B02_STEEL_STOCK_JOB recipe=" + recipePath
                        + " ticks=" + ticks + " energy=" + totalUnits + " output=" + expected + " result=PASS");
                    player.closeContainer();
                });
        }

        ItemStack assemble(int id, List<ItemStack> inputs, Set<Integer> toolSlots) {
            use(player, table);
            require(player.containerMenu instanceof CraftingMenu, "real crafting menu missing");
            var menu = (CraftingMenu) player.containerMenu;
            for (int i = 0; i < inputs.size(); i++) {
                require(!inputs.get(i).isEmpty(), "no paid or supplied part in slot " + (i + 1));
                menu.getSlot(i + 1).set(inputs.get(i).copy());
            }
            var expected = item("machine/basic_processing/" + id);
            require(ItemStack.matches(expected, menu.getSlot(0).getItem()), "working paid source recipe not previewed");
            menu.clicked(0, 0, ClickType.PICKUP, player);
            var paid = menu.getCarried();
            require(ItemStack.matches(expected, paid), "paid source recipe did not produce the machine");
            for (int i = 1; i <= inputs.size(); i++) {
                var remaining = menu.getSlot(i).getItem();
                if (toolSlots.contains(i)) {
                    require(wear(remaining) > wear(inputs.get(i - 1)), "tool must pay wear");
                } else {
                    require(remaining.isEmpty(), "paid component remained in slot " + i);
                }
            }
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "paid parts replayed a second assembly");
            player.closeContainer();
            return paid;
        }

        MachineBlockEntity place(int x, ItemStack stack) {
            var pos = helper.absolutePos(new BlockPos(x, 1, 3));
            var level = helper.getLevel();
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            player.setPos(pos.getCenter().add(0, 0, 2));
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            require(stack.getItem() instanceof BlockItem block
                && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit(pos.below()))).consumesAction()
                && player.getMainHandItem().isEmpty() && level.getBlockEntity(pos) instanceof MachineBlockEntity,
                "actual machine placement failed or did not consume its item");
            return (MachineBlockEntity) level.getBlockEntity(pos);
        }

        private void insert(BasicProcessingMenu menu, int slot, ItemStack actual) {
            var expected = actual.copy();
            menu.setCarried(actual);
            menu.clicked(slot, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty() && ItemStack.matches(expected, menu.getSlot(slot).getItem()),
                "actual paid input was refused at slot " + slot);
        }

        ItemStack tool(String id) {
            var level = helper.getLevel();
            return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + id))
                .orElseThrow().value().getResultItem(level.registryAccess()).copy();
        }
    }

    private static ItemStack takeActual(ServerPlayer player, ItemStack expected) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var candidate = inventory.getItem(i);
            if (ItemStack.isSameItemSameComponents(expected, candidate) && candidate.getCount() >= expected.getCount())
                return inventory.removeItem(i, expected.getCount());
        }
        throw new GameTestAssertException("actual input or paid predecessor is not in player inventory: " + expected);
    }

    private static int count(ServerPlayer player, ItemStack type) {
        var inventory = player.getInventory();
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, type)) total += stack.getCount();
        }
        return total;
    }

    private static ItemStack bronze(String form, int amount) {
        return MaterialFormStacks.create(MaterialId.gt6Modern("bronze"), form, amount);
    }

    private static ItemStack steel(String form, int amount) {
        return MaterialFormStacks.create(MaterialId.gt6Modern("steel"), form, amount);
    }

    private static ItemStack item(String path) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path)));
        require(!stack.isEmpty(), "unregistered " + path);
        return stack;
    }

    private static long wear(ItemStack stack) {
        return ToolItemStateAdapter.read(stack).orElseThrow().damage();
    }

    private static BlockHitResult hit(BlockPos pos) {
        return new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false);
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit(pos));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
