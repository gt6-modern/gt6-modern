// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.covers.ShutterCoverBehavior;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MaterialDrawerMassVariant;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.client.MassStorageDisplayFormat;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/** L140/L141 world consumers. In-process server players are not independent TCP clients. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04DrawerMassGameTests {
    static final String TEMPLATE = B04ChestLockerGameTests.TEMPLATE;
    static final BlockPos REL = new BlockPos(3, 3, 3);
    static final String LEAD_DRAWER = "gt6modern:machine/storage_item/4000185", LEAD_STANDARD = "gt6modern:machine/storage_item/6000186";
    static final List<String> MATERIALS = List.of("lead", "aluminium", "bronze", "tungsten", "lumium", "infinity");
    private B04DrawerMassGameTests() { }
    static void passed(Class<?> owner, String method) { com.mojang.logging.LogUtils.getLogger().info("B04_DRAWER_MASS_CASE_PASSED class={} method={}", owner.getName(), method); }
    static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
    static List<MaterialDrawerMassVariant> variants() { return MaterialDrawerMassVariant.all().stream().sorted(Comparator.comparingInt(v -> v.entry().legacyId())).toList(); }
    static List<MachineCatalogEntry> entries(boolean drawer) { return variants().stream().filter(v -> v.drawer() == drawer).map(MaterialDrawerMassVariant::entry).toList(); }
    static MachineCatalogEntry entry(boolean drawer, String material) { return entries(drawer).stream().filter(e -> e.materialId().equals("gt6modern:" + material)).findFirst().orElseThrow(); }
    static List<MachineCatalogEntry> representatives() {
        var entries = new ArrayList<MachineCatalogEntry>(); for (boolean drawer : new boolean[] {true, false}) for (String material : MATERIALS) entries.add(entry(drawer, material)); return List.copyOf(entries);
    }
    static boolean drawer(MachineCatalogEntry entry) { return entry.sourceLine() == 140; }
    static MachineBlockEntity place(ServerLevel level, BlockPos pos, MachineCatalogEntry entry, Direction facing) {
        var state = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get().defaultBlockState();
        state = drawer(entry) ? state.setValue(CatalogDrawerBlock.FACING, facing) : state.setValue(HorizontalDirectionalBlock.FACING, facing);
        level.setBlockAndUpdate(pos, state); require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "missing host " + entry.id()); return (MachineBlockEntity) level.getBlockEntity(pos);
    }
    static ItemStack item(String id) { return B04ChestLockerGameTests.item(id); }
    static ItemStack named(net.minecraft.world.item.Item item, int count, String label) { return B04ChestLockerGameTests.named(item, count, label); }
    static ServerPlayer player(ServerLevel level, BlockPos pos) { return B04ChestLockerGameTests.player(level, pos); }
    static void close(ServerPlayer actor) { B04ChestLockerGameTests.close(actor); }
    static ItemStack tool(String role) { return B04ChestLockerGameTests.tool(role); }
    static InteractionResult click(ServerPlayer actor, BlockPos pos, Direction face) { return B04ChestLockerGameTests.click(actor, pos, face); }
    static void assertWork(ItemStack before, ItemStack after, String action, long work) { B04ChestLockerGameTests.assertWork(before, after, action, work); }
    static void clear(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host) {
            if (host.drawer() != null) host.drawer().takeContentsForRemoval();
            if (host.massStorage() != null) host.massStorage().discardForExplosion();
            for (AttachmentSide side : AttachmentSide.values()) host.attachments().remove(side);
        } else if (level.getBlockEntity(pos) instanceof Container container) container.clearContent();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).forEach(ItemEntity::discard);
    }
    static void cleanupWhenFinished(GameTestHelper helper, Runnable cleanup) {
        var cleaned = new java.util.concurrent.atomic.AtomicBoolean(); Runnable once = () -> { if (cleaned.compareAndSet(false, true)) cleanup.run(); };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { once.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { once.run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { once.run(); }
        });
    }
    static SideAttachment filter(String item) {
        return Gt6Attachments.ITEM_FILTER.interact(AttachmentSide.WEST, Gt6Attachments.ITEM_FILTER.defaultAttachment(), AttachmentInteraction.configure(NamespacedId.parse(item), 0, 0, false)).attachment();
    }
    static SideAttachment closedShutter() { return Gt6Attachments.SHUTTER.defaultAttachment().withState(AttachmentFields.of(ShutterCoverBehavior.MODE_FIELD, "inverted")); }
    static int count(ServerLevel level, BlockPos pos) {
        var cap = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP); require(cap != null, "missing native count capability " + pos);
        int total = 0; for (int slot = 0; slot < cap.getSlots(); slot++) total += cap.getStackInSlot(slot).getCount(); return total;
    }
    static ItemStack form(String form, int count) { return MaterialFormStacks.create(MaterialId.gt6Modern("copper"), form, count); }

    @GameTest(template = TEMPLATE, timeoutTicks = 220, batch = "b04_drawer_mass")
    public static void b04DrawerMassAll120PhysicalAndStackContracts(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            require(variants().size() == 120 && entries(true).size() == 60 && entries(false).size() == 60, "full finite source family");
            for (var variant : variants()) {
                var entry = variant.entry(); var host = place(level, pos, entry, Direction.NORTH); var state = host.getBlockState(); String id = entry.id().toString();
                require(state.getSoundType() == SoundType.METAL && state.getLightEmission(level, pos) == 0, "source sound/world light " + id);
                require(Math.abs(state.getDestroySpeed(level, pos) - Float.parseFloat(entry.hardness())) < .0001F, "source hardness " + id);
                require(Math.abs(state.getBlock().getExplosionResistance() - Float.parseFloat(entry.resistance())) < .0001F, "source resistance " + id);
                require(state.getShape(level, pos).bounds().equals(new AABB(0, 0, 0, 1, 1, 1)) && state.getCollisionShape(level, pos).bounds().equals(new AABB(0, 0, 0, 1, 1, 1)), "source full cube " + id);
                require(item(id).getMaxStackSize() == (id.equals(LEAD_DRAWER) || id.equals(LEAD_STANDARD) ? 64 : 16), "published64/new16 " + id);
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); require(!state.canHarvestBlock(level, pos, actor), "bare hand source shell " + id);
                actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE)); require(!state.canHarvestBlock(level, pos, actor), "pickaxe replaced source wrench " + id);
                var wrench = tool("wrench"); var old = ToolItemStateAdapter.read(wrench).orElseThrow();
                ToolItemStateAdapter.write(wrench, new org.gt6modern.core.machine.tool.ToolItemState(1, variant.materialId(), old.secondaryMaterialId(), 1_000_000, 0, 0, 0, 0, "default"));
                actor.setItemInHand(InteractionHand.MAIN_HAND, wrench); require(state.canHarvestBlock(level, pos, actor), "same-quality source wrench cannot harvest " + id);
                var weak = tool("wrench"); ToolItemStateAdapter.write(weak, new org.gt6modern.core.machine.tool.ToolItemState(1, MaterialId.gt6Modern("lead"), old.secondaryMaterialId(), 1_000_000, 0, 0, 0, 0, "default"));
                actor.setItemInHand(InteractionHand.MAIN_HAND, weak);
                boolean qualified = RuleMaterialProfiles.require(MaterialId.gt6Modern("lead")).toolQuality() >= Math.clamp(RuleMaterialProfiles.require(variant.materialId()).toolQuality(), 0, 15);
                require(state.canHarvestBlock(level, pos, actor) == qualified, "source clamp material harvest-quality " + id);
                for (Direction side : Direction.values()) {
                    require(state.getFlammability(level, pos, side) == 0 && state.getFireSpreadSpeed(level, pos, side) == 0, "source metal burns " + id);
                    var cap = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
                    require(cap != null && cap.getSlots() == (variant.drawer() ? 144 : 2), "world side slots " + side + " " + id);
                    var offered = named(Items.DIAMOND, 3, id); require(cap.insertItem(0, offered.copy(), false).isEmpty(), "native side rejects contents " + id);
                    require(ItemStack.matches(offered, cap.extractItem(variant.drawer() ? 0 : 1, 64, false)), "native side component conservation " + id);
                }
                if (variant.drawer()) {
                    require(state.getBlock().defaultBlockState().getValue(CatalogDrawerBlock.FACING) == Direction.UP, "source Drawer default UP " + id);
                    var cap = host.itemHandler(null); var limited = new ItemStack(Items.DIAMOND, 5); limited.set(DataComponents.MAX_STACK_SIZE, 2);
                    require(cap.insertItem(143, limited, false).getCount() == 3 && host.drawer().getItem(143).getCount() == 2, "Drawer native component limit " + id);
                } else require(host.massStorage().capacity() == 1_000_000 && state.getValue(HorizontalDirectionalBlock.FACING).getAxis().isHorizontal(), "Standard capacity/horizontal " + id);
                actor.getInventory().clearContent(); actor.setItemInHand(InteractionHand.MAIN_HAND, wrench);
                require(actor.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), "actual source-wrench harvest " + id);
                require(ToolItemStateAdapter.read(actor.getMainHandItem()).orElseThrow().damage() == (long) Math.ceil(50.0 * state.getDestroySpeed(level, pos)), "source-wrench hardness payment " + id);
                require(actor.getInventory().countItem(item(id).getItem()) == 1, "source-wrench shell collection " + id);
                clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); }
        passed(B04DrawerMassGameTests.class, "b04DrawerMassAll120PhysicalAndStackContracts");
        helper.succeed();
    }

    /** Source FACING_ROTATIONS, independent of the production layout helper. */
    private static final int[][] ROTATIONS = {{0,1,2,3,4,5}, {0,1,2,3,4,5}, {0,1,3,5,4,2}, {0,1,5,3,2,4}, {0,1,2,4,3,5}, {0,1,4,2,5,3}};
    private static int mapped(int r, int slot) { return switch (r) { case 0 -> slot + 72; case 1 -> slot; case 2 -> slot < 36 ? slot : slot + 36; case 4 -> slot < 36 ? slot + 36 : slot + 72; default -> slot; }; }
    static Vec3 hit(Direction front, double x, double y) {
        return switch (front) {
            case DOWN -> new Vec3(x, 0, 1-y); case UP -> new Vec3(x, 1, y);
            case NORTH -> new Vec3(1-x, 1-y, 0); case SOUTH -> new Vec3(x, 1-y, 1);
            case WEST -> new Vec3(0, 1-y, x); case EAST -> new Vec3(1, 1-y, 1-x);
        };
    }
    static void openQuadrant(ServerPlayer actor, BlockPos pos, Direction front, double x, double y) {
        actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        actor.gameMode.useItemOn(actor, actor.level(), actor.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atLowerCornerOf(pos).add(hit(front, x, y)), front, pos, false));
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "b04_drawer_mass")
    public static void b04DrawerMassDrawerSixFacingMenusAndSides(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (String material : MATERIALS) {
                var host = place(level, pos, entry(true, material), Direction.NORTH);
                var cached = new java.util.EnumMap<Direction, net.neoforged.neoforge.items.IItemHandler>(Direction.class);
                for (Direction side : Direction.values()) cached.put(side, level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side));
                for (Direction front : Direction.values()) {
                    actor.setItemInHand(InteractionHand.MAIN_HAND, tool("wrench")); var before = actor.getMainHandItem().copy(); click(actor, pos, front);
                    require(host.facing() == front, "Drawer six-facing wrench " + material + front); assertWork(before, actor.getMainHandItem(), "wrench", 10000);
                    for (int slot = 0; slot < 144; slot++) host.drawer().setItem(slot, named(Items.DIAMOND, 1, "slot-" + slot));
                    host.drawer().setSidedAccess(true);
                    for (Direction side : Direction.values()) {
                        int r = ROTATIONS[front.ordinal()][side.ordinal()], size = r == 3 || r == 5 ? 144 : 72; var cap = cached.get(side);
                        require(cap != null && cap.getSlots() == size, "cached side size " + material + front + side);
                        for (int local = 0; local < size; local++) require(ItemStack.matches(cap.getStackInSlot(local), host.drawer().getItem(mapped(r, local))), "cached side membership " + material + front + side + local);
                    }
                    actor.setItemInHand(InteractionHand.MAIN_HAND, tool("monkey_wrench")); before = actor.getMainHandItem().copy(); click(actor, pos, front);
                    assertWork(before, actor.getMainHandItem(), "monkeywrench", 10000); require(!host.drawer().isSidedAccess(), "monkeywrench mode");
                    for (var cap : cached.values()) require(cap.getSlots() == 144, "anywhere access did not update old handler");
                    for (double y : new double[] {.25, .5, .75}) for (double x : new double[] {.25, .5, .75}) {
                        int q = (x > .5 ? 1 : 0) | (y > .5 ? 2 : 0); openQuadrant(actor, pos, front, x, y);
                        require(actor.containerMenu instanceof ChestMenu, "front quadrant menu " + front + " " + x + "," + y);
                        var menu = (ChestMenu) actor.containerMenu; require(menu.getRowCount() == 4 && menu.slots.size() == 72, "Drawer36+player36 menu");
                        require(ItemStack.matches(menu.getSlot(0).getItem(), host.drawer().getItem(q * 36)) && ItemStack.matches(menu.getSlot(35).getItem(), host.drawer().getItem(q * 36 + 35)), "front quadrant mapping/boundary " + front + " " + x + "," + y);
                        if (x != .5 && y != .5) {
                            var expected = host.drawer().getItem(q * 36).copy(); require(ItemStack.matches(expected, menu.quickMoveStack(actor, 0)), "shift-click exact compartment");
                            require(host.drawer().getItem(q * 36).isEmpty(), "shift-click did not clear owning slot");
                            for (int other = 0; other < 4; other++) if (other != q) require(!host.drawer().getItem(other * 36).isEmpty(), "shift-click crossed compartment");
                            host.drawer().setItem(q * 36, expected); actor.getInventory().clearContent();
                        }
                        actor.closeContainer();
                    }
                    for (Direction side : Direction.values()) if (side != front) { click(actor, pos, side); require(actor.containerMenu == actor.inventoryMenu, "nonfront opened Drawer " + front + side); }
                }
                clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); }
        passed(B04DrawerMassGameTests.class, "b04DrawerMassDrawerSixFacingMenusAndSides");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_drawer_mass")
    public static void b04DrawerMassDrawerCoversRotationAndPaidRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (String material : MATERIALS) {
                var host = place(level, pos, entry(true, material), Direction.NORTH); actor.getInventory().clearContent();
                var kept = named(Items.DIAMOND, 7, material); host.drawer().setItem(143, kept.copy());
                for (Direction side : Direction.values()) {
                    actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gt6Items.SHUTTER_COVER.get())); click(actor, pos, side); actor.closeContainer();
                    require(host.attachments().attachment(AttachmentDirections.attachmentSide(side)).isPresent() == (side != Direction.NORTH), "Drawer front-only cover restriction " + material + side);
                    require(actor.getMainHandItem().isEmpty() == (side != Direction.NORTH), "cover payment " + material + side);
                }
                for (Direction front : new Direction[] {Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST, Direction.SOUTH}) {
                    actor.setItemInHand(InteractionHand.MAIN_HAND, tool("wrench")); var before = actor.getMainHandItem().copy(); click(actor, pos, front);
                    assertWork(before, actor.getMainHandItem(), "wrench", 10000);
                    require(host.facing() == front && host.attachments().attachment(AttachmentDirections.attachmentSide(front)).isEmpty(), "rotation failed paid new-front removal");
                    require(ItemStack.matches(kept, host.drawer().getItem(143)), "cover rotation changed inventory");
                    click(actor, pos, front);
                }
                int covers = actor.getInventory().countItem(Gt6Items.SHUTTER_COVER.get()) + level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream().filter(e -> e.getItem().is(Gt6Items.SHUTTER_COVER.get())).mapToInt(e -> e.getItem().getCount()).sum();
                require(covers == 5, "paid covers lost/replayed on rotation " + material); clear(level, pos);
            }
            var host = B04DrawerMassLifecycleGameTests.loadHistoricalFrontCover(level, pos, place(level, pos, entry(true, "lead"), Direction.NORTH));
            actor.getInventory().clearContent(); var lastUse = tool("crowbar"); var state = ToolItemStateAdapter.read(lastUse).orElseThrow();
            ToolItemStateAdapter.write(lastUse, new org.gt6modern.core.machine.tool.ToolItemState(state.schemaVersion(), state.primaryMaterialId(), state.secondaryMaterialId(),
                state.maximumDurability(), state.maximumDurability() - 1, state.storedEnergy(), state.energyCapacity(), state.voltage(), state.mode()));
            require(!ToolItemStateAdapter.read(lastUse).orElseThrow().broken(), "last-use crowbar fixture already broken");
            actor.setItemInHand(InteractionHand.MAIN_HAND, lastUse); var before = actor.getMainHandItem().copy(); click(actor, pos, Direction.NORTH);
            assertWork(before, actor.getMainHandItem(), "crowbar", 10000);
            require(ToolItemStateAdapter.read(actor.getMainHandItem()).orElseThrow().broken(), "final paid crowbar action did not exhaust durability");
            before = actor.getMainHandItem().copy(); click(actor, pos, Direction.NORTH); actor.closeContainer();
            require(ItemStack.matches(before, actor.getMainHandItem()) && host.attachments().attachment(AttachmentSide.NORTH).isEmpty(), "historical front recovery repeated");
            require(actor.getInventory().countItem(Gt6Items.SHUTTER_COVER.get()) == 1
                && level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream().noneMatch(e -> e.getItem().is(Gt6Items.SHUTTER_COVER.get())), "historical last-use front recovery lost/duplicated paid cover");
            var broken = actor.getMainHandItem().copy(); actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gt6Items.SHUTTER_COVER.get())); click(actor, pos, Direction.EAST);
            require(actor.getMainHandItem().isEmpty() && host.attachments().attachment(AttachmentSide.EAST).isPresent(), "post-exhaustion fixture did not pay/install on allowed side");
            var paidCover = host.attachments().attachment(AttachmentSide.EAST).orElseThrow(); actor.setItemInHand(InteractionHand.MAIN_HAND, broken);
            before = actor.getMainHandItem().copy(); click(actor, pos, Direction.EAST); actor.closeContainer();
            require(ItemStack.matches(before, actor.getMainHandItem()) && host.attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(paidCover), "broken crowbar paid/removed the newly installed cover");
            require(actor.getInventory().countItem(Gt6Items.SHUTTER_COVER.get()) == 1
                && level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream().noneMatch(e -> e.getItem().is(Gt6Items.SHUTTER_COVER.get())), "broken crowbar returned another paid cover");
        } finally { close(actor); clear(level, pos); }
        passed(B04DrawerMassGameTests.class, "b04DrawerMassDrawerCoversRotationAndPaidRecovery");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 3000, batch = "b04_drawer_mass")
    public static void b04DrawerMassNativePipeInsertionAndExtraction(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var outputPos = pos.below(2).east(); var targets = List.of(pos, pos.west(), pos.west(2), pos.below(), pos.below(2), outputPos);
        cleanupWhenFinished(helper, () -> targets.forEach(p -> clear(level, p))); var sequence = helper.startSequence();
        for (var entry : representatives()) {
            sequence.thenExecute(() -> {
                var host = place(level, pos, entry, drawer(entry) ? Direction.UP : Direction.NORTH);
                host.attachments().install(AttachmentSide.WEST, filter("minecraft:dirt"));
                level.setBlockAndUpdate(pos.west(), Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
                level.setBlockAndUpdate(pos.west(2), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
                ((Container) level.getBlockEntity(pos.west(2))).setItem(0, named(Items.STONE, 4, entry.id().toString()));
            }).thenExecuteFor(20, () -> require(count(level, pos) == 0, "native pipe bypassed storage filter " + entry.id()))
            .thenExecute(() -> ((MachineBlockEntity) level.getBlockEntity(pos)).attachments().remove(AttachmentSide.WEST))
            .thenWaitUntil(() -> require(count(level, pos) == 4, "waiting actual hopper→pipe→storage " + entry.id()))
            .thenExecute(() -> {
                require(count(level, pos.west()) == 0 && count(level, pos.west(2)) == 0, "pipe duplicated source " + entry.id());
                var host = (MachineBlockEntity) level.getBlockEntity(pos); host.attachments().install(AttachmentSide.DOWN, closedShutter());
                level.setBlockAndUpdate(outputPos, Blocks.CHEST.defaultBlockState());
                level.setBlockAndUpdate(pos.below(2), Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
                level.setBlockAndUpdate(pos.below(), Blocks.HOPPER.defaultBlockState());
            }).thenExecuteFor(20, () -> require(count(level, pos) == 4 && count(level, outputPos) == 0, "native hopper bypassed extraction shutter " + entry.id()))
            .thenExecute(() -> ((MachineBlockEntity) level.getBlockEntity(pos)).attachments().remove(AttachmentSide.DOWN))
            .thenWaitUntil(() -> require(count(level, outputPos) == 4, "waiting actual storage→hopper→pipe→chest " + entry.id()))
            .thenExecute(() -> {
                require(count(level, pos) == 0 && count(level, pos.below()) == 0 && count(level, pos.below(2)) == 0, "native pipe extraction duplication " + entry.id());
                var expected = named(Items.STONE, 4, entry.id().toString()); var output = (Container) level.getBlockEntity(outputPos); int found = 0;
                for (int i = 0; i < output.getContainerSize(); i++) if (ItemStack.isSameItemSameComponents(expected, output.getItem(i))) found += output.getItem(i).getCount();
                require(found == 4, "transport components changed " + entry.id()); targets.forEach(p -> clear(level, p));
            });
        }
        sequence.thenExecute(() -> passed(B04DrawerMassGameTests.class, "b04DrawerMassNativePipeInsertionAndExtraction")).thenSucceed();
    }

    private static void assertStandardInputAmounts(CatalogMassStorageRuntime runtime, String stage) {
        require(runtime.wholeCount() == 3 && runtime.partialUnits() == MaterialAmount.UNITS_PER_WHOLE / 36,
            stage + " whole=" + runtime.wholeCount() + " partial=" + runtime.partialUnits());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1000, batch = "b04_drawer_mass")
    public static void b04DrawerMassStandardFilterPartialSealedOutput(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        var targets = List.of(pos, pos.west(), pos.west(2), pos.below());
        cleanupWhenFinished(helper, () -> { close(actor); targets.forEach(p -> clear(level, p)); });
        var sequence = helper.startSequence();
        for (String material : MATERIALS) {
            sequence.thenExecute(() -> {
                place(level, pos, entry(false, material), Direction.NORTH);
                level.setBlockAndUpdate(pos.west(), Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
                level.setBlockAndUpdate(pos.west(2), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
                var supply = (Container) level.getBlockEntity(pos.west(2));
                // Real vanilla source owns both inputs. Slot order establishes the nugget filter first.
                supply.setItem(0, form("nugget", 1)); supply.setItem(1, form("chunk_gt", 1));
            }).thenWaitUntil(() -> {
                var runtime = ((MachineBlockEntity) level.getBlockEntity(pos)).massStorage();
                require(runtime.wholeCount() == 3 && runtime.partialUnits() == MaterialAmount.UNITS_PER_WHOLE / 36,
                    "waiting actual vanilla hopper→pipe→Standard forms:3 whole+U/36 " + material);
            }).thenExecute(() -> {
                var host = (MachineBlockEntity) level.getBlockEntity(pos); var runtime = host.massStorage(); var cap = host.itemHandler(Direction.UP);
                require(count(level, pos.west()) == 0 && count(level, pos.west(2)) == 0, "native forms input retained/duplicated source " + material);
                require(ItemStack.matches(runtime.filterStack(), form("nugget", 1)), "native forms filter lost canonical components " + material);
                var altered = form("nugget", 1); altered.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("foreign components"));
                require(cap.insertItem(0, altered, false).getCount() == 1
                    && cap.insertItem(0, new ItemStack(Items.GOLD_NUGGET), false).getCount() == 1,
                    "native-established filter accepted foreign components/material " + material);
                var before = runtime.save(level.registryAccess());
                require(cap.insertItem(0, form("chunk_gt", 1), true).isEmpty() && ItemStack.matches(cap.extractItem(1, 1, true), form("nugget", 1))
                    && before.equals(runtime.save(level.registryAccess())), "native-established whole/partial changed during simulation " + material);
                host.attachments().install(AttachmentSide.NORTH, closedShutter()); actor.setItemInHand(InteractionHand.MAIN_HAND, form("nugget", 1)); click(actor, pos, Direction.NORTH);
                require(actor.getMainHandItem().getCount() == 1 && before.equals(runtime.save(level.registryAccess())), "covered native-established front accepted deposit " + material);
                host.attachments().remove(AttachmentSide.NORTH);
                assertStandardInputAmounts(runtime, "before seal " + material);
                runtime.setMode(MassStorageState.MODE_SEALED); before = runtime.save(level.registryAccess());
                click(actor, pos, Direction.NORTH);
                require(actor.getMainHandItem().getCount() == 1 && cap.insertItem(0, form("nugget", 1), false).getCount() == 1
                    && cap.extractItem(1, 1, false).isEmpty() && before.equals(runtime.save(level.registryAccess())), "sealed native whole/partial transfer " + material);
                actor.setItemInHand(InteractionHand.MAIN_HAND, tool("knife")); var knife = actor.getMainHandItem().copy(); click(actor, pos, Direction.NORTH);
                assertWork(knife, actor.getMainHandItem(), "knife", 1000); require((runtime.mode() & MassStorageState.MODE_SEALED) == 0, "actual unseal of native-filled Standard " + material);
                assertStandardInputAmounts(runtime, "after unseal " + material);
                for (Direction side : Direction.values()) {
                    require(host.canInstallAttachment(AttachmentDirections.attachmentSide(side)), "Standard rejects world-side cover " + side);
                    actor.setItemInHand(InteractionHand.MAIN_HAND, tool("wrench")); var facing = host.facing(); click(actor, pos, side);
                    require(host.facing() == (side.getAxis().isHorizontal() ? side : facing), "Standard six-way rotation regression");
                    assertStandardInputAmounts(runtime, "after wrench " + side + " " + material);
                }
                int[] coverInvalidations = {0};
                var nativeCache = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level, pos, Direction.UP,
                    () -> !host.isRemoved(), () -> coverInvalidations[0]++);
                require(nativeCache.getCapability() != null, "native cache missing open UP capability " + material);
                host.attachments().install(AttachmentSide.UP, closedShutter());
                require(coverInvalidations[0] == 1 && nativeCache.getCapability() == null,
                    "UP cover did not invalidate/reject native cached capability " + material + " invalidations=" + coverInvalidations[0]);
                require(!host.attachments().accessPolicy(AttachmentSide.UP).allowsItemExtract(), "UP shutter policy is open " + material);
                // Installing a cover invalidates the old raw capability; consumers must query again.
                require(level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP) == null,
                    "fresh native capability bypassed added UP shutter " + material);
                assertStandardInputAmounts(runtime, "after UP shutter query " + material);
                host.attachments().remove(AttachmentSide.UP);
                host.attachments().install(AttachmentSide.DOWN, closedShutter());
                require(!host.attachments().accessPolicy(AttachmentSide.DOWN).allowsItemExtract(), "DOWN shutter policy is open " + material);
                assertStandardInputAmounts(runtime, "before auto-output " + material);
                level.setBlockAndUpdate(pos.below(), Blocks.CHEST.defaultBlockState()); runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT);
            }).thenExecuteFor(10, () -> {
                var runtime = ((MachineBlockEntity) level.getBlockEntity(pos)).massStorage();
                require(runtime.wholeCount() == 3 && runtime.partialUnits() == MaterialAmount.UNITS_PER_WHOLE / 36 && count(level, pos.below()) == 0,
                    "DOWN shutter lost native-delivered whole/partial " + material + " whole=" + runtime.wholeCount()
                        + " partial=" + runtime.partialUnits() + " output=" + count(level, pos.below()));
            }).thenExecute(() -> ((MachineBlockEntity) level.getBlockEntity(pos)).attachments().remove(AttachmentSide.DOWN))
            .thenWaitUntil(() -> {
                var runtime = ((MachineBlockEntity) level.getBlockEntity(pos)).massStorage();
                require(runtime.wholeCount() == 0 && runtime.partialUnits() == MaterialAmount.UNITS_PER_WHOLE / 36 && count(level, pos.below()) == 3,
                    "waiting native-established Standard→world DOWN chest after horizontal rotation " + material);
            }).thenExecute(() -> {
                var output = (Container) level.getBlockEntity(pos.below()); int transferred = 0;
                for (int slot = 0; slot < output.getContainerSize(); slot++) if (!output.getItem(slot).isEmpty()) {
                    require(ItemStack.isSameItemSameComponents(output.getItem(slot), form("nugget", 1)), "DOWN output lost material/components " + material);
                    transferred += output.getItem(slot).getCount();
                }
                require(transferred == 3, "native whole/partial material accounting " + material);
                var stale = ((MachineBlockEntity) level.getBlockEntity(pos)).itemHandler(Direction.UP); targets.forEach(p -> clear(level, p));
                require(stale.insertItem(0, form("nugget", 1), false).getCount() == 1 && stale.extractItem(1, 1, false).isEmpty(), "removed native-filled Standard cached authority");
            });
        }
        // Capacity/overflow is a separate large-count fixture; the preceding six flows are actual native form deliveries.
        MachineBlockEntity[] overflow = {null};
        sequence.thenExecute(() -> {
            overflow[0] = place(level, pos, entry(false, "tungsten"), Direction.WEST); var runtime = overflow[0].massStorage();
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            require(runtime.insert(new ItemStack(Items.STONE, 1_000_001), false).getCount() == 1 && runtime.wholeCount() == 1_000_000, "million capacity");
            runtime.setMode(MassStorageState.MODE_OVERFLOW); require(runtime.insert(new ItemStack(Items.STONE, 300), false).getCount() == 44 && runtime.wholeCount() == 1_000_256, "overflow256 window");
        }).thenExecuteFor(10, () -> require(overflow[0].massStorage().wholeCount() == 1_000_256, "blocked world DOWN lost overflow"))
            .thenExecute(() -> level.setBlockAndUpdate(pos.below(), Blocks.CHEST.defaultBlockState()))
            .thenWaitUntil(() -> require(count(level, pos.below()) == 256 && overflow[0].massStorage().wholeCount() == 1_000_000, "waiting dirty overflow scheduling into actual DOWN chest"))
            .thenExecute(() -> {
                ((Container) level.getBlockEntity(pos.below())).clearContent(); var runtime = overflow[0].massStorage(); runtime.discardForExplosion(); runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT);
                require(runtime.insert(new ItemStack(Items.STONE, 9), false).isEmpty(), "auto-output seed");
            }).thenWaitUntil(() -> require(count(level, pos.below()) == 9 && overflow[0].massStorage().wholeCount() == 0, "waiting actual world DOWN output after WEST rotation"))
            .thenExecute(() -> passed(B04DrawerMassGameTests.class, "b04DrawerMassStandardFilterPartialSealedOutput")).thenSucceed();
    }

    static void assertDisplay(ServerLevel level, MachineBlockEntity host) {
        var state = host.getBlockState(); var mirror = (MachineBlockEntity) ((EntityBlock) state.getBlock()).newBlockEntity(host.getBlockPos(), state);
        var before = host.massStorage().save(level.registryAccess()); var expected = MassStorageDisplayState.capture(host.massStorage());
        var packet = host.getUpdatePacket(); require(packet != null && packet.getTag().equals(host.getUpdateTag(level.registryAccess())), "packet/update tag mismatch " + host.entry().id());
        mirror.handleUpdateTag(packet.getTag(), level.registryAccess());
        require(expected.equals(mirror.massStorageDisplay()) && before.equals(host.massStorage().save(level.registryAccess())), "actual server→packet→mirror display changed " + host.entry().id());
        require(mirror.massStorage().wholeCount() == 0 && mirror.massStorage().filterStack().isEmpty(), "display sync acquired authoritative inventory");
        var display = MassStorageDisplayFormat.format(host.entry(), mirror.massStorageDisplay().whole(), host.massStorage().capacity());
        require(display.columns() == 6 && display.cells().length() == 6, "Standard six-cell actual identity " + host.entry().id());
        require(display.rgb() == (expected.whole() >= 1_000_000 ? 0xFF0000 : 0xFFFFFF), "Standard actual display color " + host.entry().id());
        if (expected.whole() >= 1_000_000) require(display.cells().equals(" 100% "), "source full marker " + host.entry().id());
        if (expected.whole() == 999_999) require(display.cells().equals("999999"), "six-digit boundary " + host.entry().id());
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 220, batch = "b04_drawer_mass")
    public static void b04DrawerMassStandardDisplaySyncAll60(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        try {
            for (var entry : entries(false)) {
                var host = place(level, pos, entry, Direction.NORTH); var runtime = host.massStorage(); assertDisplay(level, host);
                require(runtime.insert(form("nugget", 1), false).isEmpty() && runtime.insert(form("chunk_gt", 1), false).isEmpty(), "display partial seed " + entry.id());
                runtime.extract(3, false); require(runtime.wholeCount() == 0 && runtime.partialUnits() > 0, "partial-only display fixture"); assertDisplay(level, host);
                runtime.discardForExplosion(); runtime.setMode(0); require(runtime.insert(new ItemStack(Items.STONE, 999_999), false).isEmpty(), "display999999"); assertDisplay(level, host);
                require(runtime.insert(new ItemStack(Items.STONE), false).isEmpty(), "display million"); assertDisplay(level, host);
                runtime.setMode(MassStorageState.MODE_OVERFLOW); require(runtime.insert(new ItemStack(Items.STONE, 256), false).isEmpty(), "display overflow"); assertDisplay(level, host);
                runtime.setMode(MassStorageState.MODE_SEALED); assertDisplay(level, host);
                for (Direction side : Direction.values()) {
                    host.attachments().install(AttachmentDirections.attachmentSide(side), Gt6Attachments.SHUTTER.defaultAttachment()); assertDisplay(level, host);
                    var mirror = (MachineBlockEntity) ((EntityBlock) host.getBlockState().getBlock()).newBlockEntity(pos, host.getBlockState()); mirror.handleUpdateTag(host.getUpdateTag(level.registryAccess()), level.registryAccess());
                    require(mirror.attachments().visibleVisuals(true).containsKey(AttachmentDirections.attachmentSide(side)), "cover display sync " + entry.id() + side);
                    host.attachments().remove(AttachmentDirections.attachmentSide(side));
                }
                // The same visual projection consumed by the client includes opaque and transparent covers.
                for (String coverId : List.of("cover_crafting", "cover_texture_multi_1000", "cover_texture_multi_1028")) {
                    var id = org.gt6modern.core.attachment.AttachmentId.gt6Modern(coverId);
                    host.attachments().install(AttachmentSide.NORTH, Gt6Attachments.REGISTRY.require(id).defaultAttachment());
                    var mirror = (MachineBlockEntity) ((EntityBlock) host.getBlockState().getBlock()).newBlockEntity(pos, host.getBlockState()); mirror.handleUpdateTag(host.getUpdateTag(level.registryAccess()), level.registryAccess());
                    require(mirror.attachments().visibleVisuals(true).get(AttachmentSide.NORTH).id().equals(id), "opaque front cover visual consumer " + entry.id());
                    assertDisplay(level, host); host.attachments().remove(AttachmentSide.NORTH);
                }
                clear(level, pos);
            }
            require(MassStorageDisplayFormat.frontDepth(false) == .502F && MassStorageDisplayFormat.frontDepth(true) == .508F, "nonopaque cover display plane");
        } finally { clear(level, pos); }
        passed(B04DrawerMassGameTests.class, "b04DrawerMassStandardDisplaySyncAll60");
        helper.succeed();
    }
}
