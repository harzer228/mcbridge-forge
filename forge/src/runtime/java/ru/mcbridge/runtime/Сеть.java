package ru.mcbridge.runtime;

import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.SimpleChannel;
import ru.mcbridge.runtime.fabric.fabric.api.networking.v1.PacketSender;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

public final class Сеть {
    private static final String ВЕРСИЯ_ПРОТОКОЛА = "0.2.0";
    private static final ThreadLocal<Источник> ИСТОЧНИК = new ThreadLocal<>();
    private static final Map<Ключ, Объявление<?>> ОБЪЯВЛЕНИЯ = new LinkedHashMap<>();
    private static volatile Map<Ключ, SimpleChannel> каналы;

    private Сеть() {}

    public enum Направление {
        К_СЕРВЕРУ("c2s", NetworkDirection.PLAY_TO_SERVER),
        К_КЛИЕНТУ("s2c", NetworkDirection.PLAY_TO_CLIENT);

        private final String путь;
        private final NetworkDirection<RegistryFriendlyByteBuf> протокол;

        Направление(String путь, NetworkDirection<RegistryFriendlyByteBuf> протокол) {
            this.путь = путь;
            this.протокол = протокол;
        }
    }

    private record Источник(String id, String sha256) {}
    private record Ключ(Направление направление, ResourceLocation id) {
        ResourceLocation имяКанала() {
            return ResourceLocation.fromNamespaceAndPath("mcbridge_runtime",
                    направление.путь + "/" + id.getNamespace() + "/" + id.getPath());
        }
    }
    private record Пакет<T extends CustomPacketPayload>(T данные) {}

    @FunctionalInterface
    public interface ОбластьМода extends AutoCloseable {
        @Override
        void close();
    }

    public static ОбластьМода открытьМод(String id, String sha256) {
        var прежний = ИСТОЧНИК.get();
        ИСТОЧНИК.set(new Источник(id, sha256));
        return () -> {
            if (прежний == null) {
                ИСТОЧНИК.remove();
            } else {
                ИСТОЧНИК.set(прежний);
            }
        };
    }

    public static synchronized <T extends CustomPacketPayload>
    CustomPacketPayload.TypeAndCodec<? super RegistryFriendlyByteBuf, T> объявить(
            Направление направление, CustomPacketPayload.Type<T> тип,
            StreamCodec<? super RegistryFriendlyByteBuf, T> кодек) {
        покаОткрыта();
        var ключ = new Ключ(направление, тип.id());
        var источник = ИСТОЧНИК.get();
        if (источник == null) {
            throw new IllegalStateException("Нет исходного Fabric-мода для сетевого пакета " + тип.id());
        }
        var прежнее = ОБЪЯВЛЕНИЯ.putIfAbsent(ключ, new Объявление<>(источник, кодек));
        if (прежнее != null) {
            throw new IllegalStateException("Сетевой пакет " + ключ.имяКанала() + " уже объявил "
                    + прежнее.источник.id() + ", повторное объявление от " + источник.id());
        }
        StreamCodec<RegistryFriendlyByteBuf, T> дляБуфераИгры =
                StreamCodec.of(кодек::encode, кодек::decode);
        return new CustomPacketPayload.TypeAndCodec<>(тип, дляБуфераИгры);
    }

    public static synchronized <T extends CustomPacketPayload> boolean принять(
            Направление направление, CustomPacketPayload.Type<T> тип,
            BiConsumer<T, CustomPayloadEvent.Context> обработчик) {
        покаОткрыта();
        var ключ = new Ключ(направление, тип.id());
        // Fabric связывает кодек и получателя по ID полезной нагрузки.
        @SuppressWarnings("unchecked")
        var объявление = (Объявление<T>) ОБЪЯВЛЕНИЯ.get(ключ);
        if (объявление == null) {
            throw new IllegalArgumentException("Для " + ключ.имяКанала() + " сначала объяви кодек.");
        }
        if (объявление.обработчик != null) {
            return false;
        }
        объявление.обработчик = Objects.requireNonNull(обработчик, "обработчик");
        return true;
    }

    private static void покаОткрыта() {
        if (каналы != null) {
            throw new IllegalStateException("Регистрация сети моста уже завершена.");
        }
    }

    public static void настроить(FMLCommonSetupEvent событие) {
        событие.enqueueWork(Сеть::создатьКаналы);
    }

    private static synchronized void создатьКаналы() {
        покаОткрыта();
        Map<Ключ, SimpleChannel> готовые = new LinkedHashMap<>();
        ОБЪЯВЛЕНИЯ.forEach((ключ, объявление) -> готовые.put(ключ, объявление.канал(ключ)));
        каналы = Map.copyOf(готовые);
        ОБЪЯВЛЕНИЯ.clear();
    }

    private static SimpleChannel найтиКанал(Направление направление, CustomPacketPayload.Type<?> тип) {
        var готовые = каналы;
        return готовые == null ? null : готовые.get(new Ключ(направление, тип.id()));
    }

    public static boolean можноОтправить(Направление направление, Connection соединение, CustomPacketPayload.Type<?> тип) {
        var канал = найтиКанал(направление, тип);
        // Одиночная игра делит реестр каналов между клиентом и встроенным сервером.
        return канал != null && соединение != null
                && (соединение.isMemoryConnection() || канал.isRemotePresent(соединение));
    }

    public static PacketSender отправитель(ServerGamePacketListenerImpl слушатель) {
        return отправитель(Направление.К_КЛИЕНТУ, слушатель.getConnection());
    }

    public static PacketSender отправитель(Направление направление, Connection соединение) {
        return new Отправитель(направление, соединение);
    }

    private record Отправитель(Направление направление, Connection соединение) implements PacketSender {
        @Override
        public Packet<?> createPacket(CustomPacketPayload данные) {
            var канал = найтиКанал(направление, данные.type());
            if (канал == null) {
                throw new IllegalArgumentException("Канал не зарегистрирован: "
                        + new Ключ(направление, данные.type().id()).имяКанала());
            }
            return направление.протокол.buildPacket(канал, new Пакет<>(данные));
        }

        @Override
        public void sendPacket(Packet<?> пакет, PacketSendListener слушатель) {
            соединение.send(пакет, слушатель);
        }

        @Override
        public void disconnect(Component причина) {
            соединение.disconnect(причина);
        }
    }

    private static final class Объявление<T extends CustomPacketPayload> {
        private final Источник источник;
        private final StreamCodec<? super RegistryFriendlyByteBuf, T> кодек;
        private BiConsumer<T, CustomPayloadEvent.Context> обработчик;

        private Объявление(Источник источник, StreamCodec<? super RegistryFriendlyByteBuf, T> кодек) {
            this.источник = источник;
            this.кодек = кодек;
        }

        private SimpleChannel канал(Ключ ключ) {
            // Forge сравнивает int. Отпечаток исходного JAR привязывает канал к содержимому аддона.
            int версия = Objects.hash(ВЕРСИЯ_ПРОТОКОЛА, источник.id(), источник.sha256()) & Integer.MAX_VALUE;
            return ChannelBuilder.named(ключ.имяКанала()).networkProtocolVersion(версия)
                    .simpleChannel()
                    .messageBuilder(типПакета(), ключ.направление().протокол)
                    .encoder((пакет, буфер) -> кодек.encode(буфер, пакет.данные()))
                    .decoder(буфер -> new Пакет<>(кодек.decode(буфер)))
                    .consumerMainThread((пакет, контекст) -> {
                        if (обработчик != null) {
                            обработчик.accept(пакет.данные(), контекст);
                        }
                    })
                    .add().build();
        }

        @SuppressWarnings("unchecked")
        private Class<Пакет<T>> типПакета() {
            // Каждый канал имеет один тип обёртки и один кодек для её содержимого.
            return (Class<Пакет<T>>) (Class<?>) Пакет.class;
        }
    }
}
