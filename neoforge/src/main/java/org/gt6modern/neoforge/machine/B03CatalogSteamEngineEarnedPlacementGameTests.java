// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.bench;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.form;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.require;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.tool;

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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Separately paid source outputs physically placed; supplied raw inputs, no runtime or upstream claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03CatalogSteamEngineEarnedPlacementGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B03_CATALOG_STEAM_EARNED_PLACEMENT";
    private static final int[] IDS={1300,1301,1302,1312,1313,1309,1303,1310,1304,1311,1305,1306,1307,1308};
    private static final String[] MATS={"lead","tin_alloy","bronze","arsenic_copper","arsenic_bronze","brass","invar","ironwood","steel","fiery_steel","chromium","titanium","tungsten","tungstensteel"};
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void normalCatalogSteamFirstSevenEarnedPlacement(GameTestHelper h){earned(h,false,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void normalCatalogSteamLastSevenEarnedPlacement(GameTestHelper h){earned(h,false,7);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void strongCatalogSteamFirstSevenEarnedPlacement(GameTestHelper h){earned(h,true,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void strongCatalogSteamLastSevenEarnedPlacement(GameTestHelper h){earned(h,true,7);}

    private static void earned(GameTestHelper h,boolean strong,int start){
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try{
            require(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.connection!=null&&actor.mayBuild(),"ordinary connected survival actor");
            var menu=bench(h,actor);
            var obtained=new ArrayList<ItemStack>();
            for(int i=start;i<start+7;i++)obtained.add(pay(actor,menu,i,strong));
            actor.closeContainer();
            var level=h.getLevel();
            // The template is 7×7×7. All seven supports/hosts plus the deliberately empty repeat
            // destination are separate positions inside the template.
            var repeatPos=h.absolutePos(new BlockPos(5,2,5));
            require(level.getBlockState(repeatPos).isAir()&&level.getBlockState(repeatPos.below()).isAir(),"clear repeat fixture");
            level.setBlockAndUpdate(repeatPos.below(),Blocks.STONE.defaultBlockState());
            for(int j=0;j<7;j++){
                int id=IDS[start+j]+(strong?50:0);
                var pos=h.absolutePos(new BlockPos(1+2*(j%3),2,1+2*(j/3)));
                require(level.getBlockState(pos).isAir(),"clear exact host position "+id);
                // Bench occupies (1,1,1), so remove only this test's own table after closing.
                if(j==0){require(level.getBlockState(pos.below()).is(Blocks.CRAFTING_TABLE),"actual bench support");
                    level.setBlockAndUpdate(pos.below(),Blocks.AIR.defaultBlockState());}
                require(level.getBlockState(pos.below()).isAir(),"clear support "+id);
                level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
                actor.setPos(pos.getCenter().add(j%3==0?1:-1,0,0));actor.setYRot(0);
                var returned=obtained.get(j);require(returned.getCount()==1,"actual separately returned source stack "+id);
                actor.setItemInHand(InteractionHand.MAIN_HAND,returned);
                var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
                require(returned.getItem() instanceof BlockItem item
                    &&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,returned,hit)).consumesAction()
                    &&returned.isEmpty()&&actor.getMainHandItem().isEmpty(),"physical earned placement spent actual returned stack "+id);
                var key=ResourceLocation.parse("gt6modern:machine/steam_engine/"+id);
                var state=level.getBlockState(pos);
                require(BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(key)
                    &&state.hasProperty(HorizontalDirectionalBlock.FACING)
                    &&state.getValue(HorizontalDirectionalBlock.FACING)==Direction.NORTH,"exact North registered earned host "+id);
                require(level.getBlockEntity(pos) instanceof MachineBlockEntity machine&&machine.entry().legacyId()==id
                    &&machine.entry().legacyClass().equals("MultiTileEntityEngineSteam"),"physical placed catalog identity "+id);
                actor.setPos(repeatPos.getCenter().add(-1,0,0));
                var repeatHit=new BlockHitResult(repeatPos.below().getCenter().add(0,.5,0),Direction.UP,repeatPos.below(),false);
                actor.gameMode.useItemOn(actor,level,actor.getMainHandItem(),InteractionHand.MAIN_HAND,repeatHit);
                require(actor.getMainHandItem().isEmpty()&&level.getBlockState(repeatPos).isAir(),"empty second placement made no machine");
                System.out.println(MARKER+" id="+id+" actualTake=1 consumedSolids=7 hammerWear=400 wrenchWear=800"
                    +" repeatTake=0 placedSpent=1 facing=NORTH repeatPlacement=0 suppliedRaw=true noRuntimeClaim=true result=PASS");
            }
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    private static ItemStack pay(ServerPlayer actor,CraftingMenu menu,int index,boolean strong){
        int id=IDS[index]+(strong?50:0);String mat=MATS[index],plate=strong?"plate_dense":"plate_double";
        var grid=List.of(form(mat,plate),tool(actor,"iron_hardhammer"),form(mat,plate),form(mat,"stick"),
            form(mat,strong?"spring":"spring_small"),form(mat,"stick"),form(mat,plate),tool(actor,"iron_wrench"),form(mat,plate));
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++){
            require(grid.get(i).getCount()==1&&menu.getCarried().isEmpty()&&menu.getSlot(i+1).getItem().isEmpty(),"physical source fixture "+id);
            menu.setCarried(grid.get(i));menu.clicked(i+1,0,ClickType.PICKUP,actor);
            require(menu.getCarried().isEmpty()&&ItemStack.matches(menu.getSlot(i+1).getItem(),before.get(i)),"actual cursor source transfer "+i);
        }
        var key=ResourceLocation.parse("gt6modern:machine/steam_engine/"+id);
        var expected=BuiltInRegistries.ITEM.get(key);
        require(expected!=Items.AIR&&expected instanceof BlockItem&&menu.getSlot(0).getItem().is(expected)
            &&menu.getSlot(0).getItem().getCount()==1,"exact current source preview "+id);
        for(int i=0;i<9;i++)require(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),"preview did not debit "+i);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var paid=menu.getCarried();require(paid.is(expected)&&paid.getCount()==1,"actual exact source TAKE1 "+id);
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++){
            var remaining=menu.getSlot(i+1).getItem();
            if(i==1||i==7){
                int cost=i==1?400:800;
                var state=ToolItemStateAdapter.read(before.get(i)).orElseThrow();
                require(remaining.is(before.get(i).getItem())&&remaining.getCount()==1
                    &&ToolItemStateAdapter.read(remaining).equals(state.use(cost,true)),"exact returned source tool "+i);
            }else require(remaining.isEmpty(),"actual solid paid "+i);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);require(menu.getCarried().isEmpty(),"repeat free source TAKE0 "+id);
        for(int slot:new int[]{1,7}){
            var remainder=menu.getSlot(slot+1).getItem().copy();
            menu.clicked(slot+1,0,ClickType.PICKUP,actor);
            require(ItemStack.matches(menu.getCarried(),remainder)&&menu.getSlot(slot+1).getItem().isEmpty(),"actual tool cursor recovery "+slot);
            menu.setCarried(ItemStack.EMPTY);
        }
        return paid;
    }
}
