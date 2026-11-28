# GuildCraft — контекст для Claude

Этот файл — краткая карта проекта для нового разработчика/агента. Пользовательская документация — в `README.md`.

## Проект

- **GuildCraft** — мод гильдий для **Minecraft 1.21.1 / NeoForge 21.1.268**, Java 21.
- Текущая версия: **1.2.0**.
- Сборка: `build/libs/guildcraft-1.2.0.jar`.
- Mod ID: `guildcraft`, package `dev.guildcraft`.
- Лицензия: MIT.

## Быстрый старт

Нужен JDK 21. В исходнике `.jdk` нет — это локальная папка разработчика, она в `.gitignore`.

```powershell
cd <папка-проекта>
$env:JAVA_HOME="C:\path\to\jdk-21"
.\gradlew.bat build
```

Запуск клиента:

```powershell
.\gradlew.bat runClient
```

Запуск dedicated server:

```powershell
.\gradlew.bat runServer
```

`run/` — локальная dev-папка, в исходник не входит. Для теста сервера создайте `run/eula.txt` с `eula=true` и `run/server.properties` (например, `online-mode=false`, `level-name=test`).

## Что уже готово

- гильдии, ранги (лидер/офицер/участник), invite/accept/decline, kick, promote/demote, transfer, disband;
- friendly fire внутри гильдии выключен по умолчанию, переключается `/guild ff true|false`;
- цветные `[TAG] Name` в табе и чате, звезда лидера;
- кастомный GUI на `J`: обзор, состав, поиск, создание, настройки;
- кастомный **TAB**: панель в стиле GuildCraft, головы, тег/ранг, пинг-бары и `ms`;
- 12 PNG-эмблем 16×16;
- кастомные OGG-звуки: open/close/click/success/error;
- анимация открытия: easeOutQuart 220 мс, scale 0.972→1, сдвиг +7 px;
- rate limit: 3 action-пакета в секунду на игрока;
- `/gc`, публичные гильдии, `/guild list`, `/guild top` по убийствам, `/guild info`;
- RU/EN.

## Чего в проекте сознательно нет

Не возвращайте без явной просьбы:

- TP/дом гильдии (`GuildHomeService`, home-поля, home-команды, home-конфиг);
- уровни/XP (`GuildXP`, XP-поля, level-up, LVL/XP в UI);
- подзаголовок «Свои не бьют своих» и дублирующие подсказки.

## Архитектура

- `guild/` — `GuildManager` (SavedData, права, операции, kills), `Guild`, `GuildMember`, `GuildInvite`, `GuildRank`, `GuildColors`, `GuildAvatars`.
- `network/` — `GuildSyncPayload`, `GuildActionPayload`, `GuildResultPayload`, `OpenGuildScreenPayload`, `GuildNetwork`, `ServerPayloadHandler`.
- `event/` — `GuildEvents`: friendly fire, tab/name format, chat, login/logout, kills.
- `command/` — Brigadier-команды `/guild`, `/gc`.
- `client/ui/` — экраны, тема, кнопки, анимация.
- `client/GuildTabOverlay.java` — кастомный TAB, отменяет `VanillaGuiLayers.TAB_LIST` через `RenderGuiLayerEvent.Pre`.
- `client/GuildSounds.java`, `sound/ModSounds.java` — UI-звуки.
- `assets/guildcraft/lang/` — `en_us.json`, `ru_ru.json` (держать ключи синхронно).
- `assets/guildcraft/textures/guild/emblem/` — 12 эмблем.
- `assets/guildcraft/sounds/` + `sounds.json` — 5 OGG.

## Важные инварианты

1. **Server authority.** Все действия гильдии валидируются на сервере: `ServerPayloadHandler` → `GuildManager`. Клиент не должен менять состояние локально, кроме оптимистичного UI.
2. **Сетевые каналы не optional.** Мод обязателен и на клиенте, и на сервере. Если делать optional — нужно проверять `hasChannel` и не отправлять payload'ы ванильным клиентам.
3. **Rate limit** — 3 действия/сек на UUID в `ServerPayloadHandler`; при превышении отправляется `guildcraft.error.too_fast`. Не увеличивайте без причины.
4. **GUI рендерится вручную.** Не вызывайте повторно `renderBackground` внутри экранов — Minecraft блюрит содержимое. Сначала `GuildTheme.backdrop`, затем панель/контент.
5. **`isPauseScreen() == false`** во всех трёх экранах: `J` не должен вызывать паузу/«Сохранение мира».
6. **Кастомный TAB заменяет ванильный.** Серверный header/footer из `PlayerTabOverlay` сейчас не отображается. Если он нужен — добавляйте отдельный слой/reflection/миксин, не возвращая ванильный TAB целиком.
7. **Friendly fire** покрывает прямой урон игрока (включая стрелы/зелья), но не питомцев и DoT. Это известное ограничение, не баг текущей версии.
8. **Никаких `git push` и коммитов** без явной просьбы. Если друг хочет — пусть решает сам.

## Тестирование

Автотестов нет. Минимальный сценарий:

1. Соберите и запустите dedicated server (`online-mode=false` для двух dev-клиентов).
2. Запустите два клиента с разными `--username` (Dev и Dev2) и `--quickPlayMultiplayer localhost:25565` (можно временно добавить в `build.gradle`).
3. На Dev: `/guild create Test TAG`, `/guild invite Dev2`.
4. На Dev2: `/guild accept Test`.
5. Проверьте:
   - Tab: держать `TAB` — кастомная панель, `[TAG]`, головы, пинг.
   - FF: `/guild ff false`, затем `/damage Dev2 5 minecraft:player_attack by Dev` — HP не меняется; `/guild ff true` — меняется.
   - `/gc hello`, `/guild info`, promote/demote/kick.
   - Rate limit: быстро поспамить `J` — должен появиться toast «Слишком много действий».
   - Рестарт сервера: гильдия и роли восстанавливаются.

Для теста нужен op (level 4) на обоих аккаунтах; UUID офлайн-игроков можно получить через `uuidgen`/`hashlib` (offline UUID = MD5 от `OfflinePlayer:<name>`).

## Известные задачи

- TAB не показывает серверный header/footer.
- FF не покрывает питомцев и DoT.
- Resize окна в Create/Settings сбрасывает черновики.
- Кикнутый из open-гильдии может вернуться через JOIN_PUBLIC.
- Инвайты в sync не ограничены.
- `/gc` без signed chat (осознанно).
- Мелкий hardening: `Locale.ROOT`, битый `createdAt`, `setDirty` при очистке инвайтов, валидация NBT.
- Нет rate limit на команды (лимит только на action-пакеты).

## Стиль

- UI-тексты — через `Component.translatable`, ключи в обоих lang-файлах.
- Цвета/панели — через `GuildTheme`, не хардкодить палитру в экранах.
- Новые кнопки — `GuildButton`/`GlyphButton`, звуки клика уже внутри.
- Не ломать формат `GuildSyncPayload` без обновления `fromTag/toTag` и обеих сторон.
- Комментарии — только там, где неочевидно; код в стиле окружающих файлов.

## Полезные файлы

- `README.md` — установка, управление, сборка.
- `src/main/java/dev/guildcraft/client/ui/GuildScreen.java` — главный экран.
- `src/main/java/dev/guildcraft/guild/GuildManager.java` — серверная логика.
- `src/main/java/dev/guildcraft/network/ServerPayloadHandler.java` — действия + rate limit.
- `src/main/java/dev/guildcraft/client/GuildTabOverlay.java` — TAB.
