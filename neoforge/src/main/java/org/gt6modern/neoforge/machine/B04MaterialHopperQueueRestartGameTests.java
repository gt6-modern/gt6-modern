// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04MaterialHopperQueueGameTests.*;
import static org.gt6modern.neoforge.machine.B04MaterialHopperQueueLifecycleGameTests.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Opt-in only: A/B/C must be separate server processes with the same world and real player.dat. */
@EventBusSubscriber(modid="gt6modern",bus=EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04MaterialHopperQueueRestartGameTests {
    private static final String PROCESS=UUID.randomUUID().toString();
    private static final long PID=ProcessHandle.current().pid();
    private static final UUID PLAYER=UUID.fromString("b0414514-6000-4000-8000-000000000120");
    private static final BlockPos BASE=new BlockPos(147456,190,147456),MARKER=BASE.south(10),BLAST=BASE.east(6).south(12),DUMP=BASE.east(10).south(12);
    private B04MaterialHopperQueueRestartGameTests(){ }
    @SubscribeEvent public static void register(RegisterGameTestsEvent event){if(Boolean.getBoolean("gt6modern.materialHopperQueueRestartTests"))event.register(B04MaterialHopperQueueRestartGameTests.class);}
    private static BlockPos pos(int index){return BASE.offset(index%15,0,index/15);}
    private static void retain(ServerLevel level){level.setChunkForced(BASE.getX()>>4,BASE.getZ()>>4,true);level.getChunk(BASE);}
    private static Container container(ServerLevel level,BlockPos pos){require(level.getBlockEntity(pos) instanceof Container,"restart container missing "+pos);return (Container)level.getBlockEntity(pos);}
    private static void marker(ServerLevel level,CompoundTag tag){var paper=new ItemStack(Items.PAPER);paper.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));container(level,MARKER).setItem(0,paper);}
    private static CompoundTag marker(ServerLevel level){var data=container(level,MARKER).getItem(0).get(DataComponents.CUSTOM_DATA);require(data!=null,"missing phase marker");return data.copyTag();}
    private static ServerPlayer persistentPlayer(ServerLevel level){
        var cookie=CommonListenerCookie.createInitial(new GameProfile(PLAYER,"b04-hopper-queue"),false);var actor=new ServerPlayer(level.getServer(),level,cookie.gameProfile(),cookie.clientInformation());
        var connection=new Connection(PacketFlow.SERVERBOUND);new EmbeddedChannel(connection);new ServerGamePacketListenerImpl(level.getServer(),connection,actor,cookie);actor.setGameMode(GameType.SURVIVAL);actor.setPos(Vec3.atCenterOf(BASE));actor.getInventory().selected=8;return actor;
    }
    private static void savePlayer(ServerLevel level,ServerPlayer actor){level.getServer().getPlayerList().remove(actor);close(actor);}
    private static ItemStack stack(int i){return item(i==0?ORDINARY:i==1?QUEUE:variant(i==3,"infinity").entry().id().toString()).copyWithCount(i<2?64:16);}
    private static void verifyPlayer(ServerLevel level,boolean consumed){
        var actor=persistentPlayer(level);try{
            require(level.getServer().getPlayerList().load(actor).isPresent(),"real player.dat missing");
            for(int i=0;i<4;i++){require(ItemStack.matches(stack(i),actor.getInventory().getItem(i)),"old64/new16 player stacks changed");require(ItemStack.matches(stack(i),actor.getEnderChestInventory().getItem(i)),"old64/new16 EnderChest stacks changed");}
            for(int i=4;i<6;i++){
                var shell=actor.getInventory().getItem(i);require(consumed?shell.isEmpty():!shell.isEmpty(),"settings shell player.dat ownership");
                if(!consumed){var data=shell.get(DataComponents.BLOCK_ENTITY_DATA);require(data!=null,"settings shell component missing");var settings=data.copyTag().getCompound("gt6modern_machine").getCompound("catalog_hopper");require(settings.getInt("mode")==7&&settings.getList("Items",net.minecraft.nbt.Tag.TAG_COMPOUND).isEmpty(),"portable unexpectedly contains inventory");}
            }
        }finally{close(actor);}
    }
    private static void remember(ServerLevel level,CompoundTag tag){
        for(int i=0;i<120;i++){
            var host=(MachineBlockEntity)level.getBlockEntity(pos(i));tag.put("host_"+i,snapshot(level,host));
            var output=container(level,pos(i).below()).getItem(0);if(!output.isEmpty())tag.put("output_"+i,output.save(level.registryAccess()));
        }
    }
    private static void verify(ServerLevel level,CompoundTag tag,boolean mutated){
        require(variants().size()==120,"restart source identities");
        for(int i=0;i<120;i++){
            require(level.getBlockEntity(pos(i)) instanceof MachineBlockEntity,"restart host missing "+i);var host=(MachineBlockEntity)level.getBlockEntity(pos(i));
            require(host.entry().id().equals(variants().get(i).entry().id())&&snapshot(level,host).equals(tag.getCompound("host_"+i)),"120 host world persistence "+i);
            require(host.hopper().getContainerSize()==variants().get(i).slots()&&host.facing()==Direction.UP&&host.hopper().getMode()==7,"restart slots/mode/facing");
            var receiver=container(level,pos(i).below());
            if(mutated){require(ItemStack.matches(receiver.getItem(0),ItemStack.parse(level.registryAccess(),tag.getCompound("output_"+i)).orElseThrow()),"real continued-transfer output lost/replayed "+i);require(receiver.getItem(0).getCount()==7,"continued-transfer amount");}
            else require(receiver.isEmpty(),"prepare unexpectedly transferred");
        }
        if(mutated)for(int i=0;i<2;i++){var host=(MachineBlockEntity)level.getBlockEntity(BASE.east(2+i*2).south(10));require(host.hopper().isEmpty()&&host.hopper().getMode()==7&&host.hopper().policy().exactMode()==(i==0),"re-placed player shell replayed inventory/settings");}
    }
    private static ItemStack pooled(CompoundTag tag){return named(Items.EMERALD,9,tag.getString("run")+":restart-pool");}
    private static void log(ServerLevel level,String phase,CompoundTag tag){com.mojang.logging.LogUtils.getLogger().info("B04_MATERIAL_HOPPER_QUEUE_RESTART phase={} pid={} process={} preparePid={} mutatePid={} prepareProcess={} mutateProcess={} run={} world={} products=120 realPlayerDat=true old64new16=true",phase,PID,PROCESS,tag.getLong("prepare_pid"),tag.getLong("mutate_pid"),tag.getString("prepare_process"),tag.getString("mutate_process"),tag.getString("run"),level.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath());}

    @GameTest(template=TEMPLATE,templateNamespace="gt6modern",manualOnly=true,timeoutTicks=240)
    public static void b04MaterialHopperQueueRestartPrepare(GameTestHelper helper){
        var level=helper.getLevel();retain(level);require(level.isEmptyBlock(MARKER),"prepare needs fresh disposable world");level.setBlockAndUpdate(MARKER,Blocks.BARREL.defaultBlockState());var tag=new CompoundTag();tag.putString("phase","prepared");tag.putString("run",UUID.randomUUID().toString());tag.putString("prepare_process",PROCESS);tag.putLong("prepare_pid",PID);
        var actor=persistentPlayer(level);try{
            for(int i=0;i<120;i++){
                require(level.isEmptyBlock(pos(i)),"restart fixture occupied "+i);level.setBlockAndUpdate(pos(i).below(),Blocks.BARREL.defaultBlockState());var host=place(level,pos(i),variants().get(i),Direction.UP);fill(host,tag.getString("run")+":"+i);
                actor.setPos(Vec3.atCenterOf(pos(i)).add(0,0,2));actor.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Gt6Items.SHUTTER_COVER.get()));click(actor,pos(i),Direction.UP);actor.closeContainer();require(actor.getMainHandItem().isEmpty()&&host.attachments().attachment(AttachmentSide.UP).isPresent(),"restart actual paid UP cover "+i);
            }
            actor.getInventory().clearContent();for(int i=0;i<4;i++){actor.getInventory().setItem(i,stack(i));actor.getEnderChestInventory().setItem(i,stack(i));}
            for(int i=0;i<2;i++){var host=(MachineBlockEntity)level.getBlockEntity(pos(i==0?59:119));var shell=item(host.entry().id().toString());host.writeHopperSettingsToItem(shell,level.registryAccess());actor.getInventory().setItem(4+i,shell);}
            remember(level,tag);marker(level,tag);savePlayer(level,actor);
        }catch(RuntimeException error){close(actor);throw error;}
        helper.startSequence().thenIdle(15).thenExecute(()->{verify(level,tag,false);verifyPlayer(level,false);passed(B04MaterialHopperQueueRestartGameTests.class,"b04MaterialHopperQueueRestartPrepare");log(level,"A_PREPARED_SAVE_ALL_FLUSH_AND_STOP_REQUIRED",tag);}).thenSucceed();
    }

    @GameTest(template=TEMPLATE,templateNamespace="gt6modern",manualOnly=true,timeoutTicks=240)
    public static void b04MaterialHopperQueueRestartMutate(GameTestHelper helper){
        var level=helper.getLevel();retain(level);var tag=marker(level);require(tag.getString("phase").equals("prepared")&&!PROCESS.equals(tag.getString("prepare_process"))&&PID!=tag.getLong("prepare_pid"),"mutate requires second actual server JVM/PID");verify(level,tag,false);verifyPlayer(level,false);
        for(int i=0;i<120;i++){
            var host=(MachineBlockEntity)level.getBlockEntity(pos(i));level.setBlockAndUpdate(pos(i),host.getBlockState().setValue(CatalogHopperBlock.FACING,Direction.DOWN));host.hopper().blockUpdated();for(int t=0;t<4;t++)tick(host);
            require(container(level,pos(i).below()).getItem(0).getCount()==7,"restarted native Hopper did not continue exactly one batch "+i);level.setBlockAndUpdate(pos(i),host.getBlockState().setValue(CatalogHopperBlock.FACING,Direction.UP));
        }
        var actor=persistentPlayer(level);require(level.getServer().getPlayerList().load(actor).isPresent(),"mutate player.dat absent");try{
            for(int i=0;i<2;i++){
                var place=BASE.east(2+i*2).south(10);level.setBlockAndUpdate(place.below(),Blocks.STONE.defaultBlockState());actor.setPos(Vec3.atCenterOf(place).add(0,0,2));var shell=actor.getInventory().getItem(4+i);actor.getInventory().setItem(4+i,ItemStack.EMPTY);actor.setItemInHand(InteractionHand.MAIN_HAND,shell);
                require(click(actor,place.below(),Direction.UP).consumesAction()&&actor.getMainHandItem().isEmpty(),"persisted settings shell real BlockItem place");var host=(MachineBlockEntity)level.getBlockEntity(place);require(host.hopper().isEmpty()&&host.hopper().getMode()==7,"persisted shell duplicated world contents");level.setBlockAndUpdate(place,host.getBlockState().setValue(CatalogHopperBlock.FACING,Direction.UP));
            }
            savePlayer(level,actor);
        }catch(RuntimeException error){close(actor);throw error;}
        var blast=place(level,BLAST,variant(true,"infinity"),Direction.UP);blast.hopper().setItem(35,pooled(tag));long seed=0;
        for(;;seed++){var r=net.minecraft.util.RandomSource.create(seed);int draw=0;for(int s=0;s<36;s++)draw=r.nextInt(3);if(draw!=0)break;}
        level.random.setSeed(seed);var state=blast.getBlockState();state.getBlock().onBlockExploded(state,level,BLAST,explosion(level,BLAST));require(amount(EnderGarbageItemPool.get(level),pooled(tag))==9,"second process explosion did not persist intended pool quantity");
        tag.putString("phase","mutated");tag.putString("mutate_process",PROCESS);tag.putLong("mutate_pid",PID);remember(level,tag);marker(level,tag);
        helper.startSequence().thenIdle(15).thenExecute(()->{verify(level,tag,true);verifyPlayer(level,true);require(amount(EnderGarbageItemPool.get(level),pooled(tag))==9,"pending pool changed before save");passed(B04MaterialHopperQueueRestartGameTests.class,"b04MaterialHopperQueueRestartMutate");log(level,"B_MUTATED_SAVE_ALL_FLUSH_AND_STOP_REQUIRED",tag);}).thenSucceed();
    }

    @GameTest(template=TEMPLATE,templateNamespace="gt6modern",manualOnly=true,timeoutTicks=240)
    public static void b04MaterialHopperQueueRestartVerify(GameTestHelper helper){
        var level=helper.getLevel();retain(level);var tag=marker(level);require(tag.getString("phase").equals("mutated")&&!PROCESS.equals(tag.getString("prepare_process"))&&!PROCESS.equals(tag.getString("mutate_process"))&&PID!=tag.getLong("prepare_pid")&&PID!=tag.getLong("mutate_pid"),"verify requires third actual server JVM/PID");verify(level,tag,true);verifyPlayer(level,true);var pool=EnderGarbageItemPool.get(level);require(amount(pool,pooled(tag))==9,"SavedData pool did not cross process boundary");
        level.setBlockAndUpdate(DUMP.below(),Blocks.BARREL.defaultBlockState());var receiver=container(level,DUMP.below());for(int slot=0;slot<receiver.getContainerSize();slot++)receiver.setItem(slot,new ItemStack(Items.COBBLESTONE,64));receiver.setItem(0,pooled(tag).copyWithCount(1));dump(level,DUMP);
        helper.startSequence().thenWaitUntil(()->require(receiver.getItem(0).getCount()==10&&amount(pool,pooled(tag))==0,"waiting for real restarted Dump consumer"))
            .thenExecuteFor(20,()->{verify(level,tag,true);require(receiver.getItem(0).getCount()==10&&amount(pool,pooled(tag))==0&&level.isEmptyBlock(BLAST),"third process replayed transfer/explosion/removal");})
            .thenExecute(()->{passed(B04MaterialHopperQueueRestartGameTests.class,"b04MaterialHopperQueueRestartVerify");log(level,"C_VERIFIED_NO_REPLAY",tag);}).thenSucceed();
    }
}
