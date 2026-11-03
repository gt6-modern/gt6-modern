// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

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
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;
import org.gt6modern.neoforge.gametest.GameTestPlayers;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern") @PrefixGameTestTemplate(false)
public final class B03BrickBurningBoxGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static void require(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
    private static ItemStack boxItem(){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/1199")));}
    private static CraftingMenu bench(GameTestHelper helper,ServerPlayer player){
        var pos=helper.absolutePos(new BlockPos(1,1,1));helper.setBlock(new BlockPos(1,1,1),Blocks.CRAFTING_TABLE);
        var menu=new CraftingMenu(0,player.getInventory(),ContainerLevelAccess.create(helper.getLevel(),pos));player.containerMenu=menu;return menu;
    }
    private static ItemStack take(CraftingMenu menu,ServerPlayer player,Item firestarter){
        for(int slot=0;slot<9;slot++)menu.getSlot(slot+1).set(new ItemStack(slot==7?firestarter:Items.BRICK));
        var before=new ArrayList<ItemStack>();for(int slot=0;slot<9;slot++)before.add(menu.getSlot(slot+1).getItem().copy());
        require(menu.getSlot(0).getItem().is(boxItem().getItem()),"missing 1199 preview");
        for(int slot=0;slot<9;slot++)require(ItemStack.matches(before.get(slot),menu.getSlot(slot+1).getItem()),"preview spent ingredient");
        var remainder=before.get(7).getCraftingRemainingItem();
        menu.clicked(0,0,ClickType.PICKUP,player);var output=menu.getCarried();menu.setCarried(ItemStack.EMPTY);
        require(output.is(boxItem().getItem())&&output.getCount()==1,"wrong acquired output");
        for(int slot=0;slot<9;slot++){
            require(ItemStack.matches(slot==7?remainder:ItemStack.EMPTY,menu.getSlot(slot+1).getItem()),"wrong input or remainder");
            menu.getSlot(slot+1).set(ItemStack.EMPTY);
        }
        menu.clicked(0,0,ClickType.PICKUP,player);require(menu.getCarried().isEmpty(),"free replay");return output;
    }
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public static void paidBrickBoxRecipesAndInvalidInputs(GameTestHelper helper){
        var player=GameTestPlayers.create(helper);player.setGameMode(GameType.SURVIVAL);player.getAbilities().instabuild=false;var menu=bench(helper,player);
        take(menu,player,Items.FIRE_CHARGE);take(menu,player,Items.FLINT_AND_STEEL);
        for(int missing=0;missing<9;missing++){
            for(int slot=0;slot<9;slot++)menu.getSlot(slot+1).set(slot==missing?ItemStack.EMPTY:new ItemStack(slot==7?Items.FIRE_CHARGE:Items.BRICK));
            require(menu.getSlot(0).getItem().isEmpty(),"missing input matched");
            menu.clicked(0,0,ClickType.PICKUP,player);require(menu.getCarried().isEmpty(),"invalid TAKE");
            for(int slot=0;slot<9;slot++)menu.getSlot(slot+1).set(ItemStack.EMPTY);
        }
        helper.succeed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public static void acquiredBrickBoxConsumesCoalAndPowersActualBoilerTurbine(GameTestHelper helper){
        var player=GameTestPlayers.create(helper);player.setGameMode(GameType.SURVIVAL);player.getAbilities().instabuild=false;var level=helper.getLevel();
        var paid=take(bench(helper,player),player,Items.FIRE_CHARGE);var pos=helper.absolutePos(new BlockPos(3,2,3));
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.east(),Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(0,0,2));player.setItemInHand(InteractionHand.MAIN_HAND,paid);
        var hit=new BlockHitResult(Vec3.atCenterOf(pos.east()),Direction.WEST,pos.east(),false);
        require(((BlockItem)paid.getItem()).place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,paid,hit)).consumesAction()&&paid.isEmpty(),"unpaid placement");
        var box=(MachineBlockEntity)level.getBlockEntity(pos);var face=box.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        level.setBlockAndUpdate(pos.relative(face),Blocks.AIR.defaultBlockState());
        var worker=helper.makeMockPlayer(GameType.SURVIVAL);
        var block=(MachineBlock)box.getBlockState().getBlock();var frontHit=new BlockHitResult(Vec3.atCenterOf(pos),face,pos,false);
        worker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.COAL,32));
        var activation=block.useItemOn(worker.getMainHandItem(),box.getBlockState(),level,pos,worker,InteractionHand.MAIN_HAND,frontHit);
        require(worker.getMainHandItem().isEmpty(),"coal unpaid: result="+activation+" mayBuild="+worker.mayBuild()+" creative="+worker.isCreative()+" held="+worker.getMainHandItem()+" fuel="+box.survivalSteam().box.snapshot().fuelCount());
        worker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));
        block.useItemOn(worker.getMainHandItem(),box.getBlockState(),level,pos,worker,InteractionHand.MAIN_HAND,frontHit);
        require(box.survivalSteam().box.snapshot().burning(),"ignition failed");
        level.setBlockAndUpdate(pos.above(),Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/boiler_tank/1202")).get().defaultBlockState());
        level.setBlockAndUpdate(pos.above(2),Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/energy_converter/1512")).get().defaultBlockState().setValue(BlockStateProperties.FACING,Direction.UP));
        var boiler=(MachineBlockEntity)level.getBlockEntity(pos.above());var turbine=(SteamTurbineBlockEntity)level.getBlockEntity(pos.above(2));
        require(level.getCapability(Capabilities.FluidHandler.BLOCK,pos.above(),Direction.NORTH).fill(new FluidStack(Fluids.WATER,3000),FluidAction.EXECUTE)==3000,"water payment");
        for(int i=0;i<16000&&turbine.consumedSteam()==0;i++){
            MachineBlockEntity.serverTick(level,pos,box.getBlockState(),box);
            MachineBlockEntity.serverTick(level,pos.above(),boiler.getBlockState(),boiler);
            SteamTurbineBlockEntity.serverTick(level,pos.above(2),turbine.getBlockState(),turbine);
        }
        require(turbine.consumedSteam()>0,"no actual turbine steam consumption");
        require(box.survivalSteam().box.snapshot().fuelCount()<32&&boiler.survivalSteam().boiler.snapshot().water()<3000,"fuel or water not spent");
        helper.succeed();
    }
}
