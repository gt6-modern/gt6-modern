// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.core.worldgen.TreeLeafRules;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Species-aware leaves: placed leaves persist, generated leaves require their own tree. */
public final class Gt6LeavesBlock extends Block {
    public static final BooleanProperty PERSISTENT = BooleanProperty.create("persistent");
    public static final MapCodec<Gt6LeavesBlock> CODEC = Codec.STRING.fieldOf("species").xmap(
        name -> (Gt6LeavesBlock) Gt6Blocks.decorBlock(OverworldTrees.Species.valueOf(name).leavesBlock()),
        block -> block.species.name());
    private final OverworldTrees.Species species;

    public Gt6LeavesBlock(BlockBehaviour.Properties properties, OverworldTrees.Species species) {
        super(properties);
        this.species = species;
        registerDefaultState(stateDefinition.any().setValue(PERSISTENT, true));
    }

    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PERSISTENT);
    }
    public BlockState generatedState() { return defaultBlockState().setValue(PERSISTENT, false); }

    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(PERSISTENT)) return;
        int radius = TreeLeafRules.supportRadius(species);
        if (!level.isAreaLoaded(pos, radius)) return;
        Block log = Gt6Blocks.decorBlock(species.logBlock());
        for (int x = -radius; x <= radius; x++) {
            for (int y = -TreeLeafRules.supportDepth(species); y <= 0; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (level.getBlockState(pos.offset(x, y, z)).is(log)) return;
                }
            }
        }
        level.destroyBlock(pos, true);
    }

    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack tool = builder.getOptionalParameter(LootContextParams.TOOL);
        var enchantments = builder.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        if (tool != null && (tool.is(Items.SHEARS)
                || tool.getEnchantmentLevel(enchantments.getOrThrow(Enchantments.SILK_TOUCH)) > 0)) {
            return List.of(new ItemStack(this));
        }
        int fortune = tool == null ? 0 : tool.getEnchantmentLevel(enchantments.getOrThrow(Enchantments.FORTUNE));
        List<ItemStack> result = new ArrayList<>();
        for (TreeLeafRules.Product product : TreeLeafRules.drops(species, fortune,
                builder.getLevel().getRandom()::nextInt)) {
            result.add(switch (product) {
                case SAPLING -> new ItemStack(Gt6Blocks.decorBlock(species.saplingBlock()));
                case STICK -> MaterialFormStacks.create(MaterialId.gt6Modern(
                    species == OverworldTrees.Species.BLUEMAHOE ? "blue_mahoe"
                        : species.name().toLowerCase(java.util.Locale.ROOT)), "stick", 1);
                case HAZELNUT -> food(260);
                case COCONUT -> food(290);
            });
        }
        return List.copyOf(result);
    }

    private static ItemStack food(int id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "standalone_multi_item_food_" + id)));
    }
}
