// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.gametest.GameTestPlayers;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Real survival workbench acquisition diagnosis, with registered legal parts and tools as fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03GasBurningBoxAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id, String material, String pipeKind, int largePipe, int wrongSize) {}
    private static final List<Source> SOURCES = List.of(
        new Source(1602, "bronze", "fluid_pipe", 26123, 26120),
        new Source(1611, "arsenic_copper", "item_pipe", 25353, 25352),
        new Source(1612, "arsenic_bronze", "item_pipe", 25378, 25377),
        new Source(1603, "invar", "fluid_pipe", 26403, 26400),
        new Source(1604, "steel", "fluid_pipe", 26143, 26140),
        new Source(1605, "chromium", "fluid_pipe", 26283, 26280),
        new Source(1606, "titanium", "fluid_pipe", 26183, 26180),
        new Source(1610, "netherite", "fluid_pipe", 26663, 26660),
        new Source(1607, "tungsten", "fluid_pipe", 26203, 26200),
        new Source(1608, "tungstensteel", "fluid_pipe", 26223, 26220),
        new Source(1609, "tantalum_hafnium_carbide", "fluid_pipe", 26643, 26640)
    );

    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void gasBurningBoxRegularSourceAcquisition(GameTestHelper helper) {
        diagnose(helper, false);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=300)
    public void gasBurningBoxDenseSourceAcquisition(GameTestHelper helper) {
        diagnose(helper, true);
    }

    private static void diagnose(GameTestHelper helper, boolean dense) {
        var player = GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().instabuild = false;
        var table = helper.absolutePos(new BlockPos(1,1,1));
        helper.getLevel().setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1,0,0));
        player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0,.5,0), Direction.UP, table, false));
        require(player.containerMenu instanceof CraftingMenu, "actual survival workbench missing");
        var menu = (CraftingMenu) player.containerMenu;
        var boilerPlate = form("bronze", "plate_double");
        var boiler = List.of(ItemStack.EMPTY, boilerPlate, ItemStack.EMPTY, boilerPlate, tool(player,"iron_wrench"),
            boilerPlate, boilerPlate, tool(player,"iron_hardhammer"), boilerPlate);
        require("PASS".equals(probe(player, menu, "machine/boiler_tank/1202", boiler, Map.of(4,800,7,400))),
            "paid boiler control missing");
        var missing = new ArrayList<String>();
        for (var source : SOURCES) {
            int target = source.id() + (dense ? 50 : 0);
            var solid = solidGrid(player, source, dense);
            require("PASS".equals(probe(player,menu,"machine/burning_box_generator/" + (target-500),solid,Map.of(4,800))),
                "paid corresponding solid control failed " + (target-500));
            var legal = gasGrid(player, source, dense);
            reject(player,menu,legal,0,form("copper",dense ? "plate_quintuple" : "plate"),target,"wrong-own-metal");
            reject(player,menu,legal,1,form("copper",dense ? "plate_double" : "plate_dense"),target,"wrong-copper-thickness");
            reject(player,menu,legal,6,new ItemStack(Items.BRICK),target,"brick-item-not-block");
            if (dense) {
                reject(player,menu,legal,7,transport(source.pipeKind(),source.wrongSize()),target,"wrong-pipe-size");
                var wrongMaterial = source.id() == 1602 ? SOURCES.get(4) : SOURCES.getFirst();
                reject(player,menu,legal,7,transport(wrongMaterial.pipeKind(),wrongMaterial.largePipe()),target,"wrong-pipe-metal");
                if (source.id() == 1602) reject(player,menu,legal,7,transport("rotational_axle",24812),target,"large-axle-not-pipe");
            } else {
                reject(player,menu,legal,7,form("copper","plate_curved"),target,"wrong-curved-metal");
            }
            rejectLiquidShape(player,menu,source,dense,target);
            String status = probe(player,menu,"machine/burning_box_generator/" + target,legal,Map.of(4,800));
            System.out.println("B03_GAS_ACQUISITION id=" + target + " material=" + source.material()
                + " dense=" + dense + " inner=" + (dense ? source.pipeKind()+"/"+source.largePipe() : "plate_curved")
                + " result=" + status);
            if (!"PASS".equals(status)) missing.add(target + ":" + status);
        }
        player.closeContainer();
        require(missing.isEmpty(), "legal source gas burning-box acquisition absent or conflicting with paid solid controls: " + missing);
        helper.succeed();
    }

    private static List<ItemStack> solidGrid(ServerPlayer player, Source source, boolean dense) {
        var own = form(source.material(),dense ? "plate_quintuple" : "plate");
        var copper = form("copper",dense ? "plate_dense" : "plate_double");
        var brick = new ItemStack(Items.BRICKS);
        return List.of(own,copper,own,own,tool(player,"iron_wrench"),own,brick,brick,brick);
    }
    private static List<ItemStack> gasGrid(ServerPlayer player, Source source, boolean dense) {
        var own = form(source.material(),dense ? "plate_quintuple" : "plate");
        var copper = form("copper",dense ? "plate_dense" : "plate_double");
        var inside = dense ? transport(source.pipeKind(),source.largePipe()) : form(source.material(),"plate_curved");
        var brick = new ItemStack(Items.BRICKS);
        return List.of(own,copper,own,brick,tool(player,"iron_wrench"),brick,brick,inside,brick);
    }
    private static void rejectLiquidShape(ServerPlayer player,CraftingMenu menu,Source source,boolean dense,int id) {
        var own = form(source.material(),dense ? "plate_quintuple" : "plate");
        var copper = form("copper",dense ? "plate_dense" : "plate_double");
        var inside = dense ? transport(source.pipeKind(),source.largePipe()) : form(source.material(),"plate_curved");
        var brick = new ItemStack(Items.BRICKS);
        var otherGrid=List.of(own,copper,own,inside,tool(player,"iron_wrench"),inside,brick,brick,brick);
        fill(menu,otherGrid);
        var preview=menu.getSlot(0).getItem();
        unchanged(menu,otherGrid,"liquid shape preview "+id);
        var expected=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/"+id));
        require(!preview.is(expected),"liquid source shape incorrectly previewed Gas "+id);
        String observation=preview.isEmpty() ? "NO_PREVIEW" : "OTHER_PREVIEW:"+BuiltInRegistries.ITEM.getKey(preview.getItem());
        if(preview.isEmpty()){
            menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().isEmpty(),"empty liquid shape paid gas "+id);
        }
        unchanged(menu,otherGrid,"liquid shape "+id);
        clear(menu);
        System.out.println("B03_GAS_ACQUISITION_REJECT id="+id+" reason=liquid-shape "+observation+" noGasPayoutNoDebit=true");
    }
    private static String probe(ServerPlayer player, CraftingMenu menu, String path, List<ItemStack> grid, Map<Integer,Integer> costs) {
        fill(menu,grid);
        var expected = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path));
        require(expected != Items.AIR, "registered source host missing " + path);
        var preview = menu.getSlot(0).getItem();
        unchanged(menu,grid,"preview " + path);
        String status;
        if (preview.isEmpty()) {
            menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().isEmpty(), "absent preview paid unexpectedly " + path);
            unchanged(menu,grid,"absent TAKE " + path);
            status = "ABSENT_NO_DEBIT";
        } else if (!preview.is(expected)) {
            status = "OTHER_PREVIEW:" + BuiltInRegistries.ITEM.getKey(preview.getItem());
        } else {
            menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().is(expected) && menu.getCarried().getCount()==1, "wrong payout "+path);
            menu.setCarried(ItemStack.EMPTY);
            for (int i=0; i<9; i++) {
                var remain = menu.getSlot(i+1).getItem();
                if (costs.containsKey(i)) {
                    var old = ToolItemStateAdapter.read(grid.get(i)).orElseThrow();
                    var now = ToolItemStateAdapter.read(remain).orElseThrow();
                    require(remain.is(grid.get(i).getItem()) && remain.getCount()==1
                        && now.equals(old.use(costs.get(i),true).orElseThrow()),"wrong tool payment "+path);
                } else require(remain.isEmpty(),"unpaid component " + path + " slot " + i);
            }
            menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().isEmpty(),"repeat free TAKE "+path);
            status = "PASS";
        }
        clear(menu);
        System.out.println("B03_GAS_WORKBENCH_PROBE path=" + path + " status=" + status);
        return status;
    }
    private static void reject(ServerPlayer player,CraftingMenu menu,List<ItemStack> grid,int slot,ItemStack replacement,
            int id,String reason) {
        var altered = new ArrayList<>(grid);
        altered.set(slot,replacement);
        fill(menu,altered);
        require(menu.getSlot(0).getItem().isEmpty(),"wrong control preview "+id+" "+reason);
        menu.clicked(0,0,ClickType.PICKUP,player);
        require(menu.getCarried().isEmpty(),"wrong control paid "+id+" "+reason);
        unchanged(menu,altered,"wrong control "+id+" "+reason);
        clear(menu);
        System.out.println("B03_GAS_ACQUISITION_REJECT id="+id+" reason="+reason+" noPreviewNoDebit=true");
    }
    private static void fill(CraftingMenu menu, List<ItemStack> grid) {
        for (int i=0; i<9; i++) menu.getSlot(i+1).set(grid.get(i).copy());
    }
    private static void unchanged(CraftingMenu menu,List<ItemStack> grid,String phase) {
        for (int i=0; i<9; i++)
            require(ItemStack.matches(grid.get(i),menu.getSlot(i+1).getItem()),phase+" debited slot "+i);
    }
    private static void clear(CraftingMenu menu) {
        for(int i=0;i<9;i++) menu.getSlot(i+1).set(ItemStack.EMPTY);
    }
    private static ItemStack transport(String kind,int id) {
        var key = ResourceLocation.parse("gt6modern:transport/"+kind+"/"+id);
        var item = BuiltInRegistries.ITEM.get(key);
        require(item != Items.AIR && BuiltInRegistries.ITEM.getKey(item).equals(key),"missing registered transport "+key);
        return new ItemStack(item);
    }
    private static ItemStack form(String material,String form) {
        var stack = MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1);
        require(!stack.isEmpty(),"missing registered form "+material+"/"+form);
        return stack;
    }
    private static ItemStack tool(ServerPlayer player,String name) {
        var level=player.serverLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/"+name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }
    private static void require(boolean condition,String message) {
        if(!condition) throw new GameTestAssertException(message);
    }
}
