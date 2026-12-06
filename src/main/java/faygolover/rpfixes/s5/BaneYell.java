package faygolover.rpfixes.s5;

import com.mojang.logging.LogUtils;
import faygolover.rpfixes.FixesConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Голос Погибели (клиент). Играет мимо звукового движка Minecraft — своим выводом Java ({@code javax.sound}), поэтому
 * громкость игры и выключенный звук на него не действуют. Громкость падает с расстоянием до стрелка
 * ({@code tacz_bane_yell_distance}), сторона (лево/право) — по направлению на стрелка от камеры.
 *
 * <p>Фразы — WAV PCM 16 бит (любая частота, моно или стерео) в jar мода: {@code assets/rpfixes/bane/<вид>_1.wav},
 * {@code _2.wav}… по порядку до первого пропуска. Виды: {@code yell} — ор при стрельбе, {@code reload} — перезарядка,
 * {@code unequip} — убрал Погибель из рук, {@code draw} — достал (в BL2 такой фразы нет, файлов нет — молчит).
 * Сейчас лежат фразы Погибели из Borderlands 2 (события {@code Play_VOCT_AnnoyingGun_*}).
 *
 * <p>Ор: на стрелка один голос (свой поток), каждый выстрел его продлевает; без выстрелов {@value #STOP_MS} мс голос
 * быстро затихает — орёт только во время стрельбы. Кончилась фраза, а стрельба идёт — следующая случайная.
 * Разовая фраза играет до конца. Одновременно не больше {@value #MAX_VOICES} голосов.
 */
final class BaneYell {
    private BaneYell() {}

    static final String YELL = "yell", RELOAD = "reload", UNEQUIP = "unequip", DRAW = "draw";

    private static final Logger LOG = LogUtils.getLogger();
    private static final float RATE = 44100f;
    private static final long STOP_MS = 250;
    private static final int FADE_FRAMES = (int) (RATE * 0.06f);
    private static final int CHUNK = 512;
    private static final int MAX_VOICES = 6;

    /** Фразы по видам: моно, 44,1 кГц, -1..1. */
    private static final Map<String, List<float[]>> CLIPS = new HashMap<>();
    /** Ор — по стрелку. */
    private static final Map<Integer, Voice> YELLS = new ConcurrentHashMap<>();
    /** Все живые голоса (ор и разовые). */
    private static final List<Voice> ALL = new CopyOnWriteArrayList<>();

    /** Выстрел: начать или продлить ор стрелка. */
    static void fire(Entity shooter) {
        long now = System.currentTimeMillis();
        Voice v = YELLS.get(shooter.getId());
        if (v != null && !v.done) {
            v.lastFire = now;
            return;
        }
        v = start(shooter, YELL, true);
        if (v != null) {
            v.lastFire = now;
            YELLS.put(shooter.getId(), v);
        }
    }

    /** Разовая фраза вида kind у этого игрока. */
    static void say(Entity who, String kind) {
        start(who, kind, false);
    }

    private static Voice start(Entity who, String kind, boolean loop) {
        List<float[]> list = clips(kind);
        if (list.isEmpty()) return null;
        ALL.removeIf(x -> x.done);
        if (ALL.size() >= MAX_VOICES) return null;
        Voice v = new Voice(who.getId(), list, loop);
        v.updateGains(who);
        ALL.add(v);
        Thread t = new Thread(v, "rpfixes-bane-" + kind);
        t.setDaemon(true);
        t.start();
        return v;
    }

    /** Каждый тик клиента: громкость и сторона по текущему положению говорящих. */
    static void tick() {
        if (ALL.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ALL.removeIf(v -> v.done);
        YELLS.values().removeIf(v -> v.done);
        for (Voice v : ALL) {
            Entity e = mc.level == null ? null : mc.level.getEntity(v.entityId);
            if (e == null) v.stop = true;          // говорящий пропал — замолчать
            else v.updateGains(e);
        }
    }

    static void stopAll() {
        for (Voice v : ALL) v.stop = true;
        ALL.clear();
        YELLS.clear();
    }

    private static synchronized List<float[]> clips(String kind) {
        List<float[]> have = CLIPS.get(kind);
        if (have != null) return have;
        List<float[]> out = new ArrayList<>();
        for (int i = 1; i < 1000; i++) {
            InputStream in = BaneYell.class.getResourceAsStream("/assets/rpfixes/bane/" + kind + "_" + i + ".wav");
            if (in == null) break;
            try (AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(in))) {
                out.add(toMono44k(ais));
            } catch (Exception ex) {
                LOG.warn("RP Fixes: голос Погибели, {}_{}.wav не прочитан: {}", kind, i, ex.toString());
            }
        }
        CLIPS.put(kind, out);
        return out;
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
        final boolean loop;
        volatile long lastFire;
        volatile boolean stop;
        volatile boolean done;
        volatile float gainL, gainR;

        Voice(int entityId, List<float[]> clips, boolean loop) {
            this.entityId = entityId;
            this.clips = clips;
            this.loop = loop;
        }

        void updateGains(Entity e) {
            Camera cam = Minecraft.getInstance().gameRenderer.getMainCamera();
            Vec3 rel = e.getEyePosition().subtract(cam.getPosition());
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

        private boolean silenced() {
            return stop || (loop && System.currentTimeMillis() - lastFire > STOP_MS);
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
                        if (fadeLeft < 0 && silenced()) fadeLeft = FADE_FRAMES;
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
                    if (!loop || silenced()) break;     // разовая фраза кончилась, или ор: не стреляют
                }
                line.drain();
            } catch (Exception ex) {
                LOG.warn("RP Fixes: голос Погибели не играет: {}", ex.toString());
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
