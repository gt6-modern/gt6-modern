// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.BatteryBoxBlockEntity;
import org.gt6modern.neoforge.machine.BatteryItemEnergy;
import org.gt6modern.neoforge.machine.EnderGarbageItemPool;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** All movement below is produced by the registered hosts' ordinary server tick. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
@net.neoforged.fml.common.EventBusSubscriber(modid = "gt6modern")
public final class B04ConveyorCoverWorldGameTests {
    private static final java.util.List<ItemStack> REJECTED_SPAWNS = new java.util.ArrayList<>();
    private B04ConveyorCoverWorldGameTests() { }
    @net.neoforged.bus.api.SubscribeEvent
    public static void rejectOnlyDesignatedFixtureSpawn(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ItemEntity entity && REJECTED_SPAWNS.stream().anyMatch(stack -> ItemStack.isSameItemSameComponents(stack, entity.getItem()))) event.setCanceled(true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_conveyor")
    public static void b04conveyor_first_pair_64_16_1_components_and_full_destination(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var host = f.machine(f.origin, DRAWER); var chest = f.chest(f.origin.east());
        install(f.actor, host, Direction.EAST, cover(12049), 12049);
        var first = named(Items.STONE, 64, "conveyor exact components"); var custom = new CompoundTag(); custom.putString("payload", "preserve me"); first.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        var enchantedTool = tool("screwdriver");
        enchantedTool.enchant(f.level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING), 3);
        Probe[] p = new Probe[1]; int[] ticks = {0};
        p[0] = new Probe(helper, 5, tick -> {
            int step = ticks[0]; host.drawer().clearContent(); chest.clearContent();
            if (step == 0) { host.drawer().setItem(0, first.copy()); host.drawer().setItem(1, first.copyWithCount(1)); }
            if (step == 1) { host.drawer().setItem(0, first.copy()); chest.setItem(0, first.copyWithCount(63)); }
            if (step == 2) { host.drawer().setItem(0, named(Items.ENDER_PEARL, 16, "sixteen")); host.drawer().setItem(1, new ItemStack(Items.STONE)); }
            if (step == 3) { host.drawer().setItem(0, enchantedTool.copy()); host.drawer().setItem(1, new ItemStack(Items.STONE)); }
            if (step == 4) { host.drawer().setItem(0, first.copy()); for (int slot = 0; slot < chest.getContainerSize(); slot++) chest.setItem(slot, named(Items.STONE, 64, "different components")); }
        }, tick -> {
            int step = ticks[0]++;
            if (step == 0) require(ItemStack.matches(chest.getItem(0), first) && count(host.drawer()) == 1 && count(chest) == 64, "64+1 must stop after the first source slot");
            if (step == 1) require(ItemStack.matches(chest.getItem(0), first) && count(host.drawer()) == 63 && chest.getItem(1).isEmpty(), "first destination with one free space must not continue into next slot");
            if (step == 2) require(chest.getItem(0).getCount() == 16 && count(host.drawer()) == 1, "native maximum sixteen");
            if (step == 3) require(ItemStack.matches(chest.getItem(0), enchantedTool) && count(host.drawer()) == 1, "unstackable full tool components");
            if (step == 4) require(ItemStack.matches(host.drawer().getItem(0), first) && count(chest) == 27 * 64, "full/different-component destination must not extract");
        });
        helper.startSequence().thenWaitUntil(() -> p[0].await()).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 350, batch = "b04_conveyor")
    public static void b04conveyor_local_host_families_and_safe_no_automation(GameTestHelper helper) {
        Fixture f = new Fixture(helper); Probe[] p = new Probe[1]; var sequence = helper.startSequence();
        // Real representative of every active inventory runtime, plus both legal no-op Safe families.
        for (String id : List.of("gt6modern:machine/storage_item/7000226", DRAWER, MASS,
                "gt6modern:machine/storage_item/6998", "gt6modern:machine/storage_item/6996",
                "gt6modern:machine/storage_item/8000190", "gt6modern:machine/storage_item/8200191",
                "gt6modern:machine/storage_item/2000179", "gt6modern:machine/storage_item/3000180")) {
            sequence.thenExecute(() -> {
                f.level.removeBlockEntity(f.origin); f.set(f.origin, Blocks.AIR.defaultBlockState());
                for (Direction d : Direction.values()) f.set(f.origin.relative(d), Blocks.STONE.defaultBlockState());
                MachineBlockEntity host = f.machine(f.origin, id); Direction face = host.hopper() != null ? Direction.UP : Direction.EAST;
                Container chest = f.chest(f.origin.relative(face));
                if (host.hopper() != null) f.set(f.origin.below(), Blocks.REDSTONE_BLOCK.defaultBlockState()); // Stop only the native hopper, not its Conveyor.
                boolean safe = host.mechanicalSafe() != null || host.keyLockedSafe() != null;
                ItemStack payload = named(host.bookshelf() != null ? Items.BOOK : Items.DIAMOND, host.bookshelf() != null ? 1 : 9, id);
                if (host.keyLockedSafe() != null) {
                    f.actor.setPos(Vec3.atCenterOf(f.origin).add(0, 0, 1.5));
                    f.actor.setItemInHand(InteractionHand.MAIN_HAND, org.gt6modern.neoforge.item.DungeonKeyItem.createStack(org.gt6modern.neoforge.item.DungeonKeyItems.BRASS_KEY.get(), 7349, "conveyor key"));
                    use(f.actor, f.origin, Direction.NORTH); require(host.keyLockedSafe().opened(), "real key opens Safe before legal cover install");
                }
                install(f.actor, host, face, cover(12049), 12049);
                boolean[] seeded = {false};
                p[0] = new Probe(helper, 4, tick -> {
                    if (seeded[0]) return; seeded[0] = true;
                    if (host.mechanicalSafe() != null) host.mechanicalSafe().setItem(0, payload.copy());
                    else if (host.keyLockedSafe() != null) host.keyLockedSafe().setItem(0, payload.copy());
                    else if (host.hopper() != null) host.hopper().setItem(host.hopper().policy().queue() ? host.hopper().getContainerSize() - 1 : 0, payload.copy());
                    else require(host.itemHandler(Direction.UP).insertItem(0, payload.copy(), false).isEmpty(), "family fixture input " + id);
                }, tick -> {
                    if (safe) require(count(chest) == 0 && (host.mechanicalSafe() != null ? count(host.mechanicalSafe()) : count(host.keyLockedSafe())) == 9, "Safe installed cover must expose no automation " + id);
                });
            }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
                MachineBlockEntity host = (MachineBlockEntity) f.level.getBlockEntity(f.origin); Direction face = host.hopper() != null ? Direction.UP : Direction.EAST;
                if (host.mechanicalSafe() == null && host.keyLockedSafe() == null) require(count(container(f.level, f.origin.relative(face))) == (host.bookshelf() != null ? 1 : 9), "native host consumer did not transfer " + id);
            });
        }
        sequence.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_conveyor")
    public static void b04conveyor_target_filter_whitelist_blacklist_and_occupied_face(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var source = f.machine(f.origin, DRAWER); var target = f.machine(f.origin.east(), DRAWER);
        install(f.actor, source, Direction.EAST, cover(12049), 12049);
        f.actor.setPos(Vec3.atCenterOf(target.getBlockPos()).add(0, 0, 1));
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gt6Items.ITEM_FILTER_COVER.get())); use(f.actor, target.getBlockPos(), Direction.WEST);
        require(f.actor.getMainHandItem().isEmpty(), "real target filter payment");
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND)); use(f.actor, target.getBlockPos(), Direction.WEST);
        var occupied = cover(12049); f.actor.setItemInHand(InteractionHand.MAIN_HAND, occupied); use(f.actor, target.getBlockPos(), Direction.WEST);
        require(occupied.getCount() == 1 && target.attachments().attachment(AttachmentSide.WEST).orElseThrow().id().equals(org.gt6modern.core.attachment.covers.ItemFilterCoverBehavior.ID), "one face cannot stack Conveyor and filter");
        // Reconfigure after the refused placement; clicking an item filter selects the held item.
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND)); use(f.actor, target.getBlockPos(), Direction.WEST);
        int[] step = {0}; Probe p = new Probe(helper, 3, tick -> {
            source.drawer().clearContent(); target.drawer().clearContent();
            source.drawer().setItem(0, new ItemStack(Items.STONE, 5)); source.drawer().setItem(1, named(Items.DIAMOND, 7, "filter exact payload"));
            if (step[0] == 1) { f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); use(f.actor, target.getBlockPos(), Direction.WEST); }
        }, tick -> {
            if (step[0]++ == 0) require(count(target.drawer()) == 7 && source.drawer().getItem(0).getCount() == 5 && source.drawer().getItem(1).isEmpty(), "whitelist must skip disallowed source and move first permitted pair");
            else require(target.drawer().getItem(0).is(Items.STONE) && count(target.drawer()) == 5 && source.drawer().getItem(1).getCount() == 7, "blacklist must block configured diamond");
        });
        helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_conveyor")
    public static void b04conveyor_real_furnace_top_input_bottom_output_sides(GameTestHelper helper) {
        Fixture f = new Fixture(helper); BlockPos furnacePos = f.origin.below(); var host = f.machine(f.origin, DRAWER);
        f.set(furnacePos, Blocks.FURNACE.defaultBlockState()); Container furnace = container(f.level, furnacePos);
        install(f.actor, host, Direction.DOWN, cover(12049), 12049);
        Probe[] p = new Probe[1]; boolean[] seeded = {false};
        p[0] = new Probe(helper, 2, tick -> {
            if (!seeded[0]) { seeded[0] = true; host.drawer().setItem(0, new ItemStack(Items.IRON_ORE, 7)); host.drawer().setItem(1, new ItemStack(Items.COAL, 3)); }
        }, tick -> { });
        helper.startSequence().thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            require(furnace.getItem(0).is(Items.IRON_ORE) && furnace.getItem(0).getCount() == 7 && furnace.getItem(1).isEmpty() && host.drawer().getItem(1).getCount() == 3, "top-only furnace insertion must not insert fuel");
            f.level.removeBlockEntity(f.origin); f.set(f.origin, Blocks.AIR.defaultBlockState());
            var below = f.machine(furnacePos.below(), DRAWER); install(f.actor, below, Direction.UP, cover(12049), 12049);
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); use(f.actor, below.getBlockPos(), Direction.UP);
            boolean[] armed = {false};
            p[0] = new Probe(helper, 2, tick -> { if (!armed[0]) { armed[0] = true; furnace.setItem(2, named(Items.IRON_INGOT, 4, "real furnace output")); } }, tick -> { });
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            var below = (MachineBlockEntity) f.level.getBlockEntity(furnacePos.below());
            require(count(below.drawer()) == 4 && furnace.getItem(2).isEmpty() && furnace.getItem(0).getCount() == 7, "bottom-only furnace extraction must retain input");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700, batch = "b04_conveyor")
    public static void b04conveyor_all126_pipe_qualification_and_real_catalog_brass_routing(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var definitions = CompleteTransportCatalog.loadDefault().entries(TransportKind.ITEM_PIPE);
        require(definitions.size() == 126, "pinned 126 catalog ITEM_PIPE identities");
        for (var definition : definitions) {
            f.level.removeBlockEntity(f.origin); f.set(f.origin, state(definition.id().toString()));
            var pipe = (CatalogTransportBlockEntity) f.level.getBlockEntity(f.origin);
            require(pipe.definition().id().equals(definition.id()) && ConveyorCoverHosts.supports(pipe), "catalog pipe qualification " + definition.id());
            install(f.actor, pipe, Direction.WEST, cover(12049), 12049); require(!outward(pipe, Direction.WEST), "catalog pipe default IN");
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); ItemStack before = f.actor.getMainHandItem().copy(); use(f.actor, f.origin, Direction.WEST);
            require(!outward(pipe, Direction.WEST), "catalog pipe locked IN"); assertWork(before, f.actor.getMainHandItem(), "screwdriver", 1000);
        }
        Probe[] p = new Probe[1]; var sequence = helper.startSequence();
        for (String id : List.of("gt6modern:transport/item_pipe/25003", "gt6modern:transport/item_pipe/25102", "brass")) {
            sequence.thenExecute(() -> {
                f.level.removeBlockEntity(f.origin); f.set(f.origin, id.equals("brass") ? Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState() : state(id));
                var pipe = f.level.getBlockEntity(f.origin); var source = f.chest(f.origin.west()); var sink = f.chest(f.origin.east()); source.clearContent(); sink.clearContent();
                install(f.actor, pipe, Direction.WEST, cover(12049), 12049); require(!outward(pipe, Direction.WEST), "pipe default import " + id);
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); use(f.actor, f.origin, Direction.WEST); require(!outward(pipe, Direction.WEST), "Brass/catalog screwdriver stays IN");
                boolean[] seeded = {false}; ItemStack payload = named(Items.DIAMOND, 7, "pipe route " + id);
                p[0] = new Probe(helper, 140, tick -> { if (!seeded[0]) { seeded[0] = true; source.setItem(0, payload.copy()); } }, tick -> {
                    var cap = ConveyorCoverHosts.destination(pipe, Direction.UP);
                    require(count(source) + count(cap) + count(sink) == 7, "source+pipe+sink conserved " + id);
                    if (count(sink) > 0) require(ItemStack.isSameItemSameComponents(sink.getItem(0), payload), "pipe routed components");
                });
            }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> require(count(container(f.level, f.origin.east())) == 7 && count(container(f.level, f.origin.west())) == 0, "original pipe routing must drain Conveyor input without return to receivedFrom " + id));
        }
        sequence.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "b04_conveyor")
    public static void b04conveyor_battery_family_slot_one_and_machine1005_separate(GameTestHelper helper) {
        Fixture f = new Fixture(helper); f.set(f.origin, state("gt6modern:machine/battery_box/10080939"));
        var box = (BatteryBoxBlockEntity) f.level.getBlockEntity(f.origin); var chest = f.chest(f.origin.west());
        install(f.actor, box, Direction.WEST, cover(12049), 12049);
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); use(f.actor, f.origin, Direction.WEST);
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1005)); use(f.actor, f.origin, Direction.NORTH);
        require(f.actor.getMainHandItem().isEmpty(), "1005 survival install");
        String cellId = MachineCatalog.loadDefault().getByLegacyId(14010).getFirst().id().toString();
        String wrongId = MachineCatalog.loadDefault().getByLegacyId(14500).getFirst().id().toString();
        ItemStack cell = item(cellId); cell.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(1234, 32000));
        cell.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Conveyor energy identity"));
        long neutralBuffer = box.inputPerPacket() * 40L * box.itemHandler(Direction.UP).getSlots() * 3;
        var savedBox = box.saveWithoutMetadata(f.level.registryAccess()); savedBox.getCompound("gt6modern_battery_box").putLong("energy", neutralBuffer); box.loadWithComponents(savedBox, f.level.registryAccess());
        boolean[] seeded = {false}; Probe p = new Probe(helper, 3, tick -> {
            if (!seeded[0]) { seeded[0] = true; chest.setItem(0, item(wrongId)); chest.setItem(1, cell.copy()); chest.setItem(2, cell.copy()); }
        }, tick -> {
            require(box.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_battery_box").getBoolean("stopped") && !box.attachments().hostState().stopped(), "1005 machine stop must not become 1025 cover stop");
            var cap = box.itemHandler(Direction.UP); for (int slot = 0; slot < cap.getSlots(); slot++) {
                ItemStack stack = cap.getStackInSlot(slot); require(stack.getCount() <= 1, "battery slot maximum one");
                if (!stack.isEmpty()) require(ItemStack.matches(stack, cell), "battery complete energy/custom components changed");
            }
            require(box.energyStored() == neutralBuffer, "Conveyor may not consume energy or alter neutral-band battery scanning");
        });
        helper.startSequence().thenWaitUntil(p::await).thenExecute(() -> require(count(box.itemHandler(Direction.UP)) == 2 && count(chest) == 1 && chest.getItem(0).is(item(wrongId).getItem()), "wrong family rejected, matching native batteries moved")).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_conveyor")
    public static void b04conveyor_cover1025_stop_resume_global_boundary_and_inversion(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var host = f.machine(f.origin, DRAWER); var chest = f.chest(f.origin.east());
        install(f.actor, host, Direction.EAST, cover(12046), 12046);
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025)); use(f.actor, f.origin, Direction.UP);
        require(f.actor.getMainHandItem().isEmpty(), "real 1025 install");
        int[] step = {0}, expected = {0}; boolean[] seeded = {false};
        Probe p = new Probe(helper, 32, tick -> {
            if (!seeded[0]) { seeded[0] = true; host.drawer().setItem(0, new ItemStack(Items.STONE, 64)); host.drawer().setItem(1, new ItemStack(Items.STONE, 64)); }
            if (step[0] == 8) f.set(f.origin.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            if (step[0] == 16) { f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); use(f.actor, f.origin, Direction.UP); }
            if (step[0] == 24) f.set(f.origin.above(), Blocks.AIR.defaultBlockState());
        }, tick -> {
            boolean active = step[0] >= 8 && step[0] < 16 || step[0] >= 24;
            if (active && Math.floorMod(tick, 8) == 0) expected[0] += 64;
            require(host.attachments().hostState().stopped() != active, "1025 redstone and inverted actual host state");
            require(count(chest) == expected[0] && count(host.drawer()) == 128 - expected[0], "stop/resume must wait global boundary and never catch up"); step[0]++;
        });
        helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "b04_conveyor")
    public static void b04conveyor_air_solid_rail_import_and_shared_garbage_dump(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var host = f.machine(f.origin, DRAWER); BlockPos target = f.origin.east();
        install(f.actor, host, Direction.EAST, cover(12049), 12049); f.set(target.below(), Blocks.STONE.defaultBlockState());
        ItemStack payload = named(Items.DIAMOND, 11, "conveyor-world-" + java.util.UUID.randomUUID());
        var pool = EnderGarbageItemPool.get(f.level); Probe[] p = new Probe[1]; int[] phase = {0};
        p[0] = new Probe(helper, 4, tick -> {
            host.drawer().clearContent(); host.drawer().setItem(0, payload.copy());
            f.level.getEntitiesOfClass(ItemEntity.class, new AABB(target).inflate(1)).forEach(ItemEntity::discard);
            f.set(target, switch (phase[0]) { case 0 -> Blocks.STONE.defaultBlockState(); case 1 -> Blocks.RAIL.defaultBlockState(); default -> Blocks.AIR.defaultBlockState(); });
            if (phase[0] == 3) {
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); use(f.actor, f.origin, Direction.EAST);
                ItemEntity loose = new ItemEntity(f.level, target.getX() + .5, target.getY() + .5, target.getZ() + .5, payload.copy()); loose.setNoGravity(true); f.level.addFreshEntity(loose);
            }
        }, tick -> {
            var entities = f.level.getEntitiesOfClass(ItemEntity.class, new AABB(target).inflate(1)); int loose = entities.stream().mapToInt(e -> e.getItem().getCount()).sum();
            if (phase[0] == 2) { require(count(host.drawer()) == 0 && loose == 11, "air actual entity/debit conservation"); require(entities.stream().allMatch(e -> e.getDeltaMovement().x == 0 && e.getDeltaMovement().z == 0 && ItemStack.isSameItemSameComponents(e.getItem(), payload)), "stationary horizontal spawn/full components"); }
            else require(count(host.drawer()) == 11 && loose == (phase[0] == 3 ? 11 : 0), "solid/rail no ejection; IN never collects loose entities");
            phase[0]++;
        });
        helper.startSequence().thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            f.level.getEntitiesOfClass(ItemEntity.class, new AABB(target).inflate(1)).forEach(ItemEntity::discard);
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); use(f.actor, f.origin, Direction.EAST);
            phase[0] = 0;
            p[0] = new Probe(helper, 2, tick -> {
                host.drawer().clearContent(); host.drawer().setItem(0, payload.copy());
                f.set(target.below(), Blocks.NETHERRACK.defaultBlockState());
                f.set(target, phase[0] == 0 ? Blocks.FIRE.defaultBlockState() : Blocks.LAVA.defaultBlockState());
            }, tick -> { phase[0]++; require(count(host.drawer()) == 0 && pooled(pool, payload) == 11 * phase[0], "fire/lava credit existing shared pool, not deletion"); });
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            host.drawer().clearContent(); f.set(target, Blocks.STONE.defaultBlockState());
            BlockPos dump = f.origin.south(2); Container output = f.chest(dump.below());
            // Shared-pool isolation: this real Dump can accept only this case's 22 items.
            for (int slot = 0; slot < output.getContainerSize(); slot++) output.setItem(slot, new ItemStack(Items.DIRT, 64));
            output.setItem(0, payload.copyWithCount(42)); f.machine(dump, "gt6modern:machine/storage_item/32710");
        }).thenWaitUntil(() -> require(pooled(pool, payload) == 0 && matching(container(f.level, f.origin.south(2).below()), payload) - 42 == 22, "waiting ordinary registered Dump32710 to recover same shared pool/components")).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_conveyor")
    public static void b04conveyor_cancelled_entity_spawn_preserves_source(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var host = f.machine(f.origin, DRAWER); var target = f.origin.east();
        f.set(target, Blocks.AIR.defaultBlockState()); f.set(target.below(), Blocks.STONE.defaultBlockState());
        install(f.actor, host, Direction.EAST, cover(12049), 12049);
        ItemStack payload = named(Items.DIAMOND, 17, "conveyor-spawn-reject-" + java.util.UUID.randomUUID());
        REJECTED_SPAWNS.add(payload); cleanup(helper, () -> REJECTED_SPAWNS.remove(payload));
        boolean[] seeded = {false}; Probe p = new Probe(helper, 2, tick -> {
            if (!seeded[0]) { seeded[0] = true; host.drawer().setItem(0, payload.copy()); }
        }, tick -> require(ItemStack.matches(host.drawer().getItem(0), payload)
            && f.level.getEntitiesOfClass(ItemEntity.class, new AABB(target).inflate(1)).isEmpty(), "cancelled real entity admission must restore exact source without debit"));
        helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_conveyor")
    public static void b04conveyor_bottom_void_uses_existing_pool(GameTestHelper helper) {
        Fixture f = new Fixture(helper); BlockPos bottom = new BlockPos(f.origin.getX(), f.level.getMinBuildHeight(), f.origin.getZ());
        var host = f.machine(bottom, DRAWER); install(f.actor, host, Direction.DOWN, cover(12049), 12049);
        ItemStack payload = named(Items.EMERALD, 5, "conveyor-void-" + java.util.UUID.randomUUID()); var pool = EnderGarbageItemPool.get(f.level); boolean[] seeded = {false};
        Probe p = new Probe(helper, 2, tick -> { if (!seeded[0]) { seeded[0] = true; host.drawer().setItem(0, payload.copy()); } }, tick -> { });
        cleanup(helper, () -> { for (int slot = 0; slot < pool.getSlots(); slot++) if (ItemStack.isSameItemSameComponents(pool.getStackInSlot(slot), payload)) pool.extractItem(slot, 64, false); });
        helper.startSequence().thenWaitUntil(p::await).thenExecute(() -> require(count(host.drawer()) == 0 && pooled(pool, payload) == 5, "bottom void must preserve whole payload in shared garbage pool")).thenSucceed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 150, batch = "b04_conveyor")
    public static void b04conveyor_drawer_real_sided_compartment_export_import(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var host = f.machine(f.origin, DRAWER); var chest = f.chest(f.origin.below());
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("monkey_wrench")); use(f.actor, f.origin, Direction.NORTH);
        require(host.drawer().isSidedAccess(), "real monkey wrench enables Drawer compartments");
        install(f.actor, host, Direction.DOWN, cover(12049), 12049);
        var hidden = named(Items.DIAMOND, 3, "upper compartment inaccessible from DOWN");
        var first = named(Items.GOLD_INGOT, 5, "lower compartment first"); var second = named(Items.IRON_INGOT, 7, "lower compartment second");
        int[] samples = {0}; boolean[] seeded = {false}; Probe[] p = new Probe[1];
        p[0] = new Probe(helper, 3, tick -> {
            if (!seeded[0]) { seeded[0] = true; host.drawer().setItem(0, hidden.copy()); host.drawer().setItem(72, first.copy()); host.drawer().setItem(108, second.copy()); }
        }, tick -> {
            samples[0]++; require(ItemStack.matches(host.drawer().getItem(0), hidden), "DOWN must not extract upper compartment");
            require(count(chest) == (samples[0] == 1 ? 5 : 12) && count(host.drawer()) + count(chest) == 15, "real sided source maps view0 to global72 and stops after first pair");
            require(ItemStack.matches(chest.getItem(0), first), "lower first identity/components");
        });
        helper.startSequence().thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            require(ItemStack.matches(chest.getItem(1), second), "lower compartment second source order"); samples[0] = 0; seeded[0] = false;
            p[0] = new Probe(helper, 3, tick -> {
                if (!seeded[0]) { seeded[0] = true; f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); use(f.actor, f.origin, Direction.DOWN); }
            }, tick -> {
                samples[0]++; require(ItemStack.matches(host.drawer().getItem(0), hidden), "IN must not use forbidden upper compartment");
                require(ItemStack.matches(host.drawer().getItem(72), first), "real DOWN destination first slot must map global72");
                if (samples[0] >= 2) require(ItemStack.matches(host.drawer().getItem(73), second) && count(chest) == 0, "IN destination ascending view slots, not original global108");
                require(count(host.drawer()) + count(chest) == 15, "compartment round-trip conservation");
            });
        }).thenWaitUntil(() -> p[0].await()).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 350, batch = "b04_conveyor")
    public static void b04conveyor_mass_barrel_box_sealed_partial_and_native_down_output(GameTestHelper helper) {
        Fixture f = new Fixture(helper); Probe[] p = new Probe[1]; var sequence = helper.startSequence();
        for (String id : List.of(MASS, "gt6modern:machine/storage_item/6998", "gt6modern:machine/storage_item/6996")) {
            sequence.thenExecute(() -> {
                for (BlockPos pos : List.of(f.origin, f.origin.east(), f.origin.below())) { f.level.removeBlockEntity(pos); f.set(pos, Blocks.AIR.defaultBlockState()); }
                var host = f.machine(f.origin, id); var side = f.chest(f.origin.east()); var down = f.chest(f.origin.below());
                install(f.actor, host, Direction.EAST, cover(12049), 12049);
                var ingot = org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.gt6Modern("copper"), "ingot", 130);
                var nugget = org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.gt6Modern("copper"), "nugget", 1);
                require(host.itemHandler(Direction.UP).insertItem(0, ingot, false).isEmpty() && host.itemHandler(Direction.UP).insertItem(0, nugget, false).isEmpty(), "real whole/partial intake " + id);
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("monkey_wrench")); use(f.actor, f.origin, Direction.NORTH);
                require((host.massStorage().mode() & org.gt6modern.core.machine.storage.MassStorageState.MODE_AUTO_OUTPUT) != 0, "real auto-down mode tool");
                ItemStack tape = item("gt6modern:standalone_multi_item_random_tools_12000"); tape.set(Gt6DataComponents.TAPE_REMAINING.get(), 10000);
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, tape); use(f.actor, f.origin, Direction.NORTH);
                require((host.massStorage().mode() & org.gt6modern.core.machine.storage.MassStorageState.MODE_SEALED) != 0, "real tape seals filled host");
                long partial = org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE / 9;
                p[0] = new Probe(helper, 4, tick -> { }, tick -> require(host.massStorage().wholeCount() == 130 && host.massStorage().partialUnits() == partial && count(side) == 0 && count(down) == 0, "sealed Conveyor and native down output must both refuse " + id));
            }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
                var host = (MachineBlockEntity) f.level.getBlockEntity(f.origin); int[] samples = {0}; boolean[] unsealed = {false};
                p[0] = new Probe(helper, 4, tick -> {
                    if (!unsealed[0]) { unsealed[0] = true; f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("knife")); use(f.actor, f.origin, Direction.NORTH); require((host.massStorage().mode() & org.gt6modern.core.machine.storage.MassStorageState.MODE_SEALED) == 0, "real knife unseals"); }
                }, tick -> {
                    samples[0]++; int side = count(container(f.level, f.origin.east())), down = count(container(f.level, f.origin.below()));
                    require(host.massStorage().wholeCount() + side + down == 130 && host.massStorage().partialUnits() == org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE / 9, "whole+partial conservation through both real consumers " + id);
                    require(side == (samples[0] == 1 ? 64 : 66) && down == 64, "Conveyor pre moves first64, unchanged native down moves next64, remaining2 goes next Conveyor tick " + id);
                    require(host.massStorage().filterStack().is(org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.gt6Modern("copper"), "ingot", 1).getItem()), "partial residue must preserve canonical filter");
                });
            }).thenWaitUntil(() -> p[0].await());
        }
        sequence.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_conveyor")
    public static void b04conveyor_queue_native_compaction_preserves_three_item_fifo(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var host = f.machine(f.origin, "gt6modern:machine/storage_item/8201"); var chest = f.chest(f.origin.above());
        require(host.hopper().getContainerSize() == 4, "literal four-slot queue fixture");
        f.set(f.origin.below(), Blocks.REDSTONE_BLOCK.defaultBlockState()); // Stop normal world intake/output; queue compaction still owns FIFO.
        install(f.actor, host, Direction.UP, cover(12049), 12049);
        var oldest = named(Items.GOLD_INGOT, 1, "queue oldest"); var middle = named(Items.IRON_INGOT, 1, "queue middle"); var newest = named(Items.DIAMOND, 1, "queue newest");
        int[] samples = {0}; boolean[] seeded = {false};
        Probe p = new Probe(helper, 4, tick -> {
            if (!seeded[0]) { seeded[0] = true; int last = host.hopper().getContainerSize() - 1; host.hopper().setItem(last, oldest.copy()); host.hopper().setItem(last - 1, middle.copy()); host.hopper().setItem(0, newest.copy()); }
        }, tick -> {
            samples[0]++; int expected = Math.min(3, samples[0]); require(count(chest) == expected && count(host.hopper()) == 3 - expected, "one FIFO source pair each Conveyor tick");
            require(ItemStack.matches(chest.getItem(0), oldest), "queue first item order");
            if (expected >= 2) require(ItemStack.matches(chest.getItem(1), middle), "queue native compaction second item order");
            if (expected >= 3) require(ItemStack.matches(chest.getItem(2), newest), "queue native compaction newest last");
        });
        helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 550, batch = "b04_conveyor")
    public static void b04conveyor_catalog_and_brass_disabled_input_and_received_from(GameTestHelper helper) {
        Fixture f = new Fixture(helper); Probe[] p = new Probe[1]; var sequence = helper.startSequence();
        for (String id : List.of("gt6modern:transport/item_pipe/25003", "brass")) {
            sequence.thenExecute(() -> {
                resetPipeFixture(f, id); var pipe = f.level.getBlockEntity(f.origin); var source = container(f.level, f.origin.west());
                f.actor.setPos(Vec3.atCenterOf(f.origin).add(0, 0, 1)); f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                use(f.actor, f.origin, Direction.WEST); use(f.actor, f.origin, Direction.WEST); // OPEN -> input-only -> output-only.
                require((pipeData(f, pipe).getInt("disabled_inputs") & (1 << Direction.WEST.ordinal())) != 0, "real empty-hand input disable " + id);
                install(f.actor, pipe, Direction.WEST, cover(12049), 12049); boolean[] seeded = {false};
                p[0] = new Probe(helper, 4, tick -> { if (!seeded[0]) { seeded[0] = true; source.setItem(0, named(Items.DIAMOND, 7, "mask-origin-" + id)); } }, tick -> require(count(source) == 7 && count(ConveyorCoverHosts.destination(pipe, Direction.UP)) == 0, "Conveyor must respect pre-existing disabled input " + id));
            }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
                var pipe = f.level.getBlockEntity(f.origin); var source = container(f.level, f.origin.west());
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar")); use(f.actor, f.origin, Direction.WEST);
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); use(f.actor, f.origin, Direction.WEST); use(f.actor, f.origin, Direction.WEST); // output-only -> closed -> open.
                require(pipeData(f, pipe).getInt("disabled_inputs") == 0 && pipeData(f, pipe).getInt("disabled_outputs") == 0, "real side mask reopened");
                install(f.actor, pipe, Direction.WEST, B04ConveyorCoverLifecycleGameTests.takeCover(f.actor, 12049), 12049);
                p[0] = new Probe(helper, 4, tick -> { }, tick -> require(count(source) == 0 && count(ConveyorCoverHosts.destination(pipe, Direction.UP)) == 7 && pipeData(f, pipe).getString("received_from").equals("west"), "natural input records exact physical WEST " + id));
            }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
                var pipe = f.level.getBlockEntity(f.origin); f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar")); use(f.actor, f.origin, Direction.WEST);
                // Remove the IN cover, so its extract veto cannot masquerade as the origin anti-return guard.
                p[0] = new Probe(helper, 45, tick -> { }, tick -> require(count(container(f.level, f.origin.west())) == 0 && count(ConveyorCoverHosts.destination(pipe, Direction.UP)) == 7 && pipeData(f, pipe).getString("received_from").equals("west"), "original routing must not return items to remembered source after cover removal " + id));
            }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> f.chest(f.origin.east()))
              .thenWaitUntil(() -> require(count(container(f.level, f.origin.east())) == 7, "waiting original unmodified routing after separate output added"))
              .thenExecute(() -> require(count(container(f.level, f.origin.west())) == 0 && count(ConveyorCoverHosts.destination(f.level.getBlockEntity(f.origin), Direction.UP)) == 0, "origin route final conservation " + id));
        }
        sequence.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600, batch = "b04_conveyor")
    public static void b04conveyor_catalog_and_brass_source_destination_filter_faces(GameTestHelper helper) {
        Fixture f = new Fixture(helper); Probe[] p = new Probe[1]; var sequence = helper.startSequence();
        for (String id : List.of("gt6modern:transport/item_pipe/25003", "brass")) for (boolean filteringSource : new boolean[] {false, true}) {
            sequence.thenExecute(() -> {
                resetPipeFixture(f, id); f.level.removeBlockEntity(f.origin.west()); f.set(f.origin.west(), Blocks.AIR.defaultBlockState());
                var source = f.machine(f.origin.west(), DRAWER); var pipe = f.level.getBlockEntity(f.origin); f.chest(f.origin.east());
                var filterOwner = filteringSource ? source : pipe; Direction filterSide = filteringSource ? Direction.EAST : Direction.WEST;
                f.actor.setPos(Vec3.atCenterOf(filterOwner.getBlockPos()).add(0, 0, 1));
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gt6Items.ITEM_FILTER_COVER.get())); use(f.actor, filterOwner.getBlockPos(), filterSide);
                require(f.actor.getMainHandItem().isEmpty(), "real filter install on tested physical endpoint");
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE)); use(f.actor, filterOwner.getBlockPos(), filterSide);
                install(f.actor, filteringSource ? pipe : source, filteringSource ? Direction.WEST : Direction.EAST, cover(12049), 12049);
                boolean[] seeded = {false};
                p[0] = new Probe(helper, 6, tick -> { if (!seeded[0]) { seeded[0] = true; source.drawer().setItem(0, named(Items.DIAMOND, 9, "pipe-filter-" + id + "-" + filteringSource)); } }, tick -> require(count(source.drawer()) == 9 && count(ConveyorCoverHosts.destination(pipe, Direction.UP)) == 0 && count(container(f.level, f.origin.east())) == 0, "unfiltered other faces must not bypass actual " + (filteringSource ? "source" : "destination") + " filter " + id));
            }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
                var owner = f.level.getBlockEntity(filteringSource ? f.origin.west() : f.origin); Direction face = filteringSource ? Direction.EAST : Direction.WEST;
                f.actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0, 0, 1)); f.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND)); use(f.actor, owner.getBlockPos(), face);
            }).thenWaitUntil(() -> require(count(container(f.level, f.origin.east())) == 9, "waiting permitted Conveyor/pipe/filter route " + id))
              .thenExecute(() -> require(count(((MachineBlockEntity) f.level.getBlockEntity(f.origin.west())).drawer()) == 0 && count(ConveyorCoverHosts.destination(f.level.getBlockEntity(f.origin), Direction.UP)) == 0, "filtered route exact source+pipe+target accounting"));
        }
        sequence.thenSucceed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "b04_conveyor_dimensions")
    public static void b04conveyor_two_real_dimensions_global_phase_and_shared_pool_dump(GameTestHelper helper) {
        var firstLevel = helper.getLevel();
        var secondLevel = firstLevel.getServer().getLevel(firstLevel.dimension().equals(net.minecraft.world.level.Level.NETHER)
            ? net.minecraft.world.level.Level.OVERWORLD : net.minecraft.world.level.Level.NETHER);
        require(secondLevel != null && secondLevel != firstLevel, "two distinct real ServerLevels required");
        var chunk = new net.minecraft.world.level.ChunkPos(62000, 62000);
        var forcedLevels = new java.util.ArrayList<net.minecraft.server.level.ServerLevel>();
        var levels = List.of(firstLevel, secondLevel); var owners = new java.util.ArrayList<MachineBlockEntity>();
        var targets = new java.util.ArrayList<Container>(); var actors = new java.util.ArrayList<net.minecraft.server.level.ServerPlayer>();
        var placed = new java.util.LinkedHashMap<net.minecraft.server.level.ServerLevel, java.util.List<BlockPos>>();
        ItemStack waste = named(Items.DIAMOND, 37, "conveyor-cross-dimension-" + java.util.UUID.randomUUID());
        cleanup(helper, () -> {
            actors.forEach(B04ConveyorCoverAcquisitionGameTests::close);
            for (var entry : placed.entrySet()) for (BlockPos pos : entry.getValue()) { entry.getKey().removeBlockEntity(pos); entry.getKey().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()); }
            for (var level : forcedLevels) level.setChunkForced(chunk.x, chunk.z, false);
            var pool = EnderGarbageItemPool.get(firstLevel);
            for (int slot = 0; slot < pool.getSlots(); slot++) if (ItemStack.isSameItemSameComponents(pool.getStackInSlot(slot), waste)) pool.extractItem(slot, 64, false);
        });
        for (var level : levels) {
            require(level.setChunkForced(chunk.x, chunk.z, true), "dimension fixture requires an unclaimed forced chunk"); forcedLevels.add(level); level.getChunk(chunk.x, chunk.z);
            BlockPos pos = new BlockPos(chunk.getMinBlockX() + 3, level.getMaxBuildHeight() - 12, chunk.getMinBlockZ() + 3);
            var positions = new java.util.ArrayList<BlockPos>(); placed.put(level, positions);
            for (BlockPos candidate : List.of(pos, pos.east(), pos.east(4), pos.east(5), pos.east(5).below(), pos.south(3), pos.south(3).below())) require(level.isEmptyBlock(candidate), "dimension fixture must not replace existing block");
            var actor = player(level, pos); actors.add(actor); var host = machine(level, pos, DRAWER); positions.add(pos); owners.add(host);
            level.setBlockAndUpdate(pos.east(), Blocks.CHEST.defaultBlockState()); positions.add(pos.east()); targets.add(container(level, pos.east()));
            install(actor, host, Direction.EAST, cover(12046), 12046);
        }
        var firstPos = owners.get(0).getBlockPos(); var secondPos = owners.get(1).getBlockPos();
        var garbageHost = machine(secondLevel, secondPos.east(4), DRAWER); placed.get(secondLevel).add(secondPos.east(4));
        secondLevel.setBlockAndUpdate(secondPos.east(5).below(), Blocks.NETHERRACK.defaultBlockState()); placed.get(secondLevel).add(secondPos.east(5).below());
        secondLevel.setBlockAndUpdate(secondPos.east(5), Blocks.FIRE.defaultBlockState()); placed.get(secondLevel).add(secondPos.east(5));
        install(actors.get(1), garbageHost, Direction.EAST, cover(12049), 12049);
        firstLevel.setBlockAndUpdate(firstPos.south(3).below(), Blocks.CHEST.defaultBlockState()); placed.get(firstLevel).add(firstPos.south(3).below());
        Container output = container(firstLevel, firstPos.south(3).below());
        for (int slot = 0; slot < output.getContainerSize(); slot++) output.setItem(slot, new ItemStack(Items.DIRT, 64)); output.setItem(0, waste.copyWithCount(27));
        machine(firstLevel, firstPos.south(3), "gt6modern:machine/storage_item/32710"); placed.get(firstLevel).add(firstPos.south(3));
        var pool = EnderGarbageItemPool.get(firstLevel); require(pool == EnderGarbageItemPool.get(secondLevel), "real dimensions must resolve identical existing server-scoped pool");
        Probe[] p = new Probe[1]; boolean[] seeded = {false}; int[] moved = {0};
        String[] lastReadiness = {""}; long readinessStarted = System.nanoTime(); int readinessStartedTick = firstLevel.getServer().getTickCount();
        helper.startSequence().thenExecute(() -> {
            // Drain the real holder's generation/promotion futures before waiting for
            // entity-manager visibility. Center ticket status alone does not complete
            // the ENTITY_TICKING future's radius-two FULL neighborhood dependency.
            for (int i = 0; i < levels.size(); i++) {
                var level = levels.get(i); var owner = owners.get(i);
                require(level.getChunkSource().getChunkNow(chunk.x, chunk.z).getBlockEntity(owner.getBlockPos()) == owner
                    && level.getForcedChunks().contains(chunk.toLong()), "current forced dimension owner before chunk preparation");
                require(count(owner.drawer()) == 0 && count(targets.get(i)) == 0, "chunk preparation must precede payload seeding");
                String before = dimensionPreparationState(level, chunk, owner);
                long started = System.nanoTime();
                level.getChunkSource().save(true);
                com.mojang.logging.LogUtils.getLogger().info("B04_CONVEYOR_DIMENSION_CHUNK_IO dimension={} elapsedNanos={} before=[{}] after=[{}]",
                    level.dimension().location(), System.nanoTime() - started, before, dimensionPreparationState(level, chunk, owner));
                require(count(owner.drawer()) == 0 && count(targets.get(i)) == 0, "chunk preparation changed empty source/target");
            }
        }).thenWaitUntil(() -> {
            for (int i = 0; i < levels.size(); i++) {
                var loaded = levels.get(i).getChunkSource().getChunkNow(chunk.x, chunk.z);
                require(loaded != null && loaded.getBlockEntity(owners.get(i).getBlockPos()) == owners.get(i)
                    && loaded.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING)
                    && levels.get(i).isPositionEntityTicking(owners.get(i).getBlockPos()),
                    "waiting real dimension chunk activation before entity-IO preparation "
                        + dimensionPreparationState(levels.get(i), chunk, owners.get(i)));
            }
        }).thenExecute(() -> {
            require(owners.stream().allMatch(owner -> count(owner.drawer()) == 0)
                && targets.stream().allMatch(target -> count(target) == 0) && count(garbageHost.drawer()) == 0
                && pooled(pool, waste) == 0 && matching(output, waste) == 27, "empty dimension preparation baseline");
            // GameTestServer ticks without the normal 50ms wait. Drain actual entity IO once,
            // then let subsequent ordinary ticks process its inbox and tick the real hosts.
            // This is a real public save/flush, not a synthetic block-entity or Conveyor tick.
            for (var level : levels) {
                boolean before = level.areEntitiesLoaded(chunk.toLong());
                level.save(null, true, false);
                com.mojang.logging.LogUtils.getLogger().info("B04_CONVEYOR_DIMENSION_ENTITY_IO dimension={} before={} after={} globalTick={}",
                    level.dimension().location(), before, level.areEntitiesLoaded(chunk.toLong()), firstLevel.getServer().getTickCount());
            }
            require(owners.stream().allMatch(owner -> count(owner.drawer()) == 0)
                && targets.stream().allMatch(target -> count(target) == 0) && count(garbageHost.drawer()) == 0
                && pooled(pool, waste) == 0 && matching(output, waste) == 27, "real entity-IO preparation changed conserved empty fixture");
        }).thenWaitUntil(() -> {
            StringBuilder detail = new StringBuilder();
            for (int i = 0; i < levels.size(); i++) {
                var level = levels.get(i); var owner = owners.get(i);
                var loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
                detail.append(" dimension=").append(level.dimension().location())
                    .append(" current=").append(loaded != null && loaded.getBlockEntity(owner.getBlockPos()) == owner)
                    .append(" removed=").append(owner.isRemoved()).append(" hostTicks=").append(owner.observedServerTicks())
                    .append(" entities=").append(level.areEntitiesLoaded(chunk.toLong()))
                    .append(" players=").append(level.players().size())
                    .append(" forced=").append(net.neoforged.neoforge.common.world.chunk.ForcedChunkManager.hasForcedChunks(level))
                    .append(" fixtureForced=").append(level.getForcedChunks().contains(chunk.toLong()))
                    .append(" border=").append(level.getWorldBorder().isWithinBounds(owner.getBlockPos()))
                    .append(" fullStatus=").append(loaded == null ? "ABSENT" : loaded.getFullStatus())
                    .append(" block=").append(owner.getBlockState()).append(" type=").append(owner.getType());
            }
            String observed = detail.toString();
            if (!observed.replaceAll("hostTicks=[1-9]\\d*", "hostTicks=POSITIVE").equals(lastReadiness[0])) {
                lastReadiness[0] = observed.replaceAll("hostTicks=[1-9]\\d*", "hostTicks=POSITIVE");
                com.mojang.logging.LogUtils.getLogger().info("B04_CONVEYOR_DIMENSION_READINESS globalTick={} preparationTicks={} elapsedNanos={}{}",
                    firstLevel.getServer().getTickCount(), firstLevel.getServer().getTickCount() - readinessStartedTick, System.nanoTime() - readinessStarted, observed);
            }
            for (var level : levels) { var loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z); require(loaded != null && loaded.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING), "waiting both real dimensions naturally block-ticking" + observed); }
            for (var owner : owners) require(owner.observedServerTicks() > 0 && ((net.minecraft.server.level.ServerLevel) owner.getLevel()).areEntitiesLoaded(chunk.toLong()), "waiting each newly loaded real dimension host to execute its first ordinary tick" + observed);
        }).thenExecute(() -> p[0] = new Probe(helper, 17, tick -> {
            if (!seeded[0]) { seeded[0] = true; for (int i = 0; i < owners.size(); i++) for (int slot = 0; slot < 3; slot++) owners.get(i).drawer().setItem(slot, named(Items.STONE, 64, "dimension phase " + i)); garbageHost.drawer().setItem(0, waste.copy()); }
        }, tick -> {
            if (Math.floorMod(tick, 8) == 0) moved[0] += 64;
            for (int i = 0; i < owners.size(); i++) require(count(targets.get(i)) == moved[0] && count(owners.get(i).drawer()) + count(targets.get(i)) == 192, "same server tick has identical Conveyor phase across real dimensions: dimension=" + levels.get(i).dimension().location() + " tick=" + tick + " hostTicks=" + owners.get(i).observedServerTicks() + " expected=" + moved[0] + " target=" + count(targets.get(i)) + " source=" + count(owners.get(i).drawer()));
            require(count(garbageHost.drawer()) + pooled(pool, waste) + matching(output, waste) - 27 == 37, "cross-dimension source/pool/real Dump conservation");
        })).thenWaitUntil(() -> { require(p[0] != null, "dimension probe not armed after prerequisite assertion failure"); p[0].await(); }).thenWaitUntil(() -> require(pooled(pool, waste) == 0 && matching(output, waste) - 27 == 37, "waiting other dimension's ordinary Dump recover exact shared payload")).thenSucceed();
    }

    private static String dimensionPreparationState(net.minecraft.server.level.ServerLevel level,
            net.minecraft.world.level.ChunkPos chunk, MachineBlockEntity owner) {
        var loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
        var holder = level.getChunkSource().chunkMap.getVisibleChunkIfPresent(chunk.toLong());
        var future = holder == null ? null : holder.getEntityTickingChunkFuture();
        return "current=" + (loaded != null && loaded.getBlockEntity(owner.getBlockPos()) == owner)
            + " fullStatus=" + (loaded == null ? "ABSENT" : loaded.getFullStatus())
            + " entityFutureDone=" + (future != null && future.isDone())
            + " entityFutureExceptional=" + (future != null && future.isCompletedExceptionally())
            + " visibility=" + level.isNaturalSpawningAllowed(chunk)
            + " range=" + level.getChunkSource().chunkMap.getDistanceManager().inEntityTickingRange(chunk.toLong())
            + " positionEntityTicking=" + level.isPositionEntityTicking(owner.getBlockPos())
            + " entities=" + level.areEntitiesLoaded(chunk.toLong()) + " hostTicks=" + owner.observedServerTicks();
    }

    private static void resetPipeFixture(Fixture f, String id) {
        for (Direction side : Direction.values()) { var pos = f.origin.relative(side); f.level.removeBlockEntity(pos); f.set(pos, Blocks.STONE.defaultBlockState()); }
        f.level.removeBlockEntity(f.origin); f.set(f.origin, Blocks.AIR.defaultBlockState());
        f.set(f.origin, id.equals("brass") ? Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState() : state(id)); f.chest(f.origin.west());
        f.actor.getInventory().clearContent(); f.actor.setPos(Vec3.atCenterOf(f.origin).add(0, 0, 1));
    }
    private static CompoundTag pipeData(Fixture f, net.minecraft.world.level.block.entity.BlockEntity pipe) {
        return pipe.saveWithoutMetadata(f.level.registryAccess()).getCompound(pipe instanceof CatalogTransportBlockEntity ? "gt6modern_catalog_item_pipe" : "gt6modern_item_pipe");
    }

    static int pooled(EnderGarbageItemPool pool, ItemStack match) { int n = 0; for (int i = 0; i < pool.getSlots(); i++) if (ItemStack.isSameItemSameComponents(pool.getStackInSlot(i), match)) n += pool.getQuantityInSlot(i); return n; }
    static int matching(Container c, ItemStack match) { int n = 0; for (int i = 0; i < c.getContainerSize(); i++) if (ItemStack.isSameItemSameComponents(c.getItem(i), match)) n += c.getItem(i).getCount(); return n; }
}
