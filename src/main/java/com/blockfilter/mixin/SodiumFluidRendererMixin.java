package com.blockfilter.mixin;

import com.blockfilter.BlockFilterConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer", remap = false)
public class SodiumFluidRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void blockfilter$onRenderFluid(
            @Coerce Object levelSlice,
            BlockState blockState,
            FluidState fluidState,
            BlockPos pos,
            BlockPos offset,
            @Coerce Object collector,
            @Coerce Object modelBuilder,
            @Coerce Object material,
            @Coerce Object colorProvider,
            @Coerce Object fluidModel,
            CallbackInfo ci
    ) {
        if (BlockFilterConfig.shouldHide(blockState, pos)) {
            ci.cancel();
        }
    }
}
