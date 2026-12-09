package dev.bloodysever;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Network {
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(new ResourceLocation(BloodySever.ID,"main"),()->"1","1"::equals,"1"::equals);
    public static void init() {
        CHANNEL.messageBuilder(State.class,0,NetworkDirection.PLAY_TO_CLIENT)
            .encoder(State::encode).decoder(State::decode).consumerMainThread(State::handle).add();
    }
    public static void sync(LivingEntity e) { CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->e),new State(e.getId(),e.getUUID(),Wounds.mask(e))); }
    public static void syncTo(LivingEntity e,ServerPlayer p) { CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new State(e.getId(),e.getUUID(),Wounds.mask(e))); }
    public record State(int id,java.util.UUID uuid,int mask) {
        static void encode(State s,FriendlyByteBuf b) { b.writeVarInt(s.id);b.writeUUID(s.uuid);b.writeVarInt(s.mask); }
        static State decode(FriendlyByteBuf b) { return new State(b.readVarInt(),b.readUUID(),b.readVarInt()&31); }
        static void handle(State s,Supplier<NetworkEvent.Context> ctx) {
            // This packet is registered PLAY_TO_CLIENT only; the client class is
            // resolved only when handling it, keeping dedicated servers clean.
            dev.bloodysever.client.ClientState.receive(s);
            ctx.get().setPacketHandled(true);
        }
    }
}

