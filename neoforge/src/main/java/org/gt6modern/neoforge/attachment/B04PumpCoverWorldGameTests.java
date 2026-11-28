// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.gt6modern.neoforge.attachment.B04ConveyorCoverAcquisitionGameTests.*;
import static org.gt6modern.neoforge.attachment.B04PumpCoverAcquisitionGameTests.*;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.gt6modern.neoforge.machine.FluidTapHost;
import org.gt6modern.neoforge.machine.FluidTapTransactionalSource;
import org.gt6modern.neoforge.registration.Gt6Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/** Pump consumer evidence must run through placed hosts, never direct runtime.tick calls. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04PumpCoverWorldGameTests {
    private static final String TEMPLATE = B04PumpCoverAcquisitionGameTests.TEMPLATE;
    private B04PumpCoverWorldGameTests() { }

    @GameTest(template=TEMPLATE, timeoutTicks=240, batch="b04_pump")
    public static void b04pump_actual_electric_mixer_consumes_inbound_water_and_exports_produced_ricewater(GameTestHelper helper) {
        Fixture f=new Fixture(helper); var pos=f.origin;
        var host=f.machine(pos,"gt6modern:machine/basic_processing/20351");
        f.set(pos.west(),state(DRUM));f.set(pos.below(),state(DRUM));
        var rice=item("gt6modern:standalone_multi_item_food_12007");
        var index=UniversalProcessingRecipeManager.instance().index(f.level.registryAccess());
        var input=new ItemStackRecipeAdapter().toRecipeInput(rice,f.level.registryAccess()).orElseThrow();
        var selected=index.find(StarterRecipeMaps.MIXER,List.of(input),List.of(new FluidVolume(FluidId.parse("minecraft:water"),250)),
            StarterEnergyTypes.ELECTRICITY,32).orElseThrow();
        require(selected.recipe().id().toString().contains("mixer/f05_crop_l160_"),"real Crops L160 recipe selection");
        installPump(f.actor,host,Direction.WEST,craftPump(f.actor,f.table(),PUMPS.get(0)),12020);
        require(outward(host,Direction.WEST),"ordinary host default OUT");
        var screwdriver=tool("screwdriver");var before=screwdriver.copy();
        f.actor.setItemInHand(InteractionHand.MAIN_HAND,screwdriver);use(f.actor,pos,Direction.WEST);
        assertWork(before,screwdriver,"screwdriver",1000);require(!outward(host,Direction.WEST),"paid ordinary IN");
        installPump(f.actor,host,Direction.DOWN,craftPump(f.actor,f.table(),PUMPS.get(0)),12020);
        var from=fluid(f.level,pos.west(),Direction.EAST);var target=fluid(f.level,pos.below(),Direction.UP);
        Probe[] probe=new Probe[1];
        helper.startSequence().thenIdle(3).thenExecute(()->{
            require(host.itemHandler(Direction.UP).insertItem(0,rice,false).isEmpty(),"real mixer rice admission");
            require(from.fill(new FluidStack(Fluids.WATER,250),IFluidHandler.FluidAction.EXECUTE)==250,"real source water");
            var energy=f.level.getCapability(org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,host.getBlockPos(),Direction.DOWN);
            require(energy!=null,"source Mixer DOWN energy capability missing");
            probe[0]=new Probe(helper,100,tick->energy.receive(
                new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1),false),tick->{});
        }).thenWaitUntil(()->probe[0].await()).thenExecute(()->{
            require(amount(from)==0 && amount(host.basicProcessing().fluids().inputView())==0,"Pump-fed water consumed by actual processing");
            require(host.basicProcessing().inventory().getStackInSlot(0).isEmpty(),"actual rice consumed");
            require(amount(host.basicProcessing().fluids().outputView())==0,"actual output exported by bottom Pump");
            require(amount(target)==250 && BuiltInRegistries.FLUID.getKey(target.getFluidInTank(0).getFluid())
                .equals(ResourceLocation.parse("gt6modern:ricewater")),"real Mixer output reached downstream Drum");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE, timeoutTicks=150, batch="b04_pump")
    public static void b04pump_bronze_independent_host_import_and_original_routing(GameTestHelper helper) {
        Fixture f=new Fixture(helper);var pos=f.origin;
        f.set(pos,state("gt6modern:bronze_fluid_pipe"));f.set(pos.west(),state(DRUM));f.set(pos.east(),state(DRUM));
        var host=f.level.getBlockEntity(pos);
        installPump(f.actor,host,Direction.WEST,craftPump(f.actor,f.table(),PUMPS.get(0)),12020);
        require(!outward(host,Direction.WEST),"Bronze distinct host default IN");
        var from=fluid(f.level,pos.west(),Direction.EAST);var through=fluid(f.level,pos,Direction.UP);var target=fluid(f.level,pos.east(),Direction.WEST);
        Probe[] probe=new Probe[1];
        helper.startSequence().thenIdle(3).thenExecute(()->{
            int[] expected={750};boolean[] seeded={false};
            probe[0]=new Probe(helper,61,tick->{
                if(!seeded[0]) {from.fill(new FluidStack(Fluids.WATER,750),IFluidHandler.FluidAction.EXECUTE);seeded[0]=true;}
                if(Math.floorMod(tick,20)==5)expected[0]-=Math.min(250,expected[0]);
            },tick->{require(amount(from)==expected[0],"Bronze global Pump phase");require(amount(from)+amount(through)+amount(target)==750,"Bronze conservation");});
        }).thenWaitUntil(()->probe[0].await()).thenExecute(()->require(amount(target)>0,"Bronze original routing consumer")).thenSucceed();
    }

    @GameTest(template=TEMPLATE, timeoutTicks=200, batch="b04_pump")
    public static void b04pump_real1025_stop_resume_does_not_change_passive_direction(GameTestHelper helper) {
        Fixture f=new Fixture(helper);var pos=f.origin;
        f.set(pos,state(PIPE));f.set(pos.west(),state(DRUM));
        var host=(SideAttachmentHost)f.level.getBlockEntity(pos);
        installPump(f.actor,(net.minecraft.world.level.block.entity.BlockEntity)host,Direction.WEST,pump(12020),12020);
        f.actor.setItemInHand(InteractionHand.MAIN_HAND,item("gt6modern:standalone_multi_item_technological_1025"));
        use(f.actor,pos,Direction.UP);require(f.actor.getMainHandItem().isEmpty(),"paid real 1025");
        var from=fluid(f.level,pos.west(),Direction.EAST);var into=fluid(f.level,pos,Direction.WEST);
        Probe[] probe=new Probe[1];
        helper.startSequence().thenIdle(3).thenExecute(()->{
            int[] step={0},expected={1000};from.fill(new FluidStack(Fluids.WATER,1000),IFluidHandler.FluidAction.EXECUTE);
            probe[0]=new Probe(helper,61,tick->{if(step[0]==20)f.set(pos.above(),Blocks.REDSTONE_BLOCK.defaultBlockState());},tick->{
                boolean active=step[0]>=20;require(host.attachments().hostState().stopped()!=active,"actual 1025 state");
                if(active&&Math.floorMod(tick,20)==5)expected[0]-=Math.min(250,expected[0]);
                require(amount(from)==expected[0],"stopped cover never actively draws");
                require(into.drain(1,IFluidHandler.FluidAction.SIMULATE).isEmpty(),"IN public drain remains blocked");
                require(into.fill(new FluidStack(Fluids.WATER,1),IFluidHandler.FluidAction.SIMULATE)==1,"stop does not redefine Pump passive IN");step[0]++;
            });
        }).thenWaitUntil(()->probe[0].await()).thenSucceed();
    }

    @GameTest(template=TEMPLATE, timeoutTicks=100, batch="b04_pump")
    public static void b04pump_real1005_stops_mixer_processing_without_stopping_inbound_pump(GameTestHelper helper) {
        Fixture f=new Fixture(helper);var pos=f.origin;
        var mixer=f.machine(pos,"gt6modern:machine/basic_processing/20351");
        f.set(pos.west(),state(DRUM));f.set(pos.north(),Blocks.AIR.defaultBlockState());
        installPump(f.actor,mixer,Direction.WEST,pump(12020),12020);
        var screwdriver=tool("screwdriver");var before=screwdriver.copy();
        clickWith(f,pos,Direction.WEST,screwdriver);assertWork(before,screwdriver,"screwdriver",1000);
        require(!outward(mixer,Direction.WEST),"paid mixer Pump switches to IN");
        clickWith(f,pos,Direction.NORTH,item("gt6modern:standalone_multi_item_technological_1005"));
        require(f.actor.getMainHandItem().isEmpty(),"paid real 1005 on a separate mixer face");
        var source=fluid(f.level,pos.west(),Direction.EAST);var input=mixer.basicProcessing().fluids().inputView();
        var rice=item("gt6modern:standalone_multi_item_food_12007");var expectedRice=rice.copy();
        Probe[] probe=new Probe[1];
        helper.startSequence().thenIdle(3).thenExecute(()->{
            int[] expected={0};boolean[] seeded={false};
            probe[0]=new Probe(helper,61,tick->{
                require(!mixer.basicProcessing().machineOn() && !mixer.attachments().hostState().stopped(),
                    "1005 stops processing independently of cover-controller stop");
                if (!seeded[0]) {
                    require(source.fill(new FluidStack(Fluids.WATER,750),IFluidHandler.FluidAction.EXECUTE)==750,"real Drum water fixture");
                    require(mixer.itemHandler(Direction.UP).insertItem(0,rice,false).isEmpty(),"real rice admitted while mixer is off");
                    seeded[0]=true;
                }
                var energy=f.level.getCapability(org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,mixer.getBlockPos(),Direction.DOWN);
                require(energy!=null,"1005 keeps the real energy connection available");
                var received=energy.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1),false);
                require(received.acceptedPackets()==0 && received.storedUnits()==0 && !received.overcharged(),"1005 rejects native EU without storing or burning it");
                if (Math.floorMod(tick,20)==5) expected[0]+=Math.min(250,750-expected[0]);
            },tick->{
                require(!mixer.basicProcessing().machineOn() && !mixer.attachments().hostState().stopped(),"natural tick preserves independent machine and cover controls");
                require(amount(source)==750-expected[0] && amount(input)==expected[0],"active Pump retains its exact phase5 input budget while 1005 stops processing");
                require(ItemStack.matches(expectedRice,mixer.basicProcessing().inventory().getStackInSlot(0)),"stopped real mixer leaves rice untouched");
                require(amount(mixer.basicProcessing().fluids().outputView())==0 && mixer.basicProcessing().energyBuffer().storedUnits()==0,
                    "stopped mixer neither processes pumped water nor invents output or energy");
            });
        }).thenWaitUntil(()->probe[0].await()).thenExecute(()->require(amount(input)==750 && amount(source)==0,
            "1005 does not substitute for 1025 Pump cover stop")).thenSucceed();
    }

    @GameTest(template=TEMPLATE, timeoutTicks=140, batch="b04_pump")
    public static void b04pump_does_not_take_world_water_lava_air_or_cauldron(GameTestHelper helper) {
        Fixture f=new Fixture(helper);var pos=f.origin;
        f.set(pos,state(PIPE));var host=f.level.getBlockEntity(pos);
        installPump(f.actor,host,Direction.WEST,pump(12020),12020);
        var tank=fluid(f.level,pos,Direction.UP);Probe[] probe=new Probe[1];
        helper.startSequence().thenIdle(3).thenExecute(()->{
            var adjacent=pos.west();var upstream=adjacent.above();
            // The full-width pipe closes the east wall; the stone roof also excludes rain.
            for (Direction wall : Direction.values()) if (wall != Direction.EAST)
                f.set(adjacent.relative(wall),Blocks.STONE.defaultBlockState());
            for (Direction wall : Direction.values()) if (wall != Direction.DOWN)
                f.set(upstream.relative(wall),Blocks.STONE.defaultBlockState());
            int[] step={0};var candidates=List.of(Blocks.WATER.defaultBlockState(),Blocks.LAVA.defaultBlockState(),
                Blocks.AIR.defaultBlockState(),Blocks.CAULDRON.defaultBlockState(),Fluids.FLOWING_WATER.getFlowing(8,true).createLegacyBlock());
            probe[0]=new Probe(helper,105,tick->{
                if (step[0]%21==0) {
                    // Seed once per stage. The final source above sustains genuine falling water
                    // through vanilla fluid ticks without resets, horizontal spread or source conversion.
                    if (step[0]/21==4) f.set(upstream,Blocks.WATER.defaultBlockState());
                    f.set(adjacent,candidates.get(step[0]/21));
                }
            },tick->{
                require(f.level.getBlockState(adjacent).equals(candidates.get(step[0]/21)),"world block state must remain exactly unchanged");
                require(f.level.getBlockEntity(pos)==host,"world block probe keeps the original Pump host");
                require(amount(tank)==0,"world block must not become Pump-owned fluid");
                if (step[0]/21==4) {
                    var flowing=f.level.getFluidState(adjacent);
                    require(flowing.getType()==Fluids.FLOWING_WATER && !flowing.isSource()
                        && flowing.getValue(net.minecraft.world.level.material.FlowingFluid.FALLING),"real falling-water fixture remains flowing");
                    require(f.level.getBlockState(upstream).equals(Blocks.WATER.defaultBlockState()),"real upstream source remains unchanged");
                }
                step[0]++;
            });
        }).thenWaitUntil(()->probe[0].await()).thenSucceed();
    }

    // Actual 24 HU/t burning box, 80 HU/water and 160 steam/water require >5000 ticks
    // to exceed the source 240000-steam export threshold; the 50% efficiency floor doubles it.
    @GameTest(template=TEMPLATE, timeoutTicks=10500, batch="b04_pump")
    public static void b04pump_boiler_real_water_input_and_original_steam_output(GameTestHelper helper) {
        Fixture f=new Fixture(helper);var pos=f.origin;
        var boiler=f.machine(pos,"gt6modern:machine/boiler_tank/1202");
        var box=f.machine(pos.below(),"gt6modern:machine/burning_box_generator/1102");
        f.set(pos.west(),state(DRUM));
        // Legacy FL marks steam power-conducting; even all-proof Barrels reject it.
        // The original boiler outlet feeds a real steam-capable Bronze pipe instead.
        f.set(pos.above(),org.gt6modern.neoforge.registration.Gt6Blocks.BRONZE_FLUID_PIPE.get().defaultBlockState());
        installPump(f.actor,boiler,Direction.WEST,pump(12021),12021);
        var from=fluid(f.level,pos.west(),Direction.EAST);from.fill(new FluidStack(Fluids.WATER,8000),IFluidHandler.FluidAction.EXECUTE);
        var water=fluid(f.level,pos,Direction.WEST);var steam=fluid(f.level,pos.above(),Direction.DOWN);
        helper.startSequence().thenIdle(21).thenExecute(()->{
            require(amount(water)==0 && amount(from)==8000,"default OUT cannot drain boiler water");
            require(steam.fill(new FluidStack(org.gt6modern.neoforge.fluid.Gt6Fluids.STEAM.get(),48),IFluidHandler.FluidAction.SIMULATE)==48
                && amount(steam)==0,"real native outlet must admit steam without simulation mutation");
            f.actor.setItemInHand(InteractionHand.MAIN_HAND,tool("screwdriver"));use(f.actor,pos,Direction.WEST);
            require(!outward(boiler,Direction.WEST),"boiler paid IN");
            f.actor.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.COAL,16));use(f.actor,pos.below(),Direction.NORTH);
            require(f.actor.getMainHandItem().isEmpty(),"actual burning box fuel insertion");
            f.actor.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));
            var ignition=use(f.actor,pos.below(),Direction.NORTH);
            var lit=box.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("survival_steam");
            require(ignition.consumesAction() && f.actor.getMainHandItem().is(Items.FLINT_AND_STEEL)
                && f.actor.getMainHandItem().getDamageValue()==1 && lit.getBoolean("burning"),
                "real ignition result="+ignition+" held="+f.actor.getMainHandItem()+" damage="+f.actor.getMainHandItem().getDamageValue()+" box="+lit);
        }).thenIdle(40).thenExecute(()->{
            var burning=box.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("survival_steam");
            var heated=boiler.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("survival_steam");
            var mouth=pos.below().north();
            com.mojang.logging.LogUtils.getLogger().info("B04_PUMP_BOILER_NATURAL_START box={} boiler={} mouth={} downstream={}",
                burning,heated,f.level.getBlockState(mouth),steam.getFluidInTank(0));
            require(f.level.getBlockState(mouth).getCollisionShape(f.level,mouth).isEmpty() && f.level.getFluidState(mouth).isEmpty()
                && burning.getBoolean("burning") && burning.getInt("fuel_count")<16 && heated.getLong("steam")>0,
                "forty natural ticks must burn actual coal and deliver real heat: box="+burning+" boiler="+heated+" mouth="+f.level.getBlockState(mouth));
        }).thenWaitUntil(()->{
            require(amount(from)<8000,"Pump must supply real boiler water");
            var boiling=boiler.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("survival_steam");
            var burning=box.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("survival_steam");
            require(amount(steam)>0 && BuiltInRegistries.FLUID.getKey(steam.getFluidInTank(0).getFluid())
                .equals(ResourceLocation.parse("gt6modern:steam")),"original boiler must export real steam: boiler="+boiling+" box="+burning
                    +" downstream="+steam.getFluidInTank(0));
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE, timeoutTicks=140, batch="b04_pump")
    public static void b04pump_tiny_capacity_and_received_origin_preserve_components(GameTestHelper helper) {
        channelMatrix(helper, 26120, 1, 150);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=140, batch="b04_pump")
    public static void b04pump_four_channels_keep_distinct_components_and_existing_capacity(GameTestHelper helper) {
        channelMatrix(helper, 26125, 4, 900);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=140, batch="b04_pump")
    public static void b04pump_nine_channels_keep_distinct_components_and_existing_capacity(GameTestHelper helper) {
        channelMatrix(helper, 26126, 9, 300);
    }

    private static void channelMatrix(GameTestHelper helper, int id, int channels, int capacity) {
        Fixture f = new Fixture(helper); var pos = f.origin;
        f.set(pos, state("gt6modern:transport/fluid_pipe/" + id)); f.set(pos.west(), state(DRUM));
        var host = f.level.getBlockEntity(pos);
        installPump(f.actor, host, Direction.WEST, pump(12020), 12020);
        var into = fluid(f.level, pos, Direction.UP); var source = fluid(f.level, pos.west(), Direction.EAST);
        var incoming = componentWater("incoming", 99, 1_000); Probe[] probe = new Probe[1];
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            int[] expected = {50}; boolean[] seeded = {false};
            probe[0] = new Probe(helper, 81, tick -> {
                if (!seeded[0]) {
                    require(into.getTanks() == channels && into.getTankCapacity(0) == capacity, "literal source channel/capacity fixture");
                    for (int tank = 0; tank < channels - 1; tank++) {
                        require(into.fill(componentWater("retained", tank, 100), IFluidHandler.FluidAction.EXECUTE) == 100,
                            "separate full-component channel " + tank);
                    }
                    require(into.fill(incoming.copyWithAmount(50), IFluidHandler.FluidAction.EXECUTE) == 50, "existing matching channel");
                    var before = host.saveWithoutMetadata(f.level.registryAccess());
                    for (var channel : before.getCompound("gt6modern_catalog_fluid_pipe").getList("channels", Tag.TAG_COMPOUND)) {
                        require(((CompoundTag) channel).getInt("received_from") == 1 << Direction.UP.get3DDataValue(), "actual input-origin bit");
                    }
                    require(into.fill(incoming, IFluidHandler.FluidAction.SIMULATE) == capacity - 50, "simulation respects same-channel capacity");
                    require(before.equals(host.saveWithoutMetadata(f.level.registryAccess())), "simulation changes neither components nor received_from");
                    require(source.fill(incoming, IFluidHandler.FluidAction.EXECUTE) == 1_000, "source fixture");
                    seeded[0] = true;
                }
                if (Math.floorMod(tick, 20) == 5) expected[0] += Math.min(250, capacity - expected[0]);
            }, tick -> {
                require(into.getFluidInTank(channels - 1).getAmount() == expected[0], "same-component Pump channel exact budget/capacity");
                require(FluidStack.isSameFluidSameComponents(incoming, into.getFluidInTank(channels - 1)), "incoming custom name and data retained");
                for (int tank = 0; tank < channels - 1; tank++) {
                    require(into.getFluidInTank(tank).getAmount() == 100
                        && FluidStack.isSameFluidSameComponents(componentWater("retained", tank, 100), into.getFluidInTank(tank)),
                        "unrelated component channel untouched " + tank);
                }
                require(amount(source) + amount(into) == 1_050 + 100 * (channels - 1), "per-channel conservation");
                var savedChannels = host.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_catalog_fluid_pipe")
                    .getList("channels", Tag.TAG_COMPOUND);
                for (var channel : savedChannels) require(((CompoundTag) channel).getInt("received_from") == 0,
                    "natural pipe tick consumes its input-origin marks");
            });
        }).thenWaitUntil(() -> probe[0].await()).thenExecute(() -> {
            require(into.getFluidInTank(channels - 1).getAmount() == capacity, "full destination reached");
            require(amount(source) == 1_050 - capacity, "rejected remainder stays in real source");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE, timeoutTicks=100, batch="b04_pump")
    public static void b04pump_wood_pipe_accepts_lava_and_conserves_through_overheat(GameTestHelper helper) {
        safetyMatrix(helper, 26002, new FluidStack(Fluids.LAVA, 500), 0, true);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=100, batch="b04_pump")
    public static void b04pump_wood_pipe_accepts_air_and_conserves_gas_leak(GameTestHelper helper) {
        safetyMatrix(helper, 26002, registeredFluid("gt6modern:air", 500), 8, false);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=100, batch="b04_pump")
    public static void b04pump_bronze_gasproof_pipe_accepts_air(GameTestHelper helper) {
        safetyMatrix(helper, 26122, registeredFluid("gt6modern:air", 500), 0, false);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=100, batch="b04_pump")
    public static void b04pump_bronze_pipe_accepts_acid_and_conserves_corrosion(GameTestHelper helper) {
        safetyMatrix(helper, 26122, registeredFluid("gt6modern:sulfuric_acid", 500), 16, true);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=100, batch="b04_pump")
    public static void b04pump_infinity_acidproof_pipe_accepts_acid(GameTestHelper helper) {
        safetyMatrix(helper, 26604, registeredFluid("gt6modern:sulfuric_acid", 500), 0, false);
    }

    private static void safetyMatrix(GameTestHelper helper, int id, FluidStack payload, int leakCap, boolean mayRemove) {
        Fixture f = new Fixture(helper); var pos = f.origin;
        f.set(pos, state("gt6modern:transport/fluid_pipe/" + id)); f.set(pos.west(), state(DRUM));
        var host = f.level.getBlockEntity(pos); installPump(f.actor, host, Direction.WEST, pump(12020), 12020);
        var source = fluid(f.level, pos.west(), Direction.EAST); var target = fluid(f.level, pos, Direction.UP);
        var identity = payload.copy();
        identity.set(DataComponents.CUSTOM_NAME, Component.literal("b04-pump-" + id + "-" + java.util.UUID.randomUUID()));
        var component = new CompoundTag(); component.putString("case", "b04-pump-" + id);
        identity.set(DataComponents.CUSTOM_DATA, CustomData.of(component));
        var pool = org.gt6modern.neoforge.machine.EnderGarbageFluidPool.get(f.level);
        long baseline = poolQuantity(pool, identity);
        Probe[] probe = new Probe[1]; boolean[] moved = {false};
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            int[] expectedDebit = {0}, beforeSource = {0}, beforeStored = {0}; long[] beforePool = {0};
            boolean[] seeded = {false}, wasCurrent = {false};
            probe[0] = new Probe(helper, 41, tick -> {
                if (!seeded[0]) {
                    require(target.fill(identity, IFluidHandler.FluidAction.SIMULATE) > 0, "catalog pipe simulates admission " + id);
                    require(source.fill(identity, IFluidHandler.FluidAction.EXECUTE) == 500, "actual source accepts component fixture");
                    seeded[0] = true;
                }
                wasCurrent[0] = f.level.getBlockEntity(pos) == host && !host.isRemoved();
                beforeSource[0] = amount(source); expectedDebit[0] = 0;
                beforeStored[0] = wasCurrent[0] ? amount(target) : 0;
                beforePool[0] = poolQuantity(pool, identity);
                if (wasCurrent[0] && beforeSource[0] > 0 && Math.floorMod(tick, 20) == 5) {
                    int offered = Math.min(250, beforeSource[0]);
                    expectedDebit[0] = target.fill(identity.copyWithAmount(offered), IFluidHandler.FluidAction.SIMULATE);
                }
            }, tick -> {
                int sourceAmount = amount(source);
                require(sourceAmount == beforeSource[0] - expectedDebit[0], "natural phase-5 Pump source debit " + id);
                if (expectedDebit[0] > 0) moved[0] = true;
                boolean current = f.level.getBlockEntity(pos) == host && !host.isRemoved();
                int stored = current ? amount(target) : 0;
                long recovered = poolQuantity(pool, identity) - baseline;
                require(sourceAmount + stored + recovered == 500, "source, pipe and pool conserve complete payload " + id);
                if (sourceAmount > 0) require(FluidStack.isSameFluidSameComponents(identity, source.getFluidInTank(0)), "source components " + id);
                if (stored > 0) require(FluidStack.isSameFluidSameComponents(identity, target.getFluidInTank(0)), "pipe components " + id);
                if (!mayRemove) require(current, "non-destructive case retains host " + id);
                if (!current) require(mayRemove && recovered == 500 - sourceAmount, "destruction recovers remaining fluid " + id);
                if (wasCurrent[0] && current) require(poolQuantity(pool, identity) - beforePool[0]
                    == Math.min(leakCap, beforeStored[0] + expectedDebit[0]), "exact natural per-tick leak cap " + id);
            });
        }).thenWaitUntil(() -> probe[0].await()).thenExecute(() -> {
            require(moved[0], "natural Pump actually admitted payload " + id);
            if (leakCap > 0) require(poolQuantity(pool, identity) > baseline, "leak or corrosion reached pool " + id);
            if (leakCap == 0 && !mayRemove) require(poolQuantity(pool, identity) == baseline, "proof prevents leakage " + id);
        }).thenSucceed();
    }

    static long poolQuantity(org.gt6modern.neoforge.machine.EnderGarbageFluidPool pool, FluidStack identity) {
        long result = 0;
        for (int i = 0; i < pool.getTanks(); i++)
            if (FluidStack.isSameFluidSameComponents(pool.getFluidInTank(i), identity)) result += pool.getQuantityInTank(i);
        return result;
    }

    @GameTest(template=TEMPLATE, timeoutTicks=180, batch="b04_pump")
    public static void b04pump_catalog_barrel_sealed_busy_cancel_and_natural_resume(GameTestHelper helper) {
        barrelGates(helper, DRUM);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=180, batch="b04_pump")
    public static void b04pump_bronze_drum_sealed_busy_cancel_and_natural_resume(GameTestHelper helper) {
        barrelGates(helper, "gt6modern:machine/fluid_tank/32102");
    }

    @GameTest(template=TEMPLATE, timeoutTicks=180, batch="b04_pump")
    public static void b04pump_wood_barrel_is_valid_sealed_neighbor_without_becoming_pump_host(GameTestHelper helper) {
        barrelGates(helper, "gt6modern:machine/fluid_tank/32008");
    }

    private static void barrelGates(GameTestHelper helper, String barrelId) {
        Fixture f = new Fixture(helper); var pos = f.origin;
        f.set(pos, state(PIPE)); f.set(pos.west(), state(barrelId));
        var host = f.level.getBlockEntity(pos); var barrel = f.level.getBlockEntity(pos.west());
        require(!PumpCoverHosts.supports(barrel), "neighbor storage does not imply Pump-host eligibility");
        installPump(f.actor, host, Direction.WEST, pump(12020), 12020);
        var source = fluid(f.level, pos.west(), Direction.EAST); var target = fluid(f.level, pos, Direction.UP);
        var identity = componentWater("barrel", 42, 750); FluidTapTransactionalSource[] busy = new FluidTapTransactionalSource[1];
        cleanup(helper, () -> { if (busy[0] != null) busy[0].close(); }); Probe[] probe = new Probe[1];
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            require(source.fill(identity, IFluidHandler.FluidAction.EXECUTE) == 750, "real barrel input");
            clickWith(f, pos.west(), Direction.EAST, tool("softhammer"));
            require(source.drain(1, IFluidHandler.FluidAction.SIMULATE).isEmpty(), "survival tool sealed source");
            int[] step = {0}, expected = {750};
            probe[0] = new Probe(helper, 121, tick -> {
                if (step[0] == 40) {
                    clickWith(f, pos.west(), Direction.EAST, tool("softhammer"));
                    busy[0] = ((FluidTapHost) barrel).openFluidTapSource(Direction.EAST);
                    require(busy[0] != null, "unsealed actual tap session");
                    var before = barrel.saveWithoutMetadata(f.level.registryAccess());
                    require(busy[0].drain(100, IFluidHandler.FluidAction.SIMULATE).getAmount() == 100, "tap preview");
                    require(before.equals(barrel.saveWithoutMetadata(f.level.registryAccess())), "tap preview preserves persistent components");
                }
                if (step[0] == 80) { busy[0].close(); busy[0] = null; }
                if (step[0] >= 80 && Math.floorMod(tick, 20) == 5) expected[0] -= Math.min(250, expected[0]);
            }, tick -> {
                require(amount(source) == expected[0] && amount(target) == 750 - expected[0], "sealed/busy/cancelled source exact phase");
                if (expected[0] > 0) require(FluidStack.isSameFluidSameComponents(identity, source.getFluidInTank(0)), "source custom components");
                if (expected[0] < 750) require(FluidStack.isSameFluidSameComponents(identity, target.getFluidInTank(0)), "Pump preserves barrel components");
                step[0]++;
            });
        }).thenWaitUntil(() -> probe[0].await()).thenExecute(() -> require(amount(target) > 0, "closing idle tap permits real Pump consumer")).thenSucceed();
    }

    @GameTest(template=TEMPLATE, timeoutTicks=220, batch="b04_pump")
    public static void b04pump_real_mixer_output_obeys_adjacent_filter_whitelist_then_blacklist(GameTestHelper helper) {
        mixerNeighborPolicy(helper, false);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=220, batch="b04_pump")
    public static void b04pump_real_mixer_output_obeys_adjacent_shutter_and_1025(GameTestHelper helper) {
        mixerNeighborPolicy(helper, true);
    }

    private static void mixerNeighborPolicy(GameTestHelper helper, boolean shutter) {
        Fixture f = new Fixture(helper); var pos = f.origin;
        var mixer = f.machine(pos, "gt6modern:machine/basic_processing/20351");
        f.set(pos.below(), state(PIPE)); var adjacent = (SideAttachmentHost) f.level.getBlockEntity(pos.below());
        installPump(f.actor, mixer, Direction.DOWN, pump(12020), 12020);
        clickWith(f, pos.below(), Direction.UP, new ItemStack(shutter ? Gt6Items.SHUTTER_COVER.get() : Gt6Items.FLUID_FILTER_COVER.get()));
        require(f.actor.getMainHandItem().isEmpty(), "paid cover is on adjacent pipe UP, separate from Pump DOWN");
        if (shutter) {
            clickWith(f, pos.below(), Direction.EAST, item("gt6modern:standalone_multi_item_technological_1025"));
            require(f.actor.getMainHandItem().isEmpty(), "paid adjacent controller");
        } else {
            clickWith(f, pos.below(), Direction.UP, new ItemStack(Items.WATER_BUCKET));
            var installed = adjacent.attachments().attachment(AttachmentDirections.attachmentSide(Direction.UP)).orElseThrow();
            require(Gt6Attachments.FLUID_FILTER.filterId(installed).orElseThrow().toString().equals("minecraft:water"), "real water-container whitelist configuration");
        }
        var target = fluid(f.level, pos.below(), Direction.DOWN); Probe[] probe = new Probe[1];
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            require(mixer.itemHandler(Direction.UP).insertItem(0, item("gt6modern:standalone_multi_item_food_12007"), false).isEmpty(), "native rice input");
            require(fluid(f.level, pos, Direction.WEST).fill(new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE) == 250, "native mixer water");
            var energy = f.level.getCapability(org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, mixer.getBlockPos(), Direction.DOWN);
            require(energy != null, "source Mixer DOWN energy capability missing");
            probe[0] = new Probe(helper, 100, tick -> energy.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false), tick -> require(amount(target) == 0, "adjacent policy denies actual recipe output"));
        }).thenWaitUntil(() -> probe[0].await()).thenExecute(() -> {
            var output = mixer.basicProcessing().fluids().outputView().getFluidInTank(0);
            require(output.getAmount() == 250 && BuiltInRegistries.FLUID.getKey(output.getFluid()).equals(ResourceLocation.parse("gt6modern:ricewater")), "real processing output retained while neighbor rejects");
            boolean[] changed = {false}; int[] expected = {0};
            probe[0] = new Probe(helper, 41, tick -> {
                // Open on phase6: the adjacent controller gets a natural tick before the next phase5.
                if (!changed[0] && Math.floorMod(tick, 20) == 6) {
                    if (shutter) f.set(pos.below().east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                    else clickWith(f, pos.below(), Direction.UP, ItemStack.EMPTY);
                    changed[0] = true;
                }
                if (changed[0] && Math.floorMod(tick, 20) == 5) expected[0] = 250;
            }, tick -> {
                require(amount(target) == expected[0] && amount(mixer.basicProcessing().fluids().outputView()) == 250 - expected[0], "neighbor opens without bypassing global Pump phase");
                if (shutter && changed[0]) require(!adjacent.attachments().hostState().stopped(), "actual redstone resumes adjacent controller/shutter");
            });
        }).thenWaitUntil(() -> probe[0].await()).thenExecute(() -> require(amount(target) == 250, "real ricewater delivered through reopened neighbor policy")).thenSucceed();
    }

    @GameTest(template=TEMPLATE, timeoutTicks=140, batch="b04_pump")
    public static void b04pump_boiler_rejects_up_and_nonwater_then_fills_without_inventing_energy(GameTestHelper helper) {
        Fixture f = new Fixture(helper); var pos = f.origin;
        var boiler = f.machine(pos, "gt6modern:machine/boiler_tank/1202");
        f.set(pos.west(), state(DRUM)); f.set(pos.above(), state(DRUM));
        installPump(f.actor, boiler, Direction.WEST, pump(12020), 12020);
        clickWith(f, pos, Direction.WEST, tool("screwdriver"));
        installPump(f.actor, boiler, Direction.UP, pump(12020), 12020);
        clickWith(f, pos, Direction.UP, tool("screwdriver"));
        var source = fluid(f.level, pos.west(), Direction.EAST); var top = fluid(f.level, pos.above(), Direction.DOWN);
        var water = fluid(f.level, pos, Direction.WEST); Probe[] probe = new Probe[1];
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            require(f.level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP) == null, "actual boiler UP has no fill port");
            require(source.fill(new FluidStack(Fluids.LAVA, 500), IFluidHandler.FluidAction.EXECUTE) == 500, "nonwater source fixture");
            require(top.fill(new FluidStack(Fluids.WATER, 500), IFluidHandler.FluidAction.EXECUTE) == 500, "forbidden top source fixture");
            int[] step = {0}, expected = {0};
            probe[0] = new Probe(helper, 81, tick -> {
                if (step[0] == 40) {
                    require(source.drain(500, IFluidHandler.FluidAction.EXECUTE).getAmount() == 500, "remove untouched rejected lava");
                    require(source.fill(new FluidStack(Fluids.WATER, 500), IFluidHandler.FluidAction.EXECUTE) == 500, "water source replacement");
                }
                if (step[0] >= 40 && Math.floorMod(tick, 20) == 5) expected[0] += Math.min(250, 500 - expected[0]);
            }, tick -> {
                require(amount(water) == expected[0] && amount(source) == 500 - expected[0] && amount(top) == 500, "boiler side/water-only phase accounting");
                var saved = boiler.saveWithoutMetadata(f.level.registryAccess()).getCompound("gt6modern_machine").getCompound("survival_steam");
                require(saved.getLong("heat") == 0 && saved.getLong("steam") == 0, "Pump does not invent boiler energy/steam");
                step[0]++;
            });
        }).thenWaitUntil(() -> probe[0].await()).thenExecute(() -> require(amount(water) == 500, "unpowered boiler accepts legal pumped water")).thenSucceed();
    }

    private static FluidStack componentWater(String name, int marker, int amount) {
        var stack = new FluidStack(Fluids.WATER, amount); stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        var data = new CompoundTag(); data.putInt("marker", marker); stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data)); return stack;
    }

    private static FluidStack registeredFluid(String id, int amount) {
        var fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(id));
        require(fluid != Fluids.EMPTY, "missing registered fluid " + id); return new FluidStack(fluid, amount);
    }

    private static void clickWith(Fixture f, net.minecraft.core.BlockPos pos, Direction face, ItemStack held) {
        f.actor.setPos(net.minecraft.world.phys.Vec3.atCenterOf(pos).add(0, 0, 1.5));
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, held); use(f.actor, pos, face); f.actor.closeContainer();
    }
}
