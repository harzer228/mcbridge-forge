package ru.mcbridge.runtime;

import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import ru.mcbridge.runtime.fabric.fabric.api.networking.v1.PacketSender;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiConsumer;

public final class Сеть {
    private static final String ВЕРСИЯ_ПРОТОКОЛА = "0.2.0";
    private static final Map<String, String> ИСХОДНИКИ = new TreeMap<>();
    private static final Map<ResourceLocation, Канал<?>> ОБЪЯВЛЕНИЯ = new LinkedHashMap<>();
    private static volatile Set<Ключ> каналы;

    private Сеть() {}

    public enum Направление { К_СЕРВЕРУ, К_КЛИЕНТУ }

    private record Ключ(Направление направление, ResourceLocation id) {}

    static synchronized void учестьМод(String id, String sha256) {
        покаОткрыта();
        if (ИСХОДНИКИ.putIfAbsent(id, sha256) != null) {
            throw new IllegalStateException("Аддон уже инициализирован: " + id);
        }
    }

    public static synchronized <T extends CustomPacketPayload>
    CustomPacketPayload.TypeAndCodec<? super RegistryFriendlyByteBuf, T> объявить(
            Направление направление, CustomPacketPayload.Type<T> тип,
            StreamCodec<? super RegistryFriendlyByteBuf, T> кодек) {
        покаОткрыта();
        var канал = канал(тип);
        if (канал.кодеки.putIfAbsent(направление, кодек) != null) {
            throw new IllegalStateException("Сетевой пакет уже объявлен: " + тип.id() + " " + направление);
        }
        return new CustomPacketPayload.TypeAndCodec<>(тип, StreamCodec.of(кодек::encode, кодек::decode));
    }

    public static synchronized <T extends CustomPacketPayload> boolean принять(
            Направление направление, CustomPacketPayload.Type<T> тип, BiConsumer<T, IPayloadContext> обработчик) {
        покаОткрыта();
        var канал = канал(тип);
        if (!канал.кодеки.containsKey(направление)) {
            throw new IllegalArgumentException("Для " + тип.id() + " сначала объяви кодек.");
        }
        return канал.обработчики.putIfAbsent(направление, Objects.requireNonNull(обработчик)) == null;
    }

    @SuppressWarnings("unchecked")
    private static <T extends CustomPacketPayload> Канал<T> канал(CustomPacketPayload.Type<T> тип) {
        return (Канал<T>) ОБЪЯВЛЕНИЯ.computeIfAbsent(тип.id(), id -> new Канал<>(тип));
    }

    private static void покаОткрыта() {
        if (каналы != null) {
            throw new IllegalStateException("Регистрация сети моста уже завершена.");
        }
    }

    public static synchronized void настроить(RegisterPayloadHandlersEvent событие) {
        покаОткрыта();
        var реестр = событие.registrar(версияПротокола());
        var готовые = new java.util.HashSet<Ключ>();
        ОБЪЯВЛЕНИЯ.forEach((id, канал) -> {
            канал.зарегистрировать(реестр);
            канал.кодеки.keySet().forEach(направление -> готовые.add(new Ключ(направление, id)));
        });
        каналы = Set.copyOf(готовые);
        ОБЪЯВЛЕНИЯ.clear();
    }

    private static String версияПротокола() {
        try {
            var дайджест = MessageDigest.getInstance("SHA-256");
            ИСХОДНИКИ.forEach((id, отпечаток) -> {
                дайджест.update(id.getBytes(StandardCharsets.UTF_8));
                дайджест.update((byte) 0);
                дайджест.update(HexFormat.of().parseHex(отпечаток));
            });
            return ВЕРСИЯ_ПРОТОКОЛА + "/" + HexFormat.of().formatHex(дайджест.digest());
        } catch (NoSuchAlgorithmException ошибка) {
            throw new IllegalStateException(ошибка);
        }
    }

    public static boolean можноОтправить(Направление направление, Connection соединение, CustomPacketPayload.Type<?> тип) {
        var готовые = каналы;
        return готовые != null && готовые.contains(new Ключ(направление, тип.id())) && соединение != null
                && NetworkRegistry.hasChannel(соединение, ConnectionProtocol.PLAY, тип.id());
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
            if (!можноОтправить(направление, соединение, данные.type())) {
                throw new IllegalArgumentException("Канал не согласован: " + данные.type().id());
            }
            return направление == Направление.К_СЕРВЕРУ
                    ? new ServerboundCustomPayloadPacket(данные)
                    : new ClientboundCustomPayloadPacket(данные);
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

    private static final class Канал<T extends CustomPacketPayload> {
        private final CustomPacketPayload.Type<T> тип;
        private final Map<Направление, StreamCodec<? super RegistryFriendlyByteBuf, T>> кодеки =
                new java.util.EnumMap<>(Направление.class);
        private final Map<Направление, BiConsumer<T, IPayloadContext>> обработчики =
                new java.util.EnumMap<>(Направление.class);

        private Канал(CustomPacketPayload.Type<T> тип) {
            this.тип = тип;
        }

        private void зарегистрировать(PayloadRegistrar реестр) {
            var серверный = кодеки.get(Направление.К_СЕРВЕРУ);
            var клиентский = кодеки.get(Направление.К_КЛИЕНТУ);
            if (серверный != null && клиентский != null) {
                if (серверный != клиентский) {
                    throw new IllegalArgumentException("NeoForge требует общий кодек для двустороннего пакета " + тип.id());
                }
                реестр.playBidirectional(тип, серверный, this::получить);
            } else if (серверный != null) {
                реестр.playToServer(тип, серверный, this::получить);
            } else {
                реестр.playToClient(тип, клиентский, this::получить);
            }
        }

        private void получить(T данные, IPayloadContext контекст) {
            var направление = контекст.flow() == PacketFlow.SERVERBOUND
                    ? Направление.К_СЕРВЕРУ : Направление.К_КЛИЕНТУ;
            var обработчик = обработчики.get(направление);
            if (обработчик != null) {
                обработчик.accept(данные, контекст);
            }
        }
    }
}
