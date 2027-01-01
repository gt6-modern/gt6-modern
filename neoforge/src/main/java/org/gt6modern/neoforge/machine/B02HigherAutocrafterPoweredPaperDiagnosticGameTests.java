// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B02LvAutocrafterOrdinaryAdmissionContrastGameTests.*;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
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

/** Detect actual powered work from a genuinely crafted paper, without injecting a recipe. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02HigherAutocrafterPoweredPaperDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_HIGHER_AUTOCRAFTER_POWERED_PAPER";
    private static final long RAW_WORK = 1024L * 16;
    private static final long BOUND = 2100;
    private record Source(int id, long nominal) {}

    private static final class Observation {
        BasicProcessingMenu menu;
        ItemStack paper, expected;
        final ItemStack ownedLog = new ItemStack(Items.OAK_LOG);
        Gt6EnergyHandler port;
        long start, last, paid, budget, duration, rate, maxProgress;
        int packets;
        boolean staticRoute, everActive;
        String selected = "NONE";
        String boundary = "";
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 2250)
    public void mv20342GenuinePaperPoweredDiagnostic(GameTestHelper h) { exercise(h, new Source(20342,128)); }

    @GameTest(template = TEMPLATE, timeoutTicks = 2250)
    public void hv20343GenuinePaperPoweredDiagnostic(GameTestHelper h) { exercise(h, new Source(20343,512)); }

    @GameTest(template = TEMPLATE, timeoutTicks = 2250)
    public void ev20344GenuinePaperPoweredDiagnostic(GameTestHelper h) { exercise(h, new Source(20344,2048)); }

    @GameTest(template = TEMPLATE, timeoutTicks = 2250)
    public void iv20345GenuinePaperPoweredDiagnostic(GameTestHelper h) { exercise(h, new Source(20345,8192)); }

    private static void exercise(GameTestHelper h, Source target) {
        var actor = B04FilterTestSupport.player(h, h.absolutePos(new BlockPos(1,2,1)));
        try {
            fixture(actor.getClass() == net.minecraft.server.level.ServerPlayer.class && !actor.isCreative()
                && !actor.isSpectator() && actor.mayBuild() && actor.connection != null, "real survival actor");
            var table = place(h,actor,new BlockPos(1,2,1),"machine/tool_machine/5000181");
            var host = machine(h,place(h,actor,new BlockPos(3,2,3),"machine/basic_processing/"+target.id()),target.id());
            var runtime = host.basicProcessing();
            var observed = new Observation();
            h.startSequence().thenIdle(5).thenExecute(() -> {
                try {
                    var source = encodeAndPaySource(h,actor,table);
                    observed.paper = source.paper().copy();
                    observed.expected = source.output().copy();
                    fixture(observed.expected.is(Items.OAK_PLANKS) && observed.expected.getCount() == 2,
                        "independently paid real source result");
                    observed.menu = openMachine(h,actor,host);
                    fixture(observed.menu.getType() == Gt6Menus.LV_AUTOCRAFTER.get()
                        && observed.menu.blueprintSlotIndex() == 39 && observed.menu.playerStart() == 40
                        && runtime.energyBuffer().storedUnits() == 0 && outputsEmpty(observed.menu),
                        "dedicated unpowered source menu");
                    put(actor,observed.menu,39,source.paper());
                    // Rejected real ordinary input is a source boundary, not a failed fixture.
                    observed.menu.setCarried(observed.ownedLog.copy());
                    observed.menu.clicked(0,0,ClickType.PICKUP,actor);
                    if (observed.menu.getSlot(0).getItem().isEmpty()) {
                        fixture(ItemStack.matches(observed.ownedLog,observed.menu.getCarried())
                            && ItemStack.matches(observed.paper,observed.menu.getSlot(39).getItem())
                            && inputsEmpty(observed.menu) && outputsEmpty(observed.menu)
                            && runtime.energyBuffer().storedUnits()==0,"rejected ordinary source returned exactly");
                        var returned = observed.menu.getCarried();
                        observed.menu.setCarried(ItemStack.EMPTY);
                        put(actor,observed.menu,emptyPlayerSlot(observed.menu),returned);
                        System.out.println(MARKER+"_SUMMARY id="+target.id()+" genuinePaper=true sourcePaid=1"
                            +" actualInputReturned=1 energy=0 runtime=NOT_TESTED result=ORDINARY_ADMISSION_SOURCE_RED");
                        throw new GameTestAssertException("ORDINARY_ADMISSION_SOURCE_RED id="+target.id());
                    }
                    fixture(observed.menu.getCarried().isEmpty(),"exact ordinary input payment");
                    fixture(ItemStack.matches(observed.paper,observed.menu.getSlot(39).getItem())
                        && ItemStack.matches(observed.ownedLog,observed.menu.getSlot(0).getItem()),"actual owned matching log accepted");
                    var config = runtime.config();
                    fixture(config.recipeMapId().equals(RecipeMapId.gt6Modern("autocrafter"))
                        && config.acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
                        && config.recommendedInputUnits() == target.nominal(),"actual source configuration");
                    var scaled = (RAW_WORK * 10_000 + config.efficiencyBasisPoints() - 1) / config.efficiencyBasisPoints();
                    // Source L773 raises the minimum rate 4x and total work 2x per overclock.
                    long legacyMinimumRate = 16;
                    while (legacyMinimumRate < config.minimumInputUnits()
                        && legacyMinimumRate * 4 <= config.maximumInputUnits()) {
                        legacyMinimumRate *= 4;
                        scaled *= 2;
                    }
                    observed.budget = ((scaled + target.nominal() - 1) / target.nominal()) * target.nominal();
                    fixture(observed.budget <= runtime.energyBuffer().capacity()
                        && observed.budget / target.nominal() <= BOUND,"bounded actual legal energy capacity");
                    observed.port = h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                        host.getBlockPos(),Direction.DOWN);
                    fixture(observed.port != null && observed.port.energyType().equals(StarterEnergyTypes.ELECTRICITY),
                        "actual lawful DOWN native EU");
                    var simulation = observed.port.receive(packet(target),true);
                    fixture(simulation.acceptedPackets() == 1 && !simulation.overcharged()
                        && runtime.energyBuffer().storedUnits() == 0,"simulation no debit");
                    var reg = h.getLevel().registryAccess();
                    var realInput = new ItemStackRecipeAdapter().toRecipeInput(observed.ownedLog,reg);
                    observed.staticRoute = realInput.flatMap(item -> UniversalProcessingRecipeManager.instance().index(reg)
                        .findMachineDriven(config.recipeMapId(),0,List.of(item),List.of(),config.maximumInputUnits())).isPresent();
                    observed.start = host.observedServerTicks();
                    observed.last = observed.start - 1;
                    System.out.println(MARKER+"_CONTROL id="+target.id()+" genuinePaper=true tablePaid=1 tableOutput=2 ownedLog=1"
                        +" nominal="+target.nominal()+" efficiency="+config.efficiencyBasisPoints()+" rawDuration=1024 rawRate=16"
                        +" legacyMinRate="+legacyMinimumRate+" budget="+observed.budget+" staticRoute="+observed.staticRoute+" simulationDebit=0 result=PASS");
                } catch(RuntimeException failure) {
                    B04FilterTestSupport.closePlayer(actor);
                    throw failure;
                }
            }).thenWaitUntil(() -> {
                long now = host.observedServerTicks();
                var plan = runtime.state();
                if (plan.phase() != ProcessingPhase.IDLE) {
                    observed.everActive = true;
                    observed.selected = plan.selectedRecipeId().orElseThrow().toString();
                    observed.duration = plan.durationTicks();
                    observed.rate = plan.energyUnitsPerTick();
                    observed.maxProgress = Math.max(observed.maxProgress,plan.progressTicks());
                }
                if (!ItemStack.matches(observed.paper,observed.menu.getSlot(39).getItem())) {
                    observed.boundary = "physical paper mutated"; return;
                }
                if (!outputsEmpty(observed.menu) || now - observed.start >= BOUND) return;
                if (now > observed.last && observed.paid < observed.budget) {
                    long before = runtime.energyBuffer().storedUnits();
                    var receipt = observed.port.receive(packet(target),false);
                    long delta = runtime.energyBuffer().storedUnits() - before;
                    if (receipt.acceptedPackets() != 1 || receipt.overcharged() || delta != target.nominal()) {
                        observed.boundary = "lawful actual EU not paid exactly"; return;
                    }
                    observed.paid += delta;
                    observed.packets++;
                    observed.last = now;
                }
                throw new GameTestAssertException("waiting for natural powered source output");
            }).thenExecute(() -> {
                try {
                    long retained = runtime.energyBuffer().storedUnits(), used = observed.paid - retained;
                    long elapsed = host.observedServerTicks() - observed.start;
                    boolean sourceUnchanged = ItemStack.matches(observed.ownedLog,observed.menu.getSlot(0).getItem());
                    boolean inputEmpty = inputsEmpty(observed.menu);
                    int out = outputSlot(observed.menu,observed.expected);
                    String verdict;
                    if (!observed.boundary.isEmpty()) verdict = "FIXTURE_OR_PAYMENT_BOUNDARY";
                    else if (observed.staticRoute) verdict = "EXISTING_STATIC_ROUTE_OBSERVED";
                    else if (!observed.everActive && elapsed >= BOUND && observed.paid == observed.budget
                        && used == 0 && sourceUnchanged && outputsEmpty(observed.menu)) verdict = "DYNAMIC_RECIPE_SOURCE_RED";
                    else if (observed.everActive && out >= 0 && inputEmpty && used > 0
                        && used == Math.multiplyExact(observed.duration,observed.rate)) {
                        var actual = take(actor,observed.menu,out,observed.expected);
                        put(actor,observed.menu,emptyPlayerSlot(observed.menu),actual);
                        verdict = "OUTPUT_RECOVERED";
                    } else verdict = "PARTIAL_PAYMENT_OR_OUTPUT_BOUNDARY";
                    System.out.println(MARKER+"_OBSERVED id="+target.id()+" paid="+observed.paid+" packets="+observed.packets
                        +" retained="+retained+" used="+used+" elapsed="+elapsed+" active="+observed.everActive
                        +" selected="+observed.selected+" duration="+observed.duration+" rate="+observed.rate
                        +" progress="+observed.maxProgress+" inputUnchanged="+sourceUnchanged+" inputEmpty="+inputEmpty
                        +" paperUnchanged="+ItemStack.matches(observed.paper,observed.menu.getSlot(39).getItem())
                        +" outputRecovered="+("OUTPUT_RECOVERED".equals(verdict)?observed.expected.getCount():0)
                        +" result="+verdict);
                    if (!"OUTPUT_RECOVERED".equals(verdict)) {
                        System.out.println(MARKER+"_SUMMARY id="+target.id()+" result="+verdict);
                        throw new GameTestAssertException("actual powered dynamic recipe "+verdict);
                    }
                } catch(RuntimeException failure) {
                    B04FilterTestSupport.closePlayer(actor);
                    throw failure;
                }
            }).thenIdle(32).thenExecute(() -> {
                try {
                    fixture(inputsEmpty(observed.menu) && outputsEmpty(observed.menu)
                        && ItemStack.matches(observed.paper,observed.menu.getSlot(39).getItem()),
                        "empty input and no free repeat with intact paper");
                    System.out.println(MARKER+"_SUMMARY id="+target.id()+" exactOutput="+observed.expected.getCount()
                        +" repeat=0 paperUnchanged=true result=PASS");
                } finally { B04FilterTestSupport.closePlayer(actor); }
            }).thenSucceed();
        } catch(RuntimeException failure) {
            B04FilterTestSupport.closePlayer(actor);
            throw failure;
        }
    }

    private static EnergyPacket packet(Source target) { return new EnergyPacket(StarterEnergyTypes.ELECTRICITY,target.nominal(),1); }

    private static boolean inputsEmpty(BasicProcessingMenu menu) {
        for(int i=0;i<BasicProcessingInventory.INPUT_SLOTS;i++) if(!menu.getSlot(i).getItem().isEmpty()) return false;
        return true;
    }

    private static boolean outputsEmpty(BasicProcessingMenu menu) {
        for(int i=12;i<24;i++) if(!menu.getSlot(i).getItem().isEmpty()) return false;
        return true;
    }

    private static int outputSlot(BasicProcessingMenu menu, ItemStack expected) {
        int found = -1;
        for(int i=12;i<24;i++) {
            var stack = menu.getSlot(i).getItem();
            if(stack.isEmpty()) continue;
            if(found != -1 || !ItemStack.matches(stack,expected)) return -1;
            found=i;
        }
        return found;
    }

    private static void fixture(boolean condition,String detail) {
        if(!condition) {
            System.out.println(MARKER+"_FIXTURE_BLOCKED "+detail);
            throw new GameTestAssertException(detail);
        }
    }
}
