package com.example.lavahide.mixin;

import com.example.lavahide.LavaHideClient;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.block.FluidRenderer;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockRenderView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FluidRenderer.class)
public class FluidRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void lavahide$skipLava(BlockRenderView world, BlockPos pos, VertexConsumer vertexConsumer,
                                   BlockState blockState, FluidState fluidState, CallbackInfo ci) {
        if (LavaHideClient.hidden && fluidState.isIn(FluidTags.LAVA)) {
            LavaHideClient.noteCancel("vanilla");
            ci.cancel();
        }
    }
}
