// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.CatalogAttachmentBehavior;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;

/** Real menus, paid survival use and ordinary server ticks. Embedded listeners are not TCP clients. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = "gt6modern")
public final class B04ConveyorCoverAcquisitionGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final String LOCKER = "gt6modern:machine/storage_item/7300183";
    static final String DRAWER = "gt6modern:machine/storage_item/4000185";
    static final String MASS = "gt6modern:machine/storage_item/6000186";
    static final BlockPos REL = new BlockPos(3, 3, 3);
    /** Independent pinned facts, deliberately not generated from ConveyorCoverProfile. */
    record Tier(String name, int meta, int motor, int interval, String conductor) { }
    static final List<Tier> TIERS = List.of(
        new Tier("ULV", 12040, 12000, 512, "electric_cable/28116"),
        new Tier("LV", 12041, 12001, 256, "electric_cable/28066"),
        new Tier("MV", 12042, 12002, 128, "electric_cable/28366"),
        new Tier("HV", 12043, 12003, 64, "electric_cable/28716"),
        new Tier("EV", 12044, 12004, 32, "electric_cable/29016"),
        new Tier("IV", 12045, 12005, 16, "electric_cable/29266"),
        new Tier("LuV", 12046, 12006, 8, "electric_wire/29800"),
        new Tier("ZPM", 12047, 12007, 4, "electric_wire/29800"),
        new Tier("UV", 12048, 12008, 2, "electric_wire/29800"),
        new Tier("PUV1", 12049, 12009, 1, "electric_wire/29800")
    );
    private static final List<Probe> PROBES = new ArrayList<>();
    private B04ConveyorCoverAcquisitionGameTests() { }

    @GameTest(template = TEMPLATE, timeoutTicks = 4300, batch = "b04_conveyor")
    public static void b04conveyor_ulv_craft_install_export_import_512(GameTestHelper h) { tier(h, TIERS.get(0)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 2200, batch = "b04_conveyor")
    public static void b04conveyor_lv_craft_install_export_import_256(GameTestHelper h) { tier(h, TIERS.get(1)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 1200, batch = "b04_conveyor")
    public static void b04conveyor_mv_craft_install_export_import_128(GameTestHelper h) { tier(h, TIERS.get(2)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 650, batch = "b04_conveyor")
    public static void b04conveyor_hv_craft_install_export_import_64(GameTestHelper h) { tier(h, TIERS.get(3)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 380, batch = "b04_conveyor")
    public static void b04conveyor_ev_craft_install_export_import_32(GameTestHelper h) { tier(h, TIERS.get(4)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_conveyor")
    public static void b04conveyor_iv_craft_install_export_import_16(GameTestHelper h) { tier(h, TIERS.get(5)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_conveyor")
    public static void b04conveyor_luv_craft_install_export_import_8(GameTestHelper h) { tier(h, TIERS.get(6)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "b04_conveyor")
    public static void b04conveyor_zpm_craft_install_export_import_4(GameTestHelper h) { tier(h, TIERS.get(7)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_conveyor")
    public static void b04conveyor_uv_craft_install_export_import_2(GameTestHelper h) { tier(h, TIERS.get(8)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_conveyor")
    public static void b04conveyor_puv1_craft_install_export_import_1(GameTestHelper h) { tier(h, TIERS.get(9)); }

    private static void tier(GameTestHelper helper, Tier tier) {
        Fixture f = new Fixture(helper); BlockPos pos = f.origin;
        MachineBlockEntity host = f.machine(pos, LOCKER); Container chest = f.chest(pos.east());
        ItemStack crafted = craft(f.actor, f.table(), tier, tier.conductor(), true);
        install(f.actor, host, Direction.EAST, crafted, tier.meta());
        require(outward(host, Direction.EAST), "ordinary host must default OUT " + tier.name());
        List<ItemStack> payload = equipment(tier.name());
        Probe[] stage = new Probe[1];
        // Begin observation on the next Pre, before any natural BE tick can consume fixture inputs.
        int[] moved = {0}; boolean[] seeded = {false};
        stage[0] = new Probe(helper, tier.interval() * 4 + 1, tick -> {
            if (!seeded[0]) { seeded[0] = true; for (int slot = 0; slot < 4; slot++) host.locker().setItem(slot, payload.get(slot).copy()); }
        }, tick -> {
            if (Math.floorMod(tick, tier.interval()) == 0 && moved[0] < 4) moved[0]++;
            require(count(host.locker()) == 4 - moved[0] && count(chest) == moved[0], "global phase/one pair per tick " + tier.name() + " tick=" + tick);
            for (int slot = 0; slot < moved[0]; slot++) require(ItemStack.matches(chest.getItem(slot), payload.get(slot)), "source order/full components " + tier.name());
        });
        helper.startSequence().thenWaitUntil(() -> stage[0].await()).thenExecute(() -> {
            require(moved[0] == 4, "outbound never completed " + tier.name());
            moved[0] = 0; seeded[0] = false;
            stage[0] = new Probe(helper, tier.interval() * 4 + 1, tick -> {
                if (!seeded[0]) {
                    seeded[0] = true; f.actor.setPos(Vec3.atCenterOf(pos).add(0, 0, 1.5));
                    f.actor.setItemInHand(InteractionHand.MAIN_HAND, tool("screwdriver")); ItemStack before = f.actor.getMainHandItem().copy();
                    use(f.actor, pos, Direction.EAST); assertWork(before, f.actor.getMainHandItem(), "screwdriver", 1000);
                    require(!outward(host, Direction.EAST), "paid screwdriver must select IN");
                }
            }, tick -> {
                if (Math.floorMod(tick, tier.interval()) == 0 && moved[0] < 4) moved[0]++;
                require(count(host.locker()) == moved[0] && count(chest) == 4 - moved[0], "inbound phase/one pair per tick " + tier.name());
                for (int slot = 0; slot < moved[0]; slot++) require(ItemStack.matches(host.locker().getItem(slot), payload.get(slot)), "inbound equipment slot/components " + tier.name());
            });
        }).thenWaitUntil(() -> stage[0].await()).thenExecute(() -> {
            require(moved[0] == 4, "inbound incomplete " + tier.name());
            com.mojang.logging.LogUtils.getLogger().info("B04_CONVEYOR_NATIVE tier={} meta={} interval={} craftingMenu=true survivalInstall=true ordinaryTick=true export=4 import=4 independentTcp=false", tier.name(), tier.meta(), tier.interval());
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_conveyor")
    public static void b04conveyor_mv_accepts_both_real_copper_cables(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (String conductor : List.of("electric_cable/28366", "electric_cable/28416")) {
                ItemStack output = craft(f.actor, f.table(), TIERS.get(2), conductor, true);
                require(output.is(cover(12042).getItem()) && output.getCount() == 1, "MV ANY.Cu actual result take");
            }
        }
        helper.succeed();
    }

    static ItemStack craft(ServerPlayer actor, BlockPos table, Tier tier, String conductor, boolean negatives) {
        actor.setPos(Vec3.atCenterOf(table).add(0, 0, 1.5)); actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        require(use(actor, table, Direction.SOUTH).consumesAction() && actor.containerMenu instanceof CraftingMenu, "real survival crafting table menu");
        CraftingMenu menu = (CraftingMenu) actor.containerMenu;
        String id = "gt6modern:b04/conveyor_cover/" + tier.meta();
        var holder = actor.serverLevel().getRecipeManager().byKey(ResourceLocation.parse(id)).orElseThrow();
        require(holder.value() instanceof SourceCraftingRecipe, "registered source recipe absent " + id);
        SourceCraftingRecipe recipe = (SourceCraftingRecipe) holder.value();
        require(recipe.pattern().equals(List.of("RRR", "MCM", "RRR")) && !recipe.mirrored(), "pinned recipe shape " + id);
        for (int slot : new int[] {1, 2, 3, 7, 8, 9}) menu.getSlot(slot).set(MaterialFormStacks.create(MaterialId.gt6Modern("rubber"), "plate", 1));
        for (int slot : new int[] {4, 6}) menu.getSlot(slot).set(item("gt6modern:standalone_multi_item_technological_" + tier.motor()));
        menu.getSlot(5).set(item("gt6modern:transport/" + conductor));
        require(menu.getSlot(0).getItem().is(cover(tier.meta()).getItem()), "actual menu matches/assemble " + id);
        if (negatives) {
            for (int slot : new int[] {1, 2, 3, 7, 8, 9}) {
                ItemStack original = menu.getSlot(slot).getItem().copy();
                menu.getSlot(slot).set(MaterialFormStacks.create(MaterialId.gt6Modern("steel"), "plate", 1));
                require(menu.getSlot(0).getItem().isEmpty(), "wrong rubber material accepted " + slot);
                menu.getSlot(slot).set(new ItemStack(original.getItem()));
                require(menu.getSlot(0).getItem().isEmpty(), "missing material components accepted " + slot);
                menu.getSlot(slot).set(original);
            }
            ItemStack motor = menu.getSlot(4).getItem().copy();
            menu.getSlot(4).set(item("gt6modern:standalone_multi_item_technological_" + (tier.motor() == 12009 ? 12000 : tier.motor() + 1)));
            require(menu.getSlot(0).getItem().isEmpty(), "wrong-tier motor accepted"); menu.getSlot(4).set(motor);
            ItemStack wire = menu.getSlot(5).getItem().copy();
            menu.getSlot(5).set(item("gt6modern:transport/" + (tier.meta() < 12046 ? "electric_wire/29800" : "electric_cable/28116")));
            require(menu.getSlot(0).getItem().isEmpty(), "wrong native conductor kind accepted"); menu.getSlot(5).set(wire);
            ItemStack rubber = menu.getSlot(1).getItem().copy(); menu.getSlot(1).set(motor); menu.getSlot(4).set(rubber);
            require(menu.getSlot(0).getItem().isEmpty(), "wrong source shape accepted"); menu.getSlot(1).set(rubber); menu.getSlot(4).set(motor);
        }
        require(menu.getSlot(0).getItem().getCount() == 1, "one cover result");
        menu.clicked(0, 0, ClickType.PICKUP, actor); ItemStack result = menu.getCarried().copy(); menu.setCarried(ItemStack.EMPTY);
        require(result.is(cover(tier.meta()).getItem()) && result.getCount() == 1, "real result-slot take");
        for (int slot = 1; slot <= 9; slot++) require(menu.getSlot(slot).getItem().isEmpty(), "source remainder/consumption " + slot);
        actor.closeContainer(); return result;
    }

    static List<ItemStack> equipment(String name) {
        return List.of(named(Items.DIAMOND_BOOTS, 1, name + " boots"), named(Items.DIAMOND_LEGGINGS, 1, name + " legs"),
            named(Items.DIAMOND_CHESTPLATE, 1, name + " chest"), named(Items.DIAMOND_HELMET, 1, name + " helmet"));
    }
    static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
    static ItemStack item(String id) { ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))); require(!stack.isEmpty(), "missing registered item " + id); return stack; }
    static ItemStack cover(int meta) { return item("gt6modern:standalone_multi_item_technological_" + meta); }
    static ItemStack named(Item item, int count, String name) { ItemStack stack = new ItemStack(item, count); stack.set(DataComponents.CUSTOM_NAME, Component.literal(name)); return stack; }
    static ItemStack tool(String role) {
        ItemStack stack = item("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"), 100_000, 5_000, 0, 0, 0, "default"));
        return stack;
    }
    static void assertWork(ItemStack before, ItemStack after, String role, long work) {
        ItemStack expected = before.copy(); ToolItemStateAdapter.write(expected, ToolItemStateAdapter.prepareUse(expected, role, work, RandomSource.create(42)).orElseThrow());
        require(ItemStack.matches(expected, after), "exact tool work/components " + role + "=" + work);
    }
    static ServerPlayer player(ServerLevel level, BlockPos pos) { return player(level, pos, UUID.randomUUID()); }
    static ServerPlayer player(ServerLevel level, BlockPos pos, UUID id) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(id, "b04-conveyor"), false);
        ServerPlayer actor = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND); new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, actor, cookie);
        actor.setGameMode(GameType.SURVIVAL); actor.setPos(Vec3.atCenterOf(pos).add(0, 0, 1.5)); return actor;
    }
    static void close(ServerPlayer actor) {
        actor.containerMenu.setCarried(ItemStack.EMPTY); actor.closeContainer(); actor.getInventory().clearContent();
        actor.connection.getConnection().disconnect(Component.literal("Conveyor fixture finished")); actor.discard();
    }
    static InteractionResult use(ServerPlayer actor, BlockPos pos, Direction face) {
        return actor.gameMode.useItemOn(actor, actor.level(), actor.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getNormal()).scale(.5)), face, pos, false));
    }
    static void install(ServerPlayer actor, BlockEntity owner, Direction face, ItemStack supplied, int meta) {
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0, 0, 1.5)); int before = supplied.getCount();
        actor.setItemInHand(InteractionHand.MAIN_HAND, supplied); use(actor, owner.getBlockPos(), face); actor.closeContainer();
        require(actor.getMainHandItem().getCount() == before - 1, "survival install must debit one " + meta);
        var installed = ((SideAttachmentHost) owner).attachments().attachment(AttachmentDirections.attachmentSide(face)).orElseThrow();
        require(installed.id().equals(AttachmentId.gt6Modern("cover_conveyor_" + meta)), "installed tier identity " + meta);
    }
    static boolean outward(BlockEntity owner, Direction side) {
        var attachment = ((SideAttachmentHost) owner).attachments().attachment(AttachmentDirections.attachmentSide(side)).orElseThrow();
        return ((CatalogAttachmentBehavior) Gt6Attachments.REGISTRY.require(attachment.id())).outward(attachment);
    }
    static int count(Container inventory) { int n = 0; for (int i = 0; i < inventory.getContainerSize(); i++) n += inventory.getItem(i).getCount(); return n; }
    static int count(IItemHandler inventory) { int n = 0; for (int i = 0; i < inventory.getSlots(); i++) n += inventory.getStackInSlot(i).getCount(); return n; }
    static BlockState state(String id) {
        BlockState state = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState(); require(!state.isAir(), "missing block " + id);
        if (state.hasProperty(BlockStateProperties.FACING)) state = state.setValue(BlockStateProperties.FACING, Direction.NORTH);
        else if (state.hasProperty(HorizontalDirectionalBlock.FACING)) state = state.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
        return state;
    }
    static MachineBlockEntity machine(ServerLevel level, BlockPos pos, String id) {
        level.setBlockAndUpdate(pos, state(id)); require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "expected machine " + id); return (MachineBlockEntity) level.getBlockEntity(pos);
    }
    static Container container(ServerLevel level, BlockPos pos) { require(level.getBlockEntity(pos) instanceof Container, "missing native container " + pos); return (Container) level.getBlockEntity(pos); }
    static void cleanup(GameTestHelper helper, Runnable action) {
        var once = new java.util.concurrent.atomic.AtomicBoolean(); Runnable run = () -> { if (once.compareAndSet(false, true)) action.run(); };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo i) { }
            @Override public void testPassed(GameTestInfo i, GameTestRunner r) { run.run(); }
            @Override public void testFailed(GameTestInfo i, GameTestRunner r) { run.run(); }
            @Override public void testAddedForRerun(GameTestInfo i, GameTestInfo n, GameTestRunner r) { run.run(); }
        });
    }
    static final class Fixture implements AutoCloseable {
        final ServerLevel level; final BlockPos origin; final ServerPlayer actor;
        final Map<BlockPos, BlockState> old = new LinkedHashMap<>(); boolean closed;
        Fixture(GameTestHelper helper) { level = helper.getLevel(); origin = helper.absolutePos(REL); actor = player(level, origin); cleanup(helper, this::close); }
        void set(BlockPos pos, BlockState state) {
            old.putIfAbsent(pos.immutable(), level.getBlockState(pos));
            if (state.hasBlockEntity() && level.getBlockState(pos).equals(state) && level.getBlockEntity(pos) == null) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos, state);
        }
        MachineBlockEntity machine(BlockPos pos, String id) { set(pos, state(id)); require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "native machine absent " + id); return (MachineBlockEntity) level.getBlockEntity(pos); }
        Container chest(BlockPos pos) { set(pos, Blocks.CHEST.defaultBlockState()); return container(level, pos); }
        BlockPos table() { BlockPos pos = origin.west(2); set(pos, Blocks.CRAFTING_TABLE.defaultBlockState()); return pos; }
        @Override public void close() {
            if (closed) return; closed = true; B04ConveyorCoverAcquisitionGameTests.close(actor);
            for (BlockPos pos : old.keySet()) level.removeBlockEntity(pos);
            old.forEach(level::setBlockAndUpdate);
            for (BlockPos pos : old.keySet()) level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1)).forEach(ItemEntity::discard);
        }
    }
    /** Observes normal Pre/BE/Post; never calls a production tick or transfer helper. */
    static final class Probe {
        final ServerLevel level; final LongConsumer before, after; int remaining; long observed = Long.MIN_VALUE; boolean done; RuntimeException failure;
        Probe(GameTestHelper helper, int ticks, LongConsumer before, LongConsumer after) {
            level = helper.getLevel(); remaining = ticks; this.before = before; this.after = after; PROBES.add(this);
            cleanup(helper, () -> { done = true; PROBES.remove(this); });
        }
        void await() { require(done, "awaiting ordinary server ticks"); if (failure != null) throw failure; }
        void fail(RuntimeException cause) { failure = cause; done = true; PROBES.remove(this); }
    }
    @SubscribeEvent public static void pre(ServerTickEvent.Pre event) {
        for (Probe p : List.copyOf(PROBES)) if (p.level.getServer() == event.getServer() && !p.done) {
            try { p.observed = event.getServer().getTickCount(); p.before.accept(p.observed); } catch (RuntimeException e) { p.fail(e); }
        }
    }
    @SubscribeEvent public static void post(ServerTickEvent.Post event) {
        for (Probe p : List.copyOf(PROBES)) if (p.level.getServer() == event.getServer() && !p.done && p.observed == event.getServer().getTickCount()) {
            try { p.after.accept(p.observed); if (--p.remaining == 0) { p.done = true; PROBES.remove(p); } } catch (RuntimeException e) { p.fail(e); }
        }
    }
}
