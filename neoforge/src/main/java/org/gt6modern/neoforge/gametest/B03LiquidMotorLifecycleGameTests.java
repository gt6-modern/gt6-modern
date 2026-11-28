// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;
import org.gt6modern.neoforge.machine.LiquidMotorBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Items;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.*;
import static org.gt6modern.neoforge.gametest.B03LiquidMotorGameTests.*;

@GameTestHolder("gt6modern") @PrefixGameTestTemplate(false)
public final class B03LiquidMotorLifecycleGameTests {
    private static final String PROCESS=UUID.randomUUID().toString();
    private static final BlockPos RESTART=new BlockPos(45632,200,45632), MARKER=RESTART.east(3);
    private static LiquidMotorBlockEntity prepare(GameTestHelper helper,BlockPos pos) {
        var level=helper.getLevel();level.setBlockAndUpdate(pos,motor(9147,Direction.NORTH));
        level.setBlockAndUpdate(pos.south(),Blocks.STONE.defaultBlockState());
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));
        var cover=new ItemStack(Gt6Items.REDSTONE_EMITTER_COVER.get());
        require(use(level,pos,Direction.EAST,player,cover).consumesAction()&&cover.isEmpty(),"cover payment");
        require(input(level,pos,Direction.UP).fill(fuel(100),FluidAction.EXECUTE)==100,"real lifecycle fuel");
        var owner=(LiquidMotorBlockEntity)level.getBlockEntity(pos);B03LiquidMotorGameTests.tick(owner);
        require(owner.state().energy()>0&&owner.state().output()!=null,"known burned state");return owner;
    }
    @GameTest(template=TEMPLATE,timeoutTicks=650,batch="b03_liquid_motor_lifecycle")
    public void physicalChunkUnloadRestoresFuelEnergyExhaustAndPaidCover(GameTestHelper helper) {
        var level=helper.getLevel();var cache=level.getChunkSource();var pos=new BlockPos(45600,200,45600);var chunk=new ChunkPos(pos);
        cache.getChunk(chunk.x,chunk.z,ChunkStatus.FULL,true);require(level.isEmptyBlock(pos),"fixture occupied");
        var old=prepare(helper,pos);var before=old.state();var covers=old.attachments().savePersistent();var stale=input(level,pos,Direction.UP);cache.save(true);
        helper.startSequence().thenWaitUntil(()->require(cache.getChunkNow(chunk.x,chunk.z)==null&&old.isRemoved(),"waiting actual chunk unload"))
            .thenExecute(()->{
                require(stale.fill(fuel(1),FluidAction.EXECUTE)==0,"unloaded stale handler");
                require(cache.getChunkNow(chunk.x,chunk.z)==null,"stale access loaded chunk");
                cache.getChunk(chunk.x,chunk.z,ChunkStatus.FULL,true);
                var fresh=(LiquidMotorBlockEntity)level.getBlockEntity(pos);
                require(fresh!=null&&fresh!=old&&before.equals(fresh.state()),"disk reload state mismatch");
                require(covers.equals(fresh.attachments().savePersistent()),"paid covers changed");
                B03LiquidMotorGameTests.tick(fresh);require(fresh.state().energy()==before.energy()-16,"resume output debit mismatch");
                require(stale.fill(fuel(1),FluidAction.EXECUTE)==0,"old host revived");
                level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.south(),Blocks.AIR.defaultBlockState());
            }).thenSucceed();
    }
    @GameTest(template=TEMPLATE,manualOnly=true,timeoutTicks=50)
    public void prepareLiquidMotorProcessRestart(GameTestHelper helper) {
        var level=helper.getLevel();load(level);require(level.isEmptyBlock(RESTART)&&level.isEmptyBlock(MARKER),"fresh restart fixture required");
        var owner=prepare(helper,RESTART);level.setBlockAndUpdate(MARKER,Blocks.CHEST.defaultBlockState());
        var marker=new CompoundTag();marker.putString("process",PROCESS);marker.put("saved",owner.saveWithFullMetadata(level.registryAccess()));
        var paper=new ItemStack(Items.PAPER);paper.set(DataComponents.CUSTOM_DATA,CustomData.of(marker));((Container)level.getBlockEntity(MARKER)).setItem(0,paper);
        level.getBlockEntity(MARKER).setChanged();level.getChunkSource().save(true);
        require(!level.isPositionEntityTicking(RESTART),"restart state must stay bounded outside entity ticking");
        com.mojang.logging.LogUtils.getLogger().info("B03_LIQUID_RESTART_PREPARED process={}",PROCESS);helper.succeed();
    }
    @GameTest(template=TEMPLATE,manualOnly=true,timeoutTicks=50)
    public void verifyLiquidMotorDistinctProcessRestart(GameTestHelper helper) {
        var level=helper.getLevel();load(level);require(level.getBlockEntity(MARKER) instanceof Container,"restart marker missing");
        var paper=((Container)level.getBlockEntity(MARKER)).getItem(0);require(paper.has(DataComponents.CUSTOM_DATA),"restart payload missing");
        var marker=paper.get(DataComponents.CUSTOM_DATA).copyTag();require(!PROCESS.equals(marker.getString("process")),"requires distinct JVM process");
        var owner=(LiquidMotorBlockEntity)level.getBlockEntity(RESTART);require(owner!=null,"restart motor missing");
        require(marker.getCompound("saved").equals(owner.saveWithFullMetadata(level.registryAccess())),"cold restart changed exact fuel/energy/exhaust/covers");
        var before=owner.state();B03LiquidMotorGameTests.tick(owner);
        require(owner.state().energy()==before.energy()-16&&java.util.Objects.equals(owner.state().input(),before.input()),"cold resume replayed fuel or energy");
        level.setBlockAndUpdate(RESTART,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(RESTART.south(),Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(MARKER,Blocks.AIR.defaultBlockState());level.getChunkSource().save(true);
        com.mojang.logging.LogUtils.getLogger().info("B03_LIQUID_RESTART_VERIFIED prepare={} verify={}",marker.getString("process"),PROCESS);helper.succeed();
    }
    private static void load(ServerLevel level) {level.getChunkSource().getChunk(RESTART.getX()>>4,RESTART.getZ()>>4,ChunkStatus.FULL,true);}
}
