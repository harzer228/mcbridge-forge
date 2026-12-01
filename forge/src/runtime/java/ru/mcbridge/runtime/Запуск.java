package ru.mcbridge.runtime;

import com.google.gson.JsonParser;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import ru.mcbridge.runtime.fabric.api.ClientModInitializer;
import ru.mcbridge.runtime.fabric.api.DedicatedServerModInitializer;
import ru.mcbridge.runtime.fabric.api.ModInitializer;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

@Mod("mcbridge_runtime")
public final class Запуск {
    public Запуск(FMLJavaModLoadingContext контекст) {
        контекст.getModEventBus().addListener(Сеть::настроить);
    }

    public static void вызвать(Class<?> якорь) {
        try (var ресурс = якорь.getResourceAsStream("/META-INF/mcbridge-entrypoints.json")) {
            if (ресурс == null) {
                throw new IOException("Отсутствует список точек входа");
            }
            var входы = JsonParser.parseReader(new InputStreamReader(ресурс, StandardCharsets.UTF_8)).getAsJsonObject();
            try (var объявление = Сеть.открытьМод(входы.get("id").getAsString(), входы.get("sha256").getAsString())) {
                вызвать(якорь, входы.getAsJsonArray("main"), ModInitializer.class, ModInitializer::onInitialize);
                if (FMLEnvironment.dist.isClient()) {
                    вызвать(якорь, входы.getAsJsonArray("client"), ClientModInitializer.class,
                            ClientModInitializer::onInitializeClient);
                } else {
                    вызвать(якорь, входы.getAsJsonArray("server"), DedicatedServerModInitializer.class,
                            DedicatedServerModInitializer::onInitializeServer);
                }
            }
        } catch (IOException ошибка) {
            throw new IllegalStateException(якорь.getPackageName() + ": " + ошибка.getMessage(), ошибка);
        }
    }

    private static <T> void вызвать(Class<?> якорь, com.google.gson.JsonArray классы, Class<T> тип, Consumer<T> метод) {
        if (классы == null) {
            return;
        }
        for (var имя : классы) {
            try {
                var класс = Class.forName(якорь.getModule(), имя.getAsString());
                if (класс == null) {
                    throw new ClassNotFoundException(имя.getAsString());
                }
                метод.accept(тип.cast(класс.getConstructor().newInstance()));
            } catch (ReflectiveOperationException | ClassCastException ошибка) {
                throw new IllegalStateException("Не удалось вызвать точку входа " + имя, ошибка);
            }
        }
    }
}
