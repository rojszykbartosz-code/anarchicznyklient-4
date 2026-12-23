package pl.visualmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.MathHelper;

// kamera kręci się wokół gracza, a postać dalej patrzy i idzie prosto
public class Freelook {
    public static boolean active, latched;
    public static float yaw, pitch;
    public static KeyBinding key;
    private static Perspective before;

    public static void press() {
        if (Config.d.lookToggle) latched ^= true;
    }

    public static void tick(MinecraftClient mc) {
        boolean want = !Freecam.active && (Config.d.lookToggle ? latched : key.isPressed() && mc.currentScreen == null);
        if (want && !active) {
            before = mc.options.getPerspective();
            yaw = mc.player.getYaw();
            pitch = mc.player.getPitch();
            mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            active = true;
        } else if (!want) {
            disable(mc);
        }
    }

    public static void disable(MinecraftClient mc) {
        if (!active) return;
        active = latched = false;
        mc.options.setPerspective(before);
    }

    public static void look(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = MathHelper.clamp(pitch + (float) dy * 0.15f, -90f, 90f);
    }
}
