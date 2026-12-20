# RP Fixes — что менялось

Перенесено из `MAP.md` 20.12.2026 (там было вперемешку в §4 и §7). Новое — сверху. Более раннее — `git log`.

## 1.7.20 (20.12.2026)

Вход S5 переделан (аудит 20.12, п. 1): проверка на этапе подключения, игрок в мире не появляется до ответа панели,
ничего не вводит. `S5LoginGate` + `S5AuthCore`, миксины `ServerLoginGateMixin` и `ClientLoginQueryMixin`. Без мода,
без ответа, без токена, отказ панели — кик с понятным текстом; пустой URL при `s5_auth_required` — вход закрыт;
панель недоступна — пускает подтверждённых за 12 ч. Свой `HttpClient` с таймаутами, пределы по IP. Истёкший токен
после входа на сайте панель меняет на новый, клиент сохраняет его сам. `S5GameAuth` (окно, заморозка) удалён, пакеты
5–7 канала оставлены пустыми (протокол `4` не менялся). JUnit `S5AuthCoreTest` (7) против заглушки панели. Нужна
панель S5 Packs `71aa2ec`+. Версия 1.7.19 была занята EMF-переменными и откачена (`75c45cc`).

## 1.7.18 (20.12.2026)

`S5LiveSkins`: при входе новичку уходят скины только онлайн-игроков, остальным — скин новичка (раньше — все записи
с запуска сервера); кулдаун `/skin refresh` чистится при выходе.

## 1.7.13 – 1.7.17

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

1.7.11 – 1.7.12 · инфраструктура S5: `S5LiveSkins` (`/skin refresh`, `/s5skin reload|clear`), `AbstractClientPlayerSkinMixin`,
`S5GameAuth` (окно входа, проверка через панель, с 1.7.12 передаёт `mc_uuid` и `mc_username`). Протокол `FixesNet` → `4`.

## До 1.7.10 (ключи конфига по выпускам)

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
