// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import static org.gt6modern.neoforge.transport.B04FluidPipeContactGameTests.*;
import static org.gt6modern.neoforge.transport.B04FluidPipeGasLeakGameTests.quantity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FluidPipePlasmaLeakGameTests {
    private static FluidStack plasma(String id, int amount, String name) {
        var stack = new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:" + id)).get(), amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }
    // Observe attempts without changing vanilla hurt/cooldown semantics or registering an entity.
    private static final class ObservedCow extends Cow {
        int attempts;
        float largest;
        ObservedCow(GameTestHelper h, BlockPos pos) {
            super(EntityType.COW, h.getLevel());
            getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
            setHealth(100);
            setNoAi(true); setNoGravity(true);
            setPos(pos.getX()+1.6, pos.getY()+1.2, pos.getZ()+.5);
            require(h.getLevel().addFreshEntity(this), "spawn real world cow");
        }
        @Override public boolean hurt(DamageSource source, float amount) {
            attempts++; largest=Math.max(largest,amount);
            return super.hurt(source,amount);
        }
    }
    @GameTest(template=TEMPLATE)
    public static void plasmaGasEmptiedSampleStillAttemptsBothEffectsAndNormalCooldown(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2)); var pipe=place(h,26003,pos);
        var sample=plasma("heliumplasma",1,"gas-emptied"); var pool=EnderGarbageFluidPool.get(h.getLevel());
        long before=quantity(pool,sample); var cow=new ObservedCow(h,pos);
        fill(pipe,sample);
        require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->99)==1,"only one actual debit");
        require(cow.attempts==2&&cow.largest==10,"two capped source branch attempts even after gas empties");
        require(cow.getMaxHealth()-cow.getHealth()==10,"ordinary damage cooldown prevents stacked twenty");
        require(quantity(pool,sample)-before==1&&pipe.fluidPipeRuntime().progressReading().value()==1,"exact pool and throughput");
        require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->99)==0&&cow.attempts==2,"same-tick suppression");
        cow.discard(); h.succeed();
    }
    @GameTest(template=TEMPLATE)
    public static void plasmaSourceRangeEquipmentCreativeAndImmuneEntities(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2)); var pipe=place(h,26040,pos);
        var exposed=new ObservedCow(h,pos); var heat=new ObservedCow(h,pos); suit(heat,"heat");
        var universal=new ObservedCow(h,pos); suit(universal,"universal");
        var partial=new ObservedCow(h,pos); suit(partial,"heat"); partial.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET,net.minecraft.world.item.ItemStack.EMPTY);
        var resistant=new ObservedCow(h,pos); resistant.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE,200));
        var outside=new ObservedCow(h,pos.offset(5,0,0));
        var creative=new net.neoforged.neoforge.common.util.FakePlayer(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "plasma-creative"));
        var previous=creative.position(); creative.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        creative.setPos(pos.getX()+1.6,pos.getY()+1.2,pos.getZ()+.5);
        boolean added=h.getLevel().addFreshEntity(creative); require(added,"creative actor enters actual world"); float creativeHealth=creative.getHealth();
        var blaze=EntityType.BLAZE.create(h.getLevel()); require(blaze!=null,"blaze exists");
        blaze.setNoAi(true); blaze.setPos(pos.getX()+1.6,pos.getY()+1.2,pos.getZ()+.5); h.getLevel().addFreshEntity(blaze);
        fill(pipe,plasma("nitrogenplasma",90,"range-protection"));
        require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->99)==64,"gas proof only plasma debit");
        require(exposed.attempts==1&&exposed.getMaxHealth()-exposed.getHealth()==10,"plasma cap ten");
        require(partial.attempts==1&&partial.getHealth()<partial.getMaxHealth(),"partial suit does not protect");
        require(heat.attempts==0&&universal.attempts==0&&resistant.attempts==0&&outside.attempts==0,"range and protection gates");
        require(creative.getHealth()==creativeHealth&&blaze.getHealth()==blaze.getMaxHealth(),"creative and legacy heat-immune counterpart protected");
        for(var cow:new ObservedCow[]{exposed,heat,universal,partial,resistant,outside})cow.discard();
        blaze.discard(); if(added)creative.discard(); creative.setPos(previous.x,previous.y,previous.z); h.succeed();
    }
    @GameTest(template=TEMPLATE)
    public static void plasmaOrderedCapsEveryChannelProofAndRetainedHeat(GameTestHelper h) {
        var pool=EnderGarbageFluidPool.get(h.getLevel());
        int offset=0;
        for(int id:new int[]{26003,26005,26006,26040,26300}) {
            var pos=h.absolutePos(new BlockPos(2,2,2)).offset(offset,0,0); offset+=8;
            var pipe=place(h,id,pos); var runtime=pipe.fluidPipeRuntime();
            long expectedTotal=0; var before=new long[runtime.tanks.length]; var samples=new FluidStack[runtime.tanks.length];
            for(int i=0;i<samples.length;i++) {
                int amount=new int[]{1,8,9,64,72,90,9,72,90}[i];
                samples[i]=plasma(i%2==0?"heliumplasma":"nitrogenplasma",amount,"ordered-"+id+"-"+i);
                before[i]=quantity(pool,samples[i]);fill(pipe,samples[i]);
                int gas=pipe.definition().hasFlag("GAS_PROOF")?0:Math.min(8,amount);
                expectedTotal+=gas+(pipe.definition().hasFlag("PLASMA_PROOF")?0:Math.min(64,amount-gas));
            }
            var rolls=new java.util.concurrent.atomic.AtomicInteger();
            require(runtime.tickServer(h.getLevel(),pipe,bound->{require(bound==100,"source RNG bound");rolls.incrementAndGet();return 99;})==expectedTotal,"ordered total "+id);
            require(rolls.get()==samples.length&&runtime.temperatureReading().value()==10000,"proof never grants thermal immunity");
            for(int i=0;i<samples.length;i++) require(runtime.storedAmount(i)+quantity(pool,samples[i])-before[i]==samples[i].getAmount(),"component accounting "+id+"/"+i);
            require(runtime.progressReading().value()==expectedTotal,"only committed leaks counted");
            h.getLevel().removeBlock(pos,false);
        }
        h.succeed();
    }
    @GameTest(template=TEMPLATE)
    public static void plasmaRejectionSuppressesEffectsAndMeltdownRestoresExactContents(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26003,pos);
        var sample=plasma("nitrogenplasma",90,"rejected-native");fill(pipe,sample);
        var cow=new ObservedCow(h,pos); var pool=EnderGarbageFluidPool.get(h.getLevel());long before=quantity(pool,sample);
        try(var occupied=pool.openFunnel(()->true)) {
            require(occupied!=null,"pool reserved");
            require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->0)==0,"no committed debit");
            require(h.getLevel().getBlockEntity(pos)==pipe&&!pipe.isRemoved(),"failed recovery keeps host");
            require(pipe.fluidPipeRuntime().storedAmount(0)==90&&quantity(pool,sample)==before,"exact rollback");
            require(cow.attempts==0&&pipe.fluidPipeRuntime().progressReading().value()==0,"rejection is not zero remainder success");
        }
        cow.discard();h.succeed();
    }
    @GameTest(template=TEMPLATE)
    public static void plasmaLeakPrecedesMeltingAllChannelsWithoutNeighborFlush(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);
        var pipe=place(h,26006,pos);var receiver=place(h,26300,pos.east());var runtime=pipe.fluidPipeRuntime();
        var pool=EnderGarbageFluidPool.get(h.getLevel());var samples=new FluidStack[9];var before=new long[9];
        for(int i=0;i<9;i++){samples[i]=plasma(i%2==0?"heliumplasma":"nitrogenplasma",90,"melt-"+i);before[i]=quantity(pool,samples[i]);fill(pipe,samples[i]);}
        require(runtime.tickServer(h.getLevel(),pipe,bound->0)==72,"gas eight then plasma sixty-four precede melt");
        require(h.getLevel().getBlockState(pos).is(Blocks.FIRE)&&pipe.isRemoved(),"host melts");
        for(int i=0;i<9;i++)require(quantity(pool,samples[i])-before[i]==90&&runtime.storedAmount(i)==0,"all-channel full components recovered once");
        require(receiver.fluidPipeRuntime().storedAmount(0)==0&&runtime.progressReading().value()==72,"no removal flush and recovery not throughput");
        require(runtime.tickServer(h.getLevel(),pipe,bound->{throw new AssertionError("stale RNG");})==0,"stale host inert");h.succeed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public static void plasmaNaturalTickerRunsBothBranches(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26003,pos);
        for(var direction:Direction.values())h.getLevel().setBlock(pos.relative(direction),Blocks.STONE.defaultBlockState(),3);
        var sample=plasma("heliumplasma",1,"natural-plasma");var pool=EnderGarbageFluidPool.get(h.getLevel());long before=quantity(pool,sample);
        var cow=new ObservedCow(h,pos);fill(pipe,sample);
        h.startSequence().thenIdle(2).thenExecute(()->{
            require(quantity(pool,sample)-before==1&&pipe.fluidPipeRuntime().storedAmount(0)==0,"natural debit exact");
            require(cow.attempts==2&&cow.getMaxHealth()-cow.getHealth()==10,"natural source branches with normal cooldown");
            cow.discard();
        }).thenSucceed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=1200)
    public static void plasmaPhysicalUnloadPreservesComponentsAndResamples(GameTestHelper h) {
        var level=h.getLevel();var pos=new BlockPos(940360,100,940360);var cp=new ChunkPos(pos);
        var ticket=TicketType.create("b04_plasma",java.util.Comparator.comparingLong(ChunkPos::toLong));
        level.getChunkSource().addRegionTicket(ticket,cp,0,cp);var oldChunk=level.getChunk(cp.x,cp.z);
        var pipe=place(h,26003,pos);var oldHandler=pipe.fluidHandler(Direction.UP);
        var sample=plasma("nitrogenplasma",200,"physical-plasma");var pool=EnderGarbageFluidPool.get(level);long before=quantity(pool,sample);fill(pipe,sample);
        require(pipe.fluidPipeRuntime().tickServer(level,pipe,bound->99)==72,"first ordered leak");
        level.getChunkSource().save(true);level.getChunkSource().removeRegionTicket(ticket,cp,0,cp);
        h.startSequence().thenWaitUntil(()->require(level.getChunkSource().getChunkNow(cp.x,cp.z)==null&&pipe.isRemoved(),"physical eviction pending"))
        .thenExecute(()->{
            require(pipe.fluidPipeRuntime().tickServer(level,pipe,bound->{throw new AssertionError("stale RNG");})==0,"stale runtime inert");
            require(oldHandler.fill(sample,FluidAction.EXECUTE)==0&&oldHandler.drain(10,FluidAction.EXECUTE).isEmpty(),"stale capability inert");
            require(level.getChunkSource().getChunkNow(cp.x,cp.z)==null&&quantity(pool,sample)-before==72,"stale calls neither reload nor deposit");
            level.getChunkSource().addRegionTicket(ticket,cp,0,cp);var chunk=level.getChunk(cp.x,cp.z);var rebuilt=(CatalogTransportBlockEntity)chunk.getBlockEntities().get(pos);
            require(chunk!=oldChunk&&rebuilt!=null&&rebuilt!=pipe,"physical identities reconstructed");
            require(rebuilt.fluidPipeRuntime().temperatureReading().value()==293,"D171 ephemeral reset");
            var remaining=rebuilt.fluidHandler(Direction.UP).getFluidInTank(0);
            require(remaining.getAmount()==128&&FluidStack.isSameFluidSameComponents(remaining,sample),"full components persisted");
            require(rebuilt.fluidPipeRuntime().tickServer(level,rebuilt,bound->99)==72,"rebuilt ordered branches");
            require(rebuilt.fluidPipeRuntime().temperatureReading().value()==10000&&rebuilt.fluidPipeRuntime().storedAmount(0)==56&&quantity(pool,sample)-before==144,"resampling and conservation");
            level.removeBlock(pos,false);level.getChunkSource().removeRegionTicket(ticket,cp,0,cp);
        }).thenSucceed();
    }
    @GameTest(template=TEMPLATE)
    public static void plasmaDistributionFollowsLeaksAndInitiallyEmptyDoesNotLeak(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26003,pos);
        var receiver=place(h,26300,pos.east());var runtime=pipe.fluidPipeRuntime();
        var sample=plasma("nitrogenplasma",200,"downstream-plasma");var pool=EnderGarbageFluidPool.get(h.getLevel());long before=quantity(pool,sample);
        var emptyPos=pos.offset(0,0,8);var empty=place(h,26003,emptyPos);var cow=new ObservedCow(h,emptyPos);
        require(empty.fluidPipeRuntime().tickServer(h.getLevel(),empty,bound->{throw new AssertionError("cold empty RNG");})==0&&cow.attempts==0,"initial empty has neither branch");cow.discard();
        fill(pipe,sample);long moved=runtime.tickServer(h.getLevel(),pipe,bound->99);
        long downstream=receiver.fluidPipeRuntime().storedAmount(0);
        require(downstream>0&&quantity(pool,sample)-before==72,"two leak caps precede downstream distribution");
        require(runtime.storedAmount(0)+downstream+72==200&&moved==72+downstream&&runtime.progressReading().value()==moved,"transfer conservation and throughput");h.succeed();
    }
}
