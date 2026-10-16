// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Native authority, tools and physical unload. Two embedded ServerPlayers are not TCP clients. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ConveyorCoverLifecycleGameTests {
    private B04ConveyorCoverLifecycleGameTests() { }

    /** Actual server packet factory and codec, without claiming a connected TCP client. */
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_conveyor")
    public static void b04conveyor_all_tiers_real_update_packet_install_direction_remove(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (String id : List.of(DRAWER, "gt6modern:machine/battery_box/10080939",
                    "gt6modern:transport/item_pipe/25003", "brass")) {
                for (var tier : TIERS) {
                    f.level.removeBlockEntity(f.origin); f.set(f.origin, Blocks.AIR.defaultBlockState());
                    f.set(f.origin, id.equals("brass")
                        ? org.gt6modern.neoforge.registration.Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState() : state(id));
                    var owner = f.level.getBlockEntity(f.origin);
                    require(owner instanceof SideAttachmentHost, "actual packet host " + id);
                    var mirror = owner.getType().create(f.origin, owner.getBlockState());
                    require(mirror instanceof SideAttachmentHost, "actual packet receiver " + id);
                    install(f.actor, owner, Direction.EAST, cover(tier.meta()), tier.meta());
                    assertPacketVisual(f.level, owner, mirror, tier.meta(), !ConveyorCoverHosts.isItemPipe(owner));
                    var initial = owner.getType().create(f.origin, owner.getBlockState());
                    initial.handleUpdateTag(owner.getUpdateTag(f.level.registryAccess()), f.level.registryAccess());
                    require(((SideAttachmentHost) initial).attachments().visibleVisuals(true)
                        .equals(((SideAttachmentHost) mirror).attachments().visibleVisuals(true)), "initial tag and packet visuals disagree");
                    f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver"));
                    use(f.actor, f.origin, Direction.EAST);
                    assertPacketVisual(f.level, owner, mirror, tier.meta(), false);
                    f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar"));
                    use(f.actor, f.origin, Direction.EAST);
                    assertPacketVisual(f.level, owner, mirror, -1, false);
                }
            }
        }
        helper.succeed();
    }

    private static void assertPacketVisual(net.minecraft.server.level.ServerLevel level, BlockEntity owner,
            BlockEntity mirror, int meta, boolean outward) {
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), level.registryAccess());
        try {
            var rawPacket = owner.getUpdatePacket();
            require(rawPacket instanceof net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket, "real BE update packet missing");
            var packet = (net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket) rawPacket;
            net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.STREAM_CODEC.encode(buffer, packet);
            var decoded = net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.STREAM_CODEC.decode(buffer);
            mirror.onDataPacket(null, decoded, level.registryAccess());
        } finally { buffer.release(); }
        var component = ((SideAttachmentHost) mirror).attachments();
        var visual = component.visibleVisuals(true).get(AttachmentSide.EAST);
        if (meta < 0) require(visual == null, "removed Conveyor remains in client packet projection");
        else require(visual != null && visual.id().equals(AttachmentId.gt6Modern("cover_conveyor_" + meta))
            && visual.fields().require("outward").equals(outward ? "1" : "0"), "real packet did not update outward/identity " + meta);
        require(component.attachment(AttachmentSide.EAST).isEmpty(), "compact visual packet created authoritative attachment state");
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_conveyor")
    public static void b04conveyor_two_server_players_install_remove_once_and_permissions(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var host = f.machine(f.origin, DRAWER); var other = player(f.level, f.origin);
            try {
                var first = cover(12049).copyWithCount(2); var second = cover(12049).copyWithCount(2);
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, first); other.setItemInHand(InteractionHand.MAIN_HAND, second);
                use(f.actor, f.origin, Direction.EAST); use(other, f.origin, Direction.EAST);
                require(first.getCount() == 1 && second.getCount() == 2, "two actual ServerPlayers install one paid cover");
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar")); other.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar"));
                var a = f.actor.getMainHandItem().copy(); var b = other.getMainHandItem().copy();
                use(f.actor, f.origin, Direction.EAST); use(other, f.origin, Direction.EAST);
                assertWork(a, f.actor.getMainHandItem(), "crowbar", 10000);
                require(ItemStack.matches(b, other.getMainHandItem()) && host.attachments().attachment(AttachmentSide.EAST).isEmpty(), "losing crowbar request cannot charge or remove twice");
                require(inventoryCount(f.actor, cover(12049)) + inventoryCount(other, cover(12049)) == 1, "cover returned exactly once across both players");
                for (int denied = 0; denied < 3; denied++) {
                    other.setGameMode(denied == 1 ? GameType.SPECTATOR : GameType.SURVIVAL);
                    other.getAbilities().mayBuild = denied != 2;
                    other.setPos(Vec3.atCenterOf(f.origin).add(denied == 0 ? 20 : 0, 0, 1));
                    var held = cover(12049); other.setItemInHand(InteractionHand.MAIN_HAND, held); use(other, f.origin, Direction.EAST);
                    require(held.getCount() == 1 && host.attachments().attachment(AttachmentSide.EAST).isEmpty(), "far/spectator/mayBuild denial must preserve payment " + denied);
                }
            } finally { close(other); }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_conveyor")
    public static void b04conveyor_tool_remaining_work_and_reinstall_direction_reset(GameTestHelper helper) {
        for (String id : List.of(DRAWER, "gt6modern:machine/storage_item/8000190", "gt6modern:machine/storage_item/8201")) {
        try (Fixture f = new Fixture(helper)) {
            var host = f.machine(f.origin, id);
            Direction face = host.hopper() == null ? Direction.EAST : Direction.UP;
            Direction reinstallFace = host.hopper() == null ? Direction.WEST : Direction.UP;
            install(f.actor, host, face, cover(12049), 12049);
            for (long remaining : new long[] {1, 9}) {
                var insufficient = worn("screwdriver", remaining); f.actor.setItemInHand(InteractionHand.MAIN_HAND, insufficient); var before = insufficient.copy();
                use(f.actor, f.origin, face); require(outward(host, face) && ItemStack.matches(before, f.actor.getMainHandItem()), "unbroken tool below required ten wear must refuse");
            }
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, worn("screwdriver", 10)); var before = f.actor.getMainHandItem().copy();
            use(f.actor, f.origin, face); require(!outward(host, face), "exactly ten wear must change direction"); assertWork(before, f.actor.getMainHandItem(), "screwdriver", 1000);
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, worn("crowbar", 99)); before = f.actor.getMainHandItem().copy();
            use(f.actor, f.origin, face); require(host.attachments().attachment(AttachmentDirections.attachmentSide(face)).isPresent(), "insufficient crowbar must retain cover on " + id);
            require(!outward(host, face) && ItemStack.matches(before, f.actor.getMainHandItem()) && inventoryCount(f.actor, cover(12049)) == 0, "crowbar below hundred wear cannot remove");
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, worn("crowbar", 100)); before = f.actor.getMainHandItem().copy(); use(f.actor, f.origin, face);
            assertWork(before, f.actor.getMainHandItem(), "crowbar", 10000); require(host.attachments().attachment(AttachmentDirections.attachmentSide(face)).isEmpty() && inventoryCount(f.actor, cover(12049)) == 1, "one paid identity returned");
            use(f.actor, f.origin, face); require(inventoryCount(f.actor, cover(12049)) == 1, "repeat use never returns a second paid cover");
            ItemStack returned = takeCover(f.actor, 12049); install(f.actor, host, reinstallFace, returned, 12049);
            require(outward(host, reinstallFace), "removed inward cover item must reinstall ordinary default OUT");
        }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_conveyor")
    public static void b04conveyor_rotated_bookshelf_center_retains_paid_tool_access(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var host = f.machine(f.origin, "gt6modern:machine/storage_item/7000226");
            install(f.actor, host, Direction.EAST, cover(12049), 12049);
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("wrench"));
            var before = f.actor.getMainHandItem().copy(); use(f.actor, f.origin, Direction.EAST);
            assertWork(before, f.actor.getMainHandItem(), "wrench", 10000);
            require(host.getBlockState().getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) == Direction.EAST,
                "real wrench must put the retained EAST cover on the bookshelf front");
            require(!host.canInstallAttachment(AttachmentSide.EAST) && outward(host, Direction.EAST), "rotation retains paid cover without opening a new legal face");
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, worn("screwdriver", 9)); before = f.actor.getMainHandItem().copy();
            use(f.actor, f.origin, Direction.EAST);
            require(outward(host, Direction.EAST) && ItemStack.matches(before, f.actor.getMainHandItem()), "center book-slot click must refuse insufficient screwdriver wear");
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, worn("screwdriver", 10)); before = f.actor.getMainHandItem().copy();
            use(f.actor, f.origin, Direction.EAST); assertWork(before, f.actor.getMainHandItem(), "screwdriver", 1000);
            require(!outward(host, Direction.EAST), "center book-slot click must reach Conveyor screwdriver");
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, worn("crowbar", 99)); before = f.actor.getMainHandItem().copy();
            use(f.actor, f.origin, Direction.EAST);
            require(host.attachments().attachment(AttachmentSide.EAST).isPresent() && ItemStack.matches(before, f.actor.getMainHandItem())
                && inventoryCount(f.actor, cover(12049)) == 0, "center book-slot click must refuse insufficient crowbar wear without refund");
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, worn("crowbar", 100)); before = f.actor.getMainHandItem().copy();
            use(f.actor, f.origin, Direction.EAST); assertWork(before, f.actor.getMainHandItem(), "crowbar", 10000);
            require(host.attachments().attachment(AttachmentSide.EAST).isEmpty() && inventoryCount(f.actor, cover(12049)) == 1, "center book-slot paid recovery returns exactly one identity");
            use(f.actor, f.origin, Direction.EAST);
            require(inventoryCount(f.actor, cover(12049)) == 1, "repeated book-slot click cannot duplicate recovered cover");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "b04_conveyor")
    public static void b04conveyor_legacy_chest_all_tiers_require_full_paid_recovery(GameTestHelper helper) {
        Fixture f = new Fixture(helper); MachineBlockEntity[] restored = new MachineBlockEntity[1];
        net.minecraft.nbt.CompoundTag[] savedCovers = new net.minecraft.nbt.CompoundTag[1];
        var target = f.chest(f.origin.east()); var sequence = helper.startSequence();
        for (var tier : TIERS) {
            sequence.thenExecute(() -> {
                f.actor.getInventory().clearContent();
                f.level.removeBlockEntity(f.origin);
                var original = f.machine(f.origin, "gt6modern:machine/storage_item/0177");
                original.chest().setItem(0, named(Items.DIAMOND, 5, "legacy-chest-" + tier.meta()));
                var legacy = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
                legacy.install(AttachmentSide.EAST, Gt6Attachments.REGISTRY.require(AttachmentId.gt6Modern("cover_conveyor_" + tier.meta())).defaultAttachment());
                savedCovers[0] = legacy.savePersistent();
                var tag = original.saveWithFullMetadata(f.level.registryAccess());
                tag.getCompound("gt6modern_machine").put("covers", savedCovers[0].copy());
                var decoded = BlockEntity.loadStatic(f.origin, original.getBlockState(), tag, f.level.registryAccess());
                require(decoded instanceof MachineBlockEntity, "actual old Chest NBT must load " + tier.meta());
                f.level.removeBlockEntity(f.origin); f.level.setBlockEntity(decoded); decoded.setChanged();
                restored[0] = (MachineBlockEntity) decoded;
                require(!ConveyorCoverHosts.supports(restored[0]) && restored[0].attachments().attachment(AttachmentSide.EAST).isEmpty(), "old Chest paid Conveyor must remain outside live policy");
            }).thenIdle(3).thenExecute(() -> {
                var host = restored[0];
                require(host.observedServerTicks() > 0 && count(host.chest()) == 5 && count(target) == 0, "old Chest Conveyor must stay inactive on real ordinary ticks " + tier.meta());
                require(host.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers").equals(savedCovers[0]), "old paid identity/direction remain persisted before recovery");
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, worn("crowbar", 99)); var before = f.actor.getMainHandItem().copy();
                use(f.actor, f.origin, Direction.EAST);
                require(ItemStack.matches(before, f.actor.getMainHandItem()) && inventoryCount(f.actor, cover(tier.meta())) == 0
                    && host.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers").equals(savedCovers[0]), "99-wear old Chest recovery must refuse without debit or refund " + tier.meta());
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, worn("crowbar", 100)); before = f.actor.getMainHandItem().copy();
                use(f.actor, f.origin, Direction.EAST); assertWork(before, f.actor.getMainHandItem(), "crowbar", 10000);
                require(inventoryCount(f.actor, cover(tier.meta())) == 1, "100-wear old Chest recovery returns exact tier once");
                var after = host.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers");
                var empty = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { }); empty.loadPersistent(after);
                require(empty.attachment(AttachmentSide.EAST).isEmpty(), "returned paid identity cannot remain in persisted recovery slot");
                before = f.actor.getMainHandItem().copy(); use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
                require(ItemStack.matches(before, f.actor.getMainHandItem()) && inventoryCount(f.actor, cover(tier.meta())) == 1
                    && count(host.chest()) == 5 && count(target) == 0, "duplicate old Chest recovery must not charge, duplicate or move contents");
                var returned = takeCover(f.actor, tier.meta()); f.actor.setItemInHand(InteractionHand.MAIN_HAND, returned);
                use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
                require(returned.getCount() == 1 && host.attachments().attachment(AttachmentSide.EAST).isEmpty(), "paid recovery must not permit new Chest Conveyor installation");
            });
        }
        sequence.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 130, batch = "b04_conveyor")
    public static void b04conveyor_rejects_illegal_faces_and_unsupported_new_hosts(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (String id : List.of("gt6modern:machine/storage_item/0177", "gt6modern:machine/storage_item/32709",
                    "gt6modern:machine/storage_item/8700229", "gt6modern:machine/storage_item/32751", "gt6modern:machine/basic_processing/20021", "gt6modern:machine/energy_converter/10040")) {
                f.level.removeBlockEntity(f.origin); f.set(f.origin, state(id)); var owner = f.level.getBlockEntity(f.origin);
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(12049)); use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
                require(f.actor.getMainHandItem().getCount() == 1, "unsupported host charged cover " + id);
                if (owner instanceof SideAttachmentHost host) require(host.attachments().attachment(AttachmentSide.EAST).isEmpty(), "unsupported host installed Conveyor " + id);
            }
            for (String id : List.of(DRAWER, "gt6modern:machine/storage_item/7000226", "gt6modern:machine/storage_item/8000190", "gt6modern:machine/storage_item/8200191")) {
                f.level.removeBlockEntity(f.origin); var host = f.machine(f.origin, id);
                for (Direction side : Direction.values()) if (!host.canInstallAttachment(AttachmentDirections.attachmentSide(side))) {
                    var held = cover(12049); f.actor.setItemInHand(InteractionHand.MAIN_HAND, held); use(f.actor, f.origin, side); f.actor.closeContainer();
                    require(held.getCount() == 1 && host.attachments().attachment(AttachmentDirections.attachmentSide(side)).isEmpty(), "invalid native face accepted " + id + " " + side);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 150, batch = "b04_conveyor")
    public static void b04conveyor_all_six_faces_use_neighbour_opposite(GameTestHelper helper) {
        Fixture f = new Fixture(helper); Probe[] p = new Probe[1]; var sequence = helper.startSequence();
        for (Direction side : Direction.values()) {
            sequence.thenExecute(() -> {
                f.level.removeBlockEntity(f.origin); var host = f.machine(f.origin, LOCKER); var chest = f.chest(f.origin.relative(side)); chest.clearContent();
                install(f.actor, host, side, cover(12049), 12049); boolean[] seeded = {false};
                p[0] = new Probe(helper, 2, tick -> { if (!seeded[0]) { seeded[0] = true; host.locker().setItem(3, named(Items.DIAMOND_HELMET, 1, side.getName())); } }, tick -> { });
            }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> require(container(f.level, f.origin.relative(side)).getItem(0).is(Items.DIAMOND_HELMET), "six-direction native movement " + side));
        }
        sequence.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_conveyor")
    public static void b04conveyor_different_install_ages_same_global_phase(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var first = f.machine(f.origin, DRAWER); var firstOut = f.chest(f.origin.east());
        var second = f.machine(f.origin.south(2), DRAWER); var secondOut = f.chest(f.origin.south(2).east());
        install(f.actor, first, Direction.EAST, cover(12045), 12045); Probe[] p = new Probe[1];
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            install(f.actor, second, Direction.EAST, cover(12045), 12045); int[] expected = {0}; boolean[] seeded = {false};
            p[0] = new Probe(helper, 34, tick -> {
                if (!seeded[0]) { seeded[0] = true; for (int slot = 0; slot < 3; slot++) { first.drawer().setItem(slot, new ItemStack(Items.STONE, 64)); second.drawer().setItem(slot, new ItemStack(Items.STONE, 64)); } }
            }, tick -> {
                if (Math.floorMod(tick, 16) == 0) expected[0] += 64;
                require(count(firstOut) == expected[0] && count(secondOut) == expected[0], "separate install ages must share exact server boundary");
                require(count(first.drawer()) + count(firstOut) == 192 && count(second.drawer()) + count(secondOut) == 192, "per-host conservation");
            });
        }).thenWaitUntil(() -> p[0].await()).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_conveyor")
    public static void b04conveyor_all_tier_saved_directions_and_paid_unsupported_recovery(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (var tier : TIERS) {
                f.level.removeBlockEntity(f.origin); var original = f.machine(f.origin, DRAWER); install(f.actor, original, Direction.EAST, cover(tier.meta()), tier.meta());
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); use(f.actor, f.origin, Direction.EAST);
                var saved = original.saveWithFullMetadata(f.level.registryAccess());
                var loaded = BlockEntity.loadStatic(f.origin, original.getBlockState(), saved, f.level.registryAccess());
                require(loaded instanceof MachineBlockEntity, "native BE NBT decode"); f.level.removeBlockEntity(f.origin); f.level.setBlockEntity(loaded);
                require(!outward(loaded, Direction.EAST) && ((SideAttachmentHost) loaded).attachments().savePersistent().equals(original.attachments().savePersistent()), "saved identity/direction/full attachment state " + tier.meta());
            }
            f.level.removeBlockEntity(f.origin); var unsupported = f.machine(f.origin, "gt6modern:machine/basic_processing/20021");
            // Historical save input, not a new installation or a synthetic tick.
            var paid = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
            paid.install(AttachmentSide.EAST, Gt6Attachments.REGISTRY.require(AttachmentId.gt6Modern("cover_conveyor_12049")).defaultAttachment());
            var saved = unsupported.saveWithFullMetadata(f.level.registryAccess()); saved.getCompound("gt6modern_machine").put("covers", paid.savePersistent());
            var restored = (MachineBlockEntity) BlockEntity.loadStatic(f.origin, unsupported.getBlockState(), saved, f.level.registryAccess());
            f.level.removeBlockEntity(f.origin); f.level.setBlockEntity(restored);
            require(!ConveyorCoverHosts.supports(restored) && restored.attachments().attachment(AttachmentSide.EAST).isPresent(), "unsupported paid cover preserved recovery-only");
            f.actor.getInventory().clearContent(); f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar")); var before = f.actor.getMainHandItem().copy();
            use(f.actor, f.origin, Direction.EAST); assertWork(before, f.actor.getMainHandItem(), "crowbar", 10000);
            before = f.actor.getMainHandItem().copy(); use(f.actor, f.origin, Direction.EAST); require(ItemStack.matches(before, f.actor.getMainHandItem()) && inventoryCount(f.actor, cover(12049)) == 1, "historical recovery exactly once");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_conveyor")
    public static void b04conveyor_duplicate_break_never_duplicates_paid_cover(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var host = f.machine(f.origin, DRAWER); install(f.actor, host, Direction.EAST, cover(12049), 12049);
        f.level.destroyBlock(f.origin, true); f.level.destroyBlock(f.origin, true);
        int count = f.level.getEntitiesOfClass(ItemEntity.class, new AABB(f.origin).inflate(2)).stream().filter(e -> e.getItem().is(cover(12049).getItem())).mapToInt(e -> e.getItem().getCount()).sum();
        require(count == 1, "duplicate break must return exactly one paid tier item"); helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1300, batch = "b04_conveyor_unload")
    public static void b04conveyor_physical_owner_unload_stale_handler_reload_resume(GameTestHelper helper) {
        var level = helper.getLevel(); var base = new BlockPos(960000, 200, 960000); var chunk = new ChunkPos(base);
        var ticket = TicketType.create("b04_conveyor_native_eviction", Comparator.comparingLong(ChunkPos::toLong));
        level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
        var oldChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z); var actor = player(level, base);
        var host = machine(level, base, DRAWER); level.setBlockAndUpdate(base.east(), Blocks.CHEST.defaultBlockState());
        install(actor, host, Direction.EAST, cover(12046), 12046); actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025)); use(actor, base, Direction.UP);
        ItemStack payload = named(Items.DIAMOND, 13, "physical Conveyor save"); host.drawer().setItem(0, payload.copy());
        var held = host.itemHandler(Direction.EAST); net.minecraft.nbt.CompoundTag[] covers = new net.minecraft.nbt.CompoundTag[1]; boolean[] retained = {true};
        cleanup(helper, () -> {
            close(actor); level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
            for (BlockPos pos : List.of(base, base.east(), base.above())) { level.removeBlockEntity(pos); level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()); }
            level.getChunkSource().removeRegionTicket(ticket, chunk, 2, chunk); retained[0] = false;
        });
        Probe[] p = new Probe[1];
        helper.startSequence().thenWaitUntil(() -> {
            var loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
            require(ItemStack.matches(host.drawer().getItem(0), payload) && count(container(level, base.east())) == 0,
                "initial controller-off readiness preserves all source components and empty target");
            require(loaded != null && loaded.getBlockEntity(base) == host && !host.isRemoved()
                && loaded.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                && level.areEntitiesLoaded(chunk.toLong()) && host.observedServerTicks() > 0,
                "waiting initial owner first ordinary controller-off tick");
            require(host.attachments().hostState().stopped(), "initial ordinary tick must resolve real controller off");
        }).thenExecute(() -> {
            covers[0] = host.attachments().savePersistent();
            level.getChunkSource().save(true); level.getChunkSource().removeRegionTicket(ticket, chunk, 2, chunk); retained[0] = false;
        }).thenWaitUntil(() -> require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && host.isRemoved(), "waiting physical owner eviction"))
            .thenExecuteFor(20, () -> {
                require(held.extractItem(0, 64, false).isEmpty() && held.getStackInSlot(0).isEmpty(), "stale unloaded handler remains active");
                require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null, "stale handler force-loaded owner");
            }).thenExecute(() -> {
                level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); retained[0] = true; level.getChunk(chunk.x, chunk.z);
            }).thenWaitUntil(() -> {
                var loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
                require(loaded != null && loaded.getBlockEntity(base) instanceof MachineBlockEntity fresh && fresh != host,
                    "fresh actual owner after physical reload");
                var fresh = (MachineBlockEntity) loaded.getBlockEntity(base);
                // A synchronous FULL chunk is not yet eligible for an ordinary block-entity tick.
                // Keep the real controller off throughout readiness, including its first actual tick.
                require(ItemStack.matches(fresh.drawer().getItem(0), payload) && count(container(level, base.east())) == 0,
                    "paused reload readiness must preserve all source components and empty target");
                require(!fresh.isRemoved() && loaded.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                    && level.areEntitiesLoaded(chunk.toLong()) && fresh.observedServerTicks() > 0,
                    "waiting paused fresh owner ordinary tick: status=" + loaded.getFullStatus()
                        + " entities=" + level.areEntitiesLoaded(chunk.toLong()) + " hostTicks=" + fresh.observedServerTicks());
                require(fresh.attachments().hostState().stopped(), "first actual reloaded tick must retain controller-off state");
            }).thenExecute(() -> {
                var fresh = (MachineBlockEntity) level.getBlockEntity(base);
                require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) != oldChunk, "physical reload must create a different LevelChunk");
                require(fresh.attachments().savePersistent().equals(covers[0]), "fresh chunk retains exact paid direction/control and stopped host tag");
                require(ItemStack.matches(fresh.drawer().getItem(0), payload) && count(container(level, base.east())) == 0, "physical reload must retain stopped source without catch-up");
                host.clearRemoved(); require(held.extractItem(0, 64, false).isEmpty(), "old BE cannot regain ownership when removal flag cleared"); host.setRemoved();
                boolean[] enabled = {false}; int[] moved = {0};
                p[0] = new Probe(helper, 9, tick -> { if (!enabled[0]) { enabled[0] = true; level.setBlockAndUpdate(base.above(), Blocks.REDSTONE_BLOCK.defaultBlockState()); } }, tick -> {
                    if (Math.floorMod(tick, 8) == 0) moved[0] = 13;
                    require(count(fresh.drawer()) == 13 - moved[0] && count(container(level, base.east())) == moved[0], "reload resumes only next actual global boundary: tick=" + tick + " hostTicks=" + fresh.observedServerTicks()
                        + " expected=" + moved[0] + " source=" + count(fresh.drawer()) + " target=" + count(container(level, base.east()))
                        + " stopped=" + fresh.attachments().hostState().stopped() + " signal=" + level.hasNeighborSignal(base));
                });
            }).thenWaitUntil(() -> { require(p[0] != null, "reload probe not armed after prerequisite assertion failure"); p[0].await(); }).thenSucceed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 900, batch = "b04_conveyor_endpoint_boundary")
    public static void b04conveyor_nonfull_target_native_endpoint_guard_only(GameTestHelper helper) { endpointBoundary(helper, false); }

    @GameTest(template = TEMPLATE, timeoutTicks = 900, batch = "b04_conveyor_endpoint_boundary")
    public static void b04conveyor_nonfull_double_chest_partner_native_endpoint_guard_only(GameTestHelper helper) { endpointBoundary(helper, true); }

    /** Real FULL/non-FULL chunk state, testing endpoint resolution only. A FULL-only owner does not naturally tick. */
    private static void endpointBoundary(GameTestHelper helper, boolean paired) {
        var level = helper.getLevel(); int cx = paired ? 61004 : 61000, cz = 61000;
        var ownerChunk = new ChunkPos(cx, cz); var absentChunk = new ChunkPos(cx + 1, cz);
        var ticket = TicketType.create(paired ? "b04_conveyor_double_endpoint" : "b04_conveyor_absent_endpoint", Comparator.comparingLong(ChunkPos::toLong));
        BlockPos ownerPos = new BlockPos(ownerChunk.getMinBlockX() + (paired ? 14 : 15), level.getMaxBuildHeight() - 12, ownerChunk.getMinBlockZ() + 8);
        BlockPos near = ownerPos.east(), far = paired ? near.east() : near;
        level.getChunkSource().addRegionTicket(ticket, ownerChunk, 0, ownerChunk);
        level.getChunkSource().addRegionTicket(ticket, absentChunk, 0, absentChunk);
        level.getChunk(ownerChunk.x, ownerChunk.z); level.getChunk(absentChunk.x, absentChunk.z);
        var placed = new java.util.ArrayList<BlockPos>(); var actor = player(level, ownerPos);
        cleanup(helper, () -> {
            close(actor); level.getChunk(ownerChunk.x, ownerChunk.z); level.getChunk(absentChunk.x, absentChunk.z);
            for (BlockPos pos : placed) { level.removeBlockEntity(pos); level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2); }
            level.getChunkSource().removeRegionTicket(ticket, ownerChunk, 0, ownerChunk);
            level.getChunkSource().removeRegionTicket(ticket, absentChunk, 0, absentChunk);
        });
        for (BlockPos pos : paired ? List.of(ownerPos, near, far) : List.of(ownerPos, near)) require(level.isEmptyBlock(pos), "boundary fixture must not overwrite existing blocks " + pos);
        var owner = machine(level, ownerPos, DRAWER); placed.add(ownerPos);
        if (paired) {
            level.setBlock(near, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.NORTH).setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.LEFT), 2); placed.add(near);
            level.setBlock(far, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.NORTH).setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.RIGHT), 2); placed.add(far);
        } else { level.setBlock(near, Blocks.CHEST.defaultBlockState(), 2); placed.add(near); }
        install(actor, owner, Direction.EAST, cover(12049), 12049);
        var source = named(Items.DIAMOND, 9, "endpoint guard " + paired); owner.drawer().setItem(0, source.copy());
        var endpoint = ConveyorCoverHosts.adjacent(level, near, Direction.WEST, false);
        require(endpoint != null && endpoint.getSlots() == (paired ? 54 : 27), "real loaded endpoint baseline");
        level.getChunkSource().save(true); level.getChunkSource().removeRegionTicket(ticket, absentChunk, 0, absentChunk);
        helper.startSequence().thenWaitUntil(() -> {
            require(level.getChunkSource().getChunkNow(absentChunk.x, absentChunk.z) == null, "waiting target/partner lose FULL availability");
            require(level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z) != null && !owner.isRemoved(), "owner must remain actually FULL-loaded");
        }).thenExecuteFor(45, () -> {
            var chunk = level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z);
            require(chunk != null && !chunk.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING), "this guard fixture is FULL-only, never presented as normal BE ticking");
            require(level.getChunkSource().getChunkNow(absentChunk.x, absentChunk.z) == null, "target was force-loaded before resolution");
            require(ConveyorCoverHosts.adjacent(level, near, Direction.WEST, false) == null && ConveyorCoverHosts.adjacent(level, near, Direction.WEST, true) == null, "native destination and source resolver must refuse incomplete endpoint");
            require(level.getChunkSource().getChunkNow(absentChunk.x, absentChunk.z) == null && ItemStack.matches(owner.drawer().getItem(0), source), "endpoint resolution force-loaded or mutated owned source");
        }).thenExecute(() -> com.mojang.logging.LogUtils.getLogger().info("B04_CONVEYOR_ENDPOINT_BOUNDARY paired={} ownerFull=true targetFull=false resolverOnly=true ordinaryConveyorTickEvidence=false", paired)).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_conveyor")
    public static void b04conveyor_real_explosion_replay_returns_paid_cover_once(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var host = f.machine(f.origin, LOCKER); install(f.actor, host, Direction.EAST, cover(12049), 12049);
        var state = host.getBlockState(); var center = Vec3.atCenterOf(f.origin);
        var explosion = new net.minecraft.world.level.Explosion(f.level, null, center.x, center.y, center.z, 1, false, net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
        // Minecraft's real block explosion entry dispatches production loot and teardown.
        state.onExplosionHit(f.level, f.origin, explosion, (stack, where) -> { });
        require(f.level.isEmptyBlock(f.origin), "real explosion must remove covered host");
        int before = droppedCover(f.level, f.origin, 12049);
        require(before == 1, "real explosion must return one paid Conveyor");
        state.getBlock().onBlockExploded(state, f.level, f.origin, explosion);
        f.level.destroyBlock(f.origin, true);
        require(droppedCover(f.level, f.origin, 12049) == before, "explosion callback and break replay duplicated paid Conveyor");
        helper.succeed();
    }
    static int droppedCover(net.minecraft.server.level.ServerLevel level, BlockPos pos, int meta) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream().filter(e -> e.getItem().is(cover(meta).getItem())).mapToInt(e -> e.getItem().getCount()).sum();
    }

    static ItemStack worn(String role, long remaining) { ItemStack stack = tool(role); ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"), 100000, 100000 - remaining, 0, 0, 0, "default")); return stack; }
    static int inventoryCount(net.minecraft.server.level.ServerPlayer actor, ItemStack match) { int n = 0; for (int i = 0; i < actor.getInventory().getContainerSize(); i++) if (actor.getInventory().getItem(i).is(match.getItem())) n += actor.getInventory().getItem(i).getCount(); return n; }
    static ItemStack takeCover(net.minecraft.server.level.ServerPlayer actor, int meta) { for (int i = 0; i < actor.getInventory().getContainerSize(); i++) if (actor.getInventory().getItem(i).is(cover(meta).getItem())) return actor.getInventory().removeItem(i, 1); throw new net.minecraft.gametest.framework.GameTestAssertException("returned cover missing"); }
}
