// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import org.gt6modern.neoforge.registration.Gt6Items;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.neoforge.machine.EnderGarbageItemPool;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

/** Natural world tick/lifetime checks. Pool cleanup is restricted to this fixture's UUID identity. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04EnderGarbageBinGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_ender_garbage_bin";
    private static final BlockPos BIN = new BlockPos(1, 2, 1);

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 180)
    public static void naturalFiftiethTickProcessesNineSlots(GameTestHelper helper) {
        MachineBlockEntity host = place(helper, BIN);
        ItemStack fixture = fixture("natural");
        EnderGarbageItemPool pool = EnderGarbageItemPool.get(helper.getLevel());
        cleanup(helper, () -> cleanPool(pool, fixture));
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            require(host.observedServerTicks() < 49, "fixture missed initial natural phase");
            for (int i = 0; i < 9; i++) host.enderGarbageBin().setItem(i, fixture.copyWithCount(i + 1));
        }).thenWaitUntil(() -> require(host.observedServerTicks() >= 49, "waiting for natural tick49"))
          .thenExecute(() -> {
              require(host.observedServerTicks() == 49, "natural phase49 skipped");
              require(host.enderGarbageBin().getItem(8).getCount() == 9, "inventory processed before phase50");
              require(quantity(pool, fixture) == 0, "pool received before phase50");
          }).thenWaitUntil(() -> require(host.observedServerTicks() >= 50, "waiting for natural tick50"))
          .thenExecute(() -> {
              require(host.enderGarbageBin().isEmpty(), "natural phase50 did not clear nine slots");
              require(quantity(pool, fixture) == 45, "natural phase50 did not deposit exactly45");
          }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 240)
    public static void realHopperFeedsPausedBinAndNeighborReleaseRecovers(GameTestHelper helper) {
        MachineBlockEntity host = place(helper, BIN);
        helper.setBlock(BIN.east(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(BIN.above(), Blocks.HOPPER);
        HopperBlockEntity hopper = (HopperBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BIN.above()));
        require(hopper != null, "vanilla hopper missing");
        ItemStack fixture = fixture("hopper");
        EnderGarbageItemPool pool = EnderGarbageItemPool.get(helper.getLevel());
        cleanup(helper, () -> cleanPool(pool, fixture));
        hopper.setItem(0, fixture.copyWithCount(12));
        for (Direction side : Direction.values()) {
            IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, host.getBlockPos(), side);
            require(handler != null, "missing item capability on " + side);
            require(handler.insertItem(8, fixture.copy(), false).isEmpty(), "redstone rejected sided item input");
            require(handler.extractItem(8, 1, false).isEmpty(), "automation extracted pending garbage");
        }
        helper.startSequence().thenIdle(120).thenExecute(() -> {
            require(hopper.isEmpty(), "real hopper did not finish moving12");
            int retained = 0;
            for (int i = 0; i < 9; i++) retained += host.enderGarbageBin().getItem(i).getCount();
            require(retained == 18, "paused bin did not retain18 received items");
            require(quantity(pool, fixture) == 0, "redstone failed to pause garbage processing");
            helper.setBlock(BIN.east(), Blocks.AIR);
        }).thenIdle(2).thenExecute(() -> {
            require(host.enderGarbageBin().isEmpty(), "neighbor release did not process next tick");
            require(quantity(pool, fixture) == 18, "release did not recover exactly18");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 80)
    public static void ordinaryNeighborBlockUpdateTriggersBeforeNaturalPhase(GameTestHelper helper) {
        MachineBlockEntity host = place(helper, BIN);
        ItemStack fixture = fixture("neighbor");
        EnderGarbageItemPool pool = EnderGarbageItemPool.get(helper.getLevel());
        cleanup(helper, () -> cleanPool(pool, fixture));
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            host.enderGarbageBin().setItem(4, fixture.copyWithCount(7));
            helper.setBlock(BIN.west(), Blocks.STONE);
        }).thenIdle(2).thenExecute(() -> {
            require(host.observedServerTicks() < 50, "fixture reached periodic tick");
            require(host.enderGarbageBin().isEmpty(), "block update did not trigger trash");
            require(quantity(pool, fixture) == 7, "block-update quantity differs");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void ordinaryBreakVoidsPendingSlotsAndCachedFacadeRejectsReplacement(GameTestHelper helper) {
        MachineBlockEntity original = place(helper, BIN);
        ItemStack fixture = fixture("removal");
        EnderGarbageItemPool pool = EnderGarbageItemPool.get(helper.getLevel());
        cleanup(helper, () -> cleanPool(pool, fixture));
        original.enderGarbageBin().setItem(0, fixture.copyWithCount(17));
        IItemHandler held = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, original.getBlockPos(), Direction.UP);
        require(held != null, "missing cached facade");
        helper.getLevel().destroyBlock(original.getBlockPos(), true);
        require(quantity(pool, fixture) == 0, "ordinary destruction improperly recovered inventory");
        require(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(original.getBlockPos()).inflate(2),
            entity -> ItemStack.isSameItemSameComponents(entity.getItem(), fixture)).isEmpty(), "pending inventory scattered");
        MachineBlockEntity replacement = place(helper, BIN);
        require(replacement != original, "replacement reused removed host");
        require(held.getStackInSlot(0).isEmpty(), "old capability reads replacement inventory");
        require(held.insertItem(0, fixture.copy(), false).getCount() == 1, "stale facade accepted into replacement");
        require(replacement.enderGarbageBin().isEmpty(), "stale facade mutated replacement");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void physicalChunkUnloadReloadRetainsPausedSlotsAndInvalidatesOldFacade(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(960004, 200, 960004);
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
        long key = net.minecraft.world.level.ChunkPos.asLong(cx, cz);
        require(!level.getForcedChunks().contains(key), "fixture chunk already forced");
        ItemStack fixture = fixture("unload");
        EnderGarbageItemPool pool = EnderGarbageItemPool.get(level);
        boolean[] owns = {false};
        cleanup(helper, () -> {
            try {
                if (owns[0]) {
                    level.getChunk(cx, cz);
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    level.setBlockAndUpdate(pos.east(), Blocks.AIR.defaultBlockState());
                }
                cleanPool(pool, fixture);
            } finally { level.setChunkForced(cx, cz, false); }
        });
        level.setChunkForced(cx, cz, true);
        LevelChunk oldChunk = level.getChunk(cx, cz);
        require(level.getBlockState(pos).isAir() && level.getBlockState(pos.east()).isAir(), "unload fixture would overwrite blocks");
        owns[0] = true;
        level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(pos, binBlock().defaultBlockState());
        MachineBlockEntity original = (MachineBlockEntity) level.getBlockEntity(pos);
        require(original != null && original.enderGarbageBin() != null, "unload host missing");
        original.enderGarbageBin().setItem(8, fixture.copyWithCount(23));
        IItemHandler stale = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.NORTH);
        require(stale != null, "unload facade missing");
        level.getChunkSource().save(true);
        level.setChunkForced(cx, cz, false);
        helper.startSequence().thenWaitUntil(() -> {
            require(level.getChunkSource().getChunkNow(cx, cz) == null, "waiting for physical unload");
            require(original.isRemoved(), "old host not removed");
        }).thenExecute(() -> {
            require(stale.getStackInSlot(8).isEmpty(), "stale read exposed unloaded inventory");
            require(stale.insertItem(8, fixture.copy(), false).getCount() == 1, "stale write accepted");
            require(level.getChunkSource().getChunkNow(cx, cz) == null, "stale capability force-loaded chunk");
            require(quantity(pool, fixture) == 0, "unload recovered unprocessed slots");
            level.setChunkForced(cx, cz, true);
            level.getChunk(cx, cz);
        }).thenWaitUntil(() -> {
            LevelChunk current = level.getChunkSource().getChunkNow(cx, cz);
            require(current != null && current != oldChunk, "new chunk not established");
            require(current.getBlockEntities().get(pos) instanceof MachineBlockEntity fresh && fresh != original,
                "new host not established");
            // FULL access can precede BLOCK_TICKING and entity-load readiness; keep redstone until a natural host tick.
            require(((MachineBlockEntity) current.getBlockEntities().get(pos)).observedServerTicks() > 0,
                "waiting for reloaded host to tick naturally");
        }).thenExecute(() -> {
            MachineBlockEntity fresh = (MachineBlockEntity) level.getBlockEntity(pos);
            ItemStack saved = fresh.enderGarbageBin().getItem(8);
            require(saved.getCount() == 23 && ItemStack.isSameItemSameComponents(saved, fixture), "paused inventory did not survive unload");
            require(stale.insertItem(8, fixture.copy(), false).getCount() == 1, "old facade revived after reload");
            level.setBlockAndUpdate(pos.east(), Blocks.AIR.defaultBlockState());
        }).thenIdle(2).thenExecute(() -> {
            MachineBlockEntity fresh = (MachineBlockEntity) level.getBlockEntity(pos);
            require(fresh.enderGarbageBin().isEmpty(), "reloaded release did not clear");
            require(quantity(pool, fixture) == 23, "reloaded release did not deposit exactly once");
        }).thenSucceed();
    }

    /** Given source plates are the upstream boundary; neither Bin output nor crafting recipe is injected. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 240)
    public static void survivalSourceCraftPlaceDisconnectAndNaturalDumpChestRecovery(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos table = helper.absolutePos(new BlockPos(1, 1, 3));
        BlockPos anchor = helper.absolutePos(BIN.below());
        BlockPos chestPos = helper.absolutePos(new BlockPos(4, 1, 1));
        BlockPos dumpPos = chestPos.above();
        ResourceLocation recipeId = ResourceLocation.parse("gt6modern:ender_garbage_bin/32709");
        require(level.getRecipeManager().byKey(recipeId).isPresent(), "normal data pack lacks source Bin recipe");
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "bin-craft-player"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        require(!player.isCreative() && !player.getAbilities().instabuild, "crafting fixture must be survival");
        ItemStack fixture = fixture("crafting-recovery");
        EnderGarbageItemPool pool = EnderGarbageItemPool.get(level);
        cleanup(helper, () -> {
            if (!player.hasDisconnected()) {
                player.closeContainer();
                level.getServer().getPlayerList().remove(player);
            }
            // Stop this fixture's Dump before freeing its receiver. Never clear the shared pool.
            level.setBlockAndUpdate(dumpPos, Blocks.AIR.defaultBlockState());
            if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) chest.clearContent();
            cleanPool(pool, fixture);
        });
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        level.setBlockAndUpdate(anchor, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
        ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(chestPos);
        require(chest != null, "real recovery Chest missing");
        // Only the UUID fixture has available room, so unrelated shared garbage cannot enter this receiver.
        for (int slot = 0; slot < chest.getContainerSize(); slot++) chest.setItem(slot, new ItemStack(Items.STONE, 64));
        chest.setItem(0, fixture.copy()); // Accounted receiver baseline: one fixture item.
        Block dump = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/storage_item/32710"));
        require(dump != Blocks.AIR, "admin-source Dump32710 missing");
        level.setBlockAndUpdate(dumpPos, dump.defaultBlockState());
        require(level.getBlockEntity(dumpPos) instanceof MachineBlockEntity dumpHost && dumpHost.enderGarbageDump() != null,
            "admin-source Dump runtime missing");
        player.setPos(table.getX() + 0.5, table.getY() + 1, table.getZ() + 0.5);
        CraftingMenu menu = new CraftingMenu(0, player.getInventory(), ContainerLevelAccess.create(level, table));
        player.containerMenu = menu;
        List<ItemStack> ingredients = new ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            ItemStack ingredient;
            if (slot == 4) ingredient = new ItemStack(Items.ENDER_PEARL);
            else if (slot < 6) ingredient = MaterialFormStacks.create(MaterialId.gt6Modern("obsidian"), "plate", 1);
            else {
                String symbol = List.of("MT.Fe", "MT.WroughtIron", "MT.Steel").get(slot - 6);
                MaterialId iron = MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id();
                require(RuleMaterialProfiles.members("Iron").stream().anyMatch(profile -> profile.materialId().equals(iron)),
                    "fixture plate not a source ANY.Iron member: " + symbol);
                ingredient = MaterialFormStacks.create(iron, "plate", 1);
            }
            require(!ingredient.isEmpty(), "source plate input unavailable at slot" + slot);
            ingredients.add(ingredient.copy());
            menu.getSlot(slot + 1).set(ingredient);
        }
        require(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, ingredients), level)
            .filter(holder -> holder.id().equals(recipeId)).isEmpty(), "Ender Pearl matched Eye recipe");
        require(menu.getSlot(0).getItem().isEmpty(), "wrong Pearl produced a crafting result");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "wrong Pearl yielded an item");
        for (int slot = 0; slot < 9; slot++) require(ItemStack.matches(ingredients.get(slot), menu.getSlot(slot + 1).getItem()),
            "rejected Pearl attempt consumed ingredient at slot" + slot);
        ingredients.set(4, new ItemStack(Items.ENDER_EYE));
        menu.getSlot(5).set(ingredients.get(4).copy());
        var selected = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, ingredients), level)
            .orElseThrow(() -> new GameTestAssertException("source plate/Eye pattern did not match"));
        require(selected.id().equals(recipeId), "unexpected recipe selected: " + selected.id());
        menu.clicked(0, 0, ClickType.PICKUP, player);
        ItemStack crafted = menu.getCarried();
        require(crafted.getCount() == 1 && crafted.is(binBlock().asItem()) && crafted.getMaxStackSize() == 16,
            "survival craft did not produce one stack16 Bin32709");
        for (int slot = 1; slot <= 9; slot++) require(menu.getSlot(slot).getItem().isEmpty(),
            "source ingredient was not consumed exactly once at slot" + slot);
        menu.clicked(37, 0, ClickType.PICKUP, player); // CraftingMenu hotbar0, actual cursor-to-hand transfer.
        require(menu.getCarried().isEmpty() && player.getMainHandItem().is(binBlock().asItem()), "crafted Bin not moved into hand");
        player.closeContainer();
        player.setPos(anchor.getX() + 2.5, anchor.getY() + 1, anchor.getZ() + 0.5);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(anchor).add(0, 0.5, 0), Direction.UP, anchor, false);
        require(player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
            "crafted Bin placement was rejected");
        require(player.getMainHandItem().isEmpty(), "survival placement did not consume crafted Bin");
        require(level.getBlockState(anchor.above()).is(binBlock()), "crafted Bin placed wrong block");
        MachineBlockEntity host = (MachineBlockEntity) level.getBlockEntity(anchor.above());
        require(host != null && host.enderGarbageBin() != null, "crafted Bin lacks runtime");
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            require(host.observedServerTicks() < 49, "placement fixture missed initial natural phase");
            IItemHandler input = level.getCapability(Capabilities.ItemHandler.BLOCK, host.getBlockPos(), Direction.UP);
            require(input != null, "crafted Bin has no input capability");
            for (int slot = 0; slot < 9; slot++) require(input.insertItem(slot, fixture.copyWithCount(slot + 1), false).isEmpty(),
                "crafted Bin rejected source input at slot" + slot);
            var beforeDisconnect = host.enderGarbageBin().save(level.registryAccess());
            player.connection.onDisconnect(new DisconnectionDetails(Component.literal("B04 acquisition disconnect")));
            require(beforeDisconnect.equals(host.enderGarbageBin().save(level.registryAccess())),
                "disconnect changed the saved nine-slot runtime");
        }).thenWaitUntil(() -> require(host.observedServerTicks() >= 49, "waiting for acquired Bin tick49"))
          .thenExecute(() -> {
              require(host.observedServerTicks() == 49 && !host.enderGarbageBin().isEmpty(), "acquired Bin processed before natural phase50");
              require(chest.getItem(0).getCount() == 1 && quantity(pool, fixture) == 0, "recovery occurred before natural phase50");
          }).thenWaitUntil(() -> require(chest.getItem(0).getCount() == 46, "waiting for real Dump-to-Chest recovery"))
          .thenExecute(() -> {
              require(host.enderGarbageBin().isEmpty(), "recovered Bin still owns pending input");
              require(quantity(pool, fixture) == 0, "real Dump did not debit accepted45");
          }).thenIdle(100).thenExecute(() -> {
              require(chest.getItem(0).getCount() == 46 && quantity(pool, fixture) == 0 && host.enderGarbageBin().isEmpty(),
                  "later natural cycle or disconnected host duplicated the recovered45");
          }).thenSucceed();
    }

    /** Load the pre-Bin generic-shell envelope, rather than installing a new forbidden cover. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 80)
    public static void oldGenericCoverNbtRemainsRecoverableButCannotOperateOrGateBin(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MachineBlockEntity initial = place(helper, BIN);
        BlockPos pos = initial.getBlockPos();
        require(Block.isShapeFullBlock(initial.getBlockState().getCollisionShape(level, pos)),
            "Bin must retain its inherited full-block collision; source two-part bounds are rendering only");
        SideAttachmentComponent oldCovers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
        oldCovers.install(AttachmentSide.NORTH, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
            .withState(AttachmentFields.of("signal", "15"))
            .withConfiguration(AttachmentFields.of("strong", "1")));
        oldCovers.install(AttachmentSide.SOUTH, Gt6Attachments.COVER_CONTROLLER.defaultAttachment());
        oldCovers.install(AttachmentSide.UP, Gt6Attachments.SHUTTER.defaultAttachment()
            .withState(AttachmentFields.of("mode", "inverted")));
        oldCovers.refreshHostState(side -> 15); // Saved running state differs from the unpowered world's controller result.
        CompoundTag legacy = initial.saveWithFullMetadata(level.registryAccess());
        CompoundTag legacyMachine = legacy.getCompound("gt6modern_machine");
        legacyMachine.remove("ender_garbage_bin"); // Exact old generic shell had no Bin inventory key.
        legacyMachine.put("covers", oldCovers.savePersistent());
        require(!legacyMachine.contains("ender_garbage_bin"), "legacy fixture unexpectedly has Bin storage");
        BlockEntity loaded = BlockEntity.loadStatic(pos, initial.getBlockState(), legacy, level.registryAccess());
        require(loaded instanceof MachineBlockEntity restored && restored.enderGarbageBin() != null,
            "old family BE factory did not restore Bin runtime");
        level.removeBlockEntity(pos);
        level.setBlockEntity(loaded);
        MachineBlockEntity host = (MachineBlockEntity) loaded;
        require(host.enderGarbageBin().isEmpty(), "old generic save fabricated pending items");
        require(host.attachments().savePersistent().equals(oldCovers.savePersistent()), "migration lost old covers or state");
        require(!host.attachments().accessPolicy(AttachmentSide.UP).allowsItemInsert()
            && !host.attachments().accessPolicy(AttachmentSide.UP).allowsFluidFill(), "fixture shutter does not actually block both media");
        require(!host.getBlockState().isSignalSource(), "legacy cover kept Bin advertised as redstone source");
        for (Direction direction : Direction.values()) {
            require(host.getBlockState().getSignal(level, pos, direction) == 0, "legacy Bin cover emitted weak redstone");
            require(host.getBlockState().getDirectSignal(level, pos, direction) == 0, "legacy Bin cover emitted strong redstone");
        }
        ItemStack item = fixture("legacy-cover");
        FluidStack fluid = new FluidStack(Fluids.WATER, 37);
        fluid.set(DataComponents.CUSTOM_NAME, Component.literal("b04-bin-legacy-fluid-" + UUID.randomUUID()));
        EnderGarbageItemPool itemPool = EnderGarbageItemPool.get(level);
        List<ItemEntity> ownedDrops = new ArrayList<>();
        cleanup(helper, () -> {
            ownedDrops.forEach(ItemEntity::discard);
            cleanPool(itemPool, item);
            EnderGarbageFluidPool fluidPool = EnderGarbageFluidPool.find(level);
            if (fluidPool != null) fluidPool.drain(fluid.copyWithAmount(Integer.MAX_VALUE), IFluidHandler.FluidAction.EXECUTE);
        });
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
        require(items != null && fluids != null, "migrated Bin missing capability");
        require(items.insertItem(0, item.copy(), false).isEmpty(), "legacy shutter gated Bin item input");
        require(fluids.fill(fluid.copy(), IFluidHandler.FluidAction.SIMULATE) == 37, "legacy shutter gated Bin fluid simulation");
        require(fluids.fill(fluid.copy(), IFluidHandler.FluidAction.EXECUTE) == 37, "legacy shutter gated Bin fluid input");
        CompoundTag beforeTicks = host.attachments().savePersistent();
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            require(host.observedServerTicks() >= 3, "fixture did not execute natural host ticks");
            require(beforeTicks.equals(host.attachments().savePersistent()), "natural Bin ticks activated a legacy controller");
            CompoundTag savedAgain = host.saveWithFullMetadata(level.registryAccess());
            require(savedAgain.getCompound("gt6modern_machine").getCompound("covers").equals(beforeTicks),
                "resave lost retained legacy covers");
            require(savedAgain.getCompound("gt6modern_machine").contains("ender_garbage_bin"), "resave did not migrate to Bin schema");
            Set<UUID> existingDrops = new HashSet<>();
            level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).forEach(entity -> existingDrops.add(entity.getUUID()));
            level.destroyBlock(pos, true);
            level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream()
                .filter(entity -> !existingDrops.contains(entity.getUUID())).forEach(ownedDrops::add);
            for (var cover : List.of(Gt6Items.REDSTONE_EMITTER_COVER.get(), Gt6Items.COVER_CONTROLLER.get(), Gt6Items.SHUTTER_COVER.get())) {
                require(ownedDrops.stream().filter(entity -> entity.getItem().is(cover)).mapToInt(entity -> entity.getItem().getCount()).sum() == 1,
                    "ordinary removal failed to return one paid legacy cover: " + BuiltInRegistries.ITEM.getKey(cover));
            }
            require(host.attachments().attachment(AttachmentSide.NORTH).isEmpty()
                && host.attachments().attachment(AttachmentSide.SOUTH).isEmpty()
                && host.attachments().attachment(AttachmentSide.UP).isEmpty(), "cover removal ownership was not consumed");
            require(quantity(itemPool, item) == 0, "ordinary removal recovered unprocessed legacy Bin item");
        }).thenSucceed();
    }

    private static Block binBlock() {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/storage_item/32709"));
        require(block != Blocks.AIR, "Bin32709 block not registered");
        return block;
    }
    private static MachineBlockEntity place(GameTestHelper helper, BlockPos relative) {
        helper.setBlock(relative, binBlock());
        var be = helper.getLevel().getBlockEntity(helper.absolutePos(relative));
        require(be instanceof MachineBlockEntity host && host.enderGarbageBin() != null, "Bin32709 runtime missing");
        return (MachineBlockEntity) be;
    }
    private static ItemStack fixture(String name) {
        ItemStack result = new ItemStack(Items.DIAMOND);
        result.set(DataComponents.CUSTOM_NAME, Component.literal("b04-bin-" + name + "-" + UUID.randomUUID()));
        return result;
    }
    private static int quantity(EnderGarbageItemPool pool, ItemStack fixture) {
        int quantity = 0;
        for (int slot = 0; slot < pool.getSlots(); slot++) {
            if (ItemStack.isSameItemSameComponents(pool.getStackInSlot(slot), fixture)) quantity += pool.getQuantityInSlot(slot);
        }
        return quantity;
    }
    private static void cleanPool(EnderGarbageItemPool pool, ItemStack fixture) {
        for (int slot = 0; slot < pool.getSlots(); slot++) {
            while (ItemStack.isSameItemSameComponents(pool.getStackInSlot(slot), fixture)) {
                if (pool.extractItem(slot, 64, false).isEmpty()) break;
            }
        }
    }
    private static void cleanup(GameTestHelper helper, Runnable cleanup) {
        helper.testInfo.addListener(new GameTestListener() {
            private boolean done;
            private void run() { if (!done) { done = true; cleanup.run(); } }
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { run(); }
        });
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
