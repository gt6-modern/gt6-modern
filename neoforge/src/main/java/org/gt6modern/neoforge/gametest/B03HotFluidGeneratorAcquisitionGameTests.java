// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.*;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.*;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Native paid manufacturing from supplied registered parts. */
@GameTestHolder("gt6modern") @PrefixGameTestTemplate(false)
public final class B03HotFluidGeneratorAcquisitionGameTests {
    private static final int[] IDS={9103,9107,9108,9109,9153,9157,9158,9159};
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public static void allEightExchangersPayPartsAndWrenchThroughActualTake(GameTestHelper helper) {
        var player=GameTestPlayers.create(helper);player.setGameMode(GameType.SURVIVAL);
        var pos=helper.absolutePos(new BlockPos(1,1,1));helper.setBlock(new BlockPos(1,1,1),Blocks.CRAFTING_TABLE);
        var menu=new CraftingMenu(0,player.getInventory(),ContainerLevelAccess.create(helper.getLevel(),pos));player.containerMenu=menu;
        for(int i=0;i<8;i++) for(int repeat=0;repeat<2;repeat++) {
            var grid=grid(i,repeat==1);for(int j=0;j<9;j++)menu.getSlot(j+1).set(grid.get(j));
            require(menu.getSlot(0).getItem().is(item("machine/burning_box_generator/"+IDS[i]).getItem()),"HOT preview missing");
            for(int j=0;j<9;j++)require(ItemStack.matches(grid.get(j),menu.getSlot(j+1).getItem()),"preview payment");
            menu.clicked(0,0,ClickType.PICKUP,player);
            require(menu.getCarried().getCount()==1&&menu.getCarried().is(item("machine/burning_box_generator/"+IDS[i]).getItem()),"HOT TAKE");
            menu.setCarried(ItemStack.EMPTY);
            for(int j=0;j<9;j++) if(j==4) {
                require(ToolItemStateAdapter.read(menu.getSlot(j+1).getItem()).orElseThrow().damage()==800,"wrench wear");
                menu.getSlot(j+1).set(ItemStack.EMPTY);
            } else require(menu.getSlot(j+1).getItem().isEmpty(),"unpaid part");
            menu.clicked(0,0,ClickType.PICKUP,player);require(menu.getCarried().isEmpty(),"replayed TAKE");
        }
        helper.succeed();
    }
    private static List<ItemStack> grid(int i,boolean alternate) {
        String[] casing={"invar",alternate?"tungsten_sintered":"tungsten","tungstensteel","tantalum_hafnium_carbide"};
        var p=part(i<4?"plate":"plate_quadruple","lead");
        var c=part(i<4?"plate_double":"plate_dense",i%4==0&&!alternate?"copper":"annealed_copper");
        var o=item("transport/fluid_pipe/"+(i<4?26101:26103));
        return new ArrayList<>(List.of(p.copy(),c,p.copy(),o.copy(),tool("wrench"),o.copy(),p.copy(),part(i<4?"casing_machine":"casing_machine_quadruple",casing[i%4]),p.copy()));
    }
    private static ItemStack part(String form,String material){return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1);}
    private static ItemStack item(String path){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:"+path)));}
}
