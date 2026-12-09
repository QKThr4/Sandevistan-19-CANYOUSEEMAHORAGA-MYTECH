package com.sandevistanmod.client;

import com.sandevistanmod.SandevistanMod;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = SandevistanMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        e.register(ModKeys.SCREEN);
        e.register(ModKeys.TOGGLE);
        e.register(ModKeys.EYE);
        e.register(ModKeys.XRAY);
        e.register(ModKeys.INJECTOR);
        e.register(ModKeys.SELECT);
        e.register(ModKeys.USE);
    }

    @SubscribeEvent
    public static void guiLayers(RegisterGuiLayersEvent e) {
        e.registerBelow(VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "vision"), ClientOverlay::renderVision);
        e.registerBelow(VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "psychosis"), PsychosisFx::renderTint);
        e.registerAboveAll(ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "hud"), ClientOverlay::renderHud);
        e.registerAboveAll(ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "intro_video"), IntroVideo::render);
        e.registerAboveAll(ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "low_mind"), LowMindFx::render);
        e.registerAboveAll(ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "abilities"), AbilityWheel::render);
        e.registerAboveAll(ResourceLocation.fromNamespaceAndPath(SandevistanMod.MODID, "psychosis_hud"),
                PsychosisFx::renderHud);
    }

    @SubscribeEvent
    public static void menus(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) {
        e.register(com.sandevistanmod.registry.ModRegistries.BENCH_MENU.get(), com.sandevistanmod.bench.BenchScreen::new);
        e.register(com.sandevistanmod.registry.ModRegistries.INJECTOR_MENU.get(), InjectorScreen::new);
        e.register(com.sandevistanmod.registry.ModRegistries.ENERGY_MENU.get(), com.sandevistanmod.energy.EnergyScreen::new);
        e.register(com.sandevistanmod.registry.ModRegistries.UPGRADE_MENU.get(), UpgradeScreen::new);
    }

    /** Coloca o implante nas costas dos dois modelos de jogador (wide e slim). */
    @SubscribeEvent
    public static void playerLayers(EntityRenderersEvent.AddLayers e) {
        for (var skin : e.getSkins()) {
            var renderer = e.getSkin(skin);
            if (renderer instanceof PlayerRenderer pr) {
                pr.addLayer(new BackLayer(pr));
                pr.addLayer(new BodyLayer(pr));
                pr.addLayer(new GearLayer(pr));
                PlayerGlitch.installTremor(pr, e.getEntityModels().bakeLayer(
                        skin == net.minecraft.client.resources.PlayerSkin.Model.SLIM
                                ? net.minecraft.client.model.geom.ModelLayers.PLAYER_SLIM
                                : net.minecraft.client.model.geom.ModelLayers.PLAYER),
                        skin == net.minecraft.client.resources.PlayerSkin.Model.SLIM);
            }
        }
    }
}
