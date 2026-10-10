// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.SmelteryState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolSmelteryContainerWorldGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation CRUCIBLE =
        ResourceLocation.parse("gt6modern:machine/tool_machine/1024");
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private static final long MOLTEN_MILLIBUCKETS_PER_U = 144L;
    private static final long BUCKET_UNITS = Math.multiplyExact(1000L, U) / MOLTEN_MILLIBUCKETS_PER_U;

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void onlyTopEmptiesMoltenBucketWithCanonicalUnitsAndContainerConservation(GameTestHelper helper) {
        var smeltery = place(helper);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        Item bronzeBucket = Gt6Items.MOLTEN_BRONZE_BUCKET.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(bronzeBucket));
        use(helper, smeltery, player, Direction.NORTH);
        require(player.getMainHandItem().is(bronzeBucket) && thermal(smeltery).isEmpty(),
            "side interaction consumed a container or changed crucible material");

        use(helper, smeltery, player, Direction.UP);
        var state = thermal(smeltery);
        require(player.getMainHandItem().is(Items.BUCKET),
            "top interaction did not preserve the emptied container");
        require(state.getList("contents", net.minecraft.nbt.Tag.TAG_COMPOUND).size() == 1,
            "molten bucket did not add exactly one material identity");
        var content = state.getList("contents", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0);
        require(content.getString("material").equals("gt6modern:bronze")
                && content.getLong("amount") == BUCKET_UNITS,
            "1000 mB molten bronze did not use the catalog material-unit association");
        require(state.getLong("temperature") > 293 && state.getLong("temperature") < 2835,
            "incoming molten temperature was not clamped and thermally mixed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void gasAndAcidBucketsAreRejectedBeforeContainerOrMaterialMutation(GameTestHelper helper) {
        var smeltery = place(helper);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (String id : new String[] {"gt6modern:carbon_trioxide_bucket", "gt6modern:sulfuric_acid_bucket"}) {
            Item rejected = registeredItem(id);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(rejected));
            use(helper, smeltery, player, Direction.UP);
            require(player.getMainHandItem().is(rejected) && thermal(smeltery).isEmpty(),
                id + " mutated the container or crucible before rejection");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void emptyBucketDrainsExactlyItsMoltenVolumeAndLeavesOtherUnits(GameTestHelper helper) {
        var smeltery = place(helper);
        restore(smeltery, "gt6modern:copper", BUCKET_UNITS + U, 1400, 1400, false);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        use(helper, smeltery, player, Direction.UP);
        require(BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).equals(
                ResourceLocation.parse("gt6modern:molten_copper_bucket")),
            "empty bucket did not receive the lightest molten material");
        var content = thermal(smeltery).getList("contents", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0);
        require(content.getLong("amount") == U,
            "container fill did not remove exactly the canonical 1000 mB material quantity");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void registeredHotLiquidWaitsForItsOwnTemperatureAboveTheMeltingPoint(GameTestHelper helper) {
        var smeltery = place(helper);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        restore(smeltery, "gt6modern:annealed_copper", BUCKET_UNITS, 2000, 2000, false);
        use(helper, smeltery, player, Direction.UP);
        require(player.getMainHandItem().is(Items.BUCKET)
                && thermal(smeltery).getList("contents", net.minecraft.nbt.Tag.TAG_COMPOUND)
                    .getCompound(0).getLong("amount") == BUCKET_UNITS,
            "hot registered liquid filled below its 2800 K fluid temperature");

        restore(smeltery, "gt6modern:annealed_copper", BUCKET_UNITS, 2800, 2800, false);
        use(helper, smeltery, player, Direction.UP);
        ResourceLocation actualItem = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem());
        var remaining = thermal(smeltery).getList("contents", net.minecraft.nbt.Tag.TAG_COMPOUND);
        require(actualItem.equals(ResourceLocation.parse("gt6modern:molten_annealed_copper_bucket"))
                && remaining.size() == 1 && remaining.getCompound(0).getLong("amount") == 0,
            "registered liquid did not fill at its exact 2800 K fluid temperature; item="
                + actualItem + ", remaining=" + remaining);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void solidLightestMaterialBlocksAHeavierMoltenContainerFill(GameTestHelper helper) {
        var smeltery = place(helper);
        restore(smeltery, new String[] {"gt6modern:titanium", "gt6modern:copper"},
            new long[] {U, U}, 1400, 1400, false);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        use(helper, smeltery, player, Direction.UP);
        require(player.getMainHandItem().is(Items.BUCKET)
                && thermal(smeltery).getList("contents", net.minecraft.nbt.Tag.TAG_COMPOUND).size() == 2,
            "container path skipped the lighter solid titanium and drained heavier molten copper");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void boilingCopperRemovesContentDamagesNearbyMobAndIgnitesWorld(GameTestHelper helper) {
        var smeltery = place(helper);
        restore(smeltery, "gt6modern:copper", U, 2835, 2835, false);
        long fireSeed = 0;
        BlockPos fireTarget;
        BlockPos flammableNeighbour;
        while (true) {
            RandomSource preview = RandomSource.create(fireSeed);
            BlockPos candidate = smeltery.getBlockPos().offset(preview.nextInt(7) - 3,
                preview.nextInt(5) - 1, preview.nextInt(7) - 3);
            boolean checkFlammability = preview.nextInt(3) != 0;
            BlockPos neighbour = candidate.east();
            if (checkFlammability && !candidate.equals(smeltery.getBlockPos())
                    && !neighbour.equals(smeltery.getBlockPos())
                    && !candidate.equals(smeltery.getBlockPos().east())
                    && !neighbour.equals(smeltery.getBlockPos().east())
                    && helper.getLevel().getBlockState(candidate).isAir()
                    && helper.getLevel().getBlockState(neighbour).isAir()) {
                fireTarget = candidate;
                flammableNeighbour = neighbour;
                break;
            }
            fireSeed++;
        }
        helper.getLevel().setBlock(flammableNeighbour, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        var zombie = helper.spawn(EntityType.ZOMBIE, RELATIVE.east());
        zombie.setNoAi(true);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0);
        zombie.setHealth(200);
        float before = zombie.getHealth();
        helper.getLevel().random.setSeed(fireSeed);
        ToolSmelteryBlockEntity.serverTick(helper.getLevel(), smeltery.getBlockPos(), smeltery.getBlockState(), smeltery);
        require(thermal(smeltery).getList("contents", net.minecraft.nbt.Tag.TAG_COMPOUND).isEmpty(),
            "core-removed boiled content reappeared during world dispatch");
        float expectedDamage = 2F * (2835 - 300) / 50F;
        require(Math.abs(zombie.getHealth() - (before - expectedDamage)) < .001F,
            "source multiplier did not scale boiling heat damage from the material boiling point; before="
                + before + ", expectedDamage=" + expectedDamage + ", after=" + zombie.getHealth());
        require(!helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new AABB(smeltery.getBlockPos()).inflate(2)).stream().findAny().isPresent(),
            "boiling dispatch created unrelated item side effects");
        require(helper.getLevel().getBlockState(fireTarget).is(Blocks.FIRE),
            "2835 K copper boiling event did not ignite beside a source-flammable neighbour");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void flammabilityCheckedFireAttemptDoesNotIgniteBareAir(GameTestHelper helper) {
        var smeltery = place(helper);
        long seed = 0;
        BlockPos target;
        while (true) {
            RandomSource preview = RandomSource.create(seed);
            BlockPos candidate = smeltery.getBlockPos().offset(preview.nextInt(7) - 3,
                preview.nextInt(5) - 1, preview.nextInt(7) - 3);
            boolean checkFlammability = preview.nextInt(3) != 0;
            if (checkFlammability && !candidate.equals(smeltery.getBlockPos())
                    && helper.getLevel().getBlockState(candidate).isAir()
                    && Direction.stream().map(candidate::relative)
                        .allMatch(pos -> helper.getLevel().getBlockState(pos).isAir())) {
                target = candidate;
                break;
            }
            seed++;
        }
        helper.getLevel().random.setSeed(seed);
        restore(smeltery, "gt6modern:copper", U / 9, 2835, 2835, false);
        ToolSmelteryBlockEntity.serverTick(helper.getLevel(), smeltery.getBlockPos(), smeltery.getBlockState(), smeltery);
        require(!helper.getLevel().getBlockState(target).is(Blocks.FIRE),
            "flammability-checked source branch ignited bare air without a flammable neighbour");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void explosiveBurnUsesCoreMagnitudeAndTerminatesWithoutMeltdownReplacement(GameTestHelper helper) {
        var smeltery = place(helper);
        String gunpowder = MaterialCatalog.loadDefault().resolveLegacySymbol("MT.Gunpowder")
            .orElseThrow().id().toString();
        restore(smeltery, gunpowder, SmelteryState.CAPACITY_UNITS, 314, 314, false);
        ToolSmelteryBlockEntity.serverTick(helper.getLevel(), smeltery.getBlockPos(), smeltery.getBlockState(), smeltery);
        require(!helper.getLevel().getBlockState(smeltery.getBlockPos()).is(Blocks.LAVA),
            "terminal explosion continued into unrelated meltdown replacement");
        require(helper.getLevel().getBlockState(smeltery.getBlockPos()).isAir(),
            "capacity explosive event did not dispatch its core magnitude into the world");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void quietThermalTickHasNoDamageFireOrBlockMutation(GameTestHelper helper) {
        var smeltery = place(helper);
        // Local solid shelter two blocks above the crucible: blocks shared rain sky access
        // while leaving the crucible mouth at RELATIVE.above() open.
        helper.setBlock(RELATIVE.above(2), Blocks.STONE);
        restore(smeltery, "gt6modern:copper", U, 1400, 1400, false);
        var zombie = helper.spawn(EntityType.ZOMBIE, RELATIVE.east());
        zombie.setNoAi(true);
        float before = zombie.getHealth();
        ToolSmelteryBlockEntity.serverTick(helper.getLevel(), smeltery.getBlockPos(), smeltery.getBlockState(), smeltery);
        require(zombie.getHealth() == before,
            "event-free tick damaged an entity; before=" + before + ", after=" + zombie.getHealth());
        require(helper.getLevel().getBlockState(smeltery.getBlockPos()).is(
                Gt6Blocks.machineBlocks().get(CRUCIBLE).get()),
            "event-free tick replaced the crucible block; actual="
                + helper.getLevel().getBlockState(smeltery.getBlockPos()));
        boolean fire = BlockPos.betweenClosedStream(smeltery.getBlockPos().offset(-3, -1, -3),
                smeltery.getBlockPos().offset(3, 4, 3))
            .anyMatch(pos -> helper.getLevel().getBlockState(pos).is(Blocks.FIRE));
        require(!fire, "event-free tick created fire within the crucible scan volume");
        helper.succeed();
    }

    private static ToolSmelteryBlockEntity place(GameTestHelper helper) {
        helper.setBlock(RELATIVE, Gt6Blocks.machineBlocks().get(CRUCIBLE).get().defaultBlockState());
        return (ToolSmelteryBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(RELATIVE));
    }

    private static void use(GameTestHelper helper, ToolSmelteryBlockEntity smeltery,
            net.minecraft.world.entity.player.Player player, Direction side) {
        var hit = new BlockHitResult(Vec3.atCenterOf(smeltery.getBlockPos()), side, smeltery.getBlockPos(), false);
        smeltery.getBlockState().useItemOn(player.getMainHandItem(), helper.getLevel(), player,
            InteractionHand.MAIN_HAND, hit);
    }

    private static void restore(ToolSmelteryBlockEntity smeltery, String materialId, long amount,
            long temperature, long previousTemperature, boolean newContent) {
        restore(smeltery, new String[] {materialId}, new long[] {amount}, temperature,
            previousTemperature, newContent);
    }

    private static void restore(ToolSmelteryBlockEntity smeltery, String[] materialIds, long[] amounts,
            long temperature, long previousTemperature, boolean newContent) {
        if (materialIds.length != amounts.length) throw new IllegalArgumentException("material fixture mismatch");
        var data = new CompoundTag();
        data.putInt("version", 1);
        data.putString("machine_id", CRUCIBLE.toString());
        var thermal = new CompoundTag();
        thermal.putInt("version", 1);
        thermal.putLong("temperature", temperature);
        thermal.putLong("previous_temperature", previousTemperature);
        thermal.putLong("heat", 0);
        thermal.putInt("cooldown", 100);
        thermal.putBoolean("new_content", newContent);
        thermal.putBoolean("destroyed", false);
        var contents = new ListTag();
        for (int i = 0; i < materialIds.length; i++) {
            var material = new CompoundTag();
            material.putString("material", materialIds[i]);
            material.putLong("amount", amounts[i]);
            contents.add(material);
        }
        thermal.put("contents", contents);
        data.put("thermal", thermal);
        var saved = new CompoundTag();
        saved.put("gt6modern_smeltery", data);
        smeltery.loadWithComponents(saved, smeltery.getLevel().registryAccess());
    }

    private static CompoundTag thermal(ToolSmelteryBlockEntity smeltery) {
        return smeltery.saveWithoutMetadata(smeltery.getLevel().registryAccess())
            .getCompound("gt6modern_smeltery").getCompound("thermal");
    }

    private static Item registeredItem(String id) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (item == Items.AIR) throw new GameTestAssertException("missing registered item " + id);
        return item;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
