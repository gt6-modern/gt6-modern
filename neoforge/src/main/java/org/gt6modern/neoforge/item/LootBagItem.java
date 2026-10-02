// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.loot.Gt6LootTables;
import org.gt6modern.core.loot.LootRoller;
import org.gt6modern.neoforge.loot.LootRefResolver;

/**
 * The four loot bags (GAP-8, legacy pinned {@code 3703e403},
 * {@code MultiItemRandomTools.java} L583-L586 + {@code Behavior_Drop_Loot}):
 * right-clicking a block drops one weighted pick from each mapped loot table
 * at the clicked face and consumes the bag.
 *
 * <p>Legacy mapping — Bagged Sapling → gt.saplings, Seed Pouch → gt.seeds,
 * Gem Pouch → gt.flawless + gt.gems + gt.gems (one flawless plus two random
 * gems), Loot Pouch → gt.misc.</p>
 */
public final class LootBagItem extends Item {

    private static final Component TOOLTIP = Component.translatable(
        "item.gt6modern.loot_bag.tooltip");

    private final List<String> lootTables;

    public LootBagItem(Properties properties, String... lootTables) {
        super(properties);
        this.lootTables = List.of(lootTables);
    }

    /** The legacy loot tables this bag rolls, in constructor order. */
    public List<String> lootTables() {
        return lootTables;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (!level.isClientSide) {
            BlockPos target = context.getClickedPos().relative(context.getClickedFace());
            Gt6LootTables.LootTable[] tables = lootTables.stream()
                .map(Gt6LootTables::table).toArray(Gt6LootTables.LootTable[]::new);
            // RandomSource does not implement java.util.random.RandomGenerator;
            // bridge by seeding a java.util.Random from the level's source.
            java.util.random.RandomGenerator random = new java.util.Random(level.random.nextLong());
            for (Gt6LootTables.Roll roll : LootRoller.rollBag(random, tables)) {
                ItemStack drop = LootRefResolver.resolve(roll.ref());
                if (drop == null) {
                    continue;
                }
                drop.setCount(roll.count());
                Block.popResource(level, target, drop);
            }
            level.playSound(null, target, SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 0.7F, 1.0F);
            if (player == null || !player.hasInfiniteMaterials()) {
                stack.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
        List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(TOOLTIP);
    }
}
