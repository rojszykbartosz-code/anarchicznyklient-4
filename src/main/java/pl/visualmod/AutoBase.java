package pl.visualmod;

import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

// kopie tunel przed siebie, a po wykryciu bazy idzie (i kopie) do niej
public class AutoBase {
    public static boolean active;
    private static Direction heading;
    private static BlockPos target, lastPos;
    private static int still;

    public static void toggle() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (active) {
            stop(mc, "wyłączony");
            return;
        }
        if (mc.player == null) return;
        active = true;
        Config.d.baseFinder = true;
        heading = mc.player.getHorizontalFacing();
        target = lastPos = null;
        still = 0;
    }

    public static void stop(MinecraftClient mc, String why) {
        if (!active) return;
        active = false;
        mc.options.forwardKey.setPressed(false);
        mc.options.attackKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);
        if (why != null) {
            VisualMod.msg("Auto Base Finder: " + why);
            Sounds.play("warn", 0.8f);
        }
    }

    // tylko magazyny graczy: bez samych farm (wioski) i bez lochów ze spawnerem
    private static BlockPos pick(MinecraftClient mc) {
        for (var base : BaseFinder.FOUND) {
            if (!base.storage()) continue;
            if (!spawnerNear(mc, base.pos())) return base.pos();
        }
        return null;
    }

    private static boolean spawnerNear(MinecraftClient mc, BlockPos p) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                var chunk = mc.world.getChunk((p.getX() >> 4) + x, (p.getZ() >> 4) + z);
                for (var be : chunk.getBlockEntities().values()) {
                    if (be instanceof MobSpawnerBlockEntity && be.getPos().getSquaredDistance(p) < 24 * 24) return true;
                }
            }
        }
        return false;
    }

    public static void tick(MinecraftClient mc) {
        if (!active) return;
        var player = mc.player;
        if (player.getHealth() <= 10) {
            stop(mc, "stop, mało życia!");
            return;
        }
        if (mc.currentScreen != null) return;
        BlockPos feet = player.getBlockPos();
        if (target == null) {
            target = pick(mc);
            if (target != null) VisualMod.msg("Idę do bazy: " + target.toShortString());
        }
        int rise = 0;
        if (target != null) {
            int dx = target.getX() - feet.getX(), dz = target.getZ() - feet.getZ();
            rise = Integer.signum(target.getY() - feet.getY());
            if (Math.abs(dx) <= 4 && Math.abs(dz) <= 4 && Math.abs(target.getY() - feet.getY()) <= 4) {
                stop(mc, "jesteś na miejscu: " + target.toShortString());
                return;
            }
            if (Math.abs(dx) > 2) heading = dx > 0 ? Direction.EAST : Direction.WEST;
            else if (Math.abs(dz) > 2) heading = dz > 0 ? Direction.SOUTH : Direction.NORTH;
        }
        BlockPos ahead = feet.offset(heading);
        // bloki do wykopania, od góry; przy schodach w górę/dół dochodzi trzeci
        BlockPos[] dig = rise > 0 ? new BlockPos[]{feet.up(2), ahead.up(2), ahead.up()}
                : rise < 0 ? new BlockPos[]{ahead.up(), ahead, ahead.down()}
                : new BlockPos[]{ahead.up(), ahead};
        BlockPos floor = rise > 0 ? ahead : rise < 0 ? ahead.down(2) : ahead.down();

        // bezpieczeństwo: lawa, woda, przepaść, bedrock
        for (BlockPos p : dig) {
            for (Direction d : Direction.values()) {
                if (!mc.world.getFluidState(p.offset(d)).isEmpty()) {
                    stop(mc, "stop, przed Tobą lawa lub woda.");
                    return;
                }
            }
            if (mc.world.getBlockState(p).getHardness(mc.world, p) < 0) {
                stop(mc, "stop, nie da się tego wykopać.");
                return;
            }
        }
        if (!mc.world.getFluidState(floor).isEmpty()
                || mc.world.getBlockState(floor).isAir() && mc.world.getBlockState(floor.down()).isAir()) {
            stop(mc, "stop, przed Tobą przepaść albo lawa.");
            return;
        }
        // utknięcie
        still = feet.equals(lastPos) ? still + 1 : 0;
        lastPos = feet;
        if (still > 400) {
            stop(mc, "stop, utknąłem.");
            return;
        }

        float yaw = heading.getPositiveHorizontalDegrees();
        for (BlockPos p : dig) {
            if (mc.world.getBlockState(p).getCollisionShape(mc.world, p).isEmpty()) continue;
            // celujemy w blok i trzymamy atak, kopie sama gra
            Vec3d to = Vec3d.ofCenter(p).subtract(player.getEyePos());
            player.setYaw((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
            player.setPitch(MathHelper.clamp((float) -Math.toDegrees(Math.atan2(to.y,
                    Math.hypot(to.x, to.z))), -90, 90));
            Cheats.tool(mc, mc.world.getBlockState(p));
            mc.options.forwardKey.setPressed(false);
            mc.options.jumpKey.setPressed(false);
            mc.options.attackKey.setPressed(true);
            return;
        }
        // droga wolna: idziemy środkiem tunelu
        Vec3d to = Vec3d.ofBottomCenter(ahead).subtract(player.getPos());
        player.setYaw(to.horizontalLengthSquared() > 0.01 ? (float) Math.toDegrees(Math.atan2(-to.x, to.z)) : yaw);
        player.setPitch(20);
        mc.options.attackKey.setPressed(false);
        mc.options.forwardKey.setPressed(true);
        mc.options.jumpKey.setPressed(rise > 0 && !mc.world.getBlockState(ahead).isAir());
    }
}
