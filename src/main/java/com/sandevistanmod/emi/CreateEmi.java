package com.sandevistanmod.emi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sandevistanmod.SandevistanMod;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;

/**
 * O Create nao tem plugin proprio para o EMI, entao as receitas dele (moer, prensar, misturar, encher, montagem
 * sequencial) nao apareceriam la. Aqui as receitas do mod para o Create sao lidas do proprio jar e mostradas no EMI.
 */
final class CreateEmi {
    private CreateEmi() {}

    private static final String[] FILES = {
        "create_enche_fluido", "create_enche_imunossupressor", "create_enche_imunossupressor_2", "create_enche_imunossupressor_3", "create_enche_estabilizador_neural", "create_enche_estabilizador_neural_2", "create_enche_estabilizador_neural_3",
        "create_mistura_imunossupressor", "create_mistura_imunossupressor_2", "create_mistura_imunossupressor_3", "create_mistura_estabilizador_neural", "create_mistura_estabilizador_neural_2", "create_mistura_estabilizador_neural_3", "create_mistura_plastico", "create_mistura_refrigerante", "create_mistura_resina",
        "create_moedor_bauxita", "create_moedor_chumbo", "create_moedor_litio", "create_moedor_titanio",
        "create_montagem_chip", "create_montagem_comp_alta", "create_montagem_micro", "create_montagem_nucleo",
        "create_prensa_chapa_aco", "create_prensa_placa_aluminio"
    };

    private static ResourceLocation id(String p) {
        return ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, p);
    }

    private static ItemStack icon(String path, Item fallback) {
        Item it = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", path));
        return new ItemStack(it == null || it == net.minecraft.world.item.Items.AIR ? fallback : it);
    }

    static void register(EmiRegistry registry) {
        if (!ModList.get().isLoaded("create")) return;
        EmiRecipeCategory crush = cat(registry, "create_crushing", icon("crushing_wheel", net.minecraft.world.item.Items.IRON_PICKAXE));
        EmiRecipeCategory press = cat(registry, "create_pressing", icon("mechanical_press", net.minecraft.world.item.Items.IRON_INGOT));
        EmiRecipeCategory mix = cat(registry, "create_mixing", icon("mechanical_mixer", net.minecraft.world.item.Items.BUCKET));
        EmiRecipeCategory fill = cat(registry, "create_filling", icon("spout", net.minecraft.world.item.Items.GLASS_BOTTLE));
        EmiRecipeCategory seq = cat(registry, "create_sequenced", icon("precision_mechanism", net.minecraft.world.item.Items.REDSTONE));
        int n = 0;
        for (String f : FILES) {
            JsonObject j;
            try (Reader r = new InputStreamReader(CreateEmi.class.getResourceAsStream("/data/sandevistan/recipe/" + f + ".json"), StandardCharsets.UTF_8)) {
                j = JsonParser.parseReader(r).getAsJsonObject();
            } catch (Exception ex) {
                continue;
            }
            String type = j.get("type").getAsString();
            EmiRecipeCategory c = switch (type) {
                case "create:crushing" -> crush;
                case "create:pressing" -> press;
                case "create:mixing" -> mix;
                case "create:filling" -> fill;
                case "create:sequenced_assembly" -> seq;
                default -> null;
            };
            if (c == null) continue;
            try {
                registry.addRecipe(build(c, id("/create/" + (n++) + "_" + f), j, type));
            } catch (RuntimeException ignored) {
                // receita mal formada: so ela some do EMI
            }
        }
    }

    private static EmiRecipeCategory cat(EmiRegistry registry, String name, ItemStack icon) {
        EmiRecipeCategory c = new EmiRecipeCategory(id(name), EmiStack.of(icon));
        registry.addCategory(c);
        registry.addWorkstation(c, EmiStack.of(icon));
        return c;
    }

    private static EmiStack stackOf(JsonObject o, boolean result) {
        if (o.has("fluid")) {
            Fluid fl = BuiltInRegistries.FLUID.get(ResourceLocation.parse(o.get("fluid").getAsString()));
            return EmiStack.of(fl, o.get("amount").getAsLong());
        }
        String key = o.has("item") ? "item" : "id";
        Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(o.get(key).getAsString()));
        if (result && o.has("amount")) {
            // saida em fluido: {"id": fluido, "amount": mB}
            Fluid fl = BuiltInRegistries.FLUID.get(ResourceLocation.parse(o.get("id").getAsString()));
            if (fl != net.minecraft.world.level.material.Fluids.EMPTY) return EmiStack.of(fl, o.get("amount").getAsLong());
        }
        int count = o.has("count") ? o.get("count").getAsInt() : 1;
        EmiStack s = EmiStack.of(new ItemStack(it, count));
        if (o.has("chance")) s.setChance(o.get("chance").getAsFloat());
        return s;
    }

    private static boolean transitional(JsonObject o) {
        return o.has("item") && o.get("item").getAsString().equals("create:incomplete_precision_mechanism");
    }

    private static CreateRecipe build(EmiRecipeCategory c, ResourceLocation id, JsonObject j, String type) {
        List<EmiStack> in = new ArrayList<>();
        List<EmiStack> out = new ArrayList<>();
        Component note = null;
        if (type.equals("create:sequenced_assembly")) {
            in.add(stackOf(j.getAsJsonObject("ingredient"), false));
            Set<String> seen = new LinkedHashSet<>();
            for (JsonElement se : j.getAsJsonArray("sequence")) {
                for (JsonElement ie : se.getAsJsonObject().getAsJsonArray("ingredients")) {
                    JsonObject io = ie.getAsJsonObject();
                    if (transitional(io) || !seen.add(io.toString())) continue;
                    in.add(stackOf(io, false));
                }
            }
            int loops = j.has("loops") ? j.get("loops").getAsInt() : 1;
            note = Component.translatable("emi.sandevistan.create.sequence", loops);
        } else {
            for (JsonElement ie : j.getAsJsonArray("ingredients")) {
                JsonObject io = ie.getAsJsonObject();
                EmiStack s = stackOf(io, false);
                boolean merged = false;
                for (EmiStack e : in) {
                    if (!io.has("fluid") && e.getKey() != null && e.getKey().equals(s.getKey())) {
                        e.setAmount(e.getAmount() + 1);
                        merged = true;
                        break;
                    }
                }
                if (!merged) in.add(s);
            }
            if (type.equals("create:mixing") && j.has("heat_requirement")) note = Component.translatable("emi.sandevistan.create.heated");
            if (type.equals("create:crushing") && j.has("processing_time")) {
                note = Component.translatable("emi.sandevistan.create.time", j.get("processing_time").getAsInt() / 20);
            }
        }
        for (JsonElement re : j.getAsJsonArray("results")) out.add(stackOf(re.getAsJsonObject(), true));
        return new CreateRecipe(c, id, in, out, note);
    }

    static final class CreateRecipe extends BasicEmiRecipe {
        private final Component note;

        CreateRecipe(EmiRecipeCategory c, ResourceLocation id, List<EmiStack> in, List<EmiStack> out, Component note) {
            super(c, id, 140, 18 * Math.max(2, (Math.max(in.size(), 1) + 2) / 3) + (note != null ? 12 : 0));
            this.inputs.addAll(in);
            this.outputs.addAll(out);
            this.note = note;
        }

        @Override
        public void addWidgets(WidgetHolder w) {
            for (int k = 0; k < inputs.size(); k++) w.addSlot(inputs.get(k), (k % 3) * 18, (k / 3) * 18);
            w.addTexture(EmiTexture.EMPTY_ARROW, 62, 4);
            for (int k = 0; k < outputs.size(); k++) {
                var s = w.addSlot(outputs.get(k), 90 + (k % 2) * 20, (k / 2) * 20).large(k == 0 && outputs.size() == 1);
                if (k == 0) s.recipeContext(this);
            }
            if (note != null) w.addText(note, 0, height - 10, 0xFF808080, false);
        }
    }
}
