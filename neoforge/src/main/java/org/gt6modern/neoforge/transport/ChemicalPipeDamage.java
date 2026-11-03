// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Source pipe chemical range, protection and damage; no global armor policy. */
final class ChemicalPipeDamage {
    private static final ResourceKey<DamageType> TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath("gt6modern", "chemical_pipe"));
    private static final java.util.Set<String> CHEMICAL_ARMOR = chemicalArmor();
    private ChemicalPipeDamage() { }

    private static java.util.Set<String> chemicalArmor() {
        var result = new java.util.HashSet<String>();
        for (String family : new String[]{"biochemgas", "universal"})
            for (String part : new String[]{"head", "chest", "legs", "boots"})
                result.add("gt6modern:standalone_armor_hazmat_" + family + "_" + part);
        return java.util.Set.copyOf(result);
    }

    static boolean protectedFromChemical(LivingEntity entity) {
        if (entity.getClass() == Skeleton.class || entity instanceof Player p && p.getAbilities().instabuild) return true;
        for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            var stack = entity.getItemBySlot(slot);
            if (stack.isEmpty()) return false;
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (!CHEMICAL_ARMOR.contains(id)) return false;
        }
        return true;
    }

    static DamageSource source(ServerLevel level) {
        var holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TYPE);
        return new DamageSource(holder) {
            @Override public net.minecraft.network.chat.Component getLocalizedDeathMessage(LivingEntity victim) {
                return net.minecraft.network.chat.Component.translatable("death.attack.gt6modern.chemical_pipe",
                    victim.getName().copy().withStyle(net.minecraft.ChatFormatting.RED))
                    .withStyle(net.minecraft.ChatFormatting.WHITE);
            }
        };
    }

    static void apply(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.LAVA_EXTINGUISH,
            net.minecraft.sounds.SoundSource.BLOCKS, .5F, 2F);
        var box = new AABB(pos.getX()-1, pos.getY()-1, pos.getZ()-1,
            pos.getX()+2, pos.getY()+2, pos.getZ()+2);
        for (var living : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (!living.isAlive() || protectedFromChemical(living)) continue;
            living.hurt(source(level), 2F);
            var existing = living.getEffect(MobEffects.POISON);
            int old = existing == null ? 0 : Math.max(0, existing.getDuration());
            int duration = old > Integer.MAX_VALUE - 200 ? Integer.MAX_VALUE : old + 200;
            living.addEffect(new MobEffectInstance(MobEffects.POISON, duration, 1));
        }
    }
}
