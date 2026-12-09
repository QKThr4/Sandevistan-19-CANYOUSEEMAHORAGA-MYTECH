package com.sandevistanmod.logic;

import com.sandevistanmod.data.SandevistanData;
import com.sandevistanmod.net.ShopStockPayload;
import com.sandevistanmod.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lista de implantes a venda (Ripperdoc e aldeoes): quanto maior a Carga Cibernetica e o tier, mais raro. */
public final class ImplantCatalog {
    private ImplantCatalog() {}

    public record Entry(ItemStack stack, float load, int tier, double weight) {
        public ItemStack copy() {
            return stack.copy();
        }
    }

    /** Dias do jogo entre uma renovacao da loja e outra, e quantos implantes ela tem. */
    public static final int CYCLE_DAYS = 5;
    public static final int STOCK = 3;
    public static final double RIPPERDOC_MULT = 3.0;
    public static final double VILLAGER_MULT = 2.5;

    private static List<Entry> list;

    public static synchronized List<Entry> all() {
        if (list != null) return list;
        List<Entry> out = new ArrayList<>();
        int[] body = {SandevistanData.SLOT_ARM_R, SandevistanData.SLOT_BONE, SandevistanData.SLOT_NERVE,
                SandevistanData.SLOT_HEART, SandevistanData.SLOT_LEG_R};
        for (int s : body) {
            for (int t = 1; t <= 3; t++) {
                add(out, new ItemStack(SandevistanLogic.implantItem(s, 0, t)), SandevistanData.loadOf(s, t), t);
            }
        }
        for (int e = 0; e < SandevistanData.EXT_COUNT; e++) {
            if (e == SandevistanData.EXT_BOOT_L || e == SandevistanData.EXT_MANTIS_L || e == SandevistanData.EXT_CANNON_L
                    || e == SandevistanData.EXT_EYE) continue;
            for (int t = 1; t <= (e == SandevistanData.EXT_INJECTOR ? 1 : SandevistanData.maxExtTier(e)); t++) {
                add(out, new ItemStack(ModRegistries.extItem(e, t, 0)), SandevistanData.extLoad(e, t, 0), t);
            }
        }
        for (int t = 1; t <= 3; t++) {
            add(out, new ItemStack(ModRegistries.extItem(SandevistanData.EXT_BREATH, t, 1)),
                    SandevistanData.extLoad(SandevistanData.EXT_BREATH, t, 1), t);
        }
        for (int type = 1; type <= 4; type++) {
            for (int t = 1; t <= (type == 4 ? 1 : 3); t++) {
                add(out, new ItemStack(ModRegistries.extItem(SandevistanData.EXT_EYE, t, type)),
                        SandevistanData.extLoad(SandevistanData.EXT_EYE, t, type), t);
            }
        }
        // os Sandevistans (5 modelos x 4 tiers) tambem entram, mas sao bem raros
        for (int v = 0; v < 5; v++) {
            for (int t = 1; t <= 4; t++) {
                out.add(new Entry(new ItemStack(ModRegistries.sandevistanItem(v, t)), SandevistanData.sandLoad(v, t), t, 0.06 / t));
            }
        }
        list = out;
        return list;
    }

    private static void add(List<Entry> out, ItemStack st, float load, int tier) {
        if (st.isEmpty()) return;
        float l = Math.max(1f, load);
        out.add(new Entry(st, load, tier, Math.max(0.3, 200.0 / (l * l * tier))));
    }

    /** Preco no Ripperdoc: 3x a carga, +20 esmeraldas nos implantes de menos de 15% de carga. */
    public static int ripperdocPrice(Entry e) {
        return price(e, RIPPERDOC_MULT) + (e.load() < 15f ? 20 : 0);
    }

    public static int price(Entry e, double mult) {
        return Math.max(1, (int) Math.round(e.load() * mult));
    }

    /** Sorteia um implante pelo peso (os melhores saem menos). */
    public static int pick(RandomSource r, boolean[] taken) {
        List<Entry> l = all();
        double total = 0;
        for (int i = 0; i < l.size(); i++) if (taken == null || !taken[i]) total += l.get(i).weight();
        double n = r.nextDouble() * total;
        for (int i = 0; i < l.size(); i++) {
            if (taken != null && taken[i]) continue;
            n -= l.get(i).weight();
            if (n < 0) return i;
        }
        return 0;
    }

    // ---------- loja do Ripperdoc ----------
    private static long cycle(MinecraftServer s) {
        return s.overworld().getDayTime() / (24000L * CYCLE_DAYS);
    }

    private static int daysLeft(MinecraftServer s) {
        long into = s.overworld().getDayTime() % (24000L * CYCLE_DAYS);
        return (int) Math.max(1, CYCLE_DAYS - into / 24000L);
    }

    /** Os 3 implantes do ciclo atual (iguais para todos os jogadores do mundo). */
    public static int[] stock(MinecraftServer s) {
        RandomSource r = RandomSource.create(s.overworld().getSeed() ^ (cycle(s) * 0x9E3779B97F4A7C15L));
        boolean[] taken = new boolean[all().size()];
        int[] out = new int[STOCK];
        for (int i = 0; i < STOCK; i++) {
            out[i] = pick(r, taken);
            taken[out[i]] = true;
        }
        return out;
    }

    private static int boughtMask(ServerPlayer p) {
        CompoundTag t = p.getPersistentData();
        return t.getLong("sd_shop_cycle") == cycle(p.server) + 1 ? t.getInt("sd_shop_mask") : 0;
    }

    public static void sendStock(ServerPlayer p) {
        int[] st = stock(p.server);
        PacketDistributor.sendToPlayer(p, new ShopStockPayload(st[0], st[1], st[2], boughtMask(p), daysLeft(p.server)));
    }

    /** Compra o implante da vaga idx (0 a 2) da loja; idx -1 so atualiza a vitrine. */
    public static void buy(ServerPlayer p, int idx) {
        if (idx >= 0 && idx < STOCK) {
            if (!SandevistanLogic.nearDoctor(p) && !SandevistanLogic.nearClinicBlock(p)) {
                SandevistanLogic.bar(p, com.sandevistanmod.data.Tx.t(ChatFormatting.RED, "doc.far"));
                return;
            }
            int mask = boughtMask(p);
            if ((mask & (1 << idx)) != 0) return;
            Entry e = all().get(stock(p.server)[idx]);
            int price = ripperdocPrice(e);
            boolean creative = p.getAbilities().instabuild;
            if (!creative && SandevistanLogic.countEmeralds(p) < price) {
                SandevistanLogic.bar(p, com.sandevistanmod.data.Tx.t(ChatFormatting.RED, "shop.noemerald", price));
                return;
            }
            if (!creative) SandevistanLogic.takeEmeralds(p, price);
            SandevistanLogic.give(p, e.copy());
            SandevistanLogic.bar(p, com.sandevistanmod.data.Tx.t(ChatFormatting.GREEN, "shop.bought"));
            CompoundTag t = p.getPersistentData();
            t.putLong("sd_shop_cycle", cycle(p.server) + 1);
            t.putInt("sd_shop_mask", mask | (1 << idx));
        }
        sendStock(p);
    }
}
