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
