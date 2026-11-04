// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.serialization.MapCodec;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.gt6modern.core.energy.CompleteEnergyCatalog;
import org.gt6modern.core.energy.PacketEnergyBuffer;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.PacketEnergyCapabilityAdapter;

/** Native-test-only endpoint, using the production whole-packet buffer and capability adapter.
 * The old 9145 receiver is now a fluid-fuelled motor, not an RU input. This fixture keeps
 * the original 4096-RU boundary without depending on an unrelated catalogue placeholder.
 */
@EventBusSubscriber(modid = "gt6modern")
public final class HandCrankRuReceiver {
    private static final ResourceLocation ID = ResourceLocation.parse("gt6modern_test:hand_crank_ru_receiver");
    private static ReceiverBlock block;
    private static BlockEntityType<Receiver> type;

    private HandCrankRuReceiver() { }

    private static boolean enabled() {
        return !FMLLoader.isProduction() && (Boolean.getBoolean("neoforge.gameTestServer")
            || Boolean.getBoolean("neoforge.enableGameTest"));
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        if (!enabled()) return;
        event.register(Registries.BLOCK, helper -> {
            block = new ReceiverBlock(BlockBehaviour.Properties.of());
            helper.register(ID, block);
        });
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> {
            type = new BlockEntityType<>(Receiver::new, Set.of(block), null);
            helper.register(ID, type);
        });
    }

    @SubscribeEvent
    public static void capabilities(RegisterCapabilitiesEvent event) {
        if (enabled()) event.registerBlockEntity(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            type, (receiver, side) -> receiver.handler);
    }

    public static void place(GameTestHelper helper, BlockPos pos) {
        if (block == null) throw new GameTestAssertException("hand-crank RU fixture is not registered");
        helper.setBlock(pos, block.defaultBlockState());
    }

    public static PacketEnergySnapshot snapshot(GameTestHelper helper, BlockPos pos) {
        var entity = helper.getBlockEntity(pos);
        if (!(entity instanceof Receiver receiver)) {
            throw new GameTestAssertException("expected hand-crank RU fixture at " + pos + ", got " + entity);
        }
        return receiver.buffer.snapshot();
    }

    private static final class ReceiverBlock extends BaseEntityBlock {
        private static final MapCodec<ReceiverBlock> CODEC = simpleCodec(ReceiverBlock::new);
        private ReceiverBlock(BlockBehaviour.Properties properties) { super(properties); }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Receiver(pos, state);
        }
    }

    /** No ticker or persistence: each test observes only the pulses delivered during that test. */
    private static final class Receiver extends BlockEntity {
        private final PacketEnergyBuffer buffer = new PacketEnergyBuffer(
            CompleteEnergyCatalog.loadDefault().require(StarterEnergyTypes.KINETIC_ROTATION),
            1, 4096, 4096, 4096);
        private final PacketEnergyCapabilityAdapter handler = new PacketEnergyCapabilityAdapter(buffer, this::setChanged);
        private Receiver(BlockPos pos, BlockState state) { super(type, pos, state); }
    }
}
