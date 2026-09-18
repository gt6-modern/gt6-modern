// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.gt6modern.core.food.FoodItemDefinition;
import org.gt6modern.neoforge.machine.PlayerFoodTracker;

/** Actual source food behavior; registry lookups for remainders are deferred until consumption. */
public final class CatalogFoodItem extends Item {
    private final FoodItemDefinition definition;

    public CatalogFoodItem(Properties properties, FoodItemDefinition definition) {
        super(properties.food(properties(definition)));
        this.definition = definition;
    }

    private static FoodProperties properties(FoodItemDefinition definition) {
        var builder = new FoodProperties.Builder().nutrition(definition.nutrition())
            .saturationModifier(definition.saturationModifier());
        if (definition.alwaysEdible()) builder.alwaysEdible();
        return builder.build();
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return definition.eatingTicks();
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (stack.isEmpty() || stack.get(DataComponents.FOOD) == null) return stack;
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!(entity instanceof Player player) || level.isClientSide) return result;
        for (var effect : definition.effects()) {
            // Preserve RNG attempt order, including effects whose source duration makes them a no-op.
            if (player.getRandom().nextInt(100) >= effect.chancePercent()) continue;
            if (effect.durationTicks() <= 0) continue; // UT3056 precedes negative-amplifier removal.
            Holder<MobEffect> type = vanillaEffect(effect.legacySymbol());
            if (type == null) continue; // Source external-mod effect IDs are unresolved in the base domain.
            if (effect.amplifier() < 0) player.removeEffect(type);
            else player.addEffect(new MobEffectInstance(type, effect.durationTicks(), effect.amplifier(),
                definition.ambientEffectFlag(), true)); // Legacy fourth constructor argument is isAmbient.
        }
        PlayerFoodTracker.change(player, definition.tracker());
        if (!player.getAbilities().instabuild) {
            ItemStack remainder = consumptionRemainder(stack);
            if (!remainder.isEmpty()) {
                if (result.isEmpty()) return remainder;
                if (!player.getInventory().add(remainder)) player.drop(remainder, false);
            }
        }
        return result;
    }

    private ItemStack consumptionRemainder(ItemStack consumed) {
        if (definition.consumptionRemainder().isPresent()) {
            return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(
                definition.consumptionRemainder().orElseThrow().toString())));
        }
        return definition.autoDetectEmpty() ? getCraftingRemainingItem(consumed) : ItemStack.EMPTY;
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        // A FoodStat explicit eat remainder (e.g. a stick) is not a crafting remainder.
        return definition.craftingRemainder();
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        if (!definition.craftingRemainder()) return ItemStack.EMPTY;
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(
            "gt6modern:standalone_multi_item_random_tools_998")));
    }

    private static Holder<MobEffect> vanillaEffect(String symbol) {
        return switch (symbol) {
            case "Potion.blindness.id" -> MobEffects.BLINDNESS;
            case "Potion.confusion.id" -> MobEffects.CONFUSION;
            case "Potion.heal.id" -> MobEffects.HEAL;
            case "Potion.hunger.id" -> MobEffects.HUNGER;
            case "Potion.moveSpeed.id" -> MobEffects.MOVEMENT_SPEED;
            case "Potion.regeneration.id" -> MobEffects.REGENERATION;
            default -> null;
        };
    }
}
