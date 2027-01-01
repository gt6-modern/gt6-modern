// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.bee.BumbleBee;
import org.gt6modern.core.bee.BumbleCombat;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbliaryEnvironment;
import org.gt6modern.core.bee.BumbliaryInventory;
import org.gt6modern.core.bee.BumbliaryLogic;
import org.gt6modern.core.bee.BumbliaryState;
import org.gt6modern.neoforge.entity.BumbleDamage;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Menus;

/**
 * Modern equivalent of {@code MultiTileEntityBumbliary(Advanced)} (pinned legacy
 * {@code 3703e403}): the automatic bee-processing machine. The pure tick state machine
 * lives in core ({@link BumbliaryLogic}); this shell samples the environment, mirrors
 * the semantic inventory onto the 36-slot handler, applies sting events to nearby
 * entities and persists the machine state with an explicit schema version.
 *
 * <p>The legacy machine consumes no energy and neither does this port.</p>
 */
public final class BumbliaryBlockEntity extends BlockEntity implements MenuProvider {
    static final int PERSISTENCE_SCHEMA_VERSION = 2;
    static final int SLOT_COUNT = BumbliaryInventory.SLOT_COUNT;
    static final int SLOT_ROYAL = BumbliaryInventory.SLOT_ROYAL;
    static final int SLOT_DRONE = BumbliaryInventory.SLOT_DRONE;
    private static final String MACHINE_DATA = "gt6modern_bumbliary";
    private static final String SCHEMA_VERSION = "schema";
    private static final String INVENTORY = "inventory";
    private static final String STATE = "state";

    private final boolean advanced;
    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override protected void onContentsChanged(int slot) {
            setChanged();
        }

        // Legacy getInventoryStackLimitGUI (MultiTileEntityBumbliary L342):
        // the royal slot holds exactly one bee so excess princesses are
        // rejected instead of silently destroyed.
        @Override public int getSlotLimit(int slot) {
            return slot == SLOT_ROYAL ? 1 : super.getSlotLimit(slot);
        }
    };
    private final BumbliaryState state = new BumbliaryState();
    private final BumbliaryAutomationHandler automation;
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> syncInt(state.life());
                case 1 -> syncInt(state.breedingCountDown());
                case 2 -> syncInt(temperature);
                case 3 -> humidityPercent(humidity);
                case 4 -> sky ? 1 : 0;
                case 5 -> state.life() > 0 ? 1 : 0;
                case 6 -> state.life() > 0 || state.breedingCountDown() < 1200 ? 1 : 0;
                case 7 -> state.offSpring().size();
                case 8 -> advanced ? 1 : 0;
                default -> throw new IndexOutOfBoundsException("Bumbliary data index: " + index);
            };
        }

        @Override
        public void set(int index, int value) {
            // Server owns machine state; client data slots are read-only mirrors.
        }

        @Override
        public int getCount() {
            return BumbliaryMenu.DATA_COUNT;
        }
    };
    private long sampledAt;
    private long temperature = BumbliaryEnvironment.DEFAULT_TEMPERATURE;
    private float humidity = 1.0F;
    private boolean sky;

    public BumbliaryBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.BUMBLIARY.get(), pos, state);
        this.advanced = state.getBlock()
            instanceof org.gt6modern.neoforge.block.BumbliaryBlock block && block.advanced();
        this.automation = new BumbliaryAutomationHandler(inventory, this.advanced);
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    /** Extraction-only automation view (legacy {@code getAccessibleSlotsFromSide2}). */
    public BumbliaryAutomationHandler automationHandler() {
        return automation;
    }

    public BumbliaryState machineState() {
        return state;
    }

    public boolean advanced() {
        return advanced;
    }

    ContainerData menuData() {
        return menuData;
    }

    private static int syncInt(long value) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, value));
    }

    /** Humidity percentage 0..100 for the menu mirror (legacy mHumidity is 0..1). */
    static int humidityPercent(float humidity) {
        return (int) Math.clamp(Math.round(humidity * 100.0F), 0, 100);
    }

    /** Last sampled environment temperature in Kelvin (legacy {@code mTemperature}). */
    public long sampledTemperature() {
        return temperature;
    }

    /** Last sampled humidity (legacy {@code mHumidity}). */
    public float sampledHumidity() {
        return humidity;
    }

    /** Legacy top-click/scoop anger: resets the breeding countdown to the anger cooldown. */
    public void angerByPlayer() {
        state.setBreedingCountDown(advanced
            ? BumbliaryLogic.ANGER_COOLDOWN_ADVANCED
            : BumbliaryLogic.ANGER_COOLDOWN_BASIC);
        setChanged();
    }

    /**
     * Modern item ids of the full insect hazard suit: the legacy GT insect suit plus the
     * universal suit, which {@code Loader_Tools.java:98-107} adds to every hazard set.
     */
    private static final java.util.Set<String> INSECT_HAZMAT = insectHazmat();

    private static java.util.Set<String> insectHazmat() {
        var ids = new java.util.HashSet<String>();
        for (String family : new String[] {"insect", "universal"}) {
            for (String part : new String[] {"head", "chest", "legs", "boots"}) {
                ids.add("gt6modern:standalone_armor_hazmat_" + family + "_" + part);
            }
        }
        return java.util.Set.copyOf(ids);
    }

    /** Whether {@code itemId} is one piece of the insect or universal hazard suit. */
    static boolean isInsectHazmat(String itemId) {
        return INSECT_HAZMAT.contains(itemId);
    }

    /**
     * Legacy {@code UT.Entities.isWearingFullInsectHazmat} (UT.java:2892-2896): creative
     * players, withers and iron golems are immune; otherwise every armor slot must hold an
     * insect or universal hazard suit piece.
     */
    static boolean protectedFromSting(LivingEntity target) {
        if (target instanceof Player player && player.getAbilities().instabuild) return true;
        if (target.getClass() == WitherBoss.class || target instanceof IronGolem) return true;
        for (EquipmentSlot slot : new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack armor = target.getItemBySlot(slot);
            if (armor.isEmpty()) return false;
            if (!isInsectHazmat(BuiltInRegistries.ITEM.getKey(armor.getItem()).toString())) return false;
        }
        return true;
    }

    /** Sting attack against one entity (legacy {@code attackEntity}); true when applied. */
    public boolean sting(Level level, LivingEntity target) {
        BumbleBee royal = state.inventory().royal();
        if (royal == null || !royal.isQueen()) return false;
        BumbleCombat.Target flags = new BumbleCombat.Target(
            protectedFromSting(target),
            target instanceof Skeleton || target instanceof Stray
                || target instanceof WitherSkeleton || target instanceof SkeletonHorse,
            target.getClass() == SnowGolem.class,
            target instanceof IronGolem,
            target instanceof Player);
        BumbleCombat.Attack attack = BumbleCombat.attack(royal.meta(), flags);
        if (!attack.applies()) return false;
        // Legacy bumbleAttack returns the attackEntityFrom result and ignites only when
        // the hit actually lands (MultiItemBumbles.java:453).
        if (!target.hurt(BumbleDamage.source(level), attack.damage())) return false;
        if (attack.fireTicks() > 0) {
            target.igniteForSeconds(attack.fireTicks() / 20.0F);
        }
        return true;
    }

    /**
     * Break behaviour ({@code breakDrop}, legacy MultiTileEntityBumbliary:346 and
     * MultiTileEntityBumbliaryAdvanced:347): while a queen is running ({@code mLife > 0})
     * every caged bee, including the dedicated drone slot, dies; with no running queen
     * the bees drop unchanged. Every item in the handler drops either way.
     */
    public List<ItemStack> breakContents() {
        BumbliaryInventoryAdapter adapter = adapter();
        BumbliaryInventory inv = adapter.read();
        if (state.life() > 0) {
            BumbleBee royal = inv.royal();
            if (royal != null) {
                inv.setRoyal(royal.kill());
            }
            var dedicated = inv.dedicatedDrone().get(0);
            if (dedicated != null) {
                inv.dedicatedDrone().set(0,
                    new BumbliaryInventory.BeeStack(dedicated.bee().kill(), dedicated.count()));
            }
            for (int i = 0; i < inv.droneSlots().size(); i++) {
                var stack = inv.droneSlots().get(i);
                if (stack != null) {
                    inv.droneSlots().set(i,
                        new BumbliaryInventory.BeeStack(stack.bee().kill(), stack.count()));
                }
            }
        }
        List<ItemStack> dropped = new java.util.ArrayList<>(adapter.write(inv));
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                dropped.add(stack);
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        setChanged();
        return dropped;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState blockState,
        BumbliaryBlockEntity blockEntity) {
        blockEntity.tickServer(level);
    }

    private void tickServer(Level level) {
        long tick = level.getGameTime();
        // Legacy refreshes the expensive environment sample every 1200 ticks.
        if (sampledAt == 0 || tick - sampledAt >= 1200) {
            sampledAt = tick;
            temperature = temperature(level, getBlockPos());
            humidity = humidity(level, getBlockPos());
            sky = level.canSeeSky(getBlockPos().above());
        }
        BumbliaryEnvironment env = new BumbliaryEnvironment(
            temperature, humidity, sky,
            level.isRaining(), level.isThundering(), level.isDay());
        BumbliaryInventoryAdapter adapter = adapter();
        BumbliaryInventory current = adapter.read();
        BumbleBee royalBefore = current.royal();
        int family = royalBefore != null ? BumbleMeta.family(royalBefore.meta()) : -1;
        state.inventory().setRoyal(royalBefore);
        moveSlots(current, state.inventory());
        moveCombs(current, state.inventory());
        List<BumbliaryLogic.Sting> stings = BumbliaryLogic.tick(
            state, env, advanced,
            distance -> family >= 0
                && BumbliaryProduceScan.canProduce(level, getBlockPos(), family, distance),
            new java.util.Random());
        // Write the post-tick semantic state back to the handler.
        for (ItemStack overflow : adapter.write(state.inventory())) {
            // A foreign stack in a model slot can leave a produced bee or comb without a
            // free slot; drop it at the machine instead of discarding it.
            net.minecraft.world.level.block.Block.popResource(level, getBlockPos(), overflow);
        }
        if (state.endedQueen() && level instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(ParticleTypes.SMOKE,
                getBlockPos().getX() + 0.5, getBlockPos().getY() + 1.0,
                getBlockPos().getZ() + 0.5, 8, 0.25, 0.25, 0.25, 0.01);
        }
        for (BumbliaryLogic.Sting sting : stings) {
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(getBlockPos()).inflate(sting.range()));
            for (LivingEntity target : targets) {
                sting(level, target);
            }
        }
    }

    /** Copies slot references (stacks are immutable records) into {@code target}. */
    private static void moveSlots(BumbliaryInventory from, BumbliaryInventory to) {
        for (int i = 0; i < from.dedicatedDrone().size(); i++) {
            to.dedicatedDrone().set(i, from.dedicatedDrone().get(i));
        }
        for (int i = 0; i < from.droneSlots().size(); i++) {
            to.droneSlots().set(i, from.droneSlots().get(i));
        }
        for (int i = 0; i < from.deadSlots().size(); i++) {
            to.deadSlots().set(i, from.deadSlots().get(i));
        }
    }

    private static void moveCombs(BumbliaryInventory from, BumbliaryInventory to) {
        for (int i = 0; i < from.combSlots().size(); i++) {
            to.combSlots().set(i, from.combSlots().get(i));
        }
    }

    private BumbliaryInventoryAdapter adapter() {
        return new BumbliaryInventoryAdapter(inventory, new java.util.Random());
    }

    /** Legacy {@code WD.envTemp}: 270 + biome temperature * 20 Kelvin. */
    static long temperature(Level level, BlockPos pos) {
        var biome = level.getBiome(pos);
        return Math.max(1, (long) (270 + biome.value().getBaseTemperature() * 20));
    }

    static float humidity(Level level, BlockPos pos) {
        return level.getBiome(pos).value().getModifiedClimateSettings().downfall();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(advanced
            ? "block.gt6modern.bumbliary_advanced" : "block.gt6modern.bumbliary");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory,
        Player player) {
        return new org.gt6modern.neoforge.block.BumbliaryMenu(
            containerId, playerInventory, this, false);
    }

    /** Scoop access (creative top click): the queen may leave the royal slot. */
    public org.gt6modern.neoforge.block.BumbliaryMenu openScoopMenu(
        int containerId, Inventory playerInventory) {
        return new org.gt6modern.neoforge.block.BumbliaryMenu(
            containerId, playerInventory, this, true);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.putInt(SCHEMA_VERSION, PERSISTENCE_SCHEMA_VERSION);
        data.put(INVENTORY, inventory.serializeNBT(registries));
        CompoundTag stateTag = new CompoundTag();
        stateTag.putLong("life", state.life());
        stateTag.putLong("breeding_countdown", state.breedingCountDown());
        stateTag.putLong("sampled_at", sampledAt);
        stateTag.putLong("temperature", temperature);
        stateTag.putFloat("humidity", humidity);
        stateTag.putBoolean("sky", sky);
        // Schema v2: the pending offspring buffer survives save/reload like the
        // legacy mOffSpring array (MultiTileEntityBumbliary L81-L83).
        net.minecraft.nbt.ListTag offspring = new net.minecraft.nbt.ListTag();
        for (BumbleBee bee : state.offSpring()) {
            offspring.add(adapter().stack(bee, 1).save(registries));
        }
        stateTag.put("offspring", offspring);
        data.put(STATE, stateTag);
        tag.put(MACHINE_DATA, data);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(MACHINE_DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound(MACHINE_DATA);
        int schema = data.getInt(SCHEMA_VERSION);
        if (schema < 1 || schema > PERSISTENCE_SCHEMA_VERSION
            || !data.contains(INVENTORY, Tag.TAG_COMPOUND)) {
            return; // Unknown schema: keep the default empty machine atomically.
        }
        inventory.deserializeNBT(registries, data.getCompound(INVENTORY));
        if (data.contains(STATE, Tag.TAG_COMPOUND)) {
            CompoundTag stateTag = data.getCompound(STATE);
            state.setLife(stateTag.getLong("life"));
            state.setBreedingCountDown(stateTag.getLong("breeding_countdown"));
            sampledAt = stateTag.getLong("sampled_at");
            temperature = stateTag.getLong("temperature");
            humidity = stateTag.getFloat("humidity");
            sky = stateTag.getBoolean("sky");
            state.offSpring().clear();
            if (schema >= 2 && stateTag.contains("offspring", Tag.TAG_LIST)) {
                BumbliaryInventoryAdapter reader = adapter();
                net.minecraft.nbt.ListTag offspring = stateTag.getList("offspring", Tag.TAG_COMPOUND);
                for (int i = 0; i < offspring.size(); i++) {
                    ItemStack stack = ItemStack.parse(registries, offspring.getCompound(i)).orElse(null);
                    if (stack != null && !stack.isEmpty()) {
                        state.offSpring().add(reader.bee(stack));
                    }
                }
            }
        }
        // Re-attach the persisted royal bee into the pure state.
        state.inventory().setRoyal(adapter().read().royal());
    }
}
