package com.sandevistanmod.bench;

import com.sandevistanmod.data.SandevistanData;
import com.sandevistanmod.energy.BatteryItem;
import com.sandevistanmod.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** Receitas das bancadas: sem formato (so as quantidades importam) e a bancada precisa estar com exatamente esses itens. */
public final class BenchRecipes {
    private BenchRecipes() {}

    /** Um ingrediente: quantos, como reconhecer o item, o icone mostrado e (opcional) a chave de idioma do nome generico. */
    public record Req(Predicate<ItemStack> test, int count, ItemStack icon, String key) {}

    public record Recipe(List<Req> in, ItemStack out) {}

    private static final Map<Integer, List<Recipe>> CACHE = new ConcurrentHashMap<>();

    public static List<Recipe> of(int kind) {
        return CACHE.computeIfAbsent(kind, BenchRecipes::build);
    }

    /** Fracao dos materiais que a reciclagem devolve. */
    public static final double RECYCLE_RATE = 0.30;

    /** Receita (da Bancada de Montagem ou da Medicinal) que produz este item, ou null se ele nao e reciclavel. */
    public static Recipe recycleOf(ItemStack st) {
        if (st.isEmpty()) return null;
        for (int kind : new int[]{BenchBlock.ASSEMBLY, BenchBlock.MEDICINAL}) {
            for (Recipe r : of(kind)) {
                if (r.out().is(st.getItem())) return r;
            }
        }
        return null;
    }

    /** Quanto de cada ingrediente volta ao reciclar 'n' itens (valor esperado: 30%, ainda sem arredondar). */
    public static double[] recycleExpected(Recipe r, int n) {
        double[] out = new double[r.in().size()];
        for (int k = 0; k < out.length; k++) {
            out[k] = r.in().get(k).count() * (double) n * RECYCLE_RATE / Math.max(1, r.out().getCount());
        }
        return out;
    }

    /** Itens devolvidos ao reciclar 'n' itens: 30% de cada ingrediente, a parte fracionaria arredondada ao acaso. */
    public static List<ItemStack> recycleYield(Recipe r, int n, net.minecraft.util.RandomSource rnd) {
        List<ItemStack> back = new ArrayList<>();
        double[] exp = recycleExpected(r, n);
        for (int k = 0; k < exp.length; k++) {
            int amount = (int) Math.floor(exp[k]);
            if (rnd.nextDouble() < exp[k] - amount) amount++;
            if (amount <= 0) continue;
            ItemStack icon = r.in().get(k).icon();
            int max = Math.max(1, icon.getMaxStackSize());
            while (amount > 0) {
                int c = Math.min(max, amount);
                back.add(icon.copyWithCount(c));
                amount -= c;
            }
        }
        return back;
    }

    /** A bancada deste tipo aceita este item em algum slot? */
    public static boolean accepts(int kind, ItemStack st) {
        for (Recipe r : of(kind)) {
            for (Req q : r.in()) if (q.test().test(st)) return true;
        }
        return false;
    }

    // ---------- construcao ----------
    private static Req i(ItemLike it, int n) {
        Item item = it.asItem();
        return new Req(st -> st.is(item), n, new ItemStack(item), null);
    }

    private static Recipe r(ItemLike out, int n, Req... in) {
        return new Recipe(Arrays.asList(in), new ItemStack(out.asItem(), n));
    }

    /** Materiais de volta de quem tinha Olhos de Visao tier II (2) ou III (3), sem contar o implante do tier anterior. */
    public static List<ItemStack> eyeNightRefund(int tier) {
        List<ItemStack> out = new ArrayList<>();
        if (tier >= 2) {
            out.add(new ItemStack(ModRegistries.WAFER.get(), 1));
            out.add(new ItemStack(ModRegistries.COMP_MELHORADO.get(), 2));
            out.add(new ItemStack(ModRegistries.FLUIDO.get(), 1));
            out.add(new ItemStack(Items.SPIDER_EYE, 1));
        }
        if (tier >= 3) {
            out.add(new ItemStack(ModRegistries.COMP_ALTA.get(), 2));
            out.add(new ItemStack(ModRegistries.PLACA.get(), 2));
            out.add(new ItemStack(ModRegistries.NUCLEO_COMP.get(), 1));
            out.add(new ItemStack(Items.SPIDER_EYE, 1));
            out.add(new ItemStack(ModRegistries.CHIP.get(), 1));
        }
        return out;
    }

    /** Materiais de volta de quem tinha o Injetor tier II (2) ou III (3): agora so existe o tier I. */
    public static List<ItemStack> injectorRefund(int tier) {
        List<ItemStack> out = new ArrayList<>();
        if (tier >= 2) {
            out.add(new ItemStack(ModRegistries.COMP_MELHORADO.get(), 3));
            out.add(new ItemStack(ModRegistries.WAFER.get(), 1));
            out.add(new ItemStack(ModRegistries.CHIP.get(), 1));
        }
        if (tier >= 3) {
            out.add(new ItemStack(ModRegistries.COMP_ALTA.get(), 3));
            out.add(new ItemStack(ModRegistries.NUCLEO_COMP.get(), 1));
            out.add(new ItemStack(ModRegistries.CHIP.get(), 1));
        }
        return out;
    }

    /** Valor por nivel de dificuldade (0 = mais caro ... 3 = mais barato). */
    private static int pk(int lvl, int a, int b, int c, int d) {
        return lvl == 0 ? a : lvl == 1 ? b : lvl == 2 ? c : d;
    }

    /** Poe a quantidade de cada item (par item, quantidade): troca a que ja existe ou acrescenta; 0 tira. */
    private static Req[] with(Req[] in, Object... pairs) {
        List<Req> l = new java.util.ArrayList<>(Arrays.asList(in));
        for (int k = 0; k < pairs.length; k += 2) {
            Item it = ((ItemLike) (pairs[k] instanceof java.util.function.Supplier<?> sp ? sp.get() : pairs[k])).asItem();
            int n = (Integer) pairs[k + 1];
            boolean found = false;
            for (int j = 0; j < l.size(); j++) {
                if (l.get(j).icon().is(it)) {
                    found = true;
                    if (n > 0) l.set(j, i(it, n)); else l.remove(j);
                    break;
                }
            }
            if (!found && n > 0) l.add(i(it, n));
        }
        return l.toArray(new Req[0]);
    }

    /** Tira dos ingredientes os de quantidade 0. */
    private static Req[] nz(Req... in) {
        return Arrays.stream(in).filter(q -> q.count() > 0).toArray(Req[]::new);
    }

    private static Req[] join(Req first, Req... rest) {
        Req[] out = new Req[rest.length + 1];
        out[0] = first;
        System.arraycopy(rest, 0, out, 1, rest.length);
        return out;
    }

    private static Req[] cat(Req[] a, Req[] b) {
        Req[] out = new Req[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    private static List<Recipe> build(int kind) {
        List<Recipe> out = new ArrayList<>();
        if (kind == BenchBlock.MEDICINAL) {
            // cada remedio usa plantas diferentes (e mais dificeis de achar), alem de ingredientes do mod
            // Pilula de Sanidade: flores calmantes (lirio-do-vale e orquidea azul do pantano)
            out.add(r(ModRegistries.PILULA.get(), 2, i(Items.LILY_OF_THE_VALLEY, 2), i(Items.BLUE_ORCHID, 2),
                    i(Items.SUGAR, 1)));
            // Imunossupressor: flor de esporos (cavernas exuberantes) e alho-silvestre
            out.add(r(ModRegistries.IMUNOSSUPRESSOR.get(), 1, i(ModRegistries.SERINGA, 1), i(Items.GLOW_BERRIES, 1),
                    i(Items.SUGAR, 1), i(Items.ALLIUM, 2)));
            // Estabilizador Neural: flor-tocha (farejador) e centaurea
            out.add(r(ModRegistries.ESTABILIZADOR.get(), 1, i(ModRegistries.SERINGA, 1), i(Items.HONEY_BOTTLE, 1),
                    i(Items.FERMENTED_SPIDER_EYE, 1), i(Items.SUGAR, 1), i(Items.SWEET_BERRIES, 1)));
            // tiers II e III (liberados pelas licencas do Ripperdoc): partem do remedio do tier anterior
            out.add(r(ModRegistries.PILULA_2.get(), 2, i(ModRegistries.PILULA, 2),
                    i(Items.AZURE_BLUET, 1)));
            out.add(r(ModRegistries.PILULA_3.get(), 2, i(ModRegistries.PILULA_2, 2), i(Items.GHAST_TEAR, 1)));
            out.add(r(ModRegistries.IMUNOSSUPRESSOR_2.get(), 1, i(ModRegistries.IMUNOSSUPRESSOR, 1), i(Items.HONEY_BOTTLE, 2),
                    i(Items.SUGAR, 2), i(Items.FERMENTED_SPIDER_EYE, 1)));
            out.add(r(ModRegistries.IMUNOSSUPRESSOR_3.get(), 1, i(ModRegistries.IMUNOSSUPRESSOR_2, 1),
                    i(Items.PHANTOM_MEMBRANE, 1), i(Items.SUGAR, 3), i(Items.ALLIUM, 1)));
            out.add(r(ModRegistries.ESTABILIZADOR_2.get(), 1, i(ModRegistries.ESTABILIZADOR, 1), i(Items.HONEY_BOTTLE, 1),
                    i(Items.CORNFLOWER, 2)));
            out.add(r(ModRegistries.ESTABILIZADOR_3.get(), 1, i(ModRegistries.ESTABILIZADOR_2, 1), i(Items.BREEZE_ROD, 1),
                    i(Items.SUGAR, 2), i(Items.CORNFLOWER, 1)));
        } else if (kind == BenchBlock.RECYCLER) {
            // metalurgia: carbono do carvao + ferro = aco (sucata: clique direito no Reciclador com ela na mao)
            out.add(r(ModRegistries.CARBONO.get(), 2, i(Items.COAL, 1)));
            out.add(r(ModRegistries.LINGOTE_ACO.get(), 1, i(Items.IRON_INGOT, 1), i(ModRegistries.CARBONO, 2)));
            out.add(r(ModRegistries.COMP_COMUM.get(), 3, i(ModRegistries.LINGOTE_ACO, 2)));
            out.add(r(ModRegistries.COMP_MELHORADO.get(), 2, i(ModRegistries.LINGOTE_ACO, 3), i(ModRegistries.COMP_COMUM, 2), i(ModRegistries.SOLDA, 1), i(ModRegistries.ALUMINIO, 1)));
            out.add(r(ModRegistries.COMP_ALTA.get(), 2, i(ModRegistries.LINGOTE_ACO, 4), i(ModRegistries.COMP_MELHORADO, 3),
                    i(ModRegistries.CAPACITOR, 2), i(ModRegistries.FLUIDO, 1), i(ModRegistries.CHIP, 3)));
            out.add(r(ModRegistries.ENGRENAGENS.get(), 2, i(ModRegistries.LINGOTE_ACO, 1), i(ModRegistries.COMP_COMUM, 2)));
            out.add(r(ModRegistries.FIOS.get(), 3, i(Items.COPPER_INGOT, 2), i(ModRegistries.BORRACHA, 1)));
            out.add(r(ModRegistries.LIGA.get(), 2, i(ModRegistries.LINGOTE_ACO, 2), i(Items.IRON_INGOT, 1), i(ModRegistries.CROMO, 1)));
            // refino de materias-primas (metalurgia e quimica)
            out.add(r(ModRegistries.CROMO.get(), 2, i(Items.EMERALD, 1), i(ModRegistries.CARBONO, 2)));
            out.add(r(ModRegistries.LIGA_CARBONO.get(), 1, i(ModRegistries.CARBONO, 3), i(ModRegistries.RESINA, 1)));
        } else {
            assembly(out);
        }
        return List.copyOf(out);
    }

    private static void assembly(List<Recipe> out) {
        Req comum3 = i(ModRegistries.COMP_COMUM, 3);
        Req melh3 = i(ModRegistries.COMP_MELHORADO, 3);
        Req alta3 = i(ModRegistries.COMP_ALTA, 3);
        Req sol = i(ModRegistries.SOLDA, 1);
        Req cap = i(ModRegistries.CAPACITOR, 1);
        Req placa = i(ModRegistries.PLACA, 1);
        Req musc2 = i(ModRegistries.MUSCULO, 2);
        Req servo = i(ModRegistries.MOTOR, 1);
        Req bat = i(ModRegistries.BATERIA, 1);
        Req liga = i(ModRegistries.LIGA, 1);
        Req eng = i(ModRegistries.ENGRENAGENS, 1);
        Req eng2 = i(ModRegistries.ENGRENAGENS, 2);
        Req fios2 = i(ModRegistries.FIOS, 2);
        Req fibra = i(ModRegistries.FIBRA, 1);
        Req cristal = i(ModRegistries.WAFER, 1);
        Req resina = i(ModRegistries.RESINA, 1);
        Req fluido = i(ModRegistries.FLUIDO, 1);
        Req chip = i(ModRegistries.CHIP, 1);

        // implantes de pele (v5.3.0): borracha + fios + resina + o material do tier
        out.add(r(ModRegistries.PELES.get(0).get(), 1, i(Items.IRON_INGOT, 6), i(ModRegistries.BORRACHA, 2), i(ModRegistries.FIOS, 2), i(ModRegistries.RESINA, 1)));
        out.add(r(ModRegistries.PELES.get(1).get(), 1, i(ModRegistries.CHUMBO, 6), i(ModRegistries.BORRACHA, 3), i(ModRegistries.FIOS, 2), i(ModRegistries.RESINA, 1)));
        out.add(r(ModRegistries.PELES.get(2).get(), 1, i(ModRegistries.LINGOTE_ACO, 6), i(ModRegistries.BORRACHA, 3), i(ModRegistries.FIOS, 3), i(ModRegistries.RESINA, 2), i(ModRegistries.COMP_COMUM, 2)));
        out.add(r(ModRegistries.PELES.get(3).get(), 1, i(Items.DIAMOND, 4), i(ModRegistries.BORRACHA, 4), i(ModRegistries.FIOS, 3), i(ModRegistries.RESINA, 2), i(ModRegistries.COMP_MELHORADO, 2)));
        out.add(r(ModRegistries.PELES.get(4).get(), 1, i(ModRegistries.TITANIO, 6), i(ModRegistries.BORRACHA, 4), i(ModRegistries.FIOS, 4), i(ModRegistries.RESINA, 3), i(ModRegistries.COMP_ALTA, 2)));
        out.add(r(ModRegistries.PELES.get(5).get(), 1, i(Items.NETHERITE_INGOT, 2), i(ModRegistries.LIGA_CARBONO, 2), i(ModRegistries.BORRACHA, 5), i(ModRegistries.FIOS, 4), i(ModRegistries.RESINA, 3), i(ModRegistries.COMP_ALTA, 2)));

        // componentes eletricos e mecanicos novos (v5.3.0)
        out.add(r(ModRegistries.TRANSFORMADOR.get(), 1, i(ModRegistries.BOBINA, 2), i(ModRegistries.CHAPA_ACO, 2), i(ModRegistries.FIOS, 1)));
        out.add(r(ModRegistries.CONTATOR.get(), 1, i(ModRegistries.BOBINA, 1), i(Items.COPPER_INGOT, 2), i(ModRegistries.PLASTICO, 1)));
        out.add(r(ModRegistries.RELE.get(), 1, i(ModRegistries.BOBINA, 1), i(Items.IRON_NUGGET, 2), i(ModRegistries.PLASTICO, 1), i(Items.REDSTONE, 1)));
        out.add(r(ModRegistries.MICRO_COMPUTADOR.get(), 1, i(ModRegistries.NUCLEO_COMP, 1), i(ModRegistries.WAFER, 1), i(ModRegistries.PLACA, 1), i(ModRegistries.CHIP, 1),
                i(ModRegistries.TRANSISTOR, 2), i(ModRegistries.PLASTICO, 1), sol));
        out.add(r(ModRegistries.TURBINA_AR.get(), 1, i(ModRegistries.VENTOINHA, 2), i(ModRegistries.MOTOR, 1), i(ModRegistries.PLACA_ALUMINIO, 3),
                i(ModRegistries.ROLAMENTO, 1), i(ModRegistries.FLUIDO, 1)));
        out.add(r(ModRegistries.TURBINA_JATO.get(), 1, i(ModRegistries.TITANIO, 3), i(ModRegistries.MOTOR, 1), i(ModRegistries.VENTOINHA, 2),
                i(ModRegistries.ROLAMENTO, 2), i(ModRegistries.LIGA_CARBONO, 1), i(ModRegistries.CHAPA_ACO, 3)));

        // componentes de computacao
        out.add(r(ModRegistries.NUCLEO_COMP.get(), 1, i(ModRegistries.COMP_MELHORADO, 2), i(ModRegistries.PLACA, 2), cap, i(ModRegistries.WAFER, 1), i(ModRegistries.COOLER, 1)));
        out.add(r(ModRegistries.MODULO_RAM.get(), 1, i(ModRegistries.PLACA, 2), cap, i(ModRegistries.COMP_MELHORADO, 1)));

        // baterias (saem vazias; carregue no Carregador de Baterias)
        Req cap2 = i(ModRegistries.CAPACITOR, 2);
        Req bat2 = i(ModRegistries.BATERIA, 2);
        Req litio2 = i(ModRegistries.LITIO, 2);
        Req fus = i(ModRegistries.FUSIVEL, 1);
        out.add(new Recipe(Arrays.asList(comum3, bat, placa, sol, litio2), BatteryItem.empty(ModRegistries.battery(1))));
        out.add(new Recipe(Arrays.asList(i(ModRegistries.COMP_COMUM, 2), i(ModRegistries.COMP_MELHORADO, 2), bat2, placa, sol, litio2, i(ModRegistries.battery(1), 1)),
                BatteryItem.empty(ModRegistries.battery(2))));
        out.add(new Recipe(Arrays.asList(melh3, cap2, bat2, liga, sol, litio2, fus, i(ModRegistries.battery(2), 1)), BatteryItem.empty(ModRegistries.battery(3))));
        out.add(new Recipe(Arrays.asList(alta3, cap2, bat2, liga, fluido, i(ModRegistries.LITIO, 3), fus, i(ModRegistries.battery(3), 1)), BatteryItem.empty(ModRegistries.battery(4))));
        out.add(new Recipe(Arrays.asList(alta3, i(ModRegistries.NUCLEO_COMP, 1), cap2, fluido, liga, bat, i(ModRegistries.LITIO, 4), fus, i(ModRegistries.battery(4), 1)),
                BatteryItem.empty(ModRegistries.battery(5))));

        // implantes extras (3 tiers; o Ripperdoc instala). II = o anterior + melhorados; III = o anterior + alta precisao
        Req cristal2 = i(ModRegistries.WAFER, 2);
        Req nucleo = i(ModRegistries.NUCLEO_COMP, 1);
        Req matriz1 = i(ModRegistries.MATRIZ_CONTENCAO, 1);
        Req olho = i(Items.SPIDER_EYE, 1);
        Req melh2 = i(ModRegistries.COMP_MELHORADO, 2);
        Req alta2 = i(ModRegistries.COMP_ALTA, 2);
        Req placa2 = i(ModRegistries.PLACA, 2);
        out.add(r(ModRegistries.BOTAS.get(0).get(), 1, musc2, servo, i(ModRegistries.TURBINA_AR, 1), i(ModRegistries.LIGA, 2), cap, melh2, i(Items.BLAZE_ROD, 2), i(ModRegistries.CHAPA_ACO, 3)));
        out.add(r(ModRegistries.BOTAS.get(1).get(), 1, i(ModRegistries.BOTAS.get(0).get(), 1), musc2, melh3, cap, i(ModRegistries.TURBINA_AR, 1), i(Items.BLAZE_ROD, 2), chip));
        out.add(r(ModRegistries.BOTAS.get(2).get(), 1, i(ModRegistries.BOTAS.get(1).get(), 1), musc2, alta3, cap, i(ModRegistries.TURBINA_AR, 1), i(Items.BLAZE_ROD, 2), chip));
        out.add(r(ModRegistries.JETPACKS.get(0).get(), 1, i(ModRegistries.LIGA, 3), servo, i(ModRegistries.TURBINA_JATO, 1), fluido, cap2, melh3,
                i(Items.BLAZE_ROD, 4), i(ModRegistries.FIOS, 1), i(ModRegistries.PLACA, 3), i(ModRegistries.CHAPA_ACO, 6)));
        out.add(r(ModRegistries.JETPACKS.get(1).get(), 1, i(ModRegistries.JETPACKS.get(0).get(), 1), i(ModRegistries.LIGA, 2), alta2, fluido, i(ModRegistries.TURBINA_JATO, 1),
                i(Items.BLAZE_ROD, 4), i(ModRegistries.FIOS, 1), i(ModRegistries.PLACA, 3), i(ModRegistries.CHAPA_ACO, 6), nucleo));
        out.add(r(ModRegistries.JETPACKS.get(2).get(), 1, i(ModRegistries.JETPACKS.get(1).get(), 1), alta3, nucleo, cap2, i(ModRegistries.TURBINA_JATO, 1),
                i(Items.BLAZE_ROD, 4), i(ModRegistries.FIOS, 1), i(ModRegistries.PLACA, 3), i(ModRegistries.CHAPA_ACO, 6)));
        out.add(r(ModRegistries.IMPLANTE_XP.get(0).get(), 1, cristal, placa, resina, comum3, i(Items.EXPERIENCE_BOTTLE, 1)));
        out.add(r(ModRegistries.IMPLANTE_XP.get(1).get(), 1, i(ModRegistries.IMPLANTE_XP.get(0).get(), 1), melh3, cap, i(Items.EXPERIENCE_BOTTLE, 1), chip));
        out.add(r(ModRegistries.IMPLANTE_XP.get(2).get(), 1, i(ModRegistries.IMPLANTE_XP.get(1).get(), 1), alta3, cap, i(Items.EXPERIENCE_BOTTLE, 1), chip));
        out.add(r(ModRegistries.SCANNER.get(0).get(), 1, cristal2, placa2, melh2, cap, matriz1, i(ModRegistries.SENSOR, 2), i(ModRegistries.FIBRA_OPTICA, 2)));
        out.add(r(ModRegistries.SCANNER.get(1).get(), 1, i(ModRegistries.SCANNER.get(0).get(), 1), alta2, cap, matriz1));
        out.add(r(ModRegistries.SCANNER.get(2).get(), 1, i(ModRegistries.SCANNER.get(1).get(), 1), alta3, nucleo, matriz1));
        // pares de olhos: tier I
        out.add(r(ModRegistries.OLHOS.get(0).get(0).get(), 1, cristal2, servo, placa, comum3, olho, i(ModRegistries.SENSOR, 1), i(ModRegistries.FIBRA_OPTICA, 1)));
        out.add(r(ModRegistries.OLHOS.get(1).get(0).get(), 1, cristal, placa2, melh2, cap, fios2, olho, i(ModRegistries.SENSOR, 1), i(ModRegistries.FIBRA_OPTICA, 1)));
        out.add(r(ModRegistries.OLHOS.get(2).get(0).get(), 1, cristal2, cap2, melh3, placa, olho, i(ModRegistries.SENSOR, 1), i(ModRegistries.FIBRA_OPTICA, 1)));
        out.add(r(ModRegistries.OLHOS.get(3).get(0).get(), 1, cristal2, fluido, placa, melh2, fios2, olho, i(ModRegistries.SENSOR, 1), i(ModRegistries.FIBRA_OPTICA, 1)));
        // olhos: tiers II e III
        Req[][] eyeT2 = {{cristal, melh2, servo}, {placa2, melh2, fios2}, {cap2, melh2, fluido}, {cristal, melh2, fluido}};
        Req[][] eyeT3 = {{cristal2, alta2, placa}, {alta2, cap2, nucleo}, {alta3, cap2, nucleo}, {alta2, placa2, nucleo}};
        for (int e = 0; e < 3; e++) { // a Visao Noturna/Termica (indice 3) so tem o tier I
            List<Req> two = new java.util.ArrayList<>();
            two.add(i(ModRegistries.OLHOS.get(e).get(0).get(), 1));
            two.addAll(Arrays.asList(eyeT2[e]));
            two.add(olho);
            out.add(r(ModRegistries.OLHOS.get(e).get(1).get(), 1, two.toArray(new Req[0])));
            List<Req> three = new java.util.ArrayList<>();
            three.add(i(ModRegistries.OLHOS.get(e).get(1).get(), 1));
            three.addAll(Arrays.asList(eyeT3[e]));
            three.add(olho);
            three.add(chip);
            out.add(r(ModRegistries.OLHOS.get(e).get(2).get(), 1, three.toArray(new Req[0])));
        }

        // ---- itens dificeis: bobina, matriz e o Nucleo Estelar (Estrela do Nether + Sinalizador) ----
        Req cap2b = i(ModRegistries.CAPACITOR, 2);
        Req bobina = i(ModRegistries.BOBINA_SUPER, 1);
        Req matriz = i(ModRegistries.MATRIZ_CONTENCAO, 1);
        Req estrela = i(Items.NETHER_STAR, 1);
        Req sinal = i(Items.BEACON, 1);
        Req estelar = i(ModRegistries.NUCLEO_ESTELAR, 1);
        out.add(r(ModRegistries.BOBINA_SUPER.get(), 1, i(ModRegistries.TITANIO, 3), i(ModRegistries.BOBINA, 2), i(ModRegistries.LIGA_CARBONO, 1), cap2b, i(ModRegistries.FLUIDO, 2)));
        out.add(r(ModRegistries.MATRIZ_CONTENCAO.get(), 1, alta3, nucleo, cristal2, cap2b, placa, i(ModRegistries.LIGA_CARBONO, 2)));
        out.add(r(ModRegistries.NUCLEO_ESTELAR.get(), 1, estrela, sinal, bobina, matriz, alta3));
        // Reator Arc (peito): I = Nucleo Estelar; II/III/IV pedem mais estrelas e pecas dificeis
        out.add(r(ModRegistries.REATORES.get(0).get(), 1, estelar, matriz, i(ModRegistries.LIGA, 3), i(ModRegistries.FLUIDO, 2), i(ModRegistries.TRANSFORMADOR, 1), i(ModRegistries.CONTATOR, 1), fus));
        out.add(r(ModRegistries.REATORES.get(1).get(), 1, i(ModRegistries.REATORES.get(0).get(), 1), estrela, bobina, matriz));
        out.add(r(ModRegistries.REATORES.get(2).get(), 1, i(ModRegistries.REATORES.get(1).get(), 1), estrela,
                i(ModRegistries.BOBINA_SUPER, 2), i(ModRegistries.MATRIZ_CONTENCAO, 2)));
        out.add(r(ModRegistries.REATORES.get(3).get(), 1, i(ModRegistries.REATORES.get(2).get(), 1), i(ModRegistries.NUCLEO_ESTELAR, 2),
                i(ModRegistries.BOBINA_SUPER, 2), i(ModRegistries.MATRIZ_CONTENCAO, 1), alta3));
        // Jetpack IV
        out.add(r(ModRegistries.JETPACKS.get(3).get(), 1, i(ModRegistries.JETPACKS.get(2).get(), 1), estrela, bobina, matriz, alta3, nucleo, i(ModRegistries.TURBINA_JATO, 1)));
        // Implante Solar (cabeca)
        out.add(r(ModRegistries.SOLARES.get(0).get(), 1, i(ModRegistries.PAINEL_SOLAR, 1), placa2, cristal, melh2, cap));
        out.add(r(ModRegistries.SOLARES.get(1).get(), 1, i(ModRegistries.SOLARES.get(0).get(), 1), i(ModRegistries.PAINEL_SOLAR, 1), melh3, chip));
        out.add(r(ModRegistries.SOLARES.get(2).get(), 1, i(ModRegistries.SOLARES.get(1).get(), 1), i(ModRegistries.PAINEL_SOLAR, 1), alta3, cap, chip));
        // Laminas Mantis (a mesma receita serve para um braco; faca duas para os dois)
        out.add(r(ModRegistries.MANTIS.get(0).get(), 1, i(ModRegistries.ESPADA_CIBER, 1), i(ModRegistries.CHAPA_ACO, 5), i(ModRegistries.LIGA, 2), musc2, servo,
                i(ModRegistries.COMP_ALTA, 2), i(ModRegistries.CHIP, 3)));
        out.add(r(ModRegistries.MANTIS.get(1).get(), 1, i(ModRegistries.MANTIS.get(0).get(), 1), alta3, i(ModRegistries.LIGA, 2), servo,
                i(ModRegistries.ESPADA_CIBER, 1), nucleo));
        out.add(r(ModRegistries.MANTIS.get(2).get(), 1, i(ModRegistries.MANTIS.get(1).get(), 1), alta3, i(ModRegistries.LIGA, 3), fluido));
        out.add(r(ModRegistries.MANTIS.get(3).get(), 1, i(ModRegistries.MANTIS.get(2).get(), 1), i(Items.ECHO_SHARD, 3), i(ModRegistries.LIGA_CARBONO, 2), alta3, matriz, nucleo,
                i(ModRegistries.LIGA, 3)));
        // Injetor automatico (ombro)
        out.add(r(ModRegistries.INJETORES.get(0).get(), 1, i(ModRegistries.SERINGA, 2), servo, i(ModRegistries.RELE, 1), placa, resina, cap, melh2));
        // Pulmao Reforcado (substitui o pulmao da respiracao: velocidade e menos fome)
        out.add(r(ModRegistries.PULMAO.get(0).get(), 1, i(ModRegistries.MUSCULO, 2), i(ModRegistries.RESINA, 2), servo, placa, melh2, cap));
        out.add(r(ModRegistries.PULMAO.get(1).get(), 1, i(ModRegistries.PULMAO.get(0).get(), 1), i(Items.PHANTOM_MEMBRANE, 2), melh3, fluido, chip));
        out.add(r(ModRegistries.PULMAO.get(2).get(), 1, i(ModRegistries.PULMAO.get(1).get(), 1), i(Items.GHAST_TEAR, 1), alta3, nucleo, chip));
        // Respiracao Aquatica (pulmoes)
        out.add(r(ModRegistries.RESPIRACAO.get(0).get(), 1, i(Items.PRISMARINE_SHARD, 4), i(Items.GLASS_BOTTLE, 2), servo, placa, melh2, cap));
        out.add(r(ModRegistries.RESPIRACAO.get(1).get(), 1, i(ModRegistries.RESPIRACAO.get(0).get(), 1), i(Items.HEART_OF_THE_SEA, 1), melh3, fluido, chip));
        out.add(r(ModRegistries.RESPIRACAO.get(2).get(), 1, i(ModRegistries.RESPIRACAO.get(1).get(), 1), i(Items.HEART_OF_THE_SEA, 1), alta3, nucleo, chip));
        // Sistema circulatorio
        out.add(r(ModRegistries.ADRENALINA.get(0).get(), 1, i(ModRegistries.SERINGA, 2), i(Items.GLOWSTONE_DUST, 4), i(Items.REDSTONE, 4), servo, melh2, cap));
        out.add(r(ModRegistries.BOMBA_SANGUE.get(0).get(), 1, i(ModRegistries.CORACAO_FERRO, 1), i(Items.GHAST_TEAR, 1), servo, melh3, fluido));
        out.add(r(ModRegistries.MICRORROTORES.get(0).get(), 1, i(ModRegistries.ENGRENAGENS, 2), servo, i(ModRegistries.FIOS, 2), melh2, cap));
        out.add(r(ModRegistries.REGULADOR.get(0).get(), 1, i(ModRegistries.SERINGA, 1), i(Items.GOLDEN_APPLE, 1), nucleo, melh3, chip));
        // Deck de Quickhack (cabeca) e chips de hack
        out.add(r(ModRegistries.DECK.get(0).get(), 1, i(ModRegistries.CHIP, 2), i(ModRegistries.MODULO_RAM, 1), cap, melh2, i(ModRegistries.PLACA, 1)));
        out.add(r(ModRegistries.DECK.get(1).get(), 1, i(ModRegistries.DECK.get(0).get(), 1), i(ModRegistries.MODULO_RAM, 2), melh3, cap, chip));
        out.add(r(ModRegistries.DECK.get(2).get(), 1, i(ModRegistries.DECK.get(1).get(), 1), i(ModRegistries.NUCLEO_COMP, 1), alta3, i(ModRegistries.MODULO_RAM, 2), chip));
        for (int h = 0; h < com.sandevistanmod.logic.Quickhack.COUNT; h++) {
            var qh = ModRegistries.QUICKHACKS.get(h).get();
            int mt = com.sandevistanmod.logic.Quickhack.MIN_TIER[h];
            if (mt == 1) out.add(r(qh, 1, chip, i(ModRegistries.MODULO_RAM, 1), i(ModRegistries.FIOS, 2), cap));
            else if (mt == 2) out.add(r(qh, 1, chip, i(ModRegistries.MODULO_RAM, 2), i(ModRegistries.FIOS, 3), melh2, cap));
            else out.add(r(qh, 1, i(ModRegistries.CHIP, 2), i(ModRegistries.MODULO_RAM, 3), i(ModRegistries.NUCLEO_COMP, 1), alta3, cap));
        }
        // Cyberdeck: Upgrade de RAM e Realocador de RAM (Cortex Frontal)
        out.add(r(ModRegistries.RAM_UPGRADE.get(0).get(), 1, i(ModRegistries.CHIP, 1), i(ModRegistries.MODULO_RAM, 3), i(ModRegistries.FIOS, 3), cap, melh2));
        out.add(r(ModRegistries.RAM_REALOC.get(0).get(), 1, i(ModRegistries.CHIP, 2), i(ModRegistries.MODULO_RAM, 4), i(ModRegistries.BOBINA, 1), cap, i(ModRegistries.COMP_MELHORADO, 3)));
        // Tendoes de Jenkins (pernas): exclusivo com as Pernas Ciberneticas
        out.add(r(ModRegistries.TENDOES.get(0).get(), 1, i(ModRegistries.CHIP, 1), i(ModRegistries.FIOS, 4), i(ModRegistries.MODULO_RAM, 1), cap, melh2, i(ModRegistries.MUSCULO, 2)));
        out.add(r(ModRegistries.TENDOES.get(1).get(), 1, i(ModRegistries.TENDOES.get(0).get(), 1), i(ModRegistries.MODULO_RAM, 2), melh3, cap, chip, i(ModRegistries.MUSCULO, 2)));
        out.add(r(ModRegistries.TENDOES.get(2).get(), 1, i(ModRegistries.TENDOES.get(1).get(), 1), i(ModRegistries.NUCLEO_COMP, 1), alta3, cap, chip, i(ModRegistries.MUSCULO, 2)));
        // Carregador por inducao (corpo)
        out.add(r(ModRegistries.INDUCAO.get(0).get(), 1, i(ModRegistries.CARREGADOR, 1), i(ModRegistries.BOBINA, 1), cap, melh2, chip));
        out.add(r(ModRegistries.INDUCAO.get(1).get(), 1, i(ModRegistries.INDUCAO.get(0).get(), 1), i(ModRegistries.CARREGADOR_2, 1), melh3, cap, chip));
        out.add(r(ModRegistries.INDUCAO.get(2).get(), 1, i(ModRegistries.INDUCAO.get(1).get(), 1), i(ModRegistries.CARREGADOR_3, 1), alta3, cap, chip));
        // Canhao de Braco (um por braco; faca duas para os dois)
        out.add(r(ModRegistries.CANHOES.get(0).get(), 1, i(Items.DISPENSER, 1), i(ModRegistries.CHAPA_ACO, 6), i(Items.TNT, 2), servo, i(ModRegistries.CONTATOR, 1), cap, melh3, chip));
        out.add(r(ModRegistries.CANHOES.get(1).get(), 1, i(ModRegistries.CANHOES.get(0).get(), 1), alta3, i(ModRegistries.LIGA, 3), servo, i(Items.TNT, 2)));
        out.add(r(ModRegistries.CANHOES.get(2).get(), 1, i(ModRegistries.CANHOES.get(1).get(), 1), alta3, i(ModRegistries.LIGA, 3), nucleo, i(Items.TNT, 4), chip));

        // implantes (tier I: componentes comuns; II: o implante anterior + melhorados; III: o anterior + alta precisao)
        int[] slots = {SandevistanData.SLOT_ARM_R, SandevistanData.SLOT_LEG_R, SandevistanData.SLOT_BONE,
                SandevistanData.SLOT_NERVE, SandevistanData.SLOT_HEART};
        Req[][] t1 = {
                {musc2, servo, bat, liga, sol},
                {musc2, i(ModRegistries.ENGRENAGENS, 2), servo, sol},
                {i(ModRegistries.LIGA, 2), i(ModRegistries.RESINA, 2), eng, sol},
                {fios2, i(ModRegistries.FIBRA, 2), resina, sol},
                {musc2, bat, fluido, placa, sol}};
        Req[][] t2 = {
                {musc2, servo, liga, sol},
                {musc2, eng2, sol},
                {i(ModRegistries.LIGA, 2), i(ModRegistries.RESINA, 2), sol},
                {fios2, i(ModRegistries.FIBRA, 2), sol},
                {musc2, bat, fluido, sol}};
        Req[][] t3 = {
                {musc2, liga, cap, sol},
                {musc2, eng, cap, sol},
                {i(ModRegistries.LIGA, 2), resina, cap, sol},
                {fios2, cristal, cap, sol},
                {musc2, cap, placa, sol}};
        for (int k = 0; k < slots.length; k++) {
            boolean leg = slots[k] == SandevistanData.SLOT_LEG_R;
            boolean heart = slots[k] == SandevistanData.SLOT_HEART;
            boolean bone = slots[k] == SandevistanData.SLOT_BONE;
            boolean nerve = slots[k] == SandevistanData.SLOT_NERVE;
            Req[] base1 = bone ? new Req[] {i(ModRegistries.COMP_COMUM, 6), i(Items.BONE, 3)} : nerve ? new Req[] {melh3} : leg ? new Req[] {melh3, i(Items.IRON_INGOT, 1)} : heart ? new Req[] {melh3} : new Req[] {comum3};
            out.add(new Recipe(Arrays.asList(cat(base1, t1[k])), new ItemStack(ModRegistries.tierImplant(slots[k], 1))));
            out.add(new Recipe(Arrays.asList(cat(join(i(ModRegistries.tierImplant(slots[k], 1), 1), melh3), t2[k])),
                    new ItemStack(ModRegistries.tierImplant(slots[k], 2))));
            out.add(new Recipe(Arrays.asList(cat(join(i(ModRegistries.tierImplant(slots[k], 2), 1), alta3, chip), t3[k])),
                    new ItemStack(ModRegistries.tierImplant(slots[k], 3))));
        }
        // Link Neural (sem tiers)
        out.add(r(ModRegistries.LINK_NEURAL.get(), 1, i(ModRegistries.FIBRA, 2), placa, chip, sol,
                i(ModRegistries.COMP_COMUM, 1), i(ModRegistries.FIBRA_OPTICA, 2), i(ModRegistries.MICRO_COMPUTADOR, 1)));

        // chipware e chips
        out.add(r(ModRegistries.CHIPWARE.get(), 1, chip, i(ModRegistries.MICRO_COMPUTADOR, 1), cristal, fibra, i(ModRegistries.PLACA, 2), i(ModRegistries.COMP_COMUM, 2), sol, cap));
        Req chipware = i(ModRegistries.CHIPWARE, 1);
        Req comum2 = i(ModRegistries.COMP_COMUM, 2);
        Req[][] c1 = {
                {i(ModRegistries.MUSCULO, 1), bat, cap, servo, sol, placa},
                {i(ModRegistries.ESTABILIZADOR, 1), cristal, resina, placa, sol, fibra},
                {servo, i(ModRegistries.COOLER, 1), eng2, liga, sol},
                {servo, i(ModRegistries.MUSCULO, 1), eng, cap, sol, placa},
                {i(ModRegistries.MODULO_RAM, 2), placa, cap, sol, bat}};
        int[] types = {SandevistanData.CHIP_MARTIAL, SandevistanData.CHIP_PAIN, SandevistanData.CHIP_MINING,
                SandevistanData.CHIP_WALKER, SandevistanData.CHIP_RAM};
        for (int k = 0; k < types.length; k++) {
            int type = types[k];
            out.add(new Recipe(Arrays.asList(cat(join(chipware, comum2), c1[k])), new ItemStack(ModRegistries.chipItem(type, 1))));
            if (!SandevistanData.chipHasTiers(type)) continue;
            boolean ram = type == SandevistanData.CHIP_RAM;
            Req[] e2 = ram ? new Req[] {i(ModRegistries.MODULO_RAM, 2), cap, sol, placa} : new Req[] {i(ModRegistries.PLACA, 2), cap, sol, fibra};
            Req[] e3 = ram ? new Req[] {i(ModRegistries.MODULO_RAM, 2), cap, cristal, sol} : new Req[] {i(ModRegistries.PLACA, 2), cap, cristal, sol};
            out.add(new Recipe(Arrays.asList(cat(join(i(ModRegistries.chipItem(type, 1), 1), melh3), e2)), new ItemStack(ModRegistries.chipItem(type, 2))));
            out.add(new Recipe(Arrays.asList(cat(join(i(ModRegistries.chipItem(type, 2), 1), alta3), e3)), new ItemStack(ModRegistries.chipItem(type, 3))));
        }

        // Ferramenta Multiuso e modulos da Mesa de Upgrades (3 tiers por modulo)
        Req nucleo2 = i(ModRegistries.NUCLEO_COMP, 1);
        out.add(r(ModRegistries.MULTITOOL.get(), 1, i(ModRegistries.PICARETA_CIBER, 1), i(ModRegistries.MACHADO_CIBER, 1), i(ModRegistries.PA_CIBER, 1),
                i(Items.DIAMOND, 3), i(ModRegistries.LIGA, 3), i(ModRegistries.LINGOTE_ACO, 4), i(ModRegistries.NUCLEO_COMP, 1)));
        out.add(r(ModRegistries.MOD_VELOCIDADE.get(0).get(), 1, servo, cap, i(ModRegistries.LINGOTE_ACO, 2), chip, i(Items.REDSTONE, 4)));
        out.add(r(ModRegistries.MOD_DANO.get(0).get(), 1, i(ModRegistries.LIGA, 2), fios2, i(ModRegistries.LINGOTE_ACO, 2), chip, i(Items.DIAMOND, 1)));
        out.add(r(ModRegistries.MOD_EFICIENCIA.get(0).get(), 1, servo, fios2, placa, i(ModRegistries.LINGOTE_ACO, 2), chip));
        out.add(r(ModRegistries.MOD_FORTUNA.get(0).get(), 1, i(ModRegistries.NUCLEO_COMP, 1), i(Items.EMERALD, 4), i(Items.DIAMOND, 2), i(ModRegistries.CHIP, 2), i(ModRegistries.LINGOTE_ACO, 3)));
        out.add(r(ModRegistries.MOD_DURAB.get(0).get(), 1, chip, cap, i(ModRegistries.LINGOTE_ACO, 2), i(ModRegistries.LIGA, 2), i(Items.OBSIDIAN, 1)));
        out.add(r(ModRegistries.MOD_CONGELANTE.get(0).get(), 1, chip, cap, i(ModRegistries.LINGOTE_ACO, 2), i(Items.BLUE_ICE, 2), i(Items.SNOW_BLOCK, 4)));
        out.add(r(ModRegistries.MOD_VENENOSO.get(0).get(), 1, chip, cap, i(ModRegistries.LINGOTE_ACO, 2), i(Items.SPIDER_EYE, 4), i(Items.FERMENTED_SPIDER_EYE, 2)));
        out.add(r(ModRegistries.MOD_WITHER.get(0).get(), 1, chip, cap, i(ModRegistries.LINGOTE_ACO, 2), i(Items.WITHER_ROSE, 2), i(Items.SOUL_SAND, 4)));
        out.add(r(ModRegistries.MOD_TROVAO.get(0).get(), 1, chip, cap, i(ModRegistries.LINGOTE_ACO, 2), i(Items.LIGHTNING_ROD, 2), i(Items.COPPER_BLOCK, 1)));
        Req[][] up2 = {{i(Items.REDSTONE_BLOCK, 1)}, {i(Items.DIAMOND, 2)}, {i(Items.AMETHYST_SHARD, 4)}, {i(Items.EMERALD, 4)},
                {i(Items.OBSIDIAN, 2), i(Items.DIAMOND, 1)}, {i(Items.BLUE_ICE, 4), i(Items.DIAMOND, 1)}, {i(Items.FERMENTED_SPIDER_EYE, 4), i(Items.DIAMOND, 1)},
                {i(Items.SOUL_SAND, 8), i(Items.DIAMOND, 1)}, {i(Items.LIGHTNING_ROD, 2), i(Items.DIAMOND, 1)}};
        Req[][] up3 = {{i(Items.GLOWSTONE, 2)}, {i(Items.NETHERITE_INGOT, 1), i(Items.DIAMOND, 2)}, {i(Items.DIAMOND, 2)}, {i(Items.EMERALD_BLOCK, 1)},
                {i(Items.NETHERITE_INGOT, 1), i(Items.DIAMOND, 2)}, {i(Items.BLUE_ICE, 8), i(Items.NETHERITE_INGOT, 1)}, {i(Items.FERMENTED_SPIDER_EYE, 8), i(Items.NETHERITE_INGOT, 1)},
                {i(Items.WITHER_SKELETON_SKULL, 1), i(Items.NETHERITE_INGOT, 1)}, {i(Items.LIGHTNING_ROD, 4), i(Items.NETHERITE_INGOT, 1)}};
        for (int t = 0; t < ModRegistries.MODULOS.size(); t++) {
            List<net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item>> mods = ModRegistries.MODULOS.get(t);
            out.add(new Recipe(Arrays.asList(cat(new Req[] {i(mods.get(0), 1), melh3, servo, cap}, up2[t])), new ItemStack(mods.get(1).get())));
            out.add(new Recipe(Arrays.asList(cat(new Req[] {i(mods.get(1), 1), alta3, nucleo2, chip}, up3[t])), new ItemStack(mods.get(2).get())));
        }

        // Modulo de Encantamento vazio: na bigorna, com um livro encantado, ele passa a carregar aquele encantamento
        out.add(r(ModRegistries.MOD_ENCANTO.get(), 1, chip, cap, i(ModRegistries.LINGOTE_ACO, 2), i(Items.LAPIS_LAZULI, 4), i(Items.AMETHYST_SHARD, 2)));

        // Ferramentas de Aco que precisam da bancada (tridente: melhora o tridente vanilla e mantem os encantamentos) e Ferramentas Ciber
        out.add(r(ModRegistries.MACA_ACO.get(), 1, i(ModRegistries.LINGOTE_ACO, 6), i(Items.IRON_BLOCK, 1), i(Items.STICK, 1), i(ModRegistries.LIGA, 2)));
        out.add(r(ModRegistries.TRIDENTE_ACO.get(), 1, new Req(st -> st.is(Items.TRIDENT), 1, new ItemStack(Items.TRIDENT), null),
                i(ModRegistries.LINGOTE_ACO, 4), i(ModRegistries.LIGA, 2)));
        for (int k = 0; k < ModRegistries.FERRAMENTAS_CIBER.size(); k++) {
            out.add(r(ModRegistries.FERRAMENTAS_CIBER.get(k).get(), 1, i(ModRegistries.FERRAMENTAS_ACO.get(k), 1), i(ModRegistries.COMP_ALTA, 3),
                    i(ModRegistries.MICRO_COMPUTADOR, 1), chip));
        }

        // Sandevistan Apogee: tres pecas (9 itens cada) e a montagem final
        out.add(r(ModRegistries.ACELERADOR.get(), 1, i(ModRegistries.COMP_ALTA, 4), i(ModRegistries.ENGRENAGENS, 4), i(ModRegistries.BOBINA_SUPER, 1), i(ModRegistries.CAPACITOR, 2),
                i(ModRegistries.FLUIDO, 2), i(ModRegistries.SOLDA, 2), i(ModRegistries.CHIP, 3), i(ModRegistries.MICRO_COMPUTADOR, 2), i(ModRegistries.LIGA, 3), i(ModRegistries.PIGMENTO_APOGEE, 1)));
        out.add(r(ModRegistries.ESPINHA.get(), 1, i(ModRegistries.COMP_ALTA, 5), i(ModRegistries.FIOS, 5), i(ModRegistries.COOLER, 1), i(ModRegistries.BATERIA, 2), i(ModRegistries.LIGA, 5),
                i(ModRegistries.SOLDA, 2), i(ModRegistries.CHIP, 3), i(ModRegistries.PIGMENTO_APOGEE, 1)));
        out.add(r(ModRegistries.NEURALINK.get(), 1, i(ModRegistries.COMP_ALTA, 5), i(ModRegistries.FIOS, 5), cristal, i(ModRegistries.FIBRA, 2), resina, sol, i(ModRegistries.CHIP, 3),
                i(ModRegistries.MICRO_COMPUTADOR, 2), i(ModRegistries.PIGMENTO_APOGEE, 1)));

        // modelos coloridos: pigmento + item da assinatura do modelo + melhorados (Falcon, Dynalar, Zetatech, QianT)
        Req[] sig = {placa, cap, fluido, liga};
        for (int v = 0; v < ModRegistries.VARIANT_IDS.size(); v++) {
            Req base = i(ModRegistries.PIGMENTOS.get(v), 1);
            // Falcon (v=0) e o mais caro; depois Dynalar, Zetatech e QianT/Warp Dancer, o mais barato
            Req melhV = i(ModRegistries.COMP_MELHORADO, pk(v, 3, 3, 2, 2));
            Req solV = i(ModRegistries.SOLDA, pk(v, 1, 1, 1, 0));
            Req[] common = nz(base, sig[v], melhV, solV, chip);
            Req[] accel = cat(common, nz(i(ModRegistries.ENGRENAGENS, pk(v, 3, 3, 2, 2)), i(ModRegistries.MOTOR, 1), i(ModRegistries.COMP_ALTA, pk(v, 2, 2, 1, 1))));
            Req[] spine = cat(common, new Req[] {fios2});
            Req[] neural = cat(common, new Req[] {cristal, fibra});
            var MEL = ModRegistries.COMP_MELHORADO;
            var ALT = ModRegistries.COMP_ALTA;
            var MIC = ModRegistries.MICRO_COMPUTADOR;
            switch (v) {
                case 0 -> { // Falcon
                    accel = with(accel, MEL, 0, ModRegistries.PLACA, 0, ModRegistries.MOTOR, 0, ModRegistries.BOBINA_SUPER, 1, ALT, 5, MIC, 1, ModRegistries.COOLER, 1);
                    spine = with(spine, MEL, 0, ALT, 4, ModRegistries.CHIP, 3, ModRegistries.LIGA, 4, ModRegistries.FIOS, 5, MIC, 1);
                    neural = with(neural, MEL, 0, ALT, 3, ModRegistries.FIBRA, 2, MIC, 1, ModRegistries.NUCLEO_COMP, 1);
                }
                case 1 -> { // Dynalar
                    accel = with(accel, MEL, 0, ALT, 4, ModRegistries.CAPACITOR, 3, ModRegistries.ENGRENAGENS, 5, ModRegistries.CHIP, 2, MIC, 1);
                    spine = with(spine, MEL, 0, ALT, 3, ModRegistries.FIOS, 5, ModRegistries.CHIP, 3, ModRegistries.CAPACITOR, 3, ModRegistries.LIGA, 3);
                    neural = with(neural, MEL, 0, ALT, 3, ModRegistries.FIBRA, 2, ModRegistries.CHIP, 2, MIC, 1, ModRegistries.CAPACITOR, 2);
                }
                case 2 -> { // Zetatech
                    accel = with(accel, MIC, 1, ModRegistries.CHIP, 2, ModRegistries.MOTOR, 2);
                    spine = with(spine, MEL, 0, ALT, 2, ModRegistries.FIOS, 3, ModRegistries.CHIP, 2, ModRegistries.LIGA, 2);
                    neural = with(neural, MEL, 0, ALT, 1, ModRegistries.FIBRA, 2, MIC, 1, ModRegistries.CHIP, 2);
                }
                default -> { // Warp Dancer (QianT)
                    accel = with(accel, MEL, 0, ALT, 2, MIC, 1, ModRegistries.CHIP, 2);
                    spine = with(spine, MEL, 0, ALT, 2, ModRegistries.LIGA, 2, ModRegistries.SOLDA, 1);
                    neural = with(neural, ModRegistries.FIBRA, 2, ModRegistries.CHIP, 2, MEL, 4);
                }
            }
            out.add(new Recipe(Arrays.asList(accel), new ItemStack(ModRegistries.VARIANT_ACELERADOR.get(v).get())));
            out.add(new Recipe(Arrays.asList(spine), new ItemStack(ModRegistries.VARIANT_ESPINHA.get(v).get())));
            out.add(new Recipe(Arrays.asList(neural), new ItemStack(ModRegistries.VARIANT_NEURALINK.get(v).get())));
        }

        // Sandevistan por tier: T1 (reflexo) -> T2 (reflexo) -> T3 (barra de 8 s) -> T4 (barra de 12 s), de cada modelo
        net.minecraft.world.level.ItemLike[] acc = new net.minecraft.world.level.ItemLike[5];
        net.minecraft.world.level.ItemLike[] spn = new net.minecraft.world.level.ItemLike[5];
        net.minecraft.world.level.ItemLike[] neu = new net.minecraft.world.level.ItemLike[5];
        acc[0] = ModRegistries.ACELERADOR.get();
        spn[0] = ModRegistries.ESPINHA.get();
        neu[0] = ModRegistries.NEURALINK.get();
        for (int v = 0; v < ModRegistries.VARIANT_IDS.size(); v++) {
            acc[v + 1] = ModRegistries.VARIANT_ACELERADOR.get(v).get();
            spn[v + 1] = ModRegistries.VARIANT_ESPINHA.get(v).get();
            neu[v + 1] = ModRegistries.VARIANT_NEURALINK.get(v).get();
        }
        Req chip2 = i(ModRegistries.CHIP, 2);
        // dificuldade: Apogee e Falcon (nivel 0, o mais caro), Dynalar (1), Zetatech (2) e Warp Dancer/QianT (3, o mais barato)
        int[] lvlOf = {0, 0, 1, 2, 3};
        for (int v = 0; v < 5; v++) {
            net.minecraft.world.item.Item sd1 = ModRegistries.sandevistanItem(v, 1);
            net.minecraft.world.item.Item sd2 = ModRegistries.sandevistanItem(v, 2);
            net.minecraft.world.item.Item sd3 = ModRegistries.sandevistanItem(v, 3);
            net.minecraft.world.item.Item sd4 = ModRegistries.sandevistanItem(v, 4);
            int L = lvlOf[v];
            // T1 usa as TRES pecas do modelo (neuralink, espinha e acelerador); os tiers seguintes melhoram o anterior
            out.add(r(sd1, 1, nz(i(acc[v], 1), i(spn[v], 1), i(neu[v], 1),
                    i(ModRegistries.CHIP, pk(L, 2, 1, 1, 1)), i(ModRegistries.COMP_MELHORADO, pk(L, 3, 3, 3, 2)), i(ModRegistries.CAPACITOR, pk(L, 1, 1, 1, 0)),
                    i(ModRegistries.MOTOR, pk(L, 1, 1, 0, 0)), sol, i(ModRegistries.COMP_ALTA, pk(L, 3, 2, 2, 2)))));
            out.add(r(sd2, 1, nz(i(sd1, 1), i(ModRegistries.COMP_ALTA, pk(L, 3, 3, 2, 2)), i(ModRegistries.NUCLEO_COMP, 1), i(ModRegistries.MOTOR, pk(L, 2, 1, 1, 1)),
                    i(ModRegistries.CHIP, pk(L, 2, 2, 1, 1)), i(ModRegistries.FLUIDO, 1), i(ModRegistries.LIGA, pk(L, 1, 1, 0, 0)), i(ModRegistries.SOLDA, pk(L, 1, 1, 1, 0)))));
            out.add(r(sd3, 1, nz(i(sd2, 1), i(ModRegistries.COMP_ALTA, pk(L, 4, 3, 3, 2)), i(ModRegistries.NUCLEO_COMP, pk(L, 2, 2, 1, 1)), i(ModRegistries.CHIP, pk(L, 3, 2, 2, 2)),
                    i(ModRegistries.FLUIDO, pk(L, 2, 2, 1, 1)), i(ModRegistries.LIGA, pk(L, 2, 2, 2, 1)), i(ModRegistries.CAPACITOR, pk(L, 2, 2, 1, 1)), i(ModRegistries.SOLDA, pk(L, 2, 1, 1, 1)))));
            out.add(r(sd4, 1, nz(i(sd3, 1), i(ModRegistries.COMP_ALTA, pk(L, 4, 4, 3, 3)), i(ModRegistries.NUCLEO_COMP, pk(L, 2, 2, 1, 1)), i(ModRegistries.LIGA, pk(L, 3, 2, 2, 2)),
                    i(ModRegistries.FLUIDO, pk(L, 3, 2, 2, 2)), i(ModRegistries.CAPACITOR, pk(L, 2, 2, 2, 1)), i(ModRegistries.MOTOR, pk(L, 2, 2, 1, 1)), i(Items.NETHERITE_INGOT, 1))));
        }
    }
}
