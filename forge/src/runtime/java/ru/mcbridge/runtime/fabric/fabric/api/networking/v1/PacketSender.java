package ru.mcbridge.runtime.fabric.fabric.api.networking.v1;

import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public interface PacketSender {
    Packet<?> createPacket(CustomPacketPayload данные);

    default void sendPacket(Packet<?> пакет) {
        sendPacket(пакет, null);
    }

    default void sendPacket(CustomPacketPayload данные) {
        sendPacket(createPacket(данные), null);
    }

    void sendPacket(Packet<?> пакет, PacketSendListener слушатель);

    default void sendPacket(CustomPacketPayload данные, PacketSendListener слушатель) {
        sendPacket(createPacket(данные), слушатель);
    }

    void disconnect(Component причина);
}
