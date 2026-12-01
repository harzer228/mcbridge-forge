package ru.mcbridge.runtime.fabric.fabric.api.event.player;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import ru.mcbridge.runtime.fabric.fabric.api.event.Event;

public final class PlayerBlockBreakEvents {
    public static final Event<After> AFTER = new Event<>();

    @FunctionalInterface
    public interface After {
        void afterBlockBreak(Level мир, Player игрок, BlockPos позиция, BlockState состояние, BlockEntity сущность);
    }

    private PlayerBlockBreakEvents() {}
}
