package com.sandevistanmod.bench;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.sandevistanmod.SandevistanMod;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * Compatibilidade com o Create (opcional): cada receita das bancadas tambem vira uma receita de Mechanical Crafting do Create,
 * entao da para fazer tudo com automacao, sem a Bancada de Montagem nem o Reciclador (a mao continua precisando delas).
 * As receitas sao criadas na hora (sem depender da API do Create) e so se o Create estiver instalado.
 */
@EventBusSubscriber(modid = SandevistanMod.MODID)
public final class CreateCompat {
    private CreateCompat() {}

    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static final int MAX = 9;

    @SubscribeEvent
    public static void onReload(AddReloadListenerEvent e) {
        if (!ModList.get().isLoaded("create")) return;
        var resources = e.getServerResources();
        var access = e.getRegistryAccess();
        e.addListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> {
            try {
                inject(resources.getRecipeManager(), access);
            } catch (RuntimeException ex) {
                LOG.warn("Create compat: nao foi possivel adicionar as receitas", ex);
            }
        });
    }

    private static void inject(net.minecraft.world.item.crafting.RecipeManager rm, net.minecraft.core.HolderLookup.Provider access) {
        RegistryOps<com.google.gson.JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, access);
        List<RecipeHolder<?>> all = new ArrayList<>(rm.getRecipes());
        int added = 0;
        for (int kind = 0; kind <= 2; kind++) {
            int n = 0;
            for (BenchRecipes.Recipe r : BenchRecipes.of(kind)) {
                n++;
                JsonObject json = toJson(r);
                if (json == null) continue;
                ResourceLocation outId = BuiltInRegistries.ITEM.getKey(r.out().getItem());
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID,
                        "create/" + kind + "_" + n + "_" + outId.getPath());
                var res = Recipe.CODEC.parse(ops, json);
                var opt = res.result();
                if (opt.isEmpty()) {
                    LOG.warn("Create compat: receita invalida {}: {}", id, res.error().map(x -> x.message()).orElse("?"));
                    continue;
                }
                all.add(new RecipeHolder<>(id, opt.get()));
                added++;
            }
        }
        rm.replaceRecipes(all);
        LOG.info("Create compat: {} receitas de Mechanical Crafting adicionadas", added);
    }

    /** Receita das bancadas -> Mechanical Crafting (os itens preenchem a grade em ordem; null se nao couber). */
    private static JsonObject toJson(BenchRecipes.Recipe r) {
        Map<Item, Character> keys = new LinkedHashMap<>();
        List<Character> cells = new ArrayList<>();
        char next = 'A';
        for (BenchRecipes.Req q : r.in()) {
            Item it = q.icon().getItem();
            Character c = keys.get(it);
            if (c == null) {
                if (next > 'Z') return null;
                c = next++;
                keys.put(it, c);
            }
            for (int k = 0; k < q.count(); k++) cells.add(c);
        }
        int n = cells.size();
        if (n == 0 || n > MAX * MAX) return null;
        int w = Math.min(MAX, (int) Math.ceil(Math.sqrt(n)));
        int h = (int) Math.ceil(n / (double) w);
        if (h > MAX) return null;
        JsonArray pattern = new JsonArray();
        for (int row = 0; row < h; row++) {
            StringBuilder sb = new StringBuilder();
            for (int col = 0; col < w; col++) {
                int idx = row * w + col;
                sb.append(idx < n ? cells.get(idx) : ' ');
            }
            pattern.add(sb.toString());
        }
        JsonObject key = new JsonObject();
        for (Map.Entry<Item, Character> en : keys.entrySet()) {
            JsonObject ing = new JsonObject();
            ing.addProperty("item", BuiltInRegistries.ITEM.getKey(en.getKey()).toString());
            key.add(String.valueOf(en.getValue()), ing);
        }
        JsonObject res = new JsonObject();
        res.addProperty("id", BuiltInRegistries.ITEM.getKey(r.out().getItem()).toString());
        res.addProperty("count", r.out().getCount());
        JsonObject o = new JsonObject();
        o.addProperty("type", "create:mechanical_crafting");
        o.addProperty("accept_mirrored", false);
        o.add("key", key);
        o.add("pattern", pattern);
        o.add("result", res);
        return o;
    }
}
