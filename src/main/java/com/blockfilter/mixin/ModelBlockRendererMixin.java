package com.blockfilter.mixin;

import com.blockfilter.BlockFilterConfig;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ModelBlockRenderer.class)
public class ModelBlockRendererMixin {
    private static final int FULL_BRIGHT = 0x00F000F0;

    @Inject(method = "tesselateBlock", at = @At("HEAD"), cancellable = true)
    private void blockfilter$onTesselateBlock(
            BlockQuadOutput output,
            float x,
            float y,
            float z,
            BlockAndTintGetter level,
            BlockPos pos,
            BlockState state,
            BlockStateModel model,
            long seed,
            CallbackInfo ci
    ) {
        if (BlockFilterConfig.shouldHide(state, pos)) {
            ci.cancel();
        }
    }

    @ModifyVariable(method = "tesselateBlock", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private BlockQuadOutput blockfilter$modifyOutput(
            BlockQuadOutput output,
            BlockQuadOutput ignoredOutput,
            float x,
            float y,
            float z,
            BlockAndTintGetter level,
            BlockPos pos,
            BlockState state,
            BlockStateModel model,
            long seed
    ) {
        if (!BlockFilterConfig.isEnabled()) {
            return output;
        }
        if (BlockFilterConfig.shouldMakeTranslucent(state, pos)) {
            int alpha = BlockFilterConfig.getTranslucentAlpha() & 0xFF;
            return (qx, qy, qz, quad, quadInstance) -> {
                for (int i = 0; i < 4; i++) {
                    int color = quadInstance.getColor(i);
                    quadInstance.setColor(i, (color & 0x00FFFFFF) | (alpha << 24));
                }
                output.put(qx, qy, qz, quad, quadInstance);
            };
        }
        if (!BlockFilterConfig.shouldFilter(state, pos)) {
            return (qx, qy, qz, quad, quadInstance) -> {
                quadInstance.setLightCoords(FULL_BRIGHT);
                output.put(qx, qy, qz, quad, quadInstance);
            };
        }
        return output;
    }

    @Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
    private void blockfilter$onShouldRenderFace(
            BlockAndTintGetter level,
            BlockState state,
            Direction direction,
            BlockPos neighborPos,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!BlockFilterConfig.isEnabled()) {
            return;
        }
        BlockPos selfPos = neighborPos.relative(direction.getOpposite());
        if (!BlockFilterConfig.shouldFilter(state, selfPos)) {
            BlockState neighborState = level.getBlockState(neighborPos);
            if (BlockFilterConfig.shouldFilter(neighborState, neighborPos)) {
                cir.setReturnValue(true);
            }
        }
    }
}
