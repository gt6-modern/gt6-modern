// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.player;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.require;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Supplied/spent high-tier source hosts, not workbench acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02HighTierLaserPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_HIGH_TIER_LASER_RUNTIME";
    private static final RecipeId RUBY_NATIVE = RecipeId.gt6Modern(
        "f04/other_early/laser_engraver/source_0154/ruby/native_lens/emerald");
    private static final RecipeId RUBY_TAG = RecipeId.gt6Modern("f04/other_early/laser_engraver/source_0154/ruby");
    private static final RecipeId BRONZE = RecipeId.gt6Modern("forming/handlers_361/bronze");

    private record Source(int id, int nominal, boolean engraver) {
        RecipeMapId map() { return RecipeMapId.gt6Modern(engraver ? "laser_engraver" : "welder"); }
        long duration() { return engraver ? 64 : 128; }
        long rate() { return engraver ? 256 : 16; }
        long work() { return duration() * rate(); }
        long expectedPaid() { return ((work() + nominal - 1) / nominal) * nominal; }
        boolean isSource(RecipeId recipe) {
            return engraver ? recipe.equals(RUBY_NATIVE) || recipe.equals(RUBY_TAG) : recipe.equals(BRONZE);
        }
        List<ItemStack> inputs(boolean valid) {
            return engraver ? List.of(form("ruby", "plate_gem", 1), form(valid ? "emerald" : "ruby", "lens", 1))
                : List.of(form("bronze", "plate", valid ? 6 : 5), form("bronze", "stick_long", 2));
        }
        ItemStack output() {
            return engraver ? registered("standalone_multi_item_technological_30402")
                : form("bronze", "casing_machine", 1);
        }
    }
    private record Fixture(MachineBlockEntity host, ServerPlayer actor, BlockPos pos, Gt6EnergyHandler port) {}

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void suppliedStainlessSteelLaserEngraverPaysActualRuby(GameTestHelper helper) {
        supplied(helper, new Source(20323, 512, true));
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void suppliedChromiumLaserEngraverPaysActualRuby(GameTestHelper helper) {
        supplied(helper, new Source(20324, 2048, true));
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void suppliedTitaniumLaserEngraverPaysActualRuby(GameTestHelper helper) {
        supplied(helper, new Source(20325, 8192, true));
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void suppliedStainlessSteelLaserWelderPaysActualBronzeCasing(GameTestHelper helper) {
        supplied(helper, new Source(20333, 512, false));
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void suppliedChromiumLaserWelderPaysActualBronzeCasing(GameTestHelper helper) {
        supplied(helper, new Source(20334, 2048, false));
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void suppliedTitaniumLaserWelderPaysActualBronzeCasing(GameTestHelper helper) {
        supplied(helper, new Source(20335, 8192, false));
    }

    private static void supplied(GameTestHelper helper, Source source) {
        var actor = player(helper);
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var key = ResourceLocation.parse("gt6modern:machine/basic_processing/" + source.id());
        var block = Gt6Blocks.machineBlocks().get(key).get();
        var stack = new ItemStack(block);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2, 0, 0));
        actor.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(stack.getItem() instanceof BlockItem item
            && item.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, stack, hit)).consumesAction()
            && actor.getMainHandItem().isEmpty() && level.getBlockState(pos).is(block),
            "supplied source placement must spend exact host " + source.id());
        verifyPlaced(helper, source, actor, pos);
    }

    private static Fixture fixture(GameTestHelper helper, Source source, ServerPlayer actor, BlockPos pos) {
        var level = helper.getLevel();
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "actual placed source host absent");
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        var runtime = host.basicProcessing();
        require(host.entry().legacyId() == source.id() && runtime != null && !actor.getAbilities().instabuild,
            "actual survival host identity mismatch");
        var config = runtime.config();
        require(config.recipeMapId().equals(source.map()) && runtime.recipeSelector() == 0
            && config.acceptedEnergyType().equals(StarterEnergyTypes.LIGHT)
            && config.minimumInputUnits() == source.nominal() / 2
            && config.recommendedInputUnits() == source.nominal()
            && config.maximumInputUnits() == source.nominal() * 2L
            && config.efficiencyBasisPoints() == 10000, "actual source laser tier/map config mismatch");
        var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.UP);
        require(port != null && port.acceptsEnergyType(StarterEnergyTypes.LIGHT), "actual source top LU absent");
        for (var side : Direction.values()) {
            if (side != Direction.UP) {
                require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side) == null,
                    "unexpected source LU face " + side);
            }
        }
        var rated = new EnergyPacket(StarterEnergyTypes.LIGHT, source.nominal(), 1);
        require(port.receive(rated, true).acceptedPackets() == 1
            && port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, source.nominal(), 1), false).acceptedPackets() == 0
            && port.receive(new EnergyPacket(StarterEnergyTypes.LIGHT, source.nominal() / 2 - 1, 1), false).acceptedPackets() == 0
            && runtime.energyBuffer().storedUnits() == 0 && runtime.energyBuffer().lastSign() == 0,
            "simulation or rejected family/size mutated real source energy");
        System.out.println(MARKER + "_HOST id=" + source.id() + " placementSpent=true map=" + config.recipeMapId()
            + " selector=" + runtime.recipeSelector() + " nominal=" + source.nominal()
            + " wrongSides=0 wrongEU=0 undersizedLU=0 simulationDebit=0");
        return new Fixture(host, actor, pos, port);
    }

    static void verifyPlaced(GameTestHelper helper, int id, int nominal, boolean engraver, ServerPlayer actor, BlockPos pos) {
        verifyPlaced(helper, new Source(id, nominal, engraver), actor, pos);
    }

    private static void verifyPlaced(GameTestHelper helper, Source source, ServerPlayer actor, BlockPos pos) {
        var f = fixture(helper, source, actor, pos);
        var runtime = f.host().basicProcessing();
        var level = helper.getLevel();
        var reg = level.registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var inputs = source.inputs(true);
        var wrong = source.inputs(false);
        var expected = source.output();
        require(inputs.stream().noneMatch(ItemStack::isEmpty) && wrong.stream().noneMatch(ItemStack::isEmpty)
            && !expected.isEmpty(), "actual registered source fixtures absent");
        var index = UniversalProcessingRecipeManager.instance().index(reg);
        var live = index.findMachineDriven(source.map(), 0,
            inputs.stream().map(s -> adapter.toRecipeInput(s, reg).orElseThrow()).toList(), List.of(), source.nominal() * 2L);
        var invalid = index.findMachineDriven(source.map(), 0,
            wrong.stream().map(s -> adapter.toRecipeInput(s, reg).orElseThrow()).toList(), List.of(), source.nominal() * 2L);
        System.out.println(MARKER + "_LOOKUP id=" + source.id()
            + " live=" + live.map(m -> m.recipe().id().toString()).orElse("NONE")
            + " wrong=" + invalid.map(m -> m.recipe().id().toString()).orElse("NONE"));
        var recipe = live.map(m -> m.recipe()).orElse(null);

        BasicProcessingMenu[] menu = {null};
        boolean[] wrongAdmitted = new boolean[2], validAdmitted = new boolean[2];
        long[] paid = {0}, start = {0}, lastTick = {0}, lastProgress = {0};
        var sequence = helper.startSequence().thenIdle(5).thenExecute(() -> {
            actor.setPos(pos.getCenter().add(2, 0, 0));
            actor.gameMode.useItemOn(actor, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
            require(actor.containerMenu instanceof BasicProcessingMenu, "actual survival laser menu absent");
            menu[0] = (BasicProcessingMenu) actor.containerMenu;
            require(runtime.state().phase() == ProcessingPhase.IDLE && runtime.energyBuffer().storedUnits() == 0
                && outputsEmpty(menu[0]), "empty source fixture produced or paid");
            for (int slot = 0; slot < 2; slot++) wrongAdmitted[slot] = insert(menu[0], actor, slot, wrong.get(slot));
        }).thenIdle(5).thenExecute(() -> {
            require(invalid.isEmpty() && runtime.state().phase() == ProcessingPhase.IDLE
                && runtime.state().selectedRecipeId().isEmpty() && runtime.energyBuffer().storedUnits() == 0
                && outputsEmpty(menu[0]), "wrong source ingredients selected or paid a recipe");
            for (int slot = 0; slot < 2; slot++) {
                removeUnchanged(menu[0], actor, slot, wrong.get(slot), wrongAdmitted[slot]);
            }
            System.out.println(MARKER + "_WRONG id=" + source.id() + " admitted=" + wrongAdmitted[0] + "/" + wrongAdmitted[1]
                + " actualInputsUnchanged=true selectedPlan=NONE noEnergyDebit=true output=0");
            for (int slot = 0; slot < 2; slot++) validAdmitted[slot] = insert(menu[0], actor, slot, inputs.get(slot));
        });
        if (recipe == null) {
            sequence.thenIdle(5).thenExecute(() -> {
                require(runtime.state().phase() == ProcessingPhase.IDLE && runtime.state().selectedRecipeId().isEmpty()
                    && runtime.energyBuffer().storedUnits() == 0 && outputsEmpty(menu[0]),
                    "unexpected plan when exact supplied source lookup is absent");
                for (int slot = 0; slot < 2; slot++) removeUnchanged(menu[0], actor, slot, inputs.get(slot), validAdmitted[slot]);
                System.out.println(MARKER + "_ABSENT id=" + source.id() + " admitted=" + validAdmitted[0] + "/" + validAdmitted[1]
                    + " actualInputsUnchanged=true selectedPlan=NONE noEnergyDebit=true actualPayout=0 result=RED");
                require(false, "actual supplied source recipe unresolved " + source.id());
            }).thenSucceed();
            return;
        }

        sequence.thenWaitUntil(() -> {
            require(validAdmitted[0] && validAdmitted[1], "live source inputs rejected by actual menu");
            require(source.isSource(recipe.id()) && recipe.selector() == 0 && recipe.recipeMapId().equals(source.map())
                && recipe.durationTicks() == source.duration() && recipe.energy().unitsPerTick() == source.rate()
                && recipe.energy().energyType().equals(StarterEnergyTypes.LIGHT)
                && recipe.itemInputs().size() == 2 && recipe.itemOutputs().size() == 1
                && recipe.itemInputs().get(0).itemCount() == inputs.get(0).getCount()
                && recipe.itemInputs().get(1).itemCount() == (source.engraver() ? 0 : inputs.get(1).getCount())
                && ItemStack.matches(expected, adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(), reg))
                && recipe.fluidInputs().isEmpty() && recipe.fluidOutputs().isEmpty(),
                "live recipe differs from exact pinned source " + recipe.id());
            var plan = runtime.state();
            require(plan.phase() == ProcessingPhase.PROCESSING, "waiting real supplied source plan");
            require(plan.selectedRecipeId().orElseThrow().equals(recipe.id()) && plan.batchCount() == 1
                && plan.durationTicks() == source.duration() && plan.energyUnitsPerTick() == source.rate()
                && plan.progressTicks() == 0 && runtime.energyBuffer().storedUnits() == 0 && outputsEmpty(menu[0]),
                "actual unpaid source plan differs " + plan);
            start[0] = f.host().observedServerTicks();
            lastTick[0] = start[0];
            System.out.println(MARKER + "_PLAN id=" + source.id() + " recipe=" + recipe.id()
                + " sourceDuration=" + source.duration() + " sourceRate=" + source.rate());
        }).thenWaitUntil(() -> {
            if (ItemStack.matches(expected, menu[0].getSlot(12).getItem())) return;
            var state = runtime.state();
            long now = f.host().observedServerTicks();
            require(state.phase() == ProcessingPhase.PROCESSING && state.progressTicks() >= lastProgress[0]
                && state.progressTicks() - lastProgress[0] <= now - lastTick[0],
                "real source progression exceeded natural ticks");
            lastTick[0] = now;
            lastProgress[0] = state.progressTicks();
            if (paid[0] < source.work() && runtime.energyBuffer().storedUnits() < source.rate()) {
                long before = runtime.energyBuffer().storedUnits();
                var receipt = f.port().receive(new EnergyPacket(StarterEnergyTypes.LIGHT, source.nominal(), 1), false);
                long debit = runtime.energyBuffer().storedUnits() - before;
                require(receipt.acceptedPackets() == 1 && !receipt.overcharged() && debit == source.nominal(),
                    "legal rated LU packet rejected or miscounted");
                paid[0] += debit;
            }
            require(false, "waiting actual supplied laser output");
        }).thenExecute(() -> {
            long elapsed = f.host().observedServerTicks() - start[0];
            long retained = runtime.energyBuffer().storedUnits();
            require(runtime.state().phase() == ProcessingPhase.IDLE && elapsed >= source.duration()
                && paid[0] == source.expectedPaid() && paid[0] - retained == source.work(),
                "actual exact natural paid LU changed");
            require(menu[0].getSlot(0).getItem().isEmpty()
                && (source.engraver() ? ItemStack.matches(menu[0].getSlot(1).getItem(), inputs.get(1))
                    : menu[0].getSlot(1).getItem().isEmpty()), "source inputs/catalyst incorrect");
            for (int slot = 2; slot < 12; slot++) require(menu[0].getSlot(slot).getItem().isEmpty(), "unexpected input stack");
            for (int slot = 13; slot < 24; slot++) require(menu[0].getSlot(slot).getItem().isEmpty(), "unexpected secondary output");
            menu[0].clicked(12, 0, ClickType.PICKUP, actor);
            var actual = menu[0].getCarried().copy();
            require(ItemStack.matches(expected, actual) && menu[0].getSlot(12).getItem().isEmpty(), "actual source payout mismatch");
            require(actor.getInventory().add(actual), "failed to retain actual source output");
            menu[0].setCarried(ItemStack.EMPTY);
            menu[0].clicked(12, 0, ClickType.PICKUP, actor);
            require(menu[0].getCarried().isEmpty() && outputsEmpty(menu[0]), "duplicate source payout");
            System.out.println(MARKER + "_PAID id=" + source.id() + " recipe=" + recipe.id()
                + " naturalTicks=" + elapsed + " sourceRate=" + source.rate() + " paidLU=" + paid[0]
                + " retainedLU=" + retained + " usedLU=" + (paid[0] - retained)
                + " ratedPackets=" + paid[0] / source.nominal() + " consumed=" + inputs.get(0).getCount()
                + "/" + (source.engraver() ? 0 : inputs.get(1).getCount())
                + " catalystRetained=" + source.engraver() + " output=" + adapter.toRecipeInput(expected, reg).orElseThrow()
                + " duplicate=0 PASS");
        }).thenIdle(5).thenExecute(() -> {
            require(runtime.state().phase() == ProcessingPhase.IDLE && outputsEmpty(menu[0]), "source output repeated after idle");
            actor.closeContainer();
        }).thenSucceed();
    }

    private static boolean insert(BasicProcessingMenu menu, ServerPlayer actor, int slot, ItemStack input) {
        require(menu.getCarried().isEmpty() && menu.getSlot(slot).getItem().isEmpty(), "source slot/cursor not empty");
        menu.setCarried(input.copy());
        menu.clicked(slot, 0, ClickType.PICKUP, actor);
        boolean admitted = ItemStack.matches(menu.getSlot(slot).getItem(), input);
        require(admitted ? menu.getCarried().isEmpty() :
            menu.getSlot(slot).getItem().isEmpty() && ItemStack.matches(menu.getCarried(), input),
            "actual source input changed or duplicated " + slot);
        if (!admitted) menu.setCarried(ItemStack.EMPTY);
        return admitted;
    }

    private static void removeUnchanged(BasicProcessingMenu menu, ServerPlayer actor, int slot, ItemStack input, boolean admitted) {
        if (admitted) {
            require(ItemStack.matches(menu.getSlot(slot).getItem(), input), "invalid source input consumed");
            menu.clicked(slot, 0, ClickType.PICKUP, actor);
            require(ItemStack.matches(menu.getCarried(), input) && menu.getSlot(slot).getItem().isEmpty(),
                "invalid source input return mismatch");
            menu.setCarried(ItemStack.EMPTY);
        } else require(menu.getSlot(slot).getItem().isEmpty() && menu.getCarried().isEmpty(), "rejected input entered inventory");
    }

    private static boolean outputsEmpty(BasicProcessingMenu menu) {
        for (int slot = 12; slot < 24; slot++) if (!menu.getSlot(slot).getItem().isEmpty()) return false;
        return true;
    }

    private static ItemStack form(String material, String form, int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, count);
    }

    private static ItemStack registered(String path) {
        var key = ResourceLocation.parse("gt6modern:" + path);
        var item = BuiltInRegistries.ITEM.get(key);
        require(item != Items.AIR && BuiltInRegistries.ITEM.getKey(item).equals(key), "registered source item absent " + key);
        return new ItemStack(item);
    }
}
