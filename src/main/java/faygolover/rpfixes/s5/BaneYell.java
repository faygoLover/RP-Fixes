package faygolover.rpfixes.s5;

import com.mojang.logging.LogUtils;
import faygolover.rpfixes.FixesConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ор Погибели (клиент). Играет мимо звукового движка Minecraft — своим выводом Java ({@code javax.sound}), поэтому
 * громкость игры и выключенный звук на него не действуют. Громкость падает с расстоянием до стрелка
 * ({@code tacz_bane_yell_distance}), сторона (лево/право) — по направлению на стрелка от камеры.
 *
 * <p>Файлы: {@code assets/rpfixes/bane/yell_1.wav}, {@code yell_2.wav}… в jar мода (WAV PCM 16 бит, любая частота,
 * моно или стерео; читаются по порядку до первого пропуска). Нет файлов — тихо, одна строка в лог.
 *
 * <p>На каждого стрелка — один голос (свой поток). Каждый выстрел продлевает голос; без выстрелов {@value #STOP_MS} мс
 * голос быстро затихает и закрывается: орёт только во время стрельбы. Кончилась фраза, а стрельба идёт — следующая
 * случайная фраза. Одновременно не больше {@value #MAX_VOICES} голосов.
 */
final class BaneYell {
    private BaneYell() {}

    private static final Logger LOG = LogUtils.getLogger();
    private static final float RATE = 44100f;
    private static final long STOP_MS = 250;
    private static final int FADE_FRAMES = (int) (RATE * 0.06f);
    private static final int CHUNK = 512;
    private static final int MAX_VOICES = 4;

    /** Фраза: моно, 44,1 кГц, -1..1. */
    private static List<float[]> clips;
    private static final Map<Integer, Voice> VOICES = new ConcurrentHashMap<>();

    static void fire(LivingEntity shooter) {
        List<float[]> list = clips();
        if (list.isEmpty()) return;
        long now = System.currentTimeMillis();
        Voice v = VOICES.get(shooter.getId());
        if (v == null || v.done) {
            VOICES.values().removeIf(x -> x.done);
            if (VOICES.size() >= MAX_VOICES) return;
            v = new Voice(shooter.getId(), list);
            v.lastFire = now;
            v.updateGains(shooter);
            VOICES.put(shooter.getId(), v);
            Thread t = new Thread(v, "rpfixes-bane-yell");
            t.setDaemon(true);
            t.start();
        } else {
            v.lastFire = now;
        }
    }

    /** Каждый тик клиента: громкость и сторона по текущему положению стрелков. */
    static void tick() {
        if (VOICES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        VOICES.values().removeIf(v -> v.done);
        for (Voice v : VOICES.values()) {
            Entity e = mc.level == null ? null : mc.level.getEntity(v.entityId);
            if (e == null) v.lastFire = 0;          // стрелок пропал — замолчать
            else v.updateGains(e);
        }
    }

    static void stopAll() {
        for (Voice v : VOICES.values()) v.lastFire = 0;
        VOICES.clear();
    }

    private static synchronized List<float[]> clips() {
        if (clips != null) return clips;
        List<float[]> out = new ArrayList<>();
        for (int i = 1; i < 1000; i++) {
            InputStream in = BaneYell.class.getResourceAsStream("/assets/rpfixes/bane/yell_" + i + ".wav");
            if (in == null) break;
            try (AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(in))) {
                out.add(toMono44k(ais));
            } catch (Exception ex) {
                LOG.warn("RP Fixes: ор Погибели, yell_{}.wav не прочитан: {}", i, ex.toString());
            }
        }
        if (out.isEmpty()) LOG.info("RP Fixes: нет файлов ора Погибели (assets/rpfixes/bane/yell_N.wav) — орать нечем");
        clips = out;
        return clips;
    }

    /** WAV PCM 16 бит → моно float 44,1 кГц (линейная пересэмплировка). */
    private static float[] toMono44k(AudioInputStream ais) throws Exception {
        AudioFormat f = ais.getFormat();
        if (f.getEncoding() != AudioFormat.Encoding.PCM_SIGNED || f.getSampleSizeInBits() != 16)
            throw new IllegalArgumentException("нужен PCM 16 бит, а тут " + f);
        byte[] b = ais.readAllBytes();
        int ch = f.getChannels();
        int frames = b.length / (2 * ch);
        float[] mono = new float[frames];
        for (int i = 0; i < frames; i++) {
            float s = 0;
            for (int c = 0; c < ch; c++) {
                int k = (i * ch + c) * 2;
                int v = f.isBigEndian() ? (b[k] << 8) | (b[k + 1] & 0xff) : (b[k + 1] << 8) | (b[k] & 0xff);
                s += v / 32768f;
            }
            mono[i] = s / ch;
        }
        float rate = f.getSampleRate();
        if (Math.abs(rate - RATE) < 1f) return mono;
        int n = (int) ((long) frames * (long) RATE / (long) rate);
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            float src = i * rate / RATE;
            int a = (int) src;
            float t = src - a;
            float x = mono[Math.min(a, frames - 1)];
            float y = mono[Math.min(a + 1, frames - 1)];
            out[i] = x + (y - x) * t;
        }
        return out;
    }

    private static final class Voice implements Runnable {
        final int entityId;
        final List<float[]> clips;
        volatile long lastFire;
        volatile boolean done;
        volatile float gainL, gainR;

        Voice(int entityId, List<float[]> clips) {
            this.entityId = entityId;
            this.clips = clips;
        }

        void updateGains(Entity e) {
            Minecraft mc = Minecraft.getInstance();
            Camera cam = mc.gameRenderer.getMainCamera();
            Vec3 at = e.getEyePosition();
            Vec3 rel = at.subtract(cam.getPosition());
            double d = rel.length();
            double max = FixesConfig.TACZ_BANE_YELL_DISTANCE.get();
            float g = (float) (FixesConfig.TACZ_BANE_YELL_VOLUME.get() * Math.max(0.0, 1.0 - d / max));
            float pan = 0f;
            if (d > 1.0) {
                Vec3 left = new Vec3(cam.getLeftVector());
                pan = (float) Math.max(-1.0, Math.min(1.0, -rel.normalize().dot(left)));   // +1 — справа
            }
            gainL = g * (float) Math.min(1.0, Math.sqrt(1.0 - pan));
            gainR = g * (float) Math.min(1.0, Math.sqrt(1.0 + pan));
        }

        @Override
        public void run() {
            AudioFormat fmt = new AudioFormat(RATE, 16, 2, true, false);
            SourceDataLine line = null;
            try {
                line = AudioSystem.getSourceDataLine(fmt);
                line.open(fmt, CHUNK * 4 * 8);
                line.start();
                byte[] buf = new byte[CHUNK * 4];
                float curL = gainL, curR = gainR;
                int last = -1;
                int fadeLeft = -1;                  // кадров затухания осталось; -1 — не затухаем
                while (fadeLeft != 0) {
                    int pick = (int) (Math.random() * clips.size());
                    if (clips.size() > 1 && pick == last) pick = (pick + 1) % clips.size();
                    last = pick;
                    float[] clip = clips.get(pick);
                    int pos = 0;
                    while (pos < clip.length && fadeLeft != 0) {
                        if (fadeLeft < 0 && System.currentTimeMillis() - lastFire > STOP_MS) fadeLeft = FADE_FRAMES;
                        int n = Math.min(CHUNK, clip.length - pos);
                        if (fadeLeft > 0) n = Math.min(n, fadeLeft);
                        float tL = gainL, tR = gainR;
                        for (int i = 0; i < n; i++) {
                            float k = (i + 1) / (float) n;
                            float s = clip[pos + i];
                            if (fadeLeft > 0) s *= (fadeLeft - i) / (float) FADE_FRAMES;
                            put(buf, i * 4, s * (curL + (tL - curL) * k));
                            put(buf, i * 4 + 2, s * (curR + (tR - curR) * k));
                        }
                        if (fadeLeft > 0) fadeLeft -= n;
                        curL = tL;
                        curR = tR;
                        line.write(buf, 0, n * 4);
                        pos += n;
                    }
                    if (System.currentTimeMillis() - lastFire > STOP_MS) break;     // фраза кончилась и не стреляют
                }
                line.drain();
            } catch (Exception ex) {
                LOG.warn("RP Fixes: ор Погибели не играет: {}", ex.toString());
            } finally {
                if (line != null) line.close();
                done = true;
            }
        }

        private static void put(byte[] buf, int at, float v) {
            int s = Math.round(Math.max(-1f, Math.min(1f, v)) * 32767f);
            buf[at] = (byte) s;
            buf[at + 1] = (byte) (s >> 8);
        }
    }
}
