// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import static org.gt6modern.neoforge.transport.B04FluidPipeContactGameTests.*;
import static org.gt6modern.neoforge.transport.B04FluidPipeGasLeakGameTests.gas;
import static org.gt6modern.neoforge.transport.B04FluidPipeGasLeakGameTests.quantity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FluidPipeGasLeakLifecycleGameTests {
    @GameTest(template=TEMPLATE, timeoutTicks=1200)
    public static void gasLeakPhysicalUnloadConservesPoolAndRemainingComponents(GameTestHelper h) {
        var level=h.getLevel(); var pos=new BlockPos(940040,100,940040); var cp=new ChunkPos(pos);
        var ticket=TicketType.create("b04_gas_unload", java.util.Comparator.comparingLong(ChunkPos::toLong));
        level.getChunkSource().addRegionTicket(ticket,cp,0,cp); var oldChunk=level.getChunk(cp.x,cp.z);
        var pipe=place(h,26000,pos); var gas=gas(40,"native-unload"); var pool=EnderGarbageFluidPool.get(level);
        long before=quantity(pool,gas); fill(pipe,gas);
        require(pipe.fluidPipeRuntime().tickServer(level,pipe)==8,"first exact eight");
        require(pipe.fluidPipeRuntime().tickServer(level,pipe)==0,"duplicate tick suppressed");
        require(pipe.fluidPipeRuntime().progressReading().value()==8,"leak counted as transfer");
        level.getChunkSource().save(true); level.getChunkSource().removeRegionTicket(ticket,cp,0,cp);
        h.startSequence().thenWaitUntil(()-> require(level.getChunkSource().getChunkNow(cp.x,cp.z)==null&&pipe.isRemoved(),"physical eviction pending"))
        .thenExecute(()->{
            require(pipe.fluidPipeRuntime().tickServer(level,pipe)==0,"old runtime inert");
            require(quantity(pool,gas)-before==8,"stale tick cannot deposit");
            require(level.getChunkSource().getChunkNow(cp.x,cp.z)==null,"no reload from stale runtime");
            level.getChunkSource().addRegionTicket(ticket,cp,0,cp); var chunk=level.getChunk(cp.x,cp.z);
            var rebuilt=(CatalogTransportBlockEntity)chunk.getBlockEntities().get(pos);
            require(chunk!=oldChunk&&rebuilt!=null&&rebuilt!=pipe,"new physical identities");
            var remaining=rebuilt.fluidHandler(Direction.UP).getFluidInTank(0);
            require(remaining.getAmount()==32&&FluidStack.isSameFluidSameComponents(remaining,gas),"remaining full component identity persisted");
            require(rebuilt.fluidPipeRuntime().tickServer(level,rebuilt)==8,"rebuilt runtime leaks once");
            require(quantity(pool,gas)-before==16&&rebuilt.fluidHandler(Direction.UP).getFluidInTank(0).getAmount()==24,"combined accounting conserved");
            level.removeBlock(pos,false); level.getChunkSource().removeRegionTicket(ticket,cp,0,cp);
        }).thenSucceed();
    }
}
