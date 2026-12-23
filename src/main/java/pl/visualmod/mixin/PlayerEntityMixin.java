package pl.visualmod.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public class PlayerEntityMixin {
    @Inject(method = "isPushedByFluids", at = @At("HEAD"), cancellable = true)
    private void vm$noFluidPush(CallbackInfoReturnable<Boolean> cir) {
        Object self = this;
        if (pl.visualmod.Config.d.noPush && self == MinecraftClient.getInstance().player) cir.setReturnValue(false);
    }
}
