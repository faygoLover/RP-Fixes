# RP Fixes — указатель кода

Создано `python _family/tools/mapgen.py`, версия мода 1.7.23-1.20.1-forge.
**Руками не править**: пересоздаётся скриптом. Смысл, потоки работы и рецепты — в `docs/MAP.md`.
Разбор по шаблонам, без компиляции: необычно оформленная регистрация может отсутствовать в списках.

Всего: 150 файлов, 8110 строк Java.

## 1. Пакеты

| Пакет | Файлов | Строк |
|---|---:|---:|
| `faygolover.rpfixes` | 3 | 803 |
| `faygolover.rpfixes.compat` | 1 | 31 |
| `faygolover.rpfixes.fix` | 32 | 1986 |
| `faygolover.rpfixes.mixin` | 1 | 73 |
| `faygolover.rpfixes.mixin.agoodplace` | 1 | 25 |
| `faygolover.rpfixes.mixin.anomaly` | 1 | 20 |
| `faygolover.rpfixes.mixin.bendy` | 2 | 67 |
| `faygolover.rpfixes.mixin.breaching` | 2 | 104 |
| `faygolover.rpfixes.mixin.butchery` | 1 | 23 |
| `faygolover.rpfixes.mixin.carryon` | 1 | 32 |
| `faygolover.rpfixes.mixin.clanginghowl` | 2 | 59 |
| `faygolover.rpfixes.mixin.craftedcore` | 1 | 30 |
| `faygolover.rpfixes.mixin.csaug` | 1 | 80 |
| `faygolover.rpfixes.mixin.cuffed` | 2 | 44 |
| `faygolover.rpfixes.mixin.cufflocks` | 1 | 32 |
| `faygolover.rpfixes.mixin.customnpcs` | 2 | 85 |
| `faygolover.rpfixes.mixin.cybernetic` | 1 | 20 |
| `faygolover.rpfixes.mixin.debuglimits` | 5 | 92 |
| `faygolover.rpfixes.mixin.decocraft` | 1 | 54 |
| `faygolover.rpfixes.mixin.effortless` | 1 | 21 |
| `faygolover.rpfixes.mixin.emf` | 1 | 20 |
| `faygolover.rpfixes.mixin.emotecraft` | 3 | 100 |
| `faygolover.rpfixes.mixin.exposure` | 1 | 41 |
| `faygolover.rpfixes.mixin.farmandcharm` | 2 | 73 |
| `faygolover.rpfixes.mixin.figura` | 6 | 161 |
| `faygolover.rpfixes.mixin.glowsticks` | 4 | 91 |
| `faygolover.rpfixes.mixin.ihs` | 1 | 67 |
| `faygolover.rpfixes.mixin.journeymap` | 1 | 32 |
| `faygolover.rpfixes.mixin.mcreator` | 6 | 129 |
| `faygolover.rpfixes.mixin.remorphed` | 1 | 23 |
| `faygolover.rpfixes.mixin.saflashlight` | 3 | 130 |
| `faygolover.rpfixes.mixin.salocks` | 2 | 70 |
| `faygolover.rpfixes.mixin.saweapons` | 4 | 100 |
| `faygolover.rpfixes.mixin.sbw` | 1 | 33 |
| `faygolover.rpfixes.mixin.scpo` | 9 | 271 |
| `faygolover.rpfixes.mixin.securitycraft` | 3 | 101 |
| `faygolover.rpfixes.mixin.simpleradio` | 1 | 21 |
| `faygolover.rpfixes.mixin.tacz` | 1 | 28 |
| `faygolover.rpfixes.mixin.tacznpcs` | 1 | 40 |
| `faygolover.rpfixes.mixin.terralith` | 1 | 56 |
| `faygolover.rpfixes.mixin.tips` | 1 | 35 |
| `faygolover.rpfixes.mixin.vanilla` | 9 | 265 |
| `faygolover.rpfixes.mixin.walkers` | 1 | 18 |
| `faygolover.rpfixes.mixin.weaponmaster` | 3 | 155 |
| `faygolover.rpfixes.mixin.worldedit` | 2 | 48 |
| `faygolover.rpfixes.mixin.zerocontact` | 3 | 78 |
| `faygolover.rpfixes.s5` | 17 | 2243 |

## 2. Классы

### `faygolover.rpfixes`
- `FixesConfig`, 377 — Конфиг RP Fixes: config/rpfixes-common.toml.
- `FixesNet`, 266 — Свой сетевой канал RP Fixes (с 1.5.4).
- `RpFixes`, 160 — RP Fixes — заплатки чужих модов сборки (ревью 11.10, п.

### `faygolover.rpfixes.compat`
- `FlRenderCompat`, 31 — FL Render (необязательный): светит ли сейчас настоящий свет фонаря.

### `faygolover.rpfixes.fix`
- `AGoodPlaceTags`, 48 — A Good Place: списки блоков анимаций разбираются, когда клиент получил теги от сервера (на входе их ещё нет, см.
- `AnomalyPostEffect`, 26 — Anomaly Rephased (MCreator, PlayerCanSeeAnomalyProcedure): каждый тик игрока без своего эффекта «Тревога» снимает постэффект экрана — любой, не только свой phosphor.
- `BlockSyncOnChange`, 28 — Butchery, мясорубка: отпечаток последнего отправленного состояния блока (данные блока + состояние).
- `CarryOnHand`, 24 — Carry On, клиент: ношу от 1-го лица Carry On рисует в RenderHandEvent обычного приоритета, отменённое событие он не получает.
- `ClangingHowlClient`, 22 — Clanging Howl, клиент: «двигаюсь» серверу — только про себя, при смене и раз в 5 с на всякий случай.
- `CraftedCoreSync`, 84 — CraftedCore / Walkers (морфы): данные игрока уходят только при изменении, а не каждый тик.
- `CsAugSync`, 51 — [CS] Augmentations: пакет органов и модификаторы — только при изменении (см.
- `CuffedEmotes`, 47 — Эмоции (player-animation-lib: Emotecraft, RP Sports, Better Combat) на связанном игроке (Cuffed): анимация играет, но связанные части остаются как их держит Cuffed.
- `CuffedSelfKey`, 29 — Cuffed: ключ работает только по другому игроку, поэтому скованный по ногам не мог снять путы сам, хотя руки свободны.
- `DecocraftAnimations`, 27 — Decocraft 3.0.4-s5.2.
- `EmoteConfigRetry`, 44 — Emotecraft, клиент: свои настройки клиент шлёт серверу, только когда до него дошли оба события — вход (LoggingIn) и регистрация канала.
- `EmoteFixes`, 57 — Эмоции Emotecraft и анимации RP Sports (player-animation-lib) с Fresh Animations (Entity Model Features): обе стороны двигают модель игрока, и EMF перекладывает части поверх эмоции — персонаж садится «раком», заваливается набок (н…
- `EmoteStale`, 106 — Emotecraft, сервер: зацикленная эмоция (лечь, сесть) считается играющей, пока от игрока не придёт «стоп».
- `FaPlayerOffhand`, 66 — FA+Player 1.1, a_player_variables.jpm.
- `FarmCharmSync`, 32 — farm_and_charm: сытость животного — при смене и раз в 10 с, только тем, у кого загружен его чанк.
- `FiguraGameLogin`, 76 — Figura: вход на наш бэкенд через игровой сервер, сторона сервера (клиент — FiguraLoginClient).
- `FiguraInventoryScissor`, 28 — Figura 0.1.5 рисует игрока в окне инвентаря сама и обрезает его рамкой (x-15, y-39)…(x+17, y+4) — это окошко творческого инвентаря (там size = 20).
- `FiguraLoginClient`, 88 — Figura 0.1.6, клиент, только для нашего бэкенда (figura_game_login_host): вход: не прошёл через Ely.by или Mojang (офлайн-профиль) — подтвердить через игровой сервер (FiguraGameLogin); UUID версии 3: сервер S5 в offline-mode, у вс…
- `GeoHandsSkip`, 26 — SCP: Overtime 2.1 и Cybernetic System 1.4.1, ItemAnimationFactory.animatedItems: на каждый тик игрока, в обеих фазах и на обеих сторонах, мод сначала копирует предметы обеих рук (ItemStack.copy — копия всего NBT и capabilities) и …
- `HmiAutoExclude`, 135 — Hold My Items рисует руку и предмет в 1-м лице по-своему и спорит с модами, у которых свой вид предмета в руке (оружие TaCZ/Superb Warfare/LesRaisins, предметы GeckoLib и т.п.).
- `LazyBends`, 9 — Часть тела, которую сейчас ставит эмоция (AnimationApplier.updatePart), — для направления сгиба в BendHelperMixin.
- `McreatorSync`, 55 — Моды MCreator (SCP: Overtime, Mekanism Explosives): переменные игрока (syncPlayerVariables) и мира (syncData — всем игрокам сервера или измерения) процедуры шлют каждый тик, даже если ничего не поменялось.
- `SaBowSync`, 62 — Survivor's Arsenal 1.0.0, сервер: блочный лук (CompoundBowItem) ставит позу «натягиваю» только своему игроку и по своему клиентскому состоянию — другие видят лук у ног.
- `SaWeaponPoses`, 62 — Survivor's Arsenal 1.0.0, клиент: поза рук с оружием мода у игроков в виде от 3-го лица.
- `SbwSync`, 23 — Superb Warfare: положения и «свой/чужой» союзников нужны только тактической карте у того, на ком терминал.
- `ScpoTicks`, 246 — SCP: Overtime 2.1 (MCreator): процедуры, которые каждый тик выполняли команды или слали пакеты всем.
- `SecurityCraftTooltip`, 34 — SecurityCraft, клиент: жирная красная надпись в подсказке всех укреплённых блоков (IReinforcedBlock), чтобы ведущие использовали обычные блоки + FL Tint вместо создания тысяч BlockEntity.
- `WalkersCooldownSync`, 31 — Walkers: откат способности уходит игроку, только когда изменился (грузится только при установленном Walkers).
- `WeaponMasterGuns`, 242 — Weapon Master (YDM) 4.2.3 + TaCZ 1.2.0, клиент: стволы из хотбара видны на теле.
- `WorldEditLazyStates`, 95 — Ленивые состояния блоков WorldEdit.
- `ZeroContactPlateRollback`, 27 — ZeroContact: при снятии разгрузки/плитника ArmorUnEquippedHelper.rollBackItem зовёт Inventory.placeItemBackInInventory(stack) прямо на стеке из слота Curios.
- `ZeroContactSync`, 56 — ZeroContact: последнее отправленное игроку значение выносливости и её «вкл/выкл».

### `faygolover.rpfixes.mixin`
- `RpFixesMixinPlugin`, 73 — Вставки в чужие моды применяются, только если этот мод есть в сборке (иначе Mixin ругался бы на отсутствующие цели).

### `faygolover.rpfixes.mixin.agoodplace`
- `AGoodPlaceLoginMixin`, 25 — A Good Place 1.2.8, клиент: на входе на сервер мод разбирает свои списки блоков с тегами, а теги сервер шлёт позже.

### `faygolover.rpfixes.mixin.anomaly`
- `PlayerCanSeeAnomalyPostEffectMixin`, 20 — Anomaly Rephased снимает только свой постэффект — см.

### `faygolover.rpfixes.mixin.bendy`
- `AnimationApplierBendMixin`, 24 — Запомнить, какую часть тела сейчас ставит эмоция — чтобы знать, куда гнуть (см.
- `BendHelperMixin`, 43 — Сгибы player-animation-lib через bendy-lib — только там, где они возможны.

### `faygolover.rpfixes.mixin.breaching`
- `NightstickLightsMixin`, 62 — TaCZ Tactical Breaching 1.0.5: фонарик на дубинке (Nightstick) светит настоящими блоками minecraft:light.
- `NoCasingMixin`, 42 — TaCZ Tactical Breaching 1.0.5: гильза вылетает из любого ружья TaCZ.

### `faygolover.rpfixes.mixin.butchery`
- `MeatGrinderSyncMixin`, 23 — Butchery, мясорубка (MCreator): процедура каждого тика после каждой записи в блок зовёт sendBlockUpdated — пустая мясорубка дважды за тик шлёт весь блок всем, кто видит чанк.

### `faygolover.rpfixes.mixin.carryon`
- `LostPassengerMixin`, 32 — Carry On 2.1.2.7, PlacementHandler.tryStackEntity: у несущего игрока тип «несу игрока», а пассажира уже нет (несомый вышел, слез, телепортировался) — getFirstPassenger() null и NPE на каждом ПКМ по сущности (живой 01.11, 9 раз), а…

### `faygolover.rpfixes.mixin.clanginghowl`
- `AirTicksSyncMixin`, 22 — Clanging Howl, CHCapHelper.setTicksInAir: пока игрок не на земле (прыжок, падение, сидит на стуле, полёт ГМа), сервер каждый тик слал всю капу ему и всем рядом (436/с на живом 31.10).
- `MovingSyncMixin`, 37 — Clanging Howl, CHEvents.TickEvent: клиент каждый тик для КАЖДОЙ видимой живой сущности слал серверу CIsMovingPacket (~67/с от игрока).

### `faygolover.rpfixes.mixin.craftedcore`
- `PlayerDataSyncMixin`, 30 — CraftedCore 5.8.x: PlayerDataSynchronizer.sync зовётся каждый тик каждого игрока (ServerPlayerMixin.serverTick) и шлёт все его данные ему и всем игрокам мира — ~20 пакетов в секунду на пару игроков.

### `faygolover.rpfixes.mixin.csaug`
- `OrganDataMixin`, 80 — [CS] Augmentations 1.0.6.x: OrganData.updateOrganData() и organTick() идут каждый тик каждого игрока (ForgeEvents playerInventory): пакет органов себе (S2CSyncDataPacket) и «снять и снова добавить» модификаторы скорости, урона, ск…

### `faygolover.rpfixes.mixin.cuffed`
- `AnimationApplierCuffedMixin`, 19 — Связанную часть тела эмоция не двигает: остаётся поза Cuffed.
- `PlayerModelCuffedMixin`, 25 — Запомнить, чью модель сейчас ставят — для AnimationApplierCuffedMixin.

### `faygolover.rpfixes.mixin.cufflocks`
- `CuffedLockpickMixin`, 32 — Cuffed: взлом отмычкой (навесной замок, дверь камеры и сейф, наручники) — только с особенностью «Взлом».

### `faygolover.rpfixes.mixin.customnpcs`
- `NbtBookPrettyMixin`, 60 — Custom NPCs GBPort, клиент: NBT-книжка («Редактировать NBT») открывала редактор одной строкой CompoundTag.toString().
- `PlayerSoundMixin`, 25 — Custom NPCs, клиент: каждый звук, который играет у игрока (шаги, удары, музыка), уходил серверу SPacketPlayerSound(Plays) — ради скриптового события игрока playSound (~60 пакетов/с от каждого).

### `faygolover.rpfixes.mixin.cybernetic`
- `CyberneticHandAnimCopyMixin`, 20 — Не копировать обе руки каждый тик, если в руках нет GeoItem.

### `faygolover.rpfixes.mixin.debuglimits`
- `DebugRendererAccess` (interface), 13 — Включены ли границы чанков (поле закрыто).
- `DebugScreenTargetedMixin`, 21 — Правая колонка F3 у игроков без op 2 — только система (Java, память, процессор, экран), без блока, жидкости и сущности под прицелом — см.
- `KeyboardDebugKeysMixin`, 18 — F3+B, F3+G, F3+H у игроков без op 2 ничего не делают — см.
- `LocalPlayerPermissionMixin`, 18 — Сервер шлёт уровень прав при входе и при смене op — тогда один раз и выключаем — см.
- `SubtitlesOptionMixin`, 22 — Субтитры у игроков без op 2 не включаются (проверка только в момент переключения) — см.

### `faygolover.rpfixes.mixin.decocraft`
- `AnimatedTileEntityMixin`, 54 — Не запускаем бесконечный idle → idle и ограничиваем рассылку настоящих переходов.

### `faygolover.rpfixes.mixin.effortless`
- `EffortlessLogMixin`, 21 — Все сообщения Effortless Building игроку (и с клиента, и с сервера, и переводимые) идут через EffortlessBuilding.log(Player, String, boolean) — вне творческого режима глушим.

### `faygolover.rpfixes.mixin.emf`
- `OffhandMixin`, 20 — *без описания*

### `faygolover.rpfixes.mixin.emotecraft`
- `ClientRepeatMixin`, 26 — Emotecraft, клиент: ClientEmotePlay.clientRepeatLocalEmote — когда свой игрок играет эмоцию и рядом появляется другой, клиент сам шлёт ему эмоцию, если думает, что сервер эмоции не ведёт.
- `EmoteSendForPlayerMixin`, 59 — Emotecraft 2.2.7, сервер: когда один игрок начинает видеть другого, который сейчас играет эмоцию, мод шлёт ему эту эмоцию с текущего кадра.
- `EmoteServerNetworkAccess` (interface), 15 — Emotecraft 2.2.7, сервер: разослать пакет всем, кто видит игрока (кроме него).

### `faygolover.rpfixes.mixin.exposure`
- `CameraStandRotationMixin`, 41 — Exposure 1.9.21, сервер: штатив камеры шлёт свой поворот всем игрокам сервера раз в 10 тиков (а с оператором — каждый тик), даже если не поворачивался: ~4 пакета/с на штатив на игрока, 53–84/с на живом.

### `faygolover.rpfixes.mixin.farmandcharm`
- `PetBowlLastFoodMixin`, 39 — farm_and_charm 1.0.14, PetBowlBlock.use: мод сперва забирает корм из руки, а потом кладёт в миску «предмет из руки».
- `SaturationSyncMixin`, 34 — farm_and_charm, PacketHandler.sendSaturationSync: каждая корова, овца, свинья и курица каждый тик слала свою сытость ВСЕМ игрокам измерения (животные × игроки × 20; всплески у ферм).

### `faygolover.rpfixes.mixin.figura`
- `AuthHandlerGameLoginMixin`, 23 — Figura: вход без аккаунта Ely.by или Mojang — через игровой сервер, см.
- `EntityUtilsOfflineUuidMixin`, 20 — Figura: игрок с offline UUID — настоящий игрок, см.
- `GeoArmorMissingBoneMixin`, 32 — Краш Figura + броня GeckoLib без части костей (Zero Contact: повязки без armorBody/armorLeftArm, жилеты и разгрузки без костей рук).
- `NetworkStuffOfflineUuidMixin`, 20 — Figura: запросы и подписки по offline UUID не отбрасываются, см.
- `RuntimeResourcesTimeoutMixin`, 43 — Защита от мёртвого зависания клиента при входе (JER/JEI -> ReloadableResourceManager.createReload -> FiguraRuntimeResources.joinFuture): фоновое скачивание ассетов Figura читает HTTP-поток без таймаута, и future.join() навсегда бл…
- `UIHelperInventoryScissorMixin`, 23 — Figura: рамка игрока в инвентаре выживания — как у ванилы — см.

### `faygolover.rpfixes.mixin.glowsticks`
- `CreativeGlowStickNoCollisionMixin`, 24 — Glow Sticks 7.5.1: творческая ХИС без коллизии, как и обычная (GlowStickNoCollisionMixin).
- `GlowStickLightMixin`, 22 — Glow Sticks 7.5.1: лежащая ХИС светит не ярче 8 (было 15), гаснет так же ровно — 15 ступеней мода сжаты в 8..1; под управлением редстоуна сила сигнала тоже сжимается до 8, без сигнала — 0.
- `GlowStickNoCollisionMixin`, 27 — Glow Sticks 7.5.1: лежащая ХИС без коллизии.
- `GlowStickTrailLightMixin`, 18 — Glow Sticks 7.5.1: невидимый блок света за летящей ХИС (и в воде) — 8 вместо 15.

### `faygolover.rpfixes.mixin.ihs`
- `SittableEntityMixin`, 67 — industrialhellscape 0.3.6A, сиденье стульев (SittableEntity, офисные кресла): сущность ставится с поворотом 0 и поворот седока никак не держит.

### `faygolover.rpfixes.mixin.journeymap`
- `IgnSkinMixin`, 32 — В JourneyMap 6.0.6 imageRequests используется только здесь.

### `faygolover.rpfixes.mixin.mcreator`
- `MekMapVarsSyncMixin`, 20 — Mekanism Explosives, переменные сервера: рассылка syncData только при изменении (см.
- `MekTimersMixin`, 29 — Mekanism Explosives: TimersProcedure в каждом измерении каждый тик прибавляет GlobalTimer и рассылает все переменные мода всем игрокам (SavedDataSyncMessage, ~110 пакетов в секунду на игрока при трёх измерениях).
- `MekWorldVarsSyncMixin`, 20 — Mekanism Explosives, переменные измерения: рассылка syncData только при изменении (см.
- `ScpoMapVarsSyncMixin`, 20 — SCP: Overtime, переменные сервера: рассылка syncData только при изменении (см.
- `ScpoPlayerVarsSyncMixin`, 20 — SCP: Overtime: переменные игрока — пакет только при изменении (см.
- `ScpoWorldVarsSyncMixin`, 20 — SCP: Overtime, переменные измерения: рассылка syncData только при изменении (см.

### `faygolover.rpfixes.mixin.remorphed`
- `UnlockedSyncMixin`, 23 — RemorphED 4.x: список открытых морфов (remorphed:unlocked_sync) уходит игроку каждый тик (PlayerEntityMixin) — 20 пакетов в секунду на игрока.

### `faygolover.rpfixes.mixin.saflashlight`
- `FlashlightBeamOcclusionMixin`, 63 — Survivor's Arsenal (sa_combat) 1.0.0, клиент: фонарь светит экранным эффектом — осветляет каждый видимый пиксель в своём конусе (до 38 блоков), стен между фонарём и поверхностью он не знает.
- `FlashlightBeamRangeAccess` (interface), 15 — Дальность луча фонаря Survivor's Arsenal (final у мода) — для FlashlightBeamOcclusionMixin.
- `FlashlightShaderMixin`, 52 — Survivor's Arsenal (sa_combat) 1.0.0, клиент: экранный круг фонаря умножает уже тёмный кадр на 6,4 и добавляет подъём — в полной тьме цвета взять неоткуда (серое), светлое упирается в белый (люди белые).

### `faygolover.rpfixes.mixin.salocks`
- `SaLockpickMixin`, 28 — Survivor's Arsenal: взлом замка отмычкой (ящик с лутом, дверь, навесной замок) — только с особенностью «Взлом».
- `SaLootRefreshDedupMixin`, 42 — SA Decor 1.0.3, сервер: каждые 5 с на каждого игрока мод перебирает лут-ящики в радиусе 20 блоков, и для «видимых» ящиков (полки, многоблочные контейнеры) зовёт refresh всегда: условие respawned || shouldGenerateLootOnMark истинно…

### `faygolover.rpfixes.mixin.saweapons`
- `CompoundBowServerStateAccess` (interface), 17 — Survivor's Arsenal: таблица состояний блочного лука по игрокам (значения — CompoundBowStateAccess).
- `CompoundBowServerStateMixin`, 43 — Survivor's Arsenal 1.0.0, сервер: после каждого изменения состояния блочного лука (начал / бросил натягивать, прицелился / опустил, выстрелил, сменил предмет) — SaBowSync рассылает «натягивает / нет» видящим игрока.
- `CompoundBowStateAccess` (interface), 15 — Survivor's Arsenal: состояние блочного лука одного игрока на сервере.
- `PlayerRendererArmPoseMixin`, 25 — Поза руки игрока с оружием Survivor's Arsenal (SaWeaponPoses).

### `faygolover.rpfixes.mixin.sbw`
- `IffSyncMixin`, 33 — Superb Warfare, IffItem.onServerTick: каждый тик каждому игроку про каждого из той же команды — PlayerInfoSync и EntityRelationSync (N² пакетов, 615 КБ/с при 16 игроках на живом 31.10).

### `faygolover.rpfixes.mixin.scpo`
- `ScpoChaseThemeMixin`, 24 — SCP: Overtime: музыка погони SCP-106 без N² /stopsound в тик (см.
- `ScpoCommandCacheMixin`, 62 — SCP: Overtime: процедуры тика выполняют команды строкой (частицы, tp, team join, effect...) — разбор строки каждый тик на каждую сущность.
- `ScpoEffectRefreshMixin`, 55 — SCP: Overtime: процедуры тика (игрок, сущность, эффект, предмет в руке/на голове) каждый тик заново дают короткий эффект — у игрока это пакет эффекта каждый тик (присед, костюм химзащиты, «Когда наступает день», ПНВ...).
- `ScpoHandAnimCopyMixin`, 20 — Не копировать обе руки каждый тик, если в руках нет GeoItem.
- `ScpoHunterMixin`, 24 — SCP: Overtime: «охотник во тьме» ищет только SCP-689, а не все сущности в 25 блоках (см.
- `ScpoRemoveMalOMixin`, 22 — SCP: Overtime: выход из команды — Mal-O (команда 1471) — проверкой на Java вместо команды каждый тик (см.
- `ScpoRemoveNVGMixin`, 22 — SCP: Overtime: выход из команды — ПНВ (команда 966) — проверкой на Java вместо команды каждый тик (см.
- `ScpoRemoveTeam178Mixin`, 22 — SCP: Overtime: выход из команды — SCP-178 (команда 178) — проверкой на Java вместо команды каждый тик (см.
- `ScpoSculptureTickMixin`, 20 — SCP: Overtime: function scpo:tick (шесть @e по всем мирам) — только когда такие SCP есть на сервере.

### `faygolover.rpfixes.mixin.securitycraft`
- `BookshelfSyncMixin`, 26 — SecurityCraft: ReinforcedChiseledBookshelfBlockEntity.getUpdateTag() возвращал saveWithoutMetadata(), отправляя в сетевом пакете чанка полные тексты всех книг (до 600 КБ на чанк при 24 полках).
- `CameraRotationSyncMixin`, 25 — SecurityCraft, камера: вращающаяся камера на сервере каждый тик зовёт sendBlockUpdated — весь блок (владелец, опции, модули) всем, кто видит чанк (780 пакетов/с, 341 КБ/с на живом 31.10).
- `FogRendererFrameFeedMixin`, 50 — SecurityCraft, камера в рамке (frame feed): пока он снимает вид с камеры, туман должен идти по дальности обзора рамки.

### `faygolover.rpfixes.mixin.simpleradio`
- `RadioTuneMixin`, 21 — Simple Radio: «Технофоб» (RP Perks) слушает и говорит, но частоту и модуляцию рации не меняет — сервер пакет пропускает.

### `faygolover.rpfixes.mixin.tacz`
- `GunPackPreloadMixin`, 28 — TaCZ 1.2.0, клиент: при входе сервер присылает ганпак, ClientIndexManager.reload заново строит модели оружия в одном фоновом потоке, а поток рендера ждёт их все (join).

### `faygolover.rpfixes.mixin.tacznpcs`
- `AutoGunOperatorAimMixin`, 40 — Подмена углов выстрела стрелка TacZ: NPCs (2.1.0) на выбранную зону тела цели.

### `faygolover.rpfixes.mixin.terralith`
- `WorldDimensionsMixin`, 56 — Terralith кладёт в датапак своё описание верхнего мира (data/minecraft/dimension/overworld.json), а WorldDimensions#bake берёт измерение из датапака раньше выбранного типа мира — суперплоский, «один биом» и отладочный мир превраща…

### `faygolover.rpfixes.mixin.tips`
- `TipRenderHandlerMixin`, 35 — Tips 12.1.9, клиент: свои цветные подсказки мод рисует поверх загрузки мира, подключения, отключения, сохранения, паузы и экрана смерти.

### `faygolover.rpfixes.mixin.vanilla`
- `AbstractClientPlayerSkinMixin`, 43 — Подменяет текстуру и модель скина игрока на лету при получении S5SkinUpdate без перезахода на сервер.
- `ClientLoginQueryMixin`, 24 — Вход S5, клиент (S5LoginGate.Client): ответить серверу токеном или сохранить новый — до Forge и ванили.
- `EntityInvisibilityMixin`, 25 — Правила S5, клиент: другие ГМы и сам игрок в F5 видят невидимого игрока полупрозрачным.
- `ItemStackGlintMixin`, 20 — Правила S5, клиент: скрыть перелив зачарований (заменяет ресурспак No Enchant Glint).
- `LivingEntityParticlesMixin`, 27 — Правила S5, клиент: скрыть частицы эффектов зелий вокруг существ (заменяет RemovePotionParticles) и у невидимых.
- `NauseaStretchMixin`, 23 — Ванилла, тошнота (Nausea): растяжение экрана слишком сильное (просьба Алекса 03.12).
- `RecipeBookSaveMixin`, 32 — Книга рецептов в файле игрока: у нас все ~18 тыс.
- `ServerLoginGateMixin`, 42 — Вход S5 (S5LoginGate): игрок попадает в мир только после проверки токена панелью.
- `TeamRejoinMixin`, 29 — Ванилла: «добавить в команду» того, кто уже в ней, выводит его из команды и добавляет снова — два пакета всем игрокам.

### `faygolover.rpfixes.mixin.walkers`
- `AbilityCooldownSyncMixin`, 18 — Walkers 5.8.x: откат способности шлётся игроку каждый тик (PlayerEntityTickMixin) — теперь только когда он изменился.

### `faygolover.rpfixes.mixin.weaponmaster`
- `OthersGunsMixin`, 58 — Weapon Master, клиент: стволы TaCZ на других игроках.
- `OwnGunsMixin`, 49 — Weapon Master, клиент: стволы TaCZ на своём теле.
- `UniqueItemScreenMixin`, 48 — Weapon Master, клиент: в окне личных настроек предмета имя ствола уже вписано (первый ствол хотбара, который не в руке), а новая строка сразу получает его слот.

### `faygolover.rpfixes.mixin.worldedit`
- `WeBlockStateMixin`, 22 — Состояния одного типа блока построены (лениво, при первом обращении) — регистрируем их ID, как раньше делал ready().
- `WorldEditingCapabilityMixin`, 26 — Capability.WORLD_EDITING.ready() (анонимный класс Capability$4) при старте сервера строит и регистрирует все состояния всех блоков — в сборке их ~769 тыс., это ~3 ГБ кучи.

### `faygolover.rpfixes.mixin.zerocontact`
- `PlateRollbackMixin`, 22 — ZeroContact: безопасный возврат бронеплиты/маски при снятии плитника/шлема без дюпа при полном инвентаре.
- `SimpleModuleContainerMixin`, 34 — ZeroContact build-79+: SimpleModuleContainer хранит модули брони в обычном HashMap, а Netty IO-потоки итерируют его при кодировании ClientboundSetEquipmentPacket (ModuleStackSync.write) — при одновременной правке это роняет Concur…
- `StaminaSyncMixin`, 22 — ZeroContact: PlayerStamina.staminaTick шлёт игроку выносливость каждый тик — и когда его выносливость выключена (staminaState = false, у нас своя RP Stamina).

### `faygolover.rpfixes.s5`
- `BaneYell`, 346 — Голос Погибели (клиент).
- `CleanInvisibility`, 89 — Чистая замена Better Invisibility для ГМов и невидимых существ.
- `EffortlessKeys`, 41 — Клиентская половина EffortlessQuiet: в сборке игрока снять клавиши Effortless Building.
- `EffortlessQuiet`, 23 — Effortless Building у игроков (20.10.2026): в survival он и так выключен (allowInSurvival=false), но писал в чат на Alt, Ctrl+Z и т.
- `LsoThermometerHud`, 94 — Legendary Survival Overhaul, клиент: термометр (значок температуры над хотбаром или градусник с цифрами, если термометр надет в Curios) — элемент общего HUD RP Core.
- `PaintingsGmOnly`, 99 — Immersive Paintings: картины и граффити — инструмент ГМа.
- `PerkLocks`, 63 — Особенности RP Perks в чужих модах (решения Алекса 06.11, RP Perks 2.8.1): «Взлом» — только он вскрывает замки отмычкой: Survivor's Arsenal (ящики, двери, навесные замки) и Cuffed (замки, двери камер и сейфы, наручники).
- `PlayerDebugLimits`, 50 — Игрокам без op 2 на сервере — без отладочных подсказок, которые дают лишнее знание: хитбоксы (F3+B, видны и невидимые сущности), расширенные подсказки предметов (F3+H), границы чанков (F3+G), субтитры (сторона источника звука за с…
- `S5AuthCore`, 169 — Вход S5 без классов Minecraft (проверяется JUnit с заглушкой панели): запрос к /api/game/verify, пределы частоты и «запас» на случай недоступной панели.
- `S5LiveSkins`, 389 — Живая смена скинов S5 прямо во время сессии без перезахода на сервер.
- `S5LoginGate`, 302 — Вход S5 при подключении (с 1.7.20, заменил окно входа и заморозку S5GameAuth).
- `S5VisualRules`, 166 — Визуальные правила сервера S5, принудительно синхронизируемые сервером с клиентом (FixesNet.S5ClientRules): скрытие обводки служебных блоков (барьер, push_zone) в выживании/приключении, скрытие прицела (с опцией в креативе), части…
- `TaczBane`, 150 — TaCZ, клиент: Погибель (S5 Guns, s5guns:bane) и другие ружья из tacz_bane_guns.
- `TaczMisfire`, 109 — TaCZ: осечка и «один заряд» для ружей из списков конфига (пневматика пака S5 Guns).
- `TaczNpcAim`, 116 — Выбор точки прицеливания стрелков TacZ: NPCs (правило сервера S5, docs/20_hit_design.md §10).
- `TerralithIntro`, 29 — Terralith при первом запуске мира пишет всем в чат рекламу (Discord, хостинг): функция terralith:setup из тега minecraft:load ставит terralith:toast, если у %USED в tr.first меньше 2.
- `package-info` (?), 8 — *без описания*

Классов без описания: 2 из 150.

## 3. Подписки на события

| Событие | Кто слушает |
|---|---|
| `AttackEntityEvent` | `PaintingsGmOnly.onAttack` |
| `BlockEvent.BreakEvent` | `PaintingsGmOnly.onBreak` |
| `ClientPlayerNetworkEvent.LoggingIn` | `EmoteConfigRetry.onLogin` |
| `ClientPlayerNetworkEvent.LoggingOut` | `EmoteConfigRetry.onLogout`, `S5LiveSkins.onLogout`, `S5VisualRules.onLogout`, `TaczBane.onLogout` |
| `EntityJoinLevelEvent` | `PaintingsGmOnly.onJoin`, `ScpoTicks.onJoin` |
| `EntityLeaveLevelEvent` | `ScpoTicks.onLeave` |
| `GunDrawEvent` | `TaczBane.onDraw` |
| `GunFireEvent` | `TaczBane.onFire`, `TaczMisfire.onFire` |
| `GunReloadEvent` | `TaczBane.onReload`, `TaczMisfire.onReload` |
| `GunShootEvent` | `TaczMisfire.onShoot` |
| `ItemTooltipEvent` | `SecurityCraftTooltip.onTooltip` |
| `LivingChangeTargetEvent` | `CleanInvisibility.onChangeTarget` |
| `MobEffectEvent.Added` | `CleanInvisibility.onEffectAdded` |
| `ModConfigEvent.Loading` | `S5LoginGate.onConfigLoad` |
| `ModConfigEvent.Reloading` | `S5LoginGate.onConfigReload`, `S5VisualRules.onConfigReload` |
| `PlayerEvent` | `CraftedCoreSync.forget` |
| `PlayerEvent.Clone` | `SaBowSync.onClone` |
| `PlayerEvent.PlayerChangedDimensionEvent` | `CraftedCoreSync.onDimension`, `CsAugSync.onDimension`, `McreatorSync.onDimension`, `WalkersCooldownSync.onDimension` |
| `PlayerEvent.PlayerLoggedInEvent` | `CraftedCoreSync.onLogin`, `S5LiveSkins.onPlayerLogin`, `S5VisualRules.onPlayerLogin` |
| `PlayerEvent.PlayerLoggedOutEvent` | `CraftedCoreSync.onLogout`, `S5LiveSkins.onPlayerLogout`, `S5LoginGate.onPlayerLogout`, `SaBowSync.onLogout` |
| `PlayerEvent.PlayerRespawnEvent` | `CraftedCoreSync.onRespawn` |
| `PlayerEvent.StartTracking` | `CraftedCoreSync.onStartTracking`, `SaBowSync.onStartTracking` |
| `PlayerInteractEvent.EntityInteract` | `PaintingsGmOnly.onInteract` |
| `PlayerInteractEvent.EntityInteractSpecific` | `PaintingsGmOnly.onInteractSpecific` |
| `PlayerInteractEvent.RightClickBlock` | `PaintingsGmOnly.onUseOnBlock`, `PerkLocks.onUseBlock` |
| `PlayerInteractEvent.RightClickItem` | `CuffedSelfKey.onRightClickItem` |
| `RegisterCommandsEvent` | `S5LiveSkins.onRegisterCommands` |
| `RenderGuiOverlayEvent.Pre` | `LsoThermometerHud.onOverlay`, `S5VisualRules.onRenderGuiOverlay` |
| `RenderHandEvent` | `CarryOnHand.onRenderHand` |
| `RenderHighlightEvent.Block` | `S5VisualRules.onRenderBlockHighlight` |
| `RenderLivingEvent.Pre` | `CleanInvisibility.onRenderLivingPre` |
| `ServerStartedEvent` | `TerralithIntro.onServerStarted` |
| `TagsUpdatedEvent` | `AGoodPlaceTags.onTags` |
| `TickEvent.ClientTickEvent` | `EffortlessKeys.onClientTick`, `EmoteConfigRetry.onClientTick`, `HmiAutoExclude.onClientTick`, `TaczBane.onClientTick` |
| `TickEvent.ServerTickEvent` | `EmoteStale.onServerTick` |
| `ViewportEvent.ComputeCameraAngles` | `TaczBane.onCamera` |

## 4. Сеть

Канал: `faygolover/rpfixes/FixesNet.java`, имя `main`, версия протокола `не объявлена константой`.
- `BowPose` (направление не указано в регистрации)
- `FiguraLogin` (направление не указано в регистрации)
- `FiguraLoginReply` (направление не указано в регистрации)
- `S5ClientRules` (направление не указано в регистрации)
- `S5SkinUpdate` (направление не указано в регистрации)
- `S5AuthChallenge` (направление не указано в регистрации)
- `S5AuthSubmit` (направление не указано в регистрации)
- `S5AuthResult` (направление не указано в регистрации)

Классы с обработчиками пакетов (1): `FixesNet`.

## 5. Команды

- `faygolover/rpfixes/s5/S5LiveSkins.java`: `skin` `refresh` `s5skin` `reload` `clear`

## 6. Данные

- свои файлы на диске: `HmiAutoExclude`
- getPersistentData: `ScpoTicks` ×3
- свои файлы на диске: `S5LoginGate`

## 7. Конфиги

- common: `FixesConfig`, вызовов define 93

## 8. Что берёт из RP Core и что ему даёт

Методы `RpCoreAPI` (сколько вызовов): `hasTrait` 3.

## 9. Связи с другими модами

Проверки `isLoaded`: `a_good_place` (AGoodPlaceTags); `carryon` (RpFixes); `craftedcore` (RpFixes); `csaugmentations` (RpFixes); `cuffed` (RpFixes); `effortlessbuilding` (EffortlessKeys); `emotecraft` (RpFixes); `entity_model_features` (EmoteFixes); `flrender` (FlRenderCompat); `holdmyitems` (HmiAutoExclude); `legendarysurvivaloverhaul` (LsoThermometerHud, RpFixes); `mekanismexplosives` (RpFixes); `playeranimator` (EmoteFixes); `rpcore` (LsoThermometerHud, RpFixes); `rpperks` (PerkLocks); `sa_combat` (RpFixes); `scpo` (RpFixes); `securitycraft` (RpFixes); `tacz` (RpFixes); `terralith` (TerralithIntro); `tobacconistmod` (RpFixes); `walkers` (RpFixes); `worldedit` (EffortlessKeys).

Отражение (`Class.forName`):
- `AGoodPlaceTags` → `nl.enjarai.a_good_place.pack.AnimationsManager`
- `EmoteFixes` → `dev.kosmx.playerAnim.api.IPlayer`
- `EmoteFixes` → `dev.kosmx.playerAnim.api.layered.AnimationStack`
- `EmoteFixes` → `traben.entity_model_features.EMFAnimationApi`
- `NbtBookPrettyMixin` → `noppes.npcs.util.NBTJsonUtil`
- `FogRendererFrameFeedMixin` → `net.geforcemods.securitycraft.entity.camera.FrameFeedHandler`
- `FogRendererFrameFeedMixin` → `net.geforcemods.securitycraft.blockentities.FrameBlockEntity`
- `EffortlessKeys` → `nl.requios.effortlessbuilding.ClientEvents`

Пакеты других модов семейства в коде: `flrender` — 1 файлов; `rpcore` — 2 файлов.

Миксины (96):
- `decocraft.AnimatedTileEntityMixin` (mixins) → targets = "com.razz.decocraft.common.tileentities.AnimatedTileEntity", remap = false
- `worldedit.WorldEditingCapabilityMixin` (mixins) → targets = "com.sk89q.worldedit.extension.platform.Capability$4", remap = false
- `worldedit.WeBlockStateMixin` (mixins) → BlockState.class, remap = false
- `terralith.WorldDimensionsMixin` (mixins) → WorldDimensions.class
- `effortless.EffortlessLogMixin` (mixins) → targets = "nl.requios.effortlessbuilding.EffortlessBuilding", remap = false
- `breaching.NightstickLightsMixin` (mixins) → targets = "com.victoriomods.taczballisticbreaching.NightstickFlashlightLightHandler", remap = false
- `scpo.ScpoChaseThemeMixin` (mixins) → targets = "net.scpo.procedures.ChaseThemeProcedure", remap = false
- `scpo.ScpoHandAnimCopyMixin` (mixins) → targets = "net.scpo.init.ItemAnimationFactory", remap = false
- `cybernetic.CyberneticHandAnimCopyMixin` (mixins) → targets = "net.mcreator.techdecor.init.ItemAnimationFactory", remap = false
- `scpo.ScpoRemoveTeam178Mixin` (mixins) → targets = "net.scpo.procedures.RemoveTeam178Procedure", remap = false
- `scpo.ScpoRemoveNVGMixin` (mixins) → targets = "net.scpo.procedures.RemoveNVGProcedure", remap = false
- `scpo.ScpoRemoveMalOMixin` (mixins) → targets = "net.scpo.procedures.RemoveMalOProcedure", remap = false
- `scpo.ScpoSculptureTickMixin` (mixins) → targets = "net.scpo.procedures.MobTickSculptureProcedure", remap = false
- `scpo.ScpoHunterMixin` (mixins) → targets = "net.scpo.procedures.ProcedureHunterProcedure", remap = false
- `craftedcore.PlayerDataSyncMixin` (mixins) → targets = "tocraft.craftedcore.data.PlayerDataSynchronizer", remap = false
- `walkers.AbilityCooldownSyncMixin` (mixins) → targets = "tocraft.walkers.api.PlayerAbilities", remap = false
- `remorphed.UnlockedSyncMixin` (mixins) → targets = "tocraft.remorphed.Remorphed", remap = false
- `scpo.ScpoEffectRefreshMixin` (mixins) → targets = { "net.scpo.procedures.AmnesiaOnEffectActiveTickProcedure", "net.scpo.procedures.Attack093UncleanPro
- `scpo.ScpoCommandCacheMixin` (mixins) → targets = { "net.scpo.procedures.BabySCP939OnEntityTickUpdateProcedure", "net.scpo.procedures.BubbleBathOnEffe
- `mcreator.ScpoPlayerVarsSyncMixin` (mixins) → targets = "net.scpo.network.ScpoModVariables$PlayerVariables", remap = false
- `mcreator.ScpoMapVarsSyncMixin` (mixins) → targets = "net.scpo.network.ScpoModVariables$MapVariables", remap = false
- `mcreator.ScpoWorldVarsSyncMixin` (mixins) → targets = "net.scpo.network.ScpoModVariables$WorldVariables", remap = false
- `mcreator.MekMapVarsSyncMixin` (mixins) → targets = "net.mcreator.mekanismexplosives.network.MekanismexplosivesModVariables$MapVariables", remap = false
- `mcreator.MekWorldVarsSyncMixin` (mixins) → targets = "net.mcreator.mekanismexplosives.network.MekanismexplosivesModVariables$WorldVariables", remap = fal
- `mcreator.MekTimersMixin` (mixins) → targets = "net.mcreator.mekanismexplosives.procedures.TimersProcedure", remap = false
- `csaug.OrganDataMixin` (mixins) → targets = "net.corespring.csaugmentations.Capability.OrganCap$OrganData", remap = false
- `zerocontact.StaminaSyncMixin` (mixins) → targets = "net.zerocontact.network.ModMessages", remap = false
- `zerocontact.PlateRollbackMixin` (mixins) → targets = "net.zerocontact.events.ArmorUnEquippedHelper", remap = false
- `zerocontact.SimpleModuleContainerMixin` (mixins) → targets = "net.zerocontact.armor.modular.container.SimpleModuleContainer", remap = false
- `vanilla.TeamRejoinMixin` (mixins) → Scoreboard.class
- `vanilla.RecipeBookSaveMixin` (mixins) → ServerRecipeBook.class
- `vanilla.ServerLoginGateMixin` (mixins) → ServerLoginPacketListenerImpl.class
- `exposure.CameraStandRotationMixin` (mixins) → targets = "io.github.mortuusars.exposure.world.entity.CameraStandEntity", remap = false
- `emotecraft.EmoteServerNetworkAccess` (mixins) → targets = "io.github.kosmx.emotes.forge.network.ServerNetwork", remap = false
- `saweapons.CompoundBowServerStateAccess` (mixins) → targets = "com.ogaba.sa_combat.combat.weapon.CompoundBowServerState", remap = false
- `saweapons.CompoundBowStateAccess` (mixins) → targets = "com.ogaba.sa_combat.combat.weapon.CompoundBowServerState$State", remap = false
- `saweapons.CompoundBowServerStateMixin` (mixins) → targets = "com.ogaba.sa_combat.combat.weapon.CompoundBowServerState", remap = false
- `ihs.SittableEntityMixin` (mixins) → SittableEntity.class
- `emotecraft.EmoteSendForPlayerMixin` (mixins) → targets = "io.github.kosmx.emotes.forge.network.ServerNetwork", remap = false
- `sbw.IffSyncMixin` (mixins) → targets = "com.atsuishio.superbwarfare.item.curio.IffItem$Companion", remap = false
- `securitycraft.CameraRotationSyncMixin` (mixins) → targets = "net.geforcemods.securitycraft.blockentities.SecurityCameraBlockEntity", remap = false
- `securitycraft.BookshelfSyncMixin` (mixins) → ReinforcedChiseledBookshelfBlockEntity.class, remap = false
- `butchery.MeatGrinderSyncMixin` (mixins) → targets = "net.mcreator.butchery.procedures.MeatgrinderrecipeprocedureProcedure", remap = false
- `clanginghowl.MovingSyncMixin` (mixins) → targets = "com.mongoose.clanginghowl.common.events.CHEvents", remap = false
- `clanginghowl.AirTicksSyncMixin` (mixins) → targets = "com.mongoose.clanginghowl.common.capabilities.CHCapHelper", remap = false
- `farmandcharm.SaturationSyncMixin` (mixins) → targets = "net.satisfy.farm_and_charm.core.network.PacketHandler", remap = false
- `farmandcharm.PetBowlLastFoodMixin` (mixins) → PetBowlBlock.class, remap = false
- `carryon.LostPassengerMixin` (mixins) → PlacementHandler.class, remap = false
- `salocks.SaLockpickMixin` (mixins) → targets = "com.ogaba.sa_decor.common.loot.DecorLockpickManager", remap = false
- `salocks.SaLootRefreshDedupMixin` (mixins) → targets = "com.ogaba.sa_decor.common.loot.DecorLootVisualRefresh", remap = false
- `cufflocks.CuffedLockpickMixin` (mixins) → CuffedAPI.Networking.class, remap = false
- `simpleradio.RadioTuneMixin` (mixins) → targets = "com.codinglitch.simpleradio.core.networking.SimpleRadioNetworking", remap = false
- `glowsticks.GlowStickNoCollisionMixin` (mixins) → targets = "de.markusbordihn.glowsticks.block.GlowStickBlock"
- `glowsticks.CreativeGlowStickNoCollisionMixin` (mixins) → targets = "de.markusbordihn.glowsticks.block.CreativeGlowStickBlock"
- `breaching.NoCasingMixin` (mixins) → targets = "com.victoriomods.taczballisticbreaching.ShellCasingSpawner", remap = false
- `tacznpcs.AutoGunOperatorAimMixin` (mixins) → AutoGunOperator.class, remap = false
- `journeymap.IgnSkinMixin` (client) → targets = "journeymap.client.texture.IgnSkin", remap = false
- `emf.OffhandMixin` (client) → targets = "traben.entity_model_features.models.animation.math.methods.emf.NBTMethod", remap = false
- `bendy.BendHelperMixin` (client) → BendHelper.class, remap = false
- `bendy.AnimationApplierBendMixin` (client) → AnimationApplier.class, remap = false
- `cuffed.PlayerModelCuffedMixin` (client) → PlayerModel.class
- `cuffed.AnimationApplierCuffedMixin` (client) → AnimationApplier.class, remap = false
- `securitycraft.FogRendererFrameFeedMixin` (client) → FogRenderer.class
- `figura.UIHelperInventoryScissorMixin` (client) → targets = "org.figuramc.figura.utils.ui.UIHelper", remap = false
- `figura.AuthHandlerGameLoginMixin` (client) → targets = "org.figuramc.figura.backend2.AuthHandler", remap = false
- `figura.NetworkStuffOfflineUuidMixin` (client) → targets = "org.figuramc.figura.backend2.NetworkStuff", remap = false
- `figura.EntityUtilsOfflineUuidMixin` (client) → targets = "org.figuramc.figura.utils.EntityUtils", remap = false
- `figura.GeoArmorMissingBoneMixin` (client) → GeoArmorRenderer.class, remap = false
- `figura.RuntimeResourcesTimeoutMixin` (client) → targets = "org.figuramc.figura.resources.FiguraRuntimeResources", remap = false
- `anomaly.PlayerCanSeeAnomalyPostEffectMixin` (client) → targets = "net.mcreator.anomalyrephased.procedures.PlayerCanSeeAnomalyProcedure", remap = false
- `debuglimits.DebugRendererAccess` (client) → DebugRenderer.class
- `debuglimits.KeyboardDebugKeysMixin` (client) → KeyboardHandler.class
- `debuglimits.LocalPlayerPermissionMixin` (client) → LocalPlayer.class
- `debuglimits.SubtitlesOptionMixin` (client) → OptionInstance.class
- `debuglimits.DebugScreenTargetedMixin` (client) → DebugScreenOverlay.class
- `tips.TipRenderHandlerMixin` (client) → targets = "net.darkhax.tipsmod.impl.client.TipRenderHandler", remap = false
- `saflashlight.FlashlightBeamRangeAccess` (client) → FlashlightBeam.class, remap = false
- `saflashlight.FlashlightBeamOcclusionMixin` (client) → FlashlightBeam.class, remap = false
- `saflashlight.FlashlightShaderMixin` (client) → FlashlightShader.class, remap = false
- `glowsticks.GlowStickLightMixin` (client) → targets = "de.markusbordihn.glowsticks.block.glowstick.BlockStateManager", remap = false
- `glowsticks.GlowStickTrailLightMixin` (client) → targets = "de.markusbordihn.glowsticks.block.GlowStickBlockProperties", remap = false
- `agoodplace.AGoodPlaceLoginMixin` (client) → targets = "nl.enjarai.a_good_place.forge.AGoodPlaceImpl", remap = false
- `saweapons.PlayerRendererArmPoseMixin` (client) → PlayerRenderer.class
- `customnpcs.PlayerSoundMixin` (client) → targets = "noppes.npcs.client.ClientEventHandler", remap = false
- `customnpcs.NbtBookPrettyMixin` (client) → targets = "noppes.npcs.client.gui.GuiNbtBook", remap = false
- `emotecraft.ClientRepeatMixin` (client) → targets = "io.github.kosmx.emotes.main.network.ClientEmotePlay", remap = false
- `vanilla.NauseaStretchMixin` (client) → GameRenderer.class
- `vanilla.ItemStackGlintMixin` (client) → ItemStack.class
- `vanilla.LivingEntityParticlesMixin` (client) → LivingEntity.class
- `vanilla.EntityInvisibilityMixin` (client) → Entity.class
- `vanilla.AbstractClientPlayerSkinMixin` (client) → AbstractClientPlayer.class
- `vanilla.ClientLoginQueryMixin` (client) → ClientHandshakePacketListenerImpl.class
- `tacz.GunPackPreloadMixin` (client) → targets = "com.tacz.guns.client.resource.ClientIndexManager", remap = false
- `weaponmaster.OwnGunsMixin` (client) → HumanoidItemLayer.class, remap = false
- `weaponmaster.OthersGunsMixin` (client) → RenderHelper.class, remap = false
- `weaponmaster.UniqueItemScreenMixin` (client) → UniqueItemSettingScreen.class, remap = false

## 10. Зарегистрированные id

Нет или регистрируются не строковыми литералами.
