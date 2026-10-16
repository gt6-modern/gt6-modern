// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Registered hosts, paid cover/tools and ordinary Pre/BE/Post ticks. No runtime tick is called here. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04RobotArmCoverWorldGameTests {
    /** Pinned MultiItemTechnological constants, independent of the implementation profile. */
    record ArmTier(int meta, int interval) { }
    static final List<ArmTier> ARMS = List.of(
        new ArmTier(12080, 512), new ArmTier(12081, 256), new ArmTier(12082, 128),
        new ArmTier(12083, 64), new ArmTier(12084, 32), new ArmTier(12085, 16),
        new ArmTier(12086, 8), new ArmTier(12087, 4), new ArmTier(12088, 2), new ArmTier(12089, 1));
    private B04RobotArmCoverWorldGameTests() { }

    @GameTest(template = TEMPLATE, timeoutTicks = 1200, batch = "b04_robot_arm")
    public static void b04robotarm_ulv_paid_install_natural_512(GameTestHelper h) { tier(h, ARMS.get(0)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 700, batch = "b04_robot_arm")
    public static void b04robotarm_lv_paid_install_natural_256(GameTestHelper h) { tier(h, ARMS.get(1)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 400, batch = "b04_robot_arm")
    public static void b04robotarm_mv_paid_install_natural_128(GameTestHelper h) { tier(h, ARMS.get(2)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 250, batch = "b04_robot_arm")
    public static void b04robotarm_hv_paid_install_natural_64(GameTestHelper h) { tier(h, ARMS.get(3)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_robot_arm")
    public static void b04robotarm_ev_paid_install_natural_32(GameTestHelper h) { tier(h, ARMS.get(4)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_iv_paid_install_natural_16(GameTestHelper h) { tier(h, ARMS.get(5)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_robot_arm")
    public static void b04robotarm_luv_paid_install_natural_8(GameTestHelper h) { tier(h, ARMS.get(6)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_robot_arm")
    public static void b04robotarm_zpm_paid_install_natural_4(GameTestHelper h) { tier(h, ARMS.get(7)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_robot_arm")
    public static void b04robotarm_uv_paid_install_natural_2(GameTestHelper h) { tier(h, ARMS.get(8)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_robot_arm")
    public static void b04robotarm_puv1_paid_install_natural_1(GameTestHelper h) { tier(h, ARMS.get(9)); }

    private static void tier(GameTestHelper helper, ArmTier tier) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, DRAWER); var chest = f.chest(f.origin.east());
        installArm(f.actor, owner, Direction.EAST, cover(tier.meta()), tier.meta());
        require(outward(owner, Direction.EAST) && selection(owner, Direction.EAST) == 0,
            "ordinary host defaults OUT with designated target raw0");
        ItemStack payload = payload(Items.STONE, 64, "robot-arm-tier-" + tier.meta());
        boolean[] seeded = {false}, moved = {false}; Probe[] p = new Probe[1];
        p[0] = new Probe(helper, tier.interval() + 1, tick -> {
            if (!seeded[0]) { seeded[0] = true; owner.drawer().setItem(1, payload.copy()); owner.drawer().setItem(2, payload.copyWithCount(1)); }
        }, tick -> {
            if (Math.floorMod(tick, tier.interval()) == 0) moved[0] = true;
            require(count(chest) == (moved[0] ? 64 : 0) && count(owner.drawer()) == (moved[0] ? 1 : 65),
                "exact global phase, one first pair and no fallback from full designated target " + tier.meta() + " tick=" + tick);
            if (moved[0]) require(ItemStack.matches(chest.getItem(0), payload), "native full components " + tier.meta());
        });
        helper.startSequence().thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            require(moved[0], "tier did not export on an ordinary tick");
            configure(f.actor, owner, Direction.EAST, -1, false); seeded[0] = false; moved[0] = false;
            p[0] = new Probe(helper, tier.interval() + 1, tick -> { }, tick -> {
                if (Math.floorMod(tick, tier.interval()) == 0) moved[0] = true;
                require(count(chest) == (moved[0] ? 0 : 64) && count(owner.drawer()) == (moved[0] ? 65 : 1),
                    "inward designated source raw0 uses same server phase " + tier.meta());
                if (moved[0]) require(ItemStack.matches(owner.drawer().getItem(0), payload), "inward components and unselected destination order");
            });
        }).thenWaitUntil(() -> p[0].await()).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_four_signed_selection_direction_combinations(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, DRAWER); var chest = f.chest(f.origin.east());
        installArm(f.actor, owner, Direction.EAST, cover(12089), 12089);
        int[] step = {0}; ItemStack selected = payload(Items.DIAMOND, 11, "raw slot three"), first = payload(Items.STONE, 7, "first sided source");
        Probe p = new Probe(helper, 4, tick -> {
            owner.drawer().clearContent(); chest.clearContent();
            boolean out = step[0] < 2, sourceSelected = step[0] % 2 == 0;
            configure(f.actor, owner, Direction.EAST, sourceSelected ? -4 : 3, out);
            Container from = out ? owner.drawer() : chest;
            from.setItem(0, first.copy()); from.setItem(3, selected.copy());
        }, tick -> {
            boolean out = step[0] < 2, sourceSelected = step[0] % 2 == 0;
            Container from = out ? owner.drawer() : chest, to = out ? chest : owner.drawer();
            require(ItemStack.matches(to.getItem(sourceSelected ? 0 : 3), sourceSelected ? selected : first),
                "signed selection chooses raw endpoint independently of direction combination=" + step[0]);
            require(count(to) == (sourceSelected ? 11 : 7) && count(from) + count(to) == 18,
                "one pair and exact conservation for all four combinations");
            require(ItemStack.matches(from.getItem(sourceSelected ? 0 : 3), sourceSelected ? first : selected), "unselected source remains");
            step[0]++;
        });
        helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_native_limits_full_target_and_invalid_raw_no_fallback(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, DRAWER); var chest = f.chest(f.origin.east());
        installArm(f.actor, owner, Direction.EAST, cover(12089), 12089);
        ItemStack tool = tool("screwdriver");
        tool.enchant(f.level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
            .getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING), 3);
        int[] step = {0};
        Probe p = new Probe(helper, 5, tick -> {
            owner.drawer().clearContent(); chest.clearContent();
            configure(f.actor, owner, Direction.EAST, step[0] == 4 ? 27 : 0, true);
            ItemStack input = step[0] == 0 ? payload(Items.ENDER_PEARL, 16, "sixteen") : step[0] == 1 ? tool.copy() : payload(Items.STONE, 64, "sixty-four");
            owner.drawer().setItem(0, input); owner.drawer().setItem(1, new ItemStack(Items.DIAMOND));
            if (step[0] == 2) chest.setItem(0, input.copyWithCount(63));
            if (step[0] == 3) chest.setItem(0, named(Items.STONE, 64, "different components"));
        }, tick -> {
            if (step[0] == 0) require(count(chest) == 16 && count(owner.drawer()) == 1, "native stack sixteen");
            if (step[0] == 1) require(ItemStack.matches(chest.getItem(0), tool) && count(owner.drawer()) == 1, "unstackable enchantment/tool components");
            if (step[0] == 2) require(chest.getItem(0).getCount() == 64 && owner.drawer().getItem(0).getCount() == 63 && chest.getItem(1).isEmpty(), "one remaining destination space cannot spill to another slot");
            if (step[0] == 3) require(count(owner.drawer()) == 65 && chest.getItem(1).isEmpty(), "different-component full target cannot extract");
            if (step[0] == 4) require(count(owner.drawer()) == 65 && count(chest) == 0, "raw27 outside single chest cannot fall back to raw0");
            step[0]++;
        });
        helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_drawer144_raw0_bypasses_membership_other_endpoint_stays_sided(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, DRAWER); var chest = f.chest(f.origin.below());
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("monkey_wrench")); use(f.actor, f.origin, Direction.NORTH);
        require(owner.drawer().isSidedAccess() && owner.drawer().getContainerSize() == 144, "actual sided Drawer144");
        installArm(f.actor, owner, Direction.DOWN, cover(12089), 12089);
        int[] step = {0}; ItemStack upper = payload(Items.DIAMOND, 3, "raw0"), lower = payload(Items.IRON_INGOT, 7, "raw72");
        Probe p = new Probe(helper, 2, tick -> {
            owner.drawer().clearContent(); chest.clearContent();
            configure(f.actor, owner, Direction.DOWN, step[0] == 0 ? -1 : 0, true);
            owner.drawer().setItem(0, upper.copy()); owner.drawer().setItem(72, lower.copy());
        }, tick -> {
            require(ItemStack.matches(chest.getItem(0), step[0] == 0 ? upper : lower), "selected raw0 versus unselected DOWN sided first raw72");
            require(ItemStack.matches(owner.drawer().getItem(step[0] == 0 ? 72 : 0), step[0] == 0 ? lower : upper), "other compartment untouched");
            require(count(owner.drawer()) + count(chest) == 10, "raw/sided conservation"); step[0]++;
        });
        helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_selected_any_face_filter_contrast_with_real_face(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, DRAWER); var adjacent = f.machine(f.origin.east(), DRAWER);
        installArm(f.actor, owner, Direction.EAST, cover(12089), 12089);
        f.actor.setPos(Vec3.atCenterOf(adjacent.getBlockPos()).add(0, 0, 1));
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gt6Items.ITEM_FILTER_COVER.get())); use(f.actor, adjacent.getBlockPos(), Direction.WEST);
        require(f.actor.getMainHandItem().isEmpty(), "real adjacent filter paid");
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND)); use(f.actor, adjacent.getBlockPos(), Direction.WEST);
        int[] step = {0}; ItemStack payload = payload(Items.STONE, 9, "blocked physical WEST; another face allows");
        Probe p = new Probe(helper, 3, tick -> {
            owner.drawer().clearContent(); adjacent.drawer().clearContent(); adjacent.drawer().setItem(0, payload.copy());
            if (step[0] == 2) {
                // Historical permission fixture: all six saved faces deny STONE, including
                // the normally non-installable front. This does not claim new front placement.
                var denied = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
                var filter = adjacent.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.WEST).orElseThrow();
                for (var side : org.gt6modern.core.attachment.AttachmentSide.values()) denied.install(side, filter);
                adjacent.attachments().loadPersistent(denied.savePersistent());
            }
            configure(f.actor, owner, Direction.EAST, step[0] == 0 ? 0 : -1, false);
        }, tick -> {
            require(count(owner.drawer()) == (step[0] == 1 ? 9 : 0) && count(adjacent.drawer()) == (step[0] == 1 ? 0 : 9),
                "only designated endpoint gets existential any-face permission; ordinary endpoint honors WEST filter");
            if (step[0] == 1) require(ItemStack.matches(owner.drawer().getItem(0), payload), "any-face keeps exact raw slot components");
            step[0]++;
        });
        helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_furnace_selected_raw_any_face_and_other_endpoint_order(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, DRAWER);
        f.set(f.origin.below(), Blocks.FURNACE.defaultBlockState()); var furnace = container(f.level, f.origin.below());
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("monkey_wrench")); use(f.actor, f.origin, Direction.NORTH);
        require(owner.drawer().isSidedAccess(), "real Drawer compartment setting");
        installArm(f.actor, owner, Direction.DOWN, cover(12089), 12089); int[] step = {0};
        Probe p = new Probe(helper, 2, tick -> {
            owner.drawer().clearContent(); furnace.clearContent();
            if (step[0] == 0) {
                configure(f.actor, owner, Direction.DOWN, 1, true);
                owner.drawer().setItem(0, payload(Items.DIAMOND, 7, "hidden upper compartment"));
                owner.drawer().setItem(72, payload(Items.COAL, 3, "raw furnace fuel1"));
            } else {
                configure(f.actor, owner, Direction.DOWN, -3, false);
                furnace.setItem(0, payload(Items.IRON_ORE, 7, "furnace input stays"));
                furnace.setItem(2, payload(Items.GOLD_INGOT, 5, "raw furnace output2"));
            }
        }, tick -> {
            if (step[0] == 0) require(ItemStack.matches(furnace.getItem(1), payload(Items.COAL, 3, "raw furnace fuel1"))
                && furnace.getItem(0).isEmpty() && owner.drawer().getItem(0).getCount() == 7 && owner.drawer().getItem(72).isEmpty(),
                "selected raw fuel1 may use another allowed face; unselected Drawer traverses only DOWN raw72");
            else require(ItemStack.matches(owner.drawer().getItem(72), payload(Items.GOLD_INGOT, 5, "raw furnace output2"))
                && owner.drawer().getItem(0).isEmpty() && furnace.getItem(2).isEmpty() && furnace.getItem(0).getCount() == 7,
                "selected raw output2 uses any-face extraction; ordinary destination still maps DOWN first slot to raw72");
            step[0]++;
        });
        helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_queue_raw_last_is_not_public_view_one(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, "gt6modern:machine/storage_item/8201"); var chest = f.chest(f.origin.above());
        require(owner.hopper().getContainerSize() == 4 && owner.itemHandler(Direction.UP).getSlots() == 2, "real raw4/public2 queue");
        f.set(f.origin.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        installArm(f.actor, owner, Direction.UP, cover(12089), 12089); int[] step = {0};
        Probe p = new Probe(helper, 3, tick -> {
            owner.hopper().clearContent(); chest.clearContent();
            for (int slot = 0; slot < 4; slot++) owner.hopper().setItem(slot, payload(Items.DIAMOND, 1, "queue-raw-" + slot));
            configure(f.actor, owner, Direction.UP, step[0] == 0 ? -2 : step[0] == 1 ? -4 : 0, true);
        }, tick -> {
            if (step[0] == 0) require(count(chest) == 0 && count(owner.hopper()) == 4, "raw1 must not alias public1/rawlast or bypass queue extraction rule");
            else require(ItemStack.matches(chest.getItem(0), payload(Items.DIAMOND, 1, "queue-raw-3")) && count(owner.hopper()) == 3,
                "selected rawlast and unselected public1 each select actual last before native FIFO compaction");
            step[0]++;
        });
        helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_robot_arm")
    public static void b04robotarm_bookshelf_raw_slot_book_only_manual_controls_stay(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, "gt6modern:machine/storage_item/7000226"); var chest = f.chest(f.origin.east());
        installArm(f.actor, owner, Direction.EAST, cover(12089), 12089);
        configure(f.actor, owner, Direction.EAST, 5, false); ItemStack book = payload(Items.BOOK, 1, "actual shelf slot5");
        int[] step = {0};
        Probe[] p = new Probe[1]; p[0] = new Probe(helper, 2, tick -> {
            chest.clearContent(); chest.setItem(0, step[0] == 0 ? new ItemStack(Items.STONE) : book.copy());
        }, tick -> {
            if (step[0] == 0) require(owner.bookshelf().stackInSlot(5).isEmpty() && count(chest) == 1, "designated shelf slot must still reject non-book");
            else require(ItemStack.matches(owner.bookshelf().stackInSlot(5), book) && owner.bookshelf().stackInSlot(0).isEmpty() && count(chest) == 0, "raw5 is not first book slot");
            step[0]++;
        });
        helper.startSequence().thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            configure(f.actor, owner, Direction.EAST, -6, true);
            p[0] = new Probe(helper, 1, tick -> { }, tick -> require(ItemStack.matches(chest.getItem(0), book) && owner.bookshelf().stackInSlot(5).isEmpty(), "raw source5 exports one full-component book"));
        }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            chest.clearContent(); var manual = new ItemStack(Items.COBBLESTONE);
            require(owner.bookshelf().click(5, false, manual, f.actor.getInventory()) && manual.isEmpty(), "manual control fixture uses shelf's ordinary paid slot click");
            p[0] = new Probe(helper, 3, tick -> { }, tick -> require(owner.bookshelf().stackInSlot(5).is(Items.COBBLESTONE) && count(chest) == 0, "designated source may not automate manual-only shelf control"));
        }).thenWaitUntil(() -> p[0].await()).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_robot_arm")
    public static void b04robotarm_mass_virtual_input0_output1_whole_count_components(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, MASS); var chest = f.chest(f.origin.east());
        installArm(f.actor, owner, Direction.EAST, cover(12089), 12089);
        ItemStack payload = payload(Items.DIAMOND, 130, "mass whole count");
        require(owner.itemHandler(Direction.UP).insertItem(0, payload.copy(), false).isEmpty(), "mass input fixture retains 130 whole items");
        int[] step = {0}; Probe[] p = new Probe[1];
        p[0] = new Probe(helper, 4, tick -> configure(f.actor, owner, Direction.EAST, step[0] == 0 ? -1 : -2, true), tick -> {
            int moved = step[0] == 0 ? 0 : Math.min(130, step[0] * 64);
            require(owner.massStorage().wholeCount() == 130 - moved && count(chest) == moved, "virtual0 is input-only; virtual1 exports whole count in 64-bound pairs");
            for (int slot = 0; slot < chest.getContainerSize(); slot++) if (!chest.getItem(slot).isEmpty()) require(ItemStack.isSameItemSameComponents(chest.getItem(slot), payload), "mass virtual output exact components");
            step[0]++;
        });
        helper.startSequence().thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
            step[0] = 0;
            p[0] = new Probe(helper, 2, tick -> configure(f.actor, owner, Direction.EAST, step[0] == 0 ? 1 : 0, false), tick -> {
                int moved = step[0] == 0 ? 0 : 64;
                require(owner.massStorage().wholeCount() == moved && count(chest) == 130 - moved,
                    "designated output1 rejects insertion; raw input0 accepts one source pair"); step[0]++;
            });
        }).thenWaitUntil(() -> p[0].await()).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_cover1025_stop_resume_global_boundary_no_catch_up(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, DRAWER); var chest = f.chest(f.origin.east());
        installArm(f.actor, owner, Direction.EAST, cover(12086), 12086); configure(f.actor, owner, Direction.EAST, -1, true);
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025)); use(f.actor, f.origin, Direction.UP);
        require(f.actor.getMainHandItem().isEmpty(), "real cover-controller payment");
        int[] step = {0}, moved = {0};
        Probe p = new Probe(helper, 32, tick -> {
            if (step[0] == 0) owner.drawer().setItem(0, payload(Items.STONE, 64, "stop clock"));
            if (step[0] == 8) f.set(f.origin.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            if (step[0] == 16) { owner.drawer().setItem(0, payload(Items.STONE, 64, "stop clock second")); f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); use(f.actor, f.origin, Direction.UP); }
            if (step[0] == 24) f.set(f.origin.above(), Blocks.AIR.defaultBlockState());
        }, tick -> {
            boolean active = step[0] >= 8 && step[0] < 16 || step[0] >= 24;
            if (active && Math.floorMod(tick, 8) == 0) moved[0] = step[0] < 16 ? 64 : 128;
            require(owner.attachments().hostState().stopped() != active, "ordinary pre-tick sees current redstone/inversion");
            require(count(chest) == moved[0] && count(owner.drawer()) == (step[0] < 16 ? 64 : 128) - moved[0], "only current global boundary may move, with no stopped-time catch-up");
            step[0]++;
        });
        helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 550, batch = "b04_robot_arm")
    public static void b04robotarm_catalog_brass_pipe_disabled_input_and_physical_received_from(GameTestHelper helper) {
        Fixture f = new Fixture(helper); Probe[] p = new Probe[1]; var sequence = helper.startSequence();
        for (String id : List.of("gt6modern:transport/item_pipe/25003", "brass")) {
            sequence.thenExecute(() -> {
                resetPipe(f, id); var owner = f.level.getBlockEntity(f.origin); var source = container(f.level, f.origin.west());
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); use(f.actor, f.origin, Direction.WEST); use(f.actor, f.origin, Direction.WEST);
                require((pipeData(f, owner).getInt("disabled_inputs") & (1 << Direction.WEST.ordinal())) != 0, "actual input mask disabled");
                installArm(f.actor, owner, Direction.WEST, cover(12089), 12089);
                require(!outward(owner, Direction.WEST) && selection(owner, Direction.WEST) == -1, "both pipe families default inward source raw0");
                boolean[] seeded = {false};
                p[0] = new Probe(helper, 3, tick -> { if (!seeded[0]) { seeded[0] = true; source.setItem(0, payload(Items.DIAMOND, 7, "pipe-origin-" + id)); } },
                    tick -> require(count(source) == 7 && pipeCount(owner) == 0, "unselected destination keeps physical WEST input mask"));
            }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
                var owner = f.level.getBlockEntity(f.origin);
                paidTool(f.actor, owner, Direction.WEST, "crowbar", 10000, false);
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); use(f.actor, f.origin, Direction.WEST); use(f.actor, f.origin, Direction.WEST);
                require(pipeData(f, owner).getInt("disabled_inputs") == 0 && pipeData(f, owner).getInt("disabled_outputs") == 0, "actual mask reopened");
                installArm(f.actor, owner, Direction.WEST, B04ConveyorCoverLifecycleGameTests.takeCover(f.actor, 12089), 12089);
                p[0] = new Probe(helper, 3, tick -> { }, tick -> require(count(container(f.level, f.origin.west())) == 0 && pipeCount(owner) == 7
                    && pipeData(f, owner).getString("received_from").equals("west"), "natural import retains physical origin and full quantity"));
            }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> {
                var owner = f.level.getBlockEntity(f.origin); paidTool(f.actor, owner, Direction.WEST, "crowbar", 10000, false);
                p[0] = new Probe(helper, 45, tick -> { }, tick -> require(count(container(f.level, f.origin.west())) == 0 && pipeCount(owner) == 7
                    && pipeData(f, owner).getString("received_from").equals("west"), "routing must not return to receivedFrom even after Arm removed"));
            }).thenWaitUntil(() -> p[0].await()).thenExecute(() -> f.chest(f.origin.east()))
              .thenWaitUntil(() -> require(count(container(f.level, f.origin.east())) == 7, "awaiting original pipe's separate output"))
              .thenExecute(() -> require(pipeCount(f.level.getBlockEntity(f.origin)) == 0 && count(container(f.level, f.origin.west())) == 0, "pipe final conservation"));
        }
        sequence.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 150, batch = "b04_robot_arm")
    public static void b04robotarm_all126_catalog_pipe_identities_qualify(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            int checked = 0;
            for (var definition : CompleteTransportCatalog.loadDefault().entries(TransportKind.ITEM_PIPE)) if (definition.kind() == TransportKind.ITEM_PIPE) {
                f.level.removeBlockEntity(f.origin); f.set(f.origin, Blocks.AIR.defaultBlockState()); f.set(f.origin, state(definition.id().toString()));
                var owner = f.level.getBlockEntity(f.origin);
                require(owner instanceof CatalogTransportBlockEntity pipe && pipe.definition().id().equals(definition.id()) && RobotArmCoverHosts.supports(owner), "exact catalog item-pipe eligibility " + definition.id());
                installArm(f.actor, owner, Direction.WEST, cover(12089), 12089);
                require(selection(owner, Direction.WEST) == -1 && !outward(owner, Direction.WEST), "every registered item pipe uses source0 IN"); checked++;
            }
            require(checked == 126, "literal pinned item-pipe family cardinality");
        }
        helper.succeed();
    }

    static int selection(BlockEntity owner, Direction side) {
        var installed = ((SideAttachmentHost) owner).attachments().attachment(AttachmentDirections.attachmentSide(side)).orElseThrow();
        return ((CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(installed.id())).slot(installed);
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "b04_robot_arm")
    public static void b04robotarm_bookshelf_last_button_pulse_is_independent_of_unrelated_conveyor(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owners = new MachineBlockEntity[2]; var targets = new Container[2];
        boolean[] seeded = new boolean[2]; boolean[] completed = new boolean[2];
        for (int i = 0; i < 2; i++) {
            var pos = f.origin.offset(0, 0, i * 6); var owner = f.machine(pos, "gt6modern:machine/storage_item/7000226");
            owners[i] = owner; targets[i] = f.chest(pos.east());
            installArm(f.actor, owner, Direction.EAST, cover(12089), 12089); configure(f.actor, owner, Direction.EAST, -6, true);
            f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1025)); use(f.actor, pos, Direction.WEST);
            require(f.actor.getMainHandItem().isEmpty(), "paid controller on real dust feedback face");
            f.set(pos.west().below(), Blocks.STONE.defaultBlockState()); f.set(pos.west(), Blocks.REDSTONE_WIRE.defaultBlockState());
            if (i == 1) {
                f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(12040)); use(f.actor, pos, Direction.DOWN);
                require(f.actor.getMainHandItem().isEmpty() && ConveyorCoverHosts.hasConveyor(owner), "comparison owns actual unrelated Conveyor");
                paidTool(f.actor, owner, Direction.DOWN, "screwdriver", 1000, false); // IN from empty air, cannot consume the book.
            }
            var button = new ItemStack(Items.STONE_BUTTON);
            require(owner.bookshelf().click(6, false, button, f.actor.getInventory()) && button.isEmpty(), "manual button insertion");
            require(owner.bookshelf().click(6, false, ItemStack.EMPTY, f.actor.getInventory()) && owner.bookshelf().redstoneDelay() == 120, "real button starts its source pulse");
        }
        Probe p = new Probe(helper, 123, tick -> {
            for (int i = 0; i < 2; i++) if (owners[i].bookshelf().redstoneDelay() == 1 && !seeded[i]) {
                require(f.level.getSignal(owners[i].getBlockPos().west(), Direction.WEST) > 0, "real dust still feeds the last pulse back to controller");
                var book = payload(Items.BOOK, 1, "last-pulse-" + i);
                require(owners[i].bookshelf().itemHandler(Direction.UP).insertItem(5, book, false).isEmpty(), "seed only before final natural due tick");
                seeded[i] = true;
            }
        }, tick -> {
            for (int i = 0; i < 2; i++) if (seeded[i]) {
                require(count(targets[i]) == 1 && owners[i].bookshelf().stackInSlot(5).isEmpty(), "final due pulse must transfer with or without unrelated Conveyor");
                require(ItemStack.matches(targets[i].getItem(0), payload(Items.BOOK, 1, "last-pulse-" + i)), "last pulse preserves full components");
                require(owners[i].bookshelf().redstoneDelay() == 0, "countdown expires only after cover pre-tick"); completed[i] = true;
            }
        });
        helper.startSequence().thenWaitUntil(p::await).thenExecute(() -> require(completed[0] && completed[1], "both real countdown1 cases observed")).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 140, batch = "b04_robot_arm")
    public static void b04robotarm_battery_raw_one_family_single_item_and_no_energy_fee(GameTestHelper helper) {
        Fixture f = new Fixture(helper); f.set(f.origin, state("gt6modern:machine/battery_box/10080939"));
        var box = (org.gt6modern.neoforge.machine.BatteryBoxBlockEntity) f.level.getBlockEntity(f.origin); var chest = f.chest(f.origin.west());
        installArm(f.actor, box, Direction.WEST, cover(12089), 12089); configure(f.actor, box, Direction.WEST, 1, false);
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, cover(1005)); use(f.actor, f.origin, Direction.NORTH);
        require(f.actor.getMainHandItem().isEmpty(), "paid machine stop leaves covers independent");
        var catalog = org.gt6modern.core.machine.MachineCatalog.loadDefault();
        var cell = item(catalog.getByLegacyId(14010).getFirst().id().toString());
        var wrong = item(catalog.getByLegacyId(14500).getFirst().id().toString());
        cell.set(org.gt6modern.neoforge.registration.Gt6DataComponents.BATTERY_ENERGY.get(), new org.gt6modern.neoforge.machine.BatteryItemEnergy(1234, 32000));
        cell.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Robot Arm battery identity"));
        long neutralBuffer = box.inputPerPacket() * 40L * box.itemHandler(Direction.UP).getSlots() * 3;
        var saved = box.saveWithoutMetadata(f.level.registryAccess()); saved.getCompound("gt6modern_battery_box").putLong("energy", neutralBuffer); box.loadWithComponents(saved, f.level.registryAccess());
        boolean[] seeded = {false}; Probe p = new Probe(helper, 3, tick -> {
            if (!seeded[0]) { seeded[0] = true; chest.setItem(0, new ItemStack(Items.STONE)); chest.setItem(1, wrong.copy()); chest.setItem(2, cell.copy()); chest.setItem(3, cell.copy()); }
        }, tick -> {
            var cap = box.itemHandler(Direction.UP);
            require(ItemStack.matches(cap.getStackInSlot(1), cell) && cap.getStackInSlot(0).isEmpty() && count(cap) == 1, "raw target1 accepts exactly one matching cell and never redirects to slot0");
            require(count(chest) == 3 && chest.getItem(0).is(Items.STONE) && ItemStack.matches(chest.getItem(1), wrong), "nonbattery and wrong family rejected, full selected slot retains next cell");
            require(box.energyStored() == neutralBuffer && !box.attachments().hostState().stopped(), "Arm charges no EU and machine1005 is not cover1025");
        }); helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_robot_arm")
    public static void b04robotarm_real_double_chest_raw27_and_shared_physical_owners(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var owner = f.machine(f.origin, DRAWER); var first = f.origin.east();
        var right = Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.SOUTH)
            .setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.RIGHT);
        var second = first.relative(net.minecraft.world.level.block.ChestBlock.getConnectedDirection(right));
        require(!second.equals(f.origin), "double chest fixture cannot overlap host");
        f.set(first, right); f.set(second, right.setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.LEFT));
        var firstOwner = f.level.getBlockEntity(first); var secondOwner = f.level.getBlockEntity(second);
        var a = RobotArmCoverHosts.adjacent(f.level, first, Direction.WEST, true, false);
        var b = RobotArmCoverHosts.adjacent(f.level, second, Direction.EAST, true, true);
        require(a != null && b != null && a.handler().getSlots() == 54 && b.handler().getSlots() == 54
            && a.owners().equals(java.util.Set.of(firstOwner, secondOwner)) && b.owners().equals(a.owners()), "actual joined chests prove both physical owners");
        require(!RobotArmCoverHosts.disjoint(a, b), "two resolved views of the same actual double chest cannot transfer to themselves");
        installArm(f.actor, owner, Direction.EAST, cover(12089), 12089); configure(f.actor, owner, Direction.EAST, 27, true);
        var stack = payload(Items.DIAMOND, 11, "raw27 crosses physical chest half"); boolean[] seeded = {false};
        Probe p = new Probe(helper, 2, tick -> { if (!seeded[0]) { seeded[0] = true; owner.drawer().setItem(0, stack.copy()); } }, tick -> {
            require(count(container(f.level, first)) == 0 && ItemStack.matches(container(f.level, second).getItem(0), stack)
                && count(owner.drawer()) == 0, "actual raw27 is second physical chest slot0, never first half slot0");
        }); helper.startSequence().thenWaitUntil(p::await).thenSucceed();
    }

    static void installArm(ServerPlayer actor, BlockEntity owner, Direction side, ItemStack supplied, int meta) {
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0, 0, 1.5)); actor.setShiftKeyDown(false);
        int before = supplied.getCount(); actor.setItemInHand(InteractionHand.MAIN_HAND, supplied); use(actor, owner.getBlockPos(), side); actor.closeContainer();
        require(actor.getMainHandItem().getCount() == before - 1, "real paid Robot Arm placement " + meta);
        require(((SideAttachmentHost) owner).attachments().attachment(AttachmentDirections.attachmentSide(side)).orElseThrow().id()
            .equals(AttachmentId.gt6Modern("cover_robot_arm_" + meta)), "exact Robot Arm identity " + meta);
    }
    static void configure(ServerPlayer actor, BlockEntity owner, Direction side, int selection, boolean outward) {
        if (outward(owner, side) != outward) paidTool(actor, owner, side, "monkey_wrench", 1000, false);
        while (selection(owner, side) != selection) {
            int before = selection(owner, side);
            paidTool(actor, owner, side, "screwdriver", 200, before > selection);
            require(selection(owner, side) != before, "requested legal raw selection must change with actual screwdriver");
        }
        require(outward(owner, side) == outward, "monkey wrench direction is independent of signed selection");
    }
    static void paidTool(ServerPlayer actor, BlockEntity owner, Direction side, String tool, long work, boolean sneak) {
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0, 0, 1.5)); actor.setShiftKeyDown(sneak);
        actor.setItemInHand(InteractionHand.MAIN_HAND, tool(toolForm(tool))); var before = actor.getMainHandItem().copy();
        use(actor, owner.getBlockPos(), side); assertWork(before, actor.getMainHandItem(), toolAction(tool), work); actor.setShiftKeyDown(false); actor.closeContainer();
    }
    static String toolForm(String role) { return role.equals("magnifyingglass") ? "magnifying_glass" : role.equals("monkeywrench") ? "monkey_wrench" : role; }
    static String toolAction(String role) { return role.equals("monkey_wrench") ? "monkeywrench" : role.equals("magnifying_glass") ? "magnifyingglass" : role; }
    static ItemStack payload(net.minecraft.world.item.Item item, int count, String name) {
        var stack = named(item, count, name); var tag = new CompoundTag(); tag.putString("robot_arm_payload", name);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag)); return stack;
    }
    private static int pipeCount(BlockEntity owner) { return count(ConveyorCoverHosts.destination(owner, Direction.UP)); }
    private static CompoundTag pipeData(Fixture f, BlockEntity owner) {
        return owner.saveWithoutMetadata(f.level.registryAccess()).getCompound(owner instanceof CatalogTransportBlockEntity ? "gt6modern_catalog_item_pipe" : "gt6modern_item_pipe");
    }
    private static void resetPipe(Fixture f, String id) {
        for (Direction side : Direction.values()) { f.level.removeBlockEntity(f.origin.relative(side)); f.set(f.origin.relative(side), Blocks.STONE.defaultBlockState()); }
        f.level.removeBlockEntity(f.origin); f.set(f.origin, Blocks.AIR.defaultBlockState());
        f.set(f.origin, id.equals("brass") ? Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState() : state(id)); f.chest(f.origin.west());
        f.actor.getInventory().clearContent(); f.actor.setPos(Vec3.atCenterOf(f.origin).add(0, 0, 1.5));
    }
}
