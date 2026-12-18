package com.sandevistanmod.client;

import com.sandevistanmod.SandevistanMod;
import com.sandevistanmod.data.SandevistanData;
import com.sandevistanmod.data.Tx;
import com.sandevistanmod.logic.SandevistanLogic;
import com.sandevistanmod.net.ActionPayload;
import com.sandevistanmod.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Seletor de habilidades: segure a tecla de selecao e role o mouse para trocar de habilidade; a tecla de uso ativa a escolhida.
 * Cada habilidade e um quadradinho com o icone do implante (a posicao se ajusta no editor do HUD).
 */
@EventBusSubscriber(modid = SandevistanMod.MODID, value = Dist.CLIENT)
public final class AbilityWheel {
    private AbilityWheel() {}

    private static int selected;
    private static long showUntil;

    /** Uma habilidade: icone, nome e o que fazer ao usar. */
    public record Ability(ItemStack icon, Component name, Runnable use) {}

    public static List<Ability> list() {
        SandevistanData d = ClientData.DATA;
        List<Ability> out = new ArrayList<>();
        if (d.implanted) {
            ItemStack st = new ItemStack(SandevistanLogic.implantItem(SandevistanData.SLOT_BACK, d.variant, Math.max(1, d.stier)));
            Component sn = st.getHoverName();
            if (d.isReflex()) sn = sn.copy().append(" ").append(Tx.t(d.reflexOff ? "wheel.off" : "wheel.on"));
            out.add(new Ability(st, sn, () -> PacketDistributor.sendToServer(new ActionPayload(0))));
        }
        if (d.extTier(SandevistanData.EXT_XRAY) != 0) {
            ItemStack st = new ItemStack(ModRegistries.extItem(SandevistanData.EXT_XRAY, d.ext[SandevistanData.EXT_XRAY], 0));
            out.add(new Ability(st, st.getHoverName(), () -> PacketDistributor.sendToServer(new ActionPayload(20))));
        }
        if (d.eye() != 0) {
            ItemStack st = new ItemStack(ModRegistries.extItem(SandevistanData.EXT_EYE, d.ext[SandevistanData.EXT_EYE], d.eyeType));
            boolean zoom = d.eye() == 1;
            boolean tog = d.eye() == 2 || d.eye() == 4;
            Component en = st.getHoverName();
            if (zoom) en = en.copy().append(" ").append(Tx.t(ExtClient.zoomToggle ? "wheel.on" : "wheel.off"));
            else if (tog) en = en.copy().append(" ").append(Tx.t(d.eyeOn ? "wheel.on" : "wheel.off"));
            out.add(new Ability(st, en, () -> {
                if (ClientData.DATA.eye() == 1) ExtClient.zoomToggle = !ExtClient.zoomToggle;
                else PacketDistributor.sendToServer(new ActionPayload(21));
            }));
        }
        int mr = d.extTier(SandevistanData.EXT_MANTIS_R);
        int ml = d.extTier(SandevistanData.EXT_MANTIS_L);
        if (mr != 0 || ml != 0) {
            ItemStack st = new ItemStack(mr != 0 ? ModRegistries.extItem(SandevistanData.EXT_MANTIS_R, d.ext[SandevistanData.EXT_MANTIS_R], 0)
                    : ModRegistries.extItem(SandevistanData.EXT_MANTIS_L, d.ext[SandevistanData.EXT_MANTIS_L], 0));
            Component name = st.getHoverName().copy().append(" ").append(Tx.t(d.mantisOn ? "wheel.on" : "wheel.off"));
            out.add(new Ability(st, name, () -> PacketDistributor.sendToServer(new ActionPayload(23))));
        }
        int cr = d.extTier(SandevistanData.EXT_CANNON_R);
        int cl = d.extTier(SandevistanData.EXT_CANNON_L);
        if (cr != 0 || cl != 0) {
            ItemStack st = new ItemStack(cr != 0 ? ModRegistries.extItem(SandevistanData.EXT_CANNON_R, cr, 0)
                    : ModRegistries.extItem(SandevistanData.EXT_CANNON_L, cl, 0));
            out.add(new Ability(st, st.getHoverName(), () -> PacketDistributor.sendToServer(new ActionPayload(24))));
        }
        if (d.extTier(SandevistanData.EXT_INJECTOR) != 0) {
            ItemStack st = new ItemStack(ModRegistries.extItem(SandevistanData.EXT_INJECTOR, d.ext[SandevistanData.EXT_INJECTOR], 0));
            Component name = st.getHoverName().copy().append(" ").append(Tx.t(d.injOn ? "wheel.on" : "wheel.off"));
            out.add(new Ability(st, name, () -> PacketDistributor.sendToServer(new ActionPayload(22))));
        }
        if (d.extTier(SandevistanData.EXT_ADREN) != 0) {
            ItemStack st = new ItemStack(ModRegistries.extItem(SandevistanData.EXT_ADREN, 1, 0));
            out.add(new Ability(st, st.getHoverName(), () -> PacketDistributor.sendToServer(new ActionPayload(25))));
        }
        if (d.extTier(SandevistanData.EXT_BLOOD) != 0) {
            ItemStack st = new ItemStack(ModRegistries.extItem(SandevistanData.EXT_BLOOD, 1, 0));
            out.add(new Ability(st, st.getHoverName(), () -> PacketDistributor.sendToServer(new ActionPayload(26))));
        }
        if (d.extTier(SandevistanData.EXT_DECK) != 0) {
            for (int h = 0; h < com.sandevistanmod.logic.Quickhack.COUNT; h++) {
                if ((d.hacks & (1 << h)) == 0) continue;
                final int id = h;
                ItemStack st = new ItemStack(ModRegistries.QUICKHACKS.get(h).get());
                out.add(new Ability(st, st.getHoverName().copy().append(Component.literal(" [" + com.sandevistanmod.logic.Quickhack.COST[id] + " RAM]")), () -> PacketDistributor.sendToServer(new ActionPayload(70 + id))));
            }
        }
        return out;
    }

    public static boolean holding() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.screen == null && ModKeys.SELECT.isDown() && !list().isEmpty();
    }

    private static int clampSel(int n) {
        selected = n <= 0 ? 0 : Math.floorMod(selected, n);
        return selected;
    }

    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent e) {
        if (!holding()) return;
        int n = list().size();
        selected = Math.floorMod(selected - (int) Math.signum(e.getScrollDeltaY()), n);
        showUntil = System.currentTimeMillis() + 2500L;
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        while (ModKeys.SELECT.consumeClick()) {
            if (mc.screen == null) showUntil = System.currentTimeMillis() + 2500L;
        }
        while (ModKeys.USE.consumeClick()) {
            List<Ability> l = list();
            if (mc.screen != null || mc.player == null || l.isEmpty()) continue;
            l.get(clampSel(l.size())).use().run();
            showUntil = System.currentTimeMillis() + 2500L;
        }
    }

    public static void render(GuiGraphics gg, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        List<Ability> l = list();
        if (l.isEmpty() || !(holding() || System.currentTimeMillis() < showUntil)) return;
        drawBar(gg, l, clampSel(l.size()), mc.font);
    }

    static void drawBar(GuiGraphics gg, List<Ability> l, int sel, net.minecraft.client.gui.Font font) {
        int[] pos = ClientLayout.abilPos(gg.guiWidth(), gg.guiHeight(), l.size());
        int s = ClientLayout.ABIL_SLOT;
        for (int i = 0; i < l.size(); i++) {
            int x = pos[0] + i * (s + 2);
            int y = pos[1];
            boolean on = i == sel;
            gg.fill(x - 1, y - 1, x + s + 1, y + s + 1, on ? 0xFFFFFFFF : 0xFF555A60);
            gg.fill(x, y, x + s, y + s, on ? 0xFF2A3A44 : 0xFF1A1E22);
            gg.renderItem(l.get(i).icon(), x + 1, y + 1);
        }
        Component name = l.get(sel).name();
        int w = l.size() * (s + 2) - 2;
        gg.drawCenteredString(font, name, pos[0] + w / 2, pos[1] - 11, 0xFFFFFF);
        var d = com.sandevistanmod.client.ClientData.DATA;
        if (d.extTier(com.sandevistanmod.data.SandevistanData.EXT_DECK) != 0) drawRam(gg, d, pos[0] + w / 2, pos[1] - 15, font);
    }

    /** Barra CYBERDECK RAM: titulo vermelho, linha fina e um chip por ponto de RAM (aceso = disponivel). */
    static void drawRam(GuiGraphics gg, com.sandevistanmod.data.SandevistanData d, int cx, int bottom, net.minecraft.client.gui.Font font) {
        int max = d.ramMax();
        int cur = Math.max(0, Math.min(max, d.ram < 0 ? max : d.ram));
        int cw = 7, ch = 14, gap = 3;
        int total = max * (cw + gap) - gap;
        int x0 = cx - total / 2;
        int top = bottom - ch;
        for (int i = 0; i < max; i++) {
            int x = x0 + i * (cw + gap);
            boolean on = i < cur;
            int body = on ? 0xFF3FE8F2 : 0xFF17313A;
            int light = on ? 0xFFB6FBFF : 0xFF264852;
            int dark = on ? 0xFF1BA9BD : 0xFF10222A;
            if (on) gg.fill(x - 1, top - 1, x + cw + 1, bottom + 1, 0x3033E6FF);
            gg.fill(x, top, x + cw, bottom - 4, body);
            gg.fill(x + 2, bottom - 4, x + cw, bottom, body);
            gg.fill(x, top, x + 1, bottom - 4, light);
            gg.fill(x + cw - 1, top, x + cw, bottom, dark);
            gg.fill(x, top, x + cw, top + 1, light);
        }
        int lineY = top - 4;
        gg.fill(x0 - 4, lineY, x0 + total + 4, lineY + 1, 0xFFC8283C);
        gg.pose().pushPose();
        float sc = 1.3f;
        gg.pose().translate(cx, lineY - 12, 0);
        gg.pose().scale(sc, sc, 1f);
        gg.drawCenteredString(font, Component.translatable("sandevistan.ram.title", cur, max), 0, 0, 0xFFE0313F);
        gg.pose().popPose();
    }
}
