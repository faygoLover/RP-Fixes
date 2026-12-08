package faygolover.rpfixes.fix;

import com.minecraftserverzone.weaponmaster.itemlayers.RenderHelper;
import com.minecraftserverzone.weaponmaster.setup.configs.ConfigHolder;
import com.minecraftserverzone.weaponmaster.setup.events_on_client.ClientOnlyForgeSetup;
import com.minecraftserverzone.weaponmaster.setup.playerdata.IPlayerData;
import com.minecraftserverzone.weaponmaster.setup.playerdata.PlayerData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.resource.pojo.display.gun.LayerGunShow;
import com.tacz.guns.util.math.MathUtil;
import faygolover.rpfixes.FixesConfig;
import faygolover.rpfixes.RpFixes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Arrays;

/**
 * Weapon Master (YDM) 4.2.3 + TaCZ 1.2.0, клиент: стволы из хотбара видны на теле. Для Weapon Master все стволы TaCZ —
 * один предмет {@code modern_kinetic_gun}, поэтому сам он их не рисует и не различает.
 * <p>Начальное положение берётся у автора ствола ({@code hotbar_show}, {@code offhand_show} дисплея TaCZ), без него — по
 * типу: длинное на спине, пистолет на бедре. Нечётный слот — одна сторона, чётный — другая. Настройки Weapon Master
 * работают поверх: сдвиг слота считается от его значения по умолчанию, личная настройка предмета ищется по id ствола
 * ({@code tacz:ak47}), потом по имени без пака ({@code ak47}), потом по {@code modern_kinetic_gun}.
 */
public final class WeaponMasterGuns {
    private static final int SLOTS = 9;
    private static final String COMMON_NAME = "modern_kinetic_gun";
    private static final String[] DEFAULT_PART = {"body", "body", "rleg", "lleg", "rleg", "lleg", "body", "body", "rleg"};
    /** На сколько дальше от тела каждый следующий ствол на том же месте, в сотых блока. */
    private static final int LAYER_STEP = 8;

    // Отрисовка идёт в одном потоке: снимок хотбара того, кого рисуют сейчас.
    private static final ItemStack[] HOTBAR = new ItemStack[SLOTS];
    private static final String[] PART = new String[SLOTS];
    private static int selected;
    /** Отрисовка дала сбой (другая версия TaCZ или кривой пак): до перезапуска стволы на теле не показываем. */
    private static boolean broken;

    static {
        Arrays.fill(HOTBAR, ItemStack.EMPTY);
        Arrays.fill(PART, "body");
    }

    private WeaponMasterGuns() {}

    private record Place(Vector3f pos, Vector3f rotate, Vector3f scale) {
        static Place of(double x, double y, double z, float rx, float ry, float rz) {
            return new Place(new Vector3f((float) x, (float) y, (float) z), new Vector3f(rx, ry, rz), new Vector3f(0.5F));
        }

        static Place of(LayerGunShow s) {
            return new Place(s.getPos(), s.getRotate(), s.getScale());
        }
    }

    // Самые частые положения у авторов стволов нашей сборки: {нечётный слот, чётный слот}.
    private static final Place[] LONG = {Place.of(0, 19, 3, -180, 0, 120), Place.of(0, 19, 4, 0, 0, 60)};
    private static final Place[] SNIPER = {Place.of(-3, 22.5, 3, -180, 0, 120), Place.of(3, 22.5, 3.5, 0, 0, 60)};
    private static final Place[] PISTOL = {Place.of(4, 13, -1, -90, -35, 90), Place.of(-5, 13, -1, -90, -35, 90)};

    public static boolean isGun(ItemStack stack) {
        return stack != null && !stack.isEmpty() && isGun(stack.getItem());
    }

    public static boolean isGun(Item item) {
        return item instanceof IGun && !broken && enabled();
    }

    private static boolean enabled() {
        try {
            return FixesConfig.WEAPONMASTER_TACZ_GUNS.get();
        } catch (IllegalStateException notLoadedYet) {
            return true;
        }
    }

    /** Начало отрисовки игрока: запомнить его хотбар. У чужого игрока он есть только в данных Weapon Master. */
    public static void begin(Player player) {
        PlayerData data = player instanceof LocalPlayer ? null : ((IPlayerData) player).getPlayerData();
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = data == null ? player.getInventory().getItem(i) : data.inventory[i];
            HOTBAR[i] = s == null ? ItemStack.EMPTY : s;
        }
        selected = data == null ? player.getInventory().selected : data.selectedSlot;
    }

    /** Длинный ствол в «ножном» слоте вешается на спину, если игрок не менял крепление слота. */
    public static void attach(int slot, String[][] attachment) {
        if (slot < 0 || slot >= SLOTS || !isGun(HOTBAR[slot])) return;
        if (attachment[slot][1].equals(DEFAULT_PART[slot]) && !isPistol(HOTBAR[slot])) attachment[slot][1] = "body";
        PART[slot] = attachment[slot][1];
    }

    /** Прибавка к настройкам слота: положение ствола минус положение слота по умолчанию плюс личная настройка игрока. */
    public static int[] settings(ItemStack stack, int slot, String unique, int[] original) {
        if (slot < 0 || slot >= SLOTS || !isGun(stack)) return original;
        try {
            return gunSettings(stack, slot, unique);
        } catch (RuntimeException | LinkageError e) {
            fail(e);
            return original;
        }
    }

    private static int[] gunSettings(ItemStack stack, int slot, String unique) {
        int[] add = personal(stack, slot, unique);
        Vector3f p = place(stack, slot).pos();
        float[] pivot = pivot(PART[slot]);
        boolean pistol = isPistol(stack);
        int layer = layer(stack, slot, pistol) * LAYER_STEP;
        // Пистолеты расходятся от бедра наружу, длинные стволы — назад.
        float side = pistol ? Math.signum(-p.x) * layer : 0;
        float back = pistol ? 0 : layer;
        var cfg = ConfigHolder.COMMON;
        int i = slot * 3;
        add[0] += Math.round((-p.x - pivot[0]) / 16F * 100F + side) - cfg.positions[i].getDefault();
        add[1] += Math.round((24F - p.y - pivot[1]) / 16F * 100F) - cfg.positions[i + 1].getDefault();
        add[2] += Math.round(p.z / 16F * 100F + back) - cfg.positions[i + 2].getDefault();
        for (int a = 0; a < 3; a++) add[3 + a] -= cfg.rotations[i + a].getDefault();
        return add;
    }

    /** Нарисовать ствол вместо обычного предмета. @return true — это ствол, Weapon Master его не рисует. */
    public static boolean render(int slot, LivingEntity entity, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!isGun(stack)) return false;
        // Слот 9 здесь — левая рука: её ствол на теле не показываем, как и раньше.
        if (slot >= SLOTS) return true;
        pose.pushPose();
        try {
            Place place = place(stack, slot);
            // Снять то, что Weapon Master добавил перед обычным предметом: сдвиг 0,7 и поворот на 180.
            pose.mulPose(Axis.ZP.rotationDegrees(-180F));
            pose.translate(0F, -0.7F, 0F);
            Vector3f s = place.scale(), r = place.rotate();
            pose.scale(-s.x, -s.y, s.z);
            Quaternionf q = new Quaternionf();
            MathUtil.toQuaternion((float) Math.toRadians(r.x), (float) Math.toRadians(r.y), (float) Math.toRadians(r.z), q);
            pose.mulPose(q);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                    pose, buffers, entity.level(), entity.getId());
        } catch (RuntimeException | LinkageError e) {
            fail(e);
        } finally {
            pose.popPose();
        }
        return true;
    }

    /** Слот первого ствола хотбара, который сейчас не в руке и ещё без личной настройки; −1 — такого нет. */
    public static int suggestSlot(Player player) {
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (i == player.getInventory().selected || !isGun(s)) continue;
            if (line(gunId(s).toString(), i, ClientOnlyForgeSetup.uniqueItemDisplay) == null) return i;
        }
        return -1;
    }

    public static ResourceLocation gunId(ItemStack stack) {
        return IGun.getIGunOrNull(stack).getGunId(stack);
    }

    private static void fail(Throwable e) {
        broken = true;
        RpFixes.LOGGER.error("Стволы TaCZ на теле (Weapon Master) отключены до перезапуска", e);
    }

    private static int[] personal(ItemStack stack, int slot, String unique) {
        ResourceLocation id = gunId(stack);
        for (String name : new String[]{id.toString(), id.getPath(), COMMON_NAME}) {
            String line = line(name, slot, unique);
            if (line != null) return RenderHelper.getData(line);
        }
        return new int[7];
    }

    private static String line(String name, int slot, String unique) {
        if (unique == null || !unique.contains(name)) return null;
        for (String l : unique.split(" ")) {
            String[] d = l.split(",");
            if (d.length >= 9 && d[0].equals(name) && d[8].equals(String.valueOf(slot + 1))) return l;
        }
        return null;
    }

    private static Place place(ItemStack stack, int slot) {
        String type = type(stack);
        boolean pistol = "pistol".equals(type);
        boolean even = slot % 2 == 1;
        var display = TimelessAPI.getGunDisplay(stack).orElse(null);
        var hotbar = display == null ? null : display.getHotbarShow();
        if (hotbar != null && !hotbar.isEmpty()) {
            // У авторов «хотбар» — левое бедро, «левая рука» — правое: первый пистолет вешаем справа.
            boolean second = even != pistol;
            LayerGunShow show = second ? display.getOffhandShow() : hotbar.containsKey(0) ? hotbar.get(0) : hotbar.values().iterator().next();
            if (show != null) return Place.of(show);
        }
        Place[] set = pistol ? PISTOL : "sniper".equals(type) || "dmr".equals(type) ? SNIPER : LONG;
        return set[even ? 1 : 0];
    }

    /** Сколько стволов уже висит на этом же месте в слотах раньше. */
    private static int layer(ItemStack stack, int slot, boolean pistol) {
        int n = 0;
        for (int i = slot % 2; i < slot; i += 2) if (i != selected && isGun(HOTBAR[i]) && isPistol(HOTBAR[i]) == pistol) n++;
        return n;
    }

    private static boolean isPistol(ItemStack stack) {
        return "pistol".equals(type(stack));
    }

    private static String type(ItemStack stack) {
        return TimelessAPI.getCommonGunIndex(gunId(stack)).map(i -> i.getType()).orElse("");
    }

    /** Точка вращения части тела в покое: положение задано от тела, а рисуется от части, к которой прикреплён слот. */
    private static float[] pivot(String part) {
        return switch (part) {
            case "rarm" -> new float[]{-5F, 2F};
            case "larm" -> new float[]{5F, 2F};
            case "rleg" -> new float[]{-1.9F, 12F};
            case "lleg" -> new float[]{1.9F, 12F};
            default -> new float[]{0F, 0F};
        };
    }
}
