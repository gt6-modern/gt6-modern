// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.authlib.GameProfile;
import java.lang.reflect.Field;
import java.util.Optional;
import net.minecraft.world.InteractionResult;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.attachment.covers.ResourceFilterCoverBehavior;
import org.gt6modern.core.attachment.covers.ResourceFilterMode;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.SideAttachmentHost;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Items;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.portal.PortalRedstoneRelay;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;

/**
 * B04 portal cross-world lifecycle regression holder (cache / held-view boundary).
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04PortalCrossWorldGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_portal_lifecycle";
    private static final int TIMEOUT_TICKS = 900;
    private static final int CHEST_SLOTS = 27;

    private B04PortalCrossWorldGameTests() {
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
    public static void portalNullCacheRecoversAfterNaturalPairAndReconnect(GameTestHelper helper) {
        PairFixture fixture = PairFixture.allocate(1_110_000, 1_110_000);
        fixture.setup(helper, "cw_null_recover", false);

        ServerLevel overworld = fixture.overworld;
        ServerLevel nether = fixture.nether;
        BlockPos aPos = fixture.aPos;
        BlockPos bPos = fixture.bPos;
        BlockPos chestPos = fixture.bChestPos;

        ItemStack expected = taggedIron();

        BlockCapabilityCache<IItemHandler, Direction>[] sourceCache = newRef();
        BlockCapabilityCache<IItemHandler, Direction>[] secondCache = newRef();
        int[] sourceInvalid = {0};
        int[] secondInvalid = {0};
        long[] aOwn = {-1};
        long[] bOwn = {-1};
        MachineBlockEntity[] removedB = {null};
        IItemHandler[] retainedView = {null};
        ChestBlockEntity[] chestRef = {null};
        ItemStack[] snapshot = new ItemStack[CHEST_SLOTS];

        MachineBlockEntity originalA = fixture.aBe();
        require(originalA != null, "source A BE null at local setup");

        helper.startSequence()
                .thenExecute(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe != null && bBe != null, "portal BEs missing pre-activation");
                    require(aBe.portal() != null && !aBe.portal().active(),
                            "A portal runtime active before expected null phase");
                    require(bBe.portal() != null && !bBe.portal().active(),
                            "B portal runtime active before expected null phase");
                    chestRef[0] = requireChest(nether, chestPos);
                    sourceCache[0] = BlockCapabilityCache.create(
                            Capabilities.ItemHandler.BLOCK,
                            overworld,
                            aPos,
                            Direction.NORTH,
                            () -> !fixture.closed,
                            () -> sourceInvalid[0]++);
                })
                .thenWaitUntil(() -> {
                    IItemHandler h = sourceCache[0].getCapability();
                    require(h == null, "cache returned non-null before natural activation");
                })
                .thenExecute(() -> {
                    require(chestCount(chestRef[0], expected) == 0,
                            "chest not empty at initial-null phase");
                    System.out.println("[B04-CW1] initial null confirmed, inval=" + sourceInvalid[0]);
                    PairFixture.activate(fixture.aPlayer, overworld, aPos);
                    PairFixture.activate(fixture.bPlayer, nether, bPos);
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe != null && bBe != null, "portal BEs missing");
                    require(aBe.portal() != null && bBe.portal() != null, "portal runtime missing");
                    require(aBe.portal().active() && bBe.portal().active(), "portals not active");
                    require(aBe.portal().isRegistered() && bBe.portal().isRegistered(),
                            "portals not registered");
                    long a = readNodeId(aBe.portal());
                    long b = readNodeId(bBe.portal());
                    require(a > 0 && b > 0 && a != b, "own node ids a=" + a + " b=" + b);
                    require(aBe.portal().targetNodeId() == b,
                            "A target " + aBe.portal().targetNodeId() + " != B own " + b);
                    require(bBe.portal().targetNodeId() == a,
                            "B target " + bBe.portal().targetNodeId() + " != A own " + a);
                    aOwn[0] = a;
                    bOwn[0] = b;
                })
                .thenWaitUntil(() -> {
                    IItemHandler h = sourceCache[0].getCapability();
                    require(h != null, "same cache did not recover after natural pair");
                    require(sourceInvalid[0] > 0,
                            "invalidation counter not advanced after recovery");
                    retainedView[0] = h;
                })
                .thenExecute(() -> {
                    ChestBlockEntity chest = chestRef[0];
                    ItemStack simIn = retainedView[0].insertItem(0, expected.copy(), true);
                    require(simIn.isEmpty(), "simulate insert remainder=" + simIn);
                    require(chestCount(chest, expected) == 0,
                            "simulate mutated chest " + chestCount(chest, expected));
                    ItemStack execIn = retainedView[0].insertItem(0, expected.copy(), false);
                    require(execIn.isEmpty(), "execute remainder=" + execIn);
                    require(chestCount(chest, expected) == expected.getCount(),
                            "execute count " + chestCount(chest, expected));
                    System.out.println("[B04-CW1] recovered ids a=" + aOwn[0] + " b=" + bOwn[0]
                            + " inval=" + sourceInvalid[0]);
                })
                .thenExecute(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    ChestBlockEntity chest = chestRef[0];
                    require(aBe != null && bBe != null, "portal BEs missing pre-removal");
                    require(aBe.portal() != null && aBe.portal().targetNodeId() == bOwn[0],
                            "A target not B own pre-removal");
                    require(chestCount(chest, expected) == expected.getCount(),
                            "chest not 5 pre-removal");
                    removedB[0] = bBe;
                    boolean removed = nether.removeBlock(bPos, false);
                    require(removed, "B portal block not removed");
                    require(nether.getBlockState(bPos).isAir(), "B not air after removal");
                    require(bBe.isRemoved(), "B BE not removed during removal");
                    require(fixture.aBe() == aBe, "A object changed after removal");
                    ChestBlockEntity live = requireChest(nether, chestPos);
                    require(live == chest, "chest object changed after removal");
                    require(chestCount(live, expected) == expected.getCount(),
                            "chest mutated by removal " + chestCount(live, expected));
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    require(aBe != null && aBe.portal() != null, "A portal runtime missing");
                    require(aBe.portal().targetNodeId() < 0,
                            "A target still " + aBe.portal().targetNodeId() + " after removal");
                })
                .thenExecute(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    require(aBe == originalA, "A identity changed at negative phase");
                    ChestBlockEntity chest = chestRef[0];
                    require(chest == requireChest(nether, chestPos),
                            "chest object changed at negative phase");
                    for (int i = 0; i < CHEST_SLOTS; i++) {
                        snapshot[i] = chest.getItem(i).copy();
                    }
                    IItemHandler view = retainedView[0];
                    IItemHandler cached = sourceCache[0].getCapability();
                    ItemStack cachedSimIn = cached == null ? expected.copy()
                            : cached.insertItem(0, expected.copy(), true);
                    ItemStack cachedExecIn = cached == null ? expected.copy()
                            : cached.insertItem(0, expected.copy(), false);
                    ItemStack cachedSimOut = cached == null ? ItemStack.EMPTY
                            : cached.extractItem(0, 1, true);
                    ItemStack cachedExecOut = cached == null ? ItemStack.EMPTY
                            : cached.extractItem(0, 1, false);
                    ItemStack heldSimIn = view.insertItem(0, expected.copy(), true);
                    ItemStack heldExecIn = view.insertItem(0, expected.copy(), false);
                    ItemStack heldSimOut = view.extractItem(0, 1, true);
                    ItemStack heldExecOut = view.extractItem(0, 1, false);
                    require(ItemStack.matches(expected, cachedSimIn),
                            "stale cached simulate insert rejected input");
                    require(ItemStack.matches(expected, cachedExecIn),
                            "stale cached executed insert rejected input");
                    require(cachedSimOut.isEmpty(), "stale cached simulated extract=" + cachedSimOut);
                    require(cachedExecOut.isEmpty(), "stale cached executed extract=" + cachedExecOut);
                    require(ItemStack.matches(expected, heldSimIn),
                            "retained view simulate insert rejected input");
                    require(ItemStack.matches(expected, heldExecIn),
                            "retained view execute insert rejected input");
                    require(heldSimOut.isEmpty(), "retained view simulated extract=" + heldSimOut);
                    require(heldExecOut.isEmpty(), "retained view executed extract=" + heldExecOut);
                    require(chestCount(chest, expected) == expected.getCount(),
                            "chest count changed through stale-view probe");
                    for (int i = 0; i < CHEST_SLOTS; i++) {
                        require(ItemStack.matches(snapshot[i], chest.getItem(i)),
                                "slot " + i + " mutated by stale-view probe");
                    }
                    System.out.println("[B04-CW1] post-removal probe ok, inval=" + sourceInvalid[0]);
                })
                .thenExecute(() -> {
                    secondCache[0] = BlockCapabilityCache.create(
                            Capabilities.ItemHandler.BLOCK,
                            overworld,
                            aPos,
                            Direction.NORTH,
                            () -> !fixture.closed,
                            () -> secondInvalid[0]++);
                })
                .thenWaitUntil(() -> {
                    IItemHandler h = secondCache[0].getCapability();
                    require(h == null, "second cache returned non-null while disconnected");
                })
                .thenExecute(() -> {
                    fixture.place(nether, bPos, portalBlock().defaultBlockState());
                    MachineBlockEntity newB = fixture.bBe();
                    require(newB != null, "B not MachineBlockEntity after replacement");
                    require(newB != removedB[0], "replacement B is the old removed BE");
                    require(newB.portal() != null && !newB.portal().active(),
                            "replacement B active before activation");
                    PairFixture.activate(fixture.bPlayer, nether, bPos);
                    require(newB.portal() != null && newB.portal().active(),
                            "replacement B not active after activation");
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe != null && bBe != null, "portal BEs missing post-reconnect");
                    require(aBe == originalA, "A identity changed at reconnect");
                    require(aBe.portal() != null && bBe.portal() != null,
                            "portal runtime missing post-reconnect");
                    require(aBe.portal().isRegistered() && bBe.portal().isRegistered(),
                            "portals not registered post-reconnect");
                    long a = readNodeId(aBe.portal());
                    long b = readNodeId(bBe.portal());
                    require(aOwn[0] > 0 && a == aOwn[0],
                            "source A own id changed: was " + aOwn[0] + " now " + a);
                    require(b > 0 && b != bOwn[0], "replacement B own id reused old " + b);
                    require(aBe.portal().targetNodeId() == b,
                            "A target " + aBe.portal().targetNodeId() + " != new B own " + b);
                    require(bBe.portal().targetNodeId() == a,
                            "new B target " + bBe.portal().targetNodeId() + " != A own " + a);
                    bOwn[0] = b;
                })
                .thenWaitUntil(() -> {
                    IItemHandler h = secondCache[0].getCapability();
                    require(h != null, "second cache did not become non-null after reconnect");
                    require(secondInvalid[0] > 0,
                            "second cache invalidation counter not advanced");
                })
                .thenExecute(() -> {
                    IItemHandler view = retainedView[0];
                    ChestBlockEntity chest = chestRef[0];
                    ItemStack simIn = view.insertItem(0, expected.copy(), true);
                    require(simIn.isEmpty(), "recovered retained simulate remainder=" + simIn);
                    require(chestCount(chest, expected) == expected.getCount(),
                            "recovered retained simulate mutated chest");
                    IItemHandler second = secondCache[0].getCapability();
                    require(second != null, "second cache went null before final insert");
                    ItemStack execIn = second.insertItem(0, expected.copy(), false);
                    require(execIn.isEmpty(), "second cache execute remainder=" + execIn);
                    require(chestCount(chest, expected) == expected.getCount() * 2,
                            "chest not 10 after second-cache insert: "
                                    + chestCount(chest, expected));
                    require(chest.getItem(0).getCount() == expected.getCount() * 2,
                            "slot 0 not expected10: " + chest.getItem(0));
                    for (int i = 1; i < CHEST_SLOTS; i++) {
                        require(ItemStack.matches(snapshot[i], chest.getItem(i)),
                                "slot " + i + " changed by second-cache insert");
                    }
                    System.out.println("[B04-CW1] final ids a=" + aOwn[0] + " b=" + bOwn[0]
                            + " sourceInvalid=" + sourceInvalid[0]
                            + " secondInvalid=" + secondInvalid[0]
                            + " chestCount=" + chestCount(chest, expected));
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
    public static void portalCacheRejectsLostRemotePortalWhileInventoryStaysLive(GameTestHelper helper) {
        PairFixture fixture = PairFixture.allocate(1_100_000, 1_100_000);
        fixture.setup(helper, "cw_cache");

        ServerLevel overworld = fixture.overworld;
        ServerLevel nether = fixture.nether;
        BlockPos aPos = fixture.aPos;
        BlockPos bPos = fixture.bPos;
        BlockPos chestPos = fixture.bChestPos;

        ItemStack expected = taggedIron();

        boolean[] positiveDone = {false};
        long[] aOwnNodeId = {-1};
        long[] bOwnNodeId = {-1};

        IItemHandler[] heldView = {null};
        BlockCapabilityCache<IItemHandler, Direction>[] cacheRef = newRef();
        int[] invalidationCount = {0};
        ChestBlockEntity[] chestRef = {null};
        MachineBlockEntity[] aOriginal = {null};
        MachineBlockEntity[] bOriginal = {null};
        boolean[] removedPhaseDone = {false};

        // Snapshot of all 27 chest slots captured before any negative operation.
        ItemStack[] snapshot = new ItemStack[CHEST_SLOTS];

        helper.startSequence()
                .thenWaitUntil(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe != null && bBe != null, "portal BEs missing");
                    require(aBe.portal() != null && bBe.portal() != null, "portal runtime missing");
                    require(aBe.portal().active() && bBe.portal().active(), "portals not active");
                    require(aBe.portal().isRegistered() && bBe.portal().isRegistered(),
                            "portals not registered");
                    long aOwn = readNodeId(aBe.portal());
                    long bOwn = readNodeId(bBe.portal());
                    require(aOwn > 0 && bOwn > 0 && aOwn != bOwn,
                            "own node ids not assigned a=" + aOwn + " b=" + bOwn);
                    require(aBe.portal().targetNodeId() == bOwn,
                            "A target " + aBe.portal().targetNodeId() + " != B own " + bOwn);
                    require(bBe.portal().targetNodeId() == aOwn,
                            "B target " + bBe.portal().targetNodeId() + " != A own " + aOwn);
                    aOwnNodeId[0] = aOwn;
                    bOwnNodeId[0] = bOwn;
                })
                .thenExecute(() -> {
                    ChestBlockEntity chest = requireChest(nether, chestPos);
                    chestRef[0] = chest;
                    aOriginal[0] = fixture.aBe();
                    bOriginal[0] = fixture.bBe();
                    cacheRef[0] = BlockCapabilityCache.create(
                            Capabilities.ItemHandler.BLOCK,
                            overworld,
                            aPos,
                            Direction.NORTH,
                            () -> !fixture.closed && !aOriginal[0].isRemoved(),
                            () -> invalidationCount[0]++);
                })
                .thenWaitUntil(() -> {
                    IItemHandler h = cacheRef[0].getCapability();
                    require(h != null, "positive phase: cache returned null handler");
                    heldView[0] = h;
                })
                .thenExecute(() -> {
                    IItemHandler view = heldView[0];
                    ChestBlockEntity chest = chestRef[0];

                    ItemStack simIn = view.insertItem(0, expected.copy(), true);
                    require(simIn.isEmpty(),
                            "positive simulate insert must be fully acceptable, remainder=" + simIn);
                    require(chestCount(chest, expected) == 0,
                            "positive simulate must not mutate chest, count="
                                    + chestCount(chest, expected));

                    ItemStack execIn = view.insertItem(0, expected.copy(), false);
                    require(execIn.isEmpty(), "positive execute left " + execIn);
                    require(chestCount(chest, expected) == expected.getCount(),
                            "positive execute wrong count " + chestCount(chest, expected));

                    System.out.println("[B04-CW] positive phase: chest=" + chestCount(chest, expected)
                            + " expected=" + expected.getCount()
                            + " inval=" + invalidationCount[0]);

                    positiveDone[0] = true;
                })
                .thenExecute(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    ChestBlockEntity chest = chestRef[0];
                    require(aBe == aOriginal[0], "A identity changed pre-removal");
                    require(bBe == bOriginal[0], "B identity changed pre-removal");
                    long oldTarget = aBe.portal().targetNodeId();
                    require(oldTarget == bOwnNodeId[0], "A target changed pre-removal: " + oldTarget);
                    require(chestCount(chest, expected) == expected.getCount(),
                            "chest count changed pre-removal");

                    boolean removed = nether.removeBlock(bPos, false);
                    require(removed, "B portal block not removed");
                    require(nether.getBlockState(bPos).isAir(), "B not air after removal");

                    require(bOriginal[0].isRemoved(), "B BE not removed after block removal");
                    require(fixture.aBe() == aOriginal[0], "A object changed after removal");
                    ChestBlockEntity chestAfter = requireChest(nether, chestPos);
                    require(chestAfter == chest, "Nether chest object changed after removal");
                    require(chestCount(chest, expected) == expected.getCount(),
                            "chest mutated by removal: " + chestCount(chest, expected));

                    System.out.println("[B04-CW] removed phase: B gone, oldTarget=" + oldTarget
                            + " chest=" + chestCount(chest, expected)
                            + " inval=" + invalidationCount[0]);
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    long target = aBe.portal().targetNodeId();
                    require(target < 0, "A target still " + target + " after B removal");
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    List<String> failures = new ArrayList<>();
                    StringBuilder log = new StringBuilder("[B04-CW] removed phase negative:");

                    // (3) Negative phase beginning assertions.
                    MachineBlockEntity aBe = fixture.aBe();
                    require(aBe == aOriginal[0], "A identity changed at negative phase start");
                    require(!aOriginal[0].isRemoved(), "A BE removed at negative phase start");
                    ChestBlockEntity chest = requireChest(nether, chestPos);
                    require(chest == chestRef[0],
                            "Nether chest object changed at negative phase start");
                    require(!chest.isRemoved(), "Nether chest removed at negative phase start");

                    // Copy all 27 slots into snapshot before any negative operation.
                    for (int i = 0; i < CHEST_SLOTS; i++) {
                        snapshot[i] = chest.getItem(i).copy();
                    }

                    int before = chestCount(chest, expected);
                    IItemHandler cached = cacheRef[0].getCapability();

                    if (cached != null) {
                        ItemStack simIn = cached.insertItem(0, expected.copy(), true);
                        log.append(" cachedSimIn=").append(simIn.getCount());
                        ItemStack execIn = cached.insertItem(0, expected.copy(), false);
                        log.append(" cachedExecIn=").append(execIn.getCount());
                        ItemStack simOut = cached.extractItem(0, 1, true);
                        log.append(" cachedSimOut=").append(simOut.getCount());
                        ItemStack execOut = cached.extractItem(0, 1, false);
                        log.append(" cachedExecOut=").append(execOut.getCount());

                        if (!ItemStack.matches(expected, simIn)) {
                            failures.add("stale cached simulate insert accepted room, remainder="
                                    + simIn);
                        }
                        if (!ItemStack.matches(expected, execIn)) {
                            failures.add("stale cached executed insert left remainder="
                                    + execIn);
                        }
                        if (!simOut.isEmpty()) {
                            failures.add("stale cached simulated extract=" + simOut);
                        }
                        if (!execOut.isEmpty()) {
                            failures.add("stale cached executed extract=" + execOut);
                        }
                    } else {
                        log.append(" cached=null");
                    }

                    IItemHandler held = heldView[0];
                    ItemStack hSimIn = held.insertItem(0, expected.copy(), true);
                    log.append(" heldSimIn=").append(hSimIn.getCount());
                    ItemStack hExecIn = held.insertItem(0, expected.copy(), false);
                    log.append(" heldExecIn=").append(hExecIn.getCount());
                    ItemStack hSimOut = held.extractItem(0, 1, true);
                    log.append(" heldSimOut=").append(hSimOut.getCount());
                    ItemStack hExecOut = held.extractItem(0, 1, false);
                    log.append(" heldExecOut=").append(hExecOut.getCount());

                    if (!ItemStack.matches(expected, hSimIn)) {
                        failures.add("held handler simulated insert accepted room, remainder="
                                + hSimIn);
                    }
                    if (!ItemStack.matches(expected, hExecIn)) {
                        failures.add("held handler executed insert left remainder="
                                + hExecIn);
                    }
                    if (!hSimOut.isEmpty()) {
                        failures.add("held handler simulated extract=" + hSimOut);
                    }
                    if (!hExecOut.isEmpty()) {
                        failures.add("held handler executed extract=" + hExecOut);
                    }

                    int after = chestCount(chest, expected);
                    log.append(" chestBefore=").append(before).append(" chestAfter=").append(after);
                    log.append(" inval=").append(invalidationCount[0]);
                    System.out.println(log);

                    // (3) After all negative operations, compare each full slot with snapshot.
                    for (int i = 0; i < CHEST_SLOTS; i++) {
                        ItemStack actual = chest.getItem(i);
                        if (!ItemStack.matches(snapshot[i], actual)) {
                            failures.add("slot " + i + " mutated: expected=" + snapshot[i]
                                    + " actual=" + actual);
                        }
                    }

                    if (after != expected.getCount()) {
                        failures.add("chest mutated after disconnect: before=" + before
                                + " after=" + after);
                    }
                    if (!failures.isEmpty()) {
                        throw new GameTestAssertException(
                                "cache/held-view boundary breached while inventory stays live: "
                                        + String.join("; ", failures));
                    }

                    removedPhaseDone[0] = true;
                })
                .thenWaitUntil(() -> require(removedPhaseDone[0],
                        "removed phase did not complete"))
                .thenSucceed();
    }

    // ------------------------------------------------------------------
    // B04 cross-world portal null-cache recovery when the remote container
    // appears while the physical pair stays live. Same legal cache instance
    // must stay null across >=3 naturally ticking source ticks, then recover.
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
    public static void portalNullCacheRecoversWhenRemoteContainerAppears(GameTestHelper helper) {
        PairFixture fixture = PairFixture.allocate(1_120_000, 1_120_000);
        fixture.setup(helper, "cw_null_remote_chest", true);

        ServerLevel overworld = fixture.overworld;
        ServerLevel nether = fixture.nether;
        BlockPos aPos = fixture.aPos;
        BlockPos bPos = fixture.bPos;
        BlockPos chestPos = fixture.bChestPos;

        ItemStack expected = taggedIron();

        // Immediately after setup: remove ONLY the fixture's own empty chest at
        // bChestPos, keeping both physical portals live. This is a fixture-owned
        // block, so the synchronous removal happens before the sequence starts.
        ChestBlockEntity originalChest = requireChest(nether, chestPos);
        require(originalChest.isEmpty(), "original chest not empty after setup");
        boolean removedChest = nether.removeBlock(chestPos, false);
        require(removedChest, "fixture chest block not removed");
        require(nether.getBlockState(chestPos).isAir(),
                "fixture chest position not AIR after removal");
        require(originalChest.isRemoved(), "original chest BE not removed");

        // Capture original live identities; exact ids/ticks are observed after the
        // natural pair in thenWaitUntil (setup end may not have ticked naturally).
        MachineBlockEntity originalA = fixture.aBe();
        MachineBlockEntity originalB = fixture.bBe();
        require(originalA != null, "original A BE missing after setup");
        require(originalB != null, "original B BE missing after setup");
        require(originalA.portal() != null && originalA.portal().active(),
                "original A portal not active after setup");
        require(originalB.portal() != null && originalB.portal().active(),
                "original B portal not active after setup");

        BlockCapabilityCache<IItemHandler, Direction>[] cacheRef = newRef();
        int[] invalidation = {0};
        long[] aOwn = {-1};
        long[] bOwn = {-1};
        long[] observedTicks = {-1};
        ChestBlockEntity[] newChestRef = {null};
        IItemHandler[] recovered = {null};

        helper.startSequence()
                .thenWaitUntil(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe != null && bBe != null, "portal BEs missing after setup");
                    require(aBe == originalA, "A identity changed while pairing");
                    require(bBe == originalB, "B identity changed while pairing");
                    require(aBe.portal() != null && bBe.portal() != null,
                            "portal runtime missing after setup");
                    require(aBe.portal().active() && bBe.portal().active(),
                            "portals not active while pairing");
                    require(aBe.portal().isRegistered() && bBe.portal().isRegistered(),
                            "portals not registered while pairing");
                    long a = readNodeId(aBe.portal());
                    long b = readNodeId(bBe.portal());
                    require(a > 0 && b > 0 && a != b,
                            "own node ids not positive/distinct a=" + a + " b=" + b);
                    require(aBe.portal().targetNodeId() == b,
                            "A target " + aBe.portal().targetNodeId() + " != B own " + b);
                    require(bBe.portal().targetNodeId() == a,
                            "B target " + bBe.portal().targetNodeId() + " != A own " + a);
                    aOwn[0] = a;
                    bOwn[0] = b;
                    observedTicks[0] = aBe.observedServerTicks();
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe == originalA, "A identity changed during idle");
                    require(bBe == originalB, "B identity changed during idle");
                    require(aBe.portal() == originalA.portal(), "A runtime changed during idle");
                    require(bBe.portal() == originalB.portal(), "B runtime changed during idle");
                    require(aBe.portal().isRegistered() && bBe.portal().isRegistered(),
                            "portals unregistered during idle");
                    require(readNodeId(aBe.portal()) == aOwn[0], "A own id changed during idle");
                    require(readNodeId(bBe.portal()) == bOwn[0], "B own id changed during idle");
                    require(aBe.portal().targetNodeId() == bOwn[0],
                            "A target changed during idle");
                    require(bBe.portal().targetNodeId() == aOwn[0],
                            "B target changed during idle");
                    require(aBe.observedServerTicks() >= observedTicks[0] + 3,
                            "A observed ticks did not advance by >=3: was " + observedTicks[0]
                                    + " now " + aBe.observedServerTicks());

                    // Legal official cache at A/NORTH with real validity predicate.
                    cacheRef[0] = BlockCapabilityCache.create(
                            Capabilities.ItemHandler.BLOCK,
                            overworld,
                            aPos,
                            Direction.NORTH,
                            () -> !fixture.closed,
                            () -> invalidation[0]++);

                    IItemHandler h = cacheRef[0].getCapability();
                    require(h == null,
                            "cache returned non-null while pair live and remote container AIR");
                    require(invalidation[0] == 0,
                            "invalidation counter nonzero while remote container absent: "
                                    + invalidation[0]);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe == originalA, "A identity changed before placement");
                    require(bBe == originalB, "B identity changed before placement");
                    require(aBe.portal().isRegistered() && bBe.portal().isRegistered(),
                            "portals unregistered before placement");
                    require(readNodeId(aBe.portal()) == aOwn[0],
                            "A own id changed before placement");
                    require(readNodeId(bBe.portal()) == bOwn[0],
                            "B own id changed before placement");
                    require(aBe.portal().targetNodeId() == bOwn[0],
                            "A target changed before placement");
                    require(bBe.portal().targetNodeId() == aOwn[0],
                            "B target changed before placement");

                    IItemHandler stillNull = cacheRef[0].getCapability();
                    require(stillNull == null,
                            "same cache returned non-null while remote container still AIR");
                    require(invalidation[0] == 0,
                            "invalidation counter nonzero while remote container still AIR: "
                                    + invalidation[0]);

                    // Place a real chest at the removed remote position.
                    fixture.place(nether, chestPos, Blocks.CHEST.defaultBlockState());
                    ChestBlockEntity placed = requireChest(nether, chestPos);
                    require(placed != originalChest,
                            "placed chest reused the old removed instance");
                    newChestRef[0] = placed;
                })
                .thenWaitUntil(() -> {
                    IItemHandler h = cacheRef[0].getCapability();
                    require(h != null, "same cache did not observe the new remote container");
                    require(invalidation[0] > 0,
                            "invalidation counter not advanced after remote container appeared: "
                                    + invalidation[0]);
                    recovered[0] = h;
                })
                .thenExecute(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    ChestBlockEntity chest = newChestRef[0];
                    IItemHandler view = recovered[0];
                    require(aBe == originalA, "A identity changed after recovery");
                    require(bBe == originalB, "B identity changed after recovery");
                    require(chest != null, "placed chest missing after recovery");
                    require(chest == requireChest(nether, chestPos),
                            "chest object changed after recovery");
                    require(view != null, "recovered view not captured");
                    require(aBe.portal().isRegistered() && bBe.portal().isRegistered(),
                            "portals unregistered after recovery");
                    require(readNodeId(aBe.portal()) == aOwn[0],
                            "A own id changed after recovery");
                    require(readNodeId(bBe.portal()) == bOwn[0],
                            "B own id changed after recovery");
                    require(aBe.portal().targetNodeId() == bOwn[0],
                            "A target changed after recovery");
                    require(bBe.portal().targetNodeId() == aOwn[0],
                            "B target changed after recovery");

                    ItemStack simIn = view.insertItem(0, expected.copy(), true);
                    require(simIn.isEmpty(),
                            "SIMULATE not fully accepted, remainder=" + simIn.getCount());
                    require(chestCount(chest, expected) == 0,
                            "SIMULATE mutated chest count=" + chestCount(chest, expected));
                    for (int i = 0; i < CHEST_SLOTS; i++) {
                        require(chest.getItem(i).isEmpty(),
                                "SIMULATE mutated slot " + i + ": " + chest.getItem(i));
                    }

                    ItemStack execIn = view.insertItem(0, expected.copy(), false);
                    require(execIn.isEmpty(),
                            "EXECUTE not fully accepted, remainder=" + execIn.getCount());
                    require(ItemStack.matches(expected, chest.getItem(0)),
                            "slot 0 mismatch after EXECUTE: " + chest.getItem(0));
                    for (int i = 1; i < CHEST_SLOTS; i++) {
                        require(chest.getItem(i).isEmpty(),
                                "slot " + i + " not empty after EXECUTE: " + chest.getItem(i));
                    }
                    require(chestCount(chest, expected) == expected.getCount(),
                            "total tagged iron not " + expected.getCount() + ": "
                                    + chestCount(chest, expected));

                    System.out.println("[B04-CW-NULL] recovery ok aOwn=" + aOwn[0]
                            + " bOwn=" + bOwn[0]
                            + " ticksBefore=" + observedTicks[0]
                            + " ticksNow=" + aBe.observedServerTicks()
                            + " inval=" + invalidation[0]
                            + " chestCount=" + chestCount(chest, expected));
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------
    // B04 cross-world portal adjacency: two legitimate naturally paired
    // portals placed adjacent to each other must NOT autonomously forward
    // block-capability invalidation between one another. Observers are
    // registered read-only at each of the four live portal positions and
    // must show EXACTLY zero additional notifications across 45 natural
    // ticks once the pairs are stable, even though the A1/SOUTH face of
    // pair-2 points at an AIR position adjacent to pair-1 and vice versa.
    // One genuine recovery (a chest placed at B1.NORTH) happens; afterwards
    // the 45-tick window must leave all observer counters stable.
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
    public static void portalAdjacentPairsDoNotSelfInvalidate(GameTestHelper helper) {
        PairFixture fixture = PairFixture.allocate(1_130_000, 1_130_000);
        fixture.setup(helper, "cw_adjacent_pairs", true);

        ServerLevel overworld = fixture.overworld;
        ServerLevel nether = fixture.nether;
        BlockPos a0Pos = fixture.aPos;
        BlockPos b0Pos = fixture.bPos;

        // Placement/activation happens once before the sequence: extend each
        // existing pair with a second real portal directly to the east.
        BlockPos a1Pos = a0Pos.east();
        BlockPos b1Pos = b0Pos.east();
        fixture.place(overworld, a1Pos, portalBlock().defaultBlockState());
        fixture.place(nether, b1Pos, portalBlock().defaultBlockState());

        require(overworld.getBlockEntity(a1Pos) instanceof MachineBlockEntity,
                "A1 not MachineBlockEntity before activation");
        require(nether.getBlockEntity(b1Pos) instanceof MachineBlockEntity,
                "B1 not MachineBlockEntity before activation");

        // Same per-level survival players used by the fixture, same activation
        // path as the fixture's own portal activation.
        PairFixture.activate(fixture.aPlayer, overworld, a1Pos);
        PairFixture.activate(fixture.bPlayer, nether, b1Pos);

        require(overworld.getBlockEntity(a1Pos) instanceof MachineBlockEntity a1Pre
                && a1Pre.portal() != null && a1Pre.portal().active(),
                "A1 portal not active after activation");
        require(nether.getBlockEntity(b1Pos) instanceof MachineBlockEntity b1Pre
                && b1Pre.portal() != null && b1Pre.portal().active(),
                "B1 portal not active after activation");

        BlockPos chestB1Pos = b1Pos.north();

        // Capture the original four physical MachineBlockEntity references once
        // before the sequence so later phases can assert identity, not just ids.
        MachineBlockEntity origA0 = requirePortalBe(overworld, a0Pos, "A0");
        MachineBlockEntity origA1 = requirePortalBe(overworld, a1Pos, "A1");
        MachineBlockEntity origB0 = requirePortalBe(nether, b0Pos, "B0");
        MachineBlockEntity origB1 = requirePortalBe(nether, b1Pos, "B1");

        // Strong reference holding the four read-only observers alive until the
        // final assertion, guarding against any weak-ref invalidation in the
        // capability registry.
        net.neoforged.neoforge.capabilities.ICapabilityInvalidationListener[] observers =
                new net.neoforged.neoforge.capabilities.ICapabilityInvalidationListener[4];
        int[] counters = {0, 0, 0, 0};

        BlockCapabilityCache<IItemHandler, Direction>[] caches = newRef4();
        IItemHandler[] recovered = {null};

        long[] ownA0 = {-1};
        long[] ownA1 = {-1};
        long[] ownB0 = {-1};
        long[] ownB1 = {-1};
        int[] snapshotCounters = {0, 0, 0, 0};
        long[] snapshotTicks = {0, 0, 0, 0};
        long[] snapshotGameTime = {0, 0};

        helper.startSequence()
                // Natural pairing wait: four live portals, each pair matched by
                // own node id, without requiring registration before the tick.
                .thenWaitUntil(() -> {
                    MachineBlockEntity a0 = requirePortalBe(overworld, a0Pos, "A0");
                    MachineBlockEntity a1 = requirePortalBe(overworld, a1Pos, "A1");
                    MachineBlockEntity b0 = requirePortalBe(nether, b0Pos, "B0");
                    MachineBlockEntity b1 = requirePortalBe(nether, b1Pos, "B1");
                    require(a0.portal().active() && a1.portal().active()
                            && b0.portal().active() && b1.portal().active(),
                            "not all four portals active while pairing");
                    require(a0.portal().isRegistered() && a1.portal().isRegistered()
                            && b0.portal().isRegistered() && b1.portal().isRegistered(),
                            "not all four portals registered while pairing");
                    long a0Own = readNodeId(a0.portal());
                    long a1Own = readNodeId(a1.portal());
                    long b0Own = readNodeId(b0.portal());
                    long b1Own = readNodeId(b1.portal());
                    require(a0Own > 0 && a1Own > 0 && b0Own > 0 && b1Own > 0,
                            "own ids not positive a0=" + a0Own + " a1=" + a1Own
                                    + " b0=" + b0Own + " b1=" + b1Own);
                    require(a0Own != a1Own && a0Own != b0Own && a0Own != b1Own
                                    && a1Own != b0Own && a1Own != b1Own && b0Own != b1Own,
                            "own ids not all four distinct");
                    require(a0.portal().targetNodeId() == b0Own,
                            "A0 target " + a0.portal().targetNodeId() + " != B0 own " + b0Own);
                    require(b0.portal().targetNodeId() == a0Own,
                            "B0 target " + b0.portal().targetNodeId() + " != A0 own " + a0Own);
                    require(a1.portal().targetNodeId() == b1Own,
                            "A1 target " + a1.portal().targetNodeId() + " != B1 own " + b1Own);
                    require(b1.portal().targetNodeId() == a1Own,
                            "B1 target " + b1.portal().targetNodeId() + " != A1 own " + a1Own);
                    ownA0[0] = a0Own;
                    ownA1[0] = a1Own;
                    ownB0[0] = b0Own;
                    ownB1[0] = b1Own;
                })
                // Let watch bindings settle before registering observers.
                .thenIdle(3)
                // Register one read-only counting observer per portal position,
                // in order A0, A1, B0, B1. No world queries in callbacks.
                .thenExecute(() -> {
                    observers[0] = observer(counters, 0, fixture);
                    observers[1] = observer(counters, 1, fixture);
                    observers[2] = observer(counters, 2, fixture);
                    observers[3] = observer(counters, 3, fixture);
                    overworld.registerCapabilityListener(a0Pos, observers[0]);
                    overworld.registerCapabilityListener(a1Pos, observers[1]);
                    nether.registerCapabilityListener(b0Pos, observers[2]);
                    nether.registerCapabilityListener(b1Pos, observers[3]);

                    // Four legal caches on faces that do NOT point from a relay
                    // toward an adjacent portal block. A1/SOUTH faces AIR toward
                    // B1.NORTH; A0/UP and B0/UP and B1/UP face AIR.
                    caches[0] = createCache(overworld, a0Pos, Direction.UP, fixture);
                    caches[1] = createCache(overworld, a1Pos, Direction.SOUTH, fixture);
                    caches[2] = createCache(nether, b0Pos, Direction.UP, fixture);
                    caches[3] = createCache(nether, b1Pos, Direction.UP, fixture);

                    for (int i = 0; i < 4; i++) {
                        require(caches[i].getCapability() == null,
                                "cache " + i + " non-null while remote endpoint AIR");
                    }
                })
                // Real recovery: a real chest at B1.NORTH (the A1/SOUTH remote).
                .thenExecute(() -> {
                    fixture.place(nether, chestB1Pos, Blocks.CHEST.defaultBlockState());
                    ChestBlockEntity placed = requireChest(nether, chestB1Pos);
                    require(placed.isEmpty(), "placed recovery chest not empty");
                    require(counters[1] == 0,
                            "observer 1 fired before recovery chest existed");
                })
                // Same A1/SOUTH cache (index 1) must now observe non-null and
                // the observer at index 1 must have counted at least one event.
                .thenWaitUntil(() -> {
                    IItemHandler h = caches[1].getCapability();
                    require(h != null,
                            "A1/SOUTH cache did not observe the new remote container");
                    require(counters[1] > 0,
                            "observer 1 not advanced after recovery: " + counters[1]);
                    recovered[0] = h;
                })
                // Physical identities/ids/pairs still original after recovery.
                .thenExecute(() -> {
                    MachineBlockEntity a0 = requirePortalBe(overworld, a0Pos, "A0");
                    MachineBlockEntity a1 = requirePortalBe(overworld, a1Pos, "A1");
                    MachineBlockEntity b0 = requirePortalBe(nether, b0Pos, "B0");
                    MachineBlockEntity b1 = requirePortalBe(nether, b1Pos, "B1");
                    require(a0 == origA0, "A0 physical BE changed after recovery");
                    require(a1 == origA1, "A1 physical BE changed after recovery");
                    require(b0 == origB0, "B0 physical BE changed after recovery");
                    require(b1 == origB1, "B1 physical BE changed after recovery");
                    require(readNodeId(a0.portal()) == ownA0[0], "A0 own id changed after recovery");
                    require(readNodeId(a1.portal()) == ownA1[0], "A1 own id changed after recovery");
                    require(readNodeId(b0.portal()) == ownB0[0], "B0 own id changed after recovery");
                    require(readNodeId(b1.portal()) == ownB1[0], "B1 own id changed after recovery");
                    require(a0.portal().targetNodeId() == ownB0[0], "A0 target changed after recovery");
                    require(b0.portal().targetNodeId() == ownA0[0], "B0 target changed after recovery");
                    require(a1.portal().targetNodeId() == ownB1[0], "A1 target changed after recovery");
                    require(b1.portal().targetNodeId() == ownA1[0], "B1 target changed after recovery");
                })
                // Let the event settle before snapshotting.
                .thenIdle(10)
                // Snapshot counters/ticks/game times and re-check the three AIR
                // caches that must remain null, before the observation window.
                .thenExecute(() -> {
                    MachineBlockEntity a0 = requirePortalBe(overworld, a0Pos, "A0");
                    MachineBlockEntity a1 = requirePortalBe(overworld, a1Pos, "A1");
                    MachineBlockEntity b0 = requirePortalBe(nether, b0Pos, "B0");
                    MachineBlockEntity b1 = requirePortalBe(nether, b1Pos, "B1");
                    snapshotCounters[0] = counters[0];
                    snapshotCounters[1] = counters[1];
                    snapshotCounters[2] = counters[2];
                    snapshotCounters[3] = counters[3];
                    snapshotTicks[0] = a0.observedServerTicks();
                    snapshotTicks[1] = a1.observedServerTicks();
                    snapshotTicks[2] = b0.observedServerTicks();
                    snapshotTicks[3] = b1.observedServerTicks();
                    snapshotGameTime[0] = overworld.getGameTime();
                    snapshotGameTime[1] = nether.getGameTime();

                    require(caches[0].getCapability() == null,
                            "A0/UP cache non-null at snapshot");
                    require(caches[2].getCapability() == null,
                            "B0/UP cache non-null at snapshot");
                    require(caches[3].getCapability() == null,
                            "B1/UP cache non-null at snapshot");
                })
                // Observation window: no non-AIR-face invalidation may chain.
                .thenIdle(45)
                // Final assertions: counters EXACTLY unchanged, ticks and game
                // times advanced >= 45, identities/ids stable, refs live.
                .thenExecute(() -> {
                    MachineBlockEntity a0 = requirePortalBe(overworld, a0Pos, "A0");
                    MachineBlockEntity a1 = requirePortalBe(overworld, a1Pos, "A1");
                    MachineBlockEntity b0 = requirePortalBe(nether, b0Pos, "B0");
                    MachineBlockEntity b1 = requirePortalBe(nether, b1Pos, "B1");

                    require(a0 == origA0, "A0 physical BE changed at end");
                    require(a1 == origA1, "A1 physical BE changed at end");
                    require(b0 == origB0, "B0 physical BE changed at end");
                    require(b1 == origB1, "B1 physical BE changed at end");

                    require(counters[0] == snapshotCounters[0],
                            "A0 observer changed in window: " + snapshotCounters[0]
                                    + " -> " + counters[0]);
                    require(counters[1] == snapshotCounters[1],
                            "A1 observer changed in window: " + snapshotCounters[1]
                                    + " -> " + counters[1]);
                    require(counters[2] == snapshotCounters[2],
                            "B0 observer changed in window: " + snapshotCounters[2]
                                    + " -> " + counters[2]);
                    require(counters[3] == snapshotCounters[3],
                            "B1 observer changed in window: " + snapshotCounters[3]
                                    + " -> " + counters[3]);

                    require(a0.observedServerTicks() >= snapshotTicks[0] + 45,
                            "A0 ticks advanced < 45: " + snapshotTicks[0]
                                    + " -> " + a0.observedServerTicks());
                    require(a1.observedServerTicks() >= snapshotTicks[1] + 45,
                            "A1 ticks advanced < 45: " + snapshotTicks[1]
                                    + " -> " + a1.observedServerTicks());
                    require(b0.observedServerTicks() >= snapshotTicks[2] + 45,
                            "B0 ticks advanced < 45: " + snapshotTicks[2]
                                    + " -> " + b0.observedServerTicks());
                    require(b1.observedServerTicks() >= snapshotTicks[3] + 45,
                            "B1 ticks advanced < 45: " + snapshotTicks[3]
                                    + " -> " + b1.observedServerTicks());

                    require(overworld.getGameTime() >= snapshotGameTime[0] + 45,
                            "overworld game time advanced < 45");
                    require(nether.getGameTime() >= snapshotGameTime[1] + 45,
                            "nether game time advanced < 45");

                    require(readNodeId(a0.portal()) == ownA0[0], "A0 own id changed at end");
                    require(readNodeId(a1.portal()) == ownA1[0], "A1 own id changed at end");
                    require(readNodeId(b0.portal()) == ownB0[0], "B0 own id changed at end");
                    require(readNodeId(b1.portal()) == ownB1[0], "B1 own id changed at end");
                    require(a0.portal().targetNodeId() == ownB0[0], "A0 target changed at end");
                    require(b0.portal().targetNodeId() == ownA0[0], "B0 target changed at end");
                    require(a1.portal().targetNodeId() == ownB1[0], "A1 target changed at end");
                    require(b1.portal().targetNodeId() == ownA1[0], "B1 target changed at end");

                    require(a0.portal() != null && a1.portal() != null
                            && b0.portal() != null && b1.portal() != null,
                            "portal runtime missing at end");
                    require(observers[0] != null && observers[1] != null
                            && observers[2] != null && observers[3] != null,
                            "observer refs null at end");

                    require(caches[0].getCapability() == null,
                            "A0/UP cache became non-null by end");
                    require(caches[2].getCapability() == null,
                            "B0/UP cache became non-null by end");
                    require(caches[3].getCapability() == null,
                            "B1/UP cache became non-null by end");

                    // Positive control: A1/SOUTH same cache still live.
                    IItemHandler view = recovered[0];
                    require(view != null, "recovered A1/SOUTH view not captured");
                    require(caches[1].getCapability() == view,
                            "A1/SOUTH cache returned a different view instance");
                    ChestBlockEntity chestB1 = requireChest(nether, chestB1Pos);

                    ItemStack expected = taggedIron();
                    ItemStack simIn = view.insertItem(0, expected.copy(), true);
                    require(simIn.isEmpty(),
                            "SIMULATE not fully accepted, remainder=" + simIn.getCount());
                    require(chestCount(chestB1, expected) == 0,
                            "SIMULATE mutated B1 chest count=" + chestCount(chestB1, expected));
                    for (int i = 0; i < CHEST_SLOTS; i++) {
                        require(chestB1.getItem(i).isEmpty(),
                                "SIMULATE mutated B1 slot " + i + ": " + chestB1.getItem(i));
                    }

                    ItemStack execIn = view.insertItem(0, expected.copy(), false);
                    require(execIn.isEmpty(),
                            "EXECUTE not fully accepted, remainder=" + execIn.getCount());
                    require(ItemStack.matches(expected, chestB1.getItem(0)),
                            "B1 slot 0 mismatch after EXECUTE: " + chestB1.getItem(0));
                    for (int i = 1; i < CHEST_SLOTS; i++) {
                        require(chestB1.getItem(i).isEmpty(),
                                "B1 slot " + i + " not empty after EXECUTE: "
                                        + chestB1.getItem(i));
                    }
                    require(chestCount(chestB1, expected) == expected.getCount(),
                            "B1 total tagged iron not " + expected.getCount() + ": "
                                    + chestCount(chestB1, expected));

                    long owDelta = overworld.getGameTime() - snapshotGameTime[0];
                    long netherDelta = nether.getGameTime() - snapshotGameTime[1];
                    System.out.println("[B04-CW-ADJ] counters A0=" + counters[0]
                            + " A1=" + counters[1]
                            + " B0=" + counters[2]
                            + " B1=" + counters[3]
                            + " owDelta=" + owDelta
                            + " netherDelta=" + netherDelta);
                })
                .thenSucceed();
    }

    private static net.neoforged.neoforge.capabilities.ICapabilityInvalidationListener observer(
            int[] counters, int index, PairFixture fixture) {
        return () -> {
            if (fixture.closed) {
                return false;
            }
            counters[index]++;
            return true;
        };
    }

    private static BlockCapabilityCache<IItemHandler, Direction> createCache(
            ServerLevel level, BlockPos pos, Direction face, PairFixture fixture) {
        return BlockCapabilityCache.create(
                Capabilities.ItemHandler.BLOCK,
                level,
                pos,
                face,
                () -> !fixture.closed,
                () -> {
                });
    }

    private static MachineBlockEntity requirePortalBe(ServerLevel level, BlockPos pos, String label) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity be
                && be.portal() != null) {
            return be;
        }
        throw new GameTestAssertException(label + " portal BE/runtime missing at " + pos);
    }

    @SuppressWarnings("unchecked")
    private static BlockCapabilityCache<IItemHandler, Direction>[] newRef4() {
        return (BlockCapabilityCache<IItemHandler, Direction>[]) new BlockCapabilityCache[4];
    }

    // ------------------------------------------------------------------
    // Shared small fixture (package-private, nested).
    // ------------------------------------------------------------------

    static final class PairFixture {
        final int baseChunkX;
        final int baseChunkZ;
        final int centeredX;
        final int centeredZ;

        ServerLevel overworld;
        ServerLevel nether;
        BlockPos aPos;
        BlockPos bPos;
        BlockPos bChestPos;

        private final List<OwnedBlock> ownedBlocks = new ArrayList<>();
        private final List<OwnedChunk> ownedChunks = new ArrayList<>();
        FakePlayer aPlayer;
        FakePlayer bPlayer;
        boolean closed;

        private PairFixture(int baseX, int baseZ) {
            this.baseChunkX = Math.floorDiv(baseX, 16);
            this.baseChunkZ = Math.floorDiv(baseZ, 16);
            this.centeredX = baseChunkX * 16 + 8;
            this.centeredZ = baseChunkZ * 16 + 8;
        }

        static PairFixture allocate(int baseX, int baseZ) {
            return new PairFixture(baseX, baseZ);
        }

        void setup(GameTestHelper helper, String label) {
            setup(helper, label, true);
        }

        void setup(GameTestHelper helper, String label, boolean activatePortals) {
            setup(helper, label, activatePortals, false);
        }

        void setupBoundary(GameTestHelper helper, String label) {
            setup(helper, label, true, true);
        }

        private void setup(GameTestHelper helper, String label, boolean activatePortals,
                boolean boundary) {
            helper.testInfo.addListener(new GameTestListener() {
                @Override
                public void testStructureLoaded(GameTestInfo info) {
                }

                @Override
                public void testPassed(GameTestInfo info, GameTestRunner runner) {
                    close();
                }

                @Override
                public void testFailed(GameTestInfo info, GameTestRunner runner) {
                    close();
                }

                @Override
                public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo,
                        GameTestRunner runner) {
                    close();
                }
            });

            try {
                this.overworld = helper.getLevel().getServer().getLevel(Level.OVERWORLD);
                this.nether = helper.getLevel().getServer().getLevel(Level.NETHER);
                require(overworld != null, "overworld missing");
                require(nether != null, "nether missing");

                int y = Math.min(overworld.getMaxBuildHeight(), nether.getMaxBuildHeight()) - 16;

                this.aPos = new BlockPos(centeredX, y, centeredZ);
                this.bPos = boundary ? new BlockPos(centeredX, y, baseChunkZ * 16 + 15)
                        : new BlockPos(centeredX, y, centeredZ);
                this.bChestPos = bPos.relative(Direction.NORTH.getOpposite());

                ChunkPos aChunk = new ChunkPos(aPos);
                ChunkPos bChunk = new ChunkPos(bPos);
                require(aChunk.x == baseChunkX && aChunk.z == baseChunkZ,
                        "A chunk mismatch " + aChunk);
                require(bChunk.x == baseChunkX && bChunk.z == baseChunkZ,
                        "B chunk mismatch " + bChunk);
                ChunkPos chestChunk = new ChunkPos(bChestPos);
                if (boundary) {
                    require(chestChunk.x == bChunk.x && chestChunk.z == bChunk.z + 1,
                            "B chest chunk mismatch " + chestChunk);
                } else {
                    require(chestChunk.equals(bChunk),
                            "B chest chunk mismatch " + chestChunk);
                }

                require(!overworld.getForcedChunks().contains(aChunk.toLong()),
                        "A chunk already forced " + aChunk);
                require(!nether.getForcedChunks().contains(bChunk.toLong()),
                        "B chunk already forced " + bChunk);
                overworld.setChunkForced(aChunk.x, aChunk.z, true);
                ownedChunks.add(new OwnedChunk(overworld, aChunk));
                nether.setChunkForced(bChunk.x, bChunk.z, true);
                ownedChunks.add(new OwnedChunk(nether, bChunk));
                if (boundary) {
                    require(!chestChunk.equals(bChunk), "boundary chest chunk overlaps B " + chestChunk);
                    require(!nether.getForcedChunks().contains(chestChunk.toLong()),
                            "B chest chunk already forced " + chestChunk);
                    nether.setChunkForced(chestChunk.x, chestChunk.z, true);
                    ownedChunks.add(new OwnedChunk(nether, chestChunk));
                }

                LevelChunk aLoaded = overworld.getChunk(aChunk.x, aChunk.z);
                LevelChunk bLoaded = nether.getChunk(bChunk.x, bChunk.z);
                require(aLoaded != null && bLoaded != null, "fixture chunks failed to load");
                if (boundary) {
                    LevelChunk chestLoaded = nether.getChunk(chestChunk.x, chestChunk.z);
                    require(chestLoaded != null, "boundary chest chunk failed to load");
                }

                place(overworld, aPos, portalBlock().defaultBlockState());
                place(nether, bPos, portalBlock().defaultBlockState());
                place(nether, bChestPos, Blocks.CHEST.defaultBlockState());

                require(overworld.getBlockEntity(aPos) instanceof MachineBlockEntity,
                        "A not MachineBlockEntity");
                require(nether.getBlockEntity(bPos) instanceof MachineBlockEntity,
                        "B not MachineBlockEntity");
                require(nether.getBlockEntity(bChestPos) instanceof ChestBlockEntity,
                        "B chest not ChestBlockEntity");

                this.aPlayer = fakePlayer(overworld, label + "_a");
                this.bPlayer = fakePlayer(nether, label + "_b");

                if (activatePortals) {
                    activate(aPlayer, overworld, aPos);
                    activate(bPlayer, nether, bPos);

                    require(overworld.getBlockEntity(aPos) instanceof MachineBlockEntity aBe
                            && aBe.portal() != null && aBe.portal().active(), "A portal not active");
                    require(nether.getBlockEntity(bPos) instanceof MachineBlockEntity bBe
                            && bBe.portal() != null && bBe.portal().active(), "B portal not active");
                }
            } catch (RuntimeException | Error t) {
                close();
                throw t;
            }
        }

        void place(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            ChunkPos target = new ChunkPos(pos);
            boolean owned = false;
            for (OwnedChunk known : ownedChunks) {
                if (known.level() == level && known.chunk().equals(target)) {
                    owned = true;
                    break;
                }
            }
            require(owned, "place outside owned chunk " + target + " in " + level.dimension());
            require(level.getBlockState(pos).isAir(), "not air before place " + pos);
            boolean placed = level.setBlock(pos, state, 3);
            require(placed, "setBlock returned false at " + pos);
            ownedBlocks.add(new OwnedBlock(level, pos.immutable()));
        }

        private ChunkPos ownedChunkFor(ServerLevel level) {
            if (level == overworld) {
                return new ChunkPos(aPos);
            }
            if (level == nether) {
                return new ChunkPos(bPos);
            }
            throw new GameTestAssertException("unowned level " + level.dimension());
        }

        private static FakePlayer fakePlayer(ServerLevel level, String label) {
            FakePlayer player = new FakePlayer(level, new GameProfile(
                    UUID.nameUUIDFromBytes(label.getBytes(StandardCharsets.UTF_8)), label));
            player.setGameMode(GameType.SURVIVAL);
            return player;
        }

        private static void activate(FakePlayer player, ServerLevel level, BlockPos pos) {
            player.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            ItemStack diamond = new ItemStack(Items.DIAMOND);
            player.setItemInHand(InteractionHand.MAIN_HAND, diamond);
            player.gameMode.useItemOn(player, level, diamond, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            require(diamond.isEmpty(), "diamond not consumed count=" + diamond.getCount());
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }

        MachineBlockEntity aBe() {
            return overworld.getBlockEntity(aPos) instanceof MachineBlockEntity be ? be : null;
        }

        MachineBlockEntity bBe() {
            return nether.getBlockEntity(bPos) instanceof MachineBlockEntity be ? be : null;
        }

        void releaseOwnedChunk(ServerLevel level) {
            releaseOwnedChunk(level, ownedChunkFor(level));
        }

        void releaseOwnedChunk(ServerLevel level, ChunkPos target) {
            OwnedChunk match = null;
            for (OwnedChunk owned : ownedChunks) {
                if (owned.level() == level && owned.chunk().equals(target)) {
                    match = owned;
                    break;
                }
            }
            if (match == null) {
                throw new GameTestAssertException(
                        "releaseOwnedChunk on unowned chunk " + target + " in " + level.dimension());
            }
            require(level.getForcedChunks().contains(target.toLong()),
                    "owned chunk not currently forced " + target);
            level.setChunkForced(target.x, target.z, false);
        }

        LevelChunk reacquireOwnedChunk(ServerLevel level) {
            return reacquireOwnedChunk(level, ownedChunkFor(level));
        }

        LevelChunk reacquireOwnedChunk(ServerLevel level, ChunkPos target) {
            boolean owned = false;
            for (OwnedChunk known : ownedChunks) {
                if (known.level() == level && known.chunk().equals(target)) {
                    owned = true;
                    break;
                }
            }
            if (!owned) {
                throw new GameTestAssertException(
                        "reacquireOwnedChunk on unowned chunk " + target + " in " + level.dimension());
            }
            level.setChunkForced(target.x, target.z, true);
            LevelChunk chunk = level.getChunk(target.x, target.z);
            require(chunk != null, "reacquired chunk null " + target);
            return chunk;
        }

        void close() {
            if (closed) {
                return;
            }
            closed = true;
            try {
                if (aPlayer != null) {
                    aPlayer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                }
                if (bPlayer != null) {
                    bPlayer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                }
                for (OwnedChunk owned : ownedChunks) {
                    owned.level().getChunk(owned.chunk().x, owned.chunk().z);
                }
                for (int i = ownedBlocks.size() - 1; i >= 0; i--) {
                    OwnedBlock owned = ownedBlocks.get(i);
                    net.minecraft.world.level.block.entity.BlockEntity be =
                            owned.level().getBlockEntity(owned.pos());
                    if (be instanceof org.gt6modern.neoforge.attachment.SideAttachmentHost host) {
                        for (org.gt6modern.core.attachment.AttachmentSide side
                                : org.gt6modern.core.attachment.AttachmentSide.values()) {
                            host.attachments().remove(side);
                        }
                    }
                    if (be instanceof MachineBlockEntity machine) {
                        if (machine.chest() != null) {
                            machine.chest().clearContent();
                        }
                        CatalogMassStorageRuntime massStorage = machine.massStorage();
                        if (massStorage != null) {
                            while (!massStorage
                                    .extract(Integer.MAX_VALUE, false)
                                    .isEmpty()) {
                                // drain owned mass-storage until empty
                            }
                        }
                    } else if (be instanceof net.minecraft.world.Container container) {
                        container.clearContent();
                    } else if (be instanceof CatalogFluidStorageBlockEntity drum) {
                        drum.fluidHandler(net.minecraft.core.Direction.UP)
                                .drain(Integer.MAX_VALUE,
                                        net.neoforged.neoforge.fluids.capability.IFluidHandler
                                                .FluidAction.EXECUTE);
                    } else if (be instanceof PassiveBatteryBlockEntity battery) {
                        battery.applyPlacedCharge(0);
                    } else if (be instanceof org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity pipe) {
                        pipe.fluidHandler(null)
                                .drain(Integer.MAX_VALUE,
                                        net.neoforged.neoforge.fluids.capability.IFluidHandler
                                                .FluidAction.EXECUTE);
                    }
                    owned.level().setBlock(owned.pos(), Blocks.AIR.defaultBlockState(), 3);
                }
                ownedBlocks.clear();
            } finally {
                for (OwnedChunk owned : ownedChunks) {
                    owned.level().setChunkForced(owned.chunk().x, owned.chunk().z, false);
                }
                ownedChunks.clear();
            }
        }

        private record OwnedBlock(ServerLevel level, BlockPos pos) {
        }

        private record OwnedChunk(ServerLevel level, ChunkPos chunk) {
        }
    }

    // ------------------------------------------------------------------
    // Shared helpers (package-private, reused by B04PortalLifecycleGameTests).
    // ------------------------------------------------------------------

    static Block portalBlock() {
        ResourceLocation id = ResourceLocation.parse("gt6modern:machine/portal/32766");
        var holder = Gt6Blocks.machineBlocks().get(id);
        require(holder != null, "no registered portal block holder for " + id);
        Block block = holder.get();
        require(block != null, "no registered portal block for " + id);
        return block;
    }

    static ChestBlockEntity requireChest(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            return chest;
        }
        throw new GameTestAssertException("chest missing at " + pos + " in " + level.dimension());
    }

    static ItemStack taggedIron() {
        ItemStack iron = new ItemStack(Items.IRON_INGOT, 5);
        iron.set(DataComponents.CUSTOM_NAME, Component.literal("b04_crossworld_iron"));
        CompoundTag custom = new CompoundTag();
        custom.putString("b04", "crossworld");
        iron.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        return iron;
    }

    static int chestCount(ChestBlockEntity chest, ItemStack sample) {
        int n = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack s = chest.getItem(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, sample)) {
                n += s.getCount();
            }
        }
        return n;
    }

    static long readNodeId(PortalRuntime runtime) {
        try {
            Field f = PortalRuntime.class.getDeclaredField("nodeId");
            f.setAccessible(true);
            return f.getLong(runtime);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("nodeId reflection failed: " + e);
        }
    }

    static int readStagedRedstone(PortalRuntime runtime, Direction face) {
        PortalRedstoneRelay relay = runtime.redstoneRelay();
        return relay == null ? -1 : readIntArray(relay, "stagedRedstone", face);
    }

    static int readStagedComparator(PortalRuntime runtime, Direction face) {
        PortalRedstoneRelay relay = runtime.redstoneRelay();
        return relay == null ? -1 : readIntArray(relay, "stagedComparator", face);
    }

    static int readCommittedRedstone(PortalRuntime runtime, Direction face) {
        PortalRedstoneRelay relay = runtime.redstoneRelay();
        return relay == null ? -1 : readIntArray(relay, "redstone", face);
    }

    static int readCommittedComparator(PortalRuntime runtime, Direction face) {
        PortalRedstoneRelay relay = runtime.redstoneRelay();
        return relay == null ? -1 : readIntArray(relay, "comparator", face);
    }

    private static int readIntArray(PortalRedstoneRelay relay, String field, Direction face) {
        try {
            Field f = PortalRedstoneRelay.class.getDeclaredField(field);
            f.setAccessible(true);
            int[] arr = (int[]) f.get(relay);
            return arr[face.ordinal()];
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException(field + " reflection failed: " + e);
        }
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    @SuppressWarnings("unchecked")
    private static BlockCapabilityCache<IItemHandler, Direction>[] newRef() {
        return (BlockCapabilityCache<IItemHandler, Direction>[]) new BlockCapabilityCache[1];
    }
    private static final int DRUM_LEGACY_ID = 32067;
    private static final int BATTERY_LEGACY_ID = 14000;

    // ------------------------------------------------------------------
    // Six-face / three-media relay and remote replacement regression.
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
    public static void portalSixFacesRelayResourcesAndReplaceEndpoints(GameTestHelper helper) {
        PairFixture fixture = PairFixture.allocate(1_150_000, 1_150_000);
        fixture.setup(helper, "portal_six");

        ServerLevel overworld = fixture.overworld;
        ServerLevel nether = fixture.nether;
        BlockPos aPos = fixture.aPos;
        BlockPos bPos = fixture.bPos;

        MachineBlockEntity originalA = fixture.aBe();
        MachineBlockEntity originalB = fixture.bBe();
        require(originalA != null, "source A BE null at local setup");
        require(originalB != null, "source B BE null at local setup");

        long[] aOwn = {-1};
        long[] bOwn = {-1};
        MachineBlockEntity[] bRemoved = {null};
        MachineBlockEntity[] bLive = {null};

        helper.startSequence()
                .thenExecute(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe != null && bBe != null, "portal BEs missing pre-activation");
                    require(aBe.portal() != null && bBe.portal() != null,
                            "portal runtime missing pre-activation");
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe != null && bBe != null, "portal BEs missing");
                    require(aBe.portal() != null && bBe.portal() != null, "portal runtime missing");
                    require(aBe.portal().isRegistered() && bBe.portal().isRegistered(),
                            "portals not registered");
                    require(aBe.portal().active() && bBe.portal().active(), "portals not active");
                    long a = readNodeId(aBe.portal());
                    long b = readNodeId(bBe.portal());
                    require(a > 0 && b > 0 && a != b, "own node ids a=" + a + " b=" + b);
                    require(aBe.portal().targetNodeId() == b,
                            "A target " + aBe.portal().targetNodeId() + " != B own " + b);
                    require(bBe.portal().targetNodeId() == a,
                            "B target " + bBe.portal().targetNodeId() + " != A own " + a);
                    aOwn[0] = a;
                    bOwn[0] = b;
                })
                .thenExecute(() -> {
                    // Remove the fixture-provided empty B.SOUTH chest (already owned).
                    BlockPos southChestPos = fixture.bChestPos;
                    require(nether.getBlockState(southChestPos).is(Blocks.CHEST),
                            "initial fixture chest missing at " + southChestPos);
                    ChestBlockEntity initialChest = requireChest(nether, southChestPos);
                    requireChestEmpty(initialChest, "initial fixture chest");
                    for (int i = 0; i < CHEST_SLOTS; i++) {
                        require(initialChest.getItem(i).isEmpty(),
                                "initial fixture chest slot " + i + " not empty");
                    }
                    boolean removed = nether.removeBlock(southChestPos, false);
                    require(removed, "initial fixture chest not removed");
                    require(nether.getBlockState(southChestPos).isAir(),
                            "initial fixture chest position not air after removal");
                    requireChestRemoved(initialChest, "initial fixture chest");
                })
                .thenExecute(() -> {
                    for (Direction side : Direction.values()) {
                        exerciseItemFace(fixture, side);
                        exerciseFluidFace(fixture, side);
                        exerciseEnergyFace(fixture, side);
                    }
                    MachineBlockEntity aBe = fixture.aBe();
                    MachineBlockEntity bBe = fixture.bBe();
                    require(aBe == originalA, "source A identity changed during test");
                    require(bBe != null && bBe == originalB,
                            "source B identity changed during test");
                    require(aBe.portal() != null && bBe != null && bBe.portal() != null,
                            "portal runtime missing at final check");
                    require(aBe.portal().isRegistered() && bBe.portal().isRegistered(),
                            "portals not registered at final check");
                    require(aBe.portal().active() && bBe.portal().active(),
                            "portals not active at final check");
                    require(readNodeId(aBe.portal()) == aOwn[0],
                            "source A own id changed");
                    require(readNodeId(bBe.portal()) == bOwn[0],
                            "B own id changed");
                    require(aBe.portal().targetNodeId() == bOwn[0],
                            "A target changed at final check");
                    require(bBe.portal().targetNodeId() == aOwn[0],
                            "B target changed at final check");
                    for (Direction side : Direction.values()) {
                        BlockPos neighbor = bPos.relative(side.getOpposite());
                        require(nether.getBlockState(neighbor).isAir(),
                                "neighbor " + side + " not air at " + neighbor);
                    }
                    System.out.println("[B04-CW2] six-face three-media replacement verified");
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------
    // Item medium: chest relay per face.
    // ------------------------------------------------------------------

    private static void exerciseItemFace(PairFixture fixture, Direction side) {
        ServerLevel overworld = fixture.overworld;
        ServerLevel nether = fixture.nether;
        BlockPos aPos = fixture.aPos;
        BlockPos bPos = fixture.bPos;
        BlockPos targetPos = bPos.relative(side.getOpposite());
        require(new ChunkPos(targetPos).equals(new ChunkPos(bPos)),
                "item target outside B chunk " + targetPos);

        require(nether.getBlockState(targetPos).isAir(),
                "item face " + side + " initial target not air");
        fixture.place(nether, targetPos, Blocks.CHEST.defaultBlockState());

        IItemHandler portalView = overworld.getCapability(
                Capabilities.ItemHandler.BLOCK, aPos, side);
        require(portalView != null, "item face " + side + " portal view null");
        require(portalView.getSlots() == CHEST_SLOTS,
                "item face " + side + " portal view slots " + portalView.getSlots());
        for (int i = 0; i < CHEST_SLOTS; i++) {
            require(portalView.getStackInSlot(i).isEmpty(),
                    "item face " + side + " initial portal slot " + i + " not empty");
        }
        require(portalView.isItemValid(0, taggedIron()),
                "item face " + side + " portal rejects tagged iron");

        ChestBlockEntity oldChest = requireChest(nether, targetPos);
        requireChestEmpty(oldChest, "item face " + side + " old chest");
        IItemHandler oldActual = nether.getCapability(
                Capabilities.ItemHandler.BLOCK, targetPos, side);
        require(oldActual != null, "item face " + side + " target actual null");
        require(oldActual.getSlots() == CHEST_SLOTS,
                "old chest slots " + oldActual.getSlots());
        require(portalView.getSlotLimit(0) == oldActual.getSlotLimit(0),
                "item face " + side + " portal slot limit " + portalView.getSlotLimit(0)
                        + " expected " + oldActual.getSlotLimit(0));

        for (Direction other : Direction.values()) {
            if (other == side) {
                continue;
            }
            IItemHandler spurious = overworld.getCapability(
                    Capabilities.ItemHandler.BLOCK, aPos, other);
            require(spurious == null,
                    "item spurious view on face " + other + " for side " + side);
        }

        ItemStack offer = taggedIron();
        CompoundTag marker = offer.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag();
        marker.putString("b04_face", side.getName());
        offer.set(DataComponents.CUSTOM_DATA, CustomData.of(marker));
        ItemStack snapshotOffer = offer.copy();

        ItemStack[] beforeSnapshot = snapshotChest(oldChest);

        ItemStack simInput = offer.copy();
        ItemStack simRemainder = portalView.insertItem(0, simInput, true);
        require(simRemainder.isEmpty(),
                "item face " + side + " sim insert remainder " + simRemainder);
        require(ItemStack.matches(simInput, snapshotOffer),
                "item face " + side + " sim insert mutated input");
        require(chestMatches(oldChest, beforeSnapshot),
                "item face " + side + " sim insert mutated target");
        require(portalView.getStackInSlot(0).isEmpty(),
                "item face " + side + " sim insert leaked into portal view");

        ItemStack execInput = offer.copy();
        ItemStack execRemainder = portalView.insertItem(0, execInput, false);
        require(execRemainder.isEmpty(),
                "item face " + side + " exec insert remainder " + execRemainder);
        require(ItemStack.matches(execInput, snapshotOffer),
                "item face " + side + " exec insert mutated input");
        require(ItemStack.matches(portalView.getStackInSlot(0), snapshotOffer),
                "item face " + side + " portal read0 not exact offer: "
                        + portalView.getStackInSlot(0));
        ItemStack stored = oldChest.getItem(0);
        require(stored.getCount() == snapshotOffer.getCount(),
                "item face " + side + " slot0 count " + stored.getCount());
        require(ItemStack.matches(stored, snapshotOffer),
                "item face " + side + " slot0 not exact components: " + stored);
        for (int i = 1; i < CHEST_SLOTS; i++) {
            require(ItemStack.matches(beforeSnapshot[i], oldChest.getItem(i)),
                    "item face " + side + " slot " + i + " changed by insert");
        }

        ItemStack[] beforeExtract = snapshotChest(oldChest);
        ItemStack simOut = portalView.extractItem(0, 2, true);
        require(ItemStack.matches(simOut, snapshotOffer.copyWithCount(2)),
                "item face " + side + " sim extract not exact 2: " + simOut);
        require(chestMatches(oldChest, beforeExtract),
                "item face " + side + " sim extract mutated actual via full snapshot");

        ItemStack execOut = portalView.extractItem(0, 2, false);
        require(ItemStack.matches(execOut, snapshotOffer.copyWithCount(2)),
                "item face " + side + " exec extract not exact 2: " + execOut);
        ItemStack afterExecExtract = oldChest.getItem(0);
        require(ItemStack.matches(afterExecExtract, snapshotOffer.copyWithCount(3)),
                "item face " + side + " target slot0 after extract2: " + afterExecExtract);
        for (int i = 1; i < CHEST_SLOTS; i++) {
            require(oldChest.getItem(i).isEmpty(),
                    "item face " + side + " extraneous slot " + i + " after extract2");
        }

        CompoundTag wrongMarker = offer.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag();
        wrongMarker.putString("b04_face", side.getName() + "_wrong");
        ItemStack wrongOffer = offer.copyWithCount(1);
        wrongOffer.set(DataComponents.CUSTOM_DATA, CustomData.of(wrongMarker));
        ItemStack wrongSnapshot = wrongOffer.copy();

        ItemStack[] beforeWrong = snapshotChest(oldChest);

        ItemStack wrongSimInput = wrongOffer.copy();
        ItemStack wrongSimRemainder = portalView.insertItem(0, wrongSimInput, true);
        require(ItemStack.matches(wrongSimRemainder, wrongSnapshot),
                "item face " + side + " wrong sim remainder " + wrongSimRemainder);
        require(ItemStack.matches(wrongSimInput, wrongSnapshot),
                "item face " + side + " wrong sim mutated input");
        require(chestMatches(oldChest, beforeWrong),
                "item face " + side + " wrong sim mutated actual");

        ItemStack wrongExecInput = wrongOffer.copy();
        ItemStack wrongExecRemainder = portalView.insertItem(0, wrongExecInput, false);
        require(ItemStack.matches(wrongExecRemainder, wrongSnapshot),
                "item face " + side + " wrong exec remainder " + wrongExecRemainder);
        require(ItemStack.matches(wrongExecInput, wrongSnapshot),
                "item face " + side + " wrong exec mutated input");
        require(chestMatches(oldChest, beforeWrong),
                "item face " + side + " wrong exec mutated actual");

        ItemStack finalOut = portalView.extractItem(0, 3, false);
        require(ItemStack.matches(finalOut, snapshotOffer.copyWithCount(3)),
                "item face " + side + " final extract not exact 3: " + finalOut);
        require(execOut.getCount() + finalOut.getCount() == snapshotOffer.getCount(),
                "item face " + side + " insert/extract accounting");
        requireChestEmpty(oldChest, "item face " + side + " drained chest");

        boolean removed = nether.removeBlock(targetPos, false);
        require(removed, "item face " + side + " chest not removed");
        require(nether.getBlockState(targetPos).isAir(),
                "item face " + side + " chest pos not air");
        requireChestRemoved(oldChest, "item face " + side + " old chest after removal");

        require(portalView.getSlots() == 0,
                "item face " + side + " held view should have 0 slots after removal");
        for (int i = 0; i < CHEST_SLOTS; i++) {
            require(portalView.getStackInSlot(i).isEmpty(),
                    "item face " + side + " held view slot " + i + " not empty");
        }
        ItemStack heldSim = portalView.insertItem(0, offer.copy(), true);
        require(ItemStack.matches(heldSim, snapshotOffer),
                "item face " + side + " held sim insert not rejected");
        ItemStack heldExec = portalView.insertItem(0, offer.copy(), false);
        require(ItemStack.matches(heldExec, snapshotOffer),
                "item face " + side + " held exec insert not rejected");
        ItemStack heldSimOut = portalView.extractItem(0, 5, true);
        require(heldSimOut.isEmpty(),
                "item face " + side + " held sim extract not empty");
        ItemStack heldExecOut = portalView.extractItem(0, 5, false);
        require(heldExecOut.isEmpty(),
                "item face " + side + " held exec extract not empty");

        fixture.place(nether, targetPos, Blocks.CHEST.defaultBlockState());
        ChestBlockEntity newChest = requireChest(nether, targetPos);
        require(newChest != oldChest,
                "item face " + side + " replacement chest reused old object");
        requireChestEmpty(newChest, "item face " + side + " new chest");

        require(portalView.getSlots() == CHEST_SLOTS,
                "item face " + side + " held view slots " + portalView.getSlots());
        for (int i = 0; i < CHEST_SLOTS; i++) {
            require(portalView.getStackInSlot(i).isEmpty(),
                    "item face " + side + " held view slot " + i + " not empty");
        }
        ItemStack[] newSnapshot = snapshotChest(newChest);

        ItemStack simIn2Input = offer.copy();
        ItemStack simIn2 = portalView.insertItem(0, simIn2Input, true);
        require(simIn2.isEmpty(),
                "item face " + side + " replacement sim insert remainder " + simIn2);
        require(ItemStack.matches(simIn2Input, snapshotOffer),
                "item face " + side + " replacement sim mutated input");
        require(chestMatches(newChest, newSnapshot),
                "item face " + side + " replacement sim mutated new chest");

        ItemStack execIn2Input = offer.copy();
        ItemStack execIn2 = portalView.insertItem(0, execIn2Input, false);
        require(execIn2.isEmpty(),
                "item face " + side + " replacement exec insert remainder " + execIn2);
        require(ItemStack.matches(execIn2Input, snapshotOffer),
                "item face " + side + " replacement exec mutated input");
        ItemStack newStored = newChest.getItem(0);
        require(newStored.getCount() == snapshotOffer.getCount(),
                "item face " + side + " new chest slot0 count " + newStored.getCount());
        require(ItemStack.matches(newStored, snapshotOffer),
                "item face " + side + " new chest slot0 not exact components: " + newStored);
        for (int i = 1; i < CHEST_SLOTS; i++) {
            require(newChest.getItem(i).isEmpty(),
                    "item face " + side + " new chest slot " + i + " not empty");
        }
        requireChestEmpty(oldChest, "item face " + side + " old removed chest read");

        ItemStack drain = portalView.extractItem(0, 5, false);
        require(ItemStack.matches(drain, snapshotOffer),
                "item face " + side + " drain new chest not exact: " + drain);
        requireChestEmpty(newChest, "item face " + side + " new chest drained");
        boolean removedNew = nether.removeBlock(targetPos, false);
        require(removedNew, "item face " + side + " new chest not removed");
        require(nether.getBlockState(targetPos).isAir(),
                "item face " + side + " new chest pos not air");
        requireChestRemoved(newChest, "item face " + side + " new chest removed");
    }

    // ------------------------------------------------------------------
    // Fluid medium: real Infinity Drum per face.
    // ------------------------------------------------------------------

    private static void exerciseFluidFace(PairFixture fixture, Direction side) {
        ServerLevel overworld = fixture.overworld;
        ServerLevel nether = fixture.nether;
        BlockPos aPos = fixture.aPos;
        BlockPos bPos = fixture.bPos;
        BlockPos targetPos = bPos.relative(side.getOpposite());
        require(new ChunkPos(targetPos).equals(new ChunkPos(bPos)),
                "fluid face " + side + " fluid target outside B chunk " + targetPos);

        MachineCatalogEntry drumEntry = MachineCatalog.loadDefault()
                .getByLegacyId(DRUM_LEGACY_ID).getFirst();
        ResourceLocation drumId = ResourceLocation.parse(drumEntry.id().toString());
        var drumHolder = Gt6Blocks.machineBlocks().get(drumId);
        require(drumHolder != null, "fluid face " + side + " drum holder missing " + drumId);
        Block drum = drumHolder.get();
        require(drum != null, "fluid face " + side + " drum block missing " + drumId);

        require(nether.getBlockState(targetPos).isAir(),
                "fluid face " + side + " target not air before place " + targetPos);
        fixture.place(nether, targetPos, drum.defaultBlockState());

        net.minecraft.world.level.block.entity.BlockEntity drumBe = nether.getBlockEntity(targetPos);
        require(drumBe != null, "fluid face " + side + " drum BE null " + targetPos);
        require(drumBe instanceof CatalogFluidStorageBlockEntity,
                "fluid face " + side + " drum BE not machine " + drumBe.getClass());
        CatalogFluidStorageBlockEntity oldDrum = (CatalogFluidStorageBlockEntity) drumBe;
        require(!oldDrum.isRemoved(), "fluid face " + side + " drum BE removed on capture");

        IFluidHandler portalView = overworld.getCapability(
                Capabilities.FluidHandler.BLOCK, aPos, side);
        require(portalView != null, "fluid face " + side + " portal view null");
        require(portalView.getTanks() == 1,
                "fluid face " + side + " portal view tanks " + portalView.getTanks());
        require(portalView.getTankCapacity(0) >= 1000,
                "fluid face " + side + " portal view capacity "
                        + portalView.getTankCapacity(0));
        require(portalView.isFluidValid(0, new FluidStack(Fluids.WATER, 1)),
                "fluid face " + side + " portal view water invalid");
        require(portalView.getFluidInTank(0).isEmpty(),
                "fluid face " + side + " portal view not empty initially");

        IFluidHandler oldActual = nether.getCapability(
                Capabilities.FluidHandler.BLOCK, targetPos, side);
        require(oldActual != null, "fluid face " + side + " drum actual null");
        require(oldActual.getTanks() == 1,
                "fluid face " + side + " drum tanks " + oldActual.getTanks());
        require(oldActual.getTankCapacity(0) >= 1000,
                "fluid face " + side + " drum capacity " + oldActual.getTankCapacity(0));
        require(oldActual.getFluidInTank(0).isEmpty(),
                "fluid face " + side + " drum not empty initially");

        FluidStack water = new FluidStack(Fluids.WATER, 1000);
        CompoundTag marker = new CompoundTag();
        marker.putString("b04_face", side.getName());
        water.set(DataComponents.CUSTOM_DATA, CustomData.of(marker));
        FluidStack waterOffer = water.copy();

        int simFill = portalView.fill(waterOffer, IFluidHandler.FluidAction.SIMULATE);
        require(simFill == 1000, "fluid face " + side + " sim fill " + simFill);
        requireFluidMatch(waterOffer, water, "fluid face " + side + " sim fill mutated offer");
        require(portalView.getFluidInTank(0).isEmpty(),
                "fluid face " + side + " sim fill stored");
        require(oldActual.getFluidInTank(0).isEmpty(),
                "fluid face " + side + " sim fill mutated drum");

        int execFill = portalView.fill(waterOffer, IFluidHandler.FluidAction.EXECUTE);
        require(execFill == 1000, "fluid face " + side + " exec fill " + execFill);
        requireFluidMatch(waterOffer, water, "fluid face " + side + " exec fill mutated offer");
        requireFluidMatch(oldActual.getFluidInTank(0), water,
                "fluid face " + side + " exec fill stored");
        requireFluidMatch(portalView.getFluidInTank(0), water,
                "fluid face " + side + " portal view after fill");

        FluidStack typedDrain = water.copyWithAmount(333);
        FluidStack typedOffer = typedDrain.copy();
        FluidStack simTyped = portalView.drain(typedOffer, IFluidHandler.FluidAction.SIMULATE);
        requireFluidMatch(simTyped, typedDrain, "fluid face " + side + " typed sim drain");
        requireFluidMatch(typedOffer, typedDrain, "fluid face " + side + " typed sim mutated offer");
        requireFluidMatch(oldActual.getFluidInTank(0), water,
                "fluid face " + side + " typed sim drain mutated drum");

        FluidStack typedOffer2 = typedDrain.copy();
        FluidStack execTyped = portalView.drain(typedOffer2, IFluidHandler.FluidAction.EXECUTE);
        requireFluidMatch(execTyped, typedDrain, "fluid face " + side + " typed exec drain");
        requireFluidMatch(typedOffer2, typedDrain, "fluid face " + side + " typed exec mutated offer");
        requireFluidMatch(oldActual.getFluidInTank(0), water.copyWithAmount(667),
                "fluid face " + side + " drum after typed drain");

        FluidStack simUntyped = portalView.drain(200, IFluidHandler.FluidAction.SIMULATE);
        requireFluidMatch(simUntyped, water.copyWithAmount(200),
                "fluid face " + side + " untyped sim drain");
        requireFluidMatch(oldActual.getFluidInTank(0), water.copyWithAmount(667),
                "fluid face " + side + " untyped sim drain mutated drum");

        FluidStack execUntyped = portalView.drain(200, IFluidHandler.FluidAction.EXECUTE);
        requireFluidMatch(execUntyped, water.copyWithAmount(200),
                "fluid face " + side + " untyped exec drain");
        requireFluidMatch(oldActual.getFluidInTank(0), water.copyWithAmount(467),
                "fluid face " + side + " drum after untyped drain");

        FluidStack lava = new FluidStack(Fluids.LAVA, 200);
        FluidStack lavaOffer = lava.copy();
        FluidStack simLava = portalView.drain(lavaOffer, IFluidHandler.FluidAction.SIMULATE);
        require(simLava.isEmpty(), "fluid face " + side + " lava sim drain not empty");
        requireFluidMatch(lavaOffer, lava, "fluid face " + side + " lava sim mutated offer");
        FluidStack lavaOffer2 = lava.copy();
        FluidStack execLava = portalView.drain(lavaOffer2, IFluidHandler.FluidAction.EXECUTE);
        require(execLava.isEmpty(), "fluid face " + side + " lava exec drain not empty");
        requireFluidMatch(lavaOffer2, lava, "fluid face " + side + " lava exec mutated offer");
        FluidStack lavaFillOffer = lava.copy();
        int simLavaFill = portalView.fill(lavaFillOffer, IFluidHandler.FluidAction.SIMULATE);
        require(simLavaFill == 0, "fluid face " + side + " lava sim fill " + simLavaFill);
        requireFluidMatch(lavaFillOffer, lava, "fluid face " + side + " lava sim fill mutated offer");
        FluidStack lavaFillOffer2 = lava.copy();
        int execLavaFill = portalView.fill(lavaFillOffer2, IFluidHandler.FluidAction.EXECUTE);
        require(execLavaFill == 0, "fluid face " + side + " lava exec fill " + execLavaFill);
        requireFluidMatch(lavaFillOffer2, lava, "fluid face " + side + " lava exec fill mutated offer");
        requireFluidMatch(oldActual.getFluidInTank(0), water.copyWithAmount(467),
                "fluid face " + side + " lava fill mutated drum");

        CompoundTag other = new CompoundTag();
        other.putString("b04_face", "other");
        FluidStack wrongComponent = water.copyWithAmount(200);
        wrongComponent.set(DataComponents.CUSTOM_DATA, CustomData.of(other));
        FluidStack wrongOffer = wrongComponent.copy();
        FluidStack simWrong = portalView.drain(wrongOffer, IFluidHandler.FluidAction.SIMULATE);
        require(simWrong.isEmpty(), "fluid face " + side + " wrong-component sim drain not empty");
        requireFluidMatch(wrongOffer, wrongComponent,
                "fluid face " + side + " wrong-component sim mutated offer");
        FluidStack wrongOffer2 = wrongComponent.copy();
        FluidStack execWrong = portalView.drain(wrongOffer2, IFluidHandler.FluidAction.EXECUTE);
        require(execWrong.isEmpty(), "fluid face " + side + " wrong-component exec drain not empty");
        requireFluidMatch(wrongOffer2, wrongComponent,
                "fluid face " + side + " wrong-component exec mutated offer");

        FluidStack wrongFillOffer = wrongComponent.copy();
        int simFillWrong = portalView.fill(wrongFillOffer, IFluidHandler.FluidAction.SIMULATE);
        require(simFillWrong == 0, "fluid face " + side + " wrong fill sim " + simFillWrong);
        requireFluidMatch(wrongFillOffer, wrongComponent,
                "fluid face " + side + " wrong fill sim mutated offer");
        FluidStack wrongFillOffer2 = wrongComponent.copy();
        int execFillWrong = portalView.fill(wrongFillOffer2, IFluidHandler.FluidAction.EXECUTE);
        require(execFillWrong == 0, "fluid face " + side + " wrong fill exec " + execFillWrong);
        requireFluidMatch(wrongFillOffer2, wrongComponent,
                "fluid face " + side + " wrong fill exec mutated offer");

        requireFluidMatch(oldActual.getFluidInTank(0), water.copyWithAmount(467),
                "fluid face " + side + " drum changed by wrong operations");

        FluidStack finalDrain = portalView.drain(467, IFluidHandler.FluidAction.EXECUTE);
        requireFluidMatch(finalDrain, water.copyWithAmount(467),
                "fluid face " + side + " final drain");
        require(oldActual.getFluidInTank(0).isEmpty(),
                "fluid face " + side + " drum not empty after final drain");
        require(execTyped.getAmount() + execUntyped.getAmount() + finalDrain.getAmount()
                        == execFill,
                "fluid face " + side + " drain conservation");

        boolean removed = nether.removeBlock(targetPos, false);
        require(removed, "fluid face " + side + " drum not removed");
        require(nether.getBlockState(targetPos).isAir(),
                "fluid face " + side + " drum pos not air");
        require(oldDrum.isRemoved(), "fluid face " + side + " old drum BE not removed");
        require(oldActual.getFluidInTank(0).isEmpty(),
                "fluid face " + side + " old drum handler not empty after removal");

        require(portalView.getTanks() == 0,
                "fluid face " + side + " held view tanks after removal "
                        + portalView.getTanks());
        require(portalView.getFluidInTank(0).isEmpty(),
                "fluid face " + side + " held view tank not empty");
        require(portalView.fill(water.copy(), IFluidHandler.FluidAction.SIMULATE) == 0,
                "fluid face " + side + " held sim fill after removal");
        require(portalView.fill(water.copy(), IFluidHandler.FluidAction.EXECUTE) == 0,
                "fluid face " + side + " held exec fill after removal");
        require(portalView.drain(water.copyWithAmount(10),
                IFluidHandler.FluidAction.SIMULATE).isEmpty(),
                "fluid face " + side + " held typed sim drain after removal");
        require(portalView.drain(water.copyWithAmount(10),
                IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "fluid face " + side + " held typed exec drain after removal");
        require(portalView.drain(10, IFluidHandler.FluidAction.SIMULATE).isEmpty(),
                "fluid face " + side + " held untyped sim drain after removal");
        require(portalView.drain(10, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "fluid face " + side + " held untyped exec drain after removal");

        fixture.place(nether, targetPos, drum.defaultBlockState());
        net.minecraft.world.level.block.entity.BlockEntity newBe = nether.getBlockEntity(targetPos);
        require(newBe != null, "fluid face " + side + " replacement BE null");
        require(newBe instanceof CatalogFluidStorageBlockEntity,
                "fluid face " + side + " replacement BE not machine " + newBe.getClass());
        CatalogFluidStorageBlockEntity newDrum = (CatalogFluidStorageBlockEntity) newBe;
        require(newDrum != oldDrum, "fluid face " + side + " replacement reused old BE");
        require(!newDrum.isRemoved(), "fluid face " + side + " replacement drum removed");

        IFluidHandler newActual = nether.getCapability(
                Capabilities.FluidHandler.BLOCK, targetPos, side);
        require(newActual != null, "fluid face " + side + " replacement drum actual null");
        require(newActual != oldActual,
                "fluid face " + side + " replacement drum reused old handler");
        require(newActual.getTanks() == 1,
                "fluid face " + side + " replacement drum tanks " + newActual.getTanks());
        require(newActual.getFluidInTank(0).isEmpty(),
                "fluid face " + side + " replacement drum not empty");
        require(portalView.getTanks() == 1,
                "fluid face " + side + " held view tanks after replacement "
                        + portalView.getTanks());
        require(portalView.getFluidInTank(0).isEmpty(),
                "fluid face " + side + " held view not empty after replacement");

        int simFillNew = portalView.fill(water.copy(), IFluidHandler.FluidAction.SIMULATE);
        require(simFillNew == 1000,
                "fluid face " + side + " replacement sim fill " + simFillNew);
        require(newActual.getFluidInTank(0).isEmpty(),
                "fluid face " + side + " replacement sim mutated new drum");

        int execFillNew = portalView.fill(water.copy(), IFluidHandler.FluidAction.EXECUTE);
        require(execFillNew == 1000,
                "fluid face " + side + " replacement exec fill " + execFillNew);
        requireFluidMatch(newActual.getFluidInTank(0), water,
                "fluid face " + side + " replacement stored");
        require(oldActual.getFluidInTank(0).isEmpty(),
                "fluid face " + side + " old drum handler mutated");

        FluidStack newDrain = portalView.drain(1000, IFluidHandler.FluidAction.EXECUTE);
        requireFluidMatch(newDrain, water, "fluid face " + side + " replacement drain");
        require(newActual.getFluidInTank(0).isEmpty(),
                "fluid face " + side + " replacement drum not empty after drain");

        boolean removedNew = nether.removeBlock(targetPos, false);
        require(removedNew, "fluid face " + side + " replacement drum not removed");
        require(nether.getBlockState(targetPos).isAir(),
                "fluid face " + side + " replacement drum pos not air");
        require(newDrum.isRemoved(), "fluid face " + side + " replacement drum BE not removed");
    }

    // ------------------------------------------------------------------
    // Energy medium: real PassiveBattery 14000 per face.
    // ------------------------------------------------------------------

    private static void exerciseEnergyFace(PairFixture fixture, Direction side) {
        ServerLevel overworld = fixture.overworld;
        ServerLevel nether = fixture.nether;
        BlockPos aPos = fixture.aPos;
        BlockPos bPos = fixture.bPos;
        BlockPos targetPos = bPos.relative(side.getOpposite());
        require(new ChunkPos(targetPos).equals(new ChunkPos(bPos)),
                "energy target outside B chunk " + targetPos);

        MachineCatalogEntry batteryEntry = MachineCatalog.loadDefault()
                .getByLegacyId(BATTERY_LEGACY_ID).getFirst();
        ResourceLocation batteryId = ResourceLocation.parse(batteryEntry.id().toString());
        var batteryHolder = Gt6Blocks.machineBlocks().get(batteryId);
        require(batteryHolder != null,
                "energy face " + side + " battery holder missing " + batteryId);
        Block batteryBlock = batteryHolder.get();
        require(batteryBlock != null,
                "energy face " + side + " battery block missing " + batteryId);

        // FACING points away from the portal: side.opposite() from the target position.
        BlockState batteryState = batteryBlock.defaultBlockState()
                .setValue(BlockStateProperties.FACING, side.getOpposite());
        require(nether.getBlockState(targetPos).isAir(),
                "energy face " + side + " target not air before placement");
        fixture.place(nether, targetPos, batteryState);

        require(nether.getBlockEntity(targetPos) instanceof PassiveBatteryBlockEntity,
                "energy face " + side + " target not PassiveBatteryBlockEntity");
        PassiveBatteryBlockEntity oldBattery =
                (PassiveBatteryBlockEntity) nether.getBlockEntity(targetPos);
        require(oldBattery.energyStored() == 0,
                "energy face " + side + " battery not empty: " + oldBattery.energyStored());
        require(oldBattery.capacity() >= 96,
                "energy face " + side + " battery capacity " + oldBattery.capacity());
        require(oldBattery.batteryType().equals(StarterEnergyTypes.ELECTRICITY),
                "energy face " + side + " battery type " + oldBattery.batteryType());

        Gt6EnergyHandler oldActual = oldBattery.nativeEnergyHandler(side);
        require(oldActual != null, "energy face " + side + " battery native handler null");

        Gt6EnergyHandler portalView = overworld.getCapability(
                Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, aPos, side);
        require(portalView != null, "energy face " + side + " portal view null");
        require(portalView.energyType().equals(StarterEnergyTypes.ELECTRICITY),
                "energy face " + side + " view type " + portalView.energyType());
        require(portalView.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY),
                "energy face " + side + " view rejects ELECTRICITY");
        require(!portalView.acceptsEnergyType(StarterEnergyTypes.LIGHT),
                "energy face " + side + " view accepts LIGHT");

        EnergyPacket eu8x20 = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 20);
        EnergyReception sim20 = portalView.receive(eu8x20, true);
        require(sim20.acceptedPackets() == 8,
                "energy face " + side + " sim EU8x20 accepted " + sim20.acceptedPackets());
        require(sim20.storedUnits() == 0,
                "energy face " + side + " sim EU8x20 storedUnits " + sim20.storedUnits());
        require(oldBattery.energyStored() == 0,
                "energy face " + side + " sim EU8x20 mutated battery");
        EnergyReception exec20 = portalView.receive(eu8x20, false);
        require(exec20.acceptedPackets() == 8,
                "energy face " + side + " exec EU8x20 accepted " + exec20.acceptedPackets());
        require(oldBattery.energyStored() == 64,
                "energy face " + side + " battery stored after EU8x20 "
                        + oldBattery.energyStored());
        require(exec20.storedUnits() == 64,
                "energy face " + side + " exec EU8x20 storedUnits " + exec20.storedUnits());
        require(exec20.acceptedPackets() * eu8x20.absoluteSize() == 64,
                "energy face " + side + " EU8x20 statechange accounting");

        EnergyPacket light8x2 = new EnergyPacket(StarterEnergyTypes.LIGHT, 8, 2);
        EnergyReception simLight = portalView.receive(light8x2, true);
        require(simLight.acceptedPackets() == 0,
                "energy face " + side + " sim LIGHT accepted " + simLight.acceptedPackets());
        EnergyReception execLight = portalView.receive(light8x2, false);
        require(execLight.acceptedPackets() == 0,
                "energy face " + side + " exec LIGHT accepted " + execLight.acceptedPackets());
        require(oldBattery.energyStored() == 64,
                "energy face " + side + " battery changed by LIGHT "
                        + oldBattery.energyStored());

        EnergyPacket tooLarge = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1);
        EnergyReception simLarge = portalView.receive(tooLarge, true);
        require(simLarge.acceptedPackets() == 0,
                "energy face " + side + " sim EU32 accepted " + simLarge.acceptedPackets());
        EnergyReception execLarge = portalView.receive(tooLarge, false);
        require(execLarge.acceptedPackets() == 0,
                "energy face " + side + " exec EU32 accepted " + execLarge.acceptedPackets());
        require(oldBattery.energyStored() == 64,
                "energy face " + side + " battery changed by EU32 "
                        + oldBattery.energyStored());

        EnergyPacket eu16x2 = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 16, 2);
        EnergyReception sim16 = portalView.receive(eu16x2, true);
        require(sim16.acceptedPackets() == 2,
                "energy face " + side + " sim EU16x2 accepted " + sim16.acceptedPackets());
        require(oldBattery.energyStored() == 64,
                "energy face " + side + " sim EU16x2 mutated battery");
        require(sim16.storedUnits() == 64,
                "energy face " + side + " sim EU16x2 storedUnits " + sim16.storedUnits());
        EnergyReception exec16 = portalView.receive(eu16x2, false);
        require(exec16.acceptedPackets() == 2,
                "energy face " + side + " exec EU16x2 accepted " + exec16.acceptedPackets());
        require(oldBattery.energyStored() == 96,
                "energy face " + side + " battery stored after EU16x2 "
                        + oldBattery.energyStored());
        require(exec16.storedUnits() == 96,
                "energy face " + side + " exec EU16x2 storedUnits " + exec16.storedUnits());
        require(exec16.acceptedPackets() * eu16x2.absoluteSize() == 32,
                "energy face " + side + " EU16x2 statechange accounting");

        require(oldBattery.energyStored() == 96,
                "energy face " + side + " battery not 96 before removal");
        boolean removed = nether.removeBlock(targetPos, false);
        require(removed, "energy face " + side + " battery not removed");
        require(nether.getBlockState(targetPos).isAir(),
                "energy face " + side + " battery pos not air");
        require(oldBattery.isRemoved(), "energy face " + side + " battery BE not removed");
        require(oldBattery.energyStored() == 96,
                "energy face " + side + " removed battery stored changed "
                        + oldBattery.energyStored());

        require(!portalView.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY),
                "energy face " + side + " held view accepts EU after removal");
        EnergyReception heldSim = portalView.receive(eu8x20, true);
        require(heldSim.acceptedPackets() == 0,
                "energy face " + side + " held sim accepted " + heldSim.acceptedPackets());
        EnergyReception heldExec = portalView.receive(eu8x20, false);
        require(heldExec.acceptedPackets() == 0,
                "energy face " + side + " held exec accepted " + heldExec.acceptedPackets());
        require(oldBattery.energyStored() == 96,
                "energy face " + side + " removed battery mutated by held view "
                        + oldBattery.energyStored());

        // Real replacement battery at same position, distinct identity.
        fixture.place(nether, targetPos, batteryState);
        require(nether.getBlockEntity(targetPos) instanceof PassiveBatteryBlockEntity,
                "energy face " + side + " replacement not PassiveBatteryBlockEntity");
        PassiveBatteryBlockEntity newBattery =
                (PassiveBatteryBlockEntity) nether.getBlockEntity(targetPos);
        require(newBattery != oldBattery,
                "energy face " + side + " replacement reused old battery object");
        require(newBattery.energyStored() == 0,
                "energy face " + side + " replacement battery not empty "
                        + newBattery.energyStored());
        require(portalView.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY),
                "energy face " + side + " held view rejects EU after replacement");
        EnergyPacket eu8x2rep = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 2);
        EnergyReception repSim = portalView.receive(eu8x2rep, true);
        require(repSim.acceptedPackets() == 2,
                "energy face " + side + " replacement sim accepted " + repSim.acceptedPackets());
        require(repSim.storedUnits() == 0,
                "energy face " + side + " replacement sim storedUnits " + repSim.storedUnits());
        require(newBattery.energyStored() == 0,
                "energy face " + side + " replacement sim mutated battery "
                        + newBattery.energyStored());
        EnergyReception repExec = portalView.receive(eu8x2rep, false);
        require(repExec.acceptedPackets() == 2,
                "energy face " + side + " replacement exec accepted " + repExec.acceptedPackets());
        require(repExec.storedUnits() == 16,
                "energy face " + side + " replacement exec storedUnits " + repExec.storedUnits());
        require(newBattery.energyStored() == 16,
                "energy face " + side + " replacement battery stored "
                        + newBattery.energyStored());
        require(oldBattery.energyStored() == 96,
                "energy face " + side + " old battery mutated by replacement "
                        + oldBattery.energyStored());

        newBattery.applyPlacedCharge(0);
        require(newBattery.energyStored() == 0,
                "energy face " + side + " replacement battery not cleared "
                        + newBattery.energyStored());
        boolean removedNew = nether.removeBlock(targetPos, false);
        require(removedNew, "energy face " + side + " replacement battery not removed");
        require(nether.getBlockState(targetPos).isAir(),
                "energy face " + side + " replacement battery pos not air");
        require(newBattery.isRemoved(),
                "energy face " + side + " replacement battery BE not removed");
    }

    // ------------------------------------------------------------------
    // Narrow assertion helpers.
    // ------------------------------------------------------------------

    private static ItemStack[] snapshotChest(ChestBlockEntity chest) {
        ItemStack[] snapshot = new ItemStack[CHEST_SLOTS];
        for (int i = 0; i < CHEST_SLOTS; i++) {
            snapshot[i] = chest.getItem(i).copy();
        }
        return snapshot;
    }

    private static boolean chestMatches(ChestBlockEntity chest, ItemStack[] snapshot) {
        for (int i = 0; i < CHEST_SLOTS; i++) {
            if (!ItemStack.matches(snapshot[i], chest.getItem(i))) {
                return false;
            }
        }
        return true;
    }

    private static void requireChestEmpty(ChestBlockEntity chest, String label) {
        for (int i = 0; i < chest.getContainerSize(); i++) {
            require(chest.getItem(i).isEmpty(), label + " slot " + i + " not empty");
        }
    }

    private static void requireChestRemoved(ChestBlockEntity chest, String label) {
        require(chest.isRemoved(), label + " BE not removed");
        for (int i = 0; i < chest.getContainerSize(); i++) {
            require(chest.getItem(i).isEmpty(), label + " slot " + i + " not empty post-removal");
        }
    }

    private static void requireFluidMatch(FluidStack actual, FluidStack expected, String label) {
        require(actual.getFluid() == expected.getFluid(),
                label + " fluid " + actual.getFluid() + " != " + expected.getFluid());
        require(actual.getAmount() == expected.getAmount(),
                label + " amount " + actual.getAmount() + " != " + expected.getAmount());
        require(actual.getComponentsPatch().equals(expected.getComponentsPatch()),
                label + " components " + actual.getComponentsPatch()
                        + " != " + expected.getComponentsPatch());
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
    public static void portalHeldItemViewTracksLateSourceAndTargetFilters(GameTestHelper helper) {
        PairFixture fixture = PairFixture.allocate(1_160_000, 1_160_000);
        helper.startSequence()
            .thenExecute(() -> {
                fixture.setup(helper, "cw_late_item", true);

                requireChest(fixture.nether, fixture.bChestPos);

                require(requireChest(fixture.nether, fixture.bChestPos).isEmpty(),
                    "late item chest should start empty");

                require(fixture.nether.removeBlock(fixture.bChestPos, false),
                    "failed to remove vanilla chest");

                BlockState catalogChest = Gt6Blocks.machineBlocks()
                    .get(ResourceLocation.parse("gt6modern:machine/storage_item/32745"))
                    .get()
                    .defaultBlockState();

                fixture.place(fixture.nether, fixture.bChestPos, catalogChest);
            })
            .thenWaitUntil(() -> {
                MachineBlockEntity a = fixture.aBe();
                MachineBlockEntity b = fixture.bBe();

                require(a != null, "aBe notnull");
                require(b != null, "bBe notnull");
                require(a.portal() != null, "a portal runtime notnull");
                require(b.portal() != null, "b portal runtime notnull");
                require(a.portal().active(), "a portal active");
                require(b.portal().active(), "b portal active");
                require(a.portal().isRegistered(), "a portal registered");
                require(b.portal().isRegistered(), "b portal registered");

                long aNode = readNodeId(a.portal());
                long bNode = readNodeId(b.portal());

                require(aNode > 0, "a node id positive");
                require(bNode > 0, "b node id positive");
                require(aNode != bNode, "node ids distinct");
                require(a.portal().targetNodeId() == bNode, "a targets b");
                require(b.portal().targetNodeId() == aNode, "b targets a");
            })
            .thenExecute(() -> {
                MachineBlockEntity source = fixture.aBe();

                MachineBlockEntity machine = (MachineBlockEntity) fixture.nether.getBlockEntity(fixture.bChestPos);
                require(machine != null, "catalog chest block entity notnull");
                require(machine.chest() != null, "catalog chest storage notnull");
                IItemHandler raw = machine.chest().itemHandler();

                require(source.attachments().attachment(AttachmentDirections.attachmentSide(Direction.NORTH)).isEmpty(),
                    "source NORTH should have no cover");
                require(machine.attachments().attachment(AttachmentDirections.attachmentSide(Direction.NORTH)).isEmpty(),
                    "target NORTH should have no cover");

                IItemHandler held = fixture.overworld.getCapability(Capabilities.ItemHandler.BLOCK, fixture.aPos, Direction.NORTH);
                require(held != null, "Expected held item handler capability");

                ItemStack iron = taggedIron();
                ItemStack gold = new ItemStack(Items.GOLD_INGOT, 5);
                gold.set(DataComponents.CUSTOM_NAME, Component.literal("cgold"));
                CompoundTag goldTag = new CompoundTag();
                goldTag.putString("b04", "late_cover_gold");
                gold.set(DataComponents.CUSTOM_DATA, CustomData.of(goldTag));

                lateCoverItemCycle(held, raw, iron, "baseline");

                require(held.getStackInSlot(0).isEmpty(), "held slot empty before install");

                lateCoverUse(fixture.aPlayer, fixture.overworld, fixture.aPos, Direction.NORTH,
                    new ItemStack(org.gt6modern.neoforge.registration.Gt6Items.ITEM_FILTER_COVER.get()), true);

                lateCoverUse(fixture.aPlayer, fixture.overworld, fixture.aPos, Direction.NORTH,
                    iron.copy(), false);

                lateCoverFilter(source, Direction.NORTH, false, "minecraft:iron_ingot");

                lateCoverItemDenied(held, raw, gold, false, "source denies gold insert");

                ItemStack goldRemainder = raw.insertItem(0, gold.copy(), false);
                require(goldRemainder.isEmpty(), "raw accepts seeded gold");
                lateCoverItemContents(raw, gold, "raw seeded gold");
                lateCoverItemDenied(held, raw, gold, true, "source denies gold extract");

                ItemStack goldExtract = raw.extractItem(0, 5, true);
                require(ItemStack.isSameItemSameComponents(goldExtract, gold) && goldExtract.getCount() == 5,
                    "raw extract gold sim exact");
                lateCoverItemContents(raw, gold, "raw after gold sim");

                goldExtract = raw.extractItem(0, 5, false);
                require(ItemStack.isSameItemSameComponents(goldExtract, gold) && goldExtract.getCount() == 5,
                    "raw extract gold exec exact");
                lateCoverItemContents(raw, ItemStack.EMPTY, "raw emptied after gold");

                lateCoverItemCycle(held, raw, iron, "allowed iron cycle");

                lateCoverUse(fixture.bPlayer, fixture.nether, fixture.bChestPos, Direction.NORTH,
                    new ItemStack(org.gt6modern.neoforge.registration.Gt6Items.ITEM_FILTER_COVER.get()), true);

                lateCoverUse(fixture.bPlayer, fixture.nether, fixture.bChestPos, Direction.NORTH,
                    gold.copy(), false);

                lateCoverFilter(machine, Direction.NORTH, false, "minecraft:gold_ingot");
                lateCoverFilter(source, Direction.NORTH, false, "minecraft:iron_ingot");

                lateCoverItemDenied(held, raw, iron, false, "target denies iron insert");
                lateCoverItemDenied(held, raw, iron, true, "target denies iron extract");

                IItemHandler publicTarget = fixture.nether.getCapability(
                    Capabilities.ItemHandler.BLOCK, fixture.bChestPos, Direction.NORTH);
                require(publicTarget != null, "public target capability notnull");

                lateCoverItemDenied(publicTarget, raw, iron, false, "public target denies iron insert");

                ItemStack seededIron = raw.insertItem(0, iron.copy(), false);
                require(seededIron.isEmpty(), "raw accepts seeded iron");
                lateCoverItemContents(raw, iron, "raw seeded iron");

                lateCoverItemDenied(held, raw, iron, true, "held extract denied by target");
                lateCoverItemDenied(publicTarget, raw, iron, true, "public target extract denied");

                lateCoverUse(fixture.bPlayer, fixture.nether, fixture.bChestPos, Direction.NORTH,
                    iron.copy(), false);

                lateCoverFilter(machine, Direction.NORTH, false, "minecraft:iron_ingot");
                lateCoverItemContents(raw, iron, "raw iron remains after reconfigure");

                ItemStack[] snapshot = lateCoverItemSnapshot(raw);

                ItemStack heldExtractSimAfter = held.extractItem(0, 5, true);
                require(ItemStack.isSameItemSameComponents(heldExtractSimAfter, iron) && heldExtractSimAfter.getCount() == 5,
                    "held extract sim matches iron");
                lateCoverItemUnchanged(raw, snapshot, "raw unchanged after held sim");

                ItemStack heldExtractExec = held.extractItem(0, 5, false);
                require(ItemStack.isSameItemSameComponents(heldExtractExec, iron) && heldExtractExec.getCount() == 5,
                    "held extract exec matches iron");
                lateCoverItemContents(raw, ItemStack.EMPTY, "raw empty after held extract");

                lateCoverItemCycle(held, raw, iron, "held cycle restore");
                lateCoverItemCycle(publicTarget, raw, iron, "public target cycle restore");

                lateCoverFilter(source, Direction.NORTH, false, "minecraft:iron_ingot");
            })
            .thenSucceed();
    }

        private static void lateCoverUse(FakePlayer player, ServerLevel level, BlockPos pos, Direction face,
                                         ItemStack stack, boolean consume) {
            player.setPos(pos.getX() + 0.5 + face.getStepX() * 1.5,
                    pos.getY() + 0.5 + face.getStepY() * 1.5,
                    pos.getZ() + 0.5 + face.getStepZ() * 1.5);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            ItemStack before = stack.copy();
            Vec3 hitVec = Vec3.atCenterOf(pos).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
            ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
            InteractionResult result = player.gameMode.useItemOn(player, level, held, InteractionHand.MAIN_HAND,
                    new BlockHitResult(hitVec, face, pos, false));
            require(result.consumesAction(), "useItemOn did not consume at " + pos + " face " + face + " result=" + result);
            if (consume) {
                require(held.isEmpty(), "held stack not consumed count=" + held.getCount());
                require(player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty(), "player held stack not consumed");
            } else {
                require(ItemStack.matches(before, held), "held stack mutated on use: " + held);
                require(ItemStack.matches(before, player.getItemInHand(InteractionHand.MAIN_HAND)),
                        "player held stack mutated on use");
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }

        private static void lateCoverFilter(SideAttachmentHost host, Direction face, boolean fluid, String expected) {
            AttachmentSide side = AttachmentDirections.attachmentSide(face);
            SideAttachment att = host.attachments().attachment(side)
                    .orElseThrow(() -> new GameTestAssertException("no attachment at face " + face));
            ResourceFilterCoverBehavior behavior = fluid
                    ? (ResourceFilterCoverBehavior) Gt6Attachments.FLUID_FILTER
                    : (ResourceFilterCoverBehavior) Gt6Attachments.ITEM_FILTER;
            require(behavior.id().equals(att.id()), "wrong cover id " + att.id() + " expected " + behavior.id());
            Optional<?> filterId = behavior.filterId(att);
            require(filterId.isPresent(), "filter id missing");
            require(filterId.get().toString().equals(expected),
                    "filter id mismatch " + filterId.get() + " != " + expected);
            require(behavior.mode(att) == ResourceFilterMode.WHITELIST,
                    "mode not whitelist " + behavior.mode(att));
        }

        private static ItemStack[] lateCoverItemSnapshot(IItemHandler raw) {
            ItemStack[] snapshot = new ItemStack[raw.getSlots()];
            for (int i = 0; i < raw.getSlots(); i++) {
                snapshot[i] = raw.getStackInSlot(i).copy();
            }
            return snapshot;
        }

        private static void lateCoverItemUnchanged(IItemHandler raw, ItemStack[] snapshot, String label) {
            require(raw.getSlots() == snapshot.length, label + ": slot count changed");
            for (int i = 0; i < raw.getSlots(); i++) {
                require(ItemStack.matches(snapshot[i], raw.getStackInSlot(i)),
                        label + ": slot " + i + " changed expected " + snapshot[i] + " actual " + raw.getStackInSlot(i));
            }
        }

        private static void lateCoverItemContents(IItemHandler raw, ItemStack first, String label) {
            require(ItemStack.matches(first, raw.getStackInSlot(0)),
                    label + ": slot 0 mismatch expected " + first + " actual " + raw.getStackInSlot(0));
            for (int i = 1; i < raw.getSlots(); i++) {
                require(raw.getStackInSlot(i).isEmpty(), label + ": slot " + i + " not empty " + raw.getStackInSlot(i));
            }
        }

        private static void lateCoverItemCycle(IItemHandler held, IItemHandler raw, ItemStack sample, String label) {
            lateCoverItemContents(raw, ItemStack.EMPTY, label + " pre allEmpty");
            ItemStack[] empty = lateCoverItemSnapshot(raw);

            ItemStack simRemainder = held.insertItem(0, sample.copy(), true);
            require(simRemainder.isEmpty(), label + ": SIM insert not accepted " + simRemainder);
            lateCoverItemUnchanged(raw, empty, label + " after SIM insert");

            ItemStack execRemainder = held.insertItem(0, sample.copy(), false);
            require(execRemainder.isEmpty(), label + ": EXEC insert not accepted " + execRemainder);
            lateCoverItemContents(raw, sample, label + " after EXEC insert");

            ItemStack[] filled = lateCoverItemSnapshot(raw);

            ItemStack simExtract = held.extractItem(0, sample.getCount(), true);
            require(ItemStack.matches(simExtract, sample), label + ": SIM extract mismatch " + simExtract);
            lateCoverItemUnchanged(raw, filled, label + " after SIM extract");

            ItemStack execExtract = held.extractItem(0, sample.getCount(), false);
            require(ItemStack.matches(execExtract, sample), label + ": EXEC extract mismatch " + execExtract);
            lateCoverItemContents(raw, ItemStack.EMPTY, label + " after EXEC extract");
        }

        private static void lateCoverItemDenied(IItemHandler held, IItemHandler raw, ItemStack sample,
                                                boolean extraction, String label) {
            ItemStack[] before = lateCoverItemSnapshot(raw);
            if (extraction) {
                ItemStack sim = held.extractItem(0, sample.getCount(), true);
                require(sim.isEmpty(), label + ": SIM extract not denied " + sim);
                lateCoverItemUnchanged(raw, before, label + " after SIM extract");
                ItemStack exec = held.extractItem(0, sample.getCount(), false);
                require(exec.isEmpty(), label + ": EXEC extract not denied " + exec);
                lateCoverItemUnchanged(raw, before, label + " after EXEC extract");
            } else {
                ItemStack sim = held.insertItem(0, sample.copy(), true);
                require(ItemStack.matches(sim, sample), label + ": SIM insert not denied " + sim);
                lateCoverItemUnchanged(raw, before, label + " after SIM insert");
                ItemStack exec = held.insertItem(0, sample.copy(), false);
                require(ItemStack.matches(exec, sample), label + ": EXEC insert not denied " + exec);
                lateCoverItemUnchanged(raw, before, label + " after EXEC insert");
            }
        }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
    public static void portalHeldFluidViewTracksLateSourceAndTargetFilters(GameTestHelper helper) {
        PairFixture fixture = PairFixture.allocate(1_165_000, 1_165_000);
        helper.startSequence()
            .thenExecute(() -> {
                fixture.setup(helper, "cw_late_fluid", true);
                fixture.place(fixture.nether, fixture.bPos.relative(Direction.WEST),
                    Gt6Blocks.BRONZE_FLUID_PIPE.get().defaultBlockState());
            })
            .thenWaitUntil(() -> {
                var a = fixture.aBe();
                var b = fixture.bBe();
                helper.assertTrue(a != null && b != null, "portal runtime endpoints nonnull");
                var ar = a.portal();
                var br = b.portal();
                helper.assertTrue(ar != null && br != null, "portal runtime nonnull");
                helper.assertTrue(ar.active() && ar.isRegistered(), "source portal active/registered");
                helper.assertTrue(br.active() && br.isRegistered(), "target portal active/registered");
                long aNode = readNodeId(ar);
                long bNode = readNodeId(br);
                helper.assertTrue(aNode > 0 && bNode > 0 && aNode != bNode, "distinct positive node ids");
                helper.assertTrue(ar.targetNodeId() == bNode, "source target == target node");
                helper.assertTrue(br.targetNodeId() == aNode, "target target == source node");
            })
            .thenExecute(() -> {
                BlockPos pipePos = fixture.bPos.relative(Direction.WEST);
                BronzeFluidPipeBlockEntity pipe = (BronzeFluidPipeBlockEntity) fixture.nether.getBlockEntity(pipePos);
                IFluidHandler raw = pipe.fluidHandler(null);
                helper.assertTrue(raw != null, "raw pipe fluid handler nonnull");

                SideAttachmentHost source = fixture.aBe();
                helper.assertTrue(source.attachments().attachment(AttachmentDirections.attachmentSide(Direction.EAST)).isEmpty(),
                    "source EAST attachment initially empty");
                helper.assertTrue(pipe.attachments().attachment(AttachmentDirections.attachmentSide(Direction.EAST)).isEmpty(),
                    "pipe EAST attachment initially empty");

                IFluidHandler held = fixture.overworld.getCapability(
                    Capabilities.FluidHandler.BLOCK, fixture.aPos, Direction.EAST);
                helper.assertTrue(held != null, "held capability nonnull");

                FluidStack water = new FluidStack(Fluids.WATER, 200);
                CompoundTag wt = new CompoundTag();
                wt.putString("k", "watertag");
                water.set(DataComponents.CUSTOM_DATA, CustomData.of(wt));

                FluidStack distilled = new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), 200);
                CompoundTag dt = new CompoundTag();
                dt.putString("k", "distilledtag");
                distilled.set(DataComponents.CUSTOM_DATA, CustomData.of(dt));

                lateCoverFluidCycle(held, raw, water, "baseline water");
                lateCoverFluidCycle(held, raw, distilled, "baseline distilled");

                lateCoverUse(fixture.aPlayer, fixture.overworld, fixture.aPos, Direction.EAST,
                    new ItemStack(Gt6Items.FLUID_FILTER_COVER.get()), true);
                ItemStack waterCfg = new ItemStack(Items.WATER_BUCKET);
                lateCoverUse(fixture.aPlayer, fixture.overworld, fixture.aPos, Direction.EAST, waterCfg, false);
                lateCoverFilter(source, Direction.EAST, true, "minecraft:water");

                lateCoverFluidDenied(held, raw, distilled, false, "held rejects distilled fill");
                helper.assertTrue(raw.fill(distilled.copy(), IFluidHandler.FluidAction.EXECUTE) == 200,
                    "raw distilled seed 200");
                lateCoverFluidContents(raw, distilled, "raw distilled contents exact");
                lateCoverFluidEquals(distilled, held.getFluidInTank(0), "held reads actual distilled");

                lateCoverFluidDenied(held, raw, distilled, true, "held rejects distilled drain");
                FluidStack rawDrained = raw.drain(distilled.copy(), IFluidHandler.FluidAction.EXECUTE);
                lateCoverFluidEquals(distilled, rawDrained, "raw drain distilled exact");
                lateCoverFluidContents(raw, FluidStack.EMPTY, "raw empty after distilled drain");

                lateCoverFluidCycle(held, raw, water, "held positive water after source filter");

                lateCoverUse(fixture.bPlayer, fixture.nether, pipePos, Direction.EAST,
                    new ItemStack(Gt6Items.FLUID_FILTER_COVER.get()), true);
                ItemStack dwCfg = new ItemStack(Gt6Items.DISTILLED_WATER_BUCKET.get());
                lateCoverUse(fixture.bPlayer, fixture.nether, pipePos, Direction.EAST, dwCfg, false);
                lateCoverFilter(pipe, Direction.EAST, true, "gt6modern:distilled_water");
                lateCoverFilter(source, Direction.EAST, true, "minecraft:water");

                lateCoverFluidDenied(held, raw, water, false, "held rejects water fill after target filter");

                IFluidHandler publicTarget = fixture.nether.getCapability(
                    Capabilities.FluidHandler.BLOCK, pipePos, Direction.EAST);
                helper.assertTrue(publicTarget != null, "public target nonnull");
                lateCoverFluidDenied(publicTarget, raw, water, false, "public target rejects water fill");

                helper.assertTrue(raw.fill(water.copy(), IFluidHandler.FluidAction.EXECUTE) == 200,
                    "raw water seed 200");
                lateCoverFluidContents(raw, water, "raw water contents exact");
                lateCoverFluidEquals(water, held.getFluidInTank(0), "held reads actual water");

                lateCoverFluidDenied(held, raw, water, true, "held rejects water drain after target filter");
                lateCoverFluidDenied(publicTarget, raw, water, true, "public target rejects water drain");

                lateCoverUse(fixture.bPlayer, fixture.nether, pipePos, Direction.EAST,
                    new ItemStack(Items.WATER_BUCKET), false);
                lateCoverFilter(pipe, Direction.EAST, true, "minecraft:water");
                lateCoverFluidEquals(water, held.getFluidInTank(0), "held restores actual water");

                lateCoverFluidContents(raw, water, "raw water still exact");
                FluidStack simTyped = held.drain(water.copy(), IFluidHandler.FluidAction.SIMULATE);
                lateCoverFluidEquals(water, simTyped, "held typed drain SIM exact water");
                lateCoverFluidContents(raw, water, "raw unchanged after typed SIM");

                FluidStack simUntyped = held.drain(200, IFluidHandler.FluidAction.SIMULATE);
                lateCoverFluidEquals(water, simUntyped, "held untyped drain SIM exact water");
                lateCoverFluidContents(raw, water, "raw unchanged after untyped SIM");

                FluidStack execTyped = held.drain(water.copyWithAmount(100), IFluidHandler.FluidAction.EXECUTE);
                lateCoverFluidEquals(water.copyWithAmount(100), execTyped, "held typed drain EXEC 100 exact");
                lateCoverFluidContents(raw, water.copyWithAmount(100), "raw 100 after typed EXEC");

                FluidStack execUntyped = held.drain(100, IFluidHandler.FluidAction.EXECUTE);
                lateCoverFluidEquals(water.copyWithAmount(100), execUntyped, "held untyped drain EXEC 100 exact");
                lateCoverFluidContents(raw, FluidStack.EMPTY, "raw empty after untyped EXEC");

                lateCoverFluidCycle(held, raw, water, "held positive water cycle end");
                lateCoverFluidCycle(publicTarget, raw, water, "public target positive water cycle end");
                lateCoverFilter(source, Direction.EAST, true, "minecraft:water");
                lateCoverFluidContents(raw, FluidStack.EMPTY, "raw empty at finish");
            })
            .thenSucceed();
    }

    private static void lateCoverFluidEquals(FluidStack expected, FluidStack actual, String label) {
        require(expected.isEmpty() == actual.isEmpty(), label + ": emptiness mismatch");
        if (!expected.isEmpty()) {
            require(FluidStack.isSameFluidSameComponents(expected, actual), label + ": fluid/component mismatch");
        }
        require(expected.getAmount() == actual.getAmount(), label + ": amount mismatch");
    }

    private static void lateCoverFluidContents(IFluidHandler raw, FluidStack expected, String label) {
        require(raw.getTanks() == 1, label + ": expected exactly one tank");
        lateCoverFluidEquals(expected, raw.getFluidInTank(0), label);
    }

    private static void lateCoverFluidCycle(IFluidHandler held, IFluidHandler raw, FluidStack sample, String label) {
        require(raw.getFluidInTank(0).isEmpty(), label + ": raw not empty at cycle start");
        int total = sample.getAmount();
        require(held.fill(sample.copy(), IFluidHandler.FluidAction.SIMULATE) == total, label + ": simulate fill amount");
        require(raw.getFluidInTank(0).isEmpty(), label + ": raw changed during simulate fill");
        require(held.fill(sample.copy(), IFluidHandler.FluidAction.EXECUTE) == total, label + ": execute fill amount");
        lateCoverFluidContents(raw, sample, label + ": after fill");

        FluidStack typedSim = held.drain(sample.copy(), IFluidHandler.FluidAction.SIMULATE);
        lateCoverFluidEquals(sample, typedSim, label + ": typed simulate drain");
        lateCoverFluidContents(raw, sample, label + ": raw after typed simulate drain");

        FluidStack untypedSim = held.drain(total, IFluidHandler.FluidAction.SIMULATE);
        lateCoverFluidEquals(sample, untypedSim, label + ": untyped simulate drain");
        lateCoverFluidContents(raw, sample, label + ": raw after untyped simulate drain");

        int half = total / 2;
        FluidStack typedExec = held.drain(sample.copyWithAmount(half), IFluidHandler.FluidAction.EXECUTE);
        lateCoverFluidEquals(sample.copyWithAmount(half), typedExec, label + ": typed execute half drain");
        lateCoverFluidContents(raw, sample.copyWithAmount(total - half), label + ": raw after typed half drain");

        FluidStack untypedExec = held.drain(total - half, IFluidHandler.FluidAction.EXECUTE);
        lateCoverFluidEquals(sample.copyWithAmount(total - half), untypedExec, label + ": untyped execute remaining drain");
        lateCoverFluidContents(raw, FluidStack.EMPTY, label + ": raw after untyped remaining drain");
    }

    private static void lateCoverFluidDenied(IFluidHandler held, IFluidHandler raw, FluidStack sample, boolean draining, String label) {
        FluidStack snapshot = raw.getFluidInTank(0).copy();
        if (!draining) {
            require(held.fill(sample.copy(), IFluidHandler.FluidAction.SIMULATE) == 0, label + ": denied simulate fill");
            lateCoverFluidContents(raw, snapshot, label + ": raw after denied simulate fill");
            require(held.fill(sample.copy(), IFluidHandler.FluidAction.EXECUTE) == 0, label + ": denied execute fill");
            lateCoverFluidContents(raw, snapshot, label + ": raw after denied execute fill");
        } else {
            FluidStack typedSim = held.drain(sample.copy(), IFluidHandler.FluidAction.SIMULATE);
            require(typedSim.isEmpty(), label + ": denied typed simulate drain");
            lateCoverFluidContents(raw, snapshot, label + ": raw after denied typed simulate drain");

            FluidStack untypedSim = held.drain(sample.getAmount(), IFluidHandler.FluidAction.SIMULATE);
            require(untypedSim.isEmpty(), label + ": denied untyped simulate drain");
            lateCoverFluidContents(raw, snapshot, label + ": raw after denied untyped simulate drain");

            FluidStack typedExec = held.drain(sample.copy(), IFluidHandler.FluidAction.EXECUTE);
            require(typedExec.isEmpty(), label + ": denied typed execute drain");
            lateCoverFluidContents(raw, snapshot, label + ": raw after denied typed execute drain");

            FluidStack untypedExec = held.drain(sample.getAmount(), IFluidHandler.FluidAction.EXECUTE);
            require(untypedExec.isEmpty(), label + ": denied untyped execute drain");
            lateCoverFluidContents(raw, snapshot, label + ": raw after denied untyped execute drain");
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
    public static void portalCatalogRetainsNineteenChannelIdentities(GameTestHelper helper) {
        java.util.List<MachineCatalogEntry> entries = MachineCatalog.loadDefault()
                .ofFamily(org.gt6modern.core.machine.MachineFamily.PORTAL);
        require(entries.size() == 19, "Expected exactly 19 portal identities, got " + entries.size());

        java.util.Set<ResourceLocation> registryIds = new java.util.HashSet<>();
        java.util.Set<Integer> legacyIds = new java.util.HashSet<>();
        java.util.Set<String> channels = new java.util.HashSet<>();

        java.util.Set<Integer> expectedLegacyIds = java.util.Set.of(
                32766, 32000, 32001, 32002, 32005, 32006, 32015, 32051,
                32096, 32097, 32098, 32099, 32100, 32101,
                32052, 32053, 32054, 32003, 32004);

        for (MachineCatalogEntry entry : entries) {
            String legacyClass = entry.legacyClass();
            require(legacyClass != null && legacyClass.startsWith("MultiTileEntityMiniPortal"),
                    "legacyClass must start MultiTileEntityMiniPortal: " + entry.id());
            String suffix = legacyClass.substring("MultiTileEntityMiniPortal".length());
            require(!suffix.isEmpty(), "legacyClass suffix must be nonempty: " + entry.id());

            ResourceLocation expectedId = ResourceLocation.parse(
                    "gt6modern:machine/portal/" + entry.legacyId());
            ResourceLocation id = ResourceLocation.parse(entry.id().toString());
            require(id.equals(expectedId),
                    "id mismatch: " + entry.id() + " vs " + expectedId);

            var holder = Gt6Blocks.machineBlocks().get(id);
            require(holder != null, "Missing registered holder for " + entry.id());
            Block block = holder.get();
            require(block != null && block != Blocks.AIR,
                    "Block missing/AIR for " + entry.id());
            require(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).equals(id),
                    "Registry key mismatch for " + entry.id());

            String channel = new PortalRuntime(entry, () -> {}).channel();
            require(channel != null && channel.equals(suffix.toLowerCase(java.util.Locale.ROOT)),
                    "channel mismatch: " + channel + " vs " + suffix);

            registryIds.add(ResourceLocation.parse(entry.id().toString()));
            legacyIds.add(entry.legacyId());
            channels.add(channel);
        }

        require(registryIds.size() == 19, "Duplicate registry ids: " + registryIds.size());
        require(legacyIds.size() == 19, "Duplicate legacy ids: " + legacyIds.size());
        require(legacyIds.equals(expectedLegacyIds), "Legacy id set mismatch: " + legacyIds);
        require(channels.size() == 19, "Duplicate channels: " + channels.size());
        require(channels.contains("nether"), "Missing nether channel");
        require(channels.contains("end"), "Missing end channel");

        org.slf4j.LoggerFactory.getLogger("B04PortalCrossWorldGameTests").info(
                "[B04-CW] catalog metadata only: 19 registered identities/channels; no survival activation claim");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT_TICKS)
    public static void portalDirectedThirdEndpointKeepsChannelIsolation(GameTestHelper helper) {
        // Single fixture reused throughout the sequence.
        PairFixture fixture = PairFixture.allocate(1_190_000, 1_190_000);

        // Fixed reference slots: A0, B, A1, C.
        MachineBlockEntity[] refs = new MachineBlockEntity[4];
        long[] ids = new long[4];
        IItemHandler[] held = new IItemHandler[1];

        // Expected tagged iron (5 tagged items) and its snapshot.
        ItemStack expected = taggedIron();
        ItemStack expectedBefore = expected.copy();

        helper.startSequence()
            // ---------- SETUP ----------
            .thenExecute(() -> {
                fixture.setup(helper, "cw_directed_channel", true);

                // A1: adjacent overworld portal (32766) at aPos.east(3).
                BlockPos a1Pos = fixture.aPos.east(3);
                fixture.place(fixture.overworld, a1Pos, portalBlock().defaultBlockState());
                PairFixture.activate(fixture.aPlayer, fixture.overworld, a1Pos);

                // C: real end-channel machine (32000) at aPos.west(3).
                BlockPos cPos = fixture.aPos.west(3);
                BlockPos cPlacePos = cPos;
                var cHolder = Gt6Blocks.machineBlocks()
                    .get(ResourceLocation.parse("gt6modern:machine/portal/32000"));
                require(cHolder != null, "endchannel machine holder present");
                fixture.place(fixture.overworld, cPlacePos, cHolder.get().defaultBlockState());
                PairFixture.activate(fixture.aPlayer, fixture.overworld, cPlacePos);

                // Capture real nodes.
                refs[0] = fixture.aBe();
                refs[1] = fixture.bBe();
                refs[2] = requirePortalBe(fixture.overworld, a1Pos, "A1 portal");
                refs[3] = requirePortalBe(fixture.overworld, cPos, "C endchannel");
            })
            // ---------- NATURAL TOPOLOGY WAIT ----------
            .thenWaitUntil(() -> {
                for (MachineBlockEntity r : refs) {
                    require(r.portal().active(), "portal active");
                    require(r.portal().isRegistered(), "portal registered");
                }
                ids[0] = readNodeId(refs[0].portal());
                ids[1] = readNodeId(refs[1].portal());
                ids[2] = readNodeId(refs[2].portal());
                ids[3] = readNodeId(refs[3].portal());

                for (long id : ids) {
                    require(id > 0L, "positive ownid");
                }
                require(ids[0] != ids[1] && ids[0] != ids[2] && ids[0] != ids[3]
                    && ids[1] != ids[2] && ids[1] != ids[3] && ids[2] != ids[3],
                    "unique ownids");

                // Natural directed targets.
                require(refs[0].portal().targetNodeId() == ids[1], "A0 targets B");
                require(refs[2].portal().targetNodeId() == ids[1], "A1 targets B");
                require(refs[1].portal().targetNodeId() == ids[0], "B targets A0");
                require(refs[3].portal().targetNodeId() < 0L, "C unpaired");
            })
            // ---------- TRANSFER / REMOVE ----------
            .thenExecute(() -> {
                // Nonreciprocal directed A1->B is distinct from B->A0.
                require(refs[1].portal().targetNodeId() != ids[2],
                    "B does not target A1 (nonreciprocal directed)");

                // Channel differentiation is natural.
                require("nether".equals(refs[2].portal().channel()), "A1 nether channel");
                require("end".equals(refs[3].portal().channel()), "C end channel");

                // C's overworld NORTH side exposes no item/fluid/energy.
                BlockPos cPos = refs[3].getBlockPos();
                require(fixture.overworld.getCapability(
                    Capabilities.ItemHandler.BLOCK, cPos, Direction.NORTH) == null,
                    "C no item capability");
                require(fixture.overworld.getCapability(
                    Capabilities.FluidHandler.BLOCK, cPos, Direction.NORTH) == null,
                    "C no fluid capability");
                require(fixture.overworld.getCapability(
                    Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, cPos, Direction.NORTH) == null,
                    "C no energy capability");

                // Query A1 source capability ONCE, from the overworld level.
                BlockPos a1Pos = refs[2].getBlockPos();
                held[0] = fixture.overworld.getCapability(
                    Capabilities.ItemHandler.BLOCK, a1Pos, Direction.NORTH);
                require(held[0] != null, "A1 source item handler present");

                // Chest at B's SOUTH is the destination.
                ChestBlockEntity chest = requireChest(fixture.nether, fixture.bChestPos);
                ItemStack[] initial = snapshotChest(chest);
                for (int i = 0; i < CHEST_SLOTS; i++) {
                    require(initial[i].isEmpty(), "chest initially empty slot " + i);
                }
                ItemStack[] snapshotInitial = snapshotChest(chest);

                // Simulated insert: no mutation.
                require(held[0].insertItem(0, expected.copy(), true).isEmpty(),
                    "SIM insert consumes nothing");
                require(chestMatches(chest, snapshotInitial), "chest unchanged after SIM insert");

                // Executed insert: 5 tagged items land.
                require(held[0].insertItem(0, expected.copy(), false).isEmpty(),
                    "EXEC insert consumes nothing");
                ItemStack[] snapshot5 = snapshotChest(chest);
                require(ItemStack.matches(snapshot5[0], expected), "chest[0] matches 5 tagged items");
                for (int i = 1; i < CHEST_SLOTS; i++) {
                    require(snapshot5[i].isEmpty(), "chest slot " + i + " empty after insert");
                }
                // Input template unchanged throughout.
                require(ItemStack.matches(expected, expectedBefore), "expected unchanged after insert");

                // Remove ONLY A0.
                require(fixture.overworld.removeBlock(fixture.aPos, false), "A0 removed");
                require(fixture.overworld.getBlockState(fixture.aPos).isAir(), "A0 air");
                require(refs[0].isRemoved(), "A0 BE removed");
                // A1 keeps the same physical reference.
                require(refs[2] == requirePortalBe(fixture.overworld, a1Pos, "A1 still present"),
                    "A1 same physical ref");
            })
            // ---------- REBIND WAIT ----------
            .thenWaitUntil(() -> {
                require(refs[1].portal().targetNodeId() == ids[2], "B targets A1 after rebind");
                require(refs[2].portal().targetNodeId() == ids[1], "A1 targets B");
                require(refs[3].portal().targetNodeId() < 0L, "C still unpaired");

                require(refs[1].portal().active(), "B active");
                require(refs[2].portal().active(), "A1 active");
                require(refs[3].portal().active(), "C active");
                require(refs[1].portal().isRegistered(), "B registered");
                require(refs[2].portal().isRegistered(), "A1 registered");
                require(refs[3].portal().isRegistered(), "C registered");
            })
            // ---------- FINAL ASSERTIONS / TRANSFER / DRAIN ----------
            .thenExecute(() -> {
                // Identical blockentities and ownids after rebind.
                BlockPos a1Pos = refs[2].getBlockPos();
                BlockPos cPos = refs[3].getBlockPos();
                require(fixture.overworld.getBlockEntity(a1Pos) == refs[2], "A1 BE identical");
                require(fixture.nether.getBlockEntity(fixture.bPos) == refs[1], "B BE identical");
                require(fixture.overworld.getBlockEntity(cPos) == refs[3], "C BE identical");

                require(readNodeId(refs[1].portal()) == ids[1],
                    "B ownid stable");
                require(readNodeId(refs[2].portal()) == ids[2],
                    "A1 ownid stable");
                require(readNodeId(refs[3].portal()) == ids[3],
                    "C ownid stable");

                // C still endchannel, unpaired, no capabilities.
                require("end".equals(refs[3].portal().channel()), "C end channel final");
                require(refs[3].portal().targetNodeId() < 0L, "C unpaired final");
                require(fixture.overworld.getCapability(
                    Capabilities.ItemHandler.BLOCK, cPos, Direction.NORTH) == null, "C no item final");
                require(fixture.overworld.getCapability(
                    Capabilities.FluidHandler.BLOCK, cPos, Direction.NORTH) == null, "C no fluid final");
                require(fixture.overworld.getCapability(
                    Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, cPos, Direction.NORTH) == null, "C no energy final");

                // Reuse the same held handler, never requeried.
                ChestBlockEntity chest = requireChest(fixture.nether, fixture.bChestPos);
                ItemStack[] snapshot5 = snapshotChest(chest);

                // SIM insert is a no-op on storage.
                require(held[0].insertItem(0, expected.copy(), true).isEmpty(), "SIM insert no-op");
                require(chestMatches(chest, snapshot5), "chest unchanged after SIM insert");
                require(ItemStack.matches(snapshot5[0], expected), "chest still exactly 5 tagged items");

                // EXEC insert another 5 -> 10 total.
                require(held[0].insertItem(0, expected.copy(), false).isEmpty(), "EXEC insert no-op");
                ItemStack[] snapshot10 = snapshotChest(chest);
                require(ItemStack.matches(snapshot10[0], expected.copyWithCount(10)),
                    "chest[0] matches 10 tagged items");
                for (int i = 1; i < CHEST_SLOTS; i++) {
                    require(snapshot10[i].isEmpty(), "chest slot " + i + " empty after second insert");
                }

                // Drain: SIM extract 10 returns exactly, storage unchanged.
                ItemStack simExtract = held[0].extractItem(0, 10, true);
                require(ItemStack.matches(simExtract, expected.copyWithCount(10)),
                    "SIM extract returns 10");
                require(chestMatches(chest, snapshot10), "chest unchanged after SIM extract");

                // EXEC extract 10 -> chest empty.
                ItemStack execExtract = held[0].extractItem(0, 10, false);
                require(ItemStack.matches(execExtract, expected.copyWithCount(10)),
                    "EXEC extract returns 10");
                requireChestEmpty(chest, "chest empty after drain");

                // Input untouched.
                require(ItemStack.matches(expected, expectedBefore), "expected unchanged end");
                System.out.println("directed B node ids=" + ids[1] + " previously A0 ids=" + ids[0] + " then now A1 ids=" + ids[2] + " and total=" + 10 + " extracted");
            })
            .thenSucceed();
    }

}
