package com.sandevistanmod.robot;

import com.sandevistanmod.data.Tx;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;

/** Sinal de Alerta: nao craftavel (dropa raro dos robos). Usar convoca uma raid de robos em ate 3 ondas. */
public class AlertSignalItem extends Item {
    public AlertSignalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            if (RobotRaid.start(sl, sp)) {
                if (!sp.getAbilities().instabuild) st.shrink(1);
                return InteractionResultHolder.consume(st);
            }
            return InteractionResultHolder.fail(st);
        }
        return InteractionResultHolder.success(st);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Tx.t(ChatFormatting.RED, "tooltip.signal.1"));
        tooltip.add(Tx.t(ChatFormatting.GRAY, "tooltip.signal.2"));
    }
}
