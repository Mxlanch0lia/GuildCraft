# GuildCraft

Гильдии для Minecraft **1.21.1 / NeoForge**: ранги, цвет и эмблема гильдии, свой таб, защита от урона между своими и аккуратный интерфейс в стиле миникарты [IsoMap](https://github.com/Mxlanch0lia/IsoMap).

*English below.*

## Что внутри

- **Гильдии и ранги:** лидер, офицер, участник. Приглашения, исключение, повышение и понижение, передача лидерства, роспуск.
- **Защита от своих:** урон между участниками одной гильдии по умолчанию выключен.
- **Таб:** над игроками каждой гильдии строка «Название [ТЕГ]» в её цвете, лидер со звёздочкой, пинг. В настройках мода можно переключить на обычный список по алфавиту.
- **Ник в чате:** `[TAG] Ник` окрашивается в цвет гильдии.
- **Меню на `J`:** обзор, состав с головами игроков, поиск открытых гильдий, создание и настройки. Всё можно сделать без команд.
- **Своя гильдия:** название (до 10 символов), тег, цвет (палитра или HEX), одна из 12 эмблем, описание и приветствие, которое участники видят при входе.
- **Открытые гильдии:** в них можно вступить без приглашения.
- **Чат гильдии:** `/gc <текст>`.
- **Статистика:** убийства, онлайн, топ гильдий.
- **Языки:** русский и английский.

## Вместе с IsoMap

Если стоит ещё и миникарта [IsoMap](https://github.com/Mxlanch0lia/IsoMap) (1.4.5 и новее), игроки рядом показываются на карте кружками цвета своей гильдии. Ваша стрелка остаётся белой. Окна, кнопки и звуки у обоих модов одинаковые.

## Установка

1. Нужен **NeoForge 21.1.x** для **Minecraft 1.21.1**.
2. Положите jar в `mods` **и на клиенте, и на сервере**: данные гильдий хранятся на сервере, а меню и таб работают на клиенте.

## Управление

| Действие | Как |
|---|---|
| Открыть меню | `J` или `/guild menu` |
| Создать гильдию | кнопка в меню или `/guild create "Название" ТЕГ` |
| Пригласить | поле «Пригласить игрока» в меню или `/guild invite <ник>` |
| Чат гильдии | `/gc <текст>` |
| Настройки гильдии | меню → «Настройки» в левом нижнем углу (только лидер) |
| Вид таба | Моды → GuildCraft → Настройки → «Группировать по гильдиям» |

Все команды: `/guild help`.

## Настройки сервера

`config/guildcraft-common.toml`:

- `maxMembersBase` — сколько игроков может быть в гильдии (по умолчанию 10).
- `inviteExpireMinutes` — через сколько минут сгорает приглашение (по умолчанию 5).

## Сборка

Нужен JDK 21.

```powershell
.\gradlew.bat build
```

Готовый jar: `build/libs/guildcraft-1.2.0.jar`.

## Лицензия

MIT. Код, тексты и переводы написаны с помощью ИИ-ассистента (Claude).

---

# GuildCraft (English)

Guilds for Minecraft **1.21.1 / NeoForge**: ranks, a guild colour and emblem, a guild-aware player list, no damage between guildmates, and a clean interface in the style of the [IsoMap](https://github.com/Mxlanch0lia/IsoMap) minimap.

- **Guilds and ranks:** leader, officer, member. Invites, kicks, promotion, handing over leadership, disbanding.
- **No friendly fire** inside a guild by default.
- **Player list (Tab):** each guild as "Name [TAG]" in its colour with its players below. Switch to a plain alphabetical list in the mod's config.
- **Guild menu on `J`:** overview, members, browse open guilds, create, settings.
- **Customise:** name (up to 10 characters), tag, colour, one of 12 emblems, description, and a welcome message members see when they join.
- **Guild chat:** `/gc <text>`.

**With IsoMap** (1.4.5 or newer), nearby players show on the map as dots in their guild's colour.

**Install** on both the client and the server (NeoForge 21.1.x, Minecraft 1.21.1).

**License:** MIT. The code, texts and translations were written with the help of an AI assistant (Claude).
