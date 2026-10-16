// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04MechanicalSafeGameTests.*;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Registered block entrypoints, rather than a mock tick/runtime or generic preservation predicate. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04StorageCoverPreservationGameTests {
    private static final List<String> IDS = List.of("7100188", "7159", "7006", "7839", "7300183", "7359",
        "4000185", "4059", "6000186", "6059", "8000190", "8059", "8200191", "8259",
        "7000226", "7001", "7002", "7003", "7004", "7005", "6200187", "6998", "6992", "6991", "6990", "6999", "6983", "6989", "6988", "6987", "6986", "6997", "6985", "6984", "6996", "6995", "6994", "6993", "32745", "32709");

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void registeredStorageTicksNeverGenerateHeatOverflowOrDirtyIdleChunks(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var receiverPos = pos.above();
        int checked = 0;
        try {
            for (var entry : MachineCatalog.loadDefault().entries()) {
                if (!(CatalogLockerRuntime.handles(entry) || CatalogDrawerRuntime.handles(entry)
                        || CatalogBookshelfRuntime.handles(entry) || entry.id().toString().equals("gt6modern:machine/storage_item/32745"))) continue;
                var host = placeStorage(level, pos, entry.id().toString()); checked++;
                var state = host.getBlockState();
                var ticker = ((EntityBlock) state.getBlock()).getTicker(level, state,
                    org.gt6modern.neoforge.registration.Gt6BlockEntities.familyType(entry.family()));
                require(ticker != null, "missing registered storage ticker: " + entry.id());
                for (int receiverPhase = 0; receiverPhase < 2; receiverPhase++) {
                    level.setBlockAndUpdate(receiverPos, Blocks.AIR.defaultBlockState());
                    net.minecraft.world.level.block.entity.BlockEntity receiverEntity = null;
                    if (receiverPhase == 1) {
                        level.setBlockAndUpdate(receiverPos, BuiltInRegistries.BLOCK.get(
                            ResourceLocation.parse("gt6modern:machine/tool_machine/1000")).defaultBlockState());
                        var receiver = level.getCapability(org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                            receiverPos, Direction.DOWN);
                        require(receiver != null && receiver.receive(new org.gt6modern.core.energy.EnergyPacket(
                            org.gt6modern.core.energy.StarterEnergyTypes.HEAT, 16, 1), true).acceptedPackets() == 1,
                            "real crucible cannot accept erroneous default heat");
                        receiverEntity = level.getBlockEntity(receiverPos);
                    }
                    var before = host.energyState();
                    var thermal = receiverEntity == null ? null : receiverEntity.saveWithoutMetadata(level.registryAccess())
                        .getCompound("gt6modern_smeltery").getCompound("thermal").copy();
                    var chunk = level.getChunkAt(pos); boolean unsaved = chunk.isUnsaved(); chunk.setUnsaved(false);
                    try {
                        for (int tick = 0; tick < 300; tick++) ticker.tick(level, pos, state, host);
                        require(before.equals(host.energyState()) && host.lastEmittedUnits() == 0, "storage produced/overflowed energy: " + entry.id());
                        require(host.visualState() == MachineVisualState.IDLE, "empty storage became active: " + entry.id());
                        require(!chunk.isUnsaved(), "empty storage dirtied chunk: " + entry.id());
                        if (receiverEntity != null) require(thermal.equals(receiverEntity.saveWithoutMetadata(level.registryAccess())
                            .getCompound("gt6modern_smeltery").getCompound("thermal")), "storage heated real crucible: " + entry.id());
                    } finally { chunk.setUnsaved(unsaved); }
                }
                if (entry.legacyId() == 7300 || entry.legacyId() == 4000 || entry.legacyId() == 7100 || entry.legacyId() == 32745) {
                    level.setBlockAndUpdate(receiverPos, Blocks.AIR.defaultBlockState());
                    var side = legalSide(host);
                    var signalPos = pos.relative(org.gt6modern.neoforge.attachment.AttachmentDirections.direction(side));
                    var oldSignal = level.getBlockState(signalPos);
                    var before = host.energyState();
                    try {
                        level.setBlockAndUpdate(signalPos, Blocks.AIR.defaultBlockState());
                        host.attachments().install(side, Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
                        ticker.tick(level, pos, state, host);
                        require(host.attachments().hostState().stopped(), "healthy unpowered controller did not refresh: " + entry.id());
                        level.setBlockAndUpdate(signalPos, Blocks.REDSTONE_BLOCK.defaultBlockState());
                        ticker.tick(level, pos, state, host);
                        require(!host.attachments().hostState().stopped(), "healthy powered controller did not refresh: " + entry.id());
                        require(before.equals(host.energyState()) && host.lastEmittedUnits() == 0, "cover-control tick entered energy path");
                    } finally { level.setBlockAndUpdate(signalPos, oldSignal); }
                }
                clear(level, pos);
            }
            require(checked == 204, "storage ticker coverage changed: " + checked);
            helper.succeed();
        } finally { clear(level, pos); level.setBlockAndUpdate(receiverPos, Blocks.AIR.defaultBlockState()); }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void allRegisteredStorageRemovalPathsKeepOpaqueCoversAndRecoverOnce(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (String id : IDS) for (boolean cached : new boolean[] {false, true}) for (int mode = 0; mode < 5; mode++) {
                var host = placeStorage(level, pos, "gt6modern:machine/storage_item/" + id);
                var side = legalSide(host);
                var expected = Gt6Attachments.SHUTTER.defaultAttachment().withState(AttachmentFields.of("mode", "inverted"));
                var supported = save(host, level);
                var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
                covers.install(side, expected);
                supported.getCompound("gt6modern_machine").put("covers", covers.savePersistent());
                host.loadAdditional(supported, level.registryAccess());
                if (!cached) { clear(level, pos); host = placeStorage(level, pos, "gt6modern:machine/storage_item/" + id); }
                var bad = supported.copy(); var live = supported.getCompound("gt6modern_machine").getCompound("covers").copy();
                Tag raw;
                switch (mode) {
                    case 0 -> { live.putInt("schema_version", 99); raw = live; }
                    case 1 -> { live.getList("sides", 10).getCompound(0).putString("id", "missing:paid_cover"); raw = live; }
                    case 2 -> { var sides = new ListTag(); sides.add(StringTag.valueOf("paid side")); live.put("sides", sides); raw = live; }
                    case 3 -> { live.putString("host_state", "opaque host state"); raw = live; }
                    default -> raw = StringTag.valueOf("opaque live record");
                }
                bad.getCompound("gt6modern_machine").put("covers", raw.copy());
                host.loadAdditional(bad, level.registryAccess());
                var energy = host.energyState();
                require(host.hasUnreadableB04StorageCovers(), "record not protected: " + id);
                for (var face : AttachmentSide.values()) {
                    require(host.attachments().attachment(face).isEmpty() && !host.canInstallAttachment(face), "cached/new cover exposed: " + id);
                }
                actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel"));
                actor.gameMode.destroyBlock(pos);
                require(level.getBlockEntity(pos) == host, "mining discarded opaque covers: " + id);
                require(org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.read(actor.getMainHandItem()).orElseThrow().damage() == 0,
                    "blocked harvest charged tool: " + id);
                for (var interaction : new Explosion.BlockInteraction[] {Explosion.BlockInteraction.DESTROY, Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                    var center = Vec3.atCenterOf(pos); var explosion = new Explosion(level, null, center.x, center.y, center.z, 1, false, interaction);
                    var shellDrops = new java.util.ArrayList<ItemStack>();
                    host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shellDrops.add(stack.copy()));
                    require(level.getBlockEntity(pos) == host && shellDrops.isEmpty(), "explosion lost owner or paid shell early: " + id);
                }
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(energy.equals(host.energyState()) && host.lastEmittedUnits() == 0, "opaque cover tick produced energy: " + id);
                SideAttachmentInteractions.dropCovers(level, pos, host.attachments());
                require(looseCovers(level, pos) == 0, "cached cover refunded: " + id);
                var persisted = save(host, level);
                require(raw.equals(persisted.getCompound("gt6modern_machine").get("covers")), "raw record changed: " + id);
                host.loadAdditional(persisted, level.registryAccess());
                require(raw.equals(save(host, level).getCompound("gt6modern_machine").get("covers")), "second reload lost record: " + id);
                host.loadAdditional(supported, level.registryAccess());
                require(!host.hasUnreadableB04StorageCovers() && expected.equals(host.attachments().attachment(side).orElseThrow()),
                    "supported recovery lost configured cover: " + id);
                SideAttachmentInteractions.dropCovers(level, pos, host.attachments());
                SideAttachmentInteractions.dropCovers(level, pos, host.attachments());
                require(looseCovers(level, pos) == 1, "supported cover did not return exactly once: " + id);
                host.loadAdditional(save(host, level), level.registryAccess());
                SideAttachmentInteractions.dropCovers(level, pos, host.attachments());
                require(looseCovers(level, pos) == 1, "saved recovery replayed payout: " + id);
                var center = Vec3.atCenterOf(pos); var drops = new java.util.ArrayList<ItemStack>();
                host.getBlockState().onExplosionHit(level, pos,
                    new Explosion(level, null, center.x, center.y, center.z, 1, false, Explosion.BlockInteraction.DESTROY),
                    (stack, where) -> drops.add(stack.copy()));
                require(level.getBlockEntity(pos) != host, "healthy recovered owner remained permanently guarded: " + id);
                clear(level, pos);
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void opaqueLockerRejectsPreviouslyCachedAutomationAndEquipmentSwap(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (String id : List.of("7300183", "7359")) {
                var host = placeStorage(level, pos, "gt6modern:machine/storage_item/" + id);
                var runtime = host.locker();
                runtime.setItem(3, new ItemStack(net.minecraft.world.item.Items.DIAMOND_HELMET));
                actor.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
                    new ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
                var cachedUnsided = host.itemHandler(null);
                var cachedSided = host.itemHandler(Direction.NORTH);
                require(cachedUnsided != null && cachedSided != null && !cachedUnsided.getStackInSlot(3).isEmpty(),
                    "cached handler fixture was never live");
                require(runtime.stillValid(actor), "Locker access fixture invalid before quarantine");
                var supported = save(host, level); var oldInventory = runtime.save(level.registryAccess());
                var bad = supported.copy(); bad.getCompound("gt6modern_machine").putString("covers", "opaque paid record");
                host.loadAdditional(bad, level.registryAccess());
                for (var cached : List.of(cachedUnsided, cachedSided)) {
                    require(cached.getStackInSlot(3).isEmpty(), "cached Locker handler exposes rejected inventory");
                    for (boolean simulate : new boolean[] {true, false}) {
                        require(cached.extractItem(3, 1, simulate).isEmpty(), "cached Locker handler extracted while opaque");
                        var boots = new ItemStack(net.minecraft.world.item.Items.DIAMOND_BOOTS);
                        require(ItemStack.matches(boots, cached.insertItem(0, boots, simulate)), "cached Locker handler accepted insertion while opaque");
                    }
                    require(!cached.isItemValid(0, new ItemStack(net.minecraft.world.item.Items.DIAMOND_BOOTS)),
                        "cached Locker handler advertises writable slot");
                }
                // Locker uses direct equipment swap, not a container menu; test its retained
                // runtime's player-validity predicate and actual mutation entrypoint.
                require(!runtime.stillValid(actor) && !runtime.swapWith(actor), "cached Locker player route bypassed quarantine");
                var ticks = host.observedServerTicks(); var energy = host.energyState();
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(host.observedServerTicks() == ticks && energy.equals(host.energyState()), "opaque Locker tick mutated state");
                require(!host.lockerRunning() && host.getBlockState().getAnalogOutputSignal(level, pos) == 0,
                    "opaque Locker advertises cached fullness or running state");
                require(oldInventory.equals(runtime.save(level.registryAccess())) &&
                    actor.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(net.minecraft.world.item.Items.IRON_HELMET),
                    "opaque access changed inventory or actor equipment");
                require(bad.get("gt6modern_machine").equals(save(host, level).get("gt6modern_machine")), "opaque owner no longer authoritative");
                host.loadAdditional(supported, level.registryAccess());
                require(runtime.stillValid(actor) && cachedUnsided.getStackInSlot(3).is(net.minecraft.world.item.Items.DIAMOND_HELMET),
                    "complete recovery did not re-enable original cached handler");
                clear(level, pos);
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void historicalBinCoversRemainRecoveryOnlyAfterOpaqueReload(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        try {
            var host = placeStorage(level, pos, "gt6modern:machine/storage_item/32709");
            var supported = save(host, level);
            var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
            covers.install(AttachmentSide.UP, Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
            supported.getCompound("gt6modern_machine").put("covers", covers.savePersistent());
            var broken = supported.copy(); broken.getCompound("gt6modern_machine").putString("covers", "historical paid cover");
            host.loadAdditional(broken, level.registryAccess());
            require(host.hasUnreadableB04StorageCovers(), "historical Bin cover not preserved");
            host.loadAdditional(supported, level.registryAccess());
            require(!host.hasUnreadableB04StorageCovers(), "supported historical Bin cover did not recover");
            for (var side : AttachmentSide.values()) require(!host.canInstallAttachment(side), "Bin accepted new live cover");
            require(!host.supportsAttachment(org.gt6modern.core.attachment.AttachmentHostRequirement.ANY_TICKING),
                "Bin advertised active cover support");
            var control = host.attachments().hostState(); var energy = host.energyState();
            for (int tick = 0; tick < 300; tick++) MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
            require(control.equals(host.attachments().hostState()), "recovered Bin controller executed");
            require(energy.equals(host.energyState()) && host.lastEmittedUnits() == 0, "Bin recovery enabled energy path");
            var expected = host.attachments().remove(AttachmentSide.UP).orElseThrow();
            require(expected.equals(Gt6Attachments.COVER_CONTROLLER.defaultAttachment())
                && host.attachments().remove(AttachmentSide.UP).isEmpty(), "historical cover did not remain exactly-once recoverable");
            helper.succeed();
        } finally { clear(level, pos); }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void combinedInvalidStorageSnapshotsKeepCachedAccessInertUntilFullRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (String id : List.of("7100188", "7006", "7300183", "4000185", "8000190", "8200191",
                    "6000186", "6200187", "6998", "6993", "32745", "32709")) {
                for (boolean cached : new boolean[] {false, true}) for (int corruption = 0; corruption < 6; corruption++) {
                    var host = placeStorage(level, pos, "gt6modern:machine/storage_item/" + id);
                    var emptySupported = save(host, level);
                    seedStorageMain(host, level);
                    var supported = save(host, level); var key = storageMainKey(host);
                    var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
                    covers.install(legalSide(host), Gt6Attachments.SHUTTER.defaultAttachment());
                    supported.getCompound("gt6modern_machine").put("covers", covers.savePersistent());
                    if (!cached) { clear(level, pos); host = placeStorage(level, pos, "gt6modern:machine/storage_item/" + id); }
                    else host.loadAdditional(supported, level.registryAccess());
                    var handler = host.itemHandler(null);
                    require(handler != null, "no retained storage handler: " + id);
                    var menu = host.drawer() != null ? host.drawer().createMenu(1, actor.getInventory(), 0)
                        : host.chest() != null ? host.chest().createMenu(1, actor.getInventory())
                        : host.hopper() != null ? new CatalogHopperMenu(1, actor.getInventory(), host.hopper())
                        : host.enderGarbageBin() != null ? host.enderGarbageBin().createMenu(1, actor.getInventory()) : null;
                    require(host.canUseStorage(actor) && (menu == null || menu.stillValid(actor)), "player route not live before rejection: " + id);
                    var before = storageRuntimeMain(host, level);
                    var bad = supported.copy(); var machine = bad.getCompound("gt6modern_machine");
                    machine.putString("unknown_paid_metadata", "retain with entire owner");
                    machine.putString("covers", "opaque paid record");
                    switch (corruption) {
                        case 0 -> machine.putString(key, "bad main");
                        case 1 -> { var main = machine.getCompound(key); main.putInt("schema_version", 99); main.putInt("schema", 99); main.putInt("version", 99); }
                        case 2 -> machine.putInt("schema_version", 99);
                        case 3 -> machine.putString("machine_id", "foreign:owner");
                        case 4 -> bad.putString("gt6modern_machine", "raw root");
                        case 5 -> machine.putString("schema_version", "future");
                        default -> throw new AssertionError();
                    }
                    var raw = bad.get("gt6modern_machine").copy();
                    host.loadAdditional(bad, level.registryAccess());
                    require(host.hasUnreadableB04StorageSnapshot() && !host.canUseStorage(actor), "whole owner not quarantined: " + id);
                    require(menu == null || !menu.stillValid(actor), "retained menu stayed valid: " + id);
                    for (int slot = 0; slot < handler.getSlots(); slot++) {
                        require(handler.getStackInSlot(slot).isEmpty(), "retained handler exposes cached payload: " + id);
                        for (boolean simulate : new boolean[] {true, false}) {
                            require(handler.extractItem(slot, 1, simulate).isEmpty(), "retained handler extracted opaque payload: " + id);
                            var offered = new ItemStack(net.minecraft.world.item.Items.BOOK);
                            require(ItemStack.matches(offered, handler.insertItem(slot, offered, simulate)), "retained handler inserted into opaque owner: " + id);
                        }
                    }
                    if (host.bookshelf() != null) require(!host.bookshelf().retrieve(0, actor.getInventory()), "cached shelf player route stayed live");
                    if (host.locker() != null) require(!host.locker().swapWith(actor), "cached Locker player route stayed live");
                    if (host.massStorage() != null) require(!host.massStorage().canUseTools(), "cached Mass tool route stayed live");
                    var age = host.observedServerTicks(); var energy = host.energyState();
                    for (int tick = 0; tick < 300; tick++) MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                    require(host.observedServerTicks() == age && energy.equals(host.energyState()), "opaque owner tick executed: " + id);
                    require(before.equals(storageRuntimeMain(host, level)), "staging/access changed cached main: " + id);
                    require(raw.equals(save(host, level).get("gt6modern_machine")), "entire raw owner lost: " + id);
                    actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel")); actor.gameMode.destroyBlock(pos);
                    require(level.getBlockEntity(pos) == host, "mining erased whole owner: " + id);
                    var center = Vec3.atCenterOf(pos);
                    for (var interaction : new Explosion.BlockInteraction[] {Explosion.BlockInteraction.DESTROY, Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                        var drops = new java.util.ArrayList<ItemStack>();
                        host.getBlockState().onExplosionHit(level, pos,
                            new Explosion(level, null, center.x, center.y, center.z, 1, false, interaction),
                            (stack, where) -> drops.add(stack.copy()));
                        require(level.getBlockEntity(pos) == host && drops.isEmpty(), "explosion consumed/repaid opaque owner: " + id);
                    }
                    host.loadAdditional(new CompoundTag(), level.registryAccess());
                    require(raw.equals(save(host, level).get("gt6modern_machine")), "missing-root update released owner: " + id);
                    var missingMain = supported.copy(); missingMain.getCompound("gt6modern_machine").remove(key);
                    host.loadAdditional(missingMain, level.registryAccess());
                    require(host.hasUnreadableB04StorageSnapshot() && raw.equals(save(host, level).get("gt6modern_machine"))
                        && !host.canUseStorage(actor) && (menu == null || !menu.stillValid(actor)), "missing-main released opaque owner: " + id);
                    host.loadAdditional(emptySupported, level.registryAccess());
                    require(!host.hasUnreadableB04StorageSnapshot() && host.canUseStorage(actor)
                        && (menu == null || menu.stillValid(actor)), "explicit empty-main recovery failed: " + id);
                    for (int slot = 0; slot < handler.getSlots(); slot++) require(handler.getStackInSlot(slot).isEmpty(), "empty recovery retained stale payload: " + id);
                    host.loadAdditional(supported, level.registryAccess());
                    require(!host.hasUnreadableB04StorageSnapshot() && host.canUseStorage(actor)
                        && (menu == null || menu.stillValid(actor)), "retained player/menu reference failed recovery: " + id);
                    require(supported.getCompound("gt6modern_machine").get(key).equals(storageRuntimeMain(host, level)), "main settings/components changed on recovery: " + id);
                    int visible = 0;
                    for (int slot = 0; slot < handler.getSlots(); slot++) visible += handler.getStackInSlot(slot).getCount();
                    require(visible > 0, "same retained handler did not recover payload: " + id);
                    clear(level, pos);
                }
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    private static String storageMainKey(MachineBlockEntity host) {
        return host.bookshelf() != null ? "catalog_bookshelf" : host.drawer() != null ? "catalog_drawer"
            : host.hopper() != null ? "catalog_hopper" : host.massStorage() != null ? "catalog_mass_storage"
            : host.chest() != null ? "catalog_chest" : host.locker() != null ? "catalog_locker" : "ender_garbage_bin";
    }
    private static CompoundTag storageRuntimeMain(MachineBlockEntity host, ServerLevel level) {
        if (host.bookshelf() != null) return host.bookshelf().save(level.registryAccess());
        if (host.drawer() != null) return host.drawer().save(level.registryAccess());
        if (host.hopper() != null) return host.hopper().save(level.registryAccess());
        if (host.massStorage() != null) return host.massStorage().save(level.registryAccess());
        if (host.chest() != null) return host.chest().save(level.registryAccess());
        if (host.locker() != null) return host.locker().save(level.registryAccess());
        return host.enderGarbageBin().save(level.registryAccess());
    }
    private static void seedStorageMain(MachineBlockEntity host, ServerLevel level) {
        var stack = new ItemStack(net.minecraft.world.item.Items.BOOK);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("retained paid payload"));
        if (host.bookshelf() != null) {
            var main = host.bookshelf().save(level.registryAccess()); main.putInt("redstone_delay", 12);
            var item = new CompoundTag(); item.putInt("Slot", 0);
            main.getList("Items", 10).add(stack.save(level.registryAccess(), item)); host.bookshelf().load(main, level.registryAccess());
        } else if (host.drawer() != null) host.drawer().setItem(0, stack);
        else if (host.hopper() != null) host.hopper().setItem(0, stack);
        else if (host.massStorage() != null) host.massStorage().insert(stack, false);
        else if (host.chest() != null) host.chest().setItem(0, stack);
        else if (host.locker() != null) host.locker().setItem(3, new ItemStack(net.minecraft.world.item.Items.DIAMOND_HELMET));
        else host.enderGarbageBin().setItem(0, stack);
    }

    private static MachineBlockEntity placeStorage(ServerLevel level, BlockPos pos, String id) {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id)).get();
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        require(host != null, "missing storage host: " + id); return host;
    }
    private static AttachmentSide legalSide(MachineBlockEntity host) {
        if (host.enderGarbageBin() != null) return AttachmentSide.UP; // Historical recovery fixture only.
        for (var side : AttachmentSide.values()) if (host.canInstallAttachment(side)) return side;
        throw new net.minecraft.gametest.framework.GameTestAssertException("no legal cover side");
    }
    private static CompoundTag save(MachineBlockEntity host, ServerLevel level) {
        var tag = new CompoundTag(); host.saveAdditional(tag, level.registryAccess()); return tag;
    }
    private static int looseCovers(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).stream()
            .filter(entity -> entity.getItem().is(org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get()))
            .mapToInt(entity -> entity.getItem().getCount()).sum();
    }
}
