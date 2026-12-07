package faygolover.rpfixes.s5;

import com.mojang.logging.LogUtils;
import faygolover.rpfixes.FixesConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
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
 * Голос Погибели (клиент). Слышит только тот, кто её держит: зовут только для своего игрока, чужим — обычные звуки
 * ружья от TaCZ. Играет своим выводом Java ({@code javax.sound}), мимо звукового движка Minecraft. Ор при стрельбе
 * идёт мимо громкости игры ({@code tacz_bane_yell_volume}), остальные фразы — с громкостью игры, как звуки ружей
 * TaCZ (общая × «Игроки»).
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
    private static final long STOP_MS = 220;
    private static final int FADE_FRAMES = (int) (RATE * 0.06f);
    private static final int CHUNK = 512;
    private static final int MAX_VOICES = 6;
    private static final int MAX_YELL_LAYERS = 4;
    private static final int EDGE_FADE = (int) (RATE * 0.015f);
    private static final int OVERLAP_MIN_FRAMES = (int) (RATE * 0.17f);
    private static final int OVERLAP_MAX_FRAMES = (int) (RATE * 0.27f);
    private static final int TAIL_TRIGGER_FRAMES = (int) (RATE * 0.09f);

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
        v.updateGain();
        ALL.add(v);
        Thread t = new Thread(v, "rpfixes-bane-" + kind);
        t.setDaemon(true);
        t.start();
        return v;
    }

    /** Каждый тик клиента: громкость (ползунки игры могли сдвинуть), пропавший говорящий — молчит. */
    static void tick() {
        if (ALL.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ALL.removeIf(v -> v.done);
        YELLS.values().removeIf(v -> v.done);
        for (Voice v : ALL) {
            Entity e = mc.level == null ? null : mc.level.getEntity(v.entityId);
            if (e == null) v.stop = true;          // говорящий пропал — замолчать
            else v.updateGain();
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
                float[] pcm = toMono44k(ais);
                if (YELL.equals(kind)) pcm = trimAndNormalize(pcm);
                if (pcm.length > 0) out.add(pcm);
            } catch (Exception ex) {
                LOG.warn("RP Fixes: голос Погибели, {}_{}.wav не прочитан: {}", kind, i, ex.toString());
            }
        }
        CLIPS.put(kind, out);
        return out;
    }

    /** Обрезать тишину по краям клипа ора, нормализовать громкость и смягчить края (15 мс), чтобы не было пауз и щелчков. */
    private static float[] trimAndNormalize(float[] src) {
        if (src.length == 0) return src;
        float peak = 0f;
        for (float v : src) peak = Math.max(peak, Math.abs(v));
        if (peak < 1e-4f) return new float[0];
        float thresh = peak * 0.12f;
        int start = 0;
        while (start < src.length && Math.abs(src[start]) < thresh) start++;
        int end = src.length - 1;
        while (end > start && Math.abs(src[end]) < thresh) end--;
        int len = end - start + 1;
        if (len < 100) return new float[0];
        float norm = 0.85f / peak;
        float[] out = new float[len];
        int fade = Math.min(EDGE_FADE, len / 4);
        for (int i = 0; i < len; i++) {
            float v = src[start + i] * norm;
            if (fade > 0) {
                if (i < fade) v *= i / (float) fade;
                else if (i >= len - fade) v *= (len - 1 - i) / (float) fade;
            }
            out[i] = v;
        }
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
        volatile float gain;

        Voice(int entityId, List<float[]> clips, boolean loop) {
            this.entityId = entityId;
            this.clips = clips;
            this.loop = loop;
        }

        /** Ор — мимо громкости игры; прочие фразы — как звуки ружей TaCZ (общая × «Игроки»). */
        void updateGain() {
            if (loop) {
                gain = FixesConfig.TACZ_BANE_YELL_VOLUME.get().floatValue();
                return;
            }
            Options o = Minecraft.getInstance().options;
            gain = o.getSoundSourceVolume(SoundSource.MASTER) * o.getSoundSourceVolume(SoundSource.PLAYERS);
        }

        private boolean silenced() {
            return stop || (loop && System.currentTimeMillis() - lastFire > STOP_MS);
        }

        private static final class Layer {
            final float[] clip;
            final float speed;
            float pos;

            Layer(float[] clip, float speed) {
                this.clip = clip;
                this.speed = speed;
            }

            float next() {
                int i = (int) pos;
                if (i >= clip.length) return 0f;
                float t = pos - i;
                float a = clip[i];
                float b = i + 1 < clip.length ? clip[i + 1] : 0f;
                pos += speed;
                return a + (b - a) * t;
            }

            boolean done() {
                return pos >= clip.length;
            }

            int remainingFrames() {
                return Math.max(0, (int) ((clip.length - pos) / speed));
            }
        }

        private Layer spawnLayer(int[] lastPick) {
            int pick = (int) (Math.random() * clips.size());
            if (clips.size() > 1 && pick == lastPick[0]) pick = (pick + 1) % clips.size();
            lastPick[0] = pick;
            float speed = 0.92f + (float) Math.random() * 0.20f;
            return new Layer(clips.get(pick), speed);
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
                float cur = gain;
                int[] last = {-1};
                int fadeLeft = -1;                  // кадров затухания осталось; -1 — не затухаем
                if (!loop) {
                    int pick = (int) (Math.random() * clips.size());
                    float[] clip = clips.get(pick);
                    int pos = 0;
                    while (pos < clip.length && fadeLeft != 0) {
                        if (fadeLeft < 0 && silenced()) fadeLeft = FADE_FRAMES;
                        int n = Math.min(CHUNK, clip.length - pos);
                        if (fadeLeft > 0) n = Math.min(n, fadeLeft);
                        float tg = gain;
                        for (int i = 0; i < n; i++) {
                            float k = (i + 1) / (float) n;
                            float s = clip[pos + i];
                            if (fadeLeft > 0) s *= (fadeLeft - i) / (float) FADE_FRAMES;
                            float v = s * (cur + (tg - cur) * k);
                            put(buf, i * 4, v);
                            put(buf, i * 4 + 2, v);
                        }
                        if (fadeLeft > 0) fadeLeft -= n;
                        cur = tg;
                        line.write(buf, 0, n * 4);
                        pos += n;
                    }
                } else {
                    // Многослойный непрерывный ор в духе The Bane (BL2): слои накладываются каждые ~0.17–0.27 с без пауз.
                    List<Layer> layers = new ArrayList<>(MAX_YELL_LAYERS);
                    layers.add(spawnLayer(last));
                    int untilNext = OVERLAP_MIN_FRAMES + (int) (Math.random() * (OVERLAP_MAX_FRAMES - OVERLAP_MIN_FRAMES));
                    while (fadeLeft != 0) {
                        if (fadeLeft < 0 && silenced()) fadeLeft = FADE_FRAMES;
                        if (fadeLeft < 0) {
                            int maxRem = 0;
                            for (Layer l : layers) maxRem = Math.max(maxRem, l.remainingFrames());
                            if (layers.isEmpty() || maxRem < TAIL_TRIGGER_FRAMES
                                    || (untilNext <= 0 && layers.size() < MAX_YELL_LAYERS)) {
                                layers.add(spawnLayer(last));
                                untilNext = OVERLAP_MIN_FRAMES + (int) (Math.random() * (OVERLAP_MAX_FRAMES - OVERLAP_MIN_FRAMES));
                            }
                        }
                        int n = fadeLeft > 0 ? Math.min(CHUNK, fadeLeft) : CHUNK;
                        float tg = gain;
                        for (int i = 0; i < n; i++) {
                            float sum = 0f;
                            for (int j = 0; j < layers.size(); j++) sum += layers.get(j).next();
                            float s = (float) Math.tanh(sum * 0.65f);
                            if (fadeLeft > 0) s *= (fadeLeft - i) / (float) FADE_FRAMES;
                            float k = (i + 1) / (float) n;
                            float v = s * (cur + (tg - cur) * k);
                            put(buf, i * 4, v);
                            put(buf, i * 4 + 2, v);
                        }
                        layers.removeIf(Layer::done);
                        untilNext -= n;
                        if (fadeLeft > 0) fadeLeft -= n;
                        cur = tg;
                        line.write(buf, 0, n * 4);
                    }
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
