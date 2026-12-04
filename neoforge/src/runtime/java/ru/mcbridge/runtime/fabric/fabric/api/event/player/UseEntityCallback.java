package ru.mcbridge.runtime.fabric.fabric.api.event.player;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import ru.mcbridge.runtime.fabric.fabric.api.event.Event;

import java.util.function.Consumer;

@FunctionalInterface
public interface UseEntityCallback {
    Event<UseEntityCallback> EVENT = подписка();

    InteractionResult interact(Player игрок, Level мир, InteractionHand рука, Entity цель, EntityHitResult попадание);

    private static Event<UseEntityCallback> подписка() {
        var событие = new Event<UseEntityCallback>();
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract клик) ->
                обработать(событие, клик, клик.getTarget(), null, результат -> {
                    клик.setCancellationResult(результат);
                    клик.setCanceled(true);
                }));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteractSpecific клик) -> {
            var цель = клик.getTarget();
            var попадание = new EntityHitResult(цель, цель.position().add(клик.getLocalPos()));
            обработать(событие, клик, цель, попадание, результат -> {
                клик.setCancellationResult(результат);
                клик.setCanceled(true);
            });
        });
        return событие;
    }

    private static void обработать(Event<UseEntityCallback> событие, PlayerInteractEvent клик, Entity цель,
                                    EntityHitResult попадание, Consumer<InteractionResult> завершить) {
        if (!клик.getLevel().isClientSide()) {
            var результат = событие.взаимодействие(слушатель -> слушатель.interact(
                    клик.getEntity(), клик.getLevel(), клик.getHand(), цель, попадание));
            if (результат != InteractionResult.PASS) {
                завершить.accept(результат);
            }
        }
    }
}
