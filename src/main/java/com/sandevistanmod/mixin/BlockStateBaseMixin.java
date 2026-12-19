package com.sandevistanmod.mixin;

import com.sandevistanmod.logic.HackSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
    @Inject(method = "getSignal", at = @At("HEAD"), cancellable = true, require = 0)
    private void sandevistan$signal(BlockGetter level, BlockPos pos, Direction dir, CallbackInfoReturnable<Integer> cir) {
        int f = HackSignal.forced(level, pos);
        if (f >= 0) cir.setReturnValue(f);
    }

    @Inject(method = "getDirectSignal", at = @At("HEAD"), cancellable = true, require = 0)
    private void sandevistan$direct(BlockGetter level, BlockPos pos, Direction dir, CallbackInfoReturnable<Integer> cir) {
        int f = HackSignal.forced(level, pos);
        if (f >= 0) cir.setReturnValue(f);
    }
}
