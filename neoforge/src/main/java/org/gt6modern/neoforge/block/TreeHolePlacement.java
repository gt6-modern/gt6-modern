// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.worldgen.TreeShapePlanner;
import org.gt6modern.core.worldgen.TreeProductRules;

/** Shared natural/sapling rubber-hole selection; tracks loaded holes without loading chunks. */
public final class TreeHolePlacement {
    private static final Map<Level, Set<BlockPos>> LOADED = new WeakHashMap<>();
    public record Hole(int dy, BlockState state) { }
    static synchronized void register(Level level, BlockPos pos) {
        LOADED.computeIfAbsent(level, ignored -> new HashSet<>()).add(pos.immutable());
    }
    static synchronized void unregister(Level level, BlockPos pos) {
        var positions = LOADED.get(level);
        if (positions != null) positions.remove(pos);
    }
    private static synchronized boolean nearby(Level level, BlockPos pos) {
        var positions = LOADED.get(level);
        if (positions == null) return false;
        for (BlockPos other : positions) {
            if (Math.abs((long) other.getX() - pos.getX()) < 256
                    && Math.abs((long) other.getZ() - pos.getZ()) < 256) return true;
        }
        return false;
    }
    public static Hole choose(Level level, BlockPos base, TreeShapePlanner.TreePlan plan, RandomSource random) {
        int height = plan.placements().stream().filter(cell -> cell.kind() == TreeShapePlanner.Kind.LOG)
            .mapToInt(TreeShapePlanner.Placement::dy).max().orElse(-1) + 1;
        for (int y = 1; height - y > 5; y++) {
            if (random.nextInt(2) == 0 || !nearby(level, base)) {
                Direction[] sides = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
                return new Hole(y, TreeHoleBlock.registered(TreeProductRules.Type.RUBBER)
                    .defaultBlockState().setValue(TreeHoleBlock.FACING, sides[random.nextInt(4)]));
            }
        }
        return null;
    }
    private TreeHolePlacement() { }
}
