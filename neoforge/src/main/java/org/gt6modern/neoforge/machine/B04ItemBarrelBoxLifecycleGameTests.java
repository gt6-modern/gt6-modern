// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04DrawerMassGameTests.*;
import static org.gt6modern.neoforge.machine.B04DrawerMassLifecycleGameTests.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Source MassStorage slotKill excludes whole/filter from explosion garbage; inherited partial shell ordering. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ItemBarrelBoxLifecycleGameTests {
    private B04ItemBarrelBoxLifecycleGameTests() { }
    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "b04_item_barrel_box_lifecycle")
    public static void b04ItemBarrelBoxSourceExplosionAndPortable(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos); var pool = EnderGarbageItemPool.get(level);
        try {
            for (var variant : B04ItemBarrelBoxGameTests.capacityVariants()) for (boolean sealed : new boolean[] {false, true}) for (int route = 0; route < 3; route++) {
                var host = place(level, pos, variant.entry(), Direction.WEST); var runtime = host.massStorage();
                require(runtime.insert(form("nugget", 1), false).isEmpty() && runtime.insert(form("chunk_gt", 1), false).isEmpty(), "explosion partial fixture");
                if (sealed) runtime.setMode(MassStorageState.MODE_SEALED);
                var stale = host.itemHandler(Direction.UP); var state = host.getBlockState(); var poolBefore = pool.save(new CompoundTag(), level.registryAccess()); var shells = new ArrayList<ItemStack>();
                // route0: vanilla pre-removal shell loot; route1: loot's explosion-survival condition rejects;
                // route2: direct NeoForge callback has no preceding shell loot and must not invent a carrier.
                var blast = explosion(level, pos, route == 1 ? Explosion.BlockInteraction.DESTROY_WITH_DECAY : Explosion.BlockInteraction.DESTROY, route == 1 ? Float.POSITIVE_INFINITY : 1);
                level.random.setSeed(781);
                if (route == 2) state.getBlock().onBlockExploded(state, level, pos, blast);
                else state.onExplosionHit(level, pos, blast, (stack, where) -> shells.add(stack.copy()));
                require(level.isEmptyBlock(pos) && runtime.wholeCount() == 0 && runtime.partialUnits() == 0 && runtime.filterStack().isEmpty(), "explosion world state not destroyed " + variant.id());
                require(!host.massStorageExplosionContext() && host.massStorageRemoval().removed(), "explosion removal owner/context");
                require(poolBefore.equals(pool.save(new CompoundTag(), level.registryAccess())), "explosion wrongly credited garbage surplus");
                require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(), "explosion manufactured loose content/carrier");
                require(shells.size() == (route == 0 ? 1 : 0), "actual shell loot route " + route + " " + variant.id());
                if (route == 0) {
                    var shell = shells.getFirst(); var portable = MassStoragePortable.read(shell, shell.getItem(), host.entry(), level.registryAccess()).orElseThrow();
                    require(portable.getInt("whole") == (sealed ? 3 : 0) && portable.getLong("partial") == 0, "preloot sealed whole / destroyed partial ordering");
                    require(shell.getMaxStackSize() == (sealed ? 1 : item(host.entry().id().toString()).getMaxStackSize()), "explosion portable stack contract");
                }
                require(stale.extractItem(1, 64, false).isEmpty() && stale.insertItem(0, form("nugget", 1), false).getCount() == 1, "exploded Standard cap still active");
                require(host.massStorageRemoval().takeDropsForRemoval(level.registryAccess(), true).isEmpty(), "explosion replayed content"); clear(level, pos);
            }
            for (var variant : B04ItemBarrelBoxGameTests.capacityVariants()) for (boolean sealed : new boolean[] {false, true}) {
                var entry = variant.entry(); var host = place(level, pos, entry, Direction.SOUTH); var runtime = host.massStorage();
                runtime.insert(form("nugget", 1), false); runtime.insert(form("chunk_gt", 1), false); if (sealed) runtime.setMode(MassStorageState.MODE_SEALED);
                level.destroyBlock(pos, true); var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
                var shellEntity = drops.stream().filter(e -> e.getItem().is(item(entry.id().toString()).getItem())).findFirst().orElseThrow(); var shell = shellEntity.getItem().copy(); shellEntity.discard();
                var portable = MassStoragePortable.read(shell, shell.getItem(), entry, level.registryAccess()).orElseThrow();
                require(portable.getInt("whole") == (sealed ? 3 : 0) && portable.getLong("partial") == MaterialAmount.UNITS_PER_WHOLE / 36, "normal unrepresentable remainder carrier " + variant.id());
                require(dropped(level, pos, form("nugget", 1)) == (sealed ? 0 : 3), "normal whole duplicate/loss " + variant.id());
                require(shell.getMaxStackSize() == 1, "nonempty portable max1"); clear(level, pos);
                level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState()); actor.setItemInHand(InteractionHand.MAIN_HAND, shell);
                require(click(actor, pos.below(), Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(), "actual portable BlockItem place");
                var replaced = (MachineBlockEntity) level.getBlockEntity(pos); require(replaced.entry().id().equals(entry.id()) && replaced.massStorage().wholeCount() == (sealed ? 3 : 0) && replaced.massStorage().partialUnits() == MaterialAmount.UNITS_PER_WHOLE / 36, "portable identity/components/remainder restore"); clear(level, pos);
                // U/9 is expressible as a physical copper nugget, unlike the preceding U/36.
                host = place(level, pos, entry, Direction.NORTH); host.massStorage().insert(form("ingot", 1), false); host.massStorage().insert(form("nugget", 1), false); level.destroyBlock(pos, true);
                require(dropped(level, pos, form("ingot", 1)) == 1 && dropped(level, pos, form("nugget", 1)) == 1, "expressible partial form removal " + variant.id()); clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); clear(level, pos.below()); }
        passed(B04ItemBarrelBoxLifecycleGameTests.class, "b04ItemBarrelBoxSourceExplosionAndPortable");
        helper.succeed();
    }

    @GameTest(template=TEMPLATE, timeoutTicks=200, batch="b04_item_barrel_box_lifecycle")
    public static void b04ItemBarrelBoxAll17SaveReloadPaidCoverAndRepeatedRemoval(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(REL);var actor=player(level,pos);
        try {for(var variant:org.gt6modern.core.machine.ItemBarrelBoxVariant.values()) {
            var host=place(level,pos,variant.entry(),Direction.EAST);host.massStorage().insert(form("nugget",1),false);host.massStorage().insert(form("chunk_gt",1),false);
            host.massStorage().setMode(MassStorageState.MODE_SEALED|MassStorageState.MODE_OVERFLOW);
            actor.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Gt6Items.SHUTTER_COVER.get()));click(actor,pos,Direction.UP);
            require(actor.getMainHandItem().isEmpty() && host.attachments().attachment(AttachmentSide.UP).isPresent(),"paid cover actual install");
            var saved=host.saveWithFullMetadata(level.registryAccess());var content=host.massStorage().save(level.registryAccess());
            var loaded=BlockEntity.loadStatic(pos,host.getBlockState(),saved,level.registryAccess());require(loaded instanceof MachineBlockEntity,"native save codec");
            level.removeBlockEntity(pos);level.setBlockEntity(loaded);var restored=(MachineBlockEntity)loaded;
            require(restored.facing()==Direction.EAST && restored.entry().id().equals(variant.id()) && content.equals(restored.massStorage().save(level.registryAccess())) && restored.attachments().attachment(AttachmentSide.UP).isPresent(),"save/reload full state");
            var state=restored.getBlockState();level.destroyBlock(pos,true);int covers=dropped(level,pos,new ItemStack(Gt6Items.SHUTTER_COVER.get()));
            require(covers==1,"paid cover dropped once");state.onRemove(level,pos,Blocks.AIR.defaultBlockState(),false);
            require(dropped(level,pos,new ItemStack(Gt6Items.SHUTTER_COVER.get()))==1 && restored.massStorageRemoval().takeDropsForRemoval(level.registryAccess(),false).isEmpty(),"repeated removal replay");clear(level,pos);
        }}finally{close(actor);clear(level,pos);}passed(B04ItemBarrelBoxLifecycleGameTests.class,"b04ItemBarrelBoxAll17SaveReloadPaidCoverAndRepeatedRemoval");helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 700, batch = "b04_item_barrel_box_lifecycle")
    public static void b04ItemBarrelBoxPhysicalUnloadRetainsIdentity(GameTestHelper helper) {
        var level = helper.getLevel(); var base = new BlockPos(944000, 200, 944000); var chunk = new ChunkPos(base);
        TicketType<ChunkPos> ticket = TicketType.create("b04_item_barrel_box_lifecycle", Comparator.comparingLong(ChunkPos::toLong));
        boolean[] retained = {true}; level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk); level.getChunk(chunk.x, chunk.z); var originalChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
        var positions = new ArrayList<BlockPos>(); var old = new ArrayList<MachineBlockEntity>(); var stale = new ArrayList<IItemHandler>(); var expected = new ArrayList<CompoundTag>(); var covers = new ArrayList<CompoundTag>(); var entries = B04ItemBarrelBoxGameTests.capacityVariants().stream().map(org.gt6modern.core.machine.ItemBarrelBoxVariant::entry).toList();
        var actor = player(level, base);
        cleanupWhenFinished(helper, () -> { close(actor); level.getChunk(chunk.x, chunk.z); positions.forEach(p -> clear(level, p)); if (retained[0]) level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk); retained[0] = false; });
        for (int i = 0; i < entries.size(); i++) {
            var pos = base.east(i % 6 * 2).south(i / 6 * 4); positions.add(pos); var host = place(level, pos, entries.get(i), Direction.WEST);
            fill(host, "unload", i); host.attachments().install(AttachmentSide.EAST, Gt6Attachments.ITEM_FILTER.defaultAttachment());
            expected.add(contentState(level, host)); covers.add(host.attachments().savePersistent()); old.add(host);
            var cap = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP); require(cap != null, "unload native cap"); stale.add(cap);
        }
        level.getChunkSource().save(true); level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk); retained[0] = false;
        helper.startSequence().thenWaitUntil(() -> require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && old.stream().allMatch(MachineBlockEntity::isRemoved), "waiting physical Barrel/Box chunk eviction"))
            .thenExecuteFor(30, () -> {
                for (int i = 0; i < stale.size(); i++) require(stale.get(i).getStackInSlot(0).isEmpty() && stale.get(i).extractItem(1, 64, false).isEmpty() && stale.get(i).insertItem(0, new ItemStack(Items.DIAMOND), false).getCount() == 1, "unloaded handler still owns content");
                require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null, "stale capability forced chunk load");
            }).thenExecute(() -> { level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk); retained[0] = true; level.getChunk(chunk.x, chunk.z); })
            .thenWaitUntil(() -> {
                var fresh = level.getChunkSource().getChunkNow(chunk.x, chunk.z); require(fresh != null && fresh != originalChunk, "physical reload reused LevelChunk");
                for (int i = 0; i < positions.size(); i++) require(fresh.getBlockEntities().get(positions.get(i)) instanceof MachineBlockEntity host && host != old.get(i), "waiting distinct reloaded world host");
            }).thenExecute(() -> {
                for (int i = 0; i < positions.size(); i++) {
                    var host = (MachineBlockEntity) level.getBlockEntity(positions.get(i)); require(host.entry().id().equals(entries.get(i).id()) && host.facing() == (Direction.WEST), "physical unload material/facing");
                    require(expected.get(i).equals(contentState(level, host)) && covers.get(i).equals(host.attachments().savePersistent()), "physical unload state/components/paid cover");
                    old.get(i).clearRemoved(); require(stale.get(i).extractItem(1, 64, false).isEmpty(), "detached old host resurrected capability"); old.get(i).setRemoved();
                    require(level.getEntitiesOfClass(ItemEntity.class, new AABB(positions.get(i)).inflate(1)).isEmpty(), "physical unload fabricated drops");
                }
            }).thenExecute(() -> passed(B04ItemBarrelBoxLifecycleGameTests.class, "b04ItemBarrelBoxPhysicalUnloadRetainsIdentity")).thenSucceed();
    }
}
