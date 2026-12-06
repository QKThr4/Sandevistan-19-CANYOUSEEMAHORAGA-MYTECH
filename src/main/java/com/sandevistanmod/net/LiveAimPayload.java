package com.sandevistanmod.net;

import com.sandevistanmod.SandevistanMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Mira e posicao reais do jogador (tempo real), enviadas enquanto o tempo esta desacelerado e ha uma arma do TaCZ na mao. */
public record LiveAimPayload(float yaw, float pitch, double x, double y, double z) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<LiveAimPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "live_aim"));
    public static final StreamCodec<ByteBuf, LiveAimPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, LiveAimPayload::yaw,
            ByteBufCodecs.FLOAT, LiveAimPayload::pitch,
            ByteBufCodecs.DOUBLE, LiveAimPayload::x,
            ByteBufCodecs.DOUBLE, LiveAimPayload::y,
            ByteBufCodecs.DOUBLE, LiveAimPayload::z,
            LiveAimPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
