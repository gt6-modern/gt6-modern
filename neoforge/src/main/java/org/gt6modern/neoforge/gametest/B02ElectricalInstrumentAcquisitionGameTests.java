// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.Collections;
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
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Parts, legal T6 circuits and energy traffic are supplied interfaces, not new upstream chains. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ElectricalInstrumentAcquisitionGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String METER="gt6modern:standalone_multi_item_random_tools_10003";
    private static final String COMPACT="gt6modern:standalone_multi_item_technological_12141";

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void paidElectrometerAndT6FeedRealB04ElectricSensor(GameTestHelper helper) {
        var b=bench(helper);var supplied=driver(b);var state=ToolItemStateAdapter.read(supplied).orElseThrow();
        var made=take(b,"b02/handheld_electrometer",meter("copper",30306,supplied),METER,7);
        require(ToolItemStateAdapter.read(made.tool).orElseThrow().equals(state.use(400,true).orElseThrow()),"screwdriver state/wear changed");
        var saved=made.tool.save(helper.getLevel().registryAccess());
        require(ItemStack.matches(made.tool,ItemStack.parseOptional(helper.getLevel().registryAccess(),(net.minecraft.nbt.CompoundTag)saved)),"paid screwdriver reload changed state");
        b.player.getInventory().setItem(10,made.tool);
        feedSensor(b,made.output,false);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void paidCompactLvWithTinAndT6FeedsRealB04LaserSensor(GameTestHelper helper) {
        var b=bench(helper);var made=take(b,"b02/compact_lv_sensor",compact(new ItemStack(Items.QUARTZ),30306),COMPACT,-1);
        require(!made.output.has(Gt6DataComponents.TOOL_STATE.get()),"compact component acquired tool state");
        var saved=made.output.save(helper.getLevel().registryAccess());
        require(ItemStack.matches(made.output,ItemStack.parseOptional(helper.getLevel().registryAccess(),(net.minecraft.nbt.CompoundTag)saved)),"paid compact reload changed identity");
        feedSensor(b,made.output,true);
    }

    private static void feedSensor(Bench b,ItemStack actual,boolean laser) {
        require(!actual.has(Gt6DataComponents.TOOL_STATE.get()),"manufactured component must be stateless");
        var grid=empty();for(int i:new int[]{0,2,6,8})grid.set(i,part("wire_fine","red_alloy"));
        grid.set(1,new ItemStack(Items.GLASS));grid.set(7,part("plate_double","tin_alloy"));grid.set(4,actual);
        for(int i:new int[]{3,5})grid.set(i,laser?part("wire_fine","copper"):resolved("copper","wire_gt01"));
        var paid=take(b,"b04/sensor/"+(laser?"laserometer":"electrometer"),grid,"gt6modern:machine/sensor/"+(laser?31021:31015),-1);
        require(actual.isEmpty(),"B04 did not consume actual manufactured component");
        var wire=b.helper.absolutePos(new BlockPos(3,2,3));var sensor=wire.south();var battery=wire.east();var lamp=sensor.south();
        var level=b.helper.getLevel();
        level.setBlockAndUpdate(wire,block(laser?"gt6modern:transport/laser_wire/24900":"gt6modern:transport/electric_cable/28066").defaultBlockState());
        level.setBlockAndUpdate(battery,block("gt6modern:machine/battery_box/"+(laser?14500:14000)).defaultBlockState().setValue(BlockStateProperties.FACING,Direction.EAST));
        level.setBlockAndUpdate(lamp,Blocks.REDSTONE_LAMP.defaultBlockState());
        place(b,paid.output,sensor);
        var be=(MachineBlockEntity)level.getBlockEntity(sensor);be.setSensorFacings(Direction.SOUTH,Direction.NORTH);
        while(be.sensorState().mode()!=SensorMode.GREATER)be.sensorState().cycleMode();
        // Repeated known traffic crosses the existing real wire and battery. The
        // observer waits for ordinary sensor ticks; it never writes a sensor reading.
        b.helper.startSequence().thenWaitUntil(()->{
            var sink=(PassiveBatteryBlockEntity)level.getBlockEntity(battery);long before=sink.energyStored();
            var cap=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,wire,Direction.WEST);
            require(cap!=null,"missing actual wire packet capability");
            var accepted=cap.receive(new EnergyPacket(laser?StarterEnergyTypes.LIGHT:StarterEnergyTypes.ELECTRICITY,laser?16:8,1),false);
            require(accepted.acceptedPackets()==1,"supplied traffic was not accepted");
            require(sink.energyStored()-before==(laser?16:7),"actual battery payment/loss changed");
            require(be.sensorReading().isPresent()&&be.sensorReading().get().value()==(laser?16:7),"waiting for actual sensor reading");
            require(be.sensorRedstoneOn(Direction.SOUTH)==15&&level.getBlockState(lamp).getValue(BlockStateProperties.LIT),"waiting for actual output/lamp");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE)
    public static void nativeMembersAndCircuitTiersPayWhileWrongInputsStayUntouched(GameTestHelper helper) {
        var b=bench(helper);
        for(String cu:List.of("copper","annealed_copper"))for(int tier=1;tier<=6;tier++) {
            var made=take(b,"b02/handheld_electrometer",meter(cu,30300+tier,driver(b)),METER,7);
            require(ToolItemStateAdapter.read(made.tool).orElseThrow().damage()==400,"each meter must pay400");
            require(b.player.getInventory().add(made.output)&&b.player.getInventory().add(made.tool),"paid meter/tool not retained");
        }
        int gemCount=0;
        for(var member:RuleMaterialProfiles.members("SiO2"))if(CatalogRecipeFormResolver.resolve(member.materialId(),"gem",1).isPresent()) {
            var made=take(b,"b02/compact_lv_sensor",compact(resolved(member.materialId().value().path(),"gem"),30306),COMPACT,-1);
            require(b.player.getInventory().add(made.output),"paid compact not retained");gemCount++;
        }
        require(gemCount==16,"SiO2 descriptor membership changed");
        for(int tier=1;tier<=6;tier++)require(recipe(b,"b02/compact_lv_sensor").matches(CraftingInput.of(3,3,compact(new ItemStack(Items.QUARTZ),30300+tier)),helper.getLevel()),"legal circuit tier rejected");
        var bad=new ArrayList<List<ItemStack>>();
        for(int slot=0;slot<9;slot++){var grid=meter("copper",30306,driver(b));grid.set(slot,ItemStack.EMPTY);bad.add(grid);}
        var wrongWire=meter("copper",30306,driver(b));wrongWire.set(1,part("wire_fine","tin"));bad.add(wrongWire);
        for(int slot:new int[]{0,3}){var grid=meter("copper",30306,driver(b));grid.set(slot,part(slot==0?"screw":"plate","steel"));bad.add(grid);}
        for(var wrong:List.of(item("gt6modern:form_plate"),part("ingot","steel_galvanized"))) {var grid=meter("copper",30306,driver(b));grid.set(3,wrong);bad.add(grid);}
        for(var wrong:List.of(new ItemStack(Items.REDSTONE),tech(30000))) {
            var grid=meter("copper",30306,driver(b));grid.set(4,wrong);bad.add(grid);
            grid=compact(new ItemStack(Items.QUARTZ),30306);grid.set(6,wrong.copy());bad.add(grid);
        }
        var noState=item("gt6modern:standalone_tool_screwdriver");
        var broken=driver(b);var state=ToolItemStateAdapter.read(broken).orElseThrow();ToolItemStateAdapter.write(broken,state.use(state.maximumDurability(),true).orElseThrow());
        var electric=driver(b);ToolItemStateAdapter.write(electric,new ToolItemState(1,state.primaryMaterialId(),state.secondaryMaterialId(),state.maximumDurability(),0,1000,1000,32,"screwdriver"));
        for(var wrong:List.of(noState,broken,electric,new ItemStack(Items.IRON_SHOVEL)))bad.add(meter("copper",30306,wrong));
        for(var wrong:List.of(resolved("copper","wire_gt01"),part("wire_fine","tin"),item("gt6modern:transport/electric_cable/28066"))) {
            var grid=compact(new ItemStack(Items.QUARTZ),30306);grid.set(4,wrong);bad.add(grid);
        }
        var plainPlate=compact(new ItemStack(Items.QUARTZ),30306);plainPlate.set(0,part("plate","steel_galvanized"));bad.add(plainPlate);
        var wrongGem=compact(new ItemStack(Items.DIAMOND),30306);bad.add(wrongGem);
        var missingGemData=compact(item("gt6modern:form_gem"),30306);bad.add(missingGemData);
        var mirror=compact(new ItemStack(Items.QUARTZ),30306);for(int row=0;row<3;row++)Collections.swap(mirror,row*3,row*3+2);bad.add(mirror);
        for(var grid:bad)reject(b,grid);
        require(b.player.getInventory().countItem(item(METER).getItem())==12&&b.player.getInventory().countItem(item(COMPACT).getItem())==16,"invalid attempts changed paid outputs");
        helper.succeed();
    }

    private record Bench(GameTestHelper helper,ServerPlayer player,CraftingMenu menu){}
    private record Paid(ItemStack output,ItemStack tool){}
    private static Bench bench(GameTestHelper h) {
        var p=GameTestPlayers.create(h);p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.getInventory().selected=8;
        var pos=h.absolutePos(new BlockPos(1,1,1));h.setBlock(new BlockPos(1,1,1),Blocks.CRAFTING_TABLE);p.setPos(pos.getCenter());
        var menu=new CraftingMenu(0,p.getInventory(),ContainerLevelAccess.create(h.getLevel(),pos));p.containerMenu=menu;return new Bench(h,p,menu);
    }
    private static CraftingRecipe recipe(Bench b,String id){return (CraftingRecipe)b.helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse("gt6modern:"+id)).orElseThrow().value();}
    private static ItemStack driver(Bench b){return recipe(b,"b02/iron_screwdriver").getResultItem(b.helper.getLevel().registryAccess()).copy();}
    private static void fill(Bench b,List<ItemStack> grid){for(int i=0;i<9;i++){require(b.menu.getSlot(i+1).getItem().isEmpty(),"overwriting input/remainder");b.menu.getSlot(i+1).set(grid.get(i));}}
    private static Paid take(Bench b,String id,List<ItemStack> grid,String output,int toolSlot) {
        fill(b,grid);require(recipe(b,id).matches(CraftingInput.of(3,3,grid),b.helper.getLevel()),"source recipe mismatch "+id);
        require(b.menu.getSlot(0).getItem().is(item(output).getItem()),"missing actual preview "+id);
        var before=grid.stream().map(ItemStack::copy).toList();b.menu.setCarried(new ItemStack(Items.BARRIER));b.menu.clicked(0,0,ClickType.PICKUP,b.player);
        require(b.menu.getCarried().is(Items.BARRIER),"blocked cursor changed");
        for(int i=0;i<9;i++)require(ItemStack.matches(before.get(i),b.menu.getSlot(i+1).getItem()),"blocked cursor spent input");
        b.menu.setCarried(ItemStack.EMPTY);b.menu.clicked(0,0,ClickType.PICKUP,b.player);var paid=b.menu.getCarried();b.menu.setCarried(ItemStack.EMPTY);
        require(paid.is(item(output).getItem())&&paid.getCount()==1,"actual paid output missing");ItemStack tool=ItemStack.EMPTY;
        for(int i=0;i<9;i++) {var left=b.menu.getSlot(i+1).getItem();if(i==toolSlot){require(ToolItemStateAdapter.read(left).isPresent(),"paid tool remainder missing");tool=left;}else require(left.isEmpty(),"material not consumed");b.menu.getSlot(i+1).set(ItemStack.EMPTY);}
        b.menu.clicked(0,0,ClickType.PICKUP,b.player);require(b.menu.getCarried().isEmpty(),"empty replay duplicated output");return new Paid(paid,tool);
    }
    private static void reject(Bench b,List<ItemStack> grid) {
        var before=grid.stream().map(ItemStack::copy).toList();fill(b,grid);require(b.menu.getSlot(0).getItem().isEmpty(),"wrong input produced output");
        b.menu.clicked(0,0,ClickType.PICKUP,b.player);require(b.menu.getCarried().isEmpty(),"invalid input paid output");
        for(int i=0;i<9;i++){require(ItemStack.matches(before.get(i),b.menu.getSlot(i+1).getItem()),"invalid input consumed");b.menu.getSlot(i+1).set(ItemStack.EMPTY);}
    }
    private static void place(Bench b,ItemStack actual,BlockPos pos) {
        b.helper.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());b.player.setPos(pos.getCenter().add(2,1,0));b.player.setYRot(180);
        b.player.setItemInHand(InteractionHand.MAIN_HAND,actual);var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        require(((BlockItem)actual.getItem()).place(new BlockPlaceContext(b.player,InteractionHand.MAIN_HAND,actual,hit)).consumesAction(),"actual sensor placement failed");require(b.player.getMainHandItem().isEmpty(),"placement did not spend actual sensor");
    }
    private static List<ItemStack> meter(String cu,int circuit,ItemStack driver) {
        var g=empty();for(int i:new int[]{0,2,6,8})g.set(i,part("screw","steel_galvanized"));for(int i:new int[]{3,5})g.set(i,part("plate","steel_galvanized"));
        g.set(1,part("wire_fine",cu));g.set(4,tech(circuit));g.set(7,driver);return g;
    }
    private static List<ItemStack> compact(ItemStack gem,int circuit) {
        var g=empty();for(int i:new int[]{0,3,7,8})g.set(i,part("plate_curved","steel_galvanized"));g.set(2,gem);g.set(4,resolved("tin","wire_gt01"));g.set(6,tech(circuit));return g;
    }
    private static ItemStack resolved(String material,String form) {
        var value=CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material),form,1).orElseThrow();return value.components().isEmpty()?item(value.itemId().toString()):part(form,material);
    }
    private static List<ItemStack> empty(){return new ArrayList<>(Collections.nCopies(9,ItemStack.EMPTY));}
    private static ItemStack tech(int id){return item("gt6modern:standalone_multi_item_technological_"+id);}
    private static ItemStack part(String form,String material){return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1);}
    private static ItemStack item(String id){var stack=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));require(!stack.isEmpty(),"missing fixture item "+id);return stack;}
    private static net.minecraft.world.level.block.Block block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));}
    private static void require(boolean ok,String message){if(!ok)throw new GameTestAssertException(message);}
}
