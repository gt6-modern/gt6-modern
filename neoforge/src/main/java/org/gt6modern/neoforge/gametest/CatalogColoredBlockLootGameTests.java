// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.Map;

import org.gt6modern.neoforge.block.CatalogColoredBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * PR205 review follow-up regression: CatalogColoredBlock.getDrops must not bypass
 * its generated self-drop loot table. StarterSelfDropLootProvider emits, for every
 * catalog standalone block (see Gt6Blocks.selfDroppingBlockIds), a single-pool table
 * (rolls 1, entry = the block item) guarded by minecraft:survives_explosion. So an
 * ordinary harvest must still keep the placed color, while an explosion that fails
 * that condition must drop nothing instead of unconditionally re-emitting the block.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class CatalogColoredBlockLootGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE)
    public void coloredLootKeepsColorOnHarvestAndRespectsExplosionCondition(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos anchor = helper.absolutePos(new BlockPos(3, 1, 3));
        helper.getLevel().setBlockAndUpdate(anchor, Blocks.STONE.defaultBlockState());
        // "concrete" is a CatalogColoredBlock whose generated table is gt6modern:concrete
        // (data/gt6modern/loot_table/blocks/concrete.json) with survives_explosion.
        Block block = Gt6Blocks.catalogStandaloneBlocks()
            .get(ResourceLocation.fromNamespaceAndPath("gt6modern", "concrete")).get();
        for (int color : CatalogColoredBlock.COLOR.getPossibleValues()) {
            BlockItemStateProperties expected =
                new BlockItemStateProperties(Map.of("color", Integer.toString(color)));
            ItemStack stack = new ItemStack(block);
            stack.set(DataComponents.BLOCK_STATE, expected);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            BlockPos target = anchor.above();
            helper.getLevel().setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            var result = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false)));
            helper.assertTrue(result.consumesAction(), "Color block must place through its real BlockItem");
            BlockState placed = helper.getLevel().getBlockState(target);
            helper.assertTrue(placed.is(block) && placed.getValue(CatalogColoredBlock.COLOR) == color,
                "Placed color lost: " + color);

            List<ItemStack> ordinary = drops(helper.getLevel(), target, placed, player, null);
            helper.assertTrue(ordinary.size() == 1 && ordinary.getFirst().getCount() == 1
                && ordinary.getFirst().is(block.asItem())
                && expected.equals(ordinary.getFirst().get(DataComponents.BLOCK_STATE)),
                "Ordinary harvest must keep the placed color: " + color);

            // The generated table gt6modern:concrete resolves its rolls through the dedicated
            // level random sequence gt6modern:blocks/concrete (its "random_sequence" field).
            // Pin that one sequence to a fixed seed immediately before the explosion query so
            // the survives_explosion endpoint is deterministic run-to-run and does not mutate
            // the general level RNG. At EXPLOSION_RADIUS = +inf, ExplosionCondition computes
            // 1/radius == 0, so the outcome is decided solely by this seeded roll; this pins the
            // endpoint rather than claiming +inf by itself proves a drop impossible.
            helper.getLevel().getRandomSequence(
                ResourceLocation.fromNamespaceAndPath("gt6modern", "blocks/concrete")).setSeed(42L);
            List<ItemStack> explosion = drops(helper.getLevel(), target, placed, player, Float.POSITIVE_INFINITY);
            helper.assertTrue(explosion.isEmpty(),
                "Explosion must respect minecraft:survives_explosion: " + color);
        }
        helper.succeed();
    }

    /** Mirrors Block.getDrops(...), injecting the optional explosion-radius loot parameter. */
    private static List<ItemStack> drops(ServerLevel level, BlockPos pos, BlockState state, Player player, Float radius) {
        LootParams.Builder builder = new LootParams.Builder(level)
            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
            .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
            .withOptionalParameter(LootContextParams.THIS_ENTITY, player)
            .withOptionalParameter(LootContextParams.BLOCK_ENTITY, null)
            .withOptionalParameter(LootContextParams.EXPLOSION_RADIUS, radius);
        return state.getDrops(builder);
    }
}
