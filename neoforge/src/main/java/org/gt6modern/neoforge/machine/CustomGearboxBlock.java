// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** The thirteen source custom gearboxes, with configuration retained on the box drop. */
public final class CustomGearboxBlock extends CoveredEnergyBlock {
    public static final MapCodec<CustomGearboxBlock> CODEC = simpleCodec(p -> new CustomGearboxBlock(p, null));
    private final MachineCatalogEntry entry;
    public CustomGearboxBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties); this.entry = entry;
    }
    @Override public MachineCatalogEntry entry() { return entry; }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected CoveredEnergyBlockEntity coverHost(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CustomGearboxBlockEntity host ? host : null;
    }
    @Override protected boolean allowsInteraction(Level level, BlockPos pos) {
        return !(coverHost(level, pos) instanceof CustomGearboxBlockEntity host) || !host.hasUnreadableState();
    }
    @Override protected ItemInteractionResult useHostTool(ItemStack stack, Level level, BlockPos pos,
        Player player, InteractionHand hand, BlockHitResult hit) {
        return coverHost(level, pos) instanceof CustomGearboxBlockEntity host
            ? CustomGearboxInteractions.use(host, stack, player, hand, hit)
            : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        var root = context.getItemInHand().getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        if (root.contains("CustomGearbox")) {
            if (!root.contains("CustomGearbox", net.minecraft.nbt.Tag.TAG_COMPOUND)) return null;
            var data = root.getCompound("CustomGearbox");
            if (!data.contains("Version", net.minecraft.nbt.Tag.TAG_INT) || data.getInt("Version") != 1
                || !data.contains("Configuration", net.minecraft.nbt.Tag.TAG_INT)
                || data.getInt("Configuration") < 0 || data.getInt("Configuration") > 255) return null;
        }
        return super.getStateForPlacement(context);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entry == null ? null : new CustomGearboxBlockEntity(pos, state);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
        BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.CUSTOM_GEARBOX.get(),
            CustomGearboxBlockEntity::serverTick);
    }
    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        var drops = super.getDrops(state, builder);
        if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof CustomGearboxBlockEntity host) {
            if (host.hasUnreadableState()) return List.of();
            for (ItemStack drop : drops) if (drop.is(asItem())) host.writeItem(drop);
        }
        return drops;
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && coverHost(level, pos) instanceof CustomGearboxBlockEntity host) host.readItem(stack);
    }
    @Override public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
        boolean willHarvest, net.minecraft.world.level.material.FluidState fluid) {
        return allowsInteraction(level, pos) && super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }
    @Override public boolean canEntityDestroy(BlockState state, net.minecraft.world.level.BlockGetter level,
        BlockPos pos, net.minecraft.world.entity.Entity entity) {
        if (level.getBlockEntity(pos) instanceof CustomGearboxBlockEntity host && host.hasUnreadableState()) return false;
        return super.canEntityDestroy(state, level, pos, entity);
    }
    @Override protected void onExplosionHit(BlockState state, Level level, BlockPos pos,
        net.minecraft.world.level.Explosion explosion, java.util.function.BiConsumer<ItemStack, BlockPos> drops) {
        // Vanilla prepares loot before the removal hook; preserve opaque owners before either step.
        if (allowsInteraction(level, pos)) super.onExplosionHit(state, level, pos, explosion, drops);
    }
    @Override public void onBlockExploded(BlockState state, Level level, BlockPos pos,
        net.minecraft.world.level.Explosion explosion) {
        if (allowsInteraction(level, pos)) super.onBlockExploded(state, level, pos, explosion);
    }
    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context,
        java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        if (entry == null) return;
        var definition = org.gt6modern.core.machine.CustomGearboxDefinition.forEntry(entry).orElseThrow();
        lines.add(net.minecraft.network.chat.Component.translatable("tooltip.gt6modern.custom_gearbox.speed", definition.maximumSpeed()));
        for (String key : new String[]{"wrench", "monkeywrench", "softhammer"})
            lines.add(net.minecraft.network.chat.Component.translatable("tooltip.gt6modern.custom_gearbox." + key));
    }
}
