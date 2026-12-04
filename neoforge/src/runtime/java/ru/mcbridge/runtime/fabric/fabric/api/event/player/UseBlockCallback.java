package ru.mcbridge.runtime.fabric.fabric.api.event.player;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import ru.mcbridge.runtime.fabric.fabric.api.event.Event;

@FunctionalInterface
public interface UseBlockCallback {
    Event<UseBlockCallback> EVENT = подписка();

    InteractionResult interact(Player игрок, Level мир, InteractionHand рука, BlockHitResult попадание);

    private static Event<UseBlockCallback> подписка() {
        var событие = new Event<UseBlockCallback>();
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock forge) -> {
            if (!forge.getLevel().isClientSide()) {
                var результат = событие.взаимодействие(слушатель -> слушатель.interact(
                        forge.getEntity(), forge.getLevel(), forge.getHand(), forge.getHitVec()));
                if (результат != InteractionResult.PASS) {
                    forge.setCancellationResult(результат);
                    forge.setCanceled(true);
                }
            }
        });
        return событие;
    }
}
