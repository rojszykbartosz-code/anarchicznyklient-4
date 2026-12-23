package pl.visualmod;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class VisualMod implements ClientModInitializer {
    public record Module(String category, String name, BooleanSupplier on, Runnable action, KeyBinding key) {}

    public static final List<Module> MODULES = new ArrayList<>();
    private static boolean addedNightVision;
    private int ticks;
    private static KeyBinding zoomKey;
    private Object lastWorld;

    public static boolean zooming() {
        return zoomKey != null && zoomKey.isPressed();
    }

    private static void module(String cat, String name, int key, BooleanSupplier on, Runnable action) {
        KeyBinding kb = KeyBindingHelper.registerKeyBinding(
                new KeyBinding(name, InputUtil.Type.KEYSYM, key, "Anarchiczny Klient"));
        MODULES.add(new Module(cat, name, on, action, kb));
    }

    public static void msg(String s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            if (mc.player != null) mc.player.sendMessage(Text.literal("§c[Anarchiczny] §f" + s), false);
        });
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        int none = GLFW.GLFW_KEY_UNKNOWN;
        module("", "Menu", GLFW.GLFW_KEY_RIGHT_SHIFT, () -> false,
                () -> MinecraftClient.getInstance().setScreen(new Gui()));
        module("Ruch", "Freecam", GLFW.GLFW_KEY_G, () -> Freecam.active, Freecam::toggle);
        module("Ruch", "No Push", GLFW.GLFW_KEY_N, () -> Config.d.noPush, () -> Config.d.noPush ^= true);
        module("Render", "Tracers", GLFW.GLFW_KEY_R, () -> Config.d.tracers, () -> Config.d.tracers ^= true);
        module("Render", "ESP", GLFW.GLFW_KEY_B, () -> Config.d.esp, () -> Config.d.esp ^= true);
        module("Render", "Nametagi", none, () -> Config.d.nametags, () -> Config.d.nametags ^= true);
        module("Render", "Friend (celuj)", GLFW.GLFW_KEY_M, () -> false, Friends::toggleAimed);
        module("Ruch", "Toggle Sprint", none, () -> Config.d.toggleSprint, () -> Config.d.toggleSprint ^= true);
        module("Cheaty", "Auto Totem", none, () -> Config.d.autoTotem, () -> Config.d.autoTotem ^= true);
        module("Cheaty", "Auto Armor", none, () -> Config.d.autoArmor, () -> Config.d.autoArmor ^= true);
        module("Cheaty", "Storage ESP", none, () -> Config.d.storageEsp, () -> Config.d.storageEsp ^= true);
        module("Cheaty", "Scaffold", none, () -> Cheats.scaffold, () -> Cheats.scaffold ^= true);
        module("Cheaty", "Auto Walk", none, () -> Cheats.autoWalk, () -> Cheats.autoWalk ^= true);
        module("Cheaty", "Auto Tool", none, () -> Config.d.autoTool, () -> Config.d.autoTool ^= true);
        module("Cheaty", "Kill Aura", none, () -> Cheats.killAura, () -> Cheats.killAura ^= true);
        module("Cheaty", "Auto Repair", none, () -> Config.d.autoRepair, () -> Config.d.autoRepair ^= true);
        module("Cheaty", "NoFall", none, () -> Config.d.noFall, () -> Config.d.noFall ^= true);
        module("Cheaty", "Auto Base Finder", none, () -> AutoBase.active, AutoBase::toggle);
        module("Visuals", "Zoom (trzymaj)", GLFW.GLFW_KEY_V, VisualMod::zooming, () -> {});
        zoomKey = MODULES.get(MODULES.size() - 1).key();
        module("Visuals", "Freelook", GLFW.GLFW_KEY_LEFT_ALT, () -> Freelook.active, Freelook::press);
        Freelook.key = MODULES.get(MODULES.size() - 1).key();
        module("Visuals", "Jump Circle", none, () -> Config.d.jumpCircle, () -> Config.d.jumpCircle ^= true);
        module("HUD", "Lista efektów", none, () -> Config.d.effects, () -> Config.d.effects ^= true);
        module("HUD", "Podgląd shulkera", none, () -> Config.d.shulker, () -> Config.d.shulker ^= true);
        module("Base", "Base Finder", none, () -> Config.d.baseFinder, () -> Config.d.baseFinder ^= true);
        module("Visuals", "Niska tarcza", none, () -> Config.d.lowShield, () -> Config.d.lowShield ^= true);
        module("HUD", "Mouse Tweaks", none, () -> Config.d.mouseTweaks, () -> Config.d.mouseTweaks ^= true);
        module("Visuals", "Low Fire", none, () -> Config.d.lowFire, () -> Config.d.lowFire ^= true);
        module("Visuals", "No Hurt Cam", none, () -> Config.d.noHurtCam, () -> Config.d.noHurtCam ^= true);
        module("Visuals", "China Hat", none, () -> Config.d.chinaHat, () -> Config.d.chinaHat ^= true);
        module("Visuals", "Cząsteczki: ślad", none, () -> Config.d.trail, () -> Config.d.trail ^= true);
        module("Visuals", "Cząsteczki: hit", none, () -> Config.d.hitParticles, () -> Config.d.hitParticles ^= true);
        module("Visuals", "Pierścień na celu", none, () -> Config.d.targetRing, () -> Config.d.targetRing ^= true);
        module("Visuals", "Hit Marker", none, () -> Config.d.hitMarker, () -> Config.d.hitMarker ^= true);
        module("Visuals", "Celownik", none, () -> Config.d.crosshair, () -> Config.d.crosshair ^= true);
        module("Visuals", "Dźwięki hita", none, () -> Config.d.hitSound, () -> Config.d.hitSound ^= true);
        module("Visuals", "Ukryj nick", none, () -> Config.d.hideNick, () -> Config.d.hideNick ^= true);
        module("HUD", "Powiadomienia", none, () -> Config.d.notifications, () -> Config.d.notifications ^= true);
        module("HUD", "Wzmianki na czacie", none, () -> Config.d.mention, () -> Config.d.mention ^= true);
        module("HUD", "Target HUD", none, () -> Config.d.targetHud, () -> Config.d.targetHud ^= true);
        module("Visuals", "Viewmodel", none, () -> Config.d.viewmodel, () -> Config.d.viewmodel ^= true);
        module("Visuals", "Fullbright", GLFW.GLFW_KEY_H, () -> Config.d.fullbright, () -> Config.d.fullbright ^= true);
        module("Render", "Gracze", none, () -> Config.d.players, () -> Config.d.players ^= true);
        module("Render", "Wrogie moby", none, () -> Config.d.mobs, () -> Config.d.mobs ^= true);
        module("HUD", "HUD", GLFW.GLFW_KEY_J, () -> Config.d.hud, () -> Config.d.hud ^= true);
        module("HUD", "Pasek zbroi", none, () -> Config.d.armor, () -> Config.d.armor ^= true);
        module("HUD", "Keystrokes", none, () -> Config.d.keys, () -> Config.d.keys ^= true);
        module("HUD", "Informacje", none, () -> Config.d.infoHud, () -> Config.d.infoHud ^= true);
        module("HUD", "Lista modułów", none, () -> Config.d.moduleList, () -> Config.d.moduleList ^= true);
        module("Muzyka", "Playlista", none, () -> Config.d.playlist, () -> Config.d.playlist ^= true);
        module("HUD", "Waypointy", none, () -> Config.d.waypoints, () -> Config.d.waypoints ^= true);
        module("Muzyka", "Player HUD", none, () -> Config.d.musicHud, () -> Config.d.musicHud ^= true);
        module("", "Muzyka: play/pauza", GLFW.GLFW_KEY_DOWN, () -> false, Music::toggle);
        module("", "Muzyka: następny", GLFW.GLFW_KEY_RIGHT, () -> false, Music::next);
        module("", "Muzyka: poprzedni", GLFW.GLFW_KEY_LEFT, () -> false, Music::previous);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) return;
            // nowy świat / wymiar / serwer: czyścimy stan z poprzedniego
            if (mc.world != lastWorld) {
                lastWorld = mc.world;
                Freecam.disable(mc);
                Freelook.disable(mc);
                JumpCircles.LIST.clear();
                Sparks.clear();
                Nametags.clear();
            }
            for (Module m : MODULES) while (m.key().wasPressed()) m.action().run();
            Freecam.tick(mc);
            Freelook.tick(mc);
            Waypoints.tick(mc);
            JumpCircles.tick(mc);
            Effects.tick(mc);
            Warnings.tick(mc);
            Extras.tick();
            Music.tick();
            BaseFinder.tick(mc);
            Cheats.tick(mc);
            if (Config.d.toggleSprint && !Freecam.active && mc.options.forwardKey.isPressed()
                    && !mc.player.isSneaking() && !mc.player.isUsingItem() && !mc.player.horizontalCollision
                    && mc.player.getHungerManager().getFoodLevel() > 6) {
                mc.player.setSprinting(true);
            }
            if (Config.d.fullbright && !mc.player.hasStatusEffect(StatusEffects.NIGHT_VISION)) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false));
                addedNightVision = true;
            } else if (!Config.d.fullbright && addedNightVision) {
                mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
                addedNightVision = false;
            }
            if (++ticks % 40 == 0) Config.save();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Config.save());
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> {
            Freecam.disable(mc);
            Freelook.disable(mc);
        });
        WorldRenderEvents.LAST.register(Render::world);
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof net.minecraft.client.gui.screen.ChatScreen) {
                ScreenMouseEvents.allowMouseClick(screen).register((s, x, y, button) -> !HudMouse.press(x, y, button));
                ScreenEvents.afterRender(screen).register((s, ctx, mouseX, mouseY, delta) -> HudMouse.update(mouseX, mouseY));
                ScreenMouseEvents.allowMouseScroll(screen).register((s, x, y, horizontal, vertical) ->
                        !HudMouse.scroll(x, y, vertical));
            }
            if (screen instanceof HandledScreen<?> handled) {
                ScreenMouseEvents.allowMouseScroll(screen).register((s, x, y, horizontal, vertical) ->
                        !MouseTweaks.scroll(handled, x, y, vertical));
                ScreenEvents.afterRender(screen).register((s, ctx, mouseX, mouseY, delta) ->
                        ShulkerPreview.draw(handled, ctx, mouseX, mouseY));
            }
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) Effects.attack(entity);
            return ActionResult.PASS;
        });
        HudRenderCallback.EVENT.register((ctx, counter) -> {
            Nametags.draw(ctx);
            Hud.render(ctx);
            Sparks.hud(ctx);
        });

        ClientCommandRegistrationCallback.EVENT.register((d, access) -> d.register(
                ClientCommandManager.literal("vm")
                        .then(ClientCommandManager.literal("nick")
                                .then(ClientCommandManager.argument("nazwa", StringArgumentType.word()).executes(c -> {
                                    Config.d.fakeNick = StringArgumentType.getString(c, "nazwa");
                                    Config.d.hideNick = true;
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("friend")
                                .then(ClientCommandManager.literal("add")
                                        .then(ClientCommandManager.argument("nick", StringArgumentType.word()).executes(c -> {
                                            Friends.add(StringArgumentType.getString(c, "nick"));
                                            return 1;
                                        })))
                                .then(ClientCommandManager.literal("del")
                                        .then(ClientCommandManager.argument("nick", StringArgumentType.word()).executes(c -> {
                                            Friends.remove(StringArgumentType.getString(c, "nick"));
                                            return 1;
                                        })))
                                .then(ClientCommandManager.literal("list").executes(c -> {
                                    Friends.list();
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("wp")
                                .then(ClientCommandManager.literal("add")
                                        .then(ClientCommandManager.argument("nazwa", StringArgumentType.greedyString()).executes(c -> {
                                            Waypoints.add(StringArgumentType.getString(c, "nazwa"));
                                            return 1;
                                        })))
                                .then(ClientCommandManager.literal("del")
                                        .then(ClientCommandManager.argument("nazwa", StringArgumentType.greedyString()).executes(c -> {
                                            Waypoints.remove(StringArgumentType.getString(c, "nazwa"));
                                            return 1;
                                        }))))));
        Extras.registerChat();
        Music.scan();
    }
}
