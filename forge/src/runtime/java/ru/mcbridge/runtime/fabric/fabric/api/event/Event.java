package ru.mcbridge.runtime.fabric.fabric.api.event;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.world.InteractionResult;

public final class Event<T> {
    private final List<T> обработчики = new CopyOnWriteArrayList<>();

    public void register(T обработчик) {
        обработчики.add(java.util.Objects.requireNonNull(обработчик));
    }

    public void оповестить(Consumer<T> вызов) {
        обработчики.forEach(вызов);
    }

    public InteractionResult взаимодействие(Function<T, InteractionResult> вызов) {
        for (T обработчик : обработчики) {
            InteractionResult результат = вызов.apply(обработчик);
            if (результат != InteractionResult.PASS) {
                return результат;
            }
        }
        return InteractionResult.PASS;
    }
}
