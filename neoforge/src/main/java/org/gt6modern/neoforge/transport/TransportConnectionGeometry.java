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

/** Shared six-side state and cached 1..16/16 transport collision/selection geometry. */
public final class TransportConnectionGeometry {
    private static final Map<Direction, BooleanProperty> PROPERTIES = properties();
    private static final VoxelShape[][] SHAPES = shapes();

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
        return shape(state, 8);
    }

    public static VoxelShape shape(BlockState state, int diameterPixels) {
        int mask = 0;
        for (Direction direction : Direction.values()) {
            if (state.getValue(property(direction))) {
                mask |= 1 << direction.ordinal();
            }
        }
        return shape(mask, diameterPixels);
    }

    static VoxelShape shape(int mask) {
        return shape(mask, 8);
    }

    static VoxelShape shape(int mask, int diameterPixels) {
        if (diameterPixels < 1 || diameterPixels > 16) {
            throw new IllegalArgumentException("Invalid transport diameter: " + diameterPixels);
        }
        if (mask < 0 || mask >= 64) {
            throw new IllegalArgumentException("Invalid transport connection mask: " + mask);
        }
        return SHAPES[diameterPixels][mask];
    }

    private static Map<Direction, BooleanProperty> properties() {
        Map<Direction, BooleanProperty> properties = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.values()) {
            properties.put(direction, BooleanProperty.create(direction.getName()));
        }
        return Map.copyOf(properties);
    }

    private static VoxelShape[][] shapes() {
        VoxelShape[][] shapes = new VoxelShape[17][64];
        for (int diameter = 1; diameter <= 16; diameter++) {
            double minimum = (16.0 - diameter) / 2.0;
            double maximum = minimum + diameter;
            VoxelShape center = Block.box(
                minimum, minimum, minimum, maximum, maximum, maximum
            );
            Map<Direction, VoxelShape> arms = new EnumMap<>(Direction.class);
            arms.put(Direction.DOWN, Block.box(minimum, 0, minimum, maximum, minimum, maximum));
            arms.put(Direction.UP, Block.box(minimum, maximum, minimum, maximum, 16, maximum));
            arms.put(Direction.NORTH, Block.box(minimum, minimum, 0, maximum, maximum, minimum));
            arms.put(Direction.SOUTH, Block.box(minimum, minimum, maximum, maximum, maximum, 16));
            arms.put(Direction.WEST, Block.box(0, minimum, minimum, minimum, maximum, maximum));
            arms.put(Direction.EAST, Block.box(maximum, minimum, minimum, 16, maximum, maximum));
            for (int mask = 0; mask < 64; mask++) {
                VoxelShape shape = center;
                for (Direction direction : Direction.values()) {
                    if ((mask & (1 << direction.ordinal())) != 0) {
                        shape = Shapes.or(shape, arms.get(direction));
                    }
                }
                shapes[diameter][mask] = shape.optimize();
            }
        }
        return shapes;
    }
}
