// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** One stable modern block identity for one legacy CrystalOres material meta. */
public final class NetherCrystalOreBlock extends Block {
    /** Material is part of the serialized block definition; no variant silently decodes as arsenopyrite. */
    public static final MapCodec<NetherCrystalOreBlock> CODEC = Codec.STRING.fieldOf("material")
        .xmap(NetherCrystalOreBlock::registered, NetherCrystalOreBlock::material);
    private final String material;
    public NetherCrystalOreBlock(BlockBehaviour.Properties properties, String material) {
        super(properties); this.material = material;
    }
    @Override protected MapCodec<? extends Block> codec() { return CODEC; }
    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack tool = builder.getOptionalParameter(LootContextParams.TOOL);
        if (tool == null || !tool.isCorrectToolForDrops(state)) return List.of();
        RegistryAccess access = builder.getLevel().registryAccess();
        int fortune = tool == null ? 0 : tool.getEnchantmentLevel(access.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE));
        return List.of(NetherCrystalOreDrops.rawOre(material, fortune, builder.getLevel().getRandom()));
    }
    @Override public int getExpDrop(BlockState state, LevelAccessor level, BlockPos pos,
        net.minecraft.world.level.block.entity.BlockEntity blockEntity, Entity breaker, ItemStack tool) {
        return NetherCrystalOreDrops.xp(level.getRandom().nextInt(4));
    }
    public String material() { return material; }
    private static NetherCrystalOreBlock registered(String material) {
        var supplier = org.gt6modern.neoforge.registration.Gt6Blocks.netherCrystalBlocks().get(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gt6modern", "nether_crystal_" + material));
        if (supplier == null || !(supplier.get() instanceof NetherCrystalOreBlock crystal)) {
            throw new IllegalArgumentException("Unknown Nether crystal material: " + material);
        }
        return crystal;
    }
}
