// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.player;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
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
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual supplied upper Electric Mixer placement and source runtime; not workbench acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ElectricMixerUpperPaidRuntimeDiagnosticGameTests {
    private static final RecipeId RECIPE = RecipeId.gt6Modern("f04/vanilla_fixed/source_0889/mixer");
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_UPPER_ELECTRIC_MIXER";
    private record Source(int id, int nominal, int parallel, int initialSign) {}

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedAluminiumElectricMixerPaysActualEnderEyeDust(GameTestHelper helper) {
        verify(helper, new Source(20352, 128, 8, 1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedStainlessSteelElectricMixerPaysActualEnderEyeDust(GameTestHelper helper) {
        verify(helper, new Source(20353, 512, 16, -1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedChromiumElectricMixerPaysActualEnderEyeDust(GameTestHelper helper) {
        verify(helper, new Source(20354, 2048, 32, 1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedTitaniumElectricMixerPaysActualEnderEyeDust(GameTestHelper helper) {
        verify(helper, new Source(20355, 8192, 64, -1));
    }

    private static void verify(GameTestHelper helper, Source source) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var key = ResourceLocation.parse("gt6modern:machine/basic_processing/" + source.id());
        var block = Gt6Blocks.machineBlocks().get(key).get();
        var player = player(helper);
        var stack = new ItemStack(block);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(!player.getAbilities().instabuild && stack.getItem() instanceof BlockItem item
            && item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit)).consumesAction()
            && player.getMainHandItem().isEmpty() && level.getBlockState(pos).is(block),
            "actual supplied Electric Mixer placement did not spend host");
        verifyPlaced(helper, source, player, pos);
    }

    static void verifyPlaced(GameTestHelper helper, int id, int nominal, int parallel, int initialSign,
                             ServerPlayer player, BlockPos pos) {
        verifyPlaced(helper, new Source(id, nominal, parallel, initialSign), player, pos);
    }

    private static void verifyPlaced(GameTestHelper helper, Source source, ServerPlayer player, BlockPos pos) {
        var level = helper.getLevel();
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "actual placed Electric Mixer missing");
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        var runtime = host.basicProcessing();
        int nominal = source.nominal(), parallel = source.parallel();
        require(host.entry().legacyId() == source.id() && runtime != null, "actual source Mixer runtime missing " + source.id());
        var pearl=MaterialFormStacks.create(MaterialId.gt6Modern("ender_pearl"),"dust",1);
        var blaze=new ItemStack(Items.BLAZE_POWDER);
        var output=MaterialFormStacks.create(MaterialId.gt6Modern("ender_eye"),"dust",1);
        var invalid=new ItemStack(Items.BLAZE_ROD);
        var adapter=new ItemStackRecipeAdapter();
        var reg=level.registryAccess();
        var recipe = UniversalProcessingRecipeManager.instance().index(reg)
            .findMachineDriven(RecipeMapId.gt6Modern("mixer"), 0,
                List.of(adapter.toRecipeInput(pearl, reg).orElseThrow(), adapter.toRecipeInput(blaze, reg).orElseThrow()),
                List.of(), nominal * 2L).map(match -> match.recipe()).orElse(null);
        System.out.println(MARKER + "_OBSERVED_RECIPE id=" + source.id() + " actualSource="
            + (recipe == null ? "MISSING" : recipe.id()) + " rawDuration=" + (recipe == null ? -1 : recipe.durationTicks())
            + " rawRate=" + (recipe == null ? -1 : recipe.energy().unitsPerTick()));
        // Current D130 uses raw source work scaled by efficiency, not an asserted implicit legacy overclock.
        final long expectedWork = 512, expectedDuration = 32, rate = 16;
        var config = runtime.config();
        System.out.println(MARKER + "_OBSERVED_HOST id=" + source.id() + " actualConfig=" + config);
        require(config.recipeMapId().equals(RecipeMapId.gt6Modern("mixer")) && runtime.recipeSelector() == 0
            && config.acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
            && config.minimumInputUnits() == nominal / 2 && config.recommendedInputUnits() == nominal
            && config.maximumInputUnits() == nominal * 2L && config.efficiencyBasisPoints() == 5000
            && config.parallelLimit() == parallel && config.parallelDuration(),
            "source Mixer hardware contract changed " + source.id());

        var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN);
        require(port != null && port.energyType().equals(StarterEnergyTypes.ELECTRICITY),
            "actual bottom source energy port missing");
        for (var side : Direction.values()) if (side != Direction.DOWN)
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side) == null,
                "wrong energy face " + side);
        for (int sign : new int[]{1, -1}) {
            var sim = port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (long) nominal * sign, 1), true);
            require(sim.acceptedPackets() == 1 && !sim.overcharged() && runtime.energyBuffer().storedUnits() == 0
                && runtime.energyBuffer().lastSign() == 0, "correct signed simulation rejected or changed energy");
            for (boolean simulate : new boolean[]{true, false}) {
                require(port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, (long) nominal * sign, 1),
                    simulate).acceptedPackets() == 0
                    && port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, (long) nominal * sign, 1),
                    simulate).acceptedPackets() == 0
                    && port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (nominal / 2L - 1) * sign, 1),
                    simulate).acceptedPackets() == 0 && runtime.energyBuffer().storedUnits() == 0
                    && runtime.energyBuffer().lastSign() == 0, "wrong family/undersized signed packets debited");
            }
        }
        System.out.println(MARKER + "_HOST id=" + source.id() + " placementSpent=true bottomEU=true nominal=" + nominal
            + " parallel=" + parallel + " signedSimulation=2/2 wrongFaces=0 wrongKU=0 wrongRU=0 undersizedEU=0 simulationDebit=0");

        BasicProcessingMenu[] menu={null};
        boolean[] invalidAdmitted={false};
        long[] paid={0},startTicks={0},lastProgress={0},lastTick={0},elapsedTicks={0};
        int[] packets={0},positive={0},negative={0};
        var sequence = helper.startSequence().thenIdle(7).thenExecute(()->{
            player.setPos(pos.getCenter().add(2,0,0));
            player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
            require(player.containerMenu instanceof BasicProcessingMenu,"actual survival Mixer menu did not open");
            menu[0]=(BasicProcessingMenu)player.containerMenu;
            put(menu[0],player,0,pearl);
        }).thenIdle(4).thenExecute(()->{
            requireIdleUnpaid(runtime.state().phase(),runtime.energyBuffer().storedUnits(),menu[0],pearl);
            menu[0].setCarried(invalid.copy());
            menu[0].clicked(1,0,ClickType.PICKUP,player);
            invalidAdmitted[0]=ItemStack.matches(menu[0].getSlot(1).getItem(),invalid);
            if(invalidAdmitted[0])require(menu[0].getCarried().isEmpty(),"invalid fixture retained a duplicate");
            else require(ItemStack.matches(menu[0].getCarried(),invalid)&&menu[0].getSlot(1).getItem().isEmpty(),"invalid input mutation");
            menu[0].setCarried(ItemStack.EMPTY);
        }).thenIdle(4).thenExecute(()->{
            requireIdleUnpaid(runtime.state().phase(),runtime.energyBuffer().storedUnits(),menu[0],pearl);
            if(invalidAdmitted[0]){
                require(ItemStack.matches(menu[0].getSlot(1).getItem(),invalid),"wrong source component consumed");
                menu[0].clicked(1,0,ClickType.PICKUP,player);
                require(ItemStack.matches(menu[0].getCarried(),invalid)&&menu[0].getSlot(1).getItem().isEmpty(),"wrong component return");
                menu[0].setCarried(ItemStack.EMPTY);
            }else require(menu[0].getSlot(1).getItem().isEmpty(),"unexpected wrong input appeared");
            System.out.println(MARKER + "_NEGATIVE id="+source.id()+" missingInputNoDebit=true wrongInputAdmitted="
                +invalidAdmitted[0]+" wrongPairNoDebit=true wrongFacePort=false wrongFamilyPackets=0 undersizedPackets=0");
            put(menu[0],player,1,blaze);
        });
        if (recipe == null) {
            sequence.thenIdle(8).thenExecute(() -> {
                var plan = runtime.state();
                System.out.println(MARKER + "_SOURCE_MISSING id=" + source.id() + " actualPlan=" + plan
                    + " inputPearl=" + menu[0].getSlot(0).getItem()
                    + " inputBlaze=" + menu[0].getSlot(1).getItem()
                    + " retained=" + runtime.energyBuffer().storedUnits() + " emptyOutput=" + outputsEmpty(menu[0]));
                boolean unchanged = ItemStack.matches(menu[0].getSlot(0).getItem(), pearl)
                    && ItemStack.matches(menu[0].getSlot(1).getItem(), blaze);
                require(plan.phase() == ProcessingPhase.IDLE && plan.selectedRecipeId().isEmpty()
                    && outputsEmpty(menu[0]) && unchanged && runtime.energyBuffer().storedUnits() == 0,
                    "actual source lookup missing with unexpected live state/input debit");
                require(false, "actual source L889 missing; legal pair remained unpaid and unchanged");
            }).thenSucceed();
            return;
        }
        sequence.thenWaitUntil(()->{
            var actual = runtime.state();
            System.out.println(MARKER + "_OBSERVED_PLAN id=" + source.id() + " actualPlan=" + actual);
            require(recipe.id().equals(RECIPE)&&recipe.durationTicks()==16&&recipe.energy().unitsPerTick()==16
                &&recipe.itemInputs().size()==2&&recipe.itemOutputs().size()==1
                &&recipe.fluidInputs().isEmpty()&&recipe.fluidOutputs().isEmpty()
                &&recipe.outputChances().equals(List.of(10000))
                &&ItemStack.matches(output,adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(),reg)),
                "actual loaded source L889 contract changed");
            var plan=runtime.state();
            require(plan.phase()==ProcessingPhase.PROCESSING,"waiting actual source Mixer plan");
            require(plan.selectedRecipeId().orElseThrow().equals(RECIPE)&&plan.batchCount()==1
                &&plan.durationTicks()==expectedDuration&&plan.energyUnitsPerTick()==rate
                &&plan.progressTicks()==0&&runtime.energyBuffer().storedUnits()==0,"wrong unpaid source plan "+plan);
            require(outputsEmpty(menu[0]),"unpaid source Mixer produced output");
            startTicks[0]=host.observedServerTicks();lastTick[0]=startTicks[0];
            System.out.println(MARKER + "_PLAN id="+source.id()+" selected="+plan.selectedRecipeId().orElseThrow()
                +" duration="+plan.durationTicks()+" rate="+plan.energyUnitsPerTick()+" efficiency=5000"
                +" expectedSourceWork="+expectedWork+" batch="+plan.batchCount());
        }).thenWaitUntil(()->{
            var active=runtime.state();
            if(ItemStack.matches(menu[0].getSlot(12).getItem(),output))return;
            long now=host.observedServerTicks();
            require(active.phase()==ProcessingPhase.PROCESSING&&active.progressTicks()>=lastProgress[0]
                &&active.progressTicks()-lastProgress[0]<=now-lastTick[0],"source progression exceeded natural host ticks");
            lastProgress[0]=active.progressTicks();lastTick[0]=now;
            if (paid[0] < expectedWork && runtime.energyBuffer().storedUnits() < rate) {
                int sign = packets[0] % 2 == 0 ? source.initialSign() : -source.initialSign();
                long before = runtime.energyBuffer().storedUnits();
                var receipt = port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (long) nominal * sign, 1), false);
                long debit = runtime.energyBuffer().storedUnits() - before;
                require(receipt.acceptedPackets() == 1 && !receipt.overcharged() && debit == nominal
                    && runtime.energyBuffer().lastSign() == sign, "actual rated signed bottom packet rejected or counted incorrectly");
                paid[0] += debit;
                packets[0]++;
                if (sign > 0) positive[0]++; else negative[0]++;
            }
            require(false,"waiting actual source Mixer output");
        }).thenExecute(()->{
            long retained=runtime.energyBuffer().storedUnits();
            long elapsed=host.observedServerTicks()-startTicks[0];
            elapsedTicks[0] = elapsed;
            long expectedPackets = (expectedWork + nominal - 1) / nominal;
            long expectedPaid = expectedPackets * nominal;
            long expectedPositive = source.initialSign() > 0 ? (expectedPackets + 1) / 2 : expectedPackets / 2;
            System.out.println(MARKER + "_OBSERVED_PAYMENT id=" + source.id() + " naturalTicks=" + elapsed
                + " paid=" + paid[0] + " retained=" + retained + " packets=" + packets[0]
                + " plus/minus=" + positive[0] + "/" + negative[0]);
            require(elapsed >= expectedDuration && runtime.state().phase() == ProcessingPhase.IDLE
                && paid[0] == expectedPaid && retained == expectedPaid - expectedWork
                && packets[0] == expectedPackets && positive[0] == expectedPositive
                && negative[0] == expectedPackets - expectedPositive && paid[0]-retained==expectedWork,
                "actual signed source work/time not conserved");
            for(int i=0;i<12;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"unpaid input remained "+i);
            for(int i=13;i<24;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"unexpected output "+i);
            menu[0].clicked(12,0,ClickType.PICKUP,player);
            require(ItemStack.matches(menu[0].getCarried(),output)&&menu[0].getSlot(12).getItem().isEmpty(),"wrong actual paid output");
            var obtained=menu[0].getCarried().copy();menu[0].setCarried(ItemStack.EMPTY);
            menu[0].clicked(12,0,ClickType.PICKUP,player);
            require(menu[0].getCarried().isEmpty()&&outputsEmpty(menu[0])&&player.getInventory().add(obtained),"duplicate/lost source output");
        }).thenIdle(5).thenExecute(() -> {
            long retained = runtime.energyBuffer().storedUnits();
            require(runtime.state().phase() == ProcessingPhase.IDLE && outputsEmpty(menu[0])
                && retained == paid[0] - expectedWork, "unexpected repeat processing or excess energy loss");
            System.out.println(MARKER + "_PAID id=" + source.id() + " actualSource=" + RECIPE
                + " naturalTicks=" + elapsedTicks[0] + " sourceDuration=" + expectedDuration
                + " sourceRate=" + rate + " energyFamily=EU paid=" + paid[0] + " retained=" + retained
                + " used=" + (paid[0] - retained) + " bottomPackets=" + packets[0]
                + " positive/negative=" + positive[0] + "/" + negative[0]
                + " consumedPearlDust=1 consumedBlazePowder=1 actualEnderEyeDust=1 duplicate=0 PASS");
            player.closeContainer();
        }).thenSucceed();
    }

    private static void put(BasicProcessingMenu menu,net.minecraft.server.level.ServerPlayer player,int slot,ItemStack input) {
        menu.setCarried(input.copy());
        menu.clicked(slot,0,ClickType.PICKUP,player);
        System.out.println(MARKER + "_INPUT slot=" + slot + " actualStack=" + menu.getSlot(slot).getItem()
            + " carried=" + menu.getCarried());
        require(menu.getCarried().isEmpty()&&ItemStack.matches(menu.getSlot(slot).getItem(),input),"actual source input rejected "+slot);
    }
    private static void requireIdleUnpaid(ProcessingPhase phase,long stored,BasicProcessingMenu menu,ItemStack pearl) {
        require(phase==ProcessingPhase.IDLE&&stored==0&&ItemStack.matches(menu.getSlot(0).getItem(),pearl)
            &&outputsEmpty(menu),"missing/wrong pair paid or produced output");
    }
    private static boolean outputsEmpty(BasicProcessingMenu menu) {
        for(int i=12;i<24;i++)if(!menu.getSlot(i).getItem().isEmpty())return false;
        return true;
    }
    private static void require(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
}
