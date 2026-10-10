// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.authlib.GameProfile;
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.CompleteTransportCatalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04FluidPipeBundleCraftingGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static ItemStack item(String id) {
        Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (it == null || it == net.minecraft.world.item.Items.AIR) {
            throw new IllegalStateException("missing item " + id);
        }
        return new ItemStack(it);
    }

    private static void assertGridEmpty(GameTestHelper helper, CraftingMenu menu, String ctx) {
        for (int i = 0; i < 9; i++) {
            ItemStack s = menu.getSlot(i + 1).getItem();
            if (!s.isEmpty()) {
                throw new IllegalStateException(
                        ctx + ": grid slot " + i + " not empty, got " + s);
            }
        }
    }

    private static void assertInventoryEmpty(GameTestHelper helper, ServerPlayer player, String ctx) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (!s.isEmpty()) {
                throw new IllegalStateException(
                        ctx + ": player inventory slot " + i + " not empty, got " + s);
            }
        }
    }

    private static boolean sameIdentity(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_fluid_pipe_bundle_crafting")
    public void quadrupleBundleCraftingChains(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        net.minecraft.core.BlockPos tableAbs = helper.absolutePos(
                new net.minecraft.core.BlockPos(0, 0, 0));
        ServerPlayer player = new FakePlayer(level,
                new GameProfile(UUID.randomUUID(), "quadruple-test"));
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().instabuild = false;
        player.getAbilities().mayBuild = true;
        if (player.isCreative() || player.getAbilities().instabuild) {
            throw new IllegalStateException("test player must be non-creative");
        }
        level.setBlockAndUpdate(tableAbs, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(Vec3.atCenterOf(tableAbs).add(0, 0.5, 0));
        CraftingMenu menu = new CraftingMenu(0, player.getInventory(),
                ContainerLevelAccess.create(level, tableAbs));
        player.containerMenu = menu;

        try {
            List<TransportCatalogEntry> quads = new ArrayList<>();
            for (TransportCatalogEntry e :
                    CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE)) {
                if ("quadruple".equals(e.variant())) {
                    quads.add(e);
                }
            }
            if (quads.size() != 40) {
                throw new IllegalStateException(
                        "expected 40 quadruple fluid pipe entries, got " + quads.size());
            }

            for (TransportCatalogEntry quad : quads) {
                String materialPath = quad.materialId().value().path();

                String packId = "gt6modern:fluid_pipe_bundle/quadruple/" + materialPath;
                Optional<RecipeHolder<?>> packOpt = level.getRecipeManager()
                        .byKey(ResourceLocation.parse(packId));
                if (packOpt.isEmpty()) {
                    throw new IllegalStateException("missing recipe " + packId);
                }

                String unpackId = "gt6modern:fluid_pipe_bundle/unpack_quadruple/" + materialPath;
                Optional<RecipeHolder<?>> unpackOpt = level.getRecipeManager()
                        .byKey(ResourceLocation.parse(unpackId));
                if (unpackOpt.isEmpty()) {
                    throw new IllegalStateException("missing recipe " + unpackId);
                }

                TransportCatalogEntry medium = CompleteTransportCatalog.loadDefault()
                        .find(TransportKind.FLUID_PIPE, quad.materialId(), "medium")
                        .orElseThrow(() -> new IllegalStateException(
                                "missing medium fluid pipe for material " + materialPath));

                ItemStack quadItem = item(quad.id().toString());
                ItemStack mediumItem = item(medium.id().toString());

                // ---- Pack: 4x medium -> 1x quadruple via real survival CraftingMenu ----
                menu.setCarried(ItemStack.EMPTY);
                ItemStack mediumSlot = mediumItem.copy();
                mediumSlot.setCount(1);
                menu.getSlot(1).set(mediumSlot.copy());
                menu.getSlot(2).set(mediumSlot.copy());
                menu.getSlot(4).set(mediumSlot.copy());
                menu.getSlot(5).set(mediumSlot.copy());

                menu.clicked(0, 0, ClickType.PICKUP, player);
                ItemStack craftedQuad = menu.getCarried().copy();

                if (sameIdentity(quadItem, craftedQuad) && craftedQuad.getCount() == 1) {
                    // expected identity/count
                } else {
                    throw new IllegalStateException("pack result mismatch for " + materialPath
                            + ": expected " + quadItem + " got " + craftedQuad);
                }
                if (!sameIdentity(quadItem, craftedQuad)) {
                    throw new IllegalStateException("pack result identity mismatch for "
                            + materialPath + ": expected " + quadItem + " got " + craftedQuad);
                }
                if (craftedQuad.getCount() != 1) {
                    throw new IllegalStateException("pack result count mismatch for "
                            + materialPath + ": got " + craftedQuad.getCount());
                }
                assertGridEmpty(helper, menu, "pack " + materialPath);

                // Take carried quad for next input.
                menu.setCarried(ItemStack.EMPTY);
                ItemStack quadSlot = craftedQuad.copy();
                menu.getSlot(9).set(quadSlot);

                // ---- Unpack: 1x quadruple -> 4x medium via real survival CraftingMenu ----
                menu.clicked(0, 0, ClickType.PICKUP, player);
                ItemStack craftedMedium = menu.getCarried().copy();

                ItemStack expectedMedium = mediumItem.copy();
                expectedMedium.setCount(4);
                if (!sameIdentity(expectedMedium, craftedMedium)) {
                    throw new IllegalStateException("unpack result identity mismatch for "
                            + materialPath + ": expected " + expectedMedium
                            + " got " + craftedMedium);
                }
                if (craftedMedium.getCount() != 4) {
                    throw new IllegalStateException("unpack result count mismatch for "
                            + materialPath + ": got " + craftedMedium.getCount());
                }
                assertGridEmpty(helper, menu, "unpack " + materialPath);
                assertInventoryEmpty(helper, player, "unpack " + materialPath);

                menu.setCarried(ItemStack.EMPTY);
            }

            assertGridEmpty(helper, menu, "final");
            if (!menu.getCarried().isEmpty()) {
                throw new IllegalStateException(
                        "final cursor not empty: " + menu.getCarried());
            }
            assertInventoryEmpty(helper, player, "final");
        } finally {
            player.closeContainer();
            player.containerMenu = player.inventoryMenu;
        }
        helper.succeed();
    }
}
