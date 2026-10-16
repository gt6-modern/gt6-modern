// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04PressureValveWorldGameTests.*;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.gas;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Opt-in A/B/C in three JVMs, one original world and actual player.dat. Never reconstructs B/C fluid. */
@EventBusSubscriber(modid="gt6modern",bus=EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04PressureValveRestartGameTests {
    private static final BlockPos BASE=new BlockPos(18888,180,18888),MARKER=BASE.south(4),FAR=BASE.east(512);
    private static final UUID PLAYER=UUID.fromString("b0420000-2026-4000-8000-000000000029");
    private static final String PROCESS=UUID.randomUUID().toString();
    private static final long PID=ProcessHandle.current().pid();
    private static final TicketType<ChunkPos> TICKET=TicketType.create("b04_pressure_valve_restart",Comparator.comparingLong(ChunkPos::toLong));
    private B04PressureValveRestartGameTests() { }
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if(Boolean.getBoolean("gt6modern.pressureValveRestartTests"))event.register(B04PressureValveRestartGameTests.class);
    }
    private static BlockPos pos(int index) {return index==0?BASE:FAR;}
    private static void retain(ServerLevel level,BlockPos pos) {
        var chunk=new ChunkPos(pos);require(!level.getForcedChunks().contains(chunk.toLong()),"manual fixture must not inherit persistent forced chunk");
        level.getChunkSource().addRegionTicket(TICKET,chunk,2,chunk);level.getChunk(chunk.x,chunk.z);
    }
    private static void release(ServerLevel level,BlockPos pos) {
        var chunk=new ChunkPos(pos);level.getChunkSource().removeRegionTicket(TICKET,chunk,2,chunk);
    }
    private static boolean farUnloaded(ServerLevel level) {
        var chunk=new ChunkPos(FAR);return !level.getForcedChunks().contains(chunk.toLong())&&level.getChunkSource().getChunkNow(chunk.x,chunk.z)==null;
    }
    private static BlockEntity owner(ServerLevel level,int index) {
        var owner=level.getBlockEntity(pos(index));require(owner!=null&&PressureValveCoverHosts.supports(owner),"original saved single-tank owner "+index);return owner;
    }
    private static List<BlockEntity> owners(ServerLevel level) {return List.of(owner(level,0),owner(level,1));}
    private static CompoundTag marker(ServerLevel level) {
        var data=container(level,MARKER).getItem(0).get(DataComponents.CUSTOM_DATA);require(data!=null,"previous persisted marker required");return data.copyTag();
    }
    private static void marker(ServerLevel level,CompoundTag data) {
        var paper=new ItemStack(Items.PAPER);paper.set(DataComponents.CUSTOM_DATA,CustomData.of(data));container(level,MARKER).setItem(0,paper);
    }
    private static void signal(ServerLevel level,BlockEntity owner,boolean on) {
        level.setBlockAndUpdate(owner.getBlockPos().above(),(on?Blocks.REDSTONE_BLOCK:Blocks.AIR).defaultBlockState());
    }
    private static CompoundTag stable(ServerLevel level,BlockEntity owner) {
        var data=owner.saveWithoutMetadata(level.registryAccess());
        var pipe=data.getCompound(payload(owner));pipe.remove("last_flow_game_time");pipe.remove("transferred_amount");
        // These are ordinary flow telemetry; quantities, identities, components, origins and Valve mask stay exact.
        return data;
    }
    private static void remember(ServerLevel level,CompoundTag tag) {
        for(int i=0;i<2;i++){tag.put("owner_"+i,stable(level,owner(level,i)));tag.putLong("remaining_"+i,stored(owner(level,i)));}
    }
    private static void verify(ServerLevel level,CompoundTag tag) {
        require(tag.getString("world").equals(level.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toString()),"same original world path");
        for(int i=0;i<2;i++) {
            require(stable(level,owner(level,i)).equals(tag.getCompound("owner_"+i)),"disk component/origin/mask/paid cover exact "+i);
            require(stored(owner(level,i))==tag.getLong("remaining_"+i),"actual original gas amount "+i);
        }
    }
    private static void savePlayer(ServerLevel level,ServerPlayer actor,CompoundTag tag) {
        actor.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);tag.put("inventory",actor.getInventory().save(new ListTag()));
        level.getServer().getPlayerList().remove(actor);close(actor);
    }
    private static ServerPlayer loadPlayer(ServerLevel level,CompoundTag tag) {
        var actor=player(level,BASE,PLAYER);require(level.getServer().getPlayerList().load(actor).isPresent(),"real player.dat required");
        require(actor.getInventory().save(new ListTag()).equals(tag.getList("inventory",Tag.TAG_COMPOUND)),"paid tool and returned exact2000 survive player.dat");actor.getInventory().selected=8;return actor;
    }
    private static void log(ServerLevel level,String phase,CompoundTag tag) {
        com.mojang.logging.LogUtils.getLogger().info("B04_PRESSURE_VALVE_RESTART phase={} pid={} process={} aPid={} bPid={} aProcess={} bProcess={} world={} run={} remainingBronze={} remainingCatalog={} exhausted={} playerDat=true independentTcp=false normalSaveFlushStopRequired=true",
            phase,PID,PROCESS,tag.getLong("a_pid"),tag.getLong("b_pid"),tag.getString("a_process"),tag.getString("b_process"),tag.getString("world"),tag.getString("run"),tag.getLong("remaining_0"),tag.getLong("remaining_1"),tag.getLong("exhausted"));
    }

    @GameTest(template=TEMPLATE,templateNamespace="gt6modern",manualOnly=true,timeoutTicks=1800)
    public static void b04valve_restart_a_paid_fixture_natural_disconnect_physical_unload_save(GameTestHelper h) {
        var level=h.getLevel();retain(level,BASE);retain(level,FAR);require(level.isEmptyBlock(MARKER),"A refuses to overwrite existing original-world marker");
        level.setBlockAndUpdate(MARKER,Blocks.CHEST.defaultBlockState());var actor=player(level,BASE,PLAYER);actor.getInventory().selected=8;
        var tag=new CompoundTag();tag.putString("run",UUID.randomUUID().toString());tag.putString("phase","a");tag.putString("a_process",PROCESS);tag.putLong("a_pid",PID);
        tag.putString("world",level.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toString());
        for(int i=0;i<2;i++) {
            var p=pos(i);require(level.isEmptyBlock(p)&&level.isEmptyBlock(p.west())&&level.isEmptyBlock(p.above()),"A fixture positions must be empty");
            level.setBlockAndUpdate(p,state(i==0?BRONZE:CATALOG));var owner=owner(level,i);installValve(actor,owner,Direction.WEST,cover(2000));
            B04VentCoverWorldGameTests.installStop(actor,owner,Direction.UP);level.setBlockAndUpdate(p.west(),Blocks.STONE.defaultBlockState());
        }
        var readiness=valveReady(owners(level));Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            long[] initial={0};probe[0]=new Probe(h,3,tick->{
                if(initial[0]==0)for(int i=0;i<2;i++) {
                    var owner=owner(level,i);long capacity=capacity(owner);var gas=gas("air",1);
                    var component=new CompoundTag();component.putString("origin","phase A original fixture gas");component.putInt("pipe",i);gas.set(DataComponents.CUSTOM_DATA,CustomData.of(component));
                    seed(owner,gas,capacity);tag.putLong("initial_"+i,capacity);initial[0]+=capacity;signal(level,owner,true);
                }
            },tick->{for(int i=0;i<2;i++)require(stored(owner(level,i))==capacity(owner(level,i))&&PressureValveCoverHosts.disconnected(owner(level,i),Direction.WEST),"natural full gas kept by collision, durable post mask");});
        }).thenWaitUntil(()->probe[0].await()).thenExecute(()->owners(level).forEach(o->signal(level,o,false)))
          .thenWaitUntil(()->{for(var owner:owners(level))require(((SideAttachmentHost)owner).attachments().hostState().stopped(),"natural stop before save");})
          .thenExecute(()->{
              remember(level,tag);tag.putLong("exhausted",0);savePlayer(level,actor,tag);level.save(null,true,false);release(level,FAR);
          }).thenWaitUntil(()->require(farUnloaded(level),"A must physically evict remote original chunk, FULL is insufficient"))
          .thenExecute(()->{tag.putBoolean("a_far_unloaded",true);marker(level,tag);level.save(null,true,false);log(level,"A_SAVE_FLUSH_NORMAL_STOP",tag);require(farUnloaded(level),"marker save cannot reload far fixture");})
          .thenSucceed();
    }

    @GameTest(template=TEMPLATE,templateNamespace="gt6modern",manualOnly=true,timeoutTicks=900)
    public static void b04valve_restart_b_original_disk_gas_exhaust_paid_remove_and_save(GameTestHelper h) {
        var level=h.getLevel();retain(level,BASE);var tag=marker(level);
        require(tag.getString("phase").equals("a")&&!tag.getString("a_process").equals(PROCESS)&&tag.getLong("a_pid")!=PID,"B requires distinct JVM/PID after A normal stop");
        require(tag.getBoolean("a_far_unloaded")&&farUnloaded(level),"B begins with physically unloaded far fixture");
        ValveReadiness[] readiness=new ValveReadiness[1];Probe[] probe=new Probe[1];ServerPlayer[] actor=new ServerPlayer[1];
        h.startSequence().thenExecuteFor(21,()->require(farUnloaded(level),"B observes without force-loading original remote chunk"))
          .thenExecute(()->{retain(level,FAR);readiness[0]=valveReady(owners(level));})
          .thenWaitUntil(()->readiness[0].visible()).thenExecute(()->readiness[0].drainEntityIo()).thenWaitUntil(()->readiness[0].ticked()).thenExecute(()->{
              verify(level,tag);actor[0]=loadPlayer(level,tag);var p=actor[0];var catalog=owner(level,1);var crowbar=tool("crowbar");var before=crowbar.copy();
              p.setPos(Vec3.atCenterOf(FAR).add(0,0,1.5));p.setItemInHand(InteractionHand.MAIN_HAND,crowbar);valveUse(p,FAR,Direction.WEST);assertWork(before,p.getMainHandItem(),"crowbar",10000);
              require(!PressureValveCoverHosts.hasValve(catalog,Direction.WEST)&&PressureValveCoverHosts.disconnected(catalog,Direction.WEST)&&B04PressureValveLifecycleGameTests.owned(p)==1,"paid cover returned once, historical mask retained");
              p.getInventory().setItem(2,p.getMainHandItem().copy());p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
              probe[0]=new Probe(h,3,tick->{for(var owner:owners(level)){level.setBlockAndUpdate(owner.getBlockPos().west(),Blocks.AIR.defaultBlockState());signal(level,owner,true);}},tick->{
                  require(stored(owner(level,0))==0,"Bronze exhausts actual A gas without reseeding");
                  require(stored(catalog)==tag.getLong("initial_1"),"removed catalog Valve neither resurrects nor loses original gas");
              });
          }).thenWaitUntil(()->probe[0].await()).thenExecute(()->owners(level).forEach(o->signal(level,o,false)))
          .thenWaitUntil(()->{for(var owner:owners(level))require(((SideAttachmentHost)owner).attachments().hostState().stopped(),"natural stop before B snapshot");})
          .thenExecute(()->{
              tag.putString("phase","b");tag.putString("b_process",PROCESS);tag.putLong("b_pid",PID);tag.putLong("exhausted",tag.getLong("initial_0"));
              remember(level,tag);savePlayer(level,actor[0],tag);marker(level,tag);level.save(null,true,false);log(level,"B_SAVE_FLUSH_NORMAL_STOP",tag);
          }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,templateNamespace="gt6modern",manualOnly=true,timeoutTicks=900)
    public static void b04valve_restart_c_original_player_refund_paid_reconnect_and_gas_balance(GameTestHelper h) {
        var level=h.getLevel();retain(level,BASE);retain(level,FAR);var tag=marker(level);
        require(tag.getString("phase").equals("b")&&!tag.getString("a_process").equals(PROCESS)&&!tag.getString("b_process").equals(PROCESS)
            &&tag.getLong("a_pid")!=PID&&tag.getLong("b_pid")!=PID,"C requires a third distinct JVM/PID");
        var readiness=valveReady(owners(level));Probe[] probe=new Probe[1];ServerPlayer[] actor=new ServerPlayer[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            verify(level,tag);actor[0]=loadPlayer(level,tag);var p=actor[0];var catalog=owner(level,1);
            require(!PressureValveCoverHosts.hasValve(catalog,Direction.WEST)&&PressureValveCoverHosts.disconnected(catalog,Direction.WEST)&&B04PressureValveLifecycleGameTests.owned(p)==1,"real disk retains paid absence/refund and historical bit");
            var wrench=tool("wrench");var before=wrench.copy();p.setPos(Vec3.atCenterOf(FAR).add(0,0,1.5));p.setItemInHand(InteractionHand.MAIN_HAND,wrench);valveUse(p,FAR,Direction.WEST);
            assertWork(before,p.getMainHandItem(),"wrench",10000);require(!PressureValveCoverHosts.disconnected(catalog,Direction.WEST),"actual paid host reconnect");p.getInventory().setItem(3,p.getMainHandItem().copy());p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            ItemStack returned=ItemStack.EMPTY;for(int slot=0;slot<p.getInventory().getContainerSize();slot++)if(p.getInventory().getItem(slot).is(cover(2000).getItem())){returned=p.getInventory().getItem(slot).split(1);break;}
            require(!returned.isEmpty(),"reinstall uses original returned item loaded from player.dat");installValve(p,catalog,Direction.WEST,returned);
            probe[0]=new Probe(h,3,tick->signal(level,catalog,true),tick->require(stored(catalog)==0,"reinstalled Valve exhausts only remaining original A gas"));
        }).thenWaitUntil(()->probe[0].await()).thenExecute(()->owners(level).forEach(o->signal(level,o,false)))
          .thenWaitUntil(()->{for(var owner:owners(level))require(((SideAttachmentHost)owner).attachments().hostState().stopped(),"natural final stop");})
          .thenExecute(()->{
              tag.putString("phase","c_verified");tag.putString("c_process",PROCESS);tag.putLong("c_pid",PID);tag.putLong("exhausted",tag.getLong("exhausted")+tag.getLong("initial_1"));
              remember(level,tag);require(tag.getLong("remaining_0")+tag.getLong("remaining_1")+tag.getLong("exhausted")==tag.getLong("initial_0")+tag.getLong("initial_1"),"original gas balance across all three JVMs");
              savePlayer(level,actor[0],tag);marker(level,tag);level.save(null,true,false);log(level,"C_VERIFIED_SAVE_FLUSH_NORMAL_STOP",tag);
          }).thenSucceed();
    }
}
