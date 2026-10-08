// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.worldgen.FluidSpringDefinition;
import org.gt6modern.core.worldgen.FluidSpringState;
import org.gt6modern.core.worldgen.NetherLavaSprings;
import org.gt6modern.core.worldgen.OverworldFluidSprings;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Server-authoritative source production; deliberately exposes no FluidHandler. */
public final class FluidSpringBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_fluid_spring";
    private static final String SCHEMA = "schema";
    private static final String ID = "spring_id";
    private static final String FLUID = "fluid_id";
    private static final String PAYLOAD = "payload_mb";
    private static final String ACTIVE = "active";
    private FluidSpringState state;

    public FluidSpringBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.FLUID_SPRING.get(), pos, blockState);
    }
    public boolean initialized() { return state != null; }
    public void initialize(FluidSpringDefinition definition) {
        // Validation precedes any state mutation so an unsupported fluid can
        // never replace an existing canonical identity.
        FluidSpringBlock.Visual.forFluid(definition.springFluid());
        state = new FluidSpringState(definition);
        setChanged();
        if (level != null && !level.isClientSide) reconcileVisual();
    }
    public FluidSpringState state() { return state; }

    /** Narrow real-NBT test seam; production chunk IO delegates to the same methods. */
    public CompoundTag savePersistentData(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    /** Narrow real-NBT test seam; malformed data remains fail-closed. */
    public void loadPersistentData(CompoundTag tag, HolderLookup.Provider registries) {
        loadAdditional(tag, registries);
    }

    @Override public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) reconcileVisual();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState blockState,
                                  FluidSpringBlockEntity spring) {
        serverTick(level, pos, blockState, spring,
            () -> level.random.nextInt(Math.toIntExact(spring.state.definition().springFluidAmountMb())));
    }

    /** Production-used tick seam; normal ticker supplies the level RNG. */
    public static void serverTick(Level level, BlockPos pos, BlockState blockState,
                                  FluidSpringBlockEntity spring, java.util.function.IntSupplier roll) {
        spring.reconcileVisual();
        if (spring.state == null) return;
        BlockPos above = pos.above();
        boolean wasActive = spring.state.active();
        boolean produce = spring.state.tick(level.getGameTime(),
            level.getFluidState(above).isEmpty() == false,
            roll);
        if (!wasActive && spring.state.active()) {
            spring.setChanged();
            level.sendBlockUpdated(pos, blockState, blockState, Block.UPDATE_CLIENTS);
        }
        if (produce) spring.produce(level, pos, spring.state.definition());
    }

    /**
     * Server-only world mutation of the render-only derived blockstate. The
     * canonical identity stays {@link #state}; the same BlockEntity instance
     * is preserved. The visual has no duplicate BE NBT field; blockstate
     * cache reconstructed from saved identity.
     */
    public void reconcileVisual() {
        if (level == null || level.isClientSide) return;
        BlockState current = level.getBlockState(worldPosition);
        if (!(current.getBlock() instanceof FluidSpringBlock)) return;
        if (level.getBlockEntity(worldPosition) != this) return;
        FluidSpringBlock.Visual expected = state == null
            ? FluidSpringBlock.Visual.UNINITIALIZED
            : FluidSpringBlock.Visual.forFluid(state.definition().springFluid());
        if (current.getValue(FluidSpringBlock.VISUAL) == expected) return;
        level.setBlock(worldPosition, current.setValue(FluidSpringBlock.VISUAL, expected),
            Block.UPDATE_CLIENTS);
    }

    private boolean produce(Level level, BlockPos pos, FluidSpringDefinition definition) {
        Block source = sourceBlock(definition);
        if (source == null) return false;
        BlockPos above = pos.above();
        BlockPos target = productionTarget(above, source, level::getBlockState);
        return target != null && level.setBlock(target, source.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /**
     * Production-used target decision for the legacy source-style branch.
     * The caller performs the sole world mutation, so a rejected target is
     * side-effect free.  The horizontal order is the legacy CS order
     * NORTH, SOUTH, WEST, EAST.
     */
    static BlockPos productionTarget(
        BlockPos above, Block source, Function<BlockPos, BlockState> states
    ) {
        BlockState current = states.apply(above);
        if (current.is(source)) {
            FluidState fluid = current.getFluidState();
            if (!fluid.isSource()) return above;
            for (Direction side : List.of(
                    Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST)) {
                BlockPos neighbor = above.relative(side);
                BlockState candidate = states.apply(neighbor);
                if ((candidate.is(source) && !candidate.getFluidState().isSource()) || candidate.isAir()) {
                    return neighbor;
                }
            }
            return null;
        }
        return !current.getFluidState().isEmpty() || current.isAir() ? above : null;
    }

    static Block sourceBlock(FluidSpringDefinition definition) {
        FluidId id = definition.springFluid();
        if ("minecraft".equals(id.value().namespace()) && "lava".equals(id.value().path())) {
            return Blocks.LAVA;
        }
        // The current catalog's six GT-owned sources are their registered
        // LiquidBlocks. Do not use Fluid#createLegacyBlock: these fluid
        // properties deliberately have no block supplier and that API returns AIR.
        return Gt6Blocks.fluidBodyBlock(definition.bodyBlock());
    }
    private static List<FluidSpringDefinition> catalog() {
        List<FluidSpringDefinition> entries = new ArrayList<>(OverworldFluidSprings.springs());
        entries.add(NetherLavaSprings.LAVA);
        return entries;
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (state == null) return;
        FluidSpringState.Snapshot s = state.snapshot(); CompoundTag data = new CompoundTag();
        data.putInt(SCHEMA, s.schemaVersion()); data.putString(ID, s.springId());
        data.putString(FLUID, s.fluidId().toString()); data.putLong(PAYLOAD, s.payloadMb());
        data.putBoolean(ACTIVE, s.active()); tag.put(DATA, data);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound(DATA);
        if (!data.contains(SCHEMA, Tag.TAG_INT) || !data.contains(ID, Tag.TAG_STRING)
                || !data.contains(FLUID, Tag.TAG_STRING) || !data.contains(PAYLOAD, Tag.TAG_LONG)
                || !data.contains(ACTIVE, Tag.TAG_BYTE)) return;
        try {
            FluidSpringDefinition definition = catalog().stream().filter(d -> d.springId().equals(data.getString(ID)))
                .findFirst().orElseThrow();
            // A placed source has one immutable catalog identity.  A newly
            // reconstructed BE may adopt its saved identity, but a tag may
            // never retarget an already initialized source.
            if (state != null && !state.definition().springId().equals(definition.springId())) return;
            FluidSpringState next = new FluidSpringState(definition);
            String[] fluid = data.getString(FLUID).split(":", 2);
            if (fluid.length != 2) throw new IllegalArgumentException();
            next.load(new FluidSpringState.Snapshot(data.getInt(SCHEMA), data.getString(ID),
                new FluidId(fluid[0], fluid[1]), data.getLong(PAYLOAD), data.getBoolean(ACTIVE)), catalog());
            state = next;
            reconcileVisual();
        } catch (IllegalArgumentException | java.util.NoSuchElementException ignored) { }
    }
}
