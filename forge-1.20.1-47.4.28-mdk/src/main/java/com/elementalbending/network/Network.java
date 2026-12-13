package com.elementalbending.network;

import com.elementalbending.ElementalBending;
import com.elementalbending.client.ClientAnimations;
import com.elementalbending.common.BendingManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.UUID;
import java.util.function.Supplier;

public final class Network {
    private static final String VERSION = "1";
    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ElementalBending.MODID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private Network() {}

    public static void register() {
        int id = 0;
        CH.registerMessage(id++, CastPacket.class, CastPacket::encode, CastPacket::decode, CastPacket::handle);
        CH.registerMessage(id++, AnimPacket.class, AnimPacket::encode, AnimPacket::decode, AnimPacket::handle);
    }

    /** Cliente -> servidor: "usa esta habilidad". */
    public record CastPacket(int element, int ability) {
        public void encode(FriendlyByteBuf b) {
            b.writeVarInt(element);
            b.writeVarInt(ability);
        }

        public static CastPacket decode(FriendlyByteBuf b) {
            return new CastPacket(b.readVarInt(), b.readVarInt());
        }

        public static void handle(CastPacket m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null) BendingManager.cast(p, m.element, m.ability);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Servidor -> clientes: "este jugador empieza esta animacion". */
    public record AnimPacket(UUID player, int element, int ability) {
        public void encode(FriendlyByteBuf b) {
            b.writeUUID(player);
            b.writeVarInt(element);
            b.writeVarInt(ability);
        }

        public static AnimPacket decode(FriendlyByteBuf b) {
            return new AnimPacket(b.readUUID(), b.readVarInt(), b.readVarInt());
        }

        public static void handle(AnimPacket m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientAnimations.start(m.player, m.element, m.ability)));
            ctx.get().setPacketHandled(true);
        }
    }
}
