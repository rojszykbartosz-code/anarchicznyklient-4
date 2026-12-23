package pl.visualmod;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BundleItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import pl.visualmod.mixin.HandledScreenAccessor;

public class MouseTweaks {
    private static Slot last;

    // Shift + przeciąganie LPM: przerzuca każdy slot, po którym przejedziesz
    public static void drag(HandledScreen<?> screen, double x, double y, int button) {
        if (!Config.d.mouseTweaks || button != 0 || !Screen.hasShiftDown()
                || screen instanceof CreativeInventoryScreen
                || !screen.getScreenHandler().getCursorStack().isEmpty()) return;
        HandledScreenAccessor access = (HandledScreenAccessor) screen;
        Slot slot = access.vm$slotAt(x, y);
        if (slot != null && slot != last && slot.hasStack()) {
            access.vm$click(slot, slot.id, 0, SlotActionType.QUICK_MOVE);
        }
        last = slot;
    }

    // Kółko: w dół wypycha 1 sztukę ze slotu, w górę dociąga 1 sztukę. Zwraca true, gdy obsłużone.
    public static boolean scroll(HandledScreen<?> screen, double x, double y, double amount) {
        if (!Config.d.mouseTweaks || amount == 0 || screen instanceof CreativeInventoryScreen
                || !screen.getScreenHandler().getCursorStack().isEmpty()) return false;
        Slot hovered = ((HandledScreenAccessor) screen).vm$slotAt(x, y);
        if (hovered == null || !hovered.hasStack() || hovered.getStack().getItem() instanceof BundleItem) return false;
        int group = group(screen, hovered);
        if (group < 0) return false;
        ItemStack stack = hovered.getStack();
        if (amount < 0) {
            // tylko sloty, do których da się odłożyć resztę (czyli nie wynik craftingu)
            if (!hovered.canInsert(stack)) return true;
            Slot target = null;
            for (Slot s : screen.getScreenHandler().slots) {
                int g = group(screen, s);
                if (g < 0 || g == group || !s.canInsert(stack)) continue;
                if (s.hasStack() && ItemStack.areItemsAndComponentsEqual(s.getStack(), stack)
                        && s.getStack().getCount() < s.getMaxItemCount(stack)) {
                    target = s;
                    break;
                }
                if (!s.hasStack() && target == null) target = s;
            }
            if (target != null) moveOne(screen, hovered, target);
        } else if (hovered.canInsert(stack) && stack.getCount() < hovered.getMaxItemCount(stack)) {
            for (Slot s : screen.getScreenHandler().slots) {
                int g = group(screen, s);
                if (g >= 0 && g != group && s.hasStack() && s.canInsert(s.getStack())
                        && ItemStack.areItemsAndComponentsEqual(s.getStack(), stack)) {
                    moveOne(screen, s, hovered);
                    break;
                }
            }
        }
        return true;
    }

    // 0 = pojemnik, 1 = plecak, 2 = hotbar w zwykłym ekwipunku, -1 = pomijany
    private static int group(HandledScreen<?> screen, Slot s) {
        boolean own = screen.getScreenHandler() instanceof PlayerScreenHandler;
        if (s.inventory instanceof PlayerInventory) {
            if (s.getIndex() >= 36) return -1;
            return own && s.getIndex() < 9 ? 2 : 1;
        }
        return own ? -1 : 0;
    }

    private static void moveOne(HandledScreen<?> screen, Slot from, Slot to) {
        HandledScreenAccessor access = (HandledScreenAccessor) screen;
        access.vm$click(from, from.id, 0, SlotActionType.PICKUP);
        access.vm$click(to, to.id, 1, SlotActionType.PICKUP);
        access.vm$click(from, from.id, 0, SlotActionType.PICKUP);
    }
}
