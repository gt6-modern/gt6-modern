// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.bench;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.form;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.require;

import java.util.ArrayList;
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
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Actual paid target placement from supplied registered components, not operating behavior. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricCo2LaserEarnedPlacementGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final List<String> TIERS=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
    private static final int[] CABLES={28066,28366,28716,29019,29269};
    private static final int[] SOLIDS={5,7,9,8,9};
    private static final List<String> GRIDS=List.of(" L "+" W "+"CMC","L L"+"W W"+"CMC",
        "LLL"+"WWW"+"CMC","L L"+"LWL"+"CMC","LLL"+"LWL"+"CMC");

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void electricCo2Laser10101EarnedPlacement(GameTestHelper h){earned(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void electricCo2Laser10102EarnedPlacement(GameTestHelper h){earned(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void electricCo2Laser10103EarnedPlacement(GameTestHelper h){earned(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void electricCo2Laser10104EarnedPlacement(GameTestHelper h){earned(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void electricCo2Laser10105EarnedPlacement(GameTestHelper h){earned(h,4);}

    private static void earned(GameTestHelper h,int tier){
        int id=10101+tier;String material=TIERS.get(tier);
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try{
            require(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.mayBuild()&&actor.connection!=null,"ordinary connected survival actor");
            var menu=bench(h,actor);
            var grid=new ArrayList<ItemStack>(9);
            for(char key:GRIDS.get(tier).toCharArray()){
                grid.add(switch(key){
                    case 'L' -> item("standalone_multi_item_technological_11008");
                    case 'W' -> item("transport/electric_cable/"+CABLES[tier]);
                    case 'C' -> item("standalone_multi_item_technological_"+(30301+tier));
                    case 'M' -> form(material,"casing_machine");
                    case ' ' -> ItemStack.EMPTY;
                    default -> throw new IllegalStateException("source grid");
                });
            }
            require(grid.size()==9&&grid.stream().filter(s->!s.isEmpty()).count()==SOLIDS[tier],"exact registered solid count");
            var expected=item("machine/laser_chain/"+id);
            var target=pay(actor,menu,grid,expected,SOLIDS[tier]);
            actor.closeContainer();
            var level=h.getLevel();var pos=h.absolutePos(new BlockPos(3,1,3));
            require(level.getBlockState(pos).isAir()&&level.getBlockState(pos.below()).isAir(),"clear actual in-bounds placement/support");
            level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            actor.setPos(pos.getCenter().add(2,0,0));actor.setYRot(0);
            actor.setItemInHand(InteractionHand.MAIN_HAND,target);
            var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
            require(target.getItem() instanceof BlockItem block&&target.getCount()==1
                &&block.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,target,hit)).consumesAction()
                &&target.isEmpty()&&actor.getMainHandItem().isEmpty(),"actual earned returned-stack placement spent1 to 0");
            var state=level.getBlockState(pos);
            require(BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(ResourceLocation.parse("gt6modern:machine/laser_chain/"+id))
                &&state.getBlock() instanceof EnergyConverterBlock converter&&converter.entry().legacyId()==id
                &&converter.entry().legacyClass().equals("MultiTileEntityLaserElectric")
                &&level.getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"exact physical registered source identity");
            require(state.getValue(BlockStateProperties.FACING)==Direction.DOWN,"actual placement faces its clicked support");
            System.out.println("B03_ELECTRIC_CO2_LASER_EARNED_PLACEMENT id="+id+" actualTake=1 consumedSolids="+SOLIDS[tier]
                +" toolRemainder=0 repeatTake=0 placedSpent=1 facing=DOWN suppliedCO2Emitter=true noRuntimeClaim=true result=PASS");
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    private static ItemStack pay(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid,ItemStack expected,int solids){
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++){
            require(menu.getCarried().isEmpty()&&menu.getSlot(i+1).getItem().isEmpty(),"empty real cursor and physical grid");
            if(grid.get(i).isEmpty())continue;
            require(grid.get(i).getCount()==1,"one physical input");
            menu.setCarried(grid.get(i));menu.clicked(i+1,0,ClickType.PICKUP,actor);
            require(menu.getCarried().isEmpty()&&ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),"actual cursor transfer "+i);
        }
        require(ItemStack.matches(menu.getSlot(0).getItem(),expected),"exact independent physical preview");
        for(int i=0;i<9;i++)require(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),"preview did not debit "+i);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var result=menu.getCarried();require(ItemStack.matches(result,expected)&&result.getCount()==1,"actual exact TAKE1");
        menu.setCarried(ItemStack.EMPTY);
        int actual=0;
        for(int i=0;i<9;i++){
            require(menu.getSlot(i+1).getItem().isEmpty(),"actual ingredient paid/no tool remainder "+i);
            if(!before.get(i).isEmpty())actual++;
        }
        require(actual==solids&&menu.getSlot(0).getItem().isEmpty(),"exact solids consumed and no new preview");
        menu.clicked(0,0,ClickType.PICKUP,actor);
        require(menu.getCarried().isEmpty(),"repeat TAKE0");
        return result;
    }

    private static ItemStack item(String path){
        var key=ResourceLocation.parse("gt6modern:"+path);var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"registered physical input "+key);
        return new ItemStack(item);
    }
}
