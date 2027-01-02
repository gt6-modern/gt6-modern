// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B02LvAutocrafterOrdinaryAdmissionContrastGameTests.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Actual source controls and powered target; no synthetic paper or product changes. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02LvAutocrafterMultiPaperRecipeDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_LV_AUTOCRAFTER_MULTI_PAPER";
    private static final int PAPER_SLOT = 39;
    private static final int TABLE_GRID_START = 21;
    private static final int TABLE_PAPER_SLOT = 30;
    private static final int TABLE_PREVIEW_SLOT = 33;
    private static final int SOURCE_GRID_SIZE = 9;
    private static final int SOURCE_STORAGE_START = 35;
    private static final int OUTPUT_START = BasicProcessingInventory.INPUT_SLOTS;
    private static final int OUTPUT_END = OUTPUT_START + 12;
    private static final long NEGATIVE_TICKS = 64;
    private static final long POSITIVE_BOUND = 2100;

    private enum Tier {
        LV(20341, 32, 16, 1024),
        MV(20342, 128, 64, 512),
        HV(20343, 512, 256, 256),
        EV(20344, 2048, 1024, 128),
        IV(20345, 8192, 4096, 64);

        private final int id;
        private final long nominal;
        private final long rate;
        private final long ticks;

        Tier(int id, long nominal, long rate, long ticks) {
            this.id = id;
            this.nominal = nominal;
            this.rate = rate;
            this.ticks = ticks;
        }

        long budget() {
            return rate * ticks;
        }

        String marker() {
            return this == LV ? MARKER : "B02_HIGHER_AUTOCRAFTER_MULTI_PAPER";
        }
    }

    private record Pattern(String id, List<ItemStack> ingredients, ItemStack expected, List<Integer> gridSlots,
                           List<ItemStack> remainders) {
        Pattern(String id, List<ItemStack> ingredients, ItemStack expected, List<Integer> gridSlots) {
            this(id, ingredients, expected, gridSlots, List.of());
        }
        Pattern(String id, List<ItemStack> ingredients, ItemStack expected) {
            this(id, ingredients, expected, java.util.stream.IntStream.range(0, ingredients.size())
                .map(i -> i * 3).boxed().toList());
        }
    }
    private record Source(ItemStack paper, ItemStack output, List<ItemStack> owned) {}

    private static final class Observation {
        BasicProcessingMenu menu;
        Source source;
        ItemStack expectedPaper;
        Gt6EnergyHandler port;
        boolean staticRoute;
        boolean active;
        String selected = "NONE";
        String boundary = "";
        long start, last, paid, duration, rate, maxProgress;
        int packets;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void lvAutocrafter20341RepeatedPlanks(GameTestHelper h) {
        exercise(h, new Pattern("minecraft:stick",
            List.of(new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS)),
            new ItemStack(Items.STICK, 4)));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void lvAutocrafter20341DistinctCobbleAndRepeatedSticks(GameTestHelper h) {
        exercise(h, new Pattern("minecraft:stone_shovel",
            List.of(new ItemStack(Items.COBBLESTONE), new ItemStack(Items.STICK), new ItemStack(Items.STICK)),
            new ItemStack(Items.STONE_SHOVEL)));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void lvAutocrafter20341FourPlankTable(GameTestHelper h) {
        exercise(h, fourPlankTable());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void lvAutocrafter20341FivePlankBoat(GameTestHelper h) {
        exercise(h, fivePlankBoat());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void lvAutocrafter20341SixItemFence(GameTestHelper h) {
        exercise(h, sixItemFence());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void lvAutocrafter20341SevenStickLadder(GameTestHelper h) {
        exercise(h, sevenStickLadder());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void lvAutocrafter20341EightPlankChest(GameTestHelper h) {
        exercise(h, eightPlankChest());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void lvAutocrafter20341NineSlimeBlock(GameTestHelper h) {
        exercise(h, nineSlimeBlock());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void lvAutocrafter20341CakeContainerRemainders(GameTestHelper h) {
        exercise(h, cakeWithRemainders());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void mvAutocrafter20342CakeContainerRemaindersDiagnostic(GameTestHelper h) {
        exercise(h, cakeWithRemainders(), Tier.MV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void hvAutocrafter20343CakeContainerRemaindersDiagnostic(GameTestHelper h) {
        exercise(h, cakeWithRemainders(), Tier.HV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void evAutocrafter20344CakeContainerRemaindersDiagnostic(GameTestHelper h) {
        exercise(h, cakeWithRemainders(), Tier.EV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void ivAutocrafter20345CakeContainerRemaindersDiagnostic(GameTestHelper h) {
        exercise(h, cakeWithRemainders(), Tier.IV);
    }

    private static Pattern cakeWithRemainders() {
        var ingredients = List.of(new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.MILK_BUCKET),
            new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.SUGAR), new ItemStack(Items.EGG),
            new ItemStack(Items.SUGAR), new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT),
            new ItemStack(Items.WHEAT));
        var remainders = new ArrayList<ItemStack>(Collections.nCopies(SOURCE_GRID_SIZE, ItemStack.EMPTY));
        for (int i = 0; i < 3; i++) remainders.set(i, new ItemStack(Items.BUCKET));
        return new Pattern("minecraft:cake", ingredients, new ItemStack(Items.CAKE),
            java.util.stream.IntStream.range(0, SOURCE_GRID_SIZE).boxed().toList(), List.copyOf(remainders));
    }

    private static Pattern repeatedPlanks() {
        return new Pattern("minecraft:stick", List.of(new ItemStack(Items.OAK_PLANKS),
            new ItemStack(Items.OAK_PLANKS)), new ItemStack(Items.STICK, 4));
    }

    private static Pattern distinctAndRepeated() {
        return new Pattern("minecraft:stone_shovel",
            List.of(new ItemStack(Items.COBBLESTONE), new ItemStack(Items.STICK), new ItemStack(Items.STICK)),
            new ItemStack(Items.STONE_SHOVEL));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void mvAutocrafter20342RepeatedPlanksDiagnostic(GameTestHelper h) {
        exercise(h, repeatedPlanks(), Tier.MV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void mvAutocrafter20342DistinctAndRepeatedDiagnostic(GameTestHelper h) {
        exercise(h, distinctAndRepeated(), Tier.MV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void hvAutocrafter20343RepeatedPlanksDiagnostic(GameTestHelper h) {
        exercise(h, repeatedPlanks(), Tier.HV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void hvAutocrafter20343DistinctAndRepeatedDiagnostic(GameTestHelper h) {
        exercise(h, distinctAndRepeated(), Tier.HV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void evAutocrafter20344RepeatedPlanksDiagnostic(GameTestHelper h) {
        exercise(h, repeatedPlanks(), Tier.EV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void evAutocrafter20344DistinctAndRepeatedDiagnostic(GameTestHelper h) {
        exercise(h, distinctAndRepeated(), Tier.EV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void ivAutocrafter20345RepeatedPlanksDiagnostic(GameTestHelper h) {
        exercise(h, repeatedPlanks(), Tier.IV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void ivAutocrafter20345DistinctAndRepeatedDiagnostic(GameTestHelper h) {
        exercise(h, distinctAndRepeated(), Tier.IV);
    }

    private static Pattern fourPlankTable() {
        return new Pattern("minecraft:crafting_table", copies(Items.OAK_PLANKS, 4),
            new ItemStack(Items.CRAFTING_TABLE), List.of(0, 1, 3, 4));
    }

    private static Pattern fivePlankBoat() {
        return new Pattern("minecraft:oak_boat", copies(Items.OAK_PLANKS, 5),
            new ItemStack(Items.OAK_BOAT), List.of(0, 2, 3, 4, 5));
    }

    private static Pattern sixItemFence() {
        var plank = new ItemStack(Items.OAK_PLANKS);
        var stick = new ItemStack(Items.STICK);
        return new Pattern("minecraft:oak_fence",
            List.of(plank, stick, plank.copy(), plank.copy(), stick.copy(), plank.copy()),
            new ItemStack(Items.OAK_FENCE, 3), List.of(0, 1, 2, 3, 4, 5));
    }

    private static Pattern sevenStickLadder() {
        return new Pattern("minecraft:ladder", copies(Items.STICK, 7), new ItemStack(Items.LADDER, 3),
            List.of(0, 2, 3, 4, 5, 6, 8));
    }

    private static Pattern eightPlankChest() {
        return new Pattern("minecraft:chest", copies(Items.OAK_PLANKS, 8),
            new ItemStack(Items.CHEST), List.of(0, 1, 2, 3, 5, 6, 7, 8));
    }

    private static Pattern nineSlimeBlock() {
        return new Pattern("minecraft:slime_block", copies(Items.SLIME_BALL, SOURCE_GRID_SIZE),
            new ItemStack(Items.SLIME_BLOCK), List.of(0, 1, 2, 3, 4, 5, 6, 7, 8));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void mvAutocrafter20342FourPlankTableDiagnostic(GameTestHelper h) {
        exercise(h, fourPlankTable(), Tier.MV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void mvAutocrafter20342SixItemFenceDiagnostic(GameTestHelper h) {
        exercise(h, sixItemFence(), Tier.MV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void mvAutocrafter20342NineSlimeBlockDiagnostic(GameTestHelper h) {
        exercise(h, nineSlimeBlock(), Tier.MV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void hvAutocrafter20343FourPlankTableDiagnostic(GameTestHelper h) {
        exercise(h, fourPlankTable(), Tier.HV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void hvAutocrafter20343SevenStickLadderDiagnostic(GameTestHelper h) {
        exercise(h, sevenStickLadder(), Tier.HV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void hvAutocrafter20343NineSlimeBlockDiagnostic(GameTestHelper h) {
        exercise(h, nineSlimeBlock(), Tier.HV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void evAutocrafter20344FourPlankTableDiagnostic(GameTestHelper h) {
        exercise(h, fourPlankTable(), Tier.EV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void evAutocrafter20344FivePlankBoatDiagnostic(GameTestHelper h) {
        exercise(h, fivePlankBoat(), Tier.EV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void evAutocrafter20344NineSlimeBlockDiagnostic(GameTestHelper h) {
        exercise(h, nineSlimeBlock(), Tier.EV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void ivAutocrafter20345FourPlankTableDiagnostic(GameTestHelper h) {
        exercise(h, fourPlankTable(), Tier.IV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void ivAutocrafter20345EightPlankChestDiagnostic(GameTestHelper h) {
        exercise(h, eightPlankChest(), Tier.IV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void ivAutocrafter20345NineSlimeBlockDiagnostic(GameTestHelper h) {
        exercise(h, nineSlimeBlock(), Tier.IV);
    }

    private static List<ItemStack> copies(net.minecraft.world.item.Item item, int count) {
        var items = new ArrayList<ItemStack>(count);
        for (int i = 0; i < count; i++) items.add(new ItemStack(item));
        return List.copyOf(items);
    }

    private static void exercise(GameTestHelper h, Pattern pattern) {
        exercise(h, pattern, Tier.LV);
    }

    private static void exercise(GameTestHelper h, Pattern pattern, Tier tier) {
        exercise(h, pattern, tier, false);
    }

    private static void exercise(GameTestHelper h, Pattern pattern, Tier tier, boolean external) {
        var actor = B04FilterTestSupport.player(h, h.absolutePos(new BlockPos(1, 2, 1)));
        try {
            check(actor.getClass() == ServerPlayer.class && !actor.isCreative() && !actor.isSpectator()
                && actor.mayBuild() && actor.connection != null, "COVERAGE_BLOCKED", "real survival actor");
            var table = place(h, actor, new BlockPos(1, 2, 1), "machine/tool_machine/5000181");
            var host = machine(h, place(h, actor, new BlockPos(3, 2, 3), "machine/basic_processing/" + tier.id),
                tier.id);
            var runtime = host.basicProcessing();
            var observed = new Observation();
            h.startSequence().thenIdle(5).thenExecute(() -> {
                try {
                    observed.source = sourceControl(h, actor, table, pattern);
                    observed.menu = openMachine(h, actor, host);
                    check(observed.menu.getType() == Gt6Menus.LV_AUTOCRAFTER.get()
                        && observed.menu.blueprintSlotIndex() == PAPER_SLOT && observed.menu.playerStart() == 40
                        && runtime.energyBuffer().storedUnits() == 0 && inputsEmpty(observed.menu)
                        && outputsEmpty(observed.menu), "COVERAGE_BLOCKED", "clean actual electric Autocrafter menu");
                    observed.expectedPaper = observed.source.paper().copy();
                    put(actor, observed.menu, PAPER_SLOT, observed.source.paper());
                    int missing = pattern.ingredients().size() - 1;
                    for (int i = 0; i < missing; i++) {
                        paySourceInput(h, actor, host, observed.menu, i, observed.source.owned().get(i), external);
                    }
                    var config = runtime.config();
                    check(config.recipeMapId().equals(RecipeMapId.gt6Modern("autocrafter"))
                        && config.acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
                        && config.recommendedInputUnits() == tier.nominal && config.efficiencyBasisPoints() == 10_000
                        && runtime.energyBuffer().capacity() >= tier.budget(), "COVERAGE_BLOCKED", "actual source config");
                    observed.port = h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                        host.getBlockPos(), Direction.DOWN);
                    check(observed.port != null && observed.port.energyType().equals(StarterEnergyTypes.ELECTRICITY),
                        "COVERAGE_BLOCKED", "actual lawful DOWN native EU");
                    var simulation = observed.port.receive(packet(tier), true);
                    check(simulation.acceptedPackets() == 1 && !simulation.overcharged()
                        && runtime.energyBuffer().storedUnits() == 0, "COVERAGE_BLOCKED", "simulation no debit");
                    var registries = h.getLevel().registryAccess();
                    var adapter = new ItemStackRecipeAdapter();
                    var semantic = pattern.ingredients().stream().map(s -> adapter.toRecipeInput(s, registries))
                        .map(value -> value.orElseThrow()).toList();
                    observed.staticRoute = UniversalProcessingRecipeManager.instance().index(registries)
                        .findMachineDriven(config.recipeMapId(), 0, semantic, List.of(), config.maximumInputUnits())
                        .isPresent();
                    observed.start = host.observedServerTicks();
                    observed.last = observed.start - 1;
                } catch (RuntimeException failure) {
                    B04FilterTestSupport.closePlayer(actor);
                    throw failure;
                }
            }).thenWaitUntil(() -> {
                long now = host.observedServerTicks();
                if (runtime.state().phase() != ProcessingPhase.IDLE || !outputsEmpty(observed.menu)
                    || !inputsMatch(observed.menu, pattern, pattern.ingredients().size() - 1)
                    || !paperIntact(observed)) {
                    observed.boundary = "insufficient input mutated or started"; return;
                }
                if (now > observed.last && observed.paid < tier.budget()) {
                    long before = runtime.energyBuffer().storedUnits();
                    var receipt = observed.port.receive(packet(tier), false);
                    long delta = runtime.energyBuffer().storedUnits() - before;
                    if (receipt.acceptedPackets() != 1 || receipt.overcharged() || delta != tier.nominal) {
                        observed.boundary = "actual EU receipt mismatch"; return;
                    }
                    observed.paid += delta;
                    observed.packets++;
                    observed.last = now;
                }
                if (observed.paid == tier.budget() && now - observed.start >= tier.budget() / tier.nominal + NEGATIVE_TICKS) return;
                throw new GameTestAssertException("waiting for full legal power and insufficient-input control");
            }).thenExecute(() -> {
                try {
                    check(observed.boundary.isEmpty() && observed.paid == tier.budget()
                        && observed.packets == tier.budget() / tier.nominal
                        && runtime.energyBuffer().storedUnits() == tier.budget()
                        && inputsMatch(observed.menu, pattern, pattern.ingredients().size() - 1)
                        && outputsEmpty(observed.menu) && paperIntact(observed)
                        && runtime.state().phase() == ProcessingPhase.IDLE,
                        "NEGATIVE_PAYMENT_BOUNDARY", observed.boundary + " incomplete recipe must not consume");
                    System.out.println(tier.marker() + "_NEGATIVE" + (tier == Tier.LV ? "" : " id=" + tier.id) + " recipe=" + pattern.id() + " missing=1 paid="
                        + observed.paid + " retained=" + tier.budget() + " used=0 output=0 paperUnchanged=true result=PASS");
                    int missing = pattern.ingredients().size() - 1;
                    paySourceInput(h, actor, host, observed.menu, missing, observed.source.owned().get(missing), external);
                    check(inputsMatch(observed.menu, pattern, pattern.ingredients().size()),
                        "COVERAGE_BLOCKED", "all physical inputs paid into ordinary source slots");
                    observed.start = host.observedServerTicks();
                    System.out.println(tier.marker() + "_CONTROL" + (tier == Tier.LV ? "" : " id=" + tier.id) + " recipe=" + pattern.id()
                        + " completeCount=" + pattern.ingredients().size() + " staticRoute=" + observed.staticRoute
                        + " paid=" + observed.paid + " packets=" + observed.packets + " simulationDebit=0");
                } catch (RuntimeException failure) {
                    B04FilterTestSupport.closePlayer(actor);
                    throw failure;
                }
            }).thenWaitUntil(() -> {
                var plan = runtime.state();
                if (plan.phase() != ProcessingPhase.IDLE) {
                    observed.active = true;
                    observed.selected = plan.selectedRecipeId().orElseThrow().toString();
                    observed.duration = plan.durationTicks();
                    observed.rate = plan.energyUnitsPerTick();
                    observed.maxProgress = Math.max(observed.maxProgress, plan.progressTicks());
                }
                if (!paperIntact(observed)) { observed.boundary = "paper mutated"; return; }
                if (!outputsEmpty(observed.menu) || host.observedServerTicks() - observed.start >= POSITIVE_BOUND) return;
                throw new GameTestAssertException("waiting for actual complete-input powered output");
            }).thenExecute(() -> {
                try {
                    long retained = runtime.energyBuffer().storedUnits();
                    long used = observed.paid - retained;
                    boolean unchanged = inputsMatch(observed.menu, pattern, pattern.ingredients().size());
                    boolean exactOutput = exactOutputs(observed.menu, observed.source.output(), pattern.remainders());
                    String verdict;
                    if (!observed.boundary.isEmpty()) verdict = "PAYMENT_OR_PAPER_BOUNDARY";
                    else if (observed.staticRoute) verdict = "EXISTING_STATIC_ROUTE_OBSERVED";
                    else if (!observed.active && used == 0 && unchanged && outputsEmpty(observed.menu))
                        verdict = "DYNAMIC_MULTI_RECIPE_SOURCE_RED";
                    else if (observed.active && exactOutput && inputsEmpty(observed.menu) && used == tier.budget()
                        && observed.duration == tier.ticks && observed.rate == tier.rate) {
                        recoverOutputs(actor, observed.menu);
                        if (!pattern.remainders().isEmpty()) {
                            System.out.println(tier.marker() + "_REMAINDERS" + (tier == Tier.LV ? "" : " id=" + tier.id) + " recipe=" + pattern.id()
                                + " actualRecovered=" + pattern.remainders().stream().filter(x -> !x.isEmpty()).count()
                                + " exactOutput=true result=PASS");
                        }
                        verdict = "OUTPUT_RECOVERED";
                    } else verdict = "PARTIAL_PAYMENT_OR_OUTPUT_BOUNDARY";
                    System.out.println(tier.marker() + "_OBSERVED" + (tier == Tier.LV ? "" : " id=" + tier.id) + " recipe=" + pattern.id() + " paid=" + observed.paid
                        + " retained=" + retained + " used=" + used + " packets=" + observed.packets
                        + " elapsed=" + (host.observedServerTicks() - observed.start) + " active=" + observed.active
                        + " selected=" + observed.selected + " duration=" + observed.duration + " rate=" + observed.rate
                        + " progress=" + observed.maxProgress + " inputUnchanged=" + unchanged
                        + " inputEmpty=" + inputsEmpty(observed.menu) + " paperUnchanged=" + paperIntact(observed)
                        + " outputRecovered=" + ("OUTPUT_RECOVERED".equals(verdict) ? observed.source.output().getCount() : 0)
                        + " result=" + verdict);
                    check("OUTPUT_RECOVERED".equals(verdict), verdict, "actual complete input behavior");
                } catch (RuntimeException failure) {
                    B04FilterTestSupport.closePlayer(actor);
                    throw failure;
                }
            }).thenIdle(32).thenExecute(() -> {
                try {
                    check(inputsEmpty(observed.menu) && outputsEmpty(observed.menu) && paperIntact(observed),
                        "REPEAT_BOUNDARY", "no free repeat and physical paper retained");
                    System.out.println(tier.marker() + "_SUMMARY" + (tier == Tier.LV ? "" : " id=" + tier.id) + " recipe=" + pattern.id() + " exactOutput="
                        + observed.source.output().getCount() + " repeat=0 paperUnchanged=true result=PASS");
                    if (external) {
                        System.out.println("B02_MULTI_PAPER_EXTERNAL_POWERED_SUMMARY id=" + tier.id
                            + " recipe=" + pattern.id() + " actualSourceCells=" + pattern.ingredients().size()
                            + " exactOutput=" + observed.source.output().getCount() + " repeat=0 paperUnchanged=true result=PASS");
                    }
                } finally {
                    B04FilterTestSupport.closePlayer(actor);
                }
            }).thenSucceed();
        } catch (RuntimeException failure) {
            B04FilterTestSupport.closePlayer(actor);
            throw failure;
        }
    }

    private static Source sourceControl(GameTestHelper h, ServerPlayer actor, BlockPos pos, Pattern pattern) {
        var level = h.getLevel();
        var grid = new ArrayList<ItemStack>(Collections.nCopies(SOURCE_GRID_SIZE, ItemStack.EMPTY));
        check(pattern.gridSlots().size() == pattern.ingredients().size()
            && pattern.gridSlots().stream().distinct().count() == pattern.gridSlots().size()
            && pattern.gridSlots().stream().allMatch(slot -> slot >= 0 && slot < SOURCE_GRID_SIZE),
            "COVERAGE_BLOCKED", "unique ordered source template slots");
        for (int i = 0; i < pattern.ingredients().size(); i++) {
            grid.set(pattern.gridSlots().get(i), pattern.ingredients().get(i).copy());
        }
        var input = CraftingInput.of(3, 3, grid);
        var holder = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        check(holder.isPresent(), "COVERAGE_BLOCKED", pattern.id() + " no live native match");
        var nativeRecipe = holder.orElseThrow().value();
        check(holder.orElseThrow().id().equals(ResourceLocation.parse(pattern.id()))
            && (nativeRecipe.getClass() == ShapedRecipe.class || nativeRecipe.getClass() == ShapelessRecipe.class)
            && matchNativeRemainders(nativeRecipe.getRemainingItems(input), pattern.remainders())
            && ItemStack.matches(pattern.expected(), nativeRecipe.assemble(input, level.registryAccess())),
            "COVERAGE_BLOCKED", pattern.id() + " actual native match differs: " + holder.orElseThrow().id());
        var menu = openTable(h, actor, pos, Direction.UP);
        var table = (ToolCraftingTableBlockEntity) level.getBlockEntity(pos);
        check(table != null, "COVERAGE_BLOCKED", "actual advanced table");
        for (int i = 0; i < grid.size(); i++) {
            if (!grid.get(i).isEmpty()) put(actor, menu, TABLE_GRID_START + i, grid.get(i).copy());
        }
        put(actor, menu, TABLE_PAPER_SLOT, paper(7010));
        menu.quickMoveStack(actor, TABLE_PAPER_SLOT);
        var encoded = menu.getSlot(TABLE_PAPER_SLOT).getItem().copy();
        check(encoded.is(paper(7011).getItem()) && encoded.getCount() == 1,
            "COVERAGE_BLOCKED", "genuine encoded paper");
        var data = encoded.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
            .getCompound("gt6modern_crafting_blueprint");
        check(data.getInt("version") == 1, "COVERAGE_BLOCKED", "actual blueprint version");
        List<ItemStack> owned = new ArrayList<>(pattern.ingredients().size());
        for (int i = 0; i < grid.size(); i++) {
            String key = "slot_" + i;
            var expected = grid.get(i);
            if (expected.isEmpty()) check(!data.contains(key), "COVERAGE_BLOCKED", "empty template " + i);
            else {
                check(ItemStack.parse(level.registryAccess(), data.getCompound(key))
                    .filter(stack -> ItemStack.matches(expected, stack)).isPresent(),
                    "COVERAGE_BLOCKED", "exact encoded typed template " + i);
                owned.add(take(actor, menu, TABLE_GRID_START + i, expected));
            }
        }
        menu.broadcastChanges();
        menu.clickMenuButton(actor, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        check(menu.getCarried().isEmpty(), "SOURCE_PAYMENT_BOUNDARY", "no free source paper output");
        actor.closeContainer();
        var facing = level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING);
        var storage = openTable(h, actor, pos, facing);
        for (int i = 0; i < pattern.ingredients().size(); i++)
            put(actor, storage, i, pattern.ingredients().get(i).copy());
        actor.closeContainer();
        menu = openTable(h, actor, pos, Direction.UP);
        menu.broadcastChanges();
        var expected = menu.getSlot(TABLE_PREVIEW_SLOT).getItem().copy();
        check(ItemStack.matches(pattern.expected(), expected), "COVERAGE_BLOCKED", "actual source preview");
        menu.clickMenuButton(actor, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        check(ItemStack.matches(expected, menu.getCarried()) && ItemStack.matches(encoded,
            menu.getSlot(TABLE_PAPER_SLOT).getItem()), "SOURCE_PAYMENT_BOUNDARY", "source paid result and paper");
        for (int i = 0; i < pattern.ingredients().size(); i++)
            check(ItemStack.matches(pattern.remainders().isEmpty() ? ItemStack.EMPTY
                    : pattern.remainders().get(i), table.inventory().getStackInSlot(SOURCE_STORAGE_START + i)),
                "SOURCE_PAYMENT_BOUNDARY", "exact independently paid storage item or remainder " + i);
        if (!pattern.remainders().isEmpty()) {
            System.out.println(MARKER + "_TABLE_REMAINDERS recipe=" + pattern.id()
                + " actualRecovered=" + pattern.remainders().stream().filter(x -> !x.isEmpty()).count()
                + " result=PASS");
        }
        var actualOutput = menu.getCarried();
        menu.setCarried(ItemStack.EMPTY);
        put(actor, menu, emptyTablePlayerSlot(menu), actualOutput);
        menu.broadcastChanges();
        menu.clickMenuButton(actor, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        check(menu.getCarried().isEmpty(), "SOURCE_PAYMENT_BOUNDARY", "source free repeat");
        var actualPaper = take(actor, menu, TABLE_PAPER_SLOT, encoded);
        actor.closeContainer();
        System.out.println(MARKER + "_TABLE_CONTROL recipe=" + pattern.id() + " typed="
            + pattern.ingredients().size() + " distinct="
            + pattern.ingredients().stream().map(ItemStack::getItem).distinct().count()
            + " exactPaid=" + pattern.ingredients().size() + " actualOutput=" + expected.getCount()
            + " genuinePaper=7011 paperUnchanged=true repeat=0 result=PASS");
        return new Source(actualPaper, expected, List.copyOf(owned));
    }

    private static ItemStack paper(int id) {
        var key = ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_" + id);
        var item = BuiltInRegistries.ITEM.get(key);
        check(item != Items.AIR && BuiltInRegistries.ITEM.getKey(item).equals(key),
            "COVERAGE_BLOCKED", "registered paper " + id);
        return new ItemStack(item);
    }

    private static int emptyTablePlayerSlot(AbstractContainerMenu menu) {
        for (int i = menu.slots.size() - 36; i < menu.slots.size(); i++) {
            if (menu.getSlot(i).getItem().isEmpty()) return i;
        }
        throw new GameTestAssertException("COVERAGE_BLOCKED: no empty actual player slot");
    }

    private static EnergyPacket packet(Tier tier) { return new EnergyPacket(StarterEnergyTypes.ELECTRICITY, tier.nominal, 1); }

    private static boolean paperIntact(Observation o) {
        return ItemStack.matches(o.expectedPaper, o.menu.getSlot(PAPER_SLOT).getItem());
    }

    private static boolean inputsMatch(BasicProcessingMenu menu, Pattern pattern, int count) {
        for (int i = 0; i < BasicProcessingInventory.INPUT_SLOTS; i++) {
            var expected = i < count ? pattern.ingredients().get(i) : ItemStack.EMPTY;
            if (!ItemStack.matches(expected, menu.getSlot(i).getItem())) return false;
        }
        return true;
    }

    private static boolean inputsEmpty(BasicProcessingMenu menu) {
        for (int i = 0; i < BasicProcessingInventory.INPUT_SLOTS; i++) {
            if (!menu.getSlot(i).getItem().isEmpty()) return false;
        }
        return true;
    }

    private static boolean outputsEmpty(BasicProcessingMenu menu) {
        for (int i = OUTPUT_START; i < OUTPUT_END; i++) {
            if (!menu.getSlot(i).getItem().isEmpty()) return false;
        }
        return true;
    }

    private static boolean matchNativeRemainders(List<ItemStack> actual, List<ItemStack> expected) {
        if (expected.isEmpty()) return actual.stream().allMatch(ItemStack::isEmpty);
        if (actual.size() != expected.size()) return false;
        for (int i = 0; i < actual.size(); i++) {
            if (!ItemStack.matches(actual.get(i), expected.get(i))) return false;
        }
        return true;
    }

    private static boolean exactOutputs(BasicProcessingMenu menu, ItemStack output, List<ItemStack> remainders) {
        var expected = new ArrayList<ItemStack>();
        expected.add(output.copy());
        remainders.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).forEach(expected::add);
        for (int i = OUTPUT_START; i < OUTPUT_END; i++) {
            var actual = menu.getSlot(i).getItem();
            if (actual.isEmpty()) continue;
            int remaining = actual.getCount();
            for (var wanted : expected) {
                if (remaining == 0) break;
                if (wanted.isEmpty() || !ItemStack.isSameItemSameComponents(wanted, actual)) continue;
                int count = Math.min(remaining, wanted.getCount());
                remaining -= count;
                wanted.shrink(count);
            }
            if (remaining != 0) return false;
        }
        return expected.stream().allMatch(ItemStack::isEmpty);
    }

    private static void recoverOutputs(ServerPlayer actor, BasicProcessingMenu menu) {
        for (int i = OUTPUT_START; i < OUTPUT_END; i++) {
            var actual = menu.getSlot(i).getItem().copy();
            if (!actual.isEmpty()) put(actor, menu, emptyPlayerSlot(menu), take(actor, menu, i, actual));
        }
    }

    private static void check(boolean condition, String result, String detail) {
        if (!condition) {
            System.out.println(MARKER + "_SUMMARY result=" + result + " detail=" + detail);
            throw new GameTestAssertException(result + ": " + detail);
        }
    }
    // 使用实际源版工作台获得的物料检验外部 UP 投料。
    private static final String MULTI_UP_MARKER = "B02_MULTI_PAPER_EXTERNAL_ADMISSION";

    private record UpWitness(boolean valid, int simulatedRemainder, int actualRemainder) {
        boolean admitted() { return valid && simulatedRemainder == 0 && actualRemainder == 0; }
        boolean rejected() { return !valid && simulatedRemainder == 1 && actualRemainder == 1; }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lvAutocrafter20341DistinctMultiPaperUpControl(GameTestHelper h) {
        multiPaperUp(h, distinctAndRepeated(), Tier.LV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void mvAutocrafter20342RepeatedMultiPaperUpDiagnostic(GameTestHelper h) {
        multiPaperUp(h, repeatedPlanks(), Tier.MV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void hvAutocrafter20343DistinctMultiPaperUpDiagnostic(GameTestHelper h) {
        multiPaperUp(h, distinctAndRepeated(), Tier.HV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void evAutocrafter20344SixCellMultiPaperUpDiagnostic(GameTestHelper h) {
        multiPaperUp(h, sixItemFence(), Tier.EV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void ivAutocrafter20345NineCellCakeMultiPaperUpDiagnostic(GameTestHelper h) {
        multiPaperUp(h, cakeWithRemainders(), Tier.IV);
    }

    private static void multiPaperUp(GameTestHelper h, Pattern pattern, Tier tier) {
        var actor = B04FilterTestSupport.player(h, h.absolutePos(new BlockPos(1, 2, 1)));
        try {
            check(actor.getClass() == ServerPlayer.class && !actor.isCreative() && !actor.isSpectator()
                && actor.mayBuild() && actor.connection != null, "COVERAGE_BLOCKED", "real survival actor");
            var table = place(h, actor, new BlockPos(1, 2, 1), "machine/tool_machine/5000181");
            var host = machine(h, place(h, actor, new BlockPos(3, 2, 3),
                "machine/basic_processing/" + tier.id), tier.id);
            h.startSequence().thenIdle(5).thenExecute(() -> {
                try {
                    multiPaperUpExercise(h, actor, table, host, pattern, tier);
                } finally {
                    B04FilterTestSupport.closePlayer(actor);
                }
            }).thenSucceed();
        } catch (RuntimeException failure) {
            B04FilterTestSupport.closePlayer(actor);
            throw failure;
        }
    }

    private static void multiPaperUpExercise(GameTestHelper h, ServerPlayer actor, BlockPos table,
            MachineBlockEntity host, Pattern pattern, Tier tier) {
        var source = sourceControl(h, actor, table, pattern);
        var expectedPaper = source.paper().copy();
        var menu = openMachine(h, actor, host);
        check(menu.getType() == Gt6Menus.LV_AUTOCRAFTER.get() && menu.blueprintSlotIndex() == PAPER_SLOT
            && menu.playerStart() == 40, "COVERAGE_BLOCKED", "actual paper host menu");
        var owners = new ArrayList<Integer>();
        for (var sourceItem : source.owned()) {
            int ownerSlot = emptyPlayerSlot(menu);
            put(actor, menu, ownerSlot, sourceItem);
            owners.add(ownerSlot);
        }
        var wrongItem = new ItemStack(Items.BIRCH_LOG);
        int wrongSlot = emptyPlayerSlot(menu);
        put(actor, menu, wrongSlot, wrongItem.copy());

        int absentRejected = 0, heldAdmitted = 0, heldRejected = 0, removedRejected = 0;
        for (int i = 0; i < owners.size(); i++) {
            if (multiUpProbe(h, actor, menu, host, owners.get(i), pattern.ingredients().get(i),
                    i, "absent").rejected()) absentRejected++;
        }
        put(actor, menu, PAPER_SLOT, source.paper());
        actor.closeContainer();
        menu = openMachine(h, actor, host);
        check(ItemStack.matches(expectedPaper, menu.getSlot(PAPER_SLOT).getItem()),
            "COVERAGE_BLOCKED", "actual held paper after reopen");
        boolean wrongRejected = multiUpProbe(h, actor, menu, host, wrongSlot, wrongItem, 0, "held_wrong").rejected();
        for (int i = 0; i < owners.size(); i++) {
            var result = multiUpProbe(h, actor, menu, host, owners.get(i), pattern.ingredients().get(i), i, "held");
            if (result.admitted()) heldAdmitted++;
            if (result.rejected()) heldRejected++;
        }
        var actualPaper = take(actor, menu, PAPER_SLOT, expectedPaper);
        for (int i = 0; i < owners.size(); i++) {
            if (multiUpProbe(h, actor, menu, host, owners.get(i), pattern.ingredients().get(i),
                    i, "removed").rejected()) removedRejected++;
        }
        put(actor, menu, PAPER_SLOT, actualPaper);
        for (int i = 0; i < owners.size(); i++) {
            check(ItemStack.matches(pattern.ingredients().get(i), menu.getSlot(owners.get(i)).getItem()),
                "PAYMENT_BOUNDARY", "each owned item recovered once");
        }
        int count = owners.size();
        check(ItemStack.matches(wrongItem, menu.getSlot(wrongSlot).getItem())
            && ItemStack.matches(expectedPaper, menu.getSlot(PAPER_SLOT).getItem())
            && inputsEmpty(menu) && outputsEmpty(menu) && host.basicProcessing().energyBuffer().storedUnits() == 0,
            "PAYMENT_BOUNDARY", "physical paper, wrong item and unpowered target unchanged");
        boolean contrasts = absentRejected == count && removedRejected == count && wrongRejected;
        String verdict = contrasts && heldAdmitted == count ? "PASS"
            : contrasts && heldRejected == count ? "SOURCE_MULTI_EXTERNAL_ADMISSION_RED" : "OTHER_EXTERNAL_BOUNDARY";
        System.out.println(MULTI_UP_MARKER + "_SUMMARY id=" + tier.id + " recipe=" + pattern.id()
            + " sourceCount=" + count + " absentRejected=" + absentRejected + " heldAdmitted=" + heldAdmitted
            + " heldRejected=" + heldRejected + " removedRejected=" + removedRejected
            + " wrongRejected=" + wrongRejected + " exactOwned=" + count + " exactPaper=true energy=0 result=" + verdict);
        check("PASS".equals(verdict), verdict, "actual multi-paper external admission");
    }

    private static UpWitness multiUpProbe(GameTestHelper h, ServerPlayer actor, BasicProcessingMenu menu,
            MachineBlockEntity host, int playerSlot, ItemStack expected, int inputSlot, String label) {
        var input = h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
            host.getBlockPos(), Direction.UP);
        check(input != null && input.getSlots() > inputSlot, "COVERAGE_BLOCKED", "real UP input slot");
        var offered = take(actor, menu, playerSlot, expected);
        check(inputsEmpty(menu) && outputsEmpty(menu), "PAYMENT_BOUNDARY", "empty actual inputs before simulation");
        boolean valid = input.isItemValid(inputSlot, offered);
        var simulated = input.insertItem(inputSlot, offered, true);
        int simulatedCount = simulated.getCount();
        check(inputsEmpty(menu) && ItemStack.matches(expected, offered)
            && (simulated.isEmpty() || ItemStack.matches(expected, simulated)),
            "PAYMENT_BOUNDARY", "simulation no debit");
        var returned = input.insertItem(inputSlot, offered, false);
        int actualCount = returned.getCount();
        if (returned.isEmpty()) {
            check(ItemStack.matches(expected, menu.getSlot(inputSlot).getItem()),
                "PAYMENT_BOUNDARY", "exact physical external input");
            returned = take(actor, menu, inputSlot, expected);
        }
        check(ItemStack.matches(expected, returned) && inputsEmpty(menu) && outputsEmpty(menu),
            "PAYMENT_BOUNDARY", "exact item recovered once");
        put(actor, menu, playerSlot, returned);
        System.out.println(MULTI_UP_MARKER + "_UP label=" + label + " slot=" + inputSlot + " valid=" + valid
            + " simulated=" + simulatedCount + " actual=" + actualCount + " exactRecovered=1");
        return new UpWitness(valid, simulatedCount, actualCount);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void mvAutocrafter20342RepeatedExternalPowered(GameTestHelper h) {
        exercise(h, repeatedPlanks(), Tier.MV, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void hvAutocrafter20343DistinctExternalPowered(GameTestHelper h) {
        exercise(h, distinctAndRepeated(), Tier.HV, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void evAutocrafter20344SixCellExternalPowered(GameTestHelper h) {
        exercise(h, sixItemFence(), Tier.EV, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2900)
    public void ivAutocrafter20345CakeExternalPowered(GameTestHelper h) {
        exercise(h, cakeWithRemainders(), Tier.IV, true);
    }

    private static void paySourceInput(GameTestHelper h, ServerPlayer actor, MachineBlockEntity host,
            BasicProcessingMenu menu, int slot, ItemStack source, boolean external) {
        if (!external) {
            put(actor, menu, slot, source);
            return;
        }
        var input = h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
            host.getBlockPos(), Direction.UP);
        check(input != null && slot >= 0 && slot < input.getSlots() && menu.getSlot(slot).getItem().isEmpty(),
            "EXTERNAL_PAYMENT_BOUNDARY", "real empty destination on UP port");
        var expected = source.copy();
        int owner = emptyPlayerSlot(menu);
        put(actor, menu, owner, source);
        var offered = take(actor, menu, owner, expected);
        var before = new ArrayList<ItemStack>();
        for (int i = 0; i < BasicProcessingInventory.INPUT_SLOTS; i++) {
            before.add(menu.getSlot(i).getItem().copy());
        }
        var simulated = input.insertItem(slot, offered, true);
        check(input.isItemValid(slot, offered) && simulated.isEmpty() && ItemStack.matches(offered, expected),
            "EXTERNAL_PAYMENT_BOUNDARY", "genuine blueprint input admitted in simulation");
        for (int i = 0; i < before.size(); i++) {
            check(ItemStack.matches(before.get(i), menu.getSlot(i).getItem()),
                "EXTERNAL_PAYMENT_BOUNDARY", "simulation leaves each real physical input unchanged");
        }
        var remainder = input.insertItem(slot, offered, false);
        check(remainder.isEmpty() && ItemStack.matches(expected, menu.getSlot(slot).getItem())
            && menu.getSlot(owner).getItem().isEmpty(), "EXTERNAL_PAYMENT_BOUNDARY", "real actual paid transfer");
        for (int i = 0; i < before.size(); i++) {
            if (i != slot) {
                check(ItemStack.matches(before.get(i), menu.getSlot(i).getItem()),
                    "EXTERNAL_PAYMENT_BOUNDARY", "actual transfer affects only exact destination");
            }
        }
        System.out.println("B02_MULTI_PAPER_EXTERNAL_POWERED_INPUT slot=" + slot + " actualTransferred=1 simulationDebit=0");
    }

}
