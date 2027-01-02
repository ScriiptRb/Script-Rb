package ru.karatesh.turbo.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.karatesh.turbo.KarateshTurboMod;
import ru.karatesh.turbo.turbo.TurboBudget;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void turbo$trackFrame(boolean tick, CallbackInfo ci) {
        var cfg = KarateshTurboMod.CONFIG;
        double threshold = cfg != null ? cfg.spikeFrameTimeMs : 16.7;
        TurboBudget.onFrameStart(System.nanoTime(), threshold);
    }

    @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
    private void turbo$fpsLimit(CallbackInfoReturnable<Integer> cir) {
        var cfg = KarateshTurboMod.CONFIG;
        if (cfg == null || !cfg.adaptiveFpsCap) return;

        MinecraftClient self = (MinecraftClient) (Object) this;
        int vanillaLimit = cir.getReturnValue();
        if (!self.getWindow().isFocused()) {
            int bg = Math.max(1, cfg.backgroundFpsCap);
            cir.setReturnValue(vanillaLimit > 0 ? Math.min(vanillaLimit, bg) : bg);
            return;
        }
        if (cfg.activeFpsCap > 0) {
            cir.setReturnValue(vanillaLimit > 0 ? Math.min(vanillaLimit, cfg.activeFpsCap) : cfg.activeFpsCap);
        }
    }
}