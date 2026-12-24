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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Source-paid Titanium tier-three workbench acquisition and actual obtained-host processing. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02TitaniumCoreAcquisitionGameTests {
    private record Shape(int id,String grid,String casing,String small) {}
    private record Payment(String status,ItemStack machine) {}
    private static final String DOUBLE="casing_machine_double";
    private static final List<Shape> ORE_WOOD=List.of(
        new Shape(20013,"GDGhMw   ",DOUBLE,"gear_gt_small"),
        new Shape(20023,"DMDhSw   ",DOUBLE,"spring"),
        new Shape(20043,"TDSdMG   ",DOUBLE,"gear_gt_small"),
        new Shape(20053,"WxWRMRSwS",DOUBLE,"spring"),
        new Shape(20063,"DGSwMS   ",DOUBLE,"gear_gt_small"));
    private static final List<Shape> FORMING=List.of(
        new Shape(20103,"PPRwMS   ",DOUBLE,"spring"),
        new Shape(20113,"Gh M  Gw ",DOUBLE,"gear_gt_small"),
        new Shape(20123,"wS GMG Sh",DOUBLE,"gear_gt_small"),
        new Shape(20133,"wG GMG Gh",DOUBLE,"gear_gt_small"),
        new Shape(20143,"SSSwGhSMS","casing_machine_quadruple","gear_gt_small"),
        new Shape(20153,"SGSwMh   ","casing_machine","gear_gt_small"));

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=240)
    public void paidTitaniumOreWoodSourceWorkbench(GameTestHelper helper) { run(helper,ORE_WOOD); }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=240)
    public void paidTitaniumFormingSourceWorkbench(GameTestHelper helper) { run(helper,FORMING); }

    private static void run(GameTestHelper helper,List<Shape> shapes) {
        var player=B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table=helper.absolutePos(new BlockPos(1,1,1));var level=helper.getLevel();
        level.setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1,0,0));
        player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0,.5,0),Direction.UP,table,false));
        require(player.containerMenu instanceof CraftingMenu,"actual survival workbench not open");
        var menu=(CraftingMenu)player.containerMenu;
        var absent=new ArrayList<String>();
        for(var shape:shapes) {
            require(probe(helper,player,menu,shape,"steel",shape.id()-1).status().equals("PASS"),"paid steel control failed "+(shape.id()-1));
            rejectWrongCasing(helper,player,menu,shape);
            if(shape.id()==20063)rejectWrongSawHead(helper,player,menu,shape);
            String result=probe(helper,player,menu,shape,"titanium",shape.id()).status();
            if(!result.equals("PASS"))absent.add(shape.id()+":"+result);
        }
        player.closeContainer();
        require(absent.isEmpty(),"legal titanium source workbench routes absent/conflicting with paid steel controls "+absent);
        helper.succeed();
    }

    private static Payment probe(GameTestHelper helper,ServerPlayer player,CraftingMenu menu,Shape shape,String material,int id) {
        var before=fill(helper,menu,shape,material,-1,ItemStack.EMPTY);
        var expected=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/basic_processing/"+id));
        require(expected!=Items.AIR,"missing registered identity "+id);
        var preview=menu.getSlot(0).getItem();
        unchanged(menu,before,"preview debited "+id);
        String result;
        ItemStack acquired=ItemStack.EMPTY;
        if(preview.isEmpty()) {
            menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().isEmpty(),"empty preview produced output "+id);
            unchanged(menu,before,"absent preview debited "+id);
            result="ABSENT_NO_DEBIT";
        } else if(!preview.is(expected)) {
            result="OTHER_PREVIEW:"+BuiltInRegistries.ITEM.getKey(preview.getItem());
        } else {
            menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().is(expected)&&menu.getCarried().getCount()==1,"wrong single paid result "+id);
            acquired=menu.getCarried().copy();
            menu.setCarried(ItemStack.EMPTY);
            for(int slot=0;slot<9;slot++) {
                char symbol=shape.grid().charAt(slot);var remain=menu.getSlot(slot+1).getItem();
                if("hwdx".indexOf(symbol)>=0) {
                    var old=ToolItemStateAdapter.read(before.get(slot)).orElseThrow();
                    var now=ToolItemStateAdapter.read(remain).orElseThrow();
                    require(remain.is(before.get(slot).getItem())&&remain.getCount()==1
                        &&now.equals(old.use(symbol=='w'?800:400,true).orElseThrow()),"wrong actual tool wear "+id+" "+slot);
                } else require(remain.isEmpty(),"unpaid input "+id+" "+slot);
            }
            menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().isEmpty(),"unpaid repeated TAKE "+id);
            result="PASS";
        }
        clear(menu);
        System.out.println("B02_TITANIUM_CORE_ACQUISITION id="+id+" material="+material+" result="+result);
        return new Payment(result,acquired);
    }
    private static void rejectWrongCasing(GameTestHelper helper,ServerPlayer player,CraftingMenu menu,Shape shape) {
        int index=shape.grid().indexOf('M');require(index>=0,"missing source casing slot");
        var before=fill(helper,menu,shape,"titanium",index,form("steel",shape.casing()));
        require(menu.getSlot(0).getItem().isEmpty(),"wrong-tier casing preview "+shape.id());
        menu.clicked(0,0,ClickType.PICKUP,player);
        require(menu.getCarried().isEmpty(),"mixed grade payout "+shape.id());unchanged(menu,before,"mixed grade debit");
        clear(menu);System.out.println("B02_TITANIUM_CORE_REJECT id="+shape.id()+" noPreviewNoDebit=true");
    }
    private static void rejectWrongSawHead(GameTestHelper helper,ServerPlayer player,CraftingMenu menu,Shape shape){
        int slot=shape.grid().indexOf('G');
        var wrong=form("steel","tool_head_buzz_saw");
        require(!wrong.isEmpty(),"missing wrong saw fixture");
        var before=fill(helper,menu,shape,"titanium",slot,wrong);
        require(menu.getSlot(0).getItem().isEmpty(),"wrong Steel blade previewed Titanium Buzzsaw");
        menu.clicked(0,0,ClickType.PICKUP,player);
        require(menu.getCarried().isEmpty(),"wrong blade produced unpaid Buzzsaw");
        unchanged(menu,before,"wrong blade debit");clear(menu);
        System.out.println("B02_TITANIUM_CORE_REJECT id=20063 symbol=G noPreviewNoDebit=true");
    }
    private static List<ItemStack> fill(GameTestHelper helper,CraftingMenu menu,Shape shape,String material,int changed,ItemStack substitute) {
        require(shape.grid().length()==9,"source grid width "+shape.id());
        var before=new ArrayList<ItemStack>();
        for(int slot=0;slot<9;slot++) {
            char symbol=shape.grid().charAt(slot);
            var item=slot==changed?substitute.copy():component(helper,shape,material,symbol);
            require(symbol==' '||!item.isEmpty(),"fixture unavailable "+shape.id()+" "+material+" slot "+slot);
            before.add(item.copy());menu.getSlot(slot+1).set(item);
        }
        return before;
    }
    private static void unchanged(CraftingMenu menu,List<ItemStack> before,String message) {
        for(int i=0;i<9;i++)require(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),message+" "+i);
    }
    private static void clear(CraftingMenu menu) { for(int i=0;i<9;i++)menu.getSlot(i+1).set(ItemStack.EMPTY); }
    private static ItemStack component(GameTestHelper helper,Shape shape,String material,char c) {
        return switch(c) {
            case ' ' -> ItemStack.EMPTY;
            case 'w' -> tool(helper,"iron_wrench");
            case 'h' -> tool(helper,"iron_hardhammer");
            case 'd' -> tool(helper,"iron_screwdriver");
            case 'x' -> tool(helper,"iron_wirecutter");
            case 'M' -> form(material,shape.casing());
            case 'G' -> shape.id()==20063?form("cobalt_brass","tool_head_buzz_saw"):form(material,"gear_gt");
            case 'D' -> switch(shape.id()) {
                case 20013 -> form("diamond","plate_gem");
                case 20023 -> new ItemStack(Items.DIAMOND);
                case 20043 -> form("diamond","plate_gem_tiny");
                case 20063 -> form("diamond","dust");
                default -> throw new IllegalArgumentException("unknown source diamond slot");
            };
            case 'S' -> form(material,shape.small());
            case 'T' -> form(material,"screw");
            case 'W' -> form(material,"wire_fine");
            case 'R' -> form(material,"stick");
            case 'P' -> form(material,"plate_quintuple");
            default -> throw new IllegalArgumentException("unknown source component "+c);
        };
    }
    private static ItemStack form(String material,String form) {return form(material,form,1);}
    private static ItemStack form(String material,String form,int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,count);
    }
    private static ItemStack tool(GameTestHelper helper,String name) {
        var level=helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/"+name)).orElseThrow()
            .value().getResultItem(level.registryAccess()).copy();
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTitaniumShredderGrindsRefinedCopper(GameTestHelper h){
        process(h,20013,item("copper_crushed_centrifuged_tiny",1),
            List.of(item("copper_tiny_dust",1),item("copper_dust_div72",3)),16,16,false,null);
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=400)
    public void paidTitaniumCrusherCrushesCopperOre(GameTestHelper h){
        process(h,20023,new ItemStack(Items.COPPER_ORE),List.of(item("copper_crushed",2)),128,16,false,null);
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTitaniumLatheMakesOakSticks(GameTestHelper h){
        process(h,20043,new ItemStack(Blocks.OAK_PLANKS),List.of(form("oak","stick",2)),16,16,false,null);
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=2200)
    public void paidTitaniumSifterSiftsCopperPebbles(GameTestHelper h){
        process(h,20053,form("copper","pebbles"),List.of(form("copper","dust",3)),1536,16,false,null);
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=600)
    public void paidTitaniumBuzzsawCutsRedstoneAlloy(GameTestHelper h){
        process(h,20063,form("redstone_alloy","plate_gem"),List.of(form("redstone_alloy","plate_gem_tiny",8),
            form("redstone_alloy","dust_tiny")),256,32,true,null);
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=500)
    public void paidTitaniumCompressorMakesDensePlate(GameTestHelper h){
        process(h,20103,form("bronze","plate",9),List.of(form("bronze","plate_dense")),144,16,false,"forming/handlers_228/bronze");
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=2600)
    public void paidTitaniumRollingMillMakesSteelPlate(GameTestHelper h){
        var steel=org.gt6modern.core.recipe.rule.RuleMaterialProfiles.require(MaterialId.gt6Modern("steel"));
        boolean easy=steel.hasProperty("FURNACE")||steel.hasProperty("SOFT");
        process(h,20113,form("steel","ingot"),List.of(form("steel","plate")),easy?16:256L*(steel.toolQuality()+1),
            16,false,"forming/handlers_"+(easy?276:264)+"/steel");
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTitaniumRollBenderMakesCurvedPlate(GameTestHelper h){
        process(h,20123,form("bronze","plate"),List.of(form("bronze","plate_curved")),16,16,false,"forming/handlers_303/bronze");
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTitaniumRollFormerMakesRails(GameTestHelper h){
        process(h,20133,form("bronze","plate"),List.of(form("bronze","rail_gt",4)),16,16,false,"forming/handlers_316/bronze");
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTitaniumClusterMillMakesFoil(GameTestHelper h){
        process(h,20143,form("bronze","plate"),List.of(form("bronze","foil",4)),16,16,false,"forming/handlers_311/bronze");
    }
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=300)
    public void paidTitaniumWiremillMakesCopperWire(GameTestHelper h){
        process(h,20153,form("copper","ingot"),List.of(item("transport/electric_wire/28350",2)),16,16,false,null);
    }

    private static void process(GameTestHelper helper, int id, ItemStack input, List<ItemStack> outputs,
            long duration, long rate, boolean waterInput, String recipePath) {
        var shape = java.util.stream.Stream.concat(ORE_WOOD.stream(),FORMING.stream()).filter(s->s.id()==id).findFirst().orElseThrow();
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        use(player, table);
        require(player.containerMenu instanceof CraftingMenu, "survival workbench not opened");
        var payment = probe(helper, player, (CraftingMenu) player.containerMenu, shape, "titanium", id);
        require(payment.status().equals("PASS"), "Titanium assembly not paid " + id);
        player.closeContainer();

        var rel = new BlockPos(3, 1, 3);
        var pos = helper.absolutePos(rel);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, payment.machine());
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(payment.machine().getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, payment.machine(), hit)).consumesAction()
            && player.getMainHandItem().isEmpty(), "placement did not spend acquired machine " + id);

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            use(player, pos);
            require(player.containerMenu instanceof BasicProcessingMenu, "actual machine menu not opened " + id);
            var menu = (BasicProcessingMenu) player.containerMenu;
            var host = MachineBlockEntities.machine(helper, rel);
            var runtime = host.basicProcessing();
            require(!input.isEmpty() && outputs.stream().noneMatch(ItemStack::isEmpty), "missing processing fixture");
            menu.setCarried(input.copy());
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty() && ItemStack.matches(input, menu.getSlot(0).getItem()), "input rejected");
            if (waterInput) {
                var fluid = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
                require(fluid != null && fluid.fill(new FluidStack(Fluids.WATER, 256), FluidAction.EXECUTE) == 256,
                    "cutter rejected water");
            }
            var side = switch (id) {
                case 20013,20103 -> host.facing().getClockWise();
                case 20043 -> Direction.DOWN;
                default -> host.facing().getOpposite();
            };
            var energy = id == 20023 || id == 20053 || id == 20103 ? StarterEnergyTypes.KINETIC_PUSH : StarterEnergyTypes.KINETIC_ROTATION;
            var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
            require(port != null && port.energyType().equals(energy)
                && level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, host.facing()) == null,
                "incorrect input power port");
            var opposite = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side.getOpposite());
            require(id == 20013 ? opposite != null && opposite.energyType().equals(energy) : opposite == null,
                "incorrect opposite power port");
            require(runtime.config().minimumInputUnits() == 256 && runtime.config().recommendedInputUnits() == 512
                && runtime.config().maximumInputUnits() == 1024, "tier three packet contract");
            long[] paid = {0};
            String[] selected = {null};
            long total = Math.multiplyExact(duration, rate);
            helper.startSequence().thenWaitUntil(() -> {
                var state = runtime.state();
                require(state.phase() == ProcessingPhase.PROCESSING, "no source processing plan");
                require(state.batchCount() == 1 && state.durationTicks() == duration && state.energyUnitsPerTick() == rate,
                    "unexpected selected source plan " + state);
                selected[0] = state.selectedRecipeId().orElseThrow().toString();
                if(recipePath!=null)require(selected[0].equals("gt6modern:"+recipePath),"wrong source route "+selected[0]);
            }).thenWaitUntil(() -> {
                if (outputsMatch(menu, outputs)) return;
                if (paid[0] < total && runtime.energyBuffer().storedUnits() < rate) {
                    boolean irrelevant=runtime.energyBuffer().family().sizeIrrelevant();
                    long packetSize=irrelevant?1:512,packetCount=irrelevant?512:1;
                    var receipt=port.receive(new EnergyPacket(energy,packetSize,packetCount),false);
                    require(receipt.acceptedPackets()>0 && !receipt.overcharged(),"lawful tier three packet refused");
                    paid[0]+=receipt.acceptedPackets()*packetSize;
                }
                require(false, "waiting for paid outputs " + id);
            }).thenExecute(() -> {
                require(menu.getSlot(0).getItem().isEmpty() && runtime.state().phase() == ProcessingPhase.IDLE,
                    "paid batch did not finish exactly once");
                require(paid[0] - runtime.energyBuffer().storedUnits() == total, "energy not conserved");
                if (waterInput) {
                    var tank = runtime.fluids().inputView();
                    for (int i = 0; i < tank.getTanks(); i++)
                        require(tank.getFluidInTank(i).isEmpty(), "water not fully spent");
                }
                for (int slot = 12; slot < 24; slot++) {
                    if (!menu.getSlot(slot).getItem().isEmpty()) {
                        var expected = menu.getSlot(slot).getItem().copy();
                        menu.clicked(slot, 0, ClickType.PICKUP, player);
                        require(ItemStack.matches(expected, menu.getCarried()) && menu.getSlot(slot).getItem().isEmpty(),
                            "wrong payout " + id);
                        require(player.getInventory().add(menu.getCarried().copy()), "player inventory full");
                        menu.setCarried(ItemStack.EMPTY);
                    }
                    menu.clicked(slot, 0, ClickType.PICKUP, player);
                    require(menu.getCarried().isEmpty(), "repeat payout " + id);
                }
                System.out.println("B02_TITANIUM_CORE_PROCESS id=" + id + " recipe=" + selected[0]
                    + " duration=" + duration + " rate=" + rate + " paid=" + paid[0] + " outputs=" + outputs);
                player.closeContainer();
            }).thenSucceed();
        });
    }

    private static boolean outputsMatch(BasicProcessingMenu menu, List<ItemStack> expected) {
        var actual = new ArrayList<ItemStack>();
        for (int slot = 12; slot < 24; slot++) {
            if (!menu.getSlot(slot).getItem().isEmpty()) actual.add(menu.getSlot(slot).getItem());
        }
        return actual.size() == expected.size()
            && expected.stream().allMatch(stack -> actual.stream().anyMatch(value -> ItemStack.matches(stack, value)));
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
    }

    private static ItemStack item(String path, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path)), count);
    }

    private static void require(boolean condition,String message) {if(!condition)throw new GameTestAssertException(message);}
}
