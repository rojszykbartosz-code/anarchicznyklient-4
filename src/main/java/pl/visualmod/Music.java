package pl.visualmod;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libc.LibCStdlib;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

// odtwarzacz plików .mp3 i .ogg z folderu config/anarchiczny-muzyka
public class Music {
    public static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("anarchiczny-muzyka");
    public static List<Path> songs = new ArrayList<>();
    public static String track = "";
    public static boolean playing;
    public static float duration;
    private static int source, buffer, index = -1, request;

    public static void scan() {
        try {
            Files.createDirectories(DIR);
            try (Stream<Path> files = Files.list(DIR)) {
                songs = files.filter(p -> p.toString().toLowerCase().matches(".*\\.(mp3|ogg)$")).sorted().toList();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String name(Path p) {
        String n = p.getFileName().toString();
        return n.substring(0, n.length() - 4);
    }

    // dekodowanie w tle, OpenAL na wątku gry
    public static void play(int i) {
        if (songs.isEmpty()) return;
        index = Math.floorMod(i, songs.size());
        Path file = songs.get(index);
        int mine = ++request;
        stop();
        track = name(file);
        Thread thread = new Thread(() -> {
            try {
                boolean mp3 = file.toString().toLowerCase().endsWith(".mp3");
                Pcm pcm = mp3 ? decodeMp3(file) : decodeOgg(file);
                MinecraftClient.getInstance().execute(() -> {
                    if (mine == request) start(pcm.data(), pcm.channels(), pcm.rate());
                    if (mp3) MemoryUtil.memFree(pcm.data());
                    else LibCStdlib.free(pcm.data());
                });
            } catch (Exception e) {
                VisualMod.msg("Nie można odtworzyć " + name(file) + ": " + e.getMessage());
            }
        }, "vm-muzyka");
        thread.setDaemon(true);
        thread.start();
    }

    private record Pcm(ShortBuffer data, int channels, int rate) {}

    private static Pcm decodeOgg(Path file) throws Exception {
        byte[] bytes = Files.readAllBytes(file);
        ByteBuffer data = MemoryUtil.memAlloc(bytes.length);
        data.put(bytes).flip();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer channels = stack.mallocInt(1), rate = stack.mallocInt(1);
            ShortBuffer pcm = STBVorbis.stb_vorbis_decode_memory(data, channels, rate);
            if (pcm == null) throw new Exception("to nie jest Ogg Vorbis");
            return new Pcm(pcm, channels.get(0), rate.get(0));
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    private static Pcm decodeMp3(Path file) throws Exception {
        short[] all = new short[1 << 20];
        int length = 0, channels = 2, rate = 44100;
        try (InputStream in = new BufferedInputStream(Files.newInputStream(file))) {
            Bitstream stream = new Bitstream(in);
            Decoder decoder = new Decoder();
            Header header;
            while ((header = stream.readFrame()) != null) {
                SampleBuffer out = (SampleBuffer) decoder.decodeFrame(header, stream);
                int n = out.getBufferLength();
                // limit ok. 25 minut, żeby nie zapchać pamięci
                if (length + n > 1 << 27) break;
                if (length + n > all.length) all = java.util.Arrays.copyOf(all, all.length * 2);
                System.arraycopy(out.getBuffer(), 0, all, length, n);
                length += n;
                channels = out.getChannelCount();
                rate = out.getSampleFrequency();
                stream.closeFrame();
            }
        }
        if (length == 0) throw new Exception("pusty albo uszkodzony plik MP3");
        ShortBuffer data = MemoryUtil.memAllocShort(length);
        data.put(all, 0, length).flip();
        return new Pcm(data, channels, rate);
    }

    private static void start(ShortBuffer pcm, int channels, int rate) {
        source = AL10.alGenSources();
        buffer = AL10.alGenBuffers();
        AL10.alBufferData(buffer, channels == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16, pcm, rate);
        AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
        AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
        AL10.alSource3f(source, AL10.AL_POSITION, 0, 0, 0);
        AL10.alSourcef(source, AL10.AL_GAIN, Config.d.musicVolume / 100f);
        AL10.alSourcePlay(source);
        duration = pcm.limit() / (float) channels / rate;
        playing = true;
    }

    public static void stop() {
        if (source != 0 && AL10.alIsSource(source)) {
            AL10.alSourceStop(source);
            AL10.alDeleteSources(source);
            AL10.alDeleteBuffers(buffer);
        }
        source = 0;
        playing = false;
        duration = 0;
    }

    public static void toggle() {
        if (source == 0) {
            scan();
            play(Math.max(0, index));
            return;
        }
        if (playing) AL10.alSourcePause(source);
        else AL10.alSourcePlay(source);
        playing = !playing;
    }

    public static void next() {
        if (songs.isEmpty()) scan();
        int step = 1;
        if (Config.d.musicShuffle && songs.size() > 1) step = 1 + (int) (Math.random() * (songs.size() - 1));
        play(index + step);
    }

    public static void previous() {
        if (songs.isEmpty()) scan();
        play(index - 1);
    }

    public static void toggleShuffle() { Config.d.musicShuffle ^= true; }

    public static void volume(int change) {
        Config.d.musicVolume = Math.max(0, Math.min(100, Config.d.musicVolume + change));
        if (source != 0) AL10.alSourcef(source, AL10.AL_GAIN, Config.d.musicVolume / 100f);
    }

    public static float position() {
        return source == 0 ? 0 : AL10.alGetSourcef(source, AL11.AL_SEC_OFFSET);
    }

    public static void seek(float part) {
        if (source != 0) AL10.alSourcef(source, AL11.AL_SEC_OFFSET, Math.max(0, Math.min(0.99f, part)) * duration);
    }

    // po skończonej piosence włącza następną
    public static void tick() {
        if (source == 0 || !playing) return;
        if (!AL10.alIsSource(source)) stop();
        else if (AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) == AL10.AL_STOPPED) next();
    }
}
