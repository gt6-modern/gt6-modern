// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04DrawerMassGameTests.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Comparator;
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
import net.minecraft.server.level.TicketType;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.ItemBarrelBoxVariant;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Opt-in three independent JVMs sharing one disposable world; real chunks and player.dat. */
@EventBusSubscriber(modid="gt6modern",bus=EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04ItemBarrelBoxRestartGameTests {
    private static final String PROCESS=UUID.randomUUID().toString();
    private static final long PID=ProcessHandle.current().pid();
    private static final UUID PLAYER=UUID.fromString("b0469936-1024-4000-8000-000000000064");
    private static final BlockPos BASE=new BlockPos(16384,100,16384),MARKER=BASE.east(12);
    private static final ChunkPos CHUNK=new ChunkPos(BASE);
    private static final TicketType<ChunkPos> TICKET=TicketType.create("b04_item_barrel_box_restart",Comparator.comparingLong(ChunkPos::toLong));
    private B04ItemBarrelBoxRestartGameTests() { }
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if(Boolean.getBoolean("gt6modern.itemBarrelBoxRestartTests"))event.register(B04ItemBarrelBoxRestartGameTests.class);
    }
    private static BlockPos pos(int i) {return BASE.east(i%4*3).south(i/4*2);}
    private static void retain(ServerLevel level) {require(!level.getForcedChunks().contains(CHUNK.toLong()),"fresh restart chunk only");level.getChunkSource().addRegionTicket(TICKET,CHUNK,0,CHUNK);level.getChunk(CHUNK.x,CHUNK.z);}
    private static Container chest(ServerLevel level) {require(level.getBlockEntity(MARKER) instanceof Container,"saved marker chest missing");return (Container)level.getBlockEntity(MARKER);}
    private static CompoundTag marker(ServerLevel level) {var data=chest(level).getItem(0).get(DataComponents.CUSTOM_DATA);require(data!=null,"missing phase marker");return data.copyTag();}
    private static void marker(ServerLevel level,CompoundTag tag) {var paper=new ItemStack(Items.PAPER);paper.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));chest(level).setItem(0,paper);}
    private static ServerPlayer persistentPlayer(ServerLevel level) {
        var cookie=CommonListenerCookie.createInitial(new GameProfile(PLAYER,"b04-barrel-box"),false);
        var actor=new ServerPlayer(level.getServer(),level,cookie.gameProfile(),cookie.clientInformation());
        var connection=new Connection(PacketFlow.SERVERBOUND);new EmbeddedChannel(connection);new ServerGamePacketListenerImpl(level.getServer(),connection,actor,cookie);
        actor.setGameMode(GameType.SURVIVAL);actor.getInventory().selected=8;actor.setPos(Vec3.atCenterOf(BASE).add(0,0,2));return actor;
    }
    private static void savePlayer(ServerLevel level,ServerPlayer actor) {level.getServer().getPlayerList().remove(actor);close(actor);}
    private static CompoundTag snapshot(ServerLevel level,MachineBlockEntity host) {
        var tag=new CompoundTag();tag.putString("id",host.entry().id().toString());tag.putString("facing",host.facing().getName());tag.put("contents",host.massStorage().save(level.registryAccess()));tag.put("covers",host.attachments().savePersistent());return tag;
    }
    private static void remember(ServerLevel level,CompoundTag tag,int count) {for(int i=0;i<count;i++)tag.put("host_"+i,snapshot(level,(MachineBlockEntity)level.getBlockEntity(pos(i))));tag.putInt("hosts",count);}
    private static void verify(ServerLevel level,CompoundTag tag,boolean consumed) {
        for(int i=0;i<tag.getInt("hosts");i++) {
            require(level.getBlockEntity(pos(i)) instanceof MachineBlockEntity,"persisted host absent "+i);var host=(MachineBlockEntity)level.getBlockEntity(pos(i));
            require(tag.getCompound("host_"+i).equals(snapshot(level,host)),"cross-process identity/mode/components/filter/partial/cover "+i);
            require(host.massStorage().wholeCount()==(consumed?2:3) && host.massStorage().partialUnits()==org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE/36,"whole/partial persisted "+i);
            require(host.attachments().attachment(AttachmentSide.UP).isPresent()==(i<17),"paid cover state "+i);
        }
        var actor=persistentPlayer(level);
        try {require(level.getServer().getPlayerList().load(actor).isPresent(),"actual player.dat missing");
            for(int i=0;i<17;i++) {var expected=item(ItemBarrelBoxVariant.values()[i].id().toString()).copyWithCount(64);require(ItemStack.matches(expected,actor.getInventory().getItem(i)) && ItemStack.matches(expected,actor.getEnderChestInventory().getItem(i)),"old64 player/EnderChest "+i);
                if(consumed)require(ItemStack.matches(form("nugget",1),actor.getInventory().getItem(17+i)),"consumed full component item replay/loss "+i);
                else require(actor.getInventory().getItem(17+i).isEmpty(),"unexpected consumed item before B");
            }
        }finally{close(actor);}
        for(int i=0;i<6;i++) {
            var stack=chest(level).getItem(1+i);
            if(consumed)require(stack.isEmpty(),"portable chest replayed after placement");
            else {var v=B04ItemBarrelBoxGameTests.capacityVariants().get(i);require(stack.is(item(v.id().toString()).getItem()) && stack.getMaxStackSize()==1,"persisted portable stack");var state=MassStoragePortable.read(stack,stack.getItem(),v.entry(),level.registryAccess()).orElseThrow();require(state.getInt("whole")==3 && state.getLong("partial")==org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE/36,"persisted actual-drop portable payload");}
        }
    }
    private static void log(ServerLevel level,String phase,CompoundTag tag) {com.mojang.logging.LogUtils.getLogger().info("B04_ITEM_BARREL_BOX_RESTART phase={} pid={} process={} preparePid={} recoverPid={} prepareProcess={} recoverProcess={} run={} world={} actualPlayerDat=true old64=17 portable=6",phase,PID,PROCESS,tag.getLong("prepare_pid"),tag.getLong("recover_pid"),tag.getString("prepare_process"),tag.getString("recover_process"),tag.getString("run"),level.getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath());}
    @GameTest(template=TEMPLATE,templateNamespace="gt6modern",manualOnly=true,timeoutTicks=180)
    public static void b04ItemBarrelBoxRestartASeed(GameTestHelper helper) {
        var level=helper.getLevel();retain(level);require(level.isEmptyBlock(MARKER),"A requires fresh disposable world");level.setBlockAndUpdate(MARKER,Blocks.CHEST.defaultBlockState());
        var tag=new CompoundTag();tag.putString("run",UUID.randomUUID().toString());tag.putString("phase","seeded");tag.putString("prepare_process",PROCESS);tag.putLong("prepare_pid",PID);
        var actor=persistentPlayer(level);
        try {
            for(int i=0;i<23;i++) {
                var v=i<17?ItemBarrelBoxVariant.values()[i]:B04ItemBarrelBoxGameTests.capacityVariants().get(i-17);require(level.isEmptyBlock(pos(i)),"A host position occupied");level.setBlockAndUpdate(pos(i).below(),Blocks.STONE.defaultBlockState());
                var host=place(level,pos(i),v.entry(),Direction.NORTH);host.massStorage().insert(form("nugget",1),false);host.massStorage().insert(form("chunk_gt",1),false);host.massStorage().setMode(MassStorageState.MODE_SEALED|MassStorageState.MODE_OVERFLOW);
                if(i<17) {actor.setPos(Vec3.atCenterOf(pos(i)).add(0,0,2));actor.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Gt6Items.SHUTTER_COVER.get()));click(actor,pos(i),Direction.UP);require(actor.getMainHandItem().isEmpty() && host.attachments().attachment(AttachmentSide.UP).isPresent(),"A paid cover");}
                else {level.destroyBlock(pos(i),true);var drops=level.getEntitiesOfClass(ItemEntity.class,new AABB(pos(i)).inflate(0.9));require(drops.size()==1,"A actual sealed shell drop only");chest(level).setItem(1+i-17,drops.getFirst().getItem().copy());drops.getFirst().discard();}
            }
            actor.getInventory().clearContent();actor.getEnderChestInventory().clearContent();for(int i=0;i<17;i++){var stack=item(ItemBarrelBoxVariant.values()[i].id().toString()).copyWithCount(64);actor.getInventory().setItem(i,stack.copy());actor.getEnderChestInventory().setItem(i,stack.copy());}
            remember(level,tag,17);marker(level,tag);savePlayer(level,actor);
        }catch(RuntimeException error){close(actor);throw error;}
        helper.startSequence().thenIdle(10).thenExecute(()->{verify(level,tag,false);log(level,"A_SEEDED_SAVE_ALL_FLUSH_AND_STOP_REQUIRED",tag);}).thenExecute(()->{passed(B04ItemBarrelBoxRestartGameTests.class,"b04ItemBarrelBoxRestartASeed");}).thenSucceed();
    }
    @GameTest(template=TEMPLATE,templateNamespace="gt6modern",manualOnly=true,timeoutTicks=180)
    public static void b04ItemBarrelBoxRestartBRecoverAndConsume(GameTestHelper helper) {
        var level=helper.getLevel();retain(level);var tag=marker(level);require(tag.getString("phase").equals("seeded") && !PROCESS.equals(tag.getString("prepare_process")) && PID!=tag.getLong("prepare_pid"),"B requires independent second JVM");verify(level,tag,false);
        var actor=persistentPlayer(level);require(level.getServer().getPlayerList().load(actor).isPresent(),"B player.dat");
        // Use a disposable hotbar slot while protecting all seventeen historical stack fixtures.
        var hotbar=actor.getInventory().getItem(8).copy();actor.getInventory().setItem(8,ItemStack.EMPTY);actor.getInventory().selected=8;
        try {
            for(int i=0;i<23;i++) {
                actor.setPos(Vec3.atCenterOf(pos(i)).add(0,0,2));
                if(i>=17) {var portable=chest(level).removeItemNoUpdate(1+i-17);chest(level).setChanged();actor.setItemInHand(InteractionHand.MAIN_HAND,portable);require(click(actor,pos(i).below(),Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(),"B actual portable placement");}
                var host=(MachineBlockEntity)level.getBlockEntity(pos(i));actor.setItemInHand(InteractionHand.MAIN_HAND,tool("knife"));var before=actor.getMainHandItem().copy();click(actor,pos(i),host.facing());assertWork(before,actor.getMainHandItem(),"knife",1000);
                var taken=host.itemHandler(Direction.NORTH).extractItem(1,1,false);require(ItemStack.matches(taken,form("nugget",1)),"B actual native extraction");
                if(i<17)actor.getInventory().setItem(17+i,taken);else chest(level).setItem(7+i-17,taken);
            }
            actor.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);actor.getInventory().setItem(8,hotbar);savePlayer(level,actor);
        }catch(RuntimeException error){close(actor);throw error;}
        tag.putString("phase","consumed");tag.putString("recover_process",PROCESS);tag.putLong("recover_pid",PID);remember(level,tag,23);marker(level,tag);
        helper.startSequence().thenIdle(10).thenExecute(()->{verify(level,tag,true);log(level,"B_RECOVERED_SAVE_ALL_FLUSH_AND_STOP_REQUIRED",tag);}).thenExecute(()->{passed(B04ItemBarrelBoxRestartGameTests.class,"b04ItemBarrelBoxRestartBRecoverAndConsume");}).thenSucceed();
    }
    @GameTest(template=TEMPLATE,templateNamespace="gt6modern",manualOnly=true,timeoutTicks=180)
    public static void b04ItemBarrelBoxRestartCVerifyNoReplay(GameTestHelper helper) {
        var level=helper.getLevel();retain(level);var tag=marker(level);require(tag.getString("phase").equals("consumed") && !PROCESS.equals(tag.getString("prepare_process")) && !PROCESS.equals(tag.getString("recover_process")) && PID!=tag.getLong("prepare_pid") && PID!=tag.getLong("recover_pid"),"C requires independent third JVM");
        helper.startSequence().thenExecuteFor(20,()->{verify(level,tag,true);for(int i=0;i<6;i++)require(ItemStack.matches(form("nugget",1),chest(level).getItem(7+i)),"C portable consumption replay/loss");require(level.getEntitiesOfClass(ItemEntity.class,new AABB(BASE).expandTowards(14,3,14)).isEmpty(),"C delayed dropped items");}).thenExecute(()->log(level,"C_VERIFIED_NO_REPLAY",tag)).thenExecute(()->{passed(B04ItemBarrelBoxRestartGameTests.class,"b04ItemBarrelBoxRestartCVerifyNoReplay");}).thenSucceed();
    }
}
