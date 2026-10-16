// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04PumpCoverAcquisitionGameTests.*;

import java.util.UUID;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Opt-in three JVMs, one retained world. P2/P3 do not reconstruct blocks or fluid fixtures. */
@EventBusSubscriber(modid="gt6modern",bus=EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04PumpCoverRestartGameTests {
    private static final String TEMPLATE=B04PumpCoverAcquisitionGameTests.TEMPLATE;
    private static final BlockPos BASE=new BlockPos(15744,100,15744),TABLE=BASE.south(12),MARKER=BASE.south(14);
    private static final UUID PLAYER=UUID.fromString("b0412020-1202-4000-8000-000000000029");
    private static final String PROCESS=UUID.randomUUID().toString();
    private static final long PID=ProcessHandle.current().pid();
    private B04PumpCoverRestartGameTests() { }
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if(Boolean.getBoolean("gt6modern.pumpRestartTests"))event.register(B04PumpCoverRestartGameTests.class);
    }
    private static BlockPos pos(int i) {return i == 9 ? BASE.offset(514,0,2) : BASE.offset(2+(i%5)*4,0,2+(i/5)*4);}
    private static BlockPos ordinary(int i) {return BASE.offset(2+i*4,0,10);}
    private static void retain(ServerLevel level, boolean far) {
        for(int x=BASE.getX()>>4;x<=(BASE.getX()+24)>>4;x++)for(int z=BASE.getZ()>>4;z<=(BASE.getZ()+16)>>4;z++) {
            level.setChunkForced(x,z,true);level.getChunk(x,z);
        }
        if (far) retainFar(level);
    }
    private static void retainFar(ServerLevel level) {
        var p = pos(9); level.setChunkForced(p.getX() >> 4, p.getZ() >> 4, true); level.getChunkAt(p);
    }
    private static boolean farUnloaded(ServerLevel level) {
        var p = pos(9); var chunk = new net.minecraft.world.level.ChunkPos(p);
        return !level.getForcedChunks().contains(chunk.toLong()) && level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null;
    }
    private static Runnable ordinaryHostsReady(ServerLevel level) {
        var owners = new CatalogTransportBlockEntity[10]; var flowAtLoad = new long[10];
        for (int i = 0; i < 10; i++) {
            owners[i] = host(level,i); flowAtLoad[i] = flowTime(level,owners[i]);
        }
        var machines = new MachineBlockEntity[2];
        for (int i = 0; i < 2; i++) machines[i] = (MachineBlockEntity) level.getBlockEntity(ordinary(i));
        return () -> {
            for (int i = 0; i < 10; i++) {
                var p=pos(i);var chunk=level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4);
                require(chunk!=null && chunk.getBlockEntity(p)==owners[i] && !owners[i].isRemoved()
                    && chunk.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                    && level.areEntitiesLoaded(chunk.getPos().toLong()) && level.isPositionEntityTicking(p),
                    "awaiting same loaded owner and actual entity visibility " + i);
                // Compare with this process's loaded value, not a positive timestamp from an older save.
                require(flowTime(level,owners[i]) != flowAtLoad[i] && owners[i].attachments().hostState().stopped(),
                    "awaiting actual ordinary stopped pipe tick after preparation " + i);
            }
            for (int i = 0; i < 2; i++) require(level.getBlockEntity(ordinary(i))==machines[i]
                && machines[i].observedServerTicks()>0, "awaiting actual ordinary processing host tick " + i);
        };
    }
    private static long flowTime(ServerLevel level,CatalogTransportBlockEntity owner) {
        return owner.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_catalog_fluid_pipe").getLong("last_flow_game_time");
    }
    private static CatalogTransportBlockEntity host(ServerLevel level,int i) {
        require(level.getBlockEntity(pos(i)) instanceof CatalogTransportBlockEntity,"saved pipe owner " + i);
        return (CatalogTransportBlockEntity)level.getBlockEntity(pos(i));
    }
    private static CompoundTag marker(ServerLevel level) {
        var data=container(level,MARKER).getItem(0).get(DataComponents.CUSTOM_DATA);
        require(data!=null,"previous process marker absent");return data.copyTag();
    }
    private static void marker(ServerLevel level,CompoundTag data) {
        var item=new ItemStack(Items.PAPER);item.set(DataComponents.CUSTOM_DATA,CustomData.of(data));container(level,MARKER).setItem(0,item);
    }
    private static void signal(ServerLevel level,boolean on) {
        for(int i=0;i<10;i++)level.setBlockAndUpdate(pos(i).above(),(on?Blocks.REDSTONE_BLOCK:Blocks.AIR).defaultBlockState());
    }
    private static CompoundTag snapshot(ServerLevel level,int i) {
        var tag=new CompoundTag();tag.put("covers",host(level,i).attachments().savePersistent());
        var pipe = host(level,i).saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_catalog_fluid_pipe");
        // Ordinary pipe tick updates these telemetry fields even while the Pump is stopped.
        // Persisted channel identities, amounts, components and received_from remain exact assertions.
        pipe.remove("last_flow_game_time"); pipe.remove("transferred_amount");
        tag.put("pipe",pipe);
        tag.put("source",level.getBlockEntity(pos(i).west()).saveWithoutMetadata(level.registryAccess()));
        tag.put("target",level.getBlockEntity(pos(i).east()).saveWithoutMetadata(level.registryAccess()));return tag;
    }
    private static void remember(ServerLevel level,CompoundTag tag) {
        for(int i=0;i<10;i++)tag.put("tier_"+i,snapshot(level,i));
        for(int i=0;i<2;i++) {
            var machine = (MachineBlockEntity) level.getBlockEntity(ordinary(i));
            tag.put("ordinary_"+i,machine.attachments().savePersistent());
            tag.put("ordinary_fluids_"+i,machine.basicProcessing().fluids().save(level.registryAccess()));
        }
    }
    private static void verify(ServerLevel level,CompoundTag tag) {
        for(int i=0;i<10;i++)require(snapshot(level,i).equals(tag.getCompound("tier_"+i)),"saved identity/fluid/components/origin/stop " + i);
        for(int i=0;i<2;i++) {
            var machine = (MachineBlockEntity) level.getBlockEntity(ordinary(i));
            require(machine.attachments().savePersistent().equals(tag.getCompound("ordinary_"+i)),"saved ordinary IN/OUT direction " + i);
            require(machine.basicProcessing().fluids().save(level.registryAccess()).equals(tag.getCompound("ordinary_fluids_"+i)),
                "real processing storage preserves every input tank and full component payload across processes " + i);
        }
    }
    private static void saveActor(ServerLevel level,ServerPlayer actor,CompoundTag tag) {
        actor.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        tag.put("player_inventory",actor.getInventory().save(new ListTag()));
        level.getServer().getPlayerList().remove(actor);close(actor);
    }
    private static ServerPlayer loadActor(ServerLevel level,CompoundTag tag) {
        var actor=player(level,BASE,PLAYER);
        require(level.getServer().getPlayerList().load(actor).isPresent(),"actual player.dat missing");
        require(actor.getInventory().save(new ListTag()).equals(tag.getList("player_inventory",net.minecraft.nbt.Tag.TAG_COMPOUND)),"paid tool/returned item player.dat");
        actor.getInventory().selected=8;return actor;
    }
    private static Probe resume(GameTestHelper helper,boolean seed,boolean firstRemoved,int sealedTier) {
        var level=helper.getLevel();int[] expected=new int[10];boolean[] started={false};
        return new Probe(helper,41,tick->{
            if(!started[0]) {
                for(int i=0;i<10;i++) {
                    var from=fluid(level,pos(i).west(),Direction.EAST);
                    if(seed) {
                        var stack=new FluidStack(Fluids.WATER,PUMPS.get(i).budget()*10+13);
                        stack.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("pump-persist:"+i));
                        var data = new CompoundTag(); data.putInt("pump_tier", i); data.putString("origin", "P1 real source tank");
                        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
                        require(from.fill(stack,IFluidHandler.FluidAction.EXECUTE)==stack.getAmount(),"source seed once in P1");
                    }
                    expected[i]=amount(from);
                }
                signal(level,true);started[0]=true;
            }
            if(Math.floorMod(tick,20)==5)for(int i=0;i<10;i++)if(!(firstRemoved&&i==0)&&i!=sealedTier)expected[i]-=Math.min(expected[i],PUMPS.get(i).budget());
        },tick->{
            for(int i=0;i<10;i++) {
                require(amount(fluid(level,pos(i).west(),Direction.EAST))==expected[i],"global restarted phase without catch-up " + i + " tick="+tick);
                int sum=amount(fluid(level,pos(i).west(),Direction.EAST))+amount(fluid(level,pos(i),Direction.UP))
                    +amount(fluid(level,pos(i).east(),Direction.WEST));
                require(sum==PUMPS.get(i).budget()*10+13,"fluid/component conservation across process " + i);
            }
        });
    }
    private static void settled(ServerLevel level) {
        for(int i=0;i<10;i++) {
            require(host(level,i).attachments().hostState().stopped(),"actual stopped controller " + i);
            require(amount(fluid(level,pos(i),Direction.UP))==0,"waiting original routing to settle before snapshot " + i);
        }
    }
    private static void log(ServerLevel level,String phase,CompoundTag tag) {
        com.mojang.logging.LogUtils.getLogger().info("B04_PUMP_RESTART phase={} pid={} process={} p1Pid={} p2Pid={} p1Process={} p2Process={} world={} run={} ordinaryTicks=true playerDat=true independentTcp=false saveAllFlushAndNormalStopRequired=true",
            phase,PID,PROCESS,tag.getLong("p1_pid"),tag.getLong("p2_pid"),tag.getString("p1_process"),tag.getString("p2_process"),level.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath(),tag.getString("run"));
        for(int i=0;i<10;i++) {
            if (i == 9 && farUnloaded(level)) {
                com.mojang.logging.LogUtils.getLogger().info("B04_PUMP_RESTART_TIER meta={} unloaded=true savedSnapshot=true", PUMPS.get(i).meta());
                continue;
            }
            com.mojang.logging.LogUtils.getLogger().info("B04_PUMP_RESTART_TIER meta={} source={} target={} installed={}",
                PUMPS.get(i).meta(),amount(fluid(level,pos(i).west(),Direction.EAST)),amount(fluid(level,pos(i).east(),Direction.WEST)),host(level,i).attachments().attachment(AttachmentSide.WEST).isPresent());
        }
    }

    @GameTest(template=TEMPLATE,templateNamespace="gt6modern",manualOnly=true,timeoutTicks=1300)
    public static void b04pump_restart_p1_craft_transfer_save(GameTestHelper helper) {
        var level=helper.getLevel();retain(level,true);require(level.isEmptyBlock(MARKER),"P1 must not overwrite previous persisted fixture");
        level.setBlockAndUpdate(TABLE,Blocks.CRAFTING_TABLE.defaultBlockState());level.setBlockAndUpdate(MARKER,Blocks.CHEST.defaultBlockState());
        var actor=player(level,BASE,PLAYER);actor.getInventory().selected=8;
        var tag=new CompoundTag();tag.putString("run",UUID.randomUUID().toString());tag.putString("phase","p1");tag.putLong("p1_pid",PID);tag.putString("p1_process",PROCESS);
        for(int i=0;i<10;i++) {
            var p=pos(i);require(level.isEmptyBlock(p)&&level.isEmptyBlock(p.west())&&level.isEmptyBlock(p.east()),"P1 position occupied " + i);
            level.setBlockAndUpdate(p,state(PIPE));level.setBlockAndUpdate(p.west(),state(DRUM));level.setBlockAndUpdate(p.east(),state(DRUM));
            installPump(actor,host(level,i),Direction.WEST,craftPump(actor,TABLE,PUMPS.get(i)),PUMPS.get(i).meta());
            actor.setItemInHand(InteractionHand.MAIN_HAND,item("gt6modern:standalone_multi_item_technological_1025"));use(actor,p,Direction.UP);
            require(actor.getMainHandItem().isEmpty(),"paid controller install");
        }
        for(int i=0;i<2;i++) {
            require(level.isEmptyBlock(ordinary(i)),"ordinary saved host position occupied");
            var owner=machine(level,ordinary(i),"gt6modern:machine/basic_processing/20351");
            installPump(actor,owner,Direction.EAST,craftPump(actor,TABLE,PUMPS.get(i)),PUMPS.get(i).meta());
            for (int tank = 0; tank < 2; tank++) {
                var payload = new FluidStack(Fluids.WATER, 111 + tank * 111);
                payload.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("ordinary-persist:"+i+":"+tank));
                var data = new CompoundTag(); data.putInt("machine", i); data.putInt("tank", tank);
                payload.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
                require(owner.fluidHandler(Direction.NORTH).fill(payload, IFluidHandler.FluidAction.EXECUTE) == payload.getAmount(),
                    "actual processing input accepts two separately identified persisted tank payloads");
            }
            if(i==1){actor.setItemInHand(InteractionHand.MAIN_HAND,tool("screwdriver"));use(actor,ordinary(i),Direction.EAST);actor.getInventory().setItem(1,actor.getMainHandItem().copy());}
        }
        signal(level,false);Probe[] probe=new Probe[1];var ready=ordinaryHostsReady(level);
        helper.startSequence().thenWaitUntil(ready).thenExecute(()->probe[0]=resume(helper,true,false,-1))
            .thenWaitUntil(()->probe[0].await()).thenExecute(()->signal(level,false)).thenWaitUntil(()->settled(level)).thenExecute(()->{
                remember(level,tag);saveActor(level,actor,tag);
                level.save(null,true,false);
                var p = pos(9); level.setChunkForced(p.getX() >> 4,p.getZ() >> 4,false);
            }).thenWaitUntil(() -> require(farUnloaded(level), "P1 actual far tier chunk must be evicted before normal stop"))
              .thenExecute(() -> {
                  tag.putBoolean("p1_far_unloaded",true);marker(level,tag);log(level,"P1_SAVE_ALL_FLUSH_AND_STOP",tag);
                  require(farUnloaded(level), "P1 marker and logging must not reload the evicted fixture");
              }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,templateNamespace="gt6modern",manualOnly=true,timeoutTicks=400)
    public static void b04pump_restart_p2_read_resume_remove_reinstall_save(GameTestHelper helper) {
        var level=helper.getLevel();retain(level,false);var tag=marker(level);
        require(tag.getString("phase").equals("p1")&&!tag.getString("p1_process").equals(PROCESS)&&tag.getLong("p1_pid")!=PID,"P2 requires distinct JVM after P1 normal save/stop");
        require(tag.getBoolean("p1_far_unloaded") && farUnloaded(level), "P2 retained world starts with P1 evicted tier still unloaded");
        var actor=loadActor(level,tag);Probe[] probe=new Probe[1];
        ItemStack[] sealTool = new ItemStack[1];Runnable[] ready = new Runnable[1];
        helper.startSequence().thenExecuteFor(41, () -> require(farUnloaded(level), "P2 does not force-load or catch up the remote saved fixture"))
          .thenExecute(() -> { retainFar(level); ready[0]=ordinaryHostsReady(level); }).thenWaitUntil(()->ready[0].run()).thenExecute(()->{
            verify(level,tag); // Original saved components/amounts are exact after the delayed physical reload.
            var screwdriver = tool("screwdriver"); var before = screwdriver.copy();
            for (int i = 0; i < 2; i++) {
                actor.setPos(Vec3.atCenterOf(ordinary(i)).add(0,0,1.5));actor.setItemInHand(InteractionHand.MAIN_HAND,screwdriver);
                use(actor,ordinary(i),Direction.EAST);
                require(outward(level.getBlockEntity(ordinary(i)),Direction.EAST) == (i == 1), "P2 actual screwdriver reverses both ordinary directions");
                assertWork(before,screwdriver,"screwdriver",(i+1)*1000);
            }
            actor.getInventory().setItem(3,screwdriver.copy());
            sealTool[0] = tool("softhammer");actor.setPos(Vec3.atCenterOf(pos(2).west()).add(0,0,1.5));
            actor.setItemInHand(InteractionHand.MAIN_HAND,sealTool[0]);use(actor,pos(2).west(),Direction.EAST);
            require(fluid(level,pos(2).west(),Direction.EAST).drain(1,IFluidHandler.FluidAction.SIMULATE).isEmpty(), "P2 actual sealed source refuses transfer");
            probe[0]=resume(helper,false,false,2);
        }).thenWaitUntil(()->probe[0].await()).thenExecute(()->signal(level,false)).thenWaitUntil(()->settled(level)).thenExecute(()->{
            // Real rejection proves zero debit. Execute-shortfall owned rollback is covered by platform tests,
            // because these synchronous real tanks do not lie between SIMULATE and EXECUTE.
            actor.setPos(Vec3.atCenterOf(pos(2).west()).add(0,0,1.5));actor.setItemInHand(InteractionHand.MAIN_HAND,sealTool[0]);
            use(actor,pos(2).west(),Direction.EAST);actor.getInventory().setItem(4,sealTool[0].copy());
            require(!fluid(level,pos(2).west(),Direction.EAST).drain(1,IFluidHandler.FluidAction.SIMULATE).isEmpty(), "P2 real source unsealed for P3 continuation");
            var crowbar=tool("crowbar");var before=crowbar.copy();actor.setItemInHand(InteractionHand.MAIN_HAND,crowbar);
            actor.setPos(Vec3.atCenterOf(pos(0)).add(0,0,1.5));use(actor,pos(0),Direction.WEST);
            require(host(level,0).attachments().attachment(AttachmentSide.WEST).isEmpty(),"P2 true paid removal");assertWork(before,crowbar,"crowbar",10000);
            actor.setPos(Vec3.atCenterOf(pos(1)).add(0,0,1.5));use(actor,pos(1),Direction.WEST);assertWork(before,crowbar,"crowbar",20000);
            actor.getInventory().setItem(2,crowbar.copy());actor.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            ItemStack returned=ItemStack.EMPTY;
            for(int slot=0;slot<actor.getInventory().getContainerSize();slot++){var stack=actor.getInventory().getItem(slot);if(stack.is(pump(12021).getItem())){returned=stack.split(1);break;}}
            require(!returned.isEmpty(),"P2 original paid item is the reinstallation input");installPump(actor,host(level,1),Direction.WEST,returned,12021);
            require(!outward(host(level,1),Direction.WEST),"reinstalled pipe default IN");
            tag.putString("phase","p2");tag.putString("p2_process",PROCESS);tag.putLong("p2_pid",PID);
            remember(level,tag);saveActor(level,actor,tag);marker(level,tag);log(level,"P2_SAVE_ALL_FLUSH_AND_STOP",tag);
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,templateNamespace="gt6modern",manualOnly=true,timeoutTicks=400)
    public static void b04pump_restart_p3_verify_paid_absence_and_continue_natural_consumers(GameTestHelper helper) {
        var level=helper.getLevel();retain(level,true);var tag=marker(level);
        require(tag.getString("phase").equals("p2")&&!tag.getString("p1_process").equals(PROCESS)&&!tag.getString("p2_process").equals(PROCESS)
            &&tag.getLong("p1_pid")!=PID&&tag.getLong("p2_pid")!=PID,"P3 requires third JVM");
        verify(level,tag);var actor=loadActor(level,tag);
        require(host(level,0).attachments().attachment(AttachmentSide.WEST).isEmpty(),"removed Pump must not resurrect");
        require(B04PumpCoverLifecycleGameTests.owned(actor,pump(12020))==1,"paid removed Pump retained exactly once in player.dat");
        require(!outward(host(level,1),Direction.WEST),"reinstalled pipe direction retained");Probe[] probe=new Probe[1];var ready=ordinaryHostsReady(level);
        helper.startSequence().thenWaitUntil(ready).thenExecute(()->{verify(level,tag);probe[0]=resume(helper,false,true,-1);})
            .thenWaitUntil(()->probe[0].await()).thenExecute(()->signal(level,false)).thenWaitUntil(()->settled(level)).thenExecute(()->{
                tag.putString("phase","p3_verified");tag.putLong("p3_pid",PID);tag.putString("p3_process",PROCESS);
                remember(level,tag);saveActor(level,actor,tag);marker(level,tag);log(level,"P3_VERIFIED_SAVE_ALL_FLUSH_AND_STOP",tag);
            }).thenSucceed();
    }
}
