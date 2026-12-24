// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Actual survival workbench payments and obtained host placement; legal components and diesel are supplied fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03LiquidBurningBoxAcquisitionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id, String material, String pipeKind, int largePipe, int wrongSize) {}
    private static final List<Source> SOURCES = List.of(
        new Source(1402,"bronze","fluid_pipe",26123,26120),new Source(1411,"arsenic_copper","item_pipe",25353,25352),
        new Source(1412,"arsenic_bronze","item_pipe",25378,25377),new Source(1403,"invar","fluid_pipe",26403,26400),
        new Source(1404,"steel","fluid_pipe",26143,26140),new Source(1405,"chromium","fluid_pipe",26283,26280),
        new Source(1406,"titanium","fluid_pipe",26183,26180),new Source(1410,"netherite","fluid_pipe",26663,26660),
        new Source(1407,"tungsten","fluid_pipe",26203,26200),new Source(1408,"tungstensteel","fluid_pipe",26223,26220),
        new Source(1409,"tantalum_hafnium_carbide","fluid_pipe",26643,26640));

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void liquidBurningBoxRegularSourceAcquisition(GameTestHelper helper){verifyAcquisition(helper,false);}

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void liquidBurningBoxDenseSourceAcquisition(GameTestHelper helper){verifyAcquisition(helper,true);}

    private static void verifyAcquisition(GameTestHelper helper,boolean dense){
        var player=player(helper);var menu=bench(helper,player);
        var boilerPlate=form("bronze","plate_double");
        var boiler=List.of(ItemStack.EMPTY,boilerPlate,ItemStack.EMPTY,boilerPlate,tool(player,"iron_wrench"),
            boilerPlate,boilerPlate,tool(player,"iron_hardhammer"),boilerPlate);
        require(!take(player,menu,"machine/boiler_tank/1202",boiler,Map.of(4,800,7,400)).isEmpty(),"paid boiler control");
        for(var source:SOURCES){
            int id=source.id()+(dense?50:0);
            require(!take(player,menu,"machine/burning_box_generator/"+(id-300),grid(player,id-300),Map.of(4,800)).isEmpty(),
                "paid corresponding solid control "+(id-300));
            var legal=liquidGrid(player,source,dense);
            rejectAndReport(player,menu,legal,0,form("copper",dense?"plate_quintuple":"plate"),id,"wrong-own-metal");
            rejectAndReport(player,menu,legal,1,form("copper",dense?"plate_double":"plate_dense"),id,"wrong-copper-thickness");
            rejectAndReport(player,menu,legal,6,new ItemStack(Items.BRICK),id,"brick-item-not-block");
            if(dense){
                rejectAndReport(player,menu,legal,3,transport(source.pipeKind(),source.wrongSize()),id,"wrong-pipe-size");
                var wrong=source.id()==1402?SOURCES.get(4):SOURCES.getFirst();
                rejectAndReport(player,menu,legal,3,transport(wrong.pipeKind(),wrong.largePipe()),id,"wrong-pipe-metal");
                if(source.id()==1402)rejectAndReport(player,menu,legal,3,transport("rotational_axle",24812),id,"large-axle-not-pipe");
            }else rejectAndReport(player,menu,legal,3,form("copper","plate_curved"),id,"wrong-curved-metal");
            var paid=take(player,menu,"machine/burning_box_generator/"+id,legal,Map.of(4,800));
            require(!paid.isEmpty(),"paid liquid host missing "+id);
            System.out.println("B03_LIQUID_ACQUISITION id="+id+" material="+source.material()+" dense="+dense
                +" inner="+(dense?source.pipeKind()+"/"+source.largePipe():"plate_curved")
                +" actualWrenchWear=800 consumedOtherSlots=8 result=PASS");
        }
        player.closeContainer();helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void paidLiquidBurningBoxesPlaceAndConserveDieselHeat(GameTestHelper helper){
        var player=player(helper);var menu=bench(helper,player);var level=helper.getLevel();
        var ids=List.of(1402,1404,1452,1459);
        var acquired=new ArrayList<ItemStack>();
        for(int id:ids){
            boolean dense=id>=1450;var source=SOURCES.stream().filter(s->s.id()+(dense?50:0)==id).findFirst().orElseThrow();
            acquired.add(take(player,menu,"machine/burning_box_generator/"+id,liquidGrid(player,source,dense),Map.of(4,800)));
        }
        player.closeContainer();
        var hosts=new ArrayList<B03LiquidBurningBoxRuntimeGameTests.Host>();
        for(int i=0;i<ids.size();i++){
            int id=ids.get(i);var paid=acquired.get(i);
            var pos=helper.absolutePos(new BlockPos(1+4*(i%2),1,1+4*(i/2)));
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            player.setPos(pos.getCenter().add(0,0,2));player.setYRot(0);player.setItemInHand(InteractionHand.MAIN_HAND,paid);
            var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
            require(paid.getItem() instanceof BlockItem block
                &&block.place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,paid,hit)).consumesAction()
                &&player.getMainHandItem().isEmpty(),"placement did not spend actual obtained liquid host "+id);
            require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"paid liquid host block entity missing "+id);
            var box=(MachineBlockEntity)level.getBlockEntity(pos);
            require(box.liquidBurningBox()!=null&&box.getBlockState().getValue(HorizontalDirectionalBlock.FACING)==Direction.NORTH
                &&box.liquidBurningBox().box.definition().legacyId()==id,"paid liquid host runtime/identity mismatch "+id);
            level.setBlockAndUpdate(pos.north(),Blocks.AIR.defaultBlockState());
            var above=B03LiquidBurningBoxRuntimeGameTests.place(helper,"boiler_tank/",1202,pos.above());
            var wrong=B03LiquidBurningBoxRuntimeGameTests.place(helper,"boiler_tank/",1202,pos.east());
            require(above.survivalSteam()!=null&&wrong.survivalSteam()!=null,"missing real receiver fixture");
            hosts.add(new B03LiquidBurningBoxRuntimeGameTests.Host(id,pos,box,above,wrong));
            System.out.println("B03_LIQUID_ACQUIRED_RUNTIME id="+id+" placement=PAID_WORKBENCH");
        }
        // The workbench ServerPlayer mock reports creative for the spray-item replacement path.
        // Keep its actual paid placement, then use the same noncreative survival actor as the accepted runtime witness.
        var actor=helper.makeMockPlayer(GameType.SURVIVAL);
        require(!actor.isCreative()&&!actor.getAbilities().instabuild,"paid fuel/tool fixture must be noncreative");
        B03LiquidBurningBoxRuntimeGameTests.verifyPaidLiquidHosts(helper,actor,hosts);
    }

    private static List<ItemStack> liquidGrid(ServerPlayer player,Source source,boolean dense){
        var own=form(source.material(),dense?"plate_quintuple":"plate");
        var copper=form("copper",dense?"plate_dense":"plate_double");
        var inlet=dense?transport(source.pipeKind(),source.largePipe()):form(source.material(),"plate_curved");
        var brick=new ItemStack(Items.BRICKS);
        return List.of(own,copper,own,inlet,tool(player,"iron_wrench"),inlet,brick,brick,brick);
    }
    private static void rejectAndReport(ServerPlayer player,CraftingMenu menu,List<ItemStack> grid,int slot,ItemStack part,int id,String reason){
        reject(player,menu,grid,slot,part,id);
        System.out.println("B03_LIQUID_ACQUISITION_REJECT id="+id+" reason="+reason+" noPreviewNoDebit=true");
    }
    private static ItemStack transport(String kind,int id){
        var key=ResourceLocation.parse("gt6modern:transport/"+kind+"/"+id);var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"missing registered transport "+key);
        return new ItemStack(item);
    }
}
