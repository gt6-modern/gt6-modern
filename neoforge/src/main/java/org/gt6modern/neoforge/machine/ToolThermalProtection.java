// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.entity.LivingEntity;

/** Read-only source heat/frost protection for existing equipment and vanilla entities. */
public final class ToolThermalProtection {
    private static final java.util.Set<String> HEAT = equipment("heat");
    private static final java.util.Set<String> FROST = equipment("frost");
    private ToolThermalProtection() {}
    public static boolean protects(LivingEntity entity, long kelvin) {
        java.util.Set<String> allowed = kelvin > 320 ? HEAT : kelvin < 260 ? FROST : java.util.Set.of();
        if (allowed.isEmpty()) return false;
        if (entity instanceof net.minecraft.world.entity.player.Player player && player.getAbilities().instabuild) return true;
        if (kelvin > 320 && (entity.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE)
            || entity.getClass() == net.minecraft.world.entity.boss.wither.WitherBoss.class
            || entity.getClass() == net.minecraft.world.entity.monster.Blaze.class
            || entity.getClass() == net.minecraft.world.entity.monster.ZombifiedPiglin.class
            || entity.getClass() == net.minecraft.world.entity.monster.MagmaCube.class
            || entity.getClass() == net.minecraft.world.entity.monster.Ghast.class)) return true;
        for (var slot : java.util.List.of(net.minecraft.world.entity.EquipmentSlot.HEAD,
                net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS,
                net.minecraft.world.entity.EquipmentSlot.FEET)) {
            var stack = entity.getItemBySlot(slot);
            if (stack.isEmpty() || !allowed.contains(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) return false;
        }
        return true;
    }
    private static java.util.Set<String> equipment(String family) {
        var result = new java.util.HashSet<String>();
        for (String accepted : java.util.List.of(family, "universal")) {
            for (String part : java.util.List.of("head", "chest", "legs", "boots")) {
                result.add("gt6modern:standalone_armor_hazmat_" + accepted + "_" + part);
            }
        }
        return java.util.Set.copyOf(result);
    }
}
