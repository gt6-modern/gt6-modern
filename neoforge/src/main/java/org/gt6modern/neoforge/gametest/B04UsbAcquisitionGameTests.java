// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;

/** Real generated recipes and survival result-slot transactions; supplied parts are not B02 manufacture. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04UsbAcquisitionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String[] MATERIALS = {"aluminium", "stainless_steel", "chromium", "titanium"};
    private static final int[] WIRES = {28700, 29000, 29250, 29800};
    private static final int[] CABLES = {28716, 29016, 29266, 29800};
    private static final String[] RECORDS = {"13", "cat", "blocks", "chirp", "far", "mall", "mellohi", "stal", "strad", "ward", "11", "wait"};

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_usb_acquisition")
    public void allFourteenSourceRecipesConsumeOnceAndReturnWornTools(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (Case c : cases()) f.craft(c, grid(c, c.tier + 3, "13"));
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_usb_acquisition")
    public void circuitThreeThroughSixAcceptHigherTiersAndRejectLowerTiers(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (Case c : cases()) {
                if (!c.kind.equals("stick") && !c.kind.equals("hdd") && !c.kind.equals("hdd_switch")) continue;
                int required = c.kind.equals("hdd_switch") ? 3 : c.tier + 3;
                // Frozen native catalog has circuits 1–6; circuit7/8 tags are intentionally empty.
                for (int supplied = required; supplied <= 6; supplied++) f.craft(c, grid(c, supplied, "13"));
                f.reject(c, grid(c, required - 1, "13"), "lower circuit tier");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_usb_acquisition")
    public void allOriginalTwelveDiscsCraftAllFourDrivesAndNewerDiscsDoNot(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (int tier = 0; tier < 4; tier++) {
                Case c = new Case("hdd", tier);
                for (String disc : RECORDS) f.craft(c, grid(c, tier + 3, disc));
                for (String disc : new String[] {"pigstep", "otherside", "5", "relic", "creator", "creator_music_box", "precipice"})
                    f.reject(c, grid(c, tier + 3, disc), "post-source disc " + disc);
                var materialRecord = grid(c, tier + 3, "13");
                materialRecord.set(4, new ItemStack(Items.PAPER));
                f.reject(c, materialRecord, "ordinary non-disc input");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "b04_usb_acquisition")
    public void eachRecipeRejectsEveryWrongSlotWithoutConsumingInputsOrTools(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (Case c : cases()) {
                for (int slot = 0; slot < 9; slot++) {
                    var invalid = grid(c, c.tier + 3, "13");
                    invalid.set(slot, new ItemStack(Items.STONE));
                    f.reject(c, invalid, "wrong ingredient slot " + slot);
                }
                var invalidTool = grid(c, c.tier + 3, "13");
                int screwdriver = c.kind.equals("stick") || c.kind.equals("cable") ? 2 : c.kind.equals("hdd") ? 3 : 7;
                invalidTool.set(screwdriver, tool("file"));
                f.reject(c, invalidTool, "usable wrong-role tool");
            }
        }
        helper.succeed();
    }

    private record Case(String kind, int tier) {
        String name() { return kind.endsWith("switch") ? kind : kind + "_" + (tier + 1); }
        String output() {
            return switch (kind) {
                case "stick" -> technological(32001 + tier);
                case "cable" -> technological(32011 + tier);
                case "hdd" -> technological(32021 + tier);
                case "usb_switch" -> "gt6modern:machine/computer/19000";
                case "hdd_switch" -> "gt6modern:machine/computer/19001";
                default -> throw new IllegalArgumentException(kind);
            };
        }
    }
    private static List<Case> cases() {
        var result = new ArrayList<Case>();
        for (int tier = 0; tier < 4; tier++) for (String kind : List.of("stick", "cable", "hdd")) result.add(new Case(kind, tier));
        result.add(new Case("usb_switch", 0)); result.add(new Case("hdd_switch", 0)); return result;
    }
    // Independent literal source grids: MultiItemTechnological 796–822; Loader_MultiTileEntities 1132–1133.
    private static List<ItemStack> grid(Case c, int circuit, String record) {
        String pattern = switch (c.kind) {
            case "stick", "cable" -> "xWdPCPTCT";
            case "hdd" -> "PLTdRWTCP";
            case "usb_switch" -> "UPUTMTUdU";
            case "hdd_switch" -> "CPCTMTUdU";
            default -> throw new IllegalArgumentException(c.kind);
        };
        String material = c.kind.endsWith("switch") ? "steel_galvanized" : MATERIALS[c.tier];
        var result = new ArrayList<ItemStack>();
        for (char symbol : pattern.toCharArray()) result.add(switch (symbol) {
            case 'x' -> tool("wirecutter");
            case 'd' -> tool("screwdriver");
            case 'P' -> c.kind.endsWith("switch") ? item(technological(30503)) : form("plate", material);
            case 'T' -> form("screw", material);
            case 'M' -> form("casing_machine", material);
            case 'U' -> item(technological(32013));
            case 'L' -> item(technological(11001));
            case 'R' -> item("minecraft:music_disc_" + record);
            case 'W' -> c.kind.equals("hdd") ? item(technological(32011 + c.tier)) : conductor(WIRES[c.tier], false);
            case 'C' -> c.kind.equals("cable") ? conductor(CABLES[c.tier], c.tier != 3) : item(technological(30300 + circuit));
            default -> throw new IllegalArgumentException("unbound source symbol " + symbol);
        });
        return result;
    }
    private static ItemStack conductor(int id, boolean cable) { return item("gt6modern:transport/" + (cable ? "electric_cable/" : "electric_wire/") + id); }
    private static String technological(int id) { return "gt6modern:standalone_multi_item_technological_" + id; }
    private static ItemStack form(String form, String material) { return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1); }
    private static ItemStack tool(String form) {
        ItemStack result = item("gt6modern:standalone_tool_" + form);
        ToolItemStateAdapter.write(result, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100_000, 5_000, 0, 0, 0, "default"));
        return result;
    }
    private static ItemStack item(String id) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        require(item != Items.AIR, "unregistered fixture ingredient " + id); return new ItemStack(item);
    }

    private static final class Fixture implements AutoCloseable {
        private final GameTestHelper helper;
        private final BlockPos table;
        private final FakePlayer player;
        Fixture(GameTestHelper helper) {
            this.helper = helper; table = helper.absolutePos(new BlockPos(1, 2, 1));
            require(helper.getLevel().getBlockState(table).isAir(), "crafting fixture collision");
            helper.getLevel().setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
            player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "usb-acquire"));
            player.setGameMode(GameType.SURVIVAL); player.getAbilities().instabuild = false; player.getAbilities().mayBuild = true;
            player.setPos(Vec3.atCenterOf(table).add(0, 0, -1));
        }
        private CraftingMenu open(Case c, List<ItemStack> grid) {
            var recipe = helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b04/usb_switch/" + c.name())).orElseThrow();
            require(recipe.value() instanceof SourceCraftingRecipe, "missing official generated recipe " + c.name());
            require(ItemStack.isSameItemSameComponents(recipe.value().getResultItem(helper.getLevel().registryAccess()), item(c.output())),
                "wrong generated result " + c.name());
            var menu = new CraftingMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), table));
            player.containerMenu = menu;
            for (int slot = 0; slot < 9; slot++) menu.getSlot(slot + 1).set(grid.get(slot).copy());
            return menu;
        }
        void craft(Case c, List<ItemStack> grid) {
            var menu = open(c, grid);
            try {
                menu.clicked(0, 0, ClickType.PICKUP, player);
                require(menu.getCarried().getCount() == 1 && ItemStack.isSameItemSameComponents(menu.getCarried(), item(c.output())),
                    c.name() + " did not craft exactly one fresh output");
                for (int slot = 0; slot < 9; slot++) {
                    var actual = menu.getSlot(slot + 1).getItem();
                    var state = ToolItemStateAdapter.read(grid.get(slot));
                    if (state.isPresent()) {
                        var expected = grid.get(slot).copy();
                        ToolItemStateAdapter.write(expected, state.get().use(400, true).orElseThrow());
                        require(actual.getCount() == 1 && ItemStack.isSameItemSameComponents(actual, expected),
                            c.name() + " did not return exactly one tool with exactly 400 wear at " + slot);
                        require(ToolItemStateAdapter.read(grid.get(slot)).orElseThrow().damage() == 5_000, "fixture tool alias changed");
                    } else require(actual.isEmpty(), c.name() + " failed to consume ingredient " + slot);
                }
                require(player.getInventory().isEmpty(), c.name() + " duplicated output/remainder into inventory");
                var after = snapshot(menu);
                menu.setCarried(ItemStack.EMPTY);
                menu.clicked(0, 0, ClickType.PICKUP, player);
                require(menu.getCarried().isEmpty(), c.name() + " replay minted output without ingredients");
                unchanged(menu, after, c.name() + " replay");
            } finally { clear(menu); }
        }
        void reject(Case c, List<ItemStack> grid, String reason) {
            var menu = open(c, grid);
            try {
                require(menu.getSlot(0).getItem().isEmpty(), c.name() + " accepted " + reason);
                menu.clicked(0, 0, ClickType.PICKUP, player);
                require(menu.getCarried().isEmpty() && player.getInventory().isEmpty(), c.name() + " rejected grid produced output");
                unchanged(menu, grid, c.name() + " " + reason);
            } finally { clear(menu); }
        }
        private void clear(CraftingMenu menu) {
            menu.setCarried(ItemStack.EMPTY);
            for (int slot = 1; slot <= 9; slot++) menu.getSlot(slot).set(ItemStack.EMPTY);
            player.closeContainer(); player.getInventory().clearContent();
        }
        @Override public void close() {
            player.closeContainer(); player.getInventory().clearContent(); player.discard();
            helper.getLevel().removeBlock(table, false);
        }
    }
    private static List<ItemStack> snapshot(CraftingMenu menu) {
        var result = new ArrayList<ItemStack>();
        for (int slot = 1; slot <= 9; slot++) result.add(menu.getSlot(slot).getItem().copy()); return result;
    }
    private static void unchanged(CraftingMenu menu, List<ItemStack> expected, String context) {
        for (int slot = 0; slot < 9; slot++) require(ItemStack.matches(menu.getSlot(slot + 1).getItem(), expected.get(slot)),
            context + " mutated input slot " + slot);
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
