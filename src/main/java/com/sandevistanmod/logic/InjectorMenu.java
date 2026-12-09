package com.sandevistanmod.logic;

import com.sandevistanmod.data.SandevistanData;
import com.sandevistanmod.registry.ModRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Caixa de remedios do Injetor Automatico (9 espacos, so aceita Pilula, Imunossupressor e Estabilizador) e os limites de cada um. */
public class InjectorMenu extends AbstractContainerMenu {
    public static final int SLOTS = 9;
    private final Container box;
    private final ContainerData cfg;

    /** Cliente. */
    public InjectorMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SLOTS), new SimpleContainerData(3), null);
    }

    /** Servidor: usa a caixa guardada no proprio jogador. */
    public InjectorMenu(int id, Inventory inv, SandevistanData d) {
        this(id, inv, d.injBox, new ContainerData() {
            @Override
            public int get(int i) {
                return i == 0 ? d.injPillAt : i == 1 ? d.injImmunoAt : d.injStabAt;
            }

            @Override
            public void set(int i, int v) {
                if (i == 0) d.injPillAt = v;
                else if (i == 1) d.injImmunoAt = v;
                else d.injStabAt = v;
            }

            @Override
            public int getCount() {
                return 3;
            }
        }, d);
    }

    private final SandevistanData data;

    private InjectorMenu(int id, Inventory inv, Container box, ContainerData cfg, SandevistanData data) {
        super(ModRegistries.INJECTOR_MENU.get(), id);
        this.box = box;
        this.cfg = cfg;
        this.data = data;
        for (int c = 0; c < SLOTS; c++) {
            this.addSlot(new Slot(box, c, 8 + c * 18, 20) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof PillItem || stack.getItem() instanceof ImmunoItem
                            || stack.getItem() instanceof StabilizerItem;
                }
            });
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) this.addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 138 + r * 18));
        }
        for (int c = 0; c < 9; c++) this.addSlot(new Slot(inv, c, 8 + c * 18, 196));
        this.addDataSlots(cfg);
    }

    public int pillAt() {
        return cfg.get(0);
    }

    public int immunoAt() {
        return cfg.get(1);
    }

    public int stabAt() {
        return cfg.get(2);
    }

    /** Botoes de cada linha (0 pilula, 1 imunossupressor, 2 mente boa): id = linha*4 + (0: -5, 1: -1, 2: +1, 3: +5). Vai de 1 a 100. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > 11) return false;
        int k = id / 4;
        int[] step = {-5, -1, 1, 5};
        cfg.set(k, Math.max(1, Math.min(100, cfg.get(k) + step[id % 4])));
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < SLOTS) {
            if (!this.moveItemStackTo(stack, SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean ok = stack.getItem() instanceof PillItem || stack.getItem() instanceof ImmunoItem
                    || stack.getItem() instanceof StabilizerItem;
            if (!ok || !this.moveItemStackTo(stack, 0, SLOTS, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return data == null || data.extTier(SandevistanData.EXT_INJECTOR) != 0;
    }
}
