// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import static org.gt6modern.neoforge.transport.B04FluidPipeContactGameTests.*;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FluidPipeGasLeakGameTests {
    static FluidStack gas(int amount, String name) {
        var gas = new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:uranium_hexafluoride")).get(), amount);
        gas.set(DataComponents.CUSTOM_NAME, Component.literal(name)); return gas;
    }
    static long quantity(EnderGarbageFluidPool pool, FluidStack gas) {
        long amount = 0;
        for (int i = 0; i < pool.getTanks(); i++)
            if (FluidStack.isSameFluidSameComponents(pool.getFluidInTank(i), gas)) amount += pool.getQuantityInTank(i);
        return amount;
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void gasLeakNaturalTickerHasSourceRangeAndArmor(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(2,2,2)); var pipe = place(h,26000,pos);
        var gas = gas(40,"native-range"); var pool = EnderGarbageFluidPool.get(h.getLevel());
        long before = quantity(pool,gas);
        var exposed = cow(h,pos); var protectedCow = cow(h,pos); suit(protectedCow,"heat");
        var universal = cow(h,pos); suit(universal,"universal");
        var outside = cow(h,pos.offset(5,0,0));
        fill(pipe,gas);
        h.startSequence().thenIdle(8).thenExecute(() -> {
            require(pipe.fluidHandler(Direction.UP).getFluidInTank(0).isEmpty(), "five natural leaks drain forty");
            require(quantity(pool,gas)-before==40,"all gas deposited exactly");
            require(Math.abs(exposed.getMaxHealth()-exposed.getHealth()-1.16F)<.001,"329K source range magnitude");
            require(protectedCow.getHealth()==protectedCow.getMaxHealth(),"heat suit protects range");
            require(universal.getHealth()==universal.getMaxHealth(),"universal suit protects range");
            require(outside.getHealth()==outside.getMaxHealth(),"outside source box unaffected");
            exposed.discard(); protectedCow.discard(); universal.discard(); outside.discard();
        }).thenSucceed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void gasLeakChannelsCommitOnceAndRejectedPoolRestores(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2)); var pipe=place(h,26005,pos);
        var runtime=pipe.fluidPipeRuntime(); var pool=EnderGarbageFluidPool.get(h.getLevel());
        int channels=runtime.tanks.length; require(channels==4,"actual four-channel wood");
        var stacks=new FluidStack[channels]; var before=new long[channels];
        for(int i=0;i<channels;i++){ stacks[i]=gas(i+1,"native-channel-"+i); before[i]=quantity(pool,stacks[i]); fill(pipe,stacks[i]); }
        try(var occupied=pool.openFunnel(()->true)) {
            require(runtime.tickServer(h.getLevel(),pipe)==0,"rejected pool moves nothing");
            for(int i=0;i<channels;i++) require(runtime.tanks[i].storedAmount()==i+1,"exact rejection rollback");
        }
        require(runtime.tickServer(h.getLevel(),pipe)==0,"same tick cannot retry");
        h.startSequence().thenIdle(2).thenExecute(()->{
            for(int i=0;i<channels;i++) {
                require(runtime.tanks[i].storedAmount()==0,"every channel drained");
                require(quantity(pool,stacks[i])-before[i]==i+1,"component-specific short leak exact");
            }
        }).thenSucceed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void gasLeakNineChannelsAndDownstreamConserve(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2)); var pipe=place(h,26006,pos);
        var target=place(h,26040,pos.east()); var runtime=pipe.fluidPipeRuntime();
        var pool=EnderGarbageFluidPool.get(h.getLevel());
        require(runtime.tanks.length==9,"actual nine-channel wood");
        var stacks=new FluidStack[9]; var before=new long[9];
        for(int i=0;i<9;i++){ stacks[i]=gas(40,"native-nine-"+i); before[i]=quantity(pool,stacks[i]); fill(pipe,stacks[i]); }
        runtime.tickServer(h.getLevel(),pipe);
        long downstream=0;
        for(int i=0;i<9;i++) {
            long moved=0;
            for(int j=0;j<target.fluidPipeRuntime().tanks.length;j++) {
                var stack=target.fluidPipeRuntime().tanks[j].getFluidInTank(0);
                if(FluidStack.isSameFluidSameComponents(stack,stacks[i])) moved+=stack.getAmount();
            }
            require(quantity(pool,stacks[i])-before[i]==8,"eight per occupied channel");
            require(runtime.tanks[i].storedAmount()+moved+8==40,"source plus downstream plus pool conserved");
            downstream+=moved;
        }
        require(downstream>0,"ordinary pipe distribution still occurs after leakage");
        require(runtime.progressReading().value()==72+downstream,"all leakage and downstream counted");
        require(runtime.tickServer(h.getLevel(),pipe)==0,"same tick cannot double drain nine channels");
        h.succeed();
    }
}
