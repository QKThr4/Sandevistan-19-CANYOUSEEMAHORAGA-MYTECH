package com.sandevistanmod.bench;

import com.sandevistanmod.data.Tx;
import com.sandevistanmod.net.BenchFillPayload;
import com.sandevistanmod.net.RecyclePayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tela das bancadas: grade 3x3, resultado e, ao lado, o livro de receitas (clique para preencher com o que voce tem). */
public class BenchScreen extends AbstractContainerScreen<BenchMenu> {
    private static final int ROW_H = 22;
    private static final int ROWS = 6;
    private static final int PANEL_W = 136;
    private int scroll;
    private boolean open = true;
    private int selected = -1;
    private Button toggle;
    private Button fill;
    private Button back;
    private Button next;
    private int page;
    private EditBox search;
    private Button lprev;
    private Button lnext;
    private String query = "";
    private List<Integer> vis = new ArrayList<>();
    private static final int PER_PAGE = 5;
    /** Aba Reciclar (so no Reciclador): lista os itens do inventario que podem ser reciclados. */
    private boolean recycleMode;
    private Button modeBtn;
    private int rscroll;

    public BenchScreen(BenchMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        toggle = addRenderableWidget(Button.builder(Tx.t("bench.toggle"), b -> {
            open = !open;
            selected = -1;
            sync();
        }).bounds(leftPos + imageWidth - 58, topPos - 20, 58, 18).build());
        if (menu.kind() == BenchBlock.RECYCLER) {
            modeBtn = addRenderableWidget(Button.builder(Tx.t(recycleMode ? "bench.recycle.back" : "bench.recycle.tab"), b -> {
                recycleMode = !recycleMode;
                open = true;
                selected = -1;
                rscroll = 0;
                b.setMessage(Tx.t(recycleMode ? "bench.recycle.back" : "bench.recycle.tab"));
                sync();
            }).bounds(leftPos, topPos - 20, 70, 18).build());
        }
        fill = addRenderableWidget(Button.builder(Tx.t("bench.fill"), b -> {
            if (selected >= 0) PacketDistributor.sendToServer(new BenchFillPayload(selected));
        }).bounds(panelX() + 4, topPos + imageHeight - 22, 74, 18).build());
        back = addRenderableWidget(Button.builder(Tx.t("bench.back"), b -> {
            selected = -1;
            page = 0;
            sync();
        }).bounds(panelX() + 80, topPos + imageHeight - 22, 52, 18).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            if (selected >= 0) {
                int pages = (recipes().get(selected).in().size() + PER_PAGE - 1) / PER_PAGE;
                page = (page + 1) % Math.max(1, pages);
            }
        }).bounds(panelX() + PANEL_W - 24, topPos + 36, 20, 14).build());
        lprev = addRenderableWidget(Button.builder(Component.literal("<"), b -> scroll = Math.max(0, scroll - ROWS))
                .bounds(panelX() + 4, topPos + imageHeight - 20, 18, 16).build());
        lnext = addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            if (scroll + ROWS < vis.size()) scroll += ROWS;
        }).bounds(panelX() + PANEL_W - 22, topPos + imageHeight - 20, 18, 16).build());
        search = new EditBox(font, panelX() + 25, topPos + imageHeight - 20, PANEL_W - 50, 16, Component.literal("search"));
        search.setMaxLength(32);
        search.setHint(Component.literal("\u00a77Search..."));
        search.setValue(query);
        search.setResponder(v -> {
            query = v.toLowerCase();
            scroll = 0;
            refilter();
        });
        addRenderableWidget(search);
        refilter();
        sync();
    }

    private static final String[] ROMAN = {"", "I", "II", "III", "IV"};

    /** Nome com o tier na frente (ex.: "IV Zoom Eyes"), para diferenciar nomes longos na lista de receitas. */
    private static String label(net.minecraft.world.item.ItemStack st) {
        String name = st.getHoverName().getString();
        int tier = 0;
        var it = st.getItem();
        if (it instanceof com.sandevistanmod.logic.ExtItem e) {
            if (com.sandevistanmod.data.SandevistanData.maxExtTier(e.slot()) > 1 && e.slot() != com.sandevistanmod.data.SandevistanData.EXT_SKIN) tier = e.tier();
        } else if (it instanceof com.sandevistanmod.logic.ImplantItem i) {
            if (com.sandevistanmod.data.SandevistanData.slotHasTiers(i.slot())) tier = i.tier();
        } else if (it instanceof com.sandevistanmod.logic.SandevistanItem s) {
            tier = s.tier();
        } else if (it instanceof com.sandevistanmod.logic.ChipItem c) {
            if (com.sandevistanmod.data.SandevistanData.chipHasTiers(c.type())) tier = c.tier();
        }
        if (tier < 1 || tier > 4) return name;
        for (int k = 1; k <= 4; k++) if (name.endsWith(" " + ROMAN[k])) return ROMAN[tier] + " " + name.substring(0, name.length() - ROMAN[k].length() - 1);
        return ROMAN[tier] + " " + name;
    }

    private void refilter() {
        vis = new ArrayList<>();
        List<BenchRecipes.Recipe> all = recipes();
        for (int i = 0; i < all.size(); i++) {
            if (query.isEmpty() || label(all.get(i).out()).toLowerCase().contains(query)) vis.add(i);
        }
    }

    @Override
    public boolean keyPressed(int key, int sc, int mod) {
        if (search != null && search.isFocused() && key != 256) return search.keyPressed(key, sc, mod) || search.canConsumeInput();
        return super.keyPressed(key, sc, mod);
    }

    private void sync() {
        boolean listMode = open && selected < 0 && !recycleMode;
        if (lprev != null) lprev.visible = listMode;
        if (lnext != null) lnext.visible = listMode;
        if (search != null) {
            search.visible = listMode;
            if (!listMode) search.setFocused(false);
        }
        if (next != null) {
            boolean more = false;
            if (open && !recycleMode && selected >= 0 && selected < recipes().size()) more = recipes().get(selected).in().size() > PER_PAGE;
            next.visible = more;
        }
        if (fill != null) fill.visible = open && selected >= 0 && !recycleMode;
        if (back != null) back.visible = open && selected >= 0 && !recycleMode;
    }

    private List<BenchRecipes.Recipe> recipes() {
        return BenchRecipes.of(menu.kind());
    }

    /** Slots do inventario (0-35) com itens que o Reciclador sabe reciclar. */
    private List<Integer> recyclables() {
        List<Integer> out = new ArrayList<>();
        List<ItemStack> inv = minecraft.player.getInventory().items;
        for (int i = 0; i < inv.size() && i < 36; i++) {
            if (BenchRecipes.recycleOf(inv.get(i)) != null) out.add(i);
        }
        return out;
    }

    private void drawRecycle(GuiGraphics gg, int px, int mouseX, int mouseY) {
        gg.drawString(font, Tx.t(ChatFormatting.AQUA, "bench.recycle.title"), px + 4, topPos + 4, 0xFFFFFF, false);
        List<Integer> list = recyclables();
        rscroll = Math.max(0, Math.min(Math.max(0, list.size() - ROWS), rscroll));
        if (list.isEmpty()) {
            gg.drawString(font, Tx.t(ChatFormatting.GRAY, "bench.recycle.empty"), px + 6, topPos + 22, 0xFFFFFF, false);
            return;
        }
        for (int row = 0; row < ROWS; row++) {
            int vi = rscroll + row;
            if (vi >= list.size()) break;
            ItemStack st = minecraft.player.getInventory().items.get(list.get(vi));
            int ry = topPos + 16 + row * ROW_H;
            boolean hover = mouseX >= px && mouseX < px + PANEL_W && mouseY >= ry && mouseY < ry + ROW_H;
            gg.fill(px + 2, ry, px + PANEL_W - 2, ry + ROW_H - 2, hover ? 0xFF4A6275 : 0xFF3A4C5B);
            gg.renderItem(st, px + 4, ry + 2);
            gg.renderItemDecorations(font, st, px + 4, ry + 2);
            gg.drawString(font, font.plainSubstrByWidth(label(st), PANEL_W - 30), px + 24, ry + 7, 0xFFC8D2DC, false);
        }
        gg.drawString(font, Tx.t(ChatFormatting.DARK_AQUA, "bench.recycle.hint"), px + 4, topPos + imageHeight - 12, 0xFFFFFF, false);
        if (list.size() > ROWS) {
            gg.drawString(font, (rscroll + 1) + "-" + Math.min(list.size(), rscroll + ROWS) + "/" + list.size(),
                    px + PANEL_W - 52, topPos + 4, 0xFF8899AA, false);
        }
    }

    private int panelX() {
        return leftPos - PANEL_W - 4;
    }

    private int have(BenchRecipes.Req q) {
        int n = 0;
        for (ItemStack st : minecraft.player.getInventory().items) if (!st.isEmpty() && q.test().test(st)) n += st.getCount();
        return n;
    }

    private boolean locked(BenchRecipes.Recipe r) {
        return com.sandevistanmod.logic.Quests.needed(r.out()) > com.sandevistanmod.client.ClientData.DATA.licence;
    }

    private boolean canMake(BenchRecipes.Recipe r) {
        for (BenchRecipes.Req q : r.in()) if (have(q) < q.count()) return false;
        return true;
    }

    @Override
    protected void renderBg(GuiGraphics gg, float partialTick, int mouseX, int mouseY) {
        // fundo da bancada
        gg.fill(leftPos - 1, topPos - 1, leftPos + imageWidth + 1, topPos + imageHeight + 1, 0xFF0B1116);
        gg.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF26323C);
        gg.fill(leftPos + 2, topPos + 2, leftPos + imageWidth - 2, topPos + imageHeight - 2, 0xFF303F4B);
        for (Slot s : menu.slots) {
            int x = leftPos + s.x;
            int y = topPos + s.y;
            gg.fill(x - 1, y - 1, x + 17, y + 17, 0xFF0B1116);
            gg.fill(x, y, x + 16, y + 16, 0xFF47596A);
        }
        gg.drawString(font, "->", leftPos + 100, topPos + 39, 0xFF9FD4FF, false);

        if (!open) return;
        // livro de receitas
        int px = panelX();
        gg.fill(px - 1, topPos - 1, px + PANEL_W + 1, topPos + imageHeight + 1, 0xFF0B1116);
        gg.fill(px, topPos, px + PANEL_W, topPos + imageHeight, 0xFF26323C);
        if (recycleMode) {
            drawRecycle(gg, px, mouseX, mouseY);
            return;
        }
        gg.drawString(font, Tx.t(ChatFormatting.AQUA, "bench.book"), px + 4, topPos + 4, 0xFFFFFF, false);
        List<BenchRecipes.Recipe> list = recipes();
        if (selected >= list.size()) selected = -1;
        if (selected >= 0) {
            BenchRecipes.Recipe r = list.get(selected);
            gg.renderItem(r.out(), px + 4, topPos + 18);
            if (r.out().getCount() > 1) gg.renderItemDecorations(font, r.out(), px + 4, topPos + 18);
            gg.drawString(font, font.plainSubstrByWidth(label(r.out()), PANEL_W - 28), px + 24, topPos + 22, 0xFFFFFFFF, false);
            gg.drawString(font, Tx.t(ChatFormatting.GRAY, "bench.needs"), px + 4, topPos + 40, 0xFFFFFF, false);
            int total = r.in().size();
            int pages = Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
            if (page >= pages) page = 0;
            if (pages > 1) gg.drawString(font, (page + 1) + "/" + pages, px + PANEL_W - 46, topPos + 40, 0xFF8899AA, false);
            int y = topPos + 52;
            for (int k = page * PER_PAGE; k < Math.min(total, (page + 1) * PER_PAGE); k++) {
                BenchRecipes.Req q = r.in().get(k);
                boolean ok = have(q) >= q.count();
                gg.renderItem(q.icon(), px + 4, y);
                Component nm = q.key() != null ? Component.translatable("sandevistan." + q.key()) : q.icon().getHoverName();
                String line = q.count() + "x " + font.plainSubstrByWidth(nm.getString(), PANEL_W - 52);
                gg.drawString(font, line, px + 24, y + 4, ok ? 0xFF7CFFA0 : 0xFFFF7777, false);
                y += 17;
            }
            if (locked(r)) gg.drawString(font, Tx.t(ChatFormatting.RED, "bench.locked.tip", com.sandevistanmod.logic.Quests.needed(r.out())),
                    px + 4, topPos + imageHeight - 34, 0xFFFFFF, false);
            return;
        }
        scroll = Math.max(0, Math.min(Math.max(0, vis.size() - ROWS), scroll));
        for (int row = 0; row < ROWS; row++) {
            int vi = scroll + row;
            if (vi >= vis.size()) break;
            BenchRecipes.Recipe r = list.get(vis.get(vi));
            int ry = topPos + 16 + row * ROW_H;
            boolean hover = mouseX >= px && mouseX < px + PANEL_W && mouseY >= ry && mouseY < ry + ROW_H;
            gg.fill(px + 2, ry, px + PANEL_W - 2, ry + ROW_H - 2, hover ? 0xFF4A6275 : 0xFF3A4C5B);
            gg.renderItem(r.out(), px + 4, ry + 2);
            if (r.out().getCount() > 1) gg.renderItemDecorations(font, r.out(), px + 4, ry + 2);
            String name = font.plainSubstrByWidth(label(r.out()), PANEL_W - 30);
            boolean lk = locked(r);
            gg.drawString(font, name, px + 24, ry + 7, lk ? 0xFF8A6A6A : canMake(r) ? 0xFF7CFFA0 : 0xFFC8D2DC, false);
            if (lk) gg.drawString(font, "\u00a7c#" + com.sandevistanmod.logic.Quests.needed(r.out()), px + PANEL_W - 18, ry + 7, 0xFFFFFF, false);
        }
        if (vis.size() > ROWS) {
            gg.drawString(font, (scroll + 1) + "-" + Math.min(vis.size(), scroll + ROWS) + "/" + vis.size(),
                    px + PANEL_W - 52, topPos + 4, 0xFF8899AA, false);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics gg, int mouseX, int mouseY) {
        super.renderTooltip(gg, mouseX, mouseY);
        if (!open) return;
        int px = panelX();
        if (recycleMode) {
            List<Integer> rl = recyclables();
            for (int row = 0; row < ROWS; row++) {
                int vi = rscroll + row;
                if (vi >= rl.size()) break;
                int ry = topPos + 16 + row * ROW_H;
                if (mouseX >= px && mouseX < px + PANEL_W && mouseY >= ry && mouseY < ry + ROW_H) {
                    ItemStack st = minecraft.player.getInventory().items.get(rl.get(vi));
                    BenchRecipes.Recipe rr = BenchRecipes.recycleOf(st);
                    if (rr == null) return;
                    List<Component> tip = new ArrayList<>();
                    tip.add(Component.literal(label(st)).withStyle(ChatFormatting.WHITE));
                    tip.add(Tx.t(ChatFormatting.AQUA, "bench.recycle.gives"));
                    double[] exp = BenchRecipes.recycleExpected(rr, 1);
                    for (int k = 0; k < exp.length; k++) {
                        BenchRecipes.Req q = rr.in().get(k);
                        Component name = q.key() != null ? Component.translatable("sandevistan." + q.key()) : q.icon().getHoverName();
                        tip.add(Component.literal(String.format(java.util.Locale.ROOT, "~%.1fx ", exp[k])).append(name).withStyle(ChatFormatting.GRAY));
                    }
                    tip.add(Tx.t(ChatFormatting.DARK_AQUA, "bench.recycle.hint"));
                    gg.renderComponentTooltip(font, tip, mouseX, mouseY);
                    return;
                }
            }
            return;
        }
        if (selected >= 0) return;
        List<BenchRecipes.Recipe> list = recipes();
        for (int row = 0; row < ROWS; row++) {
            int vi = scroll + row;
            if (vi >= vis.size()) break;
            int ry = topPos + 16 + row * ROW_H;
            if (mouseX >= px && mouseX < px + PANEL_W && mouseY >= ry && mouseY < ry + ROW_H) {
                BenchRecipes.Recipe r = list.get(vis.get(vi));
                List<Component> tip = new ArrayList<>();
                tip.add(Component.literal(label(r.out())).withStyle(ChatFormatting.WHITE));
                if (locked(r)) tip.add(Tx.t(ChatFormatting.RED, "bench.locked.tip", com.sandevistanmod.logic.Quests.needed(r.out())));
                for (BenchRecipes.Req q : r.in()) {
                    Component name = q.key() != null ? Component.translatable("sandevistan." + q.key()) : q.icon().getHoverName();
                    boolean ok = have(q) >= q.count();
                    tip.add(Component.literal(q.count() + "x ").append(name)
                            .withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.GRAY));
                }
                tip.add(Tx.t(ChatFormatting.DARK_AQUA, "bench.click"));
                gg.renderComponentTooltip(font, tip, mouseX, mouseY);
                return;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int px = panelX();
        List<BenchRecipes.Recipe> list = recipes();
        if (recycleMode && button == 0 && open && mx >= px && mx < px + PANEL_W) {
            List<Integer> rl = recyclables();
            for (int row = 0; row < ROWS; row++) {
                int vi = rscroll + row;
                if (vi >= rl.size()) break;
                int ry = topPos + 16 + row * ROW_H;
                if (my >= ry && my < ry + ROW_H) {
                    PacketDistributor.sendToServer(new RecyclePayload(rl.get(vi), hasShiftDown()));
                    return true;
                }
            }
        }
        if (!recycleMode && button == 0 && open && selected < 0 && mx >= px && mx < px + PANEL_W) {
            for (int row = 0; row < ROWS; row++) {
                int vi = scroll + row;
                if (vi >= vis.size()) break;
                int ry = topPos + 16 + row * ROW_H;
                if (my >= ry && my < ry + ROW_H) {
                    selected = vis.get(vi);
                    page = 0;
                    sync();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (open && recycleMode && mx >= panelX() && mx < panelX() + PANEL_W) {
            rscroll -= (int) Math.signum(dy);
            return true;
        }
        if (open && selected < 0 && mx >= panelX() && mx < panelX() + PANEL_W) {
            scroll -= (int) Math.signum(dy);
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }
}
