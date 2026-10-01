// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.SmallOreDrops;
import org.gt6modern.neoforge.registration.SmallOreCarriers;

/**
 * Global loot modifier porting the legacy {@code Drops_SmallOre} behavior
 * (legacy-reference 3703e403,
 * {@code gregapi/block/behaviors/Drops_SmallOre.java} L48-L104) onto the
 * small-ore carrier blocks.
 *
 * <p>The D008 self-drop loot tables stay untouched; when the broken block is
 * a small-ore carrier, the modifier replaces the loot with the pure-core
 * {@link SmallOreDrops#compute} result. When the material's crushed item is
 * not registered, the self-drop is preserved.</p>
 */
public final class SmallOreDropModifier extends LootModifier {
    public static final MapCodec<SmallOreDropModifier> CODEC = RecordCodecBuilder.mapCodec(
        instance -> codecStart(instance).apply(instance, SmallOreDropModifier::new));

    public SmallOreDropModifier(net.minecraft.world.level.storage.loot.predicates.LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(
        ObjectArrayList<ItemStack> loot, LootContext context) {
        var state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state == null) {
            return loot;
        }
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        SmallOreCarriers.Carrier carrier = SmallOreCarriers.carriers().get(blockId);
        if (carrier == null) {
            return loot;
        }
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        int fortune = fortuneLevel(context);
        List<SmallOreDrops.Drop> drops = SmallOreDrops.compute(
            spec(carrier),
            MaterialId.gt6Modern(carrier.materialPath()),
            origin == null ? 0 : (int) Math.floor(origin.x),
            origin == null ? 0 : (int) Math.floor(origin.y),
            origin == null ? 0 : (int) Math.floor(origin.z),
            fortune,
            false
        );
        ObjectArrayList<ItemStack> result = new ObjectArrayList<>();
        for (SmallOreDrops.Drop drop : drops) {
            ItemStack stack = dropStack(drop);
            if (stack != null) {
                result.add(stack);
            }
        }
        // Legacy getDrops is never reached when the block was destroyed by an
        // explosion (survives_explosion rejects the loot): an empty incoming
        // loot list stays empty instead of yielding crushed ore.
        return replaceLoot(loot, result);
    }

    /**
     * Legacy multipliers come from the material, not the carrier family
     * ({@code mMaterial.mOreMultiplier * mOreProcessingMultiplier}, e.g.
     * Malachite 5 / Redstone 4 / Iron 3); the modern equivalent reads the
     * rule-material profile. Unprofiled materials keep the legacy default 1.
     */
    public static SmallOreDrops.Spec spec(SmallOreCarriers.Carrier carrier) {
        MaterialId material = MaterialId.gt6Modern(carrier.materialPath());
        Optional<MaterialId> secondary = carrier.secondaryHostPath().isPresent()
            ? Optional.of(MaterialId.gt6Modern(carrier.secondaryHostPath().get()))
            : Optional.empty();
        int oreMultiplier;
        try {
            oreMultiplier = Math.toIntExact(RuleMaterialProfiles.oreMultiplier(material));
        } catch (RuntimeException missingProfile) {
            oreMultiplier = 1;
        }
        return new SmallOreDrops.Spec(oreMultiplier, 1, secondary);
    }

    private int fortuneLevel(LootContext context) {
        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        if (tool == null || tool.isEmpty()) {
            return 0;
        }
        Optional<Holder.Reference<Enchantment>> fortune =
            context.getLevel().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .get(Enchantments.FORTUNE);
        return fortune.map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, tool))
            .orElse(0);
    }

    /** Package-private replacement gate: explosion-rejected (empty) loot stays empty. */
    public static ObjectArrayList<ItemStack> replaceLoot(
        ObjectArrayList<ItemStack> loot, ObjectArrayList<ItemStack> replacement) {
        return replacement.isEmpty() || loot.isEmpty() ? loot : replacement;
    }

    /**
     * Resolves {@code <material>_crushed} / {@code <material>_dust}; null if
     * absent. Public because the GameTest parity guard for issue #324 replays
     * exactly this drop resolution when computing the expected drops.
     */
    public static ItemStack dropStack(SmallOreDrops.Drop drop) {
        String path = drop.material().value().path() + "_"
            + drop.form().value().path();
        Item item = BuiltInRegistries.ITEM.get(
            ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, path));
        return item == null ? null : new ItemStack(item, drop.count());
    }
}
