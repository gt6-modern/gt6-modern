// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/**
 * B04 safety-only boundary tests for the extender item endpoint correction.
 *
 * <ul>
 *   <li>Known catalog and brass pipe inventories are exposed through the extender
 *       RUNTIME facade obtained from the actual placed MachineBlockEntity (front EAST,
 *       access SOUTH), using real registered blocks and real capabilities.</li>
 *   <li>A cross-chunk double chest first loses its partner's FULL visibility for
 *       at least 45 ticks while the held facade rejects access without reloading it.
 *       Releasing the remaining anchor then fully unloads both chunks; a later
 *       explicit reload rebuilds the host and partner while preserving contents.</li>
 * </ul>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04ExtenderBoundaryGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final int CATALOG_PIPE_ID = 25003;
    private static final int EXTENDER_LEGACY_ID = 30000;

    private static final String ALPHA_NAME = "b04_boundary_alpha";
    private static final String BETA_NAME = "b04_boundary_beta";

    /**
     * Far isolated fixture region for the cross-chunk chest test. The first-half
     * chest sits in the east half of its chunk column; the partner is one block
     * east (next chunk). The forced anchor is two chunks west of the first-half
     * chunk so the partner chunk can truly unload once its own force ticket is
     * removed.
     */
    private static final int CHEST_FAR_Y = 200;

    // ------------------------------------------------------------------
    // Known catalog pipe inventory: real read/insert/extract via facade.
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "b04_extender_boundary")
    public void catalogPipeInventoryReadInsertExtractThroughExtenderFacade(GameTestHelper helper) {
        var level = helper.getLevel();

        BlockPos extenderPos = helper.absolutePos(new BlockPos(2, 2, 3));
        BlockPos pipePos = extenderPos.east(1);

        if (!level.getBlockState(pipePos).isAir() || !level.getBlockState(extenderPos).isAir()) {
            throw new GameTestAssertException("fixture pipe position not air; refusing to overwrite");
        }

        boolean[] cleaned = new boolean[1];
        Runnable cleanup = () -> {
            if (cleaned[0]) {
                return;
            }
            cleaned[0] = true;
            level.removeBlock(pipePos, false);
            level.removeBlock(extenderPos, false);
        };

        helper.runAfterDelay(280L, cleanup);

        try {
            MachineBlockEntity extenderBe = placeExtenderAt(helper, extenderPos, EXTENDER_LEGACY_ID, Direction.EAST);
            extenderBe.extender().setSecond(Direction.SOUTH);
            level.setBlockAndUpdate(pipePos, catalogPipeState());

            if (!(level.getBlockEntity(pipePos) instanceof CatalogTransportBlockEntity pipe)) {
                throw new GameTestAssertException("no catalog BE after pipe placement");
            }
            if (pipe.definition().kind() != TransportKind.ITEM_PIPE) {
                throw new GameTestAssertException("placed catalog block is not an ITEM_PIPE");
            }

            IItemHandler pipeUp = pipe.itemHandler(Direction.UP);
            if (pipeUp == null) {
                throw new GameTestAssertException("catalog pipe UP handler is null");
            }

            // Real runtime facade freshly resolved every operation from the actual MBE.
            IItemHandler facade = extenderBe.itemHandler(Direction.SOUTH);
            if (facade == null) {
                throw new GameTestAssertException("runtime facade resolved null for known catalog pipe");
            }

            ItemStack accepted = facade.insertItem(0, named(ALPHA_NAME, 5), false);
            if (!accepted.isEmpty()) {
                throw new GameTestAssertException("facade rejected alpha insert: " + accepted);
            }
            requireExactSlot(pipeUp, 0, ALPHA_NAME, 5);
            requireExactSlot(facade, 0, ALPHA_NAME, 5);

            ItemStack extracted = facade.extractItem(0, 3, false);
            if (extracted.getCount() != 3 || !ItemStack.isSameItemSameComponents(extracted, named(ALPHA_NAME, 3))) {
                throw new GameTestAssertException("facade extract mismatch: " + extracted);
            }
            requireExactSlot(facade, 0, ALPHA_NAME, 2);
            requireExactSlot(pipeUp, 0, ALPHA_NAME, 2);

            // Simulated insert into an occupied ALPHA slot must be a no-op and
            // return the FULL BETA stack, not empty.
            ItemStack betaRemainder = facade.insertItem(0, named(BETA_NAME, 4), true);
            if (betaRemainder.getCount() != 4 || !ItemStack.isSameItemSameComponents(betaRemainder, named(BETA_NAME, 4))) {
                throw new GameTestAssertException("simulated beta insert into occupied slot must return beta x4, got " + betaRemainder);
            }
            requireExactSlot(facade, 0, ALPHA_NAME, 2);
        } catch (RuntimeException e) {
            cleanup.run();
            throw e;
        }

        cleanup.run();
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Known brass pipe inventory: real read through the extender facade.
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "b04_extender_boundary")
    public void brassPipeInventoryReadThroughExtenderFacade(GameTestHelper helper) {
        var level = helper.getLevel();

        BlockPos extenderPos = helper.absolutePos(new BlockPos(2, 2, 5));
        BlockPos pipePos = extenderPos.east(1);

        if (!level.getBlockState(pipePos).isAir() || !level.getBlockState(extenderPos).isAir()) {
            throw new GameTestAssertException("fixture brass pipe position not air; refusing to overwrite");
        }

        boolean[] cleaned = new boolean[1];
        Runnable cleanup = () -> {
            if (cleaned[0]) {
                return;
            }
            cleaned[0] = true;
            level.removeBlock(pipePos, false);
            level.removeBlock(extenderPos, false);
        };

        helper.runAfterDelay(280L, cleanup);

        try {
            MachineBlockEntity extenderBe = placeExtenderAt(helper, extenderPos, EXTENDER_LEGACY_ID, Direction.EAST);
            extenderBe.extender().setSecond(Direction.SOUTH);
            level.setBlockAndUpdate(pipePos, brassPipeState());

            if (!(level.getBlockEntity(pipePos) instanceof BrassItemPipeBlockEntity brass)) {
                throw new GameTestAssertException("no brass BE after pipe placement");
            }

            IItemHandler brassHandler = brass.itemHandler(Direction.UP);
            if (brassHandler == null) {
                throw new GameTestAssertException("brass pipe UP handler is null");
            }
            brassHandler.insertItem(0, named(ALPHA_NAME, 6), false);
            requireExactSlot(brassHandler, 0, ALPHA_NAME, 6);

            IItemHandler facade = extenderBe.itemHandler(Direction.SOUTH);
            if (facade == null) {
                throw new GameTestAssertException("runtime facade resolved null for known brass pipe");
            }
            requireExactSlot(facade, 0, ALPHA_NAME, 6);

            ItemStack extracted = facade.extractItem(0, 6, false);
            if (extracted.getCount() != 6 || !ItemStack.isSameItemSameComponents(extracted, named(ALPHA_NAME, 6))) {
                throw new GameTestAssertException("facade brass extract mismatch: " + extracted);
            }
            requireExactSlot(brassHandler, 0, "", 0);
        } catch (RuntimeException e) {
            cleanup.run();
            throw e;
        }

        cleanup.run();
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Cross-chunk double chest partner unload boundary.
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 600, batch = "b04_extender_boundary")
    public void crossChunkDoubleChestPartnerUnloadRejectsExtenderFacade(GameTestHelper helper) {
        var level = helper.getLevel();

        // Far origin anchored to this helper's absolute origin so the fixture is
        // disjoint from normal test structures.
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        int cx = (origin.getX() >> 4) + 128;
        int cz = (origin.getZ() >> 4) + 128;

        // First-half chest sits in the last column (x+15) of chunk cx so its
        // partner (one block EAST) lands in chunk cx+1.
        int firstHalfX = (cx << 4) + 15;
        int firstHalfZ = (cz << 4) + 8;
        BlockPos firstHalf = new BlockPos(firstHalfX, CHEST_FAR_Y, firstHalfZ);
        BlockPos partner = firstHalf.east(1);
        BlockPos extenderPos = firstHalf.west(1);

        int firstChunkX = firstHalf.getX() >> 4;
        int firstChunkZ = firstHalf.getZ() >> 4;
        int partnerChunkX = partner.getX() >> 4;
        int partnerChunkZ = partner.getZ() >> 4;
        int anchorChunkX = firstChunkX - 2;

        // Refuse to stack tickets on chunks that another test already forced.
        long ownKey = ChunkPos.asLong(anchorChunkX, firstChunkZ);
        long partnerKey = ChunkPos.asLong(partnerChunkX, partnerChunkZ);
        if (level.getForcedChunks().contains(ownKey)
                || level.getForcedChunks().contains(partnerKey)) {
            throw new GameTestAssertException(
                    "fixture chunks already force-loaded before test setup");
        }

        // Force ONLY the anchor and the partner chunk. The first-half chunk
        // (firstChunkX) is intentionally never forced, because doing so would
        // keep the partner's neighbour resident and defeat the unload check.
        level.setChunkForced(anchorChunkX, firstChunkZ, true);
        level.setChunkForced(partnerChunkX, partnerChunkZ, true);

        boolean[] cleaned = new boolean[1];
        boolean[] owned = new boolean[3];
        Runnable cleanup = () -> {
            if (cleaned[0]) {
                return;
            }
            cleaned[0] = true;
            try {
                // Only touch blocks we actually placed; collision failure before
                // placement leaves the original blocks untouched.
                if (owned[0]) {
                    level.getChunk(firstChunkX, firstChunkZ);
                    Container chestFirst = chestContainer(level, firstHalf);
                    chestFirst.clearContent();
                    level.removeBlock(firstHalf, false);
                }
                if (owned[1]) {
                    level.getChunk(partnerChunkX, partnerChunkZ);
                    Container chestPartner = chestContainer(level, partner);
                    chestPartner.clearContent();
                    level.removeBlock(partner, false);
                }
                if (owned[2]) {
                    level.removeBlock(extenderPos, false);
                }
            } finally {
                level.setChunkForced(anchorChunkX, firstChunkZ, false);
                level.setChunkForced(partnerChunkX, partnerChunkZ, false);
            }
        };

        helper.runAfterDelay(599L, () -> {
            if (!cleaned[0]) {
                cleanup.run();
                // Best-effort: do not let the fallback mask a hanging sequence.
                try {
                    helper.fail("b04 cross-chunk chest test timed out without completion");
                } catch (RuntimeException ignored) {
                    // no-op
                }
            }
        });

        ChestBlockEntity[] oldPartnerBe = new ChestBlockEntity[1];
        MachineBlockEntity[] oldHostBe = new MachineBlockEntity[1];
        LevelChunk[] oldFirstChunk = new LevelChunk[1];
        LevelChunk[] oldPartnerChunk = new LevelChunk[1];
        IItemHandler[] facadeHolder = new IItemHandler[1];

        try {
            level.getChunk(firstChunkX, firstChunkZ);
            level.getChunk(partnerChunkX, partnerChunkZ);

            // Refuse fixture collisions now that chunks are loaded.
            BlockState sFirst = level.getBlockState(firstHalf);
            BlockState sPartner = level.getBlockState(partner);
            BlockState sExtender = level.getBlockState(extenderPos);
            if (!sFirst.isAir() || !sPartner.isAir() || !sExtender.isAir()) {
                throw new GameTestAssertException("fixture positions not air; refusing to overwrite existing data");
            }

            // Place the two chest halves forming a real double chest, with
            // explicit orientations: first-half FACING NORTH LEFT, partner RIGHT.
            BlockState firstState = Blocks.CHEST.defaultBlockState()
                    .setValue(ChestBlock.FACING, Direction.NORTH)
                    .setValue(ChestBlock.TYPE, ChestType.LEFT);
            BlockState partnerState = Blocks.CHEST.defaultBlockState()
                    .setValue(ChestBlock.FACING, Direction.NORTH)
                    .setValue(ChestBlock.TYPE, ChestType.RIGHT);
            level.setBlockAndUpdate(firstHalf, firstState);
            owned[0] = true;
            level.setBlockAndUpdate(partner, partnerState);
            owned[1] = true;

            BlockState checkFirst = level.getBlockState(firstHalf);
            BlockState checkPartner = level.getBlockState(partner);
            if (checkFirst.getBlock() != Blocks.CHEST || checkPartner.getBlock() != Blocks.CHEST) {
                throw new GameTestAssertException("chest halves did not form");
            }
            if (checkFirst.getValue(ChestBlock.TYPE) != ChestType.LEFT
                    || checkPartner.getValue(ChestBlock.TYPE) != ChestType.RIGHT) {
                throw new GameTestAssertException("chest pair types not LEFT/RIGHT after placement");
            }
            if (checkFirst.getValue(ChestBlock.FACING) != Direction.NORTH
                    || checkPartner.getValue(ChestBlock.FACING) != Direction.NORTH) {
                throw new GameTestAssertException("chest pair facing not NORTH after placement");
            }
            if (!ChestBlock.getConnectedDirection(checkFirst).equals(Direction.EAST)
                    || !firstHalf.east(1).equals(partner)) {
                throw new GameTestAssertException("first half does not connect EAST to partner");
            }
            if (!ChestBlock.getConnectedDirection(checkPartner).equals(Direction.WEST)
                    || !partner.west(1).equals(firstHalf)) {
                throw new GameTestAssertException("partner does not connect WEST to first half");
            }

            MachineBlockEntity extenderBe = placeExtenderAt(helper, extenderPos, EXTENDER_LEGACY_ID, Direction.EAST);
            owned[2] = true;
            extenderBe.extender().setSecond(Direction.SOUTH);

            Container chestFirst = chestContainer(level, firstHalf);
            Container chestPartner = chestContainer(level, partner);
            if (chestFirst.getContainerSize() + chestPartner.getContainerSize() != 54) {
                throw new GameTestAssertException("double chest combined size is not 54");
            }

            // Put ALPHA9 into the first physical BE and BETA4 into the partner
            // physical BE, then mark modified.
            chestFirst.setItem(0, named(ALPHA_NAME, 9));
            if (chestFirst instanceof ChestBlockEntity fbe) {
                fbe.setChanged();
            }
            chestPartner.setItem(0, named(BETA_NAME, 4));
            if (chestPartner instanceof ChestBlockEntity pbe) {
                pbe.setChanged();
            }

            // Independent physical counts.
            if (physicalCount(chestFirst, ALPHA_NAME) != 9) {
                throw new GameTestAssertException("first physical BE does not hold alpha x9");
            }
            if (physicalCount(chestPartner, BETA_NAME) != 4) {
                throw new GameTestAssertException("partner physical BE does not hold beta x4");
            }

            IItemHandler facade = extenderBe.itemHandler(Direction.SOUTH);
            if (facade == null) {
                throw new GameTestAssertException("runtime facade resolved null for double chest");
            }
            facadeHolder[0] = facade;

            if (facade.getSlots() != 54) {
                throw new GameTestAssertException("facade must expose 54 slots for a double chest");
            }
            if (count(facade) != 13) {
                throw new GameTestAssertException("facade must see 13 items while both halves loaded");
            }

            oldPartnerBe[0] = chestBlockEntity(level, partner);
            oldHostBe[0] = extenderBe;
            LevelChunk firstChunkNow = level.getChunkSource().getChunkNow(firstChunkX, firstChunkZ);
            LevelChunk partnerChunkNow = level.getChunkSource().getChunkNow(partnerChunkX, partnerChunkZ);
            if (firstChunkNow == null || partnerChunkNow == null) {
                throw new GameTestAssertException("setup chunks unexpectedly not loaded");
            }
            oldFirstChunk[0] = firstChunkNow;
            oldPartnerChunk[0] = partnerChunkNow;

            // Remove the partner's own force ticket so the partner chunk can
            // stop being FULL-loaded; the anchor two chunks west keeps the
            // first half and its neighbours resident.
            level.getChunkSource().save(true);
            level.setChunkForced(partnerChunkX, partnerChunkZ, false);

            helper.startSequence()
                    // PHASE 1: partner FULL-loaded boundary is gone, but the
                    // anchor's generation halo does not promise physical removal
                    // of the old partner BE.
                    .thenWaitUntil(() -> {
                        if (level.getChunkSource().getChunkNow(partnerChunkX, partnerChunkZ) != null) {
                            throw new GameTestAssertException("partner chunk still FULL-loaded");
                        }
                        if (level.getChunkSource().getChunkNow(firstChunkX, firstChunkZ) == null) {
                            throw new GameTestAssertException("first-half chunk unexpectedly unloaded");
                        }
                    })
                    .thenExecute(() -> {
                        try {
                            if (facadeHolder[0] == null) {
                                throw new GameTestAssertException("facade missing");
                            }
                            if (facadeHolder[0].getSlots() != 0) {
                                throw new GameTestAssertException("facade exposed slots with partner not FULL-loaded");
                            }
                            if (count(facadeHolder[0]) != 0) {
                                throw new GameTestAssertException("facade exposed items with partner not FULL-loaded");
                            }
                            ItemStack extracted = facadeHolder[0].extractItem(0, 1, false);
                            if (!extracted.isEmpty()) {
                                throw new GameTestAssertException("facade extracted with partner not FULL-loaded: " + extracted);
                            }
                            ItemStack rejected = facadeHolder[0].insertItem(0, named(ALPHA_NAME, 1), false);
                            if (rejected.getCount() != 1 || !ItemStack.isSameItemSameComponents(rejected, named(ALPHA_NAME, 1))) {
                                throw new GameTestAssertException("facade accepted/partial insert with partner not FULL-loaded: " + rejected);
                            }
                        } catch (RuntimeException e) {
                            cleanup.run();
                            throw e;
                        }
                    })
                    // At least 45 ticks of absence: still FULL-absent, still no
                    // facade exposure; physical removal is checked separately below.
                    .thenIdle(45)
                    .thenExecute(() -> {
                        try {
                            if (level.getChunkSource().getChunkNow(partnerChunkX, partnerChunkZ) != null) {
                                throw new GameTestAssertException("partner chunk reloaded during absence window");
                            }
                            if (level.getChunkSource().getChunkNow(firstChunkX, firstChunkZ) == null) {
                                throw new GameTestAssertException("first-half chunk unexpectedly unloaded");
                            }
                            if (count(facadeHolder[0]) != 0) {
                                throw new GameTestAssertException("facade exposed slots after absence window");
                            }
                        } catch (RuntimeException e) {
                            cleanup.run();
                            throw e;
                        }
                    })
                    // PHASE 2 begins before any explicit reload: also drop the
                    // anchor ticket so the whole fixture may truly unload, then
                    // wait until both chunks are FULL-absent AND both old BEs
                    // have been physically removed. Only getChunkNow and the
                    // captured isRemoved are consulted during this wait.
                    .thenExecute(() -> {
                        try {
                            level.setChunkForced(anchorChunkX, firstChunkZ, false);
                        } catch (RuntimeException e) {
                            cleanup.run();
                            throw e;
                        }
                    })
                    .thenWaitUntil(() -> {
                        if (level.getChunkSource().getChunkNow(firstChunkX, firstChunkZ) != null) {
                            throw new GameTestAssertException("first-half chunk still FULL-loaded in phase 2");
                        }
                        if (level.getChunkSource().getChunkNow(partnerChunkX, partnerChunkZ) != null) {
                            throw new GameTestAssertException("partner chunk still FULL-loaded in phase 2");
                        }
                        if (!oldHostBe[0].isRemoved()) {
                            throw new GameTestAssertException("old host BE not physically removed yet");
                        }
                        if (!oldPartnerBe[0].isRemoved()) {
                            throw new GameTestAssertException("old partner BE not physically removed yet");
                        }
                    })
                    .thenExecute(() -> {
                        try {
                            // Explicit force reload; only now may we touch the
                            // fixture positions again.
                            level.setChunkForced(anchorChunkX, firstChunkZ, true);
                            level.setChunkForced(partnerChunkX, partnerChunkZ, true);
                            level.getChunk(firstChunkX, firstChunkZ);
                            level.getChunk(partnerChunkX, partnerChunkZ);
                        } catch (RuntimeException e) {
                            cleanup.run();
                            throw e;
                        }
                    })
                    .thenWaitUntil(() -> {
                        LevelChunk firstNow = level.getChunkSource().getChunkNow(firstChunkX, firstChunkZ);
                        LevelChunk partnerNow = level.getChunkSource().getChunkNow(partnerChunkX, partnerChunkZ);
                        if (firstNow == null) {
                            throw new GameTestAssertException("first-half chunk not reloaded yet");
                        }
                        if (partnerNow == null) {
                            throw new GameTestAssertException("partner chunk not reloaded yet");
                        }
                        if (!(firstNow.getBlockEntities().get(extenderPos) instanceof MachineBlockEntity)) {
                            throw new GameTestAssertException("host MachineBlockEntity not rebuilt yet");
                        }
                        if (!(partnerNow.getBlockEntities().get(partner) instanceof ChestBlockEntity)) {
                            throw new GameTestAssertException("partner chest BE not rebuilt yet");
                        }
                    })
                    .thenExecute(() -> {
                        try {
                            LevelChunk firstNow = level.getChunkSource().getChunkNow(firstChunkX, firstChunkZ);
                            LevelChunk partnerNow = level.getChunkSource().getChunkNow(partnerChunkX, partnerChunkZ);
                            if (firstNow == oldFirstChunk[0]) {
                                throw new GameTestAssertException("first-half chunk identity retained after reload");
                            }
                            if (partnerNow == oldPartnerChunk[0]) {
                                throw new GameTestAssertException("partner chunk identity retained after reload");
                            }

                            MachineBlockEntity freshHost = (MachineBlockEntity) firstNow.getBlockEntities().get(extenderPos);
                            ChestBlockEntity freshPartner = chestBlockEntityFromChunk(partnerNow, partner);
                            if (freshHost == oldHostBe[0]) {
                                throw new GameTestAssertException("host BE identity retained after reload");
                            }
                            if (freshPartner == oldPartnerBe[0]) {
                                throw new GameTestAssertException("partner BE identity retained after reload");
                            }

                            Container chestFirstNow = chestContainer(level, firstHalf);
                            Container chestPartnerNow = chestContainer(level, partner);

                            if (physicalCount(chestFirstNow, ALPHA_NAME) != 9) {
                                throw new GameTestAssertException("first physical inventory lost alpha across unload");
                            }
                            if (physicalCount(chestPartnerNow, BETA_NAME) != 4) {
                                throw new GameTestAssertException("partner physical inventory lost beta across unload");
                            }

                            // The old held facade belongs to the destroyed old
                            // host BE, so it must remain rejected forever.
                            if (facadeHolder[0].getSlots() != 0) {
                                throw new GameTestAssertException("old facade exposed slots after reload");
                            }
                            if (count(facadeHolder[0]) != 0) {
                                throw new GameTestAssertException("old facade exposed items after reload");
                            }
                            ItemStack oldExtracted = facadeHolder[0].extractItem(0, 1, false);
                            if (!oldExtracted.isEmpty()) {
                                throw new GameTestAssertException("old facade extracted after reload: " + oldExtracted);
                            }

                            // The freshly rebuilt host must expose the double
                            // chest again.
                            IItemHandler freshFacade = freshHost.itemHandler(Direction.SOUTH);
                            if (freshFacade == null) {
                                throw new GameTestAssertException("fresh facade resolved null for double chest");
                            }
                            if (freshFacade.getSlots() != 54) {
                                throw new GameTestAssertException("fresh facade must expose 54 slots");
                            }
                            if (count(freshFacade) != 13) {
                                throw new GameTestAssertException("fresh facade must see 13 items after reload");
                            }
                        } catch (RuntimeException e) {
                            cleanup.run();
                            throw e;
                        }
                        cleanup.run();
                    })
                    .thenSucceed();
        } catch (RuntimeException e) {
            cleanup.run();
            throw e;
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static MachineBlockEntity placeExtenderAt(
            GameTestHelper helper, BlockPos pos, int legacyId, Direction facing) {
        MachineBlock block = blockFor(legacyId);
        BlockState state = block.defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(pos, state);
        if (helper.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            return machine;
        }
        throw new GameTestAssertException("legacy id " + legacyId + " placed no MachineBlockEntity");
    }

    private static MachineBlock blockFor(int legacyId) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).stream()
                .findFirst().orElseThrow(() ->
                        new GameTestAssertException("no catalog entry for legacy id " + legacyId));
        @SuppressWarnings("unchecked")
        java.util.function.Supplier<Block> supplier = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()));
        if (supplier == null) {
            throw new GameTestAssertException("no registered block for " + entry.id());
        }
        return (MachineBlock) supplier.get();
    }

    private static BlockState catalogPipeState() {
        var holder = Gt6Blocks.catalogTransportBlocks().get(
                ResourceLocation.parse("gt6modern:transport/item_pipe/" + CATALOG_PIPE_ID));
        if (holder == null) {
            throw new GameTestAssertException("missing catalog pipe " + CATALOG_PIPE_ID);
        }
        return holder.get().defaultBlockState();
    }

    private static BlockState brassPipeState() {
        return Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState();
    }

    private static ChestBlockEntity chestBlockEntity(
            net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        var chunkNow = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunkNow == null) {
            throw new GameTestAssertException("chunk not loaded for chest BE at " + pos);
        }
        return chestBlockEntityFromChunk(chunkNow, pos);
    }

    private static ChestBlockEntity chestBlockEntityFromChunk(
            net.minecraft.world.level.chunk.LevelChunk chunk, BlockPos pos) {
        BlockEntity be = chunk.getBlockEntities().get(pos);
        if (!(be instanceof ChestBlockEntity chest)) {
            throw new GameTestAssertException("BE is not a ChestBlockEntity at " + pos);
        }
        return chest;
    }

    private static Container chestContainer(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        return chestBlockEntity(level, pos);
    }

    private static ItemStack named(String name, int count) {
        ItemStack stack = new ItemStack(Items.GOLD_INGOT, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static void requireExactSlot(IItemHandler handler, int slot, String name, int count) {
        if (handler == null) {
            throw new GameTestAssertException("null handler for slot check");
        }
        ItemStack stack = handler.getStackInSlot(slot);
        if (name.isEmpty()) {
            if (!stack.isEmpty()) {
                throw new GameTestAssertException("slot " + slot + " must be empty, got " + stack);
            }
            return;
        }
        if (!ItemStack.isSameItemSameComponents(stack, named(name, count))) {
            throw new GameTestAssertException("slot " + slot + " must be " + name + " x" + count + ", got " + stack);
        }
        if (stack.getCount() != count) {
            throw new GameTestAssertException("slot " + slot + " count must be " + count + ", got " + stack.getCount());
        }
    }

    private static int count(IItemHandler handler) {
        if (handler == null) {
            throw new GameTestAssertException("null handler");
        }
        int total = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            total += handler.getStackInSlot(i).getCount();
        }
        return total;
    }

    private static int physicalCount(Container container, String name) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack st = container.getItem(i);
            if (!st.isEmpty() && ItemStack.isSameItemSameComponents(st, named(name, 1))) {
                total += st.getCount();
            }
        }
        return total;
    }
}
