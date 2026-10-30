// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import static org.gt6modern.neoforge.transport.B04FluidPipeContactGameTests.*;
import static org.gt6modern.neoforge.transport.B04FluidPipeGasLeakGameTests.quantity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FluidPipeOvertemperatureGameTests {
    private static final TicketType<ChunkPos> TICKET=TicketType.create("b04_overheat",java.util.Comparator.comparingLong(ChunkPos::toLong));
    private static FluidStack steam(int amount,String name) {
        var stack=new FluidStack(Gt6Fluids.STEAM.get(),amount);
        stack.set(DataComponents.CUSTOM_NAME,Component.literal(name)); return stack;
    }
    private static void hold(ServerLevel level,BlockPos pos) {
        var cp=new ChunkPos(pos);level.getChunkSource().addRegionTicket(TICKET,cp,0,cp);level.getChunk(cp.x,cp.z);
    }
    private static void release(ServerLevel level,BlockPos pos) {
        level.removeBlock(pos,false);var cp=new ChunkPos(pos);level.getChunkSource().removeRegionTicket(TICKET,cp,0,cp);
    }
    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public static void overheatPerChannelAndRetainedEmptyOrdering(GameTestHelper h) {
        int[] ids={26000,26005,26006};var pipes=new CatalogTransportBlockEntity[3];
        for(int i=0;i<3;i++) {
            var pos=new BlockPos(940104+16*i,100,940104);hold(h.getLevel(),pos);
            var pipe=place(h,ids[i],pos);pipes[i]=pipe;
            fill(pipe,steam(8,"hot-order-"+i));
            if(i>0) require(pipe.fluidPipeRuntime().tanks[1].fill(B04FluidPipeRemovalGameTests.water(10,"cold-later-"+i),FluidAction.EXECUTE)==10,"later real water channel");
            var rolls=new java.util.concurrent.atomic.AtomicInteger();
            pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->{require(bound==100,"source RNG bound");rolls.incrementAndGet();return 99;});
            require(rolls.get()==pipe.fluidPipeRuntime().tanks.length,"one roll per hot channel including empty");
            require(pipe.fluidPipeRuntime().tanks[0].storedAmount()==0,"eight gas leaks before overheat");
            require(pipe.fluidPipeRuntime().progressReading().value()==8,"only gas counts as transfer");
            require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->{throw new AssertionError("duplicate RNG");})==0,"same tick suppressed");
        }
        h.startSequence().thenIdle(2).thenExecute(()->{
            for(int i=0;i<3;i++) {
                var pipe=pipes[i];var rolls=new java.util.concurrent.atomic.AtomicInteger();
                pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->{rolls.incrementAndGet();return 99;});
                require(rolls.get()==1,"retained-hot first empty channel precedes later cold observation");
                require(pipe.fluidPipeRuntime().temperatureReading().value()==(i==0?372:300),"empty cooling or first positive reset");
                release(h.getLevel(),pipe.getBlockPos());
            }
        }).thenSucceed();
    }
    @GameTest(template=TEMPLATE)
    public static void overheatMeltsAfterAllChannelRecoveryWithoutNeighborFlush(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);
        var pipe=place(h,26006,pos);var receiver=place(h,26040,pos.east());
        var pool=EnderGarbageFluidPool.get(h.getLevel());var stacks=new FluidStack[9];var before=new long[9];
        for(int i=0;i<9;i++){stacks[i]=steam(40,"melt-all-"+i);before[i]=quantity(pool,stacks[i]);fill(pipe,stacks[i]);}
        var rolls=new java.util.concurrent.atomic.AtomicInteger();
        require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->{require(bound==100,"RNG100");rolls.incrementAndGet();return 0;})==8,"only preceding gas transfer returned");
        require(rolls.get()==1&&h.getLevel().getBlockState(pos).is(Blocks.FIRE)&&pipe.isRemoved(),"one successful roll replaces center");
        require(receiver.fluidPipeRuntime().storedAmount(0)==0,"melting does not use removal neighbor flush");
        for(int i=0;i<9;i++) require(quantity(pool,stacks[i])-before[i]==40&&pipe.fluidPipeRuntime().storedAmount(i)==0,"all components recovered exactly once");
        require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->{throw new AssertionError("stale RNG");})==0,"removed host inert");
        require(pipe.fluidPipeRuntime().progressReading().value()==8,"melting disposal is not throughput");h.succeed();
    }
    @GameTest(template=TEMPLATE)
    public static void overheatPoolRejectionPreventsDestruction(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26000,pos);
        var gas=steam(40,"melt-rejected");fill(pipe,gas);var pool=EnderGarbageFluidPool.get(h.getLevel());long before=quantity(pool,gas);
        try(var occupied=pool.openFunnel(()->true)) {
            require(occupied!=null,"real pool ownership acquired");
            pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->0);
            require(h.getLevel().getBlockEntity(pos)==pipe&&!pipe.isRemoved(),"rejected recovery cannot destroy");
            require(pipe.fluidPipeRuntime().storedAmount(0)==40&&quantity(pool,gas)==before,"exact rejected debit restored");
        }
        h.succeed();
    }
    @GameTest(template=TEMPLATE)
    public static void overheatConcreteFireEligibilityMatrix(GameTestHelper h) {
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(3,2,3));
        level.setBlock(pos.below(),Blocks.DIRT.defaultBlockState(),3);
        for(var side:Direction.Plane.HORIZONTAL) level.setBlock(pos.relative(side),Blocks.STONE.defaultBlockState(),3);
        for(var block:new net.minecraft.world.level.block.Block[]{Blocks.AIR,Blocks.WHITE_CARPET,Blocks.SHORT_GRASS,Blocks.WATER}) {
            level.setBlock(pos,block.defaultBlockState(),3);
            require(CatalogFluidPipeRuntime.igniteNeighbor(level,pos),"eligible vanilla candidate "+block);
            require(level.getBlockState(pos).is(Blocks.FIRE),"supported candidate becomes ordinary fire");
        }
        for(var block:BuiltInRegistries.BLOCK) {
            if(!CatalogFluidPipeRuntime.ignitionProtected(block))continue;
            level.setBlock(pos,block.defaultBlockState(),3);
            boolean stick=block instanceof org.gt6modern.neoforge.block.SurfaceStickBlock;
            require(CatalogFluidPipeRuntime.igniteNeighbor(level,pos)==stick,"concrete owned candidate "+BuiltInRegistries.BLOCK.getKey(block));
            require(level.getBlockState(pos).is(stick?Blocks.FIRE:block),"owned candidate identity retained or flammable stick burned");
        }
        for(var block:new net.minecraft.world.level.block.Block[]{Blocks.STONE,Blocks.FIRE,Blocks.SOUL_FIRE,Blocks.LAVA}) {
            level.setBlock(pos.below(),Blocks.SOUL_SOIL.defaultBlockState(),3);level.setBlock(pos,block.defaultBlockState(),3);
            require(!CatalogFluidPipeRuntime.igniteNeighbor(level,pos),"solid/fire/lava excluded");
        }
        for(var path:new String[]{"glowtus","bush","fluid_spring_indicator_grass"}) {
            var block=BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("gt6modern:"+path));
            require(block!=Blocks.AIR,"registered neutral collision control "+path);
            level.setBlock(pos,block.defaultBlockState(),2);
            require(!CatalogFluidPipeRuntime.igniteNeighbor(level,pos),"neutral collision is not visual emptiness "+path);
        }
        h.succeed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public static void overheatNaturalTickerIgnitesAndConserves(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var level=h.getLevel();
        level.setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);level.setBlock(pos.east().below(),Blocks.STONE.defaultBlockState(),3);
        var pipe=place(h,26000,pos);var gas=steam(40,"natural-overheat");var pool=EnderGarbageFluidPool.get(level);long before=quantity(pool,gas);fill(pipe,gas);
        h.startSequence().thenIdle(3).thenExecute(()->{
            require(level.getBlockState(pos.east()).is(Blocks.FIRE),"natural ticker ignites eligible neighbor");
            long recovered=quantity(pool,gas)-before;
            require(recovered>=8&&recovered+pipe.fluidPipeRuntime().storedAmount(0)==40,"natural RNG outcome conserves gas");
        }).thenSucceed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=1200)
    public static void overheatPhysicalUnloadResetsAndResamples(GameTestHelper h) {
        var level=h.getLevel();var pos=new BlockPos(940200,100,940200);var cp=new ChunkPos(pos);hold(level,pos);
        var oldChunk=level.getChunk(cp.x,cp.z);var pipe=place(h,26000,pos);var gas=steam(40,"overheat-unload");
        var pool=EnderGarbageFluidPool.get(level);long before=quantity(pool,gas);fill(pipe,gas);
        pipe.fluidPipeRuntime().tickServer(level,pipe,bound->99);
        level.getChunkSource().save(true);level.getChunkSource().removeRegionTicket(TICKET,cp,0,cp);
        h.startSequence().thenWaitUntil(()->require(level.getChunkSource().getChunkNow(cp.x,cp.z)==null&&pipe.isRemoved(),"physical eviction pending"))
        .thenExecute(()->{
            require(pipe.fluidPipeRuntime().tickServer(level,pipe,bound->{throw new AssertionError("unloaded RNG");})==0,"old host inert");
            require(level.getChunkSource().getChunkNow(cp.x,cp.z)==null&&quantity(pool,gas)-before==8,"no stale load or deposit");
            hold(level,pos);var chunk=level.getChunk(cp.x,cp.z);var rebuilt=(CatalogTransportBlockEntity)chunk.getBlockEntities().get(pos);
            require(chunk!=oldChunk&&rebuilt!=pipe&&rebuilt!=null,"actual reconstructed host");
            require(rebuilt.fluidPipeRuntime().temperatureReading().value()==293,"D171 ephemeral reset");
            require(rebuilt.fluidPipeRuntime().storedAmount(0)==32&&FluidStack.isSameFluidSameComponents(gas,rebuilt.fluidPipeRuntime().tanks[0].getFluidInTank(0)),"remaining components persist");
            var rolls=new java.util.concurrent.atomic.AtomicInteger();rebuilt.fluidPipeRuntime().tickServer(level,rebuilt,bound->{rolls.incrementAndGet();return 99;});
            require(rolls.get()==1&&rebuilt.fluidPipeRuntime().temperatureReading().value()==373,"actual fluid resampled before hazard");
            require(quantity(pool,gas)-before==16&&rebuilt.fluidPipeRuntime().storedAmount(0)==24,"post-rebuild conservation");release(level,pos);
        }).thenSucceed();
    }
}
