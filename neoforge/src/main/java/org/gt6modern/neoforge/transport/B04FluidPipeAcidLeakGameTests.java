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
        require(cow.hasEffect(MobEffects.POISON)&&cow.getEffect(MobEffects.POISON).getDuration()==200&&cow.getEffect(MobEffects.POISON).getAmplifier()==1,"acid poison on original sample");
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
    @GameTest(template=TEMPLATE)
    public static void acidNativeProofProtectionAndSimulation(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var proof=place(h,26300,pos);
        var sample=acid("sulfuric_acid",40,"acid-proof");var handler=proof.fluidHandler(Direction.UP);
        require(handler.fill(sample,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE)==40,"proof accepts simulation");
        require(proof.fluidPipeRuntime().storedAmount(0)==0,"simulation pure");fill(proof,sample);
        var cow=cow(h,pos);cow.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);
        require(proof.fluidPipeRuntime().tickServer(h.getLevel(),proof,bound->{throw new AssertionError("proof rolled");})==0,"proof skips leak");
        require(proof.fluidPipeRuntime().storedAmount(0)==40&&!cow.hasEffect(MobEffects.POISON),"proof protects contents and entities");cow.discard();h.succeed();
    }
    @GameTest(template=TEMPLATE)
    public static void acidProtectionMixedPartialCreativeAndSkeleton(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26003,pos);
        var mixed=cow(h,pos);mixed.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);suit(mixed,"biochemgas");
        mixed.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("gt6modern:standalone_armor_hazmat_universal_chest"))));
        mixed.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("gt6modern:standalone_armor_hazmat_biochemgas_boots"))));
        var universal=cow(h,pos);universal.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);suit(universal,"universal");
        var partial=cow(h,pos);partial.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);suit(partial,"biochemgas");partial.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET,net.minecraft.world.item.ItemStack.EMPTY);
        var skeleton=net.minecraft.world.entity.EntityType.SKELETON.create(h.getLevel());require(skeleton!=null,"skeleton exists");skeleton.setNoAi(true);skeleton.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);require(h.getLevel().addFreshEntity(skeleton),"skeleton spawned");
        var creative=new net.neoforged.neoforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"acid-creative"));creative.setGameMode(net.minecraft.world.level.GameType.CREATIVE);creative.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);require(h.getLevel().addFreshEntity(creative),"creative enters world");
        fill(pipe,acid("sulfuric_acid",40,"acid-suits"));pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->99);
        require(!mixed.hasEffect(MobEffects.POISON)&&mixed.getHealth()==mixed.getMaxHealth(),"mixed approved pieces protect");
        require(!universal.hasEffect(MobEffects.POISON)&&universal.getHealth()==universal.getMaxHealth(),"full universal protects");
        require(partial.hasEffect(MobEffects.POISON),"partial suit fails");
        require(!skeleton.hasEffect(MobEffects.POISON)&&skeleton.getHealth()==skeleton.getMaxHealth(),"exact skeleton protected");
        require(!creative.hasEffect(MobEffects.POISON),"creative protected");mixed.discard();universal.discard();partial.discard();skeleton.discard();creative.discard();h.succeed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=1200)
    public static void acidPhysicalEvictionRestoresComponentsAndStaleHostIsInert(GameTestHelper h) {
        var level=h.getLevel();var pos=new BlockPos(940520,100,940520);var cp=new net.minecraft.world.level.ChunkPos(pos);
        var ticket=net.minecraft.server.level.TicketType.create("b04_acid",java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));
        level.getChunkSource().addRegionTicket(ticket,cp,0,cp);var oldChunk=level.getChunk(cp.x,cp.z);
        var pipe=place(h,26003,pos);var stale=pipe.fluidHandler(Direction.UP);var stack=acid("sulfuric_acid",100,"acid-unload");var pool=EnderGarbageFluidPool.get(level);long before=quantity(pool,stack);fill(pipe,stack);
        require(pipe.fluidPipeRuntime().tickServer(level,pipe,bound->99)==16,"first acid debit");
        level.getChunkSource().save(true);level.getChunkSource().removeRegionTicket(ticket,cp,0,cp);
        h.startSequence().thenWaitUntil(()->require(level.getChunkSource().getChunkNow(cp.x,cp.z)==null&&pipe.isRemoved(),"physical eviction pending"))
        .thenExecute(()->{
            require(pipe.fluidPipeRuntime().tickServer(level,pipe,bound->{throw new AssertionError("stale RNG");})==0,"old runtime inert");
            require(stale.fill(stack,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE)==0&&stale.drain(10,net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE).isEmpty(),"stale capability inert");
            require(level.getChunkSource().getChunkNow(cp.x,cp.z)==null&&quantity(pool,stack)-before==16,"no reload/deposit");
            level.getChunkSource().addRegionTicket(ticket,cp,0,cp);var chunk=level.getChunk(cp.x,cp.z);var rebuilt=(CatalogTransportBlockEntity)chunk.getBlockEntities().get(pos);
            require(chunk!=oldChunk&&rebuilt!=null&&rebuilt!=pipe,"physical reconstruction");
            require(rebuilt.fluidPipeRuntime().temperatureReading().value()==293,"D171 reset");
            var remaining=rebuilt.fluidHandler(Direction.UP).getFluidInTank(0);
            require(remaining.getAmount()==84&&FluidStack.isSameFluidSameComponents(stack,remaining),"full components retained");
            require(rebuilt.fluidPipeRuntime().tickServer(level,rebuilt,bound->99)==16,"resampled acid");
            require(quantity(pool,stack)-before==32&&rebuilt.fluidPipeRuntime().storedAmount(0)==68,"conservation after rebuild");
            level.removeBlock(pos,false);level.getChunkSource().removeRegionTicket(ticket,cp,0,cp);
        }).thenSucceed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public static void acidNaturalTickerDrainsAndPoisons(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26003,pos);var stack=acid("sulfuric_acid",8,"acid-natural");
        var pool=EnderGarbageFluidPool.get(h.getLevel());long before=quantity(pool,stack);var cow=cow(h,pos);cow.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);fill(pipe,stack);
        h.startSequence().thenIdle(2).thenExecute(()->{
            require(quantity(pool,stack)-before==8&&pipe.fluidPipeRuntime().storedAmount(0)==0,"natural debit");
            require(cow.hasEffect(MobEffects.POISON),"natural chemical effect");cow.discard();
        }).thenSucceed();
    }
    @GameTest(template=TEMPLATE)
    public static void acidCorrosionRejectedRecoveryKeepsHostAfterCommittedLeak(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26003,pos);
        var stack=acid("sulfuric_acid",40,"acid-recovery-reject");var pool=EnderGarbageFluidPool.get(h.getLevel());long before=quantity(pool,stack);fill(pipe,stack);
        var held=new org.gt6modern.neoforge.machine.FluidFunnelTransactionalTarget[1];
        try {
            require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->{held[0]=pool.openFunnel(()->true);return 0;})==16,"initial committed acid debit");
            require(held[0]!=null&&h.getLevel().getBlockEntity(pos)==pipe&&!pipe.isRemoved(),"failed recovery keeps host");
            require(pipe.fluidPipeRuntime().storedAmount(0)==24&&quantity(pool,stack)-before==16,"remaining debit restored exactly");
            require(pipe.fluidPipeRuntime().progressReading().value()==16,"recovery is not throughput");
        } finally {if(held[0]!=null)held[0].close();}h.succeed();
    }
    @GameTest(template=TEMPLATE)
    public static void acidDeathMessageKeepsChemicalKeyWithKillCredit(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var victim=cow(h,pos);var attacker=cow(h,pos);
        victim.setLastHurtByMob(attacker);
        var message=ChemicalPipeDamage.source(h.getLevel()).getLocalizedDeathMessage(victim);
        require(message.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents content
            && content.getKey().equals("death.attack.gt6modern.chemical_pipe"),"chemical message even with kill credit");
        victim.discard();attacker.discard();h.succeed();
    }
    @GameTest(template=TEMPLATE)
    public static void acidRespectsNormalArmorAndHurtCooldown(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));
        var bare=cow(h,pos);bare.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);
        var armored=cow(h,pos);armored.setPos(pos.getX()+1.4,pos.getY()+.8,pos.getZ()+.5);
        armored.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
        h.startSequence().thenIdle(2).thenExecute(()->{
            ChemicalPipeDamage.apply(h.getLevel(),pos);
            float bareHealth=bare.getHealth(), armoredHealth=armored.getHealth();
            require(bareHealth==bare.getMaxHealth()-2F,"unarmored chemical damage");
            require(armoredHealth>bareHealth&&armoredHealth<armored.getMaxHealth(),"normal armor reduces chemical damage");
            ChemicalPipeDamage.apply(h.getLevel(),pos);
            require(bare.getHealth()==bareHealth&&armored.getHealth()==armoredHealth,"normal hurt cooldown remains active");
            require(bare.getEffect(MobEffects.POISON).getDuration()==400,"poison extends even during cooldown");
            bare.discard();armored.discard();
        }).thenSucceed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public static void acidRejectedDebitRetriesOnNextTickAndDuplicateTickIsInert(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26003,pos);
        var stack=acid("sulfuric_acid",40,"acid-retry");var pool=EnderGarbageFluidPool.get(h.getLevel());long before=quantity(pool,stack);fill(pipe,stack);
        try(var held=pool.openFunnel(()->true)) {
            require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->{throw new AssertionError("rejected debit rolled");})==0,"rejected debit");
        }
        require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->{throw new AssertionError("duplicate tick rolled");})==0,"same tick inert");
        require(pipe.fluidPipeRuntime().storedAmount(0)==40&&quantity(pool,stack)==before,"rejection retains components");
        h.startSequence().thenWaitUntil(()->require(pipe.fluidPipeRuntime().storedAmount(0)<40,"retry pending"))
        .thenExecute(()->{
            long deposited=quantity(pool,stack)-before;
            if(pipe.isRemoved()) require(pipe.fluidPipeRuntime().storedAmount(0)==0&&deposited==40,"successful corrosion recovers the remainder");
            else require(pipe.fluidPipeRuntime().storedAmount(0)==24&&deposited==16,"natural next tick retries debit");
        })
        .thenSucceed();
    }
    @GameTest(template=TEMPLATE)
    public static void hotAcidCorrosionRollPrecedesIndependentOverheatRoll(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);
        var pipe=place(h,26003,pos);var stack=acid("molten_aluminium_fluoride",40,"hot-acid");
        var pool=EnderGarbageFluidPool.get(h.getLevel());long before=quantity(pool,stack);fill(pipe,stack);
        var rolls=new java.util.concurrent.atomic.AtomicInteger();
        require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->{
            require(bound==100,"both rolls use the source bound");
            return rolls.getAndIncrement()==0?99:0;
        })==16,"chemical debit precedes melting");
        require(rolls.get()==2&&h.getLevel().getBlockState(pos).is(Blocks.FIRE)&&pipe.isRemoved(),"failed corrosion followed by successful overheat");
        require(quantity(pool,stack)-before==40&&pipe.fluidPipeRuntime().progressReading().value()==16,"melting recovers the remainder without throughput");
        h.succeed();
    }
}
