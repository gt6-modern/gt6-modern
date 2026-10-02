// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.machine.tool.MoldState;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.machine.tool.ToolMoldShape;
import org.gt6modern.core.machine.tool.ToolThermalCatalog;
import org.gt6modern.core.machine.tool.ToolMaterialProfile;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

public class ToolMoldBlockEntity extends BlockEntity implements ToolMoltenReceiver {
    private static final CompleteContentCatalog FORMS = CompleteContentCatalog.loadDefault();
    private int shape;
    private int autoDirections;
    private boolean useRedstone;
    private boolean inventoryChanged = true;
    private boolean blockUpdated;
    private boolean syncDirty = true;
    private MoldState thermal;
    public ToolMoldBlockEntity(BlockPos pos, BlockState state) { this(Gt6BlockEntities.TOOL_MOLD.get(), pos, state); }
    protected ToolMoldBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }
    private ToolMaterialProfile vessel() {
        var id = NamespacedId.parse(BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString());
        var result = ToolThermalCatalog.all().get(id);
        if (result == null) throw new IllegalStateException("Missing mold vessel profile " + id);
        return result;
    }
    private MoldState thermal() {
        if (thermal == null) thermal = new MoldState(vessel(), new MaterialAmount(requiredMaterialUnits()), 293, RuleMaterialProfiles::require);
        return thermal;
    }
    protected String recipeForm() { return ToolMoldShape.form(shape); }
    private String outputForm(MaterialId material) {
        String form = recipeForm();
        if (RuleMaterialProfiles.require(material).hasProperty("COOL2CRYSTAL")) {
            if ("plate".equals(form)) return "plate_gem";
            if ("plate_tiny".equals(form)) return "plate_gem_tiny";
        }
        return form;
    }
    /** Form item id as a resource location; the key shape lives in MaterialFormKeys. */
    private static ResourceLocation formItem(String form) {
        var item = MaterialFormKeys.formItemId(form);
        return ResourceLocation.fromNamespaceAndPath(item.namespace(), item.path());
    }

    private boolean outputAvailable(MaterialId solid) {
        String form = outputForm(solid);
        return form != null && FORMS.supports(solid, form)
            && BuiltInRegistries.ITEM.containsKey(formItem(form));
    }
    public long fillMold(MoltenMaterialState material, long kelvin, Direction side, boolean simulate) {
        if (level == null || level.isClientSide || !isMoldInputSide(side) || material == null || kelvin < 1) return 0;
        MaterialId solid = RuleMaterialProfiles.require(material.materialId()).solidifying().materialId();
        var before = thermal().snapshot();
        long consumed = thermal().fill(material, kelvin, outputAvailable(solid));
        if (simulate) thermal().restore(before);
        else if (consumed > 0) setChanged();
        return consumed;
    }
    public boolean isMoldInputSide(Direction side) { return side != null && side != Direction.DOWN; }
    public long requiredMaterialUnits() { return ToolMoldShape.requiredUnits(shape); }
    public long temperatureKelvin() { return thermal().temperatureKelvin(); }
    public int shapeMask() { return shape; }
    public MoldState.Snapshot thermalSnapshot() { return thermal().snapshot(); }
    /** Messages produced by actual inspection tools; interaction sends these to the requesting player. */
    public Optional<net.minecraft.network.chat.Component> toolInformation(ItemStack tool) {
        if (!tool.isEmpty() && BuiltInRegistries.ITEM.getKey(tool.getItem()).toString()
                .equals("gt6modern:standalone_multi_item_random_tools_10000")) {
            return Optional.of(net.minecraft.network.chat.Component.translatable("message.gt6modern.thermal.temperature", temperatureKelvin()));
        }
        return Optional.empty();
    }
    /** Localized inspection payload consumed by the actual magnifying-glass interaction. */
    public java.util.List<net.minecraft.network.chat.Component> toolMessages(ItemStack tool, BlockHitResult hit) {
        if (this instanceof ToolBasinBlockEntity || !ToolItemStateAdapter.supportsAction(tool, "magnifyingglass")) return java.util.List.of();
        var messages = new java.util.ArrayList<net.minecraft.network.chat.Component>();
        messages.add(shape == 0 ? message("select_shape") : net.minecraft.network.chat.Component.translatable(
            "message.gt6modern.mold.produces", net.minecraft.network.chat.Component.translatable("form.gt6modern.mold." + recipeForm())));
        if (hit.getDirection() == Direction.UP) {
            Direction side = wrenchSide(hit.getLocation().x - worldPosition.getX(), hit.getLocation().z - worldPosition.getZ());
            if (side.getAxis().isHorizontal()) messages.add(message((autoDirections & (1 << side.get3DDataValue())) == 0 ? "auto_off" : "auto_on"));
        }
        messages.add(message(useRedstone ? "redstone_on" : "redstone_off"));
        if (useRedstone && autoDirections == 0) messages.add(message("no_auto_direction"));
        return java.util.List.copyOf(messages);
    }
    private static net.minecraft.network.chat.Component message(String suffix) {
        return net.minecraft.network.chat.Component.translatable("message.gt6modern.mold." + suffix);
    }
    private ItemStack outputStack() {
        var output = thermal().snapshot().output();
        if (output.isEmpty()) return ItemStack.EMPTY;
        String form = outputForm(output.get().materialId());
        long unit = RuleMaterialProfiles.formAmount(form).units();
        int count = Math.toIntExact(output.get().amount().units() / unit);
        if (count == 0) return ItemStack.EMPTY;
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(formItem(form)), count);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), output.get().materialId().toString());
        return stack;
    }
    public boolean pickUpItem(Player player, InteractionHand hand, boolean causeDamage) {
        if (level == null || level.isClientSide) return false;
        ItemStack result = outputStack();
        if (result.isEmpty()) return false;
        ItemStack held = player.getItemInHand(hand);
        int taken = result.getCount();
        if (held.isEmpty()) player.setItemInHand(hand, result);
        else if (ItemStack.isSameItemSameComponents(held, result) && held.getCount() < held.getMaxStackSize()) {
            taken = Math.min(result.getCount(), held.getMaxStackSize() - held.getCount());
            held.grow(taken);
        }
        else {
            boolean merged = false;
            for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
                ItemStack existing = player.getInventory().items.get(slot);
                if (slot != player.getInventory().selected && ItemStack.isSameItemSameComponents(existing, result)
                        && result.getCount() <= existing.getMaxStackSize() - existing.getCount()) {
                    existing.grow(result.getCount());
                    merged = true;
                    break;
                }
            }
            if (!merged) {
                int emptySlot = -1;
                for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
                    if (slot != player.getInventory().selected && player.getInventory().items.get(slot).isEmpty()) {
                        emptySlot = slot;
                        break;
                    }
                }
                if (emptySlot < 0) return false;
                player.getInventory().setItem(emptySlot, result);
            }
        }
        long unit = RuleMaterialProfiles.formAmount(outputForm(thermal().snapshot().output().orElseThrow().materialId())).units();
        thermal().takeOutput(new MaterialAmount(Math.multiplyExact(taken, unit)));
        inventoryChanged = true;
        if (causeDamage) temperatureDamage(player);
        player.getInventory().setChanged();
        setChanged();
        return true;
    }
    private void temperatureDamage(net.minecraft.world.entity.LivingEntity entity) {
        long kelvin = temperatureKelvin();
        if (ToolThermalProtection.protects(entity, kelvin)) return;
        if (kelvin > 320) {
            entity.hurt(entity.damageSources().hotFloor(), Math.max(1, Math.min(5, (kelvin - 300) / 50F)));
        } else if (kelvin < 260) {
            entity.hurt(entity.damageSources().freeze(), Math.max(1, Math.min(5, (270 - kelvin) / 25F)));
        }
    }
    public void touch(net.minecraft.world.entity.Entity entity) {
        if (level != null && !level.isClientSide && entity instanceof net.minecraft.world.entity.LivingEntity living && living.isAlive())
            temperatureDamage(living);
    }
    public boolean interact(Player player, InteractionHand hand, BlockHitResult hit) {
        if (level == null) return false;
        var held = player.getItemInHand(hand);
        boolean ordinarySide = isMoldInputSide(hit.getDirection());
        if (level.isClientSide) {
            if (ordinarySide || toolInformation(held).isPresent()) return true;
            if (this instanceof ToolBasinBlockEntity) return false;
            // Prediction only; the server below decides actual tool success and work.
            return java.util.List.of("magnifyingglass", "softhammer", "wrench", "screwdriver", "pincers", "chisel")
                .stream().anyMatch(action -> ToolItemStateAdapter.supportsAction(held, action));
        }
        var information = toolInformation(held);
        if (information.isPresent()) {
            player.displayClientMessage(information.get(), false);
            return true;
        }
        if (!(this instanceof ToolBasinBlockEntity) && ToolItemStateAdapter.supportsAction(held, "magnifyingglass")) {
            var next = ToolItemStateAdapter.prepareUse(held, "magnifyingglass", 1, level.random);
            if (next.isEmpty()) return ordinarySide;
            toolMessages(held, hit).forEach(message -> player.displayClientMessage(message, false));
            ToolItemStateAdapter.write(held, next.get());
            return true;
        }
        var before = thermal().snapshot();
        double x = hit.getLocation().x - worldPosition.getX(), z = hit.getLocation().z - worldPosition.getZ();
        if (!(this instanceof ToolBasinBlockEntity)) {
            if (ToolItemStateAdapter.supportsAction(held, "softhammer")) {
                var next = ToolItemStateAdapter.prepareUse(held, "softhammer", 10000, level.random);
                if (next.isEmpty()) return ordinarySide;
                autoDirections = 0;
                useRedstone = false;
                player.displayClientMessage(message("reset"), false);
                ToolItemStateAdapter.write(held, next.get());
                setChanged();
                return true;
            }
            for (String action : java.util.List.of("wrench", "screwdriver")) {
                if (!ToolItemStateAdapter.supportsAction(held, action)) continue;
                var next = ToolItemStateAdapter.prepareUse(held, action, 10000, level.random);
                if (next.isEmpty()) return ordinarySide;
                shape = ToolMoldShape.rotate(shape);
                ToolItemStateAdapter.write(held, next.get());
                setChanged();
                return true;
            }
            if (hit.getDirection() == Direction.UP && ToolItemStateAdapter.supportsAction(held, "monkeywrench")) {
                var next = ToolItemStateAdapter.prepareUse(held, "monkeywrench", 10000, level.random);
                if (next.isEmpty()) return ordinarySide;
                Direction chosen = wrenchSide(x, z);
                if (chosen.getAxis().isHorizontal()) autoDirections ^= 1 << chosen.get3DDataValue();
                else useRedstone = !useRedstone;
                if (chosen.getAxis().isHorizontal()) {
                    player.displayClientMessage(message((autoDirections & (1 << chosen.get3DDataValue())) == 0 ? "auto_off" : "auto_on"), false);
                } else {
                    player.displayClientMessage(message(useRedstone ? "redstone_on" : "redstone_off"), false);
                    if (useRedstone && autoDirections == 0) player.displayClientMessage(message("no_auto_direction"), false);
                }
                ToolItemStateAdapter.write(held, next.get());
                setChanged();
                return true;
            }
        }
        if (ToolItemStateAdapter.supportsAction(held, "pincers")) {
            if (this instanceof ToolBasinBlockEntity && hit.getDirection() != Direction.UP) return false;
            if (outputStack().isEmpty()) return ordinarySide;
            var next = ToolItemStateAdapter.prepareUse(held, "pincers", this instanceof ToolBasinBlockEntity ? 2000 : 1000, level.random);
            if (next.isPresent() && pickUpItem(player, hand, false)) {
                ToolItemStateAdapter.write(held, next.get());
                return true;
            }
            return ordinarySide;
        }
        if (!(this instanceof ToolBasinBlockEntity) && ToolItemStateAdapter.supportsAction(held, "chisel")
                && before.content().isEmpty() && before.output().isEmpty()
                && x > .125 && x < .875 && z > .125 && z < .875) {
            int bit = 1 << (((int) (5 * (x - .125) / .75)) * 5 + (int) (5 * (z - .125) / .75));
            if ((shape & bit) != 0) return ordinarySide;
            var nextTool = ToolItemStateAdapter.prepareUse(held, "chisel", 10000, level.random);
            if (nextTool.isEmpty()) return ordinarySide;
            shape |= bit;
            level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.STONE_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
            thermal = new MoldState(vessel(), new MaterialAmount(requiredMaterialUnits()), before.temperatureKelvin(), RuleMaterialProfiles::require);
            ToolItemStateAdapter.write(held, nextTool.get());
            setChanged();
            return true;
        }
        if (isMoldInputSide(hit.getDirection()) && !pickUpItem(player, hand, true)
                && !(this instanceof ToolBasinBlockEntity) && hit.getDirection() == Direction.UP) {
            Direction chosen = wrenchSide(x, z);
            if (chosen.getAxis().isHorizontal()) pull(chosen);
            else for (Direction side : java.util.List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST)) {
                // Source manual center-click stops at the first actual crucible, even if it cannot pour.
                if (level.getBlockEntity(worldPosition.relative(side)) instanceof ToolSmelteryBlockEntity) {
                    pull(side);
                    break;
                }
            }
        }
        return ordinarySide;
    }
    private boolean pull(Direction side) {
        return level != null && level.getBlockEntity(worldPosition.relative(side)) instanceof ToolSmelteryBlockEntity crucible
            && crucible.fillMoldAtSide(this, side.getOpposite(), side);
    }
    public void neighbourChanged() { blockUpdated = true; }
    public static void serverTick(Level level, BlockPos pos, BlockState state, ToolMoldBlockEntity mold) {
        if (level.isClientSide) return;
        var before = mold.thermal().snapshot();
        if (mold.applyEvents(mold.thermal().tick(ToolThermalEnvironment.ambientKelvin(level, pos)))) return;
        if (before.content().isPresent() && mold.thermal().snapshot().content().isEmpty()) mold.inventoryChanged = true;
        if (!(mold instanceof ToolBasinBlockEntity) && mold.thermal().snapshot().content().isEmpty()
                && mold.autoDirections != 0 && (mold.inventoryChanged || level.getGameTime() % 20 == 5 || mold.blockUpdated && mold.useRedstone)
                && (!mold.useRedstone || level.hasNeighborSignal(pos))) {
            for (Direction side : java.util.List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST)) {
                if ((mold.autoDirections & (1 << side.get3DDataValue())) != 0 && mold.pull(side)) {
                    // The source processes newly poured material this tick, but does not cool it a second time.
                    if (mold.applyEvents(mold.thermal().tick(mold.temperatureKelvin()))) return;
                    break;
                }
            }
        }
        if (!before.equals(mold.thermal().snapshot())) mold.setChanged();
        if (mold.syncDirty) {
            level.sendBlockUpdated(pos, state, state, 2);
            mold.syncDirty = false;
        }
        mold.inventoryChanged = false;
        mold.blockUpdated = false;
    }
    private boolean applyEvents(java.util.List<MoldState.Event> events) {
        for (var event : events) {
            if (event.kind() == MoldState.Kind.MELTDOWN) {
                level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
                level.setBlock(worldPosition, net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 1), 3);
                return true;
            }
        }
        return false;
    }
    private static Direction wrenchSide(double x, double z) {
        if (x < .25) return z < .25 || z > .75 ? Direction.DOWN : Direction.WEST;
        if (x > .75) return z < .25 || z > .75 ? Direction.DOWN : Direction.EAST;
        if (z < .25) return Direction.NORTH;
        if (z > .75) return Direction.SOUTH;
        return Direction.UP;
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var snapshot = thermal().snapshot();
        var data = new CompoundTag();
        data.putInt("Version", snapshot.version());
        data.putInt("Shape", shape);
        data.putInt("AutoDirections", autoDirections);
        data.putBoolean("UseRedstone", useRedstone);
        data.putLong("Kelvin", snapshot.temperatureKelvin());
        data.putBoolean("Destroyed", snapshot.destroyed());
        snapshot.content().ifPresent(value -> data.put("Content", saveMaterial(value)));
        snapshot.output().ifPresent(value -> data.put("Output", saveMaterial(value)));
        tag.put("ToolMold", data);
    }
    private static CompoundTag saveMaterial(MoltenMaterialState value) {
        var tag = new CompoundTag();
        tag.putString("Material", value.materialId().toString());
        tag.putLong("Units", value.amount().units());
        return tag;
    }
    private static Optional<MoltenMaterialState> loadMaterial(CompoundTag data, String key) {
        if (!data.contains(key)) return Optional.empty();
        var value = data.getCompound(key);
        return Optional.of(new MoltenMaterialState(MaterialId.parse(value.getString("Material")), new MaterialAmount(value.getLong("Units"))));
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains("ToolMold")) return;
        var data = tag.getCompound("ToolMold");
        int restoredShape = data.getInt("Shape");
        long required = this instanceof ToolBasinBlockEntity ? requiredMaterialUnits() : ToolMoldShape.requiredUnits(restoredShape);
        var restored = new MoldState(vessel(), new MaterialAmount(required), 293, RuleMaterialProfiles::require);
        restored.restore(new MoldState.Snapshot(data.getInt("Version"), data.getLong("Kelvin"),
            loadMaterial(data, "Content"), loadMaterial(data, "Output"), data.getBoolean("Destroyed")));
        thermal = restored;
        shape = restoredShape;
        autoDirections = data.getInt("AutoDirections") & 60;
        useRedstone = data.getBoolean("UseRedstone");
        requestModelDataUpdate();
    }
    @Override public net.neoforged.neoforge.client.model.data.ModelData getModelData() {
        return org.gt6modern.neoforge.client.ToolMoldModels.data(shape, thermal().snapshot());
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Override public void setChanged() { super.setChanged(); syncDirty = true; }
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    public ItemStack portableItem() {
        var item = new ItemStack(getBlockState().getBlock());
        var configuration = new CompoundTag();
        configuration.putInt("Version", 1);
        configuration.putInt("Shape", shape);
        configuration.putInt("AutoDirections", autoDirections);
        configuration.putBoolean("UseRedstone", useRedstone);
        var data = new CompoundTag();
        data.put("ToolMold", configuration);
        item.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(data));
        return item;
    }
    public void placedFrom(ItemStack item) {
        if (level == null) return;
        var custom = item.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (custom != null) {
            var configuration = custom.copyTag().getCompound("ToolMold");
            if (configuration.getInt("Version") == 1) {
                shape = configuration.getInt("Shape");
                autoDirections = configuration.getInt("AutoDirections") & 60;
                useRedstone = configuration.getBoolean("UseRedstone");
            }
        }
        thermal = new MoldState(vessel(), new MaterialAmount(requiredMaterialUnits()),
            ToolThermalEnvironment.ambientKelvin(level, worldPosition), RuleMaterialProfiles::require);
        setChanged();
    }
    public ItemStack takeDroppedOutput() {
        ItemStack output = outputStack();
        if (!output.isEmpty()) thermal().takeOutput();
        return output;
    }
    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        return new Gt6EnergyHandler() {
            @Override public org.gt6modern.core.energy.EnergyTypeId energyType() { return org.gt6modern.core.energy.StarterEnergyTypes.CRYO; }
            @Override public org.gt6modern.core.energy.EnergyReception receive(org.gt6modern.core.energy.EnergyPacket packet, boolean simulate) {
                if (level == null || level.isClientSide || isRemoved() || !packet.energyType().equals(energyType()))
                    return new org.gt6modern.core.energy.EnergyReception(0, 0, false);
                if (!simulate) {
                    thermal().cool(packet.totalAbsoluteUnits());
                    setChanged();
                }
                // CU is consumed directly for cooling, not retained as a separate energy buffer.
                return new org.gt6modern.core.energy.EnergyReception(packet.packetCount(), 0, false);
            }
        };
    }
    public IFluidHandler fluidHandler(Direction side) {
        return new IFluidHandler() {
            @Override public int getTanks() { return 1; }
            @Override public net.neoforged.neoforge.fluids.FluidStack getFluidInTank(int tank) { return net.neoforged.neoforge.fluids.FluidStack.EMPTY; }
            @Override public int getTankCapacity(int tank) { return Integer.MAX_VALUE; }
            @Override public boolean isFluidValid(int tank, net.neoforged.neoforge.fluids.FluidStack stack) {
                return tank == 0 && !stack.isEmpty() && fillFluid(stack.copyWithAmount(Integer.MAX_VALUE), true) > 0;
            }
            @Override public int fill(net.neoforged.neoforge.fluids.FluidStack stack, FluidAction action) { return fillFluid(stack, action.simulate()); }
            @Override public net.neoforged.neoforge.fluids.FluidStack drain(net.neoforged.neoforge.fluids.FluidStack stack, FluidAction action) { return net.neoforged.neoforge.fluids.FluidStack.EMPTY; }
            @Override public net.neoforged.neoforge.fluids.FluidStack drain(int amount, FluidAction action) { return net.neoforged.neoforge.fluids.FluidStack.EMPTY; }
        };
    }
    private int fillFluid(net.neoforged.neoforge.fluids.FluidStack stack, boolean simulate) {
        if (level == null || level.isClientSide || isRemoved() || stack.isEmpty()) return 0;
        var entry = org.gt6modern.neoforge.fluid.Gt6Fluids.idOf(stack.getFluid())
            .flatMap(org.gt6modern.neoforge.fluid.Gt6Fluids.catalog()::get).orElse(null);
        if (entry == null || entry.materialId().isEmpty() || entry.phase() == org.gt6modern.core.fluid.FluidPhase.GAS
            || entry.phase() == org.gt6modern.core.fluid.FluidPhase.PLASMA) return 0;
        var material = RuleMaterialProfiles.require(MaterialId.parse(entry.materialId()));
        long units = Math.multiplyExact((long) stack.getAmount(), MaterialAmount.UNITS_PER_WHOLE) / entry.amountPerMaterialUnitMb();
        if (units == 0) return 0;
        // Legacy fluid filling deliberately has neither the material-side restriction nor the acid-proof gate.
        var candidate = new MoldState(new ToolMaterialProfile(vessel().material(), true), new MaterialAmount(requiredMaterialUnits()),
            temperatureKelvin(), RuleMaterialProfiles::require);
        candidate.restore(thermal().snapshot());
        long consumed = candidate.fill(new MoltenMaterialState(material.materialId(), new MaterialAmount(units)),
            Math.max(entry.temperatureKelvin(), material.meltingPointKelvin()), outputAvailable(material.solidifying().materialId()));
        if (consumed == 0) return 0;
        var quotient = java.math.BigInteger.valueOf(consumed).multiply(java.math.BigInteger.valueOf(entry.amountPerMaterialUnitMb()))
            .divideAndRemainder(java.math.BigInteger.valueOf(MaterialAmount.UNITS_PER_WHOLE));
        int millibuckets = quotient[0].add(quotient[1].signum() == 0 ? java.math.BigInteger.ZERO : java.math.BigInteger.ONE).intValueExact();
        if (!simulate) {
            thermal().restore(candidate.snapshot());
            setChanged();
        }
        return millibuckets;
    }
    public IItemHandler itemHandler(Direction side) {
        return new IItemHandler() {
            @Override public int getSlots() { return 1; }
            @Override public ItemStack getStackInSlot(int slot) { return outputStack(); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot != 0 || amount <= 0 || level == null || level.isClientSide || isRemoved()
                        || temperatureKelvin() - 50 >= ToolThermalEnvironment.ambientKelvin(level, worldPosition)) return ItemStack.EMPTY;
                ItemStack result = outputStack();
                if (result.isEmpty()) return result;
                result.setCount(Math.min(amount, result.getCount()));
                if (!simulate) {
                    long unit = RuleMaterialProfiles.formAmount(outputForm(thermal().snapshot().output().orElseThrow().materialId())).units();
                    thermal().takeOutput(new MaterialAmount(Math.multiplyExact(result.getCount(), unit)));
                    inventoryChanged = true;
                    setChanged();
                }
                return result;
            }
            @Override public int getSlotLimit(int slot) { return 64; }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
        };
    }
}
