// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.machine.tool.SiftingProgress;
import org.gt6modern.core.machine.tool.ToolWork;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Player-paced source sifting table with one input and twelve result slots. */
public final class ToolSiftingBlockEntity extends BlockEntity {
    private static final RecipeMapId MAP = RecipeMapId.parse("gt6modern:sifting");
    private ItemStack input = ItemStack.EMPTY;
    private final List<ItemStack> outputs = new ArrayList<>(java.util.Collections.nCopies(12, ItemStack.EMPTY));
    private final SiftingProgress progress = new SiftingProgress();
    private UUID participant;

    public ToolSiftingBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.TOOL_SIFTING.get(), pos, state);
    }

    public boolean interact(Player player, InteractionHand hand, Direction side) {
        if (level == null || level.isClientSide) return false;
        ToolSiftingLastInteraction.mark(player, level, worldPosition);
        ItemStack held = player.getItemInHand(hand);
        if (side == Direction.UP) {
            if (!input.isEmpty()) {
                participant = player.getUUID();
                setChanged();
                return true;
            }
            if (input.isEmpty() && admits(held)) {
                input = held.copy();
                held.setCount(0);
                progress.reset();
                participant = null;
                setChanged();
                return true;
            }
        }
        if (side != Direction.UP) return collect(player);
        return false;
    }

    private boolean admits(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var semantic = new ItemStackRecipeAdapter().toRecipeInput(stack, level.registryAccess());
        return semantic.isPresent() && UniversalProcessingRecipeManager.instance().index(level.registryAccess())
            .containsInput(MAP, semantic.get());
    }

    private boolean collect(Player player) {
        boolean moved = false;
        for (int index = 0; index < outputs.size(); index++) {
            ItemStack stack = outputs.get(index);
            if (stack.isEmpty()) continue;
            ItemStack offered = stack.copy();
            player.addItem(offered);
            if (!offered.isEmpty()) Block.popResource(level, worldPosition.above(), offered);
            outputs.set(index, ItemStack.EMPTY);
            moved = true;
        }
        if (moved) {
            player.getInventory().setChanged();
            setChanged();
        }
        return moved;
    }

    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
            ToolSiftingBlockEntity table) {
        if (level.getGameTime() % 5 != 0 || table.participant == null || table.input.isEmpty()
            || !(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        Player player = server.getPlayerByUUID(table.participant);
        if (player == null || !player.isAlive() || player.level() != level
            || !ToolSiftingLastInteraction.matches(player, level, pos)
            || !player.getAbilities().instabuild
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > 36) {
            table.participant = null;
            table.setChanged();
            return;
        }
        int haste = player.hasEffect(MobEffects.DIG_SPEED) ? player.getEffect(MobEffects.DIG_SPEED).getAmplifier() + 2 : 1;
        int fatigue = player.hasEffect(MobEffects.DIG_SLOWDOWN) ? player.getEffect(MobEffects.DIG_SLOWDOWN).getAmplifier() + 3 : 2;
        if (table.progress.advance(haste, fatigue, player.getAbilities().instabuild, table.outputsEmpty())) {
            table.complete(player);
        }
        table.setChanged();
    }

    private boolean outputsEmpty() { return outputs.stream().allMatch(ItemStack::isEmpty); }

    private void complete(Player player) {
        var adapter = new ItemStackRecipeAdapter();
        Optional<RecipeItemStack> semantic = adapter.toRecipeInput(input, level.registryAccess());
        if (semantic.isEmpty()) return;
        var found = UniversalProcessingRecipeManager.instance().index(level.registryAccess())
            .findManual(MAP, List.of(semantic.get()), List.of(), 32);
        if (found.isEmpty()) {
            outputs.set(0, input);
            input = ItemStack.EMPTY;
            participant = null;
            changed();
            return;
        }
        var match = found.get();
        if (!match.recipe().fluidInputs().isEmpty() || !match.recipe().fluidOutputs().isEmpty()) return;
        long consumed = match.itemAllocations().stream().mapToLong(allocation -> allocation.consumedCount()).sum();
        if (consumed <= 0 || consumed > input.getCount()) return;
        List<ItemStack> produced = new ArrayList<>();
        for (int index = 0; index < match.recipe().itemOutputs().size(); index++) {
            ItemStack candidate = adapter.toMinecraftOutput(match.recipe().itemOutputs().get(index), level.registryAccess());
            int chance = match.recipe().outputChances().get(index);
            int count = 0;
            if (chance >= 10_000) count = candidate.getCount();
            else for (int item = 0; item < candidate.getCount(); item++) if (level.random.nextInt(10_000) < chance) count++;
            if (count > 0) produced.add(candidate.copyWithCount(count));
        }
        if (produced.size() > outputs.size()) return;
        input.shrink(Math.toIntExact(consumed));
        if (input.isEmpty()) input = ItemStack.EMPTY;
        for (int index = 0; index < produced.size(); index++) outputs.set(index, produced.get(index));
        if (!player.getAbilities().instabuild) {
            try {
                long work = ToolWork.total(match.recipe().durationTicks(), match.recipe().energy().unitsPerTick());
                player.causeFoodExhaustion((float) work / 1000.0F);
            } catch (ArithmeticException ignored) { }
        }
        participant = input.isEmpty() ? null : participant;
        changed();
    }

    public void dropContents() {
        if (level == null || level.isClientSide) return;
        if (!input.isEmpty()) Block.popResource(level, worldPosition, input);
        input = ItemStack.EMPTY;
        for (int slot = 0; slot < outputs.size(); slot++) {
            if (!outputs.get(slot).isEmpty()) Block.popResource(level, worldPosition, outputs.get(slot));
            outputs.set(slot, ItemStack.EMPTY);
        }
        participant = null;
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.putInt("version", 1);
        if (!input.isEmpty()) data.put("input", input.save(registries));
        ListTag encodedOutputs = new ListTag();
        for (int slot = 0; slot < outputs.size(); slot++) if (!outputs.get(slot).isEmpty()) {
            CompoundTag encoded = new CompoundTag();
            encoded.putInt("slot", slot);
            encoded.put("stack", outputs.get(slot).save(registries));
            encodedOutputs.add(encoded);
        }
        data.put("outputs", encodedOutputs);
        data.putInt("progress", progress.progress());
        tag.put("gt6modern_sifting", data);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains("gt6modern_sifting", Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound("gt6modern_sifting");
        if (data.getInt("version") != 1) return;
        input = data.contains("input", Tag.TAG_COMPOUND)
            ? ItemStack.parse(registries, data.getCompound("input")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        java.util.Collections.fill(outputs, ItemStack.EMPTY);
        for (Tag element : data.getList("outputs", Tag.TAG_COMPOUND)) {
            CompoundTag encoded = (CompoundTag) element;
            int slot = encoded.getInt("slot");
            if (slot >= 0 && slot < outputs.size()) outputs.set(slot,
                ItemStack.parse(registries, encoded.getCompound("stack")).orElse(ItemStack.EMPTY));
        }
        try { progress.restore(data.getInt("progress")); }
        catch (IllegalArgumentException invalid) { progress.reset(); }
        participant = null;
    }
}
