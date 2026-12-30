// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.Map;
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
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.tool.ToolThermalCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Two actual paid source crucibles, one placed directly and one consumed by highest Smelter acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02TaHfCInnerCrucibleEarnedPlacementGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MATERIAL="tantalum_hafnium_carbide";

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void earnedTaHfCInnerCruciblePlacement(GameTestHelper helper){
        var actor=actor(helper);var menu=bench(helper,actor);var earned=earnInner(actor,menu);
        actor.closeContainer();
        var pos=place(helper,actor,earned,"machine/tool_machine/1043");
        var level=helper.getLevel();
        require(level.getBlockEntity(pos) instanceof ToolSmelteryBlockEntity,"exact earned specialized smeltery absent");
        var host=level.getBlockEntity(pos);
        var entry=MachineCatalog.loadDefault().get(NamespacedId.parse(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString())).orElseThrow();
        var thermal=ToolThermalCatalog.require(entry);
        require(entry.legacyId()==1043&&entry.legacyClass().equals("MultiTileEntitySmeltery")
            &&entry.materialExpression().equals("MT.Ta4HfC5")&&thermal.material().materialId().equals(MaterialId.gt6Modern(MATERIAL)),
            "exact placed source identity/material expression and thermal profile mismatch");
        helper.startSequence().thenIdle(4).thenExecute(()->{
            require(level.getBlockEntity(pos)==host,"actual placed specialized host did not persist");
            System.out.println("B02_TAHFC_EARNED id=1043 actualTake=1 paidParts=7 hammerWear=400 wrenchWear=800 repeat0=true placementSpent=1"
                +" actualSourceMaterial="+entry.materialExpression()+" actualThermalProfile="+thermal.material().materialId()
                +" suppliedRawPlates=true processingNotTested=true PASS");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void earnedTaHfCInnerCrucibleToHighestSmelterPlacement(GameTestHelper helper){
        var actor=actor(helper);var menu=bench(helper,actor);var inner=earnInner(actor,menu);
        // The actual returned cursor stack is retained and transferred directly into the next source grid.
        // No new machine stack or copy of the earned inner is used as the ingredient.
        clear(menu);
        var grid=List.of(tool(actor,"iron_wrench"),inner,tool(actor,"iron_hardhammer"),
            registered("transport/fluid_pipe/26242"),form("tungsten_carbide","casing_machine"),
            registered("transport/fluid_pipe/26242"),new ItemStack(Items.BRICKS),form("copper","plate_double"),new ItemStack(Items.BRICKS));
        var earned=take(actor,menu,grid,registered("machine/basic_processing/20244"),Map.of(0,800,2,400),1);
        require(menu.getSlot(2).getItem().isEmpty(),"actual earned input not consumed by target");
        actor.closeContainer();
        var pos=place(helper,actor,earned,"machine/basic_processing/20244");var level=helper.getLevel();
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"actual earned Smelter host missing");
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        require(host.entry().legacyId()==20244&&host.entry().materialId().equals("gt6modern:tungsten_carbide")
            &&host.basicProcessing()!=null&&host.basicProcessing().config().recipeMapId().equals(StarterRecipeMaps.SMELTER),
            "earned downstream exact material/identity/map mismatch");
        helper.startSequence().thenIdle(4).thenExecute(()->{
            require(level.getBlockEntity(pos)==host&&host.observedServerTicks()>0,"earned target did not persist/tick");
            System.out.println("B02_TAHFC_EARNED_CHAIN inner=1043 innerTake=1 innerParts=7 innerHammerWear=400 innerWrenchWear=800"
                +" actualInnerTransferred=1 innerInputSpent=1 target=20244 targetTake=1 targetParts=7 targetWrenchWear=800 targetHammerWear=400"
                +" repeat0=true placementSpent=1 actualSourceMap="+host.basicProcessing().config().recipeMapId()
                +" suppliedRawPlatesAndOtherParts=true processingNotTested=true PASS");
        }).thenSucceed();
    }

    private static ServerPlayer actor(GameTestHelper helper){
        var actor=GameTestPlayers.create(helper);actor.setGameMode(GameType.SURVIVAL);actor.getAbilities().instabuild=false;
        return actor;
    }
    private static CraftingMenu bench(GameTestHelper helper,ServerPlayer actor){
        var level=helper.getLevel();var table=helper.absolutePos(new BlockPos(1,1,1));
        level.setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());actor.setPos(table.getCenter().add(1,0,0));
        actor.gameMode.useItemOn(actor,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0,.5,0),Direction.UP,table,false));
        require(actor.containerMenu instanceof CraftingMenu&&!actor.getAbilities().instabuild,"actual survival workbench absent");
        return (CraftingMenu)actor.containerMenu;
    }
    private static ItemStack earnInner(ServerPlayer actor,CraftingMenu menu){
        var plate=form(MATERIAL,"plate");
        var grid=List.of(plate.copy(),tool(actor,"iron_hardhammer"),plate.copy(),plate.copy(),tool(actor,"iron_wrench"),
            plate.copy(),plate.copy(),plate.copy(),plate.copy());
        return take(actor,menu,grid,registered("machine/tool_machine/1043"),Map.of(1,400,4,800),-1);
    }
    private static ItemStack take(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid,ItemStack expected,
                                  Map<Integer,Integer> costs,int actualTransferredSlot){
        require(menu.getCarried().isEmpty()&&grid.size()==9&&grid.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"invalid genuine grid");
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int slot=0;slot<9;slot++)menu.getSlot(slot+1).set(slot==actualTransferredSlot?grid.get(slot):grid.get(slot).copy());
        if(actualTransferredSlot>=0)require(menu.getSlot(actualTransferredSlot+1).getItem()==grid.get(actualTransferredSlot),
            "actual returned inner reference not transferred");
        require(ItemStack.matches(menu.getSlot(0).getItem(),expected),"actual exact preview absent "+expected);
        for(int slot=0;slot<9;slot++)require(ItemStack.matches(before.get(slot),menu.getSlot(slot+1).getItem()),"preview debit "+slot);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var earned=menu.getCarried();require(ItemStack.matches(earned,expected),"actual paid target absent "+expected);
        menu.setCarried(ItemStack.EMPTY);
        for(int slot=0;slot<9;slot++){
            var stack=menu.getSlot(slot+1).getItem();
            if(costs.containsKey(slot)){
                var prior=ToolItemStateAdapter.read(before.get(slot)).orElseThrow();
                var after=ToolItemStateAdapter.read(stack).orElseThrow();
                require(stack.is(before.get(slot).getItem())&&stack.getCount()==1&&after.equals(prior.use(costs.get(slot),true).orElseThrow()),"actual tool wear mismatch "+slot);
            }else require(stack.isEmpty(),"unpaid source component "+slot);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);require(menu.getCarried().isEmpty(),"repeat free actual output");
        return earned;
    }
    private static void clear(CraftingMenu menu){for(int slot=1;slot<=9;slot++)menu.getSlot(slot).set(ItemStack.EMPTY);}
    private static BlockPos place(GameTestHelper helper,ServerPlayer actor,ItemStack earned,String path){
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,1,3));
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));actor.setItemInHand(InteractionHand.MAIN_HAND,earned);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:"+path));
        require(actor.getMainHandItem()==earned&&earned.getCount()==1&&earned.getItem() instanceof BlockItem item
            &&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,earned,hit)).consumesAction()
            &&earned.isEmpty()&&actor.getMainHandItem().isEmpty()&&level.getBlockState(pos).is(block),
            "actual paid stack was not spent in survival placement "+path);
        return pos;
    }
    private static ItemStack registered(String path){
        var key=ResourceLocation.parse("gt6modern:"+path);var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"actual registered item missing "+key);
        return new ItemStack(item);
    }
    private static ItemStack form(String material,String variant){return MaterialFormStacks.create(MaterialId.gt6Modern(material),variant,1);}
    private static ItemStack tool(ServerPlayer actor,String name){
        var level=actor.serverLevel();return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/"+name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }
    private static void require(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
}
