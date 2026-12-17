package faygolover.rpfixes.s5;

import faygolover.rpfixes.FixesConfig;
import faygolover.rpfixes.FixesNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Визуальные правила сервера S5, принудительно синхронизируемые сервером с клиентом ({@link FixesNet.S5ClientRules}):
 * скрытие обводки служебных блоков (барьер, push_zone) в выживании/приключении, скрытие прицела (с опцией в креативе),
 * частиц зелий, свечения зачарований и флагов чистой невидимости.
 * <p>
 * На сервере действуют значения серверного {@code rpfixes-common.toml} — игрок не может выключить их ресурспаками или
 * правкой своего локального конфига. В одиночной игре (или на сервере без RP Fixes) используются локальные значения.
 */
public final class S5VisualRules {
    private S5VisualRules() {}

    private static volatile FixesNet.S5ClientRules serverRules;
    private static volatile Set<ResourceLocation> cachedOutlineBlocks;
    private static volatile List<? extends String> cachedConfigList;

    /** Применить снимок правил, присланный сервером (клиент). */
    public static void applyFromServer(FixesNet.S5ClientRules rules) {
        serverRules = rules;
        cachedOutlineBlocks = parseBlocks(rules.hideOutlineBlocks());
        cachedConfigList = null;
    }

    /** Сбросить серверные правила при выходе с сервера (клиент). */
    public static void reset() {
        serverRules = null;
        cachedOutlineBlocks = null;
        cachedConfigList = null;
    }

    public static boolean hideCrosshair() {
        FixesNet.S5ClientRules r = serverRules;
        return r != null ? r.hideCrosshair() : FixesConfig.HIDE_CROSSHAIR.get();
    }

    public static boolean showCrosshairInCreative() {
        FixesNet.S5ClientRules r = serverRules;
        return r != null ? r.showCrosshairInCreative() : FixesConfig.SHOW_CROSSHAIR_IN_CREATIVE.get();
    }

    public static boolean hidePotionParticles() {
        FixesNet.S5ClientRules r = serverRules;
        return r != null ? r.hidePotionParticles() : FixesConfig.HIDE_POTION_PARTICLES.get();
    }

    public static boolean hideEnchantGlint() {
        FixesNet.S5ClientRules r = serverRules;
        return r != null ? r.hideEnchantGlint() : FixesConfig.HIDE_ENCHANT_GLINT.get();
    }

    public static boolean cleanInvisibility() {
        FixesNet.S5ClientRules r = serverRules;
        return r != null ? r.cleanInvisibility() : FixesConfig.CLEAN_INVISIBILITY.get();
    }

    public static boolean cleanInvisibilityHideMobEquipment() {
        FixesNet.S5ClientRules r = serverRules;
        return r != null ? r.cleanInvisibilityHideMobEquipment() : FixesConfig.CLEAN_INVISIBILITY_HIDE_MOB_EQUIPMENT.get();
    }

    public static Set<ResourceLocation> hiddenOutlineBlocks() {
        FixesNet.S5ClientRules r = serverRules;
        if (r != null) {
            Set<ResourceLocation> set = cachedOutlineBlocks;
            if (set == null) {
                set = parseBlocks(r.hideOutlineBlocks());
                cachedOutlineBlocks = set;
            }
            return set;
        }
        List<? extends String> list = FixesConfig.HIDE_OUTLINE_BLOCKS.get();
        if (list != cachedConfigList || cachedOutlineBlocks == null) {
            cachedOutlineBlocks = parseBlocks(list);
            cachedConfigList = list;
        }
        return cachedOutlineBlocks;
    }

    private static Set<ResourceLocation> parseBlocks(List<? extends String> raw) {
        if (raw == null || raw.isEmpty()) return Set.of();
        Set<ResourceLocation> out = new HashSet<>(raw.size());
        for (String s : raw) {
            if (s == null || s.isBlank()) continue;
            ResourceLocation id = ResourceLocation.tryParse(s.trim());
            if (id != null) out.add(id);
        }
        return out.isEmpty() ? Set.of() : Set.copyOf(out);
    }

    /** Сервер: отправить правила вошедшему игроку. */
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            FixesNet.send(sp, FixesNet.S5ClientRules.fromConfig());
        }
    }

    /** Сервер: при перезагрузке конфига разослать обновлённые правила всем игрокам онлайн. */
    public static void onConfigReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() != FixesConfig.SPEC) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        FixesNet.S5ClientRules msg = FixesNet.S5ClientRules.fromConfig();
        server.execute(() -> {
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                FixesNet.send(sp, msg);
            }
        });
    }

    /** Клиентские обработчики (вынесены во вложенный класс, чтобы сервер не грузил клиентские классы). */
    public static final class Client {
        private Client() {}

        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            reset();
        }

        /** Скрыть обводку служебных блоков (барьер, push_zone и т.д.) в выживании и приключении. */
        public static void onRenderBlockHighlight(RenderHighlightEvent.Block event) {
            Set<ResourceLocation> hidden = hiddenOutlineBlocks();
            if (hidden.isEmpty()) return;
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || player.isCreative() || player.isSpectator() || mc.level == null) return;
            BlockState state = mc.level.getBlockState(event.getTarget().getBlockPos());
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
            if (id != null && hidden.contains(id)) {
                event.setCanceled(true);
            }
        }

        /** Скрыть прицел (крестик), кроме креатива/наблюдателя при show_crosshair_in_creative = true. */
        public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Pre event) {
            if (!event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) return;
            if (!hideCrosshair()) return;
            if (showCrosshairInCreative()) {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player != null && (player.isCreative() || player.isSpectator())) return;
            }
            event.setCanceled(true);
        }
    }
}
