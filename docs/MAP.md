# RP Fixes — карта

Версия на момент написания: 1.5.10 (26.11.2026). Факты по 107 классам и всем миксинам с их целями — `docs/INDEX.md`.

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
  `SbwSync`, `ZeroContactSync`, `FarmCharmSync`, `WalkersCooldownSync`, `BlockSyncOnChange`;
- **анимации и эмоции:** `EmoteFixes`, `EmoteStale`, `EmoteConfigRetry`, `LazyBends`, `CuffedEmotes`, `HmiAutoExclude`;
- **бэкенд Figura S5:** `FiguraLoginClient` (клиент) + `FiguraGameLogin` (сервер): вход без аккаунта Ely.by или Mojang через
  игровой сервер, аватары игроков с offline UUID;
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
| `fix` | логика заплаток чужих модов (27 классов), по одному классу на заплатку | класс с именем чужого мода или явления |
| `s5` | правила и вкус сервера S5 — не исправления ошибок, а решения сервера | `PaintingsGmOnly`, `EffortlessQuiet` (+ `EffortlessKeys`), `PlayerDebugLimits`, `LsoThermometerHud`, `TerralithIntro`, `PerkLocks`, `TaczMisfire`, `TaczNpcAim` |
| `compat` | мягкая связь с FL Render | `FlRenderCompat` |
| `mixin` | плагин: применять ли миксин | `RpFixesMixinPlugin` |
| `mixin.<мод>` | миксины, сгруппированные по чужому моду: `agoodplace`, `anomaly`, `bendy`, `breaching`, `butchery`, `carryon`, `clanginghowl`, `craftedcore`, `csaug`, `cuffed`, `cufflocks`, `customnpcs`, `debuglimits`, `effortless`, `emotecraft`, `exposure`, `farmandcharm`, `figura`, `glowsticks`, `ihs`, `mcreator`, `remorphed`, `saflashlight`, `salocks`, `saweapons`, `sbw`, `scpo`, `securitycraft`, `simpleradio`, `tacz`, `tacznpcs`, `terralith`, `tips`, `vanilla`, `walkers`, `weaponmaster`, `worldedit`, `zerocontact` | имя пакета = чужой мод |

## 4. Хочу добавить… — рецепты

1.7.14 · Decocraft 3.0.4-s5.2. Ключ `fixes.decocraft_animation_sync` в `rpfixes-common.toml` включён по умолчанию.
Общий миксин `mixin/decocraft/AnimatedTileEntityMixin` на сервере пропускает tick в двух состояниях покоя
автомата и колеса. При смене анимации сверяет итоговое имя после выбора any/any_other с предыдущим.
`fix/DecocraftAnimations` отправляет штатный пакет наблюдателям уже загруженного чанка. До привязки к миру
пакетов нет, первичный animName приходит в update tag. Клиентские часы и формат пакета сохранены.
При обновлении Decocraft проверить items.json, длины и правила animation_end обеих моделей, а также
точку вызова SimpleChannel.send. При выключенной настройке остаются обычный tick и исходный получатель ALL.

Клиентские заплатки 1.7.13 (обе включены по умолчанию, цели через `@Pseudo`):
- `journeymap_skin_keys` — `mixin/journeymap/IgnSkinMixin` меняет ключи get и обоих put в getImageFromUrl (6.0.6). Загрузка по исходному URL остаётся асинхронной.
- `fa_player_offhand` — `mixin/emf/OffhandMixin` и `fix/FaPlayerOffhand` для ASM в EMF 3.3.7. Два выражения FA+Player 1.1 проверяют ID предмета второй руки, совпадения только в посторонних NBT-тегах игнорируются. При недоступном API сохраняется штатный путь.

1.7.15 · замер живого сервера 19.12 (`Pack Audit/spark/2026-12-19-claude-live.md`), все три включены по умолчанию:
- `recipe_book_no_save` (сервер) — `mixin/vanilla/RecipeBookSaveMixin`: `ServerRecipeBook.toNbt` пишет только настройки книги
  и пустые `recipes`/`toBeDisplayed`. Все ~18 тыс. рецептов открывает Quark (Automatic Recipe Unlock) при каждом входе, поэтому
  хранить их не нужно; это было 96 % объёма playerdata и тик ~1 с при каждом автосохранении. Если Quark уберут или выключат
  модуль, а книга рецептов понадобится — выключить ключ.
- `tacz_no_preload_wait` (клиент) — `mixin/tacz/GunPackPreloadMixin`: в `ClientIndexManager.preloadExternalModels` (TaCZ 1.2.0)
  не ждать `join()` всех моделей после синхронизации ганпака при входе. Модели достраиваются в фоновом потоке TaCZ, рендер
  берёт готовые через `getIfReady`. Было: зависание клиента 15–35 с после входа.
- `exposure_stand_rotation_on_change` (сервер) — `mixin/exposure/CameraStandRotationMixin`: `CameraStandEntity.syncRotationToClientsIfNeeded`
  (Exposure 1.9.21) шлёт поворот только при изменении. Первичный поворот — штатно в `ServerEntityMixin.addPairing` самого Exposure.

1.7.16 · трафик блочных сущностей 18.12 (окно B: SA Decor 5 325 из 6 324 обновлений, ~4 МБ/мин):
- `sa_loot_refresh_dedup` (сервер) — `mixin/salocks/SaLootRefreshDedupMixin`: `DecorLootVisualRefresh.refresh` (SA Decor 1.0.3)
  пропускается, если хэш `getUpdateTag` + состояния блока тот же, что при прошлом вызове для этой блочной сущности.
  Причина: `DecorLootLockSyncEvents.tickNearbyLootRespawns` раз в 100 тиков на игрока для «видимых» лут-ящиков в радиусе 20
  зовёт refresh без условия (`respawned || shouldGenerateLootOnMark`), а refresh делает setChanged, обновление блока и прямой пакет
  всем в 64 блоках. Перекладка предметов игроком идёт через setChanged самого ящика и не затронута.

1.7.17 · рендер и тики игроков (аудит NBT 18.12, `Pack Audit/NBT-render-2026-12-18.md`):
- `geo_hands_skip` (обе стороны) — `mixin/scpo/ScpoHandAnimCopyMixin`, `mixin/cybernetic/CyberneticHandAnimCopyMixin`, логика
  `fix/GeoHandsSkip`: `ItemAnimationFactory.animatedItems` (SCP: Overtime 2.1, Cybernetic System 1.4.1) отменяется в начале,
  если фаза не START или ни в одной руке нет `GeoItem`. Мод копировал обе руки (`ItemStack.copy`) до этой проверки: до 80 копий
  в секунду на игрока на сторону, тяжело с книгой. С `GeoItem` в руке в START обработчик работает как был.

1.7.18 · `S5LiveSkins`: при входе новичку уходят скины только тех, кто онлайн, а остальным — скин новичка (раньше — все записи с запуска сервера); кулдаун `/skin refresh` чистится при выходе.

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

## 6. Связи

- От модов семейства не зависит. FL Render — мягко (`compat/FlRenderCompat`). RP Perks — по чертам
  (`s5/PerkLocks`), без его классов.
- Чужие моды — три десятка, все необязательны; jar для компиляции — в `libs/` (в git не идут).

## 7. Конфиги

`config/rpfixes-common.toml` — `FixesConfig` (тип COMMON): выключатель на каждую заплатку и её числа.
Осечка TaCZ (1.5.10): `tacz_misfire`, `tacz_misfire_chance`, `tacz_misfire_guns`, `tacz_single_load_guns`. Списки читает
и клиент (свой файл), поэтому значения по умолчанию совпадают с сервером S5. На живом
сервере действует файл сервера плюс слой S5 Packs; ключи не переименовывать.

- 1.7.0: Погибель — `tacz_bane_guns`, `tacz_bane_recoil_start`, `tacz_bane_yell`, `tacz_bane_yell_distance`,
  `tacz_bane_yell_volume` (все клиентские). Разгон точности — не здесь, а «нагрев» самого ружья в паке S5 Guns
  (`heat` + Lua `s5guns:bane_logic`); число выстрелов до нормы отдачи берётся оттуда же (`heat.max / heat.per_shot`).
  Голос — `assets/rpfixes/bane/{yell,reload,unequip,draw}_N.wav` в jar: фразы Погибели из Borderlands 2
  (`Play_VOCT_AnnoyingGun_Fire/Reloading/Unequip`, достаёт `S5 Guns/tools/bl2_bane_sounds.py`); `draw` в BL2 нет.
- 1.7.2: голос Погибели слышит только тот, кто её держит (чужие — обычные звуки MP5 от TaCZ). Ор мимо громкости игры,
  фразы перезарядки/убрал — с громкостью игры (общая × «Игроки», как ружья TaCZ). Ключ `tacz_bane_yell_distance` убран.
- 1.7.3: ор Погибели — до 4 наложенных слоёв без пауз (`BaneYell.spawnLayer`). Встроенный клиентский ресурспак
  `resources/resourcepacks/rpfixes_models` (3D-модель сигареты Tobacconist), подключается в `RpFixes`, если мод стоит.
- 1.7.4: `farm_and_charm_pet_bowl_last_food` — последняя порция корма не пропадает в миске (миксин `farmandcharm/PetBowlLastFoodMixin`).
  Сигарета во рту: вид `fixed` моделей `rpfixes_models` — фильтр (z = 16 модели) у рта, огонёк наружу; им же рисует рот
  Tobacconist (`MouthCurioLayer`) и рамка для предметов.
- 1.7.5: `weaponmaster_tacz_guns` (клиент) — стволы TaCZ из хотбара на теле через Weapon Master (`fix/WeaponMasterGuns`,
  миксины `mixin/weaponmaster`). Начало — положения авторов ружейных паков (`hotbar_show`, `offhand_show`), поверх — окно
  Weapon Master. Личные настройки по id ствола лежат у игрока в `config/weaponmaster_ydm-common.toml`, ключ `uniqueitems`:
  `tacz:ak47,x,y,z,rx,ry,rz,размер,слот` (сотые блока, градусы, проценты). Этот файл и есть пресет игрока.
- 1.7.6: `figura_game_login_host` (клиент: для какого бэкенда, пусто — выключено), `figura_login_bridge` (сервер: адрес скрипта
  входа `S5 Packs/panel/sculptor/s5figura_auth.py`, пусто — выключено).
- 1.7.7: `zerocontact_plate_rollback` — безопасный возврат бронеплиты/маски при снятии плитника/шлема (`fix/ZeroContactPlateRollback`, `mixin/zerocontact/PlateRollbackMixin`), убирает дюп при полном инвентаре.
- 1.7.8: `tacz_npc_body_aim`, `tacz_npc_aim_head`, `tacz_npc_aim_chest`, `tacz_npc_aim_abdomen`, `tacz_npc_aim_legs` — стрелки `TacZ: NPCs` целятся по частям тела на каждую очередь с проверкой укрытий (`s5/TaczNpcAim`, миксин `mixin/tacznpcs/AutoGunOperatorAimMixin`).
- 1.7.9: `zerocontact_concurrent_modules` (`mixin/zerocontact/SimpleModuleContainerMixin` — `HashMap` → `ConcurrentHashMap`, фикс CME в Netty), `securitycraft_bookshelf_strip_items` (`mixin/securitycraft/BookshelfSyncMixin` — убирает `Items` из `getUpdateTag()` укреплённой книжной полки), `securitycraft_reinforced_warning` (`fix/SecurityCraftTooltip` — красное предупреждение в лоре укреплённых блоков SecurityCraft).
- 1.7.10: серверные визуальные правила S5 (`s5/S5VisualRules`, пакет #3 `S5ClientRules`, протокол `FixesNet` поднят до `2`): `hide_outline_blocks` (по умолчанию `minecraft:barrier`, `push_zone:push_zone` — обводка скрыта в выживании/приключении), `hide_crosshair`, `show_crosshair_in_creative`, `hide_potion_particles` (`mixin/vanilla/LivingEntityParticlesMixin`), `hide_enchant_glint` (`mixin/vanilla/ItemStackGlintMixin`). Чистая замена `Better Invisibility` (`s5/CleanInvisibility`, `mixin/vanilla/EntityInvisibilityMixin`): `clean_invisibility`, `clean_invisibility_hide_mob_equipment` — полное скрытие невидимых игроков от обычных игроков (модель, броня, оружие, Curios, тень, ник, частицы), без агра мобов и без слёта эффекта; другие ГМы (`op 2` / креатив / наблюдатель) и сам игрок в F5 видят невидимого игрока полупрозрачным.
- 1.5.11: `tacz_no_casing_guns` (ружья без гильз TaCZ Tactical Breaching, миксин `breaching/NoCasingMixin`).
  Коллизия ХИС (`glowsticks.*NoCollisionMixin`) перенесена из клиентских миксинов в общие: на сервере коллизия была,
  игрока дёргало и замедляло.

## 8. Сеть

Свой канал `FixesNet` (с 1.5.4, протокол `2` с 1.7.10) — для заплаток, которым нужно сообщение между клиентом и сервером.
Пакеты: 0 `BowPose` (клиенту), 1 `FiguraLogin` (серверу), 2 `FiguraLoginReply` (клиенту), 3 `S5ClientRules` (клиенту).

Вход в Figura: клиент берёт у бэкенда номер входа → обычный `joinServer` не прошёл → `FiguraLogin` игровому серверу → сервер
шлёт `POST /confirm` (ник из соединения, номер) скрипту входа на 127.0.0.1 → `FiguraLoginReply` → Figura идёт за токеном.

## 9. Ловушки

- **Забыл ветку в `RpFixesMixinPlugin` — заплатка применится без проверки наличия мода** и Mixin будет ругаться
  на отсутствующий класс у тех, у кого мода нет.
- **Миксин с `require = 0` отключается молча**, если чужой мод обновился и цель исчезла: после обновления сборки
  проверять по логу, что заплатки на месте (план общего отчёта совместимости — `_family/refactor`, T8.4).
- **Заплатки привязаны к версиям чужих модов** (в описании класса обычно указано, к какой). Обновление мода в
  сборке — повод перечитать его заплатку.
- **Вход Figura привязан к Figura 0.1.6:** миксин целится в `AuthHandler.lambda$auth$0`, имя лямбды может смениться с версией.
  Там же две проверки `UUID.version() != 4` (`NetworkStuff.checkUUID`, `EntityUtils.checkInvalidPlayer`): без заплатки чужие
  аватары на offline-сервере не запрашиваются вообще.
- **Меню-терминал S5 чинится не здесь** (`Menu Concepts/fm/gen.py`).
- **Осечка TaCZ привязана к TaCZ 1.1.8:** события `GunReloadEvent`/`GunShootEvent`/`GunFireEvent`, флаг «шарик в
  стволе» и пакет `ServerMessageSound`. Ружью из списка нужен затвор `manual_action` (повторный взвод — штатный bolt) и
  ключ `jam` в `sounds` дисплея.
- **Погибель привязана к TaCZ 1.2.0:** «нагрев» ружья (`heat`, Lua `tick_heat`/`handle_shoot_heat`) появился в 1.2.
  Свой выстрел приходит как `GunFireEvent` на клиенте от самого TaCZ, чужой — из `ServerMessageGunFire` (тоже
  клиентский `GunFireEvent`); так же `GunReloadEvent` и `GunDrawEvent`. На этом держится голос у всех рядом. Толчок отдачи добавляется поверх отдачи TaCZ через
  `ViewportEvent.ComputeCameraAngles`, а не подменой её сплайнов.
- Классы MCreator-модов правятся двумя путями: здесь (логика отправки) и в `flperf` (`MCreatorTransformer`) — не дублировать.

## 10. Тесты

Игровых тестов нет. `python ../_family/family.py verify "RP Fixes"` — компиляция. Проверка — запуск сборки с
нужными модами (стенды `Pack Audit`).

## 11. Документы в docs/

| Файл | Состояние |
|---|---|
| `MAP.md`, `INDEX.md` | действуют |
| `scpo_ticks_2026-10-26.md` | действует: разбор процедур SCP: Overtime и что именно заглушено |

Замеры трафика и находки по сборке — `Pack Audit/` в рабочей папке.
