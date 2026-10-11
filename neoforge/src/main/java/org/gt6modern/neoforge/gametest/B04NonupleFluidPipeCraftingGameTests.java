// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.authlib.GameProfile;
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
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.core.transport.CompleteTransportCatalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04NonupleFluidPipeCraftingGameTests {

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

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_nonuple_fluid_pipe_crafting")
    public void nonupleBundleCraftingChains(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        net.minecraft.core.BlockPos tableAbs = helper.absolutePos(
                new net.minecraft.core.BlockPos(0, 0, 0));
        ServerPlayer player = new FakePlayer(level,
                new GameProfile(UUID.randomUUID(), "nonuple-test"));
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
            List<TransportCatalogEntry> nonuples = new ArrayList<>();
            for (TransportCatalogEntry e :
                    CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE)) {
                if ("nonuple".equals(e.variant())) {
                    nonuples.add(e);
                }
            }
            if (nonuples.size() != 40) {
                throw new IllegalStateException(
                        "expected 40 nonuple fluid pipe entries, got " + nonuples.size());
            }

            for (TransportCatalogEntry nonuple : nonuples) {
                String materialPath = nonuple.materialId().value().path();

                String packId = "gt6modern:fluid_pipe_bundle/nonuple/" + materialPath;
                Optional<RecipeHolder<?>> packOpt = level.getRecipeManager()
                        .byKey(ResourceLocation.parse(packId));
                if (packOpt.isEmpty()) {
                    throw new IllegalStateException("missing recipe " + packId);
                }

                String unpackId = "gt6modern:fluid_pipe_bundle/unpack_nonuple/" + materialPath;
                Optional<RecipeHolder<?>> unpackOpt = level.getRecipeManager()
                        .byKey(ResourceLocation.parse(unpackId));
                if (unpackOpt.isEmpty()) {
                    throw new IllegalStateException("missing recipe " + unpackId);
                }

                TransportCatalogEntry small = CompleteTransportCatalog.loadDefault()
                        .find(TransportKind.FLUID_PIPE, nonuple.materialId(), "small")
                        .orElseThrow(() -> new IllegalStateException(
                                "missing small fluid pipe for material " + materialPath));

                ItemStack nonupleItem = item(nonuple.id().toString());
                ItemStack smallItem = item(small.id().toString());

                // ---- Pack: 9x small -> 1x nonuple via real survival CraftingMenu ----
                menu.setCarried(ItemStack.EMPTY);
                ItemStack smallSlot = smallItem.copy();
                smallSlot.setCount(1);
                for (int slot = 0; slot < 9; slot++) {
                    menu.getSlot(slot + 1).set(smallSlot.copy());
                }

                menu.clicked(0, 0, ClickType.PICKUP, player);
                ItemStack craftedNonuple = menu.getCarried().copy();

                if (!sameIdentity(nonupleItem, craftedNonuple)) {
                    throw new IllegalStateException("pack result identity mismatch for "
                            + materialPath + ": expected " + nonupleItem + " got " + craftedNonuple);
                }
                if (craftedNonuple.getCount() != 1) {
                    throw new IllegalStateException("pack result count mismatch for "
                            + materialPath + ": got " + craftedNonuple.getCount());
                }
                assertGridEmpty(helper, menu, "pack " + materialPath);

                // Take carried nonuple for next input.
                menu.setCarried(ItemStack.EMPTY);
                ItemStack nonupleSlot = craftedNonuple.copy();
                menu.getSlot(9).set(nonupleSlot);

                // ---- Unpack: 1x nonuple -> 9x small via real survival CraftingMenu ----
                menu.clicked(0, 0, ClickType.PICKUP, player);
                ItemStack craftedSmall = menu.getCarried().copy();

                ItemStack expectedSmall = smallItem.copy();
                expectedSmall.setCount(9);
                if (!sameIdentity(expectedSmall, craftedSmall)) {
                    throw new IllegalStateException("unpack result identity mismatch for "
                            + materialPath + ": expected " + expectedSmall
                            + " got " + craftedSmall);
                }
                if (craftedSmall.getCount() != 9) {
                    throw new IllegalStateException("unpack result count mismatch for "
                            + materialPath + ": got " + craftedSmall.getCount());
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
