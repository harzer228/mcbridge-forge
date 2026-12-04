package ru.mcbridge.runtime.fabric.fabric.api.networking.v1;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import ru.mcbridge.runtime.Сеть;
import ru.mcbridge.runtime.fabric.fabric.api.event.Event;

public final class ServerPlayConnectionEvents {
    public static final Event<Join> JOIN = new Event<>();

    static {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent событие) -> {
            if (событие.getEntity() instanceof ServerPlayer игрок) {
                var соединение = игрок.connection;
                var отправитель = Сеть.отправитель(соединение);
                JOIN.оповестить(слушатель -> слушатель.onPlayReady(соединение, отправитель, игрок.server));
            }
        });
    }

    @FunctionalInterface
    public interface Join {
        void onPlayReady(ServerGamePacketListenerImpl соединение, PacketSender отправитель, MinecraftServer сервер);
    }

    private ServerPlayConnectionEvents() {}
}
