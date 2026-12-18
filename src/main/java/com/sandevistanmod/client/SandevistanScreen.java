package com.sandevistanmod.client;

import com.sandevistanmod.data.SandevistanData;
import com.sandevistanmod.data.Tx;
import com.sandevistanmod.logic.SandevistanLogic;
import com.sandevistanmod.net.ActionPayload;
import com.sandevistanmod.registry.ModRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Aba J: implantes do jogador (so visual), Carga Cibernetica, chips, botoes do HUD e a aba de efeitos de cada implante. */
public class SandevistanScreen extends Screen {
    private Button armBtn;
    private Button tab0;
    private Button tab1;
    private Button tab2;
    private Button tab3;
    private Button prevPage;
    private Button nextPage;
    private static int guidePage;
    private static boolean asked;
    private static final int GUIDE_PAGES = 14;
    private final java.util.List<Button> page0 = new java.util.ArrayList<>();
    /** 0 implantes, 1 efeitos, 2 energia, 3 livro guia, 4 hacks (so com o Deck). */
    private static int tab;

    public SandevistanScreen() {
        super(Tx.t("implants.title"));
    }

    private int cx() {
        return this.width / 2;
    }

    private int y0() {
        return this.height / 2 - 128;
    }

    private int lx() {
        return cx() - 100;
    }

    @Override
    protected void init() {
        if (!ClientData.DATA.guideSeen && !asked) {
            asked = true;
            Minecraft.getInstance().setScreen(new GuidePromptScreen(this));
            return;
        }
        page0.clear();
        int bx = cx() + 16;
        int y = y0();
        tab0 = addRenderableWidget(Button.builder(Tx.t("tab.implants"), b -> setTab(0))
                .bounds(cx() - 186, y - 22, 73, 18).build());
        tab1 = addRenderableWidget(Button.builder(Tx.t("tab.effects"), b -> setTab(1))
                .bounds(cx() - 111, y - 22, 73, 18).build());
        tab2 = addRenderableWidget(Button.builder(Tx.t("tab.energy"), b -> setTab(2))
                .bounds(cx() - 36, y - 22, 73, 18).build());
        tab3 = addRenderableWidget(Button.builder(Tx.t("tab.guide"), b -> setTab(3))
                .bounds(cx() + 39, y - 22, 73, 18).build());
        tab4 = addRenderableWidget(Button.builder(Tx.t("tab.hacks"), b -> setTab(4))
                .bounds(cx() + 114, y - 22, 73, 18).build());
        prevPage = addRenderableWidget(Button.builder(Component.literal("<"), b -> guidePage = (guidePage + GUIDE_PAGES - 1) % GUIDE_PAGES)
                .bounds(cx() - 196, y + 178, 22, 18).build());
        nextPage = addRenderableWidget(Button.builder(Component.literal(">"), b -> guidePage = (guidePage + 1) % GUIDE_PAGES)
                .bounds(cx() + 174, y + 178, 22, 18).build());
        bx = cx() - 176;
        armBtn = addRenderableWidget(Button.builder(Tx.t("btn.visibility"), b -> Minecraft.getInstance().setScreen(new VisibilityScreen(this)))
                .bounds(bx, y + 222, 86, 20).build());
        page0.add(armBtn);
        page0.add(addRenderableWidget(Button.builder(Tx.t("btn.layout"),
                        b -> Minecraft.getInstance().setScreen(new HudLayoutScreen(this)))
                .bounds(bx + 88, y + 222, 86, 20).build()));
        page0.add(addRenderableWidget(Button.builder(musicLabel(), b -> {
                    ClientLayout.nextMusic();
                    b.setMessage(musicLabel());
                })
                .bounds(bx + 176, y + 222, 86, 20).build()));
        page0.add(addRenderableWidget(Button.builder(Tx.t("btn.close"), b -> onClose())
                .bounds(bx + 264, y + 222, 86, 20).build()));
        volSlider = addRenderableWidget(new net.minecraft.client.gui.components.AbstractSliderButton(bx, y + 246, 170, 20,
                volLabel(ClientLayout.musicVol), ClientLayout.musicVol) {
            @Override
            protected void updateMessage() {
                setMessage(volLabel((float) value));
            }

            @Override
            protected void applyValue() {
                ClientLayout.musicVol = (float) value;
                ClientLayout.save();
            }
        });
        page0.add(addRenderableWidget(Button.builder(introLabel(), b -> {
                    ClientLayout.nextIntro();
                    b.setMessage(introLabel());
                })
                .bounds(bx + 174, y + 246, 176, 20).build()));
        ramBtn = addRenderableWidget(Button.builder(ramLabel(), b -> PacketDistributor.sendToServer(new ActionPayload(91)))
                .bounds(bx, y + 270, 170, 20).build());
        page0.add(ramBtn);
        updateWidgets();
    }

    private Button ramBtn;
    private Button tab4;

    private boolean hasDeck() {
        return ClientData.DATA.extTier(SandevistanData.EXT_DECK) != 0;
    }

    // ---- aba Hacks ----
    private static final int HK_ROW = 20;

    private int hkInstalledY(int i) {
        return y0() + 58 + i * HK_ROW;
    }

    private java.util.List<Integer> installedHacks() {
        java.util.List<Integer> l = new java.util.ArrayList<>();
        for (int h = 0; h < com.sandevistanmod.logic.Quickhack.COUNT; h++) if ((ClientData.DATA.hacks & (1 << h)) != 0) l.add(h);
        return l;
    }

    private java.util.List<Integer> inventoryHacks() {
        java.util.List<Integer> l = new java.util.ArrayList<>();
        var inv = Minecraft.getInstance().player.getInventory();
        for (int h = 0; h < com.sandevistanmod.logic.Quickhack.COUNT; h++) {
            var item = com.sandevistanmod.registry.ModRegistries.QUICKHACKS.get(h).get();
            for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) { l.add(h); break; }
            if (l.size() >= 6) break;
        }
        return l;
    }

    private void drawHacks(GuiGraphics gg, int cx, int y0, int mx, int my) {
        var d = ClientData.DATA;
        int slots = com.sandevistanmod.logic.Quickhack.SLOTS[Math.max(0, Math.min(2, d.extTier(SandevistanData.EXT_DECK) - 1))];
        gg.drawCenteredString(this.font, Tx.t("hacks.title", installedHacks().size(), slots), cx, y0 + 8, 0x39FF14);
        gg.drawString(this.font, Tx.t("hacks.installed"), cx - 190, y0 + 42, 0xFFFFD060, false);
        gg.drawString(this.font, Tx.t("hacks.inventory"), cx + 6, y0 + 42, 0xFFFFD060, false);
        var inst = installedHacks();
        for (int i = 0; i < inst.size(); i++) {
            int h = inst.get(i);
            int y = hkInstalledY(i);
            boolean hov = in(mx, my, cx - 190, y, 180, HK_ROW - 2);
            gg.fill(cx - 190, y, cx - 10, y + HK_ROW - 2, hov ? 0xFF3A2A2A : 0xFF1A1E22);
            gg.renderItem(new net.minecraft.world.item.ItemStack(com.sandevistanmod.registry.ModRegistries.QUICKHACKS.get(h).get()), cx - 188, y);
            gg.drawString(this.font, hackName(h), cx - 170, y + 5, 0xFFE8E8E8, false);
            gg.drawString(this.font, com.sandevistanmod.logic.Quickhack.COST[h] + " RAM", cx - 52, y + 5, 0xFF3FE8F2, false);
            if (hov) gg.drawString(this.font, "x", cx - 17, y + 5, 0xFFFF6060, false);
        }
        var inv = inventoryHacks();
        for (int i = 0; i < inv.size(); i++) {
            int h = inv.get(i);
            int y = hkInstalledY(i);
            boolean ok = d.extTier(SandevistanData.EXT_DECK) >= com.sandevistanmod.logic.Quickhack.MIN_TIER[h];
            boolean hov = in(mx, my, cx + 6, y, 184, HK_ROW - 2);
            gg.fill(cx + 6, y, cx + 190, y + HK_ROW - 2, hov ? 0xFF22402A : 0xFF1A1E22);
            gg.renderItem(new net.minecraft.world.item.ItemStack(com.sandevistanmod.registry.ModRegistries.QUICKHACKS.get(h).get()), cx + 8, y);
            gg.drawString(this.font, hackName(h), cx + 28, y + 5, ok ? 0xFFE8E8E8 : 0xFF888888, false);
            gg.drawString(this.font, ok ? "+" : Tx.t("hacks.tier", com.sandevistanmod.logic.Quickhack.MIN_TIER[h]).getString(), cx + 176, y + 5, ok ? 0xFF60FF60 : 0xFFFF6060, false);
        }
        if (inst.isEmpty()) gg.drawString(this.font, Tx.t("hacks.none"), cx - 186, y0 + 60, 0xFF888888, false);
        if (inv.isEmpty()) gg.drawString(this.font, Tx.t("hacks.noinv"), cx + 10, y0 + 60, 0xFF888888, false);
        gg.drawCenteredString(this.font, Tx.t("hacks.help"), cx, y0 + 190, 0xFF8899AA);
    }

    private static Component hackName(int h) {
        return Component.translatable("item.sandevistan.quickhack_" + com.sandevistanmod.logic.Quickhack.KEYS[h]);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static Component ramLabel() {
        var d = ClientData.DATA;
        if (d.ramBase >= SandevistanData.RAM_CAP) return Tx.t("btn.ramup.max", d.ramMax());
        return Tx.t("btn.ramup", d.ramBase, d.ramBase + 1, com.sandevistanmod.logic.Quickhack.ramUpgradeCost(d.ramBase));
    }

    private static Component introLabel() {
        return Tx.t("btn.intro", Tx.t("intro." + ClientLayout.intro));
    }

    private net.minecraft.client.gui.components.AbstractSliderButton volSlider;

    private static Component volLabel(float v) {
        return Tx.t("btn.musicvol", Math.round(v * 100f));
    }

    private void setTab(int t) {
        tab = t;
        updateWidgets();
    }

    private void updateWidgets() {
        for (Button b : page0) b.visible = tab == 0;
        if (volSlider != null) volSlider.visible = tab == 0;
        if (ramBtn != null) {
            ramBtn.visible = tab == 0 && ClientData.DATA.extTier(SandevistanData.EXT_DECK) != 0;
            ramBtn.setMessage(ramLabel());
        }
        if (armBtn != null) armBtn.visible = tab == 0 && ClientData.DATA.arms() + ClientData.DATA.legs() > 0;
        if (tab0 != null) tab0.active = tab != 0;
        if (tab1 != null) tab1.active = tab != 1;
        if (tab2 != null) tab2.active = tab != 2;
        if (tab3 != null) tab3.active = tab != 3;
        if (tab4 != null) {
            tab4.visible = hasDeck();
            tab4.active = tab != 4;
        }
        if (tab == 4 && !hasDeck()) tab = 0;
        if (prevPage != null) prevPage.visible = tab == 3;
        if (nextPage != null) nextPage.visible = tab == 3;
    }

    /** Abre direto na aba do livro guia (usado pela pergunta da primeira vez). */
    public static void openGuide() {
        tab = 3;
        guidePage = 0;
    }

    private void drawGuide(GuiGraphics gg, int cx, int y0) {
        gg.drawCenteredString(this.font, Tx.t("guide.title"), cx, y0 + 8, 0x39FF14);
        gg.drawCenteredString(this.font, Tx.t("guide." + guidePage + ".t"), cx, y0 + 26, 0xFFFFD060);
        int ly = y0 + 44;
        for (var line : this.font.split(Tx.t("guide." + guidePage + ".b"), 380)) {
            gg.drawString(this.font, line, cx - 190, ly, 0xFFE8E8E8, false);
            ly += 10;
        }
        gg.drawCenteredString(this.font, (guidePage + 1) + " / " + GUIDE_PAGES, cx, y0 + 183, 0xFF8899AA);
    }

    private static Component musicLabel() {
        return Tx.t("btn.music", Tx.t("music." + ClientLayout.music));
    }

    @Override
    public void tick() {
        updateWidgets();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModKeys.SCREEN.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- posicoes dos encaixes ----
    private int chipX(int i) {
        return cx() - 176 + i * 180;
    }

    private int chipY() {
        return y0() + 196;
    }

    private static boolean in(double mx, double my, int x, int y) {
        return mx >= x && mx < x + 18 && my >= y && my < y + 18;
    }

    private static ItemStack slotStack(int slot) {
        return new ItemStack(SandevistanLogic.implantItem(slot, ClientData.DATA.variant, ClientData.DATA.tierOf(slot)));
    }

    private static ItemStack implantStack(int s) {
        SandevistanData d = ClientData.DATA;
        if (s < ImplantLayout.P) return slotStack(s);
        int i = s - ImplantLayout.P;
        return new ItemStack(ModRegistries.extItem(i, d.ext[i], d.sub(i)));
    }

    private static ItemStack chipStack(SandevistanData d, int i) {
        if (d.chip[i] == 0) return ItemStack.EMPTY;
        ItemStack s = new ItemStack(ModRegistries.chipItem(d.chip[i], d.chipTier[i]));
        s.setDamageValue(d.chipDmg[i]);
        return s;
    }

    private int batX() {
        return cx() - 9;
    }

    private int batY() {
        return y0() + 44;
    }

    /** Onde comecam os quadradinhos das baterias do inventario (clicar instala na hora; a atual volta ao inventario). */
    private int pickX() {
        return batX() + 34;
    }

    /** Indices do inventario (0 a 35) que tem uma bateria, no maximo 8. */
    private java.util.List<Integer> batteriesInInventory() {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return out;
        java.util.List<ItemStack> items = mc.player.getInventory().items;
        for (int i = 0; i < items.size() && out.size() < 8; i++) {
            if (items.get(i).getItem() instanceof com.sandevistanmod.energy.BatteryItem) out.add(i);
        }
        return out;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && tab == 2) {
            java.util.List<Integer> inv = batteriesInInventory();
            for (int k = 0; k < inv.size(); k++) {
                if (in(mx, my, pickX() + k * 20, batY())) {
                    PacketDistributor.sendToServer(new ActionPayload(30 + inv.get(k)));
                    return true;
                }
            }
        }
        if (button == 0 && tab == 2 && ClientData.DATA.batType != 0 && in(mx, my, batX(), batY())) {
            PacketDistributor.sendToServer(new ActionPayload(6));
            return true;
        }
        if (button == 0 && tab == 4 && hasDeck()) {
            int cx = cx();
            var inst = installedHacks();
            for (int i = 0; i < inst.size(); i++) {
                if (in(mx, my, cx - 190, hkInstalledY(i), 180, HK_ROW - 2)) {
                    PacketDistributor.sendToServer(new ActionPayload(100 + inst.get(i)));
                    return true;
                }
            }
            var inv = inventoryHacks();
            for (int i = 0; i < inv.size(); i++) {
                if (in(mx, my, cx + 6, hkInstalledY(i), 184, HK_ROW - 2)) {
                    PacketDistributor.sendToServer(new ActionPayload(100 + com.sandevistanmod.logic.Quickhack.COUNT + inv.get(i)));
                    return true;
                }
            }
        }
        if (button == 0 && tab == 0) {
            for (int i = 0; i < 2; i++) {
                if (ClientData.DATA.chip[i] != 0 && in(mx, my, chipX(i), chipY())) {
                    PacketDistributor.sendToServer(new ActionPayload(2 + i));
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private static final String[] SLOT_KEYS = {"slot.back", "slot.armr", "slot.arml", "slot.neural", "slot.bone", "slot.nerve", "slot.heart", "slot.legr", "slot.legl"};

    @Override
    public void renderBackground(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(gg, mouseX, mouseY, partialTick);
        int cx = cx();
        int y0 = y0();
        int hw = tab == 0 ? 180 : 200;
        gg.fill(cx - hw, y0, cx + hw, y0 + (tab == 0 ? 274 : 204), 0xC0101410);
        gg.fill(cx - hw, y0, cx + hw, y0 + 2, 0xFF39FF14);
        if (tab == 1) {
            drawEffects(gg, cx, y0);
            return;
        }
        if (tab == 2) {
            drawEnergy(gg, cx, y0);
            return;
        }
        if (tab == 3) {
            drawGuide(gg, cx, y0);
            return;
        }
        if (tab == 4) {
            drawHacks(gg, cx, y0, mouseX, mouseY);
            return;
        }
        SandevistanData d = ClientData.DATA;
        gg.drawCenteredString(this.font, Tx.t("implants.title"), cx, y0 + 7, 0x39FF14);

        for (int s = 0; s < ImplantLayout.TOTAL; s++) {
            int x = ImplantLayout.x(s, cx);
            int y = ImplantLayout.y(s, y0);
            boolean on = s < ImplantLayout.P ? d.has(s) : d.ext[s - ImplantLayout.P] != 0;
            gg.fill(x - 1, y - 1, x + 19, y + 19, on ? 0xFF39FF14 : 0xFF666666);
            gg.fill(x, y, x + 18, y + 18, 0xFF1A1E22);
            if (on) gg.renderItem(implantStack(s), x + 1, y + 1);
        }
        for (int g = 0; g < ImplantLayout.GROUPS.length; g++) {
            gg.drawCenteredString(this.font, Tx.t(ImplantLayout.GROUPS[g].key()), ImplantLayout.labelX(g, cx), ImplantLayout.labelY(g, y0), 0xAAAAAA);
        }

        // Carga Cibernetica
        float cap = d.capacity();
        gg.drawCenteredString(this.font, Tx.t("load.title", Math.round(cap)), cx, y0 + 170,
                cap > d.loadThreshold() ? 0xFFAA33 : 0x88FFAA);
        ClientOverlay.bar(gg, cx - 88, y0 + 182, 176, 9, cap / 100f, ClientOverlay.loadColor(cap));

        // chips
        for (int i = 0; i < 2; i++) {
            int x = chipX(i);
            int y = chipY();
            boolean has = d.chip[i] != 0;
            gg.fill(x - 1, y - 1, x + 19, y + 19, has ? 0xFF55DDFF : 0xFF666666);
            gg.fill(x, y, x + 18, y + 18, 0xFF1A1E22);
            if (has) {
                ItemStack st = chipStack(d, i);
                gg.renderItem(st, x + 1, y + 1);
                gg.renderItemDecorations(this.font, st, x + 1, y + 1);
                gg.drawString(this.font, st.getHoverName(), x + 24, y + 1, 0xFFFFFF);
                if (d.chipLoad[i] > 0f) {
                    gg.drawString(this.font, Tx.t("chip.dl", (int) Math.ceil(d.chipLoad[i])), x + 24, y + 10, 0x55DDFF);
                } else if (d.chipDmg[i] >= SandevistanData.chipMax(d.chip[i], d.chipTier[i])) {
                    gg.drawString(this.font, Tx.t("chip.brokenshort"), x + 24, y + 10, 0xFF5555);
                } else {
                    gg.drawString(this.font, Tx.t("chip.working"), x + 24, y + 10, 0x55FF55);
                }
            } else {
                gg.drawString(this.font, d.neural ? Tx.t("chip.none") : Tx.t("chip.noneural"), x + 24, y + 5, 0x888888);
            }
        }
    }

    /** Aba de energia: o encaixe da bateria e a barra de Energia. */
    private void drawEnergy(GuiGraphics gg, int cx, int y0) {
        SandevistanData d = ClientData.DATA;
        gg.drawCenteredString(this.font, Tx.t("tab.energy.title"), cx, y0 + 10, 0x33CCFF);
        int x = batX();
        int y = batY();
        boolean has = d.batCap() > 0;
        gg.fill(x - 1, y - 1, x + 19, y + 19, has ? 0xFF33CCFF : 0xFF666666);
        gg.fill(x, y, x + 18, y + 18, 0xFF1A1E22);
        if (has) gg.renderItem(SandevistanLogic.batteryStack(d), x + 1, y + 1);
        gg.drawCenteredString(this.font, Tx.t("energy.slot"), cx, y + 22, has ? 0xCCCCCC : 0x888888);
        java.util.List<Integer> inv = batteriesInInventory();
        gg.drawString(this.font, Tx.t(inv.isEmpty() ? "energy.pick.none" : "energy.pick"), pickX(), y - 11, 0x88AACC, false);
        Minecraft mcp = Minecraft.getInstance();
        for (int k = 0; k < inv.size(); k++) {
            int px = pickX() + k * 20;
            gg.fill(px - 1, y - 1, px + 19, y + 19, 0xFF4488AA);
            gg.fill(px, y, px + 18, y + 18, 0xFF1A1E22);
            ItemStack st = mcp.player.getInventory().items.get(inv.get(k));
            gg.renderItem(st, px + 1, y + 1);
            gg.renderItemDecorations(this.font, st, px + 1, y + 1);
        }
        int cap = d.batCap();
        float frac = cap > 0 ? d.energyNow() / (float) cap : 0f;
        ClientOverlay.bar(gg, cx - 88, y + 40, 176, 9, frac, 0xFF33CCFF);
        gg.drawCenteredString(this.font, has ? Tx.t("energy.bar", d.energyNow(), cap, Math.round(frac * 100f)) : Tx.t("energy.nobattery"),
                cx, y + 53, has ? 0x66DDFF : 0x888888);
        if (d.batCap() > 0) gg.drawCenteredString(this.font, Tx.t("energy.split", d.batEnergy, d.batOnlyCap(), d.reactorEnergy, d.reactorCap()), cx, y + 64, 0x5599AA);
        gg.drawWordWrap(this.font, Tx.t("energy.hint"), cx - 150, y + 78, 300, 0x888888);
        gg.drawCenteredString(this.font, Tx.t("ext.keys"), cx, y + 124, 0x777777);
    }

    /** Aba de efeitos: o que cada implante instalado esta causando no corpo do jogador. */
    private void drawEffects(GuiGraphics gg, int cx, int y0) {
        SandevistanData d = ClientData.DATA;
        int x = cx - 190;
        int y = y0 + 10;
        gg.drawCenteredString(this.font, Tx.t("tab.effects.title"), cx, y, 0x39FF14);
        y += 16;
        if (!d.hasAny()) {
            gg.drawCenteredString(this.font, Tx.t("eff.none"), cx, y + 30, 0x999999);
            return;
        }
        int effTop = y;
        y -= effScroll;
        gg.enableScissor(x - 6, effTop - 2, x + 388, y0 + 164);
        if (d.implanted) {
            var v = d.variant();
            effect(gg, x, y, SandevistanLogic.implantItem(SandevistanData.SLOT_BACK, d.variant, d.stier).getDescription(),
                    d.isReflex() ? Tx.t("eff.sandevistan.reflex", v.slow, Math.round(v.dodge * 100f))
                            : Tx.t("eff.sandevistan", v.slow, (int) d.barSeconds(), Math.round(v.dodge * 100f)));
            y += 11;
            if (d.variant == 3) {
                effect(gg, x + 8, y, Component.empty(), Tx.t("variant.tip.zetatech"));
                y += 11;
            } else if (d.variant == 4) {
                effect(gg, x + 8, y, Component.empty(), Tx.t("variant.tip.qiant"));
                y += 11;
            }
        }
        if (d.arms() > 0) {
            double dmg = (d.armR ? SandevistanData.at(SandevistanData.ARM_DAMAGE, d.tierOf(SandevistanData.SLOT_ARM_R)) : 0.0)
                    + (d.armL ? SandevistanData.at(SandevistanData.ARM_DAMAGE, d.tierOf(SandevistanData.SLOT_ARM_L)) : 0.0);
            int top = Math.max(d.armR ? d.tierOf(SandevistanData.SLOT_ARM_R) : 1, d.armL ? d.tierOf(SandevistanData.SLOT_ARM_L) : 1);
            effect(gg, x, y, SandevistanLogic.implantItem(SandevistanData.SLOT_ARM_R, 0, top).getDescription(),
                    Tx.t("eff.arm", d.arms(), SandevistanData.num(dmg)));
            y += 11;
        }
        if (d.heart) {
            int t = d.tierOf(SandevistanData.SLOT_HEART);
            effect(gg, x, y, SandevistanLogic.implantItem(SandevistanData.SLOT_HEART, 0, t).getDescription(),
                    Tx.t("eff.heart", SandevistanData.statArgs(SandevistanData.SLOT_HEART, t)));
            y += 11;
        }
        if (d.legs() > 0) {
            int tr = d.tierOf(SandevistanData.SLOT_LEG_R);
            int tl = d.tierOf(SandevistanData.SLOT_LEG_L);
            double sp = (d.legR ? SandevistanData.at(SandevistanData.LEG_SPEED, tr) : 0.0) + (d.legL ? SandevistanData.at(SandevistanData.LEG_SPEED, tl) : 0.0);
            double fl = (d.legR ? SandevistanData.at(SandevistanData.LEG_FALL, tr) : 0.0) + (d.legL ? SandevistanData.at(SandevistanData.LEG_FALL, tl) : 0.0);
            int top = Math.max(d.legR ? tr : 1, d.legL ? tl : 1);
            effect(gg, x, y, SandevistanLogic.implantItem(SandevistanData.SLOT_LEG_R, 0, top).getDescription(),
                    Tx.t("eff.leg", d.legs(), SandevistanData.pct(sp), SandevistanData.pct(fl)));
            y += 11;
        }
        if (d.bone) {
            int t = d.tierOf(SandevistanData.SLOT_BONE);
            effect(gg, x, y, SandevistanLogic.implantItem(SandevistanData.SLOT_BONE, 0, t).getDescription(),
                    Tx.t("eff.bone", SandevistanData.statArgs(SandevistanData.SLOT_BONE, t)));
            y += 11;
        }
        if (d.nerve) {
            int t = d.tierOf(SandevistanData.SLOT_NERVE);
            effect(gg, x, y, SandevistanLogic.implantItem(SandevistanData.SLOT_NERVE, 0, t).getDescription(),
                    Tx.t("eff.nerve", SandevistanData.statArgs(SandevistanData.SLOT_NERVE, t)));
            y += 11;
        }
        if (d.neural) {
            effect(gg, x, y, SandevistanLogic.implantItem(SandevistanData.SLOT_NEURAL, 0).getDescription(), Tx.t("eff.neural"));
            y += 11;
        }
        for (int i = 0; i < 2; i++) {
            if (d.chip[i] == 0) continue;
            String[] keys = {"tooltip.chip.martial", "tooltip.chip.pain", "tooltip.chip.mining", "tooltip.chip.walker", "tooltip.chip.ram"};
            int rb = (int) SandevistanData.ramBonus(d.chipTier[i]);
            Component status = d.chipLoad[i] > 0f ? Tx.t("chip.dl", (int) Math.ceil(d.chipLoad[i]))
                    : d.chipDmg[i] >= SandevistanData.chipMax(d.chip[i], d.chipTier[i]) ? Tx.t("chip.brokenshort") : Tx.t("chip.working");
            effect(gg, x, y, chipStack(d, i).getHoverName(),
                    Component.empty().append(Tx.t(keys[d.chip[i] - 1], rb, 70 + rb)).append(Component.literal(" (")).append(status)
                            .append(Component.literal(")")));
            y += 11;
        }
        // implantes extras (botas, jetpack, XP, scanner, olhos, Mantis, canhao, solar, reator, injetor, pulmoes, sistema circulatorio...)
        for (int i = 0; i < SandevistanData.EXT_COUNT; i++) {
            if (d.ext[i] == 0) continue;
            ItemStack st = implantStack(ImplantLayout.P + i);
            if (st.isEmpty() || !(st.getItem() instanceof com.sandevistanmod.logic.ExtItem ei)) continue;
            gg.drawString(this.font, st.getHoverName(), x, y, 0x55FF99);
            y += 10;
            for (var line : this.font.split(ei.tipComponent(), 360)) {
                gg.drawString(this.font, line, x + 8, y, 0xCCCCCC);
                y += 9;
            }
            y += 2;
        }
        effMax = Math.max(0, (y + effScroll) - effTop - (y0 + 164 - effTop));
        gg.disableScissor();
        y = y0 + 168;
        float cap = d.capacity();
        gg.drawString(this.font, Tx.t("load.title", Math.round(cap)), x, y, cap > d.loadThreshold() ? 0xFFAA33 : 0x88FFAA);
        if (d.chipMind() > 0f) {
            gg.drawString(this.font, Tx.t("eff.mind", (int) d.chipMind()), x, y + 11, 0x55AAFF);
        }
    }

    private int effScroll;
    private int effMax;

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (tab == 1 && effMax > 0) {
            effScroll = Math.max(0, Math.min(effMax, effScroll - (int) Math.signum(scrollY) * 12));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void effect(GuiGraphics gg, int x, int y, Component name, Component desc) {
        gg.drawString(this.font, name, x, y, 0x55FF99);
        int w = this.font.width(name);
        gg.drawString(this.font, desc, x + w + (w > 0 ? 6 : 0), y, 0xCCCCCC);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.render(gg, mouseX, mouseY, partialTick);
        if (tab == 2) {
            SandevistanData dd = ClientData.DATA;
            if (dd.batType != 0 && in(mouseX, mouseY, batX(), batY())) gg.renderTooltip(this.font, SandevistanLogic.batteryStack(dd), mouseX, mouseY);
            java.util.List<Integer> inv = batteriesInInventory();
            for (int k = 0; k < inv.size(); k++) {
                if (in(mouseX, mouseY, pickX() + k * 20, batY())) {
                    gg.renderTooltip(this.font, minecraft.player.getInventory().items.get(inv.get(k)), mouseX, mouseY);
                    return;
                }
            }
            return;
        }
        if (tab != 0) return;
        SandevistanData d = ClientData.DATA;
        int hov = ImplantLayout.slotAt(mouseX, mouseY, cx(), y0());
        if (hov >= 0) {
            boolean on = hov < ImplantLayout.P ? d.has(hov) : d.ext[hov - ImplantLayout.P] != 0;
            if (on) gg.renderTooltip(this.font, implantStack(hov), mouseX, mouseY);
            else gg.renderTooltip(this.font, hov < ImplantLayout.P ? Tx.t(SLOT_KEYS[hov]) : Tx.t("ext.slot." + (hov - ImplantLayout.P)), mouseX, mouseY);
            return;
        }
        for (int i = 0; i < 2; i++) {
            if (d.chip[i] != 0 && in(mouseX, mouseY, chipX(i), chipY())) {
                gg.renderTooltip(this.font, chipStack(d, i), mouseX, mouseY);
                return;
            }
        }
    }
}
