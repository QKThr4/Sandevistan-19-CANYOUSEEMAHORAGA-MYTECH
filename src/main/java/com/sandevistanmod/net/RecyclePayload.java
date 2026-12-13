package com.sandevistanmod.net;

import com.sandevistanmod.SandevistanMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Cliente para o servidor: reciclar o item do slot 'slot' do inventario (so a pilha toda se 'all'). */
public record RecyclePayload(int slot, boolean all) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RecyclePayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "recycle"));
    public static final StreamCodec<ByteBuf, RecyclePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RecyclePayload::slot,
            ByteBufCodecs.BOOL, RecyclePayload::all,
            RecyclePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
