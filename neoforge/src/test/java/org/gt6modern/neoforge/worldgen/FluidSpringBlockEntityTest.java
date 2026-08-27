// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.core.worldgen.FluidSpringDefinition;
import org.gt6modern.core.worldgen.NetherLavaSprings;
import org.gt6modern.core.worldgen.OverworldFluidSprings;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class FluidSpringBlockEntityTest {
    @Test void everyCurrentDefinitionResolvesItsRegisteredSourceBlock() {
        List<FluidSpringDefinition> definitions = new ArrayList<>(OverworldFluidSprings.springs());
        definitions.add(NetherLavaSprings.LAVA);
        assertEquals(8, definitions.size());
        for (FluidSpringDefinition definition : definitions) {
            var actual = FluidSpringBlockEntity.sourceBlock(definition);
            var expected = "minecraft".equals(definition.bodyBlock().namespace())
                ? Blocks.LAVA : Gt6Blocks.fluidBodyBlock(definition.bodyBlock());
            assertSame(expected, actual, definition.springId());
            assertNotSame(Blocks.AIR, actual, definition.springId());
        }
    }

    @Test void generatedSourceHasNoItemAndBedrockStrength() {
        var block = Gt6Blocks.FLUID_SPRING.get();
        assertSame(net.minecraft.world.item.Items.AIR, block.asItem());
        assertEquals(-1.0F, block.defaultDestroyTime());
        assertTrue(block.getExplosionResistance() >= 3_600_000.0F);
    }

    @Test void productionMatrixAndFirstLegalDirectionAreLiteral() {
        BlockPos above = new BlockPos(0, 1, 0);
        var states = new HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
        states.put(above, Blocks.AIR.defaultBlockState());
        assertEquals(above, FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));
        states.put(above, Blocks.STONE.defaultBlockState());
        assertNull(FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));
        states.put(above, Blocks.WATER.defaultBlockState());
        assertEquals(above, FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));
        states.put(above, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
        assertEquals(above, FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));

        states.put(above, Blocks.LAVA.defaultBlockState());
        for (var side : List.of(net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH,
                net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.EAST)) {
            states.put(above.relative(side), Blocks.STONE.defaultBlockState());
        }
        assertNull(FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));
        states.put(above.relative(net.minecraft.core.Direction.EAST), Blocks.AIR.defaultBlockState());
        states.put(above.relative(net.minecraft.core.Direction.WEST), Blocks.AIR.defaultBlockState());
        assertEquals(above.relative(net.minecraft.core.Direction.WEST),
            FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));
        states.put(above.relative(net.minecraft.core.Direction.NORTH),
            Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
        assertEquals(above.relative(net.minecraft.core.Direction.NORTH),
            FluidSpringBlockEntity.productionTarget(above, Blocks.LAVA, states::get));
    }

    @Test void blockEntityHasOnlyTheSpringBlockAndResourcesHaveNoItemModel() throws Exception {
        assertEquals(Set.of(Gt6Blocks.FLUID_SPRING.get()),
            org.gt6modern.neoforge.registration.Gt6BlockEntities.FLUID_SPRING.get().getValidBlocks());
        try (var blockstate = getClass().getClassLoader().getResourceAsStream(
                "assets/gt6modern/blockstates/fluid_spring.json")) {
            assertNotNull(blockstate);
            assertEquals("gt6modern:block/fluid_spring", JsonParser.parseString(
                new String(blockstate.readAllBytes())).getAsJsonObject().getAsJsonObject("variants")
                .getAsJsonObject("").get("model").getAsString());
        }
        try (var model = getClass().getClassLoader().getResourceAsStream(
                "assets/gt6modern/models/block/fluid_spring.json")) {
            assertNotNull(model);
            var json = JsonParser.parseString(new String(model.readAllBytes())).getAsJsonObject();
            assertEquals("minecraft:block/cube_all", json.get("parent").getAsString());
            assertEquals("minecraft:block/bedrock", json.getAsJsonObject("textures").get("all").getAsString());
        }
        assertNull(getClass().getClassLoader().getResource("assets/gt6modern/models/item/fluid_spring.json"));
        assertNull(getClass().getClassLoader().getResource("data/gt6modern/loot_table/blocks/fluid_spring.json"));
    }

    @Test void atomicPlacementRestoresBedrockWhenTheBlockEntityIsUnavailable() {
        AtomicReference<net.minecraft.world.level.block.state.BlockState> block = new AtomicReference<>(Blocks.BEDROCK.defaultBlockState());
        Gt6FluidSpringFeature.SpringWorldAccess missing = new Gt6FluidSpringFeature.SpringWorldAccess() {
            @Override public net.minecraft.world.level.block.state.BlockState blockState() { return block.get(); }
            @Override public boolean setBlock(net.minecraft.world.level.block.state.BlockState state) { block.set(state); return true; }
            @Override public FluidSpringBlockEntity blockEntity() { return null; }
        };
        assertFalse(Gt6FluidSpringFeature.placeInitializedSpring(missing, Gt6Blocks.FLUID_SPRING.get().defaultBlockState(), OverworldFluidSprings.springs().getFirst()));
        assertTrue(block.get().is(Blocks.BEDROCK));
    }

    @Test void atomicPlacementInitializesTheSelectedDefinition() {
        AtomicReference<net.minecraft.world.level.block.state.BlockState> block = new AtomicReference<>(Blocks.BEDROCK.defaultBlockState());
        FluidSpringBlockEntity entity = new FluidSpringBlockEntity(BlockPos.ZERO, Gt6Blocks.FLUID_SPRING.get().defaultBlockState());
        Gt6FluidSpringFeature.SpringWorldAccess present = new Gt6FluidSpringFeature.SpringWorldAccess() {
            @Override public net.minecraft.world.level.block.state.BlockState blockState() { return block.get(); }
            @Override public boolean setBlock(net.minecraft.world.level.block.state.BlockState state) { block.set(state); return true; }
            @Override public FluidSpringBlockEntity blockEntity() { return block.get().is(Gt6Blocks.FLUID_SPRING.get()) ? entity : null; }
        };
        FluidSpringDefinition selected = NetherLavaSprings.LAVA;
        assertTrue(Gt6FluidSpringFeature.placeInitializedSpring(present, Gt6Blocks.FLUID_SPRING.get().defaultBlockState(), selected));
        assertSame(selected, entity.state().definition());
    }

    @Test void tickerAuthorityIsServerOnly() {
        assertTrue(FluidSpringBlock.serverAuthority(false));
        assertFalse(FluidSpringBlock.serverAuthority(true));
    }

    @Test void compoundTagLoadIsAtomicAndFailClosedForMalformedOrCrossSpringData() {
        FluidSpringDefinition own = OverworldFluidSprings.springs().getFirst();
        FluidSpringBlockEntity entity = new FluidSpringBlockEntity(BlockPos.ZERO,
            Gt6Blocks.FLUID_SPRING.get().defaultBlockState());
        entity.initialize(own);
        for (CompoundTag malformed : List.of(
                springTag(own, 2, own.springFluid().toString(), own.springFluidAmountMb(), true),
                springTag(own, 1, "gt6modern:unknown", own.springFluidAmountMb(), true),
                springTag(own, 1, own.springFluid().toString(), own.springFluidAmountMb() + 1, true),
                springTag(NetherLavaSprings.LAVA, 1, NetherLavaSprings.LAVA.springFluid().toString(),
                    NetherLavaSprings.LAVA.springFluidAmountMb(), true),
                new CompoundTag())) {
            entity.loadPersistentData(malformed, null);
            assertSame(own, entity.state().definition());
            assertFalse(entity.state().active());
        }
        entity.loadPersistentData(springTag(own, 1, own.springFluid().toString(),
            own.springFluidAmountMb(), true), null);
        assertTrue(entity.state().active());
    }

    private static CompoundTag springTag(FluidSpringDefinition definition, int schema, String fluid,
                                          long payload, boolean active) {
        CompoundTag data = new CompoundTag();
        data.putInt("schema", schema);
        data.putString("spring_id", definition.springId());
        data.putString("fluid_id", fluid);
        data.putLong("payload_mb", payload);
        data.putBoolean("active", active);
        CompoundTag root = new CompoundTag();
        root.put("gt6modern_fluid_spring", data);
        return root;
    }
}
