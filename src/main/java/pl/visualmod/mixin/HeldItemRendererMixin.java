package pl.visualmod.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShieldItem;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.visualmod.Config;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void vm$before(AbstractClientPlayerEntity player, float delta, float pitch, Hand hand, float swing,
                           ItemStack item, float equip, MatrixStack matrices, VertexConsumerProvider consumers,
                           int light, CallbackInfo ci) {
        matrices.push();
        if (Config.d.lowShield && item.getItem() instanceof ShieldItem) matrices.translate(0f, -0.25f, 0f);
        if (!Config.d.viewmodel) return;
        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == Arm.RIGHT ? 1 : -1;
        matrices.translate(side * Config.d.vmX / 100f, Config.d.vmY / 100f, Config.d.vmZ / 100f);
        // obrót i skala wokół ręki, a nie wokół kamery
        matrices.translate(side * 0.56f, -0.52f, -0.72f);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(Config.d.vmRotX));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * Config.d.vmRotY));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * Config.d.vmRotZ));
        float s = Config.d.vmScale / 100f;
        matrices.scale(s, s, s);
        matrices.translate(side * -0.56f, 0.52f, 0.72f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void vm$after(AbstractClientPlayerEntity player, float delta, float pitch, Hand hand, float swing,
                          ItemStack item, float equip, MatrixStack matrices, VertexConsumerProvider consumers,
                          int light, CallbackInfo ci) {
        matrices.pop();
    }
}
