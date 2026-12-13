package com.sandevistanmod.registry;

import com.sandevistanmod.SandevistanMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.NotNull;

/**
 * Fluidos do mod como fluidos de verdade: Refrigerante (ciano forte), Imunossupressor (verde) e Estabilizador Neural (roxo): circula nos canos e tanques do Create (e de qualquer mod de fluidos).
 * O frasco de Fluido Refrigerante esvazia nele (Item Drain do Create) e, com um frasco de vidro, o Spout do Create enche de volta.
 */
public final class ModFluids {
    private ModFluids() {}

    public static final int BOTTLE = 250;
    public static final int COLOR = 0xFF00E5FF;
    /** Imunossupressor: verde. Estabilizador Neural (Mente Boa): roxo. */
    public static final int COLOR_IMUNO = 0xFF22DD44;
    public static final int COLOR_STAB = 0xFFAA33FF;

    public static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, SandevistanMod.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, SandevistanMod.MODID);

    /** Um fluido do mod (tipo + fonte + fluindo) e a cor dele. */
    public static final class Fl {
        public final int color;
        public DeferredHolder<FluidType, FluidType> type;
        public DeferredHolder<Fluid, BaseFlowingFluid.Source> source;
        public DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing;

        Fl(int color) {
            this.color = color;
        }

        BaseFlowingFluid.Properties props() {
            return new BaseFlowingFluid.Properties(type, source, flowing);
        }
    }

    private static Fl make(String name, int color) {
        Fl f = new Fl(color);
        f.type = TYPES.register(name, () -> new FluidType(FluidType.Properties.create().density(1000).viscosity(1000).temperature(270)
                .canSwim(false).canDrown(false).supportsBoating(false)));
        f.source = FLUIDS.register(name, () -> new BaseFlowingFluid.Source(f.props()));
        f.flowing = FLUIDS.register(name + "_flowing", () -> new BaseFlowingFluid.Flowing(f.props()));
        return f;
    }

    public static final Fl REFRIG = make("refrigerante", COLOR);
    public static final Fl IMUNO_1 = make("imunossupressor", COLOR_IMUNO);
    public static final Fl IMUNO_2 = make("imunossupressor_2", COLOR_IMUNO);
    public static final Fl IMUNO_3 = make("imunossupressor_3", COLOR_IMUNO);
    public static final Fl STAB_1 = make("estabilizador_neural", COLOR_STAB);
    public static final Fl STAB_2 = make("estabilizador_neural_2", COLOR_STAB);
    public static final Fl STAB_3 = make("estabilizador_neural_3", COLOR_STAB);

    // atalhos do refrigerante (usados antes de existirem os outros fluidos)
    public static final DeferredHolder<FluidType, FluidType> TYPE = REFRIG.type;
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SOURCE = REFRIG.source;
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING = REFRIG.flowing;

    private static final Fl[] ALL = {REFRIG, IMUNO_1, IMUNO_2, IMUNO_3, STAB_1, STAB_2, STAB_3};

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
    }

    /**
     * O item cheio (250 mB): esvaziar vira o recipiente vazio (frasco de vidro ou seringa vazia).
     * Encher e feito pelas receitas do Spout (create:filling).
     */
    private static final class Bottle implements IFluidHandlerItem {
        private ItemStack container;
        private final Fl fl;
        private final Item empty;

        Bottle(ItemStack container, Fl fl, Item empty) {
            this.container = container;
            this.fl = fl;
            this.empty = empty;
        }

        @NotNull
        @Override
        public ItemStack getContainer() {
            return container;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @NotNull
        @Override
        public FluidStack getFluidInTank(int tank) {
            return container.getCount() == 1 ? new FluidStack(fl.source.get(), BOTTLE) : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return BOTTLE;
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return false;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        @NotNull
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || resource.getFluid() != fl.source.get() || resource.getAmount() < BOTTLE) return FluidStack.EMPTY;
            return drain(BOTTLE, action);
        }

        @NotNull
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (container.getCount() != 1 || maxDrain < BOTTLE) return FluidStack.EMPTY;
            if (action.execute()) container = new ItemStack(empty);
            return new FluidStack(fl.source.get(), BOTTLE);
        }
    }

    @EventBusSubscriber(modid = SandevistanMod.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Events {
        private Events() {}

        @SubscribeEvent
        public static void caps(RegisterCapabilitiesEvent event) {
            reg(event, ModRegistries.FLUIDO.get(), REFRIG, Items.GLASS_BOTTLE);
            Item seringa = ModRegistries.SERINGA.get();
            reg(event, ModRegistries.IMUNOSSUPRESSOR.get(), IMUNO_1, seringa);
            reg(event, ModRegistries.IMUNOSSUPRESSOR_2.get(), IMUNO_2, seringa);
            reg(event, ModRegistries.IMUNOSSUPRESSOR_3.get(), IMUNO_3, seringa);
            reg(event, ModRegistries.ESTABILIZADOR.get(), STAB_1, seringa);
            reg(event, ModRegistries.ESTABILIZADOR_2.get(), STAB_2, seringa);
            reg(event, ModRegistries.ESTABILIZADOR_3.get(), STAB_3, seringa);
        }

        private static void reg(RegisterCapabilitiesEvent event, Item item, Fl fl, Item empty) {
            event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new Bottle(stack, fl, empty), item);
        }
    }

    @EventBusSubscriber(modid = SandevistanMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ClientEvents {
        private ClientEvents() {}

        @SubscribeEvent
        public static void ext(RegisterClientExtensionsEvent event) {
            for (Fl fl : ALL) {
                final int color = fl.color;
                event.registerFluidType(new IClientFluidTypeExtensions() {
                    @Override
                    public ResourceLocation getStillTexture() {
                        return ResourceLocation.withDefaultNamespace("block/water_still");
                    }

                    @Override
                    public ResourceLocation getFlowingTexture() {
                        return ResourceLocation.withDefaultNamespace("block/water_flow");
                    }

                    @Override
                    public int getTintColor() {
                        return color;
                    }
                }, fl.type.get());
            }
        }
    }
}
