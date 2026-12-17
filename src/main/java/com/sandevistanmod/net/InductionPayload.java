package com.sandevistanmod.net;

import com.sandevistanmod.SandevistanMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Cliente para o servidor: liga ou desliga o Carregamento por inducao no carregador em 'pos'. */
public record InductionPayload(BlockPos pos, boolean on) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<InductionPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "induction"));
    public static final StreamCodec<ByteBuf, InductionPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, InductionPayload::pos,
            ByteBufCodecs.BOOL, InductionPayload::on,
            InductionPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
