// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.*;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.*;
import static org.gt6modern.neoforge.gametest.B03LiquidMotorGameTests.fuel;

/** Supplied parts and fuel; every motor used here is taken from the vanilla crafting result slot. */
@GameTestHolder("gt6modern") @PrefixGameTestTemplate(false)
public final class B03LiquidMotorAcquisitionGameTests {
    private static final int[] IDS={9147,9146,9145,9148,9149,9197,9198,9199};
    private static final String[] MATERIALS={"bronze","arsenic_copper","arsenic_bronze","steel","invar","titanium","tungstensteel","iridium"};
    private static final String BOTTLE="standalone_multi_item_bottles_32764";

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public static void allEightMotorsAndElevenContainersPayExactlyOnce(GameTestHelper helper) {
        var b=bench(helper);var containers=new ArrayList<String>(List.of(BOTTLE,"lubricant_bucket"));
        for(int id:new int[]{2010,2110,2210,2310,2410,2510,2610,2710,2810})containers.add("standalone_multi_item_random_tools_"+id);
        for(int i=0;i<IDS.length;i++)for(String container:containers) {
            b.player.getInventory().clearContent();
            var full=item(container);var empty=full.getCraftingRemainingItem();
            require(!empty.isEmpty(),"missing remainder "+container);
            var output=take(b,IDS[i],grid(MATERIALS[i],full));
            require(b.player.getInventory().countItem(empty.getItem())==1,"container loss or duplication "+container);
            require(output.getCount()==1&&output.getMaxStackSize()==64,"motor count/compatibility");
        }
        helper.succeed();
    }

    /**
     * The eight chains reach z = 30, well past the shared 7x7x7 template. The framework lays
     * tests out 12 blocks apart and never clears them (StructureGridSpawner, 8 per row), so with
     * the shared template this test's chains landed inside other tests' structures of the same
     * batch and the result depended on tick order (#726).
     */
    private static final String CHAIN_TEMPLATE = "transportconnectiongametests.liquidmotoracquisition";

    @GameTest(template=CHAIN_TEMPLATE,timeoutTicks=200)
    public static void acquiredMotorsBurnFuelThroughAxlesIntoActualPumps(GameTestHelper helper) {
        var b=bench(helper);var level=helper.getLevel();
        var owners=new ArrayList<LiquidMotorBlockEntity>();var pumps=new ArrayList<RotationalPumpBlockEntity>();
        for(int i=0;i<IDS.length;i++) {
            var paid=take(b,IDS[i],grid(MATERIALS[i],item(BOTTLE)));
            var pos=helper.absolutePos(new BlockPos(2,3,2+i*4));b.player.setPos(pos.getCenter().add(0,0,2));
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.east(),Blocks.STONE.defaultBlockState());
            b.player.setItemInHand(InteractionHand.MAIN_HAND,paid);
            require(((BlockItem)paid.getItem()).place(new BlockPlaceContext(b.player,InteractionHand.MAIN_HAND,paid,hit(pos.east(),Direction.WEST))).consumesAction()&&paid.isEmpty(),"actual crafted motor not spent on placement");
            var owner=(LiquidMotorBlockEntity)level.getBlockEntity(pos);owners.add(owner);
            level.setBlockAndUpdate(pos.east(),Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.west(),Blocks.AIR.defaultBlockState());
            var axleBlock=org.gt6modern.neoforge.registration.Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse("gt6modern:transport/rotational_axle/24830")).get();
            var axleItem=new ItemStack(axleBlock);b.player.setItemInHand(InteractionHand.MAIN_HAND,axleItem);
            require(((BlockItem)axleItem.getItem()).place(new BlockPlaceContext(b.player,InteractionHand.MAIN_HAND,axleItem,hit(pos,Direction.EAST))).consumesAction()&&axleItem.isEmpty(),"axle payment");
            var axle=(org.gt6modern.neoforge.transport.CatalogTransportBlockEntity)level.getBlockEntity(pos.east());
            int pump=i<5?16001:i<7?16002:16003;
            level.setBlockAndUpdate(pos.east(2),Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.east(2),machine("fluid_pump",pump).setValue(BlockStateProperties.FACING,Direction.EAST));
            pumps.add((RotationalPumpBlockEntity)level.getBlockEntity(pos.east(2)));connect(level,axle.getBlockPos(),Direction.EAST,b.player);
        }
        helper.startSequence().thenIdle(2).thenExecute(()->{
            for(int i=0;i<owners.size();i++) {
                var owner=owners.get(i);require(owner.state().energy()==0&&owner.state().input()==null&&pumps.get(i).state().storedRu()==0,"chain inherited energy");
                require(input(level,owner.getBlockPos(),Direction.DOWN).fill(fuel(100),FluidAction.EXECUTE)==100,"fuel input");
            }
        }).thenWaitUntil(()->{
            for(int i=0;i<owners.size();i++) {
                require(owners.get(i).state().input()==null||owners.get(i).state().input().amountMb()<100,"no paid fuel consumption");
                require(pumps.get(i).state().storedRu()>0,"actual pump not powered "+IDS[i]);
            }
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public static void mixedSteelStackedBottlesAndRejectedInputsConservePayment(GameTestHelper helper) {
        var b=bench(helper);
        var mixed=grid("steel",item(BOTTLE));
        mixed.set(0,part("plate_curved","knightmetal"));mixed.set(3,part("stick","meteoric_steel"));
        mixed.set(4,part("casing_machine_double","knightmetal"));mixed.set(6,part("gear_gt","meteoric_steel"));
        mixed.set(8,part("gear_gt_small","knightmetal"));
        require(take(b,9148,mixed).getCount()==1,"independent Steel members rejected");
        var stacked=grid("bronze",item(BOTTLE));stacked.get(1).setCount(64);
        int before=b.player.getInventory().countItem(Items.GLASS_BOTTLE);
        fill(b,stacked);b.menu.clicked(0,0,ClickType.PICKUP,b.player);
        require(b.menu.getCarried().is(item("machine/energy_converter/9147").getItem()),"stacked bottle take failed");b.menu.setCarried(ItemStack.EMPTY);
        require(b.menu.getSlot(2).getItem().getCount()==63&&b.menu.getSlot(2).getItem().is(item(BOTTLE).getItem()),"stacked lubricant debit");
        require(b.player.getInventory().countItem(Items.GLASS_BOTTLE)==before+1,"stacked bottle remainder not in inventory");
        b.menu.clicked(0,0,ClickType.PICKUP,b.player);require(b.menu.getCarried().isEmpty()&&b.menu.getSlot(2).getItem().getCount()==63,"replayed partial grid paid");
        b.player.getInventory().add(b.menu.getSlot(2).getItem());b.menu.getSlot(2).set(ItemStack.EMPTY);
        var invalid=new ArrayList<List<ItemStack>>();
        for(int missing=0;missing<9;missing++){var g=grid("bronze",item(BOTTLE));g.set(missing,ItemStack.EMPTY);invalid.add(g);}
        for(var wrong:List.of(item("form_bottle"),part("bottle","lubricant"),part("bucket","lubricant"),part("cell","lubricant"),new ItemStack(Items.GLASS_BOTTLE),new ItemStack(Items.BUCKET),item("standalone_multi_item_bottles_1003"),item("standalone_multi_item_random_tools_2000")))invalid.add(grid("bronze",wrong));
        var mirror=grid("bronze",item(BOTTLE));for(int row=0;row<3;row++)Collections.swap(mirror,row*3,row*3+2);invalid.add(mirror);
        var wrongMaterial=grid("bronze",item(BOTTLE));wrongMaterial.set(0,part("plate_curved","iron"));invalid.add(wrongMaterial);
        var wrongForm=grid("bronze",item(BOTTLE));wrongForm.set(0,part("plate","bronze"));invalid.add(wrongForm);
        for(var g:invalid) {
            var copy=g.stream().map(ItemStack::copy).toList();fill(b,g);
            require(b.menu.getSlot(0).getItem().isEmpty(),"invalid grid preview");b.menu.clicked(0,0,ClickType.PICKUP,b.player);require(b.menu.getCarried().isEmpty(),"invalid grid output");
            for(int slot=0;slot<9;slot++){require(ItemStack.matches(copy.get(slot),b.menu.getSlot(slot+1).getItem()),"invalid payment");b.menu.getSlot(slot+1).set(ItemStack.EMPTY);}
        }
        helper.succeed();
    }

    private record Bench(GameTestHelper helper,ServerPlayer player,CraftingMenu menu){}
    private static Bench bench(GameTestHelper helper) {
        var player=GameTestPlayers.create(helper);player.setGameMode(GameType.SURVIVAL);player.getInventory().clearContent();player.getInventory().selected=8;
        var pos=helper.absolutePos(new BlockPos(1,1,1));helper.setBlock(new BlockPos(1,1,1),Blocks.CRAFTING_TABLE);player.setPos(pos.getCenter());
        var menu=new CraftingMenu(0,player.getInventory(),ContainerLevelAccess.create(helper.getLevel(),pos));player.containerMenu=menu;
        return new Bench(helper,player,menu);
    }
    private static void fill(Bench b,List<ItemStack> grid){for(int i=0;i<9;i++){require(b.menu.getSlot(i+1).getItem().isEmpty(),"overwriting input");b.menu.getSlot(i+1).set(grid.get(i));}}
    private static ItemStack take(Bench b,int id,List<ItemStack> grid) {
        fill(b,grid);require(b.menu.getSlot(0).getItem().is(item("machine/energy_converter/"+id).getItem()),"missing preview "+id);
        var original=grid.stream().map(ItemStack::copy).toList();var empty=grid.get(1).getCraftingRemainingItem();
        b.menu.setCarried(new ItemStack(Items.BARRIER));b.menu.clicked(0,0,ClickType.PICKUP,b.player);
        require(b.menu.getCarried().is(Items.BARRIER),"blocked cursor changed");
        for(int i=0;i<9;i++)require(ItemStack.matches(original.get(i),b.menu.getSlot(i+1).getItem()),"blocked TAKE spent inputs");
        b.menu.setCarried(ItemStack.EMPTY);b.menu.clicked(0,0,ClickType.PICKUP,b.player);
        var paid=b.menu.getCarried();b.menu.setCarried(ItemStack.EMPTY);
        require(paid.is(item("machine/energy_converter/"+id).getItem())&&paid.getCount()==1,"paid output missing");
        for(int i=0;i<9;i++) {
            var remainder=b.menu.getSlot(i+1).getItem();
            if(i==1){require(ItemStack.matches(empty,remainder),"wrong empty container");require(b.player.getInventory().add(remainder),"remainder inventory full");}
            else require(remainder.isEmpty(),"material not paid");b.menu.getSlot(i+1).set(ItemStack.EMPTY);
        }
        b.menu.clicked(0,0,ClickType.PICKUP,b.player);require(b.menu.getCarried().isEmpty(),"duplicate replay output");return paid;
    }
    private static List<ItemStack> grid(String material,ItemStack lubricant) {
        return new ArrayList<>(List.of(part("plate_curved",material),lubricant,part("plate_curved",material),part("stick",material),part("casing_machine_double",material),part("stick",material),part("gear_gt",material),part("plate_curved",material),part("gear_gt_small",material)));
    }
    private static ItemStack part(String form,String material){return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1);}
    private static ItemStack item(String path){var stack=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:"+path)));require(!stack.isEmpty(),"unresolved fixture "+path);return stack;}
}
