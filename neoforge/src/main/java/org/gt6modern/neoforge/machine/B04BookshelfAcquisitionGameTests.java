// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;

/** Supplies only vanilla planks and registered tools; actual survival menu creates every shelf. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04BookshelfAcquisitionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final List<String> WOODS = List.of("oak","spruce","birch","jungle","acacia","dark_oak");

    @GameTest(template=TEMPLATE, timeoutTicks=160, batch="b04_bookshelf_acquisition")
    public static void sixSourceRecipesCraftThroughSurvivalMenuAndPlaceRealTwentyEightSlotShelves(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            var tools = new LinkedHashMap<Integer,ItemStack>();
            tools.put(4,tool("saw")); tools.put(5,tool("file")); tools.put(6,tool("softhammer"));
            for (int species = 0; species < 6; species++) {
                String wood = WOODS.get(species);
                String resultId = "gt6modern:machine/storage_item/" + (species == 0 ? "7000226" : 7000+species);
                f.set(f.table,Blocks.CRAFTING_TABLE.defaultBlockState());
                f.actor.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                require(f.click(f.table,Direction.SOUTH).consumesAction(),"table use failed");
                require(f.actor.containerMenu instanceof CraftingMenu,"not actual survival CraftingMenu");
                CraftingMenu menu = (CraftingMenu)f.actor.containerMenu;
                var holder = f.level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b04/bookshelf/"+wood)).orElseThrow();
                require(holder.value() instanceof SourceCraftingRecipe,"source recipe missing "+wood);
                SourceCraftingRecipe recipe = (SourceCraftingRecipe)holder.value();
                require(recipe.pattern().equals(List.of("PPP","sfr","PPP")) && !recipe.mirrored(),"source shape/mirror drift");
                ItemStack planks = item("minecraft:"+wood+"_planks"); planks.setCount(6);
                for (int slot : List.of(1,2,3,7,8,9)) menu.getSlot(slot).set(planks.split(1));
                tools.forEach((slot,stack)->menu.getSlot(slot).set(stack.copy()));
                require(planks.isEmpty(),"source does not supply exactly six planks");
                require(menu.getSlot(0).getItem().is(item(resultId).getItem()),"native result missing "+wood);
                // Actual menu negatives, never recipe.assemble-only evidence.
                ItemStack plank = menu.getSlot(1).getItem().copy();
                menu.getSlot(1).set(item("minecraft:"+WOODS.get((species+1)%6)+"_planks"));
                require(menu.getSlot(0).getItem().isEmpty(),"mixed species accepted");
                menu.getSlot(1).set(plank);
                for (int slot : List.of(4,5,6)) {
                    ItemStack saved = menu.getSlot(slot).getItem().copy();
                    menu.getSlot(slot).set(ItemStack.EMPTY);
                    require(menu.getSlot(0).getItem().isEmpty(),"missing tool accepted at "+slot);
                    menu.getSlot(slot).set(saved);
                }
                menu.getSlot(4).set(tools.get(6).copy()); menu.getSlot(6).set(tools.get(4).copy());
                require(menu.getSlot(0).getItem().isEmpty(),"unapproved mirror accepted");
                menu.getSlot(4).set(tools.get(4).copy()); menu.getSlot(6).set(tools.get(6).copy());
                menu.clicked(0,0,ClickType.PICKUP,f.actor);
                ItemStack crafted = menu.getCarried().copy(); menu.setCarried(ItemStack.EMPTY);
                require(crafted.getCount()==1 && crafted.is(item(resultId).getItem()),"native result take failed");
                for (int slot=1;slot<=9;slot++) {
                    ItemStack remainder = menu.getSlot(slot).getItem();
                    if (tools.containsKey(slot)) {
                        ItemStack expected = tools.get(slot).copy();
                        long wear = slot==4 ? 100 : slot==5 ? 400 : 800;
                        ToolItemStateAdapter.write(expected,ToolItemStateAdapter.read(expected).orElseThrow().use(wear,true).orElseThrow());
                        require(remainder.getCount()==1 && ItemStack.isSameItemSameComponents(expected,remainder),"tool remainder/components drift");
                        tools.put(slot,remainder.copy()); menu.getSlot(slot).set(ItemStack.EMPTY);
                    } else require(remainder.isEmpty(),"plank was not consumed once");
                }
                f.actor.closeContainer();
                f.set(f.target,Blocks.AIR.defaultBlockState()); f.set(f.target.below(),Blocks.STONE.defaultBlockState());
                f.actor.setPos(Vec3.atCenterOf(f.target).add(0,0,2)); f.actor.setYRot(0); f.actor.setXRot(0);
                f.actor.setItemInHand(InteractionHand.MAIN_HAND,crafted);
                require(f.click(f.target.below(),Direction.UP).consumesAction(),"crafted shelf could not place");
                require(f.actor.getMainHandItem().isEmpty(),"placement did not consume acquired shelf");
                require(f.level.getBlockEntity(f.target) instanceof MachineBlockEntity,"missing machine BE");
                var machine = (MachineBlockEntity)f.level.getBlockEntity(f.target);
                require(machine.bookshelf()!=null,"acquired product not real bookshelf runtime");
                var automation = f.level.getCapability(Capabilities.ItemHandler.BLOCK,f.target,Direction.UP);
                require(automation!=null && automation.getSlots()==28,"runtime lacks28 real item slots");
                require(automation.insertItem(27,new ItemStack(Items.ENCHANTED_BOOK),false).isEmpty(),"last slot missing");
                require(machine.bookshelf().enchantPowerBonus()==2/12f,"actual runtime consumer weight mismatch");
                require(automation.extractItem(27,1,false).is(Items.ENCHANTED_BOOK),"last slot extract failed");
                f.actor.setPos(Vec3.atCenterOf(f.target).add(0,0,-2));
                f.actor.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BOOK));
                require(f.click(f.target,Direction.NORTH).consumesAction(),"acquired shelf did not accept face interaction");
                require(f.actor.getMainHandItem().isEmpty(),"face interaction did not insert the book");
                require(f.actor.containerMenu==f.actor.inventoryMenu,"actual shelf use unexpectedly opened GUI");
                int returnedBooks=0;
                for(int slot=0;slot<28;slot++) {
                    ItemStack returned=automation.extractItem(slot,1,false);
                    if(returned.is(Items.BOOK))returnedBooks+=returned.getCount();
                    else require(returned.isEmpty(),"unexpected acquired shelf content");
                }
                require(returnedBooks==1,"actual face click failed item conservation");
                require(item(resultId).getMaxStackSize()==(species==0 ? 64 : 16),"legacy/new stack compatibility drift");
                f.set(f.target,Blocks.AIR.defaultBlockState());
                f.actor.setPos(Vec3.atCenterOf(f.table).add(0,0,2));
            }
            require(ToolItemStateAdapter.read(tools.get(4)).orElseThrow().damage()==5_600,"six saw crafts wear");
            require(ToolItemStateAdapter.read(tools.get(5)).orElseThrow().damage()==7_400,"six file crafts wear");
            require(ToolItemStateAdapter.read(tools.get(6)).orElseThrow().damage()==9_800,"six soft-hammer crafts wear");
            helper.succeed();
        }
    }

    private static ItemStack tool(String role) {
        ItemStack stack=item("gt6modern:standalone_tool_"+role);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern(role.equals("softhammer") ? "rubber" : "steel"),MaterialId.gt6Modern("spruce"),
            100_000,5_000,0,0,0,"default"));
        stack.set(DataComponents.CUSTOM_NAME,Component.literal("Bookshelf acquisition "+role));
        return stack;
    }
    private static ItemStack item(String id) {
        ItemStack stack=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        require(!stack.isEmpty(),"unregistered input "+id); return stack;
    }
    private static void require(boolean value,String reason) { if(!value)throw new GameTestAssertException(reason); }

    private static final class Fixture implements AutoCloseable {
        final ServerLevel level; final ServerPlayer actor; final BlockPos table,target;
        final Map<BlockPos,BlockState> original=new LinkedHashMap<>();
        Fixture(GameTestHelper helper) {
            level=helper.getLevel();table=helper.absolutePos(new BlockPos(2,2,2));target=table.east(2);
            var cookie=CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(),"b04-bookshelf"),false);
            actor=new ServerPlayer(level.getServer(),level,cookie.gameProfile(),cookie.clientInformation());
            Connection connection=new Connection(PacketFlow.SERVERBOUND);new EmbeddedChannel(connection);
            new ServerGamePacketListenerImpl(level.getServer(),connection,actor,cookie);
            actor.setGameMode(GameType.SURVIVAL);actor.setPos(Vec3.atCenterOf(table).add(0,0,2));
            require(actor.getClass()==ServerPlayer.class && !actor.isCreative(),"ordinary survival player required");
        }
        void set(BlockPos pos,BlockState state){original.putIfAbsent(pos,level.getBlockState(pos));level.setBlockAndUpdate(pos,state);}
        net.minecraft.world.InteractionResult click(BlockPos pos,Direction side) {
            Vec3 hit=Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.5));
            return actor.gameMode.useItemOn(actor,level,actor.getMainHandItem(),InteractionHand.MAIN_HAND,new BlockHitResult(hit,side,pos,false));
        }
        @Override public void close() {
            actor.containerMenu.setCarried(ItemStack.EMPTY);
            if(actor.containerMenu!=actor.inventoryMenu)actor.closeContainer();
            actor.getInventory().clearContent();actor.connection.getConnection().disconnect(Component.literal("Bookshelf test complete"));actor.discard();
            var positions=new java.util.ArrayList<>(original.keySet());
            for(int i=positions.size()-1;i>=0;i--)level.setBlockAndUpdate(positions.get(i),original.get(positions.get(i)));
        }
    }
}
