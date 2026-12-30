// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.UUID;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.Items;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.gametest.GameTestPlayers;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.BasicProcessingConfig;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.energy.EnergyPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.item.ConstructionFoamSprayState;
import org.gt6modern.neoforge.attachment.SideAttachmentInteractions;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import org.gt6modern.neoforge.registration.Gt6Items;
import static org.gt6modern.neoforge.transport.B04FluidPipeContactGameTests.*;

@GameTestHolder("gt6modern") @PrefixGameTestTemplate(false)
public final class B04FluidPipeFoamGameTests {
    static Player player(GameTestHelper h, String name) {
        var player = new FakePlayer(h.getLevel(), new com.mojang.authlib.GameProfile(UUID.randomUUID(), name));
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }
    static ItemStack can(int id) { return new ItemStack(BuiltInRegistries.ITEM.get(ConstructionFoamSprayState.id(id))); }
    static InteractionResult use(GameTestHelper h, CatalogTransportBlockEntity pipe, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setPos(Vec3.atCenterOf(pipe.getBlockPos()).add(0, 0, 2));
        return stack.getItem().onItemUseFirst(stack, new UseOnContext(h.getLevel(), player, InteractionHand.MAIN_HAND, stack,
            new BlockHitResult(Vec3.atCenterOf(pipe.getBlockPos()).add(0, 0, .5), Direction.SOUTH, pipe.getBlockPos(), false)));
    }
    private static InteractionResult placeCoated(GameTestHelper h, BlockPos target, Player player, ItemStack stack) {
        h.getLevel().setBlock(target.below(), Blocks.STONE.defaultBlockState(), 3);
        player.setPos(Vec3.atCenterOf(target).add(0, 0, 2)); player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var context = new net.minecraft.world.item.context.BlockPlaceContext(new UseOnContext(h.getLevel(), player,
            InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atBottomCenterOf(target), Direction.UP, target.below(), false)));
        return ((CatalogTransportBlockItem)stack.getItem()).place(context);
    }
    @GameTest(template = TEMPLATE)
    public static void driedItemRejectsFullCubeEntityOverlapBeforeConsumingThenPlaces(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26120,pos);var owner=player(h,"foam-place-owner");
        require(use(h,pipe,owner,can(1132)).consumesAction()&&use(h,pipe,owner,can(1198)).consumesAction(),"paid dry placement source");
        ItemStack drop=new ItemStack(pipe.getBlockState().getBlock());pipe.foam().writeItem(drop);
        var target=pos.east(2);var blocker=cow(h,target);blocker.setPos(target.getX()+.5,target.getY()+.75,target.getZ()+.5);
        var other=player(h,"foam-place-other");
        require(!placeCoated(h,target,other,drop).consumesAction()&&drop.getCount()==1&&h.getLevel().isEmptyBlock(target),"final full-cube obstruction must reject before payment");
        blocker.discard();
        require(placeCoated(h,target,other,drop).consumesAction()&&drop.isEmpty(),"unobstructed coated item placement");
        var placed=(CatalogTransportBlockEntity)h.getLevel().getBlockEntity(target);
        require(placed.foam().state().dried()&&placed.foam().allows(other)&&!placed.foam().allows(owner),"placed item rebinds ownership");
        h.succeed();
    }
    @GameTest(template = TEMPLATE)
    public static void removingDryFoamImmediatelyUpdatesVanillaFaceSupport(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2));var pipe=place(h,26120,pos);var owner=player(h,"foam-support");
        require(use(h,pipe,owner,can(1100)).consumesAction()&&use(h,pipe,owner,can(1198)).consumesAction(),"paid dry support");
        var torch=Blocks.TORCH.defaultBlockState();
        require(torch.canSurvive(h.getLevel(),pos.above()),"dry full face supports vanilla torch");
        h.getLevel().setBlock(pos.above(),torch,3);
        require(h.getLevel().getBlockState(pos.above()).is(Blocks.TORCH),"actual torch installed");
        require(use(h,pipe,owner,can(1196)).consumesAction(),"paid coating removal");
        require(!torch.canSurvive(h.getLevel(),pos.above())&&h.getLevel().isEmptyBlock(pos.above()),"support change must immediately drop unsupported torch");
        h.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void allCatalogDiametersUseRealSpraysWithoutChangingAnyFluidChannel(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(2, 2, 2)); var player = player(h, "foam-diameters");
        int accepted = 0, rejected = 0;
        for (var entry : CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE)) {
            var pipe = place(h, entry.legacyId(), pos);
            for (int channel = 0; channel < pipe.fluidHandler(null).getTanks(); channel++) {
                var water = new FluidStack(Fluids.WATER, 5);
                water.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("foam-channel-" + channel));
                fill(pipe, water);
            }
            CompoundTag before = pipe.fluidPipeRuntime().save(h.getLevel().registryAccess());
            ItemStack spray = can(1100); ItemStack original = spray.copy();
            boolean success = use(h, pipe, player, spray).consumesAction();
            if (entry.diameterPixels() < 16) {
                accepted++; require(success && pipe.foam().state().foamed(), "eligible catalog pipe must coat " + entry.legacyId());
                require(ConstructionFoamSprayState.remaining(player.getMainHandItem()) == 2550, "exact ten-unit payment");
            } else {
                rejected++; require(!success && !pipe.foam().state().foamed(), "full diameter must reject");
                require(ItemStack.isSameItemSameComponents(original, player.getMainHandItem()), "failed spray changed capacity");
            }
            require(before.equals(pipe.fluidPipeRuntime().save(h.getLevel().registryAccess())), "coating changed fluid channels");
            for (int channel = 0; channel < pipe.fluidHandler(null).getTanks(); channel++)
                pipe.fluidHandler(null).drain(pipe.fluidHandler(null).getFluidInTank(channel).copy(), FluidAction.EXECUTE);
            h.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        require(accepted == 160 && rejected == 120, "frozen eligible/full-diameter counts");
        var axle = place(h, CompleteTransportCatalog.loadDefault().entries(TransportKind.ROTATIONAL_AXLE).getFirst().legacyId(), pos);
        require(axle.foam() == null && !use(h, axle, player, can(1100)).consumesAction(), "non-fluid lane rejected");
        h.succeed();
    }
    @GameTest(template = TEMPLATE)
    public static void ownedWetDryCoverAndHarvestPermissionsAndItemRebinding(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(2, 2, 2)); var pipe = place(h, 26122, pos);
        var owner = player(h, "foam-owner"); var other = player(h, "foam-other");
        require(use(h, pipe, owner, can(1132 + 2 * 13)).consumesAction(), "owned magenta spray");
        require(pipe.foam().allows(other), "wet owned foam must remain open");
        var wetCollision = pipe.getBlockState().getCollisionShape(h.getLevel(), pos);
        require(!wetCollision.equals(net.minecraft.world.phys.shapes.Shapes.block()), "wet collision remains pipe");
        require(use(h, pipe, other, can(1198)).consumesAction(), "other may harden wet owned foam");
        require(pipe.foam().state().dried() && !pipe.foam().allows(other) && pipe.foam().allows(owner), "dry ownership enforced");
        require(pipe.getBlockState().getCollisionShape(h.getLevel(), pos).bounds().equals(net.minecraft.world.phys.shapes.Shapes.block().bounds()), "dry collision is full cube");
        require(pipe.getBlockState().getLightBlock(h.getLevel(),pos)==15, "dry coating blocks light");
        for (Direction face : Direction.values()) require(pipe.getBlockState().getFlammability(h.getLevel(),pos,face)==0
            && pipe.getBlockState().getFireSpreadSpeed(h.getLevel(),pos,face)==0, "foam surface cannot spread fire");
        var dryBlock=(CatalogTransportBlock)pipe.getBlockState().getBlock();
        var foamBlock=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:cfoam"));
        require(dryBlock.getExplosionResistance(pipe.getBlockState(),h.getLevel(),pos,null)
            == Math.max(dryBlock.getExplosionResistance(),foamBlock.getExplosionResistance()), "dry source explosion resistance maximum");
        ItemStack remover = can(1196);
        require(!use(h, pipe, other, remover).consumesAction() && ConstructionFoamSprayState.remaining(remover) == 2560, "unauthorized removal cannot consume");
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0,0,.5), Direction.SOUTH, pos, false);
        require(SideAttachmentInteractions.useWithoutItem(h.getLevel(),pos,other,hit)==InteractionResult.FAIL,
            "unauthorized empty-hand cover path denied");
        var cover = new ItemStack(Gt6Items.REDSTONE_EMITTER_COVER.get());
        require(SideAttachmentInteractions.useItemOn(cover, h.getLevel(), pos, other, hit) == net.minecraft.world.ItemInteractionResult.FAIL
            && cover.getCount() == 1, "unauthorized cover denied before consumption");
        var block = (CatalogTransportBlock) pipe.getBlockState().getBlock();
        require(!block.onDestroyedByPlayer(pipe.getBlockState(), h.getLevel(), pos, other, true, Fluids.EMPTY.defaultFluidState()), "unauthorized break denied");
        require(block.canHarvestBlock(pipe.getBlockState(), h.getLevel(), pos, owner), "owner may harvest");
        var picked = block.getCloneItemStack(h.getLevel(), pos, pipe.getBlockState());
        var drop = Block.getDrops(pipe.getBlockState(), h.getLevel(), pos, pipe).stream().filter(s -> s.is(block.asItem())).findFirst().orElseThrow();
        require(CatalogFluidPipeFoam.itemState(drop).equals(CatalogFluidPipeFoam.itemState(picked)) && CatalogFluidPipeFoam.itemState(drop).owner() == null, "coated drop/pick strips previous owner only");
        var target = pos.east(2);
        require(placeCoated(h, target, other, drop).consumesAction() && drop.isEmpty(), "actual coated BlockItem placement consumes drop");
        var next = (CatalogTransportBlockEntity) h.getLevel().getBlockEntity(target);
        require(next.foam().allows(other) && !next.foam().allows(owner) && next.foam().state().color() == 13, "placement rebinds owner and keeps color");
        require(use(h, pipe, owner, can(1196)).consumesAction() && !pipe.foam().state().foamed(), "owner removal clears coating and ownership");
        h.succeed();
    }
    @GameTest(template = TEMPLATE)
    public static void stackedDeniedPartialFinalAndCreativeUsesKeepExactCharge(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(2, 2, 2)); var pipe = place(h, 26122, pos); var player = player(h, "foam-charge");
        var denied = new FakePlayer(h.getLevel(), new com.mojang.authlib.GameProfile(UUID.randomUUID(), "foam-edit-denied")) {
            @Override public boolean mayUseItemAt(BlockPos target, Direction face, ItemStack stack) { return false; }
        };
        denied.setGameMode(GameType.SURVIVAL);
        ItemStack deniedCan = can(1100);
        require(!use(h,pipe,denied,deniedCan).consumesAction() && ConstructionFoamSprayState.remaining(denied.getMainHandItem())==2560
            && !pipe.foam().state().foamed(), "edit-denied actor cannot coat or consume");
        ItemStack stacked = can(1100); stacked.setCount(2);
        require(!use(h, pipe, player, stacked).consumesAction() && stacked.getCount() == 2, "stacked spray rejected");
        player.setShiftKeyDown(true);
        require(!use(h, pipe, player, can(1100)).consumesAction() && !pipe.foam().state().foamed(), "sneaking apply rejected");
        player.setShiftKeyDown(false);
        for (int amount : new int[]{1, 9, 10}) {
            ItemStack partial = can(1101); CompoundTag data = new CompoundTag(), charge = new CompoundTag();
            charge.putInt("schema", 1); charge.putInt("remaining", amount); data.put(ConstructionFoamSprayState.KEY, charge);
            partial.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            require(use(h, pipe, player, partial).consumesAction() == (amount == 10), "whole connector cost required");
            if (amount < 10) require(ConstructionFoamSprayState.remaining(player.getMainHandItem()) == amount, "short charge retained");
        }
        require(player.getMainHandItem().is(can(999).getItem()), "last operation yields empty can");
        ItemStack full = can(1100); require(!use(h, pipe, player, full).consumesAction() && ConstructionFoamSprayState.remaining(player.getMainHandItem()) == 2560, "repeated failure never changes full can");
        var creativePipe = place(h, 26122, pos.east(2)); player.getAbilities().instabuild = true;
        ItemStack creative = can(1100); require(use(h, creativePipe, player, creative).consumesAction(), "creative apply");
        require(ItemStack.isSameItemSameComponents(creative, player.getMainHandItem()) && ConstructionFoamSprayState.remaining(creative) == 2560, "creative no conversion or consumption");
        h.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void wetContactStillDamagesAndDryBlocksOnlyContact(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(2,2,2)); var pipe = place(h,26100,pos); var player=player(h,"foam-contact");
        fill(pipe, fluid(pipe,false)); require(use(h,pipe,player,can(1100)).consumesAction(),"wet coat");
        var wetCow=cow(h,pos); var dryCow=cow(h,pos);
        h.startSequence().thenIdle(3).thenExecute(()->{
            require(pipe.fluidPipeTemperatureReading().orElseThrow().value()==373,"natural hot observation");
            pipe.fluidPipeRuntime().entityInside(pipe,wetCow);
            require(wetCow.getHealth()<wetCow.getMaxHealth(),"wet foam retains direct contact damage");
            require(use(h,pipe,player,can(1198)).consumesAction(),"paid hardening");
            pipe.fluidPipeRuntime().entityInside(pipe,dryCow);
            require(dryCow.getHealth()==dryCow.getMaxHealth(),"dry suppresses direct contact only");
            require(pipe.fluidHandler(null).getFluidInTank(0).getAmount()==100,"contact/foam conserve fluid");
            wetCow.discard();dryCow.discard();
        }).thenSucceed();
    }
    @GameTest(template = TEMPLATE)
    public static void driedFoamStillLeaksGasAndOvertemperatureDestroysPipe(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,2,2)); h.getLevel().setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);
        var pipe=place(h,26000,pos); var player=player(h,"foam-hazard");
        require(use(h,pipe,player,can(1100)).consumesAction() && use(h,pipe,player,can(1198)).consumesAction(),"actual dry wood pipe");
        var steam=new FluidStack(org.gt6modern.neoforge.fluid.Gt6Fluids.STEAM.get(),40);
        steam.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("foam-hazard-"+UUID.randomUUID()));
        var pool=EnderGarbageFluidPool.get(h.getLevel()); long before=B04FluidPipeGasLeakGameTests.quantity(pool,steam);
        fill(pipe,steam); var rolls=new java.util.concurrent.atomic.AtomicInteger();
        require(pipe.fluidPipeRuntime().tickServer(h.getLevel(),pipe,bound->{require(bound==100,"overheat rng only");rolls.incrementAndGet();return 0;})==8,"dry gas leakage consumes eight before destruction");
        require(rolls.get()==1 && pipe.isRemoved() && h.getLevel().getBlockState(pos).is(Blocks.FIRE),"dry coating does not prevent internal overheat");
        require(B04FluidPipeGasLeakGameTests.quantity(pool,steam)-before==40,"all leaked plus destroyed fluid recovered once");
        h.succeed();
    }
    @GameTest(template = TEMPLATE)
    public static void dryFoamDoesNotSuppressAcidOrPlasmaLeakEffects(GameTestHelper h) {
        int[] pipes = {26003, 26040}; int[] amounts = {40, 90}; int[] leaked = {16, 64};
        String[] fluids = {"sulfuric_acid", "nitrogenplasma"};
        var player = player(h, "foam-acid-plasma"); var pool = EnderGarbageFluidPool.get(h.getLevel());
        for (int i = 0; i < pipes.length; i++) {
            var pos = h.absolutePos(new BlockPos(2 + 2 * i, 2, 2)); var pipe = place(h, pipes[i], pos);
            require(use(h, pipe, player, can(1100)).consumesAction() && use(h, pipe, player, can(1198)).consumesAction(), "paid dry hazard fixture");
            var stack = new FluidStack(org.gt6modern.neoforge.fluid.Gt6Fluids.source(
                org.gt6modern.core.fluid.FluidId.parse("gt6modern:" + fluids[i])).get(), amounts[i]);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("dry-foam-hazard-" + UUID.randomUUID()));
            long before = B04FluidPipeGasLeakGameTests.quantity(pool, stack);
            var exposed = cow(h, pos); exposed.setPos(pos.getX()+1.4, pos.getY()+.8, pos.getZ()+.5);
            fill(pipe, stack);
            require(pipe.fluidPipeRuntime().tickServer(h.getLevel(), pipe, bound -> 99) == leaked[i], "coating cannot change leak debit");
            require(exposed.getHealth() < exposed.getMaxHealth(), "dry foam cannot protect from ranged leak damage");
            if (i == 0) require(exposed.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "dry acid poisoning");
            require(pipe.fluidPipeRuntime().storedAmount(0) + B04FluidPipeGasLeakGameTests.quantity(pool, stack) - before == amounts[i], "dry leak conservation");
            exposed.discard();
        }
        h.succeed();
    }

@GameTest(template = TEMPLATE, timeoutTicks = 700)
public static void paidEmptyCanAndNaturalCannerTicksProduceUsableFoam(GameTestHelper h) {
    var level = h.getLevel();
    var player = GameTestPlayers.create(h);
    player.setGameMode(GameType.SURVIVAL);
    var tablePos = h.absolutePos(new BlockPos(2, 1, 2));
    level.setBlockAndUpdate(tablePos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse(
        "gt6modern:machine/tool_machine/5000181")).get().defaultBlockState());
    player.setPos(tablePos.getX() + 2, tablePos.getY(), tablePos.getZ());
    var table = (ToolCraftingTableBlockEntity) level.getBlockEntity(tablePos);
    player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
        new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(tablePos)
            .add(0, .5, 0), Direction.UP, tablePos, false));
    require(player.containerMenu instanceof ToolCraftingTableMenu, "native tool table did not open");
    var menu = (ToolCraftingTableMenu) player.containerMenu;
    var grid = java.util.List.of(new ItemStack(Items.REDSTONE), foamAcquisitionTool("file"), ItemStack.EMPTY,
        MaterialFormStacks.create(MaterialId.gt6Modern("tin"), "plate_curved", 1), foamAcquisitionTool("saw"), ItemStack.EMPTY,
        ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
    var craft = (CraftingRecipe) level.getRecipeManager().byKey(ResourceLocation.parse(
        "gt6modern:b04/empty_spray_can")).orElseThrow().value();
    require(craft.matches(CraftingInput.of(3, 3, grid), level), "published empty-can recipe rejects exact inputs");
    for (int slot = 0; slot < 9; slot++) table.inventory().setStackInSlot(21 + slot, grid.get(slot));
    menu.broadcastChanges();
    int request = menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
    require(menu.clickMenuButton(player, request), "paid empty-can TAKE rejected");
    ItemStack can = menu.getCarried().copy();
    require(can.is(foamAcquisitionItem(999).getItem()) && can.getCount() == 1, "wrong crafted empty can");
    menu.setCarried(ItemStack.EMPTY);
    require(table.inventory().getStackInSlot(21).isEmpty() && table.inventory().getStackInSlot(24).isEmpty(),
        "craft did not consume redstone and tin");
    require(ToolItemStateAdapter.read(table.inventory().getStackInSlot(22)).orElseThrow().damage() == 400
        && ToolItemStateAdapter.read(table.inventory().getStackInSlot(25)).orElseThrow().damage() == 100,
        "craft did not pay exact file/saw wear");
    menu.clickMenuButton(player, request);
    require(menu.getCarried().isEmpty(), "stale TAKE duplicated empty can");
    player.closeContainer();
    level.setBlockAndUpdate(tablePos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());

    var volume = new FluidVolume(CompleteFluidCatalog.loadDefault().resolveLegacyName("cfoam.black").orElseThrow().id(), 25_600);
    var adapter = new ItemStackRecipeAdapter();
    var match = UniversalProcessingRecipeManager.instance().index(level.registryAccess()).findMachineDriven(
        StarterRecipeMaps.CANNER, 0, java.util.List.of(adapter.toRecipeInput(can, level.registryAccess()).orElseThrow()),
        java.util.List.of(volume), Long.MAX_VALUE).orElseThrow();
    require(match.recipe().id().value().toString().equals("gt6modern:b04/foam_spray/foam/black"), "wrong published foam canner recipe");
    require(match.recipe().durationTicks() == 256 && match.recipe().energy().unitsPerTick() == 16,
        "changed canner source timing/energy");
    var entry = MachineCatalog.loadDefault().ofFamily(MachineFamily.BASIC_PROCESSING).stream().filter(row -> {
        var c = BasicProcessingConfig.fromCatalog(row);
        return c.recipeMapId().equals(StarterRecipeMaps.CANNER) && c.efficiencyBasisPoints() == 10000
            && c.acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
            && c.minimumInputUnits() <= 16 && c.maximumInputUnits() >= 16;
    }).findFirst().orElseThrow();
    var pos = h.absolutePos(new BlockPos(3, 1, 3));
    level.setBlockAndUpdate(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get().defaultBlockState());
    var host = (MachineBlockEntity) level.getBlockEntity(pos);
    // Natural MachineBlockEntity ticker only; this task never calls runtime.tick or sets process state.
    h.runAfterDelay(2, new Runnable() {
        boolean inserted;
        long offered;
        @Override public void run() {
            var runtime = host.basicProcessing();
            if (host.observedServerTicks() == 0) { h.runAfterDelay(1, this); return; }
            if (!inserted) {
                require(host.itemHandler(Direction.UP).insertItem(0, can, false).isEmpty(), "canner rejected manufactured can");
                var tank = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
                require(tank != null && tank.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(
                    volume.fluidId().toString())), 25_600), IFluidHandler.FluidAction.EXECUTE) == 25_600,
                    "canner rejected exact foam fluid");
                inserted = true;
            }
            if (offered < 4096) for (Direction side : Direction.values()) {
                var energy = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
                if (energy == null) continue;
                var received = energy.receive(new EnergyPacket(energy.energyType(), 16, (4096 - offered) / 16), false);
                require(!received.overcharged(), "16 EU source packet overcharged canner");
                offered += received.acceptedPackets() * 16;
                break;
            }
            var output = host.itemHandler(Direction.DOWN);
            if (output.getStackInSlot(0).isEmpty()) { h.runAfterDelay(1, this); return; }
            require(ItemStack.matches(output.getStackInSlot(0), foamAcquisitionItem(1100)), "wrong natural-tick output");
            require(offered == 4096 && runtime.energyBuffer().storedUnits() == 0, "canner energy not conserved");
            require(runtime.inventory().getStackInSlot(0).isEmpty(), "canner retained consumed empty can");
            for (int tank = 0; tank < runtime.fluids().inputView().getTanks(); tank++)
                require(runtime.fluids().inputView().getFluidInTank(tank).isEmpty(), "canner retained paid fluid");
            ItemStack produced = output.extractItem(0, 1, false);
            require(output.extractItem(0, 1, false).isEmpty(), "canner duplicated spray extraction");
            level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            var pipe = place(h, 26122, h.absolutePos(new BlockPos(2, 2, 2)));
            require(use(h, pipe, player, produced).consumesAction(), "manufactured spray failed on real pipe");
            require(pipe.foam().state().foamed() && pipe.foam().state().color() == 0, "manufactured black spray did not coat pipe");
            require(ConstructionFoamSprayState.remaining(player.getMainHandItem()) == 2550,
                "real pipe use did not consume exactly ten charge units");
            h.succeed();
        }
    });
}
private static ItemStack foamAcquisitionItem(int id) {
    return new ItemStack(BuiltInRegistries.ITEM.get(ConstructionFoamSprayState.id(id)));
}
private static ItemStack foamAcquisitionTool(String role) {
    var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + role)));
    ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
        100_000, 0, 0, 0, 0, "default"));
    return stack;
}

}
