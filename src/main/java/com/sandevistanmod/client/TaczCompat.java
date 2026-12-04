package com.sandevistanmod.client;

import com.sandevistanmod.SandevistanMod;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * Compatibilidade com o TaCZ (Timeless and Classics Zero), por reflexao (o mod nao e necessario).
 * Com o Sandevistan ligado o jogo inteiro (inclusive o cliente) roda em poucos ticks por segundo. O TaCZ trava o proximo
 * tiro ate o proximo tick do cliente e dispara a arma automatica uma vez por tick, entao a cadencia caia junto.
 * Aqui o destravamento e o tiro automatico passam a ser checados a cada quadro: a arma atira na cadencia normal,
 * enquanto a bala continua lenta (ela e simulada pelo servidor).
 */
@EventBusSubscriber(modid = SandevistanMod.MODID, value = Dist.CLIENT)
public final class TaczCompat {
    private TaczCompat() {}

    private static boolean ready;
    private static boolean failed;
    private static Field holderField;
    private static Method tickStateLock;
    private static Method fromLocalPlayer;
    private static Method opShoot;
    private static Method getIGun;
    private static Method getFireMode;
    private static KeyMapping shootKey;

    private static void init() throws Exception {
        Class<?> player = LocalPlayer.class;
        for (Class<?> c = player; c != null && holderField == null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getType().getName().equals("com.tacz.guns.client.gameplay.LocalPlayerDataHolder")) {
                    f.setAccessible(true);
                    holderField = f;
                    break;
                }
            }
        }
        Class<?> holder = Class.forName("com.tacz.guns.client.gameplay.LocalPlayerDataHolder");
        tickStateLock = holder.getMethod("tickStateLock");
        Class<?> op = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
        fromLocalPlayer = op.getMethod("fromLocalPlayer", LocalPlayer.class);
        opShoot = op.getMethod("shoot");
        Class<?> gun = Class.forName("com.tacz.guns.api.item.IGun");
        getIGun = gun.getMethod("getIGunOrNull", ItemStack.class);
        getFireMode = gun.getMethod("getFireMode", ItemStack.class);
        try {
            Class<?> key = Class.forName("com.tacz.guns.client.input.ShootKey");
            Object k = key.getField("SHOOT_KEY").get(null);
            if (k instanceof KeyMapping km) shootKey = km;
        } catch (Throwable ignored) {
            shootKey = null;
        }
        ready = true;
    }

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Pre e) {
        if (failed) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.isPaused() || !ClientData.DATA.active) return;
        if (mc.level.tickRateManager().tickrate() >= 19.9f) return;
        try {
            if (!ready) {
                if (!ModList.get().isLoaded("tacz")) {
                    failed = true;
                    return;
                }
                init();
            }
            ItemStack held = p.getMainHandItem();
            Object gun = getIGun.invoke(null, held);
            if (gun == null) return;
            // 1) destrava o proximo tiro sem esperar o proximo tick do cliente
            if (holderField != null) {
                Object holder = holderField.get(p);
                if (holder != null) tickStateLock.invoke(holder);
            }
            // 2) arma automatica: mantem o botao apertado = tenta atirar a cada quadro (o proprio TaCZ limita pela cadencia)
            if (mc.screen == null && mc.mouseHandler.isMouseGrabbed()) {
                KeyMapping key = shootKey != null ? shootKey : mc.options.keyAttack;
                Object mode = getFireMode.invoke(gun, held);
                if (key.isDown() && mode instanceof Enum<?> en && en.name().equals("AUTO")) {
                    Object operator = fromLocalPlayer.invoke(null, p);
                    if (operator != null) opShoot.invoke(operator);
                }
            }
        } catch (Throwable t) {
            failed = true;
            SandevistanMod.LOGGER_WARN("TaCZ compatibility disabled: " + t);
        }
    }
}
