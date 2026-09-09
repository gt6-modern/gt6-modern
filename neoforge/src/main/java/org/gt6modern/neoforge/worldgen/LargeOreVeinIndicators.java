// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.worldgen.OreVeinIndicatorPlanner;
import org.gt6modern.core.worldgen.OreVeinPlacement;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Existing 32757-compatible markers placed by the large-vein producer. */
final class LargeOreVeinIndicators {
    private LargeOreVeinIndicators() { }

    static boolean place(WorldGenLevel level, OreVeinPlacement vein, ChunkPos chunk) {
        var plans = OreVeinIndicatorPlanner.plan(vein, chunk.x, chunk.z,
            level.getMinBuildHeight(), level.getMaxBuildHeight(), new OreVeinIndicatorPlanner.Surface() {
                public OreVeinIndicatorPlanner.Contact contact(int x, int y, int z) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (!state.getFluidState().isEmpty()) return OreVeinIndicatorPlanner.Contact.LIQUID;
                    if (!state.isSolidRender(level, pos)) return OreVeinIndicatorPlanner.Contact.TRANSPARENT;
                    return eligibleGround(state) ? OreVeinIndicatorPlanner.Contact.GROUND
                        : OreVeinIndicatorPlanner.Contact.BLOCKED;
                }
                public boolean replaceable(int x, int y, int z) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    return level.ensureCanWrite(pos) && state.getFluidState().isEmpty()
                        && (state.isAir() || state.canBeReplaced());
                }
            });
        boolean placed = false;
        for (var plan : plans) {
            BlockPos target = new BlockPos(plan.x(), plan.y(), plan.z());
            BlockState previous = level.getBlockState(target);
            if (!level.ensureCanWrite(target) || !previous.getFluidState().isEmpty()
                || !(previous.isAir() || previous.canBeReplaced())) continue;
            BlockState marker = plan.material().isPresent()
                ? Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get().defaultBlockState()
                : Gt6Blocks.SURFACE_ROCK.get().defaultBlockState();
            if (!marker.canSurvive(level, target)) continue;
            if (plan.material().isEmpty()) {
                placed |= level.setBlock(target, marker, Block.UPDATE_CLIENTS);
            } else {
                placed |= StoneLayerIndicatorRockPlacement.placeInitialized(
                    new StoneLayerIndicatorRockPlacement.WorldAccess() {
                        public BlockState blockState() { return level.getBlockState(target); }
                        public boolean setBlock(BlockState state) {
                            return level.setBlock(target, state, Block.UPDATE_CLIENTS);
                        }
                        public StoneLayerIndicatorRockBlockEntity blockEntity() {
                            return level.getBlockEntity(target) instanceof StoneLayerIndicatorRockBlockEntity rock
                                ? rock : null;
                        }
                    }, marker, plan.material().orElseThrow());
            }
        }
        return placed;
    }

    static boolean eligibleGround(BlockState state) {
        // Modern identities for legacy grass/ground/sand/rock. Exact natural
        // rock-host tags avoid treating metal blocks as legacy Material.rock.
        var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL)
            || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.TERRACOTTA)
            || state.is(BlockTags.STONE_ORE_REPLACEABLES)
            || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)
            || state.is(BlockTags.STONE_BRICKS)
            || state.is(BlockTags.COAL_ORES) || state.is(BlockTags.COPPER_ORES)
            || state.is(BlockTags.IRON_ORES) || state.is(BlockTags.GOLD_ORES)
            || state.is(BlockTags.LAPIS_ORES) || state.is(BlockTags.REDSTONE_ORES)
            || state.is(BlockTags.DIAMOND_ORES) || state.is(BlockTags.EMERALD_ORES)
            // Keep the fixed-source natural-rock identities independent of
            // optional/data-pack tag membership, as with stone and cobble below.
            || state.is(Blocks.COAL_ORE) || state.is(Blocks.DEEPSLATE_COAL_ORE)
            || state.is(Blocks.COPPER_ORE) || state.is(Blocks.DEEPSLATE_COPPER_ORE)
            || state.is(Blocks.IRON_ORE) || state.is(Blocks.DEEPSLATE_IRON_ORE)
            || state.is(Blocks.GOLD_ORE) || state.is(Blocks.DEEPSLATE_GOLD_ORE)
            || state.is(Blocks.LAPIS_ORE) || state.is(Blocks.DEEPSLATE_LAPIS_ORE)
            || state.is(Blocks.REDSTONE_ORE) || state.is(Blocks.DEEPSLATE_REDSTONE_ORE)
            || state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE)
            || state.is(Blocks.EMERALD_ORE) || state.is(Blocks.DEEPSLATE_EMERALD_ORE)
            || Gt6Blocks.oreBlocks().containsKey(id) || Gt6Blocks.stoneLayerBlocks().containsKey(id)
            || state.is(Blocks.STONE) || state.is(Blocks.DEEPSLATE)
            || state.is(Blocks.COBBLESTONE) || state.is(Blocks.MOSSY_COBBLESTONE)
            || state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN)
            || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE)
            || state.is(Blocks.BEDROCK) || state.is(Blocks.CALCITE)
            || state.is(Blocks.DRIPSTONE_BLOCK) || state.is(Blocks.BASALT)
            || state.is(Blocks.SMOOTH_BASALT) || state.is(Blocks.POLISHED_BASALT)
            || state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.BUDDING_AMETHYST);
    }
}
