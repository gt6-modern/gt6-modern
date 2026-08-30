// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.BushGrowthState;
import org.gt6modern.neoforge.block.BushBlock;
import org.gt6modern.neoforge.block.BushBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Runtime mutation and no-duplication coverage for berry-bush picking. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BushGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = EMPTY_TEMPLATE)
    public void immatureHeldHandIsANonMutatingNoOp(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        BushBlock bush = Gt6Blocks.bushBlock();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.setBlock(pos, bush.defaultBlockState().setValue(BushBlock.AGE, 2));

        helper.useBlock(pos, player);

        helper.assertBlockProperty(pos, BushBlock.AGE, 2);
        assertStringCount(player, 0);
        assertNoStringEntities(helper, pos);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void matureHeldHandGivesStringOnceAndResetsAge(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        BushBlock bush = Gt6Blocks.bushBlock();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.setBlock(pos, bush.matureState());

        helper.useBlock(pos, player);
        int firstCount = stringCount(player);
        if (firstCount < 1 || firstCount > 2) {
            throw new GameTestAssertException(
                "Expected one or two String berries, found " + firstCount
            );
        }
        helper.assertBlockProperty(pos, BushBlock.AGE, 0);
        assertNoStringEntities(helper, pos);

        helper.useBlock(pos, player);
        assertStringCount(player, firstCount);
        helper.assertBlockProperty(pos, BushBlock.AGE, 0);
        assertNoStringEntities(helper, pos);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void matureEmptyHandUsesTheSameHarvestGate(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        BushBlock bush = Gt6Blocks.bushBlock();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        if (!player.getMainHandItem().isEmpty()) {
            throw new GameTestAssertException("Mock player must start empty-handed");
        }
        helper.setBlock(pos, bush.matureState());

        helper.useBlock(pos, player);

        int count = stringCount(player);
        if (count < 1 || count > 2) {
            throw new GameTestAssertException(
                "Expected one or two empty-hand String berries, found " + count
            );
        }
        helper.assertBlockProperty(pos, BushBlock.AGE, 0);
        assertNoStringEntities(helper, pos);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void fullInventoryDropsExactlyTheUninsertedRemainderOnce(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        BushBlock bush = Gt6Blocks.bushBlock();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int slot = 0; slot < 36; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 64));
        helper.setBlock(pos, bush.matureState());

        helper.useBlock(pos, player);

        helper.assertBlockProperty(pos, BushBlock.AGE, 0);
        assertStringCount(player, 0);
        List<ItemEntity> drops = stringEntities(helper, pos);
        if (drops.size() != 1) {
            throw new GameTestAssertException(
                "Expected one String remainder entity, found " + drops.size()
            );
        }
        int firstCount = drops.getFirst().getItem().getCount();
        if (firstCount < 1 || firstCount > 2) {
            throw new GameTestAssertException(
                "Expected one or two dropped String berries, found " + firstCount
            );
        }

        helper.useBlock(pos, player);
        if (stringEntities(helper, pos).stream()
                .mapToInt(entity -> entity.getItem().getCount()).sum() != firstCount) {
            throw new GameTestAssertException("Immature repeat click duplicated the remainder");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void realBlockItemPlacementStartsImmature(GameTestHelper helper) {
        BlockPos anchor = new BlockPos(3, 1, 3);
        BlockPos target = anchor.above();
        BushBlock bush = Gt6Blocks.bushBlock();
        helper.setBlock(anchor, Blocks.DIRT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack item = new ItemStack(bush.asItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        BlockPos absoluteAnchor = helper.absolutePos(anchor);

        var placement = item.useOn(new UseOnContext(
            player,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(
                Vec3.atCenterOf(absoluteAnchor), Direction.UP, absoluteAnchor, false
            )
        ));

        if (!placement.consumesAction()) {
            throw new GameTestAssertException("Registered bush BlockItem did not place");
        }
        helper.assertBlockProperty(target, BushBlock.AGE, 0);
        if (!(helper.getBlockEntity(target) instanceof BushBlockEntity blockEntity)
            || !blockEntity.growthState().equals(BushGrowthState.immature())) {
            throw new GameTestAssertException(
                "Placed bush BlockItem did not create matching immature state"
            );
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void matureDestructionDropsOnlyTheBushBlock(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        BushBlock bush = Gt6Blocks.bushBlock();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(pos, bush.matureState());

        helper.startSequence()
            .thenExecute(() -> helper.getLevel().destroyBlock(
                helper.absolutePos(pos), true, player
            ))
            .thenIdle(1)
            .thenExecute(() -> {
                List<ItemEntity> drops = helper.getEntities(EntityType.ITEM, pos, 1.5);
                int bushCount = 0;
                for (ItemEntity entity : drops) {
                    ItemStack stack = entity.getItem();
                    if (stack.is(Items.STRING)) {
                        throw new GameTestAssertException(
                            "Breaking a mature bush emitted harvest berries"
                        );
                    }
                    if (!stack.is(bush.asItem())) {
                        throw new GameTestAssertException(
                            "Breaking a mature bush emitted an unrelated item: " + stack
                        );
                    }
                    bushCount += stack.getCount();
                }
                if (bushCount != 1) {
                    throw new GameTestAssertException(
                        "Expected exactly one bush block drop, found " + bushCount
                    );
                }
            })
            .thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE, timeoutTicks = 500)
    public void forcedChunkSaveReloadPreservesVisibleAndSubStageState(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos far = helper.absolutePos(new BlockPos(4096, 4, 4096));
        ChunkPos chunk = new ChunkPos(far);
        BushBlock bush = Gt6Blocks.bushBlock();
        level.setChunkForced(chunk.x, chunk.z, true);
        level.setBlock(far.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(far, bush.defaultBlockState().setValue(BushBlock.AGE, 2), 3);
        if (!(level.getBlockEntity(far) instanceof BushBlockEntity blockEntity)) {
            throw new GameTestAssertException("Missing far-chunk bush BlockEntity");
        }
        blockEntity.loadPersistentData(bushTag(2, 173), level.registryAccess());
        blockEntity.setChanged();
        level.getChunkSource().save(true);

        helper.startSequence()
            .thenExecute(() -> level.setChunkForced(chunk.x, chunk.z, false))
            .thenIdle(160)
            .thenExecute(() -> {
                if (level.hasChunkAt(far)) {
                    throw new GameTestAssertException("Far bush chunk did not unload");
                }
                level.setChunkForced(chunk.x, chunk.z, true);
            })
            .thenIdle(20)
            .thenExecute(() -> {
                if (!level.getBlockState(far).is(bush)
                    || level.getBlockState(far).getValue(BushBlock.AGE) != 2
                    || !(level.getBlockEntity(far) instanceof BushBlockEntity reloaded)
                    || !reloaded.growthState().equals(new BushGrowthState(2, 173))) {
                    throw new GameTestAssertException(
                        "Chunk reload changed bush age or sub-stage progress"
                    );
                }
            })
            .thenExecute(() -> level.setChunkForced(chunk.x, chunk.z, false))
            .thenSucceed();
    }

    private static int stringCount(Player player) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.STRING)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void assertStringCount(Player player, int expected) {
        int actual = stringCount(player);
        if (actual != expected) {
            throw new GameTestAssertException(
                "Expected " + expected + " String berries, found " + actual
            );
        }
    }

    private static void assertNoStringEntities(GameTestHelper helper, BlockPos pos) {
        if (!stringEntities(helper, pos).isEmpty()) {
            throw new GameTestAssertException(
                "Expected no duplicate String drop entity near " + pos
            );
        }
    }

    private static List<ItemEntity> stringEntities(GameTestHelper helper, BlockPos pos) {
        return helper.getEntities(EntityType.ITEM, pos, 1.5).stream()
            .filter(entity -> entity.getItem().is(Items.STRING))
            .toList();
    }

    private static CompoundTag bushTag(int stage, int progress) {
        CompoundTag data = new CompoundTag();
        data.putInt("schema", 1);
        data.putInt("stage", stage);
        data.putInt("progress", progress);
        CompoundTag root = new CompoundTag();
        root.put("gt6modern_bush", data);
        return root;
    }
}
