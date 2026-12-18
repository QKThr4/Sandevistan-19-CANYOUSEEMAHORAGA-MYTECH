package com.sandevistanmod.registry;

import com.sandevistanmod.SandevistanMod;
import com.sandevistanmod.data.SandevistanData;
import com.sandevistanmod.bench.BenchBlock;
import com.sandevistanmod.bench.BenchMenu;
import com.sandevistanmod.energy.BatteryItem;
import com.sandevistanmod.energy.EnergyBlock;
import com.sandevistanmod.energy.EnergyBlockEntity;
import com.sandevistanmod.robot.ElectricBolt;
import com.sandevistanmod.robot.RoboCreeper;
import com.sandevistanmod.robot.RoboDog;
import com.sandevistanmod.robot.RoboDrone;
import com.sandevistanmod.robot.RoboSecurity;
import com.sandevistanmod.robot.RoboSkeleton;
import com.sandevistanmod.robot.RoboZombie;
import com.sandevistanmod.logic.ExtItem;
import com.sandevistanmod.logic.ChipItem;
import com.sandevistanmod.logic.ClinicBlock;
import com.sandevistanmod.logic.ImplantItem;
import com.sandevistanmod.logic.PillItem;
import com.sandevistanmod.logic.GoodMindEffect;
import com.sandevistanmod.logic.ImmunoItem;
import com.sandevistanmod.logic.StabilizerItem;
import com.sandevistanmod.logic.SandevistanItem;
import com.google.common.collect.ImmutableSet;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModRegistries {
    private ModRegistries() {}

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SandevistanMod.MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, SandevistanMod.MODID);
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, SandevistanMod.MODID);
    public static final DeferredRegister<PoiType> POIS =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, SandevistanMod.MODID);
    public static final DeferredRegister<VillagerProfession> PROFESSIONS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, SandevistanMod.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SandevistanMod.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SandevistanMod.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SandevistanMod.MODID);

    public static final Supplier<AttachmentType<SandevistanData>> SANDEVISTAN =
            ATTACHMENTS.register("sandevistan",
                    () -> AttachmentType.serializable(() -> new SandevistanData()).copyOnDeath().build());

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name,
                () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, name)));
    }

    public static final Supplier<SoundEvent> SND_ON = sound("sandevistan_on");
    public static final Supplier<SoundEvent> SND_OFF = sound("sandevistan_off");
    /** Sons de ligar/desligar de todos os Sandevistans, menos o Apogee. */
    public static final Supplier<SoundEvent> SND_ON_V = sound("sandevistan_on_v");
    public static final Supplier<SoundEvent> SND_OFF_V = sound("sandevistan_off_v");
    public static final Supplier<SoundEvent> SND_JET_START = sound("jetpack_start");
    public static final Supplier<SoundEvent> SND_JET_LOOP = sound("jetpack_loop");
    public static final Supplier<SoundEvent> TINNITUS = sound("tinnitus");
    public static final Supplier<SoundEvent> PSY_SND_1 = sound("psy_snd_1");
    public static final Supplier<SoundEvent> PSY_SND_2 = sound("psy_snd_2");
    public static final Supplier<SoundEvent> ALERT = sound("alert");
    public static final Supplier<SoundEvent> PSY_MUSIC_1 = sound("psy_music_1");
    public static final Supplier<SoundEvent> PSY_MUSIC_2 = sound("psy_music_2");

    private static DeferredItem<SandevistanItem> sandevistan(String name, int variant) {
        return sandevistan(name, variant, 4);
    }

    private static DeferredItem<SandevistanItem> sandevistan(String name, int variant, int tier) {
        return ITEMS.register(name, () -> new SandevistanItem(new Item.Properties().stacksTo(1)
                .rarity(tier >= 4 ? Rarity.EPIC : tier == 3 ? Rarity.RARE : Rarity.UNCOMMON), variant, tier));
    }

    private static final String[] SAND_IDS = {"sandevistan", "sandevistan_falcon", "sandevistan_dynalar", "sandevistan_zetatech", "sandevistan_qiant"};

    /** Sandevistan T1, T2 e T3 de cada modelo (indice 0 a 2 = tier 1 a 3); o T4 e o item que ja existia. */
    public static final List<List<DeferredItem<SandevistanItem>>> SANDEVISTAN_TIERS = List.of(
            sandTier(1), sandTier(2), sandTier(3));

    private static List<DeferredItem<SandevistanItem>> sandTier(int tier) {
        List<DeferredItem<SandevistanItem>> out = new java.util.ArrayList<>();
        for (int v = 0; v < SAND_IDS.length; v++) out.add(sandevistan(SAND_IDS[v] + "_t" + tier, v, tier));
        return out;
    }

    /** Item do Sandevistan do modelo (0 a 4) e do tier (1 a 4). */
    public static Item sandevistanItem(int variant, int tier) {
        int v = Math.max(0, Math.min(4, variant));
        int t = Math.max(1, Math.min(4, tier));
        return t == 4 ? SANDEVISTANS.get(v).get() : SANDEVISTAN_TIERS.get(t - 1).get(v).get();
    }

    /** Modelos de Sandevistan na ordem: Apogee, Falcon, Dynalar, Zetatech, QianT. */
    public static final List<DeferredItem<SandevistanItem>> SANDEVISTANS = List.of(
            sandevistan("sandevistan", 0), sandevistan("sandevistan_falcon", 1), sandevistan("sandevistan_dynalar", 2),
            sandevistan("sandevistan_zetatech", 3), sandevistan("sandevistan_qiant", 4));
    public static final DeferredItem<SandevistanItem> SANDEVISTAN_ITEM = SANDEVISTANS.get(0);

    public static final DeferredHolder<MobEffect, GoodMindEffect> GOOD_MIND =
            EFFECTS.register("good_mind", () -> new GoodMindEffect());

    /** Seringa vazia: base do Imunossupressor e do Estabilizador Neural; sobra depois de injetar. */
    public static final DeferredItem<Item> SERINGA = ITEMS.registerSimpleItem("seringa", new Item.Properties().stacksTo(16));
    private static Item.Properties med(int tier) {
        return new Item.Properties().stacksTo(16).rarity(tier == 3 ? Rarity.RARE : tier == 2 ? Rarity.UNCOMMON : Rarity.COMMON);
    }

    public static final DeferredItem<StabilizerItem> ESTABILIZADOR = ITEMS.register("estabilizador_neural", () -> new StabilizerItem(med(1), 1));
    public static final DeferredItem<StabilizerItem> ESTABILIZADOR_2 = ITEMS.register("estabilizador_neural_2", () -> new StabilizerItem(med(2), 2));
    public static final DeferredItem<StabilizerItem> ESTABILIZADOR_3 = ITEMS.register("estabilizador_neural_3", () -> new StabilizerItem(med(3), 3));
    public static final DeferredItem<PillItem> PILULA = ITEMS.register("pilula_sanidade", () -> new PillItem(med(1), 1));
    public static final DeferredItem<PillItem> PILULA_2 = ITEMS.register("pilula_sanidade_2", () -> new PillItem(med(2), 2));
    public static final DeferredItem<PillItem> PILULA_3 = ITEMS.register("pilula_sanidade_3", () -> new PillItem(med(3), 3));
    public static final DeferredItem<ImmunoItem> IMUNOSSUPRESSOR = ITEMS.register("imunossupressor", () -> new ImmunoItem(med(1), 1));
    public static final DeferredItem<ImmunoItem> IMUNOSSUPRESSOR_2 = ITEMS.register("imunossupressor_2", () -> new ImmunoItem(med(2), 2));
    public static final DeferredItem<ImmunoItem> IMUNOSSUPRESSOR_3 = ITEMS.register("imunossupressor_3", () -> new ImmunoItem(med(3), 3));

    public static final DeferredBlock<ClinicBlock> CLINICA = BLOCKS.register("clinica_ripperdoc",
            () -> new ClinicBlock(BlockBehaviour.Properties.of().strength(3.0f, 6.0f).sound(SoundType.METAL)
                    .lightLevel(s -> 7)));
    public static final DeferredBlock<com.sandevistanmod.robot.AntiRaidBlock> ESTATUA_ANTIRAID = BLOCKS.register("estatua_antiraid",
            () -> new com.sandevistanmod.robot.AntiRaidBlock(BlockBehaviour.Properties.of().strength(3.0f, 9.0f).sound(SoundType.STONE)
                    .lightLevel(s -> 5).noOcclusion()));
    public static final DeferredItem<BlockItem> ESTATUA_ANTIRAID_ITEM = ITEMS.register("estatua_antiraid",
            () -> new BlockItem(ESTATUA_ANTIRAID.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> CLINICA_ITEM = ITEMS.register("clinica_ripperdoc",
            () -> new BlockItem(CLINICA.get(), new Item.Properties()));

    /** Posto de trabalho do Ripperdoc: o aldeao que pega o bloco da clinica vira o doutor. */
    public static final ResourceKey<PoiType> RIPPERDOC_POI_KEY = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE,
            ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "ripperdoc"));
    public static final Supplier<PoiType> RIPPERDOC_POI = POIS.register("ripperdoc",
            () -> new PoiType(ImmutableSet.copyOf(CLINICA.get().getStateDefinition().getPossibleStates()), 1, 1));
    public static final Supplier<VillagerProfession> RIPPERDOC = PROFESSIONS.register("ripperdoc",
            () -> new VillagerProfession("ripperdoc",
                    holder -> holder.is(RIPPERDOC_POI_KEY), holder -> holder.is(RIPPERDOC_POI_KEY),
                    ImmutableSet.of(), ImmutableSet.of(), null));

    public static final DeferredItem<Item> WAFER = ITEMS.registerSimpleItem("wafer_silicio", new Item.Properties());
    public static final DeferredItem<Item> FIBRA = ITEMS.registerSimpleItem("fibra_sinaptica", new Item.Properties());
    public static final DeferredItem<Item> VENTOINHA = ITEMS.registerSimpleItem("ventoinha", new Item.Properties());
    public static final DeferredItem<Item> BATERIA = ITEMS.registerSimpleItem("bateria_energia", new Item.Properties());
    // ---- v5.3.0: materias-primas e componentes realistas ----
    public static final DeferredItem<Item> ALUMINIO = plain("aluminio");
    public static final DeferredItem<Item> LITIO = plain("litio");
    public static final DeferredItem<Item> TITANIO = plain("titanio");
    public static final DeferredItem<Item> CROMO = plain("cromo");
    public static final DeferredItem<Item> SILICIO = plain("silicio");
    public static final DeferredItem<Item> BORRACHA = plain("borracha");
    public static final DeferredItem<Item> PLASTICO = plain("plastico");
    public static final DeferredItem<Item> CHUMBO = plain("chumbo");
    public static final DeferredItem<Item> LIGA_CARBONO = plain("liga_carbono");
    public static final DeferredItem<Item> CHAPA_ACO = plain("chapa_aco");
    public static final DeferredItem<Item> BARRA_ALUMINIO = plain("barra_aluminio");
    public static final DeferredItem<Item> PLACA_ALUMINIO = plain("placa_aluminio");
    public static final DeferredItem<Item> BOBINA = plain("bobina");
    public static final DeferredItem<Item> FIBRA_OPTICA = plain("fibra_optica");
    public static final DeferredItem<Item> CONTATOR = plain("contator");
    public static final DeferredItem<Item> TRANSFORMADOR = plain("transformador");
    public static final DeferredItem<Item> LED = plain("led");
    public static final DeferredItem<Item> DIODO = plain("diodo");
    public static final DeferredItem<Item> TRANSISTOR = plain("transistor");
    public static final DeferredItem<Item> RELE = plain("rele");
    public static final DeferredItem<Item> FUSIVEL = plain("fusivel");
    public static final DeferredItem<Item> SENSOR = plain("sensor");
    public static final DeferredItem<Item> MICRO_COMPUTADOR = plain("micro_computador");
    public static final DeferredItem<Item> AMOSTRA_BIO = plain("amostra_biologica");
    public static final DeferredItem<Item> ROLAMENTO = plain("rolamento");
    public static final DeferredItem<Item> MOTOR = plain("motor_inducao");
    public static final DeferredItem<Item> COOLER = plain("cooler");
    public static final DeferredItem<Item> TURBINA_AR = plain("turbina_ar_condensado");
    public static final DeferredItem<Item> TURBINA_JATO = plain("turbina_jato");
    public static final DeferredItem<Item> LATEX = plain("latex");
    public static final DeferredItem<Item> POLIMERO = plain("polimero");
    public static final DeferredItem<Item> PEPITA_TITANIO = plain("pepita_titanio");
    public static final DeferredItem<Item> SILICIO_BRUTO = plain("silicio_bruto");
    public static final DeferredItem<Item> CHUMBO_BRUTO = plain("chumbo_bruto");
    public static final DeferredItem<Item> BAUXITA = plain("bauxita");
    public static final DeferredItem<Item> EXTRATOR_LATEX = ITEMS.register("extrator_latex",
            () -> new com.sandevistanmod.tool.LatexExtractor(new Item.Properties().durability(64)));
    private static DeferredBlock<net.minecraft.world.level.block.Block> ore(String name, int minXp, int maxXp) {
        return BLOCKS.register(name, () -> new net.minecraft.world.level.block.DropExperienceBlock(
                net.minecraft.util.valueproviders.UniformInt.of(minXp, maxXp),
                BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.STONE).strength(3.0f, 3.0f)
                        .requiresCorrectToolForDrops().sound(SoundType.STONE)));
    }

    private static DeferredItem<BlockItem> oreItem(DeferredBlock<net.minecraft.world.level.block.Block> b, String name) {
        return ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
    }

    public static final DeferredBlock<net.minecraft.world.level.block.Block> MINERIO_LITIO = ore("minerio_litio", 2, 5);
    public static final DeferredBlock<net.minecraft.world.level.block.Block> MINERIO_TITANIO = ore("minerio_titanio", 3, 7);
    public static final DeferredBlock<net.minecraft.world.level.block.Block> MINERIO_CHUMBO = ore("minerio_chumbo", 0, 2);
    public static final DeferredBlock<net.minecraft.world.level.block.Block> MINERIO_BAUXITA = ore("minerio_bauxita", 0, 2);
    public static final DeferredItem<BlockItem> MINERIO_LITIO_ITEM = oreItem(MINERIO_LITIO, "minerio_litio");
    public static final DeferredItem<BlockItem> MINERIO_TITANIO_ITEM = oreItem(MINERIO_TITANIO, "minerio_titanio");
    public static final DeferredItem<BlockItem> MINERIO_CHUMBO_ITEM = oreItem(MINERIO_CHUMBO, "minerio_chumbo");
    public static final DeferredItem<BlockItem> MINERIO_BAUXITA_ITEM = oreItem(MINERIO_BAUXITA, "minerio_bauxita");
    public static final DeferredItem<Item> BOBINA_SUPER = plain("bobina_supercondutora");
    public static final List<DeferredItem<Item>> NOVOS = List.of(LATEX, EXTRATOR_LATEX, POLIMERO, PEPITA_TITANIO, SILICIO_BRUTO, CHUMBO_BRUTO, BAUXITA, ALUMINIO, LITIO, TITANIO, CROMO, SILICIO, BORRACHA, PLASTICO, CHUMBO, LIGA_CARBONO, CHAPA_ACO, BARRA_ALUMINIO, PLACA_ALUMINIO, BOBINA, FIBRA_OPTICA, CONTATOR, TRANSFORMADOR, LED, DIODO, TRANSISTOR, RELE, FUSIVEL, SENSOR, MICRO_COMPUTADOR, AMOSTRA_BIO, ROLAMENTO, MOTOR, COOLER, WAFER, BOBINA_SUPER, TURBINA_AR, TURBINA_JATO);

    // ---- Sucata, componentes e itens de montagem (v5.0.0) ----
    private static DeferredItem<Item> plain(String name) {
        return ITEMS.registerSimpleItem(name, new Item.Properties());
    }

    public static final DeferredItem<Item> SUCATA = plain("sucata");
    public static final DeferredItem<Item> SINAL_ALERTA = ITEMS.register("sinal_de_alerta",
            () -> new com.sandevistanmod.robot.AlertSignalItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> LINGOTE_ACO = plain("lingote_aco");
    public static final DeferredItem<Item> CARBONO = plain("carbono");
    public static final DeferredItem<Item> COMP_COMUM = plain("componente_comum");
    public static final DeferredItem<Item> COMP_MELHORADO = plain("componente_melhorado");
    public static final DeferredItem<Item> COMP_ALTA = plain("componente_alta_precisao");
    public static final DeferredItem<Item> ENGRENAGENS = plain("conjunto_engrenagens");
    public static final DeferredItem<Item> FIOS = plain("fios_eletronicos");
    public static final DeferredItem<Item> NUCLEO_COMP = plain("nucleo_computacional");
    public static final DeferredItem<Item> MODULO_RAM = plain("modulo_ram");
    public static final DeferredItem<Item> SOLDA = plain("barra_solda");
    public static final DeferredItem<Item> PLACA = plain("placa_circuito");
    public static final DeferredItem<Item> CAPACITOR = plain("capacitor");
    public static final DeferredItem<Item> MUSCULO = plain("musculo_sintetico");
    public static final DeferredItem<Item> RESINA = plain("resina_biocompativel");
    public static final DeferredItem<Item> LIGA = plain("liga_reforcada");
    public static final DeferredItem<Item> FLUIDO = plain("fluido_refrigerante");
    /** Pigmentos dos modelos coloridos, na mesma ordem de VARIANT_IDS (Falcon, Dynalar, Zetatech, QianT). */
    public static final List<DeferredItem<Item>> PIGMENTOS = List.of(plain("pigmento_falcon"), plain("pigmento_dynalar"),
            plain("pigmento_zetatech"), plain("pigmento_qiant"));
    /** Pigmento verde-claro do Sandevistan Apogee (pecas base). */
    public static final DeferredItem<Item> PIGMENTO_APOGEE = plain("pigmento_apogee");

    // ---- Bancadas e minerio ----
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SandevistanMod.MODID);
    public static final Supplier<net.minecraft.world.inventory.MenuType<BenchMenu>> BENCH_MENU = MENUS.register("bancada",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(BenchMenu::new));

    public static final Supplier<net.minecraft.world.inventory.MenuType<com.sandevistanmod.logic.InjectorMenu>> INJECTOR_MENU = MENUS.register("injetor",
            () -> new net.minecraft.world.inventory.MenuType<>(com.sandevistanmod.logic.InjectorMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));

    public static final Supplier<net.minecraft.world.inventory.MenuType<com.sandevistanmod.energy.EnergyMenu>> ENERGY_MENU = MENUS.register("energia",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(com.sandevistanmod.energy.EnergyMenu::new));

    private static DeferredBlock<BenchBlock> bench(String name, int kind) {
        return BLOCKS.register(name, () -> new BenchBlock(BlockBehaviour.Properties.of().strength(3.0f, 6.0f)
                .sound(kind == BenchBlock.MEDICINAL ? SoundType.WOOD : SoundType.METAL).requiresCorrectToolForDrops(), kind));
    }

    public static final Supplier<net.minecraft.world.inventory.MenuType<com.sandevistanmod.tool.UpgradeMenu>> UPGRADE_MENU = MENUS.register("mesa_upgrades",
            () -> new net.minecraft.world.inventory.MenuType<>(com.sandevistanmod.tool.UpgradeMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredBlock<com.sandevistanmod.tool.UpgradeTableBlock> MESA_UPGRADES = BLOCKS.register("mesa_upgrades",
            () -> new com.sandevistanmod.tool.UpgradeTableBlock(BlockBehaviour.Properties.of().strength(3.0f, 6.0f)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> MESA_UPGRADES_ITEM = ITEMS.register("mesa_upgrades",
            () -> new BlockItem(MESA_UPGRADES.get(), new Item.Properties()));
    public static final DeferredItem<com.sandevistanmod.tool.MultiToolItem> MULTITOOL = ITEMS.register("ferramenta_multiuso",
            () -> new com.sandevistanmod.tool.MultiToolItem(com.sandevistanmod.tool.MultiToolItem.props()));
    /** Modulos da ferramenta: 3 tiers cada (indice 0 = tier I). */
    public static final List<DeferredItem<Item>> MOD_VELOCIDADE = List.of(plain("modulo_velocidade"), plain("modulo_velocidade_2"), plain("modulo_velocidade_3"));
    public static final List<DeferredItem<Item>> MOD_DANO = List.of(plain("modulo_dano"), plain("modulo_dano_2"), plain("modulo_dano_3"));
    public static final List<DeferredItem<Item>> MOD_EFICIENCIA = List.of(plain("modulo_eficiencia"), plain("modulo_eficiencia_2"), plain("modulo_eficiencia_3"));
    public static final List<DeferredItem<Item>> MOD_FORTUNA = List.of(plain("modulo_fortuna"), plain("modulo_fortuna_2"), plain("modulo_fortuna_3"));
    public static final List<DeferredItem<Item>> MOD_DURAB = List.of(plain("modulo_durabilidade"), plain("modulo_durabilidade_2"), plain("modulo_durabilidade_3"));
    public static final List<DeferredItem<Item>> MOD_CONGELANTE = List.of(plain("modulo_congelante"), plain("modulo_congelante_2"), plain("modulo_congelante_3"));
    public static final List<DeferredItem<Item>> MOD_VENENOSO = List.of(plain("modulo_venenoso"), plain("modulo_venenoso_2"), plain("modulo_venenoso_3"));
    public static final List<DeferredItem<Item>> MOD_WITHER = List.of(plain("modulo_wither"), plain("modulo_wither_2"), plain("modulo_wither_3"));
    public static final List<DeferredItem<Item>> MOD_TROVAO = List.of(plain("modulo_trovejante"), plain("modulo_trovejante_2"), plain("modulo_trovejante_3"));
    /** Tipos 1..9 (codigo = tipo*10 + tier): velocidade, dano, eficiencia, fortuna, durabilidade, congelante, venenoso, wither, trovejante. */
    public static final List<List<DeferredItem<Item>>> MODULOS = List.of(MOD_VELOCIDADE, MOD_DANO, MOD_EFICIENCIA, MOD_FORTUNA,
            MOD_DURAB, MOD_CONGELANTE, MOD_VENENOSO, MOD_WITHER, MOD_TROVAO);
    /** Modulo de encantamento: criado na Mesa de Upgrades a partir de um livro encantado (guarda o encantamento e o nivel). */
    public static final DeferredItem<Item> MOD_ENCANTO = ITEMS.register("modulo_encantamento",
            () -> new com.sandevistanmod.tool.EnchantModuleItem(new Item.Properties().stacksTo(1)));

    // ---- Ferramentas de Aco e Ciber ----
    public static final DeferredItem<Item> ESPADA_ACO = ITEMS.register("espada_aco", com.sandevistanmod.tool.ModTools::steelSword);
    public static final DeferredItem<Item> PICARETA_ACO = ITEMS.register("picareta_aco", com.sandevistanmod.tool.ModTools::steelPick);
    public static final DeferredItem<Item> MACHADO_ACO = ITEMS.register("machado_aco", com.sandevistanmod.tool.ModTools::steelAxe);
    public static final DeferredItem<Item> PA_ACO = ITEMS.register("pa_aco", com.sandevistanmod.tool.ModTools::steelShovel);
    public static final DeferredItem<Item> ENXADA_ACO = ITEMS.register("enxada_aco", com.sandevistanmod.tool.ModTools::steelHoe);
    public static final DeferredItem<Item> ARCO_ACO = ITEMS.register("arco_aco", com.sandevistanmod.tool.ModTools::steelBow);
    public static final DeferredItem<Item> BESTA_ACO = ITEMS.register("besta_aco", com.sandevistanmod.tool.ModTools::steelCrossbow);
    public static final DeferredItem<Item> TRIDENTE_ACO = ITEMS.register("tridente_aco", com.sandevistanmod.tool.ModTools::steelTrident);
    public static final DeferredItem<Item> MACA_ACO = ITEMS.register("maca_aco", com.sandevistanmod.tool.ModTools::steelMace);
    public static final DeferredItem<Item> FLECHA_ACO = ITEMS.register("flecha_aco", () -> new com.sandevistanmod.tool.ModTools.SteelArrow(new Item.Properties()));
    public static final DeferredItem<Item> ESPADA_CIBER = ITEMS.register("espada_ciber", com.sandevistanmod.tool.ModTools.CySword::new);
    public static final DeferredItem<Item> PICARETA_CIBER = ITEMS.register("picareta_ciber", com.sandevistanmod.tool.ModTools.CyPick::new);
    public static final DeferredItem<Item> MACHADO_CIBER = ITEMS.register("machado_ciber", com.sandevistanmod.tool.ModTools.CyAxe::new);
    public static final DeferredItem<Item> PA_CIBER = ITEMS.register("pa_ciber", com.sandevistanmod.tool.ModTools.CyShovel::new);
    public static final DeferredItem<Item> ENXADA_CIBER = ITEMS.register("enxada_ciber", com.sandevistanmod.tool.ModTools.CyHoe::new);
    public static final DeferredItem<Item> ARCO_CIBER = ITEMS.register("arco_ciber", com.sandevistanmod.tool.ModTools.CyBow::new);
    public static final DeferredItem<Item> BESTA_CIBER = ITEMS.register("besta_ciber", com.sandevistanmod.tool.ModTools.CyCrossbow::new);
    public static final DeferredItem<Item> TRIDENTE_CIBER = ITEMS.register("tridente_ciber", com.sandevistanmod.tool.ModTools.CyTrident::new);
    public static final DeferredItem<Item> MACA_CIBER = ITEMS.register("maca_ciber", com.sandevistanmod.tool.ModTools.CyMace::new);
    /** Aco: espada, picareta, machado, pa, enxada, arco, besta, tridente, maca, flecha; Ciber: os mesmos 9 sem a flecha. */
    public static final DeferredItem<Item> ESPADA_TITANIO = ITEMS.register("espada_titanio", com.sandevistanmod.tool.ModTools::titaniumSword);
    public static final DeferredItem<Item> PICARETA_TITANIO = ITEMS.register("picareta_titanio", com.sandevistanmod.tool.ModTools::titaniumPick);
    public static final DeferredItem<Item> MACHADO_TITANIO = ITEMS.register("machado_titanio", com.sandevistanmod.tool.ModTools::titaniumAxe);
    public static final DeferredItem<Item> PA_TITANIO = ITEMS.register("pa_titanio", com.sandevistanmod.tool.ModTools::titaniumShovel);
    public static final DeferredItem<Item> ENXADA_TITANIO = ITEMS.register("enxada_titanio", com.sandevistanmod.tool.ModTools::titaniumHoe);
    public static final List<DeferredItem<Item>> FERRAMENTAS_TITANIO = List.of(ESPADA_TITANIO, PICARETA_TITANIO, MACHADO_TITANIO, PA_TITANIO, ENXADA_TITANIO);
    public static final List<DeferredItem<Item>> FERRAMENTAS_ACO = List.of(ESPADA_ACO, PICARETA_ACO, MACHADO_ACO, PA_ACO, ENXADA_ACO,
            ARCO_ACO, BESTA_ACO, TRIDENTE_ACO, MACA_ACO, FLECHA_ACO);
    public static final List<DeferredItem<Item>> FERRAMENTAS_CIBER = List.of(ESPADA_CIBER, PICARETA_CIBER, MACHADO_CIBER, PA_CIBER, ENXADA_CIBER,
            ARCO_CIBER, BESTA_CIBER, TRIDENTE_CIBER, MACA_CIBER);
    public static final DeferredBlock<BenchBlock> BANCADA_MONTAGEM = bench("bancada_montagem", BenchBlock.ASSEMBLY);
    public static final DeferredBlock<BenchBlock> BANCADA_MEDICINAL = bench("bancada_medicinal", BenchBlock.MEDICINAL);
    public static final DeferredBlock<BenchBlock> RECICLADOR = bench("reciclador_sucata", BenchBlock.RECYCLER);
    public static final DeferredItem<BlockItem> BANCADA_MONTAGEM_ITEM = ITEMS.register("bancada_montagem",
            () -> new BlockItem(BANCADA_MONTAGEM.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BANCADA_MEDICINAL_ITEM = ITEMS.register("bancada_medicinal",
            () -> new BlockItem(BANCADA_MEDICINAL.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> RECICLADOR_ITEM = ITEMS.register("reciclador_sucata",
            () -> new BlockItem(RECICLADOR.get(), new Item.Properties()));

    // ---- Energia ----
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SandevistanMod.MODID);

    private static DeferredItem<BatteryItem> battery(String name, int type) {
        return ITEMS.register(name, () -> new BatteryItem(new Item.Properties().stacksTo(1)
                .durability(SandevistanData.BAT_CAP[type]).rarity(type >= 4 ? Rarity.RARE : Rarity.UNCOMMON), type));
    }

    /** As 5 baterias, do tipo 1 (Celula Basica) ao 5 (Nucleo de Fusao Compacto). */
    public static final List<DeferredItem<BatteryItem>> BATERIAS = List.of(
            battery("celula_basica", 1), battery("celula_ions", 2), battery("bateria_litio", 3),
            battery("bateria_alta_densidade", 4), battery("nucleo_fusao", 5));

    public static Item battery(int type) {
        return BATERIAS.get(Math.max(1, Math.min(SandevistanData.BAT_TYPES, type)) - 1).get();
    }

    private static DeferredBlock<EnergyBlock> energyBlock(String name, int kind) {
        return BLOCKS.register(name, () -> new EnergyBlock(BlockBehaviour.Properties.of().strength(3.0f, 6.0f)
                .sound(SoundType.METAL).requiresCorrectToolForDrops(), kind));
    }

    public static final DeferredBlock<EnergyBlock> CARREGADOR = energyBlock("carregador_baterias", EnergyBlock.CHARGER);
    public static final DeferredBlock<EnergyBlock> CARREGADOR_2 = energyBlock("carregador_baterias_2", EnergyBlock.CHARGER_2);
    public static final DeferredBlock<EnergyBlock> CARREGADOR_3 = energyBlock("carregador_baterias_3", EnergyBlock.CHARGER_3);
    public static final DeferredBlock<EnergyBlock> GERADOR_COMBUSTIVEL = energyBlock("gerador_combustivel", EnergyBlock.COMBUSTION);
    public static final DeferredBlock<EnergyBlock> PAINEL_SOLAR = energyBlock("painel_solar", EnergyBlock.SOLAR);
    public static final DeferredBlock<EnergyBlock> TURBINA_EOLICA = energyBlock("turbina_eolica", EnergyBlock.WIND);
    public static final DeferredBlock<EnergyBlock> GERADOR_TERMICO = energyBlock("gerador_termico", EnergyBlock.THERMAL);
    public static final List<DeferredBlock<EnergyBlock>> ENERGY_BLOCKS = List.of(CARREGADOR, CARREGADOR_2, CARREGADOR_3, GERADOR_COMBUSTIVEL, PAINEL_SOLAR,
            TURBINA_EOLICA, GERADOR_TERMICO);
    public static final List<DeferredItem<BlockItem>> ENERGY_ITEMS = List.of(
            blockItem("carregador_baterias", CARREGADOR), blockItem("carregador_baterias_2", CARREGADOR_2),
            blockItem("carregador_baterias_3", CARREGADOR_3), blockItem("gerador_combustivel", GERADOR_COMBUSTIVEL),
            blockItem("painel_solar", PAINEL_SOLAR), blockItem("turbina_eolica", TURBINA_EOLICA),
            blockItem("gerador_termico", GERADOR_TERMICO));

    public static final DeferredBlock<com.sandevistanmod.energy.CableBlock> CABO = BLOCKS.register("cabo_energia",
            () -> new com.sandevistanmod.energy.CableBlock(BlockBehaviour.Properties.of().strength(1.0f, 3.0f)
                    .sound(SoundType.METAL).noOcclusion()));
    public static final DeferredItem<BlockItem> CABO_ITEM = ITEMS.register("cabo_energia",
            () -> new BlockItem(CABO.get(), new Item.Properties()));

    private static DeferredItem<BlockItem> blockItem(String name, DeferredBlock<EnergyBlock> b) {
        return ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
    }

    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<EnergyBlockEntity>> ENERGY_BE =
            BLOCK_ENTITIES.register("energia", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(
                    EnergyBlockEntity::new, CARREGADOR.get(), CARREGADOR_2.get(), CARREGADOR_3.get(), GERADOR_COMBUSTIVEL.get(), PAINEL_SOLAR.get(), TURBINA_EOLICA.get(),
                    GERADOR_TERMICO.get()).build(null));

    public static final DeferredBlock<com.sandevistanmod.energy.StorageBatteryBlock> BATERIA_ARMAZ = BLOCKS.register("bateria_armazenamento",
            () -> new com.sandevistanmod.energy.StorageBatteryBlock(BlockBehaviour.Properties.of().strength(3.0f, 6.0f)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 6)));
    public static final DeferredItem<BlockItem> BATERIA_ARMAZ_ITEM = ITEMS.register("bateria_armazenamento",
            () -> new BlockItem(BATERIA_ARMAZ.get(), new Item.Properties()));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.sandevistanmod.energy.StorageBatteryEntity>> STORAGE_BE =
            BLOCK_ENTITIES.register("bateria_armazenamento", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(
                    com.sandevistanmod.energy.StorageBatteryEntity::new, BATERIA_ARMAZ.get()).build(null));

    // ---- Implantes extras (3 tiers cada; instalados no Ripperdoc) ----
    private static String tierId(String base, int tier) {
        return tier == 1 ? base : base + "_" + tier;
    }

    private static List<DeferredItem<ExtItem>> extTiers(String base, int slot, int eyeType, String tip, Object[][] args) {
        List<DeferredItem<ExtItem>> out = new java.util.ArrayList<>();
        for (int t = 1; t <= SandevistanData.maxExtTier(slot); t++) {
            final int tier = t;
            final Object[] a = args == null ? new Object[0] : args[t - 1];
            final boolean blade = slot == SandevistanData.EXT_MANTIS_R || slot == SandevistanData.EXT_MANTIS_L;
            out.add(ITEMS.register(tierId(base, t), () -> {
                Item.Properties pr = new Item.Properties();
                if (blade) pr.durability(SandevistanData.MANTIS_MAX); else pr.stacksTo(1);
                if (slot == SandevistanData.EXT_SKIN) {
                    pr.rarity(tier >= 5 ? Rarity.EPIC : tier >= 3 ? Rarity.RARE : Rarity.UNCOMMON);
                    if (tier == 6) pr.fireResistant();
                } else {
                    pr.rarity(tier == 4 ? Rarity.EPIC : tier == 3 ? Rarity.RARE : Rarity.UNCOMMON);
                    if (tier == 4) pr.fireResistant();
                }
                return new ExtItem(pr, slot, tier, eyeType, tip, a);
            }));
        }
        return out;
    }

    public static final List<DeferredItem<ExtItem>> BOTAS = extTiers("bota_voadora", SandevistanData.EXT_BOOT_R, 0, "tooltip.ext.boot",
            new Object[][] {{50, 75}, {60, 80}, {70, 85}});
    public static final List<DeferredItem<ExtItem>> JETPACKS = extTiers("jetpack", SandevistanData.EXT_JET, 0, "tooltip.ext.jet", null);
    public static final List<DeferredItem<ExtItem>> IMPLANTE_XP = extTiers("implante_xp", SandevistanData.EXT_XP, 0, "tooltip.ext.xp",
            new Object[][] {{20}, {30}, {40}});
    public static final DeferredItem<Item> MATRIZ_CONTENCAO = plain("matriz_contencao");
    public static final DeferredItem<Item> NUCLEO_ESTELAR = ITEMS.register("nucleo_estelar",
            () -> new Item(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    public static final List<DeferredItem<ExtItem>> SOLARES = extTiers("implante_solar", SandevistanData.EXT_SOLAR, 0, "tooltip.ext.solar",
            new Object[][] {{4}, {7}, {10}});
    public static final List<DeferredItem<ExtItem>> REATORES = extTiers("reator_arc", SandevistanData.EXT_REACTOR, 0, "tooltip.ext.reactor",
            new Object[][] {{20}, {35}, {55}, {90}});
    public static final List<DeferredItem<ExtItem>> MANTIS = extTiers("lamina_mantis", SandevistanData.EXT_MANTIS_R, 0, "tooltip.ext.mantis",
            new Object[][] {{4}, {5}, {5.5}, {6}});
    public static final List<DeferredItem<ExtItem>> CANHOES = extTiers("canhao_de_braco", SandevistanData.EXT_CANNON_R, 0, "tooltip.ext.cannon",
            new Object[][] {{1}, {2}, {3}});
    public static final List<DeferredItem<ExtItem>> INJETORES = extTiers("injetor_automatico", SandevistanData.EXT_INJECTOR, 0, "tooltip.ext.injector",
            new Object[][] {{70, 40}, {60, 35}, {50, 30}});
    public static final List<DeferredItem<ExtItem>> SCANNER = extTiers("scanner_minerios", SandevistanData.EXT_XRAY, 0, "tooltip.ext.xray",
            new Object[][] {{8, 35}, {12, 30}, {16, 25}});
    public static final List<DeferredItem<ExtItem>> RESPIRACAO = extTiers("respiracao_aquatica", SandevistanData.EXT_BREATH, 0, "tooltip.ext.breath",
            new Object[][] {{com.sandevistanmod.data.Tx.t("breath.x2")}, {com.sandevistanmod.data.Tx.t("breath.x5")}, {com.sandevistanmod.data.Tx.t("breath.inf")}});
    /** Pulmao Reforcado: ocupa o mesmo encaixe da Respiracao Aquatica (o jogador escolhe um dos dois). */
    public static final List<DeferredItem<ExtItem>> PULMAO = extTiers("pulmao_reforcado", SandevistanData.EXT_BREATH, 1, "tooltip.ext.lung",
            new Object[][] {{5, 10}, {10, 20}, {15, 30}});
    public static final List<DeferredItem<ExtItem>> ADRENALINA = extTiers("adrenalina", SandevistanData.EXT_ADREN, 0, "tooltip.ext.adren", null);
    public static final List<DeferredItem<ExtItem>> BOMBA_SANGUE = extTiers("bomba_de_sangue", SandevistanData.EXT_BLOOD, 0, "tooltip.ext.blood", null);
    public static final List<DeferredItem<ExtItem>> MICRORROTORES = extTiers("microrrotores", SandevistanData.EXT_MICRO, 0, "tooltip.ext.micro", null);
    public static final List<DeferredItem<ExtItem>> PELES = extTiers("implante_pele", SandevistanData.EXT_SKIN, 0, "tooltip.ext.skin",
            new Object[][] {{10, 5}, {15, 6}, {20, 8}, {25, 10}, {30, 11}, {35, 12}});
    public static final List<DeferredItem<ExtItem>> REGULADOR = extTiers("regulador_dosagem", SandevistanData.EXT_DOSE, 0, "tooltip.ext.dose", null);
    public static final List<DeferredItem<ExtItem>> DECK = extTiers("deck_quickhack", SandevistanData.EXT_DECK, 0, "tooltip.ext.deck",
            new Object[][] {{2}, {3}, {4}});
    public static final List<DeferredItem<ExtItem>> TENDOES = extTiers("implante_tendoes_jenkins", SandevistanData.EXT_TENDON, 0, "tooltip.ext.tendon",
            new Object[][] {{5}, {7}, {9}});
    public static final List<DeferredItem<ExtItem>> RAM_UPGRADE = extTiers("implante_ram", SandevistanData.EXT_RAMUP, 0, "tooltip.ext.ramup", null);
    public static final List<DeferredItem<ExtItem>> RAM_REALOC = extTiers("realocador_ram", SandevistanData.EXT_REALLOC, 0, "tooltip.ext.ramrealloc", null);
    public static final List<DeferredItem<com.sandevistanmod.logic.QuickhackItem>> QUICKHACKS = quickhacks();

    private static List<DeferredItem<com.sandevistanmod.logic.QuickhackItem>> quickhacks() {
        List<DeferredItem<com.sandevistanmod.logic.QuickhackItem>> out = new java.util.ArrayList<>();
        for (int h = 0; h < com.sandevistanmod.logic.Quickhack.COUNT; h++) {
            final int hack = h;
            Rarity rar = h >= 4 ? Rarity.RARE : Rarity.UNCOMMON;
            out.add(ITEMS.register("quickhack_" + com.sandevistanmod.logic.Quickhack.KEYS[h],
                    () -> new com.sandevistanmod.logic.QuickhackItem(new Item.Properties().stacksTo(16).rarity(rar), hack)));
        }
        return out;
    }

    public static final List<DeferredItem<ExtItem>> INDUCAO = extTiers("implante_inducao", SandevistanData.EXT_INDUCT, 0, "tooltip.ext.induct",
            new Object[][] {{30}, {60}, {100}});
    /** Pares de olhos: indice 0 Zoom, 1 Tatico, 2 Laser, 3 Visao Noturna/Termica. */
    public static final List<List<DeferredItem<ExtItem>>> OLHOS = List.of(
            extTiers("olho_zoom", SandevistanData.EXT_EYE, 1, "tooltip.ext.eye1", new Object[][] {{4}, {6}, {8}}),
            extTiers("olho_tatico", SandevistanData.EXT_EYE, 2, "tooltip.ext.eye2", new Object[][] {{24}, {32}, {48}}),
            extTiers("olho_laser", SandevistanData.EXT_EYE, 3, "tooltip.ext.eye3", new Object[][] {{6, 1.5}, {8, 1.2}, {10, 0.9}}),
            extTiers("olho_visao", SandevistanData.EXT_EYE, 4, "tooltip.ext.eye4", new Object[][] {{16}, {24}, {32}}));

    /** Item do implante extra deste encaixe, tier (1 a 3) e, para os olhos, tipo (1 a 4). */
    public static Item extItem(int slot, int tier, int eyeType) {
        int i = Math.max(1, Math.min(slot == SandevistanData.EXT_SKIN ? 6 : 4, tier)) - 1;
        switch (slot) {
            case SandevistanData.EXT_BOOT_R, SandevistanData.EXT_BOOT_L:
                return BOTAS.get(Math.min(i, BOTAS.size() - 1)).get();
            case SandevistanData.EXT_JET:
                return JETPACKS.get(Math.min(i, JETPACKS.size() - 1)).get();
            case SandevistanData.EXT_XP:
                return IMPLANTE_XP.get(Math.min(i, IMPLANTE_XP.size() - 1)).get();
            case SandevistanData.EXT_XRAY:
                return SCANNER.get(Math.min(i, SCANNER.size() - 1)).get();
            case SandevistanData.EXT_SOLAR:
                return SOLARES.get(Math.min(i, SOLARES.size() - 1)).get();
            case SandevistanData.EXT_REACTOR:
                return REATORES.get(Math.min(i, REATORES.size() - 1)).get();
            case SandevistanData.EXT_MANTIS_R, SandevistanData.EXT_MANTIS_L:
                return MANTIS.get(Math.min(i, MANTIS.size() - 1)).get();
            case SandevistanData.EXT_CANNON_R, SandevistanData.EXT_CANNON_L:
                return CANHOES.get(Math.min(i, CANHOES.size() - 1)).get();
            case SandevistanData.EXT_INJECTOR:
                return INJETORES.get(Math.min(i, INJETORES.size() - 1)).get();
            case SandevistanData.EXT_BREATH:
                if (eyeType == 1) return PULMAO.get(Math.min(i, PULMAO.size() - 1)).get();
                return RESPIRACAO.get(Math.min(i, RESPIRACAO.size() - 1)).get();
            case SandevistanData.EXT_ADREN:
                return ADRENALINA.get(0).get();
            case SandevistanData.EXT_BLOOD:
                return BOMBA_SANGUE.get(0).get();
            case SandevistanData.EXT_MICRO:
                return MICRORROTORES.get(0).get();
            case SandevistanData.EXT_DOSE:
                return REGULADOR.get(0).get();
            case SandevistanData.EXT_DECK:
                return DECK.get(Math.min(i, DECK.size() - 1)).get();
            case SandevistanData.EXT_RAMUP:
                return RAM_UPGRADE.get(0).get();
            case SandevistanData.EXT_REALLOC:
                return RAM_REALOC.get(0).get();
            case SandevistanData.EXT_TENDON:
                return TENDOES.get(Math.min(i, TENDOES.size() - 1)).get();
            case SandevistanData.EXT_INDUCT:
                return INDUCAO.get(Math.min(i, INDUCAO.size() - 1)).get();
            case SandevistanData.EXT_SKIN:
                return PELES.get(Math.min(i, PELES.size() - 1)).get();
            default:
                return OLHOS.get(Math.max(1, Math.min(4, eyeType)) - 1).get(Math.min(i, eyeType == 4 ? 0 : 2)).get();
        }
    }

    // ---- Robos ----
    public static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, SandevistanMod.MODID);

    private static <T extends net.minecraft.world.entity.Entity> Supplier<net.minecraft.world.entity.EntityType<T>> entity(
            String name, net.minecraft.world.entity.EntityType.EntityFactory<T> factory,
            net.minecraft.world.entity.MobCategory cat, float w, float h, int range) {
        return ENTITIES.register(name, () -> net.minecraft.world.entity.EntityType.Builder.of(factory, cat).sized(w, h)
                .clientTrackingRange(range).build(name));
    }

    public static final Supplier<net.minecraft.world.entity.EntityType<com.sandevistanmod.logic.TntRocket>> TNT_ROCKET = ENTITIES.register("foguete_tnt",
            () -> net.minecraft.world.entity.EntityType.Builder.<com.sandevistanmod.logic.TntRocket>of(com.sandevistanmod.logic.TntRocket::new,
                    net.minecraft.world.entity.MobCategory.MISC).sized(0.4f, 0.4f).clientTrackingRange(8).updateInterval(2).build("foguete_tnt"));

    public static final Supplier<net.minecraft.world.entity.EntityType<RoboZombie>> ROBO_ZUMBI =
            entity("robo_zumbi", RoboZombie::new, net.minecraft.world.entity.MobCategory.MONSTER, 0.6f, 1.95f, 8);
    public static final Supplier<net.minecraft.world.entity.EntityType<RoboCreeper>> ROBO_CREEPER =
            entity("robo_creeper", RoboCreeper::new, net.minecraft.world.entity.MobCategory.MONSTER, 0.6f, 1.7f, 8);
    public static final Supplier<net.minecraft.world.entity.EntityType<RoboSkeleton>> ROBO_ESQUELETO =
            entity("robo_esqueleto", RoboSkeleton::new, net.minecraft.world.entity.MobCategory.MONSTER, 0.6f, 1.99f, 8);
    public static final Supplier<net.minecraft.world.entity.EntityType<RoboDog>> ROBO_CAO =
            entity("robo_cao", RoboDog::new, net.minecraft.world.entity.MobCategory.MONSTER, 0.6f, 0.8f, 8);
    public static final Supplier<net.minecraft.world.entity.EntityType<RoboSecurity>> ROBO_SEGURANCA =
            entity("robo_seguranca", RoboSecurity::new, net.minecraft.world.entity.MobCategory.MONSTER, 0.9f, 2.4f, 8);
    public static final Supplier<net.minecraft.world.entity.EntityType<RoboDrone>> ROBO_DRONE =
            entity("robo_drone", RoboDrone::new, net.minecraft.world.entity.MobCategory.MONSTER, 0.7f, 0.6f, 8);
    public static final Supplier<net.minecraft.world.entity.EntityType<ElectricBolt>> ELECTRIC_BOLT =
            entity("electric_bolt", ElectricBolt::new, net.minecraft.world.entity.MobCategory.MISC, 0.25f, 0.25f, 4);

    private static DeferredItem<Item> egg(String name, Supplier<? extends net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> type,
            int a, int b) {
        return ITEMS.register(name + "_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(type, a, b, new Item.Properties()));
    }

    public static final List<DeferredItem<Item>> ROBOT_EGGS = List.of(
            egg("robo_zumbi", ROBO_ZUMBI, 0x5C6B70, 0xE03030), egg("robo_creeper", ROBO_CREEPER, 0x4A5A52, 0x30E0E0),
            egg("robo_esqueleto", ROBO_ESQUELETO, 0xB8BEC6, 0x30A0FF), egg("robo_cao", ROBO_CAO, 0x6A7078, 0xFFB020),
            egg("robo_seguranca", ROBO_SEGURANCA, 0x2A3038, 0xFF4040), egg("robo_drone", ROBO_DRONE, 0x8890A0, 0x40FFB0));

    public static final DeferredItem<Item> CHIP = ITEMS.registerSimpleItem("chip", new Item.Properties());
    public static final DeferredItem<Item> NEURALINK = ITEMS.registerSimpleItem("neuralink", new Item.Properties());
    public static final DeferredItem<Item> ESPINHA = ITEMS.registerSimpleItem("espinha", new Item.Properties());
    public static final DeferredItem<Item> ACELERADOR = ITEMS.registerSimpleItem("acelerador", new Item.Properties());

    /** Pecas coloridas de cada modelo (Falcon, Dynalar, Zetatech, QianT): Neuralink, Espinha e Acelerador. */
    public static final List<String> VARIANT_IDS = List.of("falcon", "dynalar", "zetatech", "qiant");
    public static final List<DeferredItem<Item>> VARIANT_NEURALINK = variantParts("neuralink");
    public static final List<DeferredItem<Item>> VARIANT_ESPINHA = variantParts("espinha");
    public static final List<DeferredItem<Item>> VARIANT_ACELERADOR = variantParts("acelerador");

    private static List<DeferredItem<Item>> variantParts(String part) {
        java.util.ArrayList<DeferredItem<Item>> out = new java.util.ArrayList<>();
        for (String v : VARIANT_IDS) out.add(ITEMS.registerSimpleItem(part + "_" + v, new Item.Properties()));
        return List.copyOf(out);
    }

    private static DeferredItem<ImplantItem> implant(String name, int slot, int tier, String... tips) {
        return ITEMS.register(name, () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(
                tier == 3 ? Rarity.EPIC : Rarity.RARE), slot, tier, tips));
    }

    public static final DeferredItem<ImplantItem> BRACO_FERRO = implant("braco_ferro", SandevistanData.SLOT_ARM_R, 1,
            "tooltip.arm.1", "tooltip.arm.2", "tooltip.arm.3");
    public static final DeferredItem<ImplantItem> LINK_NEURAL = implant("link_neural", SandevistanData.SLOT_NEURAL, 1,
            "tooltip.neural.1", "tooltip.neural.2");
    public static final DeferredItem<ImplantItem> ESTRUTURA_OSSEA = implant("estrutura_ossea", SandevistanData.SLOT_BONE, 1,
            "tooltip.bone.1", "tooltip.bone.2");
    public static final DeferredItem<ImplantItem> CORACAO_FERRO = implant("coracao_ferro", SandevistanData.SLOT_HEART, 1,
            "tooltip.heart.1", "tooltip.heart.2");
    public static final DeferredItem<ImplantItem> PERNAS = implant("pernas_ciberneticas", SandevistanData.SLOT_LEG_R, 1,
            "tooltip.leg.1", "tooltip.leg.2", "tooltip.leg.3");
    public static final DeferredItem<ImplantItem> SISTEMA_NERVOSO = implant("sistema_nervoso", SandevistanData.SLOT_NERVE, 1,
            "tooltip.nerve.1", "tooltip.nerve.2");

    /** Tiers II e III de cada implante (indice 0 = tier II, 1 = tier III). */
    public static final List<DeferredItem<ImplantItem>> BRACO_FERRO_T = List.of(
            implant("braco_ferro_2", SandevistanData.SLOT_ARM_R, 2, "tooltip.arm.1", "tooltip.arm.2", "tooltip.arm.3"),
            implant("braco_ferro_3", SandevistanData.SLOT_ARM_R, 3, "tooltip.arm.1", "tooltip.arm.2", "tooltip.arm.3"));
    public static final List<DeferredItem<ImplantItem>> ESTRUTURA_OSSEA_T = List.of(
            implant("estrutura_ossea_2", SandevistanData.SLOT_BONE, 2, "tooltip.bone.1", "tooltip.bone.2"),
            implant("estrutura_ossea_3", SandevistanData.SLOT_BONE, 3, "tooltip.bone.1", "tooltip.bone.2"));
    public static final List<DeferredItem<ImplantItem>> CORACAO_FERRO_T = List.of(
            implant("coracao_ferro_2", SandevistanData.SLOT_HEART, 2, "tooltip.heart.1", "tooltip.heart.2"),
            implant("coracao_ferro_3", SandevistanData.SLOT_HEART, 3, "tooltip.heart.1", "tooltip.heart.2"));
    public static final List<DeferredItem<ImplantItem>> PERNAS_T = List.of(
            implant("pernas_ciberneticas_2", SandevistanData.SLOT_LEG_R, 2, "tooltip.leg.1", "tooltip.leg.2", "tooltip.leg.3"),
            implant("pernas_ciberneticas_3", SandevistanData.SLOT_LEG_R, 3, "tooltip.leg.1", "tooltip.leg.2", "tooltip.leg.3"));
    public static final List<DeferredItem<ImplantItem>> SISTEMA_NERVOSO_T = List.of(
            implant("sistema_nervoso_2", SandevistanData.SLOT_NERVE, 2, "tooltip.nerve.1", "tooltip.nerve.2"),
            implant("sistema_nervoso_3", SandevistanData.SLOT_NERVE, 3, "tooltip.nerve.1", "tooltip.nerve.2"));

    public static final DeferredItem<Item> CHIPWARE = ITEMS.registerSimpleItem("chipware", new Item.Properties());

    private static DeferredItem<ChipItem> chip(String name, int type, int tier, String effectKey) {
        return ITEMS.register(name, () -> new ChipItem(new Item.Properties().durability(SandevistanData.chipMax(type, tier))
                .rarity(tier == 3 ? Rarity.RARE : Rarity.UNCOMMON), type, tier, effectKey));
    }

    /** Chips tier I na ordem dos tipos 1 a 4: Artes Marciais, Supressao de Dor, Mineracao, Andarilho. */
    public static final List<DeferredItem<ChipItem>> CHIPS = List.of(
            chip("chip_artes_marciais", SandevistanData.CHIP_MARTIAL, 1, "tooltip.chip.martial"),
            chip("chip_supressao_dor", SandevistanData.CHIP_PAIN, 1, "tooltip.chip.pain"),
            chip("chip_mineracao", SandevistanData.CHIP_MINING, 1, "tooltip.chip.mining"),
            chip("chip_andarilho", SandevistanData.CHIP_WALKER, 1, "tooltip.chip.walker"),
            chip("chip_ram", SandevistanData.CHIP_RAM, 1, "tooltip.chip.ram"));
    public static final List<DeferredItem<ChipItem>> CHIPS_RAM_T = List.of(
            chip("chip_ram_2", SandevistanData.CHIP_RAM, 2, "tooltip.chip.ram"),
            chip("chip_ram_3", SandevistanData.CHIP_RAM, 3, "tooltip.chip.ram"));

    /** Tiers II e III dos chips que tem tiers: Artes Marciais, Supressao de Dor e Andarilho. */
    public static final List<DeferredItem<ChipItem>> CHIPS_MARTIAL_T = List.of(
            chip("chip_artes_marciais_2", SandevistanData.CHIP_MARTIAL, 2, "tooltip.chip.martial"),
            chip("chip_artes_marciais_3", SandevistanData.CHIP_MARTIAL, 3, "tooltip.chip.martial"));
    public static final List<DeferredItem<ChipItem>> CHIPS_PAIN_T = List.of(
            chip("chip_supressao_dor_2", SandevistanData.CHIP_PAIN, 2, "tooltip.chip.pain"),
            chip("chip_supressao_dor_3", SandevistanData.CHIP_PAIN, 3, "tooltip.chip.pain"));
    public static final List<DeferredItem<ChipItem>> CHIPS_WALKER_T = List.of(
            chip("chip_andarilho_2", SandevistanData.CHIP_WALKER, 2, "tooltip.chip.walker"),
            chip("chip_andarilho_3", SandevistanData.CHIP_WALKER, 3, "tooltip.chip.walker"));

    /** Item do chip deste tipo (1 a 4) e tier (1 a 3). */
    public static Item chipItem(int type, int tier) {
        int t = SandevistanData.chipHasTiers(type) ? SandevistanData.clampTier(tier) : 1;
        if (t == 1) return CHIPS.get(type - 1).get();
        List<DeferredItem<ChipItem>> l = type == SandevistanData.CHIP_MARTIAL ? CHIPS_MARTIAL_T
                : type == SandevistanData.CHIP_PAIN ? CHIPS_PAIN_T
                : type == SandevistanData.CHIP_RAM ? CHIPS_RAM_T : CHIPS_WALKER_T;
        return l.get(t - 2).get();
    }

    /** Item do implante dos encaixes com tiers (tier 1 a 3); null se o encaixe nao tem esse item. */
    public static Item tierImplant(int slot, int tier) {
        int t = SandevistanData.clampTier(tier);
        switch (slot) {
            case SandevistanData.SLOT_ARM_R, SandevistanData.SLOT_ARM_L:
                return t == 1 ? BRACO_FERRO.get() : BRACO_FERRO_T.get(t - 2).get();
            case SandevistanData.SLOT_BONE:
                return t == 1 ? ESTRUTURA_OSSEA.get() : ESTRUTURA_OSSEA_T.get(t - 2).get();
            case SandevistanData.SLOT_NERVE:
                return t == 1 ? SISTEMA_NERVOSO.get() : SISTEMA_NERVOSO_T.get(t - 2).get();
            case SandevistanData.SLOT_HEART:
                return t == 1 ? CORACAO_FERRO.get() : CORACAO_FERRO_T.get(t - 2).get();
            case SandevistanData.SLOT_LEG_R, SandevistanData.SLOT_LEG_L:
                return t == 1 ? PERNAS.get() : PERNAS_T.get(t - 2).get();
            default:
                return null;
        }
    }

    /** Tudo que o mod coloca no criativo, na ordem de sempre; cada aba filtra pela sua categoria. */
    private static void fillAll(CreativeModeTab.Output out) {
                        out.accept(CHIP.get());
                        out.accept(FIBRA.get());
                        out.accept(VENTOINHA.get());
                        for (DeferredItem<Item> it : NOVOS) out.accept(it.get());
                        out.accept(BATERIA.get());
                        out.accept(CLINICA_ITEM.get());
                        out.accept(ESTATUA_ANTIRAID_ITEM.get());
                        out.accept(MINERIO_LITIO_ITEM.get());
                        out.accept(MINERIO_TITANIO_ITEM.get());
                        out.accept(MINERIO_CHUMBO_ITEM.get());
                        out.accept(MINERIO_BAUXITA_ITEM.get());
                        out.accept(BANCADA_MONTAGEM_ITEM.get());
                        out.accept(BANCADA_MEDICINAL_ITEM.get());
                        out.accept(RECICLADOR_ITEM.get());
                        out.accept(MESA_UPGRADES_ITEM.get());
                        out.accept(MULTITOOL.get());
                        for (List<DeferredItem<Item>> mods : MODULOS) for (DeferredItem<Item> it : mods) out.accept(it.get());
                        out.accept(MOD_ENCANTO.get());
                        for (DeferredItem<Item> it : FERRAMENTAS_ACO) out.accept(it.get());
                        for (DeferredItem<Item> it : FERRAMENTAS_TITANIO) out.accept(it.get());
                        for (DeferredItem<Item> it : FERRAMENTAS_CIBER) out.accept(it.get());
                        for (DeferredItem<BlockItem> it : ENERGY_ITEMS) out.accept(it.get());
                        out.accept(CABO_ITEM.get());
                        out.accept(BATERIA_ARMAZ_ITEM.get());
                        for (DeferredItem<ExtItem> it : BOTAS) out.accept(it.get());
                        for (DeferredItem<ExtItem> it : JETPACKS) out.accept(it.get());
                        for (DeferredItem<ExtItem> it : IMPLANTE_XP) out.accept(it.get());
                        for (DeferredItem<ExtItem> it : SCANNER) out.accept(it.get());
                        for (DeferredItem<ExtItem> it : SOLARES) out.accept(it.get());
                        for (DeferredItem<ExtItem> it : REATORES) out.accept(it.get());
                        for (DeferredItem<ExtItem> it : MANTIS) out.accept(it.get());
                        for (DeferredItem<ExtItem> it : CANHOES) out.accept(it.get());
                        out.accept(INJETORES.get(0).get());
                        for (DeferredItem<ExtItem> it : PELES) out.accept(it.get());
                        for (java.util.List<DeferredItem<ExtItem>> lst : java.util.List.of(RESPIRACAO, PULMAO, ADRENALINA, BOMBA_SANGUE, MICRORROTORES, REGULADOR, INDUCAO, DECK, TENDOES, RAM_UPGRADE, RAM_REALOC)) for (DeferredItem<ExtItem> it : lst) out.accept(it.get());
                        out.accept(BOBINA_SUPER.get());
                        out.accept(MATRIZ_CONTENCAO.get());
                        out.accept(NUCLEO_ESTELAR.get());
                        for (int ei = 0; ei < OLHOS.size(); ei++) for (int et = 0; et < (ei == 3 ? 1 : OLHOS.get(ei).size()); et++) out.accept(OLHOS.get(ei).get(et).get());
                        for (DeferredItem<Item> it : ROBOT_EGGS) out.accept(it.get());
                        for (DeferredItem<BatteryItem> it : BATERIAS) out.accept(BatteryItem.empty(it.get()));
                        for (DeferredItem<Item> it : List.of(SUCATA, LINGOTE_ACO, CARBONO, COMP_COMUM, COMP_MELHORADO, COMP_ALTA, ENGRENAGENS, FIOS,
                                NUCLEO_COMP, MODULO_RAM, SOLDA, PLACA, CAPACITOR, MUSCULO, RESINA, LIGA, FLUIDO)) out.accept(it.get());
                        for (DeferredItem<Item> it : PIGMENTOS) out.accept(it.get());
                        out.accept(PIGMENTO_APOGEE.get());
                        out.accept(NEURALINK.get());
                        out.accept(ESPINHA.get());
                        out.accept(ACELERADOR.get());
                        for (DeferredItem<Item> it : VARIANT_NEURALINK) out.accept(it.get());
                        for (DeferredItem<Item> it : VARIANT_ESPINHA) out.accept(it.get());
                        for (DeferredItem<Item> it : VARIANT_ACELERADOR) out.accept(it.get());
                        out.accept(SINAL_ALERTA.get());
                        for (List<DeferredItem<SandevistanItem>> lst : SANDEVISTAN_TIERS) for (DeferredItem<SandevistanItem> it : lst) out.accept(it.get());
                        for (DeferredItem<SandevistanItem> it : SANDEVISTANS) out.accept(it.get());
                        out.accept(ESTRUTURA_OSSEA.get());
                        out.accept(SISTEMA_NERVOSO.get());
                        out.accept(CORACAO_FERRO.get());
                        out.accept(PERNAS.get());
                        out.accept(BRACO_FERRO.get());
                        out.accept(LINK_NEURAL.get());
                        out.accept(CHIPWARE.get());
                        for (DeferredItem<ChipItem> c : CHIPS) out.accept(c.get());
                        for (DeferredItem<ImplantItem> it : BRACO_FERRO_T) out.accept(it.get());
                        for (DeferredItem<ImplantItem> it : PERNAS_T) out.accept(it.get());
                        for (DeferredItem<ImplantItem> it : ESTRUTURA_OSSEA_T) out.accept(it.get());
                        for (DeferredItem<ImplantItem> it : SISTEMA_NERVOSO_T) out.accept(it.get());
                        for (DeferredItem<ImplantItem> it : CORACAO_FERRO_T) out.accept(it.get());
                        for (DeferredItem<ChipItem> c : CHIPS_MARTIAL_T) out.accept(c.get());
                        for (DeferredItem<ChipItem> c : CHIPS_PAIN_T) out.accept(c.get());
                        for (DeferredItem<ChipItem> c : CHIPS_WALKER_T) out.accept(c.get());
                        for (DeferredItem<ChipItem> c : CHIPS_RAM_T) out.accept(c.get());
                        for (DeferredItem<com.sandevistanmod.logic.QuickhackItem> q : QUICKHACKS) out.accept(q.get());
                        out.accept(SERINGA.get());
                        out.accept(ESTABILIZADOR.get());
                        out.accept(ESTABILIZADOR_2.get());
                        out.accept(ESTABILIZADOR_3.get());
                        out.accept(IMUNOSSUPRESSOR.get());
                        out.accept(IMUNOSSUPRESSOR_2.get());
                        out.accept(IMUNOSSUPRESSOR_3.get());
                        out.accept(PILULA.get());
                        out.accept(PILULA_2.get());
                        out.accept(PILULA_3.get());
    }

    /** 0 implantes, 1 recursos, 2 usaveis, 3 ferramentas e blocos. */
    private static int category(Item it) {
        if (it instanceof net.minecraft.world.item.BlockItem) {
            return it == MINERIO_LITIO_ITEM.get() || it == MINERIO_TITANIO_ITEM.get() || it == MINERIO_CHUMBO_ITEM.get()
                    || it == MINERIO_BAUXITA_ITEM.get() ? 1 : 3;
        }
        if (it instanceof SandevistanItem || it instanceof ExtItem || it instanceof ImplantItem || it instanceof ChipItem
                || it instanceof com.sandevistanmod.logic.QuickhackItem || it == LINK_NEURAL.get()) return 0;
        java.util.Set<Item> use = new java.util.HashSet<>(java.util.List.of(SERINGA.get(), ESTABILIZADOR.get(), ESTABILIZADOR_2.get(),
                ESTABILIZADOR_3.get(), IMUNOSSUPRESSOR.get(), IMUNOSSUPRESSOR_2.get(), IMUNOSSUPRESSOR_3.get(), PILULA.get(),
                PILULA_2.get(), PILULA_3.get(), SINAL_ALERTA.get()));
        for (DeferredItem<Item> e : ROBOT_EGGS) use.add(e.get());
        if (use.contains(it)) return 2;
        java.util.Set<Item> tool = new java.util.HashSet<>();
        tool.add(MULTITOOL.get());
        tool.add(MOD_ENCANTO.get());
        for (List<DeferredItem<Item>> mods : MODULOS) for (DeferredItem<Item> m : mods) tool.add(m.get());
        for (DeferredItem<Item> m : FERRAMENTAS_ACO) tool.add(m.get());
        for (DeferredItem<Item> m : FERRAMENTAS_TITANIO) tool.add(m.get());
        for (DeferredItem<Item> m : FERRAMENTAS_CIBER) tool.add(m.get());
        for (DeferredItem<BatteryItem> m : BATERIAS) tool.add(m.get());
        tool.add(CABO_ITEM.get());
        tool.add(BATERIA_ARMAZ_ITEM.get());
        return tool.contains(it) ? 3 : 1;
    }

    private static CreativeModeTab tab(String key, int cat, Supplier<ItemStack> icon) {
        return CreativeModeTab.builder()
                .title(Component.translatable(key))
                .icon(icon)
                .displayItems((params, out) -> fillAll(new CreativeModeTab.Output() {
                    @Override
                    public void accept(ItemStack stack, CreativeModeTab.TabVisibility vis) {
                        if (category(stack.getItem()) == cat) out.accept(stack, vis);
                    }
                }))
                .build();
    }

    public static final Supplier<CreativeModeTab> TAB = TABS.register("main",
            () -> tab("itemGroup.sandevistan", 0, () -> new ItemStack(SANDEVISTAN_ITEM.get())));
    public static final Supplier<CreativeModeTab> TAB_RESOURCES = TABS.register("resources",
            () -> tab("itemGroup.sandevistan.resources", 1, () -> new ItemStack(SUCATA.get())));
    public static final Supplier<CreativeModeTab> TAB_USABLES = TABS.register("usables",
            () -> tab("itemGroup.sandevistan.usables", 2, () -> new ItemStack(IMUNOSSUPRESSOR.get())));
    public static final Supplier<CreativeModeTab> TAB_TOOLS = TABS.register("tools",
            () -> tab("itemGroup.sandevistan.tools", 3, () -> new ItemStack(MULTITOOL.get())));

}
