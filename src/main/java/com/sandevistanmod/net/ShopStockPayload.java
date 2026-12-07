package com.sandevistanmod.net;

import com.sandevistanmod.SandevistanMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor para o cliente: os 3 implantes da loja do Ripperdoc (indices do catalogo), os ja comprados e os dias ate renovar. */
public record ShopStockPayload(int a, int b, int c, int mask, int days) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ShopStockPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "shop_stock"));
    public static final StreamCodec<ByteBuf, ShopStockPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ShopStockPayload::a, ByteBufCodecs.VAR_INT, ShopStockPayload::b,
            ByteBufCodecs.VAR_INT, ShopStockPayload::c, ByteBufCodecs.VAR_INT, ShopStockPayload::mask,
            ByteBufCodecs.VAR_INT, ShopStockPayload::days, ShopStockPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
