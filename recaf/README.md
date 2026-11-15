## Разбор байткода в Recaf

`Main.java` — класс с тремя статическими методами:

- `stringLength(String)` — возвращает длину строки
- `getGetValue(Main)` — вызывает у объекта `getValue()` и возвращает результат
- `setValue(Main, int)` — меняет поле `value` объекта

Компиляция и запуск
```bash
javac -g Main.java
java Main
```

- `-g` — добавляет `LocalVariableTable`, без неё вместо имён параметров только номера слотов

Вывод: `13`, `228`, `100`

Байткод
```bash
javap -c -p -l -v Main
```

- `-p` — показывает и приватные члены (поле `value`)
- `-v` — constant pool, дескрипторы, флаги, `stack`/`locals`, версия class-файла (`major version: 65` — Java 21); уже включает `-c` (инструкции) и `-l` (таблицы строк и переменных)

| Метод | Дескриптор | Байткод |
|---|---|---|
| `stringLength` | `(Ljava/lang/String;)I` | `aload_0` → `invokevirtual String.length:()I` → `ireturn` |
| `getGetValue` | `(LMain;)I` | `aload_0` → `invokevirtual Main.getValue:()I` → `ireturn` |
| `setValue` | `(LMain;I)V` | `aload_0` → `iload_1` → `putfield Main.value:I` → `return` |

- метод статический, поэтому `this` нет и первый параметр лежит в слоте 0
- префикс инструкции — тип значения: `a` — ссылка, `i` — `int`
- `value = 228` javac переносит в конструктор `<init>`: `sipush 228` → `putfield`; `bipush` вмещает только `-128..127`

## Сортировка объектов

`Item.java` — класс с полем `value`, сортировка слиянием `sort(List<Item>)` и `main`: 10 объектов со случайным `value` от 0 до 99, сортировка, печать

`sort` делит список пополам (`subList`), рекурсивно сортирует половины и сливает их в новый список

```bash
javac -g Item.java
java Item
javap -c -p -l -v Item
```

Вывод — 10 чисел по возрастанию, при каждом запуске разные

### Во что компилируются конструкции

| Java | Байткод |
|---|---|
| `if (cond) return x;` | обратное сравнение с переходом за `return` → `areturn` |
| `while (cond) body` | cond с обратным сравнением и переходом на выход → body → `goto` на cond |
| `while (a && b)` | два условных перехода подряд на один и тот же выход: если `a` ложно, `b` не вычисляется |
| `if (cond) A else B` | обратное сравнение с переходом на B → A → `goto` в обход B |
| `for (init; cond; step) body` | как `while`, перед ним init, перед `goto` step |
| `for (Item item : list)` | `iterator()` → `hasNext()` + `ifeq` на выход → `next()` + `checkcast` → body → `goto` на `hasNext()` |
| `sort(...)` внутри `sort` | `invokestatic sort` — рекурсия, обычный вызов статического метода |
| `list.get(i)` у `List<Item>` | `invokeinterface List.get:(I)Ljava/lang/Object;` + `checkcast Item` — дженерики стёрты |
| `list.add(...)` без результата | вызов + `pop` |
| `get(i++)` | `iload i` → `iinc i, 1`: в стек уходит старое значение, потом переменная увеличивается |
| `size / 2` | `iconst_2; idiv` — javac не заменяет деление сдвигом |

### `sort`

```
// if (list.size() <= 1) return list;
  0: aload_0; List.size; iconst_1
  7: if_icmpgt 12                                    // > 1 → дальше
 10: aload_0; areturn                                // return list
// int mid = list.size() / 2;
 12: aload_0; List.size; iconst_2; idiv; istore_1
// left = sort(list.subList(0, mid)); right = sort(list.subList(mid, list.size()));
 21: aload_0; iconst_0; iload_1; List.subList; invokestatic sort; astore_2
 33: aload_0; iload_1; aload_0; List.size; List.subList; invokestatic sort; astore_3
// result = new ArrayList<>(); i = 0; j = 0;
 50: new ArrayList; dup; invokespecial ArrayList.<init>; astore 4
 59: iconst_0; istore 5; iconst_0; istore 6
// while (i < left.size() && j < right.size())
 65: iload 5; aload_2; List.size
 73: if_icmpge 168                                   // i >= left.size() → выход
 76: iload 6; aload_3; List.size
 84: if_icmpge 168                                   // j >= right.size() → выход
    // if (left.get(i).value <= right.get(j).value)
 87: aload_2; iload 5; List.get; checkcast Item; getfield value
101: aload_3; iload 6; List.get; checkcast Item; getfield value
115: if_icmpgt 143                                   // > → в else
118: aload 4; aload_2; iload 5; iinc 5, 1; List.get; checkcast Item; List.add; pop   // result.add(left.get(i++))
140: goto 65                                         // в обход else — сразу на проверку while
    // else
143: aload 4; aload_3; iload 6; iinc 6, 1; List.get; checkcast Item; List.add; pop   // result.add(right.get(j++))
165: goto 65
// while (i < left.size()) result.add(left.get(i++));
168: iload 5; aload_2; List.size
176: if_icmpge 204
179: aload 4; aload_2; iload 5; iinc 5, 1; List.get; checkcast Item; List.add; pop
201: goto 168
// while (j < right.size()) result.add(right.get(j++));
204: iload 6; aload_3; List.size
212: if_icmpge 240
215: aload 4; aload_3; iload 6; iinc 6, 1; List.get; checkcast Item; List.add; pop
237: goto 204
// return result;
240: aload 4; areturn
```

- в конце ветки `if` javac ставит не `goto` за `else`, а сразу `goto 65`: за `else` всё равно идёт переход на проверку `while`
- сравнения обратные: `<=` превращается в `if_icmpgt`, `<` в `if_icmpge`
- `aload_0`..`aload_3`, `iload_0`..`iload_3` — однобайтные формы только для слотов 0–3; с 4-го слота `aload 4`, `iload 5` с номером слота в операнде
- `areturn` — возврат ссылки (у `int` был `ireturn`, у `void` — `return`)
- `list.size()` вызывается заново при каждой проверке условия — javac его не выносит
- дескриптор `(Ljava/util/List;)Ljava/util/List;`: `<Item>` остался только в атрибутах `Signature` и `LocalVariableTypeTable`
- `invokeinterface #19, 3` — второе число: слоты аргументов вместе с объектом (`size` — 1, `get` — 2, `subList` — 3)
- `stack=3` (например, `list`, `0`, `mid` перед `subList`); `locals=7` — `list`, `mid`, `left`, `right`, `result`, `i`, `j`
- `StackMapTable` — типы локальных переменных на каждой цели перехода (12, 65, 143, 168, 204, 240) для верификатора

### `main`

```
  0: new Random; dup; invokespecial Random.<init>; astore_1            // random
  8: new ArrayList; dup; invokespecial ArrayList.<init>; astore_2      // list
// for (int i = 0; i < 10; i++)
 16: iconst_0; istore_3                              // i = 0
 18: iload_3; bipush 10
 21: if_icmpge 50                                    // i >= 10 → выход из цикла
 24: aload_2; new Item; dup; aload_1; bipush 100; Random.nextInt
 35: invokespecial Item.<init>(I)V
 38: List.add; pop                                   // list.add(new Item(...))
 44: iinc 3, 1; goto 18
 50: aload_2; invokestatic sort; astore_2            // list = sort(list)
// for (Item item : list)
 55: aload_2; List.iterator; astore_3                // итератор — в слоте 3, где был i
 62: aload_3; Iterator.hasNext
 68: ifeq 96                                         // false → выход
 71: aload_3; Iterator.next; checkcast Item; astore 4                          // item
 82: getstatic System.out; aload 4; getfield value; PrintStream.println(I)V
 93: goto 62
 96: return
```

- итератор — скрытая переменная: в `LocalVariableTable` его нет, слот 3 после цикла `for` переиспользован
- `Random.nextInt` — `invokevirtual` (класс), методы `List` и `Iterator` — `invokeinterface` (интерфейсы)
- `dup` после `new`: одну ссылку забирает `invokespecial <init>`, вторая остаётся для `List.add`
