// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.machine.BasicProcessingConfig;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalRecipeMatch;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Supplied refined inputs are explicit: this is manufacturing, not fresh-world survival closure. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02AdvancedManufacturingGameTests {
    static final String TEMPLATE = B02ToolManufacturingGameTests.TEMPLATE;
    private static final String ARENA_TEMPLATE = "b02_advanced_manufacturing_arena";

    // Pinned source critical path32704ticks (TS block2880 + rolling11520 + casing17920 + advanced384).
    @GameTest(template = ARENA_TEMPLATE, timeoutTicks = 40000, manualOnly = true)
    public void suppliedInputsManufactureAllAdvancedDependencies(GameTestHelper helper) {
        new Factory(helper, true).next(factory -> {
            check(factory.count(tech(30502)) == 2, "two real ruby processors");
            check(factory.count(tech(30306)) == 2, "two remaining controller circuits");
            check(factory.count(tech(12045)) == 1, "real conveyor");
            check(factory.count(factory.material("tungstensteel", "tool_head_drill", 1)) == 19, "nineteen paid drill tips");
            check(factory.count(item("gt6modern:machine/multiblock_part/18026")) == 35, "thirty-five welded walls");
            helper.succeed();
        });
    }

    static void manufacture(GameTestHelper helper, Consumer<Factory> done) {
        Factory factory = new Factory(helper, false);
        factory.next(done);
    }

    static final class Factory {
        final GameTestHelper helper;
        final List<ItemStack> stock = new ArrayList<>();
        final List<Job> jobs = new ArrayList<>();
        final Set<ChunkPos> forced = new HashSet<>();
        final boolean reservedArena;
        final B02ToolManufacturingGameTests.Fixture table;
        final ItemStack hammer = tool("hardhammer"), cutter = tool("wirecutter"), screwdriver = tool("screwdriver");
        int stage;

        Factory(GameTestHelper helper, boolean reservedArena) {
            this.helper = helper;
            this.reservedArena = reservedArena;
            var player = GameTestPlayers.create(helper);
            player.setGameMode(GameType.SURVIVAL);
            table = B02ToolManufacturingGameTests.table(helper, player);
        }

        // Explicit DAG, not an acquisition solver. Only take() supplies manufactured intermediates.
        void next(Consumer<Factory> done) {
            jobs.clear();
            com.mojang.logging.LogUtils.getLogger().info("B02_MANUFACTURING_STAGE stage={} gameTime={}", stage, helper.getLevel().getGameTime());
            switch (stage++) {
                case 0 -> {
                    for (int i = 0; i < 20; i++) {
                        job("press", 0, tech(30000), List.of(material("plastic", "plate", 1), material("quartzite", "dust", 1)));
                        job("laser_engraver", 0, tech(30005), List.of(material("platinum", "foil", 4), material("ruby", "lens", 1)));
                    }
                    for (int i = 0; i < 72; i++) job("press", 0, tech(30106), List.of(
                        material("platinum", "wire_fine", 1), material("signalum", "wire_fine", 1), material("redstone_alloy", "plate_gem_tiny", 1)));
                    for (int i = 0; i < 2; i++) job("laser_engraver", 0, tech(30402), List.of(material("ruby", "plate_gem", 1), material("emerald", "lens", 1)));
                }
                case 1 -> { for (int i = 0; i < 20; i++) job("press", 0, tech(30006), List.of(take(tech(30000), 1), take(tech(30005), 1))); }
                case 2 -> { for (int i = 0; i < 18; i++) job("press", 0, tech(30206), List.of(take(tech(30006), 1), take(tech(30106), 4))); }
                case 3 -> { for (int i = 0; i < 18; i++) job("bath", 0, tech(30306), List.of(take(tech(30206), 1)), fluid("molten.solderingalloy", 72)); }
                case 4 -> {
                    for (int i = 0; i < 8; i++) {
                        var grid = List.of(take(tech(30306), 1), conductor(28366), material("silver", "plate", 1),
                            conductor(28366), new ItemStack(Items.GLASS), cutter, material("silver", "plate", 1),
                            material("stainless_steel", "screw", 1), screwdriver);
                        add(craft("b02/advanced/empty_gas_laser", grid, tech(11000)));
                    }
                    for (int i = 0; i < 8; i++) job("canner", 0, tech(11006), List.of(take(tech(11000), 1)), fluid("heliumneon", 1000));
                }
                case 5 -> {
                    for (int i = 0; i < 2; i++) {
                        add(craft("b02/advanced/crystal_processor_socket", List.of(take(tech(30306), 1), take(tech(11006), 1), take(tech(30306), 1),
                            take(tech(11006), 1), take(tech(30006), 1), take(tech(11006), 1), take(tech(30306), 1), take(tech(11006), 1), take(tech(30306), 1)), tech(30500)));
                        job("press", 0, tech(30502), List.of(take(tech(30500), 1), take(tech(30402), 1)));
                        add(craft("b02/advanced/tier5_motor", List.of(conductor(29266), material("annealed_copper", "wire_gt05", 1), material("titanium", "stick", 1),
                            material("annealed_copper", "wire_gt05", 1), material("neodymium_magnetic", "stick", 1), material("annealed_copper", "wire_gt05", 1),
                            material("titanium", "plate_curved", 1), material("annealed_copper", "wire_gt05", 1), conductor(29266)), tech(12005)));
                    }
                    add(craft("b04/conveyor_cover/12045", List.of(material("rubber", "plate", 1), material("rubber", "plate", 1), material("rubber", "plate", 1),
                        take(tech(12005), 1), conductor(29266), take(tech(12005), 1), material("rubber", "plate", 1), material("rubber", "plate", 1), material("rubber", "plate", 1)), tech(12045)));
                    for (int i = 0; i < 19; i++) {
                        // Tungstensteel has no physical gem plate: the retained second JSON is source-ineligible.
                        boolean gem = false;
                        String form = gem ? "plate_gem" : "plate";
                        add(craft("b02/advanced/tungstensteel_drill_tip_" + (gem ? "gem_plate" : "plate"), List.of(
                            material("tungstensteel", form, 1), material("steel", "plate_curved", 1), material("tungstensteel", form, 1),
                            material("tungstensteel", form, 1), material("steel", "plate_curved", 1), material("tungstensteel", form, 1),
                            material("steel", "plate_curved", 1), hammer, material("steel", "plate_curved", 1)), material("tungstensteel", "tool_head_drill", 1)));
                    }
                    for (int i = 0; i < 146; i++) job("welder", 9, material("titanium", "block_solid", 1), List.of(material("titanium", "ingot", 9)));
                    for (int i = 0; i < 54; i++) job("welder", 9, material("tungstensteel", "block_solid", 1), List.of(material("tungstensteel", "ingot", 9)));
                    for (int i = 0; i < 20; i++) job("extruder", 0, material("tungstensteel", "gear_gt", 1), List.of(material("tungstensteel", "ingot", 4), tech(10023)));
                }
                case 6 -> {
                    for (int i = 0; i < 146; i++) job("rolling_mill", 0, material("titanium", "plate_dense", 1), List.of(take(material("titanium", "block_solid", 1), 1)));
                    for (int i = 0; i < 54; i++) job("rolling_mill", 0, material("tungstensteel", "plate_dense", 1), List.of(take(material("tungstensteel", "block_solid", 1), 1)));
                }
                case 7 -> {
                    job("welder", 0, material("titanium", "casing_machine_dense", 1), List.of(take(material("titanium", "plate_dense", 1), 6), material("titanium", "stick_long", 2)));
                    for (int i = 0; i < 9; i++) job("welder", 0, material("tungstensteel", "casing_machine_dense", 1), List.of(take(material("tungstensteel", "plate_dense", 1), 6), material("tungstensteel", "stick_long", 2)));
                    for (int i = 0; i < 35; i++) job("welder", 10, item("gt6modern:machine/multiblock_part/18026"), List.of(take(material("titanium", "plate_dense", 1), 4)));
                }
                default -> { done.accept(this); return; }
            }
            poll(done);
        }

        void poll(Consumer<Factory> done) {
            boolean complete = true;
            for (Job job : jobs) complete &= job.poll();
            if (complete) {
                helper.runAfterDelay(1, () -> next(done));
            } else helper.runAfterDelay(1, () -> poll(done));
        }

        void job(String map, int selector, ItemStack expected, List<ItemStack> inputs, FluidVolume... fluids) {
            var nativeInputs = inputs.stream().map(stack -> new ItemStackRecipeAdapter().toRecipeInput(stack, helper.getLevel().registryAccess()).orElseThrow()).toList();
            UniversalRecipeMatch match = UniversalProcessingRecipeManager.instance().index(helper.getLevel().registryAccess())
                .findMachineDriven(RecipeMapId.gt6Modern(map), selector, nativeInputs, List.of(fluids), Long.MAX_VALUE)
                .orElseThrow(() -> new GameTestAssertException("No published " + map + " recipe for " + inputs));
            var actual = new ItemStackRecipeAdapter().toMinecraftOutput(match.recipe().itemOutputs().getFirst(), helper.getLevel().registryAccess());
            check(ItemStack.matches(actual, expected), "published recipe output differs: " + match.recipe().id() + " " + actual + " != " + expected);
            var entry = MachineCatalog.loadDefault().ofFamily(MachineFamily.BASIC_PROCESSING).stream().filter(row -> {
                var config = BasicProcessingConfig.fromCatalog(row);
                long rate = match.recipe().energy().unitsPerTick();
                return config.recipeMapId().equals(match.recipe().recipeMapId()) && config.efficiencyBasisPoints() == 10000
                    && (rate == 0 || config.minimumInputUnits() <= rate && config.maximumInputUnits() >= rate);
            }).findFirst().orElseThrow(() -> new GameTestAssertException("No source machine for " + match.recipe().id()));
            BlockPos pos = helper.absolutePos(new BlockPos(16 + (jobs.size() % 16) * 2, 1, 16 + (jobs.size() / 16) * 2));
            if (reservedArena) {
                check(helper.getBounds().contains(Vec3.atCenterOf(pos)),
                    "manufacturing stage " + (stage - 1) + " falls outside its test arena at " + pos);
            } else {
                // External callers retain their original supplied-test fixture and chunk lifetime.
                ChunkPos chunk = new ChunkPos(pos);
                if (forced.add(chunk)) helper.getLevel().setChunkForced(chunk.x, chunk.z, true);
            }
            helper.getLevel().setBlockAndUpdate(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get().defaultBlockState());
            jobs.add(new Job(pos, match, expected, inputs, List.of(fluids)));
        }

        final class Job {
            final BlockPos pos;
            final UniversalRecipeMatch match;
            final ItemStack expected;
            final List<ItemStack> inputs;
            final List<FluidVolume> fluids;
            boolean inserted, complete;
            long energyOffered;
            Job(BlockPos pos, UniversalRecipeMatch match, ItemStack expected, List<ItemStack> inputs, List<FluidVolume> fluids) {
                this.pos = pos; this.match = match; this.expected = expected; this.inputs = inputs; this.fluids = fluids;
            }
            boolean poll() {
                if (complete) return true;
                if (!(helper.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity machine)) {
                    throw new GameTestAssertException("Missing machine for manufacturing stage " + (stage - 1)
                        + " at " + pos + " for " + match.recipe().id());
                }
                var runtime = machine.basicProcessing();
                // Wait for the real ticker to bind published input-admission rules.
                if (machine.observedServerTicks() == 0) return false;
                if (!inserted) {
                    runtime.setRecipeSelector(match.recipe().selector());
                    var handler = machine.itemHandler(Direction.UP);
                    for (int slot = 0; slot < inputs.size(); slot++) check(handler.insertItem(slot, inputs.get(slot), false).isEmpty(), "machine rejected physical input " + match.recipe().id());
                    for (FluidVolume volume : fluids) {
                        var tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
                        check(tank != null && tank.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(volume.fluidId().toString())), Math.toIntExact(volume.amountMb())), IFluidHandler.FluidAction.EXECUTE) == volume.amountMb(), "machine rejected exact fluid");
                    }
                    inserted = true;
                }
                long total = match.recipe().durationTicks() * match.recipe().energy().unitsPerTick();
                if (energyOffered < total) {
                    for (Direction side : Direction.values()) {
                        var energy = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
                        if (energy == null) continue;
                        // HU counts heat units, not nominal packet size (source sizeIrrelevant family).
                        long packetSize = runtime.energyBuffer().family().sizeIrrelevant() ? 1 : match.recipe().energy().unitsPerTick();
                        var received = energy.receive(new EnergyPacket(energy.energyType(), packetSize, (total - energyOffered) / packetSize), false);
                        check(!received.overcharged(), "source-sized packet overcharged machine");
                        energyOffered += received.acceptedPackets() * packetSize;
                        break;
                    }
                }
                var output = machine.itemHandler(Direction.DOWN);
                ItemStack result = output.getStackInSlot(0);
                if (result.isEmpty()) return false;
                check(ItemStack.matches(result, expected), "actual ticker output differs for " + match.recipe().id());
                check(energyOffered == total && runtime.energyBuffer().storedUnits() == 0, "energy not conserved for " + match.recipe().id());
                for (int slot = 0; slot < inputs.size(); slot++) {
                    int index = slot;
                    long consumed = match.itemAllocations().stream().filter(a -> a.slotIndex() == index).mapToLong(a -> a.consumedCount()).sum();
                    ItemStack remaining = runtime.inventory().getStackInSlot(slot);
                    check(remaining.getCount() == inputs.get(slot).getCount() - consumed, "input/catalyst conservation " + match.recipe().id());
                }
                for (int tank = 0; tank < runtime.fluids().inputView().getTanks(); tank++) check(runtime.fluids().inputView().getFluidInTank(tank).isEmpty(), "fluid remainder");
                // Retire this supplied fixture immediately: completed hardware must not keep
                // scanning the full published recipe set while longer sibling jobs run.
                add(output.extractItem(0, expected.getCount(), false));
                helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                complete = true;
                return true;
            }
        }

        ItemStack craft(String path, List<ItemStack> grid, ItemStack expected) {
            var recipe = (CraftingRecipe) helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse("gt6modern:" + path)).orElseThrow().value();
            check(recipe.matches(CraftingInput.of(3, 3, grid), helper.getLevel()), "published source craft rejects inputs: " + path);
            long before = toolDamage(grid);
            for (int slot = 0; slot < 9; slot++) table.table().inventory().setStackInSlot(21 + slot, grid.get(slot));
            table.menu().broadcastChanges();
            int request = table.menu().resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
            check(table.menu().clickMenuButton(table.player(), request), "revision-bearing TAKE rejected: " + path);
            ItemStack result = table.menu().getCarried().copy();
            check(ItemStack.matches(result, expected), "actual survival crafting output differs: " + path);
            table.menu().setCarried(ItemStack.EMPTY);
            table.menu().clickMenuButton(table.player(), request);
            check(table.menu().getCarried().isEmpty(), "stale TAKE duplicated " + path);
            table.menu().broadcastChanges();
            table.menu().clickMenuButton(table.player(), table.menu().resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
            check(table.menu().getCarried().isEmpty(), "repeated TAKE duplicated " + path);
            long after = 0;
            for (int slot = 0; slot < 9; slot++) {
                ItemStack remainder = table.table().inventory().getStackInSlot(21 + slot);
                if (ToolItemStateAdapter.read(grid.get(slot)).isPresent()) {
                    check(!remainder.isEmpty(), "source tool unexpectedly broke");
                    after += ToolItemStateAdapter.read(remainder).orElseThrow().damage();
                    ToolItemStateAdapter.write(grid.get(slot), ToolItemStateAdapter.read(remainder).orElseThrow());
                } else check(remainder.isEmpty(), "paid craft retained ingredient " + path + " slot " + slot);
                table.table().inventory().setStackInSlot(21 + slot, ItemStack.EMPTY);
            }
            if (before >= 0 && grid.stream().anyMatch(s -> ToolItemStateAdapter.read(s).isPresent())) check(after > before, "craft did not pay source tool wear");
            return result;
        }
        long toolDamage(List<ItemStack> grid) { return grid.stream().map(ToolItemStateAdapter::read).filter(java.util.Optional::isPresent).mapToLong(s -> s.orElseThrow().damage()).sum(); }
        ItemStack material(String material, String form, int count) {
            var stack = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow(() -> new GameTestAssertException("Unavailable supplied form " + material + "/" + form));
            return new ItemStackRecipeAdapter().toMinecraftOutput(stack, helper.getLevel().registryAccess());
        }
        ItemStack take(ItemStack template, int count) {
            var result = template.copyWithCount(count);
            int remaining = count;
            for (var stack : stock) if (ItemStack.isSameItemSameComponents(stack, template)) {
                int used = Math.min(remaining, stack.getCount()); stack.shrink(used); remaining -= used;
                if (remaining == 0) return result;
            }
            throw new GameTestAssertException("Missing manufactured output " + template + " need " + count + ", short " + remaining);
        }
        int count(ItemStack template) { return stock.stream().filter(s -> ItemStack.isSameItemSameComponents(s, template)).mapToInt(ItemStack::getCount).sum(); }
        void add(ItemStack stack) { check(!stack.isEmpty(), "empty manufactured output"); stock.add(stack); }
        void close() { for (ChunkPos chunk : forced) helper.getLevel().setChunkForced(chunk.x, chunk.z, false); }
    }

    static ItemStack tech(int id) { return item("gt6modern:standalone_multi_item_technological_" + id); }
    static ItemStack item(String id) { var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))); check(!stack.isEmpty(), "missing item " + id); return stack; }
    static ItemStack conductor(int legacyId) { return item(CompleteTransportCatalog.loadDefault().byLegacyId(legacyId).orElseThrow().id().toString()); }
    static FluidVolume fluid(String name, int amount) {
        // "water" is the vanilla fluid (minecraft:water); the GT6 fluid catalog has no alias for it.
        if ("water".equals(name)) return new FluidVolume(StarterFluids.WATER, amount);
        return new FluidVolume(CompleteFluidCatalog.loadDefault().resolveLegacyName(name).orElseThrow().id(), amount);
    }
    static ItemStack tool(String form) {
        var stack = item("gt6modern:standalone_tool_" + form);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("tungstensteel"), MaterialId.gt6Modern(form.equals("wirecutter") ? "tungstensteel" : "wood"),
            org.gt6modern.core.recipe.rule.RuleMaterialProfiles.toolDurability(MaterialId.gt6Modern("tungstensteel")) * 100, 0, 0, 0, 0, form));
        return stack;
    }
    static void check(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
