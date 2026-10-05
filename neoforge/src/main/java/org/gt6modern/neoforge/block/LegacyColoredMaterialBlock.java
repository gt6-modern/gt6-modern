// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/** The 16 metadata colors of the source Glass, GlowGlass and Asphalt blocks. */
public class LegacyColoredMaterialBlock extends Block {
    private static final Set<String> PATHS = Set.of(
        "glass", "glass_glow", "asphalt", "cfoam", "concrete", "concrete_reinforced"
    );

    enum Family { GLASS, GLOW_GLASS, ASPHALT, CFOAM, CONCRETE, REINFORCED_CONCRETE }

    private final Family family;

    protected LegacyColoredMaterialBlock(Family family, BlockBehaviour.Properties properties) {
        super(properties);
        this.family = family;
        registerDefaultState(stateDefinition.any().setValue(CatalogColoredBlock.COLOR, 0));
    }

    public static boolean handles(String path) {
        return PATHS.contains(path);
    }

    public static LegacyColoredMaterialBlock create(String path) {
        Family family = family(path);
        return new LegacyColoredMaterialBlock(family, properties(family, false));
    }

    public static BlockItemStateProperties defaultItemState() {
        return new BlockItemStateProperties(Map.of("color", "0"));
    }

    static Family family(String path) {
        String fullPath = path.endsWith("_slab") ? path.substring(0, path.length() - 5) : path;
        return switch (fullPath) {
            case "glass" -> Family.GLASS;
            case "glass_glow" -> Family.GLOW_GLASS;
            case "asphalt" -> Family.ASPHALT;
            case "cfoam" -> Family.CFOAM;
            case "concrete" -> Family.CONCRETE;
            case "concrete_reinforced" -> Family.REINFORCED_CONCRETE;
            default -> throw new IllegalArgumentException("Unsupported legacy colored block: " + path);
        };
    }

    static BlockBehaviour.Properties properties(Family family, boolean slab) {
        float scale = slab ? 0.5F : 1.0F;
        return switch (family) {
            case GLASS -> BlockBehaviour.Properties.of().mapColor(MapColor.NONE)
                .strength(0.75F * scale, 3.0F * scale).sound(SoundType.GLASS).noOcclusion();
            case GLOW_GLASS -> BlockBehaviour.Properties.of().mapColor(MapColor.NONE)
                .strength(0.75F * scale, 3.0F * scale).sound(SoundType.GLASS).noOcclusion()
                .lightLevel(state -> 15);
            case ASPHALT -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                .strength(1.5F * scale, 6.0F * scale).sound(SoundType.STONE);
            case CFOAM -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(2.25F * scale, 24.0F * scale).sound(SoundType.STONE);
            case CONCRETE -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(1.5F * scale, 12.0F * scale).sound(SoundType.STONE);
            case REINFORCED_CONCRETE -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(6.0F * scale, 48.0F * scale).sound(SoundType.STONE);
        };
    }

    Family family() {
        return family;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CatalogColoredBlock.COLOR);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return stackForState(state);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (family == Family.GLASS || family == Family.GLOW_GLASS) {
            ItemStack tool = builder.getOptionalParameter(LootContextParams.TOOL);
            if (tool == null || tool.getEnchantmentLevel(builder.getLevel().registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH)) == 0) {
                int count = this instanceof LegacyColoredMaterialSlabBlock ? 40 : 80;
                return List.of(MaterialFormStacks.create(MaterialId.gt6Modern("glass"), "scrap_gt", count));
            }
        }
        return List.of(stackForState(state));
    }

    final ItemStack stackForState(BlockState state) {
        ItemStack stack = new ItemStack(this);
        stack.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of(
            "color", Integer.toString(state.getValue(CatalogColoredBlock.COLOR))
        )));
        return stack;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (family == Family.ASPHALT) {
            var motion = entity.getDeltaMovement();
            boolean moving = motion.x != 0.0D || motion.z != 0.0D;
            boolean bottomSlab = this instanceof LegacyColoredMaterialSlabBlock
                && state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING)
                    == net.minecraft.core.Direction.DOWN;
            float belowFriction = level.getBlockState(pos.below()).getFriction(level, pos.below(), entity);
            double multiplier = asphaltWalkMultiplier(
                moving, entity.isInWater(), entity.isShiftKeyDown(), bottomSlab, belowFriction
            );
            if (multiplier != 1.0D) {
                entity.setDeltaMovement(motion.x * multiplier, motion.y, motion.z * multiplier);
            }
        }
        super.stepOn(level, pos, state, entity);
    }

    static double asphaltWalkMultiplier(
        boolean moving, boolean inWater, boolean crouching, boolean bottomSlab, float belowFriction
    ) {
        if (!moving || inWater || crouching) return 1.0D;
        return bottomSlab && belowFriction >= 0.8F ? 1.05D : 1.3D;
    }
}

