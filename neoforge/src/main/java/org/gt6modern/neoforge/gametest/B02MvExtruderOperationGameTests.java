// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02MvExtruderOperationGameTests {
    private static final MaterialId TUNGSTENSTEEL = MaterialId.gt6Modern("tungstensteel");
    private static final int OUTPUT = 12;
    private static final long RATE = 96;
    private static final long LOW_RATE = 64;

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 2400)
    public void extrudeFullTungstensteelGearAtNamedInvarTier(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var fixture=gearFixture(helper,player);
        var lowPos=helper.absolutePos(new BlockPos(1,1,3));
        var invarPos=helper.absolutePos(new BlockPos(3,1,3));
        var paidExtruder=craftMvExtruder(helper,player);
        var paidDie=craftGearDie(helper,player);
        require(ItemStack.matches(fixture.die(),paidDie),"actual paid die is not the exact 10023 catalyst");
        var low=place(helper,player,lowPos,item("machine/basic_processing/20201"));
        var invar=place(helper,player,invarPos,paidExtruder);
        var lowHeat=bottomHeat(helper,lowPos);
        require(low.basicProcessing().config().maximumInputUnits()==LOW_RATE
            &&invar.basicProcessing().config().maximumInputUnits()>=RATE,"named machine tier limits differ from source comparison");
        verifyPaidGear(helper,player,invar,fixture,paidDie,new LowControl(low,lowPos,lowHeat));
    }

    public static void verifyPlacedHigherExtruder(GameTestHelper helper,int id,int nominal,ServerPlayer player,BlockPos relative) {
        var host=MachineBlockEntities.machine(helper,relative);
        var config=host.basicProcessing().config();
        require(host.entry().legacyId()==id&&!player.getAbilities().instabuild
            &&config.recipeMapId().equals(RecipeMapId.gt6Modern("extruder"))
            &&config.acceptedEnergyType().equals(StarterEnergyTypes.HEAT)
            &&config.minimumInputUnits()==nominal/2&&config.recommendedInputUnits()==nominal&&config.maximumInputUnits()==nominal*2,
            "actual higher Extruder source tier mismatch");
        var fixture=gearFixture(helper,player);
        var paidDie=craftGearDie(helper,player);
        require(ItemStack.matches(fixture.die(),paidDie),"actual paid die is not the exact 10023 catalyst");
        verifyPaidGear(helper,player,host,fixture,paidDie,null);
    }

    private record GearFixture(ItemStack ingots,ItemStack die,ItemStack gear,RecipeId recipe,int duration) {}
    private record LowControl(MachineBlockEntity host,BlockPos pos,Gt6EnergyHandler heat) {}

    private static GearFixture gearFixture(GameTestHelper helper,ServerPlayer player) {
        var ingots=MaterialFormStacks.create(TUNGSTENSTEEL,"ingot",4);
        var die=item("standalone_multi_item_technological_10023");
        var gear=MaterialFormStacks.create(TUNGSTENSTEEL,"gear_gt",1);
        require(!ingots.isEmpty()&&!die.isEmpty()&&!gear.isEmpty()&&count(player,gear)==0,
            "material, actual 10023 die or exact gear prerequisite missing");
        var adapter=new ItemStackRecipeAdapter();var registries=helper.getLevel().registryAccess();
        var inputs=List.of(ingots,die).stream().map(stack->adapter.toRecipeInput(stack,registries).orElseThrow()).toList();
        var recipe=UniversalProcessingRecipeManager.instance().index(registries)
            .findMachineDriven(RecipeMapId.gt6Modern("extruder"),0,inputs,List.of(),RATE)
            .orElseThrow(()->new GameTestAssertException("missing real gear extrusion recipe")).recipe();
        require(recipe.energy().unitsPerTick()==RATE&&recipe.itemOutputs().size()==1
            &&ItemStack.matches(gear,adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(),registries)),
            "published recipe must be the exact 96 HU/t tungstensteel gear");
        int duration=Math.toIntExact(recipe.durationTicks());
        require(duration==2158,"unexpected named recipe duration: "+duration);
        return new GearFixture(ingots,die,gear,recipe.id(),duration);
    }

    private static void verifyPaidGear(GameTestHelper helper,ServerPlayer player,MachineBlockEntity host,
            GearFixture fixture,ItemStack paidDie,LowControl low) {
        var level=helper.getLevel();var pos=host.getBlockPos();var heat=bottomHeat(helper,pos);
        var runtime=host.basicProcessing();var ingots=fixture.ingots();var die=fixture.die();var gear=fixture.gear();
        int duration=fixture.duration();
        for(var side:Direction.values())if(side!=Direction.DOWN)
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side)==null,"wrong Extruder heat face "+side);
        require(heat.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,96,1),false).acceptedPackets()==0
            &&runtime.energyBuffer().storedUnits()==0,"wrong Extruder energy family debited");
        long[] lowAccepted={0},accepted={0},startTick={0},lastTick={0},lastProgress={0};
        BasicProcessingMenu[] menu=new BasicProcessingMenu[1];
        helper.startSequence().thenIdle(2).thenExecute(()->{
            if(low!=null){
                load(player,low.pos(),ingots,die.copy());player.closeContainer();
            }
            menu[0]=load(player,pos,ingots,paidDie);
        }).thenWaitUntil(()->{
            var plan=runtime.state();require(plan.phase()==ProcessingPhase.PROCESSING,"waiting actual gear plan");
            require(plan.selectedRecipeId().orElseThrow().equals(fixture.recipe())&&plan.batchCount()==1
                &&plan.durationTicks()==duration&&plan.energyUnitsPerTick()==RATE&&plan.progressTicks()==0,
                "actual Extruder gear plan changed");
            startTick[0]=host.observedServerTicks();lastTick[0]=startTick[0];
        }).thenExecuteFor(duration+2,()->{
            if(low!=null){
                lowAccepted[0]+=receive(low.heat(),LOW_RATE);
                var lowInventory=low.host().basicProcessing().inventory();
                require(level.getBlockEntity(low.pos())==low.host()&&lowInventory.getStackInSlot(OUTPUT).isEmpty()
                    &&ItemStack.matches(ingots,lowInventory.getStackInSlot(0))
                    &&ItemStack.matches(die,lowInventory.getStackInSlot(1)),
                    "20201 at its own safe limit produced or debited material");
            }
            long remaining=RATE*duration-accepted[0];
            if(remaining>0){
                var active=runtime.state();long now=host.observedServerTicks();
                require(active.phase()==ProcessingPhase.PROCESSING&&active.progressTicks()>=lastProgress[0]
                    &&active.progressTicks()-lastProgress[0]<=now-lastTick[0],"gear progression exceeded natural ticks");
                lastProgress[0]=active.progressTicks();lastTick[0]=now;
                long before=runtime.energyBuffer().storedUnits();
                long units=receive(heat,Math.min(RATE,remaining));
                require(runtime.energyBuffer().storedUnits()-before==units,"actual Extruder heat debit changed");
                accepted[0]+=units;
            }
        }).thenWaitUntil(()->require(ItemStack.matches(gear,menu[0].getSlot(OUTPUT).getItem()),
            "waiting for exactly one tungstensteel gear")).thenExecute(()->{
            require((low==null||lowAccepted[0]>0)&&count(player,gear)==0,"low-tier comparison was not powered or premature payout");
            long elapsed=host.observedServerTicks()-startTick[0];
            require(level.getBlockEntity(pos)==host&&accepted[0]==RATE*duration&&elapsed>=duration
                &&runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0
                &&menu[0].getSlot(0).getItem().isEmpty()&&ItemStack.matches(die,menu[0].getSlot(1).getItem()),
                "Extruder heat, natural ticks or exact input/catalyst conservation failed");
            require(!menu[0].quickMoveStack(player,OUTPUT).isEmpty()
                &&menu[0].quickMoveStack(player,OUTPUT).isEmpty()&&count(player,gear)==1,
                "survival output pickup must yield exactly one gear, no duplicate");
            System.out.println("B02_EXTRUDER_ACQUIRED_RUNTIME id="+host.entry().legacyId()+" recipe="+fixture.recipe()
                +" naturalTicks="+elapsed+" rate="+RATE+" paidHU="+accepted[0]
                +" retainedHU=0 consumedIngots=4 retainedCatalyst=10023 paidGear=1 duplicate=0");
            player.closeContainer();
        }).thenSucceed();
    }

    private static ItemStack craftGearDie(GameTestHelper helper, ServerPlayer player) {
        var menu = openWorkbench(helper, player);
        var carbide = form("tungsten_carbide", "plate_double");
        var cutter = tool("wirecutter");
        menu.getSlot(1).set(tool("hardhammer"));
        menu.getSlot(2).set(tool("file"));
        menu.getSlot(5).set(carbide.copy());
        require(menu.getSlot(0).getItem().isEmpty(), "missing cutter must not make the empty extruder shape");
        menu.getSlot(4).set(cutter);
        menu.getSlot(5).set(form("tungsten_carbide", "plate"));
        require(menu.getSlot(0).getItem().isEmpty(), "a single plate must not pay for the empty extruder shape");
        menu.getSlot(5).set(carbide);
        var emptyShape = takePaid(player, menu, item("standalone_multi_item_technological_10000"),
            new int[]{5}, new int[]{1, 2, 4});
        var wornCutter = takeTool(player, menu, 4);
        player.closeContainer();

        var ring = openWorkbench(helper, player);
        insertCraftingInput(player, ring, 5, emptyShape);
        insertCraftingInput(player, ring, 8, wornCutter);
        var intermediate = takePaid(player, ring, item("standalone_multi_item_technological_10004"),
            new int[]{5}, new int[]{8});
        var twiceWornCutter = takeTool(player, ring, 8);
        player.closeContainer();

        var gear = openWorkbench(helper, player);
        insertCraftingInput(player, gear, 5, intermediate);
        insertCraftingInput(player, gear, 1, twiceWornCutter);
        var paidDie = takePaid(player, gear, item("standalone_multi_item_technological_10023"),
            new int[]{5}, new int[]{1});
        player.closeContainer();
        return paidDie;
    }

    private static ItemStack takeTool(ServerPlayer player, CraftingMenu menu, int slot) {
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        var usedTool = menu.getCarried();
        require(!usedTool.isEmpty() && menu.getSlot(slot).getItem().isEmpty(), "actual worn cutter was not returned");
        menu.setCarried(ItemStack.EMPTY);
        return usedTool;
    }

    private static void insertCraftingInput(ServerPlayer player, CraftingMenu menu, int slot, ItemStack actual) {
        var expected = actual.copy();
        menu.setCarried(actual);
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty() && ItemStack.matches(expected, menu.getSlot(slot).getItem()),
            "workbench did not receive the actual carried part or tool");
    }

    private static ItemStack craftMvExtruder(GameTestHelper helper, ServerPlayer player) {
        var menu = openWorkbench(helper, player);
        var bladePlates = new int[]{2, 4, 6, 8};
        for (int slot : bladePlates) menu.getSlot(slot).set(form("tungsten_carbide", "plate"));
        menu.getSlot(1).set(tool("wrench"));
        menu.getSlot(3).set(tool("hardhammer"));
        menu.getSlot(7).set(tool("file"));
        require(menu.getSlot(0).getItem().isEmpty(), "missing cutter must not craft a blade");
        menu.getSlot(9).set(tool("wirecutter"));
        menu.getSlot(8).set(form("invar", "plate"));
        require(menu.getSlot(0).getItem().isEmpty(), "foreign plate must not make a carbide blade");
        menu.getSlot(8).set(form("tungsten_carbide", "plate"));
        var blade = takePaid(player, menu, form("tungsten_carbide", "tool_head_buzz_saw"),
            bladePlates, new int[]{1, 3, 7, 9});

        // Recover the worn wrench from the blade workbench to pay for final assembly.
        menu.clicked(1, 0, ClickType.PICKUP, player);
        var wrench = menu.getCarried();
        require(!wrench.isEmpty(), "first wrench disappeared from the workbench");
        menu.setCarried(ItemStack.EMPTY);
        player.closeContainer();
        var assembly = openWorkbench(helper, player);
        assembly.getSlot(1).set(form("invar", "gear_gt"));
        assembly.getSlot(2).set(form("tungsten_carbide", "plate_double"));
        assembly.getSlot(4).set(form("tungsten_carbide", "plate_double"));
        assembly.getSlot(5).set(form("invar", "casing_machine_double"));
        assembly.getSlot(6).set(blade);
        assembly.getSlot(7).set(form("invar", "gear_gt"));
        assembly.getSlot(8).set(form("tungsten_carbide", "plate_double"));
        assembly.getSlot(9).set(form("diamond", "dust"));
        require(assembly.getSlot(0).getItem().isEmpty(), "missing wrench must not assemble 20202");
        assembly.getSlot(3).set(wrench);
        assembly.getSlot(2).set(form("tungsten_carbide", "plate"));
        require(assembly.getSlot(0).getItem().isEmpty(), "single plate must not substitute for the double plate");
        assembly.getSlot(2).set(form("tungsten_carbide", "plate_double"));
        var extruder = takePaid(player, assembly, item("machine/basic_processing/20202"),
            new int[]{1, 2, 4, 5, 6, 7, 8, 9}, new int[]{3});
        player.closeContainer();
        return extruder;
    }

    private static CraftingMenu openWorkbench(GameTestHelper helper, ServerPlayer player) {
        var level = helper.getLevel();
        var bench = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(bench, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(bench.getCenter().add(1, 0, 0));
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(bench.getCenter().add(0, .5, 0), Direction.UP, bench, false));
        require(player.containerMenu instanceof CraftingMenu, "survival workbench did not open");
        return (CraftingMenu) player.containerMenu;
    }


    private static ItemStack takePaid(ServerPlayer player, CraftingMenu menu, ItemStack expected,
            int[] consumables, int[] tools) {
        long[] wear = java.util.Arrays.stream(tools).mapToLong(i -> damage(menu.getSlot(i).getItem())).toArray();
        require(!expected.isEmpty() && ItemStack.matches(expected, menu.getSlot(0).getItem()),
            "pinned source recipe did not produce the expected preview " + expected.getItem());
        menu.clicked(0, 0, ClickType.PICKUP, player);
        var paid = menu.getCarried();
        require(ItemStack.matches(expected, paid), "actual workbench take did not pay for " + expected.getItem());
        menu.setCarried(ItemStack.EMPTY);
        for (int slot : consumables) require(menu.getSlot(slot).getItem().isEmpty(), "unpaid input in slot " + slot);
        for (int i = 0; i < tools.length; i++) require(damage(menu.getSlot(tools[i]).getItem()) > wear[i],
            "crafting tool did not pay wear in slot " + tools[i]);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "paid recipe produced another output from the spent grid");
        return paid;
    }

    private static ItemStack form(String metal, String form) {
        var result = MaterialFormStacks.create(MaterialId.gt6Modern(metal), form, 1);
        require(!result.isEmpty(), "missing exact material form " + metal + "/" + form);
        return result;
    }

    private static ItemStack tool(String name) {
        var stack = item("standalone_tool_" + name);
        var steel = MaterialId.gt6Modern("steel");
        ToolItemStateAdapter.write(stack, new ToolItemState(1, steel, steel, 1_000_000, 0, 0, 0, 0, "default"));
        return stack;
    }

    private static long damage(ItemStack stack) {
        return ToolItemStateAdapter.read(stack).orElseThrow().damage();
    }

    private static MachineBlockEntity place(GameTestHelper helper, ServerPlayer player, BlockPos pos, ItemStack item) {
        var level = helper.getLevel();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var support = pos.below();
        var hit = new BlockHitResult(support.getCenter().add(0, .5, 0), Direction.UP, support, false);
        require(item.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, item, hit)).consumesAction()
            && player.getMainHandItem().isEmpty() && level.getBlockEntity(pos) instanceof MachineBlockEntity,
            "survival placement failed to spend its exact machine item");
        return (MachineBlockEntity) level.getBlockEntity(pos);
    }

    private static Gt6EnergyHandler bottomHeat(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var heat = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN);
        require(heat != null && heat.energyType().equals(StarterEnergyTypes.HEAT), "bottom HU receiver missing");
        return heat;
    }

    private static BasicProcessingMenu load(ServerPlayer player, BlockPos pos, ItemStack ingots, ItemStack die) {
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
        require(player.containerMenu instanceof BasicProcessingMenu, "source extruder menu did not open");
        var menu = (BasicProcessingMenu) player.containerMenu;
        var parts = List.of(ingots, die);
        for (int i = 0; i < parts.size(); i++) {
            var carried = parts.get(i);
            var expected = carried.copy();
            menu.setCarried(i == 0 ? carried.copy() : carried);
            menu.clicked(i, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty() && ItemStack.matches(expected, menu.getSlot(i).getItem()),
                "source extruder rejected survival input slot " + i);
        }
        return menu;
    }

    private static long receive(Gt6EnergyHandler heat, long units) {
        var result = heat.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 1, units), false);
        require(!result.overcharged() && result.acceptedPackets() <= units, "inadmissible bottom HU transfer");
        return result.acceptedPackets();
    }

    private static int count(ServerPlayer player, ItemStack expected) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            var stack = player.getInventory().getItem(slot);
            if (ItemStack.isSameItemSameComponents(stack, expected)) count += stack.getCount();
        }
        return count;
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("gt6modern", path)));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
