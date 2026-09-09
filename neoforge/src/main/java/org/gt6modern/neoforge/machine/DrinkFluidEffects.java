// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import org.gt6modern.core.machine.DrinkFluidDefinition;

/** Vanilla effect identities from DrinksGT; absent external potion IDs remain compatibility-only. */
final class DrinkFluidEffects {
    private DrinkFluidEffects() { }
    static void apply(Player player, DrinkFluidDefinition drink) {
        for (var effect : drink.effects()) {
            if (player.getRandom().nextInt(100) >= effect.chancePercent() || effect.durationTicks() <= 0) continue;
            var type = resolve(effect.legacySymbol());
            if (type == null) continue;
            if (effect.amplifier() < 0) player.removeEffect(type);
            else {
                // UT.applyPotion's fourth argument is PotionEffect.isAmbient (MCP stable12), not particle visibility.
                player.addEffect(new MobEffectInstance(type, effect.durationTicks(), effect.amplifier(),
                    drink.invisibleParticles(), true));
            }
        }
    }
    private static Holder<MobEffect> resolve(String symbol) {
        return switch (symbol) {
            case "Potion.blindness.id" -> MobEffects.BLINDNESS;
            case "Potion.confusion.id" -> MobEffects.CONFUSION;
            case "Potion.damageBoost.id" -> MobEffects.DAMAGE_BOOST;
            case "Potion.digSlowdown.id" -> MobEffects.DIG_SLOWDOWN;
            case "Potion.digSpeed.id" -> MobEffects.DIG_SPEED;
            case "Potion.field_76444_x.id" -> MobEffects.ABSORPTION;
            case "Potion.fireResistance.id" -> MobEffects.FIRE_RESISTANCE;
            case "Potion.harm.id" -> MobEffects.HARM;
            case "Potion.heal.id" -> MobEffects.HEAL;
            case "Potion.hunger.id" -> MobEffects.HUNGER;
            case "Potion.invisibility.id" -> MobEffects.INVISIBILITY;
            case "Potion.jump.id" -> MobEffects.JUMP;
            case "Potion.moveSlowdown.id" -> MobEffects.MOVEMENT_SLOWDOWN;
            case "Potion.moveSpeed.id" -> MobEffects.MOVEMENT_SPEED;
            case "Potion.nightVision.id" -> MobEffects.NIGHT_VISION;
            case "Potion.poison.id" -> MobEffects.POISON;
            case "Potion.regeneration.id" -> MobEffects.REGENERATION;
            case "Potion.resistance.id" -> MobEffects.DAMAGE_RESISTANCE;
            case "Potion.waterBreathing.id" -> MobEffects.WATER_BREATHING;
            case "Potion.weakness.id" -> MobEffects.WEAKNESS;
            default -> null;
        };
    }
}
