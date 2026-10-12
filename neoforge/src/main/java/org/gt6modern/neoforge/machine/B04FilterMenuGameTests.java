// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04FilterTestSupport.*;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.filter.FilterState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Real menu authority and vanilla synchronization with ordinary in-process server actors. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FilterMenuGameTests {
    private static final String BATCH = "b04_filter_menu";

    private B04FilterMenuGameTests() { }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void ghostClicksCopyClearShiftDuplicateAndFullGridWithoutOwnershipTransfer(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper, 30256)) {
            FilterMenu menu = openMenu(f.a, f.host);
            require(menu.getType() == Gt6Menus.FILTER.get() && menu.ghostCount() == 54
                    && menu.slots.size() == 90, "actual grid menu registration or slot layout");
            ItemStack sample = named(Items.STONE.getDefaultInstance().copyWithCount(11), "copied components");
            menu.setCarried(sample.copy());
            Map<String, Integer> before = f.owned(menu);
            menu.clicked(3, 0, ClickType.PICKUP, f.a);
            require(menu.getSlot(3).getItem().getCount() == 1, "ghost must render one copy");
            require(ItemStack.matches(menu.getCarried(), sample), "ghost click consumed or changed cursor");
            require(f.host.filter().state().rule(3).mode() == FilterState.Mode.EXACT, "named rule must be exact");
            require(marker(menu.getSlot(3).getItem()).contains("mode"), "display must carry its render mode");
            require(!sample.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
                    .contains(FilterMenu.DISPLAY_TAG), "configuration mutated caller components");
            require(!f.saved().toString().contains(FilterMenu.DISPLAY_TAG), "render marker entered authoritative saved rule");
            f.unchanged(before, menu, "copy click");
            menu.setCarried(ItemStack.EMPTY);
            f.a.getInventory().setItem(9, sample.copy());
            before = f.owned(menu);
            menu.clicked(54, 0, ClickType.QUICK_MOVE, f.a);
            require(f.host.filter().state().firstEmpty() == 0, "shift duplicate added another rule");
            require(f.host.filter().state().rules().stream().filter(r -> r.mode() != FilterState.Mode.EMPTY).count() == 1,
                    "shift duplicate changed rule count");
            f.unchanged(before, menu, "duplicate shift");
            menu.clicked(3, 0, ClickType.PICKUP, f.a);
            require(f.host.filter().state().rule(3).mode() == FilterState.Mode.EMPTY
                    && menu.getSlot(3).getItem().isEmpty(), "empty left click must clear");
            menu.clicked(54, 0, ClickType.QUICK_MOVE, f.a);
            require(f.host.filter().state().rule(0).mode() == FilterState.Mode.EXACT, "shift must fill first empty rule");
            for (int slot = 0; slot < 54; slot++) {
                menu.setCarried(named(new ItemStack(Items.STONE, 13), "full rule " + slot));
                menu.clicked(slot, 0, ClickType.PICKUP, f.a);
                require(menu.getCarried().getCount() == 13, "grid fill consumed real samples");
            }
            menu.setCarried(ItemStack.EMPTY);
            f.a.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 17));
            before = f.owned(menu);
            CompoundTag full = f.saved();
            menu.clicked(54, 0, ClickType.QUICK_MOVE, f.a);
            require(full.equals(f.saved()), "full grid shift replaced a rule");
            f.unchanged(before, menu, "full grid shift");
            menu.clicked(22, 0, ClickType.PICKUP, f.a);
            menu.clicked(54, 0, ClickType.QUICK_MOVE, f.a);
            require(menu.getSlot(22).getItem().is(Items.DIAMOND) && menu.getSlot(22).getItem().getCount() == 1,
                    "shift did not fill the only free slot");
            f.unchanged(before, menu, "clear then shift");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void itemComponentsRelaxBeforeMetadataWildcardAndBothConvertsActualBucket(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper, 30258)) {
            FilterMenu menu = openMenu(f.a, f.host);
            ItemStack sample = named(new ItemStack(Items.IRON_PICKAXE), "optional name");
            sample.setDamageValue(7);
            menu.setCarried(sample.copy());
            menu.clicked(0, 0, ClickType.PICKUP, f.a);
            ItemStack differentName = named(sample.copy(), "other optional name");
            ItemStack differentDamage = differentName.copy();
            differentDamage.setDamageValue(8);
            IItemHandler routed = f.itemView();
            require(routed.insertItem(0, sample.copy(), true).isEmpty(), "exact copied sample must match");
            require(routed.insertItem(0, differentName.copy(), true).getCount() == 1, "exact must compare optional components");
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(0, 1, ClickType.PICKUP, f.a);
            require(f.host.filter().state().rule(0).mode() == FilterState.Mode.RELAXED, "first right click must relax optional data");
            require(routed.insertItem(0, differentName.copy(), true).isEmpty(), "relaxed must ignore optional name");
            require(routed.insertItem(0, differentDamage.copy(), true).getCount() == 1, "relaxed must retain old damage metadata");
            menu.clicked(0, 1, ClickType.PICKUP, f.a);
            require(f.host.filter().state().rule(0).mode() == FilterState.Mode.WILDCARD, "second right click must wildcard metadata");
            require(routed.insertItem(0, differentDamage.copy(), true).isEmpty(), "wildcard must ignore same-carrier damage");
            require(routed.insertItem(0, new ItemStack(Items.DIAMOND_PICKAXE), true).getCount() == 1,
                    "wildcard must not cross vanilla carrier");
            ItemStack bucket = named(new ItemStack(Items.WATER_BUCKET), "untouched water container");
            menu.setCarried(bucket.copy());
            menu.clicked(1, 0, ClickType.PICKUP, f.a);
            require(f.host.filter().state().rule(1).mode() == FilterState.Mode.EXACT,
                    "BOTH left bucket click must first copy the item rule");
            require(ItemStack.matches(menu.getCarried(), bucket), "bucket item rule consumed its sample");
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(1, 1, ClickType.PICKUP, f.a);
            require(f.host.filter().state().rule(1).mode() == FilterState.Mode.FLUID
                    && f.host.filter().state().rule(1).fluidId().equals("minecraft:water"),
                    "BOTH empty right must convert actual container to water identity");
            CompoundTag converted = f.saved();
            menu.clicked(1, 1, ClickType.PICKUP, f.a);
            require(converted.equals(f.saved()), "right click on fluid rule must not relax it again");
            require(f.chest.isEmpty(), "configuration or simulated tests moved endpoint contents");
        }
        try (Fixture f = new Fixture(helper, 30257)) {
            FilterMenu menu = openMenu(f.a, f.host);
            ItemStack bucket = named(new ItemStack(Items.WATER_BUCKET), "fluid-only container");
            menu.setCarried(bucket.copy());
            menu.clicked(0, 0, ClickType.PICKUP, f.a);
            require(f.host.filter().state().rule(0).mode() == FilterState.Mode.FLUID, "FLUIDS left click must choose container fluid");
            require(ItemStack.matches(bucket, menu.getCarried()), "fluid-only click consumed/emptied bucket");
            menu.setCarried(ItemStack.EMPTY);
            f.a.getInventory().setItem(9, bucket.copy());
            menu.clicked(54, 0, ClickType.QUICK_MOVE, f.a);
            require(f.host.filter().state().firstEmpty() == 1, "fluid shift duplicated existing water rule");
            require(ItemStack.matches(bucket, f.a.getInventory().getItem(9)), "fluid shift changed real bucket");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void prefixClickSelectionUnsetInversionAndUnfilteredFluidSide(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper, 30259)) {
            FilterMenu menu = openMenu(f.a, f.host);
            require(menu.getType() == Gt6Menus.FILTER_PREFIX.get() && menu.ghostCount() == 1
                    && menu.slots.size() == 37, "actual prefix menu registration or slot layout");
            ItemStack copper = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 12);
            // Iron ingots use the actual vanilla provider from CatalogMaterialBindings.
            ItemStack iron = new ItemStack(Items.IRON_INGOT, 9);
            ItemStack plate = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "plate", 8);
            IItemHandler items = f.itemView();
            require(items.insertItem(0, copper.copy(), true).getCount() == 12, "unset prefix accepted item");
            f.host.filter().toggleInverted();
            require(items.insertItem(0, copper.copy(), true).getCount() == 12, "unset inverted prefix accepted item");
            f.host.filter().toggleInverted();
            menu.setCarried(copper.copy());
            Map<String, Integer> before = f.owned(menu);
            menu.clicked(0, 0, ClickType.PICKUP, f.a);
            require(f.host.filter().state().prefix().equals("ingot"), "direct material prefix selection must be ingot");
            require(items.insertItem(0, iron.copy(), true).isEmpty(), "prefix must match another material of same form");
            require(items.insertItem(0, plate.copy(), true).getCount() == 8, "prefix accepted another form");
            f.unchanged(before, menu, "prefix sample");
            f.host.filter().toggleInverted();
            menu.broadcastChanges();
            require(menu.inverted() && items.insertItem(0, iron.copy(), true).getCount() == 9,
                    "inverted prefix did not reject selected form");
            require(items.insertItem(0, plate.copy(), true).isEmpty(), "inverted prefix must pass other forms");
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(0, 1, ClickType.PICKUP, f.a);
            require(f.host.filter().state().prefix().isEmpty(), "empty prefix click must clear");
            f.a.getInventory().setItem(9, copper.copy());
            menu.clicked(1, 0, ClickType.QUICK_MOVE, f.a);
            require(f.host.filter().state().prefix().isEmpty(), "prefix shift must remain inert");
            require(ItemStack.matches(copper, f.a.getInventory().getItem(9)), "prefix shift consumed sample");
            f.helper.getLevel().setBlockAndUpdate(f.drumPos, machineBlock(32067).defaultBlockState());
            f.host.filter().setFront(Direction.NORTH);
            IFluidHandler fluids = f.helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, f.pos, Direction.WEST);
            require(fluids != null && fluids.fill(new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.SIMULATE) == 250,
                    "unset inverted prefix must retain pass-through fluid predicate");
            menu.setCarried(copper.copy());
            menu.clicked(0, 0, ClickType.PICKUP, f.a);
            require(fluids.fill(new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.SIMULATE) == 250,
                    "selected inverted prefix must retain pass-through fluid predicate");
            require(f.chest.isEmpty(), "prefix configuration changed adjacent inventory");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void everyGhostClickAndInventoryDragCollectCannotCreateSamples(GameTestHelper helper) {
        for (int id : new int[]{30256, 30257, 30258, 30259}) {
            try (Fixture f = new Fixture(helper, id)) {
                FilterMenu menu = openMenu(f.a, f.host);
                ItemStack sample = id == 30257 ? new ItemStack(Items.WATER_BUCKET)
                        : id == 30259 ? MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1)
                        : named(new ItemStack(Items.STONE), "ghost extraction sentinel");
                menu.setCarried(sample.copy());
                menu.clicked(0, 0, ClickType.PICKUP, f.a);
                menu.setCarried(ItemStack.EMPTY);
                f.a.getInventory().setItem(0, sample.copyWithCount(Math.min(5, sample.getMaxStackSize())));
                f.a.getInventory().setItem(9, sample.copyWithCount(Math.min(7, sample.getMaxStackSize())));
                f.chest.setItem(0, named(new ItemStack(Items.DIAMOND, 19), "neighbor must stay put"));
                f.neighbor = f.chest.saveWithoutMetadata(helper.getLevel().registryAccess());
                for (ClickType type : ClickType.values()) {
                    for (int button : new int[]{0, 1}) {
                        menu.setCarried(sample.copyWithCount(Math.min(3, sample.getMaxStackSize())));
                        Map<String, Integer> before = f.owned(menu);
                        if (type == ClickType.CLONE) f.a.setGameMode(GameType.CREATIVE);
                        menu.clicked(0, button, type, f.a);
                        f.a.setGameMode(GameType.SURVIVAL);
                        f.unchanged(before, menu, id + " ghost " + type + " button " + button);
                    }
                }
                menu.setCarried(ItemStack.EMPTY);
                for (ClickType type : new ClickType[]{ClickType.CLONE, ClickType.THROW, ClickType.SWAP}) {
                    for (int button : new int[]{0, 1}) {
                        Map<String, Integer> before = f.owned(menu);
                        if (type == ClickType.CLONE) f.a.setGameMode(GameType.CREATIVE);
                        menu.clicked(0, button, type, f.a);
                        f.a.setGameMode(GameType.SURVIVAL);
                        f.unchanged(before, menu, id + " empty-cursor ghost " + type + " button " + button);
                    }
                }
                menu.setCarried(sample.copyWithCount(Math.min(12, sample.getMaxStackSize())));
                Map<String, Integer> before = f.owned(menu);
                menu.clicked(-999, AbstractContainerMenu.getQuickcraftMask(0, 0), ClickType.QUICK_CRAFT, f.a);
                menu.clicked(0, AbstractContainerMenu.getQuickcraftMask(1, 0), ClickType.QUICK_CRAFT, f.a);
                menu.clicked(menu.ghostCount() + 1, AbstractContainerMenu.getQuickcraftMask(1, 0), ClickType.QUICK_CRAFT, f.a);
                menu.clicked(-999, AbstractContainerMenu.getQuickcraftMask(2, 0), ClickType.QUICK_CRAFT, f.a);
                f.unchanged(before, menu, id + " player-target drag over ghost");
                menu.setCarried(sample.copy());
                before = f.owned(menu);
                // Start on an empty player slot: vanilla PICKUP_ALL scans every menu slot.
                menu.clicked(menu.ghostCount() + 2, 0, ClickType.PICKUP_ALL, f.a);
                f.unchanged(before, menu, id + " player-target collect-all");
                require(menu.getSlot(0).getItem().getCount() == 1, "inventory scan removed ghost display");
                require(!menu.canDragTo(menu.getSlot(0))
                        && !menu.canTakeItemForPickAll(sample, menu.getSlot(0)), "whole-menu scan guards include ghost");
                require(menu.getSlot(0).remove(64).isEmpty(), "ghost Slot.remove produced an owned stack");
                before = f.owned(menu);
                f.a.closeContainer();
                require(f.owned(f.a.containerMenu).equals(before), "closing menu produced ghost samples");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void wrongPlayerStaleClosedDistantSpectatorPermissionAndReplacedHostRejectMutation(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper, 30256)) {
            FilterMenu menu = openMenu(f.a, f.host);
            menu.setCarried(named(new ItemStack(Items.DIAMOND, 4), "authority sample"));
            CompoundTag before = f.saved();
            Map<String, Integer> owned = f.owned(menu);
            menu.clicked(0, 0, ClickType.PICKUP, f.b);
            require(before.equals(f.saved()), "wrong owner mutated menu");
            f.a.getAbilities().mayBuild = false;
            menu.clicked(0, 0, ClickType.PICKUP, f.a);
            require(before.equals(f.saved()), "mayBuild=false mutated menu");
            f.a.getAbilities().mayBuild = true;
            f.a.setGameMode(GameType.SPECTATOR);
            menu.clicked(0, 0, ClickType.PICKUP, f.a);
            require(before.equals(f.saved()), "spectator mutated menu");
            f.a.setGameMode(GameType.SURVIVAL);
            f.a.setPos(f.pos.getX() + 100, f.pos.getY(), f.pos.getZ());
            menu.clicked(0, 0, ClickType.PICKUP, f.a);
            require(!menu.stillValid(f.a) && before.equals(f.saved()), "distant player mutated menu");
            f.a.setPos(f.pos.getX() + 0.5, f.pos.getY() + 0.5, f.pos.getZ() + 0.5);
            f.a.containerMenu = f.a.inventoryMenu;
            menu.clicked(0, 0, ClickType.PICKUP, f.a);
            require(before.equals(f.saved()), "swapped current menu mutated host");
            f.a.containerMenu = menu;
            FilterMenu forged = new FilterMenu(menu.containerId, f.a.getInventory(), f.host.filter());
            forged.setCarried(new ItemStack(Items.EMERALD));
            forged.clicked(0, 0, ClickType.PICKUP, f.a);
            require(before.equals(f.saved()), "forged object with current container ID mutated host");
            f.unchanged(owned, menu, "denied authority paths");
            menu.setCarried(ItemStack.EMPTY);
            f.a.closeContainer();
            menu.setCarried(new ItemStack(Items.DIAMOND));
            menu.clicked(0, 0, ClickType.PICKUP, f.a);
            require(before.equals(f.saved()), "closed menu mutated host");
            FilterMenu current = openMenu(f.a, f.host);
            require(current.containerId != menu.containerId, "reopen must advance ordinary container ID");
            current.setCarried(new ItemStack(Items.EMERALD, 5));
            packet(f.a, menu.containerId, 0, ClickType.PICKUP, new ItemStack(Items.NETHERITE_BLOCK, 64));
            require(before.equals(f.saved()) && current.getCarried().is(Items.EMERALD)
                    && current.getCarried().getCount() == 5, "stale packet ID changed server state");
            MachineBlockEntity old = f.host;
            helper.getLevel().setBlockAndUpdate(f.pos, Blocks.STONE.defaultBlockState());
            current.clicked(0, 0, ClickType.PICKUP, f.a);
            require(old.isRemoved() && !current.stillValid(f.a)
                    && before.equals(old.filter().save(helper.getLevel().registryAccess())), "wrong host mutated old runtime");
            helper.getLevel().setBlockAndUpdate(f.pos, Blocks.AIR.defaultBlockState());
            f.host = placeMachine(helper, f.pos, 30256, Direction.EAST);
            require(f.host != old, "replacement must construct another host");
            current.clicked(0, 0, ClickType.PICKUP, f.a);
            require(f.host.filter().state().firstEmpty() == 0 && before.equals(old.filter().save(helper.getLevel().registryAccess())),
                    "stale host menu reached replacement");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void twoActorsBroadcastCopiedComponentsAndRejectStalePredictions(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper, 30258)) {
            FilterMenu a = openMenu(f.a, f.host);
            FilterMenu b = openMenu(f.b, f.host);
            Mirror seenA = new Mirror();
            Mirror seenB = new Mirror();
            a.setSynchronizer(seenA);
            b.setSynchronizer(seenB);
            ItemStack one = named(new ItemStack(Items.STONE, 23), "actor A full components");
            ItemStack two = named(new ItemStack(Items.DIRT, 17), "actor B full components");
            a.setCarried(one.copy());
            b.setCarried(two.copy());
            Map<String, Integer> beforeA = f.owned(a);
            Map<String, Integer> beforeB = f.owned(b);
            packet(f.a, a.containerId, 0, ClickType.PICKUP, new ItemStack(Items.NETHERITE_BLOCK, 64));
            b.broadcastChanges();
            require(ItemStack.matches(a.getCarried(), one), "untrusted predicted cursor became authoritative");
            expectMirror(seenA, a, 0);
            expectMirror(seenB, b, 0);
            require(Component.literal("actor A full components").equals(seenB.slots.get(0).get(DataComponents.CUSTOM_NAME)),
                    "second actor missed complete copied name components");
            packet(f.b, b.containerId, 1, ClickType.PICKUP, ItemStack.EMPTY);
            a.broadcastChanges();
            expectMirror(seenA, a, 1);
            expectMirror(seenB, b, 1);
            f.unchanged(beforeA, a, "actor A sequential updates");
            f.unchanged(beforeB, b, "actor B sequential updates");
            ItemStack captured = seenB.slots.get(0).copy();
            a.setCarried(named(one.copy(), "actor A next version"));
            packet(f.a, a.containerId, 0, ClickType.PICKUP, ItemStack.EMPTY);
            require(ItemStack.matches(seenB.slots.get(0), captured), "server edit mutated retained synchronized copy");
            b.broadcastChanges();
            expectMirror(seenB, b, 0);
            require(!ItemStack.matches(captured, seenB.slots.get(0)), "second actor did not receive changed components");
            f.host.filter().toggleInverted();
            f.host.filter().setFront(Direction.UP);
            f.host.filter().setSecond(Direction.EAST);
            a.broadcastChanges();
            b.broadcastChanges();
            require(seenA.data[0] == 1 && seenB.data[0] == 1
                    && seenA.data[1] == Direction.UP.get3DDataValue()
                    && seenB.data[2] == Direction.EAST.get3DDataValue(), "vanilla data slots missed inversion/facings");
        }
        helper.succeed();
    }

    private static void packet(ServerPlayer actor, int id, int slot, ClickType type, ItemStack predicted) {
        Int2ObjectOpenHashMap<ItemStack> prediction = new Int2ObjectOpenHashMap<>();
        prediction.put(slot, new ItemStack(Items.NETHERITE_BLOCK, 64));
        actor.connection.handleContainerClick(new ServerboundContainerClickPacket(id,
                actor.containerMenu.getStateId(), slot, 0, type, predicted.copy(), prediction));
    }

    private static ItemStack named(ItemStack stack, String name) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static CompoundTag marker(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
                .getCompound(FilterMenu.DISPLAY_TAG);
    }

    private static void expectMirror(Mirror seen, FilterMenu menu, int slot) {
        require(seen.slots.containsKey(slot) && ItemStack.matches(seen.slots.get(slot), menu.getSlot(slot).getItem())
                && seen.slots.get(slot).getCount() == 1, "synchronized ghost count/components differ at " + slot);
    }

    private static final class Mirror implements ContainerSynchronizer {
        final Map<Integer, ItemStack> slots = new HashMap<>();
        int[] data = new int[0];
        @Override public void sendInitialData(AbstractContainerMenu menu, NonNullList<ItemStack> values,
                ItemStack carried, int[] valuesData) {
            slots.clear();
            for (int i = 0; i < values.size(); i++) slots.put(i, values.get(i).copy());
            data = valuesData.clone();
        }
        @Override public void sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack stack) {
            slots.put(slot, stack.copy());
        }
        @Override public void sendCarriedChange(AbstractContainerMenu menu, ItemStack carried) { }
        @Override public void sendDataChange(AbstractContainerMenu menu, int index, int value) { data[index] = value; }
    }

    private static final class Fixture implements AutoCloseable {
        final GameTestHelper helper;
        final BlockPos pos;
        final BlockPos chestPos;
        final BlockPos drumPos;
        final ServerPlayer a;
        final ServerPlayer b;
        final ChestBlockEntity chest;
        MachineBlockEntity host;
        CompoundTag neighbor;

        Fixture(GameTestHelper helper, int id) {
            this.helper = helper;
            pos = helper.absolutePos(new BlockPos(1, 2, 1));
            chestPos = pos.east();
            drumPos = pos.north();
            host = placeMachine(helper, pos, id, Direction.EAST);
            host.filter().setFront(Direction.EAST);
            host.filter().setSecond(Direction.DOWN);
            helper.getLevel().setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
            require(helper.getLevel().getBlockEntity(chestPos) instanceof ChestBlockEntity, "native chest missing");
            chest = (ChestBlockEntity) helper.getLevel().getBlockEntity(chestPos);
            neighbor = chest.saveWithoutMetadata(helper.getLevel().registryAccess());
            a = player(helper, pos);
            b = player(helper, pos);
        }

        CompoundTag saved() { return host.filter().save(helper.getLevel().registryAccess()); }
        IItemHandler itemView() {
            IItemHandler result = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.WEST);
            require(result != null, "registered filter item capability missing");
            return result;
        }
        Map<String, Integer> owned(AbstractContainerMenu menu) {
            ServerPlayer owner = menu == b.containerMenu ? b : a;
            List<ItemStack> stacks = new ArrayList<>();
            for (int i = 0; i < owner.getInventory().getContainerSize(); i++) stacks.add(owner.getInventory().getItem(i));
            stacks.add(menu.getCarried());
            for (ItemEntity drop : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4))) {
                stacks.add(drop.getItem());
            }
            Map<String, Integer> result = new HashMap<>();
            for (ItemStack stack : stacks) if (!stack.isEmpty()) {
                String key = stack.copyWithCount(1).save(helper.getLevel().registryAccess()).toString();
                result.merge(key, stack.getCount(), Integer::sum);
            }
            return result;
        }
        void unchanged(Map<String, Integer> before, AbstractContainerMenu menu, String label) {
            require(before.equals(owned(menu)), label + ": real inventory/cursor/drop counts or components changed");
            require(neighbor.equals(chest.saveWithoutMetadata(helper.getLevel().registryAccess())),
                    label + ": adjacent real inventory changed");
        }
        @Override public void close() {
            a.containerMenu.setCarried(ItemStack.EMPTY);
            b.containerMenu.setCarried(ItemStack.EMPTY);
            closePlayer(a);
            closePlayer(b);
            chest.clearContent();
            helper.getLevel().setBlockAndUpdate(drumPos, Blocks.AIR.defaultBlockState());
            helper.getLevel().setBlockAndUpdate(chestPos, Blocks.AIR.defaultBlockState());
            helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }
}
