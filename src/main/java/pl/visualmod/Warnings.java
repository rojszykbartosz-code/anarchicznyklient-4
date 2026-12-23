package pl.visualmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;

import java.util.ArrayList;
import java.util.List;

public class Warnings {
    private static int before, ticks;

    public static int percent(ItemStack s) {
        return (s.getMaxDamage() - s.getDamage()) * 100 / Math.max(1, s.getMaxDamage());
    }

    private static boolean watched(ItemStack s) {
        if (s.isOf(Items.ELYTRA)) return Config.d.warnElytra;
        if (s.isIn(ItemTags.PICKAXES)) return Config.d.warnPick;
        if (s.isIn(ItemTags.SWORDS)) return Config.d.warnSword;
        if (s.isIn(ItemTags.HEAD_ARMOR)) return Config.d.warnHelmet;
        if (s.isIn(ItemTags.CHEST_ARMOR)) return Config.d.warnChest;
        if (s.isIn(ItemTags.LEG_ARMOR)) return Config.d.warnLegs;
        if (s.isIn(ItemTags.FOOT_ARMOR)) return Config.d.warnBoots;
        return false;
    }

    // założona zbroja i to, co trzymasz w rękach
    public static List<ItemStack> damaged() {
        List<ItemStack> out = new ArrayList<>();
        var player = MinecraftClient.getInstance().player;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = player.getEquippedStack(slot);
            if (!s.isEmpty() && s.isDamageable() && percent(s) <= Config.d.warnPercent && watched(s)) out.add(s);
        }
        return out;
    }

    // dźwięk przy nowym ostrzeżeniu i potem co 10 sekund
    public static void tick(MinecraftClient mc) {
        int count = Config.d.warn ? damaged().size() : 0;
        ticks++;
        if (Config.d.warnSound && count > 0 && (count > before || ticks >= 200)) {
            Sounds.play("warn", 0.8f);
            ticks = 0;
        }
        before = count;
    }
}
