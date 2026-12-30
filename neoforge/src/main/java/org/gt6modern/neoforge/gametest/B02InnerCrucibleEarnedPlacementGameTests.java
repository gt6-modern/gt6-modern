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
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.tool.ToolThermalCatalog;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Actually paid and placed each exact source machine; no processing or earned raw component claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02InnerCrucibleEarnedPlacementGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void earnedQuartzInnerCruciblePlacement(GameTestHelper helper){
        earn(helper,1018,true);
    }
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void earnedIridiumInnerCruciblePlacement(GameTestHelper helper){
        earn(helper,1039,false);
    }
    private static void earn(GameTestHelper helper,int id,boolean quartz){
        var costs=Map.of(1,400,4,quartz?400:800);
        var actor=GameTestPlayers.create(helper);actor.setGameMode(GameType.SURVIVAL);actor.getAbilities().instabuild=false;
        var level=helper.getLevel();var table=helper.absolutePos(new BlockPos(1,1,1));
        level.setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());
        actor.setPos(table.getCenter().add(1,0,0));
        actor.gameMode.useItemOn(actor,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0,.5,0),Direction.UP,table,false));
        require(actor.containerMenu instanceof CraftingMenu&&!actor.getAbilities().instabuild,"actual survival workbench absent");
        var menu=(CraftingMenu)actor.containerMenu;
        var part=quartz?new ItemStack(Items.QUARTZ):form("iridium","plate");
        var grid=List.of(part.copy(),tool(actor,"iron_hardhammer"),part.copy(),part.copy(),
            quartz?chisel():tool(actor,"iron_wrench"),part.copy(),part.copy(),part.copy(),part.copy());
        var expected=registered("machine/tool_machine/"+id);
        for(int slot=0;slot<9;slot++)menu.getSlot(slot+1).set(grid.get(slot).copy());
        require(menu.getCarried().isEmpty()&&ItemStack.matches(menu.getSlot(0).getItem(),expected),"actual legal preview missing "+id);
        for(int slot=0;slot<9;slot++)require(ItemStack.matches(grid.get(slot),menu.getSlot(slot+1).getItem()),"preview debit "+slot);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var earned=menu.getCarried();require(ItemStack.matches(earned,expected),"actual paid output absent "+id);
        menu.setCarried(ItemStack.EMPTY);
        for(int slot=0;slot<9;slot++){
            var stack=menu.getSlot(slot+1).getItem();
            if(costs.containsKey(slot)){
                var before=ToolItemStateAdapter.read(grid.get(slot)).orElseThrow();
                var after=ToolItemStateAdapter.read(stack).orElseThrow();
                require(stack.is(grid.get(slot).getItem())&&stack.getCount()==1&&after.equals(before.use(costs.get(slot),true).orElseThrow()),"actual tool wear mismatch "+slot);
            }else require(stack.isEmpty(),"unpaid source component "+slot);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);require(menu.getCarried().isEmpty(),"repeat free workbench output");
        actor.closeContainer();
        var pos=helper.absolutePos(new BlockPos(3,1,3));
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));actor.setItemInHand(InteractionHand.MAIN_HAND,earned);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/"+id));
        require(earned.getItem() instanceof BlockItem item&&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,earned,hit)).consumesAction()
            &&earned.isEmpty()&&actor.getMainHandItem().isEmpty()&&level.getBlockState(pos).is(block),
            "actual paid stack was not spent in survival placement "+id);
        require(level.getBlockEntity(pos) instanceof ToolSmelteryBlockEntity,"exact earned specialized smeltery absent");
        var host=level.getBlockEntity(pos);
        var placedId=BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        var entry=MachineCatalog.loadDefault().get(NamespacedId.parse(placedId.toString())).orElseThrow();
        var thermal=ToolThermalCatalog.require(entry);
        require(entry.legacyId()==id&&entry.legacyClass().equals("MultiTileEntitySmeltery")
            &&entry.materialExpression().equals(quartz?"ANY.Quartz":"MT.Ir")
            &&thermal.material().materialId().equals(MaterialId.gt6Modern(quartz?"any/quartz":"iridium")),
            "exact placed source identity/material expression and thermal profile mismatch");
        helper.startSequence().thenIdle(4).thenExecute(()->{
            require(level.getBlockEntity(pos)==host&&level.getBlockState(pos).is(block),"actual placed host did not persist");
            System.out.println("B02_INNER_CRUCIBLE_EARNED id="+id+" actualTake=1 paidParts=7 hammerWear=400 secondToolWear="
                +costs.get(4)+" repeat0=true placementSpent=1 actualSourceMaterial="+entry.materialExpression()
                +" actualThermalProfile="+thermal.material().materialId()+" suppliedParts=true processingNotTested=true PASS");
        }).thenSucceed();
    }

    private static ItemStack chisel(){
        var stack=registered("standalone_tool_chisel");
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),
            100000,0,0,0,0,"default"));
        return stack;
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
