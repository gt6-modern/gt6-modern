// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.machine.tool.CoinItemState;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;
import org.gt6modern.neoforge.machine.tool.CoinItemStateCodecs;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Existing coin identity: one shared engraving and sixteen source 4x4 piles. */
public final class ToolCoinBlockEntity extends BlockEntity {
    private CoinItemState coin;
    private int[] counts = new int[16];
    public ToolCoinBlockEntity(BlockPos pos, BlockState state) { super(Gt6BlockEntities.TOOL_COIN.get(), pos, state); }
    public Optional<CoinItemState> coinState() { return Optional.ofNullable(coin); }
    public List<Integer> stackSizes() { return java.util.Arrays.stream(counts).boxed().toList(); }
    public void initialize(CoinItemState state, int cell) {
        if (coin != null || cell < 0 || cell >= 16) throw new IllegalStateException("Coin pile already initialized or cell invalid");
        coin = java.util.Objects.requireNonNull(state);
        counts[cell] = 1;
        updatePile();
    }

    /**
     * P12-G08 S8: dungeon stocking — legacy {@code DungeonData.coins} places
     * a pile whose sixteen cells carry pre-rolled stack sizes, bypassing the
     * one-cell-at-a-time {@link #initialize} path.
     */
    public void stockPile(CoinItemState state, int[] piles) {
        if (coin != null) throw new IllegalStateException("Coin pile already initialized");
        if (piles == null || piles.length != 16
            || java.util.Arrays.stream(piles).anyMatch(count -> count < 0 || count > 16)) {
            throw new IllegalArgumentException("Invalid dungeon coin pile counts");
        }
        coin = java.util.Objects.requireNonNull(state);
        counts = piles.clone();
        updatePile();
    }
    private void updatePile() {
        setChanged();
        requestModelDataUpdate();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
    public void interact(net.minecraft.world.entity.player.Player player,
        net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.Vec3 hit) {
        if (coin == null || level == null || level.isClientSide) return;
        int x = (int) (Math.clamp(hit.x - worldPosition.getX(), 0, .99) * 4);
        int z = (int) (Math.clamp(hit.z - worldPosition.getZ(), 0, .99) * 4);
        int cell = x * 4 + z;
        ItemStack held = player.getItemInHand(hand);
        ItemStack single = coinItem(1);
        if (held.isEmpty()) {
            if (counts[cell] <= 0) return;
            if (!player.getAbilities().instabuild && !player.getInventory().add(single)) return;
            counts[cell]--;
        } else {
            if (counts[cell] >= 16 || !ItemStack.isSameItemSameComponents(held, single)) return;
            if (!player.getAbilities().instabuild) held.shrink(1);
            counts[cell]++;
        }
        updatePile();
        if (java.util.Arrays.stream(counts).sum() == 0) level.removeBlock(worldPosition, false);
    }
    public List<ItemStack> coinDrops() {
        var result = new java.util.ArrayList<ItemStack>();
        int remaining = java.util.Arrays.stream(counts).sum();
        while (remaining > 0) {
            int amount = Math.min(64, remaining);
            result.add(coinItem(amount));
            remaining -= amount;
        }
        return List.copyOf(result);
    }
    public ItemStack coinItem(int amount) {
        if (coin == null || amount <= 0) return ItemStack.EMPTY;
        ItemStack result = new ItemStack(getBlockState().getBlock(), amount);
        CoinItemStateAdapter.write(result, coin);
        return result;
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (coin == null) return;
        CompoundTag data = new CompoundTag();
        data.putInt("version", 1);
        data.put("coin", CoinItemStateCodecs.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), coin).getOrThrow());
        data.putIntArray("piles", counts);
        tag.put("gt6modern_coin", data);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains("gt6modern_coin", Tag.TAG_COMPOUND)) return;
        var data = tag.getCompound("gt6modern_coin");
        int[] candidateCounts = data.getIntArray("piles");
        if (data.getInt("version") != 1 || candidateCounts.length != 16
            || java.util.Arrays.stream(candidateCounts).anyMatch(count -> count < 0 || count > 16)
            || !data.contains("coin", Tag.TAG_COMPOUND)) return;
        var candidate = CoinItemStateCodecs.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), data.get("coin")).result();
        if (candidate.isEmpty()) return;
        coin = candidate.get();
        counts = candidateCounts;
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
