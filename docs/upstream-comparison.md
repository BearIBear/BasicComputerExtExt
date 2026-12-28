# Сравнение BasicComputerExtExt и оригинальной БЭВМ (`bcomp` v2.45)

Статус: **синхронизировано** с `bcomp`, ветка `v2-ng-master`, коммит `49f56bb` (2026-10-13), версия `2.45`.

---

## 1. Сводная матрица после синхронизации

| Параметр | Оригинальная `bcomp` (v2.45) | Модификация `BasicComputerExtExt` (синхронизирована) |
| --- | --- | --- |
| Модули Maven | 6 (`components`, `bcomp-ng`, `bcomp-assembler`, `bcomp-axl`, `bcomp-ng-ui`, `bcomp-api`) | 6 (те же самые) |
| Версионирование сборки | `git-commit-id-plugin` 4.9.10 + `templating-maven-plugin` 3.1.0 + `Version.java` | Синхронизировано |
| ANTLR | `4.9.3`, грамматика в `src/main/antlr4/...` | Синхронизировано (+ `line? EOF` и алиас `РАСШ`) |
| JUnit | `4.13.1` | Синхронизировано |
| `maven-shade-plugin` | `3.5.0` → `bcomp-ng-app-2.45.jar` | Синхронизировано (+ упакован `rsyntaxtextarea`) |
| Режимы `BCompApp` | `gui`, `axl`, `cli`, `dual`, `nightmare`, `decoder` | Синхронизировано (+ алиас `double` для `dual`) |
| Запуск таймера `IO0` | В `BCompApp.main()` для всех интерактивных режимов | Синхронизировано |
| Локализация (i18n) | `Messages` + `MessagesBundle(_ru)` в `components`, `-Dlocale=ru\|en` | Синхронизировано (+ расширенные ключи мода и адреса регистров ВУ) |
| Сигнал / флаг прерывания | `ControlSignal.INTS`, `State.INT`, метка `NOT` | Синхронизировано |
| Вкладки GUI | `BasicView`, `AssemblerView`, опционально `AxlView` | Полный JAR: все 6–7 вкладок; честный JAR (`bcomp-ng-honest-2.45.jar`): `BasicView`, `SimpleAssemblerView` (опционально `AxlView`) |
| Тема GUI | Светлая | Полный JAR: переключатель **Тёмная ↔ Светлая** (`-Dtheme=dark\|light`, включая `AxlView`); честный JAR: светлая |
| Формат регистров в `BasicView` | Двоичный (`hex = false`) | Полный JAR: `hex` (`isHex = true`); честный JAR: двоичный (`isHex = false`) |
| КВУ-4 в `BasicView` | Не подключена (`null`) | Подключена в обоих режимах (`ThirdIO` с учётом `IOCtrlAdv`; в честном — заголовок без подсказок регистров) |

---

## 2. Синхронизированные обновления из оригинальной `bcomp`

### 2.1. Критические исправления багов

- **`BCompNG.g4`**: исправлены `BVS: ( B V S )`, `BCS: ( B C S ) | ( B H I S )`, `BCC: ( B C C ) | ( B L O )`.
- **`ComponentManager` / `CLI` / `GUI` / `Nightmare`**: `SET_REQUEST_INTERRUPT` добавлен в слушатели `Reg.PS` (коммит `2e5c5f2`).
- **`BCompApp`**: `bcomp.startTimer()` вынесен в `main()` для всех интерактивных режимов (включая `nightmare`).
- **`AsmNg`**: проверки `TerminalNode == null` и `offendingSymbol == null`, выброс `AssemblerException` при ошибке парсинга числа в `parseIntFromNumberContext()`.
- **Переименования** (коммит `316f69c`): `State.IRQ` → `State.INT`, `ControlSignal.IRQS` → `ControlSignal.INTS`, `CMA` → `NOT` (`State`, `ControlSignal`, `CPU`, `MicroCode`, `MCDecoder`, `BasicComp`, `ComponentManager`, `Nightmare`).

### 2.2. Новые возможности ассемблера, ядра и CLI

- **Локальные метки `.label`** (`Label.parent`, `Label.getFullName()`, `globalLabelsByAddress`, `.` в `NAME` в `BCompNG.g4`).
- **Отладочная таблица `Program.lineInfo`** (`address → sourceLine`, с учётом пустых строк).
- **Расширенные русские мнемоники и директивы** (`Й`, `НАЧ`, `СЛОВО`, `КОН`, `ПОВТ`, `ЧЁ`, `ШЫРЬ`, `ВЗАД`/`ВЗАДП`, `СЮДА`/`ТУДА`, `УС`/`СК`, `БНЕКА`..`БРРР`, стартовые метки `НАЧАЛО`/`ЕДУ`).
- **`Memory.getRawMemory()`** — подключён в `DebugView` вместо reflection.
- **`CLI`**: добавлена команда `mdecodeall`, поддержан режим `dual` (в дополнение к `double`).
- **`Nightmare`**: полная локализация через `Messages` и отображение версии.

### 2.3. Новые модули и сборка

- **Общая локализация `Messages`** в модуле `components` + `-Dlocale=ru|en` (старые `loc.java` / `loc_ru.java` удалены).
- **Модуль `bcomp-axl`** и опциональная вкладка `AxlView` (`-Dmode=axl`).
- **Модуль `bcomp-api`** (`BCompApi`, `ExecutionResults`, `Registers`, `Utils`, `InternalRuntimeException`).
- **Сборка и версионирование**: `Version.java`, `git-commit-id-plugin` 4.9.10, `templating-maven-plugin` 3.1.0, ANTLR 4.9.3, JUnit 4.13.1, `maven-shade-plugin` 3.5.0, `maven-clean-plugin` 3.5.0.

---

## 3. Сохранённые уникальные доработки `BasicComputerExtExt`

Все собственные расширения модификации сохранены и совместимы с `bcomp` v2.45:

1. **Ассемблер**: `warnings` (в т.ч. предупреждение при `#128..#255`), валидация `ORG` `[0..0x7FF]`, `lastOrgAddress` как `start_address` при отсутствии `START`, `prog : (line? EOL)* line? EOF`, алиас `РАСШ` для `SXTB`, тесты `AsmNgTest.java`.
2. **Редактор кода**: `RSyntaxTextArea` + `dark.xml` + `BCompTokenMaker` (расширен поддержкой локальных меток `.label` и новых русских мнемоник).
3. **Декодер текущей команды**: `InstructionDecoder` + `RegisterView.decodedLabel` над `CR`.
4. **Дополнительные вкладки GUI**: `TraceView` (экспорт CSV/XLSX), `DebugView` (дамп ОЗУ через `getRawMemory()` + watches), `MicrocommandsView` (`MicroCode.customLabels`), `HelpView` (актуализирована под новые мнемоники и локальные метки).
5. **UI/UX и производительность**: тёмная тема, macOS-фиксы (`setCustomButtonStyle`), `preciseDelay` (`System.nanoTime()`), шкала задержек с `F11/F12` label, `CopyOnWriteArrayList` для `openBuses`, `SwingUtilities.invokeLater`, `repaint()` в `BCompPanel`, загрузка `.txt`-программ (`cmdLoadProgramm`), `isHex = true`.
6. **ВУ**: подключённый КВУ-4 (`IOCtrlAdv`), `InputRegisterViewByte` в КВУ-2, адреса регистров в заголовках окон (в `MessagesBundle` / `MessagesBundle_ru`), слайдер `0..10000` мс + текстовое поле в `OutputDevice`, масштабирование окон ВУ.
7. **Прочее**: `Register.setNibble`, null-проверки в `BasicComp.addDestination/removeDestination`, `PassValue`, `ValveCtrlInput`, алиас `-Dmode=double`.
