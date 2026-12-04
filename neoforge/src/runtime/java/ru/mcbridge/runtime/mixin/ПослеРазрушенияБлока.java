package ru.mcbridge.runtime.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ru.mcbridge.runtime.fabric.fabric.api.event.player.PlayerBlockBreakEvents;

@Mixin(value = ServerPlayerGameMode.class, remap = false)
abstract class ПослеРазрушенияБлока {
    @Redirect(method = "removeBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)Z", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;onDestroyedByPlayer(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;ZLnet/minecraft/world/level/material/FluidState;)Z"),
            require = 1)
    private boolean mcbridge$послеУдаления(BlockState состояние, Level мир, BlockPos позиция, Player игрок,
                                           boolean сбор, FluidState жидкость) {
        var сущность = мир.getBlockEntity(позиция);
        boolean удалён = состояние.onDestroyedByPlayer(мир, позиция, игрок, сбор, жидкость);
        if (удалён) {
            PlayerBlockBreakEvents.AFTER.оповестить(слушатель ->
                    слушатель.afterBlockBreak(мир, игрок, позиция, состояние, сущность));
        }
        return удалён;
    }
}
