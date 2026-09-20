// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.gt6modern.core.machine.FoodTrackerState;

/** Single platform bridge shared by consumed foods and portable drinks. */
@EventBusSubscriber(modid = "gt6modern")
public final class PlayerFoodTracker {
    private static final String DATA = "gt6modern:food_tracker";
    private static final String[] FIELDS = {"alcohol", "caffeine", "dehydration", "sugar", "fat", "radiation"};
    private PlayerFoodTracker() { }
    public static void change(Player player, FoodTrackerState.Values delta) {
        if (player.level().isClientSide) return;
        var state = read(player);
        state.change(delta);
        save(player, state.snapshot());
    }
    public static FoodTrackerState.Values snapshot(Player player) {
        return read(player).snapshot();
    }
    @SubscribeEvent
    public static void afterPlayerTick(PlayerTickEvent.Post event) {
        tick(event.getEntity(), event.getEntity().level().getGameTime());
    }
    public static void tick(Player player, long serverTick) {
        if (player.level().isClientSide || !player.isAlive() || serverTick % 50 != 0) return;
        var state = read(player);
        var v = state.snapshot();
        threshold(player, v.alcohol(), MobEffects.DAMAGE_BOOST, MobEffects.CONFUSION, "alcohol");
        threshold(player, v.caffeine(), MobEffects.DIG_SPEED, MobEffects.WEAKNESS, "caffeine");
        threshold(player, v.fat(), MobEffects.DAMAGE_RESISTANCE, MobEffects.MOVEMENT_SLOWDOWN, "fat");
        if (v.sugar() >= 25) {
            int strength = Math.min(3, v.sugar() / 25 - 1);
            effect(player, MobEffects.MOVEMENT_SPEED, 300, strength);
            effect(player, MobEffects.JUMP, 300, strength);
            if (v.sugar() >= 50) effect(player, MobEffects.DIG_SLOWDOWN, 1200, Math.min(2, v.sugar() / 25 - 2));
            if (v.sugar() >= 100) overdose(player, "sugar");
        }
        if (v.dehydration() >= 25) {
            // Source explicitly falls back to hunger when its optional dehydration potion is unavailable.
            effect(player, MobEffects.HUNGER, 1200, Math.min(3, v.dehydration() / 25 - 1));
            if (v.dehydration() >= 100) overdose(player, "dehydration");
        }
        if (v.radiation() >= 25) {
            // Source's no-radiation-potion branch is poison, becoming wither at100.
            effect(player, v.radiation() >= 100 ? MobEffects.WITHER : MobEffects.POISON, 100, 0);
            if (v.radiation() >= 50) {
                int severity = Math.min(2, v.radiation() / 25 - 2);
                effect(player, MobEffects.CONFUSION, 100, severity);
                effect(player, MobEffects.HUNGER, 100, severity);
                effect(player, MobEffects.MOVEMENT_SLOWDOWN, 100, severity);
                effect(player, MobEffects.DIG_SLOWDOWN, 100, severity);
                effect(player, MobEffects.WEAKNESS, 100, severity);
            }
        }
        state.decay(serverTick);
        save(player, state.snapshot());
    }
    private static void threshold(Player player, int value, Holder<MobEffect> benefit, Holder<MobEffect> penalty, String overdose) {
        if (value < 25) return;
        effect(player, benefit, 300, Math.min(3, value / 25 - 1));
        if (value >= 50) effect(player, penalty, 1200, Math.min(2, value / 25 - 2));
        if (value >= 100) overdose(player, overdose);
    }
    private static void overdose(Player player, String kind) {
        var key = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("gt6modern", kind));
        var type = player.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key);
        player.hurt(new DamageSource(type) {
            @Override public Component getLocalizedDeathMessage(LivingEntity victim) {
                return Component.translatable("death.attack.gt6modern." + kind,
                    victim.getName().copy().withStyle(ChatFormatting.RED)).withStyle(ChatFormatting.WHITE);
            }
        }, 2);
    }
    private static void effect(Player player, Holder<MobEffect> effect, int ticks, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, ticks, amplifier));
    }
    private static FoodTrackerState read(Player player) {
        var state = new FoodTrackerState();
        if (!player.getPersistentData().contains(DATA, Tag.TAG_COMPOUND)) return state;
        var tag = player.getPersistentData().getCompound(DATA);
        int[] values = new int[6];
        for (int i = 0; i < values.length; i++) {
            if (tag.contains(FIELDS[i]) && !tag.contains(FIELDS[i], Tag.TAG_INT)) return state;
            values[i] = tag.getInt(FIELDS[i]);
        }
        try {
            state.restore(new FoodTrackerState.Values(values[0], values[1], values[2], values[3], values[4], values[5]));
        } catch (IllegalArgumentException ignored) { }
        return state;
    }
    private static void save(Player player, FoodTrackerState.Values values) {
        int[] all = {values.alcohol(), values.caffeine(), values.dehydration(), values.sugar(), values.fat(), values.radiation()};
        var tag = new CompoundTag();
        for (int i = 0; i < all.length; i++) if (all[i] != 0) tag.putInt(FIELDS[i], all[i]);
        if (tag.isEmpty()) player.getPersistentData().remove(DATA);
        else player.getPersistentData().put(DATA, tag);
    }
}
