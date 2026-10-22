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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.machine.CustomGearboxBlockEntity;
import org.gt6modern.neoforge.machine.RotationalPumpBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Items;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.*;
import static org.gt6modern.neoforge.gametest.B03CustomGearboxGameTests.box;
import static org.gt6modern.neoforge.gametest.B03CustomGearboxGameTests.install;
import static org.gt6modern.neoforge.gametest.B03CustomGearboxGameTests.cover;

/** Physical chunk and independent-process persistence; running RU is deliberately never saved. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03CustomGearboxLifecycleGameTests {
    private static final String PROCESS=UUID.randomUUID().toString();
    private static final BlockPos RESTART=new BlockPos(46176,200,46176),MARKER=RESTART.east(3);
    private static final EnergyPacket RU=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,16,2);
    private static final String DATA="gt6modern_custom_gearbox";

    private static CustomGearboxBlockEntity prepare(GameTestHelper helper,BlockPos pos) {
        var level=helper.getLevel();level.setBlockAndUpdate(pos,box(24809));
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));
        install(level,pos,player,"wood_treated",Direction.WEST,Direction.SOUTH);
        require(use(level,pos,Direction.UP,player,tool("monkey_wrench")).consumesAction(),"paid lifecycle axis");
        cover(level,pos,player,Direction.NORTH);
        var owner=(CustomGearboxBlockEntity)level.getBlockEntity(pos);
        var packet=owner.getUpdatePacket();
        require(packet!=null&&packet.getTag().equals(owner.getUpdateTag(level.registryAccess()))
            &&packet.getTag().getInt("gear_configuration")==152&&!packet.getTag().contains(DATA),
            "live owner update packet lost validated assembly/covers or exposed running owner data");
        require(owner.nativeEnergyHandler(Direction.WEST).receive(RU,false).acceptedPackets()==2,"pending gearbox input rejected");
        // Machine on/off is the actual cover/controller API; retain a stopped configuration,
        // while the committed running packets remain transient and must not survive save.
        owner.setMachineOn(false);
        require(owner.configuration()==152&&owner.saveWithoutMetadata(level.registryAccess()).getCompound(DATA).getBoolean("jammed"),"prepared config/jam");
        return owner;
    }
    private static void restored(CustomGearboxBlockEntity owner,CompoundTag covers) {
        require(owner!=null&&owner.configuration()==152,"saved gear/axis configuration changed");
        require(owner.saveWithoutMetadata(owner.getLevel().registryAccess()).getCompound(DATA).getBoolean("jammed"),"saved jam lost");
        require(owner.rotationReading().value()==0&&owner.rotationData()==0,"transient output/rotation replayed");
        require(owner.attachments().savePersistent().equals(covers),"paid covers changed");
    }

    @GameTest(template=TEMPLATE,timeoutTicks=650,batch="b03_gearbox_lifecycle")
    public void physicalEvictionPreservesConfigurationAndCoversButNoRuAndRevokesOldHandle(GameTestHelper helper) {
        var level=helper.getLevel();var cache=level.getChunkSource();BlockPos pos=new BlockPos(46144,200,46144);var chunk=new ChunkPos(pos);
        require(!level.getForcedChunks().contains(chunk.toLong()),"fixture must not be forced");
        cache.getChunk(chunk.x,chunk.z,ChunkStatus.FULL,true);require(level.isEmptyBlock(pos),"fixture occupied");
        var cleaned=new AtomicBoolean();helper.testInfo.addListener(new GameTestListener(){
            private void clean(){if(!cleaned.compareAndSet(false,true))return;cache.getChunk(chunk.x,chunk.z,ChunkStatus.FULL,true);level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.south(),Blocks.AIR.defaultBlockState());level.setChunkForced(chunk.x,chunk.z,false);}
            public void testStructureLoaded(GameTestInfo info){}
            public void testPassed(GameTestInfo info,GameTestRunner runner){clean();}
            public void testFailed(GameTestInfo info,GameTestRunner runner){clean();}
            public void testAddedForRerun(GameTestInfo old,GameTestInfo next,GameTestRunner runner){clean();}
        });
        var old=prepare(helper,pos);var covers=old.attachments().savePersistent();
        var cached=old.nativeEnergyHandler(Direction.WEST);require(cached!=null,"stopped configured endpoint missing");cache.save(true);
        helper.startSequence().thenWaitUntil(()->require(cache.getChunkNow(chunk.x,chunk.z)==null&&old.isRemoved(),"waiting actual gearbox eviction"))
            .thenExecute(()->{
                require(cached.receive(RU,false).acceptedPackets()==0,"unloaded cached handle accepted");
                require(cache.getChunkNow(chunk.x,chunk.z)==null,"cached capability forced chunk load");
            }).thenIdle(25).thenExecute(()->{
                cache.getChunk(chunk.x,chunk.z,ChunkStatus.FULL,true);var fresh=(CustomGearboxBlockEntity)level.getBlockEntity(pos);
                require(fresh!=old,"physical reload reused owner");restored(fresh,covers);
                level.setBlockAndUpdate(pos.south(),B03AxleTransferGameTests.pump(Direction.SOUTH));fresh.setMachineOn(true);B03CustomGearboxGameTests.tick(fresh);
                require(((RotationalPumpBlockEntity)level.getBlockEntity(pos.south())).state().storedRu()==0,"reload emitted unsaved pending RU");
                require(cached.receive(RU,false).acceptedPackets()==0,"old capability reattached to new owner");
                require(fresh.nativeEnergyHandler(Direction.WEST).receive(RU,false).acceptedPackets()==2,"fresh owner did not accept new paid source input");
                B03CustomGearboxGameTests.tick(fresh);
                require(((RotationalPumpBlockEntity)level.getBlockEntity(pos.south())).state().storedRu()==32,"fresh committed packets did not reach pump");
            }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=60,batch="b03_gearbox_lifecycle")
    public void physicalDropKeepsGearAxisOnlyOnOneBoxAndCoverDropsOnce(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3));
        var owner=prepare(helper,pos);var cached=owner.nativeEnergyHandler(Direction.WEST);
        level.destroyBlock(pos,true);
        require(cached.receive(RU,false).acceptedPackets()==0,"removed capability remained live");
        var drops=level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(2));
        var boxes=drops.stream().filter(d->d.getItem().is(box(24809).getBlock().asItem())).toList();
        require(boxes.size()==1&&boxes.getFirst().getItem().getCount()==1,"physical break did not return exactly one box");
        require(drops.stream().filter(d->d.getItem().is(Gt6Items.REDSTONE_EMITTER_COVER.get())).mapToInt(d->d.getItem().getCount()).sum()==1,"cover drop count");
        require(drops.stream().noneMatch(d->d.getItem().is(B03CustomGearboxGameTests.part("gear_gt","wood_treated",1).getItem())),"gear both dropped and retained in box");
        var stack=boxes.getFirst().getItem().copy();drops.forEach(ItemEntity::discard);
        var data=stack.get(DataComponents.CUSTOM_DATA).copyTag().getCompound("CustomGearbox");
        require(data.getInt("Version")==1&&data.getInt("Configuration")==152&&data.size()==2,"item persisted jam or transient energy");
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        require(((BlockItem)stack.getItem()).place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,hit(pos.below(),Direction.UP))).consumesAction()&&stack.isEmpty(),"recovered box placement did not pay");
        var fresh=(CustomGearboxBlockEntity)level.getBlockEntity(pos);
        require(fresh.configuration()==152&&!fresh.saveWithoutMetadata(level.registryAccess()).getCompound(DATA).getBoolean("jammed"),"item placement failed config/default unjam");
        require(java.util.Arrays.stream(org.gt6modern.core.attachment.AttachmentSide.values()).allMatch(side->fresh.attachments().attachment(side).isEmpty())&&fresh.rotationReading().value()==0,"item replayed already dropped cover or RU");helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=40,batch="b03_gearbox_lifecycle")
    public void unknownSchemaIsRetainedAndRejectsToolsCapabilitiesAndPlayerBreak(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3));var owner=prepare(helper,pos);
        var saved=owner.saveWithFullMetadata(level.registryAccess());saved.getCompound(DATA).putInt("schema_version",2);
        level.removeBlockEntity(pos);var fresh=BlockEntity.loadStatic(pos,box(24809),saved,level.registryAccess());
        require(fresh instanceof CustomGearboxBlockEntity,"dedicated owner reload missing");level.setBlockEntity(fresh);
        var quarantine=(CustomGearboxBlockEntity)fresh;require(quarantine.hasUnreadableState(),"future schema not quarantined");
        var before=quarantine.saveWithoutMetadata(level.registryAccess());var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));var wrench=tool("wrench");var toolBefore=wrench.copy();
        require(!use(level,pos,Direction.WEST,player,wrench).consumesAction()&&ItemStack.matches(wrench,toolBefore),"quarantined tool charged/mutated");
        require(quarantine.nativeEnergyHandler(Direction.WEST)==null,"quarantined capability exposed");
        require(!box(24809).getBlock().onDestroyedByPlayer(box(24809),level,pos,player,true,level.getFluidState(pos)),"quarantined player break allowed");
        require(before.equals(quarantine.saveWithoutMetadata(level.registryAccess())),"quarantined unknown bytes lost");helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=40,batch="b03_gearbox_lifecycle")
    public void realExplosionEntriesPreserveOpaqueOwnersWithoutDropsButDestroyRecoveredBoxes(GameTestHelper helper) {
        var level=helper.getLevel();
        var destroyers=new net.minecraft.world.entity.Entity[]{
            net.minecraft.world.entity.EntityType.WITHER.create(level),
            net.minecraft.world.entity.EntityType.ENDER_DRAGON.create(level)};
        for(var entity:destroyers)require(entity!=null,"real boss entity creation failed");
        var modes=new net.minecraft.world.level.Explosion.BlockInteraction[]{
            net.minecraft.world.level.Explosion.BlockInteraction.DESTROY,
            net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY};
        for(int variant=0;variant<2;variant++) {
            BlockPos pos=helper.absolutePos(new BlockPos(2+2*variant,3,3));var owner=prepare(helper,pos);
            var supported=owner.saveWithFullMetadata(level.registryAccess());var opaque=supported.copy();
            if(variant==0) {
                opaque.getCompound(DATA).putInt("schema_version",2);
                opaque.getCompound(DATA).putByteArray("future_payload",new byte[]{3,-7,11,0});
            } else opaque.putString(DATA,"opaque-wrong-type-payload");
            level.removeBlockEntity(pos);var fresh=BlockEntity.loadStatic(pos,box(24809),opaque,level.registryAccess());
            require(fresh instanceof CustomGearboxBlockEntity,"opaque explosion fixture owner missing");level.setBlockEntity(fresh);
            var quarantined=(CustomGearboxBlockEntity)fresh;require(quarantined.hasUnreadableState(),"explosion fixture not quarantined");
            var before=quarantined.saveWithoutMetadata(level.registryAccess());var state=level.getBlockState(pos);
            // Wither calls this state hook before destroyBlock; Dragon reaches it through CommonHooks.
            // Real entity instances are not added to the world: this tests the removal gate, not boss AI.
            for(var entity:destroyers) {
                require(!state.canEntityDestroy(level,pos,entity),"boss destruction accepted opaque gearbox: "+entity.getType());
                require(level.getBlockEntity(pos)==quarantined&&level.getBlockState(pos).equals(state)
                    &&before.equals(quarantined.saveWithoutMetadata(level.registryAccess())),"boss destruction probe changed opaque owner");
            }
            var center=pos.getCenter();var drops=new java.util.ArrayList<ItemStack>();
            for(var mode:modes) {
                var explosion=new net.minecraft.world.level.Explosion(level,null,center.x,center.y,center.z,1,false,mode);
                state.onExplosionHit(level,pos,explosion,(stack,where)->drops.add(stack.copy()));
                require(level.getBlockEntity(pos)==quarantined&&level.getBlockState(pos).equals(state)
                    &&before.equals(quarantined.saveWithoutMetadata(level.registryAccess())),"vanilla explosion entry erased/changed opaque owner");
                state.getBlock().onBlockExploded(state,level,pos,explosion);
                require(level.getBlockEntity(pos)==quarantined&&level.getBlockState(pos).equals(state)
                    &&before.equals(quarantined.saveWithoutMetadata(level.registryAccess())),"direct explosion removal erased/changed opaque owner");
                require(drops.isEmpty()&&level.getEntitiesOfClass(ItemEntity.class,new AABB(pos)).isEmpty(),"opaque explosion refunded shell/gear/cover");
            }
            quarantined.loadWithComponents(supported,level.registryAccess());
            require(!quarantined.hasUnreadableState(),"supported recovery remained opaque");
            for(var entity:destroyers)require(state.canEntityDestroy(level,pos,entity),"supported gearbox became boss-proof: "+entity.getType());
            state.onExplosionHit(level,pos,new net.minecraft.world.level.Explosion(level,null,center.x,center.y,center.z,1,false,modes[variant]),
                (stack,where)->drops.add(stack.copy()));
            require(level.isEmptyBlock(pos)&&level.getBlockEntity(pos)==null,"supported gearbox became explosion-proof");
            require(drops.size()==1&&drops.getFirst().is(box(24809).getBlock().asItem())&&drops.getFirst().getCount()==1,
                "supported explosion changed ordinary box loot");
            var loose=level.getEntitiesOfClass(ItemEntity.class,new AABB(pos));
            require(loose.stream().filter(entity->entity.getItem().is(Gt6Items.REDSTONE_EMITTER_COVER.get()))
                .mapToInt(entity->entity.getItem().getCount()).sum()==1,"supported explosion lost/duplicated paid cover");
        }
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=40,batch="b03_gearbox_lifecycle")
    public void futureWrongTypeAndOutOfRangeItemAssembliesRefusePlacementWithoutLosingPaidGears(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3));
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));
        for(int variant=0;variant<7;variant++) {
            var root=new CompoundTag();var data=new CompoundTag();data.putInt("Version",1);data.putInt("Configuration",152);
            switch(variant) {
                case 0->root.putString("CustomGearbox","unreadable");
                case 1->{data.putInt("Version",2);root.put("CustomGearbox",data);}
                case 2->{data.putString("Configuration","152");root.put("CustomGearbox",data);}
                case 3->{data.putInt("Configuration",256);root.put("CustomGearbox",data);}
                case 4->{data.putInt("Configuration",-1);root.put("CustomGearbox",data);}
                case 5->{data.remove("Version");root.put("CustomGearbox",data);}
                default->{data.putString("Version","1");root.put("CustomGearbox",data);}
            }
            var stack=new ItemStack(box(24809).getBlock());stack.set(DataComponents.CUSTOM_DATA,CustomData.of(root));
            var before=stack.copy();player.setItemInHand(InteractionHand.MAIN_HAND,stack);
            require(!((BlockItem)stack.getItem()).place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,hit(pos.below(),Direction.UP))).consumesAction()
                &&ItemStack.matches(before,stack)&&level.isEmptyBlock(pos),"invalid assembly was consumed/changed/placed: "+variant);
        }
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,manualOnly=true,timeoutTicks=50)
    public void prepareGearboxRestart(GameTestHelper helper) {
        var level=helper.getLevel();load(level);require(level.isEmptyBlock(RESTART)&&level.isEmptyBlock(MARKER),"restart requires fresh disposable world");
        var owner=prepare(helper,RESTART);level.setBlockAndUpdate(MARKER,Blocks.CHEST.defaultBlockState());
        var marker=new CompoundTag();marker.putString("phase","prepared");marker.putString("process",PROCESS);marker.putString("run",UUID.randomUUID().toString());marker.put("covers",owner.attachments().savePersistent());
        writeMarker(level,marker);level.getChunkSource().save(true);require(!level.isPositionEntityTicking(RESTART),"prepare fixture must remain outside ticking entities");
        com.mojang.logging.LogUtils.getLogger().info("B03_GEARBOX_RESTART_PREPARED process={} run={} configuration={}",PROCESS,marker.getString("run"),owner.configuration());helper.succeed();
    }

    @GameTest(template=TEMPLATE,manualOnly=true,timeoutTicks=100)
    public void verifyGearboxRestartNoTransientReplay(GameTestHelper helper) {
        var level=helper.getLevel();load(level);var marker=readMarker(level);
        require(marker.getString("phase").equals("prepared")&&!marker.getString("process").equals(PROCESS),"requires distinct server processes A/B");
        var owner=(CustomGearboxBlockEntity)level.getBlockEntity(RESTART);restored(owner,marker.getCompound("covers"));
        level.setBlockAndUpdate(RESTART.south(),B03AxleTransferGameTests.pump(Direction.SOUTH));owner.setMachineOn(true);B03CustomGearboxGameTests.tick(owner);
        var pump=(RotationalPumpBlockEntity)level.getBlockEntity(RESTART.south());require(pump.state().storedRu()==0,"cold restart replayed pending RU");
        require(owner.nativeEnergyHandler(Direction.WEST).receive(RU,false).acceptedPackets()==2,"cold owner rejected fresh real capability input");
        B03CustomGearboxGameTests.tick(owner);require(pump.state().storedRu()==32,"cold owner lost newly committed packets");
        marker.putString("phase","verified");marker.putString("verify_process",PROCESS);writeMarker(level,marker);level.getChunkSource().save(true);
        com.mojang.logging.LogUtils.getLogger().info("B03_GEARBOX_RESTART_VERIFIED process={} run={} pump_ru={}",PROCESS,marker.getString("run"),pump.state().storedRu());helper.succeed();
    }
    private static void load(ServerLevel level){level.getChunkSource().getChunk(RESTART.getX()>>4,RESTART.getZ()>>4,ChunkStatus.FULL,true);}
    private static void writeMarker(ServerLevel level,CompoundTag tag){var paper=new ItemStack(Items.PAPER);paper.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));((Container)level.getBlockEntity(MARKER)).setItem(0,paper);level.getBlockEntity(MARKER).setChanged();}
    private static CompoundTag readMarker(ServerLevel level){require(level.getBlockEntity(MARKER) instanceof Container,"restart marker missing");var item=((Container)level.getBlockEntity(MARKER)).getItem(0);require(item.has(DataComponents.CUSTOM_DATA),"restart marker data missing");return item.get(DataComponents.CUSTOM_DATA).copyTag();}
}
