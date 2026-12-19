package com.sandevistanmod.logic;

import com.sandevistanmod.data.SandevistanData;
import com.sandevistanmod.data.Tx;
import com.sandevistanmod.registry.ModRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Implantes extras (botas, jetpack, XP, scanner, olhos): instalados no Ripperdoc; tudo que gasta energia usa a bateria. */
public final class ExtLogic {
    private ExtLogic() {}

    // ---------- Ripperdoc ----------
    /** Codifica o pedido de instalar (negativo, para nao colidir com os codigos antigos do doutor). */
    public static int installCode(int slot, int tier, int eyeType) {
        return -(1 + slot * 100 + tier * 10 + eyeType);
    }

    public static int removeCode(int slot) {
        return -(10000 + slot);
    }

    /** Trata os codigos negativos de DoctorActionPayload. */
    public static void doctor(ServerPlayer p, int action) {
        int v = -action;
        if (v >= 30000) {
            repair(p, v - 30000);
            return;
        }
        if (v >= 20000) {
            Quests.action(p, v - 20000);
            return;
        }
        if (v >= 10000) {
            remove(p, v - 10000);
            return;
        }
        v -= 1;
        install(p, v / 100, (v / 10) % 10, v % 10);
    }

    private static void install(ServerPlayer p, int slot, int tier, int eyeType) {
        SandevistanData d = SandevistanData.get(p);
        if (slot < 0 || slot >= SandevistanData.EXT_COUNT || tier < 1 || tier > SandevistanData.maxExtTier(slot)) return;
        if (slot == SandevistanData.EXT_EYE && (eyeType < 1 || eyeType > 4)) return;
        if (slot == SandevistanData.EXT_EYE && eyeType == 4 && tier > 1) return;
        if (slot == SandevistanData.EXT_INJECTOR && tier > 1) return;
        if (slot == SandevistanData.EXT_BREATH && (eyeType < 0 || eyeType > 1)) return;
        if (d.ext[slot] != 0) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "already"));
            return;
        }
        if (SandevistanData.extNeedsNeural(slot) && !d.neural) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "need.neural"));
            return;
        }
        if (slot == SandevistanData.EXT_TENDON && (d.legR || d.legL)) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "tendon.have.legs"));
            return;
        }
        boolean creative = p.getAbilities().instabuild;
        net.minecraft.world.item.Item item = ModRegistries.extItem(slot, tier, eyeType);
        int cost = SandevistanData.extCost(slot, tier, eyeType);
        if (!creative && !SandevistanLogic.hasItem(p, item)) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "clinic.noitem"));
            return;
        }
        if (!creative && p.getHealth() <= SandevistanLogic.IMPLANT_DAMAGE + 1f) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "lowhp", SandevistanLogic.IMPLANT_HEARTS));
            return;
        }
        if (!creative && SandevistanLogic.countEmeralds(p) < cost) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "clinic.noemerald", cost));
            return;
        }
        int dur = SandevistanData.MANTIS_MAX;
        if (!creative) {
            SandevistanLogic.takeEmeralds(p, cost);
            if (slot == SandevistanData.EXT_MANTIS_R || slot == SandevistanData.EXT_MANTIS_L) dur = takeBlade(p, item);
            else SandevistanLogic.takeItem(p, item);
        }
        d.ext[slot] = tier;
        if (slot == SandevistanData.EXT_MANTIS_R) d.mantisDur[0] = dur;
        if (slot == SandevistanData.EXT_MANTIS_L) d.mantisDur[1] = dur;
        if (slot == SandevistanData.EXT_EYE) {
            d.eyeType = eyeType;
            d.eyeOn = false;
        }
        if (slot == SandevistanData.EXT_BREATH) d.lungType = eyeType;
        SandevistanLogic.send(p, d);
        SandevistanLogic.bar(p, Tx.t(ChatFormatting.GREEN, "implanted.short"));
        RipperdocTalk.afterImplant(p, d);
        // o dano da cirurgia vem por ultimo: nada que falhe nele pode perder o implante ja instalado
        p.hurt(p.damageSources().magic(), SandevistanLogic.IMPLANT_DAMAGE);
    }

    /** Tira do inventario a lamina em melhor estado e devolve a durabilidade que ela tinha. */
    private static int takeBlade(ServerPlayer p, net.minecraft.world.item.Item item) {
        ItemStack best = ItemStack.EMPTY;
        for (ItemStack s : p.getInventory().items) {
            if (s.is(item) && (best.isEmpty() || s.getDamageValue() < best.getDamageValue())) best = s;
        }
        if (best.isEmpty()) {
            for (ItemStack s : p.getInventory().offhand) if (s.is(item)) best = s;
        }
        if (best.isEmpty()) return SandevistanData.MANTIS_MAX;
        int dur = Math.max(0, best.getMaxDamage() - best.getDamageValue());
        best.shrink(1);
        return dur;
    }

    private static void remove(ServerPlayer p, int slot) {
        SandevistanData d = SandevistanData.get(p);
        if (slot < 0 || slot >= SandevistanData.EXT_COUNT || d.ext[slot] == 0) {
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "noimplant"));
            return;
        }
        refundRemove(p, slot);
        SandevistanLogic.send(p, d);
        SandevistanLogic.bar(p, Tx.t(ChatFormatting.YELLOW, "removed"));
        RipperdocTalk.afterRemove(p);
    }

    /** Tira o implante e devolve o item ao inventario (sem mensagens). */
    static void refundRemove(ServerPlayer p, int slot) {
        SandevistanData d = SandevistanData.get(p);
        ItemStack back = new ItemStack(ModRegistries.extItem(slot, d.ext[slot], d.sub(slot)));
        if (slot == SandevistanData.EXT_MANTIS_R || slot == SandevistanData.EXT_MANTIS_L) {
            int dur = d.mantisDur[slot == SandevistanData.EXT_MANTIS_R ? 0 : 1];
            back.setDamageValue(SandevistanData.MANTIS_MAX - Math.max(0, dur));
        }
        SandevistanLogic.give(p, back);
        d.ext[slot] = 0;
        if (slot == SandevistanData.EXT_DECK) {
            // os chips de hack instalados voltam para o jogador
            for (int h = 0; h < com.sandevistanmod.logic.Quickhack.COUNT; h++) {
                if ((d.hacks & (1 << h)) != 0) SandevistanLogic.give(p, new ItemStack(ModRegistries.QUICKHACKS.get(h).get()));
            }
            d.hacks = 0;
        }
        if (slot == SandevistanData.EXT_INJECTOR) {
            // os remedios da caixa voltam para o jogador
            for (int k = 0; k < d.injBox.getContainerSize(); k++) {
                ItemStack st = d.injBox.removeItemNoUpdate(k);
                if (!st.isEmpty()) SandevistanLogic.give(p, st);
            }
        }
        if (slot == SandevistanData.EXT_EYE) {
            d.eyeOn = false;
            d.eyeType = 0;
            d.laserCharge = 0f;
            if (!d.active) p.removeEffect(MobEffects.NIGHT_VISION);
        }
        if (slot == SandevistanData.EXT_BREATH) d.lungType = 0;
        if (slot == SandevistanData.EXT_XRAY) d.xrayOn = 0f;
    }

    // ---------- energia ----------
    private static float mult(SandevistanData d) {
        return SandevistanLogic.energyMult(d.energyUsers());
    }

    /** Gasta fe por segundo (vezes o multiplicador de implantes e dt). */
    private static boolean drain(SandevistanData d, float perSecond, float dt) {
        d.feRate += perSecond * mult(d);
        return SandevistanLogic.drainEnergy(d, perSecond * mult(d) * dt);
    }

    private static boolean pay(SandevistanData d, float cost) {
        float c = cost * mult(d);
        if (d.energyNow() < c) return false;
        SandevistanLogic.drainEnergy(d, c);
        return true;
    }

    // ---------- Canhao de Braco ----------
    private static int countTnt(ServerPlayer p) {
        int n = 0;
        for (ItemStack st : p.getInventory().items) if (st.is(net.minecraft.world.item.Items.TNT)) n += st.getCount();
        for (ItemStack st : p.getInventory().offhand) if (st.is(net.minecraft.world.item.Items.TNT)) n += st.getCount();
        return n;
    }

    private static void takeTnt(ServerPlayer p, int n) {
        for (ItemStack st : p.getInventory().items) {
            if (n <= 0) return;
            if (st.is(net.minecraft.world.item.Items.TNT)) {
                int k = Math.min(n, st.getCount());
                st.shrink(k);
                n -= k;
            }
        }
        for (ItemStack st : p.getInventory().offhand) {
            if (n <= 0) return;
            if (st.is(net.minecraft.world.item.Items.TNT)) {
                int k = Math.min(n, st.getCount());
                st.shrink(k);
                n -= k;
            }
        }
    }

    /**
     * Dispara o(s) canhao(oes): cada um gasta 1 TNT do inventario e 400 FE; recarga de 15 s compartilhada.
     * Com os dois bracos, os dois disparam juntos. Alvo opcional (disparo automatico da psicose).
     */
    public static void fireCannon(ServerPlayer p, SandevistanData d, boolean auto) {
        fireCannon(p, d, auto, null);
    }

    public static void fireCannon(ServerPlayer p, SandevistanData d, boolean auto, net.minecraft.world.entity.LivingEntity target) {
        int tr = d.extTier(SandevistanData.EXT_CANNON_R);
        int tl = d.extTier(SandevistanData.EXT_CANNON_L);
        int n = (tr != 0 ? 1 : 0) + (tl != 0 ? 1 : 0);
        if (n == 0) return;
        if (d.cannonCd > 0f) {
            if (!auto) p.displayClientMessage(Tx.t(ChatFormatting.RED, "cannon.cd", Math.round(d.cannonCd)), true);
            return;
        }
        boolean creative = p.getAbilities().instabuild;
        int tnt = creative ? n : countTnt(p);
        if (tnt <= 0) {
            if (!auto) p.displayClientMessage(Tx.t(ChatFormatting.RED, "cannon.notnt"), true);
            return;
        }
        // quantos canhoes conseguem disparar (TNT e energia)
        int shots = Math.min(n, tnt);
        if (!creative) {
            if (!d.hasEnergy()) shots = 0;
            else shots = Math.min(shots, (int) (d.energyNow() / SandevistanData.CANNON_FE));
        }
        if (shots <= 0) {
            if (!auto) p.displayClientMessage(Tx.t(ChatFormatting.RED, "ext.noenergy"), true);
            return;
        }
        if (!creative) {
            takeTnt(p, shots);
            SandevistanLogic.drainEnergy(d, SandevistanData.CANNON_FE * shots);
        }
        net.minecraft.world.phys.Vec3 look = p.getLookAngle();
        if (target != null) look = target.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize();
        net.minecraft.world.phys.Vec3 right = look.cross(new net.minecraft.world.phys.Vec3(0, 1, 0)).normalize();
        boolean[] sides = n == 2 ? new boolean[] {true, false} : new boolean[] {tr != 0};
        int fired = 0;
        for (boolean isRight : sides) {
            if (fired >= shots) break;
            int tier = isRight ? tr : tl;
            if (tier == 0) continue;
            TntRocket r = new TntRocket(p.level(), p);
            double off = isRight ? 0.4 : -0.4;
            r.setPos(p.getX() + right.x * off + look.x * 0.6, p.getEyeY() - 0.25 + look.y * 0.6, p.getZ() + right.z * off + look.z * 0.6);
            r.shoot(look.x, look.y, look.z, SandevistanData.CANNON_SPEED[Math.min(2, tier - 1)], 0f);
            p.level().addFreshEntity(r);
            fired++;
        }
        d.cannonCd = SandevistanData.CANNON_COOLDOWN;
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.FIREWORK_ROCKET_LAUNCH, net.minecraft.sounds.SoundSource.PLAYERS, 1.2f, 0.7f);
        SandevistanLogic.send(p, d);
    }

    /** Recarga do canhao e, no apagao da ciberpsicose, disparo automatico contra o alvo mais proximo a mais de 8 blocos. */
    private static void cannonTick(ServerPlayer p, SandevistanData d, float dt) {
        if (d.cannonCd > 0f) d.cannonCd = Math.max(0f, d.cannonCd - dt);
        if (!d.blind || d.cannonCd > 0f || p.tickCount % 10 != 0) return;
        if (d.extTier(SandevistanData.EXT_CANNON_R) == 0 && d.extTier(SandevistanData.EXT_CANNON_L) == 0) return;
        net.minecraft.world.entity.LivingEntity best = null;
        double bd = 1e9;
        for (net.minecraft.world.entity.LivingEntity e : p.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                p.getBoundingBox().inflate(40.0), x -> x != p && x.isAlive() && !(x instanceof net.minecraft.world.entity.decoration.ArmorStand))) {
            double dist = e.distanceToSqr(p);
            if (dist > 64.0 && dist < bd && p.hasLineOfSight(e)) {
                bd = dist;
                best = e;
            }
        }
        if (best != null) fireCannon(p, d, true, best);
    }

    // ---------- acoes do jogador ----------
    public static void xray(ServerPlayer p, SandevistanData d) {
        int tier = d.extTier(SandevistanData.EXT_XRAY);
        if (tier == 0 || d.xrayOn > 0f) return;
        if (d.xrayCd > 0f) {
            p.displayClientMessage(Tx.t(ChatFormatting.RED, "xray.cd", (int) Math.ceil(d.xrayCd)), true);
            return;
        }
        if (!pay(d, 300f)) {
            p.displayClientMessage(Tx.t(ChatFormatting.RED, "ext.noenergy"), true);
            return;
        }
        d.xrayOn = 20f;
        d.xrayCd = SandevistanData.XRAY_COOLDOWN[tier - 1];
        SandevistanLogic.send(p, d);
    }

    public static void eye(ServerPlayer p, SandevistanData d) {
        int eye = d.eye();
        if (eye == 2 || eye == 4) {
            if (!d.eyeOn && !d.hasEnergy()) {
                p.displayClientMessage(Tx.t(ChatFormatting.RED, "ext.noenergy"), true);
                return;
            }
            d.eyeOn = !d.eyeOn;
            if (!d.eyeOn && eye == 4 && !d.active) p.removeEffect(MobEffects.NIGHT_VISION);
            SandevistanLogic.send(p, d);
        } else if (eye == 3 && d.laserCd <= 0f && d.laserCharge <= 0f) {
            if (d.energyNow() < 400f * mult(d)) {
                p.displayClientMessage(Tx.t(ChatFormatting.RED, "ext.noenergy"), true);
                return;
            }
            d.laserCharge = SandevistanData.LASER_CHARGE[d.extTier(SandevistanData.EXT_EYE) - 1];
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 1.6f);
        }
    }

    /** O laser carrega por um instante (os olhos brilham) e depois dispara. */
    private static void laserTick(ServerPlayer p, SandevistanData d, float dt) {
        if (d.laserCharge <= 0f) return;
        ServerLevel level = p.serverLevel();
        Vec3 eyes = p.getEyePosition().add(p.getLookAngle().scale(0.4));
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, eyes.x, eyes.y, eyes.z, 1, 0.1, 0.1, 0.1, 0.0);
        d.laserCharge -= dt;
        if (d.laserCharge > 0f) return;
        d.laserCharge = 0f;
        if (d.eye() != 3) return;
        if (!pay(d, 400f)) {
            p.displayClientMessage(Tx.t(ChatFormatting.RED, "ext.noenergy"), true);
            return;
        }
        fireLaser(p, d, level);
    }

    private static void fireLaser(ServerPlayer p, SandevistanData d, ServerLevel level) {
        d.laserCd = 3f;
        int tier = d.extTier(SandevistanData.EXT_EYE);
        Vec3 start = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        Vec3 far = start.add(dir.scale(32.0));
        BlockHitResult bh = level.clip(new ClipContext(start, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 end = bh.getType() == HitResult.Type.MISS ? far : bh.getLocation();
        AABB box = p.getBoundingBox().expandTowards(dir.scale(32.0)).inflate(1.0);
        EntityHitResult eh = ProjectileUtil.getEntityHitResult(level, p, start, end, box,
                en -> !en.isSpectator() && en.isPickable() && en != p);
        if (eh != null) {
            end = eh.getLocation();
            eh.getEntity().hurt(p.damageSources().playerAttack(p), SandevistanData.LASER_DAMAGE[tier - 1]);
            eh.getEntity().setRemainingFireTicks(60);
        }
        double len = end.subtract(start).length();
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(1.0f, 0.1f, 0.1f), 1.0f);
        for (double t = 0.8; t < len; t += 0.5) {
            Vec3 pt = start.add(dir.scale(t));
            level.sendParticles(dust, pt.x, pt.y - 0.1, pt.z, 1, 0, 0, 0, 0);
        }
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.6f, 1.8f);
    }

    // ---------- tick ----------
    public static void tick(ServerPlayer p, SandevistanData d, float dt) {
        if (d.laserCd > 0f) d.laserCd = Math.max(0f, d.laserCd - dt);
        if (d.xrayCd > 0f) d.xrayCd = Math.max(0f, d.xrayCd - dt);
        if (d.xrayOn > 0f) d.xrayOn = Math.max(0f, d.xrayOn - dt);
        d.feRate = 0f;
        Quests.tick(p, d, dt);
        energyTick(p, d, dt);
        mantisTick(d, dt);
        cannonTick(p, d, dt);
        injectorTick(p, d, dt);
        flight(p, d, dt);
        glide(p, d, dt);
        glideOne(p, d, dt);
        circulatoryTick(p, d, dt);
        legacyEye(p, d);
        breathTick(p, d);
        lungTick(p, d);
        eyeTick(p, d, dt);
        laserTick(p, d, dt);
        d.useShown = Math.round(d.feRate);
    }

    /** Lamina ligada gasta energia o tempo todo (4 FE/s por lamina inteira). */
    private static void mantisTick(SandevistanData d, float dt) {
        if (!d.mantisOn) return;
        // sem energia as laminas recolhem sozinhas e param de funcionar
        if (!d.hasEnergy()) {
            d.mantisOn = false;
            return;
        }
        int n = (d.mantisOk(0) ? 1 : 0) + (d.mantisOk(1) ? 1 : 0);
        if (n > 0) drain(d, 4f * n, dt);
    }

    /** Carregador por inducao: carrega a bateria equipada a partir do carregador ligado, dentro do alcance. */
    private static final net.minecraft.resources.ResourceLocation TENDON_SPEED = rl("tendon_speed");

    /** Tendoes de Jenkins: +30% de velocidade ao correr, caindo a +10% em T segundos de corrida; regenera na mesma velocidade parado. */
    private static void tendonTick(ServerPlayer p, SandevistanData d, float dt) {
        int tier = d.extTier(SandevistanData.EXT_TENDON);
        if (tier == 0) {
            d.tendon = -1f;
            SandevistanLogic.setMod(p, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, TENDON_SPEED, 0.0,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, false);
            return;
        }
        float t = SandevistanData.TENDON_TIME[tier - 1];
        if (d.tendon < 0f || d.tendon > t) d.tendon = t;
        double bonus = 0.0;
        if (p.isSprinting()) {
            d.tendon = Math.max(0f, d.tendon - dt);
            bonus = 0.10 + 0.20 * (d.tendon / t);
        } else {
            d.tendon = Math.min(t, d.tendon + dt);
        }
        SandevistanLogic.setMod(p, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, TENDON_SPEED, bonus,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, bonus > 0.0);
    }

    private static void inductionTick(ServerPlayer p, SandevistanData d) {
        if (d.indDim.isEmpty()) return;
        int tier = d.extTier(SandevistanData.EXT_INDUCT);
        if (tier == 0 || d.batType == 0) {
            if (tier == 0) d.indDim = "";
            return;
        }
        ServerLevel lv = p.serverLevel();
        if (!lv.dimension().location().toString().equals(d.indDim)) return;
        BlockPos pos = BlockPos.of(d.indPos);
        double r = SandevistanData.INDUCT_RANGE[tier - 1];
        if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > r * r) return;
        if (!lv.isLoaded(pos)) return;
        if (!(lv.getBlockEntity(pos) instanceof com.sandevistanmod.energy.EnergyBlockEntity be) || !be.isCharger()) {
            d.indDim = "";
            return;
        }
        int room = d.batOnlyCap() - d.batEnergy;
        if (room <= 0) return;
        int take = be.drawForInduction(Math.min(room, com.sandevistanmod.energy.EnergyBlockEntity.chargerIn(be.tier())));
        d.batEnergy += take;
    }

    /** Liga ou desliga o carregamento por inducao no carregador na posicao dada. */
    public static void setInduction(ServerPlayer p, BlockPos pos, boolean on) {
        SandevistanData d = SandevistanData.get(p);
        if (d.extTier(SandevistanData.EXT_INDUCT) == 0) return;
        if (!on) {
            d.indDim = "";
            SandevistanLogic.bar(p, Tx.t(ChatFormatting.YELLOW, "induct.off"));
            return;
        }
        if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64) return;
        if (!(p.serverLevel().getBlockEntity(pos) instanceof com.sandevistanmod.energy.EnergyBlockEntity be) || !be.isCharger()) return;
        d.indDim = p.serverLevel().dimension().location().toString();
        d.indPos = pos.asLong();
        SandevistanLogic.bar(p, Tx.t(ChatFormatting.AQUA, "induct.on", SandevistanData.INDUCT_RANGE[d.extTier(SandevistanData.EXT_INDUCT) - 1]));
    }

    /** Solar (so de dia, ao ar livre) e Reator Arc (sempre) recarregam a bateria; aviso unico quando a energia acaba. */
    private static void energyTick(ServerPlayer p, SandevistanData d, float dt) {
        if (d.batEnergy > d.batOnlyCap()) d.batEnergy = d.batOnlyCap();
        if (d.reactorEnergy > d.reactorCap()) d.reactorEnergy = d.reactorCap();
        inductionTick(p, d);
        tendonTick(p, d, dt);
        if (d.batCap() > 0) {
            float gain = 0f;
            int st = d.extTier(SandevistanData.EXT_SOLAR);
            if (st != 0) {
                net.minecraft.world.level.Level lv = p.level();
                boolean sun = lv.isDay() && !lv.dimensionType().hasCeiling() && lv.canSeeSky(p.blockPosition().above());
                if (sun) gain += SandevistanData.SOLAR_REGEN[st - 1] * (lv.isRaining() ? 0.5f : 1f);
            }
            int rt = d.extTier(SandevistanData.EXT_REACTOR);
            if (rt != 0) gain += SandevistanData.REACTOR_REGEN[rt - 1];
            SandevistanLogic.addEnergy(d, gain * dt);
        }
        // aviso so quando a bateria estava com energia e acabou (sem HUD piscando, so uma mensagem no chat)
        boolean has = d.hasEnergy();
        if (d.batCap() == 0) {
            d.lowWarned = false;
        } else if (has) {
            d.lowWarned = true;
        } else if (d.lowWarned) {
            d.lowWarned = false;
            p.sendSystemMessage(Tx.t(ChatFormatting.RED, "battery.empty"));
        }
    }

    // ---------- Injetor automatico ----------
    /** Cada golpe com as laminas gasta 1 de durabilidade de cada lamina inteira. */
    public static void mantisWear(ServerPlayer p) {
        SandevistanData d = SandevistanData.get(p);
        boolean broke = false;
        for (int i = 0; i < 2; i++) {
            if (!d.mantisOk(i)) continue;
            if (--d.mantisDur[i] <= 0) {
                d.mantisDur[i] = 0;
                broke = true;
            }
        }
        if (broke) SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "mantis.broken"));
        SandevistanLogic.send(p, d);
    }

    /** Material do reparo (parecido com o do craft da lamina de cada tier). */
    public static ItemStack[] repairCost(int tier) {
        return switch (tier) {
            case 1 -> new ItemStack[] {new ItemStack(ModRegistries.LIGA.get(), 1), new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 3)};
            case 2 -> new ItemStack[] {new ItemStack(ModRegistries.LIGA.get(), 1), new ItemStack(ModRegistries.COMP_MELHORADO.get(), 2)};
            case 3 -> new ItemStack[] {new ItemStack(ModRegistries.LIGA.get(), 2), new ItemStack(ModRegistries.COMP_ALTA.get(), 1)};
            default -> new ItemStack[] {new ItemStack(ModRegistries.LIGA.get(), 2), new ItemStack(net.minecraft.world.item.Items.ECHO_SHARD, 1)};
        };
    }

    public static int repairCode(int side) {
        return -(30000 + side);
    }

    private static int countOf(ServerPlayer p, net.minecraft.world.item.Item it) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (s.is(it)) n += s.getCount();
        return n;
    }

    private static void takeOf(ServerPlayer p, net.minecraft.world.item.Item it, int n) {
        for (ItemStack s : p.getInventory().items) {
            if (n <= 0) return;
            if (s.is(it)) {
                int k = Math.min(n, s.getCount());
                s.shrink(k);
                n -= k;
            }
        }
    }

    private static void repair(ServerPlayer p, int side) {
        SandevistanData d = SandevistanData.get(p);
        if (side < 0 || side > 1) return;
        int slot = side == 0 ? SandevistanData.EXT_MANTIS_R : SandevistanData.EXT_MANTIS_L;
        if (d.ext[slot] == 0 || d.mantisDur[side] >= SandevistanData.MANTIS_MAX) return;
        boolean creative = p.getAbilities().instabuild;
        ItemStack[] cost = repairCost(d.extTier(slot));
        if (!creative) {
            for (ItemStack c : cost) {
                if (countOf(p, c.getItem()) < c.getCount()) {
                    SandevistanLogic.bar(p, Tx.t(ChatFormatting.RED, "mantis.nomat"));
                    return;
                }
            }
            for (ItemStack c : cost) takeOf(p, c.getItem(), c.getCount());
        }
        d.mantisDur[side] = SandevistanData.MANTIS_MAX;
        SandevistanLogic.send(p, d);
        SandevistanLogic.bar(p, Tx.t(ChatFormatting.GREEN, "mantis.repaired"));
    }

    public static void toggleMantis(ServerPlayer p, SandevistanData d) {
        if (d.extTier(SandevistanData.EXT_MANTIS_R) == 0 && d.extTier(SandevistanData.EXT_MANTIS_L) == 0) return;
        if (!d.mantisOn && !d.hasEnergy()) {
            p.displayClientMessage(Tx.t(ChatFormatting.RED, "ext.noenergy"), true);
            return;
        }
        d.mantisOn = !d.mantisOn;
        p.displayClientMessage(Tx.t(d.mantisOn ? ChatFormatting.GREEN : ChatFormatting.GRAY, d.mantisOn ? "mantis.on" : "mantis.off"), true);
        SandevistanLogic.send(p, d);
    }

    public static void toggleInjector(ServerPlayer p, SandevistanData d) {
        if (d.extTier(SandevistanData.EXT_INJECTOR) == 0) return;
        d.injOn = !d.injOn;
        p.displayClientMessage(Tx.t(d.injOn ? ChatFormatting.GREEN : ChatFormatting.GRAY, d.injOn ? "injector.on" : "injector.off"), true);
        SandevistanLogic.send(p, d);
    }

    /**
     * Confere uma vez por segundo. Usa so os remedios da caixa do injetor. Cada remedio tem a sua propria espera (nao e dividida):
     * Pilula (Insanidade >= limite, sem pilula agindo), Imunossupressor (ciberpsicose >= limite e acima de 0) e
     * Seringa de Mente Boa (Mente <= limite, sem Mente Boa agindo).
     */
    private static void injectorTick(ServerPlayer p, SandevistanData d, float dt) {
        if (d.injPillCd > 0f) d.injPillCd = Math.max(0f, d.injPillCd - dt);
        if (d.injImmunoCd > 0f) d.injImmunoCd = Math.max(0f, d.injImmunoCd - dt);
        if (d.injStabCd > 0f) d.injStabCd = Math.max(0f, d.injStabCd - dt);
        int t = d.extTier(SandevistanData.EXT_INJECTOR);
        if (t == 0 || !d.injOn) return;
        d.injT += dt;
        if (d.injT < 1f) return;
        d.injT = 0f;
        // cada remedio tem a sua propria espera de 20 s (pilula, imunossupressor e mente boa nao dividem)
        if (d.psy > 0f && d.psy >= d.injImmunoAt && d.injImmunoCd <= 0f) {
            ItemStack syr = findBox(d, ImmunoItem.class);
            if (syr != null) {
                d.injImmunoCd = 20f;
                if (SandevistanLogic.takeImmuno(p, ((ImmunoItem) syr.getItem()).tier())) {
                    syr.shrink(1);
                    SandevistanLogic.give(p, new ItemStack(ModRegistries.SERINGA.get()));
                    d.injBox.setChanged();
                    p.displayClientMessage(Tx.t(ChatFormatting.AQUA, "injector.immuno"), true);
                    p.level().playSound(null, p.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.8f, 1.5f);
                }
            }
        }
        if (d.injPillCd <= 0f && d.ins > 0f && d.ins >= d.injPillAt && d.insCalm <= 0f) {
            ItemStack pill = findBox(d, PillItem.class);
            if (pill != null) {
                d.injPillCd = 20f;
                if (SandevistanLogic.takePill(p, ((PillItem) pill.getItem()).tier())) {
                    pill.shrink(1);
                    d.injBox.setChanged();
                    p.displayClientMessage(Tx.t(ChatFormatting.AQUA, "injector.pill"), true);
                    p.level().playSound(null, p.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.6f, 1.6f);
                }
            }
        }
        if (d.injStabCd <= 0f && d.permMind() <= d.injStabAt && d.goodMind <= 0f) {
            ItemStack stab = findBox(d, StabilizerItem.class);
            if (stab != null) {
                d.injStabCd = 20f;
                if (SandevistanLogic.takeRemedy(p, ((StabilizerItem) stab.getItem()).tier())) {
                    stab.shrink(1);
                    SandevistanLogic.give(p, new ItemStack(ModRegistries.SERINGA.get()));
                    d.injBox.setChanged();
                    p.displayClientMessage(Tx.t(ChatFormatting.AQUA, "injector.stab"), true);
                    p.level().playSound(null, p.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.8f, 1.3f);
                }
            }
        }
    }

    /** Primeiro remedio desse tipo (qualquer tier) na caixa do injetor. */
    private static ItemStack findBox(SandevistanData d, Class<? extends net.minecraft.world.item.Item> cls) {
        for (int i = 0; i < d.injBox.getContainerSize(); i++) {
            ItemStack s = d.injBox.getItem(i);
            if (!s.isEmpty() && cls.isInstance(s.getItem())) return s;
        }
        return null;
    }

    /** Abre a caixa de remedios do injetor (so com o injetor implantado). */
    public static void openInjector(ServerPlayer p, SandevistanData d) {
        if (d.extTier(SandevistanData.EXT_INJECTOR) == 0) return;
        p.openMenu(new net.minecraft.world.SimpleMenuProvider(
                (id, inv, pl) -> new InjectorMenu(id, inv, d), Tx.t("injector.title")));
    }

    // ---------- Laminas Mantis ----------
    /** Dano extra corpo a corpo das laminas (como uma espada de ferro/diamante/netherite); nao soma com ferramenta na mao. */
    public static float mantisBonus(ServerPlayer p) {
        SandevistanData d = SandevistanData.get(p);
        int r = d.mantisOk(0) ? d.extTier(SandevistanData.EXT_MANTIS_R) : 0;
        int l = d.mantisOk(1) ? d.extTier(SandevistanData.EXT_MANTIS_L) : 0;
        if ((r == 0 && l == 0) || !d.mantisOn || !d.hasEnergy()) return 0f;
        if (p.getMainHandItem().getItem() instanceof net.minecraft.world.item.TieredItem) return 0f;
        // o valor da tabela e o dano TOTAL do golpe: tira 1 do punho, que ja entra no ataque
        float dmg = SandevistanData.MANTIS_DAMAGE[Math.max(r, l) - 1] - 1f + (r != 0 && l != 0 ? 1f : 0f);
        return dmg * p.getAttackStrengthScale(0.5f);
    }

    private static int altitude(ServerPlayer p) {
        BlockPos base = p.blockPosition();
        for (int i = 1; i <= 8; i++) {
            BlockPos b = base.below(i);
            if (!p.level().getBlockState(b).getCollisionShape(p.level(), b).isEmpty()) return i;
        }
        return 99;
    }

    private static int bootTier(SandevistanData d) {
        return Math.max(d.extTier(SandevistanData.EXT_BOOT_R), d.extTier(SandevistanData.EXT_BOOT_L));
    }

    /** Jetpack: voo livre (pular duas vezes); botas nos dois pes: voo curto perto do chao. Gasta energia so voando. */
    private static void flight(ServerPlayer p, SandevistanData d, float dt) {
        d.flyingNow = false;
        if (p.isCreative() || p.isSpectator()) return;
        int jt = d.extTier(SandevistanData.EXT_JET);
        boolean jet = jt != 0;
        boolean boots = d.ext[SandevistanData.EXT_BOOT_R] != 0 && d.ext[SandevistanData.EXT_BOOT_L] != 0;
        boolean oneBoot = !jet && !boots && (d.ext[SandevistanData.EXT_BOOT_R] != 0 || d.ext[SandevistanData.EXT_BOOT_L] != 0);
        boolean can = d.hasEnergy() && (jet || boots || oneBoot) && !p.isInWater();
        Abilities ab = p.getAbilities();
        if (can) {
            // bota unica: o segundo pulo no ar nao voa, so planeia (sem subir)
            if (oneBoot && ab.flying) {
                ab.flying = false;
                p.onUpdateAbilities();
                if (!p.onGround() && !p.isInWater()) d.glideOne = true;
                return;
            }
            if (!ab.mayfly) {
                ab.mayfly = true;
                d.flightGranted = true;
                p.onUpdateAbilities();
            }
            if (ab.flying) {
                d.flyingNow = true;
                int bt = Math.max(1, bootTier(d));
                // com o Sandevistan ligado o voo e mais rapido e gasta metade da energia
                float base = jet ? SandevistanData.JET_SPEED[jt - 1] : SandevistanData.BOOT_FLY_SPEED[bt - 1];
                float speed = d.active ? base * Math.max(1.8f, 1f + (d.variant().speedMult() - 1f) * 0.6f) : base;
                if (Math.abs(ab.getFlyingSpeed() - speed) > 0.0001f) {
                    ab.setFlyingSpeed(speed);
                    p.onUpdateAbilities();
                }
                if (!jet && altitude(p) > SandevistanData.BOOT_ALTITUDE[bt - 1]) {
                    Vec3 m = p.getDeltaMovement();
                    p.setDeltaMovement(m.x, Math.min(m.y, -0.15), m.z);
                    p.hurtMarked = true;
                }
                drain(d, (jet ? SandevistanData.JET_COST[jt - 1] : 18f) * (d.active ? 0.5f : 1f), dt);
                p.fallDistance = 0f;
            }
        } else if (d.flightGranted) {
            ab.mayfly = false;
            ab.flying = false;
            ab.setFlyingSpeed(0.05f);
            d.flightGranted = false;
            p.onUpdateAbilities();
        }
    }

    /** Bota unica: planeio curto (so desce devagar, nunca sobe), com particulas de fogo e gasto de energia. */
    private static void glideOne(ServerPlayer p, SandevistanData d, float dt) {
        if (!d.glideOne) return;
        boolean one = (d.ext[SandevistanData.EXT_BOOT_R] != 0) != (d.ext[SandevistanData.EXT_BOOT_L] != 0);
        if (!one || !d.hasEnergy() || p.onGround() || p.isInWater() || p.getAbilities().flying) {
            d.glideOne = false;
            d.glideOn = false;
            return;
        }
        // o planeio em si (limite da velocidade de queda) roda no cliente, para nao travar o movimento
        d.glideOn = true;
        p.fallDistance = 0f;
        drain(d, SandevistanData.BOOT_GLIDE_COST[Math.max(1, bootTier(d)) - 1], dt);
    }

    // ---------- Sistema circulatorio, pulmoes ----------
    private static net.minecraft.resources.ResourceLocation rl(String path) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.sandevistanmod.SandevistanMod.MODID, path);
    }

    /** Habilidades da roleta nao gastam mais Mente. */
    static boolean mindOk(ServerPlayer p, SandevistanData d) {
        return true;
    }

    static void spendMind(ServerPlayer p, SandevistanData d) {}

    static boolean payMind(ServerPlayer p, SandevistanData d) {
        if (!mindOk(p, d)) return false;
        spendMind(p, d);
        return true;
    }

    public static void adrenaline(ServerPlayer p, SandevistanData d) {
        if (d.extTier(SandevistanData.EXT_ADREN) == 0) return;
        if (d.adrT > 0f || d.adrCd > 0f) {
            p.displayClientMessage(Tx.t(ChatFormatting.RED, "adren.cd", (int) Math.ceil(d.adrT > 0f ? d.adrT : d.adrCd)), true);
            return;
        }
        if (!payMind(p, d)) return;
        d.adrT = SandevistanData.ADREN_TIME;
        p.displayClientMessage(Tx.t(ChatFormatting.RED, "adren.on"), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8f, 0.6f);
    }

    public static void bloodPump(ServerPlayer p, SandevistanData d) {
        if (d.extTier(SandevistanData.EXT_BLOOD) == 0) return;
        if (d.bloodCd > 0f) {
            p.displayClientMessage(Tx.t(ChatFormatting.RED, "blood.cd", (int) Math.ceil(d.bloodCd)), true);
            return;
        }
        if (!payMind(p, d)) return;
        d.bloodT = SandevistanData.BLOOD_TIME;
        d.bloodCd = SandevistanData.BLOOD_COOLDOWN;
        d.bloodAcc = 0f;
        p.displayClientMessage(Tx.t(ChatFormatting.RED, "blood.on"), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    private static void circulatoryTick(ServerPlayer p, SandevistanData d, float dt) {
        boolean adren = d.extTier(SandevistanData.EXT_ADREN) != 0;
        if (!adren) {
            d.adrT = 0f;
            d.adrCd = 0f;
        }
        if (d.adrT > 0f) {
            d.adrT -= dt;
            if (d.adrT <= 0f) {
                d.adrT = 0f;
                d.adrCd = SandevistanData.ADREN_COOLDOWN;
                p.displayClientMessage(Tx.t(ChatFormatting.GRAY, "adren.off"), true);
            }
        } else if (d.adrCd > 0f) {
            d.adrCd = Math.max(0f, d.adrCd - dt);
        }
        // Velocidade II (+40%) e Forca I (+3) como atributos: nao ocupam o efeito de pocao
        boolean on = adren && d.adrT > 0f;
        d.adrOn = on;
        SandevistanLogic.setMod(p, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, rl("adren_speed"), 0.4,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, on);
        SandevistanLogic.setMod(p, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, rl("adren_str"), 3.0,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE, on);

        if (d.extTier(SandevistanData.EXT_BLOOD) == 0) {
            d.bloodT = 0f;
            d.bloodCd = 0f;
        } else if (d.bloodCd > 0f) {
            d.bloodCd = Math.max(0f, d.bloodCd - dt);
        }
        if (d.bloodT > 0f) {
            d.bloodT -= dt;
            d.bloodAcc += dt;
            // Regeneracao II: 1 de vida a cada 1,25 s
            while (d.bloodAcc >= 1.25f) {
                d.bloodAcc -= 1.25f;
                p.heal(1f);
            }
            if (d.bloodT <= 0f) d.bloodT = 0f;
        }
        SandevistanLogic.setMod(p, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED, rl("micro_rotors"),
                SandevistanData.ATTACK_SPEED_MICRO,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
                d.extTier(SandevistanData.EXT_MICRO) != 0);
    }

    /** Respiracao Aquatica: ar dura 2x / 5x mais (tier I / II) ou nunca acaba (tier III). */
    private static void breathTick(ServerPlayer p, SandevistanData d) {
        int t = d.lungType == 0 ? d.extTier(SandevistanData.EXT_BREATH) : 0;
        if (t == 0) {
            d.lastAir = -999;
            d.airAcc = 0;
            return;
        }
        int air = p.getAirSupply();
        if (t >= 3) {
            if (air < p.getMaxAirSupply()) p.setAirSupply(p.getMaxAirSupply());
        } else if (d.lastAir != -999 && air < d.lastAir) {
            int mult = SandevistanData.BREATH_MULT[t - 1];
            d.airAcc += d.lastAir - air;
            int real = d.airAcc / mult;
            d.airAcc %= mult;
            p.setAirSupply(d.lastAir - real);
        }
        d.lastAir = p.getAirSupply();
    }

    /** Pulmao Reforcado: mais velocidade e menos gasto de fome. */
    private static void lungTick(ServerPlayer p, SandevistanData d) {
        int t = d.lungType == 1 ? d.extTier(SandevistanData.EXT_BREATH) : 0;
        SandevistanLogic.setMod(p, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, rl("lung_speed"),
                t == 0 ? 0 : SandevistanData.LUNG_SPEED[Math.min(2, t - 1)],
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, t != 0);
        net.minecraft.world.food.FoodData fd = p.getFoodData();
        float ex = fd.getExhaustionLevel();
        if (t != 0 && d.lastExh >= 0f && ex > d.lastExh) {
            float cut = (ex - d.lastExh) * SandevistanData.LUNG_HUNGER[Math.min(2, t - 1)];
            fd.setExhaustion(Math.max(d.lastExh, ex - cut));
        }
        d.lastExh = fd.getExhaustionLevel();
    }

    /** Olhos de Visao: so existe o tier I. Quem tinha tier II ou III recebe os materiais de volta (o implante continua, como tier I). */
    private static void legacyEye(ServerPlayer p, SandevistanData d) {
        if (p.tickCount % 20 != 0) return;
        boolean changed = false;
        int inj = d.ext[SandevistanData.EXT_INJECTOR];
        if (inj > 1) {
            for (ItemStack st : com.sandevistanmod.bench.BenchRecipes.injectorRefund(inj)) SandevistanLogic.give(p, st);
            d.ext[SandevistanData.EXT_INJECTOR] = 1;
            changed = true;
        }
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.getItem() instanceof ExtItem x && x.slot() == SandevistanData.EXT_INJECTOR && x.tier() > 1) {
                int n = st.getCount();
                p.getInventory().setItem(i, ItemStack.EMPTY);
                for (int k = 0; k < n; k++) {
                    for (ItemStack rf : com.sandevistanmod.bench.BenchRecipes.injectorRefund(x.tier())) SandevistanLogic.give(p, rf);
                    SandevistanLogic.give(p, new ItemStack(ModRegistries.INJETORES.get(0).get()));
                }
            }
        }
        if (d.ext[SandevistanData.EXT_EYE] > 1 && d.eyeType == 4) {
            giveEyeRefund(p, d.ext[SandevistanData.EXT_EYE]);
            d.ext[SandevistanData.EXT_EYE] = 1;
            changed = true;
        }
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.getItem() instanceof ExtItem x && x.slot() == SandevistanData.EXT_EYE && x.eyeType() == 4 && x.tier() > 1) {
                int n = st.getCount();
                p.getInventory().setItem(i, ItemStack.EMPTY);
                for (int k = 0; k < n; k++) {
                    giveEyeRefund(p, x.tier());
                    SandevistanLogic.give(p, new ItemStack(ModRegistries.OLHOS.get(3).get(0).get()));
                }
            }
        }
        if (changed) SandevistanLogic.send(p, d);
    }

    private static void giveEyeRefund(ServerPlayer p, int tier) {
        for (ItemStack st : com.sandevistanmod.bench.BenchRecipes.eyeNightRefund(tier)) SandevistanLogic.give(p, st);
    }

    /** Botas: planar ao cair de longe (efeito de queda lenta), gastando energia. */
    private static void glide(ServerPlayer p, SandevistanData d, float dt) {
        int boots = (d.ext[SandevistanData.EXT_BOOT_R] != 0 ? 1 : 0) + (d.ext[SandevistanData.EXT_BOOT_L] != 0 ? 1 : 0);
        if (boots == 0 || !d.hasEnergy() || p.onGround() || p.getAbilities().flying) return;
        if (p.fallDistance > (boots == 2 ? 3f : 6f) && p.getDeltaMovement().y < -0.4) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, true, false, false));
            drain(d, SandevistanData.BOOT_GLIDE_COST[Math.max(1, bootTier(d)) - 1] * boots, dt);
        }
    }

    private static void eyeTick(ServerPlayer p, SandevistanData d, float dt) {
        int eye = d.eye();
        if (!d.eyeOn) return;
        if ((eye != 2 && eye != 4) || !drain(d, eye == 2 ? 8f : 6f, dt)) {
            d.eyeOn = false;
            if (eye == 4 && !d.active) p.removeEffect(MobEffects.NIGHT_VISION);
            return;
        }
        if (eye == 4) {
            MobEffectInstance cur = p.getEffect(MobEffects.NIGHT_VISION);
            // renova antes de cair abaixo de 10 s (abaixo disso o jogo faz a visao noturna piscar)
            if (cur == null || cur.getDuration() < 300) {
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, true, false, false));
            }
        }
    }

    /** Implante de XP: +20/30/40% de experiencia (tier I/II/III), gastando energia por XP ganho. */
    public static int xpAmount(ServerPlayer p, int amount) {
        SandevistanData d = SandevistanData.get(p);
        int tier = d.extTier(SandevistanData.EXT_XP);
        if (tier == 0 || amount <= 0 || !d.hasEnergy()) return amount;
        int bonus = Math.round(amount * SandevistanData.XP_BONUS[tier - 1]);
        if (bonus > 0 && drain(d, bonus * 2f, 1f)) return amount + bonus;
        return amount;
    }

    /** Menos dano de queda com botas (so com energia): um pe 50/60/70%, dois pes 75/80/85% (tier I/II/III). */
    public static float fallMultiplier(SandevistanData d) {
        int boots = (d.ext[SandevistanData.EXT_BOOT_R] != 0 ? 1 : 0) + (d.ext[SandevistanData.EXT_BOOT_L] != 0 ? 1 : 0);
        if (boots == 0 || !d.hasEnergy()) return 1f;
        int i = Math.max(1, bootTier(d)) - 1;
        return (float) (boots == 2 ? SandevistanData.BOOT_FALL_TWO[i] : SandevistanData.BOOT_FALL_ONE[i]);
    }
}
