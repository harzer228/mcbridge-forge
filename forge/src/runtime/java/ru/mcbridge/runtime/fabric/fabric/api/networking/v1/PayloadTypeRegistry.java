package ru.mcbridge.runtime.fabric.fabric.api.networking.v1;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import ru.mcbridge.runtime.Сеть;

public interface PayloadTypeRegistry<B extends FriendlyByteBuf> {
    <T extends CustomPacketPayload> CustomPacketPayload.TypeAndCodec<? super B, T> register(
            CustomPacketPayload.Type<T> тип, StreamCodec<? super B, T> кодек);

    static PayloadTypeRegistry<RegistryFriendlyByteBuf> playC2S() {
        return Реестр.К_СЕРВЕРУ;
    }

    static PayloadTypeRegistry<RegistryFriendlyByteBuf> playS2C() {
        return Реестр.К_КЛИЕНТУ;
    }

    enum Реестр implements PayloadTypeRegistry<RegistryFriendlyByteBuf> {
        К_СЕРВЕРУ(Сеть.Направление.К_СЕРВЕРУ), К_КЛИЕНТУ(Сеть.Направление.К_КЛИЕНТУ);

        private final Сеть.Направление направление;

        Реестр(Сеть.Направление направление) {
            this.направление = направление;
        }

        @Override
        public <T extends CustomPacketPayload> CustomPacketPayload.TypeAndCodec<? super RegistryFriendlyByteBuf, T>
        register(CustomPacketPayload.Type<T> тип, StreamCodec<? super RegistryFriendlyByteBuf, T> кодек) {
            return Сеть.объявить(направление, тип, кодек);
        }
    }
}
