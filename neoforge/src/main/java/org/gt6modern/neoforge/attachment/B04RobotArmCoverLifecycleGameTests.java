// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04ConveyorCoverLifecycleGameTests.inventoryCount;
import static org.gt6modern.neoforge.attachment.B04ConveyorCoverLifecycleGameTests.takeCover;
import static org.gt6modern.neoforge.attachment.B04ConveyorCoverLifecycleGameTests.worn;
import static org.gt6modern.neoforge.attachment.B04RobotArmCoverWorldGameTests.*;

import java.util.List;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real interaction fees, persisted signed selection, update packets, recovery and instance ownership. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04RobotArmCoverLifecycleGameTests {
    private B04RobotArmCoverLifecycleGameTests() { }

    @GameTest(template = TEMPLATE, timeoutTicks = 150, batch = "b04_robot_arm")
    public static void b04robotarm_all_tiers_direction_selection_save_and_real_update_packets(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (var tier : ARMS) {
                reset(f); var owner = f.machine(f.origin, DRAWER);
                installArm(f.actor, owner, Direction.EAST, cover(tier.meta()), tier.meta());
                var mirror = owner.getType().create(f.origin, owner.getBlockState());
                packet(f.level, owner, mirror, tier.meta(), true);
                for (boolean outward : new boolean[] {true, false}) for (int selected : new int[] {-4, 3}) {
                    configure(f.actor, owner, Direction.EAST, selected, outward);
                    packet(f.level, owner, mirror, tier.meta(), outward);
                    var saved = owner.saveWithFullMetadata(f.level.registryAccess());
                    var loaded = BlockEntity.loadStatic(f.origin, owner.getBlockState(), saved, f.level.registryAccess());
                    require(loaded instanceof MachineBlockEntity, "real machine NBT decode " + tier.meta());
                    f.level.removeBlockEntity(f.origin); f.level.setBlockEntity(loaded); loaded.setChanged();
                    var fresh = (MachineBlockEntity) loaded;
                    require(selection(fresh, Direction.EAST) == selected && outward(fresh, Direction.EAST) == outward
                        && fresh.attachments().savePersistent().equals(owner.attachments().savePersistent()), "full paid identity/signed raw selection/direction save round trip " + tier.meta());
                    require(!ConveyorCoverHosts.current(f.level, owner) && ConveyorCoverHosts.current(f.level, fresh), "old owner cannot survive actual replacement");
                    owner = fresh;
                    // Explicitly model a paired server/client reload; a fresh server BE starts a new revision epoch.
                    mirror = owner.getType().create(f.origin, owner.getBlockState());
                    packet(f.level, owner, mirror, tier.meta(), outward);
                }
                var beforeRemovalPacket = owner.getUpdatePacket();
                paidTool(f.actor, owner, Direction.EAST, "crowbar", 10000, false); packet(f.level, owner, mirror, -1, false);
                applyPacket(f.level, mirror, beforeRemovalPacket);
                require(((SideAttachmentHost) mirror).attachments().visibleVisuals(true).get(AttachmentSide.EAST) == null,
                    "older packet within the same current epoch cannot resurrect a removed Arm");
                require(inventoryCount(f.actor, cover(tier.meta())) == 1, "one returned paid identity per tier");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_exact_tool_fees_short_wear_and_reinstall_defaults(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var owner = f.machine(f.origin, DRAWER); installArm(f.actor, owner, Direction.EAST, cover(12089), 12089);
            assertShortTool(f, owner, "screwdriver", 1);
            useExactTool(f, owner, "screwdriver", 2, 200, true);
            require(selection(owner, Direction.EAST) == -1 && outward(owner, Direction.EAST), "sneak screwdriver crosses zero to source0 without changing direction");
            assertShortTool(f, owner, "monkey_wrench", 9);
            useExactTool(f, owner, "monkey_wrench", 10, 1000, false);
            require(selection(owner, Direction.EAST) == -1 && !outward(owner, Direction.EAST), "monkey wrench changes direction only");
            var saved = owner.attachments().savePersistent();
            assertShortTool(f, owner, "magnifyingglass", 0);
            useExactTool(f, owner, "magnifyingglass", 1, 1, false);
            require(owner.attachments().savePersistent().equals(saved), "magnifying glass charges work1 without changing state");
            assertShortTool(f, owner, "crowbar", 99);
            useExactTool(f, owner, "crowbar", 100, 10000, false);
            require(owner.attachments().attachment(AttachmentSide.EAST).isEmpty() && inventoryCount(f.actor, cover(12089)) == 1, "exact hundred wear returns one paid item");
            var before = f.actor.getMainHandItem().copy(); use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
            require(ItemStack.matches(before, f.actor.getMainHandItem()) && inventoryCount(f.actor, cover(12089)) == 1, "replayed removal does not charge or duplicate");
            installArm(f.actor, owner, Direction.WEST, takeCover(f.actor, 12089), 12089);
            require(selection(owner, Direction.WEST) == 0 && outward(owner, Direction.WEST), "returned ordinary item resets to OUT target0");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 150, batch = "b04_robot_arm")
    public static void b04robotarm_signed_short_clamps_pipe_inward_lock_and_paid_magnify(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var owner = f.machine(f.origin, DRAWER); installArm(f.actor, owner, Direction.EAST, cover(12089), 12089);
            for (int boundary : new int[] {Short.MIN_VALUE, Short.MAX_VALUE}) {
                owner = savedSelection(f, owner, boundary, true);
                paidTool(f.actor, owner, Direction.EAST, "screwdriver", 200, boundary < 0);
                require(selection(owner, Direction.EAST) == boundary && outward(owner, Direction.EAST), "signed short clamps instead of wrapping, paid source fee remains200");
                paidTool(f.actor, owner, Direction.EAST, "screwdriver", 200, boundary > 0);
                require(selection(owner, Direction.EAST) == boundary + (boundary < 0 ? 1 : -1), "opposite screwdriver leaves boundary by one");
            }
            for (String id : List.of("gt6modern:transport/item_pipe/25003", "brass")) {
                reset(f); f.set(f.origin, id.equals("brass") ? Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState() : state(id));
                var pipe = f.level.getBlockEntity(f.origin); installArm(f.actor, pipe, Direction.EAST, cover(12089), 12089);
                paidTool(f.actor, pipe, Direction.EAST, "screwdriver", 200, false);
                require(selection(pipe, Direction.EAST) == -1 && !outward(pipe, Direction.EAST), "pipe clamps source selection at -1, never target0");
                paidTool(f.actor, pipe, Direction.EAST, "screwdriver", 200, true);
                require(selection(pipe, Direction.EAST) == -2, "pipe can select raw source1");
                paidTool(f.actor, pipe, Direction.EAST, "monkey_wrench", 1000, false);
                require(selection(pipe, Direction.EAST) == -2 && !outward(pipe, Direction.EAST), "pipe monkey wrench stays inward and retains selected source");
                var covers = ((SideAttachmentHost) pipe).attachments().savePersistent();
                paidTool(f.actor, pipe, Direction.EAST, "magnifyingglass", 1, false);
                require(((SideAttachmentHost) pipe).attachments().savePersistent().equals(covers), "pipe magnifying glass is read-only apart from tool work");
                paidTool(f.actor, pipe, Direction.EAST, "crowbar", 10000, false);
                installArm(f.actor, pipe, Direction.EAST, takeCover(f.actor, 12089), 12089);
                require(selection(pipe, Direction.EAST) == -1 && !outward(pipe, Direction.EAST), "pipe reinstall resets to IN source0");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_robot_arm")
    public static void b04robotarm_ten_paid_historical_chests_and_unsupported_hosts_recover_only(GameTestHelper helper) {
        Fixture f = new Fixture(helper); MachineBlockEntity[] restored = new MachineBlockEntity[1]; CompoundTag[] savedCovers = new CompoundTag[1];
        var target = f.chest(f.origin.east()); var sequence = helper.startSequence();
        for (var tier : ARMS) for (String id : List.of("gt6modern:machine/storage_item/0177", "gt6modern:machine/basic_processing/20021")) {
            sequence.thenExecute(() -> {
                reset(f); var original = f.machine(f.origin, DRAWER); installArm(f.actor, original, Direction.EAST, cover(tier.meta()), tier.meta());
                configure(f.actor, original, Direction.EAST, 3, true); savedCovers[0] = original.attachments().savePersistent();
                f.level.removeBlockEntity(f.origin); f.set(f.origin, Blocks.AIR.defaultBlockState()); var historical = f.machine(f.origin, id);
                if (historical.chest() != null) historical.chest().setItem(0, payload(Items.DIAMOND, 11, "historical paid Arm"));
                else historical.basicProcessing().inventory().setStackInSlot(12, payload(Items.DIAMOND, 11, "historical paid Arm"));
                // This is a historical save fixture with a genuinely paid cover. It is not new placement permission.
                var tag = historical.saveWithFullMetadata(f.level.registryAccess()); tag.getCompound("gt6modern_machine").put("covers", savedCovers[0].copy());
                var loaded = BlockEntity.loadStatic(f.origin, historical.getBlockState(), tag, f.level.registryAccess());
                require(loaded instanceof MachineBlockEntity, "historical host decode"); f.level.removeBlockEntity(f.origin); f.level.setBlockEntity(loaded); loaded.setChanged();
                restored[0] = (MachineBlockEntity) loaded;
                require(!RobotArmCoverHosts.supports(loaded), "historical local/relay exclusion remains closed");
            }).thenIdle(3).thenExecute(() -> {
                var owner = restored[0]; require(owner.observedServerTicks() > 0 && count(target) == 0
                    && (owner.chest() != null ? count(owner.chest()) : count(owner.basicProcessing().inventory())) == 11, "historical paid Arm stays inactive on ordinary host ticks without losing source");
                require(owner.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers").equals(savedCovers[0]), "paid selection/direction retained pending recovery");
                var shortTool = worn("crowbar", 99); f.actor.setItemInHand(InteractionHand.MAIN_HAND, shortTool); var before = shortTool.copy();
                use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
                require(ItemStack.matches(before, f.actor.getMainHandItem()) && inventoryCount(f.actor, cover(tier.meta())) == 0, "99 wear cannot recover historical cover");
                require(owner.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers").equals(savedCovers[0]), "failed recovery preserves exact saved payload");
                useExactTool(f, owner, "crowbar", 100, 10000, false);
                var empty = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
                var recoveredState = owner.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine");
                // The real historical recovery path omits an empty covers envelope entirely.
                require(!recoveredState.contains("covers") || recoveredState.contains("covers", net.minecraft.nbt.Tag.TAG_COMPOUND), "recovery cannot replace the paid envelope with malformed data");
                if (recoveredState.contains("covers", net.minecraft.nbt.Tag.TAG_COMPOUND)) empty.loadPersistent(recoveredState.getCompound("covers"));
                require(empty.attachment(AttachmentSide.EAST).isEmpty() && inventoryCount(f.actor, cover(tier.meta())) == 1, "recover exact identity once and clear persisted slot");
                before = f.actor.getMainHandItem().copy(); use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
                require(ItemStack.matches(before, f.actor.getMainHandItem()) && inventoryCount(f.actor, cover(tier.meta())) == 1, "recovery replay cannot charge/refund twice");
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, takeCover(f.actor, tier.meta())); use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
                require(f.actor.getMainHandItem().getCount() == 1 && owner.attachments().attachment(AttachmentSide.EAST).isEmpty(), "paid returned cover cannot newly install on unsupported host");
            });
        }
        sequence.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_two_server_players_permissions_and_exactly_once_payment(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var owner = f.machine(f.origin, DRAWER); var second = player(f.level, f.origin);
            try {
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(12089).copyWithCount(2)); second.setItemInHand(InteractionHand.MAIN_HAND, cover(12089).copyWithCount(2));
                use(f.actor, f.origin, Direction.EAST); use(second, f.origin, Direction.EAST);
                require(f.actor.getMainHandItem().getCount() == 1 && second.getMainHandItem().getCount() == 2, "two survival requests install and debit once");
                for (int denied = 0; denied < 3; denied++) {
                    second.setGameMode(denied == 1 ? GameType.SPECTATOR : GameType.SURVIVAL); second.getAbilities().mayBuild = denied != 2;
                    second.setPos(Vec3.atCenterOf(f.origin).add(denied == 0 ? 20 : 0, 0, 1));
                    var beforeState = owner.attachments().savePersistent(); second.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); var before = second.getMainHandItem().copy();
                    use(second, f.origin, Direction.EAST);
                    require(owner.attachments().savePersistent().equals(beforeState) && ItemStack.matches(second.getMainHandItem(), before), "far/spectator/mayBuild cannot mutate or charge");
                }
                second.setGameMode(GameType.SURVIVAL); second.getAbilities().mayBuild = true; second.setPos(Vec3.atCenterOf(f.origin).add(0, 0, 1));
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar")); second.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar"));
                var firstBefore = f.actor.getMainHandItem().copy(); var secondBefore = second.getMainHandItem().copy();
                use(f.actor, f.origin, Direction.EAST); use(second, f.origin, Direction.EAST);
                assertWork(firstBefore, f.actor.getMainHandItem(), "crowbar", 10000);
                require(ItemStack.matches(secondBefore, second.getMainHandItem()) && owner.attachments().attachment(AttachmentSide.EAST).isEmpty()
                    && inventoryCount(f.actor, cover(12089)) + inventoryCount(second, cover(12089)) == 1, "two removal requests return one cover and charge once");
            } finally { close(second); }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_illegal_faces_and_unsupported_relay_families(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (String id : List.of("gt6modern:machine/storage_item/0177", "gt6modern:machine/storage_item/32709",
                    "gt6modern:machine/storage_item/8700229", "gt6modern:machine/storage_item/32751", "gt6modern:machine/basic_processing/20021", "gt6modern:machine/energy_converter/10040")) {
                reset(f); f.set(f.origin, state(id)); var owner = f.level.getBlockEntity(f.origin);
                require(!RobotArmCoverHosts.supports(owner), "unproven/relay identity must not qualify " + id);
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(12089)); use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
                require(f.actor.getMainHandItem().getCount() == 1, "unsupported placement cannot debit " + id);
                if (owner instanceof SideAttachmentHost host) require(host.attachments().attachment(AttachmentSide.EAST).isEmpty(), "unsupported placement cannot create live cover");
            }
            for (String id : List.of(DRAWER, "gt6modern:machine/storage_item/7000226", "gt6modern:machine/storage_item/8201")) {
                reset(f); var owner = f.machine(f.origin, id);
                for (Direction side : Direction.values()) if (!owner.canInstallAttachment(AttachmentDirections.attachmentSide(side))) {
                    f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(12089)); use(f.actor, f.origin, side); f.actor.closeContainer();
                    require(f.actor.getMainHandItem().getCount() == 1 && owner.attachments().attachment(AttachmentDirections.attachmentSide(side)).isEmpty(), "native face rules remain enforced " + id + " " + side);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_real_break_and_explosion_replay_return_paid_cover_once(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var owner = f.machine(f.origin, DRAWER); installArm(f.actor, owner, Direction.EAST, cover(12089), 12089);
            f.level.destroyBlock(f.origin, true); f.level.destroyBlock(f.origin, true);
            require(dropped(f, 12089) == 1, "duplicate ordinary break returns one paid Arm");
            f.level.getEntitiesOfClass(ItemEntity.class, new AABB(f.origin).inflate(2)).forEach(ItemEntity::discard);
            owner = f.machine(f.origin, DRAWER); installArm(f.actor, owner, Direction.EAST, cover(12088), 12088);
            var state = owner.getBlockState(); var center = Vec3.atCenterOf(f.origin);
            var explosion = new net.minecraft.world.level.Explosion(f.level, null, center.x, center.y, center.z, 1, false, net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
            state.onExplosionHit(f.level, f.origin, explosion, (stack, pos) -> { });
            require(f.level.isEmptyBlock(f.origin) && dropped(f, 12088) == 1, "real explosion returns one paid Arm");
            state.getBlock().onBlockExploded(state, f.level, f.origin, explosion);
            require(dropped(f, 12088) == 1, "explosion replay cannot duplicate returned cover");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_rotated_bookshelf_retains_live_cover_and_rejects_new_front_install(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, "gt6modern:machine/storage_item/7000226"); var chest = f.chest(f.origin.east());
        installArm(f.actor, owner, Direction.EAST, cover(12086), 12086); configure(f.actor, owner, Direction.EAST, -6, true);
        var beforeCover = owner.attachments().attachment(AttachmentSide.EAST).orElseThrow();
        paidTool(f.actor, owner, Direction.EAST, "wrench", 10000, false);
        require(owner.getBlockState().getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) == Direction.EAST
            && !owner.canInstallAttachment(AttachmentSide.EAST), "real wrench rotates shelf front onto the already paid cover");
        require(owner.attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(beforeCover), "rotation retains exact world side, signed selection and direction");
        var book = payload(Items.BOOK, 1, "retained rotated Robot Arm raw5"); boolean[] seeded = {false}, moved = {false};
        Probe p = new Probe(helper, 17, tick -> {
            if (!seeded[0]) { seeded[0] = true; require(owner.bookshelf().itemHandler(Direction.UP).insertItem(5, book.copy(), false).isEmpty(), "seed actual shelf raw5 after rotation"); }
        }, tick -> {
            if (Math.floorMod(tick, 8) == 0) moved[0] = true;
            require(count(chest) == (moved[0] ? 1 : 0) && owner.bookshelf().stackInSlot(5).isEmpty() == moved[0], "existing rotated Arm remains live on next global phase without placement revalidation");
            if (moved[0]) require(ItemStack.matches(chest.getItem(0), book), "retained cover transfers full-component book exactly once");
        });
        helper.startSequence().thenWaitUntil(p::await).thenExecute(() -> {
            paidTool(f.actor, owner, Direction.EAST, "crowbar", 10000, false);
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, takeCover(f.actor, 12086)); use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
            require(f.actor.getMainHandItem().getCount() == 1 && owner.attachments().attachment(AttachmentSide.EAST).isEmpty(), "new placement on the now-illegal front still refuses and preserves payment");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1300, batch = "b04_robot_arm_unload")
    public static void b04robotarm_physical_owner_eviction_stale_raw_view_and_exact_reload(GameTestHelper helper) {
        var level = helper.getLevel(); var base = new BlockPos(960512, 200, 960512); var chunk = new ChunkPos(base);
        var ticket = TicketType.create("b04_robot_arm_physical_eviction", Comparator.comparingLong(ChunkPos::toLong));
        level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
        for (BlockPos pos : List.of(base, base.east(), base.above())) require(level.isEmptyBlock(pos), "physical unload fixture must be empty");
        var oldChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z); var actor = player(level, base);
        var owner = machine(level, base, DRAWER); level.setBlockAndUpdate(base.east(), Blocks.CHEST.defaultBlockState());
        installArm(actor, owner, Direction.EAST, cover(12086), 12086); configure(actor, owner, Direction.EAST, -4, true);
        actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025)); use(actor, base, Direction.UP);
        require(actor.getMainHandItem().isEmpty(), "physical fixture's actual paid controller");
        var payload = payload(Items.DIAMOND, 13, "physical Robot Arm raw3");
        var stalePublic = owner.itemHandler(Direction.EAST); var staleSelected = RobotArmCoverHosts.local(owner, Direction.EAST, true, true);
        require(staleSelected != null, "real selected local endpoint exists before unload"); CompoundTag[] covers = new CompoundTag[1]; Probe[] p = new Probe[1];
        long initialBaseline = owner.observedServerTicks();
        MachineBlockEntity[] reloaded = new MachineBlockEntity[1]; long[] reloadBaseline = new long[1];
        level.getChunkSource().save(true); // Complete holder futures before visibility and entity IO gates.
        cleanup(helper, () -> {
            close(actor); level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
            for (BlockPos pos : List.of(base, base.east(), base.above())) { level.removeBlockEntity(pos); level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()); }
            level.getChunkSource().removeRegionTicket(ticket, chunk, 2, chunk);
        });
        helper.startSequence().thenWaitUntil(() -> {
            var loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
            require(loaded != null && loaded.getBlockEntity(base) == owner && ConveyorCoverHosts.current(level, owner)
                && loaded.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                && level.isPositionEntityTicking(base), "awaiting initial owner visibility before entity IO drain");
        }).thenExecute(() -> level.save(null, true, false)).thenWaitUntil(() -> {
            require(ConveyorCoverHosts.current(level, owner) && level.areEntitiesLoaded(chunk.toLong())
                && owner.observedServerTicks() > initialBaseline && owner.attachments().hostState().stopped(),
                "awaiting same initial owner's new natural stopped tick after entity IO drain");
            require(count(owner.drawer()) == 0 && count(container(level, base.east())) == 0, "preparation precedes initial payload seeding");
        }).thenExecute(() -> {
            owner.drawer().setItem(3, payload.copy());
            covers[0] = owner.attachments().savePersistent(); level.getChunkSource().save(true);
            level.getChunkSource().removeRegionTicket(ticket, chunk, 2, chunk);
        }).thenWaitUntil(() -> require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && owner.isRemoved(), "waiting physical chunk absence and removed old owner"))
          .thenExecuteFor(20, () -> {
            require(stalePublic.extractItem(3, 64, false).isEmpty() && stalePublic.getStackInSlot(3).isEmpty()
                && staleSelected.handler().extractItem(3, 64, false).isEmpty() && !RobotArmCoverHosts.ready(level, staleSelected), "stale public and selected raw views cannot retain ownership");
            require(RobotArmCoverHosts.adjacent(level, base.east(), Direction.WEST, true, false) == null
                && RobotArmCoverHosts.adjacent(level, base.east(), Direction.WEST, true, true) == null, "absent native target/source cannot resolve");
            require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null, "stale view/resolver must not force-load old owner or neighbor");
        }).thenExecute(() -> {
            level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
            require(level.getBlockEntity(base) instanceof MachineBlockEntity fresh && fresh != owner, "capture replacement owner before preparation");
            reloaded[0] = (MachineBlockEntity) level.getBlockEntity(base); reloadBaseline[0] = reloaded[0].observedServerTicks();
            level.getChunkSource().save(true);
        }).thenWaitUntil(() -> {
            var loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
            require(loaded != null && loaded != oldChunk && loaded.getBlockEntity(base) == reloaded[0]
                && ConveyorCoverHosts.current(level, reloaded[0])
                && loaded.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                && level.isPositionEntityTicking(base), "awaiting replacement owner visibility before entity IO drain");
        }).thenExecute(() -> level.save(null, true, false)).thenWaitUntil(() -> {
            var fresh = reloaded[0];
            require(ConveyorCoverHosts.current(level, fresh) && level.areEntitiesLoaded(chunk.toLong())
                && fresh.observedServerTicks() > reloadBaseline[0] && fresh.attachments().hostState().stopped(),
                "awaiting replacement owner's new natural stopped tick after entity IO drain");
            require(ItemStack.matches(fresh.drawer().getItem(3), payload) && count(container(level, base.east())) == 0, "reload readiness cannot transfer or lose original raw3");
        }).thenExecute(() -> {
            var fresh = (MachineBlockEntity) level.getBlockEntity(base);
            require(fresh.attachments().savePersistent().equals(covers[0]) && selection(fresh, Direction.EAST) == -4 && outward(fresh, Direction.EAST), "exact paid raw selection/direction/controller survives physical reload");
            owner.clearRemoved();
            require(!ConveyorCoverHosts.current(level, owner) && staleSelected.handler().extractItem(3, 64, false).isEmpty(), "clearing removed flag cannot reclaim a replacement owner's inventory");
            owner.setRemoved(); boolean[] enabled = {false}; int[] moved = {0};
            p[0] = new Probe(helper, 17, tick -> { if (!enabled[0]) { enabled[0] = true; level.setBlockAndUpdate(base.above(), Blocks.REDSTONE_BLOCK.defaultBlockState()); } }, tick -> {
                if (Math.floorMod(tick, 8) == 0) moved[0] = 13;
                require(count(fresh.drawer()) == 13 - moved[0] && count(container(level, base.east())) == moved[0], "natural reloaded Arm resumes only current global phase and transfers once");
                if (moved[0] != 0) require(ItemStack.matches(container(level, base.east()).getItem(0), payload), "physical reload transfer preserves exact full components");
            });
        }).thenWaitUntil(() -> { require(p[0] != null, "reload probe must be armed"); p[0].await(); }).thenSucceed();
    }

    /** Endpoint guard only: an actually FULL-only owner is not claimed to naturally tick. */
    @GameTest(template = TEMPLATE, timeoutTicks = 900, batch = "b04_robot_arm_endpoint_boundary")
    public static void b04robotarm_full_owner_missing_neighbor_resolver_never_force_loads(GameTestHelper helper) {
        var level = helper.getLevel(); var ownerChunk = new ChunkPos(62040, 62040); var neighborChunk = new ChunkPos(62041, 62040);
        var ticket = TicketType.create("b04_robot_arm_absent_endpoint", Comparator.comparingLong(ChunkPos::toLong));
        var pos = new BlockPos(ownerChunk.getMinBlockX() + 14, level.getMaxBuildHeight() - 12, ownerChunk.getMinBlockZ() + 8); var adjacent = pos.east(); var partner = adjacent.east();
        level.getChunkSource().addRegionTicket(ticket, ownerChunk, 0, ownerChunk); level.getChunkSource().addRegionTicket(ticket, neighborChunk, 0, neighborChunk);
        level.getChunk(ownerChunk.x, ownerChunk.z); level.getChunk(neighborChunk.x, neighborChunk.z);
        require(level.isEmptyBlock(pos) && level.isEmptyBlock(adjacent) && level.isEmptyBlock(partner), "FULL boundary fixture must be empty");
        var actor = player(level, pos); var owner = machine(level, pos, DRAWER);
        var right = Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.SOUTH)
            .setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.RIGHT);
        require(adjacent.relative(net.minecraft.world.level.block.ChestBlock.getConnectedDirection(right)).equals(partner), "paired chest straddles exact chunk boundary");
        level.setBlock(adjacent, right, 2); level.setBlock(partner, right.setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.LEFT), 2);
        var oldTarget = level.getBlockEntity(partner); installArm(actor, owner, Direction.EAST, cover(12089), 12089); configure(actor, owner, Direction.EAST, -4, true);
        var payload = payload(Items.DIAMOND, 9, "FULL-only original raw3"); owner.drawer().setItem(3, payload.copy());
        var covers = owner.attachments().savePersistent(); MachineBlockEntity[] currentOwner = {owner};
        cleanup(helper, () -> {
            close(actor); level.getChunk(ownerChunk.x, ownerChunk.z); level.getChunk(neighborChunk.x, neighborChunk.z);
            for (BlockPos p : List.of(pos, adjacent, partner)) { level.removeBlockEntity(p); level.setBlock(p, Blocks.AIR.defaultBlockState(), 2); }
            level.getChunkSource().removeRegionTicket(ticket, ownerChunk, 0, ownerChunk); level.getChunkSource().removeRegionTicket(ticket, neighborChunk, 0, neighborChunk);
        });
        require(RobotArmCoverHosts.adjacent(level, adjacent, Direction.WEST, true, false) != null, "loaded actual double-chest endpoint baseline");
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
            require(level.getBlockEntity(pos) instanceof MachineBlockEntity fresh && fresh != owner, "restore only the original saved owner chunk into a new instance");
            currentOwner[0] = (MachineBlockEntity) level.getBlockEntity(pos);
            level.getChunkSource().save(true);
        }).thenWaitUntil(() -> {
            require(ConveyorCoverHosts.current(level, currentOwner[0]), "owner-only reload stage: replacement owner not FULL/current");
            require(level.getChunkSource().getChunkNow(neighborChunk.x, neighborChunk.z) == null, "owner-only reload stage: neighbor unexpectedly FULL-loaded");
            require(oldTarget.isRemoved(), "owner-only reload stage: original partner cannot regain ownership");
            require(currentOwner[0].attachments().savePersistent().equals(covers)
                && ItemStack.matches(currentOwner[0].drawer().getItem(3), payload), "owner-only restore retains paid configuration and original source components");
        }).thenExecuteFor(45, () -> {
            var chunk = level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z);
            require(chunk != null && !chunk.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING), "guard fixture remains FULL-only, not natural-tick evidence");
            require(level.getChunkSource().getChunkNow(neighborChunk.x, neighborChunk.z) == null, "neighbor absent before resolution");
            for (boolean designated : new boolean[] {false, true}) for (boolean extracting : new boolean[] {false, true})
                require(RobotArmCoverHosts.adjacent(level, adjacent, Direction.WEST, designated, extracting) == null, "all endpoint modes refuse the missing partner of a still-loaded chest without force-loading it");
            require(level.getChunkSource().getChunkNow(neighborChunk.x, neighborChunk.z) == null && ItemStack.matches(currentOwner[0].drawer().getItem(3), payload), "resolver neither loads neighbor nor mutates source");
        }).thenExecute(() -> {
            level.getChunkSource().addRegionTicket(ticket, neighborChunk, 0, neighborChunk); level.getChunk(neighborChunk.x, neighborChunk.z);
            require(level.getBlockEntity(partner) != oldTarget && RobotArmCoverHosts.adjacent(level, adjacent, Direction.WEST, true, false) != null, "restored endpoint belongs to a fresh actual owner");
            require(ItemStack.matches(currentOwner[0].drawer().getItem(3), payload) && count(container(level, adjacent)) == 0, "resolver-only restoration preserves source and empty target");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_sneak_screwdriver_routes_paid_use_and_respects_event_denial(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var owner = f.machine(f.origin, DRAWER); installArm(f.actor, owner, Direction.EAST, cover(12089), 12089);
            f.actor.setShiftKeyDown(true); f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver"));
            var before = f.actor.getMainHandItem().copy(); var saved = owner.attachments().savePersistent();
            var valid = routeEvent(f, Direction.EAST); RobotArmToolRoutingEvents.onRightClickBlock(valid);
            require(valid.getUseBlock().isTrue() && ItemStack.matches(before, f.actor.getMainHandItem())
                && owner.attachments().savePersistent().equals(saved), "routing alone cannot configure or charge");
            var uncovered = routeEvent(f, Direction.WEST); RobotArmToolRoutingEvents.onRightClickBlock(uncovered);
            require(uncovered.getUseBlock().isDefault(), "uncovered face never gains sneak bypass");
            f.actor.setShiftKeyDown(false); var ordinary = routeEvent(f, Direction.EAST); RobotArmToolRoutingEvents.onRightClickBlock(ordinary);
            require(ordinary.getUseBlock().isDefault(), "ordinary click route stays unchanged");
            f.actor.setShiftKeyDown(true); f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar"));
            var otherTool = routeEvent(f, Direction.EAST); RobotArmToolRoutingEvents.onRightClickBlock(otherTool);
            require(otherTool.getUseBlock().isDefault(), "only screwdriver receives this source decrement route");
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, before.copy());
            for (boolean cancel : new boolean[] {false, true}) {
                var denial = new RobotRouteDenial(f.actor, f.origin, cancel);
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(denial);
                try { use(f.actor, f.origin, Direction.EAST); }
                finally { net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(denial); }
                require(denial.observed && ItemStack.matches(before, f.actor.getMainHandItem())
                    && owner.attachments().savePersistent().equals(saved), "real third-party explicit DENY/cancel wins without payment or configuration");
            }
            f.actor.setGameMode(GameType.ADVENTURE); use(f.actor, f.origin, Direction.EAST);
            require(ItemStack.matches(before, f.actor.getMainHandItem()) && owner.attachments().savePersistent().equals(saved), "routing does not grant build permission");
            f.actor.setGameMode(GameType.SURVIVAL);
            paidTool(f.actor, owner, Direction.EAST, "screwdriver", 200, true);
            require(selection(owner, Direction.EAST) == -1 && outward(owner, Direction.EAST), "real survival sneak decrements target0 to source0 with exact work200");
        }
        helper.succeed();
    }
    private static net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock routeEvent(Fixture f, Direction side) {
        return new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(f.actor, InteractionHand.MAIN_HAND, f.origin,
            new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(f.origin).add(Vec3.atLowerCornerOf(side.getNormal()).scale(.5)), side, f.origin, false));
    }
    public static final class RobotRouteDenial {
        private final net.minecraft.server.level.ServerPlayer player; private final BlockPos pos; private final boolean cancel;
        boolean observed;
        RobotRouteDenial(net.minecraft.server.level.ServerPlayer player, BlockPos pos, boolean cancel) { this.player = player; this.pos = pos; this.cancel = cancel; }
        @net.neoforged.bus.api.SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
        public void deny(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
            if (event.getEntity() != player || !event.getPos().equals(pos)) return;
            observed = true;
            if (cancel) event.setCanceled(true);
            else event.setUseBlock(net.neoforged.neoforge.common.util.TriState.FALSE);
        }
    }

    private static void packet(ServerLevel level, BlockEntity owner, BlockEntity mirror, int meta, boolean outward) {
        require(owner.getUpdatePacket() instanceof net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket, "real update packet exists");
        applyPacket(level, mirror, (net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket) owner.getUpdatePacket());
        var component = ((SideAttachmentHost) mirror).attachments(); var visual = component.visibleVisuals(true).get(AttachmentSide.EAST);
        if (meta < 0) require(visual == null, "removed Arm disappears from actual packet projection");
        else require(visual != null && visual.id().equals(AttachmentId.gt6Modern("cover_robot_arm_" + meta))
            && visual.fields().require("outward").equals(outward ? "1" : "0"), "actual packet carries exact identity/direction");
        require(component.attachment(AttachmentSide.EAST).isEmpty(), "visual packet cannot create authoritative configuration");
    }
    private static void applyPacket(ServerLevel level, BlockEntity mirror,
            net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet) {
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), level.registryAccess());
        try {
            net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.STREAM_CODEC.encode(buffer, packet);
            mirror.onDataPacket(null, net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.STREAM_CODEC.decode(buffer), level.registryAccess());
        } finally { buffer.release(); }
    }
    private static void assertShortTool(Fixture f, MachineBlockEntity owner, String role, long remaining) {
        var beforeState = owner.attachments().savePersistent(); var tool = worn(toolForm(role), remaining); var before = tool.copy();
        f.actor.setShiftKeyDown(false); f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool); use(f.actor, f.origin, Direction.EAST); f.actor.closeContainer();
        require(owner.attachments().savePersistent().equals(beforeState) && ItemStack.matches(before, f.actor.getMainHandItem()), "insufficient " + role + " cannot mutate or debit");
    }
    private static void useExactTool(Fixture f, MachineBlockEntity owner, String role, long remaining, long work, boolean sneak) {
        f.actor.setShiftKeyDown(sneak); f.actor.setItemInHand(InteractionHand.MAIN_HAND, worn(toolForm(role), remaining)); var before = f.actor.getMainHandItem().copy();
        use(f.actor, owner.getBlockPos(), Direction.EAST); assertWork(before, f.actor.getMainHandItem(), toolAction(role), work); f.actor.setShiftKeyDown(false); f.actor.closeContainer();
    }
    /** Boundary configuration is persisted test input; the clamp is exercised by a real paid screwdriver. */
    private static MachineBlockEntity savedSelection(Fixture f, MachineBlockEntity owner, int slot, boolean outward) {
        var component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
        var attachment = owner.attachments().attachment(AttachmentSide.EAST).orElseThrow();
        component.install(AttachmentSide.EAST, attachment.withState(attachment.state().with("slot", Integer.toString(slot)))
            .withConfiguration(attachment.configuration().with("outward", outward ? "1" : "0")));
        var tag = owner.saveWithFullMetadata(f.level.registryAccess()); tag.getCompound("gt6modern_machine").put("covers", component.savePersistent());
        var loaded = BlockEntity.loadStatic(f.origin, owner.getBlockState(), tag, f.level.registryAccess()); require(loaded instanceof MachineBlockEntity, "boundary fixture uses real BE NBT");
        f.level.removeBlockEntity(f.origin); f.level.setBlockEntity(loaded); loaded.setChanged(); return (MachineBlockEntity) loaded;
    }
    private static int dropped(Fixture f, int meta) {
        return f.level.getEntitiesOfClass(ItemEntity.class, new AABB(f.origin).inflate(2)).stream().filter(e -> e.getItem().is(cover(meta).getItem())).mapToInt(e -> e.getItem().getCount()).sum();
    }
    private static void reset(Fixture f) { f.actor.getInventory().clearContent(); f.level.removeBlockEntity(f.origin); f.set(f.origin, Blocks.AIR.defaultBlockState()); }
}
