// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Shared six-side state and cached 8/16 transport collision/selection geometry. */
public final class TransportConnectionGeometry {
    private static final Map<Direction, BooleanProperty> PROPERTIES = properties();
    private static final VoxelShape[] SHAPES = shapes();

    private TransportConnectionGeometry() {
    }

    public static void addProperties(StateDefinition.Builder<Block, BlockState> builder) {
        for (Direction direction : Direction.values()) {
            builder.add(property(direction));
        }
    }

    public static BlockState withoutConnections(BlockState state) {
        for (Direction direction : Direction.values()) {
            state = state.setValue(property(direction), false);
        }
        return state;
    }

    public static BlockState withConnection(
        BlockState state,
        Direction direction,
        boolean connected
    ) {
        return state.setValue(property(direction), connected);
    }

    public static BooleanProperty property(Direction direction) {
        return PROPERTIES.get(direction);
    }

    public static VoxelShape shape(BlockState state) {
        int mask = 0;
        for (Direction direction : Direction.values()) {
            if (state.getValue(property(direction))) {
                mask |= 1 << direction.ordinal();
            }
        }
        return SHAPES[mask];
    }

    static VoxelShape shape(int mask) {
        if (mask < 0 || mask >= SHAPES.length) {
            throw new IllegalArgumentException("Invalid transport connection mask: " + mask);
        }
        return SHAPES[mask];
    }

    private static Map<Direction, BooleanProperty> properties() {
        Map<Direction, BooleanProperty> properties = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.values()) {
            properties.put(direction, BooleanProperty.create(direction.getName()));
        }
        return Map.copyOf(properties);
    }

    private static VoxelShape[] shapes() {
        VoxelShape center = Block.box(4, 4, 4, 12, 12, 12);
        Map<Direction, VoxelShape> arms = new EnumMap<>(Direction.class);
        arms.put(Direction.DOWN, Block.box(4, 0, 4, 12, 4, 12));
        arms.put(Direction.UP, Block.box(4, 12, 4, 12, 16, 12));
        arms.put(Direction.NORTH, Block.box(4, 4, 0, 12, 12, 4));
        arms.put(Direction.SOUTH, Block.box(4, 4, 12, 12, 12, 16));
        arms.put(Direction.WEST, Block.box(0, 4, 4, 4, 12, 12));
        arms.put(Direction.EAST, Block.box(12, 4, 4, 16, 12, 12));
        VoxelShape[] shapes = new VoxelShape[64];
        for (int mask = 0; mask < shapes.length; mask++) {
            VoxelShape shape = center;
            for (Direction direction : Direction.values()) {
                if ((mask & (1 << direction.ordinal())) != 0) {
                    shape = Shapes.or(shape, arms.get(direction));
                }
            }
            shapes[mask] = shape.optimize();
        }
        return shapes;
    }
}
