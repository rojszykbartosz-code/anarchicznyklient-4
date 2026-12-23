package pl.visualmod.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.visualmod.Hud;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void vm$click(long window, int button, int action, int mods, CallbackInfo ci) {
        if (action != 1 || MinecraftClient.getInstance().currentScreen != null) return;
        if (button == 0) Hud.LEFT.add(System.currentTimeMillis());
        if (button == 1) Hud.RIGHT.add(System.currentTimeMillis());
    }
}
