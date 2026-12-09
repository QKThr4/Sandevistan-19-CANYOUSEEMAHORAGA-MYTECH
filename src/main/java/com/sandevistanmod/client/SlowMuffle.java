package com.sandevistanmod.client;

import com.sandevistanmod.SandevistanMod;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * Com o Sandevistan Apogee ou Falcon ligado, o som do mundo fica abafado (mais baixo e mais grave), como se o tempo tivesse
 * ficado pesado. Musica, sons do proprio mod e sons que se atualizam sozinhos nao sao mexidos.
 */
@EventBusSubscriber(modid = SandevistanMod.MODID, value = Dist.CLIENT)
public final class SlowMuffle {
    private SlowMuffle() {}

    private static final float VOLUME = 0.55f;
    private static final float PITCH = 0.88f;

    @SubscribeEvent
    public static void onSound(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (s == null || s instanceof TickableSoundInstance || s instanceof Muffled) return;
        var d = ClientData.DATA;
        if (d == null || !d.active || !d.implanted || d.variant > 1) return;
        SoundSource src = s.getSource();
        if (src == SoundSource.MUSIC || src == SoundSource.MASTER) return;
        if (SandevistanMod.MODID.equals(s.getLocation().getNamespace())) return;
        e.setSound(new Muffled(s));
    }

    private static final class Muffled implements SoundInstance {
        private final SoundInstance in;

        Muffled(SoundInstance in) {
            this.in = in;
        }

        @Override public ResourceLocation getLocation() { return in.getLocation(); }
        @Override public WeighedSoundEvents resolve(SoundManager m) { return in.resolve(m); }
        @Override public net.minecraft.client.resources.sounds.Sound getSound() { return in.getSound(); }
        @Override public SoundSource getSource() { return in.getSource(); }
        @Override public boolean isLooping() { return in.isLooping(); }
        @Override public boolean isRelative() { return in.isRelative(); }
        @Override public int getDelay() { return in.getDelay(); }
        @Override public float getVolume() { return in.getVolume() * VOLUME; }
        @Override public float getPitch() { return in.getPitch() * PITCH; }
        @Override public double getX() { return in.getX(); }
        @Override public double getY() { return in.getY(); }
        @Override public double getZ() { return in.getZ(); }
        @Override public Attenuation getAttenuation() { return in.getAttenuation(); }
        @Override public boolean canStartSilent() { return in.canStartSilent(); }
        @Override public boolean canPlaySound() { return in.canPlaySound(); }
    }
}
