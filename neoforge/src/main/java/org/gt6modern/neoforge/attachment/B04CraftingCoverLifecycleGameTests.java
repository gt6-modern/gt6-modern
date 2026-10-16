// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04CraftingCoverAcquisitionGameTests.*;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.CraftingCoverState;
import org.gt6modern.core.attachment.SideAttachment;

/** Registered owners and embedded ServerPlayers; not separate TCP clients. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04CraftingCoverLifecycleGameTests {
    private B04CraftingCoverLifecycleGameTests() { }
    static final List<String> HOSTS = List.of("gt6modern:brass_item_pipe", "gt6modern:bronze_fluid_pipe",
        "gt6modern:transport/item_pipe/25003", "gt6modern:transport/fluid_pipe/26604", DRAWER,
        "gt6modern:machine/battery_box/10080939", "gt6modern:machine/storage_item/10060");

    static SideAttachment historical() {
        return new SideAttachment(CraftingCoverState.ID,
            new AttachmentFields(Map.of("inverted", "1", "outward", "0")),
            new AttachmentFields(Map.of("signal", "+0013", "mode", "+0015", "slot", "-032768")));
    }
    static BlockHitResult hit(BlockPos pos, Direction face) {
        return new BlockHitResult(Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getNormal()).scale(.5)), face, pos, false);
    }
    static SideAttachment installed(BlockEntity owner) {
        return ((SideAttachmentHost) owner).attachments().attachment(AttachmentSide.EAST).orElseThrow();
    }
    static void packet(BlockEntity owner, BlockEntity mirror, String mode) {
        var registries = owner.getLevel().registryAccess();
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), registries);
        try {
            var raw = owner.getUpdatePacket();
            require(raw instanceof net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket, "actual registered packet");
            var packet = (net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket) raw;
            net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.STREAM_CODEC.encode(buffer, packet);
            mirror.onDataPacket(null, net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.STREAM_CODEC.decode(buffer), registries);
        } finally { buffer.release(); }
        var visual = ((SideAttachmentHost) mirror).attachments().visibleVisuals(true).get(AttachmentSide.EAST);
        if (mode == null) require(visual == null, "removed cover absent from packet");
        else require(visual != null && visual.id().equals(CraftingCoverState.ID) && visual.fields().require("mode").equals(mode), "exact mode packet");
        require(((SideAttachmentHost) mirror).attachments().attachment(AttachmentSide.EAST).isEmpty(), "visual packet never invents authoritative state");
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_crafting")
    public static void b04crafting_seven_real_hosts_open_paid_cycle_remove_and_packet(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (String id : HOSTS) {
                f.set(f.origin, Blocks.AIR.defaultBlockState()); f.set(f.origin, state(id));
                var owner = f.level.getBlockEntity(f.origin); require(owner instanceof SideAttachmentHost, "registered host " + id);
                installCrafting(f.actor, owner, Direction.EAST);
                var mirror = owner.getType().create(f.origin, owner.getBlockState()); require(mirror != null, "real mirror factory");
                packet(owner, mirror, "0");
                for (boolean sneak : new boolean[]{false, true}) {
                    open(f.actor, f.origin, Direction.EAST, ItemStack.EMPTY, sneak); f.actor.closeContainer();
                    open(f.actor, f.origin, Direction.EAST, new ItemStack(Items.DIAMOND), sneak); f.actor.closeContainer();
                    require(installed(owner).id().equals(CraftingCoverState.ID), "sneak-use never freely removes");
                }
                for (int next = 1; next <= 6; next++) {
                    var tool = tool("chisel"); var before = tool.copy(); f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool);
                    use(f.actor, f.origin, Direction.EAST); assertWork(before, tool, "chisel", 100);
                    require(CraftingCoverState.design(installed(owner)) == next % 6, "six paid design cycle");
                    packet(owner, mirror, Integer.toString(next % 6));
                }
                f.actor.setShiftKeyDown(false); var crowbar = tool("crowbar"); var before = crowbar.copy();
                int returnedBefore = B04ConveyorCoverLifecycleGameTests.inventoryCount(f.actor, cover(1001));
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, crowbar); use(f.actor, f.origin, Direction.EAST);
                assertWork(before, crowbar, "crowbar", 10000);
                require(((SideAttachmentHost) owner).attachments().attachment(AttachmentSide.EAST).isEmpty(), "paid removal");
                require(B04ConveyorCoverLifecycleGameTests.inventoryCount(f.actor, cover(1001)) == returnedBefore + 1, "one exact1001 refund");
                packet(owner, mirror, null);
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_crafting")
    public static void b04crafting_denied_authority_worn_tools_and_stale_owner_never_pay(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var owner = f.machine(f.origin, DRAWER); installCrafting(f.actor, owner, Direction.EAST);
            for (String action : List.of("chisel", "crowbar")) {
                var worn = B04ConveyorCoverLifecycleGameTests.worn(action, 0); var before = worn.copy();
                var coverBefore = owner.attachments().savePersistent(); f.actor.setItemInHand(InteractionHand.MAIN_HAND, worn);
                use(f.actor, f.origin, Direction.EAST);
                require(ItemStack.matches(before, worn) && coverBefore.equals(owner.attachments().savePersistent()), "exhausted tool cannot change/pay " + action);
            }
            var good = tool("chisel"); f.actor.setItemInHand(InteractionHand.MAIN_HAND, good); var goodBefore = good.copy();
            var original = installed(owner);
            f.actor.setGameMode(GameType.SPECTATOR);
            require(SideAttachmentInteractions.useItemOn(good, f.level, f.origin, f.actor, hit(f.origin, Direction.EAST)) == ItemInteractionResult.FAIL, "spectator denied");
            f.actor.setGameMode(GameType.SURVIVAL); f.actor.setPos(Vec3.atCenterOf(f.origin).add(50, 0, 0));
            require(SideAttachmentInteractions.useItemOn(good, f.level, f.origin, f.actor, hit(f.origin, Direction.EAST)) == ItemInteractionResult.FAIL, "distant initiation denied");
            f.actor.setPos(Vec3.atCenterOf(f.origin).add(0, 0, 1.5));
            require(SideAttachmentInteractions.useItemOn(good.copy(), f.level, f.origin, f.actor, hit(f.origin, Direction.EAST)) == ItemInteractionResult.FAIL, "detached held-stack copy denied");
            require(SideAttachmentInteractions.useItemOn(good, f.level, f.origin, f.actor, hit(f.origin.east(), Direction.EAST)) == ItemInteractionResult.FAIL, "wrong block hit denied");
            require(ItemStack.matches(goodBefore, good) && original.equals(installed(owner)), "all denied paths preserve paid tool and cover");
            f.level.removeBlockEntity(f.origin);
            require(CraftingCoverInteractions.use(good, f.level, f.origin, f.actor, hit(f.origin, Direction.EAST), owner, owner, original) == ItemInteractionResult.FAIL, "stale owner cannot mutate");
            require(ItemStack.matches(goodBefore, good) && original.equals(installed(owner)), "stale path unchanged");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_crafting")
    public static void b04crafting_sneak_route_respects_cancel_explicit_deny_and_mass_front(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var owner = f.machine(f.origin, DRAWER); installCrafting(f.actor, owner, Direction.EAST);
            f.actor.setShiftKeyDown(true); f.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND));
            for (int deny = 0; deny < 3; deny++) {
                var event = new PlayerInteractEvent.RightClickBlock(f.actor, InteractionHand.MAIN_HAND, f.origin, hit(f.origin, Direction.EAST));
                if (deny == 1) event.setCanceled(true); if (deny == 2) event.setUseBlock(TriState.FALSE);
                CraftingCoverInteractions.onRightClickBlock(event);
                require(deny == 0 ? event.getUseBlock() == TriState.TRUE : deny == 1 ? event.isCanceled() && event.getUseBlock() == TriState.FALSE && event.getUseItem() == TriState.FALSE : event.getUseBlock() == TriState.FALSE, "routing preserves external decision");
            }
            for (boolean cancel : new boolean[]{false, true}) {
                var denial = new DenyCraftingUse(f.actor, f.origin, cancel);
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(denial);
                try {
                    var before = owner.attachments().savePersistent();
                    use(f.actor, f.origin, Direction.EAST);
                    require(denial.observed && f.actor.containerMenu == f.actor.inventoryMenu
                        && before.equals(owner.attachments().savePersistent()), "real gameMode respects prior cancel/explicit block denial");
                } finally { net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(denial); }
            }
            var bare = new PlayerInteractEvent.RightClickBlock(f.actor, InteractionHand.MAIN_HAND, f.origin, hit(f.origin, Direction.WEST));
            CraftingCoverInteractions.onRightClickBlock(bare); require(bare.getUseBlock().isDefault(), "uncovered face untouched");
            f.set(f.origin, Blocks.AIR.defaultBlockState()); var mass = f.machine(f.origin, MASS);
            f.actor.setShiftKeyDown(false); var supplied = cover(1001); f.actor.setItemInHand(InteractionHand.MAIN_HAND, supplied);
            use(f.actor, f.origin, Direction.NORTH); f.actor.closeContainer();
            require(supplied.isEmpty() && mass.attachments().attachment(AttachmentSide.NORTH).orElseThrow().id().equals(CraftingCoverState.ID), "mass storage front keeps its supported opaque Crafting cover");
            open(f.actor, f.origin, Direction.NORTH, ItemStack.EMPTY, false); f.actor.closeContainer();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_crafting")
    public static void b04crafting_old_fields_passive_ticks_fresh_owner_roundtrip_and_remote_pipeline_contents(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, DRAWER);
        owner.drawer().setItem(0, named(Items.EMERALD, 7, "original drawer contents"));
        owner.attachments().install(AttachmentSide.EAST, historical());
        owner.attachments().install(AttachmentSide.UP, Gt6Attachments.ITEM_FILTER.defaultAttachment());
        var expected = owner.attachments().savePersistent(); var payload = owner.drawer().getItem(0).copy();
        Probe probe = new Probe(helper, 5, tick -> {}, tick -> {
            require(expected.equals(owner.attachments().savePersistent()), "ordinary ticks never rewrite signal/mode spelling/configuration");
            require(f.actor.containerMenu == f.actor.inventoryMenu, "tick never opens a menu");
        });
        helper.startSequence().thenWaitUntil(probe::await).thenExecute(() -> {
            var saved = owner.saveWithoutMetadata(f.level.registryAccess());
            for (int generation = 0; generation < 2; generation++) {
                var fresh = (org.gt6modern.neoforge.machine.MachineBlockEntity) owner.getType().create(f.origin, owner.getBlockState());
                require(fresh != null, "fresh registered drawer owner"); fresh.loadWithComponents(saved, f.level.registryAccess());
                require(expected.equals(fresh.attachments().savePersistent()) && ItemStack.matches(payload, fresh.drawer().getItem(0)), "fresh drawer preserves all old fields and full contents");
                saved = fresh.saveWithoutMetadata(f.level.registryAccess());
            }
            var source = f.origin.south(4); var target = source.west(2); var chest = source.west(3);
            var endpoint = state("gt6modern:machine/storage_item/10060").setValue(BlockStateProperties.FACING, Direction.WEST);
            f.set(source, endpoint); f.set(target, endpoint); f.set(source.west(), state("gt6modern:longdistpipe_01"));
            var container = f.chest(chest); container.setItem(0, payload.copy());
            var pipeline = (org.gt6modern.neoforge.machine.LongDistanceItemPipelineBlockEntity) f.level.getBlockEntity(source);
            pipeline.attachments().install(AttachmentSide.EAST, historical());
            pipeline.attachments().install(AttachmentSide.UP, Gt6Attachments.ITEM_FILTER.defaultAttachment());
            var covers = pipeline.attachments().savePersistent(); var pipeSave = pipeline.saveWithoutMetadata(f.level.registryAccess());
            for (int generation = 0; generation < 2; generation++) {
                var fresh = new org.gt6modern.neoforge.machine.LongDistanceItemPipelineBlockEntity(source, endpoint);
                fresh.loadWithComponents(pipeSave, f.level.registryAccess());
                require(covers.equals(fresh.attachments().savePersistent()), "fresh dedicated endpoint preserves old cover fields");
                f.level.removeBlockEntity(source); f.level.setBlockEntity(fresh);
                require(ItemStack.matches(payload, container.getItem(0)), "remote inventory remains in its real chest");
                pipeSave = fresh.saveWithoutMetadata(f.level.registryAccess());
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_crafting")
    public static void b04crafting_drawer_and_hopper_real_dispatch_rejects_over_budget_crowbar(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (String id : List.of(DRAWER, "gt6modern:machine/storage_item/8200191")) {
                f.set(f.origin, Blocks.AIR.defaultBlockState()); var owner = f.machine(f.origin, id);
                Direction face = owner.hopper() == null ? Direction.EAST : Direction.UP;
                var side = AttachmentDirections.attachmentSide(face);
                installCrafting(f.actor, owner, face);
                var worn = B04ConveyorCoverLifecycleGameTests.worn("crowbar", 1); var before = worn.copy();
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, worn); use(f.actor, f.origin, face);
                require(ItemStack.matches(before, worn) && owner.attachments().attachment(side).orElseThrow().id().equals(CraftingCoverState.ID), "real specialized block cannot bypass budget rejection");
                var paid = tool("crowbar"); before = paid.copy(); f.actor.setItemInHand(InteractionHand.MAIN_HAND, paid);
                int countBefore = B04ConveyorCoverLifecycleGameTests.inventoryCount(f.actor, cover(1001));
                use(f.actor, f.origin, face); assertWork(before, paid, "crowbar", 10000);
                require(owner.attachments().attachment(side).isEmpty(), "real specialized block delegates paid removal");
                require(B04ConveyorCoverLifecycleGameTests.inventoryCount(f.actor, cover(1001)) == countBefore + 1, "exact one refund");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_crafting")
    public static void b04crafting_two_players_compete_for_one_paid_removal(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var owner = f.machine(f.origin, DRAWER); installCrafting(f.actor, owner, Direction.EAST);
            var other = player(f.level, f.origin);
            try {
                var first = tool("crowbar"); var second = tool("crowbar"); var beforeFirst = first.copy(); var beforeSecond = second.copy();
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, first); other.setItemInHand(InteractionHand.MAIN_HAND, second);
                use(f.actor, f.origin, Direction.EAST); use(other, f.origin, Direction.EAST);
                assertWork(beforeFirst, first, "crowbar", 10000);
                require(ItemStack.matches(beforeSecond, second) && owner.attachments().attachment(AttachmentSide.EAST).isEmpty(), "losing request neither pays nor removes twice");
                require(B04ConveyorCoverLifecycleGameTests.inventoryCount(f.actor, cover(1001))
                    + B04ConveyorCoverLifecycleGameTests.inventoryCount(other, cover(1001)) == 1, "exactly one returned cover across players");
            } finally { close(other); }
        }
        helper.succeed();
    }

    public static final class DenyCraftingUse {
        final ServerPlayer player; final BlockPos pos; final boolean cancel; boolean observed;
        DenyCraftingUse(ServerPlayer player, BlockPos pos, boolean cancel) { this.player = player; this.pos = pos; this.cancel = cancel; }
        @net.neoforged.bus.api.SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGH)
        public void deny(PlayerInteractEvent.RightClickBlock event) {
            if (event.getEntity() != player || !event.getPos().equals(pos)) return;
            observed = true;
            if (cancel) event.setCanceled(true); else event.setUseBlock(TriState.FALSE);
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_crafting")
    public static void b04crafting_rotated_bookshelf_retains_paid_crowbar_recovery(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var owner = f.machine(f.origin, "gt6modern:machine/storage_item/7000226");
            installCrafting(f.actor, owner, Direction.EAST);
            var wrench = tool("wrench"); var before = wrench.copy(); f.actor.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            use(f.actor, f.origin, Direction.EAST); assertWork(before, wrench, "wrench", 10000);
            require(owner.getBlockState().getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) == Direction.EAST
                && !owner.canInstallAttachment(AttachmentSide.EAST), "real rotation retains cover on newly forbidden book face");
            recoverForbiddenCrafting(f, owner, Direction.EAST);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_crafting")
    public static void b04crafting_historical_drawer_and_hopper_forbidden_faces_remain_recoverable(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (String id : List.of(DRAWER, "gt6modern:machine/storage_item/8200191")) {
                f.set(f.origin, Blocks.AIR.defaultBlockState()); var original = f.machine(f.origin, id);
                Direction face = original.hopper() == null ? Direction.NORTH : Direction.EAST;
                var side = AttachmentDirections.attachmentSide(face);
                require(!original.canInstallAttachment(side), "historical fixture is forbidden for new placement");
                // A supported historical record, not a new placement path or manufacturing claim.
                original.attachments().install(side, historical());
                original.attachments().install(AttachmentSide.UP, Gt6Attachments.ITEM_FILTER.defaultAttachment());
                var saved = original.saveWithFullMetadata(f.level.registryAccess());
                var fresh = BlockEntity.loadStatic(f.origin, original.getBlockState(), saved, f.level.registryAccess());
                require(fresh instanceof org.gt6modern.neoforge.machine.MachineBlockEntity, "historical configured owner loads fresh");
                f.level.removeBlockEntity(f.origin); f.level.setBlockEntity(fresh);
                var owner = (org.gt6modern.neoforge.machine.MachineBlockEntity) fresh;
                recoverForbiddenCrafting(f, owner, face);
                require(owner.attachments().attachment(AttachmentSide.UP).orElseThrow().equals(Gt6Attachments.ITEM_FILTER.defaultAttachment()), "other historical cover preserved");
            }
        }
        helper.succeed();
    }

    private static void recoverForbiddenCrafting(Fixture f, org.gt6modern.neoforge.machine.MachineBlockEntity owner, Direction face) {
        var side = AttachmentDirections.attachmentSide(face); var original = owner.attachments().attachment(side).orElseThrow();
        int countBefore = B04ConveyorCoverLifecycleGameTests.inventoryCount(f.actor, cover(1001));
        f.actor.setPos(Vec3.atCenterOf(f.origin).add(0, 0, 1.5)); f.actor.setShiftKeyDown(true);
        var insufficient = B04ConveyorCoverLifecycleGameTests.worn("crowbar", 99); var before = insufficient.copy();
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, insufficient); use(f.actor, f.origin, face);
        require(ItemStack.matches(before, insufficient) && owner.attachments().attachment(side).orElseThrow().equals(original)
            && B04ConveyorCoverLifecycleGameTests.inventoryCount(f.actor, cover(1001)) == countBefore, "forbidden-face insufficient work preserves tool/cover/refund");
        var paid = B04ConveyorCoverLifecycleGameTests.worn("crowbar", 100); before = paid.copy();
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, paid); use(f.actor, f.origin, face); assertWork(before, paid, "crowbar", 10000);
        require(owner.attachments().attachment(side).isEmpty()
            && B04ConveyorCoverLifecycleGameTests.inventoryCount(f.actor, cover(1001)) == countBefore + 1, "actual block route recovers one paid1001 despite new-placement restriction");
        // Recovery does not turn the face into a legal installation target.
        var replacement = cover(1001); f.actor.setShiftKeyDown(false); f.actor.setItemInHand(InteractionHand.MAIN_HAND, replacement);
        use(f.actor, f.origin, face); f.actor.closeContainer();
        require(replacement.getCount() == 1 && owner.attachments().attachment(side).isEmpty(), "forbidden new placement remains forbidden after recovery");
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
}
