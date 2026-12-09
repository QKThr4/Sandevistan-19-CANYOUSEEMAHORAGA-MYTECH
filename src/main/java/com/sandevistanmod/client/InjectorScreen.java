package com.sandevistanmod.client;

import com.sandevistanmod.data.Tx;
import com.sandevistanmod.logic.InjectorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Caixa de remedios do Injetor Automatico + limites para comecar a injetar cada um. */
public class InjectorScreen extends AbstractContainerScreen<InjectorMenu> {
    public InjectorScreen(InjectorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 220;
        this.inventoryLabelY = 126;
    }

    @Override
    protected void init() {
        super.init();
        String[] txt = {"-5", "-1", "+1", "+5"};
        int[] bx = {8, 34, 118, 144};
        for (int k = 0; k < 3; k++) {
            for (int b = 0; b < 4; b++) {
                final int id = k * 4 + b;
                addRenderableWidget(Button.builder(Component.literal(txt[b]), x -> press(id))
                        .bounds(leftPos + bx[b], topPos + 50 + k * 28, 24, 14).build());
            }
        }
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        g.fill(x, y, x + imageWidth, y + 1, 0xFFFFFFFF);
        g.fill(x, y, x + 1, y + imageHeight, 0xFFFFFFFF);
        g.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, 0xFF555555);
        g.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, 0xFF555555);
        for (net.minecraft.world.inventory.Slot s : menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF8B8B8B);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF373737);
        }
        int[] val = {menu.pillAt(), menu.immunoAt(), menu.stabAt()};
        String[] key = {"injector.cfg.pill", "injector.cfg.immuno", "injector.cfg.stab"};
        for (int k = 0; k < 3; k++) {
            int ry = y + 40 + k * 28;
            g.drawString(font, Tx.t(key[k]), x + 8, ry, 0x404040, false);
            String v = (k == 2 ? "<= " : ">= ") + val[k];
            g.drawCenteredString(font, v, x + 88, ry + 13, 0x202020);
        }
    }
}
