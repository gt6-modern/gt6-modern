// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.energy.*;
import org.gt6modern.core.fuel.SolidFuels;
import org.gt6modern.core.machine.SolidBurningBox;
import org.gt6modern.core.machine.SteamBoiler;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Platform adapter for reviewed solid burning boxes and boilers; semantic state has a single owner. */
final class SurvivalSteamRuntime {
    private final Runnable changed;
    private final java.util.function.BooleanSupplier operational;
    private final int legacyId;
    final SolidBurningBox box;
    final SteamBoiler boiler;
    private boolean exploding;
    SurvivalSteamRuntime(int legacyId, Runnable changed, java.util.function.BooleanSupplier operational) {
        this.operational = operational;
        this.changed = changed;
        this.legacyId = legacyId;
        box = SolidBurningBox.supports(legacyId) ? new SolidBurningBox(legacyId) : null;
        boiler = SteamBoiler.supports(legacyId) ? new SteamBoiler(legacyId) : null;
    }
    IItemHandler items(Direction side, Direction front) { return !operational.getAsBoolean() || box == null || side == front ? null : inventory; }
    IFluidHandler fluids(Direction side) { return !operational.getAsBoolean() || boiler == null || side == Direction.UP ? null : water; }
    Gt6EnergyHandler energy() { return !operational.getAsBoolean() || boiler == null ? null : heat; }

    void tick(Level level, BlockPos pos, Direction front) {
        if (!operational.getAsBoolean()) return;
        if (box != null) {
            BlockPos mouth = pos.relative(front);
            if (!box.snapshot().burning() && level.random.nextInt(200) == 0
                && level.getBlockState(mouth).is(net.minecraft.tags.BlockTags.FIRE)) box.ignite();
            boolean air = level.getBlockState(mouth).getCollisionShape(level, mouth).isEmpty()
                && level.getFluidState(mouth).isEmpty();
            SolidBurningBox.Tick result = box.tick(air);
            if (result.heat() > 0) {
                Gt6EnergyHandler receiver = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                    pos.above(), Direction.DOWN);
                if (receiver != null) receiver.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 1, result.heat()), false);
                if (level.random.nextInt(box.efficiency()) == 0) igniteBlock(level,
                    pos.offset(level.random.nextInt(7)-3, level.random.nextInt(5)-1, level.random.nextInt(7)-3));
            }
            if (result.burnFront()) {
                igniteBlock(level, mouth);
                for (Direction side : Direction.values()) igniteBlock(level, mouth.relative(side));
            }
        } else {
            if (boiler.snapshot().steam() >= boiler.capacity()) {
                explode(level, pos);
                return;
            }
            boiler.tick(level.random.nextInt(10) == 0);
            int offered = (int)boiler.offeredSteam();
            if (offered > 0) {
                IFluidHandler receiver = level.getCapability(Capabilities.FluidHandler.BLOCK, pos.above(), Direction.DOWN);
                if (receiver != null) {
                    int accepted = receiver.fill(new FluidStack(Gt6Fluids.STEAM.get(), offered), IFluidHandler.FluidAction.EXECUTE);
                    boiler.deliverSteam(Math.max(0, Math.min(offered, accepted)));
                }
            }
            if (boiler.explosive()) explode(level, pos);
        }
        changed.run();
    }

    private static void igniteBlock(Level level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (!level.getFluidState(pos).isEmpty() || state.is(net.minecraft.tags.BlockTags.FIRE)) return;
        if (!state.getCollisionShape(level, pos).isEmpty() && !(state.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock)) return;
        boolean flammable = false;
        for (Direction side : Direction.values()) {
            flammable |= state.isFlammable(level, pos, side);
            BlockPos adjacent = pos.relative(side);
            var neighbor = level.getBlockState(adjacent);
            flammable |= neighbor.is(Blocks.CHEST) || neighbor.is(Blocks.TRAPPED_CHEST)
                || neighbor.isFlammable(level, adjacent, side.getOpposite());
        }
        if (flammable) level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
    }
    void explode(Level level, BlockPos pos) {
        if (!operational.getAsBoolean() || exploding || boiler == null || level.isClientSide) return;
        exploding = true;
        float power = boiler.explosionPower();
        level.removeBlock(pos, false);
        level.explode(null, pos.getX()+0.5, pos.getY()+0.5, pos.getZ()+0.5, power, Level.ExplosionInteraction.BLOCK);
    }
    float contactDamage() { if (!operational.getAsBoolean()) return 0; return box != null ? (box.snapshot().burning() ? Math.min(10.0f, box.rate() / 10.0f) : 0) : boiler.contactDamage(); }
    ItemStack playerExtract() {
        if (!operational.getAsBoolean() || box == null) return ItemStack.EMPTY;
        if (box.snapshot().ashCount() > 0) return inventory.extractItem(1, 64, false);
        SolidBurningBox.Snapshot s = box.snapshot();
        ItemStack fuel = fuelStack(s.fuelMaterial(), s.fuelForm(), box.extractFuel(64, false));
        changed.run();
        return fuel;
    }
    void ignite() { if (operational.getAsBoolean() && box != null) { box.ignite(); changed.run(); } }
    ItemStack insert(ItemStack stack) { return inventory.insertItem(0, stack, false); }
    ItemStack pendingAsh() {
        if (!operational.getAsBoolean() || box == null) return ItemStack.EMPTY;
        SolidBurningBox.Snapshot s = box.snapshot();
        return ashStack(s.pendingMaterial(), s.pendingForm(), s.pendingAsh());
    }

    private final IItemHandler inventory = new IItemHandler() {
        public int getSlots() { return 2; }
        public ItemStack getStackInSlot(int slot) {
            checkSlot(slot);
            if (!operational.getAsBoolean()) return ItemStack.EMPTY;
            SolidBurningBox.Snapshot s = box.snapshot();
            return slot == 0 ? fuelStack(s.fuelMaterial(), s.fuelForm(), s.fuelCount())
                : ashStack(s.ashMaterial(), s.ashForm(), s.ashCount());
        }
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            checkSlot(slot);
            if (!operational.getAsBoolean()) return stack;
            FuelRef fuel = fuel(stack);
            if (slot != 0 || fuel == null) return stack;
            int accepted = box.insert(fuel.material(), fuel.form(), stack.getCount(), simulate);
            ItemStack remaining = stack.copy();
            remaining.shrink(accepted);
            if (!simulate && accepted > 0) changed.run();
            return remaining;
        }
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            checkSlot(slot);
            if (!operational.getAsBoolean() || slot != 1) return ItemStack.EMPTY;
            String ashMaterial = box.snapshot().ashMaterial();
            String ashForm = box.snapshot().ashForm();
            int extracted = box.extractAsh(amount, simulate);
            if (!simulate && extracted > 0) changed.run();
            return ashStack(ashMaterial, ashForm, extracted);
        }
        public int getSlotLimit(int slot) { checkSlot(slot); return 64; }
        public boolean isItemValid(int slot, ItemStack stack) { checkSlot(slot); return operational.getAsBoolean() && slot == 0 && fuel(stack) != null; }
    };
    private static void checkSlot(int slot) { if (slot < 0 || slot > 1) throw new IllegalArgumentException("slot"); }
    /** Platform-side identity of a burning stack: reviewed material plus an opaque form tag. */
    private record FuelRef(String material, String form) {}
    private static final String VANILLA_COAL_FORM = "vanilla_coal";
    private static final String VANILLA_CHARCOAL_FORM = "vanilla_charcoal";
    private static final java.util.Map<String, net.minecraft.world.item.Item> VANILLA_PLANKS = java.util.Map.of(
        "vanilla_oak_planks", Items.OAK_PLANKS, "vanilla_spruce_planks", Items.SPRUCE_PLANKS,
        "vanilla_birch_planks", Items.BIRCH_PLANKS, "vanilla_jungle_planks", Items.JUNGLE_PLANKS,
        "vanilla_acacia_planks", Items.ACACIA_PLANKS, "vanilla_dark_oak_planks", Items.DARK_OAK_PLANKS);
    private static FuelRef fuel(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(Items.COAL) && ItemStack.isSameItemSameComponents(stack, new ItemStack(Items.COAL))) {
            return new FuelRef("gt6modern:coal", VANILLA_COAL_FORM);
        }
        if (stack.is(Items.CHARCOAL) && ItemStack.isSameItemSameComponents(stack, new ItemStack(Items.CHARCOAL))) {
            return new FuelRef("gt6modern:charcoal", VANILLA_CHARCOAL_FORM);
        }
        for (var entry : VANILLA_PLANKS.entrySet()) {
            if (stack.is(entry.getValue()) && ItemStack.isSameItemSameComponents(stack, new ItemStack(entry.getValue())))
                return new FuelRef("gt6modern:wood", entry.getKey());
        }
        String material = stack.get(Gt6DataComponents.MATERIAL_ID.get());
        if (material == null || material.equals("gt6modern:wood") || !(stack.getItem() instanceof MaterialFormItem formItem)) return null;
        FuelRef ref = new FuelRef(material, formItem.form().path());
        return SolidFuels.byMaterial(NamespacedId.parse(ref.material())) == null ? null : ref;
    }
    private static ItemStack fuelStack(String material, String form, int amount) {
        if (material == null || form == null || amount <= 0) return ItemStack.EMPTY;
        if ("gt6modern:wood".equals(material)) {
            var item = VANILLA_PLANKS.get(form);
            if (item == null) throw new IllegalArgumentException("unknown vanilla plank form");
            return new ItemStack(item, amount);
        }
        if (VANILLA_COAL_FORM.equals(form)) return new ItemStack(Items.COAL, amount);
        if (VANILLA_CHARCOAL_FORM.equals(form)) return new ItemStack(Items.CHARCOAL, amount);
        return MaterialFormStacks.create(MaterialId.parse(material), form, amount);
    }
    private static ItemStack ashStack(String material, String form, int amount) {
        if (material == null || form == null || amount <= 0) return ItemStack.EMPTY;
        return MaterialFormStacks.create(MaterialId.parse(material), form, amount);
    }
    private final IFluidHandler water = new IFluidHandler() {
        public int getTanks() { return 1; }
        public FluidStack getFluidInTank(int tank) {
            if (tank != 0) throw new IllegalArgumentException("tank");
            return !operational.getAsBoolean() || boiler.snapshot().water() == 0 ? FluidStack.EMPTY : new FluidStack(
                boiler.snapshot().distilled() ? Gt6Fluids.DISTILLED_WATER.get() : Fluids.WATER, boiler.snapshot().water());
        }
        public int getTankCapacity(int tank) { if (tank != 0) throw new IllegalArgumentException("tank"); return 4000; }
        public boolean isFluidValid(int tank, FluidStack fluid) {
            return operational.getAsBoolean() && tank == 0 && (fluid.is(Fluids.WATER) || fluid.is(Gt6Fluids.DISTILLED_WATER.get()));
        }
        public int fill(FluidStack fluid, FluidAction action) {
            if (!isFluidValid(0, fluid)) return 0;
            int filled = boiler.fillWater(fluid.getAmount(), fluid.is(Gt6Fluids.DISTILLED_WATER.get()), action.simulate());
            if (action.execute() && filled > 0) changed.run();
            return filled;
        }
        public FluidStack drain(FluidStack resource, FluidAction action) { return FluidStack.EMPTY; }
        public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
    };
    private final Gt6EnergyHandler heat = new Gt6EnergyHandler() {
        public EnergyTypeId energyType() { return StarterEnergyTypes.HEAT; }
        public EnergyReception receive(EnergyPacket packet, boolean simulate) {
            if (!operational.getAsBoolean() || !packet.energyType().equals(energyType())) return new EnergyReception(0, 0, false);
            long amount;
            try { amount = packet.totalAbsoluteUnits(); }
            catch (ArithmeticException exception) { return new EnergyReception(0, 0, false); }
            if (!boiler.receiveHeat(amount, simulate)) return new EnergyReception(0, 0, false);
            if (!simulate) changed.run();
            return new EnergyReception(packet.packetCount(), amount, false);
        }
    };

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema", box != null || legacyId != 1202 ? 3 : 2);
        if (box != null) {
            var s = box.snapshot();
            tag.putString("kind", solidKind());
            if (familySolid()) tag.putInt("legacy_id", legacyId);
            tag.putString("fuel", orEmpty(s.fuelMaterial())); tag.putString("fuel_form", orEmpty(s.fuelForm()));
            tag.putInt("fuel_count", s.fuelCount());
            tag.putString("ash_form", orEmpty(s.ashForm()));
            tag.putString("ash", orEmpty(s.ashMaterial())); tag.putInt("ash_count", s.ashCount());
            tag.putString("pending_form", orEmpty(s.pendingForm()));
            tag.putString("pending_type", orEmpty(s.pendingMaterial())); tag.putInt("pending_ash", s.pendingAsh());
            tag.putLong("heat", s.heat()); tag.putBoolean("burning", s.burning());
        } else {
            var s = boiler.snapshot();
            tag.putString("kind", legacyId == 1202 ? "boiler_bronze" : "boiler_family");
            if (legacyId != 1202) tag.putInt("legacy_id", legacyId);
            tag.putLong("heat", s.heat());
            tag.putInt("water", s.water()); tag.putBoolean("distilled", s.distilled());
            tag.putLong("steam", s.steam()); tag.putInt("efficiency", s.efficiency()); tag.putInt("cooldown", s.cooldown());
        }
        return tag;
    }
    void load(CompoundTag tag) {
        require(tag, "schema", Tag.TAG_INT); require(tag, "kind", Tag.TAG_STRING); require(tag, "heat", Tag.TAG_LONG);
        int schema = tag.getInt("schema");
        if (schema != 1 && schema != 2 && !((box != null || legacyId != 1202) && schema == 3)) throw new IllegalArgumentException("unsupported steam schema");
        if (box != null) box.restore(readSolidState(tag));
        else boiler.restore(readBoilerState(tag));
    }
    private boolean familySolid() { return box != null && legacyId != 1102 && legacyId != 1199; }
    private String solidKind() { return familySolid() ? "solid_metal_family" : legacyId == 1199 ? "solid_brick" : "solid_bronze"; }
    SolidBurningBox.Snapshot readSolidState(CompoundTag tag) {
        require(tag, "schema", Tag.TAG_INT); require(tag, "kind", Tag.TAG_STRING); require(tag, "heat", Tag.TAG_LONG);
        int schema = tag.getInt("schema");
        if (!solidKind().equals(tag.getString("kind"))) throw new IllegalArgumentException("foreign solid state");
        if (familySolid()) {
            require(tag, "legacy_id", Tag.TAG_INT);
            if (schema != 3 || tag.getInt("legacy_id") != legacyId)
                throw new IllegalArgumentException("foreign solid metal identity");
        } else if (schema < 1 || schema > 3) throw new IllegalArgumentException("unsupported solid schema");
        return schema == 1 ? readLegacySolid(tag) : readSolid(tag, schema);
    }
    /** Decode before the host commits covers, so rejection cannot partially replace paid state. */
    SteamBoiler.Snapshot readBoilerState(CompoundTag tag) {
        require(tag, "schema", Tag.TAG_INT); require(tag, "kind", Tag.TAG_STRING); require(tag, "heat", Tag.TAG_LONG);
        int schema = tag.getInt("schema");
        if (legacyId == 1202) {
            if ((schema != 1 && schema != 2) || !tag.getString("kind").equals("boiler_bronze"))
                throw new IllegalArgumentException("foreign boiler state");
        } else {
            require(tag, "legacy_id", Tag.TAG_INT);
            if (schema != 3 || !tag.getString("kind").equals("boiler_family") || tag.getInt("legacy_id") != legacyId)
                throw new IllegalArgumentException("foreign boiler state");
        }
        for (String key : new String[]{"water", "efficiency", "cooldown"}) require(tag, key, Tag.TAG_INT);
        require(tag, "distilled", Tag.TAG_BYTE); require(tag, "steam", Tag.TAG_LONG);
        return new SteamBoiler.Snapshot(1, legacyId, tag.getLong("heat"), tag.getInt("water"),
            tag.getBoolean("distilled"), tag.getLong("steam"), tag.getInt("efficiency"), tag.getInt("cooldown"));
    }
    private SolidBurningBox.Snapshot readSolid(CompoundTag tag, int schema) {
        for (String key : new String[]{"fuel", "fuel_form", "ash", "pending_type"}) require(tag,key,Tag.TAG_STRING);
        for (String key : new String[]{"fuel_count", "ash_count", "pending_ash"}) require(tag,key,Tag.TAG_INT);
        require(tag,"burning",Tag.TAG_BYTE);
        if (schema == 3) {
            require(tag, "ash_form", Tag.TAG_STRING); require(tag, "pending_form", Tag.TAG_STRING);
        }
        String ash = emptyToNull(tag.getString("ash")), pending = emptyToNull(tag.getString("pending_type"));
        return new SolidBurningBox.Snapshot(3, emptyToNull(tag.getString("fuel")),
            emptyToNull(tag.getString("fuel_form")), tag.getInt("fuel_count"),
            ash, schema == 3 ? emptyToNull(tag.getString("ash_form")) : legacyAshForm(ash), tag.getInt("ash_count"),
            pending, schema == 3 ? emptyToNull(tag.getString("pending_form")) : legacyAshForm(pending), tag.getInt("pending_ash"),
            tag.getLong("heat"), tag.getBoolean("burning"));
    }
    /** Schema 1 saves carry the M1 Fuel enum names; M1 stacks were vanilla coal/charcoal only. */
    private SolidBurningBox.Snapshot readLegacySolid(CompoundTag tag) {
        for (String key : new String[]{"fuel", "ash", "pending_type"}) require(tag,key,Tag.TAG_STRING);
        for (String key : new String[]{"fuel_count", "ash_count", "pending_ash"}) require(tag,key,Tag.TAG_INT);
        require(tag,"burning",Tag.TAG_BYTE);
        int fuelCount = tag.getInt("fuel_count");
        String fuel = migrateLegacyFuel(tag.getString("fuel"));
        return new SolidBurningBox.Snapshot(3, fuelCount > 0 ? fuel : null,
            fuelCount > 0 ? legacyForm(fuel) : null, fuelCount,
            tag.getInt("ash_count") > 0 ? migrateLegacyAsh(tag.getString("ash")) : null,
            tag.getInt("ash_count") > 0 ? "dust_small" : null, tag.getInt("ash_count"),
            tag.getInt("pending_ash") > 0 ? migrateLegacyAsh(tag.getString("pending_type")) : null,
            tag.getInt("pending_ash") > 0 ? "dust_small" : null,
            tag.getInt("pending_ash"), tag.getLong("heat"), tag.getBoolean("burning"));
    }
    /** Schema 2 lost the originating form. Preserve its old visible output; never guess from current fuel. */
    private static String legacyAshForm(String material) {
        if (material == null) return null;
        if (material.equals("gt6modern:ashes") || material.equals("gt6modern:dark_ashes")) return "dust_small";
        throw new IllegalArgumentException("unknown legacy ash material");
    }
    private static String legacyForm(String material) {
        return "gt6modern:charcoal".equals(material) ? VANILLA_CHARCOAL_FORM : VANILLA_COAL_FORM;
    }
    private static String migrateLegacyFuel(String value) {
        return switch (value) { case "coal" -> "gt6modern:coal"; case "charcoal" -> "gt6modern:charcoal";
            case "empty", "" -> null; default -> throw new IllegalArgumentException("unknown legacy fuel"); };
    }
    private static String migrateLegacyAsh(String value) {
        return switch (value) { case "coal" -> "gt6modern:dark_ashes"; case "charcoal" -> "gt6modern:ashes";
            case "empty", "" -> null; default -> throw new IllegalArgumentException("unknown legacy ash"); };
    }
    private static String orEmpty(String value) { return value == null ? "" : value; }
    private static String emptyToNull(String value) { return value == null || value.isEmpty() ? null : value; }
    private static void require(CompoundTag tag, String key, int type) {
        if (!tag.contains(key, type)) throw new IllegalArgumentException("missing steam field " + key);
        if (type == Tag.TAG_BYTE && tag.getByte(key) != 0 && tag.getByte(key) != 1)
            throw new IllegalArgumentException("invalid steam boolean " + key);
    }
}
