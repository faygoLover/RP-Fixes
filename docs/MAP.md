# RP Fixes — карта

Версия на момент написания: 1.7.18 (20.12.2026). 145 классов, 92 миксина (55 общих, 37 клиентских); факты по классам и
целям миксинов — `docs/INDEX.md`, история выпусков — `docs/CHANGELOG.md`.

## 1. Что делает и чего не делает

Заплатки **чужих** модов сборки сервера «Департамент S5» и правила этого сервера: утечки памяти, лишний сетевой
трафик (отправка «только при изменении» вместо каждого тика), конфликты анимаций, поломки входа на сервер,
поведение инструментов ведущего у игроков, мелкие исправления вида. Каждая заплатка — миксин в чужой класс плюс
выключатель в конфиге. Мод знает о трёх десятках чужих модов и работает при любом их составе.

За этим — не сюда:
- **свои моды чинятся в самих модах**, не здесь;
- производительность и защита сервера в целом — `flperf`; сетевые лимиты и соединение — `flnettweaks`;
- меню-терминал S5 — `Menu Concepts/fm/gen.py`, не миксины;
- переводы чужих модов — S5 Translations.

## 2. Как течёт работа

**Одна заплатка устроена так:**
1. миксин в пакете `mixin/<имя чужого мода>/` — только перехват и вызов;
2. логика — класс в `fix/` (чтобы миксин оставался тонким и логику можно было читать отдельно);
3. выключатель — поле в `FixesConfig` (`config/rpfixes-common.toml`), по умолчанию как нужно серверу S5;
4. миксин применяется, **только если чужой мод стоит**: `mixin/RpFixesMixinPlugin.shouldApplyMixin` смотрит на
   имя пакета миксина и проверяет наличие мода (`has("id мода")`);
5. все миксины перечислены в `resources/rpfixes.mixins.json`.

**Запуск.** `RpFixes` — вход: регистрирует конфиг, подписки заплаток без миксинов (события Forge), свой канал
`FixesNet`.

**Группы заплаток** (подробно — по описанию класса в `docs/INDEX.md`):
- **трафик «только при изменении»:** `McreatorSync`, `ScpoTicks` (SCP: Overtime), `CraftedCoreSync`, `CsAugSync`,
  `SbwSync`, `ZeroContactSync`, `FarmCharmSync`, `WalkersCooldownSync`, `BlockSyncOnChange`, `DecocraftAnimations`,
  SA Decor (`salocks/SaLootRefreshDedupMixin`), Exposure (`exposure/CameraStandRotationMixin`);
- **нагрузка сервера и клиента:** книга рецептов без сохранения (`vanilla/RecipeBookSaveMixin`), TaCZ без ожидания моделей
  (`tacz/GunPackPreloadMixin`), `GeoHandsSkip` (SCP: Overtime, Cybernetic System), `FaPlayerOffhand` (EMF), кеш скинов JourneyMap;
- **анимации и эмоции:** `EmoteFixes`, `EmoteStale`, `EmoteConfigRetry`, `LazyBends`, `CuffedEmotes`, `HmiAutoExclude`;
- **инфраструктура S5** (не заплатки; план — вынести в отдельный мод, `_notes/audit-2026-12-20-fixes-net-core.md`):
  - бэкенд Figura: `FiguraLoginClient` (клиент) + `FiguraGameLogin` (сервер) — вход без аккаунта Ely.by или Mojang через
    игровой сервер, аватары игроков с offline UUID;
  - живые скины `s5/S5LiveSkins` + `mixin/vanilla/AbstractClientPlayerSkinMixin`: панель s5panel по RCON зовёт
    `/s5skin reload|clear`, игрок — `/skin refresh` (опрос `/api/internal/skins`), клиент качает PNG и подменяет скин;
  - вход S5 при подключении `s5/S5LoginGate` + `s5/S5AuthCore` (миксины `vanilla/ServerLoginGateMixin`,
    `vanilla/ClientLoginQueryMixin`): токен из `config/s5_auth.json` → `/api/game/verify` панели, игрок ничего не вводит;
    обязательность — ключ `s5_auth_required` (с 1.7.20; прежний `S5GameAuth` с окном и заморозкой удалён);
  - визуальные правила `s5/S5VisualRules` и чистая невидимость `s5/CleanInvisibility`;
- **вход на сервер и миры:** `AGoodPlaceTags`, `WorldEditLazyStates`;
- **правила сервера S5** (пакет `s5`): `PaintingsGmOnly`, `EffortlessQuiet` (+ `EffortlessKeys`), `PlayerDebugLimits`,
  `PerkLocks`, `LsoThermometerHud`, `TerralithIntro`, `TaczMisfire` (осечка и «один заряд» у ружей TaCZ из списков
  конфига — пневматика пака `S5 Guns`), `TaczBane` + `BaneYell` (Погибель пака `S5 Guns`, только клиент: сильная
  отдача первых выстрелов очереди; голос — ор при стрельбе, фразы перезарядки и «убрал из рук» мимо громкости
  игры, своим выводом `javax.sound`), `TaczNpcAim` (выбор зоны тела при стрельбе мобов `TacZ: NPCs` вместо 100 % в глаза);
- **вид и интерфейс:** `FiguraInventoryScissor`, `CarryOnHand`, `AnomalyPostEffect`,
  фонарь Survivor's Arsenal (`mixin/saflashlight`, с FL Render — `compat/FlRenderCompat`), `SaWeaponPoses`.

## 3. Карта пакетов

| Пакет | За что отвечает | С чего начать читать |
|---|---|---|
| `rpfixes` | вход, конфиг, свой канал | `RpFixes`, `FixesConfig`, `FixesNet` |
| `fix` | логика заплаток чужих модов, по одному классу на заплатку | класс с именем чужого мода или явления |
| `s5` | правила и вкус сервера S5 — не исправления ошибок, а решения сервера; здесь же инфраструктура S5 (авторизация, скины) | `S5LoginGate` + `S5AuthCore`, `S5LiveSkins`, `S5VisualRules`, `CleanInvisibility`, `PaintingsGmOnly`, `EffortlessQuiet` (+ `EffortlessKeys`), `PlayerDebugLimits`, `LsoThermometerHud`, `TerralithIntro`, `PerkLocks`, `TaczMisfire`, `TaczNpcAim` |
| `compat` | мягкая связь с FL Render | `FlRenderCompat` |
| `mixin` | плагин: применять ли миксин | `RpFixesMixinPlugin` |
| `mixin.<мод>` | миксины, сгруппированные по чужому моду: `agoodplace`, `anomaly`, `bendy`, `breaching`, `butchery`, `carryon`, `clanginghowl`, `craftedcore`, `csaug`, `cuffed`, `cufflocks`, `customnpcs`, `cybernetic`, `debuglimits`, `decocraft`, `effortless`, `emf`, `emotecraft`, `exposure`, `farmandcharm`, `figura`, `glowsticks`, `ihs`, `journeymap`, `mcreator`, `remorphed`, `saflashlight`, `salocks`, `saweapons`, `sbw`, `scpo`, `securitycraft`, `simpleradio`, `tacz`, `tacznpcs`, `terralith`, `tips`, `vanilla`, `walkers`, `weaponmaster`, `worldedit`, `zerocontact` | имя пакета = чужой мод |

## 4. Хочу добавить… — рецепты

| Что | Где | Образец | Не забыть |
|---|---|---|---|
| заплатку чужого мода | 1) миксин в `mixin/<мод>/` (новый мод — новый пакет); 2) логика в `fix/<Имя>`; 3) выключатель в `FixesConfig`; 4) строка в `rpfixes.mixins.json`; 5) **ветка в `RpFixesMixinPlugin`** для нового пакета; 6) jar чужого мода в `libs/` и `compileOnly` в `build.gradle` | `mixin/farmandcharm` + `fix/FarmCharmSync` | чужой класс — `remap = false`; по возможности `require = 0`, чтобы обновление чужого мода не роняло запуск; проверить на версии мода из сборки |
| заплатку без миксина (по событию Forge) | класс в `fix/` (правило сервера — в `s5/`) + подписка в `RpFixes` | `s5/PaintingsGmOnly` | выключатель в `FixesConfig` |
| правило сервера S5 | логика — класс в `s5/`; миксин, если нужен, — в `mixin/<мод>/`, как у заплаток; выключатель в `FixesConfig` | `s5/PlayerDebugLimits` + `mixin/debuglimits` | ключи конфига не менять |
| пакет клиенту или серверу | `FixesNet`, в конец | — | — |
| связь с модом семейства | мягко, вложенным классом при `isLoaded` | `compat/FlRenderCompat` | не отражением |

## 5. Данные

Мод почти ничего не хранит ни у игрока, ни в мире. Исключение — флаг `RpfMisfire` в NBT ружья TaCZ (`s5/TaczMisfire`):
«следующий выстрел — осечка», бросается при заряжании. Состояние заплаток («что уже отправлено игроку») — в памяти,
сбрасывается на выходе игрока.

Файлы у игрока: `config/s5_auth.json` — токен входа S5 (кладёт панель: персональный архив сборки или `s5-link.bat`; `S5LoginGate` читает и при обмене перезаписывает поле `token`); `config/weaponmaster_ydm-common.toml`, ключ
`uniqueitems` — личные положения стволов TaCZ на теле (`tacz:ak47,x,y,z,rx,ry,rz,размер,слот`), это и есть пресет игрока
(`fix/WeaponMasterGuns`). В памяти сервера на сессию: текущие скины S5 (`S5LiveSkins.ACTIVE`).

## 6. Связи

- От модов семейства не зависит. FL Render — мягко (`compat/FlRenderCompat`). RP Perks — по чертам
  (`s5/PerkLocks`), без его классов.
- Чужие моды — три десятка, все необязательны; jar для компиляции — в `libs/` (в git не идут).

## 7. Конфиги

`config/rpfixes-common.toml` — `FixesConfig` (тип COMMON): выключатель на каждую заплатку и её числа.
Осечка TaCZ (1.5.10): `tacz_misfire`, `tacz_misfire_chance`, `tacz_misfire_guns`, `tacz_single_load_guns`. Списки читает
и клиент (свой файл), поэтому значения по умолчанию совпадают с сервером S5. На живом
сервере действует файл сервера плюс слой S5 Packs; ключи не переименовывать.

Ключи сгруппированы по заплаткам (имя ключа = имя заплатки, по умолчанию «как нужно серверу S5»). Отдельные группы:
- TaCZ: осечка (`tacz_misfire*`, `tacz_single_load_guns`), Погибель (`tacz_bane_*`, клиент), ружья без гильз
  (`tacz_no_casing_guns`), прицел NPC (`tacz_npc_body_aim`, `tacz_npc_aim_*`);
- визуальные правила S5 (`hide_outline_blocks`, `hide_crosshair`, `show_crosshair_in_creative`, `hide_potion_particles`,
  `hide_enchant_glint`, `clean_invisibility*`) — сервер присылает клиенту пакетом `S5ClientRules`;
- инфраструктура S5: `figura_game_login_host` (клиент), `figura_login_bridge` (сервер), `s5_skin_base_url`,
  `s5_panel_local_url`, `s5_auth_required` (по умолчанию false: проверка идёт, отказы только в логе; порядок включения — §9).

В каком выпуске какой ключ появился — `docs/CHANGELOG.md`.

## 8. Сеть

Свой канал `rpfixes:main` (`FixesNet`, с 1.5.4; протокол `4` с 1.7.11). Необязательный: клиент без мода заходит, сервер шлёт
только тем, у кого канал есть (`FixesNet.send`). Новый пакет — только в конец, номер = порядок регистрации; смена состава —
поднять `VERSION`.

| № | Пакет | Куда | Кто шлёт и зачем |
|---|---|---|---|
| 0 | `BowPose` | клиенту | `SaBowSync`: игрок натягивает блочный лук Survivor's Arsenal |
| 1 | `FiguraLogin` | серверу | `FiguraLoginClient`: подтвердить вход на бэкенд Figura |
| 2 | `FiguraLoginReply` | клиенту | `FiguraGameLogin`: ответ |
| 3 | `S5ClientRules` | клиенту | `S5VisualRules`: визуальные правила при входе и перезагрузке конфига |
| 4 | `S5SkinUpdate` | клиенту | `S5LiveSkins`: новый скин игрока (URL, sha256, модель; пусто — сброс) |
| 5 | `S5AuthChallenge` | клиенту | не используется с 1.7.20 (прежний вход в игре), оставлен ради протокола `4` |
| 6 | `S5AuthSubmit` | серверу | не используется с 1.7.20, входящие игнорируются |
| 7 | `S5AuthResult` | клиенту | не используется с 1.7.20 |

Вход в Figura: клиент берёт у бэкенда номер входа → обычный `joinServer` не прошёл → `FiguraLogin` игровому серверу → сервер
шлёт `POST /confirm` (ник из соединения, номер) скрипту входа на 127.0.0.1 → `FiguraLoginReply` → Figura идёт за токеном.

Скины: панель → RCON `/s5skin reload <uuid> <sha256> <model>` → `S5SkinUpdate` всем онлайн → клиент качает PNG
(`s5_skin_base_url`), регистрирует `DynamicTexture`. При входе новичку — скины онлайн-игроков, остальным — его скин (1.7.18).

Вход S5 (1.7.20) — не через канал, а запросом этапа входа (`ClientboundCustomQueryPacket` `rpfixes:s5auth`), пока
игрока ещё нет в мире. `ServerLoginGateMixin` отменяет `handleAcceptedLogin`, пока `S5LoginGate.hold` не решит:
1. запрос `TX_ASK` → клиент (`ClientLoginQueryMixin`) отвечает токеном из `config/s5_auth.json`; клиент без RP Fixes
   1.7.20 отвечает пустым пакетом (ваниль) → «обновите сборку»; нет ответа 10 с → кик;
2. сервер POST `/api/game/verify` (`s5_panel_local_url`): токен, ник, UUID (offline — из ника), IP игрока. Панель:
   учётка и лицензия активны, ник принадлежит учётке (новый — заявка администратору, `name_pending`), истёкший токен
   после входа на сайте меняет на новый;
3. новый токен уходит клиенту запросом `TX_STORE` (без ответа: ответ пришёл бы после перехода соединения в игру);
4. отказ — кик с текстом панели (`error`); панель недоступна — пускает, если тот же ник с тем же токеном проходил
   проверку за 12 ч (`S5AuthCore.Grace`, в памяти), иначе кик.
Пределы: на IP 3 одновременные проверки и 30 в минуту, всего 8 одновременных (`S5AuthCore.Limits`). При
`s5_auth_required = false` всё то же, но отказы только в логе («не прошёл бы»). Включение ключа посреди работы
отключает онлайн-игроков, не прошедших проверку при входе. Одиночная игра и LAN — без проверки.

HTTP из мода: `FiguraGameLogin` и `S5AuthCore.Panel` — `java.net.http.HttpClient` с таймаутами; `S5LiveSkins` — `HttpURLConnection` в общем
пуле `CompletableFuture`.

## 9. Ловушки

- **Забыл ветку в `RpFixesMixinPlugin` — заплатка применится без проверки наличия мода** и Mixin будет ругаться
  на отсутствующий класс у тех, у кого мода нет.
- **Миксин с `require = 0` отключается молча**, если чужой мод обновился и цель исчезла: после обновления сборки
  проверять по логу, что заплатки на месте (план общего отчёта совместимости — `_family/refactor`, T8.4).
- **Заплатки привязаны к версиям чужих модов** (в описании класса обычно указано, к какой). Обновление мода в
  сборке — повод перечитать его заплатку.
- **Figura + броня GeckoLib без костей (1.7.21, `figura.GeoArmorMissingBoneMixin`):** Figura рисует кости слота брони игрока с аватаром по очереди и передаёт отсутствующую в `renderRecursively(null)` — NPE у всех, кто видит игрока (Zero Contact: повязки, жилеты, разгрузки). Заплатка пропускает `bone == null`; нужна, пока Figura не проверяет кость сама.
- **Вход Figura привязан к Figura 0.1.6:** миксин целится в `AuthHandler.lambda$auth$0`, имя лямбды может смениться с версией.
  Там же две проверки `UUID.version() != 4` (`NetworkStuff.checkUUID`, `EntityUtils.checkInvalidPlayer`): без заплатки чужие
  аватары на offline-сервере не запрашиваются вообще.
- **Меню-терминал S5 чинится не здесь** (`Menu Concepts/fm/gen.py`).
- **`defaultRequire: 1`**: миксин без явного `require = 0` при изменённой цели роняет запуск игры (у 53 из 92 так).
  Новую заплатку на чужой мод — с `require = 0`, если без неё игра работает.
- **Порядок включения `s5_auth_required = true`:** сначала панель с проверкой ников (S5 Packs `71aa2ec` и новее) на CT100,
  потом сборка с RP Fixes 1.7.20+ у игроков, потом ключ. Перед включением посмотреть в логе сервера строки
  «S5 вход (не обязателен) … не прошёл бы» и разобрать заявки на ники в панели. Клиенты старше 1.7.20 после включения
  не войдут. Вход держится на `ServerLoginPacketListenerImpl.handleAcceptedLogin` и `handleCustomQueryPacket`
  (Forge 47) и `ClientHandshakePacketListenerImpl.handleCustomQuery` — при обновлении Forge проверить.
- Токен идёт по игровому соединению открыто, если не включён TLS flnettweaks. Пароль через игру не идёт вовсе.
- **Осечка TaCZ привязана к TaCZ 1.1.8:** события `GunReloadEvent`/`GunShootEvent`/`GunFireEvent`, флаг «шарик в
  стволе» и пакет `ServerMessageSound`. Ружью из списка нужен затвор `manual_action` (повторный взвод — штатный bolt) и
  ключ `jam` в `sounds` дисплея.
- **Погибель привязана к TaCZ 1.2.0:** «нагрев» ружья (`heat`, Lua `tick_heat`/`handle_shoot_heat`) появился в 1.2.
  Свой выстрел приходит как `GunFireEvent` на клиенте от самого TaCZ, чужой — из `ServerMessageGunFire` (тоже
  клиентский `GunFireEvent`); так же `GunReloadEvent` и `GunDrawEvent`. На этом держится голос у всех рядом. Толчок отдачи добавляется поверх отдачи TaCZ через
  `ViewportEvent.ComputeCameraAngles`, а не подменой её сплайнов.
- Классы MCreator-модов правятся двумя путями: здесь (логика отправки) и в `flperf` (`MCreatorTransformer`) — не дублировать.

## 10. Тесты

Игровых тестов нет. JUnit (`gradlew.bat test`, идёт и в `build`): `s5/S5AuthCoreTest` — вход S5 против заглушки
панели на `com.sun.net.httpserver`. Проверки панели — `S5 Packs/panel/test_s5auth_panel.py`.
`python ../_family/family.py verify "RP Fixes"` — компиляция. Проверка — запуск сборки с
нужными модами (стенды `Pack Audit`).

## 11. Документы в docs/

| Файл | Состояние |
|---|---|
| `MAP.md`, `INDEX.md` | действуют |
| `CHANGELOG.md` | действует: что менялось по выпускам (с 1.5.10; раньше — история Git) |
| `scpo_ticks_2026-10-26.md` | действует: разбор процедур SCP: Overtime и что именно заглушено |

Замеры трафика и находки по сборке — `Pack Audit/` в рабочей папке.
