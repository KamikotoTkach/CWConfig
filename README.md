# CWConfig 2.8.0

aka PaperConfig, VelocityConfig

Конфиги и сообщения для Paper и Velocity на основе [Jackson](https://github.com/FasterXML/jackson) (YAML).
Jackson и snakeyaml внутри перемещены в пакет `ru.cwcode.tkach.config.relocate.*` — импортируйте их оттуда.

## Подключение

```xml
<dependency>
  <groupId>ru.cwcode.tkach.config</groupId>
  <artifactId>PaperConfig</artifactId> <!-- или VelocityConfig -->
  <version>2.8.0</version>
  <scope>provided</scope>
</dependency>
```

В `plugin.yml` — зависимость от `CWConfig` (Velocity: `cwconfig`).

## Конфиг через MineDI (основной способ)

Плагин на `PaperPlatform`/`VelocityPlatform` из MineDI уже создаёт `YmlConfigManager`, команды и веб-редактор.
Конфиг — класс с аннотацией `@Config`, наследник `ReloadableYmlConfig`:

```java
@Config
public class Properties extends ReloadableYmlConfig {
  int maxPlayers = 10;
  Message greeting = new Message("<green>Привет, <player>");

  @Override
  public void validate(List<String> problems) {
    if (maxPlayers <= 0) problems.add("maxPlayers должен быть больше нуля");
  }
}
```

- Файл — `<папка плагина>/Properties.yml`; нет файла — создаётся со значениями по умолчанию.
- Конфиг внедряется в бины как обычная зависимость; после перезагрузки бин подменяется и приходит
  `ConfigReloadEvent` — из команды, веб-редактора, `config fetch` и `config.reload()` одинаково.
- Требования к классу: ровно один конструктор без аргументов; поля читаются напрямую, геттеры не нужны.

Без MineDI: `new YmlConfigManager(new PaperPluginConfigPlatform(plugin))` и `manager.load("Имя", Класс.class)`.

## Поведение при ошибках

- Битый yml: копия в `<папка плагина>/backups/<имя> <время>.yml` с пометкой строки, конфиг работает на
  значениях по умолчанию. Нечитаемый файл (кодировка, права) обрабатывается так же.
- Неизвестные ключи игнорируются и исчезают при следующей записи файла.
- При выключении сервера все конфиги сохраняются (`saveAll`).
- Состояние загрузки каждого конфига — `ConfigManager.findLoadState(имя)` / `getLoadStates()`
  (`READ`, `CREATED`, `FALLBACK`, замечания из `validate`).

## Только чтение

`@ReadOnly` на классе запрещает запись файла (`save`, `saveAll`, `config save`, веб-редактор), кроме
создания отсутствующего. Конфиг, в файле которого есть `${ПЕРЕМЕННАЯ}` окружения, считается только для
чтения автоматически — чтобы секреты не попали в файл.

## Длительности

Поле `TimeSpan` читает `30s`, `5m`, `2h`, `1d`, `10t`, `500ms` и сочетания (`1h 30m`); голое число — секунды.
`.ticks()`, `.millis()`, `.seconds()`, `.toDuration()`; в файл пишется исходный текст. В сообщениях
`TimeSpan`, `Duration` и `Instant` выводятся тегами `<left>`, `<left:long>`, `<left:short>`, `<when>`,
`<when:'dd.MM'>`; названия единиц — `plugins/CWConfig/TimeFormat.yml`.

## Репозитории

Набор записей с ключом в одном файле — `YmlRepository<K, E>` с аннотацией `@Config`:
`getOrNull`, `put`, `remove`, `list`, `keys`, `computeIfAbsent`, `map()` (живое представление только
для чтения, не копия).

Вторичные индексы объявляются полем и строятся при первом обращении; `put`, `remove` и загрузка их сбрасывают:

```java
final transient UniqueIndex<String, Quest> byName = uniqueIndex(Quest::getName); // byName.get("…")
final transient GroupIndex<String, Quest> byGroup = groupIndex(Quest::getGroup); // byGroup.get("…") → List
```

Изменили индексируемое поле записи на месте — вызовите `invalidateIndexes()`.

## Числа, флаги и строки в сообщениях

`<n:'#,##0'>` — формат числа, `<n:plural:'игрок':'игрока':'игроков'>` — слово в нужной форме,
`<flag:'да':'нет'>` — выбор по флагу. Текст с переносами строк в чате поддерживает `<if:…>` и разворот списков,
как лор.

## Подтипы и модули Jackson

```java
manager.registerSubtype(RestorePartyAction.class, "restoreParty"); // подтип для полиморфного поля
manager.module(simpleModule);                                      // свой модуль
childManager.inherit(commonsManager); // все модули и подтипы другого менеджера, в том числе будущие
```

Регистрация сбрасывает кеш десериализаторов этого менеджера и всех наследников, настройки маппера
(например `InjectableValues` от MineDI) сохраняются. Ограничение: конфиг, прочитанный до регистрации
подтипа, увидит его только после перезагрузки.

## Тесты

Настройки боевого маппера без платформы: `ConfigMappers.yaml()`, `ConfigMappers.json()` или
`ConfigMappers.defaults(свойMapper)`; Paper-типы (`ItemStack`, `Location`…) — `PaperConfigMappers.defaults(...)`.
Объекты с полем `Message` требуют подменённого `MiniLocale`.

## Команды

`config reload|save|backup|fetch|share <имя>` и массовые варианты — MineDI регистрирует их сам; вручную —
`ReloadCommands.get(manager)`.

## Веб-редактор

Текстовый (monaco-yaml) и визуальный (json-editor) редактор, порт по умолчанию 2025.

Полезно знать: [аннотации Jackson](https://www.baeldung.com/jackson-annotations), особенно полиморфизм и `@JsonCreator`.
