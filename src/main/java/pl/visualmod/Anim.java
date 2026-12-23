package pl.visualmod;

// wartość płynnie goniąca cel, tak samo szybko przy każdym FPS
public class Anim {
    public float v;
    private long last;

    public float to(float target, float ms) {
        long now = System.currentTimeMillis();
        float dt = Math.min(100, now - last);
        last = now;
        if (!Config.d.animations) return v = target;
        v += (target - v) * (1 - (float) Math.exp(-dt / ms));
        return v;
    }
}
