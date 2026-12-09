package com.sandevistanmod.registry;

import com.sandevistanmod.SandevistanMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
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
 * Fluido Refrigerante como fluido de verdade (azul forte): circula nos canos e tanques do Create (e de qualquer mod de fluidos).
 * O frasco de Fluido Refrigerante esvazia nele (Item Drain do Create) e, com um frasco de vidro, o Spout do Create enche de volta.
 */
public final class ModFluids {
    private ModFluids() {}

    public static final int BOTTLE = 250;
    public static final int COLOR = 0xFF0A3CFF;

    public static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, SandevistanMod.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, SandevistanMod.MODID);

    public static final DeferredHolder<FluidType, FluidType> TYPE = TYPES.register("refrigerante",
            () -> new FluidType(FluidType.Properties.create().density(1000).viscosity(1000).temperature(270)
                    .canSwim(false).canDrown(false).supportsBoating(false)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SOURCE = FLUIDS.register("refrigerante",
            () -> new BaseFlowingFluid.Source(props()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING = FLUIDS.register("refrigerante_flowing",
            () -> new BaseFlowingFluid.Flowing(props()));

    private static BaseFlowingFluid.Properties props() {
        return new BaseFlowingFluid.Properties(TYPE, SOURCE, FLOWING);
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
    }

    /** O frasco cheio (250 mB): esvaziar vira um frasco de vidro. Encher e feito pela receita do Spout (create:filling). */
    private static final class Bottle implements IFluidHandlerItem {
        private ItemStack container;

        Bottle(ItemStack container) {
            this.container = container;
        }

        private boolean full() {
            return container.is(ModRegistries.FLUIDO.get());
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
            return full() ? new FluidStack(SOURCE.get(), BOTTLE) : FluidStack.EMPTY;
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
            if (!full() || resource.isEmpty() || resource.getFluid() != SOURCE.get() || resource.getAmount() < BOTTLE) return FluidStack.EMPTY;
            return drain(BOTTLE, action);
        }

        @NotNull
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (!full() || maxDrain < BOTTLE) return FluidStack.EMPTY;
            if (action.execute()) container = new ItemStack(Items.GLASS_BOTTLE);
            return new FluidStack(SOURCE.get(), BOTTLE);
        }
    }

    @EventBusSubscriber(modid = SandevistanMod.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Events {
        private Events() {}

        @SubscribeEvent
        public static void caps(RegisterCapabilitiesEvent event) {
            event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new Bottle(stack), ModRegistries.FLUIDO.get());
        }
    }

    @EventBusSubscriber(modid = SandevistanMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ClientEvents {
        private ClientEvents() {}

        @SubscribeEvent
        public static void ext(RegisterClientExtensionsEvent event) {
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
                    return COLOR;
                }
            }, TYPE.get());
        }
    }
}
