// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.block.SurfaceRockVariant;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Natural-block fixtures exercise real harvest, paid crafting, fuel smelting and hand forming. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02HandFormingSurvivalGameTests {
    static final String TEMPLATE = B02ToolManufacturingGameTests.TEMPLATE;
    static final String ANVIL = "gt6modern:machine/tool_machine/32025";

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void naturalMaterialsReachPaidIronWrenchCurvedPlateAndRing(GameTestHelper helper) {
        Chain chain = new Chain(helper);
        chain.acquire(112, 21);
        chain.scrapStorage();
        chain.stoneHammer();
        // Craft the first Stone anvil before making any Iron tool. Its recipe consumes no Iron.
        int ironBefore = chain.count(Items.IRON_INGOT);
        chain.newAnvil();
        check(chain.count(Items.IRON_INGOT) == ironBefore, "Stone anvil imposed an Iron gate");
        chain.ironHammer();
        chain.inventoryRoundTrip();
        for (int i = 0; i < 7; i++) chain.plate();
        check(chain.count(item("gt6modern:form_plate")) == 7, "seven paid plates were not manufactured");
        chain.form("plate", "plate_curved", Direction.NORTH, .5, 0);
        chain.knife();
        chain.file();
        chain.inventoryRoundTrip();
        chain.rod();
        chain.form("stick", "ring", Direction.NORTH, .25, 2);
        chain.wrench();
        chain.useWrench();
        check(chain.count(Items.IRON_INGOT) == 0, "21 acquired Iron ingots were not consumed exactly");
        check(chain.count(Items.STONE) == 0 && chain.anvils == 16 && chain.operations == 16,
            "each successful operation must consume a newly crafted seven-Stone anvil");
        check(chain.count(item(ANVIL)) == 0, "exhausted anvils were returned as reusable blocks");
        check(chain.count(item("gt6modern:form_plate_curved")) == 1 && chain.count(item("gt6modern:form_ring")) == 1,
            "finished Iron forms were lost");
        check(chain.damage("file") == 400 && chain.damage("knife") == 100 && chain.damage("wrench") == 100,
            "manufactured tools did not retain their actual paid wear");
        check(chain.damage("hardhammer") == 8000
            && ToolItemStateAdapter.read(chain.table.inventory().getStackInSlot(0)).orElseThrow().damage() == 800,
            "the complete chain did not preserve exact Iron/Stone hammer costs");
        check(chain.scrapTotal("stone") == chain.stoneDebris && chain.stoneDebris >= 768 && chain.stoneDebris <= 1008
            && chain.scrapTotal("iron") == chain.ironDebris && chain.ironDebris >= 0 && chain.ironDebris <= 65,
            "all sixteen anvils and recipe scraps must remain in physical storage");
        check(chain.count(item("gt6modern:form_scrap_gt")) == 0 && chain.scrapChests.size() == 3,
            "paid storage must hold all scraps without exceeding player capacity");
        helper.succeed();
    }

    static final class Chain {
        final GameTestHelper helper;
        final ServerPlayer player;
        final ToolCraftingTableBlockEntity table;
        ToolCraftingTableMenu menu;
        final BlockPos anvilPos;
        int anvils;
        int operations;
        int stoneDebris;
        int ironDebris;
        final List<ChestBlockEntity> scrapChests = new ArrayList<>();

        Chain(GameTestHelper helper) {
            this.helper = helper;
            player = B02CraftingResultSelectionGameTests.realPlayer(helper);
            player.getInventory().clearContent();
            player.getInventory().selected = 8;
            var fixture = B02ToolManufacturingGameTests.table(helper, player);
            table = fixture.table(); menu = fixture.menu();
            anvilPos = helper.absolutePos(new BlockPos(5, 2, 3));
            check(!player.isCreative() && !player.isSpectator() && player.getActiveEffects().isEmpty(),
                "fixture must be an unbuffed real Survival player");
        }

        void acquire(int stone, int iron) {
            // These are placed natural resource fixtures, not a claim of worldgen/fresh-world progression.
            // The GT table is an existing consumer fixture; all resources below come from ordinary operations.
            for (int i = 0; i < 8; i++) harvest(Blocks.OAK_LOG, Items.AIR);
            for (int i = 0; i < 8; i++) {
                var grid = grid(); grid.set(0, take(Items.OAK_LOG, 1)); give(craft("minecraft:oak_planks", grid));
            }
            for (int i = 0; i < 4; i++) {
                var grid = grid(); grid.set(0, take(Items.OAK_PLANKS, 1)); grid.set(3, take(Items.OAK_PLANKS, 1));
                give(craft("minecraft:stick", grid));
            }
            pickaxe(Items.OAK_PLANKS, "minecraft:wooden_pickaxe");
            for (int i = 0; i < 6; i++) harvest(Blocks.STONE, Items.WOODEN_PICKAXE);
            for (int i = 0; i < 2; i++) pickaxe(Items.COBBLESTONE, "minecraft:stone_pickaxe");
            for (int i = 0; i < stone + 8; i++) harvest(Blocks.STONE, Items.STONE_PICKAXE);
            int coal = (stone + iron + 7) / 8;
            for (int i = 0; i < coal; i++) harvest(Blocks.COAL_ORE, Items.STONE_PICKAXE);
            for (int i = 0; i < iron; i++) harvest(Blocks.IRON_ORE, Items.STONE_PICKAXE);
            var grid = grid();
            for (int slot : new int[]{0, 1, 2, 3, 5, 6, 7, 8}) grid.set(slot, take(Items.COBBLESTONE, 1));
            ItemStack furnace = craft("minecraft:furnace", grid);
            var furnacePos = helper.absolutePos(new BlockPos(1, 2, 4));
            place(furnace, furnacePos);
            var owner = (FurnaceBlockEntity) helper.getLevel().getBlockEntity(furnacePos);
            owner.setItem(1, take(Items.COAL, coal));
            smelt(owner, Items.COBBLESTONE, Items.STONE, stone);
            smelt(owner, Items.RAW_IRON, Items.IRON_INGOT, iron);
            check(count(Items.STONE) == stone && count(Items.IRON_INGOT) == iron,
                "real furnace did not supply the exact acquired resources");
            for (int attempt = 0; count(Items.FLINT) == 0 && attempt < 256; attempt++) {
                // Gravel drops are retained; every attempt is an ordinary loot-table roll without Fortune.
                harvest(Blocks.GRAVEL, Items.AIR);
            }
            check(count(Items.FLINT) > 0, "bounded natural gravel harvest did not yield Flint");
        }

        void scrapStorage() {
            // Scrap stacks hold only18: 16 anvils can yield1008 Stone plus up to65 Iron scraps.
            // Three paid single chests give81 real slots, without removing drops or enlarging stacks.
            int before = count(Items.OAK_PLANKS);
            for (int i = 0; i < 10; i++) harvest(Blocks.OAK_LOG, Items.AIR);
            for (int i = 0; i < 10; i++) {
                var grid = grid(); grid.set(0, take(Items.OAK_LOG, 1)); give(craft("minecraft:oak_planks", grid));
            }
            check(count(Items.OAK_PLANKS) == before + 20, "source log crafting must pay two planks per log");
            for (var relative : List.of(new BlockPos(1, 2, 5), new BlockPos(3, 2, 5), new BlockPos(3, 2, 1))) {
                var grid = grid();
                for (int slot : new int[]{0, 1, 2, 3, 5, 6, 7, 8}) grid.set(slot, take(Items.OAK_PLANKS, 1));
                var pos = helper.absolutePos(relative);
                place(craft("minecraft:chest", grid), pos);
                var chest = (ChestBlockEntity) helper.getLevel().getBlockEntity(pos);
                check(chest.getContainerSize() == 27 && chest.isEmpty(), "paid chest must start with27 empty slots");
                scrapChests.add(chest);
            }
            check(count(Items.OAK_PLANKS) == before + 20 - 24 && count(Items.CHEST) == 0,
                "three placed chests must consume24 actual planks");
        }

        private void storeScraps() {
            if (scrapChests.isEmpty()) return; // The one-operation lifecycle cases need no extra storage.
            int stone = scrapTotal("stone"), iron = scrapTotal("iron");
            for (var chest : scrapChests) {
                check(player.getMainHandItem().isEmpty(), "storage interaction would overwrite a carried item");
                use(chest.getBlockPos(), Direction.UP, .5);
                check(player.containerMenu instanceof ChestMenu, "crafted chest did not open its native menu");
                var chestMenu = (ChestMenu) player.containerMenu;
                check(chestMenu.getContainer() == chest && chestMenu.stillValid(player), "wrong or inaccessible chest");
                for (var slot : chestMenu.slots) {
                    if (slot.container == player.getInventory() && slot.getItem().is(item("gt6modern:form_scrap_gt")))
                        chestMenu.clicked(slot.index, 0, ClickType.QUICK_MOVE, player);
                }
                check(chestMenu.getCarried().isEmpty(), "scrap transfer left an unaccounted cursor stack");
                player.closeContainer();
                for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                    var stack = chest.getItem(slot);
                    check(stack.isEmpty() || (stack.is(item("gt6modern:form_scrap_gt"))
                        && stack.getMaxStackSize() == 18 && stack.getCount() <= 18), "scrap storage exceeded source stack limit");
                }
            }
            check(scrapTotal("stone") == stone && scrapTotal("iron") == iron,
                "native chest transfers changed material totals");
            check(count(item("gt6modern:form_scrap_gt")) == 0, "paid chest capacity cannot hold all actual scraps");
        }

        int scrapTotal(String material) {
            int total = materialCount("scrap_gt", material);
            for (var chest : scrapChests) for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                var stack = chest.getItem(slot);
                if (stack.is(item("gt6modern:form_scrap_gt"))
                    && ("gt6modern:" + material).equals(stack.get(Gt6DataComponents.MATERIAL_ID.get()))) total += stack.getCount();
            }
            return total;
        }

        private void pickaxe(Item head, String recipe) {
            var grid = grid();
            for (int slot : new int[]{0, 1, 2}) grid.set(slot, take(head, 1));
            for (int slot : new int[]{4, 7}) grid.set(slot, take(Items.STICK, 1));
            give(craft(recipe, grid));
        }

        private void harvest(Block block, Item tool) {
            var pos = helper.absolutePos(new BlockPos(1, 2, 1));
            helper.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            helper.getLevel().setBlockAndUpdate(pos, block.defaultBlockState());
            check(player.getMainHandItem().isEmpty(), "harvest would overwrite a carried item");
            if (tool != Items.AIR) player.setItemInHand(InteractionHand.MAIN_HAND, take(tool, 1));
            player.setPos(pos.getCenter().add(2, 0, 0));
            check(player.gameMode.destroyBlock(pos), "Survival harvest failed: " + block);
            check(helper.getLevel().getBlockState(pos).isAir(), "harvest did not remove its natural fixture");
            stowHand();
            collect(pos);
        }

        private void smelt(FurnaceBlockEntity furnace, Item input, Item output, int count) {
            for (int left = count; left > 0;) {
                int amount = Math.min(left, 64);
                furnace.setItem(0, take(input, amount));
                var pos = furnace.getBlockPos();
                // Drive the real furnace ticker with real fuel; do not write progress, timers or outputs.
                for (int tick = 0; tick < amount * 200 + 2 && furnace.getItem(2).getCount() < amount; tick++)
                    AbstractFurnaceBlockEntity.serverTick(helper.getLevel(), pos,
                        helper.getLevel().getBlockState(pos), furnace);
                check(furnace.getItem(0).isEmpty() && furnace.getItem(2).is(output)
                    && furnace.getItem(2).getCount() == amount, "paid furnace conversion failed: " + input);
                give(furnace.removeItemNoUpdate(2));
                left -= amount;
            }
        }

        void stoneHammer() {
            ItemStack rocks = ItemStack.EMPTY;
            var relative = new BlockPos(1, 2, 1);
            helper.setBlock(relative.below(), Blocks.STONE);
            for (int i = 0; i < 6; i++) {
                helper.setBlock(relative, Gt6Blocks.SURFACE_ROCK.get().stateForVariant(SurfaceRockVariant.STONE_ROCK));
                helper.useBlock(relative, player);
                helper.assertBlockNotPresent(Gt6Blocks.SURFACE_ROCK.get(), relative);
            }
            rocks = take(item("gt6modern:form_rock_gt"), 6);
            check("gt6modern:stone".equals(rocks.get(Gt6DataComponents.MATERIAL_ID.get())), "surface fixture supplied wrong material");
            var grid = grid();
            for (int slot : new int[]{0, 1, 3, 4, 6, 7}) grid.set(slot, rocks.split(1));
            grid.set(5, take(Items.STICK, 1));
            give(craft("gt6modern:b02/stone_hardhammer", grid));
            check(damage("hardhammer") == 0, "new Stone hammer was already worn");
        }

        void ironHammer() {
            var grid = grid();
            for (int slot : new int[]{0, 1, 3, 4, 6, 7}) grid.set(slot, take(Items.IRON_INGOT, 1));
            grid.set(5, take(item("gt6modern:standalone_tool_hardhammer"), 1));
            give(craft("gt6modern:b02/iron_hammer_head", grid));
            // Keep the actual worn Stone hammer in a separate physical table storage slot.
            table.inventory().setStackInSlot(0, take(item("gt6modern:standalone_tool_hardhammer"), 1));
            grid = grid(); grid.set(0, take(item("gt6modern:form_tool_head_hammer"), 1)); grid.set(8, take(Items.STICK, 1));
            give(craft("gt6modern:b02/iron_hardhammer", grid));
            assertTool("hardhammer", "iron", "wood", 25600, 0);
        }

        void newAnvil() {
            long before = damage("hardhammer");
            var grid = grid();
            for (int slot : new int[]{0, 1, 2, 4, 6, 7, 8}) grid.set(slot, take(Items.STONE, 1));
            grid.set(3, take(item("gt6modern:standalone_tool_hardhammer"), 1));
            give(craft("gt6modern:b02/stone_anvil", grid));
            if (count(item("gt6modern:standalone_tool_hardhammer")) > 0)
                check(damage("hardhammer") == before + 400, "anvil manufacture did not pay400 hammer wear");
            anvils++;
        }

        void placeAnvil() {
            if (count(item(ANVIL)) == 0) newAnvil();
            place(take(item(ANVIL), 1), anvilPos);
            check(anvilSave().getLong("durability") == 10000, "crafted anvil did not start with source10000 durability");
        }

        void plate() {
            placeAnvil();
            insert(take(Items.IRON_INGOT, 1), .25);
            insert(take(Items.IRON_INGOT, 1), .75);
            strike("ingot_double", Direction.UP, .5, 0);
            form("ingot_double", "plate", Direction.UP, .5, 9);
        }

        void form(String from, String to, Direction face, double x, int maximumScraps) {
            placeAnvil(); insert(take(item("gt6modern:form_" + from), 1), .25);
            strike(to, face, x, maximumScraps);
        }

        void insert(ItemStack stack, double x) {
            check(player.getMainHandItem().isEmpty(), "insert would replace a carried stack");
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            use(anvilPos, Direction.UP, x);
            check(player.getMainHandItem().isEmpty(), "anvil rejected its actual derived input");
        }

        void strike(String form, Direction face, double x, int maximumScraps) {
            int before = materialCount(form, "iron");
            int ironScraps = scrapTotal("iron");
            int stoneScraps = scrapTotal("stone");
            long paid = damage("hardhammer");
            player.setItemInHand(InteractionHand.MAIN_HAND, take(item("gt6modern:standalone_tool_hardhammer"), 1));
            // NORTH anvil facing makes x=.5 the large bend and x<.5 the small bend.
            check(helper.getLevel().getBlockState(anvilPos).getValue(HorizontalDirectionalBlock.FACING) == Direction.NORTH,
                "anvil placement orientation differs from target fixture");
            use(anvilPos, face, x);
            stowHand(); collect(anvilPos);
            check(helper.getLevel().getBlockState(anvilPos).isAir(), "successful Stone anvil operation did not exhaust it");
            check(materialCount(form, "iron") == before + 1, "anvil did not return exactly one Iron " + form);
            int debris = scrapTotal("stone") - stoneScraps;
            check(debris >= 48 && debris <= 63, "Stone anvil must drop48..63 actual Stone scraps");
            int partial = scrapTotal("iron") - ironScraps;
            check(partial >= 0 && partial <= maximumScraps, "recipe scraps exceeded independent per-item chance bound");
            check(damage("hardhammer") == paid + 100, "4096-work source recipe must return10000 action work and charge100");
            check(player.getActiveEffects().isEmpty(), "unexpected haste/fatigue altered source operation cost");
            stoneDebris += debris; ironDebris += partial;
            storeScraps();
            operations++;
        }

        void knife() {
            var grid = grid(); grid.set(0, take(Items.STICK, 1)); grid.set(1, take(Items.FLINT, 1));
            give(craft("gt6modern:b02/flint_knife", grid));
            assertTool("knife", "flint", "wood", 4800, 0);
        }
        void file() {
            var grid = grid(); grid.set(1, take(item("gt6modern:form_plate"), 1));
            grid.set(4, take(item("gt6modern:form_plate"), 1)); grid.set(5, take(item("gt6modern:standalone_tool_knife"), 1));
            give(craft("gt6modern:b02/iron_file_head", grid));
            check(damage("knife") == 100, "file head did not pay100 knife wear");
            inventoryRoundTrip();
            grid = grid(); grid.set(0, take(item("gt6modern:form_tool_head_file"), 1)); grid.set(8, take(Items.STICK, 1));
            give(craft("gt6modern:b02/iron_file", grid));
            assertTool("file", "iron", "wood", 25600, 0);
        }
        void rod() {
            var grid = grid(); grid.set(0, take(Items.IRON_INGOT, 1)); grid.set(4, take(item("gt6modern:standalone_tool_file"), 1));
            ItemStack rod = craft("gt6modern:b02/iron_stick", grid);
            check(rod.getCount() == 1, "one ingot must not become two file-produced rods"); give(rod);
        }
        void wrench() {
            var grid = grid();
            for (int slot : new int[]{0, 2, 4, 7}) grid.set(slot, take(item("gt6modern:form_plate"), 1));
            long before = damage("hardhammer"); grid.set(1, take(item("gt6modern:standalone_tool_hardhammer"), 1));
            give(craft("gt6modern:b02/iron_wrench", grid));
            check(damage("hardhammer") == before + 400, "wrench did not pay400 hammer wear");
            assertTool("wrench", "iron", "iron", 25600, 0);
        }

        void useWrench() {
            var pos = helper.absolutePos(new BlockPos(5, 2, 5));
            // Explicit downstream consumer fixture; acquisition of the axle belongs to B03.
            helper.getLevel().setBlockAndUpdate(pos, Gt6Blocks.catalogTransportBlocks().get(
                ResourceLocation.parse("gt6modern:transport/rotational_axle/24810")).get().defaultBlockState());
            var axle = (CatalogTransportBlockEntity) helper.getLevel().getBlockEntity(pos);
            check(axle.axleRuntime().connections() == 0, "axle fixture must start disconnected");
            player.setItemInHand(InteractionHand.MAIN_HAND, take(item("gt6modern:standalone_tool_wrench"), 1));
            var before = player.getMainHandItem().copy();
            player.setGameMode(GameType.ADVENTURE); use(pos, Direction.EAST, 1);
            check(axle.axleRuntime().connections() == 0 && ItemStack.matches(before, player.getMainHandItem()),
                "permission-denied wrench operation changed tool or axle");
            player.setGameMode(GameType.SURVIVAL); use(pos, Direction.EAST, 1);
            check(axle.axleRuntime().connections() == (1 << Direction.EAST.ordinal()),
                "manufactured wrench did not change exactly one real connection");
            stowHand(); assertTool("wrench", "iron", "iron", 25600, 100);
        }

        ItemStack craft(String recipeId, List<ItemStack> grid) {
            menu = B02CraftingResultSelectionGameTests.open(helper, player, table);
            var recipe = (CraftingRecipe) helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(recipeId)).orElseThrow().value();
            var input = CraftingInput.of(3, 3, grid);
            check(recipe.matches(input, helper.getLevel()), "native source pattern rejected: " + recipeId);
            var expected = recipe.assemble(input, helper.getLevel().registryAccess());
            for (int i = 0; i < 9; i++) {
                check(table.inventory().getStackInSlot(21 + i).isEmpty(), "unspent crafting input overwritten");
                table.inventory().setStackInSlot(21 + i, grid.get(i));
            }
            menu.broadcastChanges();
            for (int i = 0; i < menu.matchingResultCount() && !ItemStack.matches(menu.getSlot(33).getItem(), expected); i++)
                check(menu.clickMenuButton(player, menu.resultRequest(ToolCraftingTableMenu.NEXT_RESULT)), "D177 selection failed");
            check(ItemStack.matches(menu.getSlot(33).getItem(), expected), "required recipe output not selectable");
            check(menu.clickMenuButton(player, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT)), "legal D177 TAKE rejected");
            var output = menu.getCarried().copy(); menu.setCarried(ItemStack.EMPTY);
            check(ItemStack.matches(output, expected), "transaction changed native recipe output");
            for (int i = 0; i < 9; i++) give(table.inventory().extractItem(21 + i, 64, false));
            menu.broadcastChanges();
            menu.clickMenuButton(player, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
            check(menu.getCarried().isEmpty(), "empty paid grid duplicated output");
            return output;
        }

        void place(ItemStack stack, BlockPos pos) {
            check(stack.getItem() instanceof BlockItem && stack.getCount() == 1, "placement requires one actual crafted BlockItem");
            check(helper.getLevel().getBlockState(pos).isAir(), "placement would overwrite a fixture");
            helper.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            player.setPos(pos.getCenter().add(2, 0, 0)); player.setYRot(0); player.setXRot(0);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, .5, 0), Direction.UP, pos.below(), false);
            check(((BlockItem) stack.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit)).consumesAction(),
                "crafted block placement rejected");
            check(player.getMainHandItem().isEmpty(), "Survival placement did not consume one crafted block");
        }
        void use(BlockPos pos, Direction face, double x) {
            player.setPos(pos.getCenter().add(2, 0, 0));
            var hit = new BlockHitResult(new Vec3(pos.getX() + x,
                pos.getY() + (face == Direction.UP ? 1 : face == Direction.DOWN ? 0 : .5),
                pos.getZ() + (face == Direction.NORTH ? 0 : .5)), face, pos, false);
            player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        }
        net.minecraft.nbt.CompoundTag anvilSave() {
            return helper.getLevel().getBlockEntity(anvilPos).saveWithoutMetadata(helper.getLevel().registryAccess())
                .getCompound("gt6modern_tool_anvil");
        }
        void inventoryRoundTrip() {
            var before = player.getInventory().save(new ListTag());
            player.getInventory().clearContent(); player.getInventory().load(before.copy());
            check(before.equals(player.getInventory().save(new ListTag())), "actual manufactured inventory changed across save/load");
        }
        void collect(BlockPos pos) {
            for (var drop : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1))) {
                give(drop.getItem().copy()); drop.discard();
            }
        }
        void stowHand() {
            var held = player.getMainHandItem(); player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); give(held);
        }
        void give(ItemStack stack) {
            if (stack.isEmpty()) return;
            check(player.getInventory().add(stack) && stack.isEmpty(), "acquired inventory overflowed");
            // Keep the interaction hand vacant without enlarging the real36-slot inventory.
            // The long chain stores its actual scrap drops in paid chests after every operation.
            if (!player.getMainHandItem().isEmpty()) {
                var held = player.getMainHandItem(); player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                boolean moved = false;
                for (int slot = 0; slot < 36; slot++) if (slot != 8 && player.getInventory().getItem(slot).isEmpty()) {
                    player.getInventory().setItem(slot, held); moved = true; break;
                }
                check(moved, "no physical slot for the acquired item");
            }
        }
        ItemStack take(Item item, int amount) {
            ItemStack taken = ItemStack.EMPTY;
            for (int slot = 0; slot < 36 && amount > 0; slot++) {
                var stack = player.getInventory().getItem(slot);
                if (!stack.is(item)) continue;
                if (!taken.isEmpty() && !ItemStack.isSameItemSameComponents(taken, stack)) continue;
                var part = player.getInventory().removeItem(slot, Math.min(amount, stack.getCount()));
                amount -= part.getCount();
                if (taken.isEmpty()) taken = part; else taken.grow(part.getCount());
            }
            check(amount == 0, "missing naturally acquired item: " + BuiltInRegistries.ITEM.getKey(item));
            return taken;
        }
        int count(Item item) {
            return player.getInventory().items.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
        }
        int materialCount(String form, String material) {
            return player.getInventory().items.stream().filter(stack -> stack.is(item("gt6modern:form_" + form))
                && ("gt6modern:" + material).equals(stack.get(Gt6DataComponents.MATERIAL_ID.get())))
                .mapToInt(ItemStack::getCount).sum();
        }
        long damage(String tool) {
            return player.getInventory().items.stream().filter(stack -> stack.is(item("gt6modern:standalone_tool_" + tool)))
                .map(stack -> ToolItemStateAdapter.read(stack).orElseThrow().damage()).findFirst().orElseThrow();
        }
        void assertTool(String tool, String primary, String secondary, long maximum, long damage) {
            var stack = take(item("gt6modern:standalone_tool_" + tool), 1);
            var state = ToolItemStateAdapter.read(stack).orElseThrow();
            check(state.primaryMaterialId().toString().equals("gt6modern:" + primary)
                && state.secondaryMaterialId().toString().equals("gt6modern:" + secondary)
                && state.maximumDurability() == maximum && state.damage() == damage && state.mode().equals(tool),
                "manufactured tool material/durability/mode differs: " + tool);
            give(stack);
        }
    }
    static Item item(String id) { return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)); }
    static List<ItemStack> grid() { return new ArrayList<>(java.util.Collections.nCopies(9, ItemStack.EMPTY)); }
    static void check(boolean value, String message) { B02ToolManufacturingGameTests.require(value, message); }
}
