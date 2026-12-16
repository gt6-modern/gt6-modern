// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.gas;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.tank;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/** Real placed pipes and natural server ticks. Inventory/fluid seeds are fixtures, not manufacturing. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04PressureValveWorldGameTests {
    static final String BRONZE = "gt6modern:bronze_fluid_pipe";
    static final String CATALOG = B04PumpCoverAcquisitionGameTests.PIPE;
    static final String MASK = "pressure_valve_disconnect";
    private B04PressureValveWorldGameTests() { }

    static BlockEntity place(Fixture f, BlockPos p, String id) {
        f.set(p, state(id));
        for (Direction face : Direction.values()) f.set(p.relative(face), Blocks.AIR.defaultBlockState());
        var owner = f.level.getBlockEntity(p); require(owner != null, "real registered owner " + id); return owner;
    }
    static net.minecraft.world.phys.BlockHitResult shapeHit(ServerPlayer actor, BlockPos pos, Direction face) {
        var normal=Vec3.atLowerCornerOf(face.getNormal());var center=Vec3.atCenterOf(pos);
        var shape=actor.level().getBlockState(pos).getShape(actor.level(),pos,net.minecraft.world.phys.shapes.CollisionContext.of(actor));
        var hit=shape.clip(center.add(normal.scale(2)),center.subtract(normal.scale(2)),pos);
        require(hit!=null&&hit.getDirection()==face&&hit.getBlockPos().equals(pos),"actual current selection shape clips requested face");
        return hit;
    }
    static net.minecraft.world.InteractionResult valveUse(ServerPlayer actor,BlockPos pos,Direction face) {
        return actor.gameMode.useItemOn(actor,actor.level(),actor.getMainHandItem(),InteractionHand.MAIN_HAND,shapeHit(actor,pos,face));
    }
    static void installValve(ServerPlayer actor, BlockEntity owner, Direction face, ItemStack stack) {
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0, 0, 1.5)); actor.setShiftKeyDown(false);
        int count = stack.getCount(); actor.setItemInHand(InteractionHand.MAIN_HAND, stack);
        valveUse(actor, owner.getBlockPos(), face); actor.closeContainer();
        require(actor.getMainHandItem().getCount() == count - 1 && PressureValveCoverHosts.hasValve(owner, face),
            "survival exact2000 consumes one fixture item");
    }
    static void stop(Fixture f, BlockEntity owner) {
        f.set(owner.getBlockPos().above(), Blocks.AIR.defaultBlockState());
        f.actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0,0,1.5));
        f.actor.setItemInHand(InteractionHand.MAIN_HAND,cover(1025));valveUse(f.actor,owner.getBlockPos(),Direction.UP);f.actor.closeContainer();
        require(f.actor.getMainHandItem().isEmpty(),"paid real controller uses current selection shape");
    }
    static void signal(Fixture f, BlockEntity owner, boolean on) {
        f.set(owner.getBlockPos().above(), (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
    }
    static long stored(BlockEntity owner) {
        require(owner.getLevel() != null && !owner.isRemoved(), "current saved owner amount");
        var data = owner.saveWithoutMetadata(owner.getLevel().registryAccess()).getCompound(payload(owner));
        if (owner instanceof org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity)
            return data.getCompound("tank").getLong("amount_mb");
        var channels = data.getList("channels", net.minecraft.nbt.Tag.TAG_COMPOUND);
        require(channels.size() == 1, "one actual long-owned channel");
        return channels.getCompound(0).getCompound("tank").getLong("amount_mb");
    }
    static long capacity(BlockEntity owner) {
        try (var source = PressureValveCoverHosts.source(owner, Direction.WEST)) {
            require(source != null, "current exact owned capacity"); return source.capacity();
        }
    }
    static void seed(BlockEntity owner, FluidStack identity, long amount) {
        while (amount > 0) {
            int slice = (int) Math.min(Integer.MAX_VALUE, amount);
            require(tank(owner).fill(identity.copyWithAmount(slice), IFluidHandler.FluidAction.EXECUTE) == slice,
                "explicit fixture seed admitted by genuine pipe"); amount -= slice;
        }
    }
    static String payload(BlockEntity owner) {
        return owner instanceof org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity
            ? "gt6modern_pipe" : "gt6modern_catalog_fluid_pipe";
    }
    static BlockEntity replace(Fixture f, BlockEntity owner, CompoundTag saved) {
        f.level.removeBlockEntity(owner.getBlockPos());
        var next = ((EntityBlock) owner.getBlockState().getBlock()).newBlockEntity(owner.getBlockPos(), owner.getBlockState());
        require(next != null, "registered replacement factory"); next.loadWithComponents(saved, f.level.registryAccess());
        f.level.setBlockEntity(next); return next;
    }
    static B04VentCoverWorldGameTests.Readiness ready(List<BlockEntity> owners) {
        return new B04VentCoverWorldGameTests.Readiness(owners);
    }

    /** Valve activation requires its actual local age gate, not only a fresh Vent tick. */
    static ValveReadiness valveReady(List<BlockEntity> owners) { return new ValveReadiness(owners); }
    static final class ValveReadiness {
        final List<BlockEntity> owners;
        final B04VentCoverWorldGameTests.Readiness delegate;
        ValveReadiness(List<BlockEntity> owners) {
            this.owners = List.copyOf(owners);
            delegate = ready(this.owners);
        }
        void visible() { delegate.visible(); }
        void drainEntityIo() { delegate.drainEntityIo(); }
        void ticked() {
            delegate.ticked();
            for (var owner : owners) require(PressureValveCoverHosts.age(owner) > 2,
                "await Valve local age>2 while stopped: " + owner.getBlockPos()
                    + " age=" + PressureValveCoverHosts.age(owner));
        }
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=100,batch="b04_pressure_valve")
    public static void b04valve_exact_single_channel_paid_placement_and_adjacent_pipe_rejection(GameTestHelper h) {
        try (Fixture f = new Fixture(h)) {
            for (String id : List.of(BRONZE, CATALOG)) {
                var owner = place(f, f.origin, id);
                f.set(f.origin.west(), state(BRONZE)); var supplied = cover(2000); f.actor.setItemInHand(InteractionHand.MAIN_HAND, supplied);
                valveUse(f.actor, f.origin, Direction.WEST);
                require(supplied.getCount() == 1 && !PressureValveCoverHosts.hasValve(owner, Direction.WEST), "adjacent fluid pipe rejects without payment");
                f.set(f.origin.west(), Blocks.AIR.defaultBlockState()); installValve(f.actor, owner, Direction.WEST, supplied);
                f.set(f.origin.west(), state(CATALOG));
                require(!PressureValveCoverHosts.canInstall(f.level, owner, Direction.WEST), "late neighbor is still a pipe");
                require(tank(owner).getTanks() == 1, "genuine single channel");
                f.set(f.origin, Blocks.AIR.defaultBlockState());
            }
            var invalid = new ArrayList<String>();
            for (int count : List.of(4, 9)) invalid.add(CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE)
                .stream().filter(e -> e.channelCount() == count).findFirst().orElseThrow().id().toString());
            invalid.add("gt6modern:machine/basic_processing/20351");
            for (String id : invalid) {
                var owner = place(f, f.origin, id); var supplied = cover(2000); f.actor.setItemInHand(InteractionHand.MAIN_HAND, supplied);
                valveUse(f.actor, f.origin, Direction.WEST); f.actor.closeContainer();
                require(supplied.getCount() == 1 && !PressureValveCoverHosts.hasValve(owner, Direction.WEST)
                    && !PressureValveCoverHosts.supports(owner), "4/9/non-pipe cannot pay/install " + id);
            }
        }
        h.succeed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=500,batch="b04_pressure_valve")
    public static void b04valve_natural_local_age_two_three_disconnect_before_fullness(GameTestHelper h) {
        Fixture f = new Fixture(h); var owners = new ArrayList<BlockEntity>();
        for (String id : List.of(BRONZE, CATALOG)) {
            var owner = place(f, f.origin.offset(owners.size()*4,0,0), id);
            installValve(f.actor, owner, Direction.WEST, cover(2000)); stop(f, owner); owners.add(owner);
        }
        var readiness = ready(owners); Probe[] probe = new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked)
          .thenExecute(() -> {
              boolean[] started = {false}; int[] ticks = {0};
              probe[0] = new Probe(h, 3, tick -> {
                  if (!started[0]) {
                      for (int i=0;i<owners.size();i++) {
                          var old = owners.get(i); var saved = old.saveWithoutMetadata(f.level.registryAccess());
                          var next = replace(f, old, saved); owners.set(i,next); signal(f,next,true);
                          require(PressureValveCoverHosts.age(next)==0, "replacement starts local age zero without changing server clock");
                      }
                      started[0]=true;
                  }
              }, tick -> {
                  ticks[0]++;
                  for (var owner : owners) {
                      require(PressureValveCoverHosts.age(owner)==ticks[0], "exact natural host tick progression");
                      require(PressureValveCoverHosts.disconnected(owner,Direction.WEST)==(ticks[0]>2), "post age>2 disconnects even EMPTY");
                      require(stored(owner)==0, "empty source never invents gas");
                  }
              });
          }).thenWaitUntil(() -> probe[0].await()).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=500,batch="b04_pressure_valve")
    public static void b04valve_partial_gas_waits_then_exact_full_exhausts_both_real_hosts(GameTestHelper h) {
        Fixture f = new Fixture(h); var owners = new ArrayList<BlockEntity>();
        for (String id : List.of(BRONZE,CATALOG)) {
            var owner=place(f,f.origin.offset(owners.size()*4,0,0),id); installValve(f.actor,owner,Direction.WEST,cover(2000)); stop(f,owner); owners.add(owner);
        }
        var readiness=ready(owners); Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            int[] step={0}; probe[0]=new Probe(h,4,tick->{
                for(var owner:owners) {
                    if(step[0]==0){seed(owner,gas("air",1),capacity(owner)-1);signal(f,owner,true);}
                    if(step[0]==3)seed(owner,gas("air",1),1);
                }
            },tick->{
                for(var owner:owners)require(stored(owner)==(step[0]<3?capacity(owner)-1:0),"only exact long-full gas exhausts, no residual");step[0]++;
            });
        }).thenWaitUntil(()->probe[0].await()).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=500,batch="b04_pressure_valve")
    public static void b04valve_refusing_real_tank_and_unknown_owner_never_fall_back_to_air(GameTestHelper h) {
        Fixture f=new Fixture(h);var owner=place(f,f.origin,CATALOG); installValve(f.actor,owner,Direction.WEST,cover(2000));stop(f,owner);
        var readiness=ready(List.of(owner));Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            f.set(f.origin.west(),state(B04PumpCoverAcquisitionGameTests.DRUM));
            // Actual Drum full of water refuses air. No fabricated IFluidHandler is a native consumer.
            var target=B04PumpCoverAcquisitionGameTests.fluid(f.level,f.origin.west(),Direction.EAST);
            require(target.fill(new FluidStack(Fluids.WATER,Integer.MAX_VALUE),IFluidHandler.FluidAction.EXECUTE)>0,"real refusing tank fixture");
            long[] amount={0};int[] step={0};probe[0]=new Probe(h,6,tick->{
                if(step[0]==0){amount[0]=capacity(owner);seed(owner,gas("air",1),amount[0]);signal(f,owner,true);}
                if(step[0]==3) {
                    f.set(f.origin.west().below(),Blocks.STONE.defaultBlockState());
                    f.set(f.origin.west(),Blocks.OAK_SIGN.defaultBlockState());
                    require(f.level.getBlockEntity(f.origin.west()) != null
                        && f.level.getBlockState(f.origin.west()).getCollisionShape(f.level,f.origin.west()).isEmpty(),
                        "real unsupported block entity has no collision: it must not become NO_TANK");
                }
            },tick->{require(stored(owner)==amount[0],"present refusing/unsupported destination cannot vent");step[0]++;});
        }).thenWaitUntil(()->probe[0].await()).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=600,batch="b04_pressure_valve")
    public static void b04valve_noncolliding_sign_state_missing_entity_is_not_air(GameTestHelper h) {
        Fixture f=new Fixture(h);var owners=new ArrayList<BlockEntity>();
        for(String id:List.of(BRONZE,CATALOG)) {
            var owner=place(f,f.origin.offset(owners.size()*4,0,0),id);installValve(f.actor,owner,Direction.WEST,cover(2000));stop(f,owner);owners.add(owner);
        }
        var readiness=valveReady(owners);Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            var forced=new it.unimi.dsi.fastutil.longs.LongOpenHashSet(f.level.getForcedChunks());int[] step={0};
            probe[0]=new Probe(h,5,tick->{
                for(var owner:owners) {
                    var target=owner.getBlockPos().west();
                    if(step[0]==0)signal(f,owner,true); // Natural empty post establishes mask before target teardown.
                    if(step[0]==1) {
                        require(PressureValveCoverHosts.disconnected(owner,Direction.WEST),"ordinary source face already disconnected before missing-BE probe");
                        f.set(target.below(),Blocks.STONE.defaultBlockState());f.set(target,Blocks.OAK_SIGN.defaultBlockState());
                        require(f.level.getBlockEntity(target)!=null,"real registered sign entity exists before explicit lifecycle removal");
                        f.level.removeBlockEntity(target);
                        require(f.level.getBlockState(target).hasBlockEntity()&&f.level.getBlockState(target).getCollisionShape(f.level,target).isEmpty(),"loaded noncolliding BE blockstate remains");
                        seed(owner,gas("air",1),capacity(owner));signal(f,owner,true);
                    }
                    if(step[0]==4)f.set(target,Blocks.AIR.defaultBlockState());
                }
            },tick->{
                for(var owner:owners) {
                    var target=owner.getBlockPos().west();var chunk=f.level.getChunkSource().getChunkNow(target.getX()>>4,target.getZ()>>4);
                    require(chunk!=null&&!chunk.getBlockEntities().containsKey(target),"Valve never instantiates missing target BE during lookup");
                    require(stored(owner)==(step[0]>=1&&step[0]<4?capacity(owner):0),"missing sign entity denies exhaust; subsequent genuine air allows it");
                }
                require(forced.equals(f.level.getForcedChunks()),"lookup never adds persisted forced chunks");step[0]++;
            });
        }).thenWaitUntil(()->probe[0].await()).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=600,batch="b04_pressure_valve")
    public static void b04valve_neighbor_reverse_flow_stays_closed_until_last_cover_removed_and_paid_wrench(GameTestHelper h) {
        Fixture f=new Fixture(h);var owners=new ArrayList<BlockEntity>();var neighbors=new ArrayList<BlockEntity>();
        for(String id:List.of(BRONZE,CATALOG)) {
            var owner=place(f,f.origin.offset(owners.size()*8,0,0),id);installValve(f.actor,owner,Direction.WEST,cover(2000));stop(f,owner);owners.add(owner);
            f.set(owner.getBlockPos().west(),state(id.equals(BRONZE)?CATALOG:BRONZE));var neighbor=f.level.getBlockEntity(owner.getBlockPos().west());stop(f,neighbor);neighbors.add(neighbor);
        }
        var all=new ArrayList<BlockEntity>(owners);all.addAll(neighbors);var readiness=ready(all);Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            int[] step={0};probe[0]=new Probe(h,9,tick->{
                for(int i=0;i<owners.size();i++) {
                    var owner=owners.get(i);var neighbor=neighbors.get(i);
                    if(step[0]==0){seed(neighbor,new FluidStack(Fluids.WATER,1),31);signal(f,owner,true);}
                    if(step[0]==3) {
                        var wrench=tool("wrench");var before=wrench.copy();B04PressureValveLifecycleGameTests.click(f,owner,Direction.WEST,wrench);
                        require(ItemStack.matches(before,f.actor.getMainHandItem())&&PressureValveCoverHosts.disconnected(owner,Direction.WEST),"installed Valve cannot reconnect adjacent fluid pipe or charge tool");
                        var crowbar=tool("crowbar");before=crowbar.copy();B04PressureValveLifecycleGameTests.click(f,owner,Direction.WEST,crowbar);assertWork(before,f.actor.getMainHandItem(),"crowbar",10000);
                        require(PressureValveCoverHosts.disconnected(owner,Direction.WEST),"historical bit blocks neighbor even after real removal");
                    }
                    if(step[0]==6) {
                        var wrench=tool("wrench");var before=wrench.copy();B04PressureValveLifecycleGameTests.click(f,owner,Direction.WEST,wrench);assertWork(before,f.actor.getMainHandItem(),"wrench",10000);
                        require(!PressureValveCoverHosts.disconnected(owner,Direction.WEST),"paid historical reconnect succeeds with cover absent");
                    }
                }
            },tick->{
                for(int i=0;i<owners.size();i++) {
                    long source=stored(neighbors.get(i)),target=stored(owners.get(i));require(source+target==31,"native neighboring pipes conserve exact reverse-flow inventory");
                    if(step[0]<6)require(source==31&&target==0,"covered/disconnected receiver blocks neighbor-originated ordinary flow");
                    if(step[0]==8)require(target>0&&source<31,"legal reconnection re-enables actual neighbor-originated routing");
                }
                step[0]++;
            });
        }).thenWaitUntil(()->probe[0].await()).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=500,batch="b04_pressure_valve")
    public static void b04valve_liquid_requires_tank_gas_requires_no_collision(GameTestHelper h) {
        Fixture f=new Fixture(h);var liquid=place(f,f.origin,CATALOG);var gaseous=place(f,f.origin.east(4),BRONZE);
        for(var owner:List.of(liquid,gaseous)){installValve(f.actor,owner,Direction.WEST,cover(2000));stop(f,owner);}
        var readiness=ready(List.of(liquid,gaseous));Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            int[] step={0};probe[0]=new Probe(h,5,tick->{
                if(step[0]==0){seed(liquid,new FluidStack(Fluids.WATER,1),capacity(liquid));seed(gaseous,gas("air",1),capacity(gaseous));
                    f.set(gaseous.getBlockPos().west(),Blocks.STONE.defaultBlockState());signal(f,liquid,true);signal(f,gaseous,true);}
                if(step[0]==3){f.set(gaseous.getBlockPos().west(),Blocks.AIR.defaultBlockState());f.set(liquid.getBlockPos().west(),state(B04PumpCoverAcquisitionGameTests.DRUM));}
            },tick->{
                if(step[0]<3)require(stored(liquid)==capacity(liquid)&&stored(gaseous)==capacity(gaseous),"liquid/solid gates conserve actual fluid");
                else {
                    require(stored(gaseous)==0,"collision-free full gas exhausts");
                    var target=f.level.getBlockEntity(liquid.getBlockPos().west());
                    require(target instanceof org.gt6modern.neoforge.machine.CatalogFluidStorageBlockEntity,
                        "real registered32067 destination");
                    // Public FluidStack amounts are int-clamped; inspect the saved long owner.
                    long delivered=target.saveWithoutMetadata(f.level.registryAccess())
                        .getCompound("gt6modern_fluid_storage").getLong("amount_mb");
                    require(capacity(liquid)==24_000_000_000L && delivered==10_000_000_000L
                        && stored(liquid)==14_000_000_000L && stored(liquid)+delivered==capacity(liquid),
                        "24B source fills real10B drum, retaining14B exactly, including next non-full tick");
                }
                step[0]++;
            });
        }).thenWaitUntil(()->probe[0].await()).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=500,batch="b04_pressure_valve")
    public static void b04valve_disconnected_owned_source_exact_components_and_session_rollback(GameTestHelper h) {
        Fixture f=new Fixture(h);var owner=place(f,f.origin,CATALOG);installValve(f.actor,owner,Direction.WEST,cover(2000));stop(f,owner);
        var readiness=valveReady(List.of(owner));Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            probe[0]=new Probe(h,1,tick->{seed(owner,gas("air",1),17);signal(f,owner,true);},tick->require(PressureValveCoverHosts.disconnected(owner,Direction.WEST),"natural post disconnect"));
        }).thenWaitUntil(()->probe[0].await()).thenExecute(()->{
            // Drain/reseed here is an explicit fixture operation; production ticks are not called by tests.
            tank(owner).drain(Integer.MAX_VALUE,IFluidHandler.FluidAction.EXECUTE);
            var fluid=gas("air",31);fluid.set(DataComponents.CUSTOM_NAME,Component.literal("valve owned identity"));
            var data=new CompoundTag();data.putString("origin","native fixture");fluid.set(DataComponents.CUSTOM_DATA,CustomData.of(data));seed(owner,fluid,31);
            var cached=B04PumpCoverAcquisitionGameTests.fluid(f.level,f.origin,Direction.WEST);
            require(cached.fill(fluid,IFluidHandler.FluidAction.EXECUTE)==0&&cached.drain(fluid,IFluidHandler.FluidAction.EXECUTE).isEmpty(),"covered public face remains disconnected");
            var before=owner.saveWithoutMetadata(f.level.registryAccess());
            try(var source=PressureValveCoverHosts.source(owner,Direction.WEST)) {
                require(source!=null,"owned source bypasses only its own public cover policy");
                var taken=source.drain(fluid.copyWithAmount(13),IFluidHandler.FluidAction.EXECUTE);
                require(taken.getAmount()==13&&FluidStack.isSameFluidSameComponents(taken,fluid),"identity-bound actual debit");source.restoreExactly(taken);
            }
            require(before.equals(owner.saveWithoutMetadata(f.level.registryAccess())),"same session restores exact component/flow/thermal/origin payload");
        }).thenSucceed();
    }

    @GameTest(template="transportconnectiongametests.pressurevalve",timeoutTicks=600,batch="b04_pressure_valve")
    public static void b04valve_actual_gas_temperature_damage_and_real_protection(GameTestHelper h) {
        Fixture f=new Fixture(h);var owner=place(f,f.origin,BRONZE);installValve(f.actor,owner,Direction.WEST,cover(2000));stop(f,owner);
        var readiness=valveReady(List.of(owner));Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            var gasCandidate=Gt6Fluids.catalog().entries().stream().filter(e->e.phase()==FluidPhase.GAS&&e.temperatureKelvin()>320&&e.temperatureKelvin()<600)
                .filter(e->tank(owner).fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(e.id().toString())),1),IFluidHandler.FluidAction.SIMULATE)==1).findFirst();
            var entry = org.gt6modern.neoforge.gametest.GameTestAssertions.present(gasCandidate, "a gas fluid the tank accepts");
            var identity=new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(entry.id().toString())),1);
            var exposed=cow(h,f,f.origin,0);var protectedCow=cow(h,f,f.origin,.8);var outside=cow(h,f,f.origin,5);
            protectedCow.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,200));
            var hazmat=cow(h,f,f.origin,-.8);String[] parts={"head","chest","legs","boots"};EquipmentSlot[] slots={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
            for(int i=0;i<parts.length;i++)hazmat.setItemSlot(slots[i],item("gt6modern:standalone_armor_hazmat_heat_"+parts[i]));
            float expected=org.gt6modern.core.attachment.PressureValveCoverProfile.all().getFirst().thermalDamage(entry.temperatureKelvin());
            var blaze=EntityType.BLAZE.create(f.level);require(blaze!=null,"real exact Blaze");blaze.setNoAi(true);blaze.setNoGravity(true);
            blaze.setPos(f.origin.getX()+.5,f.origin.getY()+1,f.origin.getZ()+1.5);require(f.level.addFreshEntity(blaze),"real Blaze entity");cleanup(h,blaze::discard);
            float blazeInitial=blaze.getHealth();float initial=exposed.getHealth();
            probe[0]=new Probe(h,1,tick->{seed(owner,identity,capacity(owner));signal(f,owner,true);},tick->{
                require(stored(owner)==0,"genuine hot gas exhausted");require(Math.abs(exposed.getHealth()-(initial-expected))<.001,"fluid temperature drives source multiplier2 cap10, not ambient wall temperature");
                require(protectedCow.getHealth()==initial&&hazmat.getHealth()==initial&&outside.getHealth()==initial&&blaze.getHealth()==blazeInitial,"actual fire resistance/full heat hazmat and outside source box");
            });
        }).thenWaitUntil(()->probe[0].await()).thenSucceed();
    }
    public static void b04valve_actual_cold_gas_full_frost_hazmat_and_temperature_magnitude(GameTestHelper h) {
        Fixture f=new Fixture(h);var owner=place(f,f.origin,BRONZE);installValve(f.actor,owner,Direction.WEST,cover(2000));stop(f,owner);
        // Fail before creating a sequence; a failed thenExecute can continue to its next event.
        var candidate=Gt6Fluids.catalog().entries().stream().filter(e->e.phase()==FluidPhase.GAS&&e.temperatureKelvin()<260)
            .filter(e->tank(owner).fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(e.id().toString())),1),IFluidHandler.FluidAction.SIMULATE)==1)
            .min(java.util.Comparator.comparingLong(org.gt6modern.core.fluid.FluidCatalogEntry::temperatureKelvin));
        require(candidate.isPresent(), "native cold-exhaust prerequisite unavailable: registered GAS below260K accepted by real host; current catalog must supply this without fabrication");
        var entry=candidate.orElseThrow();
        var readiness=ready(List.of(owner));Probe[] probe=new Probe[1];
        h.startSequence().thenWaitUntil(readiness::visible).thenExecute(readiness::drainEntityIo).thenWaitUntil(readiness::ticked).thenExecute(()->{
            var identity=new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(entry.id().toString())),1);
            var exposed=cow(h,f,f.origin,0);var hazmat=cow(h,f,f.origin,.8);
            String[] parts={"head","chest","legs","boots"};EquipmentSlot[] slots={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
            for(int i=0;i<parts.length;i++)hazmat.setItemSlot(slots[i],item("gt6modern:standalone_armor_hazmat_frost_"+parts[i]));
            float initial=exposed.getHealth();float expected=org.gt6modern.core.attachment.PressureValveCoverProfile.all().getFirst().thermalDamage(entry.temperatureKelvin());
            require(expected>0&&expected<=10,"source cold threshold/multiplier/cap");
            probe[0]=new Probe(h,1,tick->{seed(owner,identity,capacity(owner));signal(f,owner,true);},tick->{
                require(stored(owner)==0&&Math.abs(exposed.getHealth()-(initial-expected))<.001,"actual cold gas drives frost damage and exhaust");
                require(hazmat.getHealth()==initial,"real full frost equipment protects");
            });
        }).thenWaitUntil(()->probe[0].await()).thenSucceed();
    }
    static Cow cow(GameTestHelper h,Fixture f,BlockPos p,double x) {
        var cow=EntityType.COW.create(f.level);require(cow!=null,"real living entity");cow.setNoAi(true);cow.setNoGravity(true);
        cow.setPos(p.getX()+.5+x,p.getY()+1,p.getZ()+.5);require(f.level.addFreshEntity(cow),"entity enters real level");cleanup(h,cow::discard);return cow;
    }

    /** Required execution-profile cases; original bodies and identities stay unchanged. */
    @net.minecraft.gametest.framework.GameTestGenerator
    public static java.util.Collection<net.minecraft.gametest.framework.TestFunction> requiredProfileTests() {
        if (!org.gt6modern.neoforge.gametest.RequiredGameTestProfiles.enabled("b12-cold")) return java.util.List.of();
        return java.util.List.of(
            new net.minecraft.gametest.framework.TestFunction("b04_pressure_valve",
                "b04valve_actual_cold_gas_full_frost_hazmat_and_temperature_magnitude", "gt6modern:" + TEMPLATE,
                net.minecraft.world.level.block.Rotation.NONE, 600, 0L, true, false, 1, 1, false,
                B04PressureValveWorldGameTests::b04valve_actual_cold_gas_full_frost_hazmat_and_temperature_magnitude));
    }
}
