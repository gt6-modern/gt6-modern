// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.OverworldSmallOres;
import org.gt6modern.core.worldgen.SmallOreDrops;
import org.gt6modern.neoforge.registration.StarterOreBlockFamilies;
import org.gt6modern.core.worldgen.StarterOverworldOreVeins;
import org.gt6modern.neoforge.loot.SmallOreDropModifier;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.SmallOreCarriers;

/** Real survival harvest path for every active Overworld ore carrier. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class OverworldOreMiningGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 400)
    public void everyCatalogCarrierCanBeMinedWithoutLossOrDuplication(GameTestHelper helper) {
        var ids = new TreeSet<ResourceLocation>();
        for (var vein : StarterOverworldOreVeins.catalog().definitions()) {
            for (var material : vein.materials().distinctMaterials()) {
                for (String host : List.of("", "deepslate_", "gravel_", "sand_")) {
                    ids.add(ResourceLocation.fromNamespaceAndPath("gt6modern", host + material.value().path() + "_ore"));
                }
            }
        }
        for (var ore : OverworldSmallOres.catalog().definitions()) {
            for (String host : List.of("", "deepslate_", "gravel_", "sand_")) {
                ids.add(ResourceLocation.fromNamespaceAndPath("gt6modern",
                    host + "small_" + ore.primaryMaterial().value().path() + "_ore"));
            }
        }
        for (var family : StarterOreBlockFamilies.entries()) {
            ids.addAll(family.smallOreIds());
        }
        var level = helper.getLevel();
        var player = FakePlayerFactory.getMinecraft(level);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos target = helper.absolutePos(new BlockPos(3, 2, 3));
        level.setBlock(target.below(), Blocks.STONE.defaultBlockState(), 2);
        AABB dropsArea = new AABB(target).inflate(1.5);
        try {
            for (var id : ids) {
                level.getEntitiesOfClass(ItemEntity.class, dropsArea).forEach(ItemEntity::discard);
                var supplier = Gt6Blocks.oreBlocks().get(id);
                if (supplier == null) throw new GameTestAssertException("Missing carrier " + id);
                var block = supplier.get();
                boolean sediment = id.getPath().startsWith("gravel_") || id.getPath().startsWith("sand_");
                Item toolItem = sediment ? Items.DIAMOND_SHOVEL : Items.DIAMOND_PICKAXE;
                for (int fortune : new int[] { 0, 3 }) {
                    for (boolean silkTouch : new boolean[] { false, true }) {
                        level.getEntitiesOfClass(ItemEntity.class, dropsArea).forEach(ItemEntity::discard);
                        ItemStack tool = new ItemStack(toolItem);
                        if (fortune > 0) {
                            tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                                .getOrThrow(Enchantments.FORTUNE), fortune);
                        }
                        if (silkTouch) {
                            tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                                .getOrThrow(Enchantments.SILK_TOUCH), 1);
                        }
                        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
                        level.setBlock(target, block.defaultBlockState(), 2);
                        List<ItemStack> expected = expectedDrops(id, target, block, fortune, silkTouch);
                        // ServerPlayerGameMode is the player's real survival harvest
                        // path: it applies the loaded gt6modern:small_ore_drop global
                        // loot modifier for D147 small-ore carriers and the untouched
                        // D008 self-drop table otherwise, including tool eligibility
                        // and the generated loot table.
                        if (!player.gameMode.destroyBlock(target) || !level.getBlockState(target).isAir()) {
                            throw new GameTestAssertException(
                                "Player could not mine " + id + " fortune " + fortune + " silk " + silkTouch);
                        }
                        List<ItemStack> actual = new ArrayList<>();
                        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, dropsArea)) {
                            actual.add(entity.getItem().copy());
                        }
                        if (!matches(expected, actual)) {
                            throw new GameTestAssertException(
                                "Expected " + dump(expected) + " for " + id + " fortune " + fortune
                                    + " silk " + silkTouch + " but got " + dump(actual));
                        }
                    }
                }
            }
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            level.getEntitiesOfClass(ItemEntity.class, dropsArea).forEach(ItemEntity::discard);
        }
        helper.succeed();
    }

    /**
     * Expected drops for one carrier, resolved independently of any
     * production access seam. Non-small carriers keep the exact one self-drop
     * contract; D147 {@link SmallOreCarriers} entries derive the expected
     * stacks from {@link SmallOreDrops#compute} at fortune 0 and no silk
     * touch, resolving item identity directly against the item registry. A
     * carrier whose primary crushed item is absent falls back to one
     * self-drop; an absent optional host dust is omitted.
     */
    private static List<ItemStack> expectedDrops(
        ResourceLocation id, BlockPos target, net.minecraft.world.level.block.Block block,
        int fortune, boolean silkTouch) {
        SmallOreCarriers.Carrier carrier = SmallOreCarriers.carriers().get(id);
        if (carrier == null) {
            return List.of(new ItemStack(block.asItem()));
        }
        List<ItemStack> expected = new ArrayList<>();
        for (SmallOreDrops.Drop drop : SmallOreDrops.compute(
            SmallOreDropModifier.spec(carrier),
            MaterialId.gt6Modern(carrier.materialPath()),
            target.getX(),
            target.getY(),
            target.getZ(),
            fortune,
            silkTouch
        )) {
            ItemStack stack = resolveFormItem(drop);
            if (stack == null) {
                if (expected.isEmpty()) {
                    return List.of(new ItemStack(block.asItem()));
                }
                continue;
            }
            assertOrdinaryGemIdentity(drop, stack);
            expected.add(stack);
        }
        if (expected.isEmpty()) {
            throw new GameTestAssertException("No expected drops for " + id);
        }
        return expected;
    }

    /**
     * Independent vanilla identity assertion for the five ordinary gems.
     * Other forms, tiers and legendary drops keep the ordinary resolver
     * result untouched.
     */
    private static void assertOrdinaryGemIdentity(SmallOreDrops.Drop drop, ItemStack stack) {
        if (!drop.form().value().path().equals("gem")) {
            return;
        }
        Item expectedItem;
        switch (drop.material().value().path()) {
            case "diamond" -> expectedItem = Items.DIAMOND;
            case "emerald" -> expectedItem = Items.EMERALD;
            case "coal" -> expectedItem = Items.COAL;
            case "lapis" -> expectedItem = Items.LAPIS_LAZULI;
            case "nether_quartz" -> expectedItem = Items.QUARTZ;
            default -> {
                return;
            }
        }
        if (stack.getItem() != expectedItem
            || stack.has(org.gt6modern.neoforge.registration.Gt6DataComponents.MATERIAL_ID.get())) {
            throw new GameTestAssertException(
                "Ordinary gem " + drop.material().value().path() + " resolved to " + stack);
        }
    }

    /**
     * Resolves one {@link SmallOreDrops.Drop} to an expected stack. Resolution
     * order is: (1) canonical vanilla item binding via
     * {@link org.gt6modern.core.content.CatalogMaterialBindings#vanillaItem};
     * (2) a directly registered
     * {@code gt6modern:<material>_<form>} item, guarded by
     * {@code containsKey} so the registry's default AIR fallback is never
     * accepted; (3) a supported catalog component form created through
     * {@link org.gt6modern.neoforge.item.MaterialFormStacks#create}. Returns
     * null when no representation exists, never AIR.
     */
    private static ItemStack resolveFormItem(SmallOreDrops.Drop drop) {
        String formPath = drop.form().value().path();
        var vanilla = org.gt6modern.core.content.CatalogMaterialBindings.vanillaItem(
            drop.material(), formPath);
        if (vanilla.isPresent()) {
            var namespaced = vanilla.get();
            ResourceLocation vanillaId = ResourceLocation.fromNamespaceAndPath(
                namespaced.namespace(), namespaced.path());
            if (BuiltInRegistries.ITEM.containsKey(vanillaId)) {
                Item item = BuiltInRegistries.ITEM.get(vanillaId);
                return new ItemStack(item, drop.count());
            }
        }
        String path = drop.material().value().path() + "_" + formPath;
        ResourceLocation itemId =
            ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, path);
        if (BuiltInRegistries.ITEM.containsKey(itemId)) {
            Item item = BuiltInRegistries.ITEM.get(itemId);
            return new ItemStack(item, drop.count());
        }
        MaterialId catalogMaterial = org.gt6modern.core.content.CatalogMaterialBindings.catalogId(drop.material());
        String catalogForm = org.gt6modern.core.content.CatalogFormVocabulary.catalogPath(formPath);
        if (org.gt6modern.core.content.CompleteContentCatalog.loadDefault()
            .supports(catalogMaterial, catalogForm)) {
            try {
                return org.gt6modern.neoforge.item.MaterialFormStacks.create(
                    drop.material(), formPath, drop.count());
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
        return null;
    }

    /**
     * Exact aggregate-multiplicity comparison by
     * {@link ItemStack#isSameItemSameComponents}: an actual stack may consume
     * outstanding counts across several matching expected entries, so split
     * or merged stacks of identical item and components are accepted.
     * Rejects any actual remainder after consuming, and any expected
     * remainder after all actual stacks, i.e. underdrops, overcounts,
     * missing stacks, mismatched components and extras. Does not mutate the
     * given stacks.
     */
    private static boolean matches(List<ItemStack> expected, List<ItemStack> actual) {
        int[] required = new int[expected.size()];
        for (int i = 0; i < expected.size(); i++) {
            required[i] = expected.get(i).getCount();
        }
        for (ItemStack stack : actual) {
            int remaining = stack.getCount();
            for (int i = 0; i < expected.size() && remaining > 0; i++) {
                if (required[i] > 0 && ItemStack.isSameItemSameComponents(stack, expected.get(i))) {
                    int used = Math.min(required[i], remaining);
                    required[i] -= used;
                    remaining -= used;
                }
            }
            if (remaining > 0) {
                return false;
            }
        }
        for (int outstanding : required) {
            if (outstanding > 0) {
                return false;
            }
        }
        return true;
    }

    private static String dump(List<ItemStack> stacks) {
        List<String> parts = new ArrayList<>();
        for (ItemStack stack : stacks) {
            parts.add(stack.getCount() + "x" + stack.getItem());
        }
        return parts.toString();
    }
}
