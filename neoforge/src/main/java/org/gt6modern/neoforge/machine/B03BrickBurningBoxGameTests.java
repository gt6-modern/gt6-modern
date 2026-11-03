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
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public static void emitterQuarantineAndRecovery1102(GameTestHelper helper){emitterQuarantineAndRecovery(helper,1102);}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public static void emitterQuarantineAndRecovery1199(GameTestHelper helper){emitterQuarantineAndRecovery(helper,1199);}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public static void emitterQuarantineAndRecovery1202(GameTestHelper helper){emitterQuarantineAndRecovery(helper,1202);}
    private static void emitterQuarantineAndRecovery(GameTestHelper helper,int id){
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,2,3));var lamp=pos.east();
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/"+(id==1202?"boiler_tank/":"burning_box_generator/")+id)).get();
        level.setBlockAndUpdate(pos,block.defaultBlockState());var host=(MachineBlockEntity)level.getBlockEntity(pos);
        host.attachments().install(org.gt6modern.core.attachment.AttachmentSide.EAST,
            org.gt6modern.neoforge.attachment.Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
                .withState(org.gt6modern.core.attachment.AttachmentFields.of("signal","15"))
                .withConfiguration(org.gt6modern.core.attachment.AttachmentFields.of("strong","1")));
        level.setBlockAndUpdate(lamp,Blocks.REDSTONE_LAMP.defaultBlockState());level.updateNeighborsAt(pos,block);
        var valid=host.saveWithoutMetadata(level.registryAccess());var bad=valid.copy();bad.getCompound("gt6modern_machine").getCompound("survival_steam").remove("heat");
        helper.startSequence().thenWaitUntil(()->require(level.getBlockState(lamp).getValue(BlockStateProperties.LIT),"baseline emitter did not power lamp"))
            .thenExecute(()->{host.loadAdditional(bad,level.registryAccess());require(host.hasUnreadableSurvivalSteamState(),"bad state accepted");
                require(host.getBlockState().getSignal(level,pos,Direction.WEST)==0,"quarantined weak output");
                require(host.getBlockState().getDirectSignal(level,pos,Direction.WEST)==0,"quarantined strong output");})
            .thenWaitUntil(()->require(!level.getBlockState(lamp).getValue(BlockStateProperties.LIT),"lamp not notified on quarantine"))
            .thenExecute(()->host.loadAdditional(valid,level.registryAccess()))
            .thenWaitUntil(()->{require(!host.hasUnreadableSurvivalSteamState(),"valid recovery rejected");
                require(host.getBlockState().getSignal(level,pos,Direction.WEST)==15,"recovered weak output");
                require(host.getBlockState().getDirectSignal(level,pos,Direction.WEST)==15,"recovered strong output");
                require(level.getBlockState(lamp).getValue(BlockStateProperties.LIT),"lamp not notified on recovery");})
            .thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=80)
    public static void emitterQuarantineThroughStone1199(GameTestHelper helper){
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,2,3));var stone=pos.east();var lamp=stone.east();
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/1199")).get();
        level.setBlockAndUpdate(pos,block.defaultBlockState());var host=(MachineBlockEntity)level.getBlockEntity(pos);
        host.attachments().install(org.gt6modern.core.attachment.AttachmentSide.EAST,
            org.gt6modern.neoforge.attachment.Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
                .withState(org.gt6modern.core.attachment.AttachmentFields.of("signal","15"))
                .withConfiguration(org.gt6modern.core.attachment.AttachmentFields.of("strong","1")));
        level.setBlockAndUpdate(stone,Blocks.STONE.defaultBlockState());level.setBlockAndUpdate(lamp,Blocks.REDSTONE_LAMP.defaultBlockState());
        level.updateNeighborsAtExceptFromFacing(stone,block,Direction.WEST);
        var valid=host.saveWithoutMetadata(level.registryAccess());var bad=valid.copy();bad.getCompound("gt6modern_machine").getCompound("survival_steam").remove("heat");
        helper.startSequence().thenWaitUntil(()->require(level.getBlockState(lamp).getValue(BlockStateProperties.LIT),"baseline stone lamp not powered"))
            .thenExecute(()->host.loadAdditional(bad,level.registryAccess()))
            .thenWaitUntil(()->require(!level.getBlockState(lamp).getValue(BlockStateProperties.LIT),"stone lamp not notified on quarantine"))
            .thenExecute(()->host.loadAdditional(valid,level.registryAccess()))
            .thenWaitUntil(()->require(level.getBlockState(lamp).getValue(BlockStateProperties.LIT),"stone lamp not notified on recovery"))
            .thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void unreadableSteam1102Cold(GameTestHelper helper) { unreadableSteam(helper,1102,false); }
    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void unreadableSteam1102Live(GameTestHelper helper) { unreadableSteam(helper,1102,true); }
    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void unreadableSteam1199Cold(GameTestHelper helper) { unreadableSteam(helper,1199,false); }
    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void unreadableSteam1199Live(GameTestHelper helper) { unreadableSteam(helper,1199,true); }
    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void unreadableSteam1202Cold(GameTestHelper helper) { unreadableSteam(helper,1202,false); }
    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void unreadableSteam1202Live(GameTestHelper helper) { unreadableSteam(helper,1202,true); }
    private static void unreadableSteam(GameTestHelper helper, int id, boolean live) {
        var level=helper.getLevel(); var pos=helper.absolutePos(new BlockPos(3,2,3));
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/"+(id==1202?"boiler_tank/":"burning_box_generator/")+id)).get();
        level.setBlockAndUpdate(pos,block.defaultBlockState());
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        if(id!=1202) host.itemHandler(Direction.UP).insertItem(0,new ItemStack(Items.COAL,3),false);
        else host.fluidHandler(Direction.DOWN).fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE);
        var valid=host.saveWithoutMetadata(level.registryAccess()); var bad=valid.copy();
        var steam=bad.getCompound("gt6modern_machine").getCompound("survival_steam");
        if(id==1202) steam.remove("heat");
        else { steam.putInt("schema",2); steam.putString("pending_type","gt6modern:unknown");steam.putInt("pending_ash",1); }
        if(!live) { level.removeBlockEntity(pos);host=new MachineBlockEntity(pos,block.defaultBlockState());level.setBlockEntity(host); }
        host.loadAdditional(bad,level.registryAccess());
        var before=host.survivalSteam().save();
        for(int i=0;i<10;i++) MachineBlockEntity.serverTick(level,pos,host.getBlockState(),host);
        require(before.equals(host.survivalSteam().save()),"rejected owner ticked");
        var saved=host.saveWithoutMetadata(level.registryAccess());
        require(bad.get("gt6modern_machine").equals(saved.get("gt6modern_machine")),"raw data overwritten");
        level.removeBlockEntity(pos);host=new MachineBlockEntity(pos,block.defaultBlockState());level.setBlockEntity(host);
        host.loadAdditional(saved,level.registryAccess());
        require(bad.get("gt6modern_machine").equals(host.saveWithoutMetadata(level.registryAccess()).get("gt6modern_machine")),"second cold save lost raw data");
        var player=helper.makeMockPlayer(GameType.SURVIVAL);
        var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(id==1202?Items.WATER_BUCKET:Items.COAL));
        var held=player.getMainHandItem().copy();
        require(((MachineBlock)block).useItemOn(player.getMainHandItem(),host.getBlockState(),level,pos,player,InteractionHand.MAIN_HAND,hit)==net.minecraft.world.ItemInteractionResult.FAIL,"rejected interaction allowed");
        require(ItemStack.matches(held,player.getMainHandItem()),"rejected interaction spent input");
        require(((MachineBlock)block).useWithoutItem(host.getBlockState(),level,pos,player,hit)==net.minecraft.world.InteractionResult.FAIL,"rejected extraction allowed");
        require(!block.onDestroyedByPlayer(host.getBlockState(),level,pos,player,true,level.getFluidState(pos)),"player removed unreadable owner");
        var explosion=new net.minecraft.world.level.Explosion(level,null,pos.getX(),pos.getY(),pos.getZ(),4,false,net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
        block.onBlockExploded(host.getBlockState(),level,pos,explosion);
        require(level.getBlockEntity(pos)==host,"explosion removed unreadable owner");
        // Forced world replacement bypasses removal gates, but must never drop stale contents.
        var area=new AABB(pos).inflate(1);
        require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area).isEmpty(),"dirty drop fixture");
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area).isEmpty(),"rejected owner exported items");
        helper.succeed();
    }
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

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void validationAshDestruction1102coalcokePending(GameTestHelper helper) { validationAshDrop(helper,1102,"coal_coke","tiny_dust",false); }

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void validationAshDestruction1102coalcokeStored(GameTestHelper helper) { validationAshDrop(helper,1102,"coal_coke","tiny_dust",true); }

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void validationAshDestruction1102prismanePending(GameTestHelper helper) { validationAshDrop(helper,1102,"prismane","dust",false); }

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void validationAshDestruction1102prismaneStored(GameTestHelper helper) { validationAshDrop(helper,1102,"prismane","dust",true); }

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void validationAshDestruction1199coalcokePending(GameTestHelper helper) { validationAshDrop(helper,1199,"coal_coke","tiny_dust",false); }

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void validationAshDestruction1199coalcokeStored(GameTestHelper helper) { validationAshDrop(helper,1199,"coal_coke","tiny_dust",true); }

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void validationAshDestruction1199prismanePending(GameTestHelper helper) { validationAshDrop(helper,1199,"prismane","dust",false); }

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public static void validationAshDestruction1199prismaneStored(GameTestHelper helper) { validationAshDrop(helper,1199,"prismane","dust",true); }

    private static void validationAshDrop(GameTestHelper helper,int id,String fuel,String form,boolean stored) {
        var level=helper.getLevel(); var pos=helper.absolutePos(new BlockPos(3,2,3));
        level.setBlockAndUpdate(pos,Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/"+id)).get().defaultBlockState());
        var box=(MachineBlockEntity)level.getBlockEntity(pos);
        var input=org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.parse("gt6modern:"+fuel),"dust",1);
        require(box.itemHandler(Direction.UP).insertItem(0,input,false).isEmpty(),"real fuel accepted");
        box.survivalSteam().ignite(); box.survivalSteam().box.tick(true);
        if(stored) for(int i=0;i<30000;i++) box.survivalSteam().box.tick(true);
        require((stored?box.survivalSteam().box.snapshot().ashCount():box.survivalSteam().box.snapshot().pendingAsh())==1,"paid ash produced");
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        var drops=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(pos).inflate(1));
        var expected=org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.parse("gt6modern:dark_ashes"),form,1);
        require(drops.size()==1&&ItemStack.matches(drops.getFirst().getItem(),expected),"wrong actual destruction drop: "+drops.stream().map(e->e.getItem().toString()).toList()+" expected "+expected);
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1000,batch="solid_ash_lifecycle")
    public static void ashPhysicalUnload1102coalcoke(GameTestHelper helper) {
        assertAshPhysicalUnload(helper,1102,"coal_coke",60000);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1000,batch="solid_ash_lifecycle")
    public static void ashPhysicalUnload1102prismane(GameTestHelper helper) {
        assertAshPhysicalUnload(helper,1102,"prismane",180000);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1000,batch="solid_ash_lifecycle")
    public static void ashPhysicalUnload1199coalcoke(GameTestHelper helper) {
        assertAshPhysicalUnload(helper,1199,"coal_coke",20000);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1000,batch="solid_ash_lifecycle")
    public static void ashPhysicalUnload1199prismane(GameTestHelper helper) {
        assertAshPhysicalUnload(helper,1199,"prismane",60000);
    }
    private static void assertAshPhysicalUnload(GameTestHelper helper,int id,String fuel,long heat) {
        var level=helper.getLevel();
        var pos=new BlockPos(954000+(id-1102)*32+(fuel.equals("prismane")?16:0),200,954000);
        var cp=new net.minecraft.world.level.ChunkPos(pos); var cache=level.getChunkSource();
        var oldChunk=level.getChunk(cp.x,cp.z);
        require(level.isEmptyBlock(pos),"fresh lifecycle fixture required");
        level.setBlockAndUpdate(pos,Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/"+id)).get().defaultBlockState());
        var old=(MachineBlockEntity)level.getBlockEntity(pos);
        var front=old.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        level.setBlockAndUpdate(pos.relative(front),Blocks.AIR.defaultBlockState());
        require(!level.isPositionEntityTicking(pos),"fixture must not tick naturally");
        var input=org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.parse("gt6modern:"+fuel),"dust",2);
        require(old.itemHandler(Direction.UP).insertItem(0,input,false).isEmpty(),"paid fuel insertion");
        old.survivalSteam().ignite(); MachineBlockEntity.serverTick(level,pos,old.getBlockState(),old);
        var expected=old.survivalSteam().box.snapshot();
        require(expected.heat()==heat&&expected.fuelCount()==1&&expected.pendingAsh()==1,"paid combustion state");
        require(expected.pendingForm().equals(fuel.equals("coal_coke")?"tiny_dust":"dust"),"exact pending form");
        cache.save(true);
        helper.startSequence().thenWaitUntil(()->require(cache.getChunkNow(cp.x,cp.z)==null&&old.isRemoved(),"waiting physical eviction"))
            .thenExecute(()->{
                var chunk=level.getChunk(cp.x,cp.z); var fresh=(MachineBlockEntity)level.getBlockEntity(pos);
                require(chunk!=oldChunk&&fresh!=null&&fresh!=old,"distinct disk-loaded identities");
                require(expected.equals(fresh.survivalSteam().box.snapshot()),"disk reload changed paid state or ash form");
                MachineBlockEntity.serverTick(level,pos,fresh.getBlockState(),fresh);
                var after=fresh.survivalSteam().box.snapshot();
                require(after.heat()==heat-(id==1102?24:16)&&after.fuelCount()==1&&after.pendingForm().equals(expected.pendingForm()),"reload changed form or repeated burn");
                level.removeBlock(pos,false);
            }).thenSucceed();
    }
}
