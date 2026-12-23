package pl.visualmod;

import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BaseFinder {
    private enum Kind { CONTAINER, SHULKER, HOPPER, CROP }

    private record Hit(BlockPos pos, Kind kind, int count) {}

    public record Base(BlockPos pos, String what, boolean storage) {}

    private static final int HOPPERS = 5, CROPS = 64;
    public static final List<Base> FOUND = new ArrayList<>();
    private static final Deque<ChunkPos> QUEUE = new ArrayDeque<>();
    private static final List<Hit> HITS = new ArrayList<>();
    private static final Set<String> ANNOUNCED = new HashSet<>();
    private static Object world;
    private static int wait;

    public static void clear() {
        FOUND.clear();
        ANNOUNCED.clear();
        QUEUE.clear();
        HITS.clear();
        wait = 0;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world != world) {
            world = mc.world;
            clear();
        }
        if (!Config.d.baseFinder) {
            FOUND.clear();
            QUEUE.clear();
            HITS.clear();
            return;
        }
        if (QUEUE.isEmpty()) {
            if (wait-- > 0) return;
            HITS.clear();
            ChunkPos me = mc.player.getChunkPos();
            int r = mc.options.getViewDistance().getValue();
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) QUEUE.add(new ChunkPos(me.x + x, me.z + z));
            }
        }
        // po kilka chunków na tick, żeby gra się nie zacinała
        for (int i = 0; i < 8 && !QUEUE.isEmpty(); i++) scan(mc, QUEUE.poll());
        if (QUEUE.isEmpty()) {
            cluster(mc);
            wait = 60;
        }
    }

    private static void scan(MinecraftClient mc, ChunkPos pos) {
        if (!(mc.world.getChunkManager().getChunk(pos.x, pos.z, ChunkStatus.FULL, false)
                instanceof WorldChunk chunk)) return;
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            Kind kind = null;
            if (be instanceof ShulkerBoxBlockEntity) kind = Kind.SHULKER;
            else if (be instanceof HopperBlockEntity) kind = Kind.HOPPER;
            else if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity
                    || be instanceof EnderChestBlockEntity) kind = Kind.CONTAINER;
            if (kind != null) HITS.add(new Hit(be.getPos(), kind, 1));
        }
        if (!Config.d.bfFarms) return;
        ChunkSection[] sections = chunk.getSectionArray();
        for (int s = 0; s < sections.length; s++) {
            ChunkSection section = sections[s];
            if (section.isEmpty() || !section.hasAny(BaseFinder::isCrop)) continue;
            int count = 0;
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        if (isCrop(section.getBlockState(x, y, z))) count++;
                    }
                }
            }
            int y = (chunk.getBottomSectionCoord() + s) * 16 + 8;
            HITS.add(new Hit(new BlockPos(pos.getStartX() + 8, y, pos.getStartZ() + 8), Kind.CROP, count));
        }
    }

    private static boolean isCrop(BlockState state) {
        return state.getBlock() instanceof CropBlock;
    }

    private static void cluster(MinecraftClient mc) {
        FOUND.clear();
        List<Hit> left = new ArrayList<>(HITS);
        double max = (double) Config.d.bfRadius * Config.d.bfRadius;
        while (!left.isEmpty()) {
            Hit first = left.get(0);
            int[] n = new int[Kind.values().length];
            long x = 0, y = 0, z = 0, total = 0;
            for (var it = left.iterator(); it.hasNext(); ) {
                Hit h = it.next();
                if (h.pos().getSquaredDistance(first.pos()) > max) continue;
                n[h.kind().ordinal()] += h.count();
                x += h.pos().getX();
                y += h.pos().getY();
                z += h.pos().getZ();
                total++;
                it.remove();
            }
            int containers = n[0] + n[1], shulkers = n[1], hoppers = n[2], crops = n[3];
            boolean storage = containers >= Config.d.bfMin;
            boolean shulker = Config.d.bfShulkers && shulkers > 0;
            boolean farm = Config.d.bfFarms && (hoppers >= HOPPERS || crops >= CROPS);
            if (!storage && !shulker && !farm) continue;

            List<String> what = new ArrayList<>();
            if (containers > 0) what.add("skrzynki: " + containers);
            if (shulkers > 0) what.add("shulkery: " + shulkers);
            if (hoppers > 0) what.add("leje: " + hoppers);
            if (crops >= CROPS) what.add("uprawy: " + crops);
            Base base = new Base(new BlockPos((int) (x / total), (int) (y / total), (int) (z / total)),
                    String.join(", ", what), storage || shulker);
            FOUND.add(base);
            announce(mc, base);
        }
    }

    // o tej samej okolicy informujemy tylko raz
    private static void announce(MinecraftClient mc, Base b) {
        BlockPos p = b.pos();
        for (String old : ANNOUNCED) {
            String[] s = old.split(" ");
            if (p.getSquaredDistance(Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2]))
                    < 64 * 64) return;
        }
        ANNOUNCED.add(p.getX() + " " + p.getY() + " " + p.getZ());
        VisualMod.msg("§aMożliwa baza: §f" + p.getX() + " " + p.getY() + " " + p.getZ() + " §7(" + b.what() + ")");
        Sounds.play("found", 0.8f);
    }

    public static void saveWaypoints() {
        for (Base b : FOUND) {
            BlockPos p = b.pos();
            Waypoints.add("Baza " + p.getX() + "," + p.getZ(), p);
        }
        if (FOUND.isEmpty()) VisualMod.msg("Nie ma czego zapisać.");
    }
}
