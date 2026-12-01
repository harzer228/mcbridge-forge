package ru.mcbridge.runtime.fabric.fabric.api.command.v2;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import ru.mcbridge.runtime.fabric.fabric.api.event.Event;

public interface CommandRegistrationCallback {
    Event<CommandRegistrationCallback> EVENT = подписка();

    void register(CommandDispatcher<CommandSourceStack> диспетчер, CommandBuildContext контекст,
                  Commands.CommandSelection среда);

    private static Event<CommandRegistrationCallback> подписка() {
        var событие = new Event<CommandRegistrationCallback>();
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent forge) -> событие.оповестить(слушатель ->
                слушатель.register(forge.getDispatcher(), forge.getBuildContext(), forge.getCommandSelection())));
        return событие;
    }
}
