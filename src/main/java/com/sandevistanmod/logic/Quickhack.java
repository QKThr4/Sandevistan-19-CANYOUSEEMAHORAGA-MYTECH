package com.sandevistanmod.logic;

import com.sandevistanmod.SandevistanMod;
import com.sandevistanmod.data.SandevistanData;
import com.sandevistanmod.data.Tx;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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

    public static final int COUNT = 11;
    public static final String[] KEYS = {"short_circuit", "paralysis", "memory_wipe", "ping", "contagion", "cyberware_malfunction", "cyberpsychosis", "interact", "overheat", "overload", "area_burst"};
    /** Custo em RAM do Cyberdeck. */
    public static final int[] COST = {3, 4, 3, 2, 5, 6, 7, 2, 4, 5, 8};
    public static final float[] CD = {8f, 15f, 20f, 12f, 20f, 25f, 30f, 10f, 20f, 40f, 35f};
    /** Tier minimo do Deck para instalar/usar o hack. */
    public static final int[] MIN_TIER = {1, 1, 1, 1, 2, 2, 2, 1, 2, 3, 3};
    /** Chips que cabem por tier do Deck. */
    public static final int[] SLOTS = {2, 3, 4};
    public static final double RANGE = 24.0;

    private static final int K_CRAZY = 1;
    private static final int K_WIPE = 2;

    public static int count(int mask) {
        return Integer.bitCount(mask & 0x7FF);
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
        SandevistanLogic.bar(p, Tx.t(ChatFormatting.AQUA, "quickhack.installed", Component.translatable("item.sandevistan.quickhack_" + KEYS[hack])));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 1.6f);
        return true;
    }

    /** Aba de Hacks: tira o hack do Deck e devolve o chip ao inventario (cai no chao se estiver cheio). */
    public static void removeToInventory(ServerPlayer p, int hack) {
        if (hack < 0 || hack >= COUNT || !remove(p, hack)) return;
        net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(com.sandevistanmod.registry.ModRegistries.QUICKHACKS.get(hack).get());
        if (!p.getInventory().add(st)) p.drop(st, false);
    }

    /** Aba de Hacks: instala um chip que o jogador tem no inventario. */
    public static void installFromInventory(ServerPlayer p, int hack) {
        if (hack < 0 || hack >= COUNT) return;
        var item = com.sandevistanmod.registry.ModRegistries.QUICKHACKS.get(hack).get();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            net.minecraft.world.item.ItemStack st = p.getInventory().getItem(i);
            if (st.is(item)) {
                if (install(p, hack)) st.shrink(1);
                return;
            }
        }
    }

    /** Agachado com o chip na mao: tira do Deck o hack igual a ele (o item volta). */
    public static boolean remove(ServerPlayer p, int hack) {
        SandevistanData d = SandevistanData.get(p);
        if ((d.hacks & (1 << hack)) == 0) return false;
        d.hacks &= ~(1 << hack);
        SandevistanLogic.bar(p, Tx.t(ChatFormatting.YELLOW, "quickhack.removed"));
        return true;
    }

    /** Gasta niveis de XP para +1 de RAM base (6 -> 14). Custo: RAM base - 1 niveis. */
    public static void upgradeRam(ServerPlayer p) {
        SandevistanData d = SandevistanData.get(p);
        if (d.extTier(SandevistanData.EXT_DECK) == 0) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "quickhack.nodeck"));
            return;
        }
        if (d.ramBase >= SandevistanData.RAM_CAP) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.YELLOW, "quickhack.ramfull"));
            return;
        }
        int cost = ramUpgradeCost(d.ramBase);
        boolean creative = p.getAbilities().instabuild;
        if (!creative && p.experienceLevel < cost) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "quickhack.noxp", cost));
            return;
        }
        if (!creative) p.giveExperienceLevels(-cost);
        d.ramBase++;
        d.ram = Math.min(d.ramMax(), Math.max(0, d.ram) + 1);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.6f);
        SandevistanLogic.bar(p, Tx.t(ChatFormatting.AQUA, "quickhack.ramup", d.ramMax(), d.ramMax()));
        SandevistanLogic.send(p, d);
    }

    public static int ramUpgradeCost(int base) {
        return Math.max(1, base - 1);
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
        if (d.ram < COST[hack]) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "quickhack.noram", COST[hack], d.ram));
            return;
        }
        LivingEntity t = null;
        if (hack != 3 && hack != 7) {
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
                int ticks = 100; // 5 s, Veneno III
                for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(5), e -> e != p && e.isAlive())) {
                    le.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, 2));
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
                else {
                    t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, (int) (160 * k), 0));
                    if (t instanceof ServerPlayer tp) SandevistanLogic.addPsy(tp, 5f);
                }
                zap(sl, t);
            }
            case 7 -> { // Interacao: age sobre o bloco mirado (redstone, TNT, portas, Carregador)
                var hit = p.pick(RANGE, 1f, false);
                if (!(hit instanceof net.minecraft.world.phys.BlockHitResult bh) || hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK
                        || !interact(p, sl, bh.getBlockPos(), k)) {
                    SandevistanLogic.bar(p, Tx.t(ChatFormatting.YELLOW, "quickhack.nointeract"));
                    return;
                }
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, bh.getBlockPos().getX() + 0.5, bh.getBlockPos().getY() + 0.5, bh.getBlockPos().getZ() + 0.5, 18, 0.3, 0.3, 0.3, 0.15);
            }
            case 8 -> { // Superaquecimento: fogo e lentidao III
                int ticks = (int) (120 * k);
                t.setRemainingFireTicks(ticks);
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2));
                zap(sl, t);
            }
            case 9 -> { // Sobrecarga de Sistema: jogador perde a energia e o Sandevistan; mob/robo fica atordoado
                if (t instanceof ServerPlayer tp) {
                    SandevistanData td = SandevistanData.get(tp);
                    SandevistanLogic.drainEnergy(td, td.batEnergy + td.reactorEnergy + 1f);
                    SandevistanLogic.forceCooldown(tp);
                    tp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
                } else {
                    int ticks = (int) ((isRobot(t) ? 160 : 100) * k);
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, true));
                    t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 3));
                    if (t instanceof Mob m) m.setTarget(null);
                }
                zap(sl, t);
            }
            case 10 -> { // Hack em Area: curto-circuito em todos num raio de 6 blocos do alvo
                final LivingEntity center = t;
                for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, center.getBoundingBox().inflate(6), e -> e != p && e.isAlive()
                        && e.distanceToSqr(center) <= 36.0)) {
                    le.hurt(p.damageSources().lightningBolt(), (isRobot(le) ? 12f : 6f) * k);
                    zap(sl, le);
                }
            }
            default -> {}
        }
        d.ram -= COST[hack];
        d.hackCd[hack] = CD[hack];
        sl.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.8f);
        SandevistanLogic.bar(p, Tx.t(ChatFormatting.AQUA, "quickhack.cast", Component.translatable("item.sandevistan.quickhack_" + KEYS[hack])));
    }

    // ---------- Interacao com blocos ----------
    private record BlockFx(UUID owner, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim, net.minecraft.core.BlockPos pos,
                           int[] left, net.minecraft.world.level.block.state.BlockState orig, int kind, int forced) {}

    private static final List<BlockFx> BLOCK_FX = new ArrayList<>();
    private static final int B_LEVER = 1;
    private static final int B_SIGNAL = 2; // sinal de redstone forcado (0/15) via HackSignal
    private static final int B_LAMP = 4;   // lampada: acende/apaga a forca durante o efeito

    private static void later(ServerPlayer p, ServerLevel sl, net.minecraft.core.BlockPos pos, int ticks,
                              net.minecraft.world.level.block.state.BlockState orig, int kind, int forced) {
        BLOCK_FX.add(new BlockFx(p.getUUID(), sl.dimension(), pos.immutable(), new int[] {ticks}, orig, kind, forced));
    }

    /** Liga/desliga por um tempo, abre portas, acende TNT, trava Carregadores. Devolve false se o bloco nao e hackeavel. */
    private static boolean interact(ServerPlayer p, ServerLevel sl, net.minecraft.core.BlockPos pos, float k) {
        var st = sl.getBlockState(pos);
        var b = st.getBlock();
        int ticks = (int) (100 * k);
        if (b instanceof net.minecraft.world.level.block.TntBlock) {
            sl.removeBlock(pos, false);
            b.onCaughtFire(st, sl, pos, null, p);
            return true;
        }
        if (b instanceof net.minecraft.world.level.block.DoorBlock door) {
            door.setOpen(p, sl, st, pos, !st.getValue(net.minecraft.world.level.block.DoorBlock.OPEN));
            return true;
        }
        if (b instanceof net.minecraft.world.level.block.TrapDoorBlock || b instanceof net.minecraft.world.level.block.FenceGateBlock) {
            var prop = net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;
            boolean open = st.getValue(prop);
            sl.setBlock(pos, st.setValue(prop, !open), 10);
            sl.playSound(null, pos, open ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1f, 1f);
            return true;
        }
        if (b instanceof net.minecraft.world.level.block.LeverBlock lever) {
            lever.pull(st, sl, pos, null);
            later(p, sl, pos, ticks, st, B_LEVER, 0);
            return true;
        }
        if (b instanceof net.minecraft.world.level.block.ButtonBlock btn) {
            if (!st.getValue(net.minecraft.world.level.block.ButtonBlock.POWERED)) btn.press(st, sl, pos, null);
            return true;
        }
        var lit = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
        if (b instanceof net.minecraft.world.level.block.RedstoneLampBlock) {
            boolean now = st.getValue(lit);
            sl.setBlock(pos, st.setValue(lit, !now), 2);
            later(p, sl, pos, ticks, st, B_LAMP, now ? 0 : 1);
            return true;
        }
        // Componentes de redstone: ligado -> fica DESLIGADO por um tempo; desligado -> fica LIGADO por um tempo (sem trocar o bloco)
        boolean on;
        if (b instanceof net.minecraft.world.level.block.RedStoneWireBlock) on = st.getValue(net.minecraft.world.level.block.RedStoneWireBlock.POWER) > 0;
        else if (b instanceof net.minecraft.world.level.block.RedstoneTorchBlock) on = st.getValue(lit);
        else if (b instanceof net.minecraft.world.level.block.DiodeBlock || b instanceof net.minecraft.world.level.block.ObserverBlock)
            on = st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED);
        else if (b == net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK) on = true;
        else return interactEnergy(sl, pos, ticks);
        int force = on ? 0 : 15;
        HackSignal.put(sl, pos, force);
        if (b instanceof net.minecraft.world.level.block.RedStoneWireBlock) {
            sl.setBlock(pos, st.setValue(net.minecraft.world.level.block.RedStoneWireBlock.POWER, force), 3);
        } else if (b instanceof net.minecraft.world.level.block.RedstoneTorchBlock) {
            sl.setBlock(pos, st.setValue(lit, force > 0), 2);
        }
        HackSignal.notify(sl, pos);
        later(p, sl, pos, ticks, st, B_SIGNAL, force);
        return true;
    }

    private static boolean interactEnergy(ServerLevel sl, net.minecraft.core.BlockPos pos, int ticks) {
        if (sl.getBlockEntity(pos) instanceof com.sandevistanmod.energy.EnergyBlockEntity be) {
            be.hackedUntil = sl.getGameTime() + ticks * 2L;
            return true;
        }
        return false;
    }

    private static void blockTick(ServerPlayer p) {
        if (BLOCK_FX.isEmpty()) return;
        var it = BLOCK_FX.iterator();
        while (it.hasNext()) {
            BlockFx fx = it.next();
            if (!fx.owner().equals(p.getUUID()) && p.server.getPlayerList().getPlayer(fx.owner()) != null) continue; // dono offline: qualquer jogador termina o efeito
            ServerLevel sl = p.server.getLevel(fx.dim());
            if (sl == null || !sl.isLoaded(fx.pos())) { it.remove(); continue; }
            var lit = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
            if (fx.kind() == B_LAMP && fx.left()[0] > 1) {
                var h = sl.getBlockState(fx.pos());
                if (h.getBlock() == fx.orig().getBlock() && h.getValue(lit) != (fx.forced() == 1)) sl.setBlock(fx.pos(), h.setValue(lit, fx.forced() == 1), 2);
            }
            if (--fx.left()[0] > 0) continue;
            it.remove();
            var cur = sl.getBlockState(fx.pos());
            if (fx.kind() == B_SIGNAL) {
                HackSignal.remove(sl, fx.pos());
                if (cur.getBlock() == fx.orig().getBlock()) {
                    // volta ao estado original; os vizinhos recalculam
                    sl.setBlock(fx.pos(), fx.orig(), 3);
                    HackSignal.notify(sl, fx.pos());
                }
            } else if (fx.kind() == B_LAMP) {
                if (cur.getBlock() == fx.orig().getBlock()) sl.setBlock(fx.pos(), fx.orig(), 3);
            } else if (fx.kind() == B_LEVER && cur.getBlock() == fx.orig().getBlock()
                    && cur.getBlock() instanceof net.minecraft.world.level.block.LeverBlock lv) {
                lv.pull(cur, sl, fx.pos(), null);
            }
        }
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
        blockTick(p);
        int rm = d.ramMax();
        if (d.ram < 0) d.ram = rm;
        if (d.ram > rm) d.ram = rm;
        if (d.ram < rm) {
            d.deckRamT += dt;
            float per = d.ramPeriod();
            while (d.deckRamT >= per && d.ram < rm) {
                d.deckRamT -= per;
                d.ram++;
            }
        } else {
            d.deckRamT = 0f;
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
