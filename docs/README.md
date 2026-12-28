# Документация BasicComputerExtExt (БЭВМ-мод)

Документация по модификации **BasicComputerExtExt** — форку **Базовой ЭВМ NextGen (v2)**, синхронизированному с оригинальной `bcomp` (`v2-ng-master`, версия `2.45`, коммит `49f56bb`), с сохранением всех собственных улучшений: тёмной темы, подсветки синтаксиса, декодера текущей команды, трассировки в CSV/XLSX, отладчика памяти, встроенной таблицы микрокоманд, справки и поддержки macOS.

> [!NOTE]
> Существующая папка [`doc/`](../doc) сохраняет устаревшую HTML-документацию модели v1. Актуальная документация по архитектуре модификации и результатам синхронизации с оригинальной БЭВМ (`bcomp` v2.45) находится здесь, в `docs/`.

## Состав модулей Maven

Проект собирается под **Java 8** (`1.8`) и содержит 6 модулей (см. корневой [`pom.xml`](../pom.xml)):

| Модуль | Версия | Назначение | Ключевые особенности |
| --- | --- | --- | --- |
| `components` | `2.45` | Примитивы цифровой логики и общая локализация | `Register.setNibble`, `PassValue`, `ValveCtrlInput`, **`Memory.getRawMemory()`**, **`Messages` / `MessagesBundle` / `MessagesBundle_ru`** (с расширенными заголовками ВУ) |
| `bcomp-ng` | `2.45` | Модель `CPU`, контроллеров ВУ, таймера, микропрограммы и версионирования | Переименование **`State.INT` / `ControlSignal.INTS` / `NOT`**, **`Version.java`** (`templating-maven-plugin`), `MicroCode.customLabels` и null-проверки в `BasicComp` |
| `bcomp-assembler` | `2.45` | Двухпроходный ассемблер на базе ANTLR `4.9.3` | `BCompNG.g4` в `src/main/antlr4/...`, багфиксы `BVS`/`BLO`/`BHIS`, **локальные метки `.label`**, **`Program.lineInfo`**, расширенные русские мнемоники, а также доработки мода: `warnings`, валидация `ORG`, `lastOrgAddress`, `line? EOF`, `РАСШ` |
| `bcomp-axl` | `2.45` | Компилятор C-подобного языка `axl` в ассемблер v2-ng | Синхронизирован из `bcomp` (`Axl.g4`, `Ast*`, `Gen`, `Intrinsics`, `AxlEditorPanel`, `Cli`, примеры и 15 тест-классов) |
| `bcomp-ng-ui` | `2.45` | Swing GUI, CLI, Nightmare и декодер микрокоманд | `rsyntaxtextarea` 3.1.1, тёмная тема, `BCompTokenMaker` (с `.label` и новыми мнемониками), `InstructionDecoder`, `TraceView`, `DebugView` (без reflection), `MicrocommandsView`, `HelpView`, опциональная **`AxlView`**, КВУ-4, `preciseDelay`, `Messages`, `mdecodeall` |
| `bcomp-api` | `2.45` | Публичное Java API для автоматической проверки и трассировки программ | Синхронизирован из `bcomp` (`BCompApi`, `ExecutionResults`, `Registers`, `Utils`, `InternalRuntimeException`) |

## Сборка и зависимости

- **JDK**: `1.8` (`maven.compiler.source` / `target = 1.8`).
- **Версионирование**: `git-commit-id-plugin` **4.9.10** + `templating-maven-plugin` **3.1.0** (`Version.java`).
- **Зависимости и плагины**:
  - `org.antlr:antlr4-runtime` и `antlr4-maven-plugin` **4.9.3**.
  - `com.fifesoft:rsyntaxtextarea` **3.1.1** (упакован только в полный `bcomp-ng-app-2.45.jar`, отсутствует в честном `bcomp-ng-honest-2.45.jar`).
  - `junit:junit` **4.13.1**.
  - `maven-shade-plugin` **3.5.0** — собирает **два** исполняемых JAR в корне репозитория:
    - `bcomp-ng-app-2.45.jar` (точка входа `BCompApp`) — полный мод с тёмной/светлой темой (кнопка переключения в верхней панели, `-Dtheme=dark|light`), подсветкой синтаксиса, декодером над `CR`, дополнительными вкладками (`Трассировка`, `Отладка`, `Микрокоманды`, `Справка`, опционально `AXL`) и КВУ-4.
    - `bcomp-ng-honest-2.45.jar` (точка входа `HonestBCompApp`) — **«честная» версия**, визуально совпадающая с оригинальной `BCompNG 2.45` (светлая схема, двоичные регистры, 2 вкладки, обычный `JTextArea`, без подсказок регистров в заголовках ВУ), но сохраняющая незаметные улучшения (производительность, `preciseDelay`, потокобезопасность, поддержка macOS, адаптивное масштабирование ВУ, работающая КВУ-4, исправления компилятора).
  - `maven-clean-plugin` **3.5.0** — удаляет старые `bcomp-ng-*.jar` при `mvn clean`.

## Режимы запуска и системные свойства JVM

```bash
java [options] -jar bcomp-ng-app-2.45.jar      # полная версия с переключателем тем
java [options] -jar bcomp-ng-honest-2.45.jar   # честная версия (как оригинал)
```

| Свойство | Значения | По умолчанию | Описание |
| --- | --- | --- | --- |
| `-Dmode` | `gui`, `honest`, `axl`, `cli`, `dual`, `double`, `nightmare`, `decoder` | `gui` | Режим запуска (`honest` включает честный вид; `axl` добавляет вкладку компилятора AXL; `dual` и алиас `double` запускают GUI и CLI одновременно; таймер `IO0` стартует для всех интерактивных режимов в `BCompApp`) |
| `-Dtheme` | `dark`, `light` | `dark` (в `honest` всегда `light`) | Начальная тема интерфейса (в полной версии переключается кнопкой в верхней панели окна) |
| `-Dlocale` | `ru`, `en` (и др. BCP-47 теги) | системная локаль | Язык интерфейса, CLI, ошибок ядра и `Program` через `Messages.setLocale()` |
| `-Dcode` | путь к файлу | не задан | Автоматическая компиляция (`AsmNg`, UTF-8) и загрузка программы при старте с выводом `warnings` и `errors` в `stdout` |
| `-Ddebuglevel` | целое число | `0` | Уровень отладочного вывода процессора |

## Оглавление

1. [Архитектура и возможности модификации (`architecture-and-mod-features.md`)](architecture-and-mod-features.md) — подробное описание всех возможностей `components`, `bcomp-ng`, `bcomp-assembler`, `bcomp-axl`, `bcomp-ng-ui` и `bcomp-api`.
2. [Сравнение с оригинальной БЭВМ и статус синхронизации (`upstream-comparison.md`)](upstream-comparison.md) — матрица различий, перечень синхронизированных обновлений из `bcomp` (`49f56bb` / v2.45) и сохранённые уникальные доработки модификации.

### Дополнительные технические материалы

- [Индекс документации (`index.md`)](index.md)
- [Архитектура (`architecture.md`)](architecture.md)
- [Система команд (`isa.md`)](isa.md)
- [Микропрограммное управление и микрокод (`microcode.md`)](microcode.md)
- [Ассемблер и грамматика BCompNG (`assembler.md`)](assembler.md)
- [Подсистема ввода-вывода и ВУ (`io-subsystem.md`)](io-subsystem.md)
- [Руководство по интерфейсам (`ui-guide.md`)](ui-guide.md)
- [Анализ кодовой базы (`bugs-and-improvements.md`)](bugs-and-improvements.md)
