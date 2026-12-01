package ru.mcbridge.runtime.fabric.fabric.api.event.lifecycle.v1;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStoppedEvent;
import ru.mcbridge.runtime.fabric.fabric.api.event.Event;

public final class ServerLifecycleEvents {
    public static final Event<ServerStopped> SERVER_STOPPED = new Event<>();

    static {
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent событие) ->
                SERVER_STOPPED.оповестить(слушатель -> слушатель.onServerStopped(событие.getServer())));
    }

    @FunctionalInterface
    public interface ServerStopped {
        void onServerStopped(MinecraftServer сервер);
    }

    private ServerLifecycleEvents() {}
}
