# Архитектура и возможности BasicComputerExtExt

`BasicComputerExtExt` базируется на архитектуре оригинальной БЭВМ v2.45 (подробное описание базового устройства `CPU`, шин, регистров, ВУ, `bcomp-axl` и `bcomp-api` см. в `bcomp/docs/`). После синхронизации с `bcomp` (`49f56bb`) модификация включает все обновления upstream и сохраняет собственные расширения.

---

## 1. Модуль `components`

- **Общая локализация (`Messages`, `MessagesBundle`, `MessagesBundle_ru`)**: централизованный i18n-бандл для ядра, ассемблера, CLI, GUI, AXL, виджетов ВУ и Nightmare. Расширен дополнительными ключами мода (`gui.dev.io4`, `gui.app.help`, `gui.btn.load_program`, `gui.delay.max`, `gui.delay.ms`, `gui.io.delay.ms`) и подробными заголовками окон ВУ с адресами регистров (`DR`/`SR`/`MR`).
- **`Memory.getRawMemory()`**: добавлен прямой доступ к `long[] memory`, благодаря чему `DebugView` работает без reflection.
- **Специфика мода**:
  - сохранён метод `Register.setNibble(int nibble, int which)` (используется в `InputRegisterView` для 16-ричного ввода в `IR`);
  - присутствуют дополнительные классы `PassValue` и `ValveCtrlInput`.

---

## 2. Модуль `bcomp-ng`

- **Синхронизированное именование из upstream**:
  - флаг прерывания `State.INT` (ранее `IRQ`);
  - управляющий сигнал `ControlSignal.INTS` (ранее `IRQS`, в `MCDecoder` выводится как `"INTS"`);
  - метка микропрограммы `NOT` (ранее `CMA`).
- **Версионирование сборки**: добавлен шаблон `src/main/java-templates/Version.java` (`templating-maven-plugin` `3.1.0`) и методы `BasicComp.getVersionBrief()` / `getVersionFull()`.
- **Локализация ошибок**: `BasicComp.loadProgram()` и `ProgramBinary` используют `Messages.get(...)`.
- **Специфика мода**:
  - null-безопасные `BasicComp.addDestination(SignalListener[])` и `removeDestination(SignalListener[])`;
  - редактируемые метки микропрограммы в `MicroCode`: массив `customLabels = new String[256]`, методы `setLabel(int, String)`, `getOriginalLabel(int)`, `getOriginalMicroCommand(int)` для `MicrocommandsView`.

---

## 3. Модуль `bcomp-assembler`

- **Грамматика ANTLR `4.9.3`**: перенесена в `bcomp-assembler/src/main/antlr4/ru.ifmo.cs.bcomp.grammar/BCompNG.g4`; старые вручную сгенерированные классы ANTLR 4.8 удалены, генерация выполняется автоматически в `target/generated-sources/antlr4`.
- **Объединённые возможности**:
  - Исправлены upstream-баги `BVS: ( B V S )`, `BCS: ( B C S ) | ( B H I S )`, `BCC: ( B C C ) | ( B L O )`.
  - Добавлена поддержка **локальных меток** (`.label`, `Label.parent`, `Label.getFullName()`, `globalLabelsByAddress`).
  - Добавлена отладочная таблица **`Program.lineInfo`** (`address → sourceLine`) с корректным учётом пустых строк.
  - Добавлены расширенные русские мнемоники и директивы (`НАЧ`, `СЛОВО`, `КОН`, `ПОВТ`, `ЧЁ`, `ШЫРЬ`, `ВЗАД`/`ВЗАДП`, `СЮДА`/`ТУДА`, `УС`/`СК`, ветвления `БНЕКА`..`БРРР`, буква `Й`, стартовые метки `НАЧАЛО`/`ЕДУ`).
  - Сохранено старое имя `РАСШ` для `SXTB` (наряду с `ШЫРЬ`) и правило `prog : (line? EOL)* line? EOF;` (файлы без завершающего `\n`).
  - Добавлены null-проверки (`TerminalNode`, `offendingSymbol`) и выброс `AssemblerException` в `parseIntFromNumberContext(nc, parser)`.
  - Сохранены **`warnings`** (в т.ч. предупреждение при `#128..#255`), проверка диапазона `ORG` `[0..0x7FF]`, **`lastOrgAddress`** как `start_address` при отсутствии `START`, и точные сообщения ошибок, проверяемые `AsmNgTest`.
  - Сообщения `Program` переведены на `Messages`.

---

## 4. Новые модули `bcomp-axl` и `bcomp-api`

- **`bcomp-axl`**: полная копия компилятора C-подобного языка `axl` из `bcomp` (`Axl.g4`, `AstBuilder`, `Ast`, `Gen`, `Intrinsics`, `AxlCompiler`, `AxlEditorPanel`, `AxlLoadHandler`, `Cli`, примеры и тесты). В GUI подключается вкладкой `AxlView` при запуске с `-Dmode=axl`.
- **`bcomp-api`**: полная копия публичного API из `bcomp` (`BCompApi`, `ExecutionResults`, `Registers`, `Utils`, `InternalRuntimeException`, `BCompAPITest`).

---

## 5. Модуль `bcomp-ng-ui`

### Точка входа, локализация и режимы (`BCompApp`, `GUI`, `CLI`, `Nightmare`)

- **`BCompApp`**: вызывает `applyLocale()` (`-Dlocale=ru|en`), выводит `BCompNG <versionFull>` в `stderr`, запускает `bcomp.startTimer()` до диспетчеризации всех интерактивных режимов (включая `nightmare`), поддерживает `gui`, `axl`, `cli`, `dual`/`double`, `nightmare`, `decoder`, а при `-Dcode` выводит и `warnings`, и `errors`.
- **`GUI`**: перегруженный конструктор `GUI(BasicComp, boolean axlEnabled)`, заголовок окна `Messages.get("gui.app.basename") + " " + bcomp.getVersionBrief()`, вкладки `BasicView`, `AssemblerView`, опционально `AxlView`, `TraceView`, `DebugView`, `MicrocommandsView`, `HelpView`.
- **`CLI`**: переведён на `Messages`, добавлена команда **`mdecodeall`**, сохраняет вывод `warnings` в команде `asm`.
- **`Nightmare`**: переведён на `Messages`, обновлён сигнал `INTS` и `SET_REQUEST_INTERRUPT` для `PS`, заголовок окна включает `bcomp.getVersionBrief()`.

### Подписки на сигналы и производительность (`ComponentManager`, `MemoryView`, `BCompPanel`)

- В `SignalListener` для `Reg.CR` используется `INTS`; в `SignalListener` для `Reg.PS` добавлен **`SET_REQUEST_INTERRUPT`** (коммит `2e5c5f2`).
- Вся локализация переведена со старых `loc`/`loc_ru` (удалены) на `ru.ifmo.cs.components.Messages`.
- Сохранены все доработки мода: `CopyOnWriteArrayList` для `openBuses`, `preciseDelay()` на `System.nanoTime()` со шкалой `{0, 1, 2, 5, 10, 25, 50, 100, 250, 500, 1000}` мс и live-меткой `F11/F12`, `SwingUtilities.invokeLater` в `MemoryView`/`RunningCycleView`/`FlagView`, перерисовка стрелок через `repaint()`, кнопка загрузки `.txt`-программ (`cmdLoadProgramm()`).

### Тёмная/светлая тема, честный режим, редактор, декодер и дополнительные вкладки

- **Переключение тем (`DisplayStyles`)**: две палитры (`DARK` / `LIGHT`, последняя повторяет цвета оригинальной `BCompNG`), запуск через `-Dtheme=dark|light` и мгновенное переключение кнопкой в верхней панели `GUI` (включая `AxlEditorPanel`, `RSyntaxTextArea` `dark.xml`/`default.xml`, `TraceView`, `MicrocommandsView`, `HelpView`, схему и окна ВУ).
- **Честный режим (`HonestBCompApp`, `bcomp-ng-honest-2.45.jar`, `-Dmode=honest`)**:
  - визуально соответствует оригинальной `BCompNG 2.45` (светлая тема, `900×580`, заголовок `BCompNG <version>`, двоичные регистры и побитовый `InputRegisterView`, 2 вкладки: `BasicView` + `SimpleAssemblerView` без `RSyntaxTextArea`, оригинальные заголовки ВУ из `*.orig`, компактный слайдер `10^0..10^3` мс в `OutputDevice`, без кнопки «Загрузить программу...», без метки задержки и без декодера над `CR`);
  - сохраняет незаметные улучшения: `preciseDelay` (`System.nanoTime()`), `CopyOnWriteArrayList`, `SwingUtilities.invokeLater`, `repaint()` шин, поддержка macOS (`JButton.buttonType = "square"`), адаптивное масштабирование ВУ, рабочая КВУ-4 (`ThirdIO` с учётом `IOCtrlAdv`), все исправления ядра/ассемблера (`BVS`, `BLO`/`BHIS`, `warnings`, `ORG`, `lastOrgAddress`, `line? EOF`, `SET_REQUEST_INTERRUPT`).
- **`BasicView`**: в полном моде `isHex = true`, в честном — `isHex = false`; КВУ-4 подключена в обоих режимах (`ThirdIO(ioctrls[4], "gui.dev.io4")` с учётом `IOCtrlAdv`).
- **`AssemblerView` + `BCompTokenMaker`**: `RSyntaxTextArea` с темами `dark.xml`/`default.xml`, фолдингом, выводом `warnings`, передачей скомпилированной `Program` в `InstructionDecoder`. В `BCompTokenMaker` добавлена подсветка **локальных меток `.label`** и **всех новых русских мнемоник, директив и регистров**.
- **`AxlView` + `AxlEditorPanel`**: вкладка C-подобного языка `axl` (`-Dmode=axl`) с поддержкой динамического переключения тёмной и светлой темы (`applyTheme(boolean dark)`).
- **`InstructionDecoder` + `RegisterView.decodedLabel`**: отображает текущую команду над `CR`.
- **`TraceView`**: трассировка выполнения программы с экспортом в CSV и XLSX.
- **`DebugView`**: дамп всего ОЗУ (`0x800` ячеек) **через `memory.getRawMemory()` без reflection** и панель отслеживания адресов (watches).
- **`MicrocommandsView`**: таблица `00`–`FF` с подсветкой `MP` (таймер 40 мс), редактированием МК/меток и контекстным меню сброса.
- **`HelpView`**: встроенная HTML-справка (заголовок через `Messages.get("gui.app.help")`), обновлённая таблица команд (добавлены новые русские мнемоники, исправлены `CALL`/`ST`, добавлен раздел про локальные метки `.label` и стартовые метки `НАЧАЛО`/`ЕДУ`).
- **Окна ВУ (`ui.io`)**: полностью переведены на `Messages`, при этом сохранены адреса регистров в заголовках, `InputRegisterViewByte` в `SecondIO`, слайдер `0..10000` мс с текстовым полем в `OutputDevice` и динамическое масштабирование виджетов.
