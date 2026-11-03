// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import static org.gt6modern.neoforge.transport.B04FluidPipeContactGameTests.*;
import static org.gt6modern.neoforge.transport.B04FluidPipeGasLeakGameTests.quantity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FluidPipeAcidLeakGameTests {
    private static FluidStack acid(String id,int amount,String name) {
        var stack=new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:"+id)).get(),amount);
        stack.set(DataComponents.CUSTOM_NAME,Component.literal(name));return stack;
    }
    @GameTest(template=TEMPLATE)
    public static void acidGasEmptiedStillPoisonsAndRolls(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26003,pos);var cow=cow(h,pos);
        cow.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);
        var stack=acid("carbon_trioxide",8,"acid-empty");var pool=EnderGarbageFluidPool.get(h.getLevel());long before=quantity(pool,stack);
        fill(pipe,stack);var calls=new java.util.concurrent.atomic.AtomicInteger();
        require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->{calls.incrementAndGet();return 99;})==8,"gas only debit");
        require(calls.get()>=1,"acid rolls even after gas empties");
        require(cow.hasEffect(MobEffects.POISON)&&cow.getEffect(MobEffects.POISON).getDuration()==200,"acid poison on original sample");
        require(quantity(pool,stack)-before==8&&pipe.fluidPipeRuntime().progressReading().value()==8,"committed accounting");
        cow.discard();h.succeed();
    }
    @GameTest(template=TEMPLATE)
    public static void acidRangeProtectsEquipmentAndExtendsPoison(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26003,pos);
        var exposed=cow(h,pos);exposed.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);
        exposed.addEffect(new MobEffectInstance(MobEffects.POISON,100,1));
        var protectedCow=cow(h,pos);protectedCow.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);suit(protectedCow,"biochemgas");
        var outside=cow(h,pos.offset(4,0,0));
        fill(pipe,acid("sulfuric_acid",40,"acid-range"));
        require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->99)==16,"liquid acid cap");
        require(exposed.getHealth()<exposed.getMaxHealth()&&exposed.getEffect(MobEffects.POISON).getDuration()==300,"two damage and poison extension");
        require(protectedCow.getHealth()==protectedCow.getMaxHealth()&&!protectedCow.hasEffect(MobEffects.POISON),"full biochem protection");
        require(outside.getHealth()==outside.getMaxHealth()&&!outside.hasEffect(MobEffects.POISON),"outside range");
        exposed.discard();protectedCow.discard();outside.discard();h.succeed();
    }
    @GameTest(template=TEMPLATE)
    public static void acidCorrosionRecoversAllChannelsWithoutNeighborFlush(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26006,pos);var receiver=place(h,26300,pos.east());
        var pool=EnderGarbageFluidPool.get(h.getLevel());var stacks=new FluidStack[9];var before=new long[9];
        for(int i=0;i<9;i++){stacks[i]=acid("sulfuric_acid",40,"acid-corrode-"+i);before[i]=quantity(pool,stacks[i]);fill(pipe,stacks[i]);}
        var runtime=pipe.fluidPipeRuntime();require(runtime.tickServer(h.getLevel(),pipe,bound->0)==16,"acid before corrosion");
        require(h.getLevel().getBlockState(pos).isAir()&&pipe.isRemoved(),"host removed");
        for(int i=0;i<9;i++)require(quantity(pool,stacks[i])-before[i]==40&&runtime.storedAmount(i)==0,"all components recovered");
        require(receiver.fluidPipeRuntime().storedAmount(0)==0&&runtime.progressReading().value()==16,"no neighbor flush or disposal throughput");h.succeed();
    }
    @GameTest(template=TEMPLATE)
    public static void acidRejectedPoolCannotDamageOrDestroy(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26003,pos);var cow=cow(h,pos);
        cow.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);var stack=acid("sulfuric_acid",40,"acid-reject");fill(pipe,stack);
        var pool=EnderGarbageFluidPool.get(h.getLevel());long before=quantity(pool,stack);
        try(var held=pool.openFunnel(()->true)) {
            require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->{throw new AssertionError("rejected acid rolled RNG");})==0,"no committed leak");
            require(pipe.fluidPipeRuntime().storedAmount(0)==40&&quantity(pool,stack)==before,"exact rollback");
            require(h.getLevel().getBlockEntity(pos)==pipe&&!cow.hasEffect(MobEffects.POISON),"no damage or destruction");
        }
        cow.discard();h.succeed();
    }
}
