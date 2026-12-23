package pl.visualmod.mixin;

import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.visualmod.Freecam;

@Mixin(KeyboardInput.class)
public class KeyboardInputMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void vm$freeze(CallbackInfo ci) {
        if (!Freecam.active) return;
        Input self = (Input) (Object) this;
        self.playerInput = PlayerInput.DEFAULT;
        self.movementForward = 0;
        self.movementSideways = 0;
    }
}
