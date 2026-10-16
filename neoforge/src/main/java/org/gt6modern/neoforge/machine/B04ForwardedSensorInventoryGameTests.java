// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * B04 forwarded-sensor inventory game tests.
 *
 * <p>Foundation coverage for weight/quantity sensors that sample a source
 * through a real extender/bridge relay (universal controller and plain
 * non-transparent relays), plus relay South cover boundary behaviour. Loaded local fixtures use the production server tick. Remote non-FULL cases
 * invoke the real SensorRuntime over 45 natural ticks, isolating measurement
 * from unrelated host attachment scans; they are not whole-host no-load tests.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ForwardedSensorInventoryGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos SENSOR = new BlockPos(3, 3, 4);
    private static final BlockPos RELAY = SENSOR.north();
    private static final BlockPos SOURCE = RELAY.north();
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
        public void universalRelayFourWeightTiersReadRealChest(GameTestHelper helper) {
            int[] relayIds = new int[]{30255, 30755};
            int[] tierIds = new int[]{31010, 31011, 31012, 31013};

            String[] materials = new String[]{"aluminium", "copper", "copper", "copper"};
            String[] forms = new String[]{"nugget", "ingot", "block_solid", "block_solid"};
            long[] units = new long[]{U / 9, U, 9L * U, 9L * U};
            int[] counts = new int[]{1, 3, 1, 64};
            int[] occupied = new int[]{1, 1, 1, 3};
            double[] multipliers = new double[]{1000D, 1D, 0.001D, 0.000001D};

            for (int relayId : relayIds) {
                for (int t = 0; t < tierIds.length; t++) {
                    int tierId = tierIds[t];
                    String material = materials[t];
                    String form = forms[t];
                    long unitsPerItem = units[t];
                    int count = counts[t];
                    int occupiedSlots = occupied[t];
                    double multiplier = multipliers[t];

                    helper.setBlock(SOURCE, Blocks.AIR);
                    helper.setBlock(SOURCE, Blocks.CHEST);
                    Container chest = (Container) helper.getBlockEntity(SOURCE);
                    require(chest != null, "fixture chest carries no container");

                    double perItem = RuleMaterialProfiles.require(MaterialId.gt6Modern(material))
                        .weight(new MaterialAmount(unitsPerItem));
                    require(perItem > 0.0D, "fixture per-item weight must be positive");
                    long expected = (long) (perItem * (double) count * (double) occupiedSlots * multiplier);
                    require(expected > 0L && expected < 65535L,
                        "fixture expected must sit inside 0..65535, saw " + expected);

                    for (int slot = 0; slot < occupiedSlots; slot++) {
                        chest.setItem(slot, MaterialFormStacks.create(
                            MaterialId.gt6Modern(material), form, count));
                    }
                    chest.setChanged();

                    MachineBlockEntity sensorBe = sensor(helper, tierId);
                    relay(helper, relayId);

                    CompoundTag before = helper.getBlockEntity(SOURCE)
                        .saveWithoutMetadata(helper.getLevel().registryAccess()).copy();

                    for (int i = 0; i < 3; i++) tick(helper, sensorBe);
                    expect(sensorBe, expected, 65535L);

                    CompoundTag after = helper.getBlockEntity(SOURCE)
                        .saveWithoutMetadata(helper.getLevel().registryAccess());
                    require(before.equals(after), "source NBT mutated for relay " + relayId + " tier " + tierId);
                }
            }
            helper.succeed();
        }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void universalSmelteryProviderWinsButInventoryRelayDoesNot(GameTestHelper helper) {
        int[] universalRelayIds = new int[]{30255, 30755};
        int[] nonUniversalIds = new int[]{30000, 30002, 30500, 30502};
        int[] sensorIds = new int[]{31010, 31011, 31012, 31013};
        double[] multipliers = new double[]{1000D, 1D, 0.001D, 0.000001D};

        // Universal relays read the smeltery thermal contents across all four weight-sensor tiers.
        for (int relayId : universalRelayIds) {
            for (int i = 0; i < sensorIds.length; i++) {
                int sensorId = sensorIds[i];
                double multiplier = multipliers[i];

                // Filled smeltery: 16*U copper in thermal.contents, pending_input = Cu5.
                smelteryFixture(helper, true);
                MachineBlockEntity sensorBe = sensor(helper, sensorId);
                relay(helper, relayId);

                long expected = (long) Math.min(65535D,
                    RuleMaterialProfiles.require(MaterialId.gt6Modern("copper"))
                        .weight(new MaterialAmount(16L * U)) * multiplier);

                // Sanity: medium tier must produce a positive reading, super-heavy truncates to 0.
                if (sensorId == 31011) {
                    require(expected > 0L, "medium tier copper weight must be positive");
                }
                if (sensorId == 31013) {
                    require(expected == 0L,
                        "super-heavy tier must truncate to 0 (not empty provider)");
                }

                // Verify saved thermal.contents actually contain Cu 16*U and pending_input parses as Cu5.
                CompoundTag smelteryTag = helper.getBlockEntity(SOURCE)
                    .saveWithoutMetadata(helper.getLevel().registryAccess())
                    .getCompound("gt6modern_smeltery");
                CompoundTag thermal = smelteryTag.getCompound("thermal");
                ListTag contents = thermal.getList("contents", 10);
                require(contents.size() == 1 && contents.getCompound(0).getString("material").equals("gt6modern:copper") && contents.getCompound(0).getLong("amount") == 16L * U,
                    "thermal.contents must be exactly Cu 16*U for filled smeltery (relay " + relayId
                        + ", sensor " + sensorId + ")");
                ItemStack pending = ItemStack.parseOptional(helper.getLevel().registryAccess(), smelteryTag.getCompound("pending_input"));
                require(ItemStack.isSameItemSameComponents(pending, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1))
                        && pending.getCount() == 5,
                    "pending_input must equal Cu5 (relay " + relayId + ", sensor " + sensorId + ")");

                CompoundTag before = helper.getBlockEntity(SOURCE)
                    .saveWithoutMetadata(helper.getLevel().registryAccess()).copy();

                for (int t = 0; t < 3; t++) {
                    tick(helper, sensorBe);
                    expect(sensorBe, expected, 65535L);

                    // pending_input must still be Cu5 after each tick.
                    CompoundTag after = helper.getBlockEntity(SOURCE)
                        .saveWithoutMetadata(helper.getLevel().registryAccess());
                    ItemStack afterPending = ItemStack.parseOptional(helper.getLevel().registryAccess(),
                        after.getCompound("gt6modern_smeltery").getCompound("pending_input"));
                    require(ItemStack.isSameItemSameComponents(afterPending, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1))
                            && afterPending.getCount() == 5,
                        "pending_input must remain Cu5 after tick " + t
                            + " (relay " + relayId + ", sensor " + sensorId + ")");
                    require(before.equals(after),
                        "source NBT mutated on read " + t
                            + " (relay " + relayId + ", sensor " + sensorId + ")");
                }
            }
        }

        // Empty smeltery with pending_input = Cu5 preserved: reading must be 0/max on every tier.
        for (int relayId : universalRelayIds) {
            for (int i = 0; i < sensorIds.length; i++) {
                int sensorId = sensorIds[i];

                smelteryFixture(helper, false);
                MachineBlockEntity sensorBe = sensor(helper, sensorId);
                relay(helper, relayId);

                CompoundTag before = helper.getBlockEntity(SOURCE)
                    .saveWithoutMetadata(helper.getLevel().registryAccess()).copy();
                ListTag beforeContents = before.getCompound("gt6modern_smeltery")
                    .getCompound("thermal").getList("contents", 10);
                require(beforeContents.isEmpty(),
                    "thermal.contents must be empty for empty smeltery (relay " + relayId
                        + ", sensor " + sensorId + ")");

                tick(helper, sensorBe);
                expect(sensorBe, 0L, 65535L);

                CompoundTag after = helper.getBlockEntity(SOURCE)
                    .saveWithoutMetadata(helper.getLevel().registryAccess());
                require(before.equals(after),
                    "full source NBT must be identical before/after read for empty smeltery (relay "
                        + relayId + ", sensor " + sensorId + ")");
                ItemStack afterPending = ItemStack.parseOptional(helper.getLevel().registryAccess(),
                    after.getCompound("gt6modern_smeltery").getCompound("pending_input"));
                require(ItemStack.isSameItemSameComponents(afterPending, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1))
                        && afterPending.getCount() == 5,
                    "pending_input must remain Cu5 on empty smeltery (relay " + relayId
                        + ", sensor " + sensorId + ")");
            }
        }

        // Non-universal relays: medium tier reads 0 even though underlying copper weight is positive.
        for (int relayId : nonUniversalIds) {
            smelteryFixture(helper, true);
            MachineBlockEntity sensorBe = sensor(helper, 31011);
            relay(helper, relayId);

            long underlyingWeight = (long) RuleMaterialProfiles.require(MaterialId.gt6Modern("copper"))
                .weight(new MaterialAmount(16L * U));
            require(underlyingWeight > 0L,
                "underlying copper weight must be positive for non-universal control");

            CompoundTag before = helper.getBlockEntity(SOURCE)
                .saveWithoutMetadata(helper.getLevel().registryAccess()).copy();

            for (int t = 0; t < 3; t++) {
                tick(helper, sensorBe);
                expect(sensorBe, 0L, 65535L);
                CompoundTag after = helper.getBlockEntity(SOURCE)
                    .saveWithoutMetadata(helper.getLevel().registryAccess());
                require(before.equals(after),
                    "source NBT mutated on non-universal read " + t + " for relay " + relayId);
                ItemStack afterPending = ItemStack.parseOptional(helper.getLevel().registryAccess(),
                    after.getCompound("gt6modern_smeltery").getCompound("pending_input"));
                require(ItemStack.isSameItemSameComponents(afterPending, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1))
                        && afterPending.getCount() == 5,
                    "pending_input must remain Cu5 for non-universal relay " + relayId);
            }
        }

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160)
        public void inventoryRelayContainerReadingsAndRelayCoverBoundary(GameTestHelper helper) {
            // OUTER: six relay IDs
            for (int relayId : new int[]{30000, 30002, 30255, 30500, 30502, 30755}) {
                helper.setBlock(SOURCE, Blocks.AIR);
                helper.setBlock(SOURCE, Blocks.CHEST);
                Container chest = (Container) helper.getBlockEntity(SOURCE);
                require(chest != null, "fixture chest carries no container");

                ItemStack stone = new ItemStack(net.minecraft.world.item.Items.STONE, 1);
                chest.setItem(0, new ItemStack(net.minecraft.world.item.Items.STONE, 64));
                chest.setItem(1, new ItemStack(net.minecraft.world.item.Items.STONE, 63));
                chest.setItem(2, stone);
                chest.setChanged();

                long expectedItemometer = 64L + 63L + 1L;
                long expectedItemometerMax = (long) chest.getContainerSize() * (long) chest.getMaxStackSize();
                long expectedStackometer = 3L;
                long expectedStackometerMax = (long) chest.getContainerSize();

                MachineBlockEntity relayBe = relay(helper, relayId);

                IItemHandler facade = relayBe.itemHandler(Direction.SOUTH);
                require(facade != null, "relay " + relayId + " south facade must be non-null");
                require(facade.getSlots() == 27, "relay " + relayId + " south facade must expose 27 slots, saw "
                    + facade.getSlots());
                require(relayBe.itemHandler(Direction.SOUTH) == facade,
                    "relay " + relayId + " south facade must be retained from same host call");

                boolean universal = relayId == 30255 || relayId == 30755;

                // INNER: exactly two sensor IDs; exactly ONE sensor(...) call per iteration.
                for (int sensorId : new int[]{31004, 31005}) {
                    boolean itemometer = sensorId == 31004;
                    long expected = itemometer ? expectedItemometer : expectedStackometer;
                    long expectedMax = itemometer ? expectedItemometerMax : expectedStackometerMax;

                    MachineBlockEntity liveSensor = sensor(helper, sensorId);

                    // open read
                    CompoundTag before = helper.getBlockEntity(SOURCE)
                        .saveWithoutMetadata(helper.getLevel().registryAccess()).copy();
                    tick(helper, liveSensor);
                    expect(liveSensor, expected, expectedMax);
                    CompoundTag after = helper.getBlockEntity(SOURCE)
                        .saveWithoutMetadata(helper.getLevel().registryAccess());
                    require(before.equals(after), "source NBT mutated for open read of sensor " + sensorId
                        + " relay " + relayId);

                    // closed read
                    shutter(relayBe, true);
                    require(relayBe.itemHandler(Direction.SOUTH) == null,
                        "south facade must be null while shutter closed for relay " + relayId);
                    CompoundTag beforeClosed = helper.getBlockEntity(SOURCE)
                        .saveWithoutMetadata(helper.getLevel().registryAccess()).copy();
                    tick(helper, liveSensor);
                    if (universal) {
                        expect(liveSensor, expected, expectedMax);
                    } else {
                        expect(liveSensor, 0L, 0L);
                    }
                    CompoundTag afterClosed = helper.getBlockEntity(SOURCE)
                        .saveWithoutMetadata(helper.getLevel().registryAccess());
                    require(beforeClosed.equals(afterClosed),
                        "source NBT mutated while shutter closed for sensor " + sensorId + " relay " + relayId);

                    // reopen restore
                    shutter(relayBe, false);
                    require(relayBe.itemHandler(Direction.SOUTH) == facade,
                        "south facade must be restored after shutter opened for relay " + relayId);
                    CompoundTag beforeReopen = helper.getBlockEntity(SOURCE)
                        .saveWithoutMetadata(helper.getLevel().registryAccess()).copy();
                    tick(helper, liveSensor);
                    expect(liveSensor, expected, expectedMax);
                    CompoundTag afterReopen = helper.getBlockEntity(SOURCE)
                        .saveWithoutMetadata(helper.getLevel().registryAccess());
                    require(beforeReopen.equals(afterReopen),
                        "source NBT mutated after shutter reopened for sensor " + sensorId + " relay " + relayId);

                    // full source NBT stable across all three read states
                    require(before.equals(afterReopen),
                        "source NBT not stable across read states for sensor " + sensorId + " relay " + relayId);
                }
            }
            helper.succeed();
        }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void tankRelayThreeContainerUnitsAndRelayCoverBoundary(GameTestHelper helper) {
        int[] fluidIds = new int[]{30001, 30002, 30255, 30501, 30502, 30755};

        for (int relayId : fluidIds) {
            helper.setBlock(SOURCE, Blocks.AIR);

            MachineCatalogEntry drumEntry = MachineCatalog.loadDefault().getByLegacyId(32067).stream()
                .findFirst().orElseThrow(() -> new GameTestAssertException("no catalog machine for 32067"));
            Block drumBlock = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(
                    drumEntry.id().namespace(), drumEntry.id().path())).get();
            helper.setBlock(SOURCE, drumBlock);

            MachineBlockEntity relayBe = relay(helper, relayId);

            IFluidHandler drum = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(SOURCE), Direction.SOUTH);
            require(drum != null, "drum exposes no fluid handler");
            int filled = drum.fill(new FluidStack(Fluids.WATER, 1_999_999), IFluidHandler.FluidAction.EXECUTE);
            require(filled == 1_999_999, "drum accepted " + filled + " mB, expected 1_999_999");
            int capacity = drum.getTankCapacity(0);

            CompoundTag sourceBefore = helper.getBlockEntity(SOURCE)
                .saveWithoutMetadata(helper.getLevel().registryAccess()).copy();

            int[] sensorIds = new int[]{31006, 31007, 31022};
            long[] values = new long[]{1_999_999L, 1999L, 1L};
            long[] divisors = new long[]{1L, 1000L, 1_000_000L};

            boolean universal = relayId == 30255 || relayId == 30755;

            for (int i = 0; i < sensorIds.length; i++) {
                MachineBlockEntity fluidSensor = sensor(helper, sensorIds[i]);

                long expectedMax = capacity / divisors[i];

                tick(helper, fluidSensor);
                expect(fluidSensor, values[i], expectedMax);
                CompoundTag afterOpen = helper.getBlockEntity(SOURCE)
                    .saveWithoutMetadata(helper.getLevel().registryAccess());
                require(sourceBefore.equals(afterOpen),
                    "source NBT mutated on open reading " + i + " for relay " + relayId);

                shutter(relayBe, true);
                tick(helper, fluidSensor);
                if (universal) {
                    expect(fluidSensor, values[i], expectedMax);
                } else {
                    expect(fluidSensor, 0L, 0L);
                }
                CompoundTag afterClosed = helper.getBlockEntity(SOURCE)
                    .saveWithoutMetadata(helper.getLevel().registryAccess());
                require(sourceBefore.equals(afterClosed),
                    "source NBT mutated on closed reading " + i + " for relay " + relayId);

                shutter(relayBe, false);
                tick(helper, fluidSensor);
                expect(fluidSensor, values[i], expectedMax);
                CompoundTag afterReopen = helper.getBlockEntity(SOURCE)
                    .saveWithoutMetadata(helper.getLevel().registryAccess());
                require(sourceBefore.equals(afterReopen),
                    "source NBT mutated on reopened reading " + i + " for relay " + relayId);
            }
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Fixtures / helpers.
    // ------------------------------------------------------------------

    private static Block block(int id) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(id).stream()
            .findFirst().orElseThrow(() -> new GameTestAssertException(
                "no catalog machine for legacy id " + id));
        Block block = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path())).get();
        if (block == null) {
            throw new GameTestAssertException("catalog block unresolved for legacy id " + id);
        }
        return block;
    }

    private static MachineBlockEntity place(GameTestHelper helper, BlockPos pos, int id) {
        helper.setBlock(pos, Blocks.AIR);
        Block block = block(id);
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            state = state.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
        }
        helper.setBlock(pos, state);
        if (!(helper.getBlockEntity(pos) instanceof MachineBlockEntity be)) {
            throw new GameTestAssertException("no MachineBlockEntity placed at " + pos + " id " + id);
        }
        return be;
    }

    private static MachineBlockEntity sensor(GameTestHelper helper, int id) {
        MachineBlockEntity be = place(helper, SENSOR, id);
        be.setSensorFacings(Direction.EAST, Direction.NORTH);
        org.gt6modern.core.machine.sensor.SensorState state = be.sensorState();
        require(state != null, "sensor runtime missing for id " + id);
        state.setAveragingLength(1);
        while (state.mode() != org.gt6modern.core.machine.sensor.SensorMode.DISPLAY) {
            state.cycleMode();
        }
        return be;
    }

    private static MachineBlockEntity relay(GameTestHelper helper, int id) {
        MachineBlockEntity be = place(helper, RELAY, id);
        ExtenderRuntime runtime = be.extender();
        require(runtime != null, "relay runtime missing for id " + id);
        runtime.setFront(Direction.NORTH);
        runtime.setSecond(Direction.SOUTH);
        return be;
    }

    private static void tick(GameTestHelper helper, MachineBlockEntity sensor) {
        BlockPos absolute = helper.absolutePos(SENSOR);
        MachineBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(SENSOR), sensor);
    }

    private static void expect(MachineBlockEntity sensor, long value, long max) {
        Optional<SensorReading> optional = sensor.sensorReading();
        if (optional.isEmpty()) {
            throw new GameTestAssertException("supported forwarded sensor must expose a reading");
        }
        SensorReading reading = optional.get();
        require(reading.value() == value,
            "reading value must be " + value + ", saw " + reading.value());
        require(reading.max() == max,
            "reading max must be " + max + ", saw " + reading.max());
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static void shutter(MachineBlockEntity host, boolean closed) {
        if (closed) {
            host.attachments().install(
                org.gt6modern.core.attachment.AttachmentSide.SOUTH,
                org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment().withState(
                    org.gt6modern.core.attachment.AttachmentFields.of(
                        org.gt6modern.core.attachment.covers.ShutterCoverBehavior.MODE_FIELD,
                        "inverted")));
        } else {
            host.attachments().remove(org.gt6modern.core.attachment.AttachmentSide.SOUTH);
        }
        host.invalidateCapabilities();
    }

    private static void smelteryFixture(GameTestHelper helper, boolean filled) {
        helper.setBlock(SOURCE, Blocks.AIR);
        Block block = block(1022);
        helper.setBlock(SOURCE, block);
        require(helper.getBlockEntity(SOURCE) instanceof ToolSmelteryBlockEntity,
            "expected ToolSmelteryBlockEntity at SOURCE");

        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(1022).stream()
            .findFirst().orElseThrow(() -> new GameTestAssertException("missing 1022 smeltery entry"));

        CompoundTag saved = new CompoundTag();
        CompoundTag data = new CompoundTag();
        data.putInt("version", 1);
        data.putString("machine_id", entry.id().toString());

        ItemStack pending = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 5);
        data.put("pending_input", pending.save(helper.getLevel().registryAccess()));

        CompoundTag thermal = new CompoundTag();
        thermal.putInt("version", 1);
        thermal.putLong("temperature", 293L);
        thermal.putLong("previous_temperature", 293L);
        thermal.putLong("heat", 0L);
        thermal.putInt("cooldown", 100);
        thermal.putBoolean("new_content", false);
        thermal.putBoolean("destroyed", false);

        ListTag contents = new ListTag();
        if (filled) {
            CompoundTag content = new CompoundTag();
            content.putString("material", "gt6modern:copper");
            content.putLong("amount", 16L * U);
            contents.add(content);
        }
        thermal.put("contents", contents);
        data.put("thermal", thermal);
        saved.put("gt6modern_smeltery", data);

        ToolSmelteryBlockEntity smeltery = helper.getBlockEntity(SOURCE);
        smeltery.loadWithComponents(saved, helper.getLevel().registryAccess());
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public void forwardedDumpFullQuantityAndCoverGates(GameTestHelper helper) {
        EnderGarbageItemPool pool = EnderGarbageItemPool.get(helper.getLevel());
        String prefix = "fwd_dump_" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12) + "_";
        java.util.List<Integer> ownSlots = new java.util.ArrayList<>();
        try {
            for (int i = 0; i < 8; i++) {
                ItemStack stack = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1);
                stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(prefix + i));
                int slot = pool.getSlots();
                ownSlots.add(slot);
                require(pool.deposit(stack, 1), "deposit #" + i + " must be true");
                ItemStack extracted = pool.extractItem(slot, 1, false);
                require(extracted.getCount() == 1, "extract count must be 1 for #" + i);
                require(pool.getQuantityInSlot(slot) == 0, "quantity must be 0 after extract #" + i);
            }

            String activeName = prefix + "active";
            ItemStack active = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1);
            active.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(activeName));
            int activeSlot = pool.getSlots();
            ownSlots.add(activeSlot);
            require(pool.deposit(active, 1000), "deposit active must be true");
            require(pool.getQuantityInSlot(activeSlot) == 1000, "active quantity must be 1000");
            ItemStack activeDisplay = pool.getStackInSlot(activeSlot);
            require(activeDisplay != null && activeDisplay.getCount() == 64, "active display count must be capped at 64");

            double kg = 0D;
            double displayKg = 0D;
            for (int slot = 0; slot < pool.getSlots(); slot++) {
                ItemStack unit = pool.getStackInSlot(slot).copyWithCount(1);
                double per = ItemStackWeightAdapter.weightKg(unit);
                kg += per * pool.getQuantityInSlot(slot);
                displayKg += per * pool.getStackInSlot(slot).getCount();
            }
            double activeUnit = ItemStackWeightAdapter.weightKg(pool.getStackInSlot(activeSlot).copyWithCount(1));
            double oracleActive = RuleMaterialProfiles.require(MaterialId.gt6Modern("copper")).weight(new MaterialAmount(U));
            require(activeUnit == oracleActive, "active unit weight must equal oracle weight");
            require(activeUnit > 0D, "active unit weight must be non-zero");

            long expected = (long) Math.min(65535D, kg / 1000D);
            long display = (long) Math.min(65535D, displayKg / 1000D);
            require(expected > display, "full-quantity dump must exceed 64-cap display");

            assertDumpRoute(helper, 30000, pool, activeSlot, expected);
            assertDumpRoute(helper, 30002, pool, activeSlot, expected);
            assertDumpRoute(helper, 30255, pool, activeSlot, expected);
            assertDumpRoute(helper, 30500, pool, activeSlot, expected);
            assertDumpRoute(helper, 30502, pool, activeSlot, expected);
            assertDumpRoute(helper, 30755, pool, activeSlot, expected);

            helper.succeed();
        } finally {
            for (int slot : ownSlots) {
                while (pool.getQuantityInSlot(slot) > 0) {
                    ItemStack removed = pool.extractItem(slot, Integer.MAX_VALUE, false);
                    require(removed != null && !removed.isEmpty(), "cleanup extract must be non-empty");
                }
            }
        }
    }


    static void assertDumpRoute(GameTestHelper helper, int relayId, EnderGarbageItemPool pool, int activeSlot, long expected) {
        helper.setBlock(SOURCE.below(2), Blocks.STONE);
        helper.setBlock(SOURCE.below(), Blocks.RAIL);
        MachineBlockEntity source = place(helper, SOURCE, 32710);
        MachineBlockEntity relayBe = relay(helper, relayId);
        MachineBlockEntity liveSensor = sensor(helper, 31012);
        CompoundTag poolNBT = pool.save(new CompoundTag(), helper.getLevel().registryAccess());
        boolean dirtyBefore = pool.isDirty();
        CompoundTag sourceNBT = source.saveWithoutMetadata(helper.getLevel().registryAccess());
        int[] dirty = {0};
        source.observeChangedForTest(() -> dirty[0]++);
        try {
            for (int i = 0; i < 3; i++) {
                tick(helper, liveSensor);
                expect(liveSensor, expected, 65535);
                CompoundTag now = source.saveWithoutMetadata(helper.getLevel().registryAccess());
                require(now.equals(sourceNBT), "source nbt changed");
                require(dirty[0] == 0, "dirty changed");
            }
            shutter(source, true);
            CompoundTag sealed = source.saveWithoutMetadata(helper.getLevel().registryAccess());
            dirty[0] = 0;
            tick(helper, liveSensor);
            expect(liveSensor, 0, 65535);
            CompoundTag sealedNow = source.saveWithoutMetadata(helper.getLevel().registryAccess());
            require(sealedNow.equals(sealed), "sealed nbt changed");
            require(dirty[0] == 0, "sealed dirty changed");
            shutter(source, false);
            tick(helper, liveSensor);
            expect(liveSensor, expected, 65535);
            shutter(relayBe, true);
            require(relayBe.itemHandler(Direction.SOUTH) == null, "relay handler open");
            tick(helper, liveSensor);
            long relayExpected = relayId == 30255 || relayId == 30755 ? expected : 0;
            expect(liveSensor, relayExpected, 65535);
            shutter(relayBe, false);
            tick(helper, liveSensor);
            expect(liveSensor, expected, 65535);
            IItemHandler cached = source.itemHandler(Direction.SOUTH);
            require(cached != null, "cached handler null");
            helper.setBlock(SOURCE, Blocks.AIR);
            require(source.isRemoved(), "source not removed");
            require(cached.getSlots() == 0, "cached slots nonzero");
            tick(helper, liveSensor);
            expect(liveSensor, 0, 65535);
            CompoundTag poolEnd = pool.save(new CompoundTag(), helper.getLevel().registryAccess());
            require(poolEnd.equals(poolNBT), "pool nbt changed");
            require(pool.isDirty() == dirtyBefore, "pool dirty changed");
            require(pool.getQuantityInSlot(activeSlot) == 1000, "active slot count");
        } finally {
            source.observeChangedForTest(null);
        }
    }


    private static void runForwardedLoot(GameTestHelper helper, Block targetBlock, int relayId) {
        // Simulated registered creative player; real useWithoutItem/ChestMenu flow must stay intact.
        relay(helper, relayId);
        // Clear SOURCE (previously loot container) so it is not retained.
        helper.setBlock(SOURCE, Blocks.AIR);
        helper.setBlock(SOURCE.above(), Blocks.AIR);

        MaterialId copper = MaterialId.gt6Modern("copper");

        MachineBlockEntity sensor = sensor(helper, 31011);
        sensor.setSensorFacings(Direction.EAST, Direction.NORTH);

        helper.setBlock(SOURCE, targetBlock);
        net.minecraft.world.level.block.entity.BlockEntity targetBe = helper.getBlockEntity(SOURCE);
        require(targetBe instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity,
            "target block entity must be a RandomizableContainerBlockEntity");
        net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity randomizable =
            (net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity) targetBe;

        // Program a built-in loot table with a fixed nonzero seed. These setters must not
        // trigger any loot-table resolution; nothing here may touch contents.
        randomizable.setLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON);
        randomizable.setLootTableSeed(602214076000L);
        randomizable.setChanged();

        require(
            randomizable.getLootTable() == net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON,
            "loot table key must survive setLootTable before opening");
        require(randomizable.getLootTableSeed() == 602214076000L,
            "loot table seed must survive setLootTableSeed before opening");

        // Baseline saved NBT (serializes only key + seed; no unpack).
        CompoundTag beforeNbt = helper.getBlockEntity(SOURCE)
            .saveWithoutMetadata(helper.getLevel().registryAccess()).copy();
        assertLootMetadataPersisted(beforeNbt, "before opening");

        // Three production ticks; contents must never resolve, weight must read 0.
        for (int i = 0; i < 3; i++) {
            tick(helper, sensor);
            expect(sensor, 0L, 65535L);
            require(helper.getBlockEntity(SOURCE)
                    .saveWithoutMetadata(helper.getLevel().registryAccess()).equals(beforeNbt),
                "saved NBT mutated before opening on tick " + i);
            require(randomizable.getLootTable()
                    == net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON,
                "loot table key changed before opening on tick " + i);
            require(randomizable.getLootTableSeed() == 602214076000L,
                "loot table seed changed before opening on tick " + i);
            assertLootMetadataPersisted(
                helper.getBlockEntity(SOURCE).saveWithoutMetadata(helper.getLevel().registryAccess()),
                "after tick " + i + " before opening");
        }

        Container container = (Container) randomizable;
        BlockPos absolute = helper.absolutePos(SOURCE);
        net.minecraft.server.level.ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        try {
            player.setPos(absolute.getX() + 0.5D, absolute.getY() + 1.0D, absolute.getZ() + 0.5D);
            BlockState state = helper.getBlockState(SOURCE);
            net.minecraft.world.phys.BlockHitResult hit =
                new net.minecraft.world.phys.BlockHitResult(
                    net.minecraft.world.phys.Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
            require(state.useWithoutItem(helper.getLevel(), player, hit).consumesAction(),
                "normal open must consume the action");

            require(randomizable.getLootTable() == null,
                "loot table key must be cleared after normal open");
            require(player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu,
                "normal open must install a ChestMenu");
            net.minecraft.world.inventory.ChestMenu menu =
                (net.minecraft.world.inventory.ChestMenu) player.containerMenu;
            require(menu.getContainer() == container,
                "menu must back the exact source container");

            // The container is already unpacked by the normal open; contents are now observable.
            ItemStack[] generated = snapshot(container);
            boolean sawItem = false;
            for (ItemStack stack : generated) {
                if (!stack.isEmpty()) {
                    sawItem = true;
                    break;
                }
            }
            require(sawItem, "normal open must generate at least one nonempty slot");

            double known = 0.0D;
            for (ItemStack stack : generated) {
                known += ItemStackWeightAdapter.weightKg(stack);
            }
            if (known < 1.0D) {
                int empty = -1;
                for (int slot = 0; slot < container.getContainerSize(); slot++) {
                    if (container.getItem(slot).isEmpty()) {
                        empty = slot;
                        break;
                    }
                }
                require(empty >= 0, "no empty slot available for fallback copper ingot");
                ItemStack fallback = MaterialFormStacks.create(copper, "ingot", 1);
                double expectedFallback = RuleMaterialProfiles.require(copper)
                    .weight(new MaterialAmount(U));
                require(ItemStackWeightAdapter.weightKg(fallback) == expectedFallback,
                    "fallback copper ingot adapter weight must match rule profile weight");
                container.setItem(empty, fallback);
                container.setChanged();
            }

            ItemStack[] afterFill = snapshot(container);
            double total = 0.0D;
            for (ItemStack stack : afterFill) {
                total += ItemStackWeightAdapter.weightKg(stack);
            }
            long expected = (long) Math.min(65535L, total);
            require(expected > 0L, "expected reading must be positive, saw " + expected);

            CompoundTag afterNbt = helper.getBlockEntity(SOURCE)
                .saveWithoutMetadata(helper.getLevel().registryAccess()).copy();
            require(randomizable.getLootTable() == null,
                "loot table key must remain cleared after resolution");

            for (int i = 0; i < 3; i++) {
                tick(helper, sensor);
                expect(sensor, expected, 65535L);
                assertUnchanged(container, afterFill);
                require(helper.getBlockEntity(SOURCE)
                        .saveWithoutMetadata(helper.getLevel().registryAccess()).equals(afterNbt),
                    "saved NBT mutated after resolution on tick " + i);
            }
        } finally {
            player.closeContainer();
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void forwardedLootChestRemainsSealedUntilNormalOpen(GameTestHelper helper) {
        for (int relayId : new int[]{30000, 30002, 30255, 30500, 30502, 30755}) {
            runForwardedLoot(helper, Blocks.CHEST, relayId);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void forwardedLootBarrelRemainsSealedUntilNormalOpen(GameTestHelper helper) {
        for (int relayId : new int[]{30000, 30002, 30255, 30500, 30502, 30755}) {
            runForwardedLoot(helper, Blocks.BARREL, relayId);
        }
        helper.succeed();
    }

    private static void assertLootMetadataPersisted(CompoundTag saved, String phase) {
        require(saved.contains("LootTable"), "LootTable must be persisted " + phase);
        require(saved.contains("LootTableSeed"), "LootTableSeed must be persisted " + phase);
        require(saved.getString("LootTable")
                .equals(net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON.location().toString()),
            "persisted LootTable key mismatch " + phase);
        require(saved.getLong("LootTableSeed") == 602214076000L,
            "persisted LootTableSeed mismatch " + phase);
    }



    private static ItemStack[] snapshot(Container container) {
        ItemStack[] slots = new ItemStack[container.getContainerSize()];
        for (int slot = 0; slot < slots.length; slot++) {
            slots[slot] = container.getItem(slot).copy();
        }
        return slots;
    }

    private static void assertUnchanged(Container container, ItemStack[] before) {
        require(before.length == container.getContainerSize(),
            "snapshot size must match the container size");
        for (int slot = 0; slot < before.length; slot++) {
            require(ItemStack.matches(before[slot], container.getItem(slot)),
                "container slot " + slot + " changed during sampling");
        }
    }

    private static void runForwardedDoubleChest(GameTestHelper helper, int relayId) {
            net.minecraft.world.level.block.state.BlockState leftState = Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.NORTH)
                .setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.LEFT);
            net.minecraft.world.level.block.state.BlockState rightState = Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.NORTH)
                .setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.RIGHT);

            helper.setBlock(SOURCE, Blocks.AIR.defaultBlockState());
            helper.setBlock(SOURCE.east(), Blocks.AIR.defaultBlockState());

            helper.setBlock(SOURCE, leftState);
            helper.setBlock(SOURCE.east(), rightState);

            BlockState placedLeft = helper.getBlockState(SOURCE);
            BlockState placedRight = helper.getBlockState(SOURCE.east());
            require(
                placedLeft.is(Blocks.CHEST) && placedRight.is(Blocks.CHEST),
                "chest placement block type invalid");
            require(
                placedLeft.getValue(net.minecraft.world.level.block.ChestBlock.FACING) == Direction.NORTH
                    && placedLeft.getValue(net.minecraft.world.level.block.ChestBlock.TYPE) == net.minecraft.world.level.block.state.properties.ChestType.LEFT
                    && net.minecraft.world.level.block.ChestBlock.getConnectedDirection(placedLeft) == Direction.EAST,
                "left chest placement state invalid");
            require(
                placedRight.getValue(net.minecraft.world.level.block.ChestBlock.FACING) == Direction.NORTH
                    && placedRight.getValue(net.minecraft.world.level.block.ChestBlock.TYPE) == net.minecraft.world.level.block.state.properties.ChestType.RIGHT
                    && net.minecraft.world.level.block.ChestBlock.getConnectedDirection(placedRight) == Direction.WEST,
                "right chest placement state invalid");

            MachineBlockEntity relay = relay(helper, relayId);
            require(relay != null, "relay placement failed");

            Container leftContainer = (Container) helper.getBlockEntity(SOURCE);
            Container rightContainer = (Container) helper.getBlockEntity(SOURCE.east());
            require(leftContainer.getContainerSize() == 27, "left container size not 27");
            require(rightContainer.getContainerSize() == 27, "right container size not 27");

            MachineBlockEntity sensor = sensor(helper, 31004);

            long expected = (long) RuleMaterialProfiles.require(MaterialId.gt6Modern("copper")).weight(new MaterialAmount(U));
            require(expected > 0, "expected copper weight must be positive");

            leftContainer.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1));
            rightContainer.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3));
            leftContainer.setChanged();
            rightContainer.setChanged();
            ItemStack[] leftBefore = snapshot(leftContainer);
            ItemStack[] rightBefore = snapshot(rightContainer);

            // weight is local-27 based (near half only); relay.itemHandler(SOUTH) reports 54 slots
            // across the transport/container facade.
            require(relay.itemHandler(Direction.SOUTH).getSlots() == 54, "forwarded facade slot count not 54");

            int directItems = 0;
            int directStacks = 0;
            net.minecraft.world.item.ItemStack a = leftContainer.getItem(0);
            net.minecraft.world.item.ItemStack b = rightContainer.getItem(0);
            if (!a.isEmpty()) { directItems += a.getCount(); directStacks++; }
            if (!b.isEmpty()) { directItems += b.getCount(); directStacks++; }
            require(directItems == 4, "facade direct item count not 4");
            require(directStacks == 2, "facade direct stack count not 2");

            tick(helper, sensor);
            expect(sensor, 4L, 54L * leftContainer.getMaxStackSize());
            assertUnchanged(leftContainer, leftBefore);
            assertUnchanged(rightContainer, rightBefore);

            MachineBlockEntity stackSensor = sensor(helper, 31005);
            tick(helper, stackSensor);
            expect(stackSensor, 2, 54);

            MachineBlockEntity weightSensor = sensor(helper, 31011);
            tick(helper, weightSensor);
            expect(weightSensor, expected, 65535);

            leftContainer.setItem(0, ItemStack.EMPTY);
            leftContainer.setChanged();
            ItemStack[] leftEmpty = snapshot(leftContainer);
            require(leftEmpty[0].isEmpty(), "near slot not cleared");

            tick(helper, weightSensor);
            expect(weightSensor, 0L, 65535);
            assertUnchanged(leftContainer, leftEmpty);
            assertUnchanged(rightContainer, rightBefore);
        }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public static void forwardedWeightKeepsNearHalfWhileContainerFacadeCombines(GameTestHelper helper) {
        int[] relayIds = { 30000, 30002, 30255, 30500, 30502, 30755 };
        for (int relayId : relayIds) {
            runForwardedDoubleChest(helper, relayId);
        }
        helper.succeed();
    }


    private static final class HalfFixture {
            final GameTestHelper helper;
            final net.minecraft.server.level.ServerLevel level;
            final BlockPos near, far, relayPos, sensorPos;
            final net.minecraft.world.level.ChunkPos ownerChunk, farChunk;
            final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> ticket;
            boolean closed;

            HalfFixture(GameTestHelper helper, int relayId, int x) {
                this.helper = helper;
                this.level = helper.getLevel();
                this.near = new BlockPos(x, 200, 584008);
                this.far = near.east();
                this.relayPos = near.south();
                this.sensorPos = relayPos.south();
                this.ownerChunk = new net.minecraft.world.level.ChunkPos(near);
                this.farChunk = new net.minecraft.world.level.ChunkPos(far);
                this.ticket = net.minecraft.server.level.TicketType.create(
                        "b04_forwarded_half_" + relayId,
                        java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));
                require(ownerChunk.toLong() != farChunk.toLong(), "owner/far chunks must differ");
                require(!level.getForcedChunks().contains(ownerChunk.toLong()), "owner chunk already forced");
                require(!level.getForcedChunks().contains(farChunk.toLong()), "far chunk already forced");
                B04ForwardedProgressSensorLifecycleGameTests.registerCleanup(helper, this::close);
            }

            void load() {
                level.getChunkSource().addRegionTicket(ticket, ownerChunk, 0, ownerChunk);
                level.getChunkSource().addRegionTicket(ticket, farChunk, 0, farChunk);
                level.getChunk(ownerChunk.x, ownerChunk.z);
                level.getChunk(farChunk.x, farChunk.z);
            }

            void close() {
                if (closed) {
                    return;
                }
                closed = true;
                try {
                    level.getChunk(ownerChunk.x, ownerChunk.z);
                    level.getChunk(farChunk.x, farChunk.z);
                    level.setBlock(near, Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(far, Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(relayPos, Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(sensorPos, Blocks.AIR.defaultBlockState(), 3);
                } finally {
                    level.getChunkSource().removeRegionTicket(ticket, ownerChunk, 0, ownerChunk);
                    level.getChunkSource().removeRegionTicket(ticket, farChunk, 0, farChunk);
                }
            }
        }


    private static void runHalfNonFull(GameTestHelper helper, int relayId, int x) {
        HalfFixture f = new HalfFixture(helper, relayId, x);
        f.load();
        for (BlockPos p : new BlockPos[]{f.near, f.far, f.relayPos, f.sensorPos})
            require(f.level.getBlockState(p).isAir(), "expected air at " + p);

        BlockState chestState = Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.NORTH);
        f.level.setBlockAndUpdate(f.near, chestState.setValue(
                net.minecraft.world.level.block.ChestBlock.TYPE,
                net.minecraft.world.level.block.state.properties.ChestType.LEFT));
        f.level.setBlockAndUpdate(f.far, chestState.setValue(
                net.minecraft.world.level.block.ChestBlock.TYPE,
                net.minecraft.world.level.block.state.properties.ChestType.RIGHT));

        Block relay = block(relayId);
        Block sensor = block(31011);
        f.level.setBlockAndUpdate(f.relayPos, relay.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        f.level.setBlockAndUpdate(f.sensorPos, sensor.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));

        MachineBlockEntity sensorBe = (MachineBlockEntity) f.level.getBlockEntity(f.sensorPos);
        MachineBlockEntity relayBe = (MachineBlockEntity) f.level.getBlockEntity(f.relayPos);
        sensorBe.setSensorFacings(Direction.EAST, Direction.NORTH);
        sensorBe.sensorState().setAveragingLength(1);
        while (sensorBe.sensorState().mode() != org.gt6modern.core.machine.sensor.SensorMode.DISPLAY)
            sensorBe.sensorState().cycleMode();
        relayBe.extender().setFront(Direction.NORTH);
        relayBe.extender().setSecond(Direction.SOUTH);

        net.minecraft.world.level.block.entity.ChestBlockEntity nearChest =
                (net.minecraft.world.level.block.entity.ChestBlockEntity) f.level.getBlockEntity(f.near);
        net.minecraft.world.level.block.entity.ChestBlockEntity farChest =
                (net.minecraft.world.level.block.entity.ChestBlockEntity) f.level.getBlockEntity(f.far);
        require(nearChest.getContainerSize() == 27, "near chest must have 27 slots");
        require(farChest.getContainerSize() == 27, "far chest must have 27 slots");
        require(net.minecraft.world.level.block.ChestBlock.getConnectedDirection(nearChest.getBlockState()) == Direction.EAST,
                "near chest must connect EAST");

        nearChest.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1));
        farChest.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3));
        nearChest.setChanged();
        farChest.setChanged();

        CompoundTag nearNbt = nearChest.saveWithoutMetadata(f.level.registryAccess());
        CompoundTag farNbt = farChest.saveWithoutMetadata(f.level.registryAccess());

        long expected = (long) RuleMaterialProfiles.require(MaterialId.gt6Modern("copper"))
                .weight(new MaterialAmount(U));
        require(expected > 0, "expected copper weight must be positive");

        SensorRuntime runtime;
        try {
            java.lang.reflect.Field field = MachineBlockEntity.class.getDeclaredField("sensor");
            field.setAccessible(true);
            runtime = (SensorRuntime) field.get(sensorBe);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        // FULL-only fixture deliberately doesn't tick wholehost because attachments refresh
        // could load far chunk; this is the real normal production sensor runtime, not
        // Post or wholehost no-load evidence.
        runtime.tick(f.level, f.sensorPos, Direction.NORTH);
        require(runtime.sampledThisTick(), "sensor runtime must sample this tick");
        expect(sensorBe, expected, 65535);

        f.level.getChunkSource().removeRegionTicket(f.ticket, f.farChunk, 0, f.farChunk);
        observeHalfWindow(helper, f, sensorBe, relayBe, nearChest, farChest, runtime, nearNbt, farNbt, expected);
    }


    private static void observeHalfWindow(GameTestHelper helper, HalfFixture f, MachineBlockEntity sensor, MachineBlockEntity relay,
                                          net.minecraft.world.level.block.entity.ChestBlockEntity nearChest,
                                          net.minecraft.world.level.block.entity.ChestBlockEntity farChest,
                                          SensorRuntime runtime, CompoundTag nearNbt, CompoundTag farNbt, long expected) {
        final int[] observations = {0};
        helper.startSequence()
            .thenWaitUntil(() -> require(f.level.getChunkSource().getChunkNow(f.farChunk.x, f.farChunk.z) == null,
                "far not yet non-FULL"))
            .thenExecuteFor(45, () -> {
                require(f.level.getChunkSource().getChunkNow(f.farChunk.x, f.farChunk.z) == null,
                    "far chunk must remain non-FULL while absent");
                var owner = f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z);
                require(owner != null, "owner chunk must be loaded");
                require(owner.getBlockEntities().get(f.near) == nearChest,
                    "near chest must be the retained block entity instance");
                require(owner.getBlockEntities().get(f.sensorPos) == sensor,
                    "sensor must be the retained block entity instance");
                require(owner.getBlockEntities().get(f.relayPos) == relay,
                    "relay must be the retained block entity instance");
                runtime.tick(f.level, f.sensorPos, Direction.NORTH);
                require(runtime.sampledThisTick(), "runtime must sample this tick");
                expect(sensor, expected, 65535L);
                require(nearChest.saveWithoutMetadata(f.level.registryAccess()).equals(nearNbt),
                    "near chest NBT must be unchanged across the window");
                require(farChest.saveWithoutMetadata(f.level.registryAccess()).equals(farNbt),
                    "far chest NBT must be unchanged across the window");
                require(f.level.getChunkSource().getChunkNow(f.farChunk.x, f.farChunk.z) == null,
                    "far chunk must stay non-FULL");
                B04ForwardedProgressSensorLifecycleGameTests.assertNoUnknownTicket(f.level, f.farChunk);
                observations[0]++;
            })
            .thenExecute(() -> {
                require(observations[0] >= 45, "must observe at least 45 natural game ticks");
                f.level.getChunkSource().addRegionTicket(f.ticket, f.farChunk, 0, f.farChunk);
                f.level.getChunk(f.farChunk.x, f.farChunk.z);
            })
            .thenWaitUntil(() -> {
                require(f.level.getChunkSource().getChunkNow(f.farChunk.x, f.farChunk.z) != null,
                    "far chunk must become FULL after ticket");
                runtime.tick(f.level, f.sensorPos, Direction.NORTH);
                require(runtime.sampledThisTick(), "runtime must sample this tick");
                expect(sensor, expected, 65535L);
                var farChunk = f.level.getChunkSource().getChunkNow(f.farChunk.x, f.farChunk.z);
                var loadedFar = farChunk.getBlockEntities().get(f.far);
                require(loadedFar instanceof net.minecraft.world.Container, "far block entity must be a container");
                var loadedContainer = (net.minecraft.world.Container) loadedFar;
                require(loadedContainer.getItem(0).getCount() == 3, "far chest slot 0 must hold 3 items");
                require(nearChest.getItem(0).getCount() == 1, "near chest slot 0 must hold 1 item");
            })
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_forwarded_inventory_nonfull", timeoutTicks = 900)
    public static void forwardedUniversalWeightNeverLoadsOtherChestHalf(GameTestHelper helper) {
        runHalfNonFull(helper, 30255, 584015);
    }

    @GameTest(template = TEMPLATE, batch = "b04_forwarded_inventory_nonfull", timeoutTicks = 900)
    public static void forwardedInventoryWeightNeverLoadsOtherChestHalf(GameTestHelper helper) {
        runHalfNonFull(helper, 30000, 584175);
    }


    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void forwardedInventorySourceCoverKeepsBothRelayPathsHonest(GameTestHelper helper) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().entries().stream()
                .filter(e -> e.legacyClass().equals("MultiTileEntityDrawerQuad"))
                .findFirst()
                .orElseThrow(() -> new GameTestAssertException("MultiTileEntityDrawerQuad not found in catalog"));

        MachineBlockEntity source = place(helper, SOURCE, entry.legacyId());
        CatalogDrawerRuntime drawer = source.drawer();
        require(drawer != null, "drawer runtime missing at SOURCE");
        drawer.setSidedAccess(false);
        drawer.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1));
        drawer.setItem(1, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3));
        drawer.setChanged();

        IItemHandler sourceHandler = source.itemHandler(Direction.SOUTH);
        require(sourceHandler != null, "source SOUTH handler missing");
        require(sourceHandler.getSlots() == 144, "source slots expected 144 got " + sourceHandler.getSlots());
        require(sourceHandler.getSlotLimit(0) == 64, "source slot0 limit expected 64 got " + sourceHandler.getSlotLimit(0));

        int[] relayIds = { 30000, 30002, 30255, 30500, 30502, 30755 };
        int[] sensorIds = { 31004, 31005 };

        CompoundTag baselineSourceNbt = source.saveWithoutMetadata(helper.getLevel().registryAccess());

        shutter(source, true);
        require(source.itemHandler(Direction.SOUTH) == null, "source SOUTH handler should be null after shutter");
        CompoundTag shrunkNbt = source.saveWithoutMetadata(helper.getLevel().registryAccess());

        for (int r = 0; r < relayIds.length; r++) {
            MachineBlockEntity relayEntity = relay(helper, relayIds[r]);
            for (int s = 0; s < sensorIds.length; s++) {
                MachineBlockEntity liveSensor = sensor(helper, sensorIds[s]);
                long expectedValue = sensorIds[s] == 31004 ? 4L : 2L;
                long expectedMax = sensorIds[s] == 31004 ? 144L * 64L : 144L;
                tick(helper, liveSensor);
                expect(liveSensor, 0L, 0L);
            }
        }

        CompoundTag afterShutterNbt = source.saveWithoutMetadata(helper.getLevel().registryAccess());
        require(afterShutterNbt.equals(shrunkNbt), "source NBT drifted while shuttered");

        shutter(source, false);

        for (int r = 0; r < relayIds.length; r++) {
            MachineBlockEntity relayEntity = relay(helper, relayIds[r]);
            for (int s = 0; s < sensorIds.length; s++) {
                MachineBlockEntity liveSensor = sensor(helper, sensorIds[s]);
                long expectedValue = sensorIds[s] == 31004 ? 4L : 2L;
                long expectedMax = sensorIds[s] == 31004 ? 144L * 64L : 144L;
                tick(helper, liveSensor);
                expect(liveSensor, expectedValue, expectedMax);
            }
        }

        CompoundTag restoredNbt = source.saveWithoutMetadata(helper.getLevel().registryAccess());
        require(restoredNbt.equals(baselineSourceNbt), "source NBT not restored after re-opening shutter");

        helper.succeed();
    }


    private static void runCoveredFluidSource(GameTestHelper helper, int relayId, int sensorId, long divisor) {
        helper.setBlock(SOURCE, Blocks.AIR);
        helper.setBlock(SOURCE, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:transport/fluid_pipe/26604")));
        org.gt6modern.neoforge.transport.CatalogTransportBlockEntity pipe =
            (org.gt6modern.neoforge.transport.CatalogTransportBlockEntity) helper.getBlockEntity(SOURCE);
        require(pipe.definition().capacity() == 24_000_000_000L, "capacity");
        require(pipe.definition().channelCount() == 1, "channels");
        net.neoforged.neoforge.fluids.capability.IFluidHandler h = pipe.fluidHandler(Direction.SOUTH);
        require(h.getTanks() == 1 && h.getTankCapacity(0) == Integer.MAX_VALUE, "native");
        require(h.fill(new FluidStack(Fluids.WATER, 1_999_999), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE) == 1_999_999, "fill");
        MachineBlockEntity relayBe = relay(helper, relayId);
        MachineBlockEntity liveSensor = sensor(helper, sensorId);
        long exp = 1_999_999L / divisor;
        long max = ((long) Integer.MAX_VALUE) / divisor;
        CompoundTag before = pipe.saveWithoutMetadata(helper.getLevel().registryAccess());
        tick(helper, liveSensor); expect(liveSensor, exp, max);
        shutter(pipe, true);
        require(pipe.fluidHandler(Direction.SOUTH).drain(1, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE).isEmpty(), "blocked");
        require(h.getFluidInTank(0).getAmount() == 1_999_999 && h.getTankCapacity(0) == Integer.MAX_VALUE, "info");
        CompoundTag covered = pipe.saveWithoutMetadata(helper.getLevel().registryAccess());
        tick(helper, liveSensor); expect(liveSensor, exp, max);
        require(covered.equals(pipe.saveWithoutMetadata(helper.getLevel().registryAccess())), "nbt");
        shutter(relayBe, true);
        require(relayBe.fluidHandler(Direction.SOUTH) == null, "closed");
        tick(helper, liveSensor);
        if (relayId == 30255) { expect(liveSensor, exp, max); } else { expect(liveSensor, 0L, 0L); }
        require(covered.equals(pipe.saveWithoutMetadata(helper.getLevel().registryAccess())), "nbt2");
        shutter(relayBe, false); tick(helper, liveSensor); expect(liveSensor, exp, max);
        shutter(pipe, false); tick(helper, liveSensor); expect(liveSensor, exp, max);
        require(before.equals(pipe.saveWithoutMetadata(helper.getLevel().registryAccess())), "restore");
        require(h.getFluidInTank(0).getAmount() == 1_999_999, "final");
    }


    @GameTest(template = TEMPLATE, timeoutTicks = 160)
        public static void forwardedFluidSourceCoverPreservesInfoWhileRelayCoverGatesFallback(GameTestHelper helper) {
            for (int relayId : new int[]{30255, 30501}) {
                runCoveredFluidSource(helper, relayId, 31006, 1L);
                runCoveredFluidSource(helper, relayId, 31007, 1000L);
                runCoveredFluidSource(helper, relayId, 31022, 1000000L);
            }
            helper.succeed();
        }

    private static void shutter(org.gt6modern.neoforge.transport.CatalogTransportBlockEntity host, boolean closed) {
        if (closed) {
            host.attachments().install(
                org.gt6modern.core.attachment.AttachmentSide.SOUTH,
                org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment().withState(
                    org.gt6modern.core.attachment.AttachmentFields.of(
                        org.gt6modern.core.attachment.covers.ShutterCoverBehavior.MODE_FIELD,
                        "inverted")));
        } else {
            host.attachments().remove(org.gt6modern.core.attachment.AttachmentSide.SOUTH);
        }
        host.invalidateCapabilities();
    }


    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public static void directContainerBaselinesMatchInventoryAndTankRelayReadings(GameTestHelper helper) {
        int[] sensorIds = {31004, 31005, 31006, 31007, 31022};
        for (int sensorId : sensorIds) {
            helper.setBlock(SOURCE, Blocks.AIR);

            long expectedValue;
            long expectedMax;

            if (sensorId == 31004 || sensorId == 31005) {
                helper.setBlock(SOURCE, Blocks.CHEST);
                Container chest = (Container) helper.getBlockEntity(SOURCE);
                chest.setItem(0, new ItemStack(net.minecraft.world.item.Items.STONE, 64));
                chest.setItem(1, new ItemStack(net.minecraft.world.item.Items.STONE, 63));
                chest.setItem(2, new ItemStack(net.minecraft.world.item.Items.STONE, 1));
                chest.setChanged();

                expectedValue = (sensorId == 31004) ? 128L : 3L;
                expectedMax = (sensorId == 31004) ? 27L * chest.getMaxStackSize() : 27L;
            } else {
                helper.setBlock(SOURCE, block(32067));
                IFluidHandler h = helper.getLevel().getCapability(
                        Capabilities.FluidHandler.BLOCK,
                        helper.absolutePos(SOURCE),
                        Direction.SOUTH);
                FluidStack fillStack = new FluidStack(Fluids.WATER, 1999999);
                int filled = h.fill(fillStack, IFluidHandler.FluidAction.EXECUTE);
                if (filled != 1999999) {
                    throw new IllegalStateException("Expected to fill 1999999 mB of water, got " + filled);
                }

                long divisor = (sensorId == 31006) ? 1L : (sensorId == 31007) ? 1000L : 1000000L;
                expectedValue = 1999999L / divisor;
                expectedMax = h.getTankCapacity(0) / divisor;
            }

            MachineBlockEntity directSensor = place(helper, RELAY, sensorId);
            directSensor.setSensorFacings(Direction.EAST, Direction.NORTH);
            directSensor.sensorState().setAveragingLength(1);
            while (directSensor.sensorState().mode() != org.gt6modern.core.machine.sensor.SensorMode.DISPLAY) {
                directSensor.sensorState().cycleMode();
            }

            CompoundTag actualSourceNBT = helper.getBlockEntity(SOURCE).saveWithoutMetadata(helper.getLevel().registryAccess());

            MachineBlockEntity.serverTick(
                    helper.getLevel(),
                    helper.absolutePos(RELAY),
                    helper.getBlockState(RELAY),
                    directSensor);

            expect(directSensor, expectedValue, expectedMax);

            CompoundTag sourceNBTAfterDirect = helper.getBlockEntity(SOURCE).saveWithoutMetadata(helper.getLevel().registryAccess());
            if (!actualSourceNBT.equals(sourceNBTAfterDirect)) {
                throw new IllegalStateException("Source NBT changed after direct sensor tick");
            }

            helper.setBlock(RELAY, Blocks.AIR);
            MachineBlockEntity relay = relay(helper, (sensorId == 31004 || sensorId == 31005) ? 30000 : 30001);

            MachineBlockEntity forwardedSensor = sensor(helper, sensorId);
            tick(helper, forwardedSensor);

            expect(forwardedSensor, expectedValue, expectedMax);

            CompoundTag sourceNBTAfterForward = helper.getBlockEntity(SOURCE).saveWithoutMetadata(helper.getLevel().registryAccess());
            if (!actualSourceNBT.equals(sourceNBTAfterForward)) {
                throw new IllegalStateException("Source NBT changed after forwarded sensor tick");
            }
        }
        helper.succeed();
    }

}
