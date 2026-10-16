// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04PumpCoverAcquisitionGameTests.amount;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.attachments;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.tank;
import static org.gt6modern.neoforge.attachment.B04VentCoverWorldGameTests.ticks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentId;

/** Authored, NOT_RUN. Real finite pipes, native Pre/BE/Post and real block callbacks.
 * Fixture placement is not natural acquisition. No optional fluid provider is invented. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04DrainCoverWorldGameTests {
    static final String BRONZE = "gt6modern:bronze_fluid_pipe";
    static final String CATALOG = B04PumpCoverAcquisitionGameTests.PIPE;
    private B04DrainCoverWorldGameTests() { }

    static void click(ServerPlayer actor, BlockPos pos, Direction face) {
        actor.gameMode.useItemOn(actor, actor.level(), actor.getMainHandItem(), InteractionHand.MAIN_HAND,
            B04PressureValveWorldGameTests.shapeHit(actor, pos, face)); actor.closeContainer();
    }
    static void installDrain(ServerPlayer actor, BlockEntity owner, Direction side, ItemStack stack) {
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0,0,1.5)); actor.setShiftKeyDown(false);
        int before=stack.getCount(); actor.setItemInHand(InteractionHand.MAIN_HAND,stack); click(actor,owner.getBlockPos(),side);
        require(actor.getMainHandItem().getCount()==before-1 && attachments(owner).attachment(AttachmentDirections.attachmentSide(side)).orElseThrow().id()
            .equals(AttachmentId.gt6Modern("cover_drain")), "paid exact1020 through current selection shape");
    }
    static void installStop(ServerPlayer actor, BlockEntity owner, Direction side) {
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0,0,1.5)); actor.setItemInHand(InteractionHand.MAIN_HAND,cover(1025));
        click(actor,owner.getBlockPos(),side); require(actor.getMainHandItem().isEmpty(),"paid actual1025 controller");
        signal((ServerLevel)owner.getLevel(),owner,side,false);
    }
    static void signal(ServerLevel level, BlockEntity owner, Direction side, boolean on) {
        level.setBlockAndUpdate(owner.getBlockPos().relative(side),(on?Blocks.REDSTONE_BLOCK:Blocks.AIR).defaultBlockState());
    }
    static FluidStack fluid(String path,int amount) {
        return path.equals("water")?new FluidStack(Fluids.WATER,amount):path.equals("lava")?new FluidStack(Fluids.LAVA,amount)
            :B04VentCoverWorldGameTests.gas(path,amount);
    }
    static void identity(BlockEntity owner,String path) {
        var expected=fluid(path,1);boolean found=false;
        for(int i=0;i<tank(owner).getTanks();i++) if(!tank(owner).getFluidInTank(i).isEmpty()) {
            found=true;require(FluidStack.isSameFluidSameComponents(expected,tank(owner).getFluidInTank(i)),"exact real fluid "+path);
        }
        require(found,"actual fluid present "+path);
    }
    static void basin(F f,BlockPos source) {
        for(Direction side:Direction.values()) if(side!=Direction.UP && !(f.level.getBlockEntity(source.relative(side)) instanceof SideAttachmentHost))
            f.set(source.relative(side),Blocks.STONE.defaultBlockState());
    }

    @GameTest(template=TEMPLATE,timeoutTicks=600,batch="b04_drain")
    public static void b04drain_known_water_lava_full_only_and_bronze_short_preserves_source(GameTestHelper h) {
        F f=new F(h,0);weather(h,f.level,false);var owners=new ArrayList<BlockEntity>();var sources=new ArrayList<BlockPos>();
        for(int i=0;i<4;i++) {
            var o=f.place(f.origin.offset(i*5,0,0),i<2?CATALOG:i==2?BRONZE:"gt6modern:transport/fluid_pipe/26103");owners.add(o);var s=o.getBlockPos().east();sources.add(s);
            basin(f,s);installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);
        }
        var r=new Readiness(owners);Probe[] p=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            boolean[] started={false};p[0]=new Probe(h,25,t->{
                if(!started[0])for(int i=0;i<4;i++) {
                    var handler=tank(owners.get(i));String path=i%2==0?"water":"lava";
                    if(i==3)require(handler.fill(fluid(path,300),IFluidHandler.FluidAction.EXECUTE)==300,"lava-compatible1200 host seeded300 to leave900");
                    var s=sources.get(i);f.set(s,(i%2==0?Blocks.WATER:Blocks.LAVA).defaultBlockState());
                    int actual=handler.fill(fluid(path,1000),IFluidHandler.FluidAction.SIMULATE),expected=i<2?1000:900;
                    com.mojang.logging.LogUtils.getLogger().info("B04_DRAIN_CAPACITY i={} fluid={} host={} capacity={} stored={} simulated={} expected={}",i,path,owners.get(i).getBlockState(),handler.getTankCapacity(0),amount(handler),actual,expected);
                    require(actual==expected,"actual full versus short finite capacity i="+i+" fluid="+path+" actual="+actual+" expected="+expected);
                    signal(f.level,owners.get(i),Direction.UP,true);
                }
                started[0]=true;
            },t->{for(int i=0;i<4;i++) {
                require(amount(tank(owners.get(i)))==(i<2?1000:i==3?300:0),"source1000 never partially credited i="+i+" actual="+amount(tank(owners.get(i))));
                require(i<2?f.level.isEmptyBlock(sources.get(i)):f.level.getFluidState(sources.get(i)).isSource(),"only full credit deletes original source i="+i+" pos="+sources.get(i)+" actual="+f.level.getBlockState(sources.get(i))+" fluid="+f.level.getFluidState(sources.get(i)));
                if(i<2||i==3)identity(owners.get(i),i%2==0?"water":"lava");
            }});
        }).thenWaitUntil(()->p[0].await()).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=600,batch="b04_drain")
    public static void b04drain_unknown_callback_and_second_pipe_refuse_real_source_unchanged(GameTestHelper h) {
        F f=new F(h,1);weather(h,f.level,false);var owners=List.of(f.place(f.origin,CATALOG),f.place(f.origin.east(6),CATALOG));
        for(var o:owners){basin(f,o.getBlockPos().east());installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);}
        var r=new Readiness(owners);Probe[] p=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            p[0]=new Probe(h,1,t->{
                for(int i=0;i<owners.size();i++) {
                    var o=owners.get(i);var source=o.getBlockPos().east();
                    f.set(source.north(),i==0?Blocks.OAK_FENCE.defaultBlockState():state(BRONZE));
                    f.set(source,Blocks.WATER.defaultBlockState());signal(f.level,o,Direction.UP,true);
                    require(tank(o).fill(fluid("water",1000),IFluidHandler.FluidAction.SIMULATE)==1000,"real tank has full source capacity before bounded notification refusal");
                }
            },t->{for(int i=0;i<owners.size();i++) {
                var o=owners.get(i);var source=o.getBlockPos().east();require(amount(tank(o))==0&&f.level.getBlockState(source).equals(Blocks.WATER.defaultBlockState()),"unknown callback or second propagation pipe preserves original source and zero balance");
                require(i==0?f.level.getBlockState(source.north()).is(Blocks.OAK_FENCE):f.level.getBlockEntity(source.north()) instanceof org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity,"real refusing neighbor stays present; never substituted with AIR");
            }});
        }).thenWaitUntil(()->p[0].await()).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=600,batch="b04_drain")
    public static void b04drain_real_source_removal_updates_lily_shape_and_drops_once(GameTestHelper h) {
        F f=new F(h,2);weather(h,f.level,false);var o=f.place(f.origin,CATALOG);var source=f.origin.east();basin(f,source);
        // Exact runtime BLOCK_DESTROY dispatcher envelope, not a guessed fixed ticket radius.
        // F deduplicates these tickets and removes every one in its ordinary symmetric cleanup.
        for(var c:blockDestroyChunks(source.above()))f.hold(new BlockPos(c.getMinBlockX(),source.getY(),c.getMinBlockZ()));
        installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);
        var area=new net.minecraft.world.phys.AABB(source).inflate(2);
        cleanup(h,()->f.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area).forEach(net.minecraft.world.entity.item.ItemEntity::discard));
        var r=new Readiness(List.of(o));Probe[] p=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            p[0]=new Probe(h,1,t->{
                f.set(source,Blocks.WATER.defaultBlockState());f.set(source.above(),Blocks.LILY_PAD.defaultBlockState());
                require(f.level.getBlockState(source.above()).is(Blocks.LILY_PAD)&&f.level.getBlockState(source.above()).canSurvive(f.level,source.above()),"real initially supported lily above original source");
                assertEmptyBlockDestroyRegistries(f.level,source.above());
                require(DrainCoverRuntime.lilyEventQuiescent(f.level,source.above()),"normal real no-listener event envelope is eligible");
                signal(f.level,o,Direction.UP,true);
            },t->{
                require(amount(tank(o))==1000&&f.level.isEmptyBlock(source),"full owned1000 commits original source removal");
                require(f.level.isEmptyBlock(source.above()),"native shape update removes unsupported lily instead of leaving it floating");
                int dropped=f.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area).stream()
                    .filter(e->e.getItem().is(net.minecraft.world.item.Items.LILY_PAD)).mapToInt(e->e.getItem().getCount()).sum();
                require(dropped==1,"real source shape notification drops exactly one lily item");
            });
        }).thenWaitUntil(()->p[0].await()).thenSucceed();
    }

    // Six spaced owners extend beyond the 12-block template column pitch; isolate their live fixture.
    @GameTest(template=TEMPLATE,timeoutTicks=600,batch="b04_drain_six_faces")
    public static void b04drain_six_real_faces_heavy_vanilla_source_rejects_bottom(GameTestHelper h) {
        F f=new F(h,3);weather(h,f.level,false);var owners=new ArrayList<BlockEntity>();
        for(Direction side:Direction.values()) {
            var o=f.place(f.origin.offset(side.ordinal()*5,0,0),CATALOG);owners.add(o);
            installDrain(f.actor,o,side,cover(1020));installStop(f.actor,o,side==Direction.UP?Direction.NORTH:Direction.UP);
            basin(f,o.getBlockPos().relative(side));
        }
        var r=new Readiness(owners);Probe[] p=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            boolean[] start={false};p[0]=new Probe(h,21,t->{if(!start[0]) {
                for(Direction side:Direction.values()) {var o=owners.get(side.ordinal());f.set(o.getBlockPos().relative(side),Blocks.WATER.defaultBlockState());signal(f.level,o,side==Direction.UP?Direction.NORTH:Direction.UP,true);}
                start[0]=true;
            }},t->{for(Direction side:Direction.values()) {
                var o=owners.get(side.ordinal());require(amount(tank(o))==(side==Direction.DOWN?0:1000),"actual six-face heavy-fluid gravity "+side);
                require(side==Direction.DOWN?f.level.getFluidState(o.getBlockPos().below()).isSource():f.level.isEmptyBlock(o.getBlockPos().relative(side)),"world source and receipt agree "+side);
            }});
        }).thenWaitUntil(()->p[0].await()).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=600,batch="b04_drain")
    public static void b04drain_flowing_waterlogged_and_wrong_fluid_are_unchanged(GameTestHelper h) {
        F f=new F(h,4);weather(h,f.level,false);var owners=new ArrayList<BlockEntity>();var snapshots=new ArrayList<CompoundTag>();
        for(int i=0;i<3;i++) {
            var o=f.place(f.origin.offset(i*5,0,0),CATALOG);owners.add(o);basin(f,o.getBlockPos().east());
            installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);
        }
        var r=new Readiness(owners);Probe[] p=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            int[] count={0};p[0]=new Probe(h,21,t->{
                // Reset flowing water before its native fluid tick. The observed source is genuinely flowing, never a fake handler.
                f.set(owners.get(0).getBlockPos().east(),Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL,1));
                if(count[0]==0) {
                    f.set(owners.get(1).getBlockPos().east(),Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED,true));
                    container(f.level,owners.get(1).getBlockPos().east()).setItem(0,item("minecraft:diamond"));
                    snapshots.add(f.level.getBlockEntity(owners.get(1).getBlockPos().east()).saveWithoutMetadata(f.level.registryAccess()));
                    require(tank(owners.get(2)).fill(fluid("lava",100),IFluidHandler.FluidAction.EXECUTE)==100,"explicit incompatible-fluid fixture");
                    f.set(owners.get(2).getBlockPos().east(),Blocks.WATER.defaultBlockState());
                    for(var o:owners)signal(f.level,o,Direction.UP,true);
                }
            },t->{
                require(amount(tank(owners.get(0)))==0 && amount(tank(owners.get(1)))==0 && amount(tank(owners.get(2)))==100,"flowing/waterlogged/refused sources cannot credit");
                var chest=f.level.getBlockEntity(owners.get(1).getBlockPos().east());require(chest!=null&&chest.saveWithoutMetadata(f.level.registryAccess()).equals(snapshots.getFirst()),"waterlogged source inventory and components unchanged");
                require(f.level.getFluidState(owners.get(2).getBlockPos().east()).isSource(),"refused source retained");count[0]++;
            });
        }).thenWaitUntil(()->p[0].await()).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=600,batch="b04_drain")
    public static void b04drain_surface_waters_partial16000_never_remove_original_blocks(GameTestHelper h) {
        F f=new F(h,5);weather(h,f.level,false);var owners=new ArrayList<BlockEntity>();var paths=List.of("riverwater","sea_water","water_dirty");
        for(int i=0;i<3;i++) {
            var o=f.place(f.origin.offset(i*5,0,0),BRONZE);owners.add(o);installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);
        }
        var r=new Readiness(owners);Probe[] p=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            boolean[] start={false};p[0]=new Probe(h,41,t->{
                if(!start[0])for(int i=0;i<3;i++) {
                    f.set(owners.get(i).getBlockPos().east(),state("gt6modern:"+paths.get(i)));signal(f.level,owners.get(i),Direction.UP,true);
                }
                start[0]=true;
            },t->{for(int i=0;i<3;i++) {
                var o=owners.get(i);require(amount(tank(o))==900,"real finite partial900 of special16000, never unlimited");identity(o,i==0?"water":paths.get(i));
                require(f.level.getBlockState(o.getBlockPos().east()).equals(state("gt6modern:"+paths.get(i))),"special original source not removed i="+i+" pos="+o.getBlockPos().east()+" expected="+state("gt6modern:"+paths.get(i))+" actual="+f.level.getBlockState(o.getBlockPos().east()));
            }});
        }).thenWaitUntil(()->p[0].await()).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=700,batch="b04_drain")
    public static void b04drain_real_neighbor_pending_is_next_pre_and_controller_stop_precedes_work(GameTestHelper h) {
        F f=new F(h,6);weather(h,f.level,false);var o=f.place(f.origin,CATALOG);basin(f,f.origin.east());installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);
        var r=new Readiness(List.of(o));Probe[] p=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            int[] step={0};boolean[] placed={false};p[0]=new Probe(h,45,t->{
                if(step[0]==0)f.set(f.origin.east(),Blocks.WATER.defaultBlockState());
                if(step[0]>=3&&!placed[0]&&t%20!=5) {
                    require(amount(tank(o))==0&&f.level.getFluidState(f.origin.east()).isSource(),"stopped update cannot collect");
                    signal(f.level,o,Direction.UP,true);
                    require(amount(tank(o))==0&&f.level.getFluidState(f.origin.east()).isSource(),"real neighbor callback queues; no reentrant source deletion");placed[0]=true;
                }
            },t->{
                require(amount(tank(o))==(placed[0]?1000:0),"pending callback consumed on next natural pre independently of20/5");
                if(placed[0])require(!attachments(o).hostState().stopped(),"controller refreshed before Drain");step[0]++;
            });
        }).thenWaitUntil(()->p[0].await()).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=700,batch="b04_drain")
    public static void b04drain_natural_world20_5_after_pending_drained_uses_global_clock(GameTestHelper h) {
        F f=new F(h,7);weather(h,f.level,false);var o=f.place(f.origin,CATALOG);basin(f,f.origin.east());
        installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);
        var r=new Readiness(List.of(o));Probe[] p=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            // A real incompatible full channel lets the pending source notification be consumed without deleting it.
            require(tank(o).fill(fluid("lava",1),IFluidHandler.FluidAction.EXECUTE)==1,"explicit refusal fixture");
            f.set(f.origin.east(),Blocks.WATER.defaultBlockState());
            p[0]=new Probe(h,3,t->signal(f.level,o,Direction.UP,true),t->require(amount(tank(o))==1&&f.level.getFluidState(f.origin.east()).isSource(),"pending source refused intact"));
        }).thenWaitUntil(()->p[0].await()).thenExecute(()->{
            boolean[] drained={false};long[] expected={0};
            p[0]=new Probe(h,21,t->{
                if(!drained[0]){require(tank(o).drain(1,IFluidHandler.FluidAction.EXECUTE).getAmount()==1,"remove actual fixture obstruction");drained[0]=true;}
                if(t%20==5)expected[0]=1000;
            },t->{
                require(amount(tank(o))==expected[0],"no pending update remains: only signed global20/5 collects");
                require(expected[0]==0?f.level.getFluidState(f.origin.east()).isSource():f.level.isEmptyBlock(f.origin.east()),"source deletion and exact1000 receipt occur together");
            });
        }).thenWaitUntil(()->p[0].await()).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=700,batch="b04_drain")
    public static void b04drain_river_mapping_is_not_two_neighbor_renewability(GameTestHelper h) {
        F f=new F(h,h.getLevel(),new BlockPos(998008,h.getLevel().getSeaLevel()-5,998008));
        var river=f.place(f.origin,BRONZE);
        var biome=f.level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.RIVER);
        var chunk=f.level.getChunkAt(f.origin);Map<BlockPos,Holder<Biome>> old=new LinkedHashMap<>();
        chunk.fillBiomesFromNoise((x,y,z,s)->{old.put(new BlockPos(x,y,z),chunk.getNoiseBiome(x,y,z));return biome;},f.level.getChunkSource().randomState().sampler());
        cleanup(h,()->chunk.fillBiomesFromNoise((x,y,z,s)->old.get(new BlockPos(x,y,z)),f.level.getChunkSource().randomState().sampler()));
        // Ordinary source is above the explicit mapped river height interval, despite two neighboring sources.
        var plain=f.place(f.origin.east(8).above(20),BRONZE);
        for(var o:List.of(river,plain)){basin(f,o.getBlockPos().east());installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);}
        var r=new Readiness(List.of(river,plain));Probe[] p=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            boolean[] start={false};p[0]=new Probe(h,21,t->{if(!start[0]) {
                for(var o:List.of(river,plain)){f.set(o.getBlockPos().east(),Blocks.WATER.defaultBlockState());signal(f.level,o,Direction.UP,true);}
                f.set(plain.getBlockPos().east().north(),Blocks.WATER.defaultBlockState());f.set(plain.getBlockPos().east().south(),Blocks.WATER.defaultBlockState());start[0]=true;
            }},t->{
                require(amount(tank(river))==900&&f.level.getFluidState(river.getBlockPos().east()).isSource(),"mapped real river16000 allows partial without source removal");
                require(amount(tank(plain))==0&&f.level.getFluidState(plain.getBlockPos().east()).isSource(),"two-neighbor renewable source is still ordinary1000 and rejects short900");
            });
        }).thenWaitUntil(()->p[0].await()).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=800,batch="b04_drain_rain")
    public static void b04drain_real_rain_global100_10_exposure_support_and_stop(GameTestHelper h) {
        F f=new F(h,h.getLevel(),new BlockPos(998408,h.getLevel().getMaxBuildHeight()-12,998408));
        weather(h,f.level,true);var owners=new ArrayList<BlockEntity>();
        for(int i=0;i<4;i++) {
            var o=f.place(f.origin.offset(i*5,0,0),i==0?CATALOG:BRONZE);owners.add(o);installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);
            if(i!=2)f.set(o.getBlockPos().east().below(),Blocks.STONE.defaultBlockState());
            if(i==1)f.set(o.getBlockPos().east().above(2),Blocks.STONE.defaultBlockState());
        }
        // Real registry biome fixture, restored exactly per quart cell; no climate/provider mock.
        var plains=f.level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        for(var cp:f.chunks.values()) {
            var c=f.level.getChunk(cp.x,cp.z);Map<BlockPos,Holder<Biome>> original=new LinkedHashMap<>();
            c.fillBiomesFromNoise((x,y,z,sampler)->{original.put(new BlockPos(x,y,z),c.getNoiseBiome(x,y,z));return plains;},f.level.getChunkSource().randomState().sampler());
            cleanup(h,()->c.fillBiomesFromNoise((x,y,z,sampler)->original.get(new BlockPos(x,y,z)),f.level.getChunkSource().randomState().sampler()));
        }
        require(f.level.getBiome(f.origin).value().getModifiedClimateSettings().downfall()>0&&f.level.getBiome(f.origin).value().getBaseTemperature()>=.2F,"real warm wet biome prerequisite");
        var r=new Readiness(owners);Probe[] p=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            boolean[] opened={false};long[] expected={0};int[] observed={0};p[0]=new Probe(h,201,t->{
                if(observed[0]==100){((net.minecraft.world.level.storage.ServerLevelData)f.level.getLevelData()).setThundering(true);f.level.setThunderLevel(1);}
                if(!opened[0])for(int i=0;i<3;i++)signal(f.level,owners.get(i),Direction.UP,true);
                opened[0]=true;if(t%100==10)expected[0]+=(long)Math.max(1,f.level.getBiome(f.origin).value().getModifiedClimateSettings().downfall()*10000)*(observed[0]>=100?2:1);
            },t->{
                require(amount(tank(owners.get(0)))==expected[0],"literal signed global100/10 natural rain, never local age");
                for(int i=1;i<4;i++)require(amount(tank(owners.get(i)))==0,"roof/no-support/controller stop suppresses actual rain "+i);observed[0]++;
            });
        }).thenWaitUntil(()->p[0].await()).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=700,batch="b04_drain_rain_altitude")
    public static void b04drain_host_base_climate_collects_rain_above_front_snow_line(GameTestHelper h) {
        F f=new F(h,h.getLevel(),new BlockPos(998808,h.getLevel().getMaxBuildHeight()-12,998808));weather(h,f.level,true);
        var o=f.place(f.origin,CATALOG);installDrain(f.actor,o,Direction.EAST,cover(1020));installStop(f.actor,o,Direction.UP);f.set(f.origin.east().below(),Blocks.STONE.defaultBlockState());
        var taiga=f.level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.TAIGA);
        for(var cp:f.chunks.values()) {
            var c=f.level.getChunk(cp.x,cp.z);Map<BlockPos,Holder<Biome>> original=new LinkedHashMap<>();
            c.fillBiomesFromNoise((x,y,z,sampler)->{original.put(new BlockPos(x,y,z),c.getNoiseBiome(x,y,z));return taiga;},f.level.getChunkSource().randomState().sampler());
            cleanup(h,()->c.fillBiomesFromNoise((x,y,z,sampler)->original.get(new BlockPos(x,y,z)),f.level.getChunkSource().randomState().sampler()));
        }
        require(taiga.value().getBaseTemperature()>=.2F&&taiga.value().getModifiedClimateSettings().downfall()>0,"source host base climate qualifies");
        var r=new Readiness(List.of(o));Probe[] p=new Probe[1];
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            boolean[] start={false};long[] expected={0};p[0]=new Probe(h,101,t->{
                if(!start[0]){signal(f.level,o,Direction.UP,true);start[0]=true;}
                require(f.level.isRaining()&&!f.level.isRainingAt(f.origin.east())&&f.level.canSeeSky(f.origin.east())
                    &&f.level.getBiome(f.origin.east()).value().getPrecipitationAt(f.origin.east())==Biome.Precipitation.SNOW,"real high-altitude front is SNOW despite global rain and open sky");
                if(t%100==10)expected[0]+=(long)Math.max(1,taiga.value().getModifiedClimateSettings().downfall()*10000);
            },t->require(amount(tank(o))==expected[0],"source host base climate and loaded sky column collect at100/10 despite modern front snow"));
        }).thenWaitUntil(()->p[0].await()).thenExecute(()->require(amount(tank(o))>0,"nonvacuous real rain receipt above snow line")).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=700,batch="b04_drain")
    public static void b04drain_exact_squid_slime_magma_natural_top_step_on_global20_5(GameTestHelper h) {
        F f=new F(h,8);weather(h,f.level,false);var owners=new ArrayList<BlockEntity>();var mobs=new ArrayList<Mob>();
        require(f.level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL,"native mob fixture requires non-PEACEFUL runner difficulty; Slime/MagmaCube naturally despawn in PEACEFUL");
        var kinds=List.of(EntityType.SQUID,EntityType.SLIME,EntityType.MAGMA_CUBE);var paths=List.of("squidink","slime","blaze");
        for(int i=0;i<3;i++) {
            var o=f.place(f.origin.offset(i*5,0,0),CATALOG);owners.add(o);installDrain(f.actor,o,Direction.UP,cover(1020));installStop(f.actor,o,Direction.NORTH);
            var e=kinds.get(i).create(f.level);require(e instanceof Mob,"exact native mob");var mob=(Mob)e;
            // No autonomous goals, but retain native travel/physics: NoAI suppresses
            // LivingEntity.travel through Mob.isEffectiveAi for Slime/MagmaCube.
            mob.goalSelector.removeAllGoals(goal->true);mob.targetSelector.removeAllGoals(goal->true);
            mob.setPersistenceRequired();
            if(mob instanceof Slime slime)slime.setSize(1,true);mobs.add(mob);cleanup(h,mob::discard);
        }
        var r=new Readiness(owners);Probe[] p=new Probe[1];int[] yields={0,0,0};
        h.startSequence().thenWaitUntil(r::visible).thenExecute(r::drainEntityIo).thenWaitUntil(r::ticked).thenExecute(()->{
            boolean[] start={false};long[] previous={0,0,0};p[0]=new Probe(h,61,t->{
                for(int i=0;i<3;i++) {
                    var o=owners.get(i);var e=mobs.get(i);var pos=o.getBlockPos();
                    double top=o.getBlockState().getCollisionShape(f.level,pos).max(Direction.Axis.Y);
                    e.setPos(pos.getX()+.5,pos.getY()+top+.001,pos.getZ()+.5);e.setDeltaMovement(.01,-.08,0);
                    if(!start[0]){require(f.level.addFreshEntity(e),"real mob enters level");signal(f.level,o,Direction.NORTH,true);}
                }
                start[0]=true;
            },t->{for(int i=0;i<3;i++) {
                require(mobs.get(i).isAlive()&&!mobs.get(i).isRemoved(),"native mob remains alive i="+i+" type="+kinds.get(i)+" tick="+t);
                long now=amount(tank(owners.get(i)));long delta=now-previous[i];
                require(delta==0||(t%20==5&&delta==1),"only natural native stepOn at signed20/5 yields exact1, no manual walkOver i="+i+" type="+kinds.get(i)+" tick="+t+" delta="+delta);
                if(delta==1){identity(owners.get(i),paths.get(i));yields[i]++;}previous[i]=now;
            }});
            // Completion below forbids a vacuous pass if no actual collision callback ran.
        }).thenWaitUntil(()->p[0].await()).thenExecute(()->{
            for(int i=0;i<yields.length;i++)com.mojang.logging.LogUtils.getLogger().info("B04_DRAIN_MOB_YIELD i={} type={} yields={} stored={} alive={} onGround={}",i,kinds.get(i),yields[i],amount(tank(owners.get(i))),mobs.get(i).isAlive(),mobs.get(i).onGround());
            for(int i=0;i<yields.length;i++)require(yields[i]>0,"each exact mob actually reached natural top callback i="+i+" type="+kinds.get(i)+" yields="+yields[i]);
        }).thenSucceed();
    }

    static List<ChunkPos> blockDestroyChunks(BlockPos event) {
        int radius=net.minecraft.world.level.gameevent.GameEvent.BLOCK_DESTROY.value().notificationRadius();
        int minX=net.minecraft.core.SectionPos.blockToSectionCoord(event.getX()-radius),maxX=net.minecraft.core.SectionPos.blockToSectionCoord(event.getX()+radius);
        int minZ=net.minecraft.core.SectionPos.blockToSectionCoord(event.getZ()-radius),maxZ=net.minecraft.core.SectionPos.blockToSectionCoord(event.getZ()+radius);
        var chunks=new ArrayList<ChunkPos>();for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++)chunks.add(new ChunkPos(x,z));return List.copyOf(chunks);
    }
    static void assertEmptyBlockDestroyRegistries(ServerLevel level,BlockPos event) {
        int radius=net.minecraft.world.level.gameevent.GameEvent.BLOCK_DESTROY.value().notificationRadius();
        int minY=net.minecraft.core.SectionPos.blockToSectionCoord(event.getY()-radius),maxY=net.minecraft.core.SectionPos.blockToSectionCoord(event.getY()+radius);
        for(var pos:blockDestroyChunks(event)) {
            var c=level.getChunkSource().getChunkNow(pos.x,pos.z);require(c!=null,"actual dispatcher envelope chunk loaded");
            for(int y=minY;y<=maxY;y++)require(c.getListenerRegistry(y).isEmpty(),"actual dispatcher section registry empty, never unregister or invoke listeners");
        }
    }

    /** Real registered owner fixture; region tickets are deduplicated across owner and all neighbors. */
    static final class F {
        final ServerLevel level;final BlockPos origin;final ServerPlayer actor;
        final Map<BlockPos,BlockState> old=new LinkedHashMap<>();final Map<Long,ChunkPos> chunks=new LinkedHashMap<>();
        final TicketType<ChunkPos> ticket=TicketType.create("b04_drain_native",Comparator.comparingLong(ChunkPos::toLong));
        // Vanilla GameTest persistently force-loads its structure chunks. Keep native
        // owners outside that footprint; their own transient tickets remain mandatory.
        // Each default fixture has an explicit slot shared by world/lifecycle tests.
        // Merely translating the template retains its 12-block column pitch, while
        // our owners and their cleanup writes extend up to 27 blocks east.
        F(GameTestHelper h,int slot){this(h,h.getLevel(),fixtureOrigin(h,slot));}
        private static BlockPos fixtureOrigin(GameTestHelper h,int slot) {
            require(slot>=0&&slot<14,"known Drain fixture slot "+slot);
            var origin=new BlockPos(1_020_008+slot*128,h.absolutePos(REL).getY(),1_020_008);
            require(h.getLevel().getWorldBorder().isWithinBounds(origin.offset(-32,0,-32))
                &&h.getLevel().getWorldBorder().isWithinBounds(origin.offset(64,0,32)),
                "Drain fixture slot is inside world border: "+slot+" "+origin);
            return origin;
        }
        F(GameTestHelper h,ServerLevel level,BlockPos origin) {
            this.level=level;this.origin=origin;hold(origin);actor=player(level,origin);
            cleanup(h,()->{close(actor);for(var c:chunks.values()){level.getChunkSource().addRegionTicket(ticket,c,2,c);level.getChunk(c.x,c.z);}
                for(var p:old.keySet())level.removeBlockEntity(p);old.forEach(level::setBlockAndUpdate);release();});
        }
        void hold(BlockPos p){var c=new ChunkPos(p);if(chunks.putIfAbsent(c.toLong(),c)==null){require(!level.getForcedChunks().contains(c.toLong()),"no persisted forced chunk");level.getChunkSource().addRegionTicket(ticket,c,2,c);level.getChunk(c.x,c.z);}}
        void set(BlockPos p,BlockState state){hold(p);old.putIfAbsent(p.immutable(),level.getBlockState(p));level.setBlockAndUpdate(p,state);}
        BlockEntity place(BlockPos p,String id){hold(p);for(Direction d:Direction.values())set(p.relative(d),Blocks.AIR.defaultBlockState());set(p,state(id));var o=level.getBlockEntity(p);require(o!=null&&DrainCoverHosts.supports(o),"real finite Drain host");return o;}
        void release(){for(var c:chunks.values())level.getChunkSource().removeRegionTicket(ticket,c,2,c);}
        void reload(){for(var c:chunks.values()){level.getChunkSource().addRegionTicket(ticket,c,2,c);level.getChunk(c.x,c.z);}}
    }
    static final class Readiness {
        final List<BlockEntity> owners;final long[] before;
        Readiness(List<BlockEntity> owners){this.owners=List.copyOf(owners);before=new long[owners.size()];owners.stream().map(o->(ServerLevel)o.getLevel()).distinct().forEach(l->l.getChunkSource().save(true));}
        void visible(){for(var o:owners){var l=(ServerLevel)o.getLevel();var p=o.getBlockPos();var c=l.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4);
            require(c!=null&&c.getBlockEntity(p)==o&&DrainCoverHosts.current(l,o)&&c.getFullStatus().isOrAfter(FullChunkStatus.BLOCK_TICKING)&&l.isPositionEntityTicking(p),"strict current loaded ticking owner");}}
        void drainEntityIo(){owners.stream().map(o->(ServerLevel)o.getLevel()).distinct().forEach(l->l.save(null,true,false));for(int i=0;i<owners.size();i++)before[i]=ticks(owners.get(i));}
        void ticked(){visible();for(int i=0;i<owners.size();i++){var o=owners.get(i);require(((ServerLevel)o.getLevel()).areEntitiesLoaded(new ChunkPos(o.getBlockPos()).toLong())&&ticks(o)>before[i]&&attachments(o).hostState().stopped(),"entity IO and fresh natural stopped tick");}}
    }
    static void weather(GameTestHelper h,ServerLevel l,boolean rain) {
        var d=(net.minecraft.world.level.storage.ServerLevelData)l.getLevelData();int clear=d.getClearWeatherTime(),rt=d.getRainTime(),tt=d.getThunderTime();boolean r=d.isRaining(),t=d.isThundering();float rl=l.getRainLevel(1),tl=l.getThunderLevel(1);
        l.setWeatherParameters(0,2000,rain,false);l.setRainLevel(rain?1:0);l.setThunderLevel(0);
        cleanup(h,()->{d.setClearWeatherTime(clear);d.setRainTime(rt);d.setThunderTime(tt);d.setRaining(r);d.setThundering(t);l.setRainLevel(rl);l.setThunderLevel(tl);});
    }
}
