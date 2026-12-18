package com.sandevistanmod.logic;

import com.sandevistanmod.SandevistanMod;
import com.sandevistanmod.data.SandevistanData;
import com.sandevistanmod.data.Tx;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Deck de Quickhack (Netrunner): chips de hacks instalados no deck, usados pela roleta de habilidades. */
public final class Quickhack {
    private Quickhack() {}

    public static final int COUNT = 8;
    public static final String[] KEYS = {"short_circuit", "paralysis", "memory_wipe", "ping", "contagion", "cyberware_malfunction", "cyberpsychosis", "suicide"};
    public static final int[] COST = {250, 300, 200, 150, 400, 450, 600, 1500};
    public static final float[] CD = {8f, 15f, 20f, 12f, 20f, 25f, 30f, 90f};
    /** Tier minimo do Deck para instalar/usar o hack. */
    public static final int[] MIN_TIER = {1, 1, 1, 1, 2, 2, 2, 3};
    /** Chips que cabem por tier do Deck. */
    public static final int[] SLOTS = {2, 3, 4};
    public static final double RANGE = 24.0;

    private static final int K_CRAZY = 1;
    private static final int K_WIPE = 2;

    public static int count(int mask) {
        return Integer.bitCount(mask & 0xFF);
    }

    /** Instala o chip no Deck. Devolve true se foi instalado (o item e consumido). */
    public static boolean install(ServerPlayer p, int hack) {
        SandevistanData d = SandevistanData.get(p);
        int tier = d.extTier(SandevistanData.EXT_DECK);
        if (tier == 0) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "quickhack.nodeck"));
            return false;
        }
        if ((d.hacks & (1 << hack)) != 0) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.YELLOW, "quickhack.already"));
            return false;
        }
        if (tier < MIN_TIER[hack]) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "quickhack.tier", MIN_TIER[hack]));
            return false;
        }
        if (count(d.hacks) >= SLOTS[Math.min(2, tier - 1)]) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "quickhack.full"));
            return false;
        }
        d.hacks |= 1 << hack;
        SandevistanLogic.bar(p, Tx.t(ChatFormatting.AQUA, "quickhack.installed", Tx.t("item.sandevistan.quickhack_" + KEYS[hack])));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 1.6f);
        return true;
    }

    /** Agachado com o chip na mao: tira do Deck o hack igual a ele (o item volta). */
    public static boolean remove(ServerPlayer p, int hack) {
        SandevistanData d = SandevistanData.get(p);
        if ((d.hacks & (1 << hack)) == 0) return false;
        d.hacks &= ~(1 << hack);
        SandevistanLogic.bar(p, Tx.t(ChatFormatting.YELLOW, "quickhack.removed"));
        return true;
    }

    private static LivingEntity target(ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(RANGE));
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (LivingEntity le : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1.5), e -> e != p && e.isAlive() && !e.isSpectator())) {
            var hit = le.getBoundingBox().inflate(0.35).clip(eye, end);
            if (hit.isEmpty()) continue;
            double dist = eye.distanceToSqr(hit.get());
            if (dist < bestD) {
                bestD = dist;
                best = le;
            }
        }
        return best;
    }

    private static boolean isRobot(LivingEntity e) {
        var k = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
        return k.getNamespace().equals(SandevistanMod.MODID) && k.getPath().startsWith("robo");
    }

    public static void cast(ServerPlayer p, int hack) {
        if (hack < 0 || hack >= COUNT) return;
        SandevistanData d = SandevistanData.get(p);
        int tier = d.extTier(SandevistanData.EXT_DECK);
        if (tier == 0 || (d.hacks & (1 << hack)) == 0) return;
        if (d.hackCd[hack] > 0f) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.YELLOW, "quickhack.cooldown", (int) Math.ceil(d.hackCd[hack])));
            return;
        }
        if (!d.hasEnergy() || d.energyNow() < COST[hack]) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "quickhack.noenergy", COST[hack]));
            return;
        }
        LivingEntity t = null;
        if (hack != 3) {
            t = target(p);
            if (t == null) {
                SandevistanLogic.bar(p, Tx.t(ChatFormatting.YELLOW, "quickhack.notarget"));
                return;
            }
        }
        float k = 1f + 0.25f * (tier - 1); // duracao e dano crescem com o tier do Deck
        ServerLevel sl = p.serverLevel();
        switch (hack) {
            case 0 -> { // Curto-Circuito: forte em robos
                float dmg = (isRobot(t) ? 12f : 6f) * k;
                t.hurt(p.damageSources().lightningBolt(), dmg);
                zap(sl, t);
            }
            case 1 -> { // Paralisia
                int ticks = (int) (120 * k);
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, true));
                t.addEffect(new MobEffectInstance(MobEffects.JUMP, ticks, 128, false, false));
                zap(sl, t);
            }
            case 2 -> { // Limpar Memoria
                if (t instanceof Mob m) {
                    m.setTarget(null);
                    m.setLastHurtByMob(null);
                    d.hackFx.add(new Object[] {t.getUUID(), K_WIPE, (int) (200 * k)});
                } else {
                    t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (int) (80 * k), 0));
                }
                zap(sl, t);
            }
            case 3 -> { // Ping: revela tudo por perto
                for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32), e -> e != p && e.isAlive())) {
                    le.addEffect(new MobEffectInstance(MobEffects.GLOWING, (int) (160 * k), 0, false, false));
                }
                sl.sendParticles(ParticleTypes.GLOW, p.getX(), p.getY() + 1, p.getZ(), 30, 1.5, 0.8, 1.5, 0.02);
            }
            case 4 -> { // Contagio: veneno que passa para os proximos
                int ticks = (int) (140 * k);
                for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(5), e -> e != p && e.isAlive())) {
                    le.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, tier > 1 ? 1 : 0));
                    zap(sl, le);
                }
            }
            case 5 -> { // Falha de Ciberware: desliga o implante / enfraquece o robo
                int ticks = (int) (200 * k);
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 2));
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
                if (t instanceof Mob m) m.setTarget(null);
                if (t instanceof ServerPlayer tp) SandevistanLogic.forceCooldown(tp);
                zap(sl, t);
            }
            case 6 -> { // Ciberpsicose: ataca os aliados dele
                if (t instanceof Mob) d.hackFx.add(new Object[] {t.getUUID(), K_CRAZY, (int) (160 * k)});
                else t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, (int) (160 * k), 0));
                zap(sl, t);
            }
            case 7 -> { // Suicidio: mata (chefes resistem; jogador perde 6 coracoes cravados)
                if (t instanceof ServerPlayer tp) {
                    float h = tp.getHealth();
                    if (h > 12f) tp.setHealth(h - 12f); else tp.kill();
                } else if (t.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES)) {
                    t.hurt(p.damageSources().magic(), 20f);
                } else {
                    t.kill();
                }
                zap(sl, t);
            }
            default -> {}
        }
        SandevistanLogic.drainEnergy(d, COST[hack]);
        d.hackCd[hack] = CD[hack];
        sl.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.8f);
        SandevistanLogic.bar(p, Tx.t(ChatFormatting.AQUA, "quickhack.cast", Tx.t("item.sandevistan.quickhack_" + KEYS[hack])));
    }

    private static void zap(ServerLevel sl, LivingEntity t) {
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), 18, 0.3, 0.4, 0.3, 0.15);
    }

    /** A cada tick do jogador: recargas e efeitos que duram (Ciberpsicose, Limpar Memoria). */
    public static void tick(ServerPlayer p, SandevistanData d, float dt) {
        if (d.extTier(SandevistanData.EXT_DECK) == 0) {
            d.hacks = 0;
            d.hackFx.clear();
            return;
        }
        for (int i = 0; i < COUNT; i++) if (d.hackCd[i] > 0f) d.hackCd[i] = Math.max(0f, d.hackCd[i] - dt);
        if (d.hackFx.isEmpty()) return;
        ServerLevel sl = p.serverLevel();
        List<Object[]> done = new ArrayList<>();
        for (Object[] fx : d.hackFx) {
            int left = (Integer) fx[2] - 1;
            fx[2] = left;
            var e = sl.getEntity((UUID) fx[0]);
            if (left <= 0 || !(e instanceof Mob m) || !m.isAlive()) {
                done.add(fx);
                continue;
            }
            if ((Integer) fx[1] == K_WIPE) {
                if (left % 5 == 0) {
                    m.setTarget(null);
                    m.setLastHurtByMob(null);
                }
            } else if (left % 10 == 0) {
                LivingEntity near = null;
                double bd = 144.0;
                for (LivingEntity o : sl.getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(12), x -> x != m && x != p && x.isAlive())) {
                    double dd = o.distanceToSqr(m);
                    if (dd < bd) {
                        bd = dd;
                        near = o;
                    }
                }
                m.setTarget(near);
            }
        }
        d.hackFx.removeAll(done);
    }
}
