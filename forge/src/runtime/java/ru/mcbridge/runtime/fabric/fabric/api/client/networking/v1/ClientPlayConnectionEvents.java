package ru.mcbridge.runtime.fabric.fabric.api.client.networking.v1;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import ru.mcbridge.runtime.fabric.fabric.api.event.Event;

public final class ClientPlayConnectionEvents {
    public static final Event<Disconnect> DISCONNECT = new Event<>();

    static {
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut событие) -> {
            if (событие.getPlayer() != null && событие.getConnection() != null) {
                var соединение = событие.getPlayer().connection;
                DISCONNECT.оповестить(слушатель -> слушатель.onPlayDisconnect(соединение, Minecraft.getInstance()));
            }
        });
    }

    @FunctionalInterface
    public interface Disconnect {
        void onPlayDisconnect(ClientPacketListener соединение, Minecraft клиент);
    }

    private ClientPlayConnectionEvents() {}
}
