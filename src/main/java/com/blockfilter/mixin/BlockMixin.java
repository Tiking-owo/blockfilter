package com.blockfilter.mixin;

import com.blockfilter.BlockFilterConfig;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public class BlockMixin {
    @Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
    private static void blockfilter$onShouldRenderFace(
            BlockState state,
            BlockState neighborState,
            Direction direction,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!BlockFilterConfig.isEnabled()) {
            return;
        }
        // Always render faces of visible blocks when adjacent to a filtered (hidden/translucent) block
        if (!BlockFilterConfig.shouldFilter(state) && BlockFilterConfig.shouldFilter(neighborState)) {
            cir.setReturnValue(true);
        }
    }
}
