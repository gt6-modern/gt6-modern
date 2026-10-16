// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04ConveyorCoverLifecycleGameTests.*;
import static org.gt6modern.neoforge.attachment.B04RobotArmCoverWorldGameTests.paidTool;
import static org.gt6modern.neoforge.attachment.B04RobotArmCoverWorldGameTests.payload;
import static org.gt6modern.neoforge.attachment.B04RetrieverCoverWorldGameTests.*;

import java.util.List;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.RetrieverCoverState;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** NOT_RUN acceptance sources. Embedded survival players are not independent TCP clients. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04RetrieverCoverLifecycleGameTests {
    private B04RetrieverCoverLifecycleGameTests() { }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_retriever")
    public static void b04retriever_paid_tools_sample_permissions_and_exactly_once_removal(GameTestHelper h) {
        try (Fixture f = new Fixture(h)) {
            var owner = pipe(f, f.origin, "brass"); installRetriever(f.actor, owner, Direction.EAST, cover(1031));
            capture(f.actor, owner, payload(Items.DIAMOND, 32, "immutable ghost")); var saved = attachments(owner).savePersistent();
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 17)); use(f.actor, f.origin, Direction.EAST);
            require(f.actor.getMainHandItem().getCount() == 17 && attachments(owner).savePersistent().equals(saved), "second held sample does not overwrite or consume");
            for (String role : List.of("screwdriver", "softhammer", "magnifying_glass", "crowbar")) {
                long work = role.equals("screwdriver") ? 1000 : role.equals("magnifying_glass") ? 1 : 10000;
                var shortTool = worn(role, role.equals("magnifying_glass") ? 0 : work / 100 - 1); var before = shortTool.copy();
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, shortTool); use(f.actor, f.origin, Direction.EAST);
                require(ItemStack.matches(before, f.actor.getMainHandItem()) && attachments(owner).savePersistent().equals(saved), "short durability cannot configure/remove/charge " + role);
            }
            paidTool(f.actor, owner, Direction.EAST, "screwdriver", 1000, false);
            require(RetrieverCoverState.inverted(installed(owner)), "exact paid screwdriver toggles inversion");
            saved = attachments(owner).savePersistent(); paidTool(f.actor, owner, Direction.EAST, "magnifying_glass", 1, false);
            require(attachments(owner).savePersistent().equals(saved), "magnifier work1 is observational");
            paidTool(f.actor, owner, Direction.EAST, "softhammer", 10000, false);
            require(RetrieverCoverState.rawSample(installed(owner)) == null && RetrieverCoverState.inverted(installed(owner)), "soft hammer clears only ghost");
            var other = player(f.level, f.origin);
            try {
                for (int denied = 0; denied < 3; denied++) {
                    other.setGameMode(denied == 1 ? GameType.SPECTATOR : GameType.SURVIVAL); other.getAbilities().mayBuild = denied != 2;
                    other.setPos(Vec3.atCenterOf(f.origin).add(denied == 0 ? 20 : 0, 0, 1)); other.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver"));
                    var before = other.getMainHandItem().copy(); var state = attachments(owner).savePersistent(); use(other, f.origin, Direction.EAST);
                    require(ItemStack.matches(before, other.getMainHandItem()) && attachments(owner).savePersistent().equals(state), "distance/spectator/build guard");
                }
                other.setGameMode(GameType.SURVIVAL); other.getAbilities().mayBuild = true; other.setPos(Vec3.atCenterOf(f.origin).add(0, 0, 1));
                paidTool(f.actor, owner, Direction.EAST, "crowbar", 10000, false);
                other.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar")); var before = other.getMainHandItem().copy(); use(other, f.origin, Direction.EAST);
                require(ItemStack.matches(before, other.getMainHandItem()) && inventoryCount(f.actor, cover(1031)) + inventoryCount(other, cover(1031)) == 1, "two removal requests refund and charge only once");
                installRetriever(f.actor, owner, Direction.EAST, takeCover(f.actor, 1031));
                require(!RetrieverCoverState.inverted(installed(owner)) && RetrieverCoverState.rawSample(installed(owner)) == null && RetrieverCoverState.pending(installed(owner)) == 0, "reinstall resets paid cover state");
            } finally { close(other); }
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_retriever")
    public static void b04retriever_saved_sample_paired_reload_and_same_epoch_stale_packet(GameTestHelper h) {
        try (Fixture f = new Fixture(h)) {
            for (String family : FAMILIES) {
                f.level.removeBlockEntity(f.origin); f.set(f.origin, Blocks.AIR.defaultBlockState()); var owner = pipe(f, f.origin, family);
                installRetriever(f.actor, owner, Direction.EAST, cover(1031)); capture(f.actor, owner, payload(Items.DIAMOND, 5, "saved ghost"));
                paidTool(f.actor, owner, Direction.EAST, "screwdriver", 1000, false);
                var saved = owner.saveWithFullMetadata(f.level.registryAccess()); var covers = attachments(owner).savePersistent();
                var fresh = BlockEntity.loadStatic(f.origin, owner.getBlockState(), saved, f.level.registryAccess());
                require(fresh != null && attachments(fresh).savePersistent().equals(covers), "full paid sample/inversion/pending persistence");
                f.level.removeBlockEntity(f.origin); f.level.setBlockEntity(fresh); fresh.setChanged();
                require(!ConveyorCoverHosts.current(f.level, owner), "old saved owner loses world identity");
                // Both server and client owners are new: do not compare revisions across epochs.
                var mirror = fresh.getType().create(f.origin, fresh.getBlockState()); packet(f.level, fresh, mirror);
                require(attachments(mirror).visibleVisuals(true).get(AttachmentSide.EAST).fields().require("inverted").equals("1")
                    && attachments(mirror).attachment(AttachmentSide.EAST).isEmpty(), "real packet contains visuals only, never authority/ghost payload");
                var oldPacket = fresh.getUpdatePacket(); paidTool(f.actor, fresh, Direction.EAST, "crowbar", 10000, false); packet(f.level, fresh, mirror);
                apply(f.level, mirror, oldPacket);
                require(attachments(mirror).visibleVisuals(true).get(AttachmentSide.EAST) == null, "same-epoch older packet cannot resurrect paid cover");
            }
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_retriever")
    public static void b04retriever_unknown_whole_snapshot_cached_io_and_valid_recovery(GameTestHelper h) {
        Fixture f = new Fixture(h); Probe[] probe = new Probe[1]; BlockEntity[] recoveryOwner = new BlockEntity[1]; CompoundTag[] recoveryInput = new CompoundTag[1]; var seq = h.startSequence();
        for (int i = 0; i < FAMILIES.size(); i++) {
            final String family = FAMILIES.get(i); final BlockPos p = f.origin.offset(i * 5, 0, 0);
            seq.thenExecute(() -> {
                var owner = pipe(f, p, family); f.chest(p.west()); f.chest(p.east()); installRetriever(f.actor, owner, Direction.EAST, cover(1031));
                var cached = ConveyorCoverHosts.destination(owner, Direction.WEST); var valid = owner.saveWithoutMetadata(f.level.registryAccess());
                String pipeKey = family.equals("brass") ? "gt6modern_item_pipe" : "gt6modern_catalog_item_pipe";
                // Unknown outer/pipe fields are opaque even when every known field is valid.
                for (boolean outer : new boolean[] {true, false}) {
                    var unknown = valid.copy();
                    (outer ? unknown : unknown.getCompound(pipeKey)).putString("future_extra", "lossless unknown");
                    owner.loadWithComponents(unknown, f.level.registryAccess());
                    require(quarantined(owner) && owner.saveWithoutMetadata(f.level.registryAccess()).equals(unknown), "unknown field alone cannot be normalized away");
                    var componentOnly = new CompoundTag(); componentOnly.put("components", new CompoundTag());
                    owner.loadWithComponents(componentOnly, f.level.registryAccess());
                    require(quarantined(owner) && owner.saveWithoutMetadata(f.level.registryAccess()).equals(unknown), "partial component input cannot replace opaque record");
                    owner.loadWithComponents(new CompoundTag(), f.level.registryAccess());
                    require(quarantined(owner) && owner.saveWithoutMetadata(f.level.registryAccess()).equals(unknown), "empty input cannot release quarantine");
                    var partial = new CompoundTag(); partial.put("gt6modern_attachments", valid.getCompound("gt6modern_attachments").copy());
                    owner.loadWithComponents(partial, f.level.registryAccess());
                    require(quarantined(owner) && owner.saveWithoutMetadata(f.level.registryAccess()).equals(unknown), "cover-only input cannot discard opaque pipe/unknown data");
                    var fresh = owner.getType().create(p, owner.getBlockState()); fresh.loadWithComponents(unknown, f.level.registryAccess());
                    require(quarantined(fresh) && fresh.saveWithoutMetadata(f.level.registryAccess()).equals(unknown), "fresh owner preserves unknown-only input");
                    owner.loadWithComponents(valid, f.level.registryAccess()); require(!quarantined(owner), "full supported replacement repairs unknown-only input");
                }
                var wrongType = valid.copy(); wrongType.putString(pipeKey, "future typed payload");
                owner.loadWithComponents(wrongType, f.level.registryAccess());
                require(quarantined(owner) && owner.saveWithoutMetadata(f.level.registryAccess()).equals(wrongType), "complete wrong-typed input retains incoming record rather than treating it as a partial update");
                owner.loadWithComponents(valid, f.level.registryAccess());
                var partialOwner = owner.getType().create(p, owner.getBlockState());
                partialOwner.loadWithComponents(valid, f.level.registryAccess()); partialOwner.loadWithComponents(new CompoundTag(), f.level.registryAccess());
                require(quarantined(partialOwner) && partialOwner.saveWithoutMetadata(f.level.registryAccess()).equals(valid), "reused paid owner never treats empty update as a fresh empty save");
                var freshEmpty = owner.getType().create(p, owner.getBlockState()); freshEmpty.loadWithComponents(new CompoundTag(), f.level.registryAccess());
                require(!quarantined(freshEmpty), "ordinary fresh empty initialization remains legal");
                var standard = valid.copy(); standard.putString("id", net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(owner.getType()).toString());
                standard.putInt("x", p.getX()); standard.putInt("y", p.getY()); standard.putInt("z", p.getZ()); standard.putBoolean("keepPacked", false);
                var forgeData = new CompoundTag(); forgeData.putString("ordinary_mod_data", "retained"); standard.put("NeoForgeData", forgeData);
                var components = net.minecraft.core.component.DataComponentMap.builder().set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("legal BE component")).build();
                standard.put("components", net.minecraft.core.component.DataComponentMap.CODEC.encodeStart(f.level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), components).getOrThrow());
                var standardOwner = owner.getType().create(p, owner.getBlockState()); standardOwner.loadWithComponents(standard, f.level.registryAccess());
                require(!quarantined(standardOwner) && standardOwner.saveWithoutMetadata(f.level.registryAccess()).getCompound("NeoForgeData").equals(forgeData)
                    && standardOwner.saveWithoutMetadata(f.level.registryAccess()).get("components").equals(standard.get("components")), "legal vanilla metadata, NeoForgeData and components are accepted and retained");
                var opaqueStandard = standard.copy(); opaqueStandard.putString("unknown_future", "also retain components");
                standardOwner.loadWithComponents(opaqueStandard, f.level.registryAccess());
                require(quarantined(standardOwner) && standardOwner.saveWithoutMetadata(f.level.registryAccess()).equals(opaqueStandard), "engine post-save component encoding cannot overwrite opaque raw components");
                standardOwner.loadWithComponents(new CompoundTag(), f.level.registryAccess());
                require(standardOwner.saveWithoutMetadata(f.level.registryAccess()).equals(opaqueStandard), "engine post-load empty components cannot lose opaque data");
                standardOwner.loadWithComponents(standard, f.level.registryAccess());
                require(!quarantined(standardOwner) && standardOwner.saveWithoutMetadata(f.level.registryAccess()).get("components").equals(standard.get("components")), "opaque save followed by valid full restore recovers live components");
                standardOwner.loadWithComponents(valid, f.level.registryAccess());
                var removedStandard = standardOwner.saveWithoutMetadata(f.level.registryAccess());
                require(!removedStandard.contains("NeoForgeData") && !removedStandard.contains("components"), "complete replacement with omitted engine fields removes prior persistent projection");
                var changedStandard = standard.copy(); changedStandard.getCompound("NeoForgeData").putString("ordinary_mod_data", "new value");
                standardOwner.loadWithComponents(changedStandard, f.level.registryAccess());
                require(standardOwner.saveWithoutMetadata(f.level.registryAccess()).getCompound("NeoForgeData").getString("ordinary_mod_data").equals("new value"), "subsequent standard field replacement installs the new value");
                var explicitEmptyStandard = valid.copy(); explicitEmptyStandard.put("NeoForgeData", new CompoundTag());
                standardOwner.loadWithComponents(explicitEmptyStandard, f.level.registryAccess());
                require(standardOwner.saveWithoutMetadata(f.level.registryAccess()).contains("NeoForgeData", Tag.TAG_COMPOUND), "explicit empty engine compound is not confused with an omitted field");
                var historical = valid.copy(); var entries = historical.getCompound("gt6modern_attachments").getList("sides", Tag.TAG_COMPOUND);
                for (int index = 0; index < entries.size(); index++) if (entries.getCompound(index).getString("id").equals("gt6modern:cover_retriever_item")) {
                    var state = entries.getCompound(index).getCompound("state"); state.remove("retriever_schema"); state.remove("pending"); state.putString("mode", "07");
                }
                if (family.equals("brass")) { var state = historical.getCompound(pipeKey); state.putInt("schema_version", 1); state.remove("disabled_inputs"); state.remove("disabled_outputs"); }
                var migrated = owner.getType().create(p, owner.getBlockState()); migrated.loadWithComponents(historical, f.level.registryAccess());
                require(!quarantined(migrated) && installed(migrated).state().require("mode").equals("07")
                    && installed(migrated).state().require("retriever_schema").equals("1"), "supported legacy pipe/cover migrations retain valid old values");
                var bad = valid.copy(); bad.getCompound("gt6modern_attachments").putInt("schema_version", 9876);
                bad.putString("future_unrecognized_whole_record", "must survive save unchanged"); owner.loadWithComponents(bad, f.level.registryAccess());
                require(quarantined(owner) && owner.saveWithoutMetadata(f.level.registryAccess()).equals(bad), "reused owner quarantines WHOLE incoming tag, including unknown outer fields");
                var detached = owner.getType().create(p, owner.getBlockState()); detached.loadWithComponents(bad, f.level.registryAccess());
                require(quarantined(detached) && detached.saveWithoutMetadata(f.level.registryAccess()).equals(bad), "fresh and reused owners preserve identical future snapshot");
                f.actor.gameMode.destroyBlock(p); // NeoForge returns action-handled even if onDestroyedByPlayer refuses.
                require(f.level.getBlockEntity(p) == owner && owner.saveWithoutMetadata(f.level.registryAccess()).equals(bad)
                    && droppedCover(f.level, p, 1031) == 0, "actual player break preserves unreadable paid owner, snapshot and no guessed refund");
                var center = Vec3.atCenterOf(p); var blockState = owner.getBlockState();
                var explosion = new net.minecraft.world.level.Explosion(f.level, null, center.x, center.y, center.z, 1, false, net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
                blockState.onExplosionHit(f.level, p, explosion, (stack, where) -> { }); blockState.getBlock().onBlockExploded(blockState, f.level, p, explosion);
                require(f.level.getBlockEntity(p) == owner && owner.saveWithoutMetadata(f.level.registryAccess()).equals(bad)
                    && droppedCover(f.level, p, 1031) == 0, "real explosion entries preserve opaque record and never refund a guessed paid cover");
                var sample = payload(Items.DIAMOND, 11, "quarantine source"); container(f.level, p.west()).setItem(0, sample.copy());
                long beforeTicks = ticks(owner);
                probe[0] = new Probe(h, 21, tick -> { }, tick -> {
                    require(cached.extractItem(0, 64, false).isEmpty() && cached.getStackInSlot(0).isEmpty()
                        && ItemStack.matches(cached.insertItem(0, sample.copy(), false), sample), "cached IO closes while quarantined");
                    require(owner.saveWithoutMetadata(f.level.registryAccess()).equals(bad) && ticks(owner) == beforeTicks
                        && count(container(f.level, p.east())) == 0 && count(container(f.level, p.west())) == 11, "quarantine disables natural transfer without losing incoming record or external inventory");
                });
                cleanup(h, () -> { if (quarantined(owner)) owner.loadWithComponents(valid, f.level.registryAccess()); });
                // Keep the recovery input alongside the fixture rather than normalizing the corrupt record.
                recoveryOwner[0] = owner; recoveryInput[0] = valid;
            }).thenWaitUntil(() -> { require(probe[0] != null, "prior fixture setup did not create a natural-tick probe"); probe[0].await(); }).thenExecute(() -> {
                var owner = recoveryOwner[0]; owner.loadWithComponents(recoveryInput[0], f.level.registryAccess());
                require(!quarantined(owner) && installed(owner).id().equals(org.gt6modern.core.attachment.AttachmentId.gt6Modern("cover_retriever_item")), "valid complete snapshot restores owner atomically");
                boolean[] moved = {false};
                probe[0] = new Probe(h, 20, tick -> { }, tick -> {
                    if (tick % 20 == 15) moved[0] = true;
                    require(count(container(f.level, p.east())) == (moved[0] ? 11 : 0) && count(container(f.level, p.west())) == (moved[0] ? 0 : 11), "recovered same owner resumes natural phase with original source");
                });
            }).thenWaitUntil(() -> { require(probe[0] != null, "prior fixture setup did not create a natural-tick probe"); probe[0].await(); });
        }
        seq.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1200, batch = "b04_retriever_chunk")
    public static void b04retriever_physical_chunk_unload_two_stage_io_readiness_and_stale_owner(GameTestHelper h) {
        var level = h.getLevel(); var chunk = new ChunkPos(62060, 62060);
        var ticket = TicketType.create("b04_retriever_physical", Comparator.comparingLong(ChunkPos::toLong));
        var base = new BlockPos(chunk.getMinBlockX() + 8, level.getMaxBuildHeight() - 12, chunk.getMinBlockZ() + 8);
        level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
        for (var p : List.of(base, base.west(), base.east(), base.above())) require(level.isEmptyBlock(p), "physical fixture reserved region must be empty");
        level.setBlockAndUpdate(base, Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
        level.setBlockAndUpdate(base.west(), Blocks.CHEST.defaultBlockState()); level.setBlockAndUpdate(base.east(), Blocks.CHEST.defaultBlockState());
        var owner = (BrassItemPipeBlockEntity) level.getBlockEntity(base); var actor = player(level, base);
        installRetriever(actor, owner, Direction.EAST, cover(1031)); capture(actor, owner, payload(Items.DIAMOND, 7, "reload ghost"));
        actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025)); use(actor, base, Direction.UP); require(actor.getMainHandItem().isEmpty(), "paid stop controller");
        var cached = owner.itemHandler(Direction.WEST); long baseline = ticks(owner); var oldChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
        var payload = payload(Items.DIAMOND, 13, "physical original source"); CompoundTag[] covers = new CompoundTag[1]; BlockEntity[] fresh = new BlockEntity[1]; long[] reloadTicks = new long[1]; Probe[] probe = new Probe[1];
        cleanup(h, () -> { close(actor); level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
            for (var p : List.of(base, base.west(), base.east(), base.above())) { level.removeBlockEntity(p); level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()); }
            level.getChunkSource().removeRegionTicket(ticket, chunk, 2, chunk); });
        level.getChunkSource().save(true);
        h.startSequence().thenWaitUntil(() -> visible(level, owner)).thenExecute(() -> level.save(null, true, false)).thenWaitUntil(() -> {
            ready(level, new BlockEntity[] {owner}); require(ticks(owner) > baseline && attachments(owner).hostState().stopped(), "initial natural stopped tick after entity IO drain");
        }).thenExecute(() -> {
            container(level, base.west()).setItem(0, payload.copy()); covers[0] = attachments(owner).savePersistent(); level.getChunkSource().save(true);
            level.getChunkSource().removeRegionTicket(ticket, chunk, 2, chunk);
        }).thenWaitUntil(() -> require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && owner.isRemoved(), "physical chunk absence plus old BE removed"))
          .thenExecuteFor(20, () -> {
            require(cached.getStackInSlot(0).isEmpty() && cached.extractItem(0, 64, false).isEmpty() && ItemStack.matches(cached.insertItem(0, payload.copy(), false), payload), "stale cached pipe IO has no ownership");
            require(RobotArmCoverHosts.adjacent(level, base.west(), Direction.EAST, false, true) == null && level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null, "source resolution does not force-load physically absent chunk");
        }).thenExecute(() -> {
            level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z); fresh[0] = level.getBlockEntity(base);
            require(fresh[0] != null && fresh[0] != owner, "real disk reload creates new owner"); reloadTicks[0] = ticks(fresh[0]); level.getChunkSource().save(true);
        }).thenWaitUntil(() -> { visible(level, fresh[0]); require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) != oldChunk, "replacement chunk identity"); })
          .thenExecute(() -> level.save(null, true, false)).thenWaitUntil(() -> {
            ready(level, new BlockEntity[] {fresh[0]}); require(ticks(fresh[0]) > reloadTicks[0] && attachments(fresh[0]).hostState().stopped(), "new natural stopped tick after replacement entity IO drain");
            require(ItemStack.matches(container(level, base.west()).getItem(0), payload) && count(container(level, base.east())) == 0 && attachments(fresh[0]).savePersistent().equals(covers[0]), "readiness retains original source and exact paid sample/controller");
        }).thenExecute(() -> {
            owner.clearRemoved(); require(!ConveyorCoverHosts.current(level, owner) && cached.extractItem(0, 64, false).isEmpty(), "clearing old removed flag cannot steal replacement ownership"); owner.setRemoved();
            boolean[] resumed = {false}; probe[0] = new Probe(h, 21, tick -> { if (!resumed[0]) { resumed[0] = true; level.setBlockAndUpdate(base.above(), Blocks.REDSTONE_BLOCK.defaultBlockState()); } }, tick -> {
                require(count(container(level, base.west())) == 0 && ItemStack.matches(container(level, base.east()).getItem(0), payload) && pipeCount(fresh[0]) == 0, "natural replacement owner resumes once with original full components");
            });
        }).thenWaitUntil(() -> { require(probe[0] != null, "prior fixture setup did not create a natural-tick probe"); probe[0].await(); }).thenSucceed();
    }
    private static void visible(ServerLevel level, BlockEntity owner) {
        var pos = owner.getBlockPos(); var c = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        require(c != null && c.getBlockEntity(pos) == owner && ConveyorCoverHosts.current(level, owner)
            && c.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING) && level.isPositionEntityTicking(pos), "await same owner ticking visibility before entity IO drain");
    }

    /** Endpoint guard only: an actually FULL-only owner is not claimed to naturally tick. */
    @GameTest(template = TEMPLATE, timeoutTicks = 900, batch = "b04_retriever_endpoint_boundary")
    public static void b04retriever_full_owner_missing_half_after_physical_eviction_never_force_loads(GameTestHelper helper) {
        var level = helper.getLevel(); var ownerChunk = new ChunkPos(62070, 62070); var neighborChunk = new ChunkPos(62071, 62070);
        var ticket = TicketType.create("b04_retriever_absent_endpoint", Comparator.comparingLong(ChunkPos::toLong));
        var pos = new BlockPos(ownerChunk.getMinBlockX() + 14, level.getMaxBuildHeight() - 12, ownerChunk.getMinBlockZ() + 8); var adjacent = pos.east(); var partner = adjacent.east();
        level.getChunkSource().addRegionTicket(ticket, ownerChunk, 0, ownerChunk); level.getChunkSource().addRegionTicket(ticket, neighborChunk, 0, neighborChunk);
        level.getChunk(ownerChunk.x, ownerChunk.z); level.getChunk(neighborChunk.x, neighborChunk.z);
        require(level.isEmptyBlock(pos) && level.isEmptyBlock(adjacent) && level.isEmptyBlock(partner), "FULL boundary fixture must be empty");
        var actor = player(level, pos); level.setBlockAndUpdate(pos, Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState()); var owner = level.getBlockEntity(pos); level.setBlockAndUpdate(pos.west(), Blocks.CHEST.defaultBlockState());
        var right = Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.SOUTH)
            .setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.RIGHT);
        require(adjacent.relative(net.minecraft.world.level.block.ChestBlock.getConnectedDirection(right)).equals(partner), "paired chest straddles exact chunk boundary");
        level.setBlock(adjacent, right, 2); level.setBlock(partner, right.setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.LEFT), 2);
        var oldTarget = level.getBlockEntity(partner); installRetriever(actor, owner, Direction.EAST, cover(1031));
        var payload = payload(Items.DIAMOND, 9, "FULL-only original raw3"); container(level, pos.west()).setItem(3, payload.copy());
        var covers = attachments(owner).savePersistent(); BlockEntity[] currentOwner = {owner};
        cleanup(helper, () -> {
            close(actor); level.getChunk(ownerChunk.x, ownerChunk.z); level.getChunk(neighborChunk.x, neighborChunk.z);
            for (BlockPos p : List.of(pos, pos.west(), adjacent, partner)) { level.removeBlockEntity(p); level.setBlock(p, Blocks.AIR.defaultBlockState(), 2); }
            level.getChunkSource().removeRegionTicket(ticket, ownerChunk, 0, ownerChunk); level.getChunkSource().removeRegionTicket(ticket, neighborChunk, 0, neighborChunk);
        });
        var firstView = RobotArmCoverHosts.adjacent(level, adjacent, Direction.WEST, false, false);
        var secondView = RobotArmCoverHosts.adjacent(level, partner, Direction.EAST, false, true);
        require(firstView != null && secondView != null && firstView.owners().equals(java.util.Set.of(level.getBlockEntity(adjacent), oldTarget))
            && firstView.owners().equals(secondView.owners()) && !RobotArmCoverHosts.disjoint(firstView, secondView), "real double chest two views share both physical owners and reject self-transfer");
        level.getChunkSource().save(true);
        // A retained FULL ticket also retains adjacent generation dependencies. Physically
        // evict both first, then restore only the owner to build a genuine absent-half boundary.
        level.getChunkSource().removeRegionTicket(ticket, ownerChunk, 0, ownerChunk);
        level.getChunkSource().removeRegionTicket(ticket, neighborChunk, 0, neighborChunk);
        helper.startSequence().thenWaitUntil(() -> {
            require(level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z) == null, "eviction stage: original owner chunk still FULL-available");
            require(level.getChunkSource().getChunkNow(neighborChunk.x, neighborChunk.z) == null, "eviction stage: original neighbor chunk still FULL-available");
            require(owner.isRemoved(), "eviction stage: original owner BE not physically removed");
            require(oldTarget.isRemoved(), "eviction stage: original chest partner BE not physically removed");
        }).thenExecute(() -> {
            level.getChunkSource().addRegionTicket(ticket, ownerChunk, 0, ownerChunk); level.getChunk(ownerChunk.x, ownerChunk.z);
            require(level.getBlockEntity(pos) instanceof BrassItemPipeBlockEntity fresh && fresh != owner, "restore only the original saved owner chunk into a new instance");
            currentOwner[0] = level.getBlockEntity(pos);
            level.getChunkSource().save(true);
        }).thenWaitUntil(() -> {
            require(ConveyorCoverHosts.current(level, currentOwner[0]), "owner-only reload stage: replacement owner not FULL/current");
            require(level.getChunkSource().getChunkNow(neighborChunk.x, neighborChunk.z) == null, "owner-only reload stage: neighbor unexpectedly FULL-loaded");
            require(oldTarget.isRemoved(), "owner-only reload stage: original partner cannot regain ownership");
            require(attachments(currentOwner[0]).savePersistent().equals(covers)
                && ItemStack.matches(container(level, pos.west()).getItem(3), payload), "owner-only restore retains paid configuration and original source components");
        }).thenExecuteFor(45, () -> {
            var chunk = level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z);
            require(chunk != null && !chunk.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING), "guard fixture remains FULL-only, not natural-tick evidence");
            require(level.getChunkSource().getChunkNow(neighborChunk.x, neighborChunk.z) == null, "neighbor absent before resolution");
            for (boolean designated : new boolean[] {false, true}) for (boolean extracting : new boolean[] {false, true})
                require(RobotArmCoverHosts.adjacent(level, adjacent, Direction.WEST, designated, extracting) == null, "all endpoint modes refuse the missing partner of a still-loaded chest without force-loading it");
            require(level.getChunkSource().getChunkNow(neighborChunk.x, neighborChunk.z) == null && ItemStack.matches(container(level, pos.west()).getItem(3), payload), "resolver neither loads neighbor nor mutates source");
        }).thenExecute(() -> {
            level.getChunkSource().addRegionTicket(ticket, neighborChunk, 0, neighborChunk); level.getChunk(neighborChunk.x, neighborChunk.z);
            require(level.getBlockEntity(partner) != oldTarget && RobotArmCoverHosts.adjacent(level, adjacent, Direction.WEST, true, false) != null, "restored endpoint belongs to a fresh actual owner");
            require(ItemStack.matches(container(level, pos.west()).getItem(3), payload) && count(container(level, adjacent)) == 0, "resolver-only restoration preserves source and empty target");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 150, batch = "b04_retriever")
    public static void b04retriever_actual_secondary_use_tools_samples_and_event_denials(GameTestHelper h) {
        try (Fixture f = new Fixture(h)) {
            var owner = pipe(f, f.origin, "brass"); installRetriever(f.actor, owner, Direction.EAST, cover(1031));
            f.actor.setShiftKeyDown(true); var sample = payload(Items.DIAMOND, 9, "secondary ghost"); f.actor.setItemInHand(InteractionHand.MAIN_HAND, sample.copy());
            require(use(f.actor, f.origin, Direction.EAST).consumesAction() && ItemStack.matches(f.actor.getMainHandItem(), sample)
                && ItemStack.matches(RetrieverCoverSamples.read(installed(owner), f.level.registryAccess()).orElseThrow(), sample.copyWithCount(1)), "actual secondary gameMode dispatch captures ghost without payment");
            var saved = attachments(owner).savePersistent(); var second = payload(Items.IRON_INGOT, 12, "secondary existing sample"); f.actor.setItemInHand(InteractionHand.MAIN_HAND, second.copy());
            require(use(f.actor, f.origin, Direction.EAST).consumesAction() && ItemStack.matches(second, f.actor.getMainHandItem())
                && attachments(owner).savePersistent().equals(saved), "configured sample still consumes secondary click without overwrite/debit");
            paidTool(f.actor, owner, Direction.EAST, "screwdriver", 1000, true);
            require(RetrieverCoverState.inverted(installed(owner)), "actual secondary screwdriver pays1000 and toggles");
            paidTool(f.actor, owner, Direction.EAST, "softhammer", 10000, true);
            require(RetrieverCoverState.inverted(installed(owner)) && RetrieverCoverState.rawSample(installed(owner)) == null, "actual secondary soft hammer pays10000 and clears only sample");
            saved = attachments(owner).savePersistent(); paidTool(f.actor, owner, Direction.EAST, "magnifying_glass", 1, true);
            require(attachments(owner).savePersistent().equals(saved), "actual secondary magnifier pays1 but cannot mutate config");
            for (String role : List.of("screwdriver", "softhammer", "magnifying_glass", "crowbar", "sample")) {
                for (boolean canceled : new boolean[] {false, true}) {
                    f.actor.setShiftKeyDown(true); f.actor.setItemInHand(InteractionHand.MAIN_HAND, role.equals("sample") ? sample.copy() : tool(role));
                    var before = f.actor.getMainHandItem().copy(); var state = attachments(owner).savePersistent();
                    var denial = new B04RobotArmCoverLifecycleGameTests.RobotRouteDenial(f.actor, f.origin, canceled);
                    net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(denial);
                    try { use(f.actor, f.origin, Direction.EAST); } finally { net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(denial); }
                    require(denial.observed && ItemStack.matches(before, f.actor.getMainHandItem()) && attachments(owner).savePersistent().equals(state), "real DENY/cancel defeats secondary route for " + role);
                }
                f.actor.setGameMode(GameType.ADVENTURE); f.actor.setShiftKeyDown(true);
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, role.equals("sample") ? sample.copy() : tool(role)); var before = f.actor.getMainHandItem().copy(); var state = attachments(owner).savePersistent();
                use(f.actor, f.origin, Direction.EAST);
                require(ItemStack.matches(before, f.actor.getMainHandItem()) && attachments(owner).savePersistent().equals(state), "secondary routing does not grant build authority " + role);
                f.actor.setGameMode(GameType.SURVIVAL);
            }
            f.actor.setShiftKeyDown(false); f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025)); use(f.actor, f.origin, Direction.UP); require(f.actor.getMainHandItem().isEmpty(), "paid unrelated cover fixture");
            var observed = new RoutedEventObserver(f.actor, f.origin); net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(observed);
            try {
                for (Direction face : List.of(Direction.UP, Direction.SOUTH)) {
                    f.actor.setShiftKeyDown(true); f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); var before = f.actor.getMainHandItem().copy(); var state = attachments(owner).savePersistent();
                    observed.event = null; use(f.actor, f.origin, face);
                    require(observed.event != null && observed.event.getUseBlock().isDefault() && ItemStack.matches(before, f.actor.getMainHandItem())
                        && attachments(owner).savePersistent().equals(state), "other-cover/uncovered secondary face never gains Retriever block override");
                }
            } finally { net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(observed); }
            paidTool(f.actor, owner, Direction.EAST, "crowbar", 10000, true);
            require(attachments(owner).attachment(AttachmentSide.EAST).isEmpty() && inventoryCount(f.actor, cover(1031)) == 1, "actual secondary crowbar pays10000 and returns exactly one");
        }
        h.succeed();
    }
    public static final class RoutedEventObserver {
        private final net.minecraft.server.level.ServerPlayer player; private final BlockPos pos;
        net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event;
        RoutedEventObserver(net.minecraft.server.level.ServerPlayer player, BlockPos pos) { this.player = player; this.pos = pos; }
        @net.neoforged.bus.api.SubscribeEvent
        public void observe(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock incoming) {
            if (incoming.getEntity() == player && incoming.getPos().equals(pos)) event = incoming;
        }
    }

    static boolean quarantined(BlockEntity owner) { return owner instanceof BrassItemPipeBlockEntity p ? p.hasUnreadableRetrieverSnapshot() : ((CatalogTransportBlockEntity) owner).hasUnreadableRetrieverSnapshot(); }
    private static void packet(ServerLevel level, BlockEntity owner, BlockEntity mirror) { apply(level, mirror, owner.getUpdatePacket()); }
    private static void apply(ServerLevel level, BlockEntity mirror, net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> rawPacket) {
        if (!(rawPacket instanceof net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet))
            throw new IllegalStateException("Expected real block entity update packet");
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), level.registryAccess());
        try { net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.STREAM_CODEC.encode(buffer, packet);
            mirror.onDataPacket(null, net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.STREAM_CODEC.decode(buffer), level.registryAccess());
        } finally { buffer.release(); }
    }
}
