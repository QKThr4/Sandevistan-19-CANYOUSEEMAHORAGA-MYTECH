package com.sandevistanmod.robot;

import com.sandevistanmod.SandevistanMod;
import com.sandevistanmod.data.Tx;
import com.sandevistanmod.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Robos com Sandevistan (T1/T2 por reflexo), Sinal de Alerta e a raid de robos em ate 3 ondas.
 * O estado da raid fica so na memoria do servidor (fechar o mundo encerra a raid).
 */
@EventBusSubscriber(modid = SandevistanMod.MODID)
public final class RobotRaid {
    private RobotRaid() {}

    // ---------- robos com Sandevistan ----------
    private static final String TAG_TIER = "sandevistan_tier";
    private static final String TAG_VARIANT = "sandevistan_variant";
    private static final String TAG_READY = "sandevistan_ready";
    private static final String TAG_UNTIL = "sandevistan_until";
    private static final String TAG_RAID = "sandevistan_raid";
    /** Chance de um robo (zumbi, esqueleto, creeper) nascer com um Sandevistan. */
    private static final float SAND_CHANCE = 0.05f;
    /** Pesos por modelo: 0 Apogee, 1 Falcon, 2 Dynalar, 3 Zetatech, 4 Warp Dancer (QianT). */
    private static final int[] WEIGHTS = {5, 16, 22, 27, 30};
    /** Chance de dropar o implante (%): quanto melhor o modelo, menor a chance. */
    private static final float[] DROP_PCT = {1f, 2f, 3f, 4f, 5f};
    private static final float SIGNAL_DROP = 0.05f;

    private static boolean isSandBot(Entity e) {
        return e instanceof RoboZombie || e instanceof RoboSkeleton || e instanceof RoboCreeper;
    }

    public static int pickVariant(RandomSource r) {
        int total = 0;
        for (int w : WEIGHTS) total += w;
        int n = r.nextInt(total);
        for (int i = 0; i < WEIGHTS.length; i++) {
            n -= WEIGHTS[i];
            if (n < 0) return i;
        }
        return 4;
    }

    @SubscribeEvent
    public static void finalize(FinalizeSpawnEvent e) {
        Mob m = e.getEntity();
        if (!isSandBot(m) || e.getSpawnType() == MobSpawnType.SPAWN_EGG) return;
        if (m.getRandom().nextFloat() >= SAND_CHANCE) return;
        CompoundTag t = m.getPersistentData();
        t.putInt(TAG_TIER, m.getRandom().nextFloat() < 0.7f ? 1 : 2);
        t.putInt(TAG_VARIANT, pickVariant(m.getRandom()));
        t.putLong(TAG_READY, 0L);
    }

    /** O robo com Sandevistan usa o reflexo: o primeiro golpe e anulado e ele fica rapido por 3 a 8 s; depois recarrega. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void reflex(LivingIncomingDamageEvent e) {
        LivingEntity le = e.getEntity();
        if (!isSandBot(le) || le.level().isClientSide) return;
        CompoundTag t = le.getPersistentData();
        if (!t.contains(TAG_TIER)) return;
        long now = le.level().getGameTime();
        DamageSource src = e.getSource();
        if (src.is(net.minecraft.tags.DamageTypeTags.IS_FALL) || src.is(DamageTypes.FELL_OUT_OF_WORLD) || src.is(DamageTypes.GENERIC_KILL)) return;
        if (now < t.getLong(TAG_UNTIL)) return;
        if (now < t.getLong(TAG_READY)) return;
        e.setCanceled(true);
        int secs = 4 + le.getRandom().nextInt(5);
        t.putLong(TAG_UNTIL, now + secs * 20L);
        int cd = t.getInt(TAG_TIER) == 2 ? 25 : 30;
        t.putLong(TAG_READY, now + (secs + cd) * 20L);
        if (!(le instanceof RoboCreeper)) le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, secs * 20, 3, false, false));
        le.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, secs * 20, 1, false, false));
        if (le.level() instanceof ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, le.getX(), le.getY() + 1.0, le.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
            sl.playSound(null, le.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 0.6f, 1.8f);
        }
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent e) {
        LivingEntity le = e.getEntity();
        if (le.level().isClientSide) return;
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(le.getType());
        if (!key.getNamespace().equals(SandevistanMod.MODID) || !key.getPath().startsWith("robo_")) return;
        RandomSource r = le.getRandom();
        if (r.nextFloat() < SIGNAL_DROP) drop(e, le, new ItemStack(ModRegistries.SINAL_ALERTA.get()));
        CompoundTag t = le.getPersistentData();
        if (t.contains(TAG_TIER) && !t.getBoolean(TAG_RAID)) {
            int v = Math.max(0, Math.min(4, t.getInt(TAG_VARIANT)));
            if (r.nextFloat() * 100f < DROP_PCT[v]) drop(e, le, new ItemStack(ModRegistries.sandevistanItem(v, t.getInt(TAG_TIER))));
        }
    }

    private static void drop(LivingDropsEvent e, LivingEntity le, ItemStack st) {
        e.getDrops().add(new ItemEntity(le.level(), le.getX(), le.getY() + 0.5, le.getZ(), st));
    }

    // ---------- raid ----------
    private static final int MAX_WAVE = 3;
    private static final int WAVE_TIMEOUT = 20 * 240;
    private static final double[] HEALTH_MULT = {1.0, 1.5, 2.0};
    private static final int[] WAVE_SIZE = {6, 9, 12};

    private static final class Raid {
        final ServerLevel level;
        final BlockPos center;
        final UUID owner;
        int wave;
        int timer;
        int spawnedTotal;
        final List<UUID> alive = new ArrayList<>();
        final ServerBossEvent bar = new ServerBossEvent(Tx.t("raid.title", 1), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6);

        Raid(ServerLevel level, BlockPos center, UUID owner) {
            this.level = level;
            this.center = center;
            this.owner = owner;
        }
    }

    private static Raid current;
    private static long lastNightRoll = -1L;

    public static boolean active() {
        return current != null;
    }

    /** Comeca a raid ao redor do jogador. Devolve false se ja ha uma raid ou se nao e o mundo comum. */
    public static boolean start(ServerLevel level, ServerPlayer p) {
        if (current != null) {
            p.displayClientMessage(Tx.t(ChatFormatting.RED, "raid.busy"), true);
            return false;
        }
        if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            p.displayClientMessage(Tx.t(ChatFormatting.RED, "raid.dimension"), true);
            return false;
        }
        if (AntiRaidBlock.protectedAt(level, p.blockPosition())) {
            p.displayClientMessage(Tx.t(ChatFormatting.GREEN, "raid.blocked"), true);
            return false;
        }
        current = new Raid(level, p.blockPosition(), p.getUUID());
        level.getServer().getPlayerList().broadcastSystemMessage(Tx.t(ChatFormatting.RED, "raid.start", p.getDisplayName()), false);
        level.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 4.0f, 0.8f);
        nextWave(current);
        return true;
    }

    private static void nextWave(Raid r) {
        r.wave++;
        r.timer = 0;
        r.alive.clear();
        r.bar.setName(Tx.t("raid.title", r.wave));
        int size = WAVE_SIZE[r.wave - 1];
        r.spawnedTotal = 0;
        for (int i = 0; i < size; i++) {
            if (spawnOne(r, i)) r.spawnedTotal++;
        }
        if (r.spawnedTotal == 0) {
            finish(r, false);
            return;
        }
        ServerPlayer owner = r.level.getServer().getPlayerList().getPlayer(r.owner);
        if (owner != null) owner.displayClientMessage(Tx.t(ChatFormatting.GOLD, "raid.wave", r.wave, MAX_WAVE), true);
    }

    private static boolean spawnOne(Raid r, int index) {
        ServerLevel lv = r.level;
        RandomSource rnd = lv.random;
        EntityType<? extends Mob> type;
        int n = rnd.nextInt(10);
        if (r.wave == 3 && index < 2) type = ModRegistries.ROBO_SEGURANCA.get();
        else if (n < 3) type = ModRegistries.ROBO_ZUMBI.get();
        else if (n < 5) type = ModRegistries.ROBO_ESQUELETO.get();
        else if (n < 7) type = ModRegistries.ROBO_CREEPER.get();
        else if (n < 9) type = ModRegistries.ROBO_CAO.get();
        else type = ModRegistries.ROBO_DRONE.get();
        for (int tries = 0; tries < 12; tries++) {
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            double dist = 16.0 + rnd.nextDouble() * 10.0;
            int x = r.center.getX() + (int) Math.round(Math.cos(ang) * dist);
            int z = r.center.getZ() + (int) Math.round(Math.sin(ang) * dist);
            if (!lv.hasChunkAt(new BlockPos(x, r.center.getY(), z))) continue;
            int y = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (!lv.getBlockState(pos.below()).isSolid() || !lv.getFluidState(pos).isEmpty()) continue;
            Mob m = type.create(lv);
            if (m == null) return false;
            m.moveTo(x + 0.5, y, z + 0.5, rnd.nextFloat() * 360f, 0f);
            m.finalizeSpawn(lv, lv.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            m.setPersistenceRequired();
            m.getPersistentData().putBoolean(TAG_RAID, true);
            var hp = m.getAttribute(Attributes.MAX_HEALTH);
            double mult = HEALTH_MULT[r.wave - 1];
            if (hp != null && mult != 1.0) {
                hp.addPermanentModifier(new AttributeModifier(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "raid_health"), mult - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                m.setHealth(m.getMaxHealth());
            }
            ServerPlayer owner = lv.getServer().getPlayerList().getPlayer(r.owner);
            if (owner != null) m.setTarget(owner);
            m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 6, 0, false, false));
            lv.addFreshEntity(m);
            r.alive.add(m.getUUID());
            return true;
        }
        return false;
    }

    private static void finish(Raid r, boolean won) {
        for (UUID id : r.alive) {
            Entity en = r.level.getEntity(id);
            if (en != null && !won) en.discard();
        }
        r.bar.removeAllPlayers();
        r.bar.setVisible(false);
        ServerPlayer owner = r.level.getServer().getPlayerList().getPlayer(r.owner);
        if (won && owner != null) reward(r, owner);
        else r.level.getServer().getPlayerList().broadcastSystemMessage(Tx.t(ChatFormatting.GRAY, "raid.fail"), false);
        current = null;
    }

    private static void give(ServerPlayer p, ItemStack st) {
        if (!p.getInventory().add(st)) p.drop(st, false);
    }

    private static void reward(Raid r, ServerPlayer p) {
        RandomSource rnd = r.level.random;
        give(p, new ItemStack(ModRegistries.COMP_COMUM.get(), 6 + rnd.nextInt(5)));
        give(p, new ItemStack(ModRegistries.COMP_MELHORADO.get(), 3 + rnd.nextInt(3)));
        give(p, new ItemStack(ModRegistries.COMP_ALTA.get(), 1 + rnd.nextInt(2)));
        give(p, new ItemStack(ModRegistries.LINGOTE_ACO.get(), 6 + rnd.nextInt(5)));
        give(p, new ItemStack(ModRegistries.PILULA.get(), 2));
        give(p, new ItemStack(Items.EMERALD, 6 + rnd.nextInt(7)));
        give(p, new ItemStack(ModRegistries.battery(1), 1));
        give(p, new ItemStack(ModRegistries.CHIP.get(), 2 + rnd.nextInt(2)));
        r.level.getServer().getPlayerList().broadcastSystemMessage(Tx.t(ChatFormatting.GREEN, "raid.won", p.getDisplayName()), false);
        // 30% de chance de um Sandevistan T1 (70%) ou T2 (30%) de um modelo aleatorio
        if (rnd.nextFloat() < 0.30f) {
            int tier = rnd.nextFloat() < 0.70f ? 1 : 2;
            int v = pickVariant(rnd);
            Item it = ModRegistries.sandevistanItem(v, tier);
            give(p, new ItemStack(it));
            p.sendSystemMessage(Tx.t(ChatFormatting.LIGHT_PURPLE, "raid.sandevistan", new ItemStack(it).getHoverName()));
        }
        r.level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        var server = e.getServer();
        ServerLevel over = server.overworld();
        // evento raro: so no 7o dia do mundo (de 7 em 7 dias), ao anoitecer, com 15% de chance
        if (current == null && over.getGameTime() % 100L == 0L) {
            long dayTime = over.getDayTime() % 24000L;
            long day = over.getDayTime() / 24000L;
            if (day % 7L == 6L && dayTime >= 13000L && dayTime < 14000L && day != lastNightRoll) {
                lastNightRoll = day;
                var players = server.getPlayerList().getPlayers();
                if (!players.isEmpty() && over.random.nextFloat() < 0.15f) {
                    ServerPlayer p = players.get(over.random.nextInt(players.size()));
                    if (p.level() == over) start(over, p);
                }
            }
        }
        Raid r = current;
        if (r == null) return;
        ServerPlayer owner = server.getPlayerList().getPlayer(r.owner);
        if (owner == null || !owner.isAlive() || owner.level() != r.level) {
            finish(r, false);
            return;
        }
        r.timer++;
        r.alive.removeIf(id -> {
            Entity en = r.level.getEntity(id);
            return en == null || !en.isAlive();
        });
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (sp.level() == r.level && sp.distanceToSqr(r.center.getX(), r.center.getY(), r.center.getZ()) < 96.0 * 96.0) r.bar.addPlayer(sp);
            else r.bar.removePlayer(sp);
        }
        r.bar.setProgress(r.spawnedTotal == 0 ? 0f : Math.max(0f, Math.min(1f, r.alive.size() / (float) r.spawnedTotal)));
        if (r.timer % 40 == 0) {
            for (UUID id : r.alive) {
                if (r.level.getEntity(id) instanceof Mob m && m.getTarget() == null) m.setTarget(owner);
            }
        }
        if (r.alive.isEmpty()) {
            if (r.wave >= MAX_WAVE) finish(r, true);
            else nextWave(r);
        } else if (r.timer > WAVE_TIMEOUT) {
            finish(r, false);
        }
    }
}
