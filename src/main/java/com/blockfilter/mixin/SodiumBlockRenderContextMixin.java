package com.blockfilter.mixin;

import com.blockfilter.BlockFilterConfig;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext", remap = false)
public class SodiumBlockRenderContextMixin {
    @Shadow
    protected BlockAndTintGetter level;

    @Shadow
    protected BlockState state;

    @Shadow
    protected BlockPos pos;

    @Inject(method = "isFaceCulled", at = @At("HEAD"), cancellable = true)
    private void blockfilter$onIsFaceCulled(Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (!BlockFilterConfig.isEnabled() || direction == null || this.level == null || this.pos == null) {
            return;
        }
        if (!BlockFilterConfig.shouldFilter(this.state, this.pos)) {
            BlockPos neighborPos = this.pos.relative(direction);
            BlockState neighbor = this.level.getBlockState(neighborPos);
            if (BlockFilterConfig.shouldFilter(neighbor, neighborPos)) {
                cir.setReturnValue(false);
            }
        }
    }
}
