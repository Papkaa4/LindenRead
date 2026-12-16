# Система Хранения Файлов и SAF (STORAGE.md)

## 1. Гибридная Система Хранения

Приложение **LindenRead** поддерживает два способа интеграции внешних книг и документов во внутреннюю библиотеку:

```
[Пользовательский Файл (External SD / Downloads)]
                       |
                       v
         [Storage Access Framework (SAF)]
                       |
        +--------------+--------------+
        |                             |
        v                             v
[Вариант А: Ссылка по Uri]    [Вариант Б: Локальное Копирование]
- Не занимает память          - Гарантия доступности файла
- takePersistableUriPermission - Сохранение в internal storage
- Проверка доступности           (/files/books/)
```

---

## 2. Спецификация SAF (Storage Access Framework)

1. **Запрос Файлов через Intent**:
   ```java
   Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
   intent.addCategory(Intent.CATEGORY_OPENABLE);
   intent.setType("*/*");
   String[] mimeTypes = {
       "application/epub+zip",
       "application/pdf",
       "application/x-fictionbook+xml",
       "text/plain",
       "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
       "application/x-mobipocket-ebook"
   };
   intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
   intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
   ```

2. **Персистентные Разрешения (Take Persistable URI Permission)**:
   При выборе Варианта А приложение сохраняет право доступа к Uri во время перезагрузок устройства:
   ```java
   final int takeFlags = intent.getFlags() 
       & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
   context.getContentResolver().takePersistableUriPermission(uri, takeFlags);
   ```

3. **Проверка Доступности Внешнего Файла (`StorageAccessManager`)**:
   Перед каждым открытием книги по `content://` Uri система выполняет проверку:
   ```java
   public boolean isFileAccessible(Context context, String uriString) {
       try {
           Uri uri = Uri.parse(uriString);
           try (InputStream is = context.getContentResolver().openInputStream(uri)) {
               return is != null;
           }
       } catch (Exception e) {
           return false;
       }
   }
   ```
   В случае недоступности внешнего файла (карта памяти извлечена или файл переименован) пользователь получает уведомление с предложением восстановить указатель на файл через SAF picker.

---

## 3. Копирование во Внутреннее Хранилище (`LocalFileStore`)

При выборе Варианта Б файл считывается из `InputStream` и копируется во внутреннюю папку приложения:
* **Путь**: `context.getFilesDir() + "/books/" + fileHash + "." + extension`.
* **Достоинство**: 100% независимость от внешней файловой системы. Файл никогда не станет недоступным из-за действия сторонних проводников.

---

## 4. Корзина и Управление Удалением (`TrashManager`)

Удаление книги осуществляется по концепции безопасного мягкого удаления (Soft Delete):

1. **Мягкое удаление (Перемещение в Корзину)**:
   - В БД для `BookEntity` устанавливаются флаги `is_deleted = 1` и `deleted_at = currentTimeMillis()`.
   - Файл остается нетронутым на диске. Книга перестает отображаться в разделах Главная, Все книги и Коллекции, но появляется в разделе **Корзина**.

2. **Восстановление из Корзины**:
   - Флаг `is_deleted` сбрасывается в `0`, книга полностью восстанавливает свой статус, коллекцию и сохраненный прогресс чтения.

3. **Окончательное Физическое Удаление**:
   - Выполняется только по явной команде пользователя ("Очистить корзину" или "Удалить окончательно").
   - Если файл был скопирован во внутреннюю память (`is_copied_internal == 1`), приложение физически удаляет файл с диска.
   - Если файл хранился по SAF `content://` Uri, сбрасывается сохраненное разрешение `releasePersistableUriPermission`, а сам внешний файл пользователя не затрагивается без отдельного вызова `DocumentsContract.deleteDocument`.

---

## 5. Резервное Копирование и Восстановление (`BackupManager`)

* **Экспорт (Backup)**: Создание единого `.lindenbak` (ZIP) архива, содержащего дамп БД SQLite (списки книг, авторов, коллекций, прогресс, закладки и заметки) и обложки книг.
* **Импорт (Restore)**: Распаковка архива, валидация версий схемы БД и восстановление записей библиотеки.
