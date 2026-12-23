package pl.visualmod.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.visualmod.Freecam;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "pushAwayFrom", at = @At("HEAD"), cancellable = true)
    private void vm$noPush(Entity other, CallbackInfo ci) {
        Object self = this;
        if (pl.visualmod.Config.d.noPush && (self == MinecraftClient.getInstance().player
                || other == MinecraftClient.getInstance().player)) ci.cancel();
    }

    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void vm$look(double dx, double dy, CallbackInfo ci) {
        Object self = this;
        if (Freecam.active && self == MinecraftClient.getInstance().player) {
            Freecam.look(dx, dy);
            ci.cancel();
        } else if (pl.visualmod.Freelook.active && self == MinecraftClient.getInstance().player) {
            pl.visualmod.Freelook.look(dx, dy);
            ci.cancel();
        }
    }
}
