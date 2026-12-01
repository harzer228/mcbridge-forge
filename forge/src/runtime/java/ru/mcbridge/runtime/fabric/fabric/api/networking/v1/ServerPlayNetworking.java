package ru.mcbridge.runtime.fabric.fabric.api.networking.v1;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import ru.mcbridge.runtime.Сеть;

import java.util.Objects;

public final class ServerPlayNetworking {
    private ServerPlayNetworking() {}

    public static <T extends CustomPacketPayload> boolean registerGlobalReceiver(
            CustomPacketPayload.Type<T> тип, PlayPayloadHandler<T> обработчик) {
        Objects.requireNonNull(обработчик, "обработчик");
        return Сеть.принять(Сеть.Направление.К_СЕРВЕРУ, тип, (данные, контекст) -> {
            var игрок = Objects.requireNonNull(контекст.getSender(), "Сетевой пакет пришёл без серверного игрока");
            обработчик.receive(данные, new СерверныйКонтекст(игрок, Сеть.отправитель(игрок.connection)));
        });
    }

    public static void send(ServerPlayer игрок, CustomPacketPayload данные) {
        Сеть.отправитель(игрок.connection).sendPacket(данные);
    }

    public static boolean canSend(ServerPlayer игрок, CustomPacketPayload.Type<?> тип) {
        return игрок.connection != null && Сеть.можноОтправить(
                Сеть.Направление.К_КЛИЕНТУ, игрок.connection.getConnection(), тип);
    }

    @FunctionalInterface
    public interface PlayPayloadHandler<T extends CustomPacketPayload> {
        void receive(T данные, Context контекст);
    }

    public interface Context {
        MinecraftServer server();
        ServerPlayer player();
        PacketSender responseSender();
    }

    private record СерверныйКонтекст(ServerPlayer player, PacketSender responseSender) implements Context {
        @Override
        public MinecraftServer server() {
            return player.server;
        }
    }
}
