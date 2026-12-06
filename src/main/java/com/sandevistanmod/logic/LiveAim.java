package com.sandevistanmod.logic;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Ultima mira/posicao em tempo real informada pelo cliente (o servidor so atualiza a do jogador a cada tick lento). */
public final class LiveAim {
    private LiveAim() {}

    public record Live(float yaw, float pitch, double x, double y, double z, long nanos) {}

    private static final Map<UUID, Live> MAP = new ConcurrentHashMap<>();

    public static void put(ServerPlayer sp, float yaw, float pitch, double x, double y, double z) {
        if (!Float.isFinite(yaw) || !Float.isFinite(pitch) || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return;
        // anti-trapaca: a posicao informada precisa estar perto da que o servidor conhece
        if (sp.distanceToSqr(x, y, z) > 24.0 * 24.0) return;
        MAP.put(sp.getUUID(), new Live(yaw, pitch, x, y, z, System.nanoTime()));
    }

    /** Dado recente (menos de 250 ms) ou null. */
    public static Live fresh(ServerPlayer sp) {
        Live l = MAP.get(sp.getUUID());
        return l != null && System.nanoTime() - l.nanos() < 250_000_000L ? l : null;
    }

    public static void clear(UUID id) {
        MAP.remove(id);
    }

    /** Gira o vetor v pela mesma rotacao que leva a direcao 'from' em 'to' (formula de Rodrigues). */
    public static Vec3 rotate(Vec3 v, Vec3 from, Vec3 to) {
        Vec3 axis = from.cross(to);
        double s = axis.length();
        double c = from.dot(to);
        if (s < 1.0e-7) return v;
        Vec3 k = axis.scale(1.0 / s);
        double ang = Math.atan2(s, c);
        double cos = Math.cos(ang);
        double sin = Math.sin(ang);
        return v.scale(cos).add(k.cross(v).scale(sin)).add(k.scale(k.dot(v) * (1.0 - cos)));
    }
}
