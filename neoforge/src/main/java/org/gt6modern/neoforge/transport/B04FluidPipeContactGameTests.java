// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FluidPipeContactGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    static CatalogTransportBlockEntity place(GameTestHelper h, int id, BlockPos pos) {
        var entry = CompleteTransportCatalog.loadDefault().byLegacyId(id).orElseThrow();
        var block = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
        h.getLevel().setBlock(pos, block.defaultBlockState(), 3);
        return (CatalogTransportBlockEntity) h.getLevel().getBlockEntity(pos);
    }
    static FluidStack fluid(CatalogTransportBlockEntity pipe, boolean cold) {
        if (!cold) return new FluidStack(Gt6Fluids.STEAM.get(), 100);
        return Gt6Fluids.catalog().entries().stream()
            .filter(e -> e.temperatureKelvin() < 260)
            .map(e -> new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(e.id().toString())), 100))
            .filter(s -> pipe.fluidHandler(Direction.UP).fill(s, IFluidHandler.FluidAction.SIMULATE) == 100)
            .findFirst().orElseThrow(() -> new AssertionError("No actual accepted cold catalog fluid"));
    }
    static void fill(CatalogTransportBlockEntity pipe, FluidStack fluid) {
        require(pipe.fluidHandler(Direction.UP).fill(fluid, IFluidHandler.FluidAction.EXECUTE) == fluid.getAmount(), "paid fluid fill");
    }
    static Cow cow(GameTestHelper h, BlockPos pos) {
        Cow cow = EntityType.COW.create(h.getLevel());
        require(cow != null, "cow exists");
        cow.setNoAi(true); cow.setNoGravity(true);
        cow.setPos(pos.getX() + 1.6, pos.getY() + .8, pos.getZ() + .5);
        require(h.getLevel().addFreshEntity(cow), "cow spawned");
        return cow;
    }
    static void enter(Cow cow) {
        // Engine movement and subsequent normal entity ticks invoke block callbacks.
        // The cow is above the tiny pipe's collision core, but inside its block cell.
        cow.move(MoverType.SELF, new Vec3(-1.1, 0, 0));
    }
    static void suit(Cow cow, String family) {
        var slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        var parts = new String[]{"head", "chest", "legs", "boots"};
        for (int i = 0; i < slots.length; i++) {
            ItemStack item = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_armor_hazmat_" + family + "_" + parts[i])));
            require(!item.isEmpty(), "actual armor exists"); cow.setItemSlot(slots[i], item);
        }
    }
    static void require(boolean ok, String message) {
        if (!ok) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
    }
    static float expected(long k) {
        return k > 320 ? Math.max(1, Math.min(5, (k - 300) / 50F)) : Math.max(1, Math.min(5, (270 - k) / 25F));
    }
    static void contact(GameTestHelper h, boolean cold, String protection, int id) {
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        var pipe = place(h, id, pos);
        fill(pipe, fluid(pipe, cold));
        var cow = cow(h, pos);
        if (protection.equals("heat") || protection.equals("frost") || protection.equals("universal") || protection.equals("partial") || protection.equals("mixed")) {
            suit(cow, protection.equals("partial") || protection.equals("mixed") ? (cold ? "frost" : "heat") : protection);
            if (protection.equals("mixed")) cow.setItemSlot(EquipmentSlot.CHEST, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_armor_hazmat_universal_chest"))));
            if (protection.equals("partial")) cow.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        }
        if (protection.equals("resistance")) cow.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 200));
        h.startSequence().thenIdle(3).thenExecute(() -> {
            long k = GameTestAssertions.present(pipe.fluidPipeTemperatureReading(), "B04FluidPipeContactGameTests.java:85: pipe.fluidPipeTemperatureReading()").value();
            require(cold ? k < 260 : k == 373, "real thermal observation");
            enter(cow);
        }).thenIdle(2).thenExecute(() -> {
            boolean protectedContact = !protection.equals("none") && !protection.equals("partial") || !pipe.definition().hasFlag("CONTACT_DAMAGE");
            float lost = cow.getMaxHealth() - cow.getHealth();
            require(protectedContact ? lost == 0 : lost > 0, "contact protection/damage: " + protection + " lost=" + lost);
            if (!protectedContact && protection.equals("none")) require(Math.abs(lost - expected(GameTestAssertions.present(pipe.fluidPipeTemperatureReading(), "B04FluidPipeContactGameTests.java:92: pipe.fluidPipeTemperatureReading()").value())) < .001, "actual contact magnitude " + lost);
            require(pipe.fluidHandler(Direction.UP).getFluidInTank(0).getAmount() == 100, "contact preserves fluid");
            cow.discard();
        }).thenSucceed();
    }
    @GameTest(template = TEMPLATE) public static void hotMovementContact(GameTestHelper h) { contact(h, false, "none", 26100); }
    @GameTest(template = TEMPLATE) public static void coldMovementContact(GameTestHelper h) { contact(h, true, "none", 26100); }
    @GameTest(template = TEMPLATE) public static void heatSuitContact(GameTestHelper h) { contact(h, false, "heat", 26100); }
    @GameTest(template = TEMPLATE) public static void frostSuitContact(GameTestHelper h) { contact(h, true, "frost", 26100); }
    @GameTest(template = TEMPLATE) public static void universalSuitContact(GameTestHelper h) { contact(h, true, "universal", 26100); }
    @GameTest(template = TEMPLATE) public static void partialSuitContact(GameTestHelper h) { contact(h, false, "partial", 26100); }
    @GameTest(template = TEMPLATE) public static void fireResistanceContact(GameTestHelper h) { contact(h, false, "resistance", 26100); }
    @GameTest(template = TEMPLATE) public static void mixedSuitContact(GameTestHelper h) { contact(h, false, "mixed", 26100); }
    @GameTest(template = TEMPLATE) public static void partialFrostSuitContact(GameTestHelper h) { contact(h, true, "partial", 26100); }
    @GameTest(template = TEMPLATE, timeoutTicks = 180)
    public static void serverPlayerSurvivalAndCreativeContact(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        var pipe = place(h, 26100, pos);
        fill(pipe, fluid(pipe, false));
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "contact-player"), false);
        var player = new net.minecraft.server.level.ServerPlayer(h.getLevel().getServer(), h.getLevel(),
            cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        // Actual ServerPlayer with simulated connection, not MP01 or the always-creative helper.
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setNoGravity(true);
        player.setPos(pos.getX()+1.6, pos.getY()+.8, pos.getZ()+.5);
        h.startSequence().thenIdle(65).thenExecute(() -> {
            require(!player.isCreative() && !player.getAbilities().invulnerable, "actual survival actor after spawn immunity");
            player.move(MoverType.SELF, new Vec3(-1.1,0,0));
        }).thenIdle(2).thenExecute(() -> {
            require(player.getHealth() < player.getMaxHealth(), "survival player contact damages");
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            player.setHealth(player.getMaxHealth()); player.invulnerableTime=0;
            pipe.fluidPipeRuntime().entityInside(pipe, player);
            require(player.getHealth() == player.getMaxHealth(), "creative contact immune");
            player.connection.disconnect(net.minecraft.network.chat.Component.literal("contact test complete"));
        }).thenSucceed();
    }
    @GameTest(template = TEMPLATE) public static void nonContactIronwood(GameTestHelper h) { contact(h, false, "none", 26080); }
}
