// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The three legacy {@code BlocksGT.Grass} indicator metas: 4 yellow, 5 brown, 0 green. */
public final class FluidSpringIndicatorGrassBlock extends Block {
    public static final EnumProperty<Kind> KIND = EnumProperty.create("kind", Kind.class);
    public FluidSpringIndicatorGrassBlock(BlockBehaviour.Properties properties) {
        super(properties); registerDefaultState(stateDefinition.any().setValue(KIND, Kind.GREEN));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(KIND); }
    public enum Kind implements StringRepresentable {
        GREEN("green"), YELLOW("yellow"), BROWN("brown");
        private final String name;
        Kind(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
        public static Kind fromIndicatorType(int type) {
            return switch (type) { case 1 -> YELLOW; case 2 -> BROWN; case 3 -> GREEN; default -> throw new IllegalArgumentException("Invalid indicator type: " + type); };
        }
    }
}
