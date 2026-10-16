// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

/** Real datapack tags and survival result-taking; fixture inputs do not prove B02 manufacture. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04CoverRecipeCompletionGameTests {
    private static final String[] MATERIALS = {"tin_alloy", "steel_galvanized", "aluminium",
        "stainless_steel", "chromium", "titanium", "iridium"};
    private static final int[] CONDUCTORS = {28116, 28066, 28366, 28716, 29016, 29266, 29800};

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_cover_recipes")
    public static void robot_native_tiers_consume_real_parts_and_accept_higher_circuits(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (int tier = 0; tier <= 6; tier++) {
                for (int circuit = Math.max(1, tier); circuit <= 6; circuit++) {
                    var c = item("gt6modern:transport/" + (tier < 6 ? "electric_cable/" : "electric_wire/") + CONDUCTORS[tier]);
                    var m = cover(12000 + tier); var s = form("stick", MATERIALS[tier]);
                    var menu = open(f);
                    List<ItemStack> grid = List.of(c.copy(), c.copy(), c.copy(), m.copy(), s.copy(), m.copy(),
                        cover(12060 + tier), cover(30300 + circuit), s.copy());
                    for (int slot = 0; slot < 9; slot++) menu.getSlot(slot + 1).set(grid.get(slot));
                    require(menu.getSlot(0).getItem().is(cover(12080 + tier).getItem()), "live circuit substitution tier " + tier);
                    // Changing a valid cached grid must immediately invalidate its output.
                    menu.getSlot(8).set(cover(12060));
                    require(menu.getSlot(0).getItem().isEmpty(), "non-circuit invalidates cached output");
                    menu.getSlot(8).set(cover(30300 + circuit));
                    take(f, menu, 12080 + tier);
                    for (int slot = 1; slot <= 9; slot++) require(menu.getSlot(slot).getItem().isEmpty(), "one input per robot slot consumed");
                    f.actor.closeContainer();
                }
            }
            for (int meta = 12087; meta <= 12089; meta++) require(f.level.getRecipeManager().byKey(
                ResourceLocation.parse("gt6modern:b04/robot_arm_cover/" + meta)).isEmpty(), "unsupported high-tier acquisition remains absent");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_cover_recipes")
    public static void retriever_real_circuit_substitution_consumption_and_fresh_reset(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (int circuit = 3; circuit <= 6; circuit++) {
                var menu = open(f);
                List<ItemStack> grid = List.of(form("plate_curved", "electrum"), cover(12061), form("plate_curved", "electrum"),
                    cover(30300 + circuit), cover(1023), cover(30300 + circuit));
                for (int slot = 0; slot < 6; slot++) menu.getSlot(slot + 1).set(grid.get(slot));
                require(menu.getSlot(0).getItem().is(cover(1031).getItem()), "live circuit3 higher-tier acceptance");
                menu.getSlot(4).set(cover(30302));
                require(menu.getSlot(0).getItem().isEmpty(), "T2 cannot satisfy T3");
                menu.getSlot(4).set(cover(30300 + circuit));
                take(f, menu, 1031);
                for (int slot = 1; slot <= 9; slot++) require(menu.getSlot(slot).getItem().isEmpty(), "retriever inputs consumed");
                var configured = cover(1031);
                configured.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                    net.minecraft.network.chat.Component.literal("Configured"));
                menu.getSlot(1).set(configured);
                require(!menu.getSlot(0).getItem().has(net.minecraft.core.component.DataComponents.CUSTOM_NAME), "reset uses fresh fixed output");
                take(f, menu, 1031);
                require(menu.getSlot(1).getItem().isEmpty(), "reset consumes one cover");
                f.actor.closeContainer();
            }
        }
        helper.succeed();
    }

    private static CraftingMenu open(Fixture f) {
        var table = f.table();
        f.actor.setPos(net.minecraft.world.phys.Vec3.atCenterOf(table).add(0, 0, 1.5));
        f.actor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        require(use(f.actor, table, Direction.SOUTH).consumesAction()
            && f.actor.containerMenu instanceof CraftingMenu, "ordinary workbench opens");
        return (CraftingMenu) f.actor.containerMenu;
    }
    private static void take(Fixture f, CraftingMenu menu, int meta) {
        menu.clicked(0, 0, ClickType.PICKUP, f.actor);
        require(menu.getCarried().is(cover(meta).getItem()) && menu.getCarried().getCount() == 1, "one actual cover output");
        menu.setCarried(ItemStack.EMPTY);
    }
    private static ItemStack form(String form, String material) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }
}
