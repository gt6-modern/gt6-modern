// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04MaterialHopperQueueGameTests.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MaterialHopperQueueLifecycleGameTests {
    private B04MaterialHopperQueueLifecycleGameTests() { }
    static int amount(EnderGarbageItemPool pool, ItemStack identity) {
        int count=0;for(int i=0;i<pool.getSlots();i++)if(ItemStack.isSameItemSameComponents(pool.getStackInSlot(i),identity))count+=pool.getQuantityInSlot(i);return count;
    }
    static int dropped(ServerLevel level,BlockPos pos,ItemStack identity) {
        return level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(3)).stream().filter(e->ItemStack.isSameItemSameComponents(e.getItem(),identity)).mapToInt(e->e.getItem().getCount()).sum();
    }
    static void fill(MachineBlockEntity host,String label) {
        var rt=host.hopper();for(int slot=0;slot<rt.getContainerSize();slot++)rt.setItem(slot,named(Items.DIAMOND,64,label+":"+slot));rt.setMode(7);if(!rt.policy().queue())rt.toggleExactMode();
    }
    static CompoundTag snapshot(ServerLevel level,MachineBlockEntity host) {
        var tag=new CompoundTag();tag.putString("id",host.entry().id().toString());tag.putString("facing",host.facing().getName());tag.put("hopper",host.hopper().save(level.registryAccess()));tag.put("covers",host.attachments().savePersistent());return tag;
    }
    static MachineBlockEntity dump(ServerLevel level,BlockPos pos) {
        var block=Gt6Blocks.machineBlocks().get(net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/32710")).get();level.setBlockAndUpdate(pos,block.defaultBlockState());return (MachineBlockEntity)level.getBlockEntity(pos);
    }
    static Explosion explosion(ServerLevel level,BlockPos pos) {return B04DrawerMassLifecycleGameTests.explosion(level,pos,Explosion.BlockInteraction.DESTROY,1);}

    @GameTest(template=TEMPLATE,timeoutTicks=240,batch="b04_material_hopper_queue_lifecycle")
    public static void b04MaterialHopperQueueNormalRemovalSettingsOnly(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(REL);var actor=player(level,pos);
        try {
            for(var v:representatives())for(boolean loot:new boolean[]{false,true}) {
                clear(level,pos);var host=place(level,pos,v,Direction.UP);fill(host,"normal:"+v.entry().id());var before=new ArrayList<ItemStack>();for(int s=0;s<v.slots();s++)before.add(host.hopper().getItem(s).copy());var stale=host.itemHandler(Direction.NORTH);var state=host.getBlockState();
                require(level.destroyBlock(pos,loot),"normal removal failed");state.onRemove(level,pos,Blocks.AIR.defaultBlockState(),false);
                require(host.hopper().takeContentsForRemoval().isEmpty()&&stale.extractItem(v.queue()?1:0,64,false).isEmpty(),"normal stale/repeated removal");
                for(var stack:before)require(dropped(level,pos,stack)==stack.getCount(),"normal contents lost or doubled");
                var shells=level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(3)).stream().filter(e->e.getItem().is(item(v.entry().id().toString()).getItem())).toList();
                require(shells.size()==(loot?1:0),"false loot manufactured shell");
                if(loot) {
                    var shell=shells.getFirst().getItem().copy();require(shell.getCount()==1,"shell count");shells.getFirst().discard();
                    level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(3)).forEach(ItemEntity::discard);level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());actor.setItemInHand(InteractionHand.MAIN_HAND,shell);
                    require(click(actor,pos.below(),Direction.UP).consumesAction()&&actor.getMainHandItem().isEmpty(),"actual recovered BlockItem placement");var fresh=(MachineBlockEntity)level.getBlockEntity(pos);
                    require(fresh.hopper().isEmpty()&&fresh.hopper().getMode()==7&&fresh.hopper().policy().exactMode()==!v.queue(),"portable shell must retain settings only");
                    host.clearRemoved();require(stale.extractItem(v.queue()?1:0,64,false).isEmpty(),"old host reclaimed replacement");host.setRemoved();clear(level,pos.below());
                }
                require(((CatalogHopperBlock)state.getBlock()).postProcessHopperDrops(List.of(),host,level.registryAccess()).isEmpty(),"empty loot manufactured shell");
            }
            passed(B04MaterialHopperQueueLifecycleGameTests.class,"b04MaterialHopperQueueNormalRemovalSettingsOnly");helper.succeed();
        }finally{clear(level,pos);close(actor);}
    }

    @GameTest(template=TEMPLATE,timeoutTicks=300,batch="b04_material_hopper_queue_lifecycle")
    public static void b04MaterialHopperQueueExplosionPoolAndSurvivors(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(REL);var dumpPos=pos.east(5);var pool=EnderGarbageItemPool.get(level);String run=java.util.UUID.randomUUID().toString();var owned=new ArrayList<ItemStack>();
        try {
            for(var v:representatives())for(boolean fullEntry:new boolean[]{false,true}) {
                clear(level,pos);var host=place(level,pos,v,Direction.UP);var rt=host.hopper();var identities=new ArrayList<ItemStack>();var expected=new int[v.slots()];var random=RandomSource.create(145146);int total=0;
                for(int slot=0;slot<v.slots();slot++) {
                    int draw=random.nextInt(3);var stack=slot%3==1?ItemStack.EMPTY:named(Items.DIAMOND,slot+1,run+":"+v.entry().id()+":"+fullEntry+":"+slot);identities.add(stack);
                    if(!stack.isEmpty()){rt.setItem(slot,stack);owned.add(stack);total+=stack.getCount();expected[slot]=draw==0?0:stack.getCount();}
                }
                var state=host.getBlockState();var blast=explosion(level,pos);var shellDrops=new ArrayList<ItemStack>();level.random.setSeed(145146);
                if(fullEntry)state.onExplosionHit(level,pos,blast,(stack,where)->shellDrops.add(stack.copy()));else state.getBlock().onBlockExploded(state,level,pos,blast);
                require(level.isEmptyBlock(pos)&&rt.isEmpty(),"explosion did not remove world host");int accounted=0;
                for(int slot=0;slot<v.slots();slot++)if(!identities.get(slot).isEmpty()) {
                    var stack=identities.get(slot);int pooled=amount(pool,stack);int loose=dropped(level,pos,stack);accounted+=pooled+loose;
                    require(pooled+loose==stack.getCount(),"explosion conservation " +slot);if(!fullEntry)require(pooled==expected[slot],"RNG must include empty slots " +slot);
                }
                require(accounted==total,"explosion aggregate conservation");
                if(fullEntry)require(shellDrops.size()==1&&shellDrops.getFirst().is(item(v.entry().id().toString()).getItem()),"normal explosion loot entry shell");
                var before=pool.save(new CompoundTag(),level.registryAccess());var replay=RandomSource.create(994);var untouched=RandomSource.create(994);rt.applyExplosionLoss(replay,pool);state.getBlock().onBlockExploded(state,level,pos,blast);
                require(before.equals(pool.save(new CompoundTag(),level.registryAccess()))&&replay.nextLong()==untouched.nextLong(),"same removal applied explosion twice");
                // Restrict the real Dump's receiver to these exact components so unrelated global entries stay untouched.
                clear(level,dumpPos);clear(level,dumpPos.below());level.setBlockAndUpdate(dumpPos.below(),Blocks.CHEST.defaultBlockState());var out=(Container)level.getBlockEntity(dumpPos.below());for(int slot=0;slot<out.getContainerSize();slot++)out.setItem(slot,new ItemStack(Items.COBBLESTONE,64));
                var selected=identities.stream().filter(s->!s.isEmpty()&&amount(pool,s)>0).toList();require(selected.size()<=27,"Dump receiver size");for(int slot=0;slot<selected.size();slot++)out.setItem(slot,selected.get(slot).copyWithCount(1));
                var dump=dump(level,dumpPos);for(int t=0;t<36;t++)tick(dump);
                for(int slot=0;slot<selected.size();slot++){var stack=selected.get(slot);require(amount(pool,stack)==0&&ItemStack.matches(out.getItem(slot),stack.copyWithCount(stack.getCount()+1)),"real Dump did not consume selected stack once");}
                clear(level,dumpPos);clear(level,dumpPos.below());clear(level,pos);
            }
            passed(B04MaterialHopperQueueLifecycleGameTests.class,"b04MaterialHopperQueueExplosionPoolAndSurvivors");helper.succeed();
        }finally{
            clear(level,pos);clear(level,dumpPos);clear(level,dumpPos.below());
            for(int slot=0;slot<pool.getSlots();slot++){var identity=pool.getStackInSlot(slot);if(owned.stream().anyMatch(s->ItemStack.isSameItemSameComponents(s,identity)))while(!pool.extractItem(slot,64,false).isEmpty()){} }
        }
    }

    @GameTest(template=TEMPLATE,timeoutTicks=700,batch="b04_material_hopper_queue_unload")
    public static void b04MaterialHopperQueuePhysicalChunkUnloadReload(GameTestHelper helper) {
        var level=helper.getLevel();var base=new BlockPos(491520,190,491520);int cx=base.getX()>>4,cz=base.getZ()>>4;long key=net.minecraft.world.level.ChunkPos.asLong(cx,cz);require(!level.getForcedChunks().contains(key),"unload fixture forced by someone else");
        var old=new ArrayList<MachineBlockEntity>();var states=new ArrayList<CompoundTag>();var positions=new ArrayList<BlockPos>();var refs=new ArrayList<net.neoforged.neoforge.items.IItemHandler>();
        level.setChunkForced(cx,cz,true);level.getChunk(cx,cz);var originalChunk=level.getChunk(cx,cz);
        for(int i=0;i<variants().size();i++) {
            var pos=base.offset(i%15,0,i/15);positions.add(pos);require(level.isEmptyBlock(pos),"unload occupied fixture");var host=place(level,pos,variants().get(i),Direction.UP);fill(host,"unload:"+i);host.attachments().install(AttachmentSide.UP,B04DrawerMassGameTests.closedShutter());old.add(host);states.add(snapshot(level,host));refs.add(host.itemHandler(Direction.NORTH));
        }
        cleanupWhenFinished(helper,()->{level.getChunk(cx,cz);for(var pos:positions)clear(level,pos);level.setChunkForced(cx,cz,false);});
        level.getChunkSource().save(true);level.setChunkForced(cx,cz,false);
        helper.startSequence().thenWaitUntil(()->require(level.getChunkSource().getChunkNow(cx,cz)==null&&old.stream().allMatch(MachineBlockEntity::isRemoved),"waiting for physical chunk unload"))
            .thenExecute(()->{for(var ref:refs)require(ref.extractItem(0,64,false).isEmpty()&&ref.insertItem(0,new ItemStack(Items.DIRT),false).getCount()==1,"stale unloaded capability transferred");require(level.getChunkSource().getChunkNow(cx,cz)==null,"stale access force-loaded chunk");})
            .thenIdle(30).thenExecute(()->{require(level.getChunkSource().getChunkNow(cx,cz)==null,"unloaded fixture reloaded itself");level.setChunkForced(cx,cz,true);level.getChunk(cx,cz);require(level.getChunk(cx,cz)!=originalChunk,"old physical chunk reused");
                for(int i=0;i<positions.size();i++){var host=(MachineBlockEntity)level.getBlockEntity(positions.get(i));require(host!=old.get(i)&&snapshot(level,host).equals(states.get(i)),"all120 inventory/components/cover/settings restore " +i);require(refs.get(i).extractItem(0,64,false).isEmpty(),"old capability resurrected after reload");}
                passed(B04MaterialHopperQueueLifecycleGameTests.class,"b04MaterialHopperQueuePhysicalChunkUnloadReload");}).thenSucceed();
    }
}
