package pl.visualmod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class ViewmodelScreen extends Screen {
    private record Option(String name, IntSupplier get, IntConsumer set, int step, int min, int max) {}

    private static final Option[] OPTIONS = {
            new Option("Na boki", () -> Config.d.vmX, v -> Config.d.vmX = v, 5, -150, 150),
            new Option("Góra/dół", () -> Config.d.vmY, v -> Config.d.vmY = v, 5, -150, 150),
            new Option("Bliżej/dalej", () -> Config.d.vmZ, v -> Config.d.vmZ = v, 5, -150, 150),
            new Option("Rozmiar %", () -> Config.d.vmScale, v -> Config.d.vmScale = v, 5, 10, 200),
            new Option("Obrót X", () -> Config.d.vmRotX, v -> Config.d.vmRotX = v, 5, -180, 180),
            new Option("Obrót Y", () -> Config.d.vmRotY, v -> Config.d.vmRotY = v, 5, -180, 180),
            new Option("Obrót Z", () -> Config.d.vmRotZ, v -> Config.d.vmRotZ = v, 5, -180, 180)
    };

    private final Screen parent;

    public ViewmodelScreen(Screen parent) {
        super(Text.literal("Viewmodel"));
        this.parent = parent;
        Config.d.viewmodel = true;
    }

    @Override
    protected void init() {
        for (int i = 0; i < OPTIONS.length; i++) {
            Option o = OPTIONS[i];
            int y = 24 + i * 22;
            button("-", 100, y, 20, () -> change(o, -1));
            button("+", 160, y, 20, () -> change(o, 1));
        }
        int y = 24 + OPTIONS.length * 22 + 4;
        button("Reset", 8, y, 84, () -> {
            Config.d.vmX = Config.d.vmY = Config.d.vmZ = 0;
            Config.d.vmRotX = Config.d.vmRotY = Config.d.vmRotZ = 0;
            Config.d.vmScale = 100;
        });
        button("Wróć", 96, y, 84, this::close);
    }

    private static void change(Option o, int direction) {
        int step = hasShiftDown() ? 1 : o.step();
        o.set().accept(Math.max(o.min(), Math.min(o.max(), o.get().getAsInt() + direction * step)));
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run()).dimensions(x, y, w, 20).build());
    }

    // bez rozmycia i przyciemnienia, żeby było widać rękę
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(4, 4, 184, 50 + OPTIONS.length * 22, 0xA0101018);
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawTextWithShadow(textRenderer, "Viewmodel (Shift: po 1)", 8, 10, Config.color(2));
        for (int i = 0; i < OPTIONS.length; i++) {
            int y = 30 + i * 22;
            ctx.drawTextWithShadow(textRenderer, OPTIONS[i].name(), 8, y, 0xFFFFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, "" + OPTIONS[i].get().getAsInt(), 140, y, 0xFFFFFFFF);
        }
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
