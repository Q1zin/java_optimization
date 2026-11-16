## Разбор байткода Java

`Main` — длина строки, вызов метода объекта и изменение его поля. `Item` — сортировка слиянием объектов по `value`; в `main` создаются 10 объектов со случайными значениями от 0 до 99, сортируются и печатаются.

Компиляция, запуск и дизассемблирование (из папки `recaf`, JDK 21+)

```bash
javac -encoding UTF-8 -g --release 21 Main.java Item.java
java Main
java Item
javap -c -p -v Main > Main.javap
javap -c -p -v Item > Item.javap
```

`Main` выводит `13`, `228`, `100`; `Item` — 10 чисел по возрастанию, возможны повторы.

- `javac` создаёт `.class`, `javap` — его текстовое представление.
- `-g` сохраняет отладочную информацию, включая имена локальных переменных; `-g:none` убирает её, логика программы сохраняется.
- `--release 21` — формат Java 21 (`major version: 65`). У `javap`: `-c` — инструкции, `-p` — приватные члены, `-v` — подробности и таблицы.

### Простые методы

| Java | Байткод |
|---|---|
| `return text.length()` | `aload_0` → `invokevirtual String.length` → `ireturn` |
| `return object.getValue()` | `aload_0` → `invokevirtual Main.getValue` → `ireturn` |
| `return value` внутри `getValue` | `aload_0` (`this`) → `getfield value` → `ireturn` |
| `object.value = newValue` | `aload_0` → `iload_1` → `putfield value` → `return` |
| `new Main()` | `new` → `dup` → `invokespecial <init>`; затем `astore_1` сохраняет ссылку |

`dup` оставляет вторую ссылку для присваивания после вызова конструктора. Инициализация `value = 228` перенесена в конструктор: `aload_0` → `sipush 228` → `putfield`.

- `aload` / `astore` — локальная ячейка → стек / стек → локальная ячейка для ссылки; `iload` / `istore` — для `int`.
- `57: astore 4`: `57` — смещение в байтах, `4` — локальная ячейка (`result`). Короткие формы `astore_0`…`astore_3` есть только для ячеек 0–3.
- В нестатическом методе ячейка 0 занята `this`, в статическом — первым параметром, если он есть.
- `getstatic` читает статическое поле (`System.out`). `invokestatic` вызывает статический метод, `invokevirtual` — виртуальный метод класса, `invokeinterface` — через интерфейс, `invokespecial` — в наших примерах конструктор.
- `iconst`, `bipush`, `sipush` загружают целые константы; `ldc` — константу из constant pool. `ireturn` возвращает `int`/`boolean`, `areturn` — ссылку, `return` — без результата.

## Циклы, условия и сортировка

`sort` возвращает список при размере ≤ 1. Иначе делит его через `subList`, рекурсивно сортирует половины и сливает в новый список. `list = sort(list)` сохраняет результат; сами объекты не меняются.

Смещения в сохранённом выводе `Item.javap`:

| Конструкция | Переходы |
|---|---|
| `if (list.size() <= 1)` | `7: if_icmpgt 12` пропускает ранний возврат; иначе `11: areturn` |
| Рекурсия | `29` и `46`: `invokestatic sort` |
| Основной `while (i < left.size() && j < right.size())` | `73` и `84`: `if_icmpge 168` — выход; `140` и `165`: `goto 65` — повтор |
| `if (left.get(i).value <= right.get(j).value)` | `115: if_icmpgt 143` — переход в `else`, если левое значение больше |
| Остаток `left` | `176: if_icmpge 204` — выход; `201: goto 168` — повтор |
| Остаток `right` | `212: if_icmpge 240` — выход; `237: goto 204` — повтор |
| `for` заполнения в `main` | `21: if_icmpge 50` — выход; `44: iinc 3, 1` — увеличение `i`; `47: goto 18` — повтор |
| `for-each` печати в `main` | `Iterator.hasNext` → `68: ifeq 96` — выход; `next` → `checkcast Item`; `93: goto 62` — повтор |

- Цикл — проверка + тело + переход назад. `if_icmpge` сравнивает два числа, `ifeq` — число с нулём. Обратное условие позволяет выйти из цикла или пропустить ветку.
- `&&` — две проверки с одним выходом; если первая ложна, вторая не выполняется.
- В `get(i++)` сначала `iload` загружает старый индекс, затем `iinc` увеличивает переменную. `get` получает старый индекс.
- `List.get` и `Iterator.next` возвращают `Object`, поэтому добавлен `checkcast Item`. `List.add` возвращает `boolean`, ненужный результат удаляется через `pop`.
- `size / 2` — `iconst_2` + `idiv`. У каждого рекурсивного вызова свой стек и локальные переменные.

### Служебная информация

| Запись | Значение |
|---|---|
| `#13` | Индекс записи в constant pool: константы и символические ссылки на классы, поля, методы |
| `(Ljava/lang/String;)I` | Параметр `String`, результат `int`; `V` — `void`, `Z` — `boolean`, `[` — массив |
| `Signature` | Информация о generic-типах: у `sort` дескриптор использует `List`, а здесь сохраняется `<Item>` |
| `stack=3, locals=7, args_size=1` у `sort` | Максимум 3 слота стека, 7 локальных ячеек, 1 аргумент. `args_size` считает аргументы, включая `this` у нестатического метода; `long`/`double` занимают два слота, но считаются одним аргументом |
| `LineNumberTable` / `LocalVariableTable` | Соответствие исходным строкам / имена, типы, ячейки и области действия переменных |
| `StackMapTable` | Типы локальных переменных и стека в определённых точках для проверки байткода JVM |

`invokeinterface #19, 3`: `3` — число слотов для получателя и аргументов (`list`, `from`, `to`). В `main` слот 3 сначала занимает `i`, затем итератор — области их использования не пересекаются.

## Декомпиляция и изменение через Recaf

Открываем скомпилированные `Main` и `Item` в разделе **Classes**. Recaf восстанавливает Java-код из `.class`; оформление и форма циклов могут отличаться от исходника.

Мини-игра в `license-game`: решение примеров на очки, через 10 секунд — запрос ключа `JAVA-PLAY-2026` (сравнение строк); `q` — выход. Отдельный поток ввода позволяет таймеру сработать без Enter.

Сборка и запуск игры из папки `recaf`

```bash
cd license-game
javac -encoding UTF-8 -g --release 21 Play.java
jar --create --file game.jar --main-class Play *.class
java Play
# Или запуск того же класса из JAR:
java -jar game.jar
cd ..
```

В Recaf открываем `license-game/game.jar`, класс `Play`. Метод `canPlay` разрешает игру при принятом ключе или пока не прошли 10 секунд. Заменяем его на:

```java
public static boolean canPlay() {
    return true;
}
```

Сохраняем класс и через **File → Export application** экспортируем в `license-game-crack/game.jar`. Сохранение меняет рабочее пространство в памяти, экспорт записывает результат на диск.

В экспортированном классе `canPlay` стал:

```text
0: iconst_1
1: ireturn
```

Проверка обеих версий из папки `recaf`

```bash
java -jar license-game/game.jar
java -jar license-game-crack/game.jar
javap -classpath license-game-crack/game.jar -c -p Play
```

Исходная версия через 10 секунд запрашивает ключ, изменённая продолжает игру. Запускать нужно экспортированный JAR: `java Play` внутри `license-game` использует исходный `.class`.

Ссылки: [javap](https://docs.oracle.com/javase/8/docs/technotes/tools/windows/javap.html), [инструкции JVM](https://docs.oracle.com/javase/specs/jvms/se7/html/jvms-6.html), [Recaf](https://github.com/Col-E/Recaf).
