// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.Objects;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.gt6modern.core.worldgen.BushGrowthState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Server-owned sub-stage growth counter for the existing bush block. */
public final class BushBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_bush";
    private static final String SCHEMA = "schema";
    private static final String STAGE = "stage";
    private static final String PROGRESS = "progress";
    private static final int SCHEMA_VERSION = 1;
    private static final int LEGACY_TICK_INTERVAL = 128;
    private static final int CLEAN_INSTALL_GROWTH_SPEED = 1;

    private BushGrowthState growth;

    public BushBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.BUSH.get(), pos, blockState);
        growth = stateFromBlock(blockState, 0);
    }

    public BushGrowthState growthState() {
        return growth;
    }

    /** Narrow real-NBT test seam; production chunk IO delegates here. */
    public CompoundTag savePersistentData(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    /** Narrow real-NBT test seam; malformed data remains fail-closed. */
    public void loadPersistentData(CompoundTag tag, HolderLookup.Provider registries) {
        loadAdditional(tag, registries);
    }

    /**
     * Commits one mature-only transition. The BlockEntity is reset before the
     * visible state callback runs, and a rejected callback restores the mature
     * state before reporting zero output.
     */
    public BushGrowthState.HarvestResult harvest(
        BlockState blockState,
        IntSupplier roll,
        Predicate<BlockState> resetVisibleStage
    ) {
        Objects.requireNonNull(resetVisibleStage, "resetVisibleStage");
        reconcileStage(blockState);
        BushGrowthState.HarvestResult result = growth.harvest(roll);
        if (!result.harvested()) {
            return result;
        }

        BushGrowthState beforeReset = growth;
        growth = result.state();
        setChanged();
        boolean committed = false;
        try {
            committed = resetVisibleStage.test(
                blockState.setValue(BushBlock.AGE, result.state().stage())
            );
        } finally {
            if (!committed) {
                growth = beforeReset;
                setChanged();
            }
        }
        if (!committed) {
            return new BushGrowthState.HarvestResult(beforeReset, 0, false);
        }
        return result;
    }

    /** The ground bush samples rain and covered light two blocks above itself. */
    static BlockPos rainAndLightSample(BlockPos pos) {
        return pos.above(2);
    }

    /** Legacy rain is global weather plus precipitation-height reach only. */
    static boolean rainReachesSample(
        boolean globallyRaining, int precipitationHeight, int sampleY
    ) {
        return globallyRaining && precipitationHeight <= sampleY;
    }

    private static boolean legacyRainAt(Level level, BlockPos sample) {
        return rainReachesSample(
            level.isRaining(),
            level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, sample).getY(),
            sample.getY()
        );
    }

    public static void serverTick(
        Level level, BlockPos pos, BlockState blockState, BushBlockEntity bush
    ) {
        if (!tickDue(level.getGameTime()) && level.getGameTime() % 128 != 64) {
            return;
        }
        BlockPos root = pos;
        if (blockState.getValue(BushBlock.ATTACHED)) {
            root = pos.relative(blockState.getValue(BushBlock.FACING));
            if (!level.hasChunkAt(root)) return;
            BlockState parent = level.getBlockState(root);
            if (!parent.is(blockState.getBlock()) || parent.getValue(BushBlock.ATTACHED)) {
                level.destroyBlock(pos, true); return;
            }
            if (parent.getValue(BushBlock.BERRY) != blockState.getValue(BushBlock.BERRY)) {
                blockState = blockState.setValue(BushBlock.BERRY, parent.getValue(BushBlock.BERRY));
                level.setBlock(pos, blockState, Block.UPDATE_CLIENTS);
            }
        }
        if (level.getBlockState(pos.above()).is(Blocks.SNOW)) {
            level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        if (!tickDue(level.getGameTime()) || blockState.getValue(BushBlock.BERRY) == BushBerry.EMPTY) return;
        bush.reconcileStage(blockState);
        if (bush.growth.isMature()) {
            return;
        }

        BlockPos above = pos.above();
        BlockPos rainAndLight = rainAndLightSample(pos);
        if (blockState.getValue(BushBlock.ATTACHED)) {
            var facing = blockState.getValue(BushBlock.FACING);
            rainAndLight = pos.offset(facing.getStepX(), facing == net.minecraft.core.Direction.UP ? 1 : 2, facing.getStepZ());
        }
        BushGrowthState next = nextGrowthState(
            bush.growth,
            growthSpeed(level.getBlockState(root.below())),
            level.canSeeSky(above),
            legacyRainAt(level, rainAndLight),
            level.getMaxLocalRawBrightness(rainAndLight)
        );
        if (next.equals(bush.growth)) {
            return;
        }

        bush.growth = next;
        bush.setChanged();
        if (next.stage() != blockState.getValue(BushBlock.AGE)) {
            level.setBlock(
                pos,
                blockState.setValue(BushBlock.AGE, next.stage()),
                Block.UPDATE_CLIENTS
            );
        }
    }

    static boolean tickDue(long gameTime) {
        return gameTime % LEGACY_TICK_INTERVAL == 0;
    }

    static BushGrowthState nextGrowthState(
        BushGrowthState current,
        int speed,
        boolean exposedToSky,
        boolean raining,
        int lightLevel
    ) {
        return current.advance(BushGrowthState.growthIncrements(
            speed, exposedToSky, raining, lightLevel
        ));
    }

    static int growthSpeed(BlockState soil) {
        return soil.is(Blocks.GRASS_BLOCK)
            || soil.is(Blocks.DIRT)
            || soil.is(Blocks.FARMLAND)
            ? CLEAN_INSTALL_GROWTH_SPEED
            : 0;
    }

    private void reconcileStage(BlockState blockState) {
        BushGrowthState next = stateFromBlock(blockState, growth.progress());
        if (!next.equals(growth)) {
            growth = next;
            setChanged();
        }
    }

    private static BushGrowthState stateFromBlock(BlockState blockState, int progress) {
        int stage = blockState.hasProperty(BushBlock.AGE)
            ? blockState.getValue(BushBlock.AGE)
            : BushGrowthState.MIN_STAGE;
        return new BushGrowthState(stage, progress);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.putInt(SCHEMA, SCHEMA_VERSION);
        data.putInt(STAGE, growth.stage());
        data.putInt(PROGRESS, growth.progress());
        tag.put(DATA, data);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) {
            return;
        }
        CompoundTag data = tag.getCompound(DATA);
        if (!data.contains(SCHEMA, Tag.TAG_INT)
            || !data.contains(STAGE, Tag.TAG_INT)
            || !data.contains(PROGRESS, Tag.TAG_INT)
            || data.getInt(SCHEMA) != SCHEMA_VERSION) {
            return;
        }
        try {
            BushGrowthState next = new BushGrowthState(
                data.getInt(STAGE), data.getInt(PROGRESS)
            );
            growth = next;
        } catch (IllegalArgumentException ignored) {
            // Keep the previous valid state atomically.
        }
    }
}
