package pl.visualmod.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.TextVisitFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.visualmod.Config;

// podmienia Twój nick tylko na ekranie
@Mixin(TextVisitFactory.class)
public class NickMixin {
    @ModifyVariable(method = "visitFormatted(Ljava/lang/String;ILnet/minecraft/text/Style;Lnet/minecraft/text/Style;Lnet/minecraft/text/CharacterVisitor;)Z",
            at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private static String vm$hideNick(String text) {
        if (Config.d == null || !Config.d.hideNick) return text;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getSession() == null) return text;
        String nick = mc.getSession().getUsername();
        return nick.isEmpty() ? text : text.replace(nick, Config.d.fakeNick);
    }
}
