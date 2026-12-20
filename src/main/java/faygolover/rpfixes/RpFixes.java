package faygolover.rpfixes;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * RP Fixes — заплатки чужих модов сборки (ревью 11.10, п. 8; раньше жили в RP Core). Ничего не требует: каждая
 * заплатка срабатывает, только если её мод установлен, и отключается в {@code config/rpfixes-common.toml}.
 * Утечки — на сервере, эмоции с Fresh Animations — на клиенте: ставить и туда, и туда.
 */
@Mod(RpFixes.MODID)
public class RpFixes {
    public static final String MODID = "rpfixes";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RpFixes() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, FixesConfig.SPEC);
        FixesNet.init();
        // Immersive Paintings: картины — только ГМу.
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.PaintingsGmOnly::onJoin);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.PaintingsGmOnly::onInteract);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.PaintingsGmOnly::onInteractSpecific);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.PaintingsGmOnly::onAttack);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.PaintingsGmOnly::onUseOnBlock);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.PaintingsGmOnly::onBreak);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.PerkLocks::onUseBlock);
        // Terralith: без рекламы в чате при первом запуске мира.
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.TerralithIntro::onServerStarted);
        // Правила S5: синхронизация визуальных настроек с сервером и чистая невидимость.
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5VisualRules::onPlayerLogin);
        net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus()
                .addListener(faygolover.rpfixes.s5.S5VisualRules::onConfigReload);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.CleanInvisibility::onChangeTarget);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.CleanInvisibility::onEffectAdded);
        // Живые скины S5: /skin refresh, /s5skin reload|clear и рассылка текущих скинов при входе.
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5LiveSkins::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5LiveSkins::onPlayerLogin);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5LiveSkins::onPlayerLogout);
        // Игровая авторизация S5 (Offline + Ely.by, проверка через s5panel /api/game/verify).
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5GameAuth::onPlayerLogin);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5GameAuth::onPlayerLogout);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5GameAuth::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5GameAuth::onInteract);
        // SCP: Overtime / CraftedCore / Walkers: меньше пакетов и команд каждый тик (классы грузятся только при своём моде).
        var mods = net.minecraftforge.fml.ModList.get();
        // Emotecraft: эмоция с потерянным «стопом» не висит у других вечно.
        if (mods.isLoaded("emotecraft")) MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.EmoteStale::onServerTick);
        // Cuffed: скованный по ногам снимает путы своим ключом.
        if (mods.isLoaded("cuffed")) MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.CuffedSelfKey::onRightClickItem);
        // Survivor's Arsenal: поза блочного лука для других — сервер рассылает «натягивает / нет».
        if (mods.isLoaded("sa_combat")) {
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.SaBowSync::onStartTracking);
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.SaBowSync::onLogout);
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.SaBowSync::onClone);
        }
        if (mods.isLoaded("scpo")) {
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.ScpoTicks::onJoin);
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.ScpoTicks::onLeave);
        }
        if (mods.isLoaded("craftedcore")) {
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.CraftedCoreSync::onLogin);
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.CraftedCoreSync::onLogout);
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.CraftedCoreSync::onRespawn);
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.CraftedCoreSync::onDimension);
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.CraftedCoreSync::onStartTracking);
        }
        // TaCZ: осечка и «один заряд» у ружей из списков конфига (пневматика пака S5 Guns), Погибель.
        if (mods.isLoaded("tacz")) {
            MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, false,
                    com.tacz.guns.api.event.common.GunReloadEvent.class, faygolover.rpfixes.s5.TaczMisfire::onReload);
            MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGH, false,
                    com.tacz.guns.api.event.common.GunShootEvent.class, faygolover.rpfixes.s5.TaczMisfire::onShoot);
            MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, false,
                    com.tacz.guns.api.event.common.GunFireEvent.class, faygolover.rpfixes.s5.TaczMisfire::onFire);
            // Погибель (S5 Guns): сильная отдача первых выстрелов, ор при стрельбе, фразы перезарядки и смены — только клиент.
            if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
                MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOW, false,
                        com.tacz.guns.api.event.common.GunFireEvent.class, faygolover.rpfixes.s5.TaczBane::onFire);
                MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, true,
                        com.tacz.guns.api.event.common.GunReloadEvent.class, faygolover.rpfixes.s5.TaczBane::onReload);
                MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false,
                        com.tacz.guns.api.event.common.GunDrawEvent.class, faygolover.rpfixes.s5.TaczBane::onDraw);
                MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.TaczBane::onCamera);
                MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.TaczBane::onClientTick);
                MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.TaczBane::onLogout);
            }
        }
        if (mods.isLoaded("walkers")) MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.WalkersCooldownSync::onDimension);
        // MCreator (SCP:O, Mekanism Explosives), [CS] Augmentations: память «последнего отправленного» сбрасывается при смене
        // измерения раньше, чем мод сам шлёт данные (HIGHEST).
        if (mods.isLoaded("scpo") || mods.isLoaded("mekanismexplosives"))
            MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, faygolover.rpfixes.fix.McreatorSync::onDimension);
        if (mods.isLoaded("csaugmentations"))
            MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, faygolover.rpfixes.fix.CsAugSync::onDimension);
        // Клиент: эмоции (player-animation-lib) поверх Fresh Animations (EMF).
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            var modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
            modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(faygolover.rpfixes.fix.EmoteFixes::init));
            // Переменные EMF для ресурспака S5 Player Animations (руки/сон/полёт без nbt(), раскладки глаз по скину).
            if (mods.isLoaded("entity_model_features"))
                modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(faygolover.rpfixes.fix.S5EmfVars::init));
            // LSO: термометр — элемент общего HUD RP Core (/rphud). Класс грузится только при обоих модах.
            modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) -> {
                if (net.minecraftforge.fml.ModList.get().isLoaded("rpcore") && net.minecraftforge.fml.ModList.get().isLoaded("legendarysurvivaloverhaul"))
                    faygolover.rpfixes.s5.LsoThermometerHud.init();
            });
            // Hold My Items: исключить предметы со своим видом в руке — когда все моды загружены.
            modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent e) -> e.enqueueWork(faygolover.rpfixes.fix.HmiAutoExclude::init));
            // Встроенный ресурспак поверх модов (3D-модель сигареты Tobacconist и др.).
            if (mods.isLoaded("tobacconistmod")) {
                modBus.addListener((net.minecraftforge.event.AddPackFindersEvent e) -> {
                    if (e.getPackType() != net.minecraft.server.packs.PackType.CLIENT_RESOURCES) return;
                    java.nio.file.Path path = net.minecraftforge.fml.ModList.get().getModFileById(MODID).getFile().findResource("resourcepacks/rpfixes_models");
                    net.minecraft.server.packs.repository.Pack pack = net.minecraft.server.packs.repository.Pack.readMetaAndCreate(
                            "builtin/rpfixes_models", net.minecraft.network.chat.Component.literal("S5: 3D-модели (RP Fixes)"), true,
                            id -> new net.minecraft.server.packs.PathPackResources(id, path, true),
                            net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                            net.minecraft.server.packs.repository.Pack.Position.TOP,
                            net.minecraft.server.packs.repository.PackSource.BUILT_IN);
                    if (pack != null) e.addRepositorySource(add -> add.accept(pack));
                });
            }
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.HmiAutoExclude::onClientTick);
            // Effortless Building: в сборке игрока без клавиш.
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.EffortlessKeys::onClientTick);
            // A Good Place: списки блоков — по приходу тегов, а не на входе (падал и обрывал вход для других модов).
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.AGoodPlaceTags::onTags);
            // Emotecraft: настройки серверу ещё раз, если флаг «сервер ведёт эмоции» после входа не пришёл.
            if (mods.isLoaded("emotecraft")) {
                MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.EmoteConfigRetry::onLogin);
                MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.EmoteConfigRetry::onLogout);
                MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.EmoteConfigRetry::onClientTick);
            }
            // Carry On: ноша от 1-го лица — раньше «Пустой руки» RP Core, которая отменяет событие руки.
            if (mods.isLoaded("carryon"))
                MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGH, false,
                        net.minecraftforge.client.event.RenderHandEvent.class, faygolover.rpfixes.fix.CarryOnHand::onRenderHand);
            // Survivor's Arsenal: поза лука других — по пакетам, сброс при выходе и смене мира.
            if (mods.isLoaded("sa_combat")) {
                MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> faygolover.rpfixes.fix.SaWeaponPoses.reset());
                MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.Clone e) -> faygolover.rpfixes.fix.SaWeaponPoses.reset());
            }
            // SecurityCraft: красное предупреждение в подсказке укреплённых блоков (используйте FL Tint).
            if (mods.isLoaded("securitycraft")) {
                MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.fix.SecurityCraftTooltip::onTooltip);
            }
            // Правила S5: скрытие обводки служебных блоков, прицела и невидимых игроков/мобов.
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5VisualRules.Client::onLogout);
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5LiveSkins.Client::onLogout);
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5GameAuth.Client::onLogout);
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5VisualRules.Client::onRenderBlockHighlight);
            MinecraftForge.EVENT_BUS.addListener(faygolover.rpfixes.s5.S5VisualRules.Client::onRenderGuiOverlay);
            MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, false,
                    net.minecraftforge.client.event.RenderLivingEvent.Pre.class, faygolover.rpfixes.s5.CleanInvisibility.Client::onRenderLivingPre);
        }
    }
}
