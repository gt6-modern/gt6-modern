// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Native server entry points with ordinary in-process ServerPlayers; no TCP-client claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04KeyLockedSafeGameTests {
    public static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    public static final String LEAD = "gt6modern:machine/storage_item/3000180";
    public static final BlockPos REL = new BlockPos(2, 2, 2);
    public static void require(boolean value, String reason) { if (!value) throw new GameTestAssertException(reason); }
    public static java.util.List<MachineCatalogEntry> entries() {
        return MachineCatalog.loadDefault().entries().stream().filter(CatalogKeyLockedSafeRuntime::handles).toList();
    }
    public static ItemStack item(String id) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        require(!stack.isEmpty(), "Unregistered item " + id); return stack;
    }
    public static MachineBlockEntity place(ServerLevel level, BlockPos pos, String id, Direction front) {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id)).get();
        require(block instanceof KeyLockedSafeBlock, "Safe must have dedicated six-facing shell " + id);
        level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(KeyLockedSafeBlock.FACING, front));
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "Safe host missing");
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        require(host.keyLockedSafe() != null, "Safe runtime missing"); return host;
    }
    public static ServerPlayer player(ServerLevel level, BlockPos pos, UUID id) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(id, "b04-safe"), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND); new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL); player.setPos(Vec3.atCenterOf(pos).add(0, 0, 2)); return player;
    }
    public static ServerPlayer player(ServerLevel level, BlockPos pos) { return player(level, pos, UUID.randomUUID()); }
    public static void close(ServerPlayer player) { B04StorageInserterGameTests.closePlayer(player); }
    public static void clear(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host && host.keyLockedSafe() != null) host.keyLockedSafe().clearContent();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).forEach(net.minecraft.world.entity.Entity::discard);
    }
    public static net.minecraft.world.InteractionResult click(ServerPlayer player, BlockPos pos, Direction side) {
        return B04StorageInserterGameTests.click(player, pos, side, InteractionHand.MAIN_HAND);
    }
    public static ItemStack wrench(String role, String material) {
        ItemStack tool = item("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(tool, new ToolItemState(1, MaterialId.gt6Modern(material), MaterialId.gt6Modern("spruce"),
            1_000_000, 0, 0, 0, 0, "default")); return tool;
    }

    public static ItemStack key(long id) {
        return org.gt6modern.neoforge.item.DungeonKeyItem.createStack(
            org.gt6modern.neoforge.item.DungeonKeyItems.BRASS_KEY.get(), id, "key fixture");
    }
    public static void unlock(ServerPlayer player, BlockPos pos, Direction side, long key) {
        player.setItemInHand(InteractionHand.MAIN_HAND, key(key));
        require(click(player, pos, side).consumesAction(), "key failed");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 150)
    public static void allSixtyStartClosedWithFifteenSlotsAndNoAutomationOnAnyFaceOrUnsided(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            require(entries().size() == 60, "incomplete family");
            for (var entry : entries()) {
                var host = place(level, pos, entry.id().toString(), Direction.UP);
                require(host.keyLockedSafe().getContainerSize() == 15 && host.keyLockedSafe().keyId() == 0
                    && !host.keyLockedSafe().opened(), "bad initial state");
                require(!click(actor, pos, Direction.UP).consumesAction() && actor.containerMenu == actor.inventoryMenu,
                    "unbound safe must begin closed");
                unlock(actor, pos, Direction.DOWN, 813L);
                require(host.keyLockedSafe().opened(), "a brass key must bind every material safe");
                for (Direction side : Direction.values()) {
                    require(level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side) == null, "item automation leaked");
                    require(level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side) == null, "fluid automation leaked");
                }
                require(level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null) == null, "unsided item automation leaked");
                require(level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null) == null, "unsided fluid automation leaked");
                require(!((Object) host instanceof net.minecraft.world.Container), "vanilla hopper Container bypass");
                clear(level, pos);
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void keysWorkOnAllFacesIncludingSneakingAndWrongKeyMayUseAnOpenFront(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (Direction front : Direction.values()) {
                var host = place(level, pos, LEAD, front);
                for (Direction side : Direction.values()) {
                    actor.setShiftKeyDown(true); unlock(actor, pos, side, 73);
                    require(host.keyLockedSafe().opened(), "sneak key did not open on " + side);
                    require(level.getBlockState(pos).getValue(MachineBlock.VISUAL_STATE) == MachineVisualState.ACTIVE, "open model state not synchronized");
                    actor.setShiftKeyDown(false); unlock(actor, pos, side, 73);
                    require(!host.keyLockedSafe().opened(), "matching key did not close");
                    require(level.getBlockState(pos).getValue(MachineBlock.VISUAL_STATE) == MachineVisualState.IDLE, "closed model state not synchronized");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, key(74)); click(actor, pos, side);
                    require(!host.keyLockedSafe().opened() && host.keyLockedSafe().keyId() == 73, "wrong key changed lock");
                }
                actor.setShiftKeyDown(false); unlock(actor, pos, front.getOpposite(), 73);
                actor.setItemInHand(InteractionHand.MAIN_HAND, key(74));
                require(click(actor, pos, front).consumesAction() && actor.containerMenu instanceof MechanicalSafeMenu,
                    "wrong-key fallback should permit ordinary GUI while open");
                require(host.keyLockedSafe().keyId() == 73 && host.keyLockedSafe().opened(), "wrong key rebound lock");
                actor.closeContainer(); actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); clear(level, pos);
            }
            helper.succeed();
        } finally { actor.setShiftKeyDown(false); close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void openingPermitsAnyPlayerButRelockingImmediatelyRevokesBothMenusAndAllMutationPaths(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var first = player(level, pos); var second = player(level, pos);
        try {
            for (Direction front : Direction.values()) {
                var host = place(level, pos, LEAD, front); unlock(first, pos, front.getOpposite(), 55);
                require(!click(second, pos, front.getOpposite()).consumesAction() && second.containerMenu == second.inventoryMenu, "back face opened GUI");
                require(click(first, pos, front).consumesAction() && first.containerMenu instanceof MechanicalSafeMenu, "first menu absent");
                require(click(second, pos, front).consumesAction() && second.containerMenu instanceof MechanicalSafeMenu, "open safe acquired an owner gate");
                var a = (MechanicalSafeMenu) first.containerMenu; var b = (MechanicalSafeMenu) second.containerMenu;
                host.keyLockedSafe().setItem(14, new ItemStack(Items.DIAMOND, 3));
                b.clicked(14, 0, ClickType.PICKUP, second);
                require(b.getCarried().getCount() == 3, "other player could not access open safe");
                b.clicked(14, 0, ClickType.PICKUP, second);
                a.setCarried(new ItemStack(Items.EMERALD, 4));
                a.clicked(-999, 0, ClickType.QUICK_CRAFT, first); a.clicked(0, 1, ClickType.QUICK_CRAFT, first);
                unlock(second, pos, front.getOpposite(), 55); // Source has no owner: either player may relock.
                var snapshot = host.keyLockedSafe().save(level.registryAccess());
                require(!a.stillValid(first) && !b.stillValid(second), "relocked menu still valid");
                a.clicked(1, 1, ClickType.QUICK_CRAFT, first); a.clicked(-999, 2, ClickType.QUICK_CRAFT, first);
                for (ClickType type : ClickType.values()) {
                    a.clicked(14, 0, type, first); b.clicked(14, 0, type, second);
                }
                require(a.quickMoveStack(first, 14).isEmpty() && b.quickMoveStack(second, 14).isEmpty(), "locked shift-click succeeded");
                require(snapshot.equals(host.keyLockedSafe().save(level.registryAccess())) && a.getCarried().getCount() == 4
                    && b.getCarried().isEmpty(), "locking mid-drag/click changed contents");
                a.setCarried(ItemStack.EMPTY); first.closeContainer(); second.closeContainer(); clear(level, pos);
            }
            helper.succeed();
        } finally { close(first); close(second); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void explicitBlankFixtureMintsOrClonesOnlyOpenLocksWithoutToggling(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos); var other = player(level, pos);
        try {
            var host = place(level, pos, LEAD, Direction.NORTH);
            actor.setItemInHand(InteractionHand.MAIN_HAND, key(0));
            require(click(actor, pos, Direction.DOWN).consumesAction(), "blank fixture failed to mint");
            long id = org.gt6modern.neoforge.item.DungeonKeyItem.getKeyId(actor.getMainHandItem());
            require(id != 0 && id == host.keyLockedSafe().keyId() && host.keyLockedSafe().opened(), "mint did not bind and open");
            other.setItemInHand(InteractionHand.MAIN_HAND, key(0)); click(other, pos, Direction.EAST);
            require(org.gt6modern.neoforge.item.DungeonKeyItem.getKeyId(other.getMainHandItem()) == id
                && host.keyLockedSafe().opened(), "blank clone must preserve opened");
            click(actor, pos, Direction.WEST); require(!host.keyLockedSafe().opened(), "original key failed to relock");
            ItemStack clone = other.getMainHandItem().copy(); other.setItemInHand(InteractionHand.MAIN_HAND, key(0));
            click(other, pos, Direction.UP);
            require(org.gt6modern.neoforge.item.DungeonKeyItem.getKeyId(other.getMainHandItem()) == 0 && !host.keyLockedSafe().opened(), "closed safe allowed clone");
            other.setItemInHand(InteractionHand.MAIN_HAND, clone); click(other, pos, Direction.SOUTH);
            require(host.keyLockedSafe().opened(), "cloned key does not control same lock");
            helper.succeed();
        } finally { close(actor); close(other); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void closedSafeBlocksNativeMiningAndCoversButAnyPlayerCanRotateAndHarvestAfterUnlock(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos); var stranger = player(level, pos);
        try {
            var host = place(level, pos, LEAD, Direction.NORTH);
            var south = org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(Direction.SOUTH);
            ItemStack tool = wrench("wrench", "steel"); stranger.setItemInHand(InteractionHand.MAIN_HAND, tool);
            click(stranger, pos, Direction.SOUTH); stranger.gameMode.destroyBlock(pos);
            require(level.getBlockEntity(pos) == host && host.getBlockState().getValue(KeyLockedSafeBlock.FACING) == Direction.NORTH,
                "closed safe allowed rotate/mining");
            require(ToolItemStateAdapter.read(tool).orElseThrow().damage() == 0, "denied tool action was charged");
            stranger.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get()));
            click(stranger, pos, Direction.SOUTH);
            var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
            org.gt6modern.neoforge.attachment.SideAttachmentInteractions.useItemOn(stranger.getMainHandItem(), level, pos, stranger, hit);
            require(host.attachments().attachment(south).isEmpty() && stranger.getMainHandItem().getCount() == 1, "closed safe cover gate bypassed");
            unlock(actor, pos, Direction.DOWN, 501);
            click(stranger, pos, Direction.SOUTH); require(host.attachments().attachment(south).isPresent(), "open safe forbids other player's cover");
            stranger.setItemInHand(InteractionHand.MAIN_HAND, tool); click(stranger, pos, Direction.SOUTH);
            require(level.getBlockState(pos).getValue(KeyLockedSafeBlock.FACING) == Direction.SOUTH && host.attachments().attachment(south).isEmpty(), "new front did not eject cover");
            for (Direction front : Direction.values()) {
                click(stranger, pos, front);
                require(level.getBlockState(pos).getValue(KeyLockedSafeBlock.FACING) == front, "six-way wrench failed " + front);
                require(!host.canInstallAttachment(org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(front)), "front accepted cover");
            }
            host.keyLockedSafe().setItem(0, new ItemStack(Items.DIAMOND, 7));
            long before = ToolItemStateAdapter.read(tool).orElseThrow().damage();
            require(stranger.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), "other player cannot harvest opened safe");
            require(stranger.getInventory().countItem(item(LEAD).getItem()) == 1, "wrench failed to collect only shell");
            require(ToolItemStateAdapter.read(tool).orElseThrow().damage() - before == 400, "source lead wrench fee changed");
            var loose = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3));
            require(loose.stream().filter(e -> e.getItem().is(Items.DIAMOND)).mapToInt(e -> e.getItem().getCount()).sum() == 7,
                "inventory not scattered exactly once");
            require(loose.stream().filter(e -> e.getItem().is(org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get()))
                .mapToInt(e -> e.getItem().getCount()).sum() == 1, "cover not dropped exactly once");
            require(host.keyLockedSafe().takeContentsForRemoval().isEmpty(), "removal replay duplicates inventory");
            helper.succeed();
        } finally { close(actor); close(stranger); clear(level, pos); }
    }
    /** Genuine old generic3000180 envelope: six paid covers and no Key Locked Safe payload. */
    static net.minecraft.nbt.CompoundTag legacyKeyedLeadCoverSave(MachineBlockEntity host, ServerLevel level) {
        var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, level.registryAccess());
        var machine = saved.getCompound("gt6modern_machine"); machine.remove("key_locked_safe");
        var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
            org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
        var shutter = org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment()
            .withState(org.gt6modern.core.attachment.AttachmentFields.of("mode", "inverted"));
        for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) covers.install(side, shutter);
        machine.put("covers", covers.savePersistent()); return saved;
    }
    static void requireFiveLegalKeyedCovers(MachineBlockEntity host, Direction front) {
        for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) {
            var installed = host.attachments().attachment(side);
            boolean legal = side != org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(front);
            require(installed.isPresent() == legal, "keyed migration front/side rule " + front + "/" + side);
            if (legal) require(installed.orElseThrow().state().require("mode").equals("inverted"), "legal keyed cover state changed");
        }
    }
    static int looseKeyedShutters(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).stream()
            .filter(e -> e.getItem().is(org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get()))
            .mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest(template = TEMPLATE)
    public static void migratedKeyedLeadFrontCoverPreservesLockAndRefundsOnce(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        var actor = player(level, pos); var stranger = player(level, pos);
        try {
            for (Direction front : Direction.values()) {
                var host = place(level, pos, LEAD, front);
                host.loadAdditional(legacyKeyedLeadCoverSave(host, level), level.registryAccess());
                requireFiveLegalKeyedCovers(host, front);
                require(host.keyLockedSafe().keyId() == 0 && !host.keyLockedSafe().opened(), "migration unlocked or bound old generic safe");
                require(!click(actor, pos, front).consumesAction() && actor.containerMenu == actor.inventoryMenu, "migration bypassed closed gate");
                unlock(actor, pos, front, 441992L);
                require(click(stranger, pos, front).consumesAction() && stranger.containerMenu instanceof MechanicalSafeMenu,
                    "displaced front cover still blocked shared open menu"); stranger.closeContainer();
                actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get()));
                click(actor, pos, front); actor.closeContainer();
                require(actor.getMainHandItem().getCount() == 1, "front installation consumed a new cover");
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                unlock(actor, pos, front, 441992L); // Re-lock before saving/refunding; recovery must not unlock.
                var beforeTick = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(beforeTick, level.registryAccess());
                require(beforeTick.getCompound("gt6modern_machine").contains("key_locked_safe_displaced_covers", 10), "paid front cover not persisted");
                host.loadAdditional(beforeTick, level.registryAccess());
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(host.keyLockedSafe().keyId() == 441992L && !host.keyLockedSafe().opened(), "refund changed persisted lock");
                require(looseKeyedShutters(level, pos) == 1, "first refund must return exactly one paid front cover");
                var afterTick = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(afterTick, level.registryAccess());
                require(!afterTick.getCompound("gt6modern_machine").contains("key_locked_safe_displaced_covers"), "refund remained pending");
                host.loadAdditional(afterTick, level.registryAccess());
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(looseKeyedShutters(level, pos) == 1, "post-refund reload duplicated cover");
                requireFiveLegalKeyedCovers(host, front);
                clear(level, pos);
            }
            helper.succeed();
        } finally { close(actor); close(stranger); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void migratedKeyedLeadFrontCoverReturnsOnUnlockedPreTickRemoval(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            var host = place(level, pos, LEAD, Direction.NORTH);
            host.loadAdditional(legacyKeyedLeadCoverSave(host, level), level.registryAccess());
            actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel"));
            actor.gameMode.destroyBlock(pos);
            require(level.getBlockEntity(pos) == host && host.keyLockedSafe().keyId() == 0
                && !host.keyLockedSafe().opened(), "migration bypassed locked native removal");
            require(looseKeyedShutters(level, pos) == 0, "failed locked removal drained covers");
            unlock(actor, pos, Direction.NORTH, 771881L);
            actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel"));
            require(actor.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), "pre-tick keyed harvest failed");
            require(looseKeyedShutters(level, pos) == 6, "break must return five live and one pending covers");
            host.dropKeyLockedSafeLegacyCovers(level, pos);
            require(looseKeyedShutters(level, pos) == 6, "replayed keyed recovery duplicated front cover");
            require(actor.getInventory().countItem(item(LEAD).getItem()) == 1, "keyed shell duplicated or lost");
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void unreadableKeyedPaidCoverPreservesSharedLockAndRejectsHarvestAndExplosion(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        var actor = player(level, pos); var stranger = player(level, pos);
        try {
            for (Direction front : Direction.values()) {
                var host = place(level, pos, LEAD, front); unlock(actor, pos, front, -778813L);
                host.keyLockedSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
                var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, level.registryAccess());
                var raw = new net.minecraft.nbt.CompoundTag(); raw.putInt("schema_version", Integer.MAX_VALUE);
                raw.putString("paid_identity", "must remain byte-for-byte NBT-equivalent");
                saved.getCompound("gt6modern_machine").put("key_locked_safe_displaced_covers", raw.copy());
                host.loadAdditional(saved, level.registryAccess());
                require(host.hasUnrecoverableKeyLockedSafeCovers(), "unsupported pending was not quarantined");
                require(host.keyLockedSafe().keyId() == -778813L && host.keyLockedSafe().opened(), "cover recovery changed shared lock");
                require(click(actor, pos, front).consumesAction() && actor.containerMenu instanceof MechanicalSafeMenu,
                    "unreadable cover must not deny open inventory access");
                var menu = (MechanicalSafeMenu) actor.containerMenu;
                menu.clicked(14, 0, ClickType.PICKUP, stranger);
                require(host.keyLockedSafe().getItem(14).getCount() == 7, "another player forged this viewer menu");
                menu.clicked(14, 0, ClickType.PICKUP, actor);
                require(menu.getCarried().getCount() == 7, "actor could not retrieve contents");
                menu.clicked(14, 0, ClickType.PICKUP, actor); actor.closeContainer();
                require(click(stranger, pos, front).consumesAction() && stranger.containerMenu instanceof MechanicalSafeMenu,
                    "opaque recovery added an actor restriction to an open shared safe"); stranger.closeContainer();
                actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel"));
                actor.gameMode.destroyBlock(pos);
                require(level.getBlockEntity(pos) == host && host.keyLockedSafe().getItem(14).getCount() == 7,
                    "native harvest removed quarantined host");
                require(ToolItemStateAdapter.read(actor.getMainHandItem()).orElseThrow().damage() == 0, "denied harvest charged wrench");
                require(actor.getInventory().countItem(item(LEAD).getItem()) == 0, "denied harvest generated shell");
                for (var mode : new net.minecraft.world.level.Explosion.BlockInteraction[] {
                        net.minecraft.world.level.Explosion.BlockInteraction.DESTROY,
                        net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                    var center = Vec3.atCenterOf(pos);
                    var explosion = new net.minecraft.world.level.Explosion(level, null, center.x, center.y, center.z, 1.0F, false, mode);
                    var shellDrops = new java.util.ArrayList<ItemStack>();
                    host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shellDrops.add(stack.copy()));
                    require(level.getBlockEntity(pos) == host && shellDrops.isEmpty(), "explosion deleted record or generated free shell");
                }
                unlock(actor, pos, front, -778813L); // Cover recovery must not prevent normal re-locking.
                require(!host.keyLockedSafe().opened() && !click(stranger, pos, front).consumesAction(),
                    "opaque recovery bypassed the closed gate");
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                var resaved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(resaved, level.registryAccess());
                require(raw.equals(resaved.getCompound("gt6modern_machine").get("key_locked_safe_displaced_covers")), "raw pending changed");
                host.loadAdditional(resaved, level.registryAccess());
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(host.hasUnrecoverableKeyLockedSafeCovers() && looseKeyedShutters(level, pos) == 0,
                    "unreadable record was dropped or fabricated a cover");
                require(host.keyLockedSafe().keyId() == -778813L && !host.keyLockedSafe().opened()
                    && host.keyLockedSafe().getItem(14).getCount() == 7, "reload changed key, closed state or inventory");
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); clear(level, pos);
            }
            helper.succeed();
        } finally { close(actor); close(stranger); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void readableKeyedQuarantineReloadRefundsOnceWithoutUnlocking(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            var host = place(level, pos, LEAD, Direction.NORTH);
            var saved = legacyKeyedLeadCoverSave(host, level);
            var raw = new net.minecraft.nbt.CompoundTag(); raw.putInt("schema_version", Integer.MAX_VALUE);
            saved.getCompound("gt6modern_machine").put("key_locked_safe_displaced_covers", raw.copy());
            host.loadAdditional(saved, level.registryAccess());
            requireFiveLegalKeyedCovers(host, Direction.NORTH);
            require(host.keyLockedSafe().keyId() == 0 && !host.keyLockedSafe().opened(), "migration unlocked old generic safe");
            unlock(actor, pos, Direction.NORTH, -778813L);
            require(click(actor, pos, Direction.NORTH).consumesAction(), "new front migration failed beside opaque pending"); actor.closeContainer();
            unlock(actor, pos, Direction.NORTH, -778813L);
            host.keyLockedSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
            var before = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(before, level.registryAccess());
            var machine = before.getCompound("gt6modern_machine");
            require(raw.equals(machine.get("key_locked_safe_quarantined_covers")), "new front overwrote opaque original");
            var supportedRecord = machine.getCompound("key_locked_safe_displaced_covers").copy();
            MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
            require(looseKeyedShutters(level, pos) == 1 && host.hasUnrecoverableKeyLockedSafeCovers(), "known pending must refund without losing opaque");
            var after = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(after, level.registryAccess());
            host.loadAdditional(after, level.registryAccess()); MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
            require(looseKeyedShutters(level, pos) == 1, "known pending replayed after reload");
            // Simulate restoring the supported schema/registration before reload, not guessing a paid identity.
            after.getCompound("gt6modern_machine").put("key_locked_safe_quarantined_covers", supportedRecord);
            host.loadAdditional(after, level.registryAccess());
            require(!host.hasUnrecoverableKeyLockedSafeCovers(), "readable quarantine remained permanently locked");
            require(host.keyLockedSafe().keyId() == -778813L && !host.keyLockedSafe().opened()
                && host.keyLockedSafe().getItem(14).getCount() == 7, "recovered quarantine changed key/closed/inventory");
            MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
            require(looseKeyedShutters(level, pos) == 2, "recovered paid record did not refund exactly once");
            var recovered = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(recovered, level.registryAccess());
            require(!recovered.getCompound("gt6modern_machine").contains("key_locked_safe_quarantined_covers"), "recovered quarantine persisted");
            host.loadAdditional(recovered, level.registryAccess()); MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
            require(looseKeyedShutters(level, pos) == 2, "recovered quarantine duplicated on reload");
            actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel")); actor.gameMode.destroyBlock(pos);
            require(level.getBlockEntity(pos) == host && !host.keyLockedSafe().opened(), "recovery bypassed locked removal");
            unlock(actor, pos, Direction.NORTH, -778813L);
            actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel")); actor.gameMode.destroyBlock(pos);
            require(level.isEmptyBlock(pos) && looseKeyedShutters(level, pos) == 7, "successful recovery did not restore normal harvest");
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void unreadableKeyedMainStateSurvivesExplosionsUntilExactReadableRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        var actor = player(level, pos); var stranger = player(level, pos);
        try {
            for (boolean opened : new boolean[] {false, true}) {
                var initial = place(level, pos, LEAD, Direction.NORTH); unlock(actor, pos, Direction.NORTH, Long.MIN_VALUE);
                if (!opened) unlock(actor, pos, Direction.NORTH, Long.MIN_VALUE);
                initial.keyLockedSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
                var supported = new net.minecraft.nbt.CompoundTag(); initial.saveAdditional(supported, level.registryAccess());
                var valid = supported.getCompound("gt6modern_machine").getCompound("key_locked_safe");
                var future = valid.copy(); future.putInt("schema_version", Integer.MAX_VALUE);
                var badItems = valid.copy(); badItems.putString("Items", "unknown inventory representation");
                var badCount = valid.copy(); badCount.getList("Items", 10).getCompound(0).putInt("count", 100);
                var unknownComponent = valid.copy(); var unknownPatch = new net.minecraft.nbt.CompoundTag();
                unknownPatch.putString("gt6modern:unavailable_safe_component", "paid component");
                unknownComponent.getList("Items", 10).getCompound(0).put("components", unknownPatch);
                var badComponent = valid.copy(); var badPatch = new net.minecraft.nbt.CompoundTag();
                badPatch.putString("minecraft:damage", "not a number");
                badComponent.getList("Items", 10).getCompound(0).put("components", badPatch);
                for (net.minecraft.nbt.Tag raw : java.util.List.of(future, badItems, badCount, unknownComponent,
                        badComponent, net.minecraft.nbt.StringTag.valueOf("opaque safe"))) {
                    clear(level, pos); var host = place(level, pos, LEAD, Direction.NORTH);
                    var broken = supported.copy(); broken.getCompound("gt6modern_machine").put("key_locked_safe", raw.copy());
                    host.loadAdditional(broken, level.registryAccess());
                    require(host.hasUnreadableKeyLockedSafeState(), "malformed main state was accepted or discarded");
                    require(!click(actor, pos, Direction.NORTH).consumesAction(), "opaque main state granted menu access");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, key(Long.MIN_VALUE));
                    require(!click(actor, pos, Direction.SOUTH).consumesAction(), "opaque main state accepted a key");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    require(host.hasUnreadableKeyLockedSafeState() && !host.keyLockedSafe().allowInteraction(actor), "key bypassed opaque state");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel")); actor.gameMode.destroyBlock(pos);
                    require(level.getBlockEntity(pos) == host && ToolItemStateAdapter.read(actor.getMainHandItem()).orElseThrow().damage() == 0,
                        "opaque main state allowed harvest or charged its denied tool");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    for (var mode : new net.minecraft.world.level.Explosion.BlockInteraction[] {
                            net.minecraft.world.level.Explosion.BlockInteraction.DESTROY,
                            net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                        var center = Vec3.atCenterOf(pos);
                        var explosion = new net.minecraft.world.level.Explosion(level, null, center.x, center.y, center.z, 1, false, mode);
                        var shells = new java.util.ArrayList<ItemStack>();
                        host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shells.add(stack.copy()));
                        require(level.getBlockEntity(pos) == host && shells.isEmpty(), "explosion removed opaque main state or emitted shell");
                    }
                    MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                    var resaved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(resaved, level.registryAccess());
                    require(raw.equals(resaved.getCompound("gt6modern_machine").get("key_locked_safe")), "opaque main record changed on save");
                    host.loadAdditional(resaved, level.registryAccess());
                    require(raw.equals(host.keyLockedSafe().saveWorldState(level.registryAccess())), "opaque main record changed on reload");
                    require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(),
                        "denied removal emitted loose contents");
                    // The fixture restores the original supported record, never invents a password or an owner.
                    host.loadAdditional(supported, level.registryAccess());
                    require(!host.hasUnreadableKeyLockedSafeState() && host.keyLockedSafe().keyId() == Long.MIN_VALUE
                        && host.keyLockedSafe().opened() == opened && host.keyLockedSafe().getItem(14).getCount() == 7,
                        "supported recovery changed original lock or inventory");
                    require(click(stranger, pos, Direction.NORTH).consumesAction() == opened, "supported recovery changed shared opened gate");
                    stranger.closeContainer();
                    var center = Vec3.atCenterOf(pos);
                    var explosion = new net.minecraft.world.level.Explosion(level, null, center.x, center.y, center.z, 1, false,
                        net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
                    var shells = new java.util.ArrayList<ItemStack>();
                    host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shells.add(stack.copy()));
                    int diamonds = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).stream()
                        .filter(entity -> entity.getItem().is(Items.DIAMOND)).mapToInt(entity -> entity.getItem().getCount()).sum();
                    require(level.isEmptyBlock(pos) && diamonds == 7 && shells.stream().mapToInt(ItemStack::getCount).sum() == 1,
                        "readable open/closed safe no longer has ordinary once-only explosion removal");
                    require(host.keyLockedSafe().takeContentsForRemoval().isEmpty(), "recovered explosion replayed inventory");
                }
                clear(level, pos);
            }
            helper.succeed();
        } finally { close(actor); close(stranger); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void zeroKeyOpenedSaveRemainsOpaqueAndCannotBindOrExposeInventory(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            var donor = place(level, pos, LEAD, Direction.NORTH); donor.keyLockedSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
            var valid = new net.minecraft.nbt.CompoundTag(); donor.saveAdditional(valid, level.registryAccess());
            var broken = valid.copy(); broken.getCompound("gt6modern_machine").getCompound("key_locked_safe").putBoolean("opened", true);
            clear(level, pos); var host = place(level, pos, LEAD, Direction.NORTH); host.loadAdditional(broken, level.registryAccess());
            require(host.hasUnreadableKeyLockedSafeState() && !host.keyLockedSafe().opened() && host.keyLockedSafe().isEmpty(),
                "invalid unbound/open state committed inventory or opened the safe");
            require(!click(actor, pos, Direction.NORTH).consumesAction(), "invalid unbound/open state exposed menu");
            for (long offered : new long[] {0, 998811L}) {
                actor.setItemInHand(InteractionHand.MAIN_HAND, key(offered)); click(actor, pos, Direction.UP);
                require(org.gt6modern.neoforge.item.DungeonKeyItem.getKeyId(actor.getMainHandItem()) == offered,
                    "opaque state minted or changed an offered key");
                require(host.keyLockedSafe().keyId() == 0 && !host.keyLockedSafe().opened(), "opaque zero/open state allowed rebinding");
            }
            actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, level.registryAccess());
            require(saved.getCompound("gt6modern_machine").get("key_locked_safe")
                .equals(broken.getCompound("gt6modern_machine").get("key_locked_safe")), "invalid zero/open raw record was rewritten");
            host.loadAdditional(saved, level.registryAccess()); require(host.hasUnreadableKeyLockedSafeState(), "reload forgot zero/open quarantine");
            host.loadAdditional(valid, level.registryAccess());
            require(!host.hasUnreadableKeyLockedSafeState() && host.keyLockedSafe().keyId() == 0 && !host.keyLockedSafe().opened(),
                "valid unbound/closed state failed recovery");
            unlock(actor, pos, Direction.NORTH, -998811L);
            require(host.keyLockedSafe().keyId() == -998811L && host.keyLockedSafe().opened()
                && host.keyLockedSafe().getItem(14).getCount() == 7, "valid fresh-state binding no longer works");
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void unsupportedKeyedOuterEnvelopePreservesUnknownDataAndCachedPendingUntilRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        var actor = player(level, pos); var stranger = player(level, pos);
        try {
            for (int corruption = 0; corruption < 3; corruption++) for (int payload = 0; payload < 3; payload++) {
                clear(level, pos); var host = place(level, pos, LEAD, Direction.NORTH);
                host.loadAdditional(legacyKeyedLeadCoverSave(host, level), level.registryAccess());
                unlock(actor, pos, Direction.NORTH, -551882L); host.keyLockedSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
                var supported = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(supported, level.registryAccess());
                var broken = supported.copy(); var raw = broken.getCompound("gt6modern_machine");
                if (corruption == 0) raw.putInt("schema_version", 99);
                else if (corruption == 1) raw.remove("schema_version");
                else raw.putString("schema_version", "unknown schema");
                raw.putString("future_paid_metadata", "preserve the entire envelope without schema normalization");
                if (payload != 0) {
                    var main = raw.get("key_locked_safe"); raw.remove("key_locked_safe");
                    if (payload == 2) raw.put("future_renamed_safe", main);
                }
                host.loadAdditional(broken, level.registryAccess());
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(host.hasUnreadableKeyLockedSafeState() && looseKeyedShutters(level, pos) == 0,
                    "unsupported envelope became fresh or drained cached pending cover");
                require(!click(stranger, pos, Direction.NORTH).consumesAction(), "cached opened state bypassed opaque envelope");
                actor.setItemInHand(InteractionHand.MAIN_HAND, key(889999L));
                require(!click(actor, pos, Direction.SOUTH).consumesAction(), "opaque outer envelope accepted rebinding");
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                var resaved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(resaved, level.registryAccess());
                require(raw.equals(resaved.getCompound("gt6modern_machine")), "unsupported envelope lost fields or changed schema");
                clear(level, pos); host = place(level, pos, LEAD, Direction.NORTH); host.loadAdditional(resaved, level.registryAccess());
                actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel")); actor.gameMode.destroyBlock(pos);
                require(level.getBlockEntity(pos) == host && !host.keyLockedSafe().allowInteraction(actor), "fresh host allowed opaque removal/access");
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                actor.setItemInHand(InteractionHand.MAIN_HAND, key(-551882L));
                require(!click(actor, pos, Direction.UP).consumesAction(), "fresh opaque envelope accepted a key");
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                for (var mode : new net.minecraft.world.level.Explosion.BlockInteraction[] {
                        net.minecraft.world.level.Explosion.BlockInteraction.DESTROY,
                        net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                    var center = Vec3.atCenterOf(pos); var shells = new java.util.ArrayList<ItemStack>();
                    var explosion = new net.minecraft.world.level.Explosion(level, null, center.x, center.y, center.z, 1, false, mode);
                    host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shells.add(stack.copy()));
                    require(level.getBlockEntity(pos) == host && shells.isEmpty(), "explosion lost opaque outer data or emitted shell");
                }
                var twice = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(twice, level.registryAccess());
                require(raw.equals(twice.getCompound("gt6modern_machine")), "fresh opaque envelope changed after blocked key/explosion");
                host.loadAdditional(supported, level.registryAccess());
                require(!host.hasUnreadableKeyLockedSafeState() && host.keyLockedSafe().keyId() == -551882L
                    && host.keyLockedSafe().opened() && host.keyLockedSafe().getItem(14).getCount() == 7, "supported envelope failed exact recovery");
                requireFiveLegalKeyedCovers(host, Direction.NORTH);
                require(click(stranger, pos, Direction.NORTH).consumesAction(), "recovered open safe lost shared access"); stranger.closeContainer();
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(looseKeyedShutters(level, pos) == 1, "recovered pending cover missing or duplicated");
                var recovered = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(recovered, level.registryAccess());
                host.loadAdditional(recovered, level.registryAccess()); MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(looseKeyedShutters(level, pos) == 1, "recovered outer pending replayed after reload");
            }
            helper.succeed();
        } finally { close(actor); close(stranger); clear(level, pos); }
    }


    @GameTest(template = TEMPLATE)
    public static void invalidKeyedEnvelopeIdentityAndRootTypeStayOpaqueWithoutApplyingForeignState(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (int corruption = 0; corruption < 5; corruption++) {
                clear(level, pos); var host = place(level, pos, LEAD, Direction.NORTH);
                unlock(actor, pos, Direction.NORTH, Long.MIN_VALUE); host.keyLockedSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
                var valid = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(valid, level.registryAccess());
                var broken = valid.copy(); var machine = broken.getCompound("gt6modern_machine");
                if (corruption == 0) machine.remove("machine_id");
                else if (corruption == 1) machine.putInt("machine_id", 3000180);
                else if (corruption == 2) machine.putString("machine_id", "gt6modern:machine/storage_item/3001");
                else broken.put("gt6modern_machine", corruption == 3
                    ? net.minecraft.nbt.StringTag.valueOf("opaque future machine data") : new net.minecraft.nbt.ListTag());
                var raw = broken.get("gt6modern_machine").copy();
                for (boolean fresh : new boolean[] {false, true}) {
                    if (fresh) { clear(level, pos); host = place(level, pos, LEAD, Direction.NORTH); }
                    var beforeMain = host.keyLockedSafe().save(level.registryAccess());
                    host.loadAdditional(broken, level.registryAccess());
                    require(host.hasUnreadableKeyLockedSafeState() && beforeMain.equals(host.keyLockedSafe().save(level.registryAccess())),
                        "invalid envelope applied foreign state or became empty valid data");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    require(!click(actor, pos, Direction.NORTH).consumesAction(), "invalid envelope exposed cached menu");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, key(Long.MIN_VALUE));
                    require(!click(actor, pos, Direction.UP).consumesAction(), "invalid envelope accepted key");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel")); actor.gameMode.destroyBlock(pos);
                    require(level.getBlockEntity(pos) == host, "invalid envelope allowed harvest");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    var center = Vec3.atCenterOf(pos); var shells = new java.util.ArrayList<ItemStack>();
                    var explosion = new net.minecraft.world.level.Explosion(level, null, center.x, center.y, center.z, 1, false,
                        net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
                    host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shells.add(stack.copy()));
                    require(level.getBlockEntity(pos) == host && shells.isEmpty(), "invalid envelope lost data before explosion loot");
                    MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                    var resaved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(resaved, level.registryAccess());
                    require(raw.equals(resaved.get("gt6modern_machine")), "invalid identity/type was normalized on save");
                    host.loadAdditional(new net.minecraft.nbt.CompoundTag(), level.registryAccess());
                    var partial = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(partial, level.registryAccess());
                    require(raw.equals(partial.get("gt6modern_machine")), "absent root cleared existing quarantine");
                    require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(),
                        "opaque envelope emitted loose items");
                }
                host.loadAdditional(valid, level.registryAccess());
                require(!host.hasUnreadableKeyLockedSafeState() && host.keyLockedSafe().keyId() == Long.MIN_VALUE
                    && host.keyLockedSafe().opened() && host.keyLockedSafe().getItem(14).getCount() == 7, "valid recovery changed paid state");
                require(click(actor, pos, Direction.NORTH).consumesAction(), "valid recovery failed shared menu"); actor.closeContainer();
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void supportedGenericKeyedSnapshotClearsCachedLockInventoryAndAllCoverRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (int schema : new int[] {1, 2}) for (int prior = 0; prior < 4; prior++) {
                clear(level, pos); var host = place(level, pos, LEAD, Direction.NORTH);
                host.loadAdditional(legacyKeyedLeadCoverSave(host, level), level.registryAccess());
                unlock(actor, pos, Direction.NORTH, Long.MIN_VALUE); host.keyLockedSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
                var seeded = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(seeded, level.registryAccess());
                var previous = seeded.getCompound("gt6modern_machine");
                previous.putString("key_locked_safe_quarantined_covers", "old opaque paid record");
                if (prior == 1) previous.putString("key_locked_safe", "old unreadable main state");
                else if (prior == 2) previous.putInt("schema_version", 99);
                else if (prior == 3) {
                    previous.putString("key_locked_safe_displaced_covers", "another old opaque paid record");
                    previous.put("covers", legacyKeyedLeadCoverSave(host, level).getCompound("gt6modern_machine").get("covers"));
                }
                host.loadAdditional(seeded, level.registryAccess());
                var generic = new net.minecraft.nbt.CompoundTag(); var machine = new net.minecraft.nbt.CompoundTag();
                machine.putInt("schema_version", schema); machine.putString("machine_id", host.entry().id().toString());
                generic.put("gt6modern_machine", machine); host.loadAdditional(generic, level.registryAccess());
                require(host.keyLockedSafe().keyId() == 0 && !host.keyLockedSafe().opened() && host.keyLockedSafe().isEmpty(),
                    "supported generic snapshot retained cached key or inventory");
                require(!host.hasUnreadableKeyLockedSafeState() && !host.hasUnrecoverableKeyLockedSafeCovers() && !host.hasCovers(),
                    "supported empty snapshot retained previous quarantine or covers");
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, level.registryAccess());
                var current = saved.getCompound("gt6modern_machine");
                require(!current.contains("key_locked_safe_displaced_covers") && !current.contains("key_locked_safe_quarantined_covers")
                    && !current.contains("covers"), "empty reload resurrected old cover state");
                host.loadAdditional(saved, level.registryAccess()); MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(),
                    "replaced snapshot replayed old inventory or paid cover refunds");
                require(!click(actor, pos, Direction.NORTH).consumesAction(), "generic safe did not reset closed");
                unlock(actor, pos, Direction.SOUTH, -883199L);
                require(host.keyLockedSafe().keyId() == -883199L && host.keyLockedSafe().opened() && host.keyLockedSafe().isEmpty(),
                    "generic reload failed ordinary fresh-key binding");
                require(click(actor, pos, Direction.NORTH).consumesAction(), "generic reload lost accessible menu"); actor.closeContainer();
                actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel")); actor.gameMode.destroyBlock(pos);
                require(level.isEmptyBlock(pos) && looseKeyedShutters(level, pos) == 0, "generic harvest resurrected old covers");
                int diamonds = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).stream()
                    .filter(entity -> entity.getItem().is(Items.DIAMOND)).mapToInt(entity -> entity.getItem().getCount()).sum();
                require(diamonds == 0, "generic harvest resurrected old inventory");
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void unreadableKeyedLiveCoversQuarantineWholeSnapshotsBeforeCommitAndRecoverExactlyOnce(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (int schema : new int[] {1, 2}) {
                clear(level, pos); var donor = place(level, pos, LEAD, Direction.NORTH);
                donor.loadAdditional(legacyKeyedLeadCoverSave(donor, level), level.registryAccess());
                unlock(actor, pos, Direction.NORTH, -991887L); donor.keyLockedSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
                var supported = new net.minecraft.nbt.CompoundTag(); donor.saveAdditional(supported, level.registryAccess());
                supported.getCompound("gt6modern_machine").putInt("schema_version", schema);
                supported.getCompound("gt6modern_machine").putString("future_paid_metadata", "whole snapshot must survive");
                var legal = supported.getCompound("gt6modern_machine").getCompound("covers");
                var future = legal.copy(); future.putInt("schema_version", 99);
                var unknown = legal.copy(); unknown.getList("sides", 10).getCompound(0).putString("id", "gt6modern:unavailable_paid_cover");
                var badConfig = legal.copy(); badConfig.getList("sides", 10).getCompound(0).putString("configuration", "opaque configuration");
                var badMode = legal.copy(); badMode.getList("sides", 10).getCompound(0).getCompound("state").putString("mode", "unavailable_mode");
                var lateError = legal.copy(); lateError.put("host_state", new net.minecraft.nbt.CompoundTag());
                var wrongHostType = legal.copy(); wrongHostType.putString("host_state", "opaque host state");
                var wrongElements = new net.minecraft.nbt.ListTag(); wrongElements.add(net.minecraft.nbt.StringTag.valueOf("paid cover"));
                var lossyElements = legal.copy(); lossyElements.put("sides", wrongElements.copy());
                var legacyUnknown = new net.minecraft.nbt.ListTag(); var entry = new net.minecraft.nbt.CompoundTag();
                entry.putString("side", "south"); entry.putString("id", "gt6modern:unavailable_paid_cover"); legacyUnknown.add(entry);
                for (net.minecraft.nbt.Tag raw : java.util.List.of(net.minecraft.nbt.StringTag.valueOf("opaque covers"),
                        wrongElements, future, unknown, badConfig, badMode, lateError, wrongHostType, lossyElements, legacyUnknown)) {
                    for (boolean reused : new boolean[] {false, true}) {
                        clear(level, pos); var host = place(level, pos, LEAD, Direction.NORTH);
                        if (reused) {
                            host.loadAdditional(legacyKeyedLeadCoverSave(host, level), level.registryAccess());
                            unlock(actor, pos, Direction.NORTH, -4422L); host.keyLockedSafe().setItem(14, new ItemStack(Items.EMERALD, 9));
                        }
                        var previousMain = host.keyLockedSafe().save(level.registryAccess());
                        var previousCovers = host.attachments().savePersistent();
                        var broken = supported.copy(); broken.getCompound("gt6modern_machine").put("covers", raw.copy());
                        var expected = broken.getCompound("gt6modern_machine").copy();
                        host.loadAdditional(broken, level.registryAccess());
                        require(host.hasUnreadableKeyLockedSafeState() && previousMain.equals(host.keyLockedSafe().save(level.registryAccess()))
                            && previousCovers.equals(host.attachments().savePersistent()), "invalid covers partially committed a mixed snapshot");
                        require(!click(actor, pos, Direction.NORTH).consumesAction(), "invalid live covers exposed cached menu");
                        for (long offered : new long[] {0, -991887L}) {
                            actor.setItemInHand(InteractionHand.MAIN_HAND, key(offered));
                            require(!click(actor, pos, Direction.UP).consumesAction(), "invalid live covers accepted key or minted blank");
                            require(org.gt6modern.neoforge.item.DungeonKeyItem.getKeyId(actor.getMainHandItem()) == offered, "opaque cover state changed offered key");
                        }
                        actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel")); actor.gameMode.destroyBlock(pos);
                        require(level.getBlockEntity(pos) == host, "invalid live covers allowed harvest");
                        actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        for (var mode : new net.minecraft.world.level.Explosion.BlockInteraction[] {
                                net.minecraft.world.level.Explosion.BlockInteraction.DESTROY,
                                net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                            var center = Vec3.atCenterOf(pos); var shells = new java.util.ArrayList<ItemStack>();
                            var explosion = new net.minecraft.world.level.Explosion(level, null, center.x, center.y, center.z, 1, false, mode);
                            host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shells.add(stack.copy()));
                            require(level.getBlockEntity(pos) == host && shells.isEmpty(), "invalid live covers lost paid envelope before loot");
                        }
                        MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                        var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, level.registryAccess());
                        require(expected.equals(saved.get("gt6modern_machine")), "unreadable live covers were discarded or replaced with cached layout");
                        require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(),
                            "quarantined snapshot replayed cached pending refund or inventory");
                        clear(level, pos); host = place(level, pos, LEAD, Direction.NORTH); host.loadAdditional(saved, level.registryAccess());
                        var twice = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(twice, level.registryAccess());
                        require(expected.equals(twice.get("gt6modern_machine")) && host.hasUnreadableKeyLockedSafeState(), "fresh reload lost unreadable paid envelope");
                        host.loadAdditional(supported, level.registryAccess());
                        require(!host.hasUnreadableKeyLockedSafeState() && host.keyLockedSafe().keyId() == -991887L
                            && host.keyLockedSafe().opened() && host.keyLockedSafe().getItem(14).getCount() == 7,
                            "readable recovery did not restore exact incoming lock and inventory");
                        requireFiveLegalKeyedCovers(host, Direction.NORTH);
                        require(click(actor, pos, Direction.NORTH).consumesAction(), "recovered open safe lost its menu"); actor.closeContainer();
                        MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                        require(looseKeyedShutters(level, pos) == 1, "recovered pending record failed once-only refund");
                        var after = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(after, level.registryAccess());
                        host.loadAdditional(after, level.registryAccess()); MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                        require(looseKeyedShutters(level, pos) == 1, "recovered pending refund replayed");
                    }
                }
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    /** Invoke the block's registered server ticker, including refund and visual work. */
    private static void tickKeyedBlock(ServerLevel level, BlockPos pos, MachineBlockEntity host) {
        var state = host.getBlockState();
        var ticker = ((KeyLockedSafeBlock) state.getBlock()).getTicker(level, state,
            org.gt6modern.neoforge.registration.Gt6BlockEntities.familyType(host.entry().family()));
        require(ticker != null, "keyed block lost its server ticker");
        ticker.tick(level, pos, state, host);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 150)
    public static void allSixtyRealTickersNeverProduceHeatOverflowOrDirtyIdleChunks(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var receiverPos = pos.above();
        try {
            require(entries().size() == 60 && entries().stream().anyMatch(e -> e.id().toString().equals(LEAD)),
                "all sixty including the historical Lead alias must be exercised");
            for (var entry : entries()) {
                require(entry.energyAccepted().isBlank() && entry.energyEmitted().isBlank()
                    && entry.input() == 0 && entry.capacity() == 0, "safe unexpectedly declares energy machinery");
                clear(level, pos); level.setBlockAndUpdate(receiverPos, Blocks.AIR.defaultBlockState());
                var host = place(level, pos, entry.id().toString(), Direction.NORTH);
                var before = host.energyState(); var chunk = level.getChunkAt(pos);
                long ticks = host.observedServerTicks();
                chunk.setUnsaved(false);
                // More than 4096/16 ticks reaches the old generic buffer overflow path.
                for (int tick = 0; tick < 300; tick++) tickKeyedBlock(level, pos, host);
                require(host.observedServerTicks() == ticks + 300, "registered ticker did not execute");
                require(before.equals(host.energyState()) && host.lastEmittedUnits() == 0,
                    "idle keyed safe generated, buffered or discarded fallback heat: " + entry.id());
                require(!chunk.isUnsaved(), "idle safe ticker dirtied its chunk: " + entry.id());
                chunk.setUnsaved(true);
                level.setBlockAndUpdate(receiverPos, BuiltInRegistries.BLOCK.get(
                    ResourceLocation.parse("gt6modern:machine/tool_machine/1000")).defaultBlockState());
                var receiver = level.getBlockEntity(receiverPos);
                var handler = level.getCapability(org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                    receiverPos, Direction.DOWN);
                require(receiver != null && handler != null && handler.receive(new org.gt6modern.core.energy.EnergyPacket(
                    org.gt6modern.core.energy.StarterEnergyTypes.HEAT, 16, 1), true).acceptedPackets() == 1,
                    "actual crucible must accept the fallback heat packet");
                var thermal = receiver.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_smeltery").getCompound("thermal").copy();
                for (int tick = 0; tick < 4; tick++) tickKeyedBlock(level, pos, host);
                require(before.equals(host.energyState()) && host.lastEmittedUnits() == 0,
                    "keyed safe emitted fallback energy to a real receiver");
                require(thermal.equals(receiver.saveWithoutMetadata(level.registryAccess())
                    .getCompound("gt6modern_smeltery").getCompound("thermal")), "receiver gained heat from keyed safe");
            }
            helper.succeed();
        } finally { level.getChunkAt(pos).setUnsaved(true); clear(level, pos); level.setBlockAndUpdate(receiverPos, Blocks.AIR.defaultBlockState()); }
    }

    @GameTest(template = TEMPLATE)
    public static void keyedTickerPreservesLegalCoverHostStateAndVisualWork(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            var host = place(level, pos, LEAD, Direction.NORTH);
            host.attachments().install(org.gt6modern.core.attachment.AttachmentSide.EAST,
                org.gt6modern.neoforge.attachment.Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
            level.setBlockAndUpdate(pos.east(), Blocks.AIR.defaultBlockState());
            tickKeyedBlock(level, pos, host);
            require(host.attachments().hostState().stopped(), "legal unpowered controller was skipped");
            level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            tickKeyedBlock(level, pos, host);
            require(!host.attachments().hostState().stopped(), "legal powered controller was skipped");
            unlock(actor, pos, Direction.NORTH, -991887L);
            tickKeyedBlock(level, pos, host);
            require(host.getBlockState().getValue(MachineBlock.VISUAL_STATE) == MachineVisualState.ACTIVE,
                "keyed visual synchronization was skipped");
            require(host.energyState().storedUnits() == 0 && host.energyState().overflowDiscarded() == 0,
                "legal cover work resumed fallback energy generation");
            helper.succeed();
        } finally { close(actor); clear(level, pos); level.setBlockAndUpdate(pos.east(), Blocks.AIR.defaultBlockState()); }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 150)
    public static void malformedKeyedPendingShapesRetainLiveCoversAndRefundOnlyAfterRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (int schema : new int[] {1, 2}) for (String field : java.util.List.of(
                    "key_locked_safe_displaced_covers", "key_locked_safe_quarantined_covers")) for (boolean wrongSides : new boolean[] {false, true}) {
                clear(level, pos); var host = place(level, pos, LEAD, Direction.NORTH);
                host.loadAdditional(legacyKeyedLeadCoverSave(host, level), level.registryAccess());
                unlock(actor, pos, Direction.NORTH, -991887L);
                host.keyLockedSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
                var input = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(input, level.registryAccess());
                var machine = input.getCompound("gt6modern_machine"); machine.putInt("schema_version", schema);
                var readable = machine.getCompound("key_locked_safe_displaced_covers").copy();
                String other = field.equals("key_locked_safe_displaced_covers")
                    ? "key_locked_safe_quarantined_covers" : "key_locked_safe_displaced_covers";
                var raw = readable.copy();
                if (wrongSides) {
                    var strings = new net.minecraft.nbt.ListTag(); strings.add(net.minecraft.nbt.StringTag.valueOf("paid cover metadata"));
                    raw.put("sides", strings);
                } else raw.putString("host_state", "paid host metadata");
                machine.put(field, raw.copy()); machine.put(other, readable.copy());
                host.loadAdditional(input, level.registryAccess());
                machine.getCompound(field).putString("caller_mutation", "must not leak");
                require(!host.hasUnreadableKeyLockedSafeState() && host.hasUnrecoverableKeyLockedSafeCovers(),
                    "independent pending error quarantined valid live state or was discarded");
                requireFiveLegalKeyedCovers(host, Direction.NORTH);
                require(click(actor, pos, Direction.NORTH).consumesAction(), "pending error blocked valid open menu"); actor.closeContainer();
                actor.setItemInHand(InteractionHand.MAIN_HAND, key(0));
                require(click(actor, pos, Direction.NORTH).consumesAction()
                    && org.gt6modern.neoforge.item.DungeonKeyItem.getKeyId(actor.getMainHandItem()) == -991887L
                    && actor.getMainHandItem().getCount() == 1 && host.keyLockedSafe().opened(),
                    "pending recovery changed open-only blank cloning or toggled the safe");
                unlock(actor, pos, Direction.NORTH, -991887L);
                actor.setItemInHand(InteractionHand.MAIN_HAND, key(777));
                require(!click(actor, pos, Direction.UP).consumesAction() && !host.keyLockedSafe().opened()
                    && host.keyLockedSafe().keyId() == -991887L, "malformed pending bypassed the key gate");
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                var energyBefore = host.energyState(); tickKeyedBlock(level, pos, host);
                require(looseKeyedShutters(level, pos) == 1 && energyBefore.equals(host.energyState()),
                    "readable independent refund failed or generic heat work ran");
                var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, level.registryAccess());
                require(raw.equals(saved.getCompound("gt6modern_machine").get(field))
                    && !saved.getCompound("gt6modern_machine").contains(other), "opaque pending changed or readable refund persisted");
                host.loadAdditional(saved, level.registryAccess()); tickKeyedBlock(level, pos, host);
                require(looseKeyedShutters(level, pos) == 1, "readable refund replayed after reload");
                requireFiveLegalKeyedCovers(host, Direction.NORTH);
                require(host.keyLockedSafe().keyId() == -991887L && !host.keyLockedSafe().opened()
                    && host.keyLockedSafe().getItem(14).getCount() == 7, "pending reload changed lock or inventory");
                unlock(actor, pos, Direction.NORTH, -991887L);
                var tool = wrench("wrench", "steel"); actor.setItemInHand(InteractionHand.MAIN_HAND, tool);
                long damage = ToolItemStateAdapter.read(tool).orElseThrow().damage();
                actor.gameMode.destroyBlock(pos);
                require(level.getBlockEntity(pos) == host && ToolItemStateAdapter.read(tool).orElseThrow().damage() == damage,
                    "unreadable paid record allowed harvest or charged a denied action");
                var recover = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(recover, level.registryAccess());
                require(raw.equals(recover.getCompound("gt6modern_machine").get(field)), "reload/tick lost exact opaque record");
                recover.getCompound("gt6modern_machine").put(field, readable.copy()); host.loadAdditional(recover, level.registryAccess());
                require(!host.hasUnrecoverableKeyLockedSafeCovers(), "supported pending record did not recover");
                tickKeyedBlock(level, pos, host); require(looseKeyedShutters(level, pos) == 2, "recovered refund was not exactly one");
                var paid = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(paid, level.registryAccess());
                require(!paid.getCompound("gt6modern_machine").contains(field), "paid recovery record survived drain");
                host.loadAdditional(paid, level.registryAccess()); tickKeyedBlock(level, pos, host);
                require(looseKeyedShutters(level, pos) == 2, "recovered refund replayed");
                require(actor.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), "recovery did not restore open harvest");
                require(ToolItemStateAdapter.read(tool).orElseThrow().damage() - damage == 400,
                    "successful Lead harvest must pay the wrench fee exactly once");
                require(looseKeyedShutters(level, pos) == 7 && host.keyLockedSafe().takeContentsForRemoval().isEmpty(),
                    "live covers were lost or inventory removal replayed");
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

}
