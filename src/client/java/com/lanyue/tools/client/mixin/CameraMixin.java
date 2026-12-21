package com.lanyue.tools.client.mixin;

import com.lanyue.tools.client.ScreenShake;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 落地砸击时把相机推一下，做出震屏 */
@Mixin(Camera.class)
public class CameraMixin {

    @Shadow
    private void move(double x, double y, double z) {
        throw new AssertionError();
    }

    @Inject(method = "setup", at = @At("TAIL"))
    private void betterz1$shake(BlockGetter level, Entity entity, boolean detached,
                                boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        float amp = ScreenShake.current();
        if (amp <= 0.0F) {
            return;
        }
        long seed = System.nanoTime();
        this.move(
                ScreenShake.offset(seed, 1.0D) * amp,
                ScreenShake.offset(seed, 2.0D) * amp * 0.7D,
                ScreenShake.offset(seed, 3.0D) * amp);
    }
}
