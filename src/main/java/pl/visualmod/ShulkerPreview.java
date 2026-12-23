package pl.visualmod;

import net.minecraft.block.Block;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.collection.DefaultedList;
import pl.visualmod.mixin.HandledScreenAccessor;

public class ShulkerPreview {
    public static void draw(HandledScreen<?> screen, DrawContext ctx, int mouseX, int mouseY) {
        if (!Config.d.shulker) return;
        Slot slot = ((HandledScreenAccessor) screen).vm$slotAt(mouseX, mouseY);
        if (slot == null || !slot.hasStack()) return;
        ItemStack box = slot.getStack();
        if (!(Block.getBlockFromItem(box.getItem()) instanceof ShulkerBoxBlock)) return;
        ContainerComponent content = box.get(DataComponentTypes.CONTAINER);
        if (content == null) return;
        DefaultedList<ItemStack> items = DefaultedList.ofSize(27, ItemStack.EMPTY);
        content.copyTo(items);

        var text = MinecraftClient.getInstance().textRenderer;
        int w = 9 * 18 + 8, h = 3 * 18 + 8;
        int x = Math.max(2, Math.min(mouseX - w / 2, ctx.getScaledWindowWidth() - w - 2));
        // nad kursorem, żeby nie zasłaniać opisu przedmiotu
        int y = Math.max(2, mouseY - h - 18);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0, 0, 500);
        Ui.panel(ctx, x, y, w, h);
        for (int i = 0; i < 27; i++) {
            int ix = x + 5 + (i % 9) * 18, iy = y + 5 + (i / 9) * 18;
            Ui.round(ctx, ix, iy, 16, 16, 3, Theme.current().card());
            ctx.drawItem(items.get(i), ix, iy);
            ctx.drawStackOverlay(text, items.get(i), ix, iy);
        }
        ctx.getMatrices().pop();
    }
}
