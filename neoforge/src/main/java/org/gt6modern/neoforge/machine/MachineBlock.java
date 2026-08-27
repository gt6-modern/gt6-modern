// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.network.ToggleSolarPanelPayload;

/** Catalog-driven world shell for every T127E machine variant. */
public final class MachineBlock extends BaseEntityBlock {
    public static final MapCodec<MachineBlock> CODEC = simpleCodec(MachineBlock::new);
    private final NamespacedId machineId;
    private final MachineCatalogEntry entry;

    /**
     * Properties-only constructor used by {@link #CODEC} (de)serialization. Codec-created
     * instances carry no machine identity ({@code machineId}/{@code entry} are null) and
     * never produce a BlockEntity; real catalog blocks are created through the
     * {@code (Properties, MachineCatalogEntry)} constructor during registration.
     */
    public MachineBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.machineId = null;
        this.entry = null;
        registerDefaultState(
            stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.NORTH)
        );
    }

    public MachineBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties);
        this.machineId = entry.id();
        this.entry = entry;
        registerDefaultState(
            stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.NORTH)
        );
    }

    public NamespacedId machineId() {
        return machineId;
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
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(
            HorizontalDirectionalBlock.FACING,
            context.getHorizontalDirection().getOpposite()
        );
    }

    @Override
    protected void createBlockStateDefinition(
        StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder
    ) {
        builder.add(HorizontalDirectionalBlock.FACING);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entry == null ? null : new MachineBlockEntity(pos, state, machineId);
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult
    ) {
        if (!isElectricSolarPanel()) return InteractionResult.PASS;
        return useSolarPanelWithoutItem(level.isClientSide, pos, PacketDistributor::sendToServer);
    }

    /**
     * Shared client interaction path for the two electric solar panels.  Keeping the packet
     * dispatch decision here makes the side boundary explicit: the client requests a toggle,
     * while the server only returns the matching interaction result and waits for the validated
     * payload handler.
     */
    static InteractionResult useSolarPanelWithoutItem(
        boolean clientSide,
        BlockPos pos,
        Consumer<ToggleSolarPanelPayload> sendToServer
    ) {
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(sendToServer, "sendToServer");
        if (clientSide) sendToServer.accept(new ToggleSolarPanelPayload(pos));
        return InteractionResult.sidedSuccess(clientSide);
    }

    @Override
    protected void neighborChanged(
        BlockState state, Level level, BlockPos pos, Block changedBlock, BlockPos changedPos,
        boolean moving
    ) {
        super.neighborChanged(state, level, pos, changedBlock, changedPos, moving);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
            machine.invalidateSolarSkyCache();
        }
    }

    private boolean isElectricSolarPanel() {
        return entry != null && (entry.legacyId() == 10050 || entry.legacyId() == 10051);
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level,
        BlockState state,
        BlockEntityType<T> type
    ) {
        if (level.isClientSide || entry == null) return null;
        BlockEntityType<?> familyType = Gt6BlockEntities.familyType(entry.family());
        if (familyType == null || familyType != type) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<?>) (
            net.minecraft.world.level.Level tickLevel,
            BlockPos tickPos,
            BlockState tickState,
            BlockEntity tickEntity
        ) -> MachineBlockEntity.serverTick(
            tickLevel, tickPos, tickState, (MachineBlockEntity) tickEntity
        );
    }
}
