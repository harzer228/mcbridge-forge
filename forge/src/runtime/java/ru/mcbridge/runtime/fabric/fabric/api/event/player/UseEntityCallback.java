package ru.mcbridge.runtime.fabric.fabric.api.event.player;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import ru.mcbridge.runtime.fabric.fabric.api.event.Event;

@FunctionalInterface
public interface UseEntityCallback {
    Event<UseEntityCallback> EVENT = подписка();

    InteractionResult interact(Player игрок, Level мир, InteractionHand рука, Entity цель, EntityHitResult попадание);

    private static Event<UseEntityCallback> подписка() {
        var событие = new Event<UseEntityCallback>();
        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract forge) ->
                обработать(событие, forge, forge.getTarget(), null));
        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteractSpecific forge) -> {
            var цель = forge.getTarget();
            обработать(событие, forge, цель, new EntityHitResult(цель, цель.position().add(forge.getLocalPos())));
        });
        return событие;
    }

    private static void обработать(Event<UseEntityCallback> событие, PlayerInteractEvent forge, Entity цель,
                                    EntityHitResult попадание) {
        if (!forge.getLevel().isClientSide()) {
            var результат = событие.взаимодействие(слушатель -> слушатель.interact(
                    forge.getEntity(), forge.getLevel(), forge.getHand(), цель, попадание));
            if (результат != InteractionResult.PASS) {
                forge.setCancellationResult(результат);
                forge.setCanceled(true);
            }
        }
    }
}
