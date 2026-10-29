// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.EnderGarbageFluidPool;
import static org.gt6modern.neoforge.transport.B04FluidPipeContactGameTests.*;
import static org.gt6modern.neoforge.transport.B04FluidPipeGasLeakGameTests.quantity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FluidPipeRemovalGameTests {
    static FluidStack water(int amount, String name) {
        var stack = new FluidStack(Fluids.WATER, amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static void remove(GameTestHelper h, int id, String neighbor) {
        var level = h.getLevel(); var pos = h.absolutePos(new BlockPos(2,2,2));
        var pipe = place(h,id,pos); var runtime = pipe.fluidPipeRuntime();
        var pool = EnderGarbageFluidPool.get(level);
        int channels = runtime.tanks.length;
        var identities = new FluidStack[channels]; var before = new long[channels];
        for (int i=0;i<channels;i++) {
            identities[i]=water(40,"removal-"+id+"-"+neighbor+"-"+i);
            before[i]=quantity(pool,identities[i]);
        }
        CatalogTransportBlockEntity receiver = null;
        if (neighbor.equals("partial")) {
            receiver = place(h,26000,pos.east());
            fill(receiver,identities[0].copyWithAmount((int)receiver.fluidPipeRuntime().tanks[0].capacity()-7));
        } else if (neighbor.equals("bin")) {
            level.setBlock(pos.east(),BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/storage_item/32709")).defaultBlockState(),3);
        }
        for (var stack : identities) fill(pipe,stack);
        var cookie=net.minecraft.server.network.CommonListenerCookie.createInitial(
            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"removal-player"),false);
        var player=new net.minecraft.server.level.ServerPlayer(level.getServer(),level,cookie.gameProfile(),cookie.clientInformation());
        var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection,player,cookie);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5);
        try {
            require(!player.isCreative(),"actual survival player");
            require(player.gameMode.destroyBlock(pos),"player removal dispatched");
            require(level.getBlockEntity(pos)==null && pipe.isRemoved(),"world host actually removed");
            for(int i=0;i<channels;i++) {
                long diverted=neighbor.equals("partial")&&i==0?7:0;
                require(quantity(pool,identities[i])-before[i]==40-diverted,"exact remainder deposited channel "+i);
                require(runtime.tanks[i].storedAmount()==0,"old channel emptied once");
            }
            if(receiver!=null) require(receiver.fluidPipeRuntime().tanks[0].storedAmount()==receiver.fluidPipeRuntime().tanks[0].capacity(),"partial receiver filled first");
            require(runtime.flushOnRemoval(level,pipe)==0,"stale removal cannot credit again");
            player.gameMode.destroyBlock(pos);
            require(level.getBlockState(pos).isAir(),"second removal leaves air unchanged");
            var restored=EnderGarbageFluidPool.load(pool.save(new CompoundTag(),level.registryAccess()),level.registryAccess());
            for(int i=0;i<channels;i++) {
                long expected=before[i]+40-(neighbor.equals("partial")&&i==0?7:0);
                require(quantity(pool,identities[i])==expected,"repeated removal gives no extra credit");
                require(quantity(restored,identities[i])==expected,"pool save/load preserves full component amount");
            }
        } finally {
            player.connection.disconnect(Component.literal("removal test complete"));
        }
        h.succeed();
    }
    @GameTest(template=TEMPLATE) public static void removalSingleChannelNoNeighbor(GameTestHelper h){remove(h,26000,"none");}
    @GameTest(template=TEMPLATE) public static void removalFourChannelsNoNeighbor(GameTestHelper h){remove(h,26005,"none");}
    @GameTest(template=TEMPLATE) public static void removalNineChannelsNoNeighbor(GameTestHelper h){remove(h,26006,"none");}
    @GameTest(template=TEMPLATE) public static void removalPartialNeighborBeforeRecovery(GameTestHelper h){remove(h,26000,"partial");}
    @GameTest(template=TEMPLATE) public static void removalNeighborGarbageBinConserves(GameTestHelper h){remove(h,26000,"bin");}
}
