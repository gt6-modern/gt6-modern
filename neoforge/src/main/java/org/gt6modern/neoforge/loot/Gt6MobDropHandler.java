// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.loot;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.loot.Gt6LootTables;
import org.gt6modern.core.loot.Gt6MobDrops;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.item.MaterialFormItem;

/**
 * The GAP-5/11 mob-drop override half (P12-G08 S5, pinned legacy
 * {@code 3703e403}, {@code Override_Drops.handleDrops}): extra drop rolls for
 * the vanilla monster/animal targets plus the drop sanitising post pass
 * (wooden/stone tools collapse to sticks, iron/steel turns to lead, pig and
 * beef cuts gain the ham/bacon and rib/rib-eye variants with the scrap-meat
 * intestines overflow, named mobs keep their name tag). The legacy
 * {@code MOBS_DROP_*} config switches stay fixed at their {@code true}
 * defaults; the AMOUNT-mode branches and all non-vanilla entity branches are
 * deferred to the entity slice (S6) — explicit deviations.
 */
@EventBusSubscriber(modid = Gt6ModernCore.MOD_ID)
public final class Gt6MobDropHandler {

    private static final Set<String> LEADABLE_FORMS = Set.of("plate", "ingot", "chunk", "nugget");
    private static final Set<String> LEADABLE_MATERIALS = Set.of("iron", "wrought_iron", "steel");
    private static final Set<String> MEAT_STACKS = Set.of(
        "porkchop", "cooked_porkchop", "beef", "cooked_beef", "mutton", "cooked_mutton",
        "chicken", "cooked_chicken", "rabbit", "cooked_rabbit", "cod", "cooked_cod",
        "salmon", "cooked_salmon");

    private Gt6MobDropHandler() {
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide || dead instanceof Player) {
            return;
        }
        String target = targetOf(dead);
        boolean playerKill = event.getSource().getEntity() instanceof Player;
        int looting = lootingLevel(event.getSource(), dead);
        RandomSource random = dead.getRandom();
        if (target != null) {
            rollExtraDrops(event, dead, target, playerKill, looting, random);
        }
        postProcess(event, dead, playerKill, random);
        if (dead.hasCustomName()) {
            ItemStack nameTag = new ItemStack(Items.NAME_TAG);
            nameTag.set(DataComponents.CUSTOM_NAME, dead.getCustomName());
            event.getDrops().add(itemEntity(dead, nameTag));
        }
    }

    private static void rollExtraDrops(LivingDropsEvent event, LivingEntity dead, String target,
        boolean playerKill, int looting, RandomSource random) {
        for (Gt6MobDrops.DropRule rule : Gt6MobDrops.rules(target)) {
            if (rule.playerKillOnly() && !playerKill) {
                continue;
            }
            if (rule.noPlayerKillOnly() && playerKill) {
                continue;
            }
            for (int attempt = 0; attempt < rule.rolls(); attempt++) {
                if (random.nextInt(rule.denominator())
                    >= rule.chance() + looting * rule.lootingChance()) {
                    continue;
                }
                // Legacy UT.Code.select: uniform over ALL options; guarded-out
                // refs vanish from that attempt (D-6 roll-time guard).
                Gt6LootTables.LootRef picked =
                    rule.options().get(random.nextInt(rule.options().size()));
                ItemStack stack = LootRefResolver.resolve(picked);
                if (stack == null || stack.isEmpty()) {
                    continue;
                }
                if (rule.maxCount() > rule.minCount()) {
                    stack.setCount(rule.minCount()
                        + random.nextInt(rule.maxCount() - rule.minCount() + 1));
                }
                event.getDrops().add(itemEntity(dead, stack));
            }
        }
    }

    private static void postProcess(LivingDropsEvent event, LivingEntity dead, boolean playerKill,
        RandomSource random) {
        for (ItemEntity drop : List.copyOf(event.getDrops())) {
            ItemStack stack = drop.getItem();
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            // Wooden and stone tools collapse to sticks on non-player kills.
            if (!playerKill) {
                Integer stickCount = Gt6MobDrops.toolToStick().entrySet().stream()
                    .filter(entry -> path.endsWith(entry.getKey()))
                    .map(Map.Entry::getValue).findFirst().orElse(null);
                if (stickCount != null) {
                    drop.setItem(new ItemStack(Items.STICK, stickCount));
                    continue;
                }
            }
            // Iron and steel stacks turn to lead, same form.
            if (stack.getItem() instanceof MaterialFormItem formItem
                && LEADABLE_FORMS.contains(formItem.form().path())
                && stack.get(Gt6DataComponents.MATERIAL_ID.get()) != null) {
                String materialPath = MaterialId.parse(stack.get(Gt6DataComponents.MATERIAL_ID.get()))
                    .value().path();
                if (LEADABLE_MATERIALS.contains(materialPath)) {
                    ItemStack lead = LootRefResolver.resolve(new Gt6LootTables.FormMaterialRef(
                        formItem.form().path(), "lead"));
                    if (lead != null && !lead.isEmpty()) {
                        lead.setCount(stack.getCount());
                        drop.setItem(lead);
                        continue;
                    }
                }
            }
            // The pork and beef cuts gain their variant cuts; raw/cooked meat
            // may leave scrap meat behind (the intestines overflow).
            if (!MEAT_STACKS.contains(path)) {
                continue;
            }
            if ((path.equals("porkchop") || path.equals("cooked_porkchop"))
                && !Gt6MobDrops.porkVariants().isEmpty()) {
                int variant = random.nextInt(3);
                if (variant < 2) {
                    ItemStack cut = LootRefResolver.resolve(Gt6MobDrops.porkVariants().get(variant));
                    if (cut != null && !cut.isEmpty()) {
                        if (variant == 1) {
                            cut.setCount(Math.max(1, stack.getCount() * (3 + random.nextInt(3))));
                        }
                        drop.setItem(cut);
                    }
                }
            } else if ((path.equals("beef") || path.equals("cooked_beef"))
                && !Gt6MobDrops.beefVariants().isEmpty()) {
                int variant = random.nextInt(3);
                if (variant < 2) {
                    ItemStack cut = LootRefResolver.resolve(Gt6MobDrops.beefVariants().get(variant));
                    if (cut != null && !cut.isEmpty()) {
                        drop.setItem(cut);
                    }
                }
            }
            if (random.nextInt(3) == 0) {
                ItemStack scrap = LootRefResolver.resolve(Gt6MobDrops.scrapMeat());
                if (scrap != null && !scrap.isEmpty()) {
                    event.getDrops().add(itemEntity(dead, scrap));
                }
            }
        }
    }

    private static ItemEntity itemEntity(LivingEntity dead, ItemStack stack) {
        return new ItemEntity(dead.level(), dead.getX(), dead.getY(), dead.getZ(), stack);
    }

    /**
     * The 1.21.1 drop event no longer carries a looting level; read the
     * Looting enchantment off the killing weapon, as vanilla does.
     */
    private static int lootingLevel(DamageSource source, LivingEntity dead) {
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || weapon.isEmpty()) {
            return 0;
        }
        ItemEnchantments enchantments = weapon.get(DataComponents.ENCHANTMENTS);
        if (enchantments == null) {
            return 0;
        }
        Holder<Enchantment> looting = dead.level().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING);
        return enchantments.getLevel(looting);
    }

    private static String targetOf(LivingEntity dead) {
        EntityType<?> type = dead.getType();
        if (type == EntityType.ZOMBIFIED_PIGLIN) {
            return "zombified_piglin";
        }
        if (type == EntityType.ZOMBIE) {
            return "zombie";
        }
        if (type == EntityType.ZOMBIE_VILLAGER) {
            return "zombie_villager";
        }
        if (type == EntityType.SPIDER || type == EntityType.CAVE_SPIDER) {
            return "spider";
        }
        if (type == EntityType.SKELETON) {
            return "skeleton";
        }
        if (type == EntityType.WITCH) {
            return "witch";
        }
        if (type == EntityType.HOGLIN) {
            return "hoglin";
        }
        if (type == EntityType.ZOGLIN) {
            return "zoglin";
        }
        if (type == EntityType.RABBIT) {
            return "rabbit";
        }
        if (type == EntityType.COW) {
            return "cow";
        }
        if (type == EntityType.MOOSHROOM) {
            return "mooshroom";
        }
        return null;
    }
}
