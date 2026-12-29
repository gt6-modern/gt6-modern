// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.gt6modern.core.machine.ElectricHeaterActivity;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/**
 * P12-E06 S4: dedicated host block for the packet-to-packet energy converters
 * (legacy {@code TileEntityBase10EnergyConverter} family). FRONT emits the
 * converted family, every other side accepts the input family.
 */
public final class EnergyConverterBlock extends CoveredEnergyBlock {
    public static final MapCodec<EnergyConverterBlock> CODEC = simpleCodec(properties -> new EnergyConverterBlock(properties, null));
    private static final VoxelShape HEATER_DOWN = Block.box(0, 2, 0, 16, 16, 16);
    private static final VoxelShape HEATER_UP = Block.box(0, 0, 0, 16, 14, 16);
    private static final VoxelShape HEATER_NORTH = Block.box(0, 0, 2, 16, 16, 16);
    private static final VoxelShape HEATER_SOUTH = Block.box(0, 0, 0, 16, 16, 14);
    private static final VoxelShape HEATER_WEST = Block.box(2, 0, 0, 16, 16, 16);
    private static final VoxelShape HEATER_EAST = Block.box(0, 0, 0, 14, 16, 16);
    private final MachineCatalogEntry entry;

    public EnergyConverterBlock(BlockBehaviour.Properties properties) {
        this(properties, null);
    }

    public EnergyConverterBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.entry = entry;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.NORTH));
    }

    public MachineCatalogEntry entry() {
        return entry;
    }

    @Override
    protected MapCodec<? extends CoveredEnergyBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.FACING, context.getClickedFace().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entry == null ? null : new EnergyConverterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
        BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.ENERGY_CONVERTER.get(),
            EnergyConverterBlockEntity::serverTick);
    }
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (entry == null || !ElectricHeaterActivity.supports(entry.legacyId(), entry.legacyClass()))
            return super.getCollisionShape(state, level, pos, context);
        // The source leaves a two-pixel contact recess only at the front.
        // Selection and rendering remain full-cube, as in the pinned source.
        return switch (state.getValue(BlockStateProperties.FACING)) {
            case DOWN -> HEATER_DOWN;
            case UP -> HEATER_UP;
            case NORTH -> HEATER_NORTH;
            case SOUTH -> HEATER_SOUTH;
            case WEST -> HEATER_WEST;
            case EAST -> HEATER_EAST;
        };
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
        if (!level.isClientSide && entity instanceof net.minecraft.world.entity.LivingEntity living
            && living.isAlive() && level.getBlockEntity(pos) instanceof EnergyConverterBlockEntity heater) {
            float damage = heater.heaterContactDamage();
            if (damage > 0F && !ToolThermalProtection.protects(living,321))
                living.hurt(level.damageSources().hotFloor(),damage);
        }
        super.entityInside(state,level,pos,entity);
    }

    @Override protected ItemInteractionResult useHostTool(ItemStack stack, Level level, BlockPos pos,
        Player player, InteractionHand hand, BlockHitResult hit) {
        return coverHost(level, pos) instanceof EnergyConverterBlockEntity host
            ? host.useDirectionTool(stack, player, hand, hit) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override protected CoveredEnergyBlockEntity coverHost(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof EnergyConverterBlockEntity host ? host : null;
    }
}
