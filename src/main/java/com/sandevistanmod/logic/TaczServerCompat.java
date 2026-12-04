package com.sandevistanmod.logic;

import com.sandevistanmod.SandevistanMod;
import java.lang.reflect.Method;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Compatibilidade com o TaCZ (lado do servidor, por reflexao). Com o mundo desacelerado o servidor so sincroniza o
 * inventario a cada tick lento; o cliente do TaCZ le a municao/cano da arma desse inventario e, antes da atualizacao,
 * deixava atirar de novo (varios tiros antes da shotgun puxar a bomba). Logo depois de cada tiro o inventario e enviado
 * na hora.
 */
@EventBusSubscriber(modid = SandevistanMod.MODID)
public final class TaczServerCompat {
    private TaczServerCompat() {}

    private static boolean registered;

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void start(ServerAboutToStartEvent e) {
        if (registered || !ModList.get().isLoaded("tacz")) return;
        try {
            Class<?> cls = Class.forName("com.tacz.guns.api.event.common.GunShootEvent");
            Method shooterGetter = null;
            for (Method m : cls.getMethods()) {
                if (m.getParameterCount() == 0 && LivingEntity.class.isAssignableFrom(m.getReturnType())) {
                    shooterGetter = m;
                    break;
                }
            }
            if (shooterGetter == null) throw new IllegalStateException("shooter getter not found");
            final Method getter = shooterGetter;
            Consumer<Event> listener = ev -> {
                try {
                    if (getter.invoke(ev) instanceof ServerPlayer sp && sp.server.tickRateManager().tickrate() < 19.9f) {
                        // roda depois que o tiro termina (a tarefa entra na fila do servidor)
                        sp.server.execute(() -> {
                            sp.inventoryMenu.broadcastChanges();
                            if (sp.containerMenu != sp.inventoryMenu) sp.containerMenu.broadcastChanges();
                        });
                    }
                } catch (Throwable ignored) {
                    // sem efeito: so deixa de sincronizar mais cedo
                }
            };
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, (Class) cls, (Consumer) listener);
            registered = true;
        } catch (Throwable t) {
            registered = true;
            SandevistanMod.LOGGER_WARN("TaCZ server compatibility disabled: " + t);
        }
    }
}
