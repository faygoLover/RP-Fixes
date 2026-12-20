package faygolover.rpfixes.fix;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import faygolover.rpfixes.RpFixes;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;

/**
 * Переменные EMF для ресурспака «S5 Player Animations» (замена FA+Player + Expressions + JustExpressions).
 * <ul>
 * <li>Руки, сон, полёт — вместо nbt(): ETF ради одного поля сохранял рисуемого игрока в NBT целиком (инвентарь,
 *     Curios, capabilities) каждый кадр. Смысл тот же, что у ETF в 1.20.1: «id содержит слово».</li>
 * <li>{@code s5_eye1..24}, {@code s5_lash_v/h} — есть ли на скине пиксели раскладки глаз. Пак скрывает пустые группы:
 *     раньше все 24 раскладки рисовались кубиками на каждом игроке, видно было только непрозрачное.</li>
 * </ul>
 * Скин читается из видеопамяти один раз на объект текстуры (новый скин или {@code /skin refresh} — новый объект).
 * Зоны раскладок — в пикселях скина 64×64; для других размеров масштабируются по ширине.
 */
public final class S5EmfVars {
    private S5EmfVars() {}

    /** Зоны раскладок {x0, y0, x1, y1} на скине 64×64, по UV групп right_eyeN/left_eyeN из player.jem пака. */
    private static final int[][] EYES = {
            {4, 6, 8, 8}, {4, 4, 8, 6}, {4, 2, 8, 4}, {4, 0, 8, 2}, {24, 5, 28, 8}, {24, 2, 28, 5}, {28, 5, 32, 8}, {28, 2, 32, 5},
            {32, 4, 36, 8}, {32, 2, 40, 4}, {32, 0, 40, 2}, {2, 7, 4, 8}, {2, 5, 4, 6}, {2, 3, 4, 4}, {2, 1, 4, 2}, {36, 6, 40, 8},
            {0, 7, 2, 8}, {0, 6, 2, 7}, {0, 5, 2, 6}, {0, 4, 2, 5}, {0, 3, 2, 4}, {0, 2, 2, 3}, {0, 1, 2, 2}, {0, 0, 2, 1}};
    private static final int LASH_V = 24, LASH_H = 25;
    private static final int[][] LASHES = {{56, 1, 60, 3}, {56, 0, 60, 1}};

    /** Только поток рендера. -1 — текстура ещё пустая, спросить позже. */
    private static final Map<AbstractTexture, Integer> MASKS = new WeakHashMap<>();
    private static final Map<AbstractTexture, Long> RETRY = new WeakHashMap<>();
    private static Player lastPlayer;
    private static AbstractTexture lastTexture;
    private static int lastMask;

    public static void init() {
        try {
            Method reg = Class.forName("traben.entity_model_features.EMFAnimationApi").getMethod(
                    "registerSingletonAnimationVariable", String.class, String.class, String.class, BooleanSupplier.class);
            reg(reg, "s5_main_shield", "щит в основной руке", () -> hand(true, "shield"));
            reg(reg, "s5_off_shield", "щит во второй руке", () -> hand(false, "shield"));
            reg(reg, "s5_main_map", "карта в основной руке", () -> hand(true, "filled_map"));
            reg(reg, "s5_off_map", "карта во второй руке", () -> hand(false, "filled_map"));
            reg(reg, "s5_main_spear", "копьё в основной руке", () -> hand(true, "spear"));
            reg(reg, "s5_off_spear", "копьё во второй руке", () -> hand(false, "spear"));
            reg(reg, "s5_sleeping", "лежит в кровати", () -> {
                Player p = EmfPlayer.get();
                return p != null && p.isSleeping();
            });
            // У чужих игроков клиент полёт не знает (как и NBT, который смотрел ETF) — для них всегда false.
            reg(reg, "s5_flying", "летит (творческий)", () -> {
                Player p = EmfPlayer.get();
                return p != null && p.getAbilities().flying;
            });
            for (int i = 0; i < EYES.length; i++) {
                int bit = i;
                reg(reg, "s5_eye" + (i + 1), "на скине есть раскладка глаз " + (i + 1), () -> (mask() & 1 << bit) != 0);
            }
            reg(reg, "s5_lash_v", "на скине есть вертикальные ресницы", () -> (mask() & 1 << LASH_V) != 0);
            reg(reg, "s5_lash_h", "на скине есть горизонтальные ресницы", () -> (mask() & 1 << LASH_H) != 0);
        } catch (Throwable e) {
            RpFixes.LOGGER.warn("RP Fixes: переменные EMF для S5 Player Animations не зарегистрированы", e);
        }
    }

    private static void reg(Method m, String name, String text, BooleanSupplier value) throws Exception {
        m.invoke(null, RpFixes.MODID, name, text, value);
    }

    private static boolean hand(boolean main, String word) {
        Player p = EmfPlayer.get();
        if (p == null) return false;
        ItemStack stack = main ? p.getMainHandItem() : p.getOffhandItem();
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().contains(word);
    }

    /** Раскладки глаз на скине текущего игрока. Неизвестно (не игрок, скин не загружен) — все видны, как раньше. */
    private static int mask() {
        Player p = EmfPlayer.get();
        if (!(p instanceof AbstractClientPlayer cp)) return -1;
        AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(cp.getSkinTextureLocation(), null);
        if (tex == null) return -1;
        if (p == lastPlayer && tex == lastTexture) return lastMask;
        Integer known = MASKS.get(tex);
        int mask;
        if (known != null) {
            mask = known;
        } else {
            Long retry = RETRY.get(tex);
            if (retry != null && Util.getMillis() < retry) return -1;
            mask = scan(tex);
            if (mask == -1) RETRY.put(tex, Util.getMillis() + 2000);
            else MASKS.put(tex, mask);
        }
        lastPlayer = p;
        lastTexture = tex;
        lastMask = mask;
        return mask;
    }

    private static int scan(AbstractTexture tex) {
        if (!RenderSystem.isOnRenderThread()) return -1;
        GlStateManager._bindTexture(tex.getId());
        int w = GlStateManager._getTexLevelParameter(3553, 0, 4096), h = GlStateManager._getTexLevelParameter(3553, 0, 4097);
        if (w < 64 || h < 32 || w % 64 != 0) return -1;
        try (NativeImage img = new NativeImage(w, h, false)) {
            img.downloadTexture(0, false);
            int s = w / 64, mask = 0;
            for (int i = 0; i < EYES.length; i++) if (any(img, EYES[i], s)) mask |= 1 << i;
            if (any(img, LASHES[0], s)) mask |= 1 << LASH_V;
            if (any(img, LASHES[1], s)) mask |= 1 << LASH_H;
            return mask;
        } catch (RuntimeException e) {
            RpFixes.LOGGER.warn("RP Fixes: не удалось прочитать скин для раскладки глаз", e);
            return -1;
        }
    }

    private static boolean any(NativeImage img, int[] r, int s) {
        for (int y = r[1] * s; y < r[3] * s; y++)
            for (int x = r[0] * s; x < r[2] * s; x++)
                if ((img.getPixelRGBA(x, y) >>> 24) != 0) return true;
        return false;
    }
}
