package org.gt6modern.neoforge.machine;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.machine.storage.MassStorageState;
class MassStorageDisplaySyncTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    @Test
    void diamondCount64Original() {
        ItemStack original = new ItemStack(Items.DIAMOND, 64);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("named"));
        MassStorageDisplayState projection = new MassStorageDisplayState(original, 7, false);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("other"));
        assertEquals(Component.literal("other"), original.get(DataComponents.CUSTOM_NAME));
        assertEquals(Component.literal("named"), projection.filterStack().get(DataComponents.CUSTOM_NAME));
        assertEquals(1, projection.filterStack().getCount());
        ItemStack leaked = projection.filterStack();
        leaked.set(DataComponents.CUSTOM_NAME, Component.literal("third"));
        assertTrue(projection.filterStack().get(DataComponents.CUSTOM_NAME).getString().equals("named"));
        assertEquals(7, projection.whole());
        assertFalse(projection.sealed());

        ItemStack expected = new ItemStack(Items.DIAMOND);
        expected.set(DataComponents.CUSTOM_NAME, Component.literal("named"));
        MassStorageDisplayState expectedState = new MassStorageDisplayState(expected, 7, false);
        assertEquals(expectedState, projection);
        assertEquals(expectedState.hashCode(), projection.hashCode());

        ItemStack unnamed = new ItemStack(Items.DIAMOND);
        MassStorageDisplayState unnamedState = new MassStorageDisplayState(unnamed, 7, false);
        assertNotEquals(unnamedState, projection);
    }

    @Test
    void roundtrip() {
        ItemStack named = new ItemStack(Items.DIAMOND, 32);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("named"));
        MassStorageDisplayState[] states = {
            new MassStorageDisplayState(ItemStack.EMPTY, 0, false),
            new MassStorageDisplayState(named, 0, true),
            new MassStorageDisplayState(named, Integer.MAX_VALUE, true)
        };
        for (MassStorageDisplayState state : states) {
            CompoundTag tag = state.save(REGISTRIES);
            assertEquals(1, tag.getInt("schema"));
        assertTrue(tag.contains("schema", Tag.TAG_INT));
        assertFalse(tag.contains("partial"));
        assertFalse(tag.contains("units"));
        assertFalse(tag.contains("capacity"));
        assertFalse(tag.contains("mode"));
            ItemStack decodedStack = tag.contains("filter") ? ItemStack.parse(REGISTRIES, tag.getCompound("filter")).orElseThrow() : ItemStack.EMPTY;
            if (!state.filterStack().isEmpty()) {
                assertEquals(state.filterStack().get(DataComponents.CUSTOM_NAME), decodedStack.get(DataComponents.CUSTOM_NAME));
                CompoundTag trimmed = tag.copy();
                trimmed.getCompound("filter").remove("count");
                MassStorageDisplayState decoded = MassStorageDisplayState.load(trimmed, REGISTRIES);
                assertEquals(1, decoded.filterStack().getCount());
                assertEquals(state, decoded);
            } else {
                assertFalse(tag.contains("filter"));
            }
            assertEquals(state, MassStorageDisplayState.load(tag, REGISTRIES));
        }
    }

    @Test
    void captureChangesOnlyVisibleState() {
        CatalogMassStorageRuntime runtime =
                new CatalogMassStorageRuntime(64, () -> {}, () -> true);
        ItemStack iron = new ItemStack(Items.IRON_INGOT, 1);
        runtime.insert(iron, false);
        CompoundTag save = runtime.save(REGISTRIES);

        CompoundTag authoritative = save.copy();
        MassStorageDisplayState first = MassStorageDisplayState.capture(runtime);

        assertEquals(authoritative, runtime.save(REGISTRIES));
        assertEquals(1, first.whole());

        runtime.setMode(MassStorageState.MODE_AUTO_OUTPUT | MassStorageState.MODE_OVERFLOW | MassStorageState.MODE_RESET_FILTER);
        assertEquals(first, MassStorageDisplayState.capture(runtime));
        assertEquals(authoritative, save);

        CompoundTag loaded = authoritative.copy();
        loaded.putInt("whole", 1);
        loaded.putLong("partial", 1L);
        CatalogMassStorageRuntime reloaded =
                new CatalogMassStorageRuntime(64, () -> {}, () -> true);
        reloaded.load(loaded, REGISTRIES);

        assertEquals(1, reloaded.partialUnits());
        assertEquals(first, MassStorageDisplayState.capture(reloaded));
        assertEquals(authoritative, save);

        loaded.putInt("whole", 2);
        reloaded.load(loaded, REGISTRIES);
        MassStorageDisplayState second = MassStorageDisplayState.capture(reloaded);
        assertNotEquals(first, second);
        assertEquals(2, second.whole());

        reloaded.setMode(MassStorageState.MODE_SEALED | MassStorageState.MODE_AUTO_OUTPUT | MassStorageState.MODE_OVERFLOW);
        assertTrue(MassStorageDisplayState.capture(reloaded).sealed());
        assertEquals(1, first.whole());
        assertEquals(authoritative, save);
    }
    @Test
    void hostProjectionRoundtrip() {
        net.minecraft.world.level.block.Block block = org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks()
                .get(net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/6996")).get();
        MachineBlockEntity source = (MachineBlockEntity)
                ((net.minecraft.world.level.block.EntityBlock) block)
                        .newBlockEntity(net.minecraft.core.BlockPos.ZERO, block.defaultBlockState());
        MachineBlockEntity mirror = (MachineBlockEntity)
                ((net.minecraft.world.level.block.EntityBlock) block)
                        .newBlockEntity(net.minecraft.core.BlockPos.ZERO, block.defaultBlockState());

        CatalogMassStorageRuntime rt = new CatalogMassStorageRuntime(
                source.massStorage().capacity(), () -> {}, () -> true);


        ItemStack iron7 = new ItemStack(Items.IRON_INGOT, 7);
        iron7.set(DataComponents.CUSTOM_NAME, Component.literal("namedIRON7"));
        rt.insert(iron7, false);
        rt.setMode(MassStorageState.MODE_SEALED | MassStorageState.MODE_OVERFLOW);
        CompoundTag tag = rt.save(REGISTRIES);
        source.massStorage().load(tag, REGISTRIES);

        CompoundTag beforeQuery = source.massStorage().save(REGISTRIES);
        CompoundTag sourceTag = source.getUpdateTag(REGISTRIES);
        assertEquals(beforeQuery, source.massStorage().save(REGISTRIES));
        mirror.handleUpdateTag(sourceTag, REGISTRIES);
        MassStorageDisplayState projection = mirror.massStorageDisplay();

        assertEquals(7, projection.whole());
        assertEquals("namedIRON7", projection.filterStack().get(DataComponents.CUSTOM_NAME).getString());
        assertEquals(0, mirror.massStorage().wholeCount());
        assertEquals(ItemStack.EMPTY, mirror.massStorage().filterStack());

        // Reuse captureChangesOnlyVisibleState's plain-iron fixture: named filters have no material units.
        CatalogMassStorageRuntime plain = new CatalogMassStorageRuntime(
                source.massStorage().capacity(), () -> {}, () -> true);
        plain.insert(new ItemStack(Items.IRON_INGOT, 1), false);
        CompoundTag plainTag = plain.save(REGISTRIES);
        source.massStorage().load(plainTag, REGISTRIES);
        CompoundTag plainBefore = source.getUpdateTag(REGISTRIES);
        CompoundTag partial = plainTag.copy();
        partial.putLong("partial", 1L);
        source.massStorage().load(partial, REGISTRIES);
        assertEquals(plainBefore, source.getUpdateTag(REGISTRIES));
        assertEquals(1L, source.massStorage().partialUnits());

        CompoundTag whole8 = partial.copy();
        whole8.putInt("whole", 8);
        source.massStorage().load(whole8, REGISTRIES);
        assertNotEquals(plainBefore, source.getUpdateTag(REGISTRIES));
        mirror.handleUpdateTag(source.getUpdateTag(REGISTRIES), REGISTRIES);
        assertEquals(8, mirror.massStorageDisplay().whole());
        assertEquals(0, mirror.massStorage().wholeCount());
    }

    @Test
    void massStorageTooltipCapacityForAllEntries() {
        int count = 0;
        for (org.gt6modern.core.machine.MachineCatalogEntry entry : org.gt6modern.core.machine.MachineCatalog.loadDefault().entries()) {
            if (!CatalogMassStorageRuntime.handles(entry)) {
                continue;
            }
            net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                    net.minecraft.resources.ResourceLocation.parse(entry.id().toString())));
            java.util.List<net.minecraft.network.chat.Component> tooltip = new java.util.ArrayList<>();
            ((MachineBlockItem) stack.getItem()).appendHoverText(stack, net.minecraft.world.item.Item.TooltipContext.EMPTY, tooltip,
                net.minecraft.world.item.TooltipFlag.NORMAL);
            int capacity = CatalogMassStorageRuntime.capacityFor(entry);
            int capacityLines = 0;
            boolean contentsLine = false;
            for (net.minecraft.network.chat.Component line : tooltip) {
                if (line.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc) {
                    if ("tooltip.gt6modern.mass_storage.capacity".equals(tc.getKey())) {
                        capacityLines++;
                        Object[] args = tc.getArgs();
                        org.junit.jupiter.api.Assertions.assertEquals(1, args.length);
                        org.junit.jupiter.api.Assertions.assertEquals(capacity, args[0]);
                    }
                    if ("message.gt6modern.mass_storage.contains".equals(tc.getKey())) {
                        contentsLine = true;
                    }
                }
            }
            org.junit.jupiter.api.Assertions.assertEquals(1, capacityLines,
                "capacity tooltip line for " + entry.id());
            org.junit.jupiter.api.Assertions.assertFalse(contentsLine,
                "unexpected contents line for " + entry.id());
            count++;
        }
        org.junit.jupiter.api.Assertions.assertEquals(19, count);
    }


    @Test
    void portableTooltipKeepsNamedContents() {
        org.gt6modern.core.machine.MachineCatalogEntry entry =
                org.gt6modern.core.machine.MachineCatalog.loadDefault().entries().stream()
                        .filter(org.gt6modern.neoforge.machine.CatalogMassStorageRuntime::handles)
                        .findFirst()
                        .orElseThrow();
        net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .get(net.minecraft.resources.ResourceLocation.parse(entry.id().toString()));
        MachineBlockItem machineItem = (MachineBlockItem) item;
        CatalogMassStorageRuntime runtime = new CatalogMassStorageRuntime(
                CatalogMassStorageRuntime.capacityFor(entry), () -> {
        }, () -> true);
        ItemStack named = new ItemStack(item, 7);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("named"));
        runtime.insert(named, false);
        runtime.setMode(org.gt6modern.core.machine.storage.MassStorageState.MODE_SEALED);
        ItemStack valid = new ItemStack(item);
        java.util.List<ItemStack> decorated = MassStoragePortable.decorateDrops(
                java.util.List.of(valid), item, entry, runtime.save(REGISTRIES));
        ItemStack decoratedStack = decorated.get(0);
        ItemStack before = decoratedStack.copy();
        java.util.List<net.minecraft.network.chat.Component> lines = new java.util.ArrayList<>();
        machineItem.appendHoverText(decoratedStack,
                net.minecraft.world.item.Item.TooltipContext.of(REGISTRIES), lines,
                net.minecraft.world.item.TooltipFlag.NORMAL);

        net.minecraft.network.chat.contents.TranslatableContents contains =
                (net.minecraft.network.chat.contents.TranslatableContents) lines.get(0).getContents();
        net.minecraft.network.chat.contents.TranslatableContents capacity =
                (net.minecraft.network.chat.contents.TranslatableContents) lines.get(1).getContents();
        assertEquals("message.gt6modern.mass_storage.contains", contains.getKey());
        assertEquals("tooltip.gt6modern.mass_storage.capacity", capacity.getKey());
        assertEquals(7, contains.getArgs()[0]);
        assertEquals(named.getHoverName(), contains.getArgs()[1]);
        assertEquals(CatalogMassStorageRuntime.capacityFor(entry), capacity.getArgs()[0]);
        assertEquals(2, lines.size());
        assertTrue(ItemStack.matches(before, decoratedStack));
    }

}
