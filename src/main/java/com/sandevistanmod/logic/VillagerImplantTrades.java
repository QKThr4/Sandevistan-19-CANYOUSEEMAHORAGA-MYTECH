package com.sandevistanmod.logic;

import com.sandevistanmod.SandevistanMod;
import java.util.Optional;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

/** Aldeoes com profissao tem uma chance bem baixa de vender 1 implante aleatorio (2,5x a Carga Cibernetica em esmeraldas). */
@EventBusSubscriber(modid = SandevistanMod.MODID)
public final class VillagerImplantTrades {
    private VillagerImplantTrades() {}

    /** Chance do sorteio da oferta (so conta quando o jogo escolhe esta oferta entre as da profissao; no total fica perto de 1%). */
    private static final float CHANCE = 0.04f;

    @SubscribeEvent
    public static void trades(VillagerTradesEvent e) {
        VillagerProfession p = e.getType();
        if (p == VillagerProfession.NONE || p == VillagerProfession.NITWIT) return;
        if (p == com.sandevistanmod.registry.ModRegistries.RIPPERDOC.get()) return;
        e.getTrades().get(1).add(new Listing());
    }

    private static final class Listing implements VillagerTrades.ItemListing {
        @Override
        public MerchantOffer getOffer(Entity trader, net.minecraft.util.RandomSource r) {
            if (r.nextFloat() >= CHANCE) return null;
            ImplantCatalog.Entry en = ImplantCatalog.all().get(ImplantCatalog.pick(r, null));
            int price = Math.min(64, ImplantCatalog.price(en, ImplantCatalog.VILLAGER_MULT));
            return new MerchantOffer(new ItemCost(Items.EMERALD, price), Optional.empty(), en.copy(), 1, 15, 0.05f);
        }
    }
}
