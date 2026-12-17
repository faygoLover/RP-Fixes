package faygolover.rpfixes;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Свой сетевой канал RP Fixes (с 1.5.4). Заходить можно и без RP Fixes на другой стороне: канал необязательный,
 * сервер шлёт только тем, у кого он есть.
 */
public final class FixesNet {
    private FixesNet() {}

    private static final String VERSION = "4";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(RpFixes.MODID, "main"))
            .networkProtocolVersion(() -> VERSION)
            .clientAcceptedVersions(NetworkRegistry.acceptMissingOr(VERSION))
            .serverAcceptedVersions(NetworkRegistry.acceptMissingOr(VERSION))
            .simpleChannel();

    public static void init() {
        CHANNEL.registerMessage(0, BowPose.class, BowPose::encode, BowPose::decode, BowPose::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, FiguraLogin.class, FiguraLogin::encode, FiguraLogin::decode, FiguraLogin::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(2, FiguraLoginReply.class, FiguraLoginReply::encode, FiguraLoginReply::decode, FiguraLoginReply::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(3, S5ClientRules.class, S5ClientRules::encode, S5ClientRules::decode, S5ClientRules::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(4, S5SkinUpdate.class, S5SkinUpdate::encode, S5SkinUpdate::decode, S5SkinUpdate::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(5, S5AuthChallenge.class, S5AuthChallenge::encode, S5AuthChallenge::decode, S5AuthChallenge::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(6, S5AuthSubmit.class, S5AuthSubmit::encode, S5AuthSubmit::decode, S5AuthSubmit::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(7, S5AuthResult.class, S5AuthResult::encode, S5AuthResult::decode, S5AuthResult::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    /** Figura: клиент просит сервер подтвердить вход на наш бэкенд ({@code fix/FiguraGameLogin}). */
    public record FiguraLogin(String loginId) {
        static void encode(FiguraLogin m, FriendlyByteBuf buf) {
            buf.writeUtf(m.loginId, 64);
        }

        static FiguraLogin decode(FriendlyByteBuf buf) {
            return new FiguraLogin(buf.readUtf(64));
        }

        static void handle(FiguraLogin m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer sp = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (sp != null) faygolover.rpfixes.fix.FiguraGameLogin.onRequest(sp, m.loginId);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Figura: ответ сервера на {@link FiguraLogin}. */
    public record FiguraLoginReply(String loginId, boolean ok) {
        static void encode(FiguraLoginReply m, FriendlyByteBuf buf) {
            buf.writeUtf(m.loginId, 64);
            buf.writeBoolean(m.ok);
        }

        static FiguraLoginReply decode(FriendlyByteBuf buf) {
            return new FiguraLoginReply(buf.readUtf(64), buf.readBoolean());
        }

        static void handle(FiguraLoginReply m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                if (FMLEnvironment.dist.isClient()) faygolover.rpfixes.fix.FiguraLoginClient.onReply(m.loginId, m.ok);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static boolean has(ServerPlayer sp) {
        return sp.connection != null && CHANNEL.isRemotePresent(sp.connection.connection);
    }

    public static void send(ServerPlayer to, Object msg) {
        if (has(to)) CHANNEL.send(PacketDistributor.PLAYER.with(() -> to), msg);
    }

    /** Survivor's Arsenal: игрок {@code entityId} натягивает (целится из) блочный лук или отпустил. */
    public record BowPose(int entityId, boolean active) {
        static void encode(BowPose m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.entityId);
            buf.writeBoolean(m.active);
        }

        static BowPose decode(FriendlyByteBuf buf) {
            return new BowPose(buf.readVarInt(), buf.readBoolean());
        }

        static void handle(BowPose m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                if (FMLEnvironment.dist.isClient()) faygolover.rpfixes.fix.SaWeaponPoses.setBow(m.entityId, m.active);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Правила S5: сервер присылает клиенту визуальные настройки, чтобы их нельзя было выключить локально. */
    public record S5ClientRules(
            boolean hideCrosshair,
            boolean showCrosshairInCreative,
            boolean hidePotionParticles,
            boolean hideEnchantGlint,
            boolean cleanInvisibility,
            boolean cleanInvisibilityHideMobEquipment,
            List<String> hideOutlineBlocks
    ) {
        public static S5ClientRules fromConfig() {
            List<String> blocks = new ArrayList<>();
            for (String s : FixesConfig.HIDE_OUTLINE_BLOCKS.get()) {
                if (s != null && !s.isBlank()) blocks.add(s.trim());
            }
            return new S5ClientRules(
                    FixesConfig.HIDE_CROSSHAIR.get(),
                    FixesConfig.SHOW_CROSSHAIR_IN_CREATIVE.get(),
                    FixesConfig.HIDE_POTION_PARTICLES.get(),
                    FixesConfig.HIDE_ENCHANT_GLINT.get(),
                    FixesConfig.CLEAN_INVISIBILITY.get(),
                    FixesConfig.CLEAN_INVISIBILITY_HIDE_MOB_EQUIPMENT.get(),
                    List.copyOf(blocks)
            );
        }

        static void encode(S5ClientRules m, FriendlyByteBuf buf) {
            buf.writeBoolean(m.hideCrosshair);
            buf.writeBoolean(m.showCrosshairInCreative);
            buf.writeBoolean(m.hidePotionParticles);
            buf.writeBoolean(m.hideEnchantGlint);
            buf.writeBoolean(m.cleanInvisibility);
            buf.writeBoolean(m.cleanInvisibilityHideMobEquipment);
            int n = Math.min(m.hideOutlineBlocks.size(), 256);
            buf.writeVarInt(n);
            for (int i = 0; i < n; i++) {
                buf.writeUtf(m.hideOutlineBlocks.get(i), 128);
            }
        }

        static S5ClientRules decode(FriendlyByteBuf buf) {
            boolean hideCrosshair = buf.readBoolean();
            boolean showCrosshairInCreative = buf.readBoolean();
            boolean hidePotionParticles = buf.readBoolean();
            boolean hideEnchantGlint = buf.readBoolean();
            boolean cleanInvisibility = buf.readBoolean();
            boolean cleanInvisibilityHideMobEquipment = buf.readBoolean();
            int n = Math.min(Math.max(buf.readVarInt(), 0), 256);
            List<String> blocks = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                blocks.add(buf.readUtf(128));
            }
            return new S5ClientRules(
                    hideCrosshair,
                    showCrosshairInCreative,
                    hidePotionParticles,
                    hideEnchantGlint,
                    cleanInvisibility,
                    cleanInvisibilityHideMobEquipment,
                    List.copyOf(blocks)
            );
        }

        static void handle(S5ClientRules m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                if (FMLEnvironment.dist.isClient()) faygolover.rpfixes.s5.S5VisualRules.applyFromServer(m);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Живые скины S5: сервер сообщает клиентам новый URL/sha256/модель скина игрока на лету. */
    public record S5SkinUpdate(UUID playerUuid, String skinUrl, String sha256, String model) {
        static void encode(S5SkinUpdate m, FriendlyByteBuf buf) {
            buf.writeUUID(m.playerUuid);
            buf.writeUtf(m.skinUrl != null ? m.skinUrl : "", 512);
            buf.writeUtf(m.sha256 != null ? m.sha256 : "", 64);
            buf.writeUtf(m.model != null ? m.model : "", 16);
        }

        static S5SkinUpdate decode(FriendlyByteBuf buf) {
            return new S5SkinUpdate(buf.readUUID(), buf.readUtf(512), buf.readUtf(64), buf.readUtf(16));
        }

        static void handle(S5SkinUpdate m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                if (FMLEnvironment.dist.isClient()) {
                    faygolover.rpfixes.s5.S5LiveSkins.Client.onUpdate(m.playerUuid, m.skinUrl, m.sha256, m.model);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** S5GameAuth: сервер просит клиента предъявить токен или показать окно входа departmentmc.ru. */
    public record S5AuthChallenge(boolean required, String message) {
        static void encode(S5AuthChallenge m, FriendlyByteBuf buf) {
            buf.writeBoolean(m.required);
            buf.writeUtf(m.message != null ? m.message : "", 256);
        }

        static S5AuthChallenge decode(FriendlyByteBuf buf) {
            return new S5AuthChallenge(buf.readBoolean(), buf.readUtf(256));
        }

        static void handle(S5AuthChallenge m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                if (FMLEnvironment.dist.isClient()) {
                    faygolover.rpfixes.s5.S5GameAuth.Client.onChallenge(m.required, m.message);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** S5GameAuth: клиент отправляет сохранённый токен или логин/пароль S5 на проверку серверу. */
    public record S5AuthSubmit(String token, String login, String password) {
        static void encode(S5AuthSubmit m, FriendlyByteBuf buf) {
            buf.writeUtf(m.token != null ? m.token : "", 256);
            buf.writeUtf(m.login != null ? m.login : "", 64);
            buf.writeUtf(m.password != null ? m.password : "", 128);
        }

        static S5AuthSubmit decode(FriendlyByteBuf buf) {
            return new S5AuthSubmit(buf.readUtf(256), buf.readUtf(64), buf.readUtf(128));
        }

        static void handle(S5AuthSubmit m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer sp = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (sp != null) faygolover.rpfixes.s5.S5GameAuth.onSubmit(sp, m.token, m.login, m.password);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** S5GameAuth: результат проверки входа (при успехе клиент сохраняет свежий токен). */
    public record S5AuthResult(boolean ok, String token, String message) {
        static void encode(S5AuthResult m, FriendlyByteBuf buf) {
            buf.writeBoolean(m.ok);
            buf.writeUtf(m.token != null ? m.token : "", 256);
            buf.writeUtf(m.message != null ? m.message : "", 256);
        }

        static S5AuthResult decode(FriendlyByteBuf buf) {
            return new S5AuthResult(buf.readBoolean(), buf.readUtf(256), buf.readUtf(256));
        }

        static void handle(S5AuthResult m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                if (FMLEnvironment.dist.isClient()) {
                    faygolover.rpfixes.s5.S5GameAuth.Client.onResult(m.ok, m.token, m.message);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
