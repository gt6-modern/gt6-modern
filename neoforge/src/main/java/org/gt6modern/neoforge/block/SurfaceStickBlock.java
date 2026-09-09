// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.SurfaceStickRules;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/** Existing clean-install stick carrier, source MTE32756 (no new payload or BE). */
public final class SurfaceStickBlock extends Block {
    public static final MapCodec<SurfaceStickBlock> CODEC = simpleCodec(SurfaceStickBlock::new);
    public static final BooleanProperty ALONG_Z = BooleanProperty.create("along_z");
    public static final IntegerProperty SHORT_OFFSET = IntegerProperty.create("short_offset", 0, 14);
    public static final IntegerProperty LONG_OFFSET = IntegerProperty.create("long_offset", 0, 2);
    public SurfaceStickBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ALONG_Z, true).setValue(SHORT_OFFSET, 0).setValue(LONG_OFFSET, 0));
    }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ALONG_Z, SHORT_OFFSET, LONG_OFFSET);
    }
    public BlockState stateAt(BlockPos pos) {
        var random = new java.util.Random(pos.getX() ^ pos.getY() ^ pos.getZ());
        boolean z = random.nextInt(1_000_000) < 500_000;
        // Source draws X first, then Z, so the non-Z branch draws the long offset first.
        int x = random.nextInt(z ? 15 : 3), zz = random.nextInt(z ? 3 : 15);
        return defaultBlockState().setValue(ALONG_Z, z).setValue(SHORT_OFFSET, z ? x : zz).setValue(LONG_OFFSET, z ? zz : x);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return stateAt(context.getClickedPos()); }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide && !old.is(this)) level.setBlock(pos, stateAt(pos), Block.UPDATE_CLIENTS);
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int small = state.getValue(SHORT_OFFSET), large = state.getValue(LONG_OFFSET);
        return state.getValue(ALONG_Z) ? Block.box(small, 0, large, small + 2, 2, large + 14)
            : Block.box(large, 0, small, large + 14, 2, small + 2);
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Shapes.empty(); }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return false;
        for (Direction direction : Direction.values()) if (direction != Direction.DOWN && !level.getFluidState(pos.relative(direction)).isEmpty()) return false;
        return true;
    }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos from, boolean moving) {
        if (!level.isClientSide && !canSurvive(state, level, pos) && level.removeBlock(pos, false)) Block.popResource(level, pos, product(level, pos, 1));
    }
    private static ItemStack product(Level level, BlockPos pos, int count) {
        String biome = level.getBiome(pos).unwrapKey().filter(key -> key.location().getNamespace().equals("minecraft"))
            .map(key -> key.location().getPath()).orElse("plains");
        String material = SurfaceStickRules.material(biome, level.random::nextInt);
        return material.isEmpty() ? new ItemStack(Items.STICK, count) : MaterialFormStacks.create(MaterialId.gt6Modern(material), "stick", count);
    }
    @Override protected java.util.List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack tool = builder.getOptionalParameter(LootContextParams.TOOL);
        int fortune = tool == null ? 0 : SurfaceRockDrops.fortuneLevel(tool, builder.getLevel().registryAccess());
        var origin = builder.getParameter(LootContextParams.ORIGIN);
        return java.util.List.of(product(builder.getLevel(), BlockPos.containing(origin), SurfaceStickRules.fortuneCount(fortune, builder.getLevel().random::nextInt)));
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.mayBuild() || !level.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!level.removeBlock(pos, false)) return InteractionResult.FAIL;
        var item = product(level, pos, 1); player.addItem(item); if (!item.isEmpty()) Block.popResource(level, pos, item);
        return InteractionResult.CONSUME;
    }
    @Override public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) { return 300; }
    @Override public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) { return 300; }
}
