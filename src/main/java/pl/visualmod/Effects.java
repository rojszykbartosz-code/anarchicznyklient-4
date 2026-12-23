package pl.visualmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;

public class Effects {
    private static LivingEntity lastHit;
    private static long hitTime;
    private static Vec3d lastPos = Vec3d.ZERO;

    public static void attack(Entity e) {
        if (!(e instanceof LivingEntity living)) return;
        lastHit = living;
        hitTime = System.currentTimeMillis();
        Sparks.hit(e);
        if (Config.d.hitSound) Extras.playHit();
    }

    // ślad z cząsteczek, gdy gracz się rusza
    public static void tick(MinecraftClient mc) {
        Vec3d pos = mc.player.getPos();
        if (Config.d.trail && pos.squaredDistanceTo(lastPos) > 0.01) {
            mc.world.addParticle(ParticleTypes.END_ROD, pos.x, pos.y + 0.15, pos.z, 0, 0.01, 0);
        }
        lastPos = pos;
    }

    // gracz pod celownikiem, a jak nie ma, to ostatnio uderzony przez 3 sekundy
    public static LivingEntity target() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.targetedEntity instanceof LivingEntity living && living.isAlive()) return living;
        if (lastHit != null && lastHit.isAlive() && lastHit.getWorld() == mc.world
                && System.currentTimeMillis() - hitTime < 3000) return lastHit;
        return null;
    }
}
