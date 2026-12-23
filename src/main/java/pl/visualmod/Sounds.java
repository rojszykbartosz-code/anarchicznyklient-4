package pl.visualmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

// własne dźwięki moda (assets/visualmod/sounds)
public class Sounds {
    public static void play(String name, float volume) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(
                SoundEvent.of(Identifier.of("visualmod", name)), 1f, volume));
    }

    // kliknięcia i włączanie modułów; można wyłączyć w Styl GUI
    public static void ui(String name) {
        if (Config.d.uiSounds) play(name, 0.5f);
    }
}
