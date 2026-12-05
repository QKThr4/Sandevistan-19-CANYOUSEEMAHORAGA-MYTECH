package com.sandevistanmod.robot;

import com.sandevistanmod.data.Tx;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/** Estatua que impede raids de robos numa area de 150x150 blocos (raio 75). */
public class AntiRaidBlock extends Block {
    public static final int RADIUS = 75;

    public AntiRaidBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel sl) Data.get(sl).add(pos);
        super.onPlace(state, level, pos, old, moved);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (level instanceof ServerLevel sl && !newState.is(this)) Data.get(sl).remove(pos);
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Tx.t(ChatFormatting.GRAY, "tooltip.estatua_antiraid"));
    }

    /** True se alguma estatua cobre a posicao (quadrado de 150x150 centrado nela). */
    public static boolean protectedAt(ServerLevel level, BlockPos p) {
        Data d = Data.get(level);
        for (long l : d.set.toLongArray()) {
            BlockPos s = BlockPos.of(l);
            if (Math.abs(s.getX() - p.getX()) <= RADIUS && Math.abs(s.getZ() - p.getZ()) <= RADIUS) return true;
        }
        return false;
    }

    public static final class Data extends SavedData {
        final LongOpenHashSet set = new LongOpenHashSet();

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "sandevistan_antiraid");
        }

        static Data load(CompoundTag tag, HolderLookup.Provider provider) {
            Data d = new Data();
            for (long l : tag.getLongArray("pos")) d.set.add(l);
            return d;
        }

        void add(BlockPos p) {
            set.add(p.asLong());
            setDirty();
        }

        void remove(BlockPos p) {
            if (set.remove(p.asLong())) setDirty();
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putLongArray("pos", set.toLongArray());
            return tag;
        }
    }
}
