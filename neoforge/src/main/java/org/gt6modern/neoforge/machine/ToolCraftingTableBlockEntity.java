// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import net.minecraft.world.item.component.CustomData;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** One persistent inventory shared by both real server menus. */
public final class ToolCraftingTableBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_crafting_table";
    private final ItemStackHandler inventory = new ItemStackHandler(71) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    private boolean blocked16;
    private boolean blocked36;
    private boolean filter16;
    private boolean filter36;
    private boolean flushMode;
    private final boolean charging;
    public ToolCraftingTableBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.TOOL_CRAFTING_TABLE.get(), pos, state);
        charging = state.getBlock() instanceof ToolCraftingTableBlock table && table.charging();
    }
    public ItemStackHandler inventory() { return inventory; }
    private static final ResourceLocation EMPTY_BLUEPRINT = ResourceLocation.fromNamespaceAndPath(
        "gt6modern", "standalone_multi_item_random_tools_7010");
    private static final ResourceLocation USED_BLUEPRINT = ResourceLocation.fromNamespaceAndPath(
        "gt6modern", "standalone_multi_item_random_tools_7011");

    boolean encodeBlueprint() {
        ItemStack current = inventory.getStackInSlot(30);
        if (!BuiltInRegistries.ITEM.getKey(current.getItem()).equals(EMPTY_BLUEPRINT)) return false;
        ItemStack encoded = new ItemStack(BuiltInRegistries.ITEM.get(USED_BLUEPRINT));
        CompoundTag data = new CompoundTag();
        data.putInt("version", 1);
        for (int slot = 0; slot < 9; slot++) {
            ItemStack template = blueprintTemplate(inventory.getStackInSlot(21 + slot));
            if (!template.isEmpty()) data.put("slot_" + slot, template.save(level.registryAccess()));
        }
        CompoundTag root = new CompoundTag();
        root.put("gt6modern_crafting_blueprint", data);
        encoded.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        inventory.setStackInSlot(30, encoded);
        return true;
    }

    java.util.List<ItemStack> blueprintGrid() {
        return blueprintGrid(null);
    }

    java.util.List<ItemStack> blueprintGrid(java.util.List<ItemStack> owned) {
        java.util.List<ItemStack> grid = new java.util.ArrayList<>(9);
        ItemStack blueprint = inventory.getStackInSlot(30);
        if (BuiltInRegistries.ITEM.getKey(blueprint.getItem()).equals(
            org.gt6modern.neoforge.registration.Gt6Items.SELECTOR_TAG_ID)) {
            for (int slot = 0; slot < 9; slot++) grid.add(ItemStack.EMPTY);
            int configuration = blueprint.getOrDefault(
                org.gt6modern.neoforge.registration.Gt6DataComponents.SELECTOR_CONFIGURATION.get(), 0);
            ItemStack source = owned == null ? inventory.getStackInSlot(24) : owned.get(24);
            if (configuration >= 2 && configuration <= 9 && !source.isEmpty()) {
                for (int slot : selectorLayout(configuration)) grid.set(slot, source.copyWithCount(1));
            }
            return grid;
        }
        CompoundTag root = blueprint.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag data = root.getCompound("gt6modern_crafting_blueprint");
        boolean valid = BuiltInRegistries.ITEM.getKey(blueprint.getItem()).equals(USED_BLUEPRINT)
            && data.getInt("version") == 1 && level != null;
        for (int slot = 0; slot < 9; slot++) grid.add(valid && data.contains("slot_" + slot, Tag.TAG_COMPOUND)
            ? ItemStack.parse(level.registryAccess(), data.getCompound("slot_" + slot)).orElse(ItemStack.EMPTY)
            : ItemStack.EMPTY);
        return grid;
    }

    private static int[] selectorLayout(int configuration) {
        return switch (configuration) {
            case 9 -> new int[] {0, 1, 2, 3, 4, 5, 6, 7, 8};
            case 8 -> new int[] {0, 1, 2, 3, 5, 6, 7, 8};
            case 7 -> new int[] {0, 1, 2, 3, 4, 5, 7};
            case 6 -> new int[] {0, 1, 2, 3, 4, 5};
            case 5 -> new int[] {1, 3, 4, 5, 7};
            case 4 -> new int[] {0, 1, 3, 4};
            case 3 -> new int[] {3, 4, 5};
            default -> new int[] {3, 6};
        };
    }

    private static ItemStack blueprintTemplate(ItemStack source) {
        if (source.isEmpty()) return ItemStack.EMPTY;
        ItemStack template = source.copyWithCount(1);
        ToolItemStateAdapter.read(template).ifPresent(state -> ToolItemStateAdapter.write(template,
            new ToolItemState(state.schemaVersion(), state.primaryMaterialId(), state.secondaryMaterialId(),
                state.maximumDurability(), 0, 0, state.energyCapacity(), state.voltage(), state.mode())));
        return template;
    }

    void enableFlush() {
        flushMode = true;
        setChanged();
    }

    void sortGridIntoStorage() {
        for (int gridSlot = 21; gridSlot <= 29; gridSlot++) {
            ItemStack source = inventory.getStackInSlot(gridSlot);
            if (source.isEmpty()) continue;
            ItemStack remainder = insertStorage(source, true);
            if (!remainder.isEmpty()) continue;
            insertStorage(source, false);
            inventory.setStackInSlot(gridSlot, ItemStack.EMPTY);
        }
        clearFlushWhenEmpty();
    }

    public IItemHandler itemHandler(Direction side) {
        return new IItemHandler() {
            @Override public int getSlots() { return accessibleSlots().size(); }
            @Override public ItemStack getStackInSlot(int slot) {
                int physical = physicalSlot(slot);
                return physical < 0 ? ItemStack.EMPTY : inventory.getStackInSlot(physical);
            }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                int physical = physicalSlot(slot);
                if (!isStorageSlot(physical) || !acceptsFiltered(physical, stack)) return stack;
                return inventory.insertItem(physical, stack, simulate);
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                int physical = physicalSlot(slot);
                if (physical != 33 && !(flushMode && physical >= 21 && physical <= 29)) return ItemStack.EMPTY;
                ItemStack result = inventory.extractItem(physical, amount, simulate);
                if (!simulate && !result.isEmpty()) clearFlushWhenEmpty();
                return result;
            }
            @Override public int getSlotLimit(int slot) {
                int physical = physicalSlot(slot);
                return physical < 0 ? 0 : inventory.getSlotLimit(physical);
            }
            @Override public boolean isItemValid(int slot, ItemStack stack) {
                int physical = physicalSlot(slot);
                return isStorageSlot(physical) && acceptsFiltered(physical, stack);
            }
            private int physicalSlot(int capabilitySlot) {
                var accessible = accessibleSlots();
                return capabilitySlot < 0 || capabilitySlot >= accessible.size() ? -1 : accessible.get(capabilitySlot);
            }
        };
    }

    private java.util.List<Integer> accessibleSlots() {
        java.util.List<Integer> result = new java.util.ArrayList<>();
        result.add(33);
        if (flushMode) for (int slot = 21; slot <= 29; slot++) result.add(slot);
        if (!blocked16) for (int slot = 0; slot <= 15; slot++) result.add(slot);
        if (!blocked36) for (int slot = 35; slot <= 70; slot++) result.add(slot);
        return result;
    }

    private boolean isStorageSlot(int slot) {
        return slot >= 0 && slot <= 15 && !blocked16 || slot >= 35 && slot <= 70 && !blocked36;
    }

    private boolean acceptsFiltered(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        boolean filtered = slot <= 15 ? filter16 : filter36;
        if (!filtered) return true;
        int from = slot <= 15 ? 0 : 35;
        int to = slot <= 15 ? 15 : 70;
        for (int candidate = from; candidate <= to; candidate++) {
            ItemStack present = inventory.getStackInSlot(candidate);
            if (ItemStack.isSameItemSameComponents(present, stack)) return candidate == slot;
        }
        return true;
    }

    private ItemStack insertStorage(ItemStack stack, boolean simulate) {
        ItemStack remaining = stack.copy();
        for (int slot = 35; slot <= 70 && !remaining.isEmpty(); slot++) {
            if (!blocked36 && acceptsFiltered(slot, remaining)) remaining = inventory.insertItem(slot, remaining, simulate);
        }
        for (int slot = 0; slot <= 15 && !remaining.isEmpty(); slot++) {
            if (!blocked16 && acceptsFiltered(slot, remaining)) remaining = inventory.insertItem(slot, remaining, simulate);
        }
        return remaining;
    }

    private void clearFlushWhenEmpty() {
        for (int slot = 21; slot <= 29; slot++) if (!inventory.getStackInSlot(slot).isEmpty()) return;
        if (flushMode) {
            flushMode = false;
            setChanged();
        }
    }
    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        if (!charging) return null;
        return new Gt6EnergyHandler() {
            @Override public EnergyTypeId energyType() { return StarterEnergyTypes.ELECTRICITY; }
            @Override public EnergyReception receive(EnergyPacket packet, boolean simulate) {
                if (level == null || level.isClientSide || side == null
                    || !packet.energyType().equals(StarterEnergyTypes.ELECTRICITY)
                    || packet.signedSize() <= 0 || packet.packetCount() <= 0) {
                    return new EnergyReception(0, 0, false);
                }
                long packetEnergy = packet.absoluteSize();
                long accepted = 0;
                for (int slot = 16; slot <= 20 && accepted < packet.packetCount(); slot++) {
                    ItemStack stack = inventory.getStackInSlot(slot);
                    var current = ToolItemStateAdapter.read(stack);
                    if (current.isEmpty()) continue;
                    ToolItemState state = current.orElseThrow();
                    if (!state.electric() || state.voltage() <= 0 || packetEnergy > state.voltage()
                        || state.energyCapacity() - state.storedEnergy() < packetEnergy) continue;
                    accepted++;
                    if (!simulate) {
                        ToolItemStateAdapter.write(stack, new ToolItemState(state.schemaVersion(),
                            state.primaryMaterialId(), state.secondaryMaterialId(), state.maximumDurability(),
                            state.damage(), state.storedEnergy() + packetEnergy, state.energyCapacity(),
                            state.voltage(), state.mode()));
                    }
                }
                if (!simulate && accepted > 0) setChanged();
                return new EnergyReception(accepted, 0, false);
            }
        };
    }
    public void configure(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand,
        net.minecraft.core.Direction side, String action) {
        if (level == null || level.isClientSide) return;
        ItemStack stack = player.getItemInHand(hand);
        var prepared = org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.prepareUse(
            stack, action, 10_000, level.random);
        if (prepared.isEmpty()) return;
        boolean top = side == net.minecraft.core.Direction.UP;
        if (action.equals("monkeywrench")) {
            if (top) blocked16 = !blocked16; else blocked36 = !blocked36;
        } else if (action.equals("screwdriver")) {
            if (top) filter16 = !filter16; else filter36 = !filter36;
        } else return;
        org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.write(stack, prepared.orElseThrow());
        player.getInventory().setChanged();
        setChanged();
    }
    public MenuProvider menuProvider(boolean storage) {
        return new SimpleMenuProvider((id, playerInventory, player) ->
            new ToolCraftingTableMenu(id, playerInventory, this, storage), getBlockState().getBlock().getName());
    }
    public void dropContents() {
        if (level == null || level.isClientSide) return;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            // 31 and 32 are source holographic recipe displays, never owned items.
            if (slot != 31 && slot != 32) Block.popResource(level, worldPosition, inventory.getStackInSlot(slot));
            inventory.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.putInt("version", 1);
        data.putString("machine_id", BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString());
        data.put("inventory", inventory.serializeNBT(registries));
        data.putBoolean("blocked_16", blocked16);
        data.putBoolean("blocked_36", blocked36);
        data.putBoolean("filter_16", filter16);
        data.putBoolean("filter_36", filter36);
        data.putBoolean("flush_mode", flushMode);
        tag.put(DATA, data);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound(DATA);
        if (data.getInt("version") != 1 || !data.getString("machine_id").equals(
            BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).toString())) return;
        CompoundTag items = data.getCompound("inventory");
        if (items.getInt("Size") != 71) return;
        ItemStackHandler candidate = new ItemStackHandler(71);
        try { candidate.deserializeNBT(registries, items); }
        catch (RuntimeException invalidState) { return; }
        for (int slot = 0; slot < 71; slot++) {
            ItemStack stack = candidate.getStackInSlot(slot);
            if (stack.getCount() < 0 || stack.getCount() > stack.getMaxStackSize()) return;
        }
        for (int slot = 0; slot < 71; slot++) inventory.setStackInSlot(slot,
            slot == 31 || slot == 32 ? ItemStack.EMPTY : candidate.getStackInSlot(slot));
        blocked16 = data.getBoolean("blocked_16");
        blocked36 = data.getBoolean("blocked_36");
        filter16 = data.getBoolean("filter_16");
        filter36 = data.getBoolean("filter_36");
        flushMode = data.getBoolean("flush_mode");
    }
}
