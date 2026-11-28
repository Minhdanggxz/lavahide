package com.example.lavahide.mixin;

import com.example.lavahide.LavaHideClient;
import net.minecraft.block.BlockState;
import net.minecraft.client.texture.Sprite;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sodium có bộ vẽ chất lỏng riêng nên cần hook riêng.
 * Mixin này chỉ được áp dụng khi LavaHideMixinPlugin xác nhận chữ ký hàm render() của Sodium khớp.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer", remap = false)
public class SodiumFluidRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, remap = false)
    private void lavahide$skipLava(@Coerce Object level,
                                   BlockState blockState,
                                   FluidState fluidState,
                                   BlockPos blockPos,
                                   BlockPos offset,
                                   @Coerce Object collector,
                                   @Coerce Object meshBuilder,
                                   @Coerce Object material,
                                   @Coerce Object colorProvider,
                                   Sprite[] sprites,
                                   CallbackInfo ci) {
        if (LavaHideClient.hidden && fluidState.isIn(FluidTags.LAVA)) {
            LavaHideClient.noteCancel("sodium");
            ci.cancel();
        }
    }
}
