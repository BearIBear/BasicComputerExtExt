# Каталог найденных ошибок и архитектурных улучшений

В данном документе представлен детальный технический аудит кодовой базы **BasicComputerExtExt** (включая модули `bcomp-ng`, `bcomp-assembler`, `components` и `bcomp-ng-ui`). В ходе статического анализа и ревизии исходного кода были выявлены критические дефекты транслятора, логические ошибки эмуляции процессора, проблемы многопоточности и потокобезопасности GUI, а также сформирован перечень рекомендаций по архитектурной модернизации.

---

## 1. Каталог выявленных дефектов и багов

### Дефект 1: Критическая ошибка лексера в грамматике `BCompNG.g4` (Инверсия ветвления `BVS` / `BVC`)
* **Файл:** [`bcomp-assembler/.../grammar/BCompNG.g4`](file:///c:/Programming/BasicComputerExtExt/bcomp-assembler/src/main/java/ru/ifmo/cs/bcomp/grammar/BCompNG.g4), строки 265–266:
  ```antlr
  BVS: ( B V C ) ;
  BVC: ( B V C ) ;
  ```
* **Суть проблемы:** Правило для токена `BVS` (Branch on oVerflow Set — переход по наличию переполнения `V = 1`) ошибочно составлено из букв `B V C` вместо `B V S`.
* **Последствия:**
  1. При написании инструкции `BVS` в исходном коде лексер не распознает токен как команду перехода и выдает синтаксическую ошибку (либо принимает его за имя метки).
  2. При написании инструкции `BVC` (Branch on oVerflow Clear — `V = 0`) лексер находит совпадение с токеном `BVS`, так как правило `BVS` объявлено в файле грамматики раньше, чем `BVC`!
  3. В результате транслятор ассемблирует команду `BVC` в опкод `0xF600` (`Instruction.BVS`) вместо `0xF700` (`Instruction.BVC`). Логика проверки переполнения в программах оказывается полностью инвертированной!
* **Статус:** Исправлено в `BCompNG.g4`.

---

### Дефект 1b: Инверсия беззнаковых псевдонимов ветвления `BLO` / `BHIS` в грамматике `BCompNG.g4`
* **Файл:** [`bcomp-assembler/.../grammar/BCompNG.g4`](file:///c:/Programming/BasicComputerExtExt/bcomp-assembler/src/main/java/ru/ifmo/cs/bcomp/grammar/BCompNG.g4), строки 263–264:
  ```antlr
  BCS: ( B C S ) | ( B L O );
  BCC: ( B C C ) | ( B H I S );
  ```
* **Суть проблемы:**
  В АЛУ БЭВМ вычитание реализовано через сумматор с инверсией операнда и переносом: `A - B = A + ~B + 1`.
  При $A \ge B$ (беззнаковое "выше или равно") перенос формируется ($C = 1$), поэтому условие $C = 1$ соответствует `BHIS` (Branch if Higher or Same), а не `BLO`.
  При $A < B$ (беззнаковое "строго меньше") перенос отсутствует ($C = 0$), поэтому условие $C = 0$ соответствует `BLO` (Branch on LOwer).
  В грамматике `BCompNG.g4` эти псевдонимы были перепутаны местами: `BLO` был привязан к `BCS`, а `BHIS` — к `BCC` (в противоречие с собственной справочной таблицей `HelpView.java`).
* **Последствия:**
  Команда `BLO` компилировалась в опкод `0xF400` (`BCS`), срабатывающий при $A \ge B$, а `BHIS` — в `0xF500` (`BCC`), срабатывающий при $A < B$.
* **Статус:** Исправлено в `BCompNG.g4` (`BCS: ( B C S ) | ( B H I S );`, `BCC: ( B C C ) | ( B L O );`).

---

### Дефект 2: Ошибка "Off-by-one" и потеря меток в директиве `DUP` ассемблера
* **Файл:** [`bcomp-assembler/.../assembler/AsmNg.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-assembler/src/main/java/ru/ifmo/cs/bcomp/assembler/AsmNg.java), строки 231–251:
  ```java
  DupArgumentContext dactx = ctx.dupArgument();
  if (dactx != null) {
      Integer count = parseIntFromNumberContext(dactx.count().number());
      ...
      for (int mm = 1; mm < count; mm++) {
          MemoryWord dupm = new MemoryWord();
          dupm.address = address++;
          dupm.value = whatnum;
          memory.put(dupm.address, dupm);
      }
      return;
  }
  memory.put(m.address, m);
  address++;
  ```
* **Суть проблемы:**
  1. Цикл генерации ячеек выполняется `count - 1` раз: от `mm = 1` до `mm < count`.
  2. После цикла стоит оператор `return;`, который прерывает метод до выполнения строк `memory.put(m.address, m); address++;`.
* **Последствия:**
  1. Директива `WORD N DUP (val)` создает ровно $N - 1$ ячейку в памяти вместо $N$. Например, `10 DUP (0)` выделит только 9 ячеек памяти.
  2. Первоначальный объект `m`, в который была привязана пользовательская метка строки (`m.label = l`), уничтожается сборщиком мусора и не попадает в `memory`. В итоге метка массива теряет привязку к сгенерированному слову памяти.
* **Статус:** Исправлено в `AsmNg.java` (проверка `DupArgumentContext` предотвращает дублирующую генерацию слова вложенным `WordArgumentContext`; первый элемент сохраняет `m.label`, ровно $N$ слов помещаются в память, а также поддержана дупликация ссылок на метки `$label`). Покрыто тестами `testAsmNgDup` и `testAsmNgDupWithLabelReference`.

---

### Дефект 3: Ошибка регистрации управляющего вентиля `COML` в ядре процессора (NPE)
* **Файл:** [`bcomp-ng/.../CPU.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng/src/main/java/ru/ifmo/cs/bcomp/CPU.java), строки 198–200:
  ```java
  // Pass complemented value when COML is on
  clock1.addDestination(c = new Complement(left, DATA_WIDTH, 0, COML.ordinal(), lcom));
  valves.put(COMR, c);
  ```
* **Суть проблемы:** Вместо ключа `ControlSignal.COML` вентиль инвертора левой шины ошибочно регистрируется в карте `valves` под ключом `ControlSignal.COMR`.
* **Последствия:**
  1. Вентиль для `COMR` затирается вентилем для `COML`.
  2. Значение `valves.get(ControlSignal.COML)` остается равным `null`.
  3. Любая попытка отладочного мониторинга или подписки на сигнал `COML` через вызовы `cpu.addDestination(ControlSignal.COML, ...)` приводит к мгновенному падению с `NullPointerException`.
* **Статус:** Исправлено в `CPU.java` (`valves.put(COML, c);`). Покрыто тестом `testComlAndComrValves`.

---

### Дефект 4: Ложное распознавание шестнадцатеричных данных как адресов в `cmdLoadProgramm`
* **Файл:** [`bcomp-ng-ui/.../components/ComponentManager.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/components/ComponentManager.java), строки 620–637:
  ```java
  while (file.hasNext()) {
      String line = file.nextLine().trim();
      if(!line.isEmpty()) {
          if (line.substring(line.length() - 1).equals("a")) {
              String addr = line.replaceFirst(".$", "");
              Integer value = Integer.parseInt(addr, 16);
              cpu.getRegister(Reg.IR).setValue(value);
              cpu.executeSetAddr();
          } else {
              Integer value = Integer.parseInt(line, 16);
              cpu.getRegister(Reg.IR).setValue(value);
              cpu.executeWrite();
          }
      }
  }
  ```
* **Суть проблемы:**
  1. Проверка `line.substring(line.length() - 1).equals("a")` проверяет только символ `'a'` на конце строки.
  2. Любое корректное 16-битное число, младшая шестнадцатеричная цифра которого равна `a` (например, `000a`, `123a`, `EE0a`, `F10a` — ровно 6.25% всех возможных кодов и данных), ошибочно опознается как команда ввода адреса! Опкод обрезается, и процессор выполняет `SetAddr` вместо записи слова в память.
  3. Проверка регистрозависима: директива адреса в верхнем регистре (например, `479A`) не распознается как адрес и записывается как данные.
  4. Объект `Scanner file` не обернут в `try-with-resources`. При возникновении `NumberFormatException` файловый дескриптор остается заблокированным.
* **Статус:** Исправлено в `ComponentManager.java` (использовано регулярное выражение `^[0-9a-f]{1,3}a$`, корректно отсекающее 4-значные данные данных от 1-3-значных адресов, добавлен парсинг суффикса 'A' без учета регистра, стриппинг комментариев через `;` и блок `try-with-resources`).

---

### Дефект 5: Ошибочное использование ширины шины адреса вместо адреса ячейки в `MemoryView`
* **Файл:** [`bcomp-ng-ui/.../components/MemoryView.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/components/MemoryView.java), строки 78–84:
  ```java
  private int getPage() {
      return getPage((int)mem.getAddrWidth());
  }
  public void updateLastAddr() {
      lastPage = getPage();
  }
  ```
* **Суть проблемы:** Метод `mem.getAddrWidth()` возвращает разрядность шины адреса (константу `11`), а не адрес обращения к памяти. Метод `updateLastAddr()` рассчитывает страницу как `11 & ~0xF = 0`, всегда возвращая нулевую страницу независимо от текущего значения регистра адреса.
* **Статус:** Исправлено в `MemoryView.java` (`getPage((int)mem.getLastAccessedAddress())`).

---

### Дефект 6: Отсутствие обработки горячих клавиш F1, F2, F3 в основном интерфейсе
* **Файл:** [`bcomp-ng-ui/.../components/ComponentManager.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/components/ComponentManager.java), строки 182–230.
* **Суть проблемы:** В официальной документации (`gui.html`) указано, что клавиши F1, F2, F3 устанавливают готовность ВУ 1, 2 и 3 соответственно. Однако в коде `keyListener` класса `ComponentManager` обработчики для `KeyEvent.VK_F1`, `VK_F2`, `VK_F3` отсутствовали (они были реализованы только в устаревшем классе `Nightmare.java`).
* **Статус:** Исправлено в `ComponentManager.java` (добавлены обработчики `VK_F1`, `VK_F2`, `VK_F3`, вызывающие `ioctrls[i].setReady()`).

---

### Дефект 7: Нарушение потокобезопасности Swing (EDT) в периферийных устройствах
* **Файлы:** [`TextPrinter.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/io/TextPrinter.java), [`OutputDevice.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/io/OutputDevice.java), [`SevenSegmentDisplay.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/io/SevenSegmentDisplay.java), [`Ticker.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/io/Ticker.java), [`Keyboard.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/io/Keyboard.java).
* **Суть проблемы:** Фоновый поток `Thread timer` вызывал `actionPerformed(value)`, который напрямую модифицировал компоненты Swing (`text.setText("")`, `text.append(...)`, `ssd[pos].repaint()`, `ticker.repaint()`) из не-EDT потока без использования `SwingUtilities.invokeLater()`. Это приводило к гонкам потоков и зависаниям интерфейса при интенсивном выводе данных. Кроме того, при вызове `actionPerformed` до инициализации GUI (`getContent()`) возникал `NullPointerException`, поле `sleeptime` не имело модификатора `volatile` (приводя к отсутствию видимости изменений задержки между потоками), а в `TextPrinter` при получении кода backspace (8) на пустом поле выбрасывалось `BadLocationException`. В `Keyboard.java` поле `charset` было `null` до вызова `getContent()`.
* **Статус:** Исправлено в Этапе 2:
  1. В `OutputDevice.java` фоновый таймер передает `actionPerformed(data)` строго в очередь Swing через `SwingUtilities.invokeLater()`, переменная `sleeptime` сделана `volatile long`, добавлен метод `stopDevice()` для корректного завершения потока, а сам таймер помечен как поток-демон (`setDaemon(true)`).
  2. Во всех устройствах вывода (`TextPrinter.java`, `SevenSegmentDisplay.java`, `Ticker.java`) добавлен защитный барьер `SwingUtilities.isEventDispatchThread()` с автоматической пересылкой в EDT и проверки на `null` для компонентов GUI до их инициализации.
  3. В `TextPrinter.java` обеспечено безопасное удаление последнего символа с проверкой длины строки и добавлен метод `getText()`.
  4. В `Keyboard.java` кодировка по умолчанию инициализирована `"KOI8-R"`.
  5. В `IODevice.java` метод `activate()` защищен от вызова вне EDT. Покрыто тестами `OutputDevicesTest` и `TextPrinterTest`.

---

### Дефект 8: Перегрузка очереди событий EventQueue в `RegisterView`, `MemoryView`, `FlagView` и `RunningCycleView`
* **Файлы:** [`RegisterView.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/components/RegisterView.java), [`MemoryView.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/components/MemoryView.java), [`FlagView.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/components/FlagView.java), [`RunningCycleView.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/components/RunningCycleView.java).
* **Суть проблемы:** При работе процессора на максимальной скорости (задержка 0 мс) каждый такт генерировал лавину задач `SwingUtilities.invokeLater` в Swing EventQueue. Очередь переполнялась, потребление памяти росло, а графический интерфейс зависал. В `MemoryView` поле `lastPage` не было `volatile`, а метод `Memory.setValue(addr, val)` не обновлял `lastaccessed`.
* **Статус:** Исправлено в Этапе 2:
  1. В `RegisterView.java` внедрен атомарный флаг коалесценции `AtomicBoolean updatePending`. Если обновление уже ожидает выполнения на EDT, повторные вызовы с фонового потока процессора поглощаются; при вызове на EDT считывается актуальное значение регистра.
  2. В `MemoryView.java` реализован механизм коалесценции частых событий чтения/записи `eventRead()` / `eventWrite()`, поле `lastPage` объявлено `volatile`, добавлены методы инспекции `getLastPage()`, `getAddrText()`, `getValueText()`, а в `Memory.java` запись по адресу обновляет `lastaccessed`.
  3. В `FlagView.java` внедрена коалесценция через `AtomicBoolean updatePending` и `volatile boolean latestActive`.
  4. В `RunningCycleView.java` внедрена коалесценция `update()` и `updateProg()`, устраняя лавинообразные переключения стилей меток. Покрыто тестами `UIComponentsTest` (тесты коалесценции регистров, памяти, флагов и циклов).

---

### Дефект 9: Перезапись одиночных слушателей событий процессора в `TraceView` и устаревший вызов в `Nightmare`
* **Файлы:** [`CPU.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng/src/main/java/ru/ifmo/cs/bcomp/CPU.java), [`TraceView.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/components/TraceView.java), [`CLI.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/CLI.java), [`ComponentManager.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/components/ComponentManager.java), [`Nightmare.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/Nightmare.java).
* **Суть проблемы:** В классе `CPU` слушатели хранились в виде одиночных ссылок `Runnable`. При открытии вкладки `TraceView` слушатели переназначались, уничтожая слушатели, установленные `CLI` или другими подсистемами.
* **Статус:** Исправлено в Этапе 2:
  1. В `CPU.java` внедрены потокобезопасные списки слушателей на базе `CopyOnWriteArrayList<Runnable>` (`cpuStartListeners`, `cpuStopListeners`, `tickStartListeners`, `tickFinishListeners`).
  2. Добавлены методы регистрации `addCPUStartListener`, `removeCPUStartListener`, `addCPUStopListener`, `removeCPUStopListener`, `addTickStartListener`, `removeTickStartListener`, `addTickFinishListener`, `removeTickFinishListener`.
  3. Методы `set*Listener` сохранены для обратной совместимости (`@Deprecated`), безопасно замещая ранее установленный единичный слушатель без затирания остальных.
  4. Диспетчеризация слушателей изолирована блоками `try-catch`, защищая ядро процессора от сбоев при исключениях в пользовательском/UI-коде.
  5. `TraceView`, `CLI`, `ComponentManager` и `Nightmare` переведены на новый API. Покрыто тестами `testMultiListenersStartStop`, `testListenerExceptionIsolation`, `testLegacySetListenerCompatibility`, `testMultiTickListenersAndIsolation`.

---

### Дефект 10: Сдвиг строк описания в перечислении `RunningCycle`
* **Файл:** [`bcomp-ng/.../RunningCycle.java`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng/src/main/java/ru/ifmo/cs/bcomp/RunningCycle.java), строки 43–56.
* **Суть проблемы:** Javadoc-комментарии для констант `READ`, `WRITE`, `SETIP` циклически сдвинуты относительно констант (`READ` был подписан как "Запись", `WRITE` — как "Ввод адреса", `SETIP` — как "Чтение").
* **Статус:** Исправлено в `RunningCycle.java`.

---

## 2. Архитектурный анализ и технический долг

1. **Использование устаревшего класса `JApplet`:**
   Класс [`GUI`](file:///c:/Programming/BasicComputerExtExt/bcomp-ng-ui/src/main/java/ru/ifmo/cs/bcomp/ui/GUI.java) наследуется от `JApplet`. Технология Java Applet была признана устаревшей в Java 9 и полностью удалена из состава JDK в Java 17. Для сборки и запуска на современных версиях Java требуется переход на классический `JFrame` / `JPanel`.
2. **Автоматизация сборки и регенерации грамматики ANTLR 4:**
   Исходный файл грамматики `BCompNG.g4` ранее находился в каталоге `src/main/java`, из-за чего плагин `antlr4-maven-plugin` его игнорировал, а скомпилированные классы не обновлялись при правках грамматики. Грамматика перенесена в стандартный каталог `bcomp-assembler/src/main/antlr4/ru/ifmo/cs/bcomp/grammar/BCompNG.g4`, `pom.xml` сконфигурирован с `<visitor>true</visitor>` и `<listener>true</listener>`, а устаревшие статические классы удалены из `src/main/java`. Генерация кода теперь полностью автоматизирована в цикле сборки Maven.
3. **Монолитное заполнение пустот нулями при множественных `ORG`:**
   Если в коде объявлены `ORG 0x010` и `ORG 0x700`, транслятор `AsmNg` генерирует непрерывный массив из ~1800 слов, забивая все пространство между ними нулями. Это уничтожает данные в промежуточных ячейках и замедляет загрузку. Необходим переход на сегментную модель двоичного образа (`List<MemorySegment>`).
4. **Тестовое покрытие:**
   Разработаны и запущены автоматизированные тесты для всех уровней архитектуры:
   - В `bcomp-assembler`: проверка директив `DUP`, ссылок на метки, верификация кодогенерации всех команд ветвлений `BVS`/`BVC`/`BCS`/`BCC`/`BLO`/`BHIS` (7 тестов).
   - В `bcomp-ng`: проверка управляющих вентилей `COML`/`COMR`, мультикаст-слушателей старта, останова, тактов, изолирования исключений и обратной совместимости `set*Listener` (7 тестов).
   - В `bcomp-ng-ui`: тестирование коалесценции обновлений в `RegisterView`, `MemoryView`, `FlagView`, `RunningCycleView`, тестирование потокобезопасности периферийных устройств `SevenSegmentDisplay`, `Ticker`, `TextPrinter`, проверка клавиатуры и обработка граничных случаев (9 тестов).

---

## 3. Дорожная карта (Roadmap) улучшений

```
              ПЛАН МОДЕРНИЗАЦИИ BasicComputerExtExt
 ┌──────────────────────────────────────────────────────────────┐
 │ ЭТАП 1: Устранение критических дефектов (Hotfixes) — ВЫПОЛНЕНО│
 │ [x] Исправление грамматики BVS / BVC в BCompNG.g4            │
 │ [x] Исправление инверсии псевдонимов BLO / BHIS в BCompNG.g4 │
 │ [x] Исправление цикла DUP и сохранения меток в AsmNg         │
 │ [x] Исправление маппинга COML в CPU.java                     │
 │ [x] Защищенный парсер формата .txt в cmdLoadProgramm         │
 │ [x] Исправление getPage() в MemoryView.java                  │
 │ [x] Добавление горячих клавиш F1–F3 в ComponentManager       │
 │ [x] Исправление Javadoc констант RunningCycle                │
 └──────────────────────────────┬───────────────────────────────┘
                                │
 ┌──────────────────────────────▼───────────────────────────────┐
 │ ЭТАП 2: Архитектурные улучшения и многопоточность — ВЫПОЛНЕНО │
 │ [x] Автоматизация сборки и регенерации ANTLR 4 в Maven       │
 │ [x] Троттлинг и коалесценция Swing в RegisterView/MemoryView │
 │ [x] Запуск операций ВУ строго через invokeLater (TextPrinter)│
 │ [x] Потокобезопасные мультикаст-слушатели в CPU              │
 │ [x] Покрытие архитектурных изменений модульными тестами      │
 └──────────────────────────────┬───────────────────────────────┘
                                │
 ┌──────────────────────────────▼───────────────────────────────┐
 │ ЭТАП 3: Долгосрочный рефакторинг и современная платформа     │
 │ ─ Отказ от JApplet, переход на чистый JFrame / FlatLaf        │
 │ ─ Сегментная загрузка программ без генерации гигантских дампов│
 │ ─ Автоматизированный CLI-тестер для проверки лаб (Headless)  │
 │ ─ Расширение тестового набора JUnit до 100% покрытия ISA     │
 └──────────────────────────────────────────────────────────────┘
```

