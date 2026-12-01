package ru.mcbridge.runtime.fabric.fabric.api.event.lifecycle.v1;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;
import ru.mcbridge.runtime.fabric.fabric.api.event.Event;

public final class ServerWorldEvents {
    public static final Event<Load> LOAD = new Event<>();

    static {
        MinecraftForge.EVENT_BUS.addListener((LevelEvent.Load событие) -> {
            if (событие.getLevel() instanceof ServerLevel мир) {
                LOAD.оповестить(слушатель -> слушатель.onWorldLoad(мир.getServer(), мир));
            }
        });
    }

    @FunctionalInterface
    public interface Load {
        void onWorldLoad(MinecraftServer сервер, ServerLevel мир);
    }

    private ServerWorldEvents() {}
}
