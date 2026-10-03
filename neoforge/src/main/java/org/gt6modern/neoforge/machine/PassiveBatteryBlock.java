// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * P12-E06 S5: dedicated host block for the legacy single-block passive battery
 * catalog identities (BatteryEU/AdvEU/LU rows and the Power Cells). The block
 * carries FACING like the other dedicated machine hosts: it marks the modern
 * push-dispatch face, while reception itself stays side-agnostic as in legacy.
 */
public final class PassiveBatteryBlock extends BaseEntityBlock {
    public static final MapCodec<PassiveBatteryBlock> CODEC = simpleCodec(properties -> new PassiveBatteryBlock(properties, null));
    private final MachineCatalogEntry entry;

    public PassiveBatteryBlock(BlockBehaviour.Properties properties) {
        this(properties, null);
    }

    public PassiveBatteryBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.entry = entry;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.NORTH));
    }

    public MachineCatalogEntry entry() {
        return entry;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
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
        return entry == null ? null : new PassiveBatteryBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
        BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.PASSIVE_BATTERY.get(),
            PassiveBatteryBlockEntity::serverTick);
    }

    /**
     * Applies the carried BATTERY_ENERGY charge to the fresh cell only when the
     * placed stack actually carries the component; otherwise the BE default
     * (filledOnPlace cells start full) is preserved. The carrier capacity is
     * never trusted: the BE clamps against its catalog capacity.
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        var charge = stack.get(Gt6DataComponents.BATTERY_ENERGY.get());
        if (charge != null && level.getBlockEntity(pos) instanceof PassiveBatteryBlockEntity battery) {
            battery.applyPlacedCharge(charge.stored());
        }
    }

    /**
     * Deposit form: a passive cell is a portable charged battery. Decorate the
     * real super loot output so block-specific loot rules are preserved; only
     * our own blockitem drops are stamped with the BE's exact stored charge
     * over the cell's real catalog capacity.
     */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = super.getDrops(state, builder);
        BlockEntity blockEntity = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (blockEntity instanceof PassiveBatteryBlockEntity battery) {
            for (ItemStack stack : drops) {
                if (stack.is(this.asItem())) {
                    stack.set(Gt6DataComponents.BATTERY_ENERGY.get(),
                        new BatteryItemEnergy(
                            Math.min(battery.energyStored(), battery.capacity()),
                            battery.capacity()));
                }
            }
        }
        return drops;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = new ItemStack(this);
        if (level.getBlockEntity(pos) instanceof PassiveBatteryBlockEntity battery) {
            stack.set(Gt6DataComponents.BATTERY_ENERGY.get(),
                new BatteryItemEnergy(
                    Math.min(battery.energyStored(), battery.capacity()),
                    battery.capacity()));
        }
        return stack;
    }
}
