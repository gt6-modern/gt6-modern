// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;

/** Actual published recipes, survival result-slot takes and naturally ticking registered fluid pipes. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04PumpCoverAcquisitionGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final String DRUM = "gt6modern:machine/fluid_tank/32067";
    static final String PIPE = "gt6modern:transport/fluid_pipe/26604";
    record Tier(String name, int meta, int motor, int budget, String material) { }
    // Independent literal source facts from MultiItemTechnological L50/L419 and MT.DATA.Electric_T.
    static final List<Tier> PUMPS = List.of(
        new Tier("ULV",12020,12000,250,"tin_alloy"), new Tier("LV",12021,12001,1000,"steel_galvanized"),
        new Tier("MV",12022,12002,4000,"aluminium"), new Tier("HV",12023,12003,16000,"stainless_steel"),
        new Tier("EV",12024,12004,64000,"chromium"), new Tier("IV",12025,12005,256000,"titanium"),
        new Tier("LuV",12026,12006,1024000,"iridium"), new Tier("ZPM",12027,12007,4096000,"osmium_elemental"),
        new Tier("UV",12028,12008,16384000,"trinitanium"), new Tier("PUV1",12029,12009,65536000,"trinaquadalloy"));
    private B04PumpCoverAcquisitionGameTests() { }
    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_pump")
    public static void b04pump_ulv_actual_craft_pipe_and_routing(GameTestHelper h) { tier(h, PUMPS.get(0)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_pump")
    public static void b04pump_lv_actual_craft_pipe_and_routing(GameTestHelper h) { tier(h, PUMPS.get(1)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_pump")
    public static void b04pump_mv_actual_craft_pipe_and_routing(GameTestHelper h) { tier(h, PUMPS.get(2)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_pump")
    public static void b04pump_hv_actual_craft_pipe_and_routing(GameTestHelper h) { tier(h, PUMPS.get(3)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_pump")
    public static void b04pump_ev_actual_craft_pipe_and_routing(GameTestHelper h) { tier(h, PUMPS.get(4)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_pump")
    public static void b04pump_iv_actual_craft_pipe_and_routing(GameTestHelper h) { tier(h, PUMPS.get(5)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_pump")
    public static void b04pump_luv_actual_craft_pipe_and_routing(GameTestHelper h) { tier(h, PUMPS.get(6)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_pump")
    public static void b04pump_zpm_actual_craft_pipe_and_routing(GameTestHelper h) { tier(h, PUMPS.get(7)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_pump")
    public static void b04pump_uv_actual_craft_pipe_and_routing(GameTestHelper h) { tier(h, PUMPS.get(8)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_pump")
    public static void b04pump_puv1_actual_craft_pipe_and_routing(GameTestHelper h) { tier(h, PUMPS.get(9)); }

    private static void tier(GameTestHelper helper, Tier tier) {
        Fixture f = new Fixture(helper);
        BlockPos pos = f.origin;
        f.set(pos, state(PIPE)); f.set(pos.west(), state(DRUM)); f.set(pos.east(), state(DRUM));
        var host = f.level.getBlockEntity(pos);
        var crafted = craftPump(f.actor, f.table(), tier);
        installPump(f.actor, host, Direction.WEST, crafted, tier.meta());
        require(!outward(host, Direction.WEST), "fluid pipe default must be IN");
        var from = fluid(f.level, pos.west(), Direction.EAST);
        var through = fluid(f.level, pos, Direction.UP);
        var to = fluid(f.level, pos.east(), Direction.WEST);
        int total = tier.budget() * 3 + 1;
        Probe[] probe = new Probe[1];
        // Let the actual BE ticker become ready while empty. No transfer is hidden in this wait.
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            boolean[] seeded = {false}; int[] expected = {total};
            probe[0] = new Probe(helper, 61, tick -> {
                if (!seeded[0]) {
                    require(from.fill(new FluidStack(Fluids.WATER, total), IFluidHandler.FluidAction.EXECUTE) == total,
                        "registered source capacity must cover full tier budget"); seeded[0] = true;
                }
                if (Math.floorMod(tick, 20) == 5) expected[0] -= Math.min(tier.budget(), expected[0]);
            }, tick -> {
                require(amount(from) == expected[0], "global phase4/5/6 and budget at tick " + tick + ": " + tier.name());
                require(amount(from) + amount(through) + amount(to) == total, "registered fluid-chain conservation " + tier.name());
            });
        }).thenWaitUntil(() -> probe[0].await()).thenExecute(() -> {
            require(amount(to) > 0, "original pipe routing must deliver to actual downstream Drum");
            var installed = org.gt6modern.neoforge.gametest.GameTestAssertions.present(((SideAttachmentHost)host).attachments().attachment(AttachmentDirections.attachmentSide(Direction.WEST)), "installed pump cover attachment");
            require(installed.id().equals(AttachmentId.gt6Modern("cover_pump_" + tier.meta())), "tier identity survived operation");
        }).thenSucceed();
    }

    static ItemStack craftPump(ServerPlayer actor, BlockPos table, Tier tier) {
        actor.setPos(Vec3.atCenterOf(table).add(0,0,1.5)); actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        require(use(actor, table, Direction.SOUTH).consumesAction() && actor.containerMenu instanceof CraftingMenu,
            "real survival crafting table menu");
        var menu = (CraftingMenu) actor.containerMenu;
        var key = ResourceLocation.parse("gt6modern:b04/pump_cover/" + tier.meta());
        var recipe = actor.serverLevel().getRecipeManager().byKey(key).orElseThrow().value();
        require(recipe instanceof SourceCraftingRecipe shaped && shaped.pattern().equals(List.of("TXO","dPw","OMT"))
            && !shaped.mirrored(), "actual published unmirrored Pump recipe " + key);
        var screw = part("screw",tier.material()); var rotor = part("rotor",tier.material());
        var plate = part("plate_curved",tier.material()); var ring = part("ring","rubber");
        var screwdriver = tool("screwdriver"); var wrench = tool("wrench");
        var motor = item("gt6modern:standalone_multi_item_technological_" + tier.motor());
        var grid = List.of(screw,rotor,ring,screwdriver,plate,wrench,ring,motor,screw);
        for(int i=0;i<9;i++) menu.getSlot(i+1).set(grid.get(i).copy());
        require(menu.getSlot(0).getItem().is(pump(tier.meta()).getItem()), "native matches and assemble");
        for(int slot=1;slot<=9;slot++) {
            var original=menu.getSlot(slot).getItem().copy(); menu.getSlot(slot).set(ItemStack.EMPTY);
            require(menu.getSlot(0).getItem().isEmpty(),"missing Pump ingredient/tool accepted " + slot);
            menu.getSlot(slot).set(original);
        }
        menu.getSlot(5).set(part("plate",tier.material()));
        require(menu.getSlot(0).getItem().isEmpty(),"flat plate must not substitute curved plate"); menu.getSlot(5).set(plate);
        menu.getSlot(8).set(item("gt6modern:standalone_multi_item_technological_" + (tier.motor()==12009?12000:tier.motor()+1)));
        require(menu.getSlot(0).getItem().isEmpty(),"wrong-tier motor accepted"); menu.getSlot(8).set(motor);
        menu.clicked(0,0,ClickType.PICKUP,actor); var result=menu.getCarried().copy();menu.setCarried(ItemStack.EMPTY);
        require(result.is(pump(tier.meta()).getItem()) && result.getCount()==1,"actual result-slot take");
        for(int slot=1;slot<=9;slot++) {
            if(slot==4||slot==6) {
                var original=ToolItemStateAdapter.read(slot==4?screwdriver:wrench).orElseThrow();
                require(ToolItemStateAdapter.read(menu.getSlot(slot).getItem()).orElseThrow()
                    .equals(original.use(slot==4?400:800,true).orElseThrow()),"actual retained tool wear " + slot);
            } else require(menu.getSlot(slot).getItem().isEmpty(),"one real input debit " + slot);
        }
        actor.closeContainer();return result;
    }
    static ItemStack part(String form,String material) { return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1); }
    static ItemStack pump(int meta) { return item("gt6modern:standalone_multi_item_technological_" + meta); }
    static void installPump(ServerPlayer actor, BlockEntity owner, Direction face, ItemStack stack, int meta) {
        actor.setPos(Vec3.atCenterOf(owner.getBlockPos()).add(0,0,1.5)); int before=stack.getCount();
        actor.setItemInHand(InteractionHand.MAIN_HAND,stack);use(actor,owner.getBlockPos(),face);actor.closeContainer();
        require(actor.getMainHandItem().getCount()==before-1,"paid survival install " + meta);
        var installed=((SideAttachmentHost)owner).attachments().attachment(AttachmentDirections.attachmentSide(face)).orElseThrow();
        require(installed.id().equals(AttachmentId.gt6Modern("cover_pump_" + meta)),"exact Pump identity " + meta);
    }
    static IFluidHandler fluid(net.minecraft.server.level.ServerLevel level,BlockPos pos,Direction side) {
        var result=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,side);
        require(result!=null,"real registered fluid capability missing " + pos + "/" + side);return result;
    }
    static int amount(IFluidHandler handler) { int amount=0;for(int i=0;i<handler.getTanks();i++)amount+=handler.getFluidInTank(i).getAmount();return amount; }
}
