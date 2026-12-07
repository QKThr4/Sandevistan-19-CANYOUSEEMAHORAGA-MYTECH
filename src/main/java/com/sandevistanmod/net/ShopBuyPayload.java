package com.sandevistanmod.net;

import com.sandevistanmod.SandevistanMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Cliente para o servidor: compra a vaga (0 a 2) da loja de implantes; -1 pede so a vitrine. */
public record ShopBuyPayload(int slot) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ShopBuyPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "shop_buy"));
    public static final StreamCodec<ByteBuf, ShopBuyPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(ShopBuyPayload::new, ShopBuyPayload::slot);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
