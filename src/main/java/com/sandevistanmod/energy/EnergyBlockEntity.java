package com.sandevistanmod.energy;

import com.sandevistanmod.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Guarda a energia dos blocos de energia, gera (geradores), empurra FE para os vizinhos e carrega a bateria (carregador). */
public class EnergyBlockEntity extends BlockEntity {
    public static final int BUFFER = 20000;
    public static final int MAX_BURN = 40000;

    public static int buffer(int tier) {
        return BUFFER * Math.max(1, tier);
    }

    public static int chargerIn(int tier) {
        return CHARGER_IN * Math.max(1, tier);
    }

    public int tier() {
        return Math.max(1, EnergyBlock.chargerTier(kind));
    }

    public boolean isCharger() {
        return EnergyBlock.isCharger(kind);
    }

    private int cap() {
        return buffer(tier());
    }

    private final int kind;
    private int energy;
    private int burn;
    private int gen;
    private ItemStack battery = ItemStack.EMPTY;
    private int burnMax;
    private int flow;

    public EnergyBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.ENERGY_BE.get(), pos, state);
        this.kind = state.getBlock() instanceof EnergyBlock b ? b.kind() : 0;
    }

    public int energy() {
        return energy;
    }

    public int burn() {
        return burn;
    }

    public int generating() {
        return gen;
    }

    public int burnMax() {
        return burnMax;
    }

    public int flow() {
        return flow;
    }

    public ItemStack battery() {
        return battery;
    }

    public void setBattery(ItemStack st) {
        battery = st;
        setChanged();
    }

    public void addBurn(int t) {
        burn += t;
        setChanged();
    }

    /** O carregador aceita no maximo 5 FE por tick (somando todos os geradores ligados a ele). */
    public static final int CHARGER_IN = 5;

    private long inTick = -1L;
    private int inTaken;
    private int intake;
    private int burnAcc;

    public int intake() {
        return intake;
    }

    /** FE por tick que este gerador PODERIA gerar agora (nao inclui o combustivel; ver combustao em serverTick). */
    private int potential() {
        Level lv = level;
        BlockPos pos = getBlockPos();
        switch (kind) {
            case EnergyBlock.SOLAR:
                if (!lv.isDay() || !lv.canSeeSky(pos.above())) return 0;
                return lv.isRaining() ? 4 : 10;
            case EnergyBlock.WIND:
                if (!lv.canSeeSky(pos.above())) return 0;
                int g = 3 + Math.min(17, Math.max(0, pos.getY() - 60) / 5);
                return lv.isRaining() ? g + g / 3 : g;
            case EnergyBlock.THERMAL:
                int n = 0;
                for (Direction d : Direction.values()) {
                    if (lv.getFluidState(pos.relative(d)).is(FluidTags.LAVA)) n++;
                }
                return n * 15;
            default:
                return 0;
        }
    }

    /** Quickhack de Interacao: o carregador fica desligado ate este tick de jogo. */
    public long hackedUntil;

    public void serverTick() {
        if (level == null) return;
        int beforeGen = gen;
        int beforeFlow = flow;
        if (EnergyBlock.isCharger(kind)) {
            long t = level.getGameTime();
            intake = inTick >= t - 1L ? inTaken : 0;
            if (battery.isEmpty() || energy <= 0 || hackedUntil > t) {
                flow = 0;
            } else {
                IEnergyStorage st = battery.getCapability(Capabilities.EnergyStorage.ITEM);
                if (st != null) {
                    int acc = 0;
                    for (int i = 0; i < tier() && energy - acc > 0; i++) acc += st.receiveEnergy(energy - acc, false);
                    flow = acc;
                    if (acc > 0) {
                        energy -= acc;
                        setChanged();
                    }
                }
            }
            if (tier() >= 2 && energy > 0 && hackedUntil <= t && level.getGameTime() % 5 == 0 && level instanceof net.minecraft.server.level.ServerLevel sl) {
                for (net.minecraft.server.level.ServerPlayer sp : sl.getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class,
                        new net.minecraft.world.phys.AABB(getBlockPos()).inflate(3.0))) {
                    if (energy <= 0) break;
                    if (sp.distanceToSqr(getBlockPos().getX() + 0.5, getBlockPos().getY() + 0.5, getBlockPos().getZ() + 0.5) > 9.0) continue;
                    int moved = com.sandevistanmod.logic.SandevistanLogic.chargeBatteryOnly(sp, Math.min(energy, chargerIn(tier()) * 5));
                    if (moved > 0) {
                        energy -= moved;
                        flow += moved / 5;
                        setChanged();
                    }
                }
            }
        } else if (kind == EnergyBlock.COMBUSTION) {
            // a combustao so queima o combustivel enquanto ha um carregador ligado que aceita a energia
            if (burn <= 0 && !battery.isEmpty() && push(1, true) > 0) {
                int t = battery.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING);
                if (t > 0) {
                    ItemStack rest = battery.getCraftingRemainingItem();
                    battery.shrink(1);
                    if (battery.isEmpty()) battery = rest;
                    burn += t;
                    burnMax = t;
                    setChanged();
                }
            }
            gen = burn > 0 ? 20 : 0;
            flow = gen > 0 ? push(gen, false) : 0;
            // cada tick de combustivel rende 20 FE: queima proporcional ao que foi entregue
            burnAcc += flow;
            while (burnAcc >= 20 && burn > 0) {
                burnAcc -= 20;
                burn--;
                setChanged();
            }
            if (burn <= 0) burnAcc = 0;
        } else {
            gen = potential();
            flow = gen > 0 ? push(gen, false) : 0;
        }
        if (beforeGen != gen || beforeFlow != flow) setChanged();
    }

    /** Retira ate 'max' FE do buffer do carregador (usado pelo implante de inducao). Devolve o que saiu. */
    public int drawForInduction(int max) {
        if (level != null && hackedUntil > level.getGameTime()) return 0;
        int n = Math.max(0, Math.min(max, energy));
        if (n > 0) {
            energy -= n;
            setChanged();
        }
        return n;
    }

    /** Entrega energia aos vizinhos que aceitam (carregadores, ou blocos de outros mods). Devolve quanto foi aceito. */
    private int push(int amount, boolean simulate) {
        int left = amount;
        for (Direction d : Direction.values()) {
            if (left <= 0) break;
            BlockPos np = getBlockPos().relative(d);
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, np, d.getOpposite());
            if (target == null || !target.canReceive()) continue;
            left -= target.receiveEnergy(left, simulate);
        }
        return amount - left;
    }

    /** Capacidade de energia vista pelos blocos vizinhos e por outros mods. So o carregador guarda energia. */
    public IEnergyStorage storage() {
        return storage;
    }

    private final IEnergyStorage storage = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            if (!isCharger() || level == null) return 0;
            long t = level.getGameTime();
            if (t != inTick) {
                inTick = t;
                inTaken = 0;
            }
            int n = Math.max(0, Math.min(Math.min(toReceive, chargerIn(tier()) - inTaken), cap() - energy));
            if (n > 0 && !simulate) {
                energy += n;
                inTaken += n;
                setChanged();
            }
            return n;
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return isCharger() ? energy : 0;
        }

        @Override
        public int getMaxEnergyStored() {
            return isCharger() ? cap() : 0;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return isCharger();
        }
    };

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putInt("energy", energy);
        tag.putInt("burn", burn);
        tag.putInt("burnMax", burnMax);
        if (!battery.isEmpty()) tag.put("bat", battery.saveOptional(provider));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        energy = isCharger() ? Math.max(0, Math.min(cap(), tag.getInt("energy"))) : 0;
        burn = Math.max(0, Math.min(MAX_BURN, tag.getInt("burn")));
        burnMax = Math.max(0, tag.getInt("burnMax"));
        battery = tag.contains("bat") ? ItemStack.parseOptional(provider, tag.getCompound("bat")) : ItemStack.EMPTY;
    }
}
