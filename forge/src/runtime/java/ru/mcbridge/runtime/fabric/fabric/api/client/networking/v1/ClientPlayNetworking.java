package ru.mcbridge.runtime.fabric.fabric.api.client.networking.v1;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import ru.mcbridge.runtime.Сеть;
import ru.mcbridge.runtime.fabric.fabric.api.networking.v1.PacketSender;

import java.util.Objects;

public final class ClientPlayNetworking {
    private ClientPlayNetworking() {}

    public static <T extends CustomPacketPayload> boolean registerGlobalReceiver(
            CustomPacketPayload.Type<T> тип, PlayPayloadHandler<T> обработчик) {
        Objects.requireNonNull(обработчик, "обработчик");
        return Сеть.принять(Сеть.Направление.К_КЛИЕНТУ, тип, (данные, контекст) ->
                обработчик.receive(данные, new КлиентскийКонтекст(Minecraft.getInstance(),
                        Сеть.отправитель(Сеть.Направление.К_СЕРВЕРУ, контекст.getConnection()))));
    }

    public static void send(CustomPacketPayload данные) {
        var слушатель = Minecraft.getInstance().getConnection();
        if (слушатель == null) {
            throw new IllegalStateException("Нет активного соединения с сервером.");
        }
        Сеть.отправитель(Сеть.Направление.К_СЕРВЕРУ, слушатель.getConnection()).sendPacket(данные);
    }

    @FunctionalInterface
    public interface PlayPayloadHandler<T extends CustomPacketPayload> {
        void receive(T данные, Context контекст);
    }

    public interface Context {
        Minecraft client();
        LocalPlayer player();
        PacketSender responseSender();
    }

    private record КлиентскийКонтекст(Minecraft client, PacketSender responseSender) implements Context {
        @Override
        public LocalPlayer player() {
            return client.player;
        }
    }
}
