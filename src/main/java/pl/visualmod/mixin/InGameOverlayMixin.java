package pl.visualmod.mixin;

import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.visualmod.Config;

@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void vm$lowFire(MatrixStack matrices, VertexConsumerProvider consumers, CallbackInfo ci) {
        matrices.push();
        if (Config.d.lowFire) matrices.translate(0f, -0.3f, 0f);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void vm$lowFireEnd(MatrixStack matrices, VertexConsumerProvider consumers, CallbackInfo ci) {
        matrices.pop();
    }
}
