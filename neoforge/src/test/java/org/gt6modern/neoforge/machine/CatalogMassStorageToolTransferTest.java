// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class CatalogMassStorageToolTransferTest {

    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;

    private static CatalogMassStorageRuntime seed(
        ItemStack stack, int whole, long partial) {
        var runtime = new CatalogMassStorageRuntime(1_000_000, () -> {}, () -> true);
        runtime.insert(stack.copyWithCount(1), false);
        var tag = runtime.save(REGISTRIES);
        tag.putInt("whole", whole);
        tag.putLong("partial", partial);
        runtime.load(tag, REGISTRIES);
        return runtime;
    }

    @Test
    void formsDescribeWholePartialAndTinyIngotAndRedstone() {
        var ironWhole = MassStorageForms.toolPartialCandidate(
            new ItemStack(Items.IRON_INGOT), U).orElseThrow().stack();
        assertEquals(Items.IRON_INGOT, ironWhole.getItem());
        assertEquals(1, ironWhole.getCount());

        var ironTiny = MassStorageForms.toolPartialCandidate(
            new ItemStack(Items.IRON_INGOT), U / 36);
        assertTrue(ironTiny.isEmpty());

        var ironBlock = MassStorageForms.toolPartialCandidate(
            new ItemStack(Items.IRON_INGOT), 575 * U).orElseThrow().stack();
        var blockId = BuiltInRegistries.ITEM.getKey(ironBlock.getItem());
        assertEquals(MaterialFormKeys.formItemId("block_ingot").toString(), blockId.toString());
        assertEquals(63, ironBlock.getCount());

        var redstoneWhole = MassStorageForms.toolPartialCandidate(
            new ItemStack(Items.REDSTONE), U).orElseThrow().stack();
        assertEquals(Items.REDSTONE, redstoneWhole.getItem());
        assertEquals(1, redstoneWhole.getCount());

        var redstoneTiny = MassStorageForms.toolPartialCandidate(
            new ItemStack(Items.REDSTONE), U / 36).orElseThrow().stack();
        var rsTinyId = BuiltInRegistries.ITEM.getKey(redstoneTiny.getItem());
        assertEquals(MaterialFormKeys.formItemId("dust_div72").toString(), rsTinyId.toString());
        assertEquals(2, redstoneTiny.getCount());
    }

    @Test
    void pincersExtractPartialOnceAndFallBackToWorkOne() {
        var iron = new ItemStack(Items.IRON_INGOT);
        var runtime = seed(iron, 5, U / 4 + U / 36);
        var offered = new ArrayList<ItemStack>();
        var work = runtime.usePincers(stack -> {
            offered.add(stack.copy());
            return 1;
        });

        assertEquals(10L, work);
        assertEquals(1, offered.size());
        var offeredStack = offered.get(0);
        var offeredId = BuiltInRegistries.ITEM.getKey(offeredStack.getItem());
        assertEquals(MaterialFormKeys.formItemId("chunk_gt").toString(), offeredId.toString());
        assertEquals(1, offeredStack.getCount());
        assertEquals(5, runtime.wholeCount());
        assertEquals(U / 36, runtime.partialUnits());
        assertEquals(iron.getItem(), runtime.filterStack().getItem());

        var repeatOffers = new ArrayList<ItemStack>();
        var repeatWork = runtime.usePincers(stack -> {
            repeatOffers.add(stack.copy());
            return 1;
        });
        assertEquals(10L, repeatWork);
        assertEquals(0, repeatOffers.size());
        assertEquals(5, runtime.wholeCount());
        assertEquals(U / 36, runtime.partialUnits());

        var fresh = seed(new ItemStack(Items.IRON_INGOT), 5, 0L);
        var freshOffers = new ArrayList<ItemStack>();
        var freshWork = fresh.usePincers(stack -> {
            freshOffers.add(stack.copy());
            return 1;
        });
        assertEquals(1L, freshWork);
        assertEquals(0, freshOffers.size());
        assertEquals(5, fresh.wholeCount());
    }

    @Test
    void softHammerPlacesWholeThenPartialInOrder() {
        var iron = new ItemStack(Items.IRON_INGOT);
        var totalWhole = 8193L;
        var runtime = seed(iron, (int) totalWhole, U / 4 + U / 36);

        var order = new ArrayList<String>();
        var wholeOffers = new ArrayList<Integer>();
        var partialOffers = new ArrayList<Integer>();

        var work = runtime.useSoftHammer(
            stack -> {
                order.add("W");
                wholeOffers.add(stack.getCount());
                return stack.getCount();
            },
            stack -> {
                order.add("P");
                partialOffers.add(stack.getCount());
                return stack.getCount();
            });

        assertEquals(2000L, work);

        assertEquals(130, order.size());
        for (int i = 0; i <= 127; i++) {
            assertEquals("W", order.get(i), "order " + i);
        }
        assertEquals("P", order.get(128));
        assertEquals("W", order.get(129));

        assertEquals(129, wholeOffers.size());
        for (int i = 0; i <= 127; i++) {
            assertEquals(64, wholeOffers.get(i), "whole offer " + i);
        }
        assertEquals(1, wholeOffers.get(128), "trailing whole offer");

        assertEquals(1, partialOffers.size());
        assertEquals(1, partialOffers.get(0));

        assertEquals(0, runtime.wholeCount());
        assertEquals(U / 36, runtime.partialUnits());
        assertEquals(iron.getItem(), runtime.filterStack().getItem());

        long summed = 0L;
        for (int c : wholeOffers) {
            summed += c;
        }
        assertEquals(totalWhole, summed);
    }

    @Test
    void nativeMaxOneTemplateIsBoundAndDrainedWithoutGlobalStackDefaults() {
        var stone = new ItemStack(Items.STONE);
        stone.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 1);
        stone.set(
            net.minecraft.core.component.DataComponents.CUSTOM_NAME,
            net.minecraft.network.chat.Component.literal("bound-single"));
        var template = stone.copyWithCount(1);

        var runtime = seed(template, 130, 0L);

        var offered = new ArrayList<ItemStack>();
        var firstWork = runtime.useSoftHammer(
            stack -> {
                offered.add(stack.copy());
                return stack.getCount();
            },
            stack -> {
                offered.add(stack.copy());
                return stack.getCount();
            });

        assertEquals(2000L, firstWork);
        assertEquals(128, offered.size());
        for (var s : offered) {
            assertEquals(1, s.getCount());
            assertEquals(1, s.get(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE));
            assertEquals(
                net.minecraft.network.chat.Component.literal("bound-single"),
                s.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME));
        }
        assertEquals(2, runtime.wholeCount());
        assertEquals(template.getItem(), runtime.filterStack().getItem());

        var second = new ArrayList<ItemStack>();
        var secondWork = runtime.useSoftHammer(
            stack -> {
                second.add(stack.copy());
                return stack.getCount();
            },
            stack -> {
                second.add(stack.copy());
                return stack.getCount();
            });

        assertEquals(2000L, secondWork);
        assertEquals(2, second.size());
        for (var s : second) {
            assertEquals(1, s.getCount());
            assertEquals(1, s.get(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE));
        }
        assertEquals(0, runtime.wholeCount());
        assertTrue(runtime.filterStack().isEmpty());
        assertEquals(
            64, new ItemStack(Items.STONE).getMaxStackSize());
    }

    @Test
    void partialActualOfferGuardBusyDirtyAndRejection() {
        var changed = new java.util.concurrent.atomic.AtomicInteger();
        var active = new java.util.concurrent.atomic.AtomicBoolean(true);
        var runtime = new CatalogMassStorageRuntime(
            1_000_000, changed::incrementAndGet, active::get);

        var seededStack = new ItemStack(Items.IRON_INGOT);
        var seeder = seed(seededStack, 5, U / 2 + U / 36);
        runtime.load(seeder.save(REGISTRIES), REGISTRIES);
        changed.set(0);

        var offered = new ArrayList<ItemStack>();
        var work = runtime.usePincers(stack -> {
            assertFalse(runtime.canUseTools());
            assertTrue(runtime.extract(1, true).isEmpty());
            assertEquals(
                0L,
                runtime.usePincers(inner -> {
                    throw new AssertionError("nested callback must not run");
                }));
            offered.add(stack.copy());
            return 1;
        });

        assertEquals(10L, work);
        assertEquals(1, offered.size());
        assertEquals(
            MaterialFormKeys.formItemId("chunk_gt").toString(),
            BuiltInRegistries.ITEM.getKey(offered.get(0).getItem()).toString());
        assertEquals(2, offered.get(0).getCount());
        assertEquals(5, runtime.wholeCount());
        assertEquals(U / 4 + U / 36, runtime.partialUnits());
        assertEquals(1, changed.get());
        assertTrue(runtime.canUseTools());

        var before = runtime.save(REGISTRIES).copy();
        var counterBefore = changed.get();

        org.junit.jupiter.api.Assertions.assertThrows(
            IllegalStateException.class,
            () -> runtime.usePincers(stack -> -1));

        assertEquals(before, runtime.save(REGISTRIES));
        assertEquals(counterBefore, changed.get());
        assertTrue(runtime.canUseTools());

        var counterBefore2 = changed.get();
        org.junit.jupiter.api.Assertions.assertThrows(
            IllegalStateException.class,
            () -> runtime.usePincers(stack -> 2));
        assertEquals(before, runtime.save(REGISTRIES));
        assertEquals(counterBefore2, changed.get());

        var zeroOffered = new ArrayList<ItemStack>();
        var zeroWork = runtime.usePincers(stack -> {
            zeroOffered.add(stack.copy());
            return 0;
        });
        assertEquals(10L, zeroWork);
        assertEquals(1, zeroOffered.size());
        assertEquals(before, runtime.save(REGISTRIES));
        assertEquals(counterBefore2, changed.get());

        runtime.setMode(org.gt6modern.core.machine.storage.MassStorageState.MODE_SEALED);
        var sealedBefore = runtime.save(REGISTRIES).copy();
        var sealedCounter = changed.get();
        assertEquals(0L, runtime.usePincers(stack -> {
            throw new AssertionError("sealed pincer callback must not run");
        }));
        assertEquals(0L, runtime.useSoftHammer(
            stack -> {
                throw new AssertionError("sealed hammer whole callback must not run");
            },
            stack -> {
                throw new AssertionError("sealed hammer partial callback must not run");
            }));
        assertEquals(sealedBefore, runtime.save(REGISTRIES));
        assertEquals(sealedCounter, changed.get());

        runtime.setMode(0);
        active.set(false);
        var inactiveCounter = changed.get();
        assertEquals(0L, runtime.usePincers(stack -> {
            throw new AssertionError("inactive pincer callback must not run");
        }));
        assertEquals(0L, runtime.useSoftHammer(
            stack -> {
                throw new AssertionError("inactive hammer whole callback must not run");
            },
            stack -> {
                throw new AssertionError("inactive hammer partial callback must not run");
            }));
        assertEquals(before, runtime.save(REGISTRIES));
        assertEquals(inactiveCounter, changed.get());
    }

}
