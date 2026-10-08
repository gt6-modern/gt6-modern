// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.gt6modern.core.fluid.FluidId;

/** Indestructible full-cube platform shell for generated spring sources. */
public final class FluidSpringBlock extends BaseEntityBlock {
    public static final MapCodec<FluidSpringBlock> CODEC = simpleCodec(FluidSpringBlock::new);
    public static final EnumProperty<Visual> VISUAL = EnumProperty.create("fluid", Visual.class);

    public FluidSpringBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(VISUAL, Visual.UNINITIALIZED));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected void createBlockStateDefinition(
        StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder
    ) {
        super.createBlockStateDefinition(builder);
        builder.add(VISUAL);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidSpringBlockEntity(pos, state);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        net.minecraft.world.level.Level level, BlockState state, BlockEntityType<T> type
    ) {
        return !serverAuthority(level.isClientSide) ? null : createTickerHelper(type,
            org.gt6modern.neoforge.registration.Gt6BlockEntities.FLUID_SPRING.get(),
            FluidSpringBlockEntity::serverTick);
    }
    static boolean serverAuthority(boolean clientSide) { return !clientSide; }

    /**
     * Render-only derived blockstate variant. It mirrors the canonical
     * {@code FluidSpringBlockEntity#state()} identity and is never persisted;
     * the serialized names match the blockstate/model variant names.
     */
    public enum Visual implements StringRepresentable {
        UNINITIALIZED("uninitialized"),
        LIQUID_EXTRA_HEAVY_OIL("liquid_extra_heavy_oil"),
        LIQUID_HEAVY_OIL("liquid_heavy_oil"),
        LIQUID_MEDIUM_OIL("liquid_medium_oil"),
        LIQUID_LIGHT_OIL("liquid_light_oil"),
        GAS_NATURAL_GAS("gas_natural_gas"),
        WATERGEOTHERMAL("watergeothermal"),
        LAVA("lava");

        private final String serialized;

        Visual(String serialized) { this.serialized = serialized; }

        @Override public String getSerializedName() { return serialized; }

        /** Exact-namespace mapping; unsupported fluids are rejected loudly. */
        static Visual forFluid(FluidId id) {
            return switch (id.toString()) {
                case "gt6modern:liquid_extra_heavy_oil" -> LIQUID_EXTRA_HEAVY_OIL;
                case "gt6modern:liquid_heavy_oil" -> LIQUID_HEAVY_OIL;
                case "gt6modern:liquid_medium_oil" -> LIQUID_MEDIUM_OIL;
                case "gt6modern:liquid_light_oil" -> LIQUID_LIGHT_OIL;
                case "gt6modern:gas_natural_gas" -> GAS_NATURAL_GAS;
                case "gt6modern:watergeothermal" -> WATERGEOTHERMAL;
                case "minecraft:lava" -> LAVA;
                default -> throw new IllegalArgumentException("Unsupported spring fluid: " + id);
            };
        }

        static Visual of(String serialized) {
            String key = serialized.toLowerCase(Locale.ROOT);
            for (Visual visual : values()) {
                if (visual.serialized.equals(key)) return visual;
            }
            return UNINITIALIZED;
        }
    }
}
