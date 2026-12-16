// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.CustomGearboxDefinition;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.CustomGearboxBlockEntity;
import org.gt6modern.neoforge.machine.HandCrankBlock;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.RotationalPumpBlockEntity;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.TEMPLATE;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.require;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.tool;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.hit;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.use;

/** Native paid consumers; supplied tools/parts/oil do not establish upstream survival acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03CustomGearboxGameTests {
    static BlockState box(int id) {
        return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/gear_box/" + id)).get().defaultBlockState();
    }
    /** The transport catalogue owns the 48 gear_box axle rows, so they have no machine/ shell (#485). */
    static BlockState axleBox(int id) {
        return Gt6Blocks.catalogTransportBlocks().get(
            ResourceLocation.parse("gt6modern:transport/rotational_axle/" + id)
        ).get().defaultBlockState();
    }
    /** A plain machine shell: not a gearbox, no kinetic endpoint. */
    static BlockState genericHost() {
        return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/sensor/31019")).get().defaultBlockState();
    }
    static ItemStack part(String form, String material, int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, count);
    }
    static void install(ServerLevel level, BlockPos pos, Player player, String material, Direction... sides) {
        player.getInventory().setItem(9,part("gear_gt",material,sides.length));
        var wrench = tool("wrench");
        for (Direction side : sides) require(use(level,pos,side,player,wrench).consumesAction(),"paid gear install " + side);
        require(player.getInventory().getItem(9).isEmpty(),"gear installation did not pay exact inventory count");
        require(ToolItemStateAdapter.read(wrench).orElseThrow().damage()==100L*sides.length,"source wrench work must cost100/gear");
    }
    static void cover(ServerLevel level, BlockPos pos, Player player, Direction side) {
        var stack = new ItemStack(Gt6Items.REDSTONE_EMITTER_COVER.get());
        require(use(level,pos,side,player,stack).consumesAction()&&stack.isEmpty(),"cover was not paid");
    }
    static void tick(CustomGearboxBlockEntity host) {
        CustomGearboxBlockEntity.serverTick(host.getLevel(),host.getBlockPos(),host.getBlockState(),host);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=50,batch="b03_gearbox")
    public void coverAuthorityProtectsGearboxAndBothExistingHostsWithoutBlockingAuthorizedUse(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,3,3));
        var allowed=helper.makeMockPlayer(GameType.SURVIVAL);allowed.setPos(pos.getCenter().add(2,0,0));
        var converter=Gt6Blocks.machineBlocks().values().stream().map(java.util.function.Supplier::get)
            .filter(b->b instanceof org.gt6modern.neoforge.machine.EnergyConverterBlock).findFirst().orElseThrow();
        var turbine=Gt6Blocks.machineBlocks().values().stream().map(java.util.function.Supplier::get)
            .filter(b->b instanceof org.gt6modern.neoforge.machine.SteamTurbineBlock).findFirst().orElseThrow();
        for(var state:List.of(box(24809),converter.defaultBlockState(),turbine.defaultBlockState())) {
            level.setBlockAndUpdate(pos,state);
            var host=(org.gt6modern.neoforge.machine.CoveredEnergyBlockEntity)level.getBlockEntity(pos);
            for(int mode=0;mode<3;mode++) {
                final int deniedMode=mode;
                var denied=new Player(level,pos,0,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"cover-denied")) {
                    public boolean isSpectator(){return deniedMode==0;} public boolean isCreative(){return false;}
                    public boolean isLocalPlayer(){return true;}
                    @Override public boolean mayUseItemAt(BlockPos p,Direction side,ItemStack item){return deniedMode!=2;}
                };
                denied.getAbilities().mayBuild=mode!=1;denied.setPos(pos.getCenter().add(2,0,0));
                var item=new ItemStack(Gt6Items.REDSTONE_EMITTER_COVER.get());var before=item.copy();
                require(!use(level,pos,Direction.UP,denied,item).consumesAction()&&ItemStack.matches(before,item)
                    &&host.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.UP).isEmpty(),"denied generic cover install "+mode);
                cover(level,pos,allowed,Direction.UP);
                var ui=new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(pos.getX()+.125,pos.getY()+1,pos.getZ()+.125),Direction.UP,pos,false);
                var snapshot=host.saveWithFullMetadata(level.registryAccess());
                denied.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                for(boolean sneak:new boolean[]{false,true}) {
                    denied.setShiftKeyDown(sneak);
                    require(!state.useWithoutItem(level,denied,ui).consumesAction()
                        &&snapshot.equals(host.saveWithFullMetadata(level.registryAccess()))
                        &&denied.getInventory().items.stream().allMatch(ItemStack::isEmpty),"denied cover toggle/removal mutated or refunded "+mode);
                }
                allowed.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);allowed.setShiftKeyDown(false);
                require(state.useWithoutItem(level,allowed,ui).consumesAction()&&state.getSignal(level,pos,Direction.DOWN)==15,
                    "authorized ordinary cover adjustment failed");
                allowed.setShiftKeyDown(true);
                require(state.useWithoutItem(level,allowed,hit(pos,Direction.UP)).consumesAction()
                    &&host.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.UP).isEmpty(),"authorized cover removal failed");
                require(allowed.getInventory().items.stream().filter(i->i.is(Gt6Items.REDSTONE_EMITTER_COVER.get())).mapToInt(ItemStack::getCount).sum()==1,"authorized cover refund not exactly one");
                allowed.getInventory().clearContent();allowed.setShiftKeyDown(false);
            }
        }
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=50,batch="b03_gearbox")
    public void paidMagnifierKeepsRefusedRuUntilARealPumpConsumesIt(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,3,3));level.setBlockAndUpdate(pos,box(24809));
        var messages=new java.util.ArrayList<String>();
        var player=new Player(level,pos,0,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"gearbox-inspect")) {
            public boolean isSpectator(){return false;} public boolean isCreative(){return false;}
            public boolean isLocalPlayer(){return true;}
            @Override public void displayClientMessage(net.minecraft.network.chat.Component message,boolean overlay) {
                if(message.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents translated)
                    messages.add(translated.getKey());
            }
        };player.setPos(pos.getCenter().add(2,0,0));
        install(level,pos,player,"wood_treated",Direction.WEST,Direction.SOUTH);
        var host=(CustomGearboxBlockEntity)level.getBlockEntity(pos);var receiver=host.nativeEnergyHandler(Direction.WEST);
        require(receiver.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,16,3),false).acceptedPackets()==3,"initial RU missing");
        tick(host);var saved=host.saveWithFullMetadata(level.registryAccess());int rotation=host.rotationData();
        var lens=tool("magnifying_glass");
        for(int i=0;i<2;i++)require(use(level,pos,Direction.UP,player,lens).consumesAction(),"paid magnifier refused");
        require(messages.equals(List.of("message.gt6modern.custom_gearbox.valid","message.gt6modern.custom_gearbox.valid")),"valid diagnostic changed");
        require(ToolItemStateAdapter.read(lens).orElseThrow().damage()==2&&saved.equals(host.saveWithFullMetadata(level.registryAccess()))
            &&rotation==host.rotationData(),"inspection payment or visible state changed incorrectly");
        level.setBlockAndUpdate(pos.south(),B03AxleTransferGameTests.pump(Direction.SOUTH));
        require(receiver.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,16,1),false).acceptedPackets()==0,"diagnostic lost remainder and accepted replacement");
        tick(host);var pump=(RotationalPumpBlockEntity)level.getBlockEntity(pos.south());
        require(pump.state().storedRu()==48&&host.rotationReading().value()==48,"diagnostic destroyed previously accepted RU");
        require(use(level,pos,Direction.UP,player,tool("softhammer")).consumesAction(),"paid jam toggle failed");
        require(use(level,pos,Direction.UP,player,lens).consumesAction()
            &&messages.getLast().equals("message.gt6modern.custom_gearbox.jammed"),"jammed diagnostic changed");
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,box(24809));
        install(level,pos,player,"wood_treated",Direction.WEST,Direction.EAST);
        require(use(level,pos,Direction.UP,player,lens).consumesAction()
            &&messages.getLast().equals("message.gt6modern.custom_gearbox.invalid"),"invalid diagnostic changed");
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=40,batch="b03_gearbox")
    public void sourceCreativeAssemblyDoesNotConsumeGearOrToolDurability(GameTestHelper helper) {
        var level=helper.getLevel();var player=helper.makeMockPlayer(GameType.CREATIVE);
        var pos=helper.absolutePos(new BlockPos(3,3,3));level.setBlockAndUpdate(pos,box(24809));
        player.setPos(pos.getCenter().add(2,0,0));var wrench=tool("wrench");var before=wrench.copy();
        require(use(level,pos,Direction.WEST,player,wrench).consumesAction(),"creative source assembly rejected");
        require(((CustomGearboxBlockEntity)level.getBlockEntity(pos)).configuration()==16
            &&ItemStack.matches(before,wrench)&&player.getInventory().getItem(9).isEmpty(),"creative work consumed material/durability");
        var axis=tool("monkey_wrench");before=axis.copy();
        require(use(level,pos,Direction.UP,player,axis).consumesAction()&&ItemStack.matches(before,axis)
            &&((CustomGearboxBlockEntity)level.getBlockEntity(pos)).configuration()==144,"creative axis was charged");helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=40,batch="b03_gearbox")
    public void allThirteenPayRealGearAndAxisToolsAndExposeOnlyConfiguredSides(GameTestHelper helper) {
        var level=helper.getLevel();var player=helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos=helper.absolutePos(new BlockPos(3,3,3));player.setPos(pos.getCenter().add(2,0,0));
        int count=0;
        for(var definition:CustomGearboxDefinition.all()) {
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,box(definition.legacyId()));
            var host=(CustomGearboxBlockEntity)level.getBlockEntity(pos);
            String material=definition.materialId().substring("gt6modern:".length());
            install(level,pos,player,material,Direction.WEST,Direction.SOUTH);
            require(host.configuration()==(1<<4|1<<3),"paid adjacent gears geometry");
            for(Direction side:Direction.values()) require((host.nativeEnergyHandler(side)!=null)==(side==Direction.WEST||side==Direction.SOUTH),"unconfigured capability face");
            var monkey=tool("monkey_wrench");
            require(use(level,pos,Direction.UP,player,monkey).consumesAction(),"axis toggle rejected");
            require(host.configuration()==(128|1<<4|1<<3),"monkey wrench did not choose Y axis");
            require(ToolItemStateAdapter.read(monkey).orElseThrow().damage()==100,"axis source payment");
            require(use(level,pos,Direction.DOWN,player,monkey).consumesAction()&&host.configuration()==(1<<4|1<<3),"same-axis toggle did not remove axis");
            long expected=definition.legacyId()==24809?256:definition.maximumSpeed()*16;
            require(host.rotationReading().value()==0&&host.rotationReading().max()==expected,"empty gearbox telemetry/rating");count++;
        }
        require(count==13,"true-box identity count");helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=650,batch="b03_gearbox")
    public void paidCrankAxleTurnGearboxPumpAndNaturalTachometerPostLightLamp(GameTestHelper helper) {
        var level=helper.getLevel();var player=helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos crank=new BlockPos(2,2,3),axlePos=crank.east(),gearPos=axlePos.east();
        BlockPos pumpPos=gearPos.south(),water=pumpPos.south(),sensorPos=gearPos.north(),lamp=sensorPos.north();
        helper.setBlock(crank,Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/placeable/32111"))
            .get().defaultBlockState().setValue(HandCrankBlock.FACING,Direction.EAST));
        // The gearbox itself and adjacent axle are actual Survival BlockItem placements.
        BlockPos absolute=helper.absolutePos(gearPos);helper.setBlock(gearPos.below(),Blocks.STONE);
        player.setPos(absolute.getCenter().add(2,0,0));var stack=new ItemStack(box(24809).getBlock());
        player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        require(((BlockItem)stack.getItem()).place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,hit(absolute.below(),Direction.UP))).consumesAction()&&stack.isEmpty(),"box placement not paid");
        install(level,absolute,player,"wood_treated",Direction.WEST,Direction.SOUTH);
        var axleBlock=Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse("gt6modern:transport/rotational_axle/24800")).get();
        var axleStack=new ItemStack(axleBlock);player.setItemInHand(InteractionHand.MAIN_HAND,axleStack);
        require(((BlockItem)axleStack.getItem()).place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,axleStack,hit(absolute,Direction.WEST))).consumesAction()&&axleStack.isEmpty(),"axle placement not paid");
        var axle=(CatalogTransportBlockEntity)helper.getBlockEntity(axlePos);
        require(axle.axleRuntime().connected(Direction.EAST),"actual axle endpoint whitelist rejected configured gearbox");
        if(!axle.axleRuntime().connected(Direction.WEST)) B03SteamTurbineGameTests.connect(level,helper.absolutePos(axlePos),Direction.WEST,player);
        helper.setBlock(pumpPos,B03AxleTransferGameTests.pump(Direction.SOUTH));
        for(var wall:List.of(water.below(),water.east(),water.west(),water.south()))helper.setBlock(wall,Blocks.STONE);
        helper.setBlock(water,Blocks.WATER);
        helper.setBlock(sensorPos,Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/sensor/31019")).get().defaultBlockState());
        var sensor=(MachineBlockEntity)helper.getBlockEntity(sensorPos);
        sensor.setSensorFacings(Direction.NORTH,Direction.SOUTH);
        while(sensor.sensorState().mode()!=SensorMode.GREATER)sensor.sensorState().cycleMode();
        sensor.sensorState().setSetPoint(0);sensor.sensorState().setAveragingLength(1);sensor.sensorPanelChanged(false);
        helper.setBlock(lamp,Blocks.REDSTONE_LAMP);player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        player.setPos(helper.absolutePos(crank).getCenter());
        for(int time=3;time<=540;time++)helper.runAtTickTime(time,()->helper.useBlock(crank,player));
        helper.runAtTickTime(100,()->{
            var reading=sensor.sensorReading().orElseThrow();
            require(reading.value()==16&&reading.max()==256,"natural Post did not consume prior gearbox output16/256");
            require(helper.getBlockState(lamp).getValue(BlockStateProperties.LIT),"gearbox sensor did not light lamp");
            require(sensor.sensorRedstoneOn(Direction.SOUTH)==0,"sensor emitted into mechanical input");
        });
        helper.runAtTickTime(560,()->{
            var pump=(RotationalPumpBlockEntity)helper.getBlockEntity(pumpPos);
            require(level.getFluidState(helper.absolutePos(water)).isEmpty()&&pump.fluidHandler(Direction.UP).getFluidInTank(0).getAmount()==1000,"real gearbox chain did not remove1000mB water");
            require(pump.state().storedRu()<8192,"actual pump work not debited");
            require(sensor.sensorReading().orElseThrow().value()==0&&!helper.getBlockState(lamp).getValue(BlockStateProperties.LIT),"stopped crank left fabricated output/lamp");helper.succeed();
        });
    }

    @GameTest(template=TEMPLATE,timeoutTicks=40,batch="b03_gearbox")
    public void overspeedProbeIsPureAndAfterGraceBreaksGearsNotTheBox(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3));
        level.setBlockAndUpdate(pos,box(24809));var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));
        install(level,pos,player,"wood_treated",Direction.WEST,Direction.SOUTH);
        var host=(CustomGearboxBlockEntity)level.getBlockEntity(pos);var cap=host.nativeEnergyHandler(Direction.WEST);
        var packet=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,17,1);var saved=host.saveWithoutMetadata(level.registryAccess());
        require(cap.receive(packet,true).acceptedPackets()==1&&saved.equals(host.saveWithoutMetadata(level.registryAccess())),"overspeed simulation mutated box");
        require(cap.receive(packet,false).acceptedPackets()==1&&host.configuration()!=0,"ten-tick grace broke gears early");
        helper.startSequence().thenIdle(12).thenExecute(()->{
            require(cap.receive(packet,false).acceptedPackets()==1,"overspeed packet not consumed");
            require(level.getBlockEntity(pos)==host&&host.configuration()==0,"overspeed destroyed box or retained gears");
            var drops=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(pos).inflate(2));
            int gears=drops.stream().filter(d->d.getItem().is(part("gear_gt","wood_treated",1).getItem())).mapToInt(d->d.getItem().getCount()).sum();
            int scraps=drops.stream().filter(d->d.getItem().is(part("scrap_gt","wood_treated",1).getItem())).mapToInt(d->d.getItem().getCount()).sum();
            require(gears==1&&scraps>=9&&scraps<=35,"overspeed gearCount-1 / scrap9..35 salvage");
            require(drops.stream().noneMatch(d->d.getItem().is(host.getBlockState().getBlock().asItem())),"overspeed emitted box drop");
            require(cap.receive(packet,false).acceptedPackets()==0,"stale disconnected handle consumed second break");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=50,batch="b03_gearbox")
    public void realAxlePlacementRejectsEmptyGenericAndQuarantinedGearboxHosts(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(4,3,3));
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));
        var axleBlock=Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse("gt6modern:transport/rotational_axle/24800")).get();
        for(int scenario=0;scenario<4;scenario++) {
            level.setBlockAndUpdate(pos.west(),Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos,scenario==1?genericHost():box(24809));
            if(scenario>=2) {
                install(level,pos,player,"wood_treated",Direction.WEST,Direction.SOUTH);
                if(scenario==2) {
                    var saved=level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess());
                    saved.getCompound("gt6modern_custom_gearbox").putInt("schema_version",2);
                    level.removeBlockEntity(pos);
                    level.setBlockEntity(net.minecraft.world.level.block.entity.BlockEntity.loadStatic(pos,box(24809),saved,level.registryAccess()));
                }
            }
            var stack=new ItemStack(axleBlock);player.setItemInHand(InteractionHand.MAIN_HAND,stack);
            require(((BlockItem)stack.getItem()).place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,hit(pos,Direction.WEST))).consumesAction()&&stack.isEmpty(),"real axle placement failed");
            var axle=(CatalogTransportBlockEntity)level.getBlockEntity(pos.west());
            require(axle.axleRuntime().connected(Direction.EAST)==(scenario==3),"axle whitelist accepted empty/generic/quarantine or rejected real configured host: "+scenario);
        }
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=40,batch="b03_gearbox")
    public void deniedAndMissingGearToolsDoNotChargeAndRemovalReturnsExactlyOneGear(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3));level.setBlockAndUpdate(pos,box(24809));
        var denied=new net.minecraft.world.entity.player.Player(level,BlockPos.ZERO,0,
            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"gearbox-denied")) {
            public boolean isSpectator(){return false;}public boolean isCreative(){return false;}public boolean isLocalPlayer(){return true;}
            @Override public boolean mayUseItemAt(BlockPos target,Direction face,ItemStack stack){return false;}
        };
        denied.setPos(pos.getCenter().add(2,0,0));denied.getInventory().setItem(9,part("gear_gt","wood_treated",1));
        var wrench=tool("wrench");var before=wrench.copy();var host=(CustomGearboxBlockEntity)level.getBlockEntity(pos);
        require(!use(level,pos,Direction.WEST,denied,wrench).consumesAction()&&host.configuration()==0,"protected position changed");
        require(ItemStack.matches(before,wrench)&&denied.getInventory().getItem(9).getCount()==1,"denied action paid tool or gear");
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));
        require(!use(level,pos,Direction.WEST,player,wrench).consumesAction()&&ItemStack.matches(before,wrench),"missing gear charged tool");
        player.getInventory().setItem(9,part("gear_gt","steel",1));
        require(!use(level,pos,Direction.WEST,player,wrench).consumesAction()&&ItemStack.matches(before,wrench),"wrong material charged tool");
        player.getInventory().setItem(9,ItemStack.EMPTY);install(level,pos,player,"wood_treated",Direction.WEST);
        var remove=tool("wrench");require(use(level,pos,Direction.WEST,player,remove).consumesAction()&&host.configuration()==0,"gear removal failed");
        int returned=player.getInventory().items.stream().filter(i->i.is(part("gear_gt","wood_treated",1).getItem())).mapToInt(ItemStack::getCount).sum();
        require(returned==1&&ToolItemStateAdapter.read(remove).orElseThrow().damage()==100,"removal refund/payment must be exactly one gear/100 wear");
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=50,batch="b03_gearbox")
    public void paidSixFaceShuttersRevokeCachedReceiversAndPreventRealAxleConnections(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3));
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));
        var packet=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,16,1);
        var axleBlock=Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse("gt6modern:transport/rotational_axle/24800")).get();
        for(Direction side:Direction.values()) {
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,box(24809));
            for(Direction clear:Direction.values())level.setBlockAndUpdate(pos.relative(clear),Blocks.AIR.defaultBlockState());
            Direction other=side.getAxis()==Direction.Axis.Y?Direction.EAST:Direction.UP;
            install(level,pos,player,"wood_treated",side,other);var host=(CustomGearboxBlockEntity)level.getBlockEntity(pos);
            var stale=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);require(stale!=null,"configured receiver missing");
            var shutter=new ItemStack(Gt6Items.SHUTTER_COVER.get());require(use(level,pos,side,player,shutter).consumesAction()&&shutter.isEmpty(),"shutter not paid");
            player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            require(level.getBlockState(pos).useWithoutItem(level,player,hit(pos,side)).consumesAction(),"shutter not toggled");
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side)==null
                &&level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,other)!=null,"cover was not side-local");
            var snapshot=host.saveWithFullMetadata(level.registryAccess());
            require(stale.receive(packet,true).acceptedPackets()==0&&stale.receive(packet,false).acceptedPackets()==0
                &&snapshot.equals(host.saveWithFullMetadata(level.registryAccess())),"closed side cached receiver mutated host");
            var axleStack=new ItemStack(axleBlock);player.setItemInHand(InteractionHand.MAIN_HAND,axleStack);
            require(((BlockItem)axleStack.getItem()).place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,axleStack,hit(pos,side))).consumesAction(),"covered-side axle placement failed");
            var axle=(CatalogTransportBlockEntity)level.getBlockEntity(pos.relative(side));
            require(!axle.axleRuntime().connected(side.getOpposite()),"closed cover accepted axle connection");
            var wrench=tool("wrench");var before=wrench.copy();
            require(!use(level,pos.relative(side),side.getOpposite(),player,wrench).consumesAction()&&ItemStack.matches(before,wrench),"cover-blocked axle wrench charged");
        }
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=50,batch="b03_gearbox")
    public void invalidOpposedGearsLoseInputUntilPaidAxisAndFullInventoryRemovalDropsOnce(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3));level.setBlockAndUpdate(pos,box(24809));
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));
        install(level,pos,player,"wood_treated",Direction.WEST,Direction.EAST);
        level.setBlockAndUpdate(pos.east(),B03AxleTransferGameTests.pump(Direction.EAST));
        var pump=(RotationalPumpBlockEntity)level.getBlockEntity(pos.east());var host=(CustomGearboxBlockEntity)level.getBlockEntity(pos);
        var packet=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,16,2);
        require(host.nativeEnergyHandler(Direction.WEST).receive(packet,false).acceptedPackets()==2,"invalid geometry must keep source loss acceptance");
        tick(host);require(pump.state().storedRu()==0,"invalid opposing gears emitted energy");
        var axis=tool("monkey_wrench");require(use(level,pos,Direction.EAST,player,axis).consumesAction()
            &&host.configuration()==112&&ToolItemStateAdapter.read(axis).orElseThrow().damage()==100,"paid axis did not repair geometry");
        require(host.nativeEnergyHandler(Direction.WEST).receive(packet,false).acceptedPackets()==2,"repaired geometry rejected input");tick(host);
        require(pump.state().storedRu()==32,"repaired geometry did not drive actual pump");
        for(int slot=0;slot<player.getInventory().getContainerSize();slot++)player.getInventory().setItem(slot,new ItemStack(Items.STONE,64));
        var remove=tool("wrench");require(use(level,pos,Direction.WEST,player,remove).consumesAction()&&host.configuration()==96,"full inventory gear removal failed");
        int dropped=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(pos).inflate(2)).stream()
            .filter(entity->entity.getItem().is(part("gear_gt","wood_treated",1).getItem())).mapToInt(entity->entity.getItem().getCount()).sum();
        require(dropped==1&&ToolItemStateAdapter.read(remove).orElseThrow().damage()==100,"full inventory removal did not drop exactly one paid gear");
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=40,batch="b03_gearbox")
    public void paidEmitterUsesRealFaceUiWeakStrongQueriesAndNeighborLampUpdates(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3)),lamp=pos.north();
        level.setBlockAndUpdate(pos,box(24809));level.setBlockAndUpdate(lamp,Blocks.REDSTONE_LAMP.defaultBlockState());
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));cover(level,pos,player,Direction.NORTH);
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        var minus=new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(pos.getX()+.875,pos.getY()+.875,pos.getZ()),Direction.NORTH,pos,false);
        require(level.getBlockState(pos).useWithoutItem(level,player,minus).consumesAction(),"emitter UI did not handle click");
        var state=level.getBlockState(pos);
        require(state.getSignal(level,pos,Direction.SOUTH)==15&&state.getDirectSignal(level,pos,Direction.SOUTH)==0,"weak emitter used wrong face/output mode");
        for(Direction query:Direction.values())if(query!=Direction.SOUTH)require(state.getSignal(level,pos,query)==0,"emitter leaked another face");
        require(level.getBlockState(lamp).getValue(BlockStateProperties.LIT),"paid emitter did not notify real lamp");
        require(use(level,pos,Direction.NORTH,player,new ItemStack(Items.SHEARS)).consumesAction()
            &&state.getDirectSignal(level,pos,Direction.SOUTH)==15,"real shears did not enable strong output");
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        var plus=new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(pos.getX()+.125,pos.getY()+.875,pos.getZ()),Direction.NORTH,pos,false);
        require(state.useWithoutItem(level,player,plus).consumesAction()&&state.getSignal(level,pos,Direction.SOUTH)==0
            &&state.getDirectSignal(level,pos,Direction.SOUTH)==0,"UI wrap-to-zero retained weak/strong signal");
        helper.runAfterDelay(6,()->{require(!level.getBlockState(lamp).getValue(BlockStateProperties.LIT),"lamp retained removed cover signal");helper.succeed();});
    }

    /** Same-dimension controlled pairing as PortalCoverGameTests; both relays and targets are physical BEs. */
    @GameTest(template=TEMPLATE,timeoutTicks=50,batch="b03_gearbox")
    public void realPortalReturnLoopCannotRefillItsEmittingOwnerOrRecurseThroughFreeAxis(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3)),p=pos.east(),q=pos.west();
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(0,0,2));
        var portal=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/portal/32001")).get();
        for(boolean freeAxis:new boolean[]{false,true}) {
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,box(24809));
            if(!freeAxis)install(level,pos,player,"wood_treated",Direction.NORTH,Direction.EAST);
            require(use(level,pos,Direction.EAST,player,tool("monkey_wrench")).consumesAction(),"loop axis was not paid");
            var host=(CustomGearboxBlockEntity)level.getBlockEntity(pos);require(host.configuration()==(freeAxis?64:100),"wrong loop geometry");
            level.setBlockAndUpdate(p,portal.defaultBlockState());level.setBlockAndUpdate(q,portal.defaultBlockState());
            var first=(MachineBlockEntity)level.getBlockEntity(p);var second=(MachineBlockEntity)level.getBlockEntity(q);
            var pairing=org.gt6modern.neoforge.machine.PortalChannels.pairingFor(first.portal().channel());
            try {
                for(var endpoint:new MachineBlockEntity[]{first,second}) {
                    var diamond=new ItemStack(Items.DIAMOND);require(use(level,endpoint.getBlockPos(),Direction.UP,player,diamond).consumesAction()&&diamond.isEmpty(),"real portal diamond was not paid");
                    endpoint.portal().tickServer(level,endpoint.getBlockPos(),0);
                }
                // Only the registered identity is read reflectively, as in the existing B04
                // cross-world fixtures. Activation, registration and all energy operations are real.
                long firstId=portalNodeId(first.portal()),secondId=portalNodeId(second.portal());
                String dimension=level.dimension().location().toString();
                pairing.register(new org.gt6modern.core.machine.portal.PortalEndpoint(firstId,pairing.channel(),
                    org.gt6modern.core.machine.portal.PortalSide.A,dimension,p.getX(),p.getY(),p.getZ(),true));
                pairing.register(new org.gt6modern.core.machine.portal.PortalEndpoint(secondId,pairing.channel(),
                    org.gt6modern.core.machine.portal.PortalSide.B,dimension,q.getX(),q.getY(),q.getZ(),true));
                require(first.portal().targetNodeId()==secondId,"controlled physical portal pair was not established");
                var portalView=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,p,Direction.WEST);
                require(portalView!=null&&portalView.acceptsEnergyType(StarterEnergyTypes.KINETIC_ROTATION),"real portal did not resolve box WEST receiver");
                var input=host.nativeEnergyHandler(freeAxis?Direction.WEST:Direction.NORTH);
                var packet=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,freeAxis?16:-16,3);
                require(input.receive(packet,false).acceptedPackets()==(freeAxis?0:3),"loop charged a recursively rejected free-axis offer");
                tick(host); // Previously infinite: portal refill exactly canceled every power subtraction.
                require(host.rotationReading().value()==0,"self-returned packets inflated transfer telemetry");
                level.setBlockAndUpdate(p,B03AxleTransferGameTests.pump(Direction.EAST));
                var pump=(RotationalPumpBlockEntity)level.getBlockEntity(p);
                require(portalView.receive(packet,false).acceptedPackets()==0&&pump.state().storedRu()==0,"stale portal cache adopted the replacement consumer");
                long accepted=input.receive(packet,false).acceptedPackets();
                require(accepted==(freeAxis?3:0),"retained geared buffer was charged twice, or free-axis forward rejected");
                tick(host);require(pump.state().storedRu()==48,"portal loop duplicated/lost the single three-packet budget");
                require(host.rotationReading().value()==(freeAxis?0:48),"telemetry did not count only real geared output");
                tick(host);require(pump.state().storedRu()==48&&host.rotationReading().value()==0,"next tick replayed the portal budget");
            } finally {
                first.portal().unregister();second.portal().unregister();
                level.setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(q,Blocks.AIR.defaultBlockState());
            }
        }
        helper.succeed();
    }

    private static long portalNodeId(org.gt6modern.neoforge.machine.PortalRuntime portal) {
        try {
            var field=org.gt6modern.neoforge.machine.PortalRuntime.class.getDeclaredField("nodeId");field.setAccessible(true);return field.getLong(portal);
        } catch(ReflectiveOperationException failure) {throw new net.minecraft.gametest.framework.GameTestAssertException("portal node identity: "+failure);}
    }

    @GameTest(template=TEMPLATE,timeoutTicks=60,batch="b03_gearbox")
    public void filledCanonicalBucketsPayActualAssemblyAndReturnOneEmptyBucket(GameTestHelper helper) {
        var cookie=net.minecraft.server.network.CommonListenerCookie.createInitial(
            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"b03-gearbox"),false);
        var player=new net.minecraft.server.level.ServerPlayer(helper.getLevel().getServer(),helper.getLevel(),cookie.gameProfile(),cookie.clientInformation());
        var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        try {
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection,player,cookie);
        player.setGameMode(GameType.SURVIVAL);
        require(!player.isCreative()&&!player.isSpectator(),"actual Survival table consumer required");
        BlockPos pos=helper.absolutePos(new BlockPos(1,1,1));
        helper.getLevel().setBlockAndUpdate(pos,Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/5000181")).get().defaultBlockState());
        player.setPos(pos.getCenter());player.gameMode.useItemOn(player,helper.getLevel(),ItemStack.EMPTY,InteractionHand.MAIN_HAND,hit(pos,Direction.UP));
        require(player.containerMenu instanceof ToolCraftingTableMenu,"real table menu missing");
        var menu=(ToolCraftingTableMenu)player.containerMenu;var table=(ToolCraftingTableBlockEntity)helper.getLevel().getBlockEntity(pos);
        for(boolean early:new boolean[]{false,true}) {
            var fluid=Gt6Fluids.source(org.gt6modern.core.fluid.FluidId.parse("gt6modern:"+(early?"seed_oil":"lubricant"))).get();
            var tank=new FluidTank(1000);tank.setFluid(new FluidStack(fluid,1000));
            var fill=FluidUtil.tryFillContainer(new ItemStack(Items.BUCKET),tank,1000,player,true);
            require(fill.isSuccess()&&tank.isEmpty(),"canonical bucket did not consume1000mB from supplied tank");
            var bucket=fill.getResult();require(bucket.is(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:"+(early?"seed_oil":"lubricant")+"_bucket"))),"filled bucket identity");
            int id=early?24779:24829,axle=id-8;String material=early?"brass":"steel";
            List<ItemStack> grid=new ArrayList<>(java.util.Collections.nCopies(9,ItemStack.EMPTY));
            grid.set(0,tool("wrench"));grid.set(2,bucket);grid.set(4,part("casing_machine",material,1));
            for(int slot:new int[]{1,3,5})grid.set(slot,new ItemStack(axleBox(axle).getBlock()));
            for(int slot=0;slot<9;slot++)table.inventory().setStackInSlot(21+slot,grid.get(slot));menu.broadcastChanges();
            var recipe=(CraftingRecipe)helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b03/custom_gearbox_"+id)).orElseThrow().value();
            var input=CraftingInput.of(3,3,grid);require(recipe.matches(input,helper.getLevel()),"source assembly mismatch");
            var expected=recipe.assemble(input,helper.getLevel().registryAccess());
            for(int i=0;i<menu.matchingResultCount()&&!ItemStack.matches(menu.getSlot(33).getItem(),expected);i++)menu.clickMenuButton(player,menu.resultRequest(ToolCraftingTableMenu.NEXT_RESULT));
            require(ItemStack.matches(menu.getSlot(33).getItem(),expected),"recipe result not selectable");
            int request=menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT);require(menu.clickMenuButton(player,request),"TAKE rejected");
            require(ItemStack.matches(menu.getCarried(),expected),"TAKE result wrong");menu.setCarried(ItemStack.EMPTY);
            int emptyBuckets=0,remainingOil=0;
            for(int slot=0;slot<table.inventory().getSlots();slot++) {
                var s=table.inventory().getStackInSlot(slot);if(s.is(Items.BUCKET))emptyBuckets+=s.getCount();if(s.is(bucket.getItem()))remainingOil+=s.getCount();
            }
            for(var s:player.getInventory().items){if(s.is(Items.BUCKET))emptyBuckets+=s.getCount();if(s.is(bucket.getItem()))remainingOil+=s.getCount();}
            require(emptyBuckets==1&&remainingOil==0,"TAKE must consume oil and return exactly one empty bucket");
            require(ToolItemStateAdapter.read(table.inventory().getStackInSlot(21)).orElseThrow().damage()==800,"actual source crafting wrench wear");
            menu.clickMenuButton(player,request);require(menu.getCarried().isEmpty(),"stale TAKE duplicated box");
            for(int slot=0;slot<table.inventory().getSlots();slot++)table.inventory().setStackInSlot(slot,ItemStack.EMPTY);
            player.getInventory().clearContent();menu.broadcastChanges();
        }
        helper.succeed();
        } finally { GameTestPlayers.release(player); }
    }
}
