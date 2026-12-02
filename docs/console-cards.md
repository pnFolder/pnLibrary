# Свои консольные карточки

`context.getMessages().card(...)` собирает карточку в стиле библиотеки. Ни один блок не обязателен, порядок любой.
`box(title)` остаётся для стартовых сводок.

```java
context.getMessages().card(ChatTone.FAILURE, "ПРОВЕРКА МАРШРУТИЗАЦИИ")
    .solid()
    .record(LogLevel.ERROR, "routing misconfigured")
    .owner("x.x", "проблемы конфигурации — работа продолжена")
    .blank()
    .detail("Конфиг", "plugins/pnauth/config.yml")
    .detail("Прокси", "velocity.toml")
    .blank()
    .section("Что проверить", problems)
    .blank()
    .status("Плагин продолжает работу • /pnauth reload")
    .send();
```

## Начало

| Вызов | Вид |
|---|---|
| `card("ЗАГОЛОВОК")` | нейтральный, значения белые |
| `card(ChatTone.FAILURE, "ЗАГОЛОВОК")` | маскот, значения и статус в цвете тона |

## Раскраска

| Режим | Что делает |
|---|---|
| `STANDARD` (по умолчанию) | стиль библиотеки: сиреневая рамка, серые ветки, акценты цветом тона |
| `.solid()` | вся карточка одним цветом, ваши цвета в тексте убираются |
| `.alert()` | рамка, маскот, ветки и заголовок цветом тона, текст деталей белый |

`.color(TextColor)` заменяет цвет тона; консоль показывает ближайший классический цвет.

## Блоки

- `mascot(face, headline[, subtitle])`, `owner(face, subtitle)` (сам берёт `плагин@модуль версия`), `owner(face, plugin, module, version, subtitle)`.
- `detail(label, value)`, `details(map)`: соседние строки образуют таблицу с `┌ ├ └`.
- `section(title)`, `item(text)`, `items(list)`, `section(title, list)`.
- `tree(CardTree.of("корень", CardTree.of("ветка").leaves("а", "б")))`.
- `line(text | Component)`, `divider(title)`, `blank()`, `support()` / `support(url)`, `status(text)`.

Длинные `item` и узлы дерева переносятся по пробелам с сохранением веток; пути и ссылки не разрываются.

## Вывод

- `render()` возвращает строки без печати, `send()` / `show()` печатает в консоль без `[WARN]`/`[ERROR]`.
- `record(level, summary)` сразу пишет краткую запись в чёрный ящик, в консоль ничего не выводит.
