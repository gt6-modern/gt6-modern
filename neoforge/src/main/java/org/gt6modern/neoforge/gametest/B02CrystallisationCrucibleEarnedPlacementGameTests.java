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
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Actually paid and placed each exact source machine; no processing or earned raw component claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02CrystallisationCrucibleEarnedPlacementGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final Map<Integer,Integer> COSTS=Map.of(0,800,2,400);
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void earnedSteelCrystallisationCruciblePlacement(GameTestHelper helper){
        earn(helper,20251,"steel",26142,1018);
    }
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void earnedInvarCrystallisationCruciblePlacement(GameTestHelper helper){
        earn(helper,20252,"invar",26402,1039);
    }
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void earnedTitaniumCrystallisationCruciblePlacement(GameTestHelper helper){
        earn(helper,20253,"titanium",26182,1039);
    }
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void earnedTungstenCarbideCrystallisationCruciblePlacement(GameTestHelper helper){
        earn(helper,20254,"tungsten_carbide",26242,1039);
    }

    private static void earn(GameTestHelper helper,int id,String material,int pipe,int inner){
        var actor=GameTestPlayers.create(helper);actor.setGameMode(GameType.SURVIVAL);actor.getAbilities().instabuild=false;
        var level=helper.getLevel();var table=helper.absolutePos(new BlockPos(1,1,1));
        level.setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());
        actor.setPos(table.getCenter().add(1,0,0));
        actor.gameMode.useItemOn(actor,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0,.5,0),Direction.UP,table,false));
        require(actor.containerMenu instanceof CraftingMenu&&!actor.getAbilities().instabuild,"actual survival workbench absent");
        var menu=(CraftingMenu)actor.containerMenu;
        var grid=List.of(tool(actor,"iron_wrench"),registered("machine/tool_machine/"+inner),tool(actor,"iron_hardhammer"),
            registered("transport/fluid_pipe/"+pipe),form(material,"casing_machine_double"),registered("transport/fluid_pipe/"+pipe),
            new ItemStack(Items.BRICKS),form("copper","plate_double"),new ItemStack(Items.BRICKS));
        var expected=registered("machine/basic_processing/"+id);
        for(int slot=0;slot<9;slot++)menu.getSlot(slot+1).set(grid.get(slot).copy());
        require(menu.getCarried().isEmpty()&&ItemStack.matches(menu.getSlot(0).getItem(),expected),"actual legal preview missing "+id);
        for(int slot=0;slot<9;slot++)require(ItemStack.matches(grid.get(slot),menu.getSlot(slot+1).getItem()),"preview debit "+slot);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var earned=menu.getCarried();require(ItemStack.matches(earned,expected),"actual paid output absent "+id);
        menu.setCarried(ItemStack.EMPTY);
        for(int slot=0;slot<9;slot++){
            var stack=menu.getSlot(slot+1).getItem();
            if(COSTS.containsKey(slot)){
                var before=ToolItemStateAdapter.read(grid.get(slot)).orElseThrow();
                var after=ToolItemStateAdapter.read(stack).orElseThrow();
                require(stack.is(grid.get(slot).getItem())&&stack.getCount()==1&&after.equals(before.use(COSTS.get(slot),true).orElseThrow()),"actual tool wear mismatch "+slot);
            }else require(stack.isEmpty(),"unpaid source component "+slot);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);require(menu.getCarried().isEmpty(),"repeat free workbench output");
        actor.closeContainer();
        var pos=helper.absolutePos(new BlockPos(3,1,3));
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));actor.setItemInHand(InteractionHand.MAIN_HAND,earned);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/basic_processing/"+id));
        require(earned.getItem() instanceof BlockItem item&&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,earned,hit)).consumesAction()
            &&earned.isEmpty()&&actor.getMainHandItem().isEmpty()&&level.getBlockState(pos).is(block),
            "actual paid stack was not spent in survival placement "+id);
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"exact earned host block entity absent");
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        require(host.entry().legacyId()==id&&host.entry().materialId().equals("gt6modern:"+material)
            &&host.basicProcessing()!=null&&host.basicProcessing().config().recipeMapId().equals(StarterRecipeMaps.CRYSTALLISATION_CRUCIBLE),
            "exact placed source host identity/material/map mismatch");
        helper.startSequence().thenIdle(4).thenExecute(()->{
            require(host.observedServerTicks()>0&&level.getBlockEntity(pos)==host&&level.getBlockState(pos).is(block),
                "actual placed host did not persist/tick");
            System.out.println("B02_CRYSTALLISATION_CRUCIBLE_EARNED id="+id+" material="+material+" inner="+inner+" pipe="+pipe
                +" actualTake=1 paidParts=7 wrenchWear=800 hammerWear=400 repeatedTake=0 placementSpent=1"
                +" actualSourceMap="+host.basicProcessing().config().recipeMapId()+" suppliedParts=true processingNotTested=true PASS");
        }).thenSucceed();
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
