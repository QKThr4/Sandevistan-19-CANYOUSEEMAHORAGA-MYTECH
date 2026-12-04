package com.sandevistanmod.logic;

import com.sandevistanmod.SandevistanMod;
import com.sandevistanmod.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Garante o Ripperdoc: (1) aldeao sem profissao perto do bloco da clinica vira o doutor a forca (mesmo se o jogo
 * nao registrar o posto de trabalho sozinho); (2) toda vila que o jogador encontrar sem clinica ganha uma.
 */
@EventBusSubscriber(modid = SandevistanMod.MODID)
public final class ClinicForce {
    private ClinicForce() {}

    private static final int SIZE_X = 11;
    private static final int SIZE_Z = 10;

    @SubscribeEvent
    public static void villagerTick(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof Villager v) || !(v.level() instanceof ServerLevel level)) return;
        int t = v.tickCount;
        try {
            if (t % 100 == 13) forceJob(level, v, t % 500 == 13);
            if (t % 200 == 57) ensureVillageClinic(level, v.blockPosition());
        } catch (RuntimeException ex) {
            SandevistanMod.LOGGER_WARN("Ripperdoc clinic helper failed: " + ex);
        }
    }

    // ---------- 1) emprego a forca ----------
    private static void forceJob(ServerLevel level, Villager v, boolean deepScan) {
        if (v.isBaby()) return;
        VillagerProfession prof = v.getVillagerData().getProfession();
        boolean isDoc = prof == ModRegistries.RIPPERDOC.get();
        if (!isDoc && (prof != VillagerProfession.NONE || v.getVillagerXp() > 0)) return;
        if (v.getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE)) return;

        Holder<PoiType> holder = BuiltInRegistries.POINT_OF_INTEREST_TYPE.getHolderOrThrow(ModRegistries.RIPPERDOC_POI_KEY);
        PoiManager poi = level.getPoiManager();
        BlockPos clinic = poi.findClosest(h -> h.is(ModRegistries.RIPPERDOC_POI_KEY), v.blockPosition(), 48, PoiManager.Occupancy.HAS_SPACE)
                .orElse(null);
        if (clinic == null && deepScan) clinic = scan(level, v.blockPosition());
        if (clinic == null) return;
        final BlockPos site = clinic;
        if (!level.getBlockState(site).is(ModRegistries.CLINICA.get())) return;

        // o doutor que ja veio com a clinica tem prioridade; e nunca dois doutores no mesmo bloco
        AABB box = new AABB(site).inflate(24);
        if (!isDoc && !level.getEntitiesOfClass(Villager.class, box, o -> o != v
                && o.getVillagerData().getProfession() == ModRegistries.RIPPERDOC.get()
                && !o.getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE)).isEmpty()) return;
        if (!level.getEntitiesOfClass(Villager.class, box, o -> o != v
                && o.getBrain().getMemory(MemoryModuleType.JOB_SITE).map(g -> g.pos().equals(site)).orElse(false)).isEmpty()) return;

        if (poi.getType(site).isEmpty()) poi.add(site, holder);
        if (poi.take(h -> h.is(ModRegistries.RIPPERDOC_POI_KEY), (h, p) -> p.equals(site), site, 1).isEmpty()) return;
        if (!isDoc) {
            v.setVillagerData(v.getVillagerData().setProfession(ModRegistries.RIPPERDOC.get()));
            v.refreshBrain(level);
        }
        v.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), site));
        v.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
    }

    private static BlockPos scan(ServerLevel level, BlockPos c) {
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-16, -6, -16), c.offset(16, 6, 16))) {
            if (level.getBlockState(pos).is(ModRegistries.CLINICA.get())) return pos.immutable();
        }
        return null;
    }

    // ---------- 2) uma clinica em toda vila ----------
    private static void ensureVillageClinic(ServerLevel level, BlockPos pos) {
        StructureStart start = level.structureManager().getStructureWithPieceAt(pos, StructureTags.VILLAGE);
        if (start == null || !start.isValid()) return;
        ClinicData data = ClinicData.get(level);
        long key = start.getChunkPos().toLong();
        if (data.done.contains(key)) return;
        if (hasClinicPiece(start)) {
            data.mark(key);
            return;
        }
        BoundingBox bb = start.getBoundingBox();
        if (!level.hasChunksAt(bb.minX() - 16, bb.minZ() - 16, bb.maxX() + 16, bb.maxZ() + 16)) return; // tenta de novo depois
        BlockPos origin = findSite(level, start, 2);
        if (origin == null) origin = findSite(level, start, 4);
        data.mark(key);
        if (origin == null) {
            SandevistanMod.LOGGER_WARN("No free spot for the Ripperdoc clinic in the village at " + bb.getCenter());
            return;
        }
        place(level, origin);
    }

    private static boolean hasClinicPiece(StructureStart start) {
        for (StructurePiece p : start.getPieces()) {
            if (p instanceof PoolElementStructurePiece pe && pe.getElement().toString().contains("ripperdoc_clinic")) return true;
        }
        return false;
    }

    private static BlockPos findSite(ServerLevel level, StructureStart start, int tol) {
        BoundingBox bb = start.getBoundingBox();
        List<StructurePiece> pieces = start.getPieces();
        int cx = (bb.minX() + bb.maxX()) / 2;
        int cz = (bb.minZ() + bb.maxZ()) / 2;
        BlockPos best = null;
        long bestScore = Long.MAX_VALUE;
        for (int ox = bb.minX() - 14; ox <= bb.maxX() + 3; ox += 3) {
            for (int oz = bb.minZ() - 14; oz <= bb.maxZ() + 3; oz += 3) {
                int x1 = ox + SIZE_X - 1;
                int z1 = oz + SIZE_Z - 1;
                boolean hit = false;
                for (StructurePiece p : pieces) {
                    BoundingBox pb = p.getBoundingBox();
                    if (pb.intersects(ox - 1, oz - 1, x1 + 1, z1 + 1)) {
                        hit = true;
                        break;
                    }
                }
                if (hit) continue;
                int[][] pts = {{ox, oz}, {x1, oz}, {ox, z1}, {x1, z1}, {ox + SIZE_X / 2, oz + SIZE_Z / 2}};
                int min = Integer.MAX_VALUE;
                int max = Integer.MIN_VALUE;
                boolean bad = false;
                for (int[] q : pts) {
                    int h = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, q[0], q[1]);
                    BlockState below = level.getBlockState(new BlockPos(q[0], h - 1, q[1]));
                    if (below.isAir() || !below.getFluidState().isEmpty()) {
                        bad = true;
                        break;
                    }
                    min = Math.min(min, h);
                    max = Math.max(max, h);
                }
                if (bad || max - min > tol) continue;
                long dx = (ox + SIZE_X / 2) - cx;
                long dz = (oz + SIZE_Z / 2) - cz;
                long score = dx * dx + dz * dz;
                if (score < bestScore) {
                    bestScore = score;
                    // o piso do predio (y = 1 da estrutura) fica no nivel do chao
                    best = new BlockPos(ox, min - 2, oz);
                }
            }
        }
        return best;
    }

    /** Constroi a clinica com o canto minimo em 'origin' (entrada virada para o norte). */
    public static boolean place(ServerLevel level, BlockPos origin) {
        StructureTemplate t = level.getStructureManager().get(RipperdocEvents.CLINIC_STRUCTURE).orElse(null);
        if (t == null) return false;
        // alicerce: enche o vazio embaixo do predio
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                for (int d = 1; d <= 6; d++) {
                    BlockPos b = origin.offset(x, -d, z);
                    BlockState s = level.getBlockState(b);
                    if (s.isAir() || !s.getFluidState().isEmpty() || s.canBeReplaced()) level.setBlock(b, Blocks.STONE_BRICKS.defaultBlockState(), 2);
                    else break;
                }
            }
        }
        StructurePlaceSettings settings = new StructurePlaceSettings().setIgnoreEntities(false);
        boolean ok = t.placeInWorld(level, origin, origin, settings, level.getRandom(), 2);
        if (ok) {
            BlockPos jig = origin.offset(5, 1, 0);
            if (level.getBlockState(jig).is(Blocks.JIGSAW)) level.setBlock(jig, Blocks.POLISHED_ANDESITE.defaultBlockState(), 2);
        }
        return ok;
    }

    /** Vilas que ja foram verificadas (por chunk de inicio). */
    public static final class ClinicData extends SavedData {
        final LongOpenHashSet done = new LongOpenHashSet();

        static ClinicData get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(ClinicData::new, ClinicData::load, null), "sandevistan_clinics");
        }

        static ClinicData load(CompoundTag tag, HolderLookup.Provider provider) {
            ClinicData d = new ClinicData();
            for (long l : tag.getLongArray("done")) d.done.add(l);
            return d;
        }

        void mark(long key) {
            done.add(key);
            setDirty();
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putLongArray("done", done.toLongArray());
            return tag;
        }
    }
}
