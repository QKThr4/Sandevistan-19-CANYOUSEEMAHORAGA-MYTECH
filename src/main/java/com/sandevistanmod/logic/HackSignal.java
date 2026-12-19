package com.sandevistanmod.logic;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

/** Forca o sinal de redstone de um bloco (0 = desligado, 15 = ligado) enquanto o quickhack de Interacao esta ativo. Lido pelos mixins. */
public final class HackSignal {
    private static final Map<ResourceKey<Level>, Map<Long, Integer>> FORCED = new ConcurrentHashMap<>();

    private HackSignal() {}

    public static void put(Level level, BlockPos pos, int power) {
        FORCED.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>()).put(pos.asLong(), power);
    }

    public static void remove(Level level, BlockPos pos) {
        Map<Long, Integer> m = FORCED.get(level.dimension());
        if (m != null) m.remove(pos.asLong());
    }

    /** Sinal forcado em pos, ou -1 se nao ha. */
    public static int forced(BlockGetter getter, BlockPos pos) {
        if (FORCED.isEmpty() || !(getter instanceof Level level)) return -1;
        Map<Long, Integer> m = FORCED.get(level.dimension());
        if (m == null || m.isEmpty()) return -1;
        Integer v = m.get(pos.asLong());
        return v == null ? -1 : v;
    }

    /** Avisa o bloco e os vizinhos para recalcularem a redstone. */
    public static void notify(Level level, BlockPos pos) {
        var block = level.getBlockState(pos).getBlock();
        level.updateNeighborsAt(pos, block);
        for (Direction d : Direction.values()) level.updateNeighborsAt(pos.relative(d), block);
    }
}
