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
 * Aqui o destravamento e o tiro automatico passam a ser checados 20 vezes por segundo de tempo real (como o TaCZ espera): a arma atira na cadencia normal,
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
    private static Method autoShoot;
    private static Field boltField;
    private static Method tickAutoBolt;
    /** Ultimo passo de 20 Hz (tempo real): o TaCZ foi feito para rodar 20x por segundo, nao a cada quadro. */
    private static long lastStep;
    private static long lastLive;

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
        for (Class<?> c = player; c != null && boltField == null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getType().getName().equals("com.tacz.guns.client.gameplay.LocalPlayerBolt")) {
                    f.setAccessible(true);
                    boltField = f;
                    break;
                }
            }
        }
        if (boltField != null) tickAutoBolt = boltField.getType().getMethod("tickAutoBolt");
        Class<?> shootKeyClass = Class.forName("com.tacz.guns.client.input.ShootKey");
        autoShoot = shootKeyClass.getMethod("autoShoot", net.neoforged.neoforge.client.event.ClientTickEvent.Post.class);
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
            if (gun == null) {
                lastStep = 0L;
                return;
            }
            long now = System.nanoTime();
            // mira e posicao reais para o servidor corrigir a bala (ele so conhece as do ultimo tick lento): ate 60 vezes por segundo
            if (now - lastLive >= 16_000_000L) {
                lastLive = now;
                float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
                net.minecraft.world.phys.Vec3 pos = p.getPosition(pt);
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                        new com.sandevistanmod.net.LiveAimPayload(p.getYRot(), p.getXRot(), pos.x, pos.y, pos.z));
            }
            if (now - lastStep < 50_000_000L) return;
            lastStep = lastStep == 0L || now - lastStep > 150_000_000L ? now : lastStep + 50_000_000L;
            // 1) destrava o proximo tiro sem esperar o proximo tick do cliente
            if (holderField != null) {
                Object holder = holderField.get(p);
                if (holder != null) tickStateLock.invoke(holder);
            }
            // 2) o TaCZ le o botao de tiro so uma vez por tick (pistola/shotgun: um clique rapido some; automatica: 1 tiro por tick).
            //    Roda a mesma rotina dele a cada quadro: cobre automatica, semiautomatica e rajada.
            if (mc.screen == null && mc.mouseHandler.isMouseGrabbed()) {
                autoShoot.invoke(null, new net.neoforged.neoforge.client.event.ClientTickEvent.Post());
            }
            // 3) bomba da shotgun / ferrolho: comeca na hora, sem esperar o tick
            if (boltField != null) {
                Object bolt = boltField.get(p);
                if (bolt != null) tickAutoBolt.invoke(bolt);
            }
        } catch (Throwable t) {
            failed = true;
            SandevistanMod.LOGGER_WARN("TaCZ compatibility disabled: " + t);
        }
    }
}
