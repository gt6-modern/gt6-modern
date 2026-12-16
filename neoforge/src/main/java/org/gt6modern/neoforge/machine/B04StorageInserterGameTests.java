// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.covers.ShutterCoverBehavior;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.machine.storage.MassStorageState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/**
 * Actual registered 32751 clicks and its material-consumer chain. Actors are plain
 * ServerPlayers with in-process packet listeners, not PlayerList clients. This is
 * server-entry/survival evidence, not TCP join, disconnect or concurrent-client evidence.
 * Direct runtime writes below establish fixtures only; every tested deposit is a
 * ServerPlayerGameMode.useItemOn call on the registered source block.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04StorageInserterGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final String INSERTER = "gt6modern:machine/storage_item/32751";
    static final String BOX = "gt6modern:machine/storage_item/6996";
    private static final String MEDIUM = "gt6modern:transport/fluid_pipe/26142";
    private static final String QUADRUPLE = "gt6modern:transport/fluid_pipe/26145";

    static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    static MachineBlockEntity place(ServerLevel level, BlockPos pos, String id, Direction facing) {
        var supplier = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id));
        require(supplier != null, "missing registered machine " + id);
        level.setBlockAndUpdate(pos, supplier.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, facing));
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "missing machine at " + pos);
        return (MachineBlockEntity) level.getBlockEntity(pos);
    }

    static ServerPlayer player(ServerLevel level, BlockPos source) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "b04-inserter"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(source).add(0, 0, 1));
        require(player.getClass() == ServerPlayer.class && !player.isCreative() && !player.isSpectator(),
                "fixture must be a plain survival ServerPlayer");
        return player;
    }

    static void closePlayer(ServerPlayer player) {
        if (player.containerMenu != player.inventoryMenu) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
            player.closeContainer();
        }
        require(player.containerMenu == player.inventoryMenu, "ordinary menu close did not restore inventory menu");
        player.getInventory().clearContent();
        player.connection.getConnection().disconnect(Component.literal("GameTest fixture complete"));
        player.discard();
    }

    static InteractionResult click(ServerPlayer player, BlockPos source, Direction face, InteractionHand hand) {
        Vec3 center = Vec3.atCenterOf(source).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5));
        return player.gameMode.useItemOn(player, player.level(), player.getItemInHand(hand), hand,
                new BlockHitResult(center, face, source, false));
    }

    static ItemStack named(Item item, int count, String name) {
        ItemStack stack = new ItemStack(item, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static ItemStack item(String id) {
        Item found = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        require(found != Items.AIR, "missing registered item " + id);
        return new ItemStack(found);
    }

    private static ItemStack form(String material, String form, int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, count);
    }

    private static ItemStack tool(String role) {
        ItemStack stack = item("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"),
                MaterialId.gt6Modern("spruce"), 100_000, 5_000, 0, 0, 0, "default"));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("inserter " + role));
        return stack;
    }

    private static SideAttachment filter(String itemId) {
        return Gt6Attachments.ITEM_FILTER.interact(AttachmentSide.NORTH,
                Gt6Attachments.ITEM_FILTER.defaultAttachment(),
                AttachmentInteraction.configure(NamespacedId.parse(itemId), 0, 0, false)).attachment();
    }

    /** Small holder-local fixture, preserving every touched block and cleaning no other test's region. */
    private static final class Fixture implements AutoCloseable {
        final ServerLevel level;
        final BlockPos source;
        final BlockPos column;
        final ServerPlayer actor;
        final Map<BlockPos, BlockState> original = new LinkedHashMap<>();
        boolean closed;

        Fixture(GameTestHelper helper) { this(helper.getLevel(), helper.absolutePos(new BlockPos(3, 2, 2))); }
        Fixture(ServerLevel level, BlockPos source) {
            this.level = level;
            this.source = source;
            this.column = source.south();
            set(column.below(), Blocks.STONE.defaultBlockState());
            machine(source, INSERTER, Direction.WEST);
            actor = player(level, source);
        }
        void remember(BlockPos pos) { original.putIfAbsent(pos.immutable(), level.getBlockState(pos)); }
        void set(BlockPos pos, BlockState state) { remember(pos); level.setBlockAndUpdate(pos, state); }
        MachineBlockEntity machine(BlockPos pos, String id, Direction facing) {
            remember(pos);
            return place(level, pos, id, facing);
        }
        MachineBlockEntity storage(Direction side) {
            return machine(column.relative(side), BOX, side.getOpposite());
        }
        void held(ItemStack stack) { actor.setItemInHand(InteractionHand.MAIN_HAND, stack); }
        void use() { require(click(actor, source, Direction.SOUTH, InteractionHand.MAIN_HAND).consumesAction(),
                "registered inserter did not consume main-hand click"); }
        @Override public void close() {
            if (closed) return;
            closed = true;
            closePlayer(actor);
            List<BlockPos> positions = new ArrayList<>(original.keySet());
            for (BlockPos pos : positions) {
                if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
                    if (machine.massStorage() != null) machine.massStorage().discardForExplosion();
                    for (AttachmentSide side : AttachmentSide.values()) machine.attachments().remove(side);
                } else if (level.getBlockEntity(pos) instanceof Container container) container.clearContent();
            }
            for (int i = positions.size() - 1; i >= 0; i--) {
                BlockPos pos = positions.get(i);
                level.setBlockAndUpdate(pos, original.get(pos));
            }
        }
    }

    private static void seed(MachineBlockEntity storage, ItemStack stack) {
        require(storage.massStorage().insert(stack, false).isEmpty(), "fixture seed was rejected");
    }

    @GameTest(template = TEMPLATE)
    public static void manualHandThenBulkUsesOnlyMainInventoryNineThroughThirtyFive(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var storage = f.storage(Direction.SOUTH);
            f.held(new ItemStack(Items.STONE, 7));
            f.actor.getInventory().setItem(1, new ItemStack(Items.STONE, 13));
            f.actor.getInventory().setItem(9, new ItemStack(Items.STONE, 11));
            f.actor.getInventory().setItem(35, new ItemStack(Items.STONE, 3));
            f.actor.getInventory().setItem(36, new ItemStack(Items.IRON_BOOTS));
            f.actor.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.STONE, 17));
            f.use();
            require(f.actor.getMainHandItem().isEmpty() && storage.massStorage().wholeCount() == 7, "held deposit quantity");
            require(f.actor.getInventory().getItem(9).getCount() == 11, "held mode swept inventory");
            f.use();
            require(storage.massStorage().wholeCount() == 21, "bulk must include both slot 9 and slot 35");
            require(f.actor.getInventory().getItem(9).isEmpty() && f.actor.getInventory().getItem(35).isEmpty(), "bulk remainder");
            require(f.actor.getInventory().getItem(1).getCount() == 13, "bulk touched hotbar");
            require(f.actor.getInventory().getItem(36).is(Items.IRON_BOOTS), "bulk touched armor");
            require(f.actor.getOffhandItem().getCount() == 17, "bulk touched offhand");
            f.actor.getInventory().setItem(9, new ItemStack(Items.STONE, 5));
            click(f.actor, f.source, Direction.SOUTH, InteractionHand.OFF_HAND);
            require(storage.massStorage().wholeCount() == 21 && f.actor.getInventory().getItem(9).getCount() == 5,
                    "offhand triggered a deposit or second bulk pass");
            f.use(); f.use();
            require(storage.massStorage().wholeCount() == 26, "repeat duplicated or lost items");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void matchingAndRetainedZeroFiltersPrecedeEncounteredEmptyStorage(GameTestHelper helper) {
        for (boolean retainedZero : new boolean[]{false, true}) {
            try (Fixture f = new Fixture(helper)) {
                var earlyEmpty = f.storage(Direction.SOUTH);
                var matching = f.storage(Direction.WEST);
                seed(matching, new ItemStack(Items.STONE));
                if (retainedZero) require(matching.massStorage().extract(1, false).getCount() == 1, "seed extraction");
                require(matching.massStorage().filterStack().is(Items.STONE), "retained-zero filter missing");
                f.held(new ItemStack(Items.STONE, 12)); f.use();
                require(matching.massStorage().wholeCount() == (retainedZero ? 12 : 13), "matching filter did not win");
                require(earlyEmpty.massStorage().wholeCount() == 0 && earlyEmpty.massStorage().filterStack().isEmpty(),
                        "deferred empty store stole matching items");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fullMatchingStoreSpillsToDeferredStoresInEncounterOrder(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var earlyEmpty = f.storage(Direction.SOUTH);
            var matching = f.storage(Direction.WEST);
            var laterEmpty = f.storage(Direction.EAST);
            int capacity = matching.massStorage().capacity();
            seed(matching, new ItemStack(Items.STONE, capacity - 2));
            f.actor.getInventory().setItem(9, new ItemStack(Items.STONE, 7));
            f.actor.getInventory().setItem(10, new ItemStack(Items.DIRT, 9));
            f.use();
            require(matching.massStorage().wholeCount() == capacity, "matching capacity");
            require(earlyEmpty.massStorage().filterStack().is(Items.STONE) && earlyEmpty.massStorage().wholeCount() == 5,
                    "first empty did not receive exact stone remainder");
            require(laterEmpty.massStorage().filterStack().is(Items.DIRT) && laterEmpty.massStorage().wholeCount() == 9,
                    "later empty did not receive later identity");
            require(f.actor.getInventory().getItem(9).isEmpty() && f.actor.getInventory().getItem(10).isEmpty(), "bulk leftovers");
            f.use();
            require(matching.massStorage().wholeCount() + earlyEmpty.massStorage().wholeCount() == capacity + 5,
                    "duplicate deferred encounters changed total");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void nonautomaticItemsAreRetainedEvenWithMatchingFiltersButManualInsertionWorks(GameTestHelper helper) {
        List<ItemStack> forbidden = List.of(new ItemStack(Items.ARROW, 4), new ItemStack(Items.SPECTRAL_ARROW, 4),
                new ItemStack(Items.FIRE_CHARGE, 4), new ItemStack(Items.TORCH, 4), new ItemStack(Items.SOUL_TORCH, 4),
                form("lead", "bullet_gt_small", 1));
        for (ItemStack candidate : forbidden) {
            try (Fixture f = new Fixture(helper)) {
                var storage = f.storage(Direction.SOUTH);
                seed(storage, candidate.copyWithCount(1));
                f.actor.getInventory().setItem(9, candidate.copy());
                f.use();
                require(storage.massStorage().wholeCount() == 1 && f.actor.getInventory().getItem(9).getCount() == candidate.getCount(),
                        "automatic exclusion ignored for " + candidate);
                f.actor.getInventory().setItem(9, ItemStack.EMPTY);
                f.held(candidate.copy()); f.use();
                require(storage.massStorage().wholeCount() == 1 + candidate.getCount() && f.actor.getMainHandItem().isEmpty(),
                        "manual insertion incorrectly inherited automatic exclusion");
            }
        }
        for (Item eligible : List.of(Items.REDSTONE_TORCH, Items.EGG, Items.SNOWBALL)) {
            try (Fixture f = new Fixture(helper)) {
                var storage = f.storage(Direction.SOUTH);
                f.actor.getInventory().setItem(9, new ItemStack(eligible, 4)); f.use();
                require(storage.massStorage().wholeCount() == 4 && storage.massStorage().filterStack().is(eligible),
                        "unrelated torch/projectile was blanket-excluded");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void maxOneNeedsAnExistingFilterOnlyInAutomaticMode(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var storage = f.storage(Direction.SOUTH);
            ItemStack sword = named(Items.IRON_SWORD, 1, "single item");
            f.actor.getInventory().setItem(9, sword.copy()); f.use();
            require(storage.massStorage().filterStack().isEmpty() && f.actor.getInventory().getItem(9).getCount() == 1,
                    "max-one bootstrapped an empty automatic filter");
            f.actor.getInventory().setItem(9, ItemStack.EMPTY);
            f.held(sword.copy()); f.use();
            require(storage.massStorage().wholeCount() == 1 && f.actor.getMainHandItem().isEmpty(), "manual max-one insertion");
            require(storage.massStorage().extract(1, false).getCount() == 1, "clear retained filter fixture");
            f.actor.getInventory().setItem(9, sword.copy()); f.use();
            require(storage.massStorage().wholeCount() == 1 && f.actor.getInventory().getItem(9).isEmpty(),
                    "retained max-one filter rejected automatic compatible item");
        }
        // Each slot rechecks the current filter: incompatible later items are retained after the first creates it.
        try (Fixture f = new Fixture(helper)) {
            var storage = f.storage(Direction.SOUTH);
            f.actor.getInventory().setItem(9, new ItemStack(Items.STONE, 3));
            f.actor.getInventory().setItem(10, new ItemStack(Items.DIRT, 5));
            f.actor.getInventory().setItem(11, new ItemStack(Items.STONE, 7));
            f.use();
            require(storage.massStorage().wholeCount() == 10 && storage.massStorage().filterStack().is(Items.STONE),
                    "later slot failed to see newly established filter or stopped after rejected dirt");
            require(f.actor.getInventory().getItem(10).getCount() == 5, "incompatible later identity lost");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void componentsAndPartialCapacityPreserveExactRemainderWithoutEntities(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var storage = f.storage(Direction.SOUTH);
            ItemStack matching = named(Items.STONE, 7, "same item, exact components");
            seed(storage, matching.copyWithCount(storage.massStorage().capacity() - 3));
            f.held(named(Items.STONE, 7, "different components")); f.use();
            require(f.actor.getMainHandItem().getCount() == 7 && storage.massStorage().wholeCount() == storage.massStorage().capacity() - 3,
                    "same item with different components merged");
            f.held(matching.copy()); f.use();
            require(f.actor.getMainHandItem().getCount() == 4 && ItemStack.isSameItemSameComponents(f.actor.getMainHandItem(), matching),
                    "partial accepted quantity/components incorrect");
            require(storage.massStorage().wholeCount() == storage.massStorage().capacity(), "capacity overflow");
            f.use();
            require(f.actor.getMainHandItem().getCount() == 4, "repeat debited remainder twice");
            require(f.level.getEntitiesOfClass(ItemEntity.class, new AABB(f.source).inflate(3)).isEmpty(),
                    "click unexpectedly created loose item entities");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void convertedFormsRetainExactMaterialUnitsIncludingPartialResidue(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var storage = f.storage(Direction.SOUTH);
            seed(storage, form("copper", "ingot", 1));
            f.held(form("copper", "nugget", 10)); f.use();
            long unit = MaterialAmount.UNITS_PER_WHOLE;
            require(f.actor.getMainHandItem().isEmpty(), "converted input remained");
            require(storage.massStorage().wholeCount() == 2 && storage.massStorage().partialUnits() == unit / 9,
                    "ten nuggets must leave one ingot and one nugget's partial units");
            require(storage.massStorage().wholeCount() * unit + storage.massStorage().partialUnits() == unit + 10 * (unit / 9),
                    "material-unit conservation failed");
            f.held(form("copper", "nugget", 8)); f.use();
            require(storage.massStorage().wholeCount() == 3 && storage.massStorage().partialUnits() == 0, "partial normalization");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void inserterUsesExistingOverflowOutputAndConservesAllThreeOwners(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var storage = f.storage(Direction.SOUTH);
            BlockPos below = storage.getBlockPos().below();
            f.set(below, Blocks.CHEST.defaultBlockState());
            Container chest = (Container) f.level.getBlockEntity(below);
            seed(storage, new ItemStack(Items.STONE, storage.massStorage().capacity()));
            storage.massStorage().setMode(MassStorageState.MODE_OVERFLOW);
            f.held(new ItemStack(Items.STONE, 19)); f.use();
            int downstream = 0;
            for (int slot = 0; slot < chest.getContainerSize(); slot++) downstream += chest.getItem(slot).getCount();
            require(downstream == 19 && storage.massStorage().wholeCount() == storage.massStorage().capacity()
                    && f.actor.getMainHandItem().isEmpty(), "overflow did not preserve storage/player/downstream total");
            f.use();
            int repeated = 0;
            for (int slot = 0; slot < chest.getContainerSize(); slot++) repeated += chest.getItem(slot).getCount();
            require(repeated == 19, "repeat created downstream duplicates");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, skyAccess = true)
    public static void realFloorCarpetCollisionFacingAndSevenHeightRules(GameTestHelper helper) {
        for (BlockState floor : List.of(Blocks.STONE.defaultBlockState(), Blocks.OAK_SLAB.defaultBlockState(),
                Blocks.OAK_STAIRS.defaultBlockState())) {
            try (Fixture f = new Fixture(helper)) {
                f.set(f.column.below(), floor);
                f.set(f.column, Blocks.WHITE_CARPET.defaultBlockState());
                var storage = f.storage(Direction.SOUTH);
                f.held(new ItemStack(Items.STONE, 2)); f.use();
                require(storage.massStorage().wholeCount() == 2, "source floor predicate or carpet transparency failed for " + floor);
            }
        }
        for (int height : new int[]{1, 7, 8}) {
            try (Fixture f = new Fixture(helper)) {
                var storage = f.machine(f.column.south().above(height - 1), BOX, Direction.NORTH);
                f.held(new ItemStack(Items.STONE, 2)); f.use();
                require(storage.massStorage().wholeCount() == (height <= 7 ? 2 : 0), "vertical scan bound at " + height);
                require(f.actor.getMainHandItem().getCount() == (height <= 7 ? 0 : 2), "height remainder");
            }
        }
        try (Fixture f = new Fixture(helper)) {
            var high = f.machine(f.column.south().above(2), BOX, Direction.NORTH);
            f.set(f.column.above(), Blocks.OAK_SLAB.defaultBlockState());
            f.held(new ItemStack(Items.STONE, 2)); f.use();
            require(high.massStorage().wholeCount() == 0 && f.actor.getMainHandItem().getCount() == 2,
                    "non-carpet collision did not stop before higher neighbors");
        }
        try (Fixture f = new Fixture(helper)) {
            var wrong = f.machine(f.column.south(), BOX, Direction.SOUTH);
            f.set(f.column.west(), Blocks.CHEST.defaultBlockState());
            f.held(new ItemStack(Items.STONE, 2)); f.use();
            require(wrong.massStorage().wholeCount() == 0 && f.actor.getMainHandItem().getCount() == 2,
                    "wrong-facing storage or ordinary chest accepted");
            Container chest = (Container) f.level.getBlockEntity(f.column.west());
            require(chest.isEmpty(), "ordinary chest was treated as MassStorage");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void allSixClickedFacesChooseTheirOwnSeedRatherThanVisualFacing(GameTestHelper helper) {
        for (Direction face : Direction.values()) {
            try (Fixture f = new Fixture(helper)) {
                BlockPos seed = f.source.relative(face);
                if (face != Direction.UP) f.set(seed.below(), Blocks.STONE.defaultBlockState());
                Direction side = face.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
                var target = f.machine(seed.relative(side), BOX, side.getOpposite());
                f.held(new ItemStack(Items.DIAMOND, 3));
                require(click(f.actor, f.source, face, InteractionHand.MAIN_HAND).consumesAction(), "unconsumed face " + face);
                require(target.massStorage().wholeCount() == 3 && f.actor.getMainHandItem().isEmpty(),
                        "clicked seed was not used for " + face);
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void realNeighborOrderIsNorthSouthWestEastAndLowerHeightsWin(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            BlockPos seed = f.source.above();
            List<MachineBlockEntity> peers = new ArrayList<>();
            for (Direction side : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
                MachineBlockEntity peer = f.machine(seed.relative(side), BOX, side.getOpposite());
                seed(peer, new ItemStack(Items.DIAMOND));
                peers.add(peer);
            }
            MachineBlockEntity higher = f.machine(seed.above().north(), BOX, Direction.SOUTH);
            seed(higher, new ItemStack(Items.DIAMOND));
            for (int first = 0; first < peers.size(); first++) {
                f.held(new ItemStack(Items.DIAMOND, 3));
                click(f.actor, f.source, Direction.UP, InteractionHand.MAIN_HAND);
                require(peers.get(first).massStorage().wholeCount() == 4, "wrong horizontal neighbor order at " + first);
                for (int later = first + 1; later < peers.size(); later++) {
                    require(peers.get(later).massStorage().wholeCount() == 1, "later neighbor won before " + first);
                }
                require(higher.massStorage().wholeCount() == 1, "higher store preceded lower neighbors");
                peers.get(first).massStorage().setMode(MassStorageState.MODE_SEALED);
            }
            f.held(new ItemStack(Items.DIAMOND, 3));
            click(f.actor, f.source, Direction.UP, InteractionHand.MAIN_HAND);
            require(higher.massStorage().wholeCount() == 4, "higher store not reached after lower denials");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void distantCorridorUsesMarkersAndStopsAtTheFirstBrokenDirection(GameTestHelper helper) {
        // Separate from the official marker and all neighboring 7x7 templates.
        try (Fixture f = new Fixture(helper.getLevel(), new BlockPos(2_410_008, 220, 2_410_008))) {
            for (int x = 1; x <= 49; x++) {
                f.set(f.column.offset(x, -1, 0), Blocks.STONE.defaultBlockState());
                f.machine(f.source.offset(x, 0, 0), INSERTER, Direction.NORTH);
            }
            var distant = f.machine(f.column.offset(49, 0, 1), BOX, Direction.NORTH);
            require(f.actor.distanceToSqr(Vec3.atCenterOf(distant.getBlockPos())) > 64, "fixture target must exceed eight blocks");
            f.held(new ItemStack(Items.DIAMOND, 5)); f.use();
            require(distant.massStorage().wholeCount() == 5 && f.actor.getMainHandItem().isEmpty(),
                    "bounded corridor rejected a valid remote target");
            // A wrong-facing store is not a marker and cannot keep this direction alive.
            f.machine(f.source.offset(10, 0, 0), BOX, Direction.NORTH);
            f.held(new ItemStack(Items.DIAMOND, 7)); f.use();
            require(distant.massStorage().wholeCount() == 5 && f.actor.getMainHandItem().getCount() == 7,
                    "wrong-facing storage kept a dead direction alive");
            f.machine(f.source.offset(10, 0, 0), INSERTER, Direction.NORTH);
            // The ray must not resume beyond a gap even though later marker columns remain intact.
            f.set(f.column.offset(10, -1, 0), Blocks.AIR.defaultBlockState());
            f.held(new ItemStack(Items.DIAMOND, 7)); f.use();
            require(distant.massStorage().wholeCount() == 5 && f.actor.getMainHandItem().getCount() == 7,
                    "ray jumped over missing floor");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void targetFrontFilterShutterAndSealGatesAreRespected(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var target = f.storage(Direction.SOUTH);
            target.attachments().install(AttachmentSide.NORTH, filter("minecraft:dirt"));
            f.held(new ItemStack(Items.STONE, 7)); f.use();
            require(target.massStorage().wholeCount() == 0 && f.actor.getMainHandItem().getCount() == 7, "rejecting front filter bypassed");
            target.attachments().remove(AttachmentSide.NORTH);
            target.attachments().install(AttachmentSide.NORTH, filter("minecraft:stone"));
            f.use();
            require(target.massStorage().wholeCount() == 7 && f.actor.getMainHandItem().isEmpty(), "matching front filter blocked");
            target.attachments().remove(AttachmentSide.NORTH);
            target.attachments().install(AttachmentSide.NORTH, Gt6Attachments.SHUTTER.defaultAttachment()
                    .withState(AttachmentFields.of(ShutterCoverBehavior.MODE_FIELD, "inverted")));
            f.held(new ItemStack(Items.STONE, 3)); f.use();
            require(target.massStorage().wholeCount() == 7 && f.actor.getMainHandItem().getCount() == 3, "closed shutter bypassed");
            target.attachments().remove(AttachmentSide.NORTH);
            target.attachments().install(AttachmentSide.NORTH, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment());
            f.use();
            require(target.massStorage().wholeCount() == 10, "transparent cover incorrectly blocks insertion");
            target.massStorage().setMode(MassStorageState.MODE_SEALED);
            f.held(new ItemStack(Items.STONE, 4)); f.use();
            require(target.massStorage().wholeCount() == 10 && f.actor.getMainHandItem().getCount() == 4, "sealed target accepted");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void loadedTargetOutsideWorldBorderDeniesOnlyTargetPermission(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var source = (MachineBlockEntity) f.level.getBlockEntity(f.source);
            var target = f.storage(Direction.SOUTH);
            ItemStack identity = named(Items.DIAMOND, 1, "target permission identity");
            seed(target, identity.copyWithCount(5));
            long partialBefore = target.massStorage().partialUnits();
            f.held(identity.copyWithCount(7));
            WorldBorder border = f.level.getWorldBorder();
            WorldBorder.Settings original = border.createSettings();
            try {
                // ServerLevel.mayInteract uses real border bounds even on GameTestServer,
                // whose base server implementation has no dedicated spawn protection.
                // The source and its scan column remain inside; only the loaded target is outside.
                // This entire mutation and restoration is synchronous: no tick runs with this border.
                border.setCenter(f.source.getX() + 0.5, target.getBlockPos().getZ() - 2.0);
                border.setSize(4.0);
                var targetChunk = f.level.getChunkSource().getChunkNow(
                        target.getBlockPos().getX() >> 4, target.getBlockPos().getZ() >> 4);
                require(targetChunk != null && targetChunk.getBlockEntities().get(target.getBlockPos()) == target
                                && !target.isRemoved(), "permission fixture target must remain current and FULL");
                require(f.level.mayInteract(f.actor, f.source) && source.canUseStorage(f.actor),
                        "world-border fixture must allow the initiating source");
                require(!f.level.mayInteract(f.actor, target.getBlockPos()),
                        "real platform permission must reject only the target");
                f.use();
                require(target.massStorage().wholeCount() == 5
                                && target.massStorage().partialUnits() == partialBefore
                                && ItemStack.isSameItemSameComponents(target.massStorage().filterStack(), identity),
                        "denied target permission changed stored count, partial units or components");
                require(f.actor.getMainHandItem().getCount() == 7
                                && ItemStack.isSameItemSameComponents(f.actor.getMainHandItem(), identity),
                        "denied target permission debited or changed the held stack");
            } finally {
                border.applySettings(original);
            }
            require(f.level.mayInteract(f.actor, f.source) && f.level.mayInteract(f.actor, target.getBlockPos()),
                    "restored world border did not restore both platform permissions");
            f.use();
            require(target.massStorage().wholeCount() == 12 && f.actor.getMainHandItem().isEmpty(),
                    "restored target permission must admit the exact previously rejected seven items");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void heldCoverDepositsInsteadOfInstallingAndSavedCoverCanBeRemoved(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var target = f.storage(Direction.SOUTH);
            var source = (MachineBlockEntity) f.level.getBlockEntity(f.source);
            for (AttachmentSide side : AttachmentSide.values()) require(!source.canInstallAttachment(side), "inserter allows new cover " + side);
            f.held(new ItemStack(Gt6Items.ITEM_FILTER_COVER.get(), 2)); f.use();
            require(source.attachments().attachment(AttachmentSide.SOUTH).isEmpty(), "held cover installed on inserter");
            require(target.massStorage().wholeCount() == 2 && target.massStorage().filterStack().is(Gt6Items.ITEM_FILTER_COVER.get()),
                    "held cover did not enter storage as ordinary manual item");
            // Model an existing save, where covers were legal on the pre-inserter placeholder.
            source.attachments().install(AttachmentSide.SOUTH, Gt6Attachments.ITEM_FILTER.defaultAttachment());
            var saved = source.saveWithFullMetadata(f.level.registryAccess());
            source.attachments().remove(AttachmentSide.SOUTH);
            source.loadWithComponents(saved, f.level.registryAccess());
            require(source.attachments().attachment(AttachmentSide.SOUTH).isPresent(), "saved cover not restored");
            f.actor.getInventory().setItem(9, new ItemStack(Items.DIRT, 5));
            f.held(new ItemStack(Items.STONE)); f.use();
            require(f.actor.getMainHandItem().getCount() == 1 && target.massStorage().wholeCount() == 2,
                    "existing cover configuration lost priority to insertion");
            f.held(ItemStack.EMPTY);
            f.actor.setShiftKeyDown(true);
            click(f.actor, f.source, Direction.SOUTH, InteractionHand.MAIN_HAND);
            f.actor.setShiftKeyDown(false);
            require(source.attachments().attachment(AttachmentSide.SOUTH).isEmpty(), "saved cover manual removal failed");
            int returned = 0;
            for (ItemStack stack : f.actor.getInventory().items) if (stack.is(Gt6Items.ITEM_FILTER_COVER.get())) returned += stack.getCount();
            require(returned == 1 && f.actor.getInventory().getItem(9).getCount() == 5,
                    "saved-cover removal must return one item without running bulk insertion");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void serverAuthorityRejectsFakeSpectatorNoBuildAndDistantActors(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var target = f.storage(Direction.SOUTH);
            var fake = new net.neoforged.neoforge.common.util.FakePlayer(f.level,
                    new GameProfile(UUID.randomUUID(), "inserter-denied"));
            fake.setGameMode(GameType.SURVIVAL);
            fake.setPos(f.actor.position());
            fake.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 5));
            click(fake, f.source, Direction.SOUTH, InteractionHand.MAIN_HAND);
            require(target.massStorage().wholeCount() == 0 && fake.getMainHandItem().getCount() == 5, "FakePlayer was admitted");
            fake.discard();
            f.held(new ItemStack(Items.DIAMOND, 5));
            f.actor.setGameMode(GameType.SPECTATOR);
            click(f.actor, f.source, Direction.SOUTH, InteractionHand.MAIN_HAND);
            require(target.massStorage().wholeCount() == 0 && f.actor.getMainHandItem().getCount() == 5, "spectator admitted");
            f.actor.setGameMode(GameType.SURVIVAL);
            f.actor.getAbilities().mayBuild = false;
            click(f.actor, f.source, Direction.SOUTH, InteractionHand.MAIN_HAND);
            require(target.massStorage().wholeCount() == 0 && f.actor.getMainHandItem().getCount() == 5, "no-build admitted");
            f.actor.getAbilities().mayBuild = true;
            f.actor.setPos(Vec3.atCenterOf(f.source).add(20, 0, 0));
            click(f.actor, f.source, Direction.SOUTH, InteractionHand.MAIN_HAND);
            require(target.massStorage().wholeCount() == 0 && f.actor.getMainHandItem().getCount() == 5, "distant source actor admitted");
            f.actor.setPos(Vec3.atCenterOf(f.source).add(0, 0, 2));
            f.use();
            require(target.massStorage().wholeCount() == 5 && f.actor.getMainHandItem().isEmpty(), "plain survival actor rejected");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void twoPlainServerPlayersSeriallyConserveNearFullStorage(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var target = f.storage(Direction.SOUTH);
            seed(target, new ItemStack(Items.DIAMOND, target.massStorage().capacity() - 5));
            ServerPlayer second = player(f.level, f.source);
            try {
                f.held(new ItemStack(Items.DIAMOND, 3));
                second.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 4));
                f.use();
                click(second, f.source, Direction.SOUTH, InteractionHand.MAIN_HAND);
                require(f.actor.getMainHandItem().isEmpty() && second.getMainHandItem().getCount() == 2, "serial exact player remainders");
                require(target.massStorage().wholeCount() == target.massStorage().capacity(), "serial capacity exceeded");
                click(second, f.source, Direction.SOUTH, InteractionHand.MAIN_HAND);
                f.use();
                require(second.getMainHandItem().getCount() == 2 && target.massStorage().wholeCount() == target.massStorage().capacity(),
                        "serial repeat debited twice");
            } finally { closePlayer(second); }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 3000, batch = "b04_storage_inserter_acquisition")
    public static void fourNaturalWeldersSupplyPackingAndSurvivalInserterCraftPlacementAndUse(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { f.close(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { f.close(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { f.close(); }
        });
        List<MachineBlockEntity> welders = new ArrayList<>();
        try {
            for (BlockPos relative : List.of(new BlockPos(1, 2, 1), new BlockPos(5, 2, 1),
                    new BlockPos(1, 2, 5), new BlockPos(5, 2, 5))) {
                welders.add(f.machine(helper.absolutePos(relative), "gt6modern:machine/basic_processing/20333", Direction.NORTH));
            }
            f.set(f.source, Blocks.AIR.defaultBlockState());
            f.set(f.source.below(), Blocks.STONE.defaultBlockState());
            f.storage(Direction.SOUTH);
        } catch (RuntimeException failure) {
            f.close();
            throw failure;
        }
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (MachineBlockEntity welder : welders) {
                require(welder.itemHandler(Direction.UP).insertItem(0, form("steel", "plate_curved", 12), false).isEmpty(),
                        "Welder did not admit twelve real curved steel plates");
                // Four source cycles each cost 576 ticks * LU16; 72 packets of 512 are exact.
                var energy = welder.nativeEnergyHandler(Direction.UP).receive(
                        new EnergyPacket(EnergyTypeId.gt6Modern("light"), 512, 72), false);
                require(energy.acceptedPackets() == 72, "Welder did not accept exact source LU budget");
                welder.basicProcessing().setRecipeSelector(3);
            }
        }).thenIdle(4 * 576 + 10).thenExecute(() -> {
            List<ItemStack> mediumPipes = new ArrayList<>();
            for (MachineBlockEntity welder : welders) {
                var inputs = welder.itemHandler(Direction.UP);
                int unconsumed = 0;
                for (int slot = 0; slot < inputs.getSlots(); slot++) unconsumed += inputs.getStackInSlot(slot).getCount();
                require(unconsumed == 0, "natural Welder cycles left curved plates");
                var outputs = welder.itemHandler(Direction.DOWN);
                int count = 0;
                for (int slot = 0; slot < outputs.getSlots(); slot++) {
                    ItemStack stack = outputs.getStackInSlot(slot);
                    if (stack.isEmpty()) continue;
                    require(stack.is(item(MEDIUM).getItem()), "Welder produced wrong pipe identity");
                    count += stack.getCount();
                }
                require(count == 4, "each real Welder must produce four medium26142 pipes, got " + count);
                for (int slot = 0; slot < outputs.getSlots(); slot++) {
                    while (!outputs.getStackInSlot(slot).isEmpty()) {
                        ItemStack extracted = outputs.extractItem(slot, 1, false);
                        require(extracted.getCount() == 1 && extracted.is(item(MEDIUM).getItem()), "real medium extraction failed");
                        mediumPipes.add(extracted);
                    }
                }
            }
            require(mediumPipes.size() == 16, "four natural Welders must supply sixteen mediums");
            BlockPos table = helper.absolutePos(new BlockPos(3, 2, 5));
            f.set(table, Blocks.CRAFTING_TABLE.defaultBlockState());
            f.actor.setPos(Vec3.atCenterOf(table).add(0, 0, -1));
            CraftingMenu menu = new CraftingMenu(0, f.actor.getInventory(), ContainerLevelAccess.create(f.level, table));
            f.actor.containerMenu = menu;
            List<ItemStack> quadruples = new ArrayList<>();
            for (int craft = 0; craft < 4; craft++) {
                int[] slots = {0, 1, 3, 4};
                for (int i = 0; i < slots.length; i++) menu.getSlot(slots[i] + 1).set(mediumPipes.get(craft * 4 + i));
                menu.clicked(0, 0, ClickType.PICKUP, f.actor);
                ItemStack result = menu.getCarried();
                require(result.getCount() == 1 && result.is(item(QUADRUPLE).getItem()), "packing menu did not produce steel quadruple26145");
                quadruples.add(result.copy());
                menu.setCarried(ItemStack.EMPTY);
                for (int slot = 1; slot <= 9; slot++) require(menu.getSlot(slot).getItem().isEmpty(), "packing did not consume exactly four mediums");
            }
            var holder = GameTestAssertions.present(f.level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b04/storage_inserter")), "storage inserter recipe");
            require(holder.value() instanceof SourceCraftingRecipe, "generated inserter recipe has wrong serializer");
            SourceCraftingRecipe recipe = (SourceCraftingRecipe) holder.value();
            require(recipe.pattern().equals(List.of("PhP", "SDE", "PwP")) && !recipe.mirrored(), "source153 pattern/mirror mismatch");
            require(recipe.source().get("legacyPath").equals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java")
                    && recipe.source().get("legacyLines").equals("153"), "source153 provenance mismatch");
            ItemStack hammer = tool("hardhammer");
            ItemStack wrench = tool("wrench");
            ItemStack expectedHammer = hammer.copy();
            ToolItemStateAdapter.write(expectedHammer, GameTestAssertions.present(GameTestAssertions.present(ToolItemStateAdapter.read(hammer), "read hammer tool state").use(400, true), "use hammer tool state"));
            ItemStack expectedWrench = wrench.copy();
            ToolItemStateAdapter.write(expectedWrench, GameTestAssertions.present(GameTestAssertions.present(ToolItemStateAdapter.read(wrench), "read wrench tool state").use(800, true), "use wrench tool state"));
            ItemStack[] grid = {quadruples.get(0), hammer, quadruples.get(1), form("sapphire", "gem", 1),
                    new ItemStack(Items.DIAMOND), new ItemStack(Items.EMERALD), quadruples.get(2), wrench, quadruples.get(3)};
            for (int slot = 0; slot < grid.length; slot++) menu.getSlot(slot + 1).set(grid[slot]);
            menu.clicked(0, 0, ClickType.PICKUP, f.actor);
            ItemStack acquired = menu.getCarried().copy();
            require(acquired.getCount() == 1 && acquired.is(item(INSERTER).getItem()), "survival menu did not craft actual32751");
            menu.setCarried(ItemStack.EMPTY);
            for (int slot = 0; slot < 9; slot++) {
                if (slot != 1 && slot != 7) require(menu.getSlot(slot + 1).getItem().isEmpty(), "inserter ingredient not consumed at " + slot);
            }
            require(menu.getSlot(2).getItem().getCount() == 1 && ItemStack.isSameItemSameComponents(menu.getSlot(2).getItem(), expectedHammer),
                    "hardhammer remainder must preserve components and use exactly400 raw wear");
            require(menu.getSlot(8).getItem().getCount() == 1 && ItemStack.isSameItemSameComponents(menu.getSlot(8).getItem(), expectedWrench),
                    "wrench remainder must preserve components and use exactly800 raw wear");
            f.actor.closeContainer();
            require(f.actor.containerMenu == f.actor.inventoryMenu, "crafting removal did not reset assigned menu");
            f.actor.setPos(Vec3.atCenterOf(f.source).add(0, 0, 2));
            f.held(acquired);
            require(click(f.actor, f.source.below(), Direction.UP, InteractionHand.MAIN_HAND).consumesAction(), "acquired inserter placement failed");
            require(f.level.getBlockState(f.source).getBlock() == Gt6Blocks.machineBlocks().get(ResourceLocation.parse(INSERTER)).get()
                    && f.actor.getMainHandItem().isEmpty(), "placement did not consume actual survival result");
            f.held(new ItemStack(Items.DIAMOND, 6)); f.use();
            var target = (MachineBlockEntity) f.level.getBlockEntity(f.column.south());
            require(target.massStorage().wholeCount() == 6 && f.actor.getMainHandItem().isEmpty(), "newly manufactured inserter did not work");
            // Gems and stateful tools are supplied fixtures. Their manufacturing is not claimed here.
        }).thenSucceed();
    }
}
