// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04DrainCoverWorldGameTests.*;
import static org.gt6modern.neoforge.attachment.B04PumpCoverAcquisitionGameTests.amount;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.attachments;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.tank;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.ticks;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Authored, NOT_RUN. Embedded survival actors are not independent TCP clients.
 * Direct owned-credit tests below are explicitly adapter contracts, not natural source collection. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04DrainCoverLifecycleGameTests {
    private B04DrainCoverLifecycleGameTests() { }

    @GameTest(template=TEMPLATE,timeoutTicks=100,batch="b04_drain")
    public static void b04drain_paid_shape_permission_no_free_invert_and_exact_crowbar(GameTestHelper h) {
        F f=new F(h,9);
        for(int i=0;i<2;i++) {
            var o=f.place(f.origin.offset(i*5,0,0),i==0?BRONZE:CATALOG);installDrain(f.actor,o,Direction.EAST,cover(1020));
            var installed=attachments(o).savePersistent();
            f.actor.setShiftKeyDown(true);f.actor.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);click(f.actor,o.getBlockPos(),Direction.EAST);f.actor.setShiftKeyDown(false);
            require(installed.equals(attachments(o).savePersistent()),"no free empty-hand pseudo-drain inversion");
            for(String action:List.of("screwdriver","softhammer")) {
                var t=tool(action);f.actor.setItemInHand(InteractionHand.MAIN_HAND,t);click(f.actor,o.getBlockPos(),Direction.EAST);
                require(installed.equals(attachments(o).savePersistent()),"host tools never configure generic Drain mode");
            }
            var second=player(f.level,o.getBlockPos());cleanup(h,()->close(second));
            for(boolean spectator:new boolean[]{true,false}) {
                second.setGameMode(spectator?GameType.SPECTATOR:GameType.SURVIVAL);
                if(!spectator)second.setPos(o.getBlockPos().getX()+30,o.getBlockPos().getY(),o.getBlockPos().getZ());
                var t=tool("crowbar");var before=t.copy();second.setItemInHand(InteractionHand.MAIN_HAND,t);click(second,o.getBlockPos(),Direction.EAST);
                require(ItemStack.matches(before,second.getMainHandItem())&&installed.equals(attachments(o).savePersistent()),"denied spectator/distant actor cannot charge or mutate");
            }
            var worn=B04ConveyorCoverLifecycleGameTests.worn("crowbar",99);var before=worn.copy();f.actor.setItemInHand(InteractionHand.MAIN_HAND,worn);click(f.actor,o.getBlockPos(),Direction.EAST);
            require(ItemStack.matches(before,f.actor.getMainHandItem())&&installed.equals(attachments(o).savePersistent()),"insufficient10000 retains original cover and tool");
            var crowbar=tool("crowbar");before=crowbar.copy();int n=B04PumpCoverLifecycleGameTests.owned(f.actor,cover(1020));f.actor.setItemInHand(InteractionHand.MAIN_HAND,crowbar);click(f.actor,o.getBlockPos(),Direction.EAST);
            assertWork(before,f.actor.getMainHandItem(),"crowbar",10000);require(attachments(o).attachment(AttachmentDirections.attachmentSide(Direction.EAST)).isEmpty()
                &&B04PumpCoverLifecycleGameTests.owned(f.actor,cover(1020))==n+1,"exact paid removal returns original1020 once");
            before=f.actor.getMainHandItem().copy();click(f.actor,o.getBlockPos(),Direction.EAST);
            require(ItemStack.matches(before,f.actor.getMainHandItem())&&B04PumpCoverLifecycleGameTests.owned(f.actor,cover(1020))==n+1,"repeat removal no duplicate refund or fee");
        }
        h.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=100,batch="b04_drain")
    public static void b04drain_rejected_hosts_and_occupied_face_never_consume1020(GameTestHelper h) {
        F f=new F(h,10);int i=0;
        for(String id:List.of("gt6modern:machine/basic_processing/20351","gt6modern:machine/fluid_tank/32067","gt6modern:machine/boiler_tank/1202","gt6modern:brass_item_pipe")) {
            var pos=f.origin.offset(i++*5,0,0);f.set(pos,state(id));var o=f.level.getBlockEntity(pos);require(o!=null&&!DrainCoverHosts.supports(o),"finite host boundary "+id);
            f.actor.setPos(Vec3.atCenterOf(pos).add(0,0,1.5));var supplied=cover(1020);f.actor.setItemInHand(InteractionHand.MAIN_HAND,supplied);click(f.actor,pos,Direction.EAST);
            require(supplied.getCount()==1,"unsupported host preserves paid item");
        }
        var o=f.place(f.origin.south(5),BRONZE);installDrain(f.actor,o,Direction.EAST,cover(1020));var before=attachments(o).savePersistent();
        var supplied=cover(1020);f.actor.setItemInHand(InteractionHand.MAIN_HAND,supplied);click(f.actor,o.getBlockPos(),Direction.EAST);
        require(supplied.getCount()==1&&before.equals(attachments(o).savePersistent()),"occupied face cannot charge a second time");h.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=600,batch="b04_drain")
    public static void b04drain_owned_credit_adapter_exact_components_and_original_received_mask_rollback(GameTestHelper h) {
        F f=new F(h,11);var owners=List.of(f.place(f.origin,BRONZE),f.place(f.origin.east(5),CATALOG));
        for(var o:owners){installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);}
        var r=new Readiness(owners);Probe[] active=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked)
          .thenExecute(()->active[0]=new Probe(h,1,t->{for(var o:owners)signal(f.level,o,Direction.UP,true);},t->{for(var o:owners)require(!attachments(o).hostState().stopped(),"natural controller run before adapter session");}))
          .thenWaitUntil(()->active[0].await()).thenExecute(()->{
            for(var o:owners) {
                var identity=fluid("water",31);identity.set(DataComponents.CUSTOM_NAME,Component.literal("owned Drain identity"));var data=new CompoundTag();data.putString("source","adapter fixture");identity.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
                require(B04PumpCoverAcquisitionGameTests.fluid(f.level,o.getBlockPos(),Direction.WEST).fill(identity,IFluidHandler.FluidAction.EXECUTE)==31,"explicit component-bearing adapter fixture with original WEST receivedFrom");var before=o.saveWithoutMetadata(f.level.registryAccess());
                try(var credit=DrainCoverHosts.openTarget(o,Direction.EAST,Direction.EAST)) {
                    require(credit!=null&&credit.fill(identity.copyWithAmount(13),true)==13,"same owned original channel admits exact credit");
                    require(amount(tank(o))==31&&before.equals(o.saveWithoutMetadata(f.level.registryAccess())),"pending credit is absent from live reads and every persistent field");
                    boolean overlapRejected=false;
                    try(var other=DrainCoverHosts.openTarget(o,Direction.EAST,null)) {
                        overlapRejected=other==null||other.fill(identity.copyWithAmount(1),true)==0;
                    } catch(IllegalStateException expected) { overlapRejected=true; }
                    require(overlapRejected,"second credit cannot mutate original session");
                }
                require(before.equals(o.saveWithoutMetadata(f.level.registryAccess())),"uncommitted close restores original amount/components and receivedFrom payload, no public drain guess");
                try(var credit=DrainCoverHosts.openTarget(o,Direction.EAST,null)) {
                    require(credit!=null&&credit.fill(fluid("lava",13),true)==0,"incompatible real identity refuses");
                }
                require(before.equals(o.saveWithoutMetadata(f.level.registryAccess())),"refusal is byte-exact persistent no-op");
                try(var credit=DrainCoverHosts.openTarget(o,Direction.EAST,null)) {
                    require(credit!=null&&credit.fill(identity.copyWithAmount(13),true)==13&&credit.commit(),"owned ANY exact commit");
                }
                require(amount(tank(o))==44,"commit retained exactly once");
                var taken=tank(o).drain(44,IFluidHandler.FluidAction.EXECUTE);require(taken.getAmount()==44&&FluidStack.isSameFluidSameComponents(taken,identity),"all original components conserved");
                var beforeRemoval=o.saveWithoutMetadata(f.level.registryAccess());
                try(var credit=DrainCoverHosts.openTarget(o,Direction.EAST,null)) {
                    require(credit!=null&&credit.fill(identity.copyWithAmount(13),true)==13,"owned credit exists before actual owner removal");
                    f.level.removeBlockEntity(o.getBlockPos());
                    require(o.isRemoved()&&!credit.commit(),"actual removed owner cannot commit its staged credit");
                }
                require(beforeRemoval.equals(o.saveWithoutMetadata(f.level.registryAccess())),"close restores only original removed owner's payload");
                f.set(o.getBlockPos(),Blocks.AIR.defaultBlockState());f.set(o.getBlockPos(),o.getBlockState());
                var replacement=f.level.getBlockEntity(o.getBlockPos());
                require(replacement!=null&&replacement!=o&&amount(tank(replacement))==0,"replacement cannot inherit another owner's staged credit");
            }
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=600,batch="b04_drain")
    public static void b04drain_pending_credit_first_opaque_snapshot_and_recovery_never_materialize_offer(GameTestHelper h) {
        F f=new F(h,12);var owners=List.of(f.place(f.origin,BRONZE),f.place(f.origin.east(5),CATALOG));
        for(var o:owners){installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);}
        var r=new Readiness(owners);Probe[] active=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked)
          .thenExecute(()->active[0]=new Probe(h,1,t->{for(var o:owners)signal(f.level,o,Direction.UP,true);},t->{for(var o:owners)require(!attachments(o).hostState().stopped(),"natural run before adapter session");}))
          .thenWaitUntil(()->active[0].await()).thenExecute(()->{
            for(var o:owners) {
                var identity=fluid("water",31);identity.set(DataComponents.CUSTOM_NAME,Component.literal("committed original31"));
                require(tank(o).fill(identity,IFluidHandler.FluidAction.EXECUTE)==31,"explicit original committed adapter fixture");
                var original=o.saveWithoutMetadata(f.level.registryAccess());var key=B04PressureValveWorldGameTests.payload(o);
                var partial=new CompoundTag();var pipe=new CompoundTag();pipe.putString("pressure_valve_disconnect","first future mask during pending credit");partial.put(key,pipe);
                var expected=original.copy();expected.getCompound(key).putString("pressure_valve_disconnect","first future mask during pending credit");
                int offer=o instanceof org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity?13:1000;
                try(var credit=DrainCoverHosts.openTarget(o,Direction.EAST,null)) {
                    require(credit!=null&&credit.fill(identity.copyWithAmount(offer),true)==offer,"actual owned session holds a pending offer");
                    require(original.equals(o.saveWithoutMetadata(f.level.registryAccess()))&&amount(tank(o))==31,"save and public reads never contain pending credit");
                    o.loadWithComponents(partial,f.level.registryAccess());
                    require(PressureValveCoverHosts.unreadable(o)&&expected.equals(o.saveWithoutMetadata(f.level.registryAccess())),"FIRST opaque snapshot contains only original committed31 plus incoming bad mask");
                    require(!credit.commit(),"quarantined original owner cannot commit pending credit");
                }
                require(expected.equals(o.saveWithoutMetadata(f.level.registryAccess())),"close cannot rewrite opaque snapshot or resurrect pending fluid");
                // Repair the exact saved envelope, rather than supplying an unrelated fixture inventory.
                var repaired=o.saveWithoutMetadata(f.level.registryAccess());repaired.getCompound(key).put("pressure_valve_disconnect",original.getCompound(key).get("pressure_valve_disconnect").copy());
                o.loadWithComponents(repaired,f.level.registryAccess());
                require(!PressureValveCoverHosts.unreadable(o)&&original.equals(o.saveWithoutMetadata(f.level.registryAccess()))&&amount(tank(o))==31,"repair/reload sees committed31, never original plus discarded offer");
                var taken=tank(o).drain(Integer.MAX_VALUE,IFluidHandler.FluidAction.EXECUTE);
                require(taken.getAmount()==31&&FluidStack.isSameFluidSameComponents(taken,identity),"only original component-bearing31 is extractable after recovery");
            }
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=100,batch="b04_drain")
    public static void b04drain_real_packet_codec_and_initial_tag_are_visual_only_and_stale_safe(GameTestHelper h) {
        F f=new F(h,13);
        for(int i=0;i<2;i++) {
            var o=f.place(f.origin.offset(i*5,0,0),i==0?BRONZE:CATALOG);installDrain(f.actor,o,Direction.EAST,cover(1020));
            require(tank(o).fill(fluid("water",37),IFluidHandler.FluidAction.EXECUTE)==37,"explicit server-only inventory fixture");
            var mirror=o.getType().create(o.getBlockPos(),o.getBlockState());var initial=o.getType().create(o.getBlockPos(),o.getBlockState());
            require(mirror instanceof SideAttachmentHost&&initial instanceof SideAttachmentHost,"real registered mirror factories");
            var clean=mirror.saveWithoutMetadata(f.level.registryAccess());var raw=o.getUpdatePacket();
            require(raw instanceof net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket,"real update packet exists");
            var packet=(net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket)raw;
            require(packet.getPos().equals(o.getBlockPos())&&packet.getType()==o.getType(),"real packet owner coordinates and registered type");
            var tag=o.getUpdateTag(f.level.registryAccess());require(tag.equals(packet.getTag())&&!tag.contains(B04PressureValveWorldGameTests.payload(o))&&!tag.contains("gt6modern_attachments"),"network envelope contains visual projection, no tank or authoritative paid state");
            packet(f.level,mirror,packet);initial.handleUpdateTag(tag.copy(),f.level.registryAccess());
            require(attachments(mirror).visibleVisuals(true).equals(attachments(o).currentVisuals())&&attachments(initial).visibleVisuals(true).equals(attachments(mirror).visibleVisuals(true)),"actual encoded packet and initial chunk tag project exact1020 identically");
            require(attachments(mirror).attachment(AttachmentDirections.attachmentSide(Direction.EAST)).isEmpty()&&clean.equals(mirror.saveWithoutMetadata(f.level.registryAccess())),"visual packet creates neither paid authoritative cover nor fluid");
            var forged=tag.copy();forged.put(B04PressureValveWorldGameTests.payload(o),o.saveWithoutMetadata(f.level.registryAccess()).get(B04PressureValveWorldGameTests.payload(o)).copy());
            mirror.handleUpdateTag(forged,f.level.registryAccess());require(clean.equals(mirror.saveWithoutMetadata(f.level.registryAccess())),"update-tag handler never loads appended inventory persistence");
            f.actor.setItemInHand(InteractionHand.MAIN_HAND,tool("crowbar"));click(f.actor,o.getBlockPos(),Direction.EAST);
            var removed=o.getUpdatePacket();require(removed instanceof net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket,"real removal packet");packet(f.level,mirror,(net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket)removed);
            require(attachments(mirror).visibleVisuals(true).isEmpty(),"real paid removal clears mirror Drain");
            packet(f.level,mirror,packet);require(attachments(mirror).visibleVisuals(true).isEmpty(),"stale prior packet cannot recreate removed cover");
            require(amount(tank(o))==37,"all packet handling leaves authoritative original water unchanged");
        }
        h.succeed();
    }
    private static void packet(net.minecraft.server.level.ServerLevel level,BlockEntity mirror,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet) {
        var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());
        try {net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.STREAM_CODEC.encode(buffer,packet);
            mirror.onDataPacket(null,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.STREAM_CODEC.decode(buffer),level.registryAccess());
        } finally {buffer.release();}
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1200,batch="b04_drain_full_boundary")
    public static void b04drain_full_only_owned_credit_conductor_second_cell_never_force_loads(GameTestHelper h) {
        fullBoundary(h,false);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1200,batch="b04_drain_full_boundary")
    public static void b04drain_full_only_world_source_helper_lava_read_boundary_refuses_without_mutation(GameTestHelper h) {
        fullBoundary(h,true);
    }

    /** Adapter boundary proof: an actual FULL-only owner is deliberately NOT natural-tick evidence.
     * The conductor test exercises real owned-credit commit; the lava test exercises the existing
     * source helper and a real queued neighbor callback. Neither invokes a production tick. */
    private static void fullBoundary(GameTestHelper h,boolean lava) {
        var l=h.getLevel();var ownChunk=new net.minecraft.world.level.ChunkPos(lava?62582:62580,62580);
        var missing=new net.minecraft.world.level.ChunkPos(ownChunk.x+1,ownChunk.z);
        var ticket=net.minecraft.server.level.TicketType.create("b04_drain_full_boundary",java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));
        for(var c:List.of(ownChunk,missing)){require(!l.getForcedChunks().contains(c.toLong()),"fixture has no persisted forced ticket");l.getChunkSource().addRegionTicket(ticket,c,0,c);l.getChunk(c.x,c.z);}
        var pos=new BlockPos(ownChunk.getMinBlockX()+(lava?13:14),l.getMaxBuildHeight()-12,ownChunk.getMinBlockZ()+8);
        var source=pos.east();var far=new BlockPos(missing.getMinBlockX(),pos.getY(),pos.getZ());var touched=new java.util.ArrayList<BlockPos>();
        touched.add(pos);touched.add(source);touched.add(far);if(lava){touched.add(source.east());touched.add(source.below());}
        for(var p:touched)require(l.isEmptyBlock(p),"reserved actual boundary cells start empty");
        l.setBlockAndUpdate(pos,state(CATALOG));var old=l.getBlockEntity(pos);require(old!=null,"real boundary pipe");var actor=player(l,pos);
        installDrain(actor,old,lava?Direction.EAST:Direction.UP,cover(1020));
        if(lava) {
            l.setBlock(source.below(),Blocks.STONE.defaultBlockState(),18);
            l.setBlock(source.east(),Blocks.LAVA.defaultBlockState(),18);
            // Add water last without notifying the lava, so setup cannot perform the very callback under test.
            l.setBlock(source,Blocks.WATER.defaultBlockState(),18);
            require(l.getBlockState(source.east()).is(Blocks.LAVA),"real lava callback read chain is present, not a fake handler");
        } else {
            l.setBlock(source,Blocks.STONE.defaultBlockState(),18);
            require(l.getBlockState(source).isRedstoneConductor(l,source),"real comparator-notification conductor at x15");
            require(tank(old).fill(fluid("water",17),IFluidHandler.FluidAction.EXECUTE)==17,"committed17 fixture while both chunks are loaded");
        }
        var covers=attachments(old).savePersistent();BlockEntity[] fresh=new BlockEntity[1];long[] naturalBefore={0};
        cleanup(h,()->{
            close(actor);for(var c:List.of(ownChunk,missing)){l.getChunkSource().addRegionTicket(ticket,c,0,c);l.getChunk(c.x,c.z);}
            for(var p:touched){l.removeBlockEntity(p);l.setBlock(p,Blocks.AIR.defaultBlockState(),18);}
            for(var c:List.of(ownChunk,missing))l.getChunkSource().removeRegionTicket(ticket,c,0,c);
        });
        l.getChunkSource().save(true);
        for(var c:List.of(ownChunk,missing))l.getChunkSource().removeRegionTicket(ticket,c,0,c);
        h.startSequence().thenWaitUntil(()->{
            require(l.getChunkSource().getChunkNow(ownChunk.x,ownChunk.z)==null&&l.getChunkSource().getChunkNow(missing.x,missing.z)==null&&old.isRemoved(),"both physical chunks evicted and original owner removed");
        }).thenExecute(()->{
            l.getChunkSource().addRegionTicket(ticket,ownChunk,0,ownChunk);l.getChunk(ownChunk.x,ownChunk.z);fresh[0]=l.getBlockEntity(pos);
            require(fresh[0]!=null&&fresh[0]!=old,"owner-only reload constructs actual new pipe");l.getChunkSource().save(true);
        }).thenWaitUntil(()->{
            var c=l.getChunkSource().getChunkNow(ownChunk.x,ownChunk.z);
            require(c!=null&&!c.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)&&DrainCoverHosts.current(l,fresh[0]),"actual FULL-only current owner; never a simulated ticking fixture");
            require(l.getChunkSource().getChunkNow(missing.x,missing.z)==null,"second callback read cell remains physically unloaded");
            require(attachments(fresh[0]).savePersistent().equals(covers)&&amount(tank(fresh[0]))==(lava?0:17),"original paid cover and committed balance survive owner-only reload");
        }).thenExecute(()->{
            naturalBefore[0]=ticks(fresh[0]);
            if(!lava) {
                var before=fresh[0].saveWithoutMetadata(l.registryAccess());
                try(var credit=DrainCoverHosts.openTarget(fresh[0],Direction.UP,null)) {
                    require(credit!=null&&credit.fill(fluid("water",13),true)==13,"real pending owned credit in FULL-only current owner");
                    require(amount(tank(fresh[0]))==17&&before.equals(fresh[0].saveWithoutMetadata(l.registryAccess())),"pending fill preserves committed17 and snapshot");
                }
                require(amount(tank(fresh[0]))==17&&l.getChunkSource().getChunkNow(missing.x,missing.z)==null,"rollback neither changes balance nor calls conductor second-cell lookup");
                try(var credit=DrainCoverHosts.openTarget(fresh[0],Direction.UP,null)) {
                    require(credit!=null&&credit.fill(fluid("water",13),true)==13&&credit.commit(),"real silent owned commit");
                }
                require(amount(tank(fresh[0]))==30&&l.getChunkSource().getChunkNow(missing.x,missing.z)==null,"commit changes only exact13; dirty marking never follows conductor into absent second cell");
            }
        }).thenExecuteFor(25,()->{
            require(l.getChunkSource().getChunkNow(missing.x,missing.z)==null,"physical neighbor absence before each observation");
            if(lava) {
                l.neighborChanged(pos,Blocks.WATER,source);
                require(amount(tank(fresh[0]))==0&&l.getBlockState(source).is(Blocks.WATER),"real neighbor callback queues only, never reenters deletion");
                DrainCoverRuntime.collectWorld(l,fresh[0],Direction.EAST);
                require(amount(tank(fresh[0]))==0&&l.getBlockState(source).is(Blocks.WATER)&&l.getBlockState(source.east()).is(Blocks.LAVA),"finite helper refuses unloaded lava interaction read before any credit, source or neighbor mutation");
            } else require(amount(tank(fresh[0]))==30,"committed balance remains exact with no natural tick");
            require(l.getChunkSource().getChunkNow(missing.x,missing.z)==null&&!l.getForcedChunks().contains(missing.toLong())&&ticks(fresh[0])==naturalBefore[0],"no force-load and no fabricated natural tick evidence");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1500,batch="b04_drain_event_boundary")
    public static void b04drain_full_only_diagonal_sculk_listener_missing_ray_chunk_is_preventively_rejected(GameTestHelper h) {
        lilyListenerBoundary(h,false);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1500,batch="b04_drain_event_boundary")
    public static void b04drain_full_only_calibrated_listener_missing_back_signal_chunk_is_preventively_rejected(GameTestHelper h) {
        lilyListenerBoundary(h,true);
    }

    /** Preventive registry/helper proof only. These fixtures never emit BLOCK_DESTROY, invoke a
     * listener, run its occlusion ray, read calibrated back signal, or call a production tick.
     * Actual endpoint blocks, physical chunk absence and actual registered listeners are observed. */
    private static void lilyListenerBoundary(GameTestHelper h,boolean calibrated) {
        var l=h.getLevel();int radius=net.minecraft.world.level.gameevent.GameEvent.BLOCK_DESTROY.value().notificationRadius();
        require(radius>0,"registered BLOCK_DESTROY has a positive dispatcher radius");
        var origin=new net.minecraft.world.level.ChunkPos(calibrated?62620:62610,62610);
        int x=origin.getMinBlockX()+(calibrated?Math.floorMod(15-radius,16):13),z=origin.getMinBlockZ()+(calibrated?8:13);
        var source=new BlockPos(x,l.getMaxBuildHeight()-12,z);var lily=source.above();var pos=source.west();
        var sensor=calibrated?lily.east(radius):lily.offset(4,0,5);
        var rear=sensor.east();
        // The ordinary sensor's center line crosses this real, deliberately absent intermediate chunk.
        var middle=Vec3.atCenterOf(lily).lerp(Vec3.atCenterOf(sensor),.6);
        var missing=calibrated?new net.minecraft.world.level.ChunkPos(rear):new net.minecraft.world.level.ChunkPos(BlockPos.containing(middle));
        var ownerChunk=new net.minecraft.world.level.ChunkPos(pos);var sensorChunk=new net.minecraft.world.level.ChunkPos(sensor);
        var envelope=blockDestroyChunks(lily);var participants=new java.util.LinkedHashMap<Long,net.minecraft.world.level.ChunkPos>();
        for(var c:envelope)participants.put(c.toLong(),c);participants.put(missing.toLong(),missing);
        require(!missing.equals(ownerChunk)&&!missing.equals(sensorChunk),"absent read chunk differs from both loaded endpoints");
        if(calibrated)require(!envelope.contains(missing)&&envelope.contains(sensorChunk)&&sensor.getX()==sensorChunk.getMaxBlockX(),"calibrated listener is at dispatcher chunk envelope boundary, its back cell outside");
        else require(sensorChunk.x==ownerChunk.x+1&&sensorChunk.z==ownerChunk.z+1&&envelope.contains(missing),"real normal listener sits in loaded diagonal chunk across missing intermediate ray chunk");
        var ticket=net.minecraft.server.level.TicketType.create("b04_drain_event_boundary",java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));
        for(var c:participants.values()){require(!l.getForcedChunks().contains(c.toLong()),"no persisted event-boundary ticket");l.getChunkSource().addRegionTicket(ticket,c,0,c);l.getChunk(c.x,c.z);}
        var actor=player(l,pos);var touched=List.of(pos,source,lily,source.below(),sensor,sensor.below());
        cleanup(h,()->{
            close(actor);for(var c:participants.values()){l.getChunkSource().addRegionTicket(ticket,c,0,c);l.getChunk(c.x,c.z);}
            for(var p:touched){l.removeBlockEntity(p);l.setBlock(p,Blocks.AIR.defaultBlockState(),18);}
            for(var c:participants.values())l.getChunkSource().removeRegionTicket(ticket,c,0,c);
        });
        for(var p:touched)require(l.isEmptyBlock(p),"reserved actual event-boundary cells start empty");
        l.setBlockAndUpdate(pos,state(CATALOG));var old=l.getBlockEntity(pos);require(old!=null,"real original Drain owner");installDrain(actor,old,Direction.EAST,cover(1020));
        l.setBlock(source.below(),Blocks.STONE.defaultBlockState(),18);l.setBlock(source,Blocks.WATER.defaultBlockState(),18);l.setBlock(lily,Blocks.LILY_PAD.defaultBlockState(),18);
        l.setBlock(sensor.below(),Blocks.STONE.defaultBlockState(),18);
        var sensorState=calibrated?Blocks.CALIBRATED_SCULK_SENSOR.defaultBlockState().setValue(net.minecraft.world.level.block.CalibratedSculkSensorBlock.FACING,Direction.WEST):Blocks.SCULK_SENSOR.defaultBlockState();
        l.setBlock(sensor,sensorState,18);var oldSensor=l.getBlockEntity(sensor);
        require(oldSensor instanceof net.minecraft.world.level.block.entity.SculkSensorBlockEntity,"real registered vanilla listener block entity");
        var initial=old.saveWithoutMetadata(l.registryAccess());BlockEntity[] fresh=new BlockEntity[1];BlockEntity[] freshSensor=new BlockEntity[1];long[] tickCount={0};CompoundTag[] listenerBefore=new CompoundTag[1];
        h.startSequence().thenWaitUntil(()->{
            var c=l.getChunkSource().getChunkNow(sensorChunk.x,sensorChunk.z);
            require(c!=null&&c.getBlockEntity(sensor)==oldSensor&&!c.getListenerRegistry(net.minecraft.core.SectionPos.blockToSectionCoord(sensor.getY())).isEmpty(),"actual listener registry populated by normal block entity lifecycle");
        }).thenExecute(()->{
            l.getChunkSource().save(true);for(var c:participants.values())l.getChunkSource().removeRegionTicket(ticket,c,0,c);
        }).thenWaitUntil(()->{
            for(var c:participants.values())require(l.getChunkSource().getChunkNow(c.x,c.z)==null,"all original event-boundary chunks physically evicted");
            require(old.isRemoved()&&oldSensor.isRemoved(),"original owner and listener block entities removed");
        }).thenExecute(()->{
            var reload=calibrated?envelope:List.of(ownerChunk,sensorChunk);
            for(var c:reload){l.getChunkSource().addRegionTicket(ticket,c,0,c);l.getChunk(c.x,c.z);}
            fresh[0]=l.getBlockEntity(pos);freshSensor[0]=l.getBlockEntity(sensor);l.getChunkSource().save(true);
        }).thenWaitUntil(()->{
            var c=l.getChunkSource().getChunkNow(ownerChunk.x,ownerChunk.z);
            require(c!=null&&!c.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)&&fresh[0]!=null&&fresh[0]!=old&&DrainCoverHosts.current(l,fresh[0]),"actual current FULL-only owner, no natural-tick claim");
            require(l.getChunkSource().getChunkNow(missing.x,missing.z)==null,"occlusion/back-signal read chunk remains physically absent");
            var loadedSensor=l.getChunkSource().getChunkNow(sensorChunk.x,sensorChunk.z);
            require(loadedSensor!=null&&freshSensor[0]!=null&&freshSensor[0]!=oldSensor&&loadedSensor.getBlockEntity(sensor)==freshSensor[0]
                &&!loadedSensor.getListenerRegistry(net.minecraft.core.SectionPos.blockToSectionCoord(sensor.getY())).isEmpty(),"reloaded actual vanilla sensor has an actual nonempty section registry");
            require(freshSensor[0].getBlockState().equals(sensorState),"exact normal/calibrated sensor state preserved");
            if(calibrated) {
                for(var part:envelope)require(l.getChunkSource().getChunkNow(part.x,part.z)!=null,"EVERY dispatcher envelope chunk loaded; refusal is not a missing envelope chunk");
                require(sensor.relative(sensorState.getValue(net.minecraft.world.level.block.CalibratedSculkSensorBlock.FACING).getOpposite()).equals(rear),"actual calibrated back-signal position is absent outside envelope");
            } else {
                require(Vec3.atCenterOf(lily).distanceTo(Vec3.atCenterOf(sensor))<=8,"vanilla normal sculk source range8 includes event origin; no listener method is called");
                require(new net.minecraft.world.level.ChunkPos(BlockPos.containing(middle)).equals(missing),"geometric center line crosses missing intermediate chunk; no world ray is executed");
            }
            require(initial.equals(fresh[0].saveWithoutMetadata(l.registryAccess()))&&amount(tank(fresh[0]))==0,"original source-owner balance and paid cover survive endpoint-only reload");
        }).thenExecute(()->{tickCount[0]=ticks(fresh[0]);listenerBefore[0]=freshSensor[0].saveWithoutMetadata(l.registryAccess());})
          .thenExecuteFor(25,()->{
            require(!DrainCoverRuntime.lilyEventQuiescent(l,lily),"preventive guard refuses actual nonempty/unavailable dispatcher envelope without invoking listeners");
            DrainCoverRuntime.collectWorld(l,fresh[0],Direction.EAST);
            require(l.getBlockState(source).equals(Blocks.WATER.defaultBlockState())&&l.getBlockState(lily).is(Blocks.LILY_PAD)
                &&amount(tank(fresh[0]))==0&&initial.equals(fresh[0].saveWithoutMetadata(l.registryAccess())),"refusal precedes source deletion, lily destruction and any fluid credit");
            require(listenerBefore[0].equals(freshSensor[0].saveWithoutMetadata(l.registryAccess())),"listener state unchanged: no vibration/ray/back-signal callback was invoked");
            require(l.getChunkSource().getChunkNow(missing.x,missing.z)==null&&!l.getForcedChunks().contains(missing.toLong())&&ticks(fresh[0])==tickCount[0],"missing read chunk stays null, no forced ticket or invented natural tick");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1900,batch="b04_drain_unload")
    public static void b04drain_physical_chunk_null_removed_owner_cached_io_and_original_persistence(GameTestHelper h) {
        var l=h.getLevel();F f=new F(h,l,new BlockPos(999008,l.getMaxBuildHeight()-12,999008));var o=f.place(f.origin,BRONZE);
        installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);f.set(f.origin.east(),state("gt6modern:riverwater"));
        var r=new Readiness(List.of(o));Probe[] p=new Probe[1];Runnable[] stopped=new Runnable[1];CompoundTag[] saved=new CompoundTag[1];BlockEntity[] fresh=new BlockEntity[1];Readiness[] reload=new Readiness[1];
        var cached=B04PumpCoverAcquisitionGameTests.fluid(l,f.origin,Direction.WEST);var oldChunk=l.getChunkAt(f.origin);
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            boolean[] start={false};p[0]=new Probe(h,21,t->{if(!start[0]){signal(l,o,Direction.UP,true);start[0]=true;}},t->require(amount(tank(o))==900,"native special source supplies real water, no fluid seed"));
        }).thenWaitUntil(()->p[0].await()).thenExecute(()->{
            signal(l,o,Direction.UP,false);long before=ticks(o);stopped[0]=()->require(ticks(o)>before&&attachments(o).hostState().stopped(),"new stopped natural tick before save");
        }).thenWaitUntil(()->stopped[0].run()).thenExecute(()->{
            require(tank(o).drain(123,IFluidHandler.FluidAction.EXECUTE).getAmount()==123,"withdraw only actual collected water");saved[0]=o.saveWithoutMetadata(l.registryAccess());l.save(null,true,false);f.release();
        }).thenWaitUntil(()->require(l.getChunkSource().getChunkNow(f.origin.getX()>>4,f.origin.getZ()>>4)==null&&o.isRemoved(),"actual chunk eviction and removed old owner"))
          .thenExecuteFor(20,()->{
            require(!DrainCoverHosts.current(l,o)&&DrainCoverHosts.openTarget(o,Direction.EAST,null)==null,"stale owner cannot open environmental credit");
            require(cached.fill(fluid("water",1),IFluidHandler.FluidAction.EXECUTE)==0&&cached.drain(1,IFluidHandler.FluidAction.EXECUTE).isEmpty(),"cached public IO cannot resurrect old inventory");
            require(l.getChunkSource().getChunkNow(f.origin.getX()>>4,f.origin.getZ()>>4)==null,"stale lookup never force loads");
            for(var c:f.chunks.values())require(!l.getForcedChunks().contains(c.toLong()),"no persisted forced chunks");
        }).thenExecute(()->{
            f.reload();fresh[0]=l.getBlockEntity(f.origin);require(fresh[0]!=null&&fresh[0]!=o&&l.getChunkAt(f.origin)!=oldChunk,"disk reload constructs distinct physical owner");reload[0]=new Readiness(List.of(fresh[0]));
        }).thenWaitUntil(()->reload[0].visible()).thenExecute(()->reload[0].drainEntityIo()).thenWaitUntil(()->reload[0].ticked()).thenExecute(()->{
            require(attachments(fresh[0]).savePersistent().equals(attachments(o).savePersistent())&&amount(tank(fresh[0]))==777,"exact covers/controller and original collected water persisted");identity(fresh[0],"water");
            require(fresh[0].saveWithoutMetadata(l.registryAccess()).getCompound("gt6modern_pipe").getCompound("tank")
                .equals(saved[0].getCompound("gt6modern_pipe").getCompound("tank")),"original component-bearing tank payload on disk");
            o.clearRemoved();require(!DrainCoverHosts.current(l,o)&&DrainCoverHosts.openTarget(o,Direction.EAST,null)==null,"clearRemoved cannot replace genuine new owner");o.setRemoved();
            boolean[] start={false};p[0]=new Probe(h,21,t->{if(!start[0]){signal(l,fresh[0],Direction.UP,true);start[0]=true;}},t->require(amount(tank(fresh[0]))==900,"new owner resumes actual special source without duplication"));
        }).thenWaitUntil(()->p[0].await()).thenSucceed();
    }
}
