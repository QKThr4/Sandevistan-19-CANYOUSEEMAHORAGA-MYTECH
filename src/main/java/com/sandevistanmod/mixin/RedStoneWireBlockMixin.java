package com.sandevistanmod.mixin;

import com.sandevistanmod.logic.HackSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RedStoneWireBlock.class)
public abstract class RedStoneWireBlockMixin {
    /** O po de redstone hackeado nao recalcula a propria forca enquanto o hack durar. */
    @Inject(method = {"updatePowerStrength", "updateSurroundingRedstone"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void sandevistan$hold(Level level, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (HackSignal.forced(level, pos) >= 0) ci.cancel();
    }
}
