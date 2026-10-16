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
public final class B04MechanicalSafeGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final String LEAD = "gt6modern:machine/storage_item/2000179";
    static final BlockPos REL = new BlockPos(2, 2, 2);
    static void require(boolean value, String reason) { if (!value) throw new GameTestAssertException(reason); }
    static java.util.List<MachineCatalogEntry> entries() {
        return MachineCatalog.loadDefault().entries().stream().filter(CatalogMechanicalSafeRuntime::handles).toList();
    }
    static ItemStack item(String id) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        require(!stack.isEmpty(), "Unregistered item " + id); return stack;
    }
    static MachineBlockEntity place(ServerLevel level, BlockPos pos, String id, Direction front) {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id)).get();
        require(block instanceof MechanicalSafeBlock, "Safe must have dedicated six-facing shell " + id);
        level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(MechanicalSafeBlock.FACING, front));
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "Safe host missing");
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        require(host.mechanicalSafe() != null, "Safe runtime missing"); return host;
    }
    static ServerPlayer player(ServerLevel level, BlockPos pos, UUID id) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(id, "b04-safe"), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND); new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL); player.setPos(Vec3.atCenterOf(pos).add(0, 0, 2)); return player;
    }
    static ServerPlayer player(ServerLevel level, BlockPos pos) { return player(level, pos, UUID.randomUUID()); }
    static void close(ServerPlayer player) { B04StorageInserterGameTests.closePlayer(player); }
    static void clear(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host && host.mechanicalSafe() != null) host.mechanicalSafe().clearContent();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).forEach(net.minecraft.world.entity.Entity::discard);
    }
    static net.minecraft.world.InteractionResult click(ServerPlayer player, BlockPos pos, Direction side) {
        return B04StorageInserterGameTests.click(player, pos, side, InteractionHand.MAIN_HAND);
    }
    static ItemStack wrench(String role, String material) {
        ItemStack tool = item("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(tool, new ToolItemState(1, MaterialId.gt6Modern(material), MaterialId.gt6Modern("spruce"),
            1_000_000, 0, 0, 0, 0, "default")); return tool;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 150)
    public static void allSixtyHaveFifteenSlotsAndNoAutomationOnAnyFaceOrUnsided(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        require(entries().size() == 60, "incomplete family");
        for (var entry : entries()) {
            var host = place(level, pos, entry.id().toString(), Direction.UP);
            require(host.mechanicalSafe().getContainerSize() == 15 && host.mechanicalSafe().owner() == null, "bad initial state");
            for (Direction side : Direction.values()) require(level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side) == null,
                "automatable safe " + entry.id() + "/" + side);
            require(level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null) == null, "unsided automation leaked");
            require(!((Object) host instanceof net.minecraft.world.Container), "vanilla hopper Container bypass");
            clear(level, pos);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void sideFirstInteractionClaimsThenOnlyOwnerCanOpenAnyOfSixFronts(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        var owner = player(level, pos); var stranger = player(level, pos);
        try {
            for (Direction front : Direction.values()) {
                var host = place(level, pos, LEAD, front);
                click(owner, pos, front.getOpposite());
                require(owner.getUUID().equals(host.mechanicalSafe().owner()), "side click must claim");
                require(owner.containerMenu == owner.inventoryMenu, "back opened GUI");
                require(!click(stranger, pos, front).consumesAction() && stranger.containerMenu == stranger.inventoryMenu, "nonowner opened menu");
                require(click(owner, pos, front).consumesAction() && owner.containerMenu instanceof MechanicalSafeMenu, "owner front did not open " + front);
                var menu = (MechanicalSafeMenu) owner.containerMenu;
                require(menu.slots.size() == 51, "source fifteen slots missing");
                host.mechanicalSafe().setItem(14, new ItemStack(Items.DIAMOND, 3));
                menu.clicked(14, 0, ClickType.PICKUP, stranger);
                require(host.mechanicalSafe().getItem(14).getCount() == 3 && menu.getCarried().isEmpty(), "forged viewer mutated safe");
                menu.clicked(14, 0, ClickType.PICKUP, owner);
                require(menu.getCarried().getCount() == 3, "owner could not take last slot");
                menu.setCarried(new ItemStack(Items.DIAMOND, 4));
                menu.clicked(-999, 0, ClickType.QUICK_CRAFT, owner);
                menu.clicked(0, 1, ClickType.QUICK_CRAFT, owner); menu.clicked(1, 1, ClickType.QUICK_CRAFT, owner);
                menu.clicked(-999, 2, ClickType.QUICK_CRAFT, owner);
                require(host.mechanicalSafe().getItem(0).getCount() == 2 && host.mechanicalSafe().getItem(1).getCount() == 2
                    && menu.getCarried().isEmpty(), "native drag must divide4 exactly");
                menu.clicked(0, 0, ClickType.QUICK_MOVE, owner);
                require(host.mechanicalSafe().getItem(0).isEmpty() && owner.getInventory().countItem(Items.DIAMOND) == 2, "native shift-click did not move exactly2");
                owner.closeContainer(); owner.getInventory().clearContent();
                host.mechanicalSafe().setItem(14, new ItemStack(Items.DIAMOND, 3));
                menu.clicked(14, 0, ClickType.PICKUP, owner);
                require(host.mechanicalSafe().getItem(14).getCount() == 3, "closed menu retained write access");
                clear(level, pos);
            }
            helper.succeed();
        } finally { close(owner); close(stranger); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void nativeNonOwnerDestructionIsDeniedAndOwnerWrenchCollectsOnlyShell(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        var owner = player(level, pos); var stranger = player(level, pos);
        try {
            var host = place(level, pos, LEAD, Direction.NORTH); click(owner, pos, Direction.SOUTH);
            host.mechanicalSafe().setItem(0, new ItemStack(Items.DIAMOND, 7));
            var ownerTool = wrench("wrench", "steel"); owner.setItemInHand(InteractionHand.MAIN_HAND, ownerTool);
            stranger.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel"));
            stranger.gameMode.destroyBlock(pos); // Native return means handled, not necessarily removed.
            require(level.getBlockEntity(pos) == host && host.mechanicalSafe().getItem(0).getCount() == 7, "denied removal lost contents");
            require(ToolItemStateAdapter.read(stranger.getMainHandItem()).orElseThrow().damage() == 0, "denied removal charged tool");
            require(owner.gameMode.destroyBlock(pos), "owner native removal failed");
            require(level.isEmptyBlock(pos), "owner removal retained block");
            require(owner.getInventory().countItem(item(LEAD).getItem()) == 1, "wrench did not collect shell");
            require(ToolItemStateAdapter.read(ownerTool).orElseThrow().damage() == 400, "lead hardness8 wrench fee must be400");
            int loose = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3))
                .stream().filter(e -> e.getItem().is(Items.DIAMOND)).mapToInt(e -> e.getItem().getCount()).sum();
            require(loose == 7 && owner.getInventory().countItem(Items.DIAMOND) == 0, "contents must scatter, not collect with shell");
            require(host.mechanicalSafe().takeContentsForRemoval().isEmpty(), "removal replay duplicated contents");
            helper.succeed();
        } finally { close(owner); close(stranger); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void harvestUsesWrenchQualityAndMonkeyMiningRoleNeverVanillaPickaxe(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            var host = place(level, pos, LEAD, Direction.NORTH); var state = host.getBlockState();
            actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
            require(!state.canHarvestBlock(level, pos, actor), "vanilla pickaxe substituted for source wrench");
            actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel"));
            require(state.canHarvestBlock(level, pos, actor), "steel wrench failed lead");
            actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("monkey_wrench", "steel"));
            require(state.canHarvestBlock(level, pos, actor), "monkey wrench mining inheritance missing");
            var steel = entries().stream().filter(e -> e.materialId().equals("gt6modern:steel")).findFirst().orElseThrow();
            clear(level, pos); host = place(level, pos, steel.id().toString(), Direction.NORTH);
            actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "lead"));
            require(!host.getBlockState().canHarvestBlock(level, pos, actor), "under-quality lead wrench harvested steel");
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }
    @GameTest(template = TEMPLATE)
    public static void coverFrontProhibitionOwnerGateAndWrenchSixWayRotationAreNative(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos); var stranger = player(level, pos);
        try {
            for (Direction front : Direction.values()) {
                var host = place(level, pos, LEAD, front);
                for (Direction side : Direction.values()) {
                    var attachmentSide = org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(side);
                    require(host.canInstallAttachment(attachmentSide) == (side != front), "cover front rule changed");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get()));
                    click(actor, pos, side);
                    require(host.attachments().attachment(attachmentSide).isPresent() == (side != front), "native cover policy mismatch");
                    if (actor.containerMenu != actor.inventoryMenu) actor.closeContainer();
                    host.attachments().remove(attachmentSide);
                }
                var target = front.getOpposite();
                var side = org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(target);
                stranger.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get()));
                click(stranger, pos, target);
                require(host.attachments().attachment(side).isEmpty() && stranger.getMainHandItem().getCount() == 1, "nonowner installed cover");
                actor.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel"));
                click(actor, pos, target);
                require(level.getBlockState(pos).getValue(MechanicalSafeBlock.FACING) == target, "native wrench cannot rotate to " + target);
                require(ToolItemStateAdapter.read(actor.getMainHandItem()).orElseThrow().damage() == 100, "rotation source work fee changed");
                clear(level, pos);
            }
            helper.succeed();
        } finally { close(actor); close(stranger); clear(level, pos); }
    }

    /** The shipped generic Lead host saved this envelope and accepted covers on all faces. */
    static net.minecraft.nbt.CompoundTag legacyLeadCoverSave(MachineBlockEntity host, ServerLevel level) {
        var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, level.registryAccess());
        var machine = saved.getCompound("gt6modern_machine"); machine.remove("mechanical_safe");
        var covers = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
            org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
        var shutter = org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment()
            .withState(org.gt6modern.core.attachment.AttachmentFields.of("mode", "inverted"));
        for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) covers.install(side, shutter);
        machine.put("covers", covers.savePersistent()); return saved;
    }
    static void requireFiveLegalMigratedCovers(MachineBlockEntity host, Direction front) {
        for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) {
            var installed = host.attachments().attachment(side);
            boolean legal = side != org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(front);
            require(installed.isPresent() == legal, "migration violated front/side cover rule " + front + "/" + side);
            if (legal) require(installed.orElseThrow().state().require("mode").equals("inverted"), "legal cover state changed");
        }
    }
    static int looseShutters(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).stream()
            .filter(e -> e.getItem().is(org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get()))
            .mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest(template = TEMPLATE)
    public static void migratedLeadFrontCoverDoesNotBlockMenuAndRefundsOnce(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        var owner = player(level, pos); var stranger = player(level, pos);
        try {
            for (Direction front : Direction.values()) {
                var host = place(level, pos, LEAD, front);
                host.loadAdditional(legacyLeadCoverSave(host, level), level.registryAccess());
                requireFiveLegalMigratedCovers(host, front);
                require(click(owner, pos, front).consumesAction() && owner.containerMenu instanceof MechanicalSafeMenu,
                    "legacy front cover blocked first owner menu before refund tick"); owner.closeContainer();
                require(!click(stranger, pos, front).consumesAction() && stranger.containerMenu == stranger.inventoryMenu,
                    "migration bypassed owner gate");
                owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get()));
                click(owner, pos, front); owner.closeContainer();
                require(owner.getMainHandItem().getCount() == 1, "front installation consumed a new cover");
                owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                requireFiveLegalMigratedCovers(host, front);
                var beforeTick = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(beforeTick, level.registryAccess());
                require(beforeTick.getCompound("gt6modern_machine").contains("mechanical_safe_displaced_covers", 10),
                    "unreturned paid front cover was not persisted");
                host.loadAdditional(beforeTick, level.registryAccess());
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(looseShutters(level, pos) == 1, "first refund must return exactly one paid front cover");
                var afterTick = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(afterTick, level.registryAccess());
                require(!afterTick.getCompound("gt6modern_machine").contains("mechanical_safe_displaced_covers"), "refund remained pending");
                host.loadAdditional(afterTick, level.registryAccess());
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(looseShutters(level, pos) == 1, "post-refund save/reload duplicated cover");
                requireFiveLegalMigratedCovers(host, front);
                clear(level, pos);
            }
            helper.succeed();
        } finally { close(owner); close(stranger); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void migratedLeadFrontCoverReturnsBeforeFirstTickBreak(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var owner = player(level, pos);
        try {
            var host = place(level, pos, LEAD, Direction.NORTH);
            host.loadAdditional(legacyLeadCoverSave(host, level), level.registryAccess());
            owner.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel"));
            require(owner.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), "pre-tick native harvest failed");
            require(looseShutters(level, pos) == 6, "break must return five live and one pending paid covers");
            host.dropMechanicalSafeLegacyCovers(level, pos);
            require(looseShutters(level, pos) == 6, "replayed recovery duplicated front cover");
            require(owner.getInventory().countItem(item(LEAD).getItem()) == 1, "legacy safe shell duplicated or lost");
            helper.succeed();
        } finally { close(owner); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void unreadablePaidCoverPreservesOwnerInventoryAndRejectsHarvestAndExplosion(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        var owner = player(level, pos); var stranger = player(level, pos);
        try {
            for (Direction front : Direction.values()) {
                var host = place(level, pos, LEAD, front); click(owner, pos, front); owner.closeContainer();
                host.mechanicalSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
                var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, level.registryAccess());
                var raw = new net.minecraft.nbt.CompoundTag(); raw.putInt("schema_version", Integer.MAX_VALUE);
                raw.putString("paid_identity", "must remain byte-for-byte NBT-equivalent");
                saved.getCompound("gt6modern_machine").put("mechanical_safe_displaced_covers", raw.copy());
                host.loadAdditional(saved, level.registryAccess());
                require(host.hasUnrecoverableMechanicalSafeCovers(), "unsupported pending was not quarantined");
                require(owner.getUUID().equals(host.mechanicalSafe().owner()), "cover recovery changed owner");
                require(click(owner, pos, front).consumesAction() && owner.containerMenu instanceof MechanicalSafeMenu,
                    "unreadable cover must not deny owner inventory access");
                var menu = (MechanicalSafeMenu) owner.containerMenu;
                menu.clicked(14, 0, ClickType.PICKUP, stranger);
                require(host.mechanicalSafe().getItem(14).getCount() == 7, "stranger mutated quarantined host");
                menu.clicked(14, 0, ClickType.PICKUP, owner);
                require(menu.getCarried().getCount() == 7, "owner could not retrieve contents");
                menu.clicked(14, 0, ClickType.PICKUP, owner); owner.closeContainer();
                require(!click(stranger, pos, front).consumesAction(), "quarantine bypassed owner menu gate");
                owner.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel"));
                owner.gameMode.destroyBlock(pos);
                require(level.getBlockEntity(pos) == host && host.mechanicalSafe().getItem(14).getCount() == 7,
                    "native harvest removed quarantined host");
                require(ToolItemStateAdapter.read(owner.getMainHandItem()).orElseThrow().damage() == 0, "denied harvest charged wrench");
                require(owner.getInventory().countItem(item(LEAD).getItem()) == 0, "denied harvest generated shell");
                for (var mode : new net.minecraft.world.level.Explosion.BlockInteraction[] {
                        net.minecraft.world.level.Explosion.BlockInteraction.DESTROY,
                        net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                    var center = Vec3.atCenterOf(pos);
                    var explosion = new net.minecraft.world.level.Explosion(level, null, center.x, center.y, center.z, 1.0F, false, mode);
                    var shellDrops = new java.util.ArrayList<ItemStack>();
                    host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shellDrops.add(stack.copy()));
                    require(level.getBlockEntity(pos) == host && shellDrops.isEmpty(), "explosion deleted record or generated free shell");
                }
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                var resaved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(resaved, level.registryAccess());
                require(raw.equals(resaved.getCompound("gt6modern_machine").get("mechanical_safe_displaced_covers")), "raw pending changed");
                host.loadAdditional(resaved, level.registryAccess());
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(host.hasUnrecoverableMechanicalSafeCovers() && looseShutters(level, pos) == 0,
                    "unreadable record was dropped or fabricated a cover");
                require(owner.getUUID().equals(host.mechanicalSafe().owner()) && host.mechanicalSafe().getItem(14).getCount() == 7,
                    "reload changed owner or inventory");
                owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); clear(level, pos);
            }
            helper.succeed();
        } finally { close(owner); close(stranger); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void readableQuarantineReloadRefundsOnceBesideNewDisplacedFront(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var owner = player(level, pos);
        try {
            var host = place(level, pos, LEAD, Direction.NORTH);
            var saved = legacyLeadCoverSave(host, level);
            var raw = new net.minecraft.nbt.CompoundTag(); raw.putInt("schema_version", Integer.MAX_VALUE);
            saved.getCompound("gt6modern_machine").put("mechanical_safe_displaced_covers", raw.copy());
            host.loadAdditional(saved, level.registryAccess());
            requireFiveLegalMigratedCovers(host, Direction.NORTH);
            require(click(owner, pos, Direction.NORTH).consumesAction(), "new front migration failed beside opaque pending"); owner.closeContainer();
            host.mechanicalSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
            var before = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(before, level.registryAccess());
            var machine = before.getCompound("gt6modern_machine");
            require(raw.equals(machine.get("mechanical_safe_quarantined_covers")), "new front overwrote opaque original");
            var supportedRecord = machine.getCompound("mechanical_safe_displaced_covers").copy();
            MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
            require(looseShutters(level, pos) == 1 && host.hasUnrecoverableMechanicalSafeCovers(), "known pending must refund without losing opaque");
            var after = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(after, level.registryAccess());
            host.loadAdditional(after, level.registryAccess()); MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
            require(looseShutters(level, pos) == 1, "known pending replayed after reload");
            // Simulate restoring the supported schema/registration before reload, not guessing a paid identity.
            after.getCompound("gt6modern_machine").put("mechanical_safe_quarantined_covers", supportedRecord);
            host.loadAdditional(after, level.registryAccess());
            require(!host.hasUnrecoverableMechanicalSafeCovers(), "readable quarantine remained permanently locked");
            require(owner.getUUID().equals(host.mechanicalSafe().owner()) && host.mechanicalSafe().getItem(14).getCount() == 7,
                "recovered quarantine changed owner/inventory");
            MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
            require(looseShutters(level, pos) == 2, "recovered paid record did not refund exactly once");
            var recovered = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(recovered, level.registryAccess());
            require(!recovered.getCompound("gt6modern_machine").contains("mechanical_safe_quarantined_covers"), "recovered quarantine persisted");
            host.loadAdditional(recovered, level.registryAccess()); MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
            require(looseShutters(level, pos) == 2, "recovered quarantine duplicated on reload");
            owner.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel")); owner.gameMode.destroyBlock(pos);
            require(level.isEmptyBlock(pos) && looseShutters(level, pos) == 7, "successful recovery did not restore normal harvest");
            helper.succeed();
        } finally { close(owner); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void safeTicksNeverProduceHeatOrDirtyIdleChunksButStillRefreshCovers(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        var receiverPos = pos.above(); var signalPos = pos.east();
        try {
            for (var entry : entries()) {
                var host = place(level, pos, entry.id().toString(), Direction.NORTH);
                var state = host.getBlockState(); var block = (MechanicalSafeBlock) state.getBlock();
                var ticker = block.getTicker(level, state,
                    org.gt6modern.neoforge.registration.Gt6BlockEntities.familyType(entry.family()));
                require(ticker != null, "Safe must retain its cover/refund ticker");
                var before = host.energyState();
                var chunk = level.getChunkAt(pos); boolean wasUnsaved = chunk.isUnsaved();
                chunk.setUnsaved(false);
                try {
                    for (int tick = 0; tick < 300; tick++) ticker.tick(level, pos, state, host);
                    require(before.equals(host.energyState()) && host.lastEmittedUnits() == 0,
                        "idle Safe generated/stored/overflowed energy: " + entry.id());
                    require(!chunk.isUnsaved(), "idle Safe dirtied its chunk: " + entry.id());
                } finally { chunk.setUnsaved(wasUnsaved); }
                clear(level, pos);
            }
            var host = place(level, pos, LEAD, Direction.NORTH);
            var state = host.getBlockState(); var block = (MechanicalSafeBlock) state.getBlock();
            var ticker = block.getTicker(level, state,
                org.gt6modern.neoforge.registration.Gt6BlockEntities.familyType(host.entry().family()));
            level.setBlockAndUpdate(receiverPos, BuiltInRegistries.BLOCK.get(
                ResourceLocation.parse("gt6modern:machine/tool_machine/1000")).defaultBlockState());
            var receiver = level.getCapability(org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                receiverPos, Direction.DOWN);
            require(receiver != null && receiver.receive(new org.gt6modern.core.energy.EnergyPacket(
                org.gt6modern.core.energy.StarterEnergyTypes.HEAT, 16, 1), true).acceptedPackets() == 1,
                "real neighboring crucible must be able to accept the erroneous heat emission");
            var receiverEntity = level.getBlockEntity(receiverPos);
            var thermal = receiverEntity.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_smeltery").getCompound("thermal").copy();
            var before = host.energyState();
            for (int tick = 0; tick < 300; tick++) ticker.tick(level, pos, state, host);
            require(before.equals(host.energyState()) && host.lastEmittedUnits() == 0, "Safe emitted free heat");
            require(thermal.equals(receiverEntity.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_smeltery").getCompound("thermal")),
                "Safe heated the real neighboring receiver");
            host.attachments().install(org.gt6modern.core.attachment.AttachmentSide.EAST,
                org.gt6modern.neoforge.attachment.Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
            ticker.tick(level, pos, state, host);
            require(host.attachments().hostState().stopped(), "unpowered cover controller did not refresh");
            level.setBlockAndUpdate(signalPos, Blocks.REDSTONE_BLOCK.defaultBlockState());
            ticker.tick(level, pos, state, host);
            require(!host.attachments().hostState().stopped(), "powered cover controller did not refresh");
            require(before.equals(host.energyState()) && host.lastEmittedUnits() == 0, "cover refresh entered energy path");
            require(thermal.equals(receiverEntity.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_smeltery").getCompound("thermal")),
                "cover-controlled Safe heated receiver");
            helper.succeed();
        } finally { clear(level, pos); level.setBlockAndUpdate(receiverPos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(signalPos, Blocks.AIR.defaultBlockState()); }
    }

    @GameTest(template = TEMPLATE)
    public static void unreadableLiveCoversPreservePaidRecordsAndRecoverWithoutCachedRefunds(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var owner = player(level, pos);
        try {
            for (int malformed = 0; malformed < 6; malformed++) {
                var host = place(level, pos, LEAD, Direction.NORTH);
                host.loadAdditional(legacyLeadCoverSave(host, level), level.registryAccess());
                click(owner, pos, Direction.NORTH); owner.closeContainer();
                host.mechanicalSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
                var supported = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(supported, level.registryAccess());
                var live = supported.getCompound("gt6modern_machine").getCompound("covers").copy();
                net.minecraft.nbt.Tag raw;
                switch (malformed) {
                    case 0 -> { var bad = live.copy(); bad.putInt("schema_version", Integer.MAX_VALUE); raw = bad; }
                    case 1 -> { var bad = live.copy(); bad.getList("sides", 10).getCompound(0).putString("id", "gt6modern:unavailable_paid_cover"); raw = bad; }
                    case 2 -> { var bad = live.copy(); bad.put("host_state", new net.minecraft.nbt.CompoundTag()); raw = bad; }
                    case 3 -> { var bad = live.copy(); var sides = new net.minecraft.nbt.ListTag(); sides.add(net.minecraft.nbt.StringTag.valueOf("paid side")); bad.put("sides", sides); raw = bad; }
                    case 4 -> { var bad = live.copy(); bad.putString("host_state", "future"); raw = bad; }
                    default -> raw = net.minecraft.nbt.StringTag.valueOf("opaque live covers");
                }
                var broken = supported.copy(); broken.getCompound("gt6modern_machine").put("covers", raw.copy());
                host.loadAdditional(broken, level.registryAccess());
                require(host.hasUnrecoverableMechanicalSafeCovers(), "live cover failure did not guard removal");
                for (var side : org.gt6modern.core.attachment.AttachmentSide.values())
                    require(host.attachments().attachment(side).isEmpty() && !host.canInstallAttachment(side), "cached live covers remained spendable");
                require(click(owner, pos, Direction.NORTH).consumesAction() && owner.containerMenu instanceof MechanicalSafeMenu,
                    "live cover quarantine blocked valid owner inventory"); owner.closeContainer();
                owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get()));
                click(owner, pos, Direction.SOUTH);
                require(owner.getMainHandItem().getCount() == 1, "opaque live record accepted a new paid cover");
                owner.setItemInHand(InteractionHand.MAIN_HAND, wrench("crowbar", "steel")); click(owner, pos, Direction.SOUTH);
                require(looseShutters(level, pos) == 0, "cached live cover was paid out");
                owner.setItemInHand(InteractionHand.MAIN_HAND, wrench("wrench", "steel"));
                owner.gameMode.destroyBlock(pos);
                require(level.getBlockEntity(pos) == host && ToolItemStateAdapter.read(owner.getMainHandItem()).orElseThrow().damage() == 0,
                    "opaque live record allowed harvest or charged tool");
                for (var mode : new net.minecraft.world.level.Explosion.BlockInteraction[] {
                        net.minecraft.world.level.Explosion.BlockInteraction.DESTROY, net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                    var center = Vec3.atCenterOf(pos);
                    var explosion = new net.minecraft.world.level.Explosion(level, null, center.x, center.y, center.z, 1.0F, false, mode);
                    var drops = new java.util.ArrayList<ItemStack>();
                    host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> drops.add(stack.copy()));
                    require(level.getBlockEntity(pos) == host && drops.isEmpty(), "explosion erased live record or duplicated shell");
                }
                var beforeEnergy = host.energyState();
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(beforeEnergy.equals(host.energyState()) && host.lastEmittedUnits() == 0, "opaque live covers entered energy path");
                require(looseShutters(level, pos) == 1, "independent supported pending cover did not refund once");
                var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, level.registryAccess());
                require(raw.equals(saved.getCompound("gt6modern_machine").get("covers")), "opaque live record changed on save");
                require(!saved.getCompound("gt6modern_machine").contains("mechanical_safe_displaced_covers"), "pending refund was not consumed");
                host.loadAdditional(saved, level.registryAccess()); MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(looseShutters(level, pos) == 1 && host.hasUnrecoverableMechanicalSafeCovers(), "reload replayed refund or lost live guard");
                require(beforeEnergy.equals(host.energyState()) && host.lastEmittedUnits() == 0, "opaque live reload entered energy path");
                saved.getCompound("gt6modern_machine").put("covers", live.copy());
                host.loadAdditional(saved, level.registryAccess());
                require(!host.hasUnrecoverableMechanicalSafeCovers(), "supported live reload did not release guard");
                requireFiveLegalMigratedCovers(host, Direction.NORTH);
                require(owner.getUUID().equals(host.mechanicalSafe().owner()) && host.mechanicalSafe().getItem(14).getCount() == 7,
                    "live cover recovery changed owner/inventory");
                owner.gameMode.destroyBlock(pos);
                require(level.isEmptyBlock(pos) && looseShutters(level, pos) == 6, "recovery lost or duplicated paid covers");
                require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).stream()
                    .filter(e -> e.getItem().is(Items.DIAMOND)).mapToInt(e -> e.getItem().getCount()).sum() == 7,
                    "recovery lost or duplicated inventory");
                owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); clear(level, pos);
            }
            helper.succeed();
        } finally { close(owner); clear(level, pos); }
    }

}
