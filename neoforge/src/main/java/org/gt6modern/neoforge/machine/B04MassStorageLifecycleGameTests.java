// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * B04 mass storage ordinary lifecycle native GameTests (stage 1).
 *
 * <p>Runs on a real {@link ServerLevel} against the registered machine blocks and the real
 * NeoForge block-item capability, {@code BlockState} loot preview, {@code ServerPlayerGameMode}
 * destruction and {@code Level.destroyBlock} paths. No mocked registry or level is used. This is
 * intentionally a small ordinary-lifecycle fixture: explosion behaviour is appended later.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MassStorageLifecycleGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final String STANDARD = "gt6modern:machine/storage_item/6000186";
    private static final String LOGISTICS = "gt6modern:machine/storage_item/6200187";
    private static final String BARREL = "gt6modern:machine/storage_item/6998";
    private static final String BOX = "gt6modern:machine/storage_item/6996";
    private static final List<String> ALL_IDS = List.of(STANDARD, LOGISTICS, BARREL, BOX);

    private static final int BOX_CAPACITY = 1024;

    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");

    // ------------------------------------------------------------------
    // shared helpers
    // ------------------------------------------------------------------

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static MachineBlock blockFor(String id) {
        var supplier = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id));
        require(supplier != null, "no registered block for " + id);
        Block block = supplier.get();
        require(block instanceof MachineBlock, "not a machine block: " + id);
        return (MachineBlock) block;
    }

    private static MachineBlockEntity place(GameTestHelper helper, BlockPos rel, String id) {
        MachineBlock block = blockFor(id);
        helper.setBlock(rel, block.defaultBlockState());
        return hostAt(helper, rel, id);
    }

    private static MachineBlockEntity hostAt(GameTestHelper helper, BlockPos rel, String id) {
        var be = helper.getLevel().getBlockEntity(helper.absolutePos(rel));
        require(be instanceof MachineBlockEntity, "no host block entity for " + id + " at " + rel);
        MachineBlockEntity host = (MachineBlockEntity) be;
        require(host.massStorage() != null, "mass runtime missing for " + id);
        return host;
    }

    private static IItemHandler handlerAt(ServerLevel level, BlockPos abs, Direction side) {
        return level.getCapability(Capabilities.ItemHandler.BLOCK, abs, side);
    }

    private static SideAttachment filter(String itemId) {
        return Gt6Attachments.ITEM_FILTER
                .interact(AttachmentSide.DOWN, Gt6Attachments.ITEM_FILTER.defaultAttachment(),
                        AttachmentInteraction.configure(NamespacedId.parse(itemId), 0, 0, false))
                .attachment();
    }

    private static void setMode(CatalogMassStorageRuntime runtime, int mode) {
        runtime.setMode(mode);
    }

    private static int countEntities(ServerLevel level, AABB box, java.util.function.Predicate<ItemStack> match) {
        int total = 0;
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (match.test(entity.getItem())) {
                total += entity.getItem().getCount();
            }
        }
        return total;
    }

    private static boolean isMachineCarrier(ItemStack stack, MachineBlock block) {
        return stack.getItem() == block.asItem();
    }

    // ------------------------------------------------------------------
    // (1) real world capability + component-preserving insert/extract
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void registeredMassBlocksExposeRealWorldItemCapability(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int index = 0;
        for (String id : ALL_IDS) {
            int dx = (index % 2) * 2;
            int dz = (index / 2) * 2;
            BlockPos rel = new BlockPos(1 + dx, 2, 1 + dz);
            MachineBlockEntity host = place(helper, rel, id);
            BlockPos abs = helper.absolutePos(rel);

            IItemHandler raw = handlerAt(level, abs, null);
            require(raw != null, "no real world item capability for " + id);
            require(raw.getSlots() == 2, "mass storage handler slot count for " + id);

            // Component-preserving insert through the actual world handler.
            ItemStack nugget = MaterialFormStacks.create(COPPER, "nugget", 1);
            nugget.set(DataComponents.CUSTOM_NAME, Component.literal("component-proof"));
            ItemStack inserted = raw.insertItem(0, nugget, false);
            require(inserted.isEmpty(), "world handler rejected nugget for " + id);
            require(host.massStorage().wholeCount() == 1, "whole count after insert for " + id);

            // Component-preserving extract through the actual world handler.
            ItemStack extracted = raw.extractItem(1, 1, false);
            require(extracted.getCount() == 1, "extract count for " + id);
            require(ItemStack.isSameItemSameComponents(extracted, nugget),
                    "extract lost components for " + id);
            require(host.massStorage().wholeCount() == 0, "runtime not emptied for " + id);

            index++;
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // (2) DOWN cover gating of overflow: per-item filter + inverted shutter
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void downwardCoverGatesOverflowOnInsertAndTick(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(2, 3, 2);
        MachineBlockEntity host = place(helper, rel, BOX);
        BlockPos abs = helper.absolutePos(rel);
        BlockPos below = rel.below();
        helper.setBlock(below, Blocks.CHEST.defaultBlockState());
        BlockPos belowAbs = helper.absolutePos(below);
        var chest = (net.minecraft.world.Container) level.getBlockEntity(belowAbs);

        CatalogMassStorageRuntime runtime = host.massStorage();
        require(runtime.capacity() == BOX_CAPACITY, "box capacity should be 1024");
        setMode(runtime, overflowOnlyMode());

        // Immediate overflow blocked by per-item DOWN filter.
        host.attachments().install(AttachmentSide.DOWN, filter("minecraft:dirt"));
        ItemStack oversize = new ItemStack(Items.STONE, BOX_CAPACITY + 5);
        require(runtime.insert(oversize, false).isEmpty(), "oversize insert rejected");
        require(runtime.wholeCount() == BOX_CAPACITY + 5,
                "whole should be cap+5 after oversize insert, got " + runtime.wholeCount());
        require(containerCount(level, belowAbs) == 0,
                "chest should stay empty immediately after filtered overflow");

        // Tick blocked too.
        host.serverTick(level, abs, host.getBlockState(), host);
        require(runtime.wholeCount() == BOX_CAPACITY + 5,
                "whole should stay cap+5 after blocked tick, got " + runtime.wholeCount());
        require(containerCount(level, belowAbs) == 0,
                "chest should stay empty after blocked tick");

        // Remove cover: dirty triggers output on tick.
        host.attachments().remove(AttachmentSide.DOWN);
        host.serverTick(level, abs, host.getBlockState(), host);
        require(runtime.wholeCount() == BOX_CAPACITY,
                "whole should be cap after allowed tick, got " + runtime.wholeCount());
        require(containerCount(level, belowAbs) == 5,
                "chest should hold 5 after allowed tick, got " + containerCount(level, belowAbs));

        // Inverted shutter blocks immediate and ticked overflow.
        chest.clearContent();
        host.attachments().install(AttachmentSide.DOWN, shutter("inverted"));
        ItemStack oversize7 = new ItemStack(Items.STONE, 7);
        require(runtime.insert(oversize7, false).isEmpty(), "oversize insert rejected under shutter");
        require(runtime.wholeCount() == BOX_CAPACITY + 7,
                "whole should be cap+7 after shutter insert, got " + runtime.wholeCount());
        require(containerCount(level, belowAbs) == 0,
                "chest should stay empty immediately after shutter insert");
        host.serverTick(level, abs, host.getBlockState(), host);
        require(runtime.wholeCount() == BOX_CAPACITY + 7,
                "whole should stay cap+7 after shutter tick, got " + runtime.wholeCount());
        require(containerCount(level, belowAbs) == 0,
                "chest should stay empty after shutter tick");

        // Remove shutter: tick produces 7.
        host.attachments().remove(AttachmentSide.DOWN);
        host.serverTick(level, abs, host.getBlockState(), host);
        require(runtime.wholeCount() == BOX_CAPACITY,
                "whole should be cap after shutter-then-open tick, got " + runtime.wholeCount());
        require(containerCount(level, belowAbs) == 7,
                "chest should hold 7 after shutter-then-open tick, got " + containerCount(level, belowAbs));
        helper.succeed();
    }

    private static int containerCount(ServerLevel level, BlockPos pos) {
        var be = level.getBlockEntity(pos);
        if (be instanceof net.minecraft.world.Container container) {
            int total = 0;
            for (int i = 0; i < container.getContainerSize(); i++) {
                total += container.getItem(i).getCount();
            }
            return total;
        }
        return 0;
    }

    private static int overflowOnlyMode() {
        return org.gt6modern.core.machine.storage.MassStorageState.MODE_OVERFLOW;
    }

    private static SideAttachment shutter(String mode) {
        SideAttachment base = Gt6Attachments.SHUTTER.defaultAttachment();
        return base.withState(org.gt6modern.core.attachment.AttachmentFields.of(
                org.gt6modern.core.attachment.covers.ShutterCoverBehavior.MODE_FIELD, mode));
    }

    // ------------------------------------------------------------------
    // (3) loot preview is pure; real destroy removes before loot
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void lootPreviewPureAndDestroyRemovesBeforeLoot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(2, 2, 3);
        MachineBlockEntity host = place(helper, rel, BOX);
        BlockPos abs = helper.absolutePos(rel);
        Block block = blockFor(BOX);
        CatalogMassStorageRuntime runtime = host.massStorage();
        require(runtime.insert(MaterialFormStacks.create(COPPER, "nugget", 3), false).isEmpty(),
                "sealed fixture insert rejected");
        require(runtime.wholeCount() == 3, "sealed fixture whole should be 3");
        setMode(runtime, sealedMode());

        int wholeBefore = runtime.wholeCount();
        BlockState state = level.getBlockState(abs);
        LootParams.Builder paramsBuilder = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(abs))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.DIAMOND_PICKAXE))
                .withOptionalParameter(LootContextParams.BLOCK_ENTITY, host);

        IItemHandler stale = handlerAt(level, abs, null);
        require(stale != null, "no pre-break capability for " + BOX);

        for (int i = 0; i < 3; i++) {
            List<ItemStack> drops = state.getDrops(paramsBuilder);
            require(runtime.wholeCount() == wholeBefore, "loot preview mutated sealed runtime");
        }

        // Real destroy with a mock survival player holding a valid pickaxe.
        ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        boolean destroyed = player.gameMode.destroyBlock(abs);
        require(destroyed, "destroyBlock should report destroyed");

        AABB box = new AABB(abs).inflate(3.0);
        MachineBlock machineBlock = blockFor(BOX);
        int carriers = 0;
        int loose = 0;
        ItemEntity carrierEntity = null;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (isMachineCarrier(e.getItem(), machineBlock)) {
                carriers += e.getItem().getCount();
                carrierEntity = e;
            } else {
                loose += e.getItem().getCount();
            }
        }
        require(carriers == 1, "expected exactly one payload carrier, got " + carriers);
        require(loose == 0, "expected no loose sealed contents, got " + loose);

        // Old cached capability must reject after removal, both insert and extract.
        require(stale.insertItem(0, MaterialFormStacks.create(COPPER, "nugget", 1), false)
                .getCount() == 1, "stale capability accepted insert");
        require(stale.extractItem(1, 1, false).isEmpty(), "stale capability accepted extract");

        // Payload carrier must preserve sealed contents, then place and restore whole 3.
        require(carrierEntity != null, "no carrier entity found");
        ItemStack carrierStack = carrierEntity.getItem().copy();
        var portable = MassStoragePortable
                .read(carrierStack, machineBlock.asItem(), host.entry(), level.registryAccess())
                .orElseThrow();
        require(portable.getInt("whole") == 3, "portable whole should be 3, got " + portable.getInt("whole"));
        require(portable.getLong("partial") == 0, "portable partial should be 0, got " + portable.getLong("partial"));
        require(carrierStack.getMaxStackSize() == 1, "portable max should be 1, got " + carrierStack.getMaxStackSize());
        require(carrierStack.getCount() == 1, "carrier stack should be 1");
        carrierEntity.discard();

        level.setBlock(abs, Blocks.AIR.defaultBlockState(), 3);
        BlockPos supportRel = new BlockPos(4, 1, 3);
        helper.setBlock(supportRel, Blocks.STONE.defaultBlockState());
        BlockPos supportAbs = helper.absolutePos(supportRel);
        player.setItemInHand(InteractionHand.MAIN_HAND, carrierStack);
        BlockPlaceContext ctx = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, carrierStack,
                new BlockHitResult(Vec3.atCenterOf(supportAbs).add(0, 0.5, 0), Direction.UP, supportAbs, false));
        var placeResult = ((BlockItem) machineBlock.asItem()).place(ctx);
        require(placeResult.consumesAction(), "BlockItem.place should consume action");
        BlockPos placedRel = supportRel.above();
        require(helper.getBlockState(placedRel).is(machineBlock), "payload carrier did not place machine");
        MachineBlockEntity placed = hostAt(helper, placedRel, BOX);
        require(placed.massStorage().wholeCount() == 3,
                "placed sealed whole should be 3, got " + placed.massStorage().wholeCount());
        require(placed.massStorage().partialUnits() == 0, "placed sealed partial should be 0");
        helper.succeed();
    }

    private static int sealedMode() {
        return org.gt6modern.core.machine.storage.MassStorageState.MODE_SEALED;
    }

    // ------------------------------------------------------------------
    // (4) unsealed U/36: physical nuggets + one portable, then re-place & refill
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void unsealedRemovalEmitsPhysicalAndPortableThenPlaceRefills(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(3, 2, 3);
        MachineBlockEntity host = place(helper, rel, BOX);
        BlockPos abs = helper.absolutePos(rel);
        MachineBlock block = blockFor(BOX);
        CatalogMassStorageRuntime runtime = host.massStorage();

        // Start nugget1 + chunk1 -> whole3 nuggets + partial U/36.
        ItemStack nugget1 = MaterialFormStacks.create(COPPER, "nugget", 1);
        ItemStack chunk1 = MaterialFormStacks.create(COPPER, "chunk_gt", 1);
        require(runtime.insert(nugget1, false).isEmpty(), "nugget insert");
        require(runtime.insert(chunk1, false).isEmpty(), "chunk insert");
        require(runtime.wholeCount() == 3, "whole should be 3 nuggets, got " + runtime.wholeCount());
        require(runtime.partialUnits() == MaterialAmount.UNITS_PER_WHOLE / 36,
                "partial should be U/36, got " + runtime.partialUnits());

        boolean destroyed = level.destroyBlock(abs, true);
        require(destroyed, "destroyBlock(true) should drop");

        AABB box = new AABB(abs).inflate(3.0);
        int nuggets = 0;
        int carriers = 0;
        int second = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box)) {
            ItemStack s = e.getItem();
            if (isMachineCarrier(s, block)) carriers++;
            else if (ItemStack.isSameItemSameComponents(s, nugget1)) nuggets += s.getCount();
        }
        require(nuggets == 3, "expected 3 physical nuggets, got " + nuggets);
        require(carriers == 1, "expected exactly one portable carrier, got " + carriers);
        // Pre-placement payload checks.
        ItemStack preStack = ItemStack.EMPTY;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (isMachineCarrier(e.getItem(), block)) {
                preStack = e.getItem();
                break;
            }
        }
        require(preStack.getCount() == 1, "pre-placement carrier stack count should be 1");
        var prePortable = MassStoragePortable
                .read(preStack, block.asItem(), host.entry(), level.registryAccess())
                .orElseThrow();
        require(prePortable.getInt("whole") == 0,
                "pre-placement portable whole should be 0, got " + prePortable.getInt("whole"));
        require(prePortable.getLong("partial") == MaterialAmount.UNITS_PER_WHOLE / 36,
                "pre-placement portable partial should be U/36, got " + prePortable.getLong("partial"));
        require(preStack.getMaxStackSize() == 1,
                "pre-placement portable max should be 1, got " + preStack.getMaxStackSize());

        // Take the machine ItemEntity stack, discard that entity, place via BlockItem.place.
        ItemStack carrierStack = ItemStack.EMPTY;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (isMachineCarrier(e.getItem(), block)) {
                carrierStack = e.getItem().copy();
                e.discard();
                break;
            }
        }
        require(!carrierStack.isEmpty(), "no carrier entity found");

        // Clear the world and support.
        level.setBlock(abs, Blocks.AIR.defaultBlockState(), 3);
        BlockPos supportRel = new BlockPos(4, 1, 3);
        helper.setBlock(supportRel, Blocks.STONE.defaultBlockState());
        BlockPos supportAbs = helper.absolutePos(supportRel);

        ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, carrierStack);
        BlockPlaceContext ctx = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, carrierStack,
                new BlockHitResult(Vec3.atCenterOf(supportAbs).add(0, 0.5, 0), Direction.UP, supportAbs, false));
        var result = ((BlockItem) block.asItem()).place(ctx);
        require(result.consumesAction(), "BlockItem.place should consume action");
        require(carrierStack.getCount() == 0, "survival placement should consume carrier stack");

        BlockPos placedRel = supportRel.above();
        require(helper.getBlockState(placedRel).is(block), "payload carrier did not place machine");
        MachineBlockEntity placed = hostAt(helper, placedRel, BOX);
        require(placed.massStorage().wholeCount() == 0, "placed whole should be 0");
        require(placed.massStorage().partialUnits() == MaterialAmount.UNITS_PER_WHOLE / 36,
                "placed partial should carry U/36");

        // Insert 3 chunks -> whole7 nuggets, partial 0.
        ItemStack chunk3 = MaterialFormStacks.create(COPPER, "chunk_gt", 3);
        require(placed.massStorage().insert(chunk3, false).isEmpty(), "chunk insert after place");
        require(placed.massStorage().wholeCount() == 7,
                "expected 7 whole nuggets, got " + placed.massStorage().wholeCount());
        require(placed.massStorage().partialUnits() == 0, "partial should normalize to 0");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // (5) destroyBlock(pos,false): sealed keeps no loose, unsealed emits once
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void destroyWithoutDropsPreservesSourceDistinction(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MachineBlock block = blockFor(BOX);
        ItemStack nugget1 = MaterialFormStacks.create(COPPER, "nugget", 1);

        // Sealed fixture: no compensating machine, no loose contents.
        BlockPos sealedRel = new BlockPos(2, 2, 4);
        MachineBlockEntity sealedHost = place(helper, sealedRel, BOX);
        BlockPos sealedAbs = helper.absolutePos(sealedRel);
        require(sealedHost.massStorage().insert(nugget1.copy(), false).isEmpty(),
                "sealed fixture insert rejected");
        require(sealedHost.massStorage().wholeCount() == 1, "sealed fixture whole should be 1");
        setMode(sealedHost.massStorage(), sealedMode());
        require(level.destroyBlock(sealedAbs, false), "sealed destroyBlock(false)");

        AABB sealedBox = new AABB(sealedAbs).inflate(3.0);
        int sealedLoose = 0;
        int sealedCarriers = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, sealedBox)) {
            if (isMachineCarrier(e.getItem(), block)) sealedCarriers++;
            else sealedLoose += e.getItem().getCount();
        }
        require(sealedLoose == 0, "sealed no-loot must not emit loose contents, got " + sealedLoose);
        require(sealedCarriers == 0, "sealed no-loot must not emit machine carrier, got " + sealedCarriers);

        // Unsealed fixture: emits physical contents once, no machine carrier.
        BlockPos unsealedRel = new BlockPos(2, 2, 5);
        MachineBlockEntity unsealedHost = place(helper, unsealedRel, BOX);
        BlockPos unsealedAbs = helper.absolutePos(unsealedRel);
        unsealedHost.massStorage().insert(nugget1.copy(), false);
        unsealedHost.massStorage().insert(MaterialFormStacks.create(COPPER, "nugget", 2), false);
        int wholeBefore = unsealedHost.massStorage().wholeCount();
        require(wholeBefore == 3, "unsealed fixture whole count");
        require(level.destroyBlock(unsealedAbs, false), "unsealed destroyBlock(false)");

        AABB unsealedBox = new AABB(unsealedAbs).inflate(3.0);
        int unsealedLoose = 0;
        int unsealedCarriers = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, unsealedBox)) {
            if (isMachineCarrier(e.getItem(), block)) unsealedCarriers++;
            else {
                require(ItemStack.isSameItemSameComponents(e.getItem(), nugget1),
                        "unsealed no-loot non-carrier should be nugget1, got " + e.getItem());
                unsealedLoose += e.getItem().getCount();
            }
        }
        require(unsealedLoose == 3, "unsealed no-loot should emit 3 physical nuggets, got " + unsealedLoose);
        require(unsealedCarriers == 0, "unsealed no-loot must not emit machine carrier, got " + unsealedCarriers);

        // Repeated air replacement adds nothing new.
        level.setBlock(unsealedAbs, Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(unsealedAbs, Blocks.AIR.defaultBlockState(), 3);
        int afterRepeat = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, unsealedBox)) {
            afterRepeat += e.getItem().getCount();
        }
        require(afterRepeat == 3, "repeated air replacement added items: " + afterRepeat);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void explosionHitDestroySealedKeepsSingleCarrier(GameTestHelper helper) {
        runExplosionHitCase(helper, new BlockPos(2, 2, 2), true,
                net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void explosionHitDestroyUnsealedDoesNotRetainPayload(GameTestHelper helper) {
        runExplosionHitCase(helper, new BlockPos(2, 2, 2), false,
                net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void explosionHitDestroyWithDecaySealedKeepsSingleCarrier(GameTestHelper helper) {
        runExplosionHitCase(helper, new BlockPos(2, 2, 2), true,
                net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY);
        helper.succeed();
    }

    private static void runExplosionHitCase(GameTestHelper helper, BlockPos rel, boolean seal,
            net.minecraft.world.level.Explosion.BlockInteraction interaction) {
        ServerLevel level = helper.getLevel();
        MachineBlock block = blockFor(BOX);
        MachineBlockEntity host = place(helper, rel, BOX);
        BlockPos abs = helper.absolutePos(rel);
        ItemStack nugget1 = MaterialFormStacks.create(COPPER, "nugget", 1);
        ItemStack chunk1 = MaterialFormStacks.create(COPPER, "chunk_gt", 1);

        require(host.massStorage().insert(nugget1.copy(), false).isEmpty(), "insert nugget1");
        require(host.massStorage().insert(chunk1.copy(), false).isEmpty(), "insert chunk_gt1");
        require(host.massStorage().wholeCount() == 3,
                "whole should be 3, got " + host.massStorage().wholeCount());
        require(host.massStorage().partialUnits() == MaterialAmount.UNITS_PER_WHOLE / 36,
                "partial should be U/36, got " + host.massStorage().partialUnits());
        if (seal) {
            setMode(host.massStorage(), sealedMode());
        }

        IItemHandler cached = handlerAt(level, abs, null);
        require(cached != null, "no pre-explosion capability");

        java.util.List<ItemStack> drops = new java.util.ArrayList<>();
        BlockState state = level.getBlockState(abs);
        net.minecraft.world.level.Explosion explosion = newExplosion(level, abs, interaction);
        block.onExplosionHit(state, level, abs, explosion, (stack, pos) -> drops.add(stack.copy()));

        require(level.getBlockState(abs).isAir(), "block should be removed by explosion");
        require(level.getBlockEntity(abs) == null, "runtime should be cleared");
        require(!host.massStorageExplosionContext(), "context should be restored to false");
        require(host.massStorage().wholeCount() == 0,
                "old host whole should be 0, got " + host.massStorage().wholeCount());
        require(host.massStorage().partialUnits() == 0,
                "old host partial should be 0, got " + host.massStorage().partialUnits());
        require(host.massStorageRemoval().removed(), "old host removal should be marked removed");
        require(cached.insertItem(0, nugget1.copy(), false).getCount() == 1,
                "stale capability accepted insert");
        require(cached.extractItem(1, 1, false).isEmpty(),
                "stale capability accepted extract");

        int carriers = 0;
        ItemStack carrier = ItemStack.EMPTY;
        for (ItemStack drop : drops) {
            if (isMachineCarrier(drop, block)) {
                carriers++;
                carrier = drop;
            }
        }
        require(carriers == 1, "expected exactly one carrier in collected drops, got " + carriers);
        require(drops.size() == 1,
                "collected drops should contain only the one original carrier, got " + drops.size());

        net.minecraft.nbt.CompoundTag portable = MassStoragePortable
                .read(carrier, block.asItem(), host.entry(), level.registryAccess())
                .orElseThrow();
        int expectedWhole = seal ? 3 : 0;
        require(portable.getInt("whole") == expectedWhole,
                "portable whole expected " + expectedWhole + ", got " + portable.getInt("whole"));
        require(portable.getLong("partial") == 0,
                "portable partial should be 0, got " + portable.getLong("partial"));
        require(carrier.getCount() == 1, "carrier count should be 1, got " + carrier.getCount());
        if (seal) {
            require(carrier.getMaxStackSize() == 1,
                    "sealed carrier max should be 1, got " + carrier.getMaxStackSize());
        } else {
            require(carrier.getMaxStackSize() == 64,
                    "unsealed carrier max should remain 64, got " + carrier.getMaxStackSize());
        }

        AABB box = new AABB(abs).inflate(3.0);
        require(countEntities(level, box, s -> isMachineCarrier(s, block)) == 0,
                "explosion should not spawn machine ItemEntities");
        require(countEntities(level, box, s -> !isMachineCarrier(s, block)) == 0,
                "explosion should not scatter loose contents");
    }

    private static net.minecraft.world.level.Explosion newExplosion(ServerLevel level, BlockPos abs,
            net.minecraft.world.level.Explosion.BlockInteraction interaction) {
        Vec3 center = Vec3.atCenterOf(abs);
        return new net.minecraft.world.level.Explosion(level, null, center.x, center.y, center.z,
                1.0f, false, interaction);
    }
    // ------------------------------------------------------------------
    // (7) TRIGGER_BLOCK leaves block/runtime/owner/context unchanged, no drops
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void triggerBlockExplosionKeepsStateAndEmitsNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(2, 2, 2);
        MachineBlockEntity host = place(helper, rel, BOX);
        BlockPos abs = helper.absolutePos(rel);
        MachineBlock block = blockFor(BOX);
        ItemStack nugget1 = MaterialFormStacks.create(COPPER, "nugget", 1);
        ItemStack chunk1 = MaterialFormStacks.create(COPPER, "chunk_gt", 1);
        require(host.massStorage().insert(nugget1.copy(), false).isEmpty(), "trigger insert nugget1");
        require(host.massStorage().insert(chunk1.copy(), false).isEmpty(), "trigger insert chunk_gt1");
        require(host.massStorage().wholeCount() == 3, "trigger whole should be 3");
        require(host.massStorage().partialUnits() == MaterialAmount.UNITS_PER_WHOLE / 36,
                "trigger partial should be U/36");

        MassStorageRemoval removalBefore = host.massStorageRemoval();
        BlockState stateBefore = level.getBlockState(abs);
        int wholeBefore = host.massStorage().wholeCount();
        long partialBefore = host.massStorage().partialUnits();

        java.util.List<ItemStack> drops = new java.util.ArrayList<>();
        net.minecraft.world.level.Explosion explosion = newExplosion(level, abs,
                net.minecraft.world.level.Explosion.BlockInteraction.TRIGGER_BLOCK);
        block.onExplosionHit(stateBefore, level, abs, explosion, (stack, pos) -> drops.add(stack.copy()));

        require(drops.isEmpty(), "TRIGGER_BLOCK should emit no drops, got " + drops.size());
        require(level.getBlockState(abs).is(stateBefore.getBlock()),
                "TRIGGER_BLOCK must keep the machine block");
        require(level.getBlockEntity(abs) == host, "TRIGGER_BLOCK must keep the same block entity");
        require(host.massStorageRemoval() == removalBefore, "TRIGGER_BLOCK must keep removal owner");
        require(!removalBefore.removed(), "TRIGGER_BLOCK must keep removal owner live");
        require(!host.massStorageExplosionContext(), "TRIGGER_BLOCK must not set explosion context");
        require(host.massStorage().wholeCount() == wholeBefore, "TRIGGER_BLOCK mutated whole count");
        require(host.massStorage().partialUnits() == partialBefore, "TRIGGER_BLOCK mutated partial");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // (8) per-BE same-block nested preview context and exception restore
    // ------------------------------------------------------------------

    private static final class MassStorageExplosionSentinel extends RuntimeException {
        MassStorageExplosionSentinel(String message) {
            super(message);
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void nestedPreviewContextIsPerBlockEntityAndRestoreOnThrow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MachineBlock block = blockFor(BOX);
        ItemStack nugget1 = MaterialFormStacks.create(COPPER, "nugget", 1);
        ItemStack chunk1 = MaterialFormStacks.create(COPPER, "chunk_gt", 1);

        BlockPos relA = new BlockPos(1, 2, 1);
        MachineBlockEntity hostA = place(helper, relA, BOX);
        BlockPos absA = helper.absolutePos(relA);
        BlockPos relB = new BlockPos(3, 2, 1);
        MachineBlockEntity hostB = place(helper, relB, BOX);
        BlockPos absB = helper.absolutePos(relB);

        require(blockFor(BOX) == block, "both fixtures must use the same registered block");

        // A: fill 3 nuggets via chunk_gt (whole 3), then seal.
        require(hostA.massStorage().insert(nugget1.copy(), false).isEmpty(), "A insert nugget1");
        require(hostA.massStorage().insert(chunk1.copy(), false).isEmpty(), "A insert chunk_gt1");
        require(hostA.massStorage().wholeCount() == 3, "A whole should be 3");
        setMode(hostA.massStorage(), sealedMode());

        // B: nugget1 + chunk_gt1 unsealed.
        require(hostB.massStorage().insert(nugget1.copy(), false).isEmpty(), "B insert nugget1");
        require(hostB.massStorage().insert(chunk1.copy(), false).isEmpty(), "B insert chunk_gt1");
        require(hostB.massStorage().wholeCount() == 3, "B whole should be 3");
        require(hostB.massStorage().partialUnits() == MaterialAmount.UNITS_PER_WHOLE / 36,
                "B partial should be U/36");

        int wholeABefore = hostA.massStorage().wholeCount();
        long partialABefore = hostA.massStorage().partialUnits();
        int wholeBBefore = hostB.massStorage().wholeCount();
        long partialBBefore = hostB.massStorage().partialUnits();
        MassStorageRemoval removalABefore = hostA.massStorageRemoval();
        MassStorageRemoval removalBBefore = hostB.massStorageRemoval();

        MassStorageExplosionSentinel sentinel = new MassStorageExplosionSentinel("b04-nested-preview-sentinel");
        MassStorageExplosionSentinel caught = null;

        BlockState stateA = level.getBlockState(absA);
        net.minecraft.world.level.Explosion explosionA = newExplosion(level, absA,
                net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);

        // Drop consumer for A: while A's context is active, evaluate B's real loot preview with
        // the same block entity parameter, then throw the pre-created sentinel.
        try {
            block.onExplosionHit(stateA, level, absA, explosionA, (stack, pos) -> {
                require(hostA.massStorageExplosionContext(), "A context should be true inside drop consumer");
                require(!hostB.massStorageExplosionContext(), "B context should be false inside A consumer");

                LootParams.Builder builderB = new LootParams.Builder(level)
                        .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(absB))
                        .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                        .withOptionalParameter(LootContextParams.BLOCK_ENTITY, hostB);
                java.util.List<ItemStack> previewB = level.getBlockState(absB).getDrops(builderB);
                require(previewB.size() == 1, "B preview should yield exactly one drop");
                ItemStack previewCarrier = previewB.get(0);
                require(isMachineCarrier(previewCarrier, block), "B preview drop should be carrier");
                require(previewCarrier.getCount() == 1, "B preview carrier count should be 1");
                var previewPortable = MassStoragePortable
                        .read(previewCarrier, block.asItem(), hostB.entry(), level.registryAccess())
                        .orElseThrow();
                require(previewPortable.getInt("whole") == 0,
                        "B preview whole should be 0, got " + previewPortable.getInt("whole"));
                require(previewPortable.getLong("partial") == MaterialAmount.UNITS_PER_WHOLE / 36,
                        "B preview partial should be U/36, got " + previewPortable.getLong("partial"));

                throw sentinel;
            });
            require(false, "expected thrown sentinel to escape onExplosionHit");
        } catch (RuntimeException exception) {
            caught = exception == sentinel ? sentinel : null;
            if (caught == null) {
                throw exception;
            }
        }

        require(caught == sentinel, "only the exact sentinel instance may escape");
        require(!hostA.massStorageExplosionContext(), "A context should be restored to false after throw");
        require(!hostB.massStorageExplosionContext(), "B context should remain false");

        // Exception is thrown before onBlockExploded, so A keeps block/runtime/owner/contents.
        require(level.getBlockState(absA).is(stateA.getBlock()),
                "A block should remain after exception before onBlockExploded");
        require(level.getBlockEntity(absA) == hostA, "A block entity should remain after throw");
        require(hostA.massStorageRemoval() == removalABefore, "A removal owner should be unchanged");
        require(!removalABefore.removed(), "A removal owner should remain live after throw");
        require(hostB.massStorageRemoval() == removalBBefore, "B removal owner should be unchanged");
        require(!removalBBefore.removed(), "B removal owner should remain live after throw");
        require(hostA.massStorage().wholeCount() == wholeABefore, "A whole changed after throw");
        require(hostA.massStorage().partialUnits() == partialABefore, "A partial changed after throw");
        require(hostB.massStorage().wholeCount() == wholeBBefore, "B whole changed after throw");
        require(hostB.massStorage().partialUnits() == partialBBefore, "B partial changed after throw");
        helper.succeed();
    }
    // ------------------------------------------------------------------
    // (9) MachineBlockItem.place rejects malformed ROOT_KEY; survival consumes exactly one
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void machineBlockItemPlaceRejectsMalformedPayloadAndConsumesOne(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MachineBlock block = blockFor(BOX);
        ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);

        BlockPos supportRel = new BlockPos(2, 1, 2);
        helper.setBlock(supportRel, Blocks.STONE.defaultBlockState());
        BlockPos supportAbs = helper.absolutePos(supportRel);
        BlockPos targetRel = supportRel.above();
        BlockPos targetAbs = helper.absolutePos(targetRel);

        // Malformed CUSTOM_DATA ROOT_KEY of the wrong type must be rejected before world mutation.
        ItemStack malformed = new ItemStack(block.asItem(), 1);
        net.minecraft.nbt.CompoundTag customTag = new net.minecraft.nbt.CompoundTag();
        customTag.putInt(MassStoragePortable.ROOT_KEY, 1);
        malformed.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(customTag));
        ItemStack malformedSnapshot = malformed.copy();
        int countBefore = malformed.getCount();
        require(helper.getBlockState(targetRel).isAir(), "target slot should start as air");

        player.setItemInHand(InteractionHand.MAIN_HAND, malformed);
        BlockPlaceContext malformedCtx = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, malformed,
                new BlockHitResult(Vec3.atCenterOf(supportAbs).add(0, 0.5, 0), Direction.UP, supportAbs, false));
        var malformedResult = ((BlockItem) block.asItem()).place(malformedCtx);
        require(!malformedResult.consumesAction(), "malformed payload placement must not consume action");
        require(malformed.getCount() == countBefore,
                "malformed payload must not consume the stack, got " + malformed.getCount());
        require(ItemStack.isSameItemSameComponents(malformedSnapshot, malformed),
                "malformed payload must not mutate stack components");
        require(helper.getBlockState(targetRel).isAir(), "malformed placement must leave target air");
        require(level.getBlockEntity(targetAbs) == null, "malformed placement must not create a block entity");

        // Valid machine carrier without payload: survival place consumes exactly one, keeps max/name.
        ItemStack valid = new ItemStack(block.asItem(), 64);
        valid.set(DataComponents.CUSTOM_NAME, Component.literal("payload-proof"));
        ItemStack validSnapshot = valid.copy();
        helper.setBlock(supportRel, Blocks.STONE.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, valid);
        BlockPlaceContext validCtx = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, valid,
                new BlockHitResult(Vec3.atCenterOf(supportAbs).add(0, 0.5, 0), Direction.UP, supportAbs, false));
        var validResult = ((BlockItem) block.asItem()).place(validCtx);
        require(validResult.consumesAction(), "valid survival placement should consume action");
        require(valid.getCount() == 63, "survival placement should consume exactly one, got " + valid.getCount());
        require(valid.getMaxStackSize() == 64,
                "stack max should remain 64, got " + valid.getMaxStackSize());
        ItemStack expectedValid = validSnapshot.copyWithCount(63);
        require(ItemStack.isSameItemSameComponents(expectedValid, valid),
                "valid placement should preserve item and components except count");
        require(helper.getBlockState(targetRel).is(block), "valid placement should place the machine");
        MachineBlockEntity placed = hostAt(helper, targetRel, BOX);
        require(placed.massStorage().wholeCount() == 0, "placed runtime whole should be empty");
        require(placed.massStorage().partialUnits() == 0, "placed runtime partial should be empty");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // (10) cached real-world capability across unload/stale owner and block replacement
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void cachedCapabilityRejectsAfterUnloadAndStaleOwner(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(2, 2, 2);
        MachineBlockEntity host = place(helper, rel, BOX);
        BlockPos abs = helper.absolutePos(rel);
        MachineBlock block = blockFor(BOX);
        ItemStack stone1 = new ItemStack(Items.STONE, 1);

        IItemHandler cached = handlerAt(level, abs, null);
        require(cached != null, "no cached capability before unload");

        // Fill real host with 5 stone through the capability.
        ItemStack stone5 = new ItemStack(Items.STONE, 5);
        require(cached.insertItem(0, stone5.copy(), false).isEmpty(), "cached insert of 5 stone failed");
        require(host.massStorage().wholeCount() == 5,
                "host whole should be 5 after capability insert, got " + host.massStorage().wholeCount());
        int wholeFilled = host.massStorage().wholeCount();

        // Real onChunkUnloaded: cached handler must reject insert/extract without mutating runtime.
        host.onChunkUnloaded();
        require(cached.insertItem(0, stone1.copy(), false).getCount() == 1,
                "cached handler accepted insert after unload");
        require(cached.extractItem(1, 1, false).isEmpty(),
                "cached handler accepted extract after unload");
        require(host.massStorage().wholeCount() == wholeFilled, "unload mutated runtime whole");
        require(host.massStorage().partialUnits() == 0, "unload mutated runtime partial");
        require(cached.insertItem(0, stone1.copy(), true).getCount() == 1,
                "cached handler accepted simulate insert after unload");
        require(cached.extractItem(1, 1, true).isEmpty(),
                "cached handler accepted simulate extract after unload");

        // remount lifecycle hooks restore the current owner; cached handler works again.
        host.clearRemoved();
        host.onLoad();
        require(cached.insertItem(0, stone1.copy(), false).isEmpty(),
                "cached handler should work after onLoad");
        require(host.massStorage().wholeCount() == wholeFilled + 1,
                "runtime should reflect post-onLoad insert, got " + host.massStorage().wholeCount());

        // Replace block through AIR then a new BOX: cached handler must reject, new capability works.
        int wholeAfterReload = host.massStorage().wholeCount();
        level.setBlock(abs, Blocks.AIR.defaultBlockState(), 3);
        require(level.getBlockEntity(abs) == null, "old block entity should be gone after AIR");
        require(host.massStorage().wholeCount() == 0,
                "old runtime whole should be cleared after AIR removal, got " + host.massStorage().wholeCount());
        require(host.massStorage().partialUnits() == 0,
                "old runtime partial should be cleared after AIR removal, got " + host.massStorage().partialUnits());
        require(cached.insertItem(0, stone1.copy(), false).getCount() == 1,
                "stale handler accepted insert after block removal");
        require(cached.extractItem(1, 1, false).isEmpty(),
                "stale handler accepted extract after block removal");
        require(host.massStorage().wholeCount() == 0, "stale use mutated cleared runtime whole");
        require(host.massStorage().partialUnits() == 0, "stale use mutated cleared runtime partial");

        helper.setBlock(rel, block.defaultBlockState());
        MachineBlockEntity replaced = hostAt(helper, rel, BOX);
        require(replaced != host, "replacement should expose a distinct block entity");
        IItemHandler fresh = handlerAt(level, abs, null);
        require(fresh != null, "no capability on replacement machine");
        require(fresh != cached, "replacement should expose a distinct handler");
        require(fresh.insertItem(0, stone1.copy(), false).isEmpty(),
                "new capability should accept insert");
        require(replaced.massStorage().wholeCount() == 1,
                "new runtime should hold the inserted stone, got " + replaced.massStorage().wholeCount());

        // Sanity: the removed host's runtime stayed cleared, not mutated by stale use.
        require(host.massStorage().wholeCount() == 0, "removed host runtime mutated by stale handler use");
        require(host.massStorage().partialUnits() == 0, "removed host runtime partial mutated by stale handler use");
        helper.succeed();
    }

}
