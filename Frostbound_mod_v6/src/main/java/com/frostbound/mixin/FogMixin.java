package com.frostbound.mixin;

import com.frostbound.Shared;
import net.minecraft.client.renderer.FogParameters;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Густой туман в страшные дни. */
@Mixin(FogRenderer.class)
public class FogMixin {
    @Inject(method = "setupFog", at = @At("RETURN"), cancellable = true, require = 0)
    private static void frostbound$fog(CallbackInfoReturnable<FogParameters> info) {
        float density = Shared.fog;
        FogParameters f = info.getReturnValue();
        if (density <= 0f || f.end() <= 20f) return;
        float end = f.end() + (20f - f.end()) * density;
        info.setReturnValue(new FogParameters(end * 0.1f, end, f.shape(), f.red(), f.green(), f.blue(), f.alpha()));
    }
}
