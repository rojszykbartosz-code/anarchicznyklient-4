package pl.visualmod.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.visualmod.Freecam;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean thirdPerson;
    @Shadow protected abstract void setPos(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void vm$freecam(BlockView area, Entity focused, boolean third, boolean inverse, float delta, CallbackInfo ci) {
        if (pl.visualmod.Freelook.active && focused != null) {
            float yaw = pl.visualmod.Freelook.yaw, pitch = pl.visualmod.Freelook.pitch;
            var eye = focused.getCameraPosVec(delta);
            var end = eye.subtract(net.minecraft.util.math.Vec3d.fromPolar(pitch, yaw)
                    .multiply(pl.visualmod.Config.d.lookDist));
            // kamera nie wchodzi w ściany
            var hit = area.raycast(new net.minecraft.world.RaycastContext(eye, end,
                    net.minecraft.world.RaycastContext.ShapeType.VISUAL,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, focused));
            var pos = eye.lerp(hit.getPos(), 0.9);
            setPos(pos.x, pos.y, pos.z);
            setRotation(yaw, pitch);
            return;
        }
        if (!Freecam.active) return;
        var p = Freecam.prev.lerp(Freecam.pos, delta);
        setPos(p.x, p.y, p.z);
        setRotation(Freecam.yaw, Freecam.pitch);
        thirdPerson = true;
    }
}
