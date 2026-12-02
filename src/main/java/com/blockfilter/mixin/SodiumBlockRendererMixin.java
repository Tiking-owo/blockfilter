package com.blockfilter.mixin;

import com.blockfilter.BlockFilterConfig;
import com.blockfilter.SodiumHelper;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class SodiumBlockRendererMixin {
    @Inject(method = "renderModel", at = @At("HEAD"), cancellable = true)
    private void blockfilter$onRenderModel(
            BlockStateModel model,
            BlockState state,
            BlockPos pos,
            BlockPos origin,
            CallbackInfo ci
    ) {
        if (BlockFilterConfig.shouldHide(state)) {
            ci.cancel();
        }
    }

    @Inject(method = "processQuad", at = @At("HEAD"))
    private void blockfilter$onProcessQuad(@Coerce Object quad, CallbackInfo ci) {
        SodiumHelper.handleProcessQuad(this, quad);
    }
}
