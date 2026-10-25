// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.SteamTurbineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Items;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.*;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03SteamTurbineLifecycleGameTests {
    private static final String PROCESS=UUID.randomUUID().toString();
    private static final BlockPos RESTART=new BlockPos(45408,200,45408), MARKER=RESTART.south(3);
    private static void payCover(GameTestHelper helper,BlockPos pos) {
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));
        var item=new ItemStack(Gt6Items.REDSTONE_EMITTER_COVER.get());
        require(use(helper.getLevel(),pos,Direction.EAST,player,item).consumesAction()&&item.isEmpty(),"paid lifecycle cover failed");
    }
    private static void fillAndConvert(ServerLevel level,BlockPos pos) {
        var owner=(SteamTurbineBlockEntity)level.getBlockEntity(pos);
        require(input(level,pos,Direction.DOWN).fill(new FluidStack(Gt6Fluids.STEAM.get(),199),IFluidHandler.FluidAction.EXECUTE)==199,"lifecycle real fluid input");
        tick(owner);require(owner.state().remainder()==199&&owner.state().pending()==99&&owner.state().storage()==3,"lifecycle source state");
    }
    @GameTest(template=TEMPLATE,timeoutTicks=650,batch="b03_turbine_lifecycle")
    public void physicalChunkEvictionPreservesPaidPendingStateAndRevokesOldCapabilities(GameTestHelper helper) {
        var level=helper.getLevel();var cache=level.getChunkSource();
        BlockPos far=new BlockPos(45376,200,45376);ChunkPos chunk=new ChunkPos(far);
        require(!level.getForcedChunks().contains(chunk.toLong()),"fixture already forced");
        cache.getChunk(chunk.x,chunk.z,ChunkStatus.FULL,true);require(level.isEmptyBlock(far),"fixture occupied");
        AtomicBoolean cleaned=new AtomicBoolean();
        helper.testInfo.addListener(new GameTestListener(){
            private void cleanup(){if(!cleaned.compareAndSet(false,true))return;cache.getChunk(chunk.x,chunk.z,ChunkStatus.FULL,true);level.setBlockAndUpdate(far,Blocks.AIR.defaultBlockState());level.setChunkForced(chunk.x,chunk.z,false);}
            @Override public void testStructureLoaded(GameTestInfo info){}
            @Override public void testPassed(GameTestInfo info,GameTestRunner runner){cleanup();}
            @Override public void testFailed(GameTestInfo info,GameTestRunner runner){cleanup();}
            @Override public void testAddedForRerun(GameTestInfo old,GameTestInfo next,GameTestRunner runner){cleanup();}
        });
        level.setBlockAndUpdate(far,turbine(1512,Direction.UP));payCover(helper,far);fillAndConvert(level,far);
        var old=(SteamTurbineBlockEntity)level.getBlockEntity(far);var before=old.state();var covers=old.attachments().savePersistent();
        var cached=input(level,far,Direction.DOWN);cache.save(true);
        helper.startSequence().thenWaitUntil(()->require(cache.getChunkNow(chunk.x,chunk.z)==null&&old.isRemoved(),"waiting physical turbine eviction"))
            .thenExecute(()->{
                require(cached.fill(new FluidStack(Gt6Fluids.STEAM.get(),48),IFluidHandler.FluidAction.EXECUTE)==0,"unloaded handle filled");
                require(cache.getChunkNow(chunk.x,chunk.z)==null,"stale handle forced load");
            }).thenIdle(25).thenExecute(()->{
                cache.getChunk(chunk.x,chunk.z,ChunkStatus.FULL,true);var fresh=(SteamTurbineBlockEntity)level.getBlockEntity(far);
                require(fresh!=null&&fresh!=old&&fresh.state().equals(before),"fresh turbine lost pending/remainder state");
                require(fresh.attachments().savePersistent().equals(covers),"physical reload lost paid cover");
                require(cached.fill(new FluidStack(Gt6Fluids.STEAM.get(),1),IFluidHandler.FluidAction.EXECUTE)==0,"old handle reattached");
                tick(fresh);require(fresh.state().pending()==0&&fresh.state().remainder()==199&&fresh.consumedSteam()==199,"second half replayed steam debit");
            }).thenSucceed();
    }
    @GameTest(template=TEMPLATE,manualOnly=true,timeoutTicks=50)
    public void prepareTurbineRestart(GameTestHelper helper) {
        var level=helper.getLevel();load(level);
        require(level.isEmptyBlock(RESTART)&&level.isEmptyBlock(MARKER),"restart needs fresh disposable world");
        level.setBlockAndUpdate(RESTART,turbine(1512,Direction.UP));level.setBlockAndUpdate(MARKER,Blocks.CHEST.defaultBlockState());
        payCover(helper,RESTART);fillAndConvert(level,RESTART);
        var owner=(SteamTurbineBlockEntity)level.getBlockEntity(RESTART);
        var marker=new CompoundTag();marker.putString("phase","prepared");marker.putString("prepare",PROCESS);marker.putString("run",UUID.randomUUID().toString());
        marker.put("covers",owner.attachments().savePersistent());writeMarker(level,marker);level.getChunkSource().save(true);
        require(!level.isPositionEntityTicking(RESTART),"prepare fixture must not naturally consume pending tick before restart");
        com.mojang.logging.LogUtils.getLogger().info("B03_TURBINE_RESTART_PREPARED process={} run={} pending={} remainder={}",PROCESS,marker.getString("run"),owner.state().pending(),owner.state().remainder());
        helper.succeed();
    }
    @GameTest(template=TEMPLATE,manualOnly=true,timeoutTicks=100)
    public void verifyTurbineRestartAndRemove(GameTestHelper helper) {
        var level=helper.getLevel();load(level);var marker=readMarker(level);
        require(marker.getString("phase").equals("prepared")&&!marker.getString("prepare").equals(PROCESS),"requires distinct process A/B");
        var owner=(SteamTurbineBlockEntity)level.getBlockEntity(RESTART);
        require(owner!=null&&owner.state().pending()==99&&owner.state().remainder()==199&&owner.state().storage()==3&&owner.consumedSteam()==199,"cold restart lost exact first half");
        require(owner.attachments().savePersistent().equals(marker.getCompound("covers")),"cold restart lost paid cover");
        tick(owner);require(owner.state().pending()==0&&owner.state().storage()==6&&owner.consumedSteam()==199,"cold second half re-debited steam or lost storage");
        tick(owner);require(owner.state().storage()==0&&owner.state().pending()==0,"second half replayed");
        var cached=input(level,RESTART,Direction.DOWN);
        level.setChunkForced(RESTART.getX()>>4,RESTART.getZ()>>4,true);
        helper.startSequence().thenWaitUntil(()->require(level.areEntitiesLoaded(ChunkPos.asLong(RESTART))&&level.isPositionEntityTicking(RESTART),"waiting removal entity tracking"))
            .thenExecute(()->{
                level.destroyBlock(RESTART,true);
                require(cached.fill(new FluidStack(Gt6Fluids.STEAM.get(),48),IFluidHandler.FluidAction.EXECUTE)==0,"removed cold owner accepted fluid");
                var drops=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(RESTART).inflate(2));
                var coverItem=Gt6Items.REDSTONE_EMITTER_COVER.get();
                require(drops.stream().filter(d->d.getItem().is(coverItem)).mapToInt(d->d.getItem().getCount()).sum()==1,"restart paid cover drop count");
                ((Container)level.getBlockEntity(MARKER)).setItem(1,new ItemStack(coverItem));drops.forEach(net.minecraft.world.entity.item.ItemEntity::discard);
                marker.putString("phase","removed");marker.putString("remove",PROCESS);writeMarker(level,marker);
            }).thenIdle(10).thenExecute(()->{
                require(level.isEmptyBlock(RESTART),"removed owner reappeared");level.setChunkForced(RESTART.getX()>>4,RESTART.getZ()>>4,false);level.getChunkSource().save(true);
                com.mojang.logging.LogUtils.getLogger().info("B03_TURBINE_RESTART_REMOVED process={} run={}",PROCESS,marker.getString("run"));
            }).thenSucceed();
    }
    @GameTest(template=TEMPLATE,manualOnly=true,timeoutTicks=50)
    public void verifySecondTurbineRestartNoReplay(GameTestHelper helper) {
        var level=helper.getLevel();load(level);var marker=readMarker(level);
        require(marker.getString("phase").equals("removed")&&!marker.getString("prepare").equals(PROCESS)&&!marker.getString("remove").equals(PROCESS),"requires distinct A/B/C processes");
        require(level.isEmptyBlock(RESTART),"removed turbine replayed after second restart");
        var collected=((Container)level.getBlockEntity(MARKER)).getItem(1);
        require(collected.is(Gt6Items.REDSTONE_EMITTER_COVER.get())&&collected.getCount()==1,"paid recovered cover changed");
        marker.putString("phase","verified");marker.putString("verify",PROCESS);writeMarker(level,marker);level.getChunkSource().save(true);
        com.mojang.logging.LogUtils.getLogger().info("B03_TURBINE_RESTART_VERIFIED process={} run={}",PROCESS,marker.getString("run"));helper.succeed();
    }
    private static void load(ServerLevel level){level.getChunkSource().getChunk(RESTART.getX()>>4,RESTART.getZ()>>4,ChunkStatus.FULL,true);}
    private static void writeMarker(ServerLevel level,CompoundTag tag){
        var paper=new ItemStack(Items.PAPER);paper.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));((Container)level.getBlockEntity(MARKER)).setItem(0,paper);
        level.getBlockEntity(MARKER).setChanged();
    }
    private static CompoundTag readMarker(ServerLevel level){
        require(level.getBlockEntity(MARKER) instanceof Container,"restart marker missing");
        var item=((Container)level.getBlockEntity(MARKER)).getItem(0);require(item.has(DataComponents.CUSTOM_DATA),"restart marker payload missing");
        return item.get(DataComponents.CUSTOM_DATA).copyTag();
    }
}
