// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.CatalogSteamEngine;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Independently paid phase/stop/save witnesses; no fabricated energy or historical player-world access. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03CatalogSteamEnginePaidPhaseAndSavedGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.airexplosion";
    private static final Direction FRONT = Direction.NORTH, REAR = Direction.SOUTH;
    private record Hammer(long stored, boolean pullingBack) {}
    private record Sample(CatalogSteamEngine.Snapshot state, long ticks, Hammer hammer) {}
    private static final class PhaseCounts {
        long paid, positive, negative, singleDebit, noSinkDebit;
    }

    @GameTest(template=TEMPLATE,timeoutTicks=700)
    public void catalogSteam1300PaidSignedFrontAndNoSink(GameTestHelper h) { phase(h,1300,8,15001); }
    @GameTest(template=TEMPLATE,timeoutTicks=700)
    public void catalogSteam1350PaidSignedFrontAndNoSink(GameTestHelper h) { phase(h,1350,32,15002); }

    private static void phase(GameTestHelper h,int id,int q,int hammerId) {
        ServerPlayer actor=B04FilterTestSupport.player(h,at(h,2,2,2));
        MachineBlockEntity source, isolated;
        AutoToolBlockEntity receiver;
        try {
            var plus=hammer(h,actor,at(h,4,14,4),hammerId);
            var minus=hammer(h,actor,at(h,11,14,4),hammerId);
            // Calibration uses the actual independent registered receiver, not the target or its storage.
            for(var control:new AutoToolBlockEntity[]{plus,minus}) {
                long signed=control==plus?q:-q;
                var port=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,control.getBlockPos(),REAR);
                require(port!=null&&hammerReading(h,control).equals(new Hammer(0,false)),"fresh rated physical Hammer");
                var simulated=port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,signed,1),true);
                require(simulated.acceptedPackets()==1&&!simulated.overcharged()&&hammerReading(h,control).equals(new Hammer(0,false)),
                    "actual rated signed simulation without mutation");
                var actual=port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,signed,1),false);
                require(actual.acceptedPackets()==1&&!actual.overcharged()&&hammerReading(h,control).equals(new Hammer(signed>0?q:0,signed<0)),
                    "rated true positive energy and negative phase");
            }
            source=source(h,actor,at(h,4,5,6),id);
            isolated=source(h,actor,at(h,11,5,6),id);
            receiver=hammer(h,actor,source.getBlockPos().relative(FRONT),hammerId);
            require(hammerReading(h,receiver).equals(new Hammer(0,false)),"actual adjacent target receiver empty");
            for(var side:Direction.values())require(h.getLevel().getBlockState(isolated.getBlockPos().relative(side)).isAir(),"isolated no-sink source");
        } finally {B04FilterTestSupport.closePlayer(actor);}
        var counts=new PhaseCounts();
        var previous=new Sample[2];
        var seq=h.startSequence();
        for(int i=0;i<240;i++) {
            seq.thenExecute(()->{
                if(counts.positive>0&&counts.negative>0&&counts.singleDebit>0&&counts.noSinkDebit>0)return;
                counts.paid+=fillForThreshold(h,source);counts.paid+=fillForThreshold(h,isolated);
                previous[0]=new Sample(source.catalogSteamEngine().snapshot(),source.observedServerTicks(),hammerReading(h,receiver));
                previous[1]=new Sample(isolated.catalogSteamEngine().snapshot(),isolated.observedServerTicks(),null);
            }).thenIdle(1).thenExecute(()->{
                if(previous[0]==null)return;
                var after=source.catalogSteamEngine().snapshot();var hAfter=hammerReading(h,receiver);
                long accepted=source.lastEmittedUnits();
                if(accepted>0) {
                    require(accepted>q/2&&accepted<=q*2,"source actual admitted FRONT packet bounded");
                    if(after.piston()<=1 && !hAfter.pullingBack() && hAfter.stored()-previous[0].hammer().stored()==accepted)
                        counts.positive++;
                    if(after.piston()>1&&hAfter.pullingBack())counts.negative++;
                }
                if(singleDebit(previous[0],source,q)&&accepted>0)counts.singleDebit++;
                if(singleDebit(previous[1],isolated,q)){
                    require(isolated.lastEmittedUnits()==0,"actual isolated no-sink output not delivered");
                    counts.noSinkDebit++;
                }
                previous[0]=null;previous[1]=null;
            });
        }
        seq.thenExecute(()->{
            log("PHASE id="+id+" actualSteamPaid="+counts.paid+" actualPositiveReceiverSamples="+counts.positive
                +" actualNegativeReceiverSamples="+counts.negative+" exactSingleDebits="+counts.singleDebit
                +" actualNoSinkSingleDebits="+counts.noSinkDebit);
            require(counts.paid>0&&counts.positive>0&&counts.negative>0&&counts.singleDebit>0&&counts.noSinkDebit>0,
                "actual paid signed FRONT and once/no-sink debit");
        }).thenSucceed();
    }

    private static boolean singleDebit(Sample before,MachineBlockEntity host,int q) {
        if(before==null||host.observedServerTicks()-before.ticks()!=1)return false;
        var after=host.catalogSteamEngine().snapshot();var old=before.state();
        long consumed=old.steamMb()-after.steamMb();
        if(after.stopped()||!after.active()||consumed<0||consumed%200!=0)return false;
        // Both representative tests are exact lead engines at 3000 basis points.
        long produced=consumed/200*30;
        long output=q*(after.state()+1L)/16;
        return output>0&&old.storedKu()+produced-after.storedKu()==output;
    }

    private static long fillForThreshold(GameTestHelper h,MachineBlockEntity host) {
        var state=host.catalogSteamEngine().snapshot();
        if(state.storedKu()>=host.energyState().capacityUnits()/2)return 0;
        var rear=rear(h,host);
        require(rear!=null,"actual live rear source");
        int amount=rear.getTankCapacity(0)-rear.getFluidInTank(0).getAmount();
        if(amount==0)return 0;
        require(rear.fill(steam(amount),IFluidHandler.FluidAction.SIMULATE)==amount
            &&host.catalogSteamEngine().snapshot().equals(state),"actual rear simulation no debit");
        require(rear.fill(steam(amount),IFluidHandler.FluidAction.EXECUTE)==amount,"actual paid Steam fill");
        require(host.catalogSteamEngine().snapshot().steamMb()==state.steamMb()+amount,"actual physical stored Steam");
        return amount;
    }

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public void catalogSteam1300PaidSoftHammerStopDecayAndRestart(GameTestHelper h) {
        ServerPlayer actor=B04FilterTestSupport.player(h,at(h,2,2,2));
        var host=source(h,actor,at(h,4,5,6),1300);
        var coverHost=source(h,actor,at(h,10,5,6),1300);
        var drum=drum(h,actor,coverHost.getBlockPos().east());
        require(drum.fill(distilled(1),IFluidHandler.FluidAction.SIMULATE)==1
            &&drum.getFluidInTank(0).isEmpty()&&drum.fill(distilled(1),IFluidHandler.FluidAction.EXECUTE)==1
            &&drum.drain(distilled(1),IFluidHandler.FluidAction.EXECUTE).getAmount()==1
            &&drum.getFluidInTank(0).isEmpty(),"real independent condensate recipient payment and recovery");
        var coveredRear=rear(h,coverHost);
        require(coveredRear!=null,"actual cached live rear before attachment");
        installRejectingFilter(h,coverHost,actor,REAR);
        require(!coveredRear.isFluidValid(0,steam(200))
            &&coveredRear.fill(steam(200),IFluidHandler.FluidAction.SIMULATE)==0
            &&coveredRear.fill(steam(200),IFluidHandler.FluidAction.EXECUTE)==0
            &&coverHost.catalogSteamEngine().snapshot().steamMb()==0,"actual cached rear resource filter prevents payment");
        removePaidCover(h,coverHost,actor,REAR,Gt6Items.FLUID_FILTER_COVER.get());
        require(coveredRear.fill(steam(200),IFluidHandler.FluidAction.EXECUTE)==200,"real open rear payment after filter removal");
        var cached=rear(h,host);
        require(cached!=null&&cached.fill(steam(3200),IFluidHandler.FluidAction.EXECUTE)==3200,"actual paid complete Steam tank");
        var tool=softHammer();actor.setItemInHand(InteractionHand.MAIN_HAND,tool);
        h.startSequence().thenIdle(5).thenExecute(()->{
            require(host.catalogSteamEngine().snapshot().storedKu()==480,"paid warm subthreshold storage");
            require(drum.drain(distilled(1),IFluidHandler.FluidAction.EXECUTE).getAmount()==1
                &&drum.getFluidInTank(0).isEmpty()&&coverHost.catalogSteamEngine().snapshot().storedKu()==30,"actual open source condensate delivery");
            installPaidCover(h,coverHost,actor,Direction.EAST,Gt6Items.SHUTTER_COVER.get(),Gt6Attachments.SHUTTER.id());
            actor.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            require(((MachineBlock)coverHost.getBlockState().getBlock()).useWithoutItem(coverHost.getBlockState(),h.getLevel(),
                coverHost.getBlockPos(),actor,coverHit(coverHost,Direction.EAST)).consumesAction(),"actual empty-hand shutter inversion");
            require(!coverHost.attachments().accessPolicy(AttachmentSide.EAST).allowsConnection(),"actual closed source shutter");
            require(coveredRear.fill(steam(200),IFluidHandler.FluidAction.EXECUTE)==200,"actual new source payment under shutter");
            require(toolClick(h,host,actor,tool),"paid real soft-hammer stop");
            require(host.catalogSteamEngine().snapshot().stopped(),"actual stop");
            require(rear(h,host)==null&&cached.fill(steam(1),IFluidHandler.FluidAction.EXECUTE)==0,"fresh and cached rear stopped");
        }).thenIdle(1).thenExecute(()->{
            var state=host.catalogSteamEngine().snapshot();
            require(state.storedKu()<480&&host.lastEmittedUnits()==0,"natural stopped paid decay only");
        }).thenIdle(5).thenExecute(()->{
            require(host.catalogSteamEngine().snapshot().storedKu()==0,"actual stopped drain to zero");
            require(drum.getFluidInTank(0).isEmpty()&&coverHost.catalogSteamEngine().snapshot().storedKu()==60
                &&coverHost.catalogSteamEngine().snapshot().steamMb()==0,"closed source shutter discards paid condensate");
            removePaidCover(h,coverHost,actor,Direction.EAST,Gt6Items.SHUTTER_COVER.get());
            installRejectingFilter(h,coverHost,actor,Direction.EAST);
            require(!coverHost.attachments().allowsFluidDrain(AttachmentSide.EAST,distilled(1)),"actual source filter excludes distilled");
            require(coveredRear.fill(steam(200),IFluidHandler.FluidAction.EXECUTE)==200,"actual source payment under output filter");
            require(toolClick(h,host,actor,tool),"paid real soft-hammer restart");
            require(!host.catalogSteamEngine().snapshot().stopped()&&rear(h,host)!=null,"actual restart rear inlet");
            require(rear(h,host).fill(steam(200),IFluidHandler.FluidAction.EXECUTE)==200,"actual new Steam payment");
            log("STOP physical paid wear="+ToolItemStateAdapter.read(tool).orElseThrow().damage()+" actual decay and restart");
        }).thenIdle(5).thenExecute(()->{
            require(host.catalogSteamEngine().snapshot().storedKu()==30&&host.lastEmittedUnits()==0,"actual post-restart paid conversion only");
            require(drum.getFluidInTank(0).isEmpty()&&coverHost.catalogSteamEngine().snapshot().storedKu()==90
                &&coverHost.catalogSteamEngine().snapshot().steamMb()==0,"source resource filter discards paid condensate");
            removePaidCover(h,coverHost,actor,Direction.EAST,Gt6Items.FLUID_FILTER_COVER.get());
        }).thenIdle(5).thenExecute(()->{
            require(drum.getFluidInTank(0).isEmpty(),"discarded condensate not retried after cover removal");
            require(coveredRear.fill(steam(200),IFluidHandler.FluidAction.EXECUTE)==200,"actual fresh open payment");
        }).thenIdle(5).thenExecute(()->{
            require(drum.drain(distilled(1),IFluidHandler.FluidAction.EXECUTE).getAmount()==1
                &&drum.getFluidInTank(0).isEmpty()&&coverHost.catalogSteamEngine().snapshot().storedKu()==120,"actual new unblocked delivery only");
            log("COVER actual rear filter cached denied, open paid condensate twice, closed shutter and output filter each discard1, no retry");
            B04FilterTestSupport.closePlayer(actor);
        }).thenSucceed();
    }

    private static BlockHitResult coverHit(MachineBlockEntity host,Direction side) {
        var pos=host.getBlockPos();return new BlockHitResult(Vec3.atCenterOf(pos).add(side.getStepX()*.5,side.getStepY()*.5,
            side.getStepZ()*.5),side,pos,false);
    }
    private static void faceActor(MachineBlockEntity host,ServerPlayer actor,Direction side) {
        actor.setPos(host.getBlockPos().getCenter().add(side.getStepX()*2,0,side.getStepZ()*2));
    }
    private static void installPaidCover(GameTestHelper h,MachineBlockEntity host,ServerPlayer actor,Direction face,Item item,
                                         org.gt6modern.core.attachment.AttachmentId expected) {
        faceActor(host,actor,face);
        var stack=new ItemStack(item);actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var state=host.getBlockState();
        var result=((MachineBlock)state.getBlock()).useItemOn(stack,state,h.getLevel(),host.getBlockPos(),actor,
            InteractionHand.MAIN_HAND,coverHit(host,face));
        require(result.consumesAction()&&stack.isEmpty()&&actor.getMainHandItem().isEmpty()
            &&host.attachments().attachment(AttachmentDirections.attachmentSide(face)).orElseThrow().id().equals(expected),
            "actual survival cover item consumed and installed through normal machine interaction");
    }
    private static void installRejectingFilter(GameTestHelper h,MachineBlockEntity host,ServerPlayer actor,Direction face) {
        installPaidCover(h,host,actor,face,Gt6Items.FLUID_FILTER_COVER.get(),Gt6Attachments.FLUID_FILTER.id());
        var bucket=new ItemStack(Items.LAVA_BUCKET);actor.setItemInHand(InteractionHand.MAIN_HAND,bucket);
        var state=host.getBlockState();
        require(((MachineBlock)state.getBlock()).useItemOn(bucket,state,h.getLevel(),host.getBlockPos(),actor,InteractionHand.MAIN_HAND,
            coverHit(host,face)).consumesAction()&&bucket.is(Items.LAVA_BUCKET)&&bucket.getCount()==1
            &&Gt6Attachments.FLUID_FILTER.filterId(host.attachments().attachment(AttachmentDirections.attachmentSide(face)).orElseThrow())
                .orElseThrow().toString().equals("minecraft:lava"),"actual normal player fluid sample config without consuming bucket");
    }
    private static void removePaidCover(GameTestHelper h,MachineBlockEntity host,ServerPlayer actor,Direction face,Item item) {
        faceActor(host,actor,face);actor.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        int before=actor.getInventory().countItem(item);actor.setShiftKeyDown(true);
        try {
            var state=host.getBlockState();
            require(((MachineBlock)state.getBlock()).useWithoutItem(state,h.getLevel(),host.getBlockPos(),actor,coverHit(host,face)).consumesAction()
                &&host.attachments().attachment(AttachmentDirections.attachmentSide(face)).isEmpty()
                &&actor.getInventory().countItem(item)==before+1,"actual normal removal returns exactly one paid cover");
        } finally {actor.setShiftKeyDown(false);}
    }
    private static boolean toolClick(GameTestHelper h,MachineBlockEntity host,ServerPlayer actor,ItemStack tool) {
        var pos=host.getBlockPos();actor.setPos(pos.getCenter().add(0,0,2));actor.setItemInHand(InteractionHand.MAIN_HAND,tool);
        long previous=ToolItemStateAdapter.read(tool).orElseThrow().damage();
        var state=host.getBlockState();var hit=new BlockHitResult(Vec3.atCenterOf(pos).add(0,0,-.5),FRONT,pos,false);
        var result=((MachineBlock)state.getBlock()).useItemOn(tool,state,h.getLevel(),pos,actor,InteractionHand.MAIN_HAND,hit);
        long after=ToolItemStateAdapter.read(tool).orElseThrow().damage();
        require(after>previous,"actual physical soft-hammer durability paid");
        return result.consumesAction();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public void catalogSteam1300CapturedLegacyNativeBufferInert(GameTestHelper h) {
        legacy(h,1300,"5f119a8849955e307a47f6c50b45035d4241fae09d699b2afbaf659be9ea1d83");
    }
    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public void catalogSteam1350CapturedLegacyNativeBufferInert(GameTestHelper h) {
        legacy(h,1350,"0f309e369b77663c08c1bee7bc48ff6c7ad0745f879d075e70c82d3ad26d6b7f");
    }

    private static void legacy(GameTestHelper h,int id,String sourceSha) {
        ServerPlayer actor=B04FilterTestSupport.player(h,at(h,2,2,2));
        MachineBlockEntity host;
        try {host=source(h,actor,at(h,4,5,6),id);}
        finally {B04FilterTestSupport.closePlayer(actor);}
        // Only the exact machine payload from the verified generated #1158 saved region.
        var energy=new CompoundTag();energy.putInt("schema_version",1);energy.putString("energy_type","gt6modern:kinetic_push");
        energy.putLong("stored_units",1);energy.putInt("last_sign",1);
        var old=new CompoundTag();old.putInt("schema_version",2);old.putString("machine_id","gt6modern:machine/steam_engine/"+id);
        old.put("energy",energy.copy());var root=new CompoundTag();root.put("gt6modern_machine",old);
        host.loadAdditional(root,h.getLevel().registryAccess());
        require(host.catalogSteamEngine().snapshot().storedKu()==0&&host.catalogSteamEngine().snapshot().steamMb()==0
            &&escrow(host,h).equals(energy),"exact old paid payload inert and new paid state empty");
        h.startSequence().thenIdle(5).thenExecute(()->{
            require(host.catalogSteamEngine().snapshot().storedKu()==0&&host.lastEmittedUnits()==0,"natural migrated idle no free power");
            require(rear(h,host).fill(steam(200),IFluidHandler.FluidAction.EXECUTE)==200,"actual new legal payment");
        }).thenIdle(5).thenExecute(()->{
            var before=host.catalogSteamEngine().snapshot();
            require(before.storedKu()==30&&escrow(host,h).equals(energy),"old escrow separate from actual paid KU30");
            var save=host.saveWithoutMetadata(h.getLevel().registryAccess());
            host.loadAdditional(save,h.getLevel().registryAccess());
            require(host.catalogSteamEngine().snapshot().equals(before)&&escrow(host,h).equals(energy),"typed ordinary load/save roundtrip");
            log("OLD_ACTUAL_SCHEMA id="+id+" originalRegionSha="+sourceSha+" inertOldKU=1 actualNewPaidKU=30");
        }).thenIdle(5).thenExecute(()->{
            require(host.catalogSteamEngine().snapshot().storedKu()==30&&host.lastEmittedUnits()==0
                &&escrow(host,h).equals(energy),"natural new paid state and inert legacy preserved without duplicate");
        }).thenSucceed();
    }

    private static CompoundTag escrow(MachineBlockEntity host,GameTestHelper h) {
        var root=host.saveWithoutMetadata(h.getLevel().registryAccess()).getCompound("gt6modern_machine");
        require(root.getCompound("energy").getLong("stored_units")==0,"old receiver never active");
        return root.getCompound("catalog_steam_engine").getCompound("legacy_steam_native_buffer");
    }
    private static ItemStack softHammer() {
        var stack=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_softhammer")));
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("rubber"),MaterialId.gt6Modern("spruce"),100000,0,0,0,0,"default"));
        return stack;
    }
    private static Hammer hammerReading(GameTestHelper h,AutoToolBlockEntity host) {
        var tag=host.saveWithoutMetadata(h.getLevel().registryAccess()).getCompound("gt6modern_auto_tool");
        require(tag.contains("energy",Tag.TAG_LONG)&&tag.contains("pulling_back",Tag.TAG_BYTE),"actual Hammer persisted fields");
        return new Hammer(tag.getLong("energy"),tag.getBoolean("pulling_back"));
    }
    private static IFluidHandler rear(GameTestHelper h,MachineBlockEntity host) {
        return h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,host.getBlockPos(),REAR);
    }
    private static IFluidHandler drum(GameTestHelper h,ServerPlayer actor,BlockPos pos) {
        var key=ResourceLocation.parse("gt6modern:machine/fluid_tank/32102");
        var block=BuiltInRegistries.BLOCK.get(key);
        require(BuiltInRegistries.BLOCK.getKey(block).equals(key)&&block.asItem() instanceof BlockItem,"actual registered Bronze Drum");
        var support=pos.below();require(h.getLevel().getBlockState(pos).isAir()&&h.getLevel().getBlockState(support).isAir(),"actual drum placement free");
        h.getLevel().setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
        var stack=new ItemStack(block.asItem());actor.setPos(pos.getCenter().add(0,0,2));actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var hit=new BlockHitResult(Vec3.atCenterOf(support).add(0,.5,0),Direction.UP,support,false);
        boolean placed;
        try {placed=((BlockItem)stack.getItem()).place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction();}
        finally {h.getLevel().setBlockAndUpdate(support,Blocks.AIR.defaultBlockState());}
        require(placed&&stack.isEmpty()&&h.getLevel().getBlockEntity(pos) instanceof BronzeDrumBlockEntity,"actual placed Bronze Drum");
        var fluid=h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.WEST);
        require(fluid!=null&&fluid.getFluidInTank(0).isEmpty(),"actual empty side recipient");return fluid;
    }
    private static FluidStack distilled(int n){return new FluidStack(Gt6Fluids.DISTILLED_WATER.get(),n);}
    private static FluidStack steam(int n){return new FluidStack(Gt6Fluids.STEAM.get(),n);}
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static MachineBlockEntity source(GameTestHelper h,ServerPlayer actor,BlockPos pos,int id) {
        var be=place(h,actor,pos,"machine/steam_engine/"+id);
        require(be instanceof MachineBlockEntity && ((MachineBlockEntity)be).entry().legacyId()==id,"actual catalog host "+id);
        return (MachineBlockEntity)be;
    }
    private static AutoToolBlockEntity hammer(GameTestHelper h,ServerPlayer actor,BlockPos pos,int id) {
        var be=place(h,actor,pos,"machine/autotool/"+id);
        require(be instanceof AutoToolBlockEntity,"actual Hammer "+id);return (AutoToolBlockEntity)be;
    }
    private static BlockEntity place(GameTestHelper h,ServerPlayer actor,BlockPos pos,String id) {
        var key=ResourceLocation.parse("gt6modern:"+id);Block block=BuiltInRegistries.BLOCK.get(key);
        require(BuiltInRegistries.BLOCK.getKey(block).equals(key)&&block.asItem() instanceof BlockItem,"real registered block "+id);
        var support=pos.relative(FRONT);require(h.getLevel().getBlockState(pos).isAir()&&h.getLevel().getBlockState(support).isAir(),"isolated physical placement cell");
        h.getLevel().setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
        var stack=new ItemStack(block.asItem());actor.setPos(pos.getCenter().add(0,0,2));actor.setYRot(0);actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var hit=new BlockHitResult(Vec3.atCenterOf(support).add(0,0,.5),REAR,support,false);
        boolean placed;
        try {placed=((BlockItem)stack.getItem()).place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction();}
        finally {h.getLevel().setBlockAndUpdate(support,Blocks.AIR.defaultBlockState());}
        var state=h.getLevel().getBlockState(pos);
        var property=block instanceof AutoToolBlock?BlockStateProperties.FACING:HorizontalDirectionalBlock.FACING;
        require(placed&&stack.isEmpty()&&actor.getMainHandItem().isEmpty()&&state.getBlock()==block
            &&state.hasProperty(property)&&state.getValue(property)==FRONT,"actual paid registry placement/orientation "+id);
        return h.getLevel().getBlockEntity(pos);
    }
    private static void require(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
    private static void log(String message){System.out.println("B03_CATALOG_STEAM_PRODUCT "+message);}
}
