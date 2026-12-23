package pl.visualmod.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.visualmod.VisualMod;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void vm$zoom(Camera camera, float delta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        if (changingFov && VisualMod.zooming()) cir.setReturnValue(cir.getReturnValue() / Math.max(2, pl.visualmod.Config.d.zoom));
    }
}
