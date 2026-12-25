// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

/** Shared source-paid finishing/washing witness; legal assembly stock and external energy are fixtures. */
final class B02FinishingWashAcquisitionGameTestSupport {
    record Tier(String material, String label, String logLabel, int offset, int packet, String pipeForm, int pipeId) {}
    static final Tier BRONZE = new Tier("bronze", "Bronze", "BRONZE", 0, 32, "pipe_small", 26161);
    static final Tier STEEL = new Tier("steel", "Steel", "STEEL", 1, 128, "pipe_medium", 26162);
    static final Tier TITANIUM = new Tier("titanium", "Titanium", "TITANIUM", 2, 512, "pipe_large", 26163);
    record Shape(int bronzeId, String grid) {
        int id(Tier tier) { return bronzeId + tier.offset(); }
    }
    record Payment(String status, ItemStack machine) {}
    static final Shape CENTRIFUGE = new Shape(20081, "Gw SM Gh ");
    static final Shape SLUICE = new Shape(20291, "PPPRGRGMG");
    static final Shape SANDER = new Shape(20511, "SGSXXXwMh");
    static final Shape PRESSURE_WASHER = new Shape(20551, "RPGwMG   ");
    static final List<Shape> SHAPES = List.of(CENTRIFUGE, SLUICE, SANDER, PRESSURE_WASHER);

    static void sourceAssemblyBaseline(GameTestHelper helper, Tier lower, Tier target) {
        var player = workbenchPlayer(helper);
        var menu = (CraftingMenu) player.containerMenu;
        var missing = new ArrayList<String>();
        for (var shape : SHAPES) {
            String control = probe(helper, player, menu, shape, lower, target).status();
            require(control.equals("PASS"), "paid " + lower.label() + " control failed " + shape.id(lower) + ": " + control);
            rejectWrongPart(helper, player, menu, shape, target, 'M',
                component(helper, shape, 'M', lower));
            if (shape == PRESSURE_WASHER)
                rejectWrongPart(helper, player, menu, shape, target, 'P', component(helper, shape, 'P', lower));
            if (shape == SANDER)
                rejectWrongPart(helper, player, menu, shape, target, 'X', new ItemStack(Items.SAND));
            String result = probe(helper, player, menu, shape, target, target).status();
            if (!result.equals("PASS")) missing.add(shape.id(target) + ":" + result);
        }
        player.closeContainer();
        require(missing.isEmpty(), "legal " + target.label() + " source workbench route absent or conflicting with paid "
            + lower.label() + " controls: " + missing);
        helper.succeed();
    }

    static Payment probe(GameTestHelper helper, ServerPlayer player, CraftingMenu menu, Shape shape, Tier tier, Tier target) {
        String material = tier.material();
        int id = shape.id(tier);
        require(shape.grid().length() == 9, "incorrect source grid width");
        var before = new ArrayList<ItemStack>();
        for (int i = 0; i < 9; i++) {
            char c = shape.grid().charAt(i);
            var stack = component(helper, shape, c, tier);
            require(c == ' ' || !stack.isEmpty(), "missing legal fixture " + id + " slot " + i);
            before.add(stack.copy());
            menu.getSlot(i + 1).set(stack);
        }
        var expected = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id));
        require(expected != Items.AIR, "machine not registered " + id);
        var preview = menu.getSlot(0).getItem();
        for (int i = 0; i < 9; i++)
            require(ItemStack.matches(before.get(i), menu.getSlot(i + 1).getItem()), "preview debited input " + id + " slot " + i);
        String status;
        ItemStack paid = ItemStack.EMPTY;
        if (preview.isEmpty()) {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "empty preview produced a result " + id);
            for (int i = 0; i < 9; i++)
                require(ItemStack.matches(before.get(i), menu.getSlot(i + 1).getItem()), "absent preview debited input " + id + " slot " + i);
            status = "ABSENT_NO_DEBIT";
        } else if (!preview.is(expected)) {
            status = "OTHER_PREVIEW:" + BuiltInRegistries.ITEM.getKey(preview.getItem());
        } else {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().is(expected) && menu.getCarried().getCount() == 1, "wrong paid result " + id);
            paid = menu.getCarried().copy();
            menu.setCarried(ItemStack.EMPTY);
            for (int i = 0; i < 9; i++) {
                char c = shape.grid().charAt(i);
                var remaining = menu.getSlot(i + 1).getItem();
                if (c == 'w' || c == 'h') {
                    var old = ToolItemStateAdapter.read(before.get(i)).orElseThrow();
                    var now = ToolItemStateAdapter.read(remaining).orElseThrow();
                    require(remaining.is(before.get(i).getItem()) && remaining.getCount() == 1
                        && now.equals(old.use(c == 'w' ? 800 : 400, true).orElseThrow()), "wrong tool wear " + id + " slot " + i);
                } else require(remaining.isEmpty(), "unpaid component " + id + " slot " + i);
            }
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "repeat TAKE produced another machine " + id);
            status = "PASS";
        }
        for (int i = 0; i < 9; i++) menu.getSlot(i + 1).set(ItemStack.EMPTY);
        System.out.println("B02_" + target.logLabel() + "_FINISHING_WASH_BASELINE id=" + id + " material=" + material + " result=" + status);
        return new Payment(status, paid);
    }

    static void rejectWrongPart(GameTestHelper helper, ServerPlayer player, CraftingMenu menu,
            Shape shape, Tier target, char symbol, ItemStack wrong) {
        int changed = shape.grid().indexOf(symbol);
        require(changed >= 0 && !wrong.isEmpty(), "missing wrong-part fixture");
        var before = new ArrayList<ItemStack>();
        for (int i = 0; i < 9; i++) {
            var stack = i == changed ? wrong.copy() : component(helper, shape, shape.grid().charAt(i), target);
            before.add(stack.copy());
            menu.getSlot(i + 1).set(stack);
        }
        require(menu.getSlot(0).getItem().isEmpty(), "wrong part previewed machine " + shape.id(target));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "wrong material produced machine");
        for (int i = 0; i < 9; i++) {
            require(ItemStack.matches(before.get(i), menu.getSlot(i + 1).getItem()), "wrong grid debited slot " + i);
            menu.getSlot(i + 1).set(ItemStack.EMPTY);
        }
        System.out.println("B02_" + target.logLabel() + "_FINISHING_WASH_REJECT id=" + shape.id(target)
            + " symbol=" + symbol + " noPreviewNoDebit=true");
    }

    static void paidSluiceFeedsPaidCentrifuge(GameTestHelper helper, Tier target) {
        var player = workbenchPlayer(helper);
        var crafting = (CraftingMenu) player.containerMenu;
        var sluice = acquire(helper, player, crafting, SLUICE, target);
        var centrifuge = acquire(helper, player, crafting, CENTRIFUGE, target);
        player.closeContainer();
        var washHost = place(helper, player, new BlockPos(2, 1, 3), sluice);
        var spinHost = place(helper, player, new BlockPos(5, 1, 3), centrifuge);
        helper.startSequence().thenIdle(2).thenExecute(() ->
            runPaid(helper, player, washHost, SLUICE, target, "sluice", item("copper_crushed", 1), 901,
                item("copper_crushed_purified", 1), ItemStack.EMPTY, false, true, purified ->
                    runPaid(helper, player, spinHost, CENTRIFUGE, target, "centrifuge", purified, 0,
                        item("copper_crushed_centrifuged_tiny", 9), ItemStack.EMPTY, false, false,
                        refined -> finish(helper, player, refined))));
    }

    static void paidSanderSharpensCopper(GameTestHelper helper, Tier target) {
        var player = workbenchPlayer(helper);
        var paid = acquire(helper, player, (CraftingMenu) player.containerMenu, SANDER, target);
        player.closeContainer();
        var host = place(helper, player, new BlockPos(3, 1, 3), paid);
        helper.startSequence().thenIdle(2).thenExecute(() ->
            runPaid(helper, player, host, SANDER, target, "sharpening", form("copper", "ingot", 1), 0,
                form("copper", "stick", 1), form("copper", "dust_small", 2), true, false,
                result -> finish(helper, player, result)));
    }

    static void paidPressureWasherDebarksCherry(GameTestHelper helper, Tier target) {
        var player = workbenchPlayer(helper);
        var paid = acquire(helper, player, (CraftingMenu) player.containerMenu, PRESSURE_WASHER, target);
        player.closeContainer();
        var host = place(helper, player, new BlockPos(3, 1, 3), paid);
        var beam = item("beam_2", 1);
        beam.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of("variant", "3")));
        helper.startSequence().thenIdle(2).thenExecute(() ->
            runPaid(helper, player, host, PRESSURE_WASHER, target, "pressure_washer", new ItemStack(Items.CHERRY_LOG), 201,
                beam, form("bark", "dust", 1), false, false, result -> finish(helper, player, result)));
    }

    static ServerPlayer workbenchPlayer(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        use(player, table);
        require(player.containerMenu instanceof CraftingMenu, "actual survival workbench did not open");
        return player;
    }

    private static ItemStack acquire(GameTestHelper helper, ServerPlayer player, CraftingMenu menu, Shape shape, Tier target) {
        var paid = probe(helper, player, menu, shape, target, target);
        require(paid.status().equals("PASS"), target.material() + " source assembly did not pay " + shape.id(target));
        return paid.machine();
    }

    private static MachineBlockEntity place(GameTestHelper helper, ServerPlayer player, BlockPos rel, ItemStack paid) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(rel);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(paid.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "placement did not spend exact acquired machine");
        return MachineBlockEntities.machine(helper, rel);
    }

    private static void runPaid(GameTestHelper helper, ServerPlayer player, MachineBlockEntity host, Shape shape, Tier tier,
            String map, ItemStack input, int water, ItemStack primary, ItemStack secondary, boolean optionalSecondary,
            boolean sluiceDrain, Consumer<ItemStack> next) {
        var level = helper.getLevel();
        var pos = host.getBlockPos();
        var reg = level.registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        int id = shape.id(tier);
        int maximumPacket = tier.packet() * 2;
        var fluids = water == 0 ? List.<FluidVolume>of() : List.of(new FluidVolume(StarterFluids.WATER, water - 1));
        var recipe = UniversalProcessingRecipeManager.instance().index(reg)
            .findMachineDriven(RecipeMapId.gt6Modern(map), 0, List.of(adapter.toRecipeInput(input, reg).orElseThrow()),
                fluids, maximumPacket).orElseThrow(() -> new GameTestAssertException("missing source " + map + " route")).recipe();
        if (optionalSecondary) require(recipe.outputChances().equals(List.of(10000, 7500)), "source chance contract changed");
        if (shape == PRESSURE_WASHER) require(recipe.outputChances().equals(List.of(10000, 10000)), "source guaranteed debarking changed");
        long duration = recipe.durationTicks(), rate = recipe.energy().unitsPerTick(), total = Math.multiplyExact(duration, rate);
        require(duration > 0 && rate > 0 && rate <= maximumPacket, "unexpected source work");
        player.setPos(pos.getCenter().add(2, 0, 0));
        use(player, pos);
        require(player.containerMenu instanceof BasicProcessingMenu, "real machine menu did not open");
        var menu = (BasicProcessingMenu) player.containerMenu;
        menu.setCarried(input.copy());
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty() && ItemStack.matches(input, menu.getSlot(0).getItem()), "source input rejected");
        if (water != 0) {
            var fill = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
            require(fill != null && fill.fill(new FluidStack(Fluids.WATER, water), FluidAction.EXECUTE) == water,
                "source water inlet refused");
        }
        var runtime = host.basicProcessing();
        var side = shape == CENTRIFUGE ? Direction.DOWN : shape == SANDER ? Direction.UP : host.facing().getOpposite();
        var energy = StarterEnergyTypes.KINETIC_ROTATION;
        var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
        require(port != null && port.energyType().equals(energy)
            && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side.getOpposite()) == null
            && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, host.facing()) == null,
            "wrong source energy side");
        require(runtime.config().minimumInputUnits() == tier.packet() / 2 && runtime.config().recommendedInputUnits() == tier.packet()
            && runtime.config().maximumInputUnits() == maximumPacket, tier.label() + " source packet contract");
        long[] paid = {0};
        helper.startSequence().thenWaitUntil(() -> {
            var state = runtime.state();
            require(state.phase() == ProcessingPhase.PROCESSING, "no actual source processing plan");
            require(state.batchCount() == 1 && state.durationTicks() == duration && state.energyUnitsPerTick() == rate
                && state.selectedRecipeId().orElseThrow().equals(recipe.id()), "wrong actual source plan " + state);
        }).thenWaitUntil(() -> {
            if (ItemStack.matches(primary, menu.getSlot(12).getItem())) return;
            if (paid[0] < total && runtime.energyBuffer().storedUnits() < rate) {
                var result = port.receive(new EnergyPacket(energy, tier.packet(), 1), false);
                require(result.acceptedPackets() == 1 && !result.overcharged(), "legal " + tier.packet() + "-unit RU packet rejected");
                paid[0] += tier.packet();
            }
            require(false, "waiting for actual output " + id);
        }).thenExecute(() -> {
            require(runtime.state().phase() == ProcessingPhase.IDLE && menu.getSlot(0).getItem().isEmpty(),
                "source input/batch not consumed");
            require(paid[0] - runtime.energyBuffer().storedUnits() == total, "actual processing energy not conserved");
            if (water != 0) {
                var tanks = runtime.fluids().inputView();
                int remain = 0;
                for (int i = 0; i < tanks.getTanks(); i++) remain += tanks.getFluidInTank(i).getAmount();
                require(remain == 1, "wrong water debit " + id);
            }
            if (sluiceDrain) {
                var juice = BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:sluicejuice"));
                var drain = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.DOWN);
                require(drain != null, "source bottom sluice drain unavailable");
                var output = drain.drain(1000, FluidAction.EXECUTE);
                require(output.getFluid() == juice && output.getAmount() == 900
                    && drain.drain(1000, FluidAction.EXECUTE).isEmpty(), "wrong or repeated sluice fluid payout");
            }
            if (shape == SLUICE || shape == CENTRIFUGE) {
                var chances = shape == SLUICE ? List.of(10000, 300, 300, 300, 300, 300, 300, 300, 300)
                    : List.of(10000, 1000, 1000, 1000);
                require(recipe.outputChances().equals(chances)
                    && ItemStack.matches(primary, adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(), reg)),
                    "source ore byproduct/primary contract changed " + id);
                var allowed = recipe.itemOutputs().subList(1, recipe.itemOutputs().size()).stream()
                    .map(output -> adapter.toMinecraftOutput(output, reg)).toList();
                var residues = new ArrayList<ItemStack>();
                for (int slot = 13; slot < 24; slot++) {
                    var stack = menu.getSlot(slot).getItem();
                    if (!stack.isEmpty()) residues.add(stack.copy());
                }
                for (var actualResidue : residues) {
                    int maximum = allowed.stream().filter(stack ->
                        ItemStack.isSameItemSameComponents(stack, actualResidue)).mapToInt(ItemStack::getCount).sum();
                    int actualCount = residues.stream().filter(stack ->
                        ItemStack.isSameItemSameComponents(stack, actualResidue)).mapToInt(ItemStack::getCount).sum();
                    require(maximum > 0 && actualCount <= maximum, "unexpected source ore byproduct " + actualResidue);
                }
                var actual = takeOnce(player, menu, 12);
                for (int slot = 13; slot < 24; slot++) {
                    var residue = takeOnce(player, menu, slot);
                    if (!residue.isEmpty()) require(player.getInventory().add(residue), "inventory rejected ore residue");
                }
                System.out.println("B02_" + tier.logLabel() + "_FINISHING_WASH_PROCESS id=" + id + " recipe=" + recipe.id()
                    + " ticks=" + duration + " rate=" + rate + " paid=" + paid[0] + " used=" + total
                    + " fluidDebit=" + (water == 0 ? 0 : water - 1) + " primary=" + actual + " residues=" + residues);
                player.closeContainer();
                next.accept(actual);
                return;
            }
            var actualSecondary = menu.getSlot(13).getItem().copy();
            if (!optionalSecondary) require(ItemStack.matches(secondary, actualSecondary), "wrong secondary output");
            else if (!actualSecondary.isEmpty())
                require(ItemStack.isSameItemSameComponents(secondary, actualSecondary)
                    && actualSecondary.getCount() <= secondary.getCount(), "wrong probabilistic sanding residual");
            for (int i = 14; i < 24; i++) require(menu.getSlot(i).getItem().isEmpty(), "unexpected third output");
            var actual = takeOnce(player, menu, 12);
            var residue = takeOnce(player, menu, 13);
            if (!residue.isEmpty()) require(player.getInventory().add(residue), "inventory rejected residue");
            System.out.println("B02_" + tier.logLabel() + "_FINISHING_WASH_PROCESS id=" + id + " recipe=" + recipe.id()
                + " ticks=" + duration + " rate=" + rate + " paid=" + paid[0] + " used=" + total
                + " fluidDebit=" + (water == 0 ? 0 : water - 1) + " primary=" + actual + " secondary=" + actualSecondary);
            player.closeContainer();
            next.accept(actual);
        });
    }

    private static ItemStack takeOnce(ServerPlayer player, BasicProcessingMenu menu, int slot) {
        var expected = menu.getSlot(slot).getItem().copy();
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        var result = menu.getCarried().copy();
        require(ItemStack.matches(expected, result) && menu.getSlot(slot).getItem().isEmpty(), "wrong paid output");
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "repeat output payout");
        return result;
    }

    private static void finish(GameTestHelper helper, ServerPlayer player, ItemStack actual) {
        require(player.getInventory().add(actual), "inventory refused paid primary output");
        helper.succeed();
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
    }

    private static ItemStack item(String path, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path)), count);
    }

    static ItemStack component(GameTestHelper helper, Shape shape, char symbol, Tier tier) {
        String material = tier.material();
        return switch (symbol) {
            case ' ' -> ItemStack.EMPTY;
            case 'w' -> tool(helper, "iron_wrench");
            case 'h' -> tool(helper, "iron_hardhammer");
            case 'G' -> form(material, shape == PRESSURE_WASHER ? "gear_gt_small" : "gear_gt");
            case 'S' -> form(material, shape == CENTRIFUGE ? "stick_long" : "gear_gt_small");
            case 'M' -> form(material, shape == PRESSURE_WASHER ? "casing_machine" : "casing_machine_double");
            case 'R' -> form(shape == PRESSURE_WASHER ? "stainless_steel" : material, "rotor");
            case 'P' -> shape == PRESSURE_WASHER ? pressureWasherPipe(helper, tier) : form(material, "plate_double");
            case 'X' -> new ItemStack(Items.SANDSTONE);
            default -> throw new IllegalArgumentException("unknown source symbol " + symbol);
        };
    }

    private static ItemStack pressureWasherPipe(GameTestHelper helper, Tier tier) {
        var pipe = new ItemStackRecipeAdapter().toMinecraftOutput(
            CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("stainless_steel"), tier.pipeForm(), 1).orElseThrow(),
            helper.getLevel().registryAccess());
        require(BuiltInRegistries.ITEM.getKey(pipe.getItem()).equals(ResourceLocation.parse("gt6modern:transport/fluid_pipe/" + tier.pipeId())),
            "wrong source stainless pipe " + tier.label());
        return pipe;
    }

    private static ItemStack form(String material, String form) {
        return form(material, form, 1);
    }

    private static ItemStack form(String material, String form, int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, count);
    }

    private static ItemStack tool(GameTestHelper helper, String name) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
