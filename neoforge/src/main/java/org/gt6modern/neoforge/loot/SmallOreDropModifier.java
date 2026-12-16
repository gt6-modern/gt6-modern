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
import org.gt6modern.core.content.CatalogMaterialBindings;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.worldgen.SmallOreDrops;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.SmallOreCarriers;

/**
 * Global loot modifier porting the legacy {@code Drops_SmallOre} behavior
 * (legacy-reference 3703e403,
 * {@code gregapi/block/behaviors/Drops_SmallOre.java} L48-L104) onto the
 * small-ore carrier blocks.
 *
 * <p>Resolution order for a drop entry: canonical vanilla provider, registered
 * direct item, supported catalog component form. Unsupported direct
 * registrations never fabricate items; component fallback goes through
 * {@link MaterialFormStacks#create} only for catalog-supported forms.</p>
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
        boolean silkTouch = hasSilkTouch(context);
        List<SmallOreDrops.Drop> drops = SmallOreDrops.compute(
            spec(carrier),
            MaterialId.gt6Modern(carrier.materialPath()),
            origin == null ? 0 : (int) Math.floor(origin.x),
            origin == null ? 0 : (int) Math.floor(origin.y),
            origin == null ? 0 : (int) Math.floor(origin.z),
            fortune,
            silkTouch
        );
        ObjectArrayList<ItemStack> result = new ObjectArrayList<>();
        for (SmallOreDrops.Drop drop : drops) {
            ItemStack stack = dropStack(drop);
            if (stack != null && !stack.isEmpty()) {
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
     * ({@code mMaterial.mOreMultiplier * mOreProcessingMultiplier}). Legacy
     * resolves the crushing target before reading the multipliers, so the
     * modern equivalent reads the rule-material profile of the resolved
     * crushing target; the processing multiplier uses the pinned default of 1.
     */
    public static SmallOreDrops.Spec spec(SmallOreCarriers.Carrier carrier) {
        MaterialId material = CatalogMaterialBindings.catalogId(
            MaterialId.gt6Modern(carrier.materialPath()));
        MaterialId target = CatalogMaterialBindings.catalogId(
            RuleMaterialProfiles.require(material).crushing().materialId());
        Optional<MaterialId> secondary = carrier.secondaryHostPath().isPresent()
            ? Optional.of(CatalogMaterialBindings.catalogId(
                MaterialId.gt6Modern(carrier.secondaryHostPath().get())))
            : Optional.empty();
        int oreMultiplier = Math.toIntExact(
            RuleMaterialProfiles.oreMultiplier(target));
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

    private boolean hasSilkTouch(LootContext context) {
        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        if (tool == null || tool.isEmpty()) {
            return false;
        }
        Optional<Holder.Reference<Enchantment>> silk =
            context.getLevel().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .get(Enchantments.SILK_TOUCH);
        return silk.map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, tool) > 0)
            .orElse(false);
    }

    /** Package-private replacement gate: explosion-rejected (empty) loot stays empty. */
    public static ObjectArrayList<ItemStack> replaceLoot(
        ObjectArrayList<ItemStack> loot, ObjectArrayList<ItemStack> replacement) {
        return replacement.isEmpty() || loot.isEmpty() ? loot : replacement;
    }

    /**
     * Resolves a drop entry: canonical vanilla provider first, then a registered
     * direct {@code <material>_<form>} item, then a supported catalog component
     * form via {@link MaterialFormStacks#create}. Returns null if absent.
     */
    static ItemStack dropStack(SmallOreDrops.Drop drop) {
        MaterialId catalogMaterial = CatalogMaterialBindings.catalogId(drop.material());
        String formPath = drop.form().value().path();
        return dropStack(drop, CatalogMaterialBindings.vanillaItem(catalogMaterial, formPath));
    }

    /**
     * Package-private seam: {@code vanillaProvider} is normally the declaration from
     * {@link CatalogMaterialBindings}; tests inject it to exercise an unregistered id.
     */
    static ItemStack dropStack(SmallOreDrops.Drop drop, Optional<org.gt6modern.core.registry.NamespacedId> vanillaProvider) {
        MaterialId catalogMaterial = CatalogMaterialBindings.catalogId(drop.material());
        String formPath = drop.form().value().path();

        Optional<ResourceLocation> vanilla = vanillaProvider
            .map(provider -> ResourceLocation.parse(provider.toString()));
        if (vanilla.isPresent()) {
            Item item = BuiltInRegistries.ITEM.get(vanilla.get());
            if (item != null && !item.equals(net.minecraft.world.item.Items.AIR)) {
                return new ItemStack(item, drop.count());
            }
        }

        ResourceLocation directId = ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID, catalogMaterial.value().path() + "_" + formPath);
        if (Gt6Items.materialFormItems().containsKey(directId)) {
            Item direct = Gt6Items.materialFormItems().get(directId).get();
            if (direct != null) {
                return new ItemStack(direct, drop.count());
            }
        }

        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        if (catalog.supports(catalogMaterial, formPath)) {
            return MaterialFormStacks.create(catalogMaterial, formPath, drop.count());
        }
        return null;
    }
}
