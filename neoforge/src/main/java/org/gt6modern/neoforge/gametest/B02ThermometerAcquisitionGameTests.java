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
import net.minecraft.network.chat.contents.TranslatableContents;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Supplied parts are the input boundary; neither handheld nor sensor output is injected. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ThermometerAcquisitionGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String TOOL="gt6modern:standalone_multi_item_random_tools_10000";
    private static final String BOTTLE="gt6modern:standalone_multi_item_bottles_32765";
    private static final String RECIPE="gt6modern:b02/handheld_thermometer";

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void paidThermometerReadsMoldThenPaysForPlacedB04Sensor(GameTestHelper helper) {
        var bench=bench(helper);
        var paid=take(bench,RECIPE,inputs("copper",item(BOTTLE)),TOOL,true);
        require(!paid.has(Gt6DataComponents.TOOL_STATE.get()),"manufactured thermometer acquired tool state");
        var saved=paid.save(helper.getLevel().registryAccess());
        var restored=ItemStack.parseOptional(helper.getLevel().registryAccess(),(net.minecraft.nbt.CompoundTag)saved);
        require(ItemStack.matches(paid,restored),"manufactured stateless tool changed on stack reload");
        // Use the actually taken stack, with serialized copy used only for comparison.
        var relative=new BlockPos(3,1,3);
        helper.setBlock(relative,Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/1755")).get());
        var mold=(ToolMoldBlockEntity)helper.getBlockEntity(relative);
        mold.fillMold(new MoltenMaterialState(MaterialId.gt6Modern("bronze"),MaterialAmount.ofWholeFraction(9,1)),1360,Direction.UP,false);
        var message=mold.toolInformation(paid).orElseThrow();
        require(message.getContents() instanceof TranslatableContents,"temperature lost translation semantics");
        var text=(TranslatableContents)message.getContents();
        require(text.getKey().equals("message.gt6modern.thermal.temperature")&&text.getArgs().length==1
            &&Long.valueOf(1360).equals(text.getArgs()[0]),"manufactured tool did not read actual1360K");
        var thermal=mold.thermalSnapshot();bench.player.setPos(mold.getBlockPos().getCenter().add(2,0,0));
        bench.player.setItemInHand(InteractionHand.MAIN_HAND,paid);
        bench.player.gameMode.useItemOn(bench.player,helper.getLevel(),paid,InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(mold.getBlockPos()),Direction.DOWN,mold.getBlockPos(),false));
        require(ItemStack.matches(restored,bench.player.getMainHandItem())&&thermal.equals(mold.thermalSnapshot()),"reading spent tool or changed mold");
        var actual=bench.player.getMainHandItem();bench.player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        var grid=emptyGrid();
        for(int slot:new int[]{0,2,6,8})grid.set(slot,part("wire_fine","red_alloy"));
        for(int slot:new int[]{1,3,5})grid.set(slot,new ItemStack(Items.REDSTONE));
        grid.set(7,part("plate_double","tin_alloy"));grid.set(4,actual);
        var sensor=take(bench,"gt6modern:b04/sensor/thermometer",grid,"gt6modern:machine/sensor/31000",false);
        require(actual.isEmpty(),"B04 assembly did not consume manufactured handheld");
        var pos=helper.absolutePos(new BlockPos(5,1,3));helper.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        bench.player.setPos(pos.getCenter().add(2,1,0));bench.player.setYRot(0);
        bench.player.setItemInHand(InteractionHand.MAIN_HAND,sensor);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        require(((BlockItem)sensor.getItem()).place(new BlockPlaceContext(bench.player,InteractionHand.MAIN_HAND,sensor,hit)).consumesAction(),"paid sensor placement failed");
        require(bench.player.getMainHandItem().isEmpty(),"Survival placement did not spend sensor");
        var target=pos.relative(helper.getLevel().getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING));
        helper.getLevel().setBlockAndUpdate(target.below(),Blocks.NETHERRACK.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(target,Blocks.FIRE.defaultBlockState());
        helper.startSequence().thenWaitUntil(()->{
            var be=(MachineBlockEntity)helper.getLevel().getBlockEntity(pos);
            var reading=be.sensorReading();
            require(reading.isPresent()&&Math.abs(reading.get().value()-473)<0.01,"waiting for actual placed sensor tick to read fire");
        }).thenExecute(()->{
            require(bench.player.getInventory().countItem(Items.GLASS_BOTTLE)==1,"bottle remainder changed or duplicated");
            helper.succeed();
        });
    }

    @GameTest(template=TEMPLATE)
    public static void allNativeMercuryAndCopperMembersPayAndInvalidInputsStayUntouched(GameTestHelper helper) {
        var bench=bench(helper);int count=0;
        for(String copper:List.of("copper","annealed_copper"))for(String mercury:List.of("dust","ingot","plate","bottle")) {
            var q=mercury.equals("bottle")?item(BOTTLE):part(mercury,"mercury");
            var output=take(bench,RECIPE,inputs(copper,q),TOOL,mercury.equals("bottle"));
            require(bench.player.getInventory().add(output),"no space for paid thermometer");count++;
        }
        require(bench.player.getInventory().countItem(item(TOOL).getItem())==count&&count==8,"paid outputs lost or duplicated");
        require(bench.player.getInventory().countItem(Items.GLASS_BOTTLE)==2,"each paid bottle must return exactly one glass bottle");
        var wrong=new ArrayList<List<ItemStack>>();
        for(int missing:new int[]{1,2,3,4,5,6,7}) {var grid=inputs("copper",part("dust","mercury"));grid.set(missing,ItemStack.EMPTY);wrong.add(grid);}
        for(var q:List.of(part("dust","iron"),part("dust_tiny","mercury"),part("raw_ore_chunk","mercury"),
                item("gt6modern:form_dust"),new ItemStack(Items.GLASS_BOTTLE),new ItemStack(Items.POTION))) {
            var grid=inputs("copper",q);wrong.add(grid);
        }
        for(var plate:List.of(part("plate","iron"),part("ingot","copper"),item("gt6modern:form_plate"))) {
            var grid=inputs("copper",part("ingot","mercury"));grid.set(6,plate);wrong.add(grid);
        }
        var glass=inputs("copper",part("plate","mercury"));glass.set(1,new ItemStack(Items.GLASS));wrong.add(glass);
        var dye=inputs("copper",part("plate","mercury"));dye.set(2,new ItemStack(Items.BLUE_DYE));wrong.add(dye);
        var mirror=inputs("copper",part("plate","mercury"));for(int row=0;row<3;row++)Collections.swap(mirror,row*3,row*3+2);wrong.add(mirror);
        for(var grid:wrong) {
            var original=grid.stream().map(ItemStack::copy).toList();
            fill(bench,grid);require(bench.menu.getSlot(0).getItem().isEmpty(),"invalid grid has result");
            bench.menu.clicked(0,0,ClickType.PICKUP,bench.player);require(bench.menu.getCarried().isEmpty(),"invalid grid gave result");
            for(int i=0;i<9;i++) {require(ItemStack.matches(original.get(i),bench.menu.getSlot(i+1).getItem()),"invalid input consumed");bench.menu.getSlot(i+1).set(ItemStack.EMPTY);}
        }
        require(bench.player.getInventory().countItem(item(TOOL).getItem())==8&&bench.player.getInventory().countItem(Items.GLASS_BOTTLE)==2,"invalid attempts changed paid outputs/remainders");
        helper.succeed();
    }

    private record Bench(GameTestHelper helper,ServerPlayer player,CraftingMenu menu){}
    private static Bench bench(GameTestHelper helper) {
        var player=GameTestPlayers.create(helper);player.setGameMode(GameType.SURVIVAL);player.getInventory().clearContent();player.getInventory().selected=8;
        var pos=helper.absolutePos(new BlockPos(1,1,1));helper.setBlock(new BlockPos(1,1,1),Blocks.CRAFTING_TABLE);player.setPos(pos.getCenter());
        var menu=new CraftingMenu(0,player.getInventory(),ContainerLevelAccess.create(helper.getLevel(),pos));player.containerMenu=menu;
        return new Bench(helper,player,menu);
    }
    private static void fill(Bench b,List<ItemStack> inputs) {for(int i=0;i<9;i++){require(b.menu.getSlot(i+1).getItem().isEmpty(),"overwriting paid input");b.menu.getSlot(i+1).set(inputs.get(i));}}
    private static ItemStack take(Bench b,String id,List<ItemStack> inputs,String output,boolean bottle) {
        fill(b,inputs);var preview=b.menu.getSlot(0).getItem();
        require(preview.is(item(output).getItem())&&preview.getCount()==1,"missing actual preview for "+id);
        var recipe=b.helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(id)).orElseThrow().value();
        require(recipe instanceof net.minecraft.world.item.crafting.CraftingRecipe,"not a crafting recipe");
        require(((net.minecraft.world.item.crafting.CraftingRecipe)recipe).matches(net.minecraft.world.item.crafting.CraftingInput.of(3,3,inputs),b.helper.getLevel()),"wrong named recipe");
        var before=inputs.stream().map(ItemStack::copy).toList();b.menu.setCarried(new ItemStack(Items.BARRIER));
        b.menu.clicked(0,0,ClickType.PICKUP,b.player);require(b.menu.getCarried().is(Items.BARRIER),"blocked cursor changed");
        for(int i=0;i<9;i++)require(ItemStack.matches(before.get(i),b.menu.getSlot(i+1).getItem()),"blocked cursor paid inputs");
        b.menu.setCarried(ItemStack.EMPTY);b.menu.clicked(0,0,ClickType.PICKUP,b.player);
        var paid=b.menu.getCarried();b.menu.setCarried(ItemStack.EMPTY);
        require(paid.is(item(output).getItem())&&paid.getCount()==1,"actual paid pickup failed");
        for(int i=0;i<9;i++) {
            var remainder=b.menu.getSlot(i+1).getItem();
            if(bottle&&i==4) {require(remainder.is(Items.GLASS_BOTTLE)&&remainder.getCount()==1,"bottle did not return one empty");require(b.player.getInventory().add(remainder),"no remainder space");}
            else require(remainder.isEmpty(),"unexpected unconsumed material");
            b.menu.getSlot(i+1).set(ItemStack.EMPTY);
        }
        b.menu.clicked(0,0,ClickType.PICKUP,b.player);require(b.menu.getCarried().isEmpty(),"empty replay duplicated output");return paid;
    }
    private static List<ItemStack> inputs(String copper,ItemStack mercury) {
        var grid=emptyGrid();for(int slot:new int[]{1,3,5,7})grid.set(slot,new ItemStack(Items.GLASS_PANE));
        grid.set(2,new ItemStack(Items.RED_DYE));grid.set(4,mercury);grid.set(6,part("plate",copper));return grid;
    }
    private static List<ItemStack> emptyGrid(){return new ArrayList<>(Collections.nCopies(9,ItemStack.EMPTY));}
    private static ItemStack part(String form,String material){return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1);}
    private static ItemStack item(String id){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));}
    private static void require(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
}
