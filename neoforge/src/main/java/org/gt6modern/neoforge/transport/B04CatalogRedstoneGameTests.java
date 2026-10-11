// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04CatalogRedstoneGameTests {

    private static final long RAW_SCALE = 2147483647L;
    private static final long LOSS = 134217727L;

    private static final long FULL_RAW = 15L * RAW_SCALE - LOSS; // 15*2147483647 - 134217727

    private static BlockState wireState(int legacyId) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("gt6modern",
                "transport/redstone_wire/" + legacyId);
        Block block = BuiltInRegistries.BLOCK.get(id);
        if (block == Blocks.AIR) {
            throw new GameTestAssertException("Missing wire block registered at " + id);
        }
        return block.defaultBlockState();
    }

    private static CatalogTransportBlockEntity node(GameTestHelper helper, BlockPos relative) {
        return (CatalogTransportBlockEntity) helper.getBlockEntity(relative);
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_catalog_redstone", timeoutTicks = 200)
    public void sixFacesPreserveRawLossAndWeakStrongDirection(GameTestHelper helper) {
        BlockPos center = new BlockPos(3, 3, 3);
        GameTestSequence sequence = helper.startSequence();

        for (Direction input : Direction.values()) {
            sequence.thenExecute(() -> {
                for (Direction d : Direction.values()) {
                    helper.setBlock(center.relative(d), Blocks.AIR);
                }
                helper.setBlock(center, Blocks.AIR);

                helper.setBlock(center, wireState(27000));
                for (Direction d : Direction.values()) {
                    helper.setBlock(center.relative(d), Blocks.STONE);
                }
                helper.setBlock(center.relative(input), Blocks.REDSTONE_BLOCK);
            });

            sequence.thenIdle(2);

            sequence.thenExecute(() -> {
                BlockPos absCenter = helper.absolutePos(center);
                CatalogTransportBlockEntity wire = node(helper, center);

                long raw = wire.redstoneRuntime().rawSignal();
                if (raw != FULL_RAW) {
                    throw new GameTestAssertException(
                            "rawSignal expected " + FULL_RAW + " but was " + raw + " for input " + input);
                }
                if (wire.redstoneRuntime().receivedSide() != input.ordinal()) {
                    throw new GameTestAssertException(
                            "receivedSide expected " + input.ordinal() + " but was "
                                    + wire.redstoneRuntime().receivedSide() + " for input " + input);
                }

                if (wire.redstoneRuntime().comparatorSignal() != 14) {
                    throw new GameTestAssertException(
                            "comparatorSignal expected 14 but was "
                                    + wire.redstoneRuntime().comparatorSignal() + " for input " + input);
                }

                for (Direction physical : Direction.values()) {
                    BlockState state = helper.getBlockState(center);
                    int weak = state.getSignal(helper.getLevel(), absCenter, physical.getOpposite());
                    int strong = state.getDirectSignal(helper.getLevel(), absCenter, physical.getOpposite());

                    int expected;
                    if (physical == input) {
                        expected = 0;
                    } else {
                        expected = 14;
                    }

                    if (weak != expected) {
                        throw new GameTestAssertException(
                                "weak signal toward " + physical + " expected " + expected
                                        + " but was " + weak + " for input " + input);
                    }
                    if (strong != expected) {
                        throw new GameTestAssertException(
                                "strong signal toward " + physical + " expected " + expected
                                        + " but was " + strong + " for input " + input);
                    }

                    Boolean geom = state.getValue(TransportConnectionGeometry.property(physical));
                    if (!geom) {
                        throw new GameTestAssertException(
                                "geometry property false on side " + physical + " for input " + input);
                    }
                }
            });
        }

        sequence.thenSucceed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_catalog_redstone", timeoutTicks = 100)
    public void lumiumWireLightAndLampReactToSource(GameTestHelper helper) {
        BlockPos center = new BlockPos(3, 3, 3);
        Direction west = Direction.WEST;
        Direction east = Direction.EAST;

        BlockPos absCenter = helper.absolutePos(center);

        GameTestSequence sequence = helper.startSequence();

        sequence.thenExecute(() -> {
            helper.setBlock(center, wireState(27500));
            helper.setBlock(center.relative(west), Blocks.REDSTONE_BLOCK);
            helper.setBlock(center.relative(east), Blocks.REDSTONE_LAMP);
        });

        sequence.thenIdle(2);

        sequence.thenExecute(() -> {
            CatalogTransportBlockEntity wire = node(helper, center);

            long raw = wire.redstoneRuntime().rawSignal();
            if (raw != FULL_RAW) {
                throw new GameTestAssertException(
                        "lumium rawSignal expected " + FULL_RAW + " but was " + raw);
            }

            BlockState state = helper.getBlockState(center);
            int emission = state.getBlock().getLightEmission(state, helper.getLevel(), absCenter);
            if (emission != 15) {
                throw new GameTestAssertException(
                        "lumium dynamic light expected 15 but was " + emission);
            }

            BlockState lampState = helper.getBlockState(center.relative(east));
            if (!lampState.getValue(RedstoneLampBlock.LIT)) {
                throw new GameTestAssertException("east redstone lamp expected LIT=true");
            }
        });

        sequence.thenExecute(() -> {
            helper.setBlock(center.relative(west), Blocks.AIR);
        });

        sequence.thenIdle(8);

        sequence.thenExecute(() -> {
            CatalogTransportBlockEntity wire = node(helper, center);

            long raw = wire.redstoneRuntime().rawSignal();
            if (raw != 0L) {
                throw new GameTestAssertException(
                        "lumium rawSignal after source removal expected 0 but was " + raw);
            }

            BlockState state = helper.getBlockState(center);
            int emission = state.getBlock().getLightEmission(state, helper.getLevel(), absCenter);
            if (emission != 0) {
                throw new GameTestAssertException(
                        "lumium dynamic light after source removal expected 0 but was " + emission);
            }

            BlockState lampState = helper.getBlockState(center.relative(east));
            if (lampState.getValue(RedstoneLampBlock.LIT)) {
                throw new GameTestAssertException("east redstone lamp expected LIT=false after removal");
            }
        });

        sequence.thenSucceed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_catalog_redstone", timeoutTicks = 160)
    public void mixedLossCycleClearsAndReconnects(GameTestHelper helper) {
        BlockPos a = new BlockPos(2, 3, 2);
        BlockPos b = new BlockPos(3, 3, 2);
        BlockPos c = new BlockPos(4, 3, 2);
        BlockPos d = new BlockPos(2, 3, 3);
        BlockPos e = new BlockPos(3, 3, 3);

        helper.setBlock(a, wireState(27000));
        helper.setBlock(b, wireState(27050));
        helper.setBlock(c, wireState(27050));
        helper.setBlock(d, wireState(27000));
        helper.setBlock(e, wireState(27050));
        helper.setBlock(a.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());

        helper.runAfterDelay(2, () -> {
            long expectedA = 15L * RAW_SCALE - LOSS;
            long expectedB = 15L * RAW_SCALE - 2L * LOSS;
            long expectedC = expectedB - 33554431L;

            CatalogTransportBlockEntity nodeA = node(helper, a);
            CatalogTransportBlockEntity nodeB = node(helper, b);
            CatalogTransportBlockEntity nodeC = node(helper, c);

            if (nodeA.redstoneRuntime().rawSignal() != expectedA) {
                throw new GameTestAssertException("A.raw expected " + expectedA + " but was " + nodeA.redstoneRuntime().rawSignal());
            }
            if (nodeB.redstoneRuntime().rawSignal() != expectedB) {
                throw new GameTestAssertException("B.raw expected " + expectedB + " but was " + nodeB.redstoneRuntime().rawSignal());
            }
            if (nodeC.redstoneRuntime().rawSignal() != expectedC) {
                throw new GameTestAssertException("C.raw expected " + expectedC + " but was " + nodeC.redstoneRuntime().rawSignal());
            }
            if (nodeB.redstoneRuntime().receivedSide() != Direction.WEST.ordinal()) {
                throw new GameTestAssertException("B.receivedSide expected WEST(" + Direction.WEST.ordinal() + ") but was " + nodeB.redstoneRuntime().receivedSide());
            }
            if (nodeC.redstoneRuntime().receivedSide() != Direction.WEST.ordinal()) {
                throw new GameTestAssertException("C.receivedSide expected WEST(" + Direction.WEST.ordinal() + ") but was " + nodeC.redstoneRuntime().receivedSide());
            }

            helper.setBlock(a.west(), Blocks.AIR.defaultBlockState());

            helper.runAfterDelay(2, () -> {
                CatalogTransportBlockEntity nodeA2 = node(helper, a);
                CatalogTransportBlockEntity nodeB2 = node(helper, b);
                CatalogTransportBlockEntity nodeC2 = node(helper, c);
                CatalogTransportBlockEntity nodeD2 = node(helper, d);
                CatalogTransportBlockEntity nodeE2 = node(helper, e);
                if (nodeA2.redstoneRuntime().rawSignal() != 0L) {
                    throw new GameTestAssertException("A.raw expected 0 after source removal but was " + nodeA2.redstoneRuntime().rawSignal());
                }
                if (nodeB2.redstoneRuntime().rawSignal() != 0L) {
                    throw new GameTestAssertException("B.raw expected 0 after source removal but was " + nodeB2.redstoneRuntime().rawSignal());
                }
                if (nodeC2.redstoneRuntime().rawSignal() != 0L) {
                    throw new GameTestAssertException("C.raw expected 0 after source removal but was " + nodeC2.redstoneRuntime().rawSignal());
                }
                if (nodeD2.redstoneRuntime().rawSignal() != 0L) {
                    throw new GameTestAssertException("D.raw expected 0 after source removal but was " + nodeD2.redstoneRuntime().rawSignal());
                }
                if (nodeE2.redstoneRuntime().rawSignal() != 0L) {
                    throw new GameTestAssertException("E.raw expected 0 after source removal but was " + nodeE2.redstoneRuntime().rawSignal());
                }

                helper.setBlock(a.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                helper.setBlock(b, Blocks.AIR.defaultBlockState());

                helper.runAfterDelay(2, () -> {
                    CatalogTransportBlockEntity nodeC3 = node(helper, c);
                    CatalogTransportBlockEntity nodeE3 = node(helper, e);
                    long expectedE = 15L * RAW_SCALE - 3L * LOSS;
                    if (nodeC3.redstoneRuntime().rawSignal() != 0L) {
                        throw new GameTestAssertException("C.raw expected 0 after B removal but was " + nodeC3.redstoneRuntime().rawSignal());
                    }
                    if (nodeE3.redstoneRuntime().rawSignal() != expectedE) {
                        throw new GameTestAssertException("E.raw expected " + expectedE + " (A-D-E path) but was " + nodeE3.redstoneRuntime().rawSignal());
                    }
                    if (helper.getBlockState(c).getValue(TransportConnectionGeometry.property(Direction.WEST))) {
                        throw new GameTestAssertException("C west geometry expected false after B removal but was true");
                    }

                    helper.setBlock(b, wireState(27050));

                    helper.runAfterDelay(2, () -> {
                        CatalogTransportBlockEntity nodeC4 = node(helper, c);
                        long expectedC4 = 15L * RAW_SCALE - 2L * LOSS - 33554431L;
                        if (nodeC4.redstoneRuntime().rawSignal() != expectedC4) {
                            throw new GameTestAssertException("C.raw expected " + expectedC4 + " after B re-place but was " + nodeC4.redstoneRuntime().rawSignal());
                        }
                        if (!helper.getBlockState(c).getValue(TransportConnectionGeometry.property(Direction.WEST))) {
                            throw new GameTestAssertException("C west geometry expected true after B re-place but was false");
                        }
                        helper.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_catalog_redstone", timeoutTicks = 160)
    public void legacySnapshotCannotBecomeSourceButExplicitModeCan(GameTestHelper helper) {
        BlockPos center = new BlockPos(3, 3, 3);
        helper.setBlock(center, wireState(27000));

        helper.runAfterDelay(2, () -> {
            CatalogTransportBlockEntity nodeCenter = node(helper, center);
            if (nodeCenter.redstoneRuntime().rawSignal() != 0L) {
                throw new GameTestAssertException("isolated raw expected 0 but was " + nodeCenter.redstoneRuntime().rawSignal());
            }

            nodeCenter.setRedstoneSignal(12);

            if (nodeCenter.redstoneRuntime().mode() != 0) {
                throw new GameTestAssertException("mode expected 0 immediately after compatibility setter but was " + nodeCenter.redstoneRuntime().mode());
            }

            helper.runAfterDelay(2, () -> {
                CatalogTransportBlockEntity nodeCenter2 = node(helper, center);
                if (nodeCenter2.redstoneRuntime().rawSignal() != 0L) {
                    throw new GameTestAssertException("raw expected 0 after legacy snapshot settle but was " + nodeCenter2.redstoneRuntime().rawSignal());
                }
                if (nodeCenter2.redstoneRuntime().mode() != 0) {
                    throw new GameTestAssertException("mode expected 0 after legacy snapshot settle but was " + nodeCenter2.redstoneRuntime().mode());
                }

                nodeCenter2.redstoneRuntime().setMode(5);

                helper.runAfterDelay(2, () -> {
                    CatalogTransportBlockEntity nodeCenter3 = node(helper, center);
                    long expectedRaw = 5L * RAW_SCALE - LOSS;
                    if (nodeCenter3.redstoneRuntime().rawSignal() != expectedRaw) {
                        throw new GameTestAssertException("raw expected " + expectedRaw + " for explicit mode 5 but was " + nodeCenter3.redstoneRuntime().rawSignal());
                    }
                    if (nodeCenter3.redstoneRuntime().receivedSide() != -1) {
                        throw new GameTestAssertException("receivedSide expected -1 for explicit mode 5 but was " + nodeCenter3.redstoneRuntime().receivedSide());
                    }
                    if (nodeCenter3.redstoneRuntime().comparatorSignal() != 4) {
                        throw new GameTestAssertException("comparatorSignal expected 4 for explicit mode 5 but was " + nodeCenter3.redstoneRuntime().comparatorSignal());
                    }

                    nodeCenter3.redstoneRuntime().setMode(0);

                    helper.runAfterDelay(2, () -> {
                        CatalogTransportBlockEntity nodeCenter4 = node(helper, center);
                        if (nodeCenter4.redstoneRuntime().rawSignal() != 0L) {
                            throw new GameTestAssertException("raw expected 0 after setMode(0) but was " + nodeCenter4.redstoneRuntime().rawSignal());
                        }
                        if (nodeCenter4.redstoneRuntime().mode() != 0) {
                            throw new GameTestAssertException("mode expected 0 after setMode(0) but was " + nodeCenter4.redstoneRuntime().mode());
                        }
                        helper.succeed();
                    });
                });
            });
        });
    }

}
