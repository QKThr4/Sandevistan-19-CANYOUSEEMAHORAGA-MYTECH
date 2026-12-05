package com.sandevistanmod.logic;

import com.sandevistanmod.SandevistanMod;
import java.lang.reflect.Method;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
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

    /**
     * Correcao do desvio da bala com o tempo desacelerado. O EntityKineticBullet do TaCZ (a) soma a velocidade do
     * atirador a bala (shootFromRotation, como uma flecha vanilla) e (b) nasce no ponto medio entre a posicao antiga e a
     * atual do atirador. Com um Sandevistan forte o jogador anda muito por tick, entao a bala nascia atras e desviava
     * para o lado. Aqui desfazemos as duas coisas, so quando o mundo esta desacelerado.
     */
    @SubscribeEvent
    public static void onBulletJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || !(e.getEntity() instanceof Projectile p)) return;
        if (!e.getEntity().getClass().getName().startsWith("com.tacz.guns.entity.")) return;
        if (!(p.getOwner() instanceof ServerPlayer sp)) return;
        if (sp.server.tickRateManager().tickrate() >= 19.9f) return;
        if (p.getPersistentData().getBoolean("sandevistan_fixed")) return;
        p.getPersistentData().putBoolean("sandevistan_fixed", true);
        Vec3 d = sp.getDeltaMovement();
        p.setDeltaMovement(p.getDeltaMovement().subtract(d.x, sp.onGround() ? 0.0 : d.y, d.z));
        p.setPos(p.getX() + (sp.getX() - sp.xOld) / 2.0, p.getY() + (sp.getY() - sp.yOld) / 2.0, p.getZ() + (sp.getZ() - sp.zOld) / 2.0);
        p.xo = p.getX();
        p.yo = p.getY();
        p.zo = p.getZ();
    }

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
