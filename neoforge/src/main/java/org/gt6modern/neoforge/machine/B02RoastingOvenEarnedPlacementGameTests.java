// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.bench;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.form;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.require;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.tool;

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

/** Actual separately paid physical workbench outputs; no Roasting chemistry or raw supply claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02RoastingOvenEarnedPlacementGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String[] MATERIALS={"steel","invar","titanium","tungsten_carbide"};
    private static final int[] PIPES={26142,26402,26182,26242};
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void roastingOven20171EarnedPlacement(GameTestHelper h){earned(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void roastingOven20172EarnedPlacement(GameTestHelper h){earned(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void roastingOven20173EarnedPlacement(GameTestHelper h){earned(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void roastingOven20174EarnedPlacement(GameTestHelper h){earned(h,3);}

    private static void earned(GameTestHelper h,int i){
        int id=20171+i;
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try{
            require(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.connection!=null&&actor.mayBuild(),"ordinary connected survival actor");
            var target=pay(actor,bench(h,actor),i);
            actor.closeContainer();
            var level=h.getLevel();var pos=h.absolutePos(new BlockPos(3,1,3));
            require(level.getBlockState(pos).isAir()&&level.getBlockState(pos.below()).isAir(),"clear actual in-bounds host and support");
            level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            actor.setPos(pos.getCenter().add(2,0,0));actor.setYRot(0);
            actor.setItemInHand(InteractionHand.MAIN_HAND,target);
            var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
            require(target.getItem() instanceof BlockItem item&&target.getCount()==1
                &&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,target,hit)).consumesAction()
                &&target.isEmpty()&&actor.getMainHandItem().isEmpty(),"actual earned stack physically spent 1→0");
            var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+id);
            var state=level.getBlockState(pos);
            require(BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(key)&&state.hasProperty(HorizontalDirectionalBlock.FACING)
                &&state.getValue(HorizontalDirectionalBlock.FACING)==Direction.NORTH,"exact registered physical North placement");
            require(level.getBlockEntity(pos) instanceof MachineBlockEntity machine&&machine.entry().legacyId()==id
                &&machine.entry().legacyClass().equals("MultiTileEntityBasicMachine"),"actual installed source identity");
            System.out.println("B02_ROASTING_OVEN_EARNED_PLACEMENT id="+id+" actualTake=1 consumedSolids=7 wrenchWear=800 hammerWear=400"
                +" repeatTake=0 placedSpent=1 facing=NORTH suppliedRaw=true noRuntimeClaim=true result=PASS");
            h.succeed();
        }finally{B04FilterTestSupport.closePlayer(actor);}
    }

    private static ItemStack pay(ServerPlayer actor,CraftingMenu menu,int i){
        int id=20171+i,pipe=PIPES[i];
        var grid=List.of(tool(actor,"iron_wrench"),pipe(pipe),tool(actor,"iron_hardhammer"),
            pipe(pipe),form(MATERIALS[i],"casing_machine"),pipe(pipe),new ItemStack(Items.BRICKS),
            form("copper","plate_double"),new ItemStack(Items.BRICKS));
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int slot=0;slot<9;slot++){
            require(grid.get(slot).getCount()==1&&menu.getCarried().isEmpty()&&menu.getSlot(slot+1).getItem().isEmpty(),"actual input fixture");
            menu.setCarried(grid.get(slot));menu.clicked(slot+1,0,ClickType.PICKUP,actor);
            require(menu.getCarried().isEmpty()&&ItemStack.matches(before.get(slot),menu.getSlot(slot+1).getItem()),"actual cursor transfer "+slot);
        }
        var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+id);
        var expected=BuiltInRegistries.ITEM.get(key);
        require(expected instanceof BlockItem&&menu.getSlot(0).getItem().is(expected)&&menu.getSlot(0).getItem().getCount()==1,"actual exact source preview");
        for(int slot=0;slot<9;slot++)require(ItemStack.matches(before.get(slot),menu.getSlot(slot+1).getItem()),"preview did not debit "+slot);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var actual=menu.getCarried();require(actual.is(expected)&&actual.getCount()==1,"actual exact TAKE1");menu.setCarried(ItemStack.EMPTY);
        for(int slot=0;slot<9;slot++){
            var remaining=menu.getSlot(slot+1).getItem();
            if(slot==0||slot==2){
                var old=ToolItemStateAdapter.read(before.get(slot)).orElseThrow();
                require(remaining.is(before.get(slot).getItem())&&remaining.getCount()==1
                    &&ToolItemStateAdapter.read(remaining).equals(old.use(slot==0?800:400,true)),"exact typed surviving tool "+slot);
            }else require(remaining.isEmpty(),"actual solid consumed "+slot);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);require(menu.getCarried().isEmpty(),"repeat source TAKE0");
        for(int slot:new int[]{0,2}){
            var remaining=menu.getSlot(slot+1).getItem().copy();
            menu.clicked(slot+1,0,ClickType.PICKUP,actor);
            require(ItemStack.matches(menu.getCarried(),remaining)&&menu.getSlot(slot+1).getItem().isEmpty(),"actual tool recovery");
            menu.setCarried(ItemStack.EMPTY);
        }
        return actual;
    }
    private static ItemStack pipe(int id){
        var key=ResourceLocation.parse("gt6modern:transport/fluid_pipe/"+id);var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"actual registered medium pipe "+id);
        return new ItemStack(item);
    }
}
