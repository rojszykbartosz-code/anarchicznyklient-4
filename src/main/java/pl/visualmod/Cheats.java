package pl.visualmod;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.List;

public class Cheats {
    public record Storage(BlockPos pos, int color) {}

    public static final List<Storage> STORAGE = new ArrayList<>();
    // te nie zapisują się po wyłączeniu gry
    public static boolean killAura, scaffold, autoWalk;
    private static boolean walked;
    private static Object world;
    private static int ticks;
    public static int repairPause; // tyle ticków kopanie czeka na naprawę
    private static long repairSent;

    public static void tick(MinecraftClient mc) {
        if (mc.world != world) {
            world = mc.world;
            killAura = scaffold = autoWalk = false;
            AutoBase.stop(mc, null);
            STORAGE.clear();
        }
        ticks++;
        if (ticks % 20 == 0 || !Config.d.storageEsp) storage(mc);
        if (autoWalk) {
            mc.options.forwardKey.setPressed(true);
            walked = true;
        } else if (walked) {
            mc.options.forwardKey.setPressed(false);
            walked = false;
        }
        // klikanie w ekwipunku tylko bez otwartych okien
        if (mc.currentScreen == null && mc.player.currentScreenHandler == mc.player.playerScreenHandler
                && mc.player.currentScreenHandler.getCursorStack().isEmpty() && !mc.player.isSpectator()) {
            if (Config.d.autoTotem) totem(mc);
            if (Config.d.autoArmor && ticks % 5 == 0) armor(mc);
        }
        if (Config.d.autoTool && mc.options.attackKey.isPressed() && mc.crosshairTarget instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK) tool(mc, mc.world.getBlockState(hit.getBlockPos()));
        if (Freecam.active) {
            AutoBase.stop(mc, "wyłączony przez Freecam");
            return;
        }
        if (killAura) aura(mc);
        if (scaffold) scaffold(mc);
        if (Config.d.noFall) noFall(mc);
        if (Config.d.autoRepair && AutoBase.active) repair(mc);
        if (repairPause > 0) {
            repairPause--;
            mc.options.attackKey.setPressed(false);
            mc.options.forwardKey.setPressed(false);
            return;
        }
        AutoBase.tick(mc);
    }

    // serwer myśli, że stoisz na ziemi, więc nie nalicza upadku
    private static void noFall(MinecraftClient mc) {
        if (mc.player.fallDistance > 2.5f && !mc.player.isGliding()) {
            mc.player.networkHandler.sendPacket(
                    new PlayerMoveC2SPacket.OnGroundOnly(true, mc.player.horizontalCollision));
        }
    }

    private static void repair(MinecraftClient mc) {
        ItemStack pick = mc.player.getMainHandStack();
        if (!pick.isIn(ItemTags.PICKAXES) || pick.getMaxDamage() <= Config.d.repairAt) return;
        int left = pick.getMaxDamage() - pick.getDamage();
        if (left >= Config.d.repairAt) return;
        long now = System.currentTimeMillis();
        if (now - repairSent > 30_000) {
            repairSent = now;
            repairPause = 30; // 1,5 s z kilofem w ręce
            mc.player.networkHandler.sendChatCommand("repair");
        } else if (left < 15 && repairPause == 0) {
            // /repair nie zadziałało: lepiej stanąć niż stracić kilof
            AutoBase.stop(mc, "stop, kilof prawie zniszczony, /repair nie pomogło.");
        }
    }

    static void tool(MinecraftClient mc, BlockState state) {
        var inv = mc.player.getInventory();
        int best = inv.selectedSlot;
        float speed = inv.getStack(best).getMiningSpeedMultiplier(state);
        for (int i = 0; i < 9; i++) {
            float s = inv.getStack(i).getMiningSpeedMultiplier(state);
            if (s > speed) {
                best = i;
                speed = s;
            }
        }
        inv.selectedSlot = best;
    }

    private static void click(MinecraftClient mc, int slot, int button, SlotActionType type) {
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, slot, button, type, mc.player);
    }

    private static void totem(MinecraftClient mc) {
        if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        for (int i = 0; i < 36; i++) {
            if (!mc.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) continue;
            click(mc, i < 9 ? 36 + i : i, 40, SlotActionType.SWAP); // 40 = druga ręka
            return;
        }
    }

    private static double score(ItemStack s, EquipmentSlot slot) {
        var equip = s.get(DataComponentTypes.EQUIPPABLE);
        var mods = s.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (s.isEmpty() || equip == null || equip.slot() != slot || mods == null) return 0;
        double out = 0;
        for (var e : mods.modifiers()) {
            if (e.attribute().equals(EntityAttributes.ARMOR) || e.attribute().equals(EntityAttributes.ARMOR_TOUGHNESS)) {
                out += e.modifier().value();
            }
        }
        if (out > 0) out += s.getEnchantments().getSize() * 0.75;
        // prawie zniszczone przegrywa ze zdrowym
        return s.isDamageable() && Warnings.percent(s) <= 5 ? out * 0.1 : out;
    }

    private static void armor(MinecraftClient mc) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int a = 0; a < 4; a++) {
            ItemStack worn = mc.player.getEquippedStack(slots[a]);
            if (worn.isOf(Items.ELYTRA)) continue;
            double best = score(worn, slots[a]);
            int from = -1;
            for (int i = 0; i < 36; i++) {
                double v = score(mc.player.getInventory().getStack(i), slots[a]);
                if (v > best) {
                    best = v;
                    from = i;
                }
            }
            if (from < 0) continue;
            int slot = from < 9 ? 36 + from : from;
            click(mc, slot, 0, SlotActionType.PICKUP);
            click(mc, 5 + a, 0, SlotActionType.PICKUP);
            click(mc, slot, 0, SlotActionType.PICKUP);
            return;
        }
    }

    private static void aura(MinecraftClient mc) {
        if (mc.player.getAttackCooldownProgress(0) < 1 || mc.player.isUsingItem() || mc.currentScreen != null) return;
        LivingEntity target = null;
        double best = 9; // zasięg 3 bloki
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player || !(e instanceof LivingEntity living) || !living.isAlive()) continue;
            if (e instanceof PlayerEntity p ? !Config.d.players || Friends.is(p)
                    : !Config.d.mobs || !(e instanceof HostileEntity)) continue;
            double d = e.getBoundingBox().squaredMagnitude(mc.player.getEyePos());
            if (d < best && mc.player.canSee(e)) {
                best = d;
                target = living;
            }
        }
        if (target == null) return;
        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    private static void scaffold(MinecraftClient mc) {
        BlockPos under = mc.player.getBlockPos().down();
        if (!mc.world.getBlockState(under).isReplaceable()) return;
        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (!(inv.getStack(i).getItem() instanceof BlockItem item)
                    || !item.getBlock().getDefaultState().isFullCube(mc.world, under)) continue;
            for (Direction dir : Direction.values()) {
                BlockPos next = under.offset(dir);
                if (mc.world.getBlockState(next).isReplaceable()) continue;
                int old = inv.selectedSlot;
                inv.selectedSlot = i;
                Direction side = dir.getOpposite();
                Vec3d at = Vec3d.ofCenter(next).add(side.getOffsetX() * 0.5, side.getOffsetY() * 0.5,
                        side.getOffsetZ() * 0.5);
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, new BlockHitResult(at, side, next, false));
                mc.player.swingHand(Hand.MAIN_HAND);
                inv.selectedSlot = old;
                return;
            }
            return;
        }
    }

    // skrzynie, shulkery itd. w załadowanych chunkach (spawnery celowo pominięte)
    private static void storage(MinecraftClient mc) {
        STORAGE.clear();
        if (!Config.d.storageEsp) return;
        ChunkPos me = mc.player.getChunkPos();
        int r = mc.options.getViewDistance().getValue();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (!(mc.world.getChunkManager().getChunk(me.x + x, me.z + z, ChunkStatus.FULL, false)
                        instanceof WorldChunk chunk)) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    int color = be instanceof ShulkerBoxBlockEntity ? 0xFFFF55DD
                            : be instanceof EnderChestBlockEntity ? 0xFFAA55FF
                            : be instanceof ChestBlockEntity ? 0xFFFFAA22
                            : be instanceof BarrelBlockEntity ? 0xFFB07A45
                            : be instanceof HopperBlockEntity ? 0xFFAAAAAA : 0;
                    if (color != 0) STORAGE.add(new Storage(be.getPos(), color));
                }
            }
        }
    }
}
