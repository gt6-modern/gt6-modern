// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MaterialHopperVariant;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Finite 120 identities exercised through live world, menus, tools and transport endpoints. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MaterialHopperQueueGameTests {
    static final String TEMPLATE = B04ChestLockerGameTests.TEMPLATE;
    static final BlockPos REL = new BlockPos(3, 3, 3);
    static final String ORDINARY = "gt6modern:machine/storage_item/8000190", QUEUE = "gt6modern:machine/storage_item/8200191";
    private B04MaterialHopperQueueGameTests() { }
    static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
    static void passed(Class<?> owner, String method) { com.mojang.logging.LogUtils.getLogger().info("B04_MATERIAL_HOPPER_QUEUE_CASE_PASSED class={} method={}", owner.getName(), method); }
    static List<MaterialHopperVariant> variants() { return MaterialHopperVariant.all().stream().sorted(Comparator.comparingInt(v -> v.entry().legacyId())).toList(); }
    static MaterialHopperVariant variant(boolean queue, String material) { return variants().stream().filter(v -> v.queue() == queue && v.materialId().value().path().equals(material)).findFirst().orElseThrow(); }
    static List<MaterialHopperVariant> representatives() {
        var result = new ArrayList<MaterialHopperVariant>();
        for (boolean queue : new boolean[]{false, true}) for (String material : List.of("lead", "bismuth", "steel", "electrum", "chromium", "platinum", "tungstensteel", "infinity")) result.add(variant(queue, material));
        return result;
    }
    static List<MaterialHopperVariant> capacityRepresentatives() {
        var selected = new java.util.LinkedHashMap<String, MaterialHopperVariant>();
        for (var variant : variants()) selected.putIfAbsent(variant.queue() + ":" + variant.slots(), variant);
        return List.copyOf(selected.values());
    }
    static MachineBlockEntity place(ServerLevel level, BlockPos pos, MaterialHopperVariant variant, Direction facing) {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(variant.entry().id().toString())).get();
        level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(CatalogHopperBlock.FACING, facing));
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "missing Hopper " + variant.entry().id());
        return (MachineBlockEntity) level.getBlockEntity(pos);
    }
    static ItemStack item(String id) { return B04ChestLockerGameTests.item(id); }
    static ItemStack named(net.minecraft.world.item.Item item, int count, String label) { return B04ChestLockerGameTests.named(item, count, label); }
    static ServerPlayer player(ServerLevel level, BlockPos pos) { return B04ChestLockerGameTests.player(level, pos); }
    static void close(ServerPlayer actor) { B04ChestLockerGameTests.close(actor); }
    static ItemStack tool(String role) { return B04ChestLockerGameTests.tool(role); }
    static InteractionResult click(ServerPlayer actor, BlockPos pos, Direction face) { return B04ChestLockerGameTests.click(actor, pos, face); }
    static void cleanupWhenFinished(GameTestHelper helper, Runnable cleanup) { B04DrawerMassGameTests.cleanupWhenFinished(helper, cleanup); }
    static void clear(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host && host.hopper() != null) {
            host.hopper().takeContentsForRemoval(); for (var side : AttachmentSide.values()) host.attachments().remove(side);
        } else if (level.getBlockEntity(pos) instanceof Container container) container.clearContent();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.5)).forEach(ItemEntity::discard);
    }
    static int count(net.neoforged.neoforge.items.IItemHandler cap) {
        require(cap != null, "missing item capability"); int total = 0; for (int i = 0; i < cap.getSlots(); i++) total += cap.getStackInSlot(i).getCount(); return total;
    }
    static net.neoforged.neoforge.items.IItemHandler cap(ServerLevel level, BlockPos pos, Direction side) {
        var cap = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side); require(cap != null, "missing world capability " + pos + " " + side); return cap;
    }
    static void tick(MachineBlockEntity host) { MachineBlockEntity.serverTick(host.getLevel(), host.getBlockPos(), host.getBlockState(), host); }
    private static void assertEmptyDefaultShell(ItemStack shell, MaterialHopperVariant variant) {
        var data = shell.get(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA);
        require(data != null, "harvested shell lost settings component");
        var machine = data.copyTag().getCompound("gt6modern_machine");
        var settings = machine.getCompound("catalog_hopper");
        require(machine.getString("machine_id").equals(variant.entry().id().toString())
            && settings.getInt("mode") == (variant.queue() ? 64 : 0)
            && !settings.getBoolean("exact") && settings.getList("Items", net.minecraft.nbt.Tag.TAG_COMPOUND).isEmpty(),
            "harvested shell settings-only contract");
    }


    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_material_hopper_queue")
    public static void b04MaterialHopperQueueAll120PhysicalSlotsAndStacks(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            require(variants().size() == 120, "physical matrix must have120 products");
            for (var v : variants()) {
                clear(level, pos); var host = place(level, pos, v, Direction.UP); var state = host.getBlockState();
                require(host.hopper().getContainerSize() == v.slots(), "source slots " + v.entry().id());
                require(state.getDestroySpeed(level, pos) == Float.parseFloat(v.entry().hardness())
                    && state.getBlock().getExplosionResistance() == Float.parseFloat(v.entry().resistance()) && state.getSoundType() == SoundType.METAL, "source physical properties");
                require(new ItemStack(state.getBlock()).getMaxStackSize() == v.maxItemStack() && state.getLightEmission() == 0, "old64/new16 or nonemitting glow");
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); require(!state.canHarvestBlock(level, pos, actor), "hand harvested shell");
                actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE)); require(!state.canHarvestBlock(level, pos, actor), "pickaxe harvested shell");
                var wrench = tool("wrench"); ToolItemStateAdapter.write(wrench, new ToolItemState(1, MaterialId.gt6Modern("lead"), MaterialId.gt6Modern("spruce"), 1_000_000, 0, 0, 0, 0, "default"));
                actor.setItemInHand(InteractionHand.MAIN_HAND, wrench); require(state.canHarvestBlock(level, pos, actor), "level0 must allow lead wrench even on Infinity");
                long fee = (long) Math.ceil(50D * Float.parseFloat(v.entry().hardness()));
                require(actor.gameMode.destroyBlock(pos), "native wrench destroy " + v.entry().id());
                require(ToolItemStateAdapter.read(wrench).orElseThrow().damage() == fee, "source wrench hardness fee");
                var shell = actor.getInventory().items.stream().filter(stack -> stack.is(state.getBlock().asItem())).findFirst().orElseThrow();
                require(actor.getInventory().items.stream().filter(stack -> stack.is(state.getBlock().asItem())).mapToInt(ItemStack::getCount).sum() == 1, "source canCollect did not collect exactly one shell");
                assertEmptyDefaultShell(shell, v); actor.getInventory().clearContent();
            }
            for (boolean queue : new boolean[]{false,true}) {
                var v=variant(queue,"infinity");clear(level,pos);var host=place(level,pos,v,Direction.UP);long fee=(long)Math.ceil(50D*Float.parseFloat(v.entry().hardness()));
                var electric=item("gt6modern:standalone_tool_wrench_lv");ToolItemStateAdapter.write(electric,new ToolItemState(1,MaterialId.gt6Modern("lead"),MaterialId.gt6Modern("spruce"),1_000_000,0,fee,fee,32,"default"));
                actor.setItemInHand(InteractionHand.MAIN_HAND,electric);require(host.getBlockState().canHarvestBlock(level,pos,actor),"last electric charge cannot earn harvest");require(actor.gameMode.destroyBlock(pos),"last electric harvest");require(ToolItemStateAdapter.read(electric).orElseThrow().storedEnergy()==0,"electric hardness cost");
                var shells=level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(3)).stream().filter(entity->entity.getItem().is(item(v.entry().id().toString()).getItem())).toList();
                require(shells.size()==1&&shells.getFirst().getItem().getCount()==1,"depleted electric wrench should release already-earned shell once");assertEmptyDefaultShell(shells.getFirst().getItem(),v);actor.getInventory().clearContent();clear(level,pos);
                host=place(level,pos,v,Direction.UP);actor.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);require(actor.gameMode.destroyBlock(pos),"hand cannot physically break");require(level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(3)).stream().noneMatch(entity->entity.getItem().is(item(v.entry().id().toString()).getItem())),"hand received shell");
                host=place(level,pos,v,Direction.UP);var creativeTool=tool("wrench");var before=creativeTool.copy();actor.setItemInHand(InteractionHand.MAIN_HAND,creativeTool);actor.setGameMode(net.minecraft.world.level.GameType.CREATIVE);require(actor.gameMode.destroyBlock(pos)&&ItemStack.matches(before,creativeTool),"creative charged source harvest work");actor.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);actor.getInventory().clearContent();
            }
            passed(B04MaterialHopperQueueGameTests.class, "b04MaterialHopperQueueAll120PhysicalSlotsAndStacks"); helper.succeed();
        } finally { clear(level, pos); close(actor); }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_material_hopper_queue")
    public static void b04MaterialHopperQueueSixFacingSidesCoversMenus(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var first = player(level, pos); var second = player(level, pos);
        try {
            for (var v : capacityRepresentatives()) for (Direction face : Direction.values()) {
                clear(level, pos); var host = place(level, pos, v, face); var rt = host.hopper();
                for (var side : Direction.values()) {
                    var access = cap(level, pos, side); require(access.getSlots() == (v.queue() ? 2 : v.slots()), "public slot projection");
                    require(access.insertItem(0, new ItemStack(Items.DIAMOND), true).isEmpty() == (v.queue() || side != face), "source insertion face");
                    rt.setItem(v.slots()-1, new ItemStack(Items.GOLD_INGOT));
                    require(!access.extractItem(v.queue() ? 1 : v.slots()-1, 1, true).isEmpty() == (side != face), "source extraction face"); rt.takeContentsForRemoval();
                    require(host.canInstallAttachment(org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(side)) == (side == Direction.UP), "only world UP cover");
                }
                first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gt6Items.SHUTTER_COVER.get()));
                click(first, pos, Direction.UP); require(first.getMainHandItem().isEmpty() && host.attachments().attachment(AttachmentSide.UP).isPresent(), "cover actual payment"); first.closeContainer();
                first.setItemInHand(InteractionHand.MAIN_HAND, tool("crowbar")); var before = first.getMainHandItem().copy(); click(first, pos, Direction.UP);
                B04ChestLockerGameTests.assertWork(before, first.getMainHandItem(), "crowbar", 10000); require(host.attachments().attachment(AttachmentSide.UP).isEmpty(), "paid cover recovery");
                first.getInventory().clearContent(); second.getInventory().clearContent();
                first.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); second.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                click(first, pos, face); click(second, pos, face.getOpposite()); require(first.containerMenu instanceof CatalogHopperMenu && second.containerMenu instanceof CatalogHopperMenu, "any-face native two-player menus");
                var a = (CatalogHopperMenu) first.containerMenu; var b = (CatalogHopperMenu) second.containerMenu; int padded = (v.slots()+8)/9*9;
                require(a.slots.size() == padded+36, "menu row count");
                for (int slot=0; slot<padded; slot++) require(a.getSlot(slot).isActive() == (slot<v.slots()), "padding active " + slot);
                first.getInventory().setItem(9, named(Items.DIAMOND, 7, "menu")); a.clicked(padded,0,ClickType.QUICK_MOVE,first);
                require(count(rt.internalItemHandler()) == 7 && first.getInventory().getItem(9).isEmpty(), "shift-click into real slots");
                a.clicked(0,0,ClickType.PICKUP,first); b.clicked(0,0,ClickType.PICKUP,second);
                require(a.getCarried().getCount()+b.getCarried().getCount()+count(rt.internalItemHandler()) == 7, "same-tick two viewers duplicated content");
                a.setCarried(ItemStack.EMPTY); b.setCarried(ItemStack.EMPTY); first.closeContainer(); second.closeContainer();
            }
            passed(B04MaterialHopperQueueGameTests.class, "b04MaterialHopperQueueSixFacingSidesCoversMenus"); helper.succeed();
        } finally { clear(level,pos); close(first); close(second); }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_material_hopper_queue")
    public static void b04MaterialHopperQueueOrdinaryModesExactAndDivisible(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var sink = pos.east();
        try {
            for (var v : representatives().stream().filter(MaterialHopperVariant::ordinary).toList()) for (int mode : new int[]{0,7,64}) for (boolean exact : new boolean[]{false,true}) {
                clear(level,pos); clear(level,sink); level.setBlockAndUpdate(sink,Blocks.CHEST.defaultBlockState()); var host=place(level,pos,v,Direction.EAST); var rt=host.hopper();
                rt.setMode(mode); if(exact) rt.toggleExactMode(); rt.setItem(v.slots()-1,named(Items.DIAMOND,64,"mode"));
                for(int t=0;t<4;t++) tick(host);
                int expected=mode==7?(exact?7:63):64;
                require(count(cap(level,sink,Direction.WEST))==expected && count(rt.internalItemHandler())==64-expected,"native mode/exact output budget " + v.entry().id()+" "+mode+" "+exact);
                require(rt.getMaxStackSize()==(mode==7?63:64),"divisible slot limit");
                rt.setMode(0); rt.stepMode(true); require(rt.getMode()==64,"ordinary reverse wrap"); rt.stepMode(false); require(rt.getMode()==0,"ordinary forward wrap");
            }
            passed(B04MaterialHopperQueueGameTests.class,"b04MaterialHopperQueueOrdinaryModesExactAndDivisible"); helper.succeed();
        } finally {clear(level,pos);clear(level,sink);}
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "b04_material_hopper_queue")
    public static void b04MaterialHopperQueueQueueFifoAndSlotLimits(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(REL);var sink=pos.east();
        try {
            for(var v:representatives().stream().filter(MaterialHopperVariant::queue).toList()) {
                clear(level,pos);clear(level,sink);level.setBlockAndUpdate(sink,Blocks.CHEST.defaultBlockState());var host=place(level,pos,v,Direction.EAST);var rt=host.hopper();rt.setMode(1);
                rt.setItem(v.slots()-1,named(Items.GOLD_INGOT,1,"oldest"));rt.setItem(0,named(Items.IRON_INGOT,1,"newest"));for(int t=0;t<4;t++)tick(host);
                var out=cap(level,sink,Direction.WEST);require(count(out)==1&&out.getStackInSlot(0).is(Items.GOLD_INGOT),"FIFO first output");for(int t=0;t<4;t++)tick(host);
                require(count(out)==2&&out.getStackInSlot(1).is(Items.IRON_INGOT)&&rt.isEmpty(),"FIFO subsequent output");
                rt.setItem(v.slots()-1,named(Items.DIAMOND,64,"overflow"));rt.setMode(7);require(rt.getItem(v.slots()-1).getCount()==64,"lower mode truncated overflow");
                for(int t=0;t<4;t++)tick(host);require(out.getStackInSlot(2).getCount()==7&&rt.getItem(v.slots()-1).getCount()==57,"queue target slot cap/budget");
                rt.setMode(1);rt.stepMode(true);require(rt.getMode()==64,"queue reverse wrap");rt.stepMode(false);require(rt.getMode()==1,"queue forward wrap");
                var receiver=(Container)level.getBlockEntity(sink);for(int slot=0;slot<receiver.getContainerSize();slot++)receiver.setItem(slot,named(Items.DIAMOND,64,"other-component"));
                var stored=rt.save(level.registryAccess());for(int t=0;t<8;t++)tick(host);require(stored.equals(rt.save(level.registryAccess())),"full receiver lost items or merged differing components");
            }
            passed(B04MaterialHopperQueueGameTests.class,"b04MaterialHopperQueueQueueFifoAndSlotLimits");helper.succeed();
        }finally{clear(level,pos);clear(level,sink);}
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400, batch = "b04_material_hopper_queue_pipes")
    public static void b04MaterialHopperQueuePipeTransfersWorldDownAndNoLoad(GameTestHelper helper) {
        var level=helper.getLevel();var origin=helper.absolutePos(REL);var hosts=new ArrayList<MachineBlockEntity>();var positions=new ArrayList<BlockPos>();
        var reps=representatives();
        for(int i=0;i<reps.size();i++) {
            var pos=origin.offset((i%4)*6,0,(i/4)*5);positions.add(pos);level.getChunk(pos);level.getChunk(pos.east(2));
            level.setBlockAndUpdate(pos.east(2),Blocks.CHEST.defaultBlockState());
            level.setBlockAndUpdate(pos.east(),net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:transport/item_pipe/25002")).defaultBlockState());
            var pipe=(CatalogTransportBlockEntity)level.getBlockEntity(pos.east());pipe.attachments().install(AttachmentSide.EAST,B04DrawerMassGameTests.closedShutter());
            var host=place(level,pos,reps.get(i),Direction.EAST);hosts.add(host);
            // Furnace output is exposed only on world DOWN, never UP or a horizontal side.
            level.setBlockAndUpdate(pos.above(),Blocks.FURNACE.defaultBlockState());((Container)level.getBlockEntity(pos.above())).setItem(2,named(Items.IRON_INGOT,7,"chain-"+i));
        }
        cleanupWhenFinished(helper,()->{for(var pos:positions){clear(level,pos.above());clear(level,pos);clear(level,pos.east());clear(level,pos.east(2));}});
        helper.startSequence().thenWaitUntil(()->{
            for(int i=0;i<positions.size();i++){var pos=positions.get(i);require(count(cap(level,pos.east(),Direction.WEST))==7,"waiting for actual pipe inventory " + reps.get(i).entry().id());}
        }).thenExecute(()->{
            for(int i=0;i<positions.size();i++){var pos=positions.get(i);require(count(hosts.get(i).hopper().internalItemHandler())==0&&((Container)level.getBlockEntity(pos.above())).isEmpty(),"world DOWN source not drained");((CatalogTransportBlockEntity)level.getBlockEntity(pos.east())).attachments().remove(AttachmentSide.EAST);}
            var absent=new BlockPos(790000,150,790000);require(level.getChunkSource().getChunkNow(absent.getX()>>4,absent.getZ()>>4)==null,"no-load fixture unexpectedly loaded");
            require(HopperWorldRuntime.endpoint(level,absent,Direction.DOWN)==null&&level.getChunkSource().getChunkNow(absent.getX()>>4,absent.getZ()>>4)==null,"endpoint force-loaded absent chunk");
        }).thenWaitUntil(()->{
            for(int i=0;i<positions.size();i++){var pos=positions.get(i);var out=cap(level,pos.east(2),Direction.WEST);require(count(out)==7,"waiting for chest "+i);require(ItemStack.matches(out.getStackInSlot(0),named(Items.IRON_INGOT,7,"chain-"+i)),"transport changed components");require(count(cap(level,pos.east(),Direction.WEST))==0&&hosts.get(i).hopper().isEmpty(),"pipe residue or duplicated contents");}
        }).thenExecute(()->passed(B04MaterialHopperQueueGameTests.class,"b04MaterialHopperQueuePipeTransfersWorldDownAndNoLoad")).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_material_hopper_queue")
    public static void b04MaterialHopperQueueSchedulingRedstoneRailAndWake(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(REL);var sink=pos.east();
        try {
            for(boolean queue:new boolean[]{false,true}) {
                clear(level,pos);clear(level,sink);level.setBlockAndUpdate(sink,Blocks.CHEST.defaultBlockState());var host=place(level,pos,variant(queue,"infinity"),Direction.EAST);var rt=host.hopper();
                level.setBlockAndUpdate(pos.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());rt.setItem(0,new ItemStack(Items.DIAMOND,5));for(int t=0;t<8;t++)tick(host);
                require(count(cap(level,sink,Direction.WEST))==0&&count(rt.internalItemHandler())==5,"nonrail redstone failed to stop transfer");
                if(queue)require(rt.getItem(rt.getContainerSize()-1).getCount()==5,"redstone must not stop queue compaction");
                level.setBlockAndUpdate(pos.west(),Blocks.AIR.defaultBlockState());for(int t=0;t<4;t++)tick(host);require(count(cap(level,sink,Direction.WEST))==5,"neighbor update failed to wake transfer");
                for(int t=0;t<6;t++)tick(host);rt.adjacentInventoryChanged(Direction.UP);level.setBlockAndUpdate(pos.above(),Blocks.CHEST.defaultBlockState());((Container)level.getBlockEntity(pos.above())).setItem(0,new ItemStack(Items.GOLD_INGOT,3));tick(host);
                require(count(cap(level,sink,Direction.WEST))==5&&count(rt.internalItemHandler())==3,"source pull must occur after this tick output");for(int t=0;t<4;t++)tick(host);
                require(count(cap(level,sink,Direction.WEST))==8,"idle source-change wake/output-before-input");clear(level,pos.above());
                clear(level,sink);level.setBlockAndUpdate(sink.below(),Blocks.STONE.defaultBlockState());level.setBlockAndUpdate(sink,Blocks.POWERED_RAIL.defaultBlockState().setValue(net.minecraft.world.level.block.PoweredRailBlock.POWERED,true));
                var cart=new net.minecraft.world.entity.vehicle.MinecartChest(level,sink.getX()+0.5,sink.getY()+0.1,sink.getZ()+0.5);cart.setNoGravity(true);level.addFreshEntity(cart);
                try{rt.setItem(rt.getContainerSize()-1,new ItemStack(Items.EMERALD,2));for(int t=0;t<8;t++)tick(host);require(cart.getItem(0).getCount()==2,"powered rail was redstone-locking or failed real entity endpoint");}finally{cart.discard();clear(level,sink.below());}
            }
            passed(B04MaterialHopperQueueGameTests.class,"b04MaterialHopperQueueSchedulingRedstoneRailAndWake");helper.succeed();
        }finally{clear(level,pos);clear(level,sink);clear(level,pos.above());clear(level,pos.west());}
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_material_hopper_queue")
    public static void b04MaterialHopperQueueLooseItemsSnowAndOverflow(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(REL);
        try {
            for(boolean queue:new boolean[]{false,true}) {
                clear(level,pos);var host=place(level,pos,variant(queue,"infinity"),Direction.UP);var rt=host.hopper();
                level.setBlockAndUpdate(pos.above(),Blocks.CHEST.defaultBlockState());rt.setItem(0,new ItemStack(Items.GOLD_INGOT,5));for(int t=0;t<8;t++)tick(host);
                require(((Container)level.getBlockEntity(pos.above())).isEmpty()&&count(rt.internalItemHandler())==5,"UP facing actively exported");rt.takeContentsForRemoval();clear(level,pos.above());rt.setMode(1);
                host.attachments().install(AttachmentSide.UP,B04DrawerMassGameTests.filter("minecraft:diamond"));
                var bad=new ItemEntity(level,pos.getX()+0.3,pos.getY()+1.3,pos.getZ()+0.3,new ItemStack(Items.DIRT));var good=new ItemEntity(level,pos.getX()+0.5,pos.getY()+1.3,pos.getZ()+0.5,named(Items.DIAMOND,64,"loose"));bad.setNoGravity(true);good.setNoGravity(true);level.addFreshEntity(bad);level.addFreshEntity(good);
                for(int t=0;t<4;t++)tick(host);require(bad.isAlive()&&!good.isAlive()&&count(rt.internalItemHandler())==64,"rejected loose entity blocked later allowed entity or low-mode truncation");bad.discard();host.attachments().remove(AttachmentSide.UP);rt.takeContentsForRemoval();
                level.setBlockAndUpdate(pos.above(),Blocks.STONE.defaultBlockState());var hidden=new ItemEntity(level,pos.getX()+0.5,pos.getY()+1.3,pos.getZ()+0.5,new ItemStack(Items.DIAMOND));hidden.setNoGravity(true);level.addFreshEntity(hidden);for(int t=0;t<8;t++)tick(host);require(rt.isEmpty()&&hidden.isAlive(),"opaque top allowed loose pickup");hidden.discard();clear(level,pos.above());
                var anvilPos=pos.above();level.setBlockAndUpdate(anvilPos,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32028")).defaultBlockState());var actor=player(level,anvilPos);
                try {
                    actor.setItemInHand(InteractionHand.MAIN_HAND,org.gt6modern.neoforge.item.MaterialFormStacks.create(MaterialId.gt6Modern("copper"),"ingot_double",1));
                    actor.gameMode.useItemOn(actor,level,actor.getMainHandItem(),InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(new Vec3(anvilPos.getX()+.25,anvilPos.getY()+1,anvilPos.getZ()+.5),Direction.UP,anvilPos,false));require(actor.getMainHandItem().isEmpty(),"actual anvil fixture rejected input");
                    var inventory=level.getBlockEntity(anvilPos).saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_tool_anvil").getCompound("inventory").copy();
                    var loose=new ItemEntity(level,pos.getX()+.5,pos.getY()+1.8,pos.getZ()+.5,named(Items.EMERALD,3,"over-anvil"));loose.setNoGravity(true);level.addFreshEntity(loose);rt.blockUpdated();for(int t=0;t<8;t++)tick(host);
                    require(!loose.isAlive()&&count(rt.internalItemHandler())==3,"nonopaque anvil did not allow loose pickup");require(inventory.equals(level.getBlockEntity(anvilPos).saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_tool_anvil").getCompound("inventory")),"Hopper pulled protected anvil inventory");
                } finally {close(actor);clear(level,anvilPos);}rt.takeContentsForRemoval();
                var snow=new net.minecraft.world.entity.animal.SnowGolem(net.minecraft.world.entity.EntityType.SNOW_GOLEM,level);host.getBlockState().getBlock().stepOn(level,pos,host.getBlockState(),snow);require(rt.getItem(rt.getContainerSize()-1).is(Items.SNOWBALL),"snow insertion must use reverse/last slot");
            }
            passed(B04MaterialHopperQueueGameTests.class,"b04MaterialHopperQueueLooseItemsSnowAndOverflow");helper.succeed();
        }finally{clear(level,pos);clear(level,pos.above());}
    }
}
