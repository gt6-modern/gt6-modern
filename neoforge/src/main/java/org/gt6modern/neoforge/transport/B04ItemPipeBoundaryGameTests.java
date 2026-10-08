// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.transport.TransportEdge;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Native boundary tests for the B04 PR381 item-pipe fixes. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ItemPipeBoundaryGameTests {
    private static final BlockPos CENTER = new BlockPos(3, 2, 3);
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_item_pipe_boundaries";

    private static final ResourceLocation CATALOG_A =
        ResourceLocation.parse("gt6modern:transport/item_pipe/25002");
    private static final ResourceLocation CATALOG_B =
        ResourceLocation.parse("gt6modern:transport/item_pipe/25003");

    private static final String PIPE_FACE_BLOCKED =
        "message.gt6modern.cover.item_filter.pipe_face_blocked";
    private static final String FILTER_CONFIGURED =
        "message.gt6modern.cover.item_filter.configured";

    private static Block catalog25002() {
        return Gt6Blocks.catalogTransportBlocks().get(CATALOG_A).get();
    }

    private static Block catalog25003() {
        return Gt6Blocks.catalogTransportBlocks().get(CATALOG_B).get();
    }

    private static Block brassBlock() {
        return Gt6Blocks.BRASS_ITEM_PIPE.get();
    }

    private static Block bronzeBlock() {
        return Gt6Blocks.BRONZE_FLUID_PIPE.get();
    }

    private static void clear(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.AIR);
        for (Direction direction : Direction.values()) {
            helper.setBlock(CENTER.relative(direction), Blocks.AIR);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static void assertNotNull(Object value, String message) {
        if (value == null) {
            throw new GameTestAssertException(message);
        }
    }

    private static TransportLevelGraph graph(GameTestHelper helper) {
        return Gt6TransportNetworks.networkIfPresent(helper.getLevel())
            .orElseThrow(() -> new GameTestAssertException("missing transport graph"));
    }

    private static boolean armTowards(GameTestHelper helper, BlockPos pos, Direction direction) {
        BlockState state = helper.getBlockState(pos);
        if (state.getBlock() == Blocks.AIR) {
            return false;
        }
        return state.getValue(TransportConnectionGeometry.property(direction));
    }

    private static void assertPair(GameTestHelper helper, BlockPos a, BlockPos b, Direction face,
                                   boolean expected) {
        boolean left = armTowards(helper, a, face);
        boolean right = armTowards(helper, b, face.getOpposite());
        if (left != expected || right != expected) {
            throw new GameTestAssertException(
                "Arms left=" + left + " right=" + right + " expected=" + expected
                    + " face=" + face);
        }
        TransportLevelGraph graph = graph(helper);
        BlockPos absA = helper.absolutePos(a);
        BlockPos absB = helper.absolutePos(b);
        require(graph.contains(absA), "graph missing node at " + absA);
        require(graph.contains(absB), "graph missing node at " + absB);
        TransportEdge edge = TransportEdge.between(graph.nodeIdAt(absA), graph.nodeIdAt(absB));
        boolean present = graph.edges().contains(edge);
        if (present != expected) {
            throw new GameTestAssertException(
                "Graph edge present=" + present + " expected=" + expected + " face=" + face);
        }
    }

    private static void assertEndpointArm(GameTestHelper helper, BlockPos pos, Direction side,
                                          boolean expected) {
        boolean arm = armTowards(helper, pos, side);
        if (arm != expected) {
            throw new GameTestAssertException(
                "Endpoint arm=" + arm + " expected=" + expected + " side=" + side);
        }
    }

    private static void assertNoNode(GameTestHelper helper, BlockPos pos) {
        TransportLevelGraph graph = graph(helper);
        require(!graph.contains(helper.absolutePos(pos)),
            "graph unexpectedly contains " + helper.absolutePos(pos));
    }

    private static Player player(GameTestHelper helper, List<Component> messages) {
        return new Player(helper.getLevel(), BlockPos.ZERO, 0,
            new GameProfile(UUID.randomUUID(), "b04-test")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
            @Override public boolean isLocalPlayer() { return true; }
            @Override public void displayClientMessage(Component message, boolean actionBar) {
                messages.add(message);
            }
        };
    }

    private static boolean hasKey(List<Component> messages, String key) {
        return messages.stream().anyMatch(message ->
            message.getContents() instanceof TranslatableContents text
                && text.getKey().equals(key));
    }

    private static long countKey(List<Component> messages, String key) {
        return messages.stream().filter(message ->
            message.getContents() instanceof TranslatableContents text
                && text.getKey().equals(key)).count();
    }

    private static ItemStack filterStack(int count) {
        return new ItemStack(Gt6Items.ITEM_FILTER_COVER.get(), count);
    }

    private static BlockHitResult faceHit(GameTestHelper helper, BlockPos pos, Direction side) {
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(pos));
        Vec3 hit = center.add(
            side.getStepX() * 0.5, side.getStepY() * 0.5, side.getStepZ() * 0.5
        );
        return new BlockHitResult(hit, side, helper.absolutePos(pos), false);
    }

    private static ItemInteractionResult use(GameTestHelper helper, BlockPos pos, Direction side,
                                         Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = faceHit(helper, pos, side);
        return SideAttachmentInteractions.useItemOn(stack, helper.getLevel(), helper.absolutePos(pos),
            player, hit);
    }

    private static SideAttachment attachmentAt(GameTestHelper helper, BlockPos pos, Direction side) {
        if (!(helper.getBlockEntity(pos) instanceof SideAttachmentHost host)) {
            return null;
        }
        return host.attachments()
            .attachment(AttachmentDirections.attachmentSide(side))
            .orElse(null);
    }

    private static boolean hasAttachment(GameTestHelper helper, BlockPos pos, Direction side) {
        return attachmentAt(helper, pos, side) != null;
    }

    private static void removeAttachment(GameTestHelper helper, BlockPos pos, Direction side) {
        if (!(helper.getBlockEntity(pos) instanceof SideAttachmentHost host)) {
            throw new GameTestAssertException("missing attachment host at " + pos);
        }
        host.attachments().remove(AttachmentDirections.attachmentSide(side));
    }

    /**
     * Places A at CENTER and B at CENTER.relative(face). When {@code reverse} the placement
     * notifications occur in the opposite call order, without swapping block identities.
     */
    private static void placePair(GameTestHelper helper, Direction face,
                                  BlockState aState, BlockState bState, boolean reverse) {
        BlockPos a = CENTER;
        BlockPos b = CENTER.relative(face);
        if (reverse) {
            helper.setBlock(b, bState);
            helper.setBlock(a, aState);
        } else {
            helper.setBlock(a, aState);
            helper.setBlock(b, bState);
        }
    }

    // (a) Cross-lane isolation plus replacement back to same lane.
    @GameTest(template = TEMPLATE, batch = BATCH)
    public void catalogVsBrassAllFacesBothOrdersAndReplacement(GameTestHelper helper) {
        for (Direction face : Direction.values()) {
            for (boolean reverse : new boolean[]{false, true}) {
                clear(helper);
                placePair(helper, face, catalog25002().defaultBlockState(),
                    brassBlock().defaultBlockState(), reverse);
                assertPair(helper, CENTER, CENTER.relative(face), face, false);
                TransportNodeHost own =
                    (TransportNodeHost) helper.getBlockEntity(CENTER);
                TransportNodeHost other =
                    (TransportNodeHost) helper.getBlockEntity(CENTER.relative(face));
                require(!own.canConnectTransport(face, other),
                    "direct catalog->brass must be denied");
                require(!other.canConnectTransport(face.getOpposite(), own),
                    "direct brass->catalog must be denied");

                // Replace B with air: A own arm must drop and B must leave the graph.
                helper.setBlock(CENTER.relative(face), Blocks.AIR);
                assertEndpointArm(helper, CENTER, face, false);
                assertNoNode(helper, CENTER.relative(face));

                // Same lane: catalog A + catalog B connect.
                helper.setBlock(CENTER.relative(face), catalog25003().defaultBlockState());
                assertPair(helper, CENTER, CENTER.relative(face), face, true);

                // Re-cross with Brass B: disconnected again.
                helper.setBlock(CENTER.relative(face), brassBlock().defaultBlockState());
                assertPair(helper, CENTER, CENTER.relative(face), face, false);
            }
        }
        helper.succeed();
    }

    // Reverse source identity variant: Brass at A, catalog at B.
    @GameTest(template = TEMPLATE, batch = BATCH)
    public void brassSourceVsCatalogAllFacesBothOrders(GameTestHelper helper) {
        for (Direction face : Direction.values()) {
            for (boolean reverse : new boolean[]{false, true}) {
                clear(helper);
                placePair(helper, face, brassBlock().defaultBlockState(),
                    catalog25002().defaultBlockState(), reverse);
                assertPair(helper, CENTER, CENTER.relative(face), face, false);
                TransportNodeHost own =
                    (TransportNodeHost) helper.getBlockEntity(CENTER);
                TransportNodeHost other =
                    (TransportNodeHost) helper.getBlockEntity(CENTER.relative(face));
                require(!own.canConnectTransport(face, other),
                    "direct brass->catalog must be denied");
                require(!other.canConnectTransport(face.getOpposite(), own),
                    "direct catalog->brass must be denied");
            }
        }
        helper.succeed();
    }

    // (b) Positive same-lane control for all faces/orders.
    @GameTest(template = TEMPLATE, batch = BATCH)
    public void positiveSameLaneControlsAllFacesBothOrders(GameTestHelper helper) {
        BlockState[][] lanes = new BlockState[][]{
            {catalog25002().defaultBlockState(), catalog25003().defaultBlockState()},
            {brassBlock().defaultBlockState(), brassBlock().defaultBlockState()},
            {bronzeBlock().defaultBlockState(), bronzeBlock().defaultBlockState()},
        };
        for (BlockState[] lane : lanes) {
            for (Direction face : Direction.values()) {
                for (boolean reverse : new boolean[]{false, true}) {
                    clear(helper);
                    placePair(helper, face, lane[0], lane[1], reverse);
                    assertPair(helper, CENTER, CENTER.relative(face), face, true);
                }
            }
        }
        helper.succeed();
    }

    // (c) Chest endpoint: pipe face arm true, chest never gains a transport node.
    @GameTest(template = TEMPLATE, batch = BATCH)
    public void chestEndpointConnectsForUnfilteredPipes(GameTestHelper helper) {
        Block[] pipes = new Block[]{catalog25002(), brassBlock()};
        for (Block pipe : pipes) {
            for (Direction face : Direction.values()) {
                for (boolean reverse : new boolean[]{false, true}) {
                    clear(helper);
                    placePair(helper, face, pipe.defaultBlockState(),
                        Blocks.CHEST.defaultBlockState(), reverse);
                    assertEndpointArm(helper, CENTER, face, true);
                    assertNoNode(helper, CENTER.relative(face));
                }
            }
        }
        helper.succeed();
    }

    // (d) Filter installation between actual item-pipe hosts is denied before consuming.
    @GameTest(template = TEMPLATE, batch = BATCH)
    public void filterInstallOnExistingPipeBlockedAcrossOrderedPairs(GameTestHelper helper) {
        Block[] itemBlocks = new Block[]{catalog25002(), brassBlock()};
        for (Block pipeA : itemBlocks) {
            for (Block pipeB : itemBlocks) {
                boolean expected = pipeA == pipeB;
                for (Direction face : Direction.values()) {
                    for (boolean reverse : new boolean[]{false, true}) {
                        clear(helper);
                        placePair(helper, face, pipeA.defaultBlockState(),
                            pipeB.defaultBlockState(), reverse);
                        assertPair(helper, CENTER, CENTER.relative(face), face, expected);

                        List<Component> messages = new ArrayList<>();
                        Player player = player(helper, messages);
                        ItemStack stack = filterStack(2);
                        ItemInteractionResult result =
                            use(helper, CENTER, face, player, stack);
                        require(result == ItemInteractionResult.SUCCESS,
                            "blocked install must return SUCCESS feedback");
                        require(stack.getCount() == 2, "filter consumed on blocked pipe face");
                        require(!hasAttachment(helper, CENTER, face),
                            "attachment present on own pipe face");
                        require(!hasAttachment(helper, CENTER.relative(face), face.getOpposite()),
                            "attachment present on neighbour pipe face");
                        require(countKey(messages, PIPE_FACE_BLOCKED) == 1,
                            "expected exactly one pipe_face_blocked feedback");
                        assertPair(helper, CENTER, CENTER.relative(face), face, expected);
                    }
                }
            }
        }
        helper.succeed();
    }

    // (e) Filter installed before the neighbour pipe arrives keeps both arms blocked.
    @GameTest(template = TEMPLATE, batch = BATCH)
    public void filterInstalledBeforeNeighborPipeStillBlocks(GameTestHelper helper) {
        Block[] itemBlocks = new Block[]{catalog25002(), brassBlock()};
        for (Block pipeA : itemBlocks) {
            for (Block pipeB : itemBlocks) {
                boolean sameLane = pipeA == pipeB;
                for (Direction face : Direction.values()) {
                    clear(helper);
                    helper.setBlock(CENTER, pipeA.defaultBlockState());
                    require(!hasAttachment(helper, CENTER, face),
                        "unexpected attachment before install");

                    List<Component> messages = new ArrayList<>();
                    Player player = player(helper, messages);
                    ItemStack stack = filterStack(2);
                    ItemInteractionResult result = use(helper, CENTER, face, player, stack);
                    require(result == ItemInteractionResult.SUCCESS,
                        "pre-install filter must succeed");
                    require(stack.getCount() == 1, "filter count must drop to 1");
                    SideAttachment attached = attachmentAt(helper, CENTER, face);
                    assertNotNull(attached, "filter missing after pre-install");
                    require(!hasKey(messages, PIPE_FACE_BLOCKED),
                        "unexpected blocked feedback facing air");

                    // Now bring in the neighbour pipe; arms must stay false.
                    helper.setBlock(CENTER.relative(face), pipeB.defaultBlockState());
                    assertPair(helper, CENTER, CENTER.relative(face), face, false);
                    SideAttachment afterNeighbor = attachmentAt(helper, CENTER, face);
                    assertNotNull(afterNeighbor,
                        "filter lost when neighbour pipe arrived on face " + face);
                    require(afterNeighbor.id().equals(Gt6Attachments.ITEM_FILTER.id()),
                        "unexpected attachment id after neighbour arrived on face " + face);

                    removeAttachment(helper, CENTER, face);
                    assertPair(helper, CENTER, CENTER.relative(face), face, sameLane);
                }
            }
        }
        helper.succeed();
    }

    // (f) Filter is installable and functional on the chest-facing side.
    @GameTest(template = TEMPLATE, batch = BATCH)
    public void pipeFacingChestFilterInstallableAllFacesBothOrders(GameTestHelper helper) {
        Block[] pipes = new Block[]{catalog25002(), brassBlock()};
        for (Block pipe : pipes) {
            for (Direction face : Direction.values()) {
                for (boolean filterFirst : new boolean[]{true, false}) {
                    clear(helper);
                    helper.setBlock(CENTER, pipe.defaultBlockState());
                    if (filterFirst) {
                        installFilterFacingChest(helper, face);
                        helper.setBlock(CENTER.relative(face), Blocks.CHEST.defaultBlockState());
                    } else {
                        helper.setBlock(CENTER.relative(face), Blocks.CHEST.defaultBlockState());
                        installFilterFacingChest(helper, face);
                    }
                    SideAttachment attached = attachmentAt(helper, CENTER, face);
                    assertNotNull(attached, "filter absent facing chest");
                    require(attached.id().equals(Gt6Attachments.ITEM_FILTER.id()),
                        "unexpected attachment id facing chest");

                    exerciseWhitelistFacingChest(helper, face);
                }
            }
        }
        helper.succeed();
    }

    private static void installFilterFacingChest(GameTestHelper helper, Direction face) {
        List<Component> messages = new ArrayList<>();
        Player player = player(helper, messages);
        ItemStack stack = filterStack(2);
        ItemInteractionResult result = use(helper, CENTER, face, player, stack);
        require(result == ItemInteractionResult.SUCCESS, "filter install facing chest must succeed");
        require(stack.getCount() == 1, "filter count must drop to 1 facing chest");
        require(!hasKey(messages, PIPE_FACE_BLOCKED),
            "unexpected rejection facing chest");
    }

    private static void exerciseWhitelistFacingChest(GameTestHelper helper, Direction face) {
        // Configure the whitelist with iron via real interaction.
        List<Component> configureMessages = new ArrayList<>();
        Player configurator = player(helper, configureMessages);
        ItemStack configStack = new ItemStack(Items.IRON_INGOT, 2);
        ItemInteractionResult configureResult =
            use(helper, CENTER, face, configurator, configStack);
        require(configureResult == ItemInteractionResult.SUCCESS,
            "filter configuration must succeed");
        require(configStack.getCount() == 2,
            "configuration must not consume the held sample");
        require(hasKey(configureMessages, FILTER_CONFIGURED),
            "missing filter configured feedback");

        IItemHandler handler = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, helper.absolutePos(CENTER), face);
        assertNotNull(handler, "Sided item capability missing");

        ItemStack gold = new ItemStack(Items.GOLD_INGOT, 1);
        ItemStack remainderGold = handler.insertItem(0, gold, false);
        require(remainderGold.getCount() == gold.getCount(),
            "un-whitelisted gold accepted");
        require(handler.getStackInSlot(0).isEmpty(),
            "storage must stay empty after rejected gold");

        ItemStack iron = new ItemStack(Items.IRON_INGOT, 1);
        ItemStack remainderIron = handler.insertItem(0, iron, false);
        require(remainderIron.isEmpty(), "whitelisted iron rejected");

        ItemStack extracted = handler.extractItem(0, 1, false);
        require(extracted.getCount() == 1, "expected to extract one iron");
        require(extracted.is(Items.IRON_INGOT), "extracted item must be iron");
        require(handler.getStackInSlot(0).isEmpty(),
            "storage must stay empty after extraction");
    }
}
