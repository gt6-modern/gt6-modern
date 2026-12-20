// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.block.DungeonSafeBlockEntity;
import org.gt6modern.neoforge.item.DungeonKeyItem;
import org.gt6modern.neoforge.item.DungeonKeyItems;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** GAP-9/11 acceptance: the key-locked safe lock semantics and key ids. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class DungeonGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = EMPTY_TEMPLATE)
    public void safeStoresAndRestoresItsKeyIdThroughNbt(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Gt6Blocks.DUNGEON_SAFE.get().defaultBlockState());
        BlockEntity placed = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        helper.assertTrue(placed instanceof DungeonSafeBlockEntity,
            "the dungeon safe block must create a DungeonSafeBlockEntity, got: "
                + (placed == null ? "null" : placed.getClass().getName()));
        DungeonSafeBlockEntity safe = (DungeonSafeBlockEntity) placed;
        helper.assertTrue(safe.getType() == Gt6BlockEntities.DUNGEON_SAFE.get(),
            "the safe block entity must report the dungeon_safe type");
        safe.setKeyId(987654321L);

        CompoundTag tag = safe.saveWithFullMetadata(helper.getLevel().registryAccess());
        DungeonSafeBlockEntity loaded = new DungeonSafeBlockEntity(
            pos, Gt6Blocks.DUNGEON_SAFE.get().defaultBlockState());
        loaded.loadWithComponents(tag, helper.getLevel().registryAccess());

        helper.assertTrue(loaded.getKeyId() == 987654321L,
            "the gt.key binding must survive the NBT round trip");
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void safeBindsTheFirstKeyAndThenOnlyAnswersItsOwnId(GameTestHelper helper) {
        DungeonSafeBlockEntity safe = new DungeonSafeBlockEntity(
            new BlockPos(0, 0, 0), Gt6Blocks.DUNGEON_SAFE.get().defaultBlockState());
        helper.assertTrue(!safe.isLocked(), "a fresh safe must be blank");

        helper.assertTrue(safe.useKey(null, 42L), "the first key must bind");
        helper.assertTrue(safe.getKeyId() == 42L && safe.isLocked(),
            "the binding must persist on the safe");
        helper.assertTrue(safe.useKey(null, 42L), "the matching key must open");
        helper.assertTrue(!safe.useKey(null, 43L), "a foreign key must be refused");
        helper.assertTrue(!safe.useKey(null, 0L), "a blank id must never bind");
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void keyItemCarriesItsBindingThroughTheCustomData(GameTestHelper helper) {
        ItemStack key = DungeonKeyItem.createStack(DungeonKeyItems.BRASS_KEY.get(),
            42L, "Key #1");
        helper.assertTrue(DungeonKeyItem.getKeyId(key) == 42L,
            "the minted key must carry gt.key = 42");
        helper.assertTrue(key.getCount() == 1, "the key stack must be one item");

        DungeonKeyItem.setKeyId(key, 43L);
        helper.assertTrue(DungeonKeyItem.getKeyId(key) == 43L,
            "rebinding must overwrite gt.key");

        helper.assertTrue(DungeonKeyItem.getKeyId(new ItemStack(DungeonKeyItems.TIN_KEY.get())) == 0L,
            "a fresh key must be blank");
        helper.succeed();
    }

    /**
     * #483 review: two adjacent safes must not become LEFT/RIGHT halves, or opening the blank
     * side would expose the locked side's inventory through the combined chest menu.
     */
    @GameTest(template = EMPTY_TEMPLATE)
    public void adjacentSafesNeverPairOnPlacement(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos first = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos second = first.east();
        level.setBlockAndUpdate(first.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(second.below(), Blocks.STONE.defaultBlockState());
        player.setPos(first.getCenter().add(0, 0, 2));
        player.setYRot(0); // facing SOUTH, so both placements face NORTH and sit east-west
        player.setXRot(0);
        ItemStack stack = new ItemStack(Gt6Blocks.DUNGEON_SAFE.get());
        BlockItem item = (BlockItem) stack.getItem();
        helper.assertTrue(item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
            stack.copy(), hitOnTop(first))).consumesAction(), "first safe did not place");
        helper.assertTrue(item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
            stack.copy(), hitOnTop(second))).consumesAction(), "second safe did not place");
        for (BlockPos pos : List.of(first, second)) {
            var state = level.getBlockState(pos);
            helper.assertTrue(state.is(Gt6Blocks.DUNGEON_SAFE.get()), "safe missing at " + pos);
            helper.assertTrue(state.getValue(ChestBlock.TYPE) == ChestType.SINGLE,
                "adjacent safes must stay SINGLE, got " + state.getValue(ChestBlock.TYPE) + " at " + pos);
            helper.assertTrue(state.getRenderShape() == RenderShape.MODEL,
                "the safe must draw its own block model at " + pos);
        }
        helper.succeed();
    }

    /**
     * #483 review: a stale LEFT/RIGHT state left in a save must normalise to SINGLE once a
     * neighbour changes, so hoppers/comparators reading the state cannot combine two safes.
     */
    @GameTest(template = EMPTY_TEMPLATE)
    public void stalePairedStateNormalisesToSingleOnNeighbourChange(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(pos, Gt6Blocks.DUNGEON_SAFE.get().defaultBlockState()
            .setValue(ChestBlock.FACING, Direction.NORTH)
            .setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.assertTrue(level.getBlockState(pos).getValue(ChestBlock.TYPE) == ChestType.LEFT,
            "fixture must start as a stale LEFT half");
        level.setBlockAndUpdate(pos.south(), Blocks.STONE.defaultBlockState());
        helper.assertTrue(level.getBlockState(pos).getValue(ChestBlock.TYPE) == ChestType.SINGLE,
            "a neighbour change must normalise a stale paired state back to SINGLE, got "
                + level.getBlockState(pos).getValue(ChestBlock.TYPE));
        helper.succeed();
    }

    private static BlockHitResult hitOnTop(BlockPos target) {
        return new BlockHitResult(target.below().getCenter().add(0, 0.5, 0), Direction.UP,
            target.below(), false);
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void everyKeysCheapMaterialHasARegisteredKeyItem(GameTestHelper helper) {
        helper.assertTrue(org.gt6modern.core.worldgen.dungeon.DungeonKeyPlan.KEY_MATERIALS.size() == 5,
            "KEYS_CHEAP must carry five materials");
        for (String material : org.gt6modern.core.worldgen.dungeon.DungeonKeyPlan.KEY_MATERIALS) {
            helper.assertTrue(DungeonKeyItems.ALL.get(material) != null,
                "material " + material + " must have a registered key item");
        }
        helper.succeed();
    }
}
