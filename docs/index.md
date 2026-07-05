# Документация проекта BasicComputerExtExt (БЭВМ NextGen)

Добро пожаловать в официальную техническую документацию программного комплекса **BasicComputerExtExt** — расширенной версии эмулятора Базовой Электронно-Вычислительной Машины (БЭВМ NextGen 2), используемой в учебном процессе Университета ИТМО.

Данный форк развивает оригинальную кодовую базу `tune-it/bcomp` (NextGen), добавляя современные функции отладки, интерактивный редактор микрокоманд, модуль трассировки с экспортом в CSV/XLSX, полнофункциональную подсветку синтаксиса, отображение декодированных инструкций над регистром команд и улучшения работы на различных платформах (включая macOS и Windows).

---

## 📚 Разделы документации

1. [**Архитектура системы и аппаратная модель**](file:///c:/Programming/BasicComputerExtExt/docs/architecture.md)
   - Обзор модулей (`components`, `bcomp-ng`, `bcomp-assembler`, `bcomp-ng-ui`).
   - Регистровая модель процессора (DR, CR, IP, SP, AC, BR, PS, IR, AR, MR, MP).
   - Внутренние и внешние шины данных, адреса и управления.
   - Структура АЛУ, коммутаторы, вентили и модель тактового генератора.
   - Эволюция: отличия классической БЭВМ (v1) от BComp NextGen (v2) и доработок BasicComputerExtExt.

2. [**Система команд процессора (ISA)**](file:///c:/Programming/BasicComputerExtExt/docs/isa.md)
   - Полная спецификация системы команд NextGen ISA.
   - Адресные команды (AND, OR, ADD, ADC, SUB, CMP, LOOP, LD, SWAM, JUMP, CALL, ST).
   - Безадресные команды (NOP, HLT, CLA, NOT, CLC, CMC, ROL, ROR, ASL, ASR, SXTB, SWAB, INC, DEC, NEG, POP, POPF, RET, IRET, PUSH, PUSHF, SWAP).
   - Команды ветвления (BEQ, BNE, BMI, BPL, BCS, BCC, BVS, BVC, BLT, BGE, BR).
   - Команды ввода-вывода (DI, EI, IN, OUT, INT).
   - 7 режимов адресации операндов и таблица русских псевдонимов (мнемоник).

3. [**Микропрограммное управление и микрокод**](file:///c:/Programming/BasicComputerExtExt/docs/microcode.md)
   - Принцип микропрограммного управления БЭВМ.
   - Формат 40-битного слова микрокоманды (ОМК vs УМК).
   - Декодирование управляющих сигналов (`ControlSignal`).
   - Полная трасса базовой микропрограммы: циклы выборки команды (INFETCH), адреса (ADFETCH), операнда (OPFETCH), исполнения (EXEC), прерывания (INT) и пультовых операций.
   - Интерактивный редактор микрокоманд в GUI (`MicrocommandsView`).

4. [**Ассемблер и грамматика BCompNG**](file:///c:/Programming/BasicComputerExtExt/docs/assembler.md)
   - Синтаксис и грамматика ANTLR 4 (`BCompNG.g4`).
   - Двухпроходный транслятор `AsmNg`.
   - Директивы транслятора (`ORG`, `WORD`, `DUP`, `END`).
   - Правила именования меток, служебные метки (`START`, `R`).
   - Синтаксический анализатор и подсветка кода в RSyntaxTextArea (`BCompTokenMaker`).

5. [**Подсистема ввода-вывода и внешние устройства**](file:///c:/Programming/BasicComputerExtExt/docs/io-subsystem.md)
   - Архитектура подсистемы ввода-вывода (`IOCtrl`, `IOCtrlBasic`, `IOCtrlAdv`).
   - Радиально-цепочечная схема приоритетных прерываний (Daisy Chain / IRQS).
   - Спецификация внешних устройств (ВУ 0–9):
     - ВУ 0: Программируемый системный таймер (`IODevTimer`).
     - ВУ 1–3: Базовые регистры ввода/вывода (флаг готовности, прерывания).
     - ВУ 4: Символьный терминальный принтер (`TextPrinter`).
     - ВУ 5: Матричная бегущая строка (`Ticker`).
     - ВУ 6: Восьмиразрядный семисегментный индикатор (`SevenSegmentDisplay`).
     - ВУ 7: Текстовая ASCII/КОИ-8 клавиатура (`Keyboard`).
     - ВУ 8: Цифровой калькуляторный нумпад (`Numpad`).
     - ВУ 9: Межмашинный канал связи БЭВМ-БЭВМ (`BComp2BCompIODev`).

6. [**Руководство пользователя и интерфейсы (GUI / CLI / Nightmare)**](file:///c:/Programming/BasicComputerExtExt/docs/ui-guide.md)
   - Основной графический интерфейс (`GUI`, вкладки Basic, Assembler, Trace, Debug, Microcommands, Help).
   - Интерактивная трассировка выполнения с генерацией отчетов в Excel (.xlsx) и CSV.
   - Консольный режим (`CLI`) и комбинированный режим (`double`).
   - Классический режим "Nightmare" (`Nightmare`) с пультовыми тумблерами и светодиодами.
   - Загрузка бинарных дампов из `.txt` файлов.
   - Горячие клавиши управления и регулировка задержки тактов (F11/F12).

7. [**Анализ кодовой базы: найденные ошибки и архитектурные предложения**](file:///c:/Programming/BasicComputerExtExt/docs/bugs-and-improvements.md)
   - Детальный каталог обнаруженных программных дефектов и багов (включая критические ошибки в грамматике `BVS/BVC`, генерации `DUP`, парсинге адресов, утечках потоков и нарушении потокобезопасности Swing).
   - Архитектурный анализ кодовой базы, оценка технического долга.
   - План модернизации и дорожная карта (Roadmap) развития проекта.

---

## 🛠 Сборка и запуск

Проект собирается с помощью Apache Maven (требуется JDK 8 или новее):

```bash
# Компиляция и запуск тестов
mvn clean test

# Сборка единого jar-пакета
mvn clean package
```

Запуск различных режимов:
```bash
# Графический интерфейс по умолчанию
java -jar bcomp-ng-ui/target/bcomp-ng-ui-1-jar-with-dependencies.jar

# Консольный режим CLI
java -Dmode=cli -jar bcomp-ng-ui/target/bcomp-ng-ui-1-jar-with-dependencies.jar

# Комбинированный режим (CLI в фоне + GUI)
java -Dmode=double -jar bcomp-ng-ui/target/bcomp-ng-ui-1-jar-with-dependencies.jar

# Пультовой режим Nightmare
java -Dmode=nightmare -jar bcomp-ng-ui/target/bcomp-ng-ui-1-jar-with-dependencies.jar

# Декомпилятор микрокоманд
java -Dmode=decoder -jar bcomp-ng-ui/target/bcomp-ng-ui-1-jar-with-dependencies.jar
```
