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

/** Source-paid gas acquisitions and obtained-host operation using accepted shared native witnesses. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03GasBurningBoxAcquisitionGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id,String material,String pipeKind,int largePipe,int wrongSize){}
    private static final List<Source> SOURCES=List.of(
        new Source(1602,"bronze","fluid_pipe",26123,26120),new Source(1611,"arsenic_copper","item_pipe",25353,25352),
        new Source(1612,"arsenic_bronze","item_pipe",25378,25377),new Source(1603,"invar","fluid_pipe",26403,26400),
        new Source(1604,"steel","fluid_pipe",26143,26140),new Source(1605,"chromium","fluid_pipe",26283,26280),
        new Source(1606,"titanium","fluid_pipe",26183,26180),new Source(1610,"netherite","fluid_pipe",26663,26660),
        new Source(1607,"tungsten","fluid_pipe",26203,26200),new Source(1608,"tungstensteel","fluid_pipe",26223,26220),
        new Source(1609,"tantalum_hafnium_carbide","fluid_pipe",26643,26640));

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void gasBurningBoxRegularSourceAcquisition(GameTestHelper helper){verifyAcquisition(helper,false);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void gasBurningBoxDenseSourceAcquisition(GameTestHelper helper){verifyAcquisition(helper,true);}

    private static void verifyAcquisition(GameTestHelper helper,boolean dense){
        var player=player(helper);var menu=bench(helper,player);
        var plate=form("bronze","plate_double");
        var boiler=List.of(ItemStack.EMPTY,plate,ItemStack.EMPTY,plate,tool(player,"iron_wrench"),
            plate,plate,tool(player,"iron_hardhammer"),plate);
        require(!take(player,menu,"machine/boiler_tank/1202",boiler,Map.of(4,800,7,400)).isEmpty(),"paid boiler control");
        for(var source:SOURCES){
            int id=source.id()+(dense?50:0);
            require(!take(player,menu,"machine/burning_box_generator/"+(id-500),grid(player,id-500),Map.of(4,800)).isEmpty(),"paid solid control");
            var legal=gasGrid(player,source,dense);
            rejectAndReport(player,menu,legal,0,form("copper",dense?"plate_quintuple":"plate"),id,"wrong-own-metal");
            rejectAndReport(player,menu,legal,1,form("copper",dense?"plate_double":"plate_dense"),id,"wrong-copper-thickness");
            rejectAndReport(player,menu,legal,6,new ItemStack(Items.BRICK),id,"brick-item-not-block");
            if(dense){
                rejectAndReport(player,menu,legal,7,transport(source.pipeKind(),source.wrongSize()),id,"wrong-pipe-size");
                var wrong=source.id()==1602?SOURCES.get(4):SOURCES.getFirst();
                rejectAndReport(player,menu,legal,7,transport(wrong.pipeKind(),wrong.largePipe()),id,"wrong-pipe-metal");
                if(source.id()==1602)rejectAndReport(player,menu,legal,7,transport("rotational_axle",24812),id,"large-axle-not-pipe");
            }else rejectAndReport(player,menu,legal,7,form("copper","plate_curved"),id,"wrong-curved-metal");
            rejectLiquidShape(player,menu,legal,id);
            require(!take(player,menu,"machine/burning_box_generator/"+id,legal,Map.of(4,800)).isEmpty(),"paid gas acquisition "+id);
            System.out.println("B03_GAS_ACQUISITION id="+id+" material="+source.material()+" dense="+dense
                +" inner="+(dense?source.pipeKind()+"/"+source.largePipe():"plate_curved")
                +" actualWrenchWear=800 consumedOtherSlots=8 result=PASS");
        }
        player.closeContainer();helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void paidGasBurningBoxesPlaceAndConserveMethaneHeat(GameTestHelper helper){
        var player=player(helper);var menu=bench(helper,player);var level=helper.getLevel();
        var runtimeSources=B03GasBurningBoxRuntimeGameTests.representativeSources();
        var acquired=new ArrayList<ItemStack>();
        for(var runtime:runtimeSources){
            int id=runtime.id();boolean dense=id>=1650;
            var source=SOURCES.stream().filter(s->s.id()+(dense?50:0)==id).findFirst().orElseThrow();
            acquired.add(take(player,menu,"machine/burning_box_generator/"+id,gasGrid(player,source,dense),Map.of(4,800)));
        }
        player.closeContainer();
        var hosts=new ArrayList<B03GasBurningBoxRuntimeGameTests.Host>();
        for(int i=0;i<runtimeSources.size();i++){
            var source=runtimeSources.get(i);int id=source.id();var paid=acquired.get(i);
            var pos=helper.absolutePos(new BlockPos(1+4*(i%2),1,1+4*(i/2)));
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            player.setPos(pos.getCenter().add(0,0,2));player.setYRot(0);player.setItemInHand(InteractionHand.MAIN_HAND,paid);
            var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
            require(paid.getItem() instanceof BlockItem block
                &&block.place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,paid,hit)).consumesAction()
                &&player.getMainHandItem().isEmpty(),"placement did not spend actual obtained gas host "+id);
            require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"paid gas host block entity missing "+id);
            var box=(MachineBlockEntity)level.getBlockEntity(pos);
            require(box.liquidBurningBox()!=null&&box.getBlockState().getValue(HorizontalDirectionalBlock.FACING)==Direction.NORTH
                &&box.liquidBurningBox().box.definition().legacyId()==id,"paid gas host identity/runtime mismatch "+id);
            hosts.add(B03GasBurningBoxRuntimeGameTests.hostWithBox(helper,source,pos,box));
            System.out.println("B03_GAS_ACQUIRED_RUNTIME id="+id+" placement=PAID_WORKBENCH");
        }
        var actor=helper.makeMockPlayer(GameType.SURVIVAL);
        require(!actor.isCreative()&&!actor.getAbilities().instabuild,"paid gas/tool fixture must be noncreative");
        B03GasBurningBoxRuntimeGameTests.verifyPaidGasHosts(helper,actor,hosts);
    }

    private static List<ItemStack> gasGrid(ServerPlayer player,Source source,boolean dense){
        var own=form(source.material(),dense?"plate_quintuple":"plate");
        var copper=form("copper",dense?"plate_dense":"plate_double");
        var inside=dense?transport(source.pipeKind(),source.largePipe()):form(source.material(),"plate_curved");
        var brick=new ItemStack(Items.BRICKS);
        return List.of(own,copper,own,brick,tool(player,"iron_wrench"),brick,brick,inside,brick);
    }
    private static void rejectLiquidShape(ServerPlayer player,CraftingMenu menu,List<ItemStack> gas,int id){
        var liquid=List.of(gas.get(0),gas.get(1),gas.get(2),gas.get(7),gas.get(4),gas.get(7),gas.get(6),gas.get(6),gas.get(8));
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(liquid.get(i).copy());
        var preview=menu.getSlot(0).getItem();
        var expected=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/"+(id-200)));
        require(!preview.isEmpty()&&preview.is(expected),"legal liquid control must preview its own non-Gas identity "+id);
        // This is a legal liquid recipe, not an invalid craft. Do not TAKE it.
        require(menu.getCarried().isEmpty(),"unexpected carried output during liquid preview");
        for(int i=0;i<9;i++)require(ItemStack.matches(liquid.get(i),menu.getSlot(i+1).getItem()),"liquid preview debited "+id);
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(ItemStack.EMPTY);
        System.out.println("B03_GAS_ACQUISITION_REJECT id="+id+" reason=liquid-shape OTHER_PREVIEW:"+BuiltInRegistries.ITEM.getKey(expected)+" noGasPayoutNoDebit=true");
    }
    private static void rejectAndReport(ServerPlayer player,CraftingMenu menu,List<ItemStack> grid,int slot,ItemStack part,int id,String reason){
        reject(player,menu,grid,slot,part,id);
        System.out.println("B03_GAS_ACQUISITION_REJECT id="+id+" reason="+reason+" noPreviewNoDebit=true");
    }
    private static ItemStack transport(String kind,int id){
        var key=ResourceLocation.parse("gt6modern:transport/"+kind+"/"+id);var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"missing registered transport "+key);
        return new ItemStack(item);
    }
}
