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
        if (BlockFilterConfig.shouldHide(state, pos)) {
            ci.cancel();
        }
    }

    @Inject(method = "processQuad", at = @At("HEAD"))
    private void blockfilter$onProcessQuadHead(@Coerce Object quad, CallbackInfo ci) {
        SodiumHelper.onProcessQuadHead(this, quad);
    }

    @Inject(
            method = "processQuad",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/pipeline/BlockRenderer;bufferQuad(Lnet/caffeinemc/mods/sodium/client/render/model/MutableQuadViewImpl;[FLnet/caffeinemc/mods/sodium/client/render/chunk/terrain/material/Material;)V"
            )
    )
    private void blockfilter$onBeforeBufferQuad(@Coerce Object quad, CallbackInfo ci) {
        SodiumHelper.onBeforeBufferQuad(this, quad);
    }
}
