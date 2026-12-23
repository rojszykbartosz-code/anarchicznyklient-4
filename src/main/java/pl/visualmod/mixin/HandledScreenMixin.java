package pl.visualmod.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.visualmod.MouseTweaks;

@Mixin(HandledScreen.class)
public class HandledScreenMixin {
    @Inject(method = "mouseDragged", at = @At("HEAD"))
    private void vm$shiftDrag(double x, double y, int button, double dx, double dy,
                              CallbackInfoReturnable<Boolean> cir) {
        MouseTweaks.drag((HandledScreen<?>) (Object) this, x, y, button);
    }
}
