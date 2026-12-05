package com.sandevistanmod.tool;

import com.sandevistanmod.data.Tx;
import com.sandevistanmod.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/** Extrator de latex: botao direito num tronco DESCASCADO rende 2 latex; o tronco volta a render apos 1 dia do Minecraft. */
public class LatexExtractor extends Item {
    private static final long RECOVER_TICKS = 24000L;

    public LatexExtractor(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        BlockState state = ctx.getLevel().getBlockState(pos);
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        boolean stripped = path.startsWith("stripped_") && (state.is(BlockTags.LOGS) || path.endsWith("_wood") || path.endsWith("_stem") || path.endsWith("_hyphae"));
        if (!stripped) return InteractionResult.PASS;
        if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        Player p = ctx.getPlayer();
        Data data = Data.get(level);
        long now = level.getGameTime();
        long last = data.map.getOrDefault(pos.asLong(), -RECOVER_TICKS - 1L);
        if (now - last < RECOVER_TICKS) {
            if (p != null) p.displayClientMessage(Tx.t(ChatFormatting.YELLOW, "latex.wait"), true);
            return InteractionResult.CONSUME;
        }
        data.map.put(pos.asLong(), now);
        data.setDirty();
        ItemStack out = new ItemStack(ModRegistries.LATEX.get(), 2);
        if (p == null || !p.getInventory().add(out)) {
            net.minecraft.world.entity.item.ItemEntity ie = new net.minecraft.world.entity.item.ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, out);
            level.addFreshEntity(ie);
        }
        level.playSound(null, pos, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 1.0f, 1.0f);
        if (p != null) ctx.getItemInHand().hurtAndBreak(1, p, EquipmentSlot.MAINHAND);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Tx.t(ChatFormatting.GRAY, "tooltip.latex_extractor"));
    }

    public static final class Data extends SavedData {
        final Long2LongOpenHashMap map = new Long2LongOpenHashMap();

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "sandevistan_latex");
        }

        static Data load(CompoundTag tag, HolderLookup.Provider provider) {
            Data d = new Data();
            long[] k = tag.getLongArray("k");
            long[] v = tag.getLongArray("v");
            for (int i = 0; i < Math.min(k.length, v.length); i++) d.map.put(k[i], v[i]);
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putLongArray("k", map.keySet().toLongArray());
            tag.putLongArray("v", map.values().toLongArray());
            return tag;
        }
    }
}
